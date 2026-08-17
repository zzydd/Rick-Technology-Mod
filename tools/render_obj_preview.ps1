param(
    [Parameter(Mandatory = $true)][string]$ObjPath,
    [Parameter(Mandatory = $true)][string]$OutputPath,
    [double]$Yaw = -18,
    [double]$Pitch = 10,
    [int]$Width = 1000,
    [int]$Height = 700,
    [switch]$CullBackfaces
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing

$palette = @{
    gold = @(222,164,26,255); gold_light = @(255,218,70,255); gold_dark = @(158,99,13,255)
    recess = @(69,43,27,255); dark = @(46,46,39,255); grip_gold = @(240,191,47,255)
    metal = @(151,151,112,255); blue_light = @(52,194,247,255); orange_energy = @(255,143,19,150)
    yellow_glow = @(255,225,54,215); yellow_light = @(255,250,154,235); emitter_red = @(145,51,20,255)
    shell = @(244,247,241,255); grip = @(111,121,124,255); red = @(238,57,42,255)
    core_green = @(64,239,54,150); core_light = @(211,254,105,215)
    metal_light = @(205,218,220,255); metal_mid = @(111,125,132,255)
    cyan = @(42,218,236,255); board = @(25,82,66,255)
    green = @(70,224,65,255); purple = @(156,76,231,255); purple_dark = @(45,22,75,255)
}
$vertices = [System.Collections.Generic.List[double[]]]::new()
$faces = [System.Collections.Generic.List[object]]::new()
$material = 'gold'
foreach ($line in [System.IO.File]::ReadLines((Resolve-Path $ObjPath))) {
    if ($line.StartsWith('v ')) {
        $p = $line.Split(' ', [System.StringSplitOptions]::RemoveEmptyEntries)
        $vertices.Add(@([double]::Parse($p[1],[Globalization.CultureInfo]::InvariantCulture),[double]::Parse($p[2],[Globalization.CultureInfo]::InvariantCulture),[double]::Parse($p[3],[Globalization.CultureInfo]::InvariantCulture)))
    } elseif ($line.StartsWith('usemtl ')) {
        $material = $line.Substring(7).Trim()
    } elseif ($line.StartsWith('f ')) {
        $indices = $line.Substring(2).Split(' ',[System.StringSplitOptions]::RemoveEmptyEntries) | ForEach-Object { [int]($_.Split('/')[0]) - 1 }
        $faces.Add([pscustomobject]@{ Indices = [int[]]$indices; Material = $material })
    }
}

$minX = ($vertices | ForEach-Object { $_[0] } | Measure-Object -Minimum).Minimum
$maxX = ($vertices | ForEach-Object { $_[0] } | Measure-Object -Maximum).Maximum
$minY = ($vertices | ForEach-Object { $_[1] } | Measure-Object -Minimum).Minimum
$maxY = ($vertices | ForEach-Object { $_[1] } | Measure-Object -Maximum).Maximum
$minZ = ($vertices | ForEach-Object { $_[2] } | Measure-Object -Minimum).Minimum
$maxZ = ($vertices | ForEach-Object { $_[2] } | Measure-Object -Maximum).Maximum
$center = @((($minX + $maxX) / 2.0),(($minY + $maxY) / 2.0),(($minZ + $maxZ) / 2.0))
$yawRad = $Yaw * [Math]::PI / 180.0
$pitchRad = $Pitch * [Math]::PI / 180.0
$cy=[Math]::Cos($yawRad); $sy=[Math]::Sin($yawRad); $cp=[Math]::Cos($pitchRad); $sp=[Math]::Sin($pitchRad)
$transformed = foreach ($vertex in $vertices) {
    $x = $vertex[0] - $center[0]; $y = $vertex[1] - $center[1]; $z = $vertex[2] - $center[2]
    $rx = $x * $cy + $z * $sy; $rz = -$x * $sy + $z * $cy
    $ry = $y * $cp - $rz * $sp; $depth = $y * $sp + $rz * $cp
    ,@($rx,$ry,$depth)
}
$spanX = (($transformed | ForEach-Object { $_[0] } | Measure-Object -Maximum).Maximum - ($transformed | ForEach-Object { $_[0] } | Measure-Object -Minimum).Minimum)
$spanY = (($transformed | ForEach-Object { $_[1] } | Measure-Object -Maximum).Maximum - ($transformed | ForEach-Object { $_[1] } | Measure-Object -Minimum).Minimum)
$scale = [Math]::Min(($Width-100)/$spanX,($Height-100)/$spanY)

$drawFaces = foreach ($face in $faces) {
    $points3 = @($face.Indices | ForEach-Object { ,$transformed[$_] })
    $depth = 0.0
    foreach ($point3 in $points3) { $depth += $point3[2] }
    $depth /= $points3.Count
    $a=$points3[0]; $b=$points3[1]; $c=$points3[2]
    $ux = $b[0] - $a[0]; $uy = $b[1] - $a[1]; $uz = $b[2] - $a[2]
    $vx = $c[0] - $a[0]; $vy = $c[1] - $a[1]; $vz = $c[2] - $a[2]
    $nz = $ux * $vy - $uy * $vx
    $normalLength = [Math]::Sqrt(($uy * $vz - $uz * $vy) * ($uy * $vz - $uz * $vy) + ($uz * $vx - $ux * $vz) * ($uz * $vx - $ux * $vz) + $nz * $nz)
    $light = if($normalLength -gt 0){0.64 + 0.36 * [Math]::Abs($nz / $normalLength)}else{0.75}
    [pscustomobject]@{ Points=$points3; Depth=$depth; Material=$face.Material; Light=$light; NormalZ=$nz }
}
$drawFaces = $drawFaces | Sort-Object Depth

$bitmap=[System.Drawing.Bitmap]::new($Width,$Height,[System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
$graphics=[System.Drawing.Graphics]::FromImage($bitmap)
try {
    $graphics.Clear([System.Drawing.Color]::FromArgb(255,30,34,38))
    $graphics.SmoothingMode=[System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    foreach($face in $drawFaces){
        if ($CullBackfaces -and $face.NormalZ -le 0.0) { continue }
        $raw = if($palette.ContainsKey($face.Material)){$palette[$face.Material]}else{@(200,0,200,255)}
        $color=[System.Drawing.Color]::FromArgb($raw[3],[Math]::Min(255,[int]($raw[0]*$face.Light)),[Math]::Min(255,[int]($raw[1]*$face.Light)),[Math]::Min(255,[int]($raw[2]*$face.Light)))
        $brush=[System.Drawing.SolidBrush]::new($color)
        $pen=[System.Drawing.Pen]::new([System.Drawing.Color]::FromArgb(90,15,15,15),1)
        try {
            $points = [System.Collections.Generic.List[System.Drawing.PointF]]::new()
            foreach ($point3 in $face.Points) {
                $points.Add([System.Drawing.PointF]::new([float]($Width / 2 + $point3[0] * $scale),[float]($Height / 2 - $point3[1] * $scale)))
            }
            $pointArray = $points.ToArray()
            $graphics.FillPolygon($brush,$pointArray)
            $graphics.DrawPolygon($pen,$pointArray)
        } finally { $brush.Dispose(); $pen.Dispose() }
    }
    $font=[System.Drawing.Font]::new('Segoe UI',13)
    $graphics.DrawString("Yaw $Yaw / Pitch $Pitch",$font,[System.Drawing.Brushes]::White,12,12)
    $font.Dispose()
    $directory=Split-Path -Parent $OutputPath
    if($directory){New-Item -ItemType Directory -Force -Path $directory | Out-Null}
    $bitmap.Save($OutputPath,[System.Drawing.Imaging.ImageFormat]::Png)
} finally { $graphics.Dispose(); $bitmap.Dispose() }
