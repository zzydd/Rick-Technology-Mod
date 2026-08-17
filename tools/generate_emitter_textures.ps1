param(
    [string]$ProjectRoot = (Split-Path -Parent $PSScriptRoot)
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing

$textureDir = Join-Path $ProjectRoot 'src/main/resources/assets/rick_technology/textures/block'
New-Item -ItemType Directory -Force -Path $textureDir | Out-Null

function New-Color([int]$r,[int]$g,[int]$b,[int]$a=255) {
    return [System.Drawing.Color]::FromArgb($a,$r,$g,$b)
}

function Save-Texture([string]$name,[scriptblock]$draw) {
    $bitmap = [System.Drawing.Bitmap]::new(16,16,[System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    try {
        $graphics = [System.Drawing.Graphics]::FromImage($bitmap)
        try {
            $graphics.Clear((New-Color 45 22 75))
            & $draw $graphics
        } finally { $graphics.Dispose() }
        $bitmap.Save((Join-Path $textureDir ($name + '.png')),[System.Drawing.Imaging.ImageFormat]::Png)
    } finally { $bitmap.Dispose() }
}

function Fill($graphics,$color,[int]$x,[int]$y,[int]$width,[int]$height) {
    $brush = [System.Drawing.SolidBrush]::new($color)
    try { $graphics.FillRectangle($brush,$x,$y,$width,$height) } finally { $brush.Dispose() }
}

$dark = New-Color 24 13 38
$mid = New-Color 70 34 112
$green = New-Color 70 224 65
$greenDark = New-Color 30 112 45
$metal = New-Color 116 125 132

Save-Texture 'sub_aether_emitter_side' {
    param($g)
    Fill $g $dark 0 0 16 2; Fill $g $dark 0 14 16 2
    Fill $g $mid 1 3 2 10; Fill $g $mid 13 3 2 10
    Fill $g $metal 4 4 8 1; Fill $g $metal 4 11 8 1
    Fill $g $greenDark 5 6 6 4; Fill $g $green 6 7 4 2
}

Save-Texture 'sub_aether_emitter_top' {
    param($g)
    Fill $g $dark 0 0 16 2; Fill $g $dark 0 14 16 2; Fill $g $dark 0 2 2 12; Fill $g $dark 14 2 2 12
    Fill $g $mid 3 3 10 10; Fill $g $greenDark 5 5 6 6; Fill $g $green 7 4 2 8; Fill $g $green 4 7 8 2
}

Save-Texture 'sub_aether_emitter_bottom' {
    param($g)
    Fill $g $dark 0 0 16 2; Fill $g $dark 0 14 16 2; Fill $g $dark 0 2 2 12; Fill $g $dark 14 2 2 12
    Fill $g $metal 4 4 8 8; Fill $g $dark 6 6 4 4
}

Write-Output 'Generated 3 sub-aether emitter textures.'
