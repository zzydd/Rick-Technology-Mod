param([string]$OutputDirectory = "$PSScriptRoot\..\src\main\resources\assets\rick_technology\textures\block")

Add-Type -AssemblyName System.Drawing
$output = [IO.Path]::GetFullPath($OutputDirectory)
[IO.Directory]::CreateDirectory($output) | Out-Null

function New-PixelTexture([string]$Name, [scriptblock]$Draw) {
    $bitmap = [Drawing.Bitmap]::new(16, 16, [Drawing.Imaging.PixelFormat]::Format32bppArgb)
    & $Draw $bitmap
    $bitmap.Save([IO.Path]::Combine($output, $Name), [Drawing.Imaging.ImageFormat]::Png)
    $bitmap.Dispose()
}

$dark = [Drawing.Color]::FromArgb(255, 15, 22, 29)
$shell = [Drawing.Color]::FromArgb(255, 34, 48, 58)
$edge = [Drawing.Color]::FromArgb(255, 63, 82, 94)
$cyan = [Drawing.Color]::FromArgb(255, 26, 178, 180)
$bright = [Drawing.Color]::FromArgb(255, 86, 245, 221)
$purple = [Drawing.Color]::FromArgb(255, 111, 49, 166)

New-PixelTexture 'aether_crystal_generator_side.png' {
    param($b)
    for($y=0;$y -lt 16;$y++){for($x=0;$x -lt 16;$x++){$b.SetPixel($x,$y,$shell)}}
    for($i=0;$i -lt 16;$i++){ $b.SetPixel($i,0,$edge); $b.SetPixel($i,15,$dark) }
    for($y=1;$y -lt 15;$y++){ $b.SetPixel(0,$y,$edge); $b.SetPixel(15,$y,$dark) }
    for($x=3;$x -le 12;$x++){for($y=4;$y -le 11;$y++){$b.SetPixel($x,$y,$dark)}}
    for($x=4;$x -le 11;$x++){for($y=6;$y -le 9;$y++){$b.SetPixel($x,$y,$cyan)}}
    for($x=5;$x -le 10;$x++){$b.SetPixel($x,6,$bright)}
    $b.SetPixel(2,2,$purple); $b.SetPixel(13,2,$purple); $b.SetPixel(2,13,$purple); $b.SetPixel(13,13,$purple)
}

New-PixelTexture 'aether_crystal_generator_top.png' {
    param($b)
    for($y=0;$y -lt 16;$y++){for($x=0;$x -lt 16;$x++){$b.SetPixel($x,$y,$shell)}}
    for($i=0;$i -lt 16;$i++){ $b.SetPixel($i,0,$edge); $b.SetPixel($i,15,$dark); $b.SetPixel(0,$i,$edge); $b.SetPixel(15,$i,$dark) }
    for($y=3;$y -le 12;$y++){for($x=3;$x -le 12;$x++){$b.SetPixel($x,$y,$dark)}}
    for($y=5;$y -le 10;$y++){for($x=5;$x -le 10;$x++){$b.SetPixel($x,$y,$cyan)}}
    for($x=6;$x -le 9;$x++){$b.SetPixel($x,5,$bright)}
    $b.SetPixel(7,7,$bright); $b.SetPixel(8,7,$bright); $b.SetPixel(7,8,$bright); $b.SetPixel(8,8,$bright)
    for($i=4;$i -le 11;$i++){ $b.SetPixel($i,2,$purple); $b.SetPixel($i,13,$purple) }
}

New-PixelTexture 'aether_crystal_generator_bottom.png' {
    param($b)
    for($y=0;$y -lt 16;$y++){for($x=0;$x -lt 16;$x++){$b.SetPixel($x,$y,$dark)}}
    for($i=1;$i -lt 15;$i++){ $b.SetPixel($i,1,$edge); $b.SetPixel(1,$i,$edge); $b.SetPixel($i,14,$shell); $b.SetPixel(14,$i,$shell) }
    for($y=6;$y -le 9;$y++){for($x=6;$x -le 9;$x++){$b.SetPixel($x,$y,$purple)}}
}
