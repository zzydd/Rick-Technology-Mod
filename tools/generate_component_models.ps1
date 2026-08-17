param(
    [string]$ProjectRoot = (Split-Path -Parent $PSScriptRoot)
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$culture = [System.Globalization.CultureInfo]::InvariantCulture
$modelDir = Join-Path $ProjectRoot 'src/main/resources/assets/rick_technology/models/item'
New-Item -ItemType Directory -Force -Path $modelDir | Out-Null

function Format-Number([double]$value) { return $value.ToString('0.######',$culture) }

function New-Model([string]$name) {
    $script:lines = [System.Collections.Generic.List[string]]::new()
    $script:vertexCount = 0
    $script:partCount = 0
    $script:lines.Add('# Rick Portal Technology - ' + $name)
    $script:lines.Add('# Small pure-color component model; all closed faces use outward winding.')
    $script:lines.Add('mtllib component_materials.mtl')
    $script:lines.Add('')
    $script:lines.Add('vt 0.0 0.0')
    $script:lines.Add('vt 1.0 0.0')
    $script:lines.Add('vt 1.0 1.0')
    $script:lines.Add('vt 0.0 1.0')
}

function Add-Vertex([double]$x,[double]$y,[double]$z) {
    $script:vertexCount++
    $script:lines.Add(('v {0} {1} {2}' -f (Format-Number $x),(Format-Number $y),(Format-Number $z)))
    return $script:vertexCount
}

function Add-Face([int[]]$indices) {
    $tokens = for($i=0;$i-lt$indices.Count;$i++){'{0}/{1}' -f $indices[$i],(($i%4)+1)}
    $script:lines.Add('f ' + ($tokens -join ' '))
}

function Add-Box([string]$name,[string]$material,[double]$x1,[double]$x2,[double]$y1,[double]$y2,[double]$z1,[double]$z2) {
    $script:partCount++
    $script:lines.Add('');$script:lines.Add('o '+$name);$script:lines.Add('usemtl '+$material);$script:lines.Add('s off')
    $v=@(
        (Add-Vertex $x1 $y1 $z1),(Add-Vertex $x2 $y1 $z1),(Add-Vertex $x2 $y2 $z1),(Add-Vertex $x1 $y2 $z1),
        (Add-Vertex $x1 $y1 $z2),(Add-Vertex $x2 $y1 $z2),(Add-Vertex $x2 $y2 $z2),(Add-Vertex $x1 $y2 $z2)
    )
    Add-Face @($v[3],$v[2],$v[1],$v[0]);Add-Face @($v[4],$v[5],$v[6],$v[7])
    Add-Face @($v[1],$v[5],$v[4],$v[0]);Add-Face @($v[2],$v[6],$v[5],$v[1])
    Add-Face @($v[3],$v[7],$v[6],$v[2]);Add-Face @($v[0],$v[4],$v[7],$v[3])
}

function Save-Model([string]$name) {
    $path=Join-Path $modelDir ($name+'.obj')
    [IO.File]::WriteAllLines($path,$script:lines,[Text.UTF8Encoding]::new($false))
    Write-Output "$name parts=$script:partCount vertices=$script:vertexCount faces=$(($script:lines|Where-Object{$_ -like 'f *'}).Count)"
}

# Energy converter: dark power cube with a bright green heart and silver corner armor.
New-Model 'energy_converter'
Add-Box 'converter_body' 'dark' 0.20 0.80 0.20 0.80 0.20 0.80
Add-Box 'converter_core' 'green' 0.31 0.69 0.31 0.69 0.12 0.88
foreach($x in @(@(0.10,0.27),@(0.73,0.90))){foreach($y in @(@(0.10,0.27),@(0.73,0.90))){foreach($z in @(@(0.10,0.27),@(0.73,0.90))){Add-Box "corner_$($script:partCount)" 'metal_light' $x[0] $x[1] $y[0] $y[1] $z[0] $z[1]}}}
Save-Model 'energy_converter'

# Quantum locator chip: thin board, central locator crystal and exposed silver contacts.
New-Model 'quantum_locator_chip'
Add-Box 'locator_board' 'board' 0.10 0.90 0.10 0.90 0.42 0.58
Add-Box 'locator_core' 'cyan' 0.35 0.65 0.35 0.65 0.58 0.73
Add-Box 'locator_trace_x' 'purple' 0.18 0.82 0.47 0.53 0.585 0.61
Add-Box 'locator_trace_y' 'purple' 0.47 0.53 0.18 0.82 0.585 0.61
foreach($p in @(@(0.02,0.15,0.18,0.30),@(0.02,0.15,0.41,0.53),@(0.02,0.15,0.70,0.82),@(0.85,0.98,0.18,0.30),@(0.85,0.98,0.41,0.53),@(0.85,0.98,0.70,0.82))){Add-Box "contact_$($script:partCount)" 'metal_light' $p[0] $p[1] $p[2] $p[3] 0.44 0.56}
Save-Model 'quantum_locator_chip'

# Subspace stabilizer: silver cage holding a purple spatial mass.
New-Model 'space_stabilizer'
Add-Box 'stabilizer_core' 'purple' 0.31 0.69 0.31 0.69 0.31 0.69
foreach($x in @(@(0.12,0.25),@(0.75,0.88))){foreach($y in @(@(0.12,0.25),@(0.75,0.88))){Add-Box "post_$($script:partCount)" 'metal_light' $x[0] $x[1] $y[0] $y[1] 0.12 0.88}}
Add-Box 'frame_bottom_x' 'metal_mid' 0.12 0.88 0.12 0.25 0.12 0.25
Add-Box 'frame_top_x' 'metal_mid' 0.12 0.88 0.75 0.88 0.75 0.88
Add-Box 'frame_left_y' 'metal_mid' 0.12 0.25 0.25 0.75 0.75 0.88
Add-Box 'frame_right_y' 'metal_mid' 0.75 0.88 0.25 0.75 0.12 0.25
Save-Model 'space_stabilizer'

# Portal core: compact deep-purple shell, silver braces and a bright green center.
New-Model 'portal_core'
Add-Box 'portal_core_energy' 'green' 0.32 0.68 0.32 0.68 0.32 0.68
Add-Box 'core_ring_top' 'purple_dark' 0.22 0.78 0.70 0.86 0.22 0.78
Add-Box 'core_ring_bottom' 'purple_dark' 0.22 0.78 0.14 0.30 0.22 0.78
Add-Box 'core_ring_left' 'purple_dark' 0.14 0.30 0.30 0.70 0.22 0.78
Add-Box 'core_ring_right' 'purple_dark' 0.70 0.86 0.30 0.70 0.22 0.78
Add-Box 'brace_x' 'metal_light' 0.08 0.92 0.46 0.54 0.44 0.56
Add-Box 'brace_y' 'metal_light' 0.46 0.54 0.08 0.92 0.44 0.56
Add-Box 'rear_plate' 'metal_mid' 0.24 0.76 0.24 0.76 0.18 0.26
Save-Model 'portal_core'
