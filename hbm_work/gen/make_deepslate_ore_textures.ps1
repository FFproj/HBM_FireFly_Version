param(
    [string[]]$Ids = @("ore_uranium","ore_titanium","ore_sulfur","ore_thorium","ore_niter","ore_copper","ore_tungsten","ore_aluminium","ore_fluorite","ore_lead","ore_beryllium","ore_rare","ore_cobalt","ore_cinnebar","ore_lignite","ore_asbestos")
)
Add-Type -AssemblyName System.Drawing
$root = (Resolve-Path (Join-Path $PSScriptRoot "..\..")).Path
$SrcDir = Join-Path $root "hbm1.20.1_machine\hbm1201machine\src\main\resources\assets\hbm1201resource\textures\block"
$Deepslate = Join-Path $root "hbm_work\textures_work\deepslate.png"
$OutDir = Join-Path $root "hbm_work\textures_work\deepslate_ores"
New-Item -ItemType Directory -Force -Path $OutDir | Out-Null
$base = [System.Drawing.Bitmap]::FromFile($Deepslate)
$palette = @(0x68, 0x74, 0x7F, 0x8F)
foreach ($id in $Ids) {
    $srcPath = Join-Path $SrcDir ($id + ".png")
    if (-not (Test-Path $srcPath)) { Write-Warning "missing $srcPath"; continue }
    $src = [System.Drawing.Bitmap]::FromFile($srcPath)
    $out = New-Object System.Drawing.Bitmap 16, 16, ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    for ($x = 0; $x -lt 16; $x++) {
        for ($y = 0; $y -lt 16; $y++) {
            $c = $src.GetPixel($x, $y)
            $isBg = ($c.R -eq $c.G -and $c.G -eq $c.B -and ($palette -contains [int]$c.R))
            if ($isBg) { $out.SetPixel($x, $y, $base.GetPixel($x, $y)) }
            else { $out.SetPixel($x, $y, $c) }
        }
    }
    $out.Save((Join-Path $OutDir ($id + "_deepslate.png")), [System.Drawing.Imaging.ImageFormat]::Png)
    $out.Dispose()
    $src.Dispose()
}
$base.Dispose()
Write-Output "generated $($Ids.Count) deepslate ore textures"
