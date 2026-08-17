Add-Type -AssemblyName System.Drawing

$root = Join-Path $PSScriptRoot '..\src\main\resources\assets\rick_technology\textures'
$blockDir = Join-Path $root 'block'
$itemDir = Join-Path $root 'item'
New-Item -ItemType Directory -Force -Path $blockDir, $itemDir | Out-Null

function C([string]$hex) { [System.Drawing.ColorTranslator]::FromHtml($hex) }
function Canvas { [System.Drawing.Bitmap]::new(16,16,[System.Drawing.Imaging.PixelFormat]::Format32bppArgb) }
function P($b,[int]$x,[int]$y,$c) { if($x-ge 0-and$x-lt 16-and$y-ge 0-and$y-lt 16){$b.SetPixel($x,$y,$c)} }
function Save($b,[string]$p){$b.Save($p,[System.Drawing.Imaging.ImageFormat]::Png);$b.Dispose()}

$stone = @('#171A1E','#202429','#292D32','#33373C','#3D4247')
function New-Ore([string]$name,[string[]]$pal){
  $b=Canvas
  for($y=0;$y-lt 16;$y++){for($x=0;$x-lt 16;$x++){
    $i=(($x*7+$y*11+[math]::Floor($x/3)+[math]::Floor($y/4))%$stone.Count);P $b $x $y (C $stone[$i])
  }}
  $veins=@(@(2,3),@(3,3),@(3,4),@(11,2),@(12,2),@(11,3),@(7,6),@(8,6),@(7,7),@(4,9),@(5,9),@(4,10),@(10,11),@(11,11),@(10,12),@(13,7))
  for($i=0;$i-lt$veins.Count;$i++){$q=$veins[$i];$col=C $pal[$i%$pal.Count];P $b $q[0] $q[1] $col;if(($i%3)-eq 0){P $b ($q[0]+1) $q[1] (C $pal[$pal.Count-1])}}
  Save $b (Join-Path $blockDir "$name.png")
}

function New-Raw([string]$name,[string[]]$pal){
  $b=Canvas;$outline=C '#10141A';$rock=C '#353A40';$rock2=C '#555B61'
  $rows=@(@(6,1,4),@(4,2,8),@(3,3,10),@(2,5,12),@(1,7,14),@(2,10,12),@(4,12,8),@(6,14,4))
  foreach($r in $rows){for($y=$r[1];$y-lt [math]::Min(16,$r[1]+2);$y++){for($x=$r[0];$x-lt$r[0]+$r[2];$x++){P $b $x $y $rock}}}
  foreach($p in @(@(4,4),@(5,4),@(9,3),@(10,4),@(3,8),@(4,9),@(7,7),@(8,7),@(8,8),@(11,9),@(6,12),@(10,12))){P $b $p[0] $p[1] (C $pal[1]);P $b ($p[0]+1) $p[1] (C $pal[2])}
  foreach($p in @(@(5,3),@(8,6),@(4,8),@(11,8),@(7,11))){P $b $p[0] $p[1] (C $pal[3])}
  for($x=4;$x-le11;$x++){if($b.GetPixel($x,2).A-ne0){P $b $x 2 $rock2}}
  Save $b (Join-Path $itemDir "$name.png")
}

function New-Cluster([string]$name,[string[]]$pal){
  $b=Canvas;$edge=C $pal[0];$dark=C $pal[1];$mid=C $pal[2];$hi=C $pal[3]
  $crystals=@(@(6,1,4,11),@(2,7,3,6),@(11,6,3,7),@(5,9,3,5),@(9,10,2,4))
  foreach($r in $crystals){$x0=$r[0];$y0=$r[1];$w=$r[2];$h=$r[3]
    for($y=$y0;$y-lt[math]::Min(16,$y0+$h);$y++){for($x=$x0;$x-lt[math]::Min(16,$x0+$w);$x++){
      $col=$mid;if($x-eq$x0-or$x-eq$x0+$w-1-or$y-eq$y0+$h-1){$col=$edge};if($x-eq$x0+1){$col=$dark};P $b $x $y $col
    }};P $b ($x0+1) $y0 $hi
  }
  foreach($p in @(@(3,8),@(7,3),@(12,8),@(7,11),@(10,11))){P $b $p[0] $p[1] $hi}
  Save $b (Join-Path $itemDir "$name.png")
}

function New-CubeFace([string]$name,[string[]]$pal){
  $b=Canvas;$edge=C $pal[0];$dark=C $pal[1];$mid=C $pal[2];$hi=C $pal[3]
  for($y=0;$y-lt16;$y++){for($x=0;$x-lt16;$x++){
    $col=$mid;if($x-eq0-or$y-eq0-or$x-eq15-or$y-eq15){$col=$edge}elseif($x-ge11-or$y-ge11){$col=$dark};P $b $x $y $col
  }}
  foreach($p in @(@(3,3),@(4,3),@(3,4),@(7,5),@(8,5),@(7,6),@(5,9),@(10,9))){P $b $p[0] $p[1] $hi}
  Save $b (Join-Path $itemDir "$name.png")
}

function New-EmitterTextures {
  $side=Canvas;$bottom=Canvas;$top=Canvas
  for($y=0;$y-lt16;$y++){for($x=0;$x-lt16;$x++){P $side $x $y (C '#21172D');P $bottom $x $y (C '#16131B');P $top $x $y (C '#24152F')}}
  for($x=1;$x-lt15;$x++){P $side $x 1 (C '#54316D');P $side $x 14 (C '#0D0B11')}
  for($y=4;$y-le11;$y++){for($x=3;$x-le12;$x++){P $side $x $y (C '#342044')}}
  for($x=4;$x-le11;$x++){P $side $x 7 (C '#D55CFF');P $side $x 8 (C '#6AF5FF')}
  for($i=2;$i-le13;$i++){P $top $i 2 (C '#55306F');P $top $i 13 (C '#55306F');P $top 2 $i (C '#55306F');P $top 13 $i (C '#55306F')}
  foreach($p in @(@(7,5),@(8,5),@(6,6),@(9,6),@(5,7),@(10,7),@(6,9),@(9,9),@(7,10),@(8,10))){P $top $p[0] $p[1] (C '#CB56FF')}
  foreach($p in @(@(7,7),@(8,7),@(7,8),@(8,8))){P $top $p[0] $p[1] (C '#EAFDFF')}
  Save $side (Join-Path $blockDir 'super_aether_emitter_side.png');Save $top (Join-Path $blockDir 'super_aether_emitter_top.png');Save $bottom (Join-Path $blockDir 'super_aether_emitter_bottom.png')
}

$cyan=@('#064B50','#087A80','#16BFC3','#B9FFFF');$violet=@('#24124C','#45227C','#7744C8','#D8C0FF');$pink=@('#701050','#B3157C','#F02BA5','#FFF0FC')
New-Ore 'aether_ore' $cyan;New-Ore 'sub_aether_ore' $violet;New-Ore 'super_aether_ore' $pink
New-Raw 'raw_aether' $cyan;New-Raw 'raw_sub_aether' $violet;New-Raw 'raw_super_aether' $pink
New-Cluster 'aether_crystal' $cyan;New-Cluster 'sub_aether_crystal' $violet;New-Cluster 'super_aether_crystal' $pink
New-CubeFace 'aether' $cyan;New-CubeFace 'sub_aether' $violet;New-CubeFace 'super_aether' $pink
New-EmitterTextures
