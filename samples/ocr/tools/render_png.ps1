# Rende i campioni testuali sintetici (B*, C*, D*) come PNG simili a scontrini termici:
# - <id>.png      pulita, monospazio a 40 colonne (gli spazi del .txt danno l'impaginazione)
# - <id>_foto.png "fotografata": rotazione, curvatura, ombra, rumore, sfocatura, righe sbiadite, sfondo grigio
# C4_foto e' anche stropicciata: righe ondulate e pieghe con ombra, con il valore accanto a "Residuo codice:".
# Uso (dalla radice del repo): pwsh samples/ocr/tools/render_png.ps1 [-Only C4]   (System.Drawing, solo Windows)
param([string[]]$Only = @('B1','B2','C1','C2','C3','C4','D1','D2','D3'))
Add-Type -AssemblyName System.Drawing
$root = Resolve-Path (Join-Path $PSScriptRoot '..\..\..')
$src = Join-Path $root 'app\src\test\resources\ocr-samples'
$out = Join-Path $root 'samples\ocr'
$fmt = [System.Drawing.StringFormat]::GenericTypographic
$normal = New-Object System.Drawing.Font('Consolas', 15)
$bold = New-Object System.Drawing.Font('Consolas', 22, [System.Drawing.FontStyle]::Bold)
$tall = New-Object System.Drawing.Font('Consolas', 15, [System.Drawing.FontStyle]::Bold)
$paper = [System.Drawing.Color]::FromArgb(250, 247, 238)

function Get-Kind($l) {
    if ($l -match '^\d{12}$' -or $l -match '^PIN:') { return 'bold' }   # B: PIN grande
    if ($l -match '^IMPORTO') { return 'bold' }                          # D: importo
    if ($l -match '^\s*(ACQUISTO|Codici Q8)\s*$') { return 'tall' }      # D: alti e condensati
    return 'normal'
}

function New-Receipt($lines, [bool]$faded, $rnd) {
    $probe = New-Object System.Drawing.Bitmap(10, 10); $pg = [System.Drawing.Graphics]::FromImage($probe)
    $cw = $pg.MeasureString(('M' * 40), $normal, 2000, $fmt).Width / 40
    $pg.Dispose(); $probe.Dispose()
    $margin = 24; $W = [int](40 * $cw + 2 * $margin)
    $hOf = @{ normal = 24; bold = 34; tall = 40 }
    $H = 60; foreach ($l in $lines) { $H += $hOf[(Get-Kind $l)] }
    $bmp = New-Object System.Drawing.Bitmap($W, $H)
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.TextRenderingHint = [System.Drawing.Text.TextRenderingHint]::AntiAliasGridFit
    $g.Clear($paper)
    $y = 30
    foreach ($l in $lines) {
        $k = Get-Kind $l
        $a = 255; if ($faded -and $rnd.NextDouble() -lt 0.18) { $a = 70 + $rnd.Next(80) }   # stampa termica sbiadita
        $ink = New-Object System.Drawing.SolidBrush([System.Drawing.Color]::FromArgb($a, 35, 35, 45))
        if ($k -eq 'tall') {
            $t = $l.Trim(); $tw = $g.MeasureString($t, $tall, 2000, $fmt).Width * 0.8
            $st = $g.Save()
            $g.TranslateTransform([single](($W - $tw) / 2), [single]$y); $g.ScaleTransform(0.8, 1.9)
            $g.DrawString($t, $tall, $ink, 0, 0, $fmt); $g.Restore($st)
        } elseif ($k -eq 'bold') {
            $g.DrawString($l, $bold, $ink, [single]$margin, [single]$y, $fmt)
        } else {
            for ($i = 0; $i -lt $l.Length; $i++) {   # griglia fissa: ogni carattere nella sua colonna
                if ($l[$i] -ne ' ') { $g.DrawString([string]$l[$i], $normal, $ink, [single]($margin + $i * $cw), [single]$y, $fmt) }
            }
        }
        $ink.Dispose(); $y += $hOf[$k]
    }
    $g.Dispose(); return $bmp
}

# Carta stropicciata: colonne spostate in verticale (righe ondulate) e pieghe chiare/scure.
function New-Crumpled($clean, $rnd) {
    $bmp = New-Object System.Drawing.Bitmap($clean.Width, $clean.Height)
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.InterpolationMode = 'HighQualityBilinear'; $g.Clear($paper)
    $col = 4
    for ($x = 0; $x -lt $clean.Width; $x += $col) {
        $u = $x / $clean.Width
        $dy = 5 * [Math]::Sin($u * [Math]::PI * 3.2) + 2 * [Math]::Sin($u * [Math]::PI * 9)
        $dst = New-Object System.Drawing.RectangleF([single]$x, [single]$dy, [single]($col + 1), [single]$clean.Height)
        $g.DrawImage($clean, $dst, (New-Object System.Drawing.RectangleF([single]$x, 0, [single]($col + 1), [single]$clean.Height)), 'Pixel')
    }
    $g.SmoothingMode = 'AntiAlias'
    for ($n = 0; $n -lt 14; $n++) {
        $x1 = $rnd.Next($clean.Width); $y1 = $rnd.Next($clean.Height)
        $x2 = $x1 + $rnd.Next(-220, 220); $y2 = $y1 + $rnd.Next(-60, 60)
        $dark = New-Object System.Drawing.Pen([System.Drawing.Color]::FromArgb(45, 40, 35, 25), 3)
        $light = New-Object System.Drawing.Pen([System.Drawing.Color]::FromArgb(110, 255, 255, 255), 3)
        $g.DrawLine($dark, $x1, $y1, $x2, $y2); $g.DrawLine($light, $x1, $y1 + 3, $x2, $y2 + 3)
        $dark.Dispose(); $light.Dispose()
    }
    $g.Dispose(); return $bmp
}

function New-Photo($clean, $rnd) {
    $pw = $clean.Width; $ph = $clean.Height; $pad = 90
    $CW = $pw + 2 * $pad; $CH = $ph + 2 * $pad
    $bmp = New-Object System.Drawing.Bitmap($CW, $CH)
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.SmoothingMode = 'AntiAlias'; $g.InterpolationMode = 'HighQualityBilinear'
    $g.Clear([System.Drawing.Color]::FromArgb(118, 116, 112))                     # tavolo grigio
    # rotazione 1-3 gradi + prospettiva (carta piu' stretta in alto) + curvatura a strisce
    $ang = (1 + 2 * $rnd.NextDouble()) * $(if ($rnd.Next(2)) { 1 } else { -1 })
    $g.TranslateTransform($CW / 2, $CH / 2); $g.RotateTransform($ang); $g.TranslateTransform(-$pw / 2, -$ph / 2)
    $shadow = New-Object System.Drawing.SolidBrush([System.Drawing.Color]::FromArgb(70, 0, 0, 0))
    $g.FillRectangle($shadow, 8, 10, $pw, $ph)
    $strip = 6
    for ($sy = 0; $sy -lt $ph; $sy += $strip) {
        $t = $sy / $ph
        $inset = 14 * (1 - $t)                                   # prospettiva
        $bend = 7 * [Math]::Sin($t * [Math]::PI * 1.5)            # curvatura della carta
        $dst = New-Object System.Drawing.RectangleF([single]($inset + $bend), [single]$sy, [single]($pw - 2 * $inset), [single]($strip + 1))
        $g.DrawImage($clean, $dst, (New-Object System.Drawing.RectangleF(0, [single]$sy, [single]$pw, [single]($strip + 1))), 'Pixel')
    }
    $g.ResetTransform()
    # illuminazione non uniforme: ombra diagonale da un angolo
    $lg = New-Object System.Drawing.Drawing2D.LinearGradientBrush((New-Object System.Drawing.Point(0, 0)), (New-Object System.Drawing.Point($CW, $CH)),
        [System.Drawing.Color]::FromArgb(0, 0, 0, 0), [System.Drawing.Color]::FromArgb(95, 20, 15, 0))
    $g.FillRectangle($lg, 0, 0, $CW, $CH)
    # rumore
    for ($n = 0; $n -lt 9000; $n++) {
        $v = $rnd.Next(256)
        $b = New-Object System.Drawing.SolidBrush([System.Drawing.Color]::FromArgb(40, $v, $v, $v))
        $g.FillRectangle($b, $rnd.Next($CW), $rnd.Next($CH), 1 + $rnd.Next(2), 1 + $rnd.Next(2)); $b.Dispose()
    }
    $g.Dispose()
    # sfocatura leggera: riduzione e ingrandimento bilineare
    $small = New-Object System.Drawing.Bitmap([int]($CW * 0.62), [int]($CH * 0.62))
    $sg = [System.Drawing.Graphics]::FromImage($small); $sg.InterpolationMode = 'HighQualityBilinear'
    $sg.DrawImage($bmp, 0, 0, $small.Width, $small.Height); $sg.Dispose()
    $final = New-Object System.Drawing.Bitmap($CW, $CH)
    $fg = [System.Drawing.Graphics]::FromImage($final); $fg.InterpolationMode = 'HighQualityBilinear'
    $fg.DrawImage($small, 0, 0, $CW, $CH); $fg.Dispose(); $small.Dispose(); $bmp.Dispose()
    return $final
}

foreach ($id in $Only) {
    $lines = Get-Content -Encoding UTF8 (Join-Path $src "$id.txt")
    $rnd = New-Object System.Random(([int][char]$id[0]) * 10 + [int]::Parse($id.Substring(1)))   # deterministico
    $clean = New-Receipt $lines $false $rnd
    $clean.Save((Join-Path $out "$id.png"), [System.Drawing.Imaging.ImageFormat]::Png)
    $faded = New-Receipt $lines $true $rnd
    if ($id -eq 'C4') { $crumpled = New-Crumpled $faded $rnd; $faded.Dispose(); $faded = $crumpled }
    $photo = New-Photo $faded $rnd
    $photo.Save((Join-Path $out "${id}_foto.png"), [System.Drawing.Imaging.ImageFormat]::Png)
    Write-Output "$id.png $($clean.Width)x$($clean.Height), ${id}_foto.png"
    $clean.Dispose(); $faded.Dispose(); $photo.Dispose()
}
