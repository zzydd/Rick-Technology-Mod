param(
    [string]$ProjectRoot = (Split-Path -Parent $PSScriptRoot)
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$culture = [System.Globalization.CultureInfo]::InvariantCulture
$modelDir = Join-Path $ProjectRoot 'src/main/resources/assets/rick_technology/models/item'
$textureDir = Join-Path $ProjectRoot 'src/main/resources/assets/rick_technology/textures/item'
New-Item -ItemType Directory -Force -Path $modelDir, $textureDir | Out-Null

$lines = [System.Collections.Generic.List[string]]::new()
$vertices = [System.Collections.Generic.List[double[]]]::new()
$lines.Add('# Rick Portal Technology - Evil Morty Portal Gun')
$lines.Add('# Reference-driven low-poly model. Front/emitter is negative X; grip is positive X.')
$lines.Add('mtllib evil_morty_portal_gun.mtl')
$lines.Add('')
$lines.Add('vt 0.0 0.0')
$lines.Add('vt 1.0 0.0')
$lines.Add('vt 1.0 1.0')
$lines.Add('vt 0.0 1.0')
$lines.Add('')

function Format-Number([double]$value) {
    return $value.ToString('0.######', $culture)
}

function Add-Vertex([double]$x, [double]$y, [double]$z) {
    $vertices.Add(@($x, $y, $z))
    $lines.Add(('v {0} {1} {2}' -f (Format-Number $x), (Format-Number $y), (Format-Number $z)))
    return $vertices.Count
}

function Add-Face([int[]]$indices) {
    $tokens = for ($i = 0; $i -lt $indices.Count; $i++) {
        '{0}/{1}' -f $indices[$i], (($i % 4) + 1)
    }
    $lines.Add('f ' + ($tokens -join ' '))
}

function Begin-Part([string]$name, [string]$material) {
    $lines.Add('')
    $lines.Add('o ' + $name)
    $lines.Add('usemtl ' + $material)
    $lines.Add('s off')
}

function Add-Box([string]$name, [string]$material, [double]$x1, [double]$x2, [double]$y1, [double]$y2, [double]$z1, [double]$z2) {
    Begin-Part $name $material
    $v = @(
        (Add-Vertex $x1 $y1 $z1), (Add-Vertex $x2 $y1 $z1),
        (Add-Vertex $x2 $y2 $z1), (Add-Vertex $x1 $y2 $z1),
        (Add-Vertex $x1 $y1 $z2), (Add-Vertex $x2 $y1 $z2),
        (Add-Vertex $x2 $y2 $z2), (Add-Vertex $x1 $y2 $z2)
    )
    Add-Face @($v[3],$v[2],$v[1],$v[0]); Add-Face @($v[4],$v[5],$v[6],$v[7])
    Add-Face @($v[1],$v[5],$v[4],$v[0]); Add-Face @($v[2],$v[6],$v[5],$v[1])
    Add-Face @($v[3],$v[7],$v[6],$v[2]); Add-Face @($v[0],$v[4],$v[7],$v[3])
}

function Add-FrustumX(
    [string]$name, [string]$material,
    [double]$x1, [double]$y1Min, [double]$y1Max, [double]$z1Min, [double]$z1Max,
    [double]$x2, [double]$y2Min, [double]$y2Max, [double]$z2Min, [double]$z2Max
) {
    Begin-Part $name $material
    $v = @(
        (Add-Vertex $x1 $y1Min $z1Min), (Add-Vertex $x1 $y1Max $z1Min),
        (Add-Vertex $x1 $y1Max $z1Max), (Add-Vertex $x1 $y1Min $z1Max),
        (Add-Vertex $x2 $y2Min $z2Min), (Add-Vertex $x2 $y2Max $z2Min),
        (Add-Vertex $x2 $y2Max $z2Max), (Add-Vertex $x2 $y2Min $z2Max)
    )
    Add-Face @($v[3],$v[2],$v[1],$v[0]); Add-Face @($v[4],$v[5],$v[6],$v[7])
    Add-Face @($v[1],$v[5],$v[4],$v[0]); Add-Face @($v[2],$v[6],$v[5],$v[1])
    Add-Face @($v[3],$v[7],$v[6],$v[2]); Add-Face @($v[0],$v[4],$v[7],$v[3])
}

function Add-PrismZ([string]$name, [string]$material, [object[]]$points, [double]$z1, [double]$z2) {
    Begin-Part $name $material
    $signedArea = 0.0
    for ($i = 0; $i -lt $points.Count; $i++) {
        $j = ($i + 1) % $points.Count
        $signedArea += $points[$i][0] * $points[$j][1] - $points[$j][0] * $points[$i][1]
    }
    if ($signedArea -lt 0.0) {
        $reversed = @()
        for ($i = $points.Count - 1; $i -ge 0; $i--) { $reversed += ,$points[$i] }
        $points = $reversed
    }
    $front = @(); $back = @()
    foreach ($point in $points) { $front += Add-Vertex $point[0] $point[1] $z1 }
    foreach ($point in $points) { $back += Add-Vertex $point[0] $point[1] $z2 }
    for ($i = 0; $i -lt $points.Count; $i++) {
        $j = ($i + 1) % $points.Count
        Add-Face @($front[$i], $front[$j], $back[$j], $back[$i])
    }
    for ($i = 1; $i -lt $points.Count - 1; $i++) {
        Add-Face @($front[0], $front[$i + 1], $front[$i])
        Add-Face @($back[0], $back[$i], $back[$i + 1])
    }
}

function Add-CylinderBetween(
    [string]$name, [string]$material,
    [double[]]$start, [double[]]$end, [double]$radius, [int]$segments
) {
    Begin-Part $name $material
    $axis = @(($end[0] - $start[0]), ($end[1] - $start[1]), ($end[2] - $start[2]))
    $length = [Math]::Sqrt($axis[0] * $axis[0] + $axis[1] * $axis[1] + $axis[2] * $axis[2])
    $n = @(($axis[0] / $length), ($axis[1] / $length), ($axis[2] / $length))
    $helper = if ([Math]::Abs($n[2]) -lt 0.9) { @(0.0,0.0,1.0) } else { @(0.0,1.0,0.0) }
    $u = @(
        ($n[1] * $helper[2] - $n[2] * $helper[1]),
        ($n[2] * $helper[0] - $n[0] * $helper[2]),
        ($n[0] * $helper[1] - $n[1] * $helper[0])
    )
    $uLength = [Math]::Sqrt($u[0] * $u[0] + $u[1] * $u[1] + $u[2] * $u[2])
    $u = @(($u[0] / $uLength), ($u[1] / $uLength), ($u[2] / $uLength))
    $vAxis = @(
        ($n[1] * $u[2] - $n[2] * $u[1]),
        ($n[2] * $u[0] - $n[0] * $u[2]),
        ($n[0] * $u[1] - $n[1] * $u[0])
    )
    $ringA = @(); $ringB = @()
    for ($i = 0; $i -lt $segments; $i++) {
        $angle = 2.0 * [Math]::PI * $i / $segments
        $c = [Math]::Cos($angle); $s = [Math]::Sin($angle)
        $offset = @(
            ($radius * ($u[0] * $c + $vAxis[0] * $s)),
            ($radius * ($u[1] * $c + $vAxis[1] * $s)),
            ($radius * ($u[2] * $c + $vAxis[2] * $s))
        )
        $ringA += Add-Vertex ($start[0] + $offset[0]) ($start[1] + $offset[1]) ($start[2] + $offset[2])
        $ringB += Add-Vertex ($end[0] + $offset[0]) ($end[1] + $offset[1]) ($end[2] + $offset[2])
    }
    $centerA = Add-Vertex $start[0] $start[1] $start[2]
    $centerB = Add-Vertex $end[0] $end[1] $end[2]
    for ($i = 0; $i -lt $segments; $i++) {
        $j = ($i + 1) % $segments
        Add-Face @($ringA[$i],$ringA[$j],$ringB[$j],$ringB[$i])
        Add-Face @($centerA,$ringA[$j],$ringA[$i])
        Add-Face @($centerB,$ringB[$i],$ringB[$j])
    }
}

function Add-SphereX([string]$name, [string]$material, [double]$cx, [double]$cy, [double]$cz, [double]$radius, [int]$segments, [int]$rings) {
    Begin-Part $name $material
    $leftPole = Add-Vertex ($cx - $radius) $cy $cz
    $ringVertices = @()
    for ($r = 1; $r -lt $rings; $r++) {
        $phi = -0.5 * [Math]::PI + [Math]::PI * $r / $rings
        $x = $cx + $radius * [Math]::Sin($phi)
        $circleRadius = $radius * [Math]::Cos($phi)
        $current = @()
        for ($i = 0; $i -lt $segments; $i++) {
            $angle = 2.0 * [Math]::PI * $i / $segments
            $current += Add-Vertex $x ($cy + $circleRadius * [Math]::Cos($angle)) ($cz + $circleRadius * [Math]::Sin($angle))
        }
        $ringVertices += ,$current
    }
    $rightPole = Add-Vertex ($cx + $radius) $cy $cz
    for ($i = 0; $i -lt $segments; $i++) {
        $j = ($i+1)%$segments
        Add-Face @($leftPole,$ringVertices[0][$j],$ringVertices[0][$i])
        for ($r = 0; $r -lt $ringVertices.Count-1; $r++) {
            Add-Face @($ringVertices[$r][$j],$ringVertices[$r+1][$j],$ringVertices[$r+1][$i],$ringVertices[$r][$i])
        }
        $last = $ringVertices.Count-1
        Add-Face @($rightPole,$ringVertices[$last][$i],$ringVertices[$last][$j])
    }
}

# Wide tapered golden muzzle housing and its deep brown recess.
Add-FrustumX 'muzzle_housing' 'gold' -0.60 0.22 0.84 0.12 0.88 0.14 0.29 0.77 0.18 0.82
Add-Box 'muzzle_recess' 'recess' -0.635 -0.602 0.31 0.75 0.22 0.78
Add-Box 'muzzle_border_bottom' 'gold_light' -0.66 -0.638 0.22 0.31 0.12 0.88
Add-Box 'muzzle_border_top' 'gold_light' -0.66 -0.638 0.75 0.84 0.12 0.88
Add-Box 'muzzle_border_left' 'gold_light' -0.66 -0.638 0.31 0.75 0.12 0.22
Add-Box 'muzzle_border_right' 'gold_light' -0.66 -0.638 0.31 0.75 0.78 0.88

# Central lamp emitter, with a short red-brown stem and faceted yellow globe.
Add-CylinderBetween -name 'emitter_socket' -material 'dark' -start ([double[]]@(-0.78,0.53,0.50)) -end ([double[]]@(-0.60,0.53,0.50)) -radius 0.105 -segments 10
Add-CylinderBetween -name 'emitter_stem' -material 'emitter_red' -start ([double[]]@(-0.87,0.53,0.50)) -end ([double[]]@(-0.69,0.53,0.50)) -radius 0.080 -segments 10
Add-SphereX 'emitter_globe' 'yellow_glow' -0.94 0.53 0.50 0.19 12 6
Add-SphereX 'emitter_highlight' 'yellow_light' -1.065 0.585 0.455 0.045 8 4

# Long, clean rear body and raised twin rails.
Add-PrismZ 'rear_body' 'gold' @(@(0.02,0.31),@(1.48,0.34),@(1.52,0.62),@(0.08,0.73)) 0.28 0.72
Add-PrismZ 'upper_rail' 'gold_light' @(@(0.10,0.69),@(1.33,0.74),@(1.37,0.87),@(0.18,0.82)) 0.34 0.66
Add-PrismZ 'lower_spine' 'gold_dark' @(@(0.20,0.29),@(1.43,0.31),@(1.34,0.40),@(0.14,0.41)) 0.36 0.64
Add-PrismZ 'rear_fin_left' 'gold_dark' @(@(1.15,0.61),@(1.50,0.70),@(1.48,0.82),@(1.14,0.74)) 0.23 0.33
Add-PrismZ 'rear_fin_right' 'gold_dark' @(@(1.15,0.61),@(1.50,0.70),@(1.48,0.82),@(1.14,0.74)) 0.67 0.77

# Short angled grip and trigger, matching the compact animation silhouette.
Add-PrismZ 'grip' 'grip_gold' @(@(0.82,0.38),@(1.09,0.37),@(1.23,-0.02),@(0.94,0.01)) 0.33 0.67
Add-PrismZ 'grip_heel' 'gold_light' @(@(0.93,0.05),@(1.22,0.02),@(1.24,-0.08),@(0.96,-0.08)) 0.31 0.69
Add-PrismZ 'trigger' 'dark' @(@(0.67,0.36),@(0.82,0.36),@(0.84,0.20),@(0.75,0.17)) 0.43 0.57

# Blue circular status lamps on both sides, inset into dark bezels.
Add-CylinderBetween -name 'left_lamp_bezel' -material 'dark' -start ([double[]]@(-0.07,0.54,0.105)) -end ([double[]]@(-0.07,0.54,0.205)) -radius 0.145 -segments 12
Add-CylinderBetween -name 'left_lamp_ring' -material 'metal' -start ([double[]]@(-0.07,0.54,0.092)) -end ([double[]]@(-0.07,0.54,0.112)) -radius 0.108 -segments 12
Add-CylinderBetween -name 'left_lamp' -material 'blue_light' -start ([double[]]@(-0.07,0.54,0.080)) -end ([double[]]@(-0.07,0.54,0.096)) -radius 0.075 -segments 12
Add-CylinderBetween -name 'right_lamp_bezel' -material 'dark' -start ([double[]]@(-0.07,0.54,0.795)) -end ([double[]]@(-0.07,0.54,0.895)) -radius 0.145 -segments 12
Add-CylinderBetween -name 'right_lamp_ring' -material 'metal' -start ([double[]]@(-0.07,0.54,0.888)) -end ([double[]]@(-0.07,0.54,0.908)) -radius 0.108 -segments 12
Add-CylinderBetween -name 'right_lamp' -material 'blue_light' -start ([double[]]@(-0.07,0.54,0.904)) -end ([double[]]@(-0.07,0.54,0.920)) -radius 0.075 -segments 12

# Back-leaning orange energy vial, seated in a golden support and capped with metal rings.
Add-PrismZ 'vial_support' 'gold_dark' @(@(0.18,0.72),@(0.51,0.72),@(0.56,0.91),@(0.28,0.96)) 0.35 0.65
$vialStart = @(0.29,0.83,0.50); $vialEnd = @(0.49,1.27,0.50)
Add-CylinderBetween -name 'vial_socket' -material 'metal' -start ([double[]]@(0.255,0.755,0.50)) -end ([double[]]@(0.32,0.90,0.50)) -radius 0.155 -segments 12
Add-CylinderBetween -name 'energy_vial' -material 'orange_energy' -start ([double[]]$vialStart) -end ([double[]]$vialEnd) -radius 0.125 -segments 12
Add-CylinderBetween -name 'energy_core' -material 'yellow_glow' -start ([double[]]@(0.32,0.90,0.50)) -end ([double[]]@(0.46,1.21,0.50)) -radius 0.052 -segments 10
Add-CylinderBetween -name 'vial_top_cap' -material 'metal' -start ([double[]]@(0.455,1.19,0.50)) -end ([double[]]@(0.515,1.33,0.50)) -radius 0.155 -segments 12
Add-CylinderBetween -name 'vial_top_ring' -material 'dark' -start ([double[]]@(0.49,1.265,0.50)) -end ([double[]]@(0.525,1.34,0.50)) -radius 0.175 -segments 12

$objPath = Join-Path $modelDir 'evil_morty_portal_gun.obj'
[System.IO.File]::WriteAllLines($objPath, $lines, [System.Text.UTF8Encoding]::new($false))

$colors = [ordered]@{
    'evil_morty_gold.png' = @(222,164,26,255)
    'evil_morty_gold_light.png' = @(255,218,70,255)
    'evil_morty_gold_dark.png' = @(158,99,13,255)
    'evil_morty_recess.png' = @(69,43,27,255)
    'evil_morty_dark.png' = @(46,46,39,255)
    'evil_morty_grip.png' = @(240,191,47,255)
    'evil_morty_metal.png' = @(151,151,112,255)
    'evil_morty_blue.png' = @(52,194,247,255)
    'evil_morty_orange_energy.png' = @(255,143,19,150)
    'evil_morty_yellow_glow.png' = @(255,225,54,215)
    'evil_morty_yellow_light.png' = @(255,250,154,235)
    'evil_morty_emitter_red.png' = @(145,51,20,255)
}
Add-Type -AssemblyName System.Drawing
foreach ($entry in $colors.GetEnumerator()) {
    $bitmap = [System.Drawing.Bitmap]::new(64,64,[System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    try {
        $color = [System.Drawing.Color]::FromArgb($entry.Value[3],$entry.Value[0],$entry.Value[1],$entry.Value[2])
        $graphics = [System.Drawing.Graphics]::FromImage($bitmap)
        try { $graphics.Clear($color) } finally { $graphics.Dispose() }
        $bitmap.Save((Join-Path $textureDir $entry.Key), [System.Drawing.Imaging.ImageFormat]::Png)
    } finally { $bitmap.Dispose() }
}

Write-Output "Generated $objPath"
Write-Output "Vertices: $($vertices.Count)"
Write-Output "Parts: $(($lines | Where-Object { $_ -like 'o *' }).Count)"
Write-Output "Faces: $(($lines | Where-Object { $_ -like 'f *' }).Count)"
Write-Output "Textures: $($colors.Count)"
