# Rende i campioni testuali sintetici (B*, C*, D*) come PNG simili a scontrini termici.
# Uso (dalla radice del repo): pwsh samples/ocr/tools/render_png.ps1
Add-Type -AssemblyName System.Drawing
$root = Resolve-Path (Join-Path $PSScriptRoot '..\..\..')
$src = Join-Path $root 'app\src\test\resources\ocr-samples'
$out = Join-Path $root 'samples\ocr'
$normal = New-Object System.Drawing.Font('Consolas', 15)
$big = New-Object System.Drawing.Font('Consolas', 24, [System.Drawing.FontStyle]::Bold)
$ink = New-Object System.Drawing.SolidBrush([System.Drawing.Color]::FromArgb(40, 40, 48))
foreach ($id in 'B1','B2','C1','C2','C3','D1','D2','D3') {
    $lines = Get-Content -Encoding UTF8 (Join-Path $src "$id.txt")
    $isBig = { param($l) $l -match '^\d{12}$' -or $l -match '^IMPORTO' -or $l -match '^Totale Eur' }
    $h = 60; foreach ($l in $lines) { $h += $(if (& $isBig $l) { 38 } else { 24 }) }
    $bmp = New-Object System.Drawing.Bitmap(600, $h)
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.TextRenderingHint = [System.Drawing.Text.TextRenderingHint]::AntiAliasGridFit
    $g.Clear([System.Drawing.Color]::FromArgb(250, 247, 238))
    $y = 30
    foreach ($l in $lines) {
        $f = $(if (& $isBig $l) { $big } else { $normal })
        $w = $g.MeasureString($l, $f).Width
        $x = [Math]::Max(10, (600 - $w) / 2)
        $g.DrawString($l, $f, $ink, [single]$x, [single]$y)
        $y += $(if (& $isBig $l) { 38 } else { 24 })
    }
    $g.Dispose(); $bmp.Save((Join-Path $out "$id.png"), [System.Drawing.Imaging.ImageFormat]::Png); $bmp.Dispose()
    Write-Output "$id.png ${h}px"
}
