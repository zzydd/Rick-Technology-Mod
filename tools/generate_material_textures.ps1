param(
    [string]$ProjectRoot = (Split-Path -Parent $PSScriptRoot)
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing

$textureDir = Join-Path $ProjectRoot 'src/main/resources/assets/rick_technology/textures/item'
New-Item -ItemType Directory -Force -Path $textureDir | Out-Null

function New-Color([int]$r,[int]$g,[int]$b,[int]$a=255) {
    return [System.Drawing.Color]::FromArgb($a,$r,$g,$b)
}

function Fill-Rect($graphics,$color,[int]$x,[int]$y,[int]$width,[int]$height) {
    $brush = [System.Drawing.SolidBrush]::new($color)
    try { $graphics.FillRectangle($brush,$x,$y,$width,$height) } finally { $brush.Dispose() }
}

function Fill-Poly($graphics,$color,[object[]]$coordinates) {
    $points = [System.Collections.Generic.List[System.Drawing.Point]]::new()
    foreach ($coordinate in $coordinates) { $points.Add([System.Drawing.Point]::new($coordinate[0],$coordinate[1])) }
    $brush = [System.Drawing.SolidBrush]::new($color)
    try { $graphics.FillPolygon($brush,$points.ToArray()) } finally { $brush.Dispose() }
}

function Save-Icon([string]$name,[scriptblock]$draw) {
    $bitmap = [System.Drawing.Bitmap]::new(16,16,[System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    try {
        $graphics = [System.Drawing.Graphics]::FromImage($bitmap)
        try {
            $graphics.Clear([System.Drawing.Color]::Transparent)
            $graphics.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::None
            $graphics.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::NearestNeighbor
            & $draw $graphics $bitmap
        } finally { $graphics.Dispose() }
        $bitmap.Save((Join-Path $textureDir ($name + '.png')),[System.Drawing.Imaging.ImageFormat]::Png)
    } finally { $bitmap.Dispose() }
}

function Save-Solid([string]$name,$color) {
    Save-Icon $name {
        param($graphics,$bitmap)
        Fill-Rect $graphics $color 0 0 16 16
    }
}

$outline = New-Color 35 29 66
$cyanDark = New-Color 35 72 183
$cyan = New-Color 43 205 239
$cyanLight = New-Color 175 250 255
$violet = New-Color 117 61 210
$violetLight = New-Color 196 113 255
$gold = New-Color 247 187 35
$goldLight = New-Color 255 235 111
$glass = New-Color 206 224 225
$glassDark = New-Color 82 99 108
$cap = New-Color 56 62 68

Save-Icon 'aether' {
    param($g,$b)
    Fill-Poly $g $outline @(@(7,0),@(10,3),@(11,8),@(9,14),@(7,16),@(4,12),@(3,6))
    Fill-Poly $g $cyanDark @(@(7,1),@(9,4),@(10,8),@(8,13),@(7,15),@(5,11),@(4,6))
    Fill-Poly $g $cyan @(@(7,2),@(8,5),@(8,11),@(6,12),@(5,7))
    Fill-Poly $g $violet @(@(3,8),@(1,9),@(1,13),@(5,15),@(6,13),@(4,10))
    Fill-Poly $g $violet @(@(11,7),@(14,8),@(15,12),@(11,14),@(9,13))
    Fill-Rect $g $cyanLight 6 3 1 6
    Fill-Rect $g $cyanLight 2 10 1 2
    Fill-Rect $g $cyanLight 12 9 1 2
}

Save-Icon 'sub_aether' {
    param($g,$b)
    Fill-Poly $g (New-Color 20 15 51) @(@(7,0),@(10,3),@(11,8),@(9,14),@(7,16),@(4,12),@(3,6))
    Fill-Poly $g (New-Color 43 35 112) @(@(7,1),@(9,4),@(10,8),@(8,13),@(7,15),@(5,11),@(4,6))
    Fill-Poly $g (New-Color 76 56 163) @(@(7,2),@(8,5),@(8,11),@(6,12),@(5,7))
    Fill-Poly $g (New-Color 54 30 120) @(@(3,8),@(1,9),@(1,13),@(5,15),@(6,13),@(4,10))
    Fill-Poly $g (New-Color 54 30 120) @(@(11,7),@(14,8),@(15,12),@(11,14),@(9,13))
    Fill-Rect $g (New-Color 132 102 222) 6 3 1 6
    Fill-Rect $g (New-Color 99 72 190) 2 10 1 2
    Fill-Rect $g (New-Color 99 72 190) 12 9 1 2
}

function Draw-Reagent($g,$liquid,$liquidLight,$band) {
    Fill-Rect $g $cap 6 1 4 2
    Fill-Rect $g $glassDark 5 3 6 2
    Fill-Poly $g $glassDark @(@(4,5),@(12,5),@(14,8),@(13,14),@(3,14),@(2,8))
    Fill-Poly $g $glass @(@(5,5),@(11,5),@(13,8),@(12,13),@(4,13),@(3,8))
    Fill-Poly $g $liquid @(@(4,8),@(12,8),@(12,13),@(4,13),@(3,9))
    Fill-Rect $g $liquidLight 5 8 2 3
    Fill-Rect $g $band 4 12 8 1
    Fill-Rect $g (New-Color 255 255 255 210) 5 5 1 3
}

Save-Icon 'blue_portal_reagent' {
    param($g,$b)
    Draw-Reagent $g (New-Color 32 120 232) (New-Color 83 218 255) (New-Color 42 72 159)
}
Save-Icon 'green_portal_reagent' {
    param($g,$b)
    Draw-Reagent $g (New-Color 58 190 50) (New-Color 150 247 80) (New-Color 38 112 44)
}
Save-Icon 'yellow_portal_reagent' {
    param($g,$b)
    Draw-Reagent $g (New-Color 241 178 20) (New-Color 255 239 76) (New-Color 167 102 12)
}

# Pure-color material sheets for the four small 3D component models.
Save-Solid 'component_metal_light' (New-Color 205 218 220)
Save-Solid 'component_metal_mid' (New-Color 111 125 132)
Save-Solid 'component_dark' (New-Color 32 40 48)
Save-Solid 'component_cyan' (New-Color 42 218 236)
Save-Solid 'component_board' (New-Color 25 82 66)
Save-Solid 'component_green' (New-Color 70 224 65)
Save-Solid 'component_purple' (New-Color 156 76 231)
Save-Solid 'component_purple_dark' (New-Color 45 22 75)

Write-Output 'Generated 13 material texture files.'
