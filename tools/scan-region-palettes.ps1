param(
    [Parameter(Mandatory = $true)][string]$RegionDirectory,
    [Parameter(Mandatory = $true)][string[]]$BlockIds
)

$counts = @{}
$BlockIds = $BlockIds | ForEach-Object { $_ -split ',' }
foreach ($blockId in $BlockIds) { $counts[$blockId] = 0 }
$chunkCount = 0

foreach ($region in Get-ChildItem -LiteralPath $RegionDirectory -Filter 'r.*.*.mca') {
    $stream = [System.IO.File]::OpenRead($region.FullName)
    try {
        $header = New-Object byte[] 4096
        if ($stream.Read($header, 0, 4096) -ne 4096) { continue }
        for ($index = 0; $index -lt 1024; $index++) {
            $offset = $index * 4
            $sector = ($header[$offset] -shl 16) -bor ($header[$offset + 1] -shl 8) -bor $header[$offset + 2]
            if ($sector -eq 0) { continue }
            $stream.Position = $sector * 4096
            $lengthBytes = New-Object byte[] 4
            if ($stream.Read($lengthBytes, 0, 4) -ne 4) { continue }
            [Array]::Reverse($lengthBytes)
            $length = [BitConverter]::ToInt32($lengthBytes, 0)
            $compression = $stream.ReadByte()
            if ($length -le 1 -or $compression -ne 2) { continue }
            $compressed = New-Object byte[] ($length - 1)
            [void]$stream.Read($compressed, 0, $compressed.Length)
            # Windows PowerShell runs on .NET Framework, which exposes DeflateStream
            # but not ZLibStream. Anvil's zlib wrapper is a two-byte header plus a
            # four-byte Adler-32 trailer around the raw DEFLATE stream.
            $input = [System.IO.MemoryStream]::new($compressed, 2, $compressed.Length - 6)
            $zlib = [System.IO.Compression.DeflateStream]::new($input, [System.IO.Compression.CompressionMode]::Decompress)
            $output = [System.IO.MemoryStream]::new()
            try { $zlib.CopyTo($output) } finally { $zlib.Dispose(); $input.Dispose() }
            $text = [Text.Encoding]::UTF8.GetString($output.ToArray())
            $output.Dispose()
            $chunkCount++
            foreach ($blockId in $BlockIds) {
                if ($text.Contains($blockId)) { $counts[$blockId]++ }
            }
        }
    } finally {
        $stream.Dispose()
    }
}

Write-Output "Scanned $chunkCount chunks in $RegionDirectory"
foreach ($blockId in $BlockIds) { Write-Output "$blockId`: present in $($counts[$blockId]) chunk palettes" }
