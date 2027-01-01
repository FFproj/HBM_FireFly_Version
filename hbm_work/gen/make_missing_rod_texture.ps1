# The 1.0.27 jar ships no rod_zirnox_natural_uranium_fuel_depleted.png (the old item uses a
# missing icon too). Generate one from the fuel texture: desaturate + darken, keep alpha.
param(
    [string]$Source = "rod_zirnox_natural_uranium_fuel",
    [string]$Target = "rod_zirnox_natural_uranium_fuel_depleted",
    [double]$Darken = 0.62,
    [double]$Desaturate = 0.55
)
Add-Type -AssemblyName System.Drawing
$root = (Resolve-Path (Join-Path $PSScriptRoot "..\..")).Path
$dir = Join-Path $root "hbm1.20.1_machine\hbm1201machine\src\main\resources\assets\hbm1201nuclear\textures\item"
$srcPath = Join-Path $dir ($Source + ".png")
$outPath = Join-Path $dir ($Target + ".png")
if (-not (Test-Path $srcPath)) { throw "missing $srcPath" }
$src = [System.Drawing.Bitmap]::FromFile($srcPath)
$out = New-Object System.Drawing.Bitmap $src.Width, $src.Height, ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
for ($x = 0; $x -lt $src.Width; $x++) {
    for ($y = 0; $y -lt $src.Height; $y++) {
        $c = $src.GetPixel($x, $y)
        $grey = [int](($c.R * 0.299 + $c.G * 0.587 + $c.B * 0.114))
        $r = [int](($c.R * (1 - $Desaturate) + $grey * $Desaturate) * $Darken)
        $g = [int](($c.G * (1 - $Desaturate) + $grey * $Desaturate) * $Darken)
        $b = [int](($c.B * (1 - $Desaturate) + $grey * $Desaturate) * $Darken)
        $out.SetPixel($x, $y, [System.Drawing.Color]::FromArgb($c.A, $r, $g, $b))
    }
}
$out.Save($outPath, [System.Drawing.Imaging.ImageFormat]::Png)
$out.Dispose()
$src.Dispose()
Write-Output "wrote $outPath"
