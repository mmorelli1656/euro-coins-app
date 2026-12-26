<#
.SYNOPSIS
    Disegna le immagini di anteprima dei widget (res/drawable/widget_preview_*.xml).
.DESCRIPTION
    Alcuni launcher (HyperOS) mostrano nell'elenco dei widget solo `previewImage`, e un'immagine non puo' avere
    testo vero: le scritte diventano tracciati di un vettoriale. Da rilanciare se cambia il disegno del widget o uno dei
    suoi testi, che si leggono da strings.xml: una serie di immagini per ogni lingua (drawable, drawable-it...). Il
    launcher sceglie con la lingua del telefono, non con quella scelta nell'app.
    La geometria dell'anello ripete quella di RingGeometry.kt. I numeri sono di esempio, mai quelli di qualcuno.
.PARAMETER Font
    Un file Roboto (licenza libera). Per esempio quello di un telefono Android:
    adb pull /system/fonts/RobotoStatic-Regular.ttf
#>
param([Parameter(Mandatory = $true)][string]$Font)

$ErrorActionPreference = "Stop"
Add-Type -AssemblyName PresentationCore
Add-Type -AssemblyName WindowsBase

$res = (Resolve-Path (Join-Path $PSScriptRoot "..\app\src\main\res")).Path
$fontUri = New-Object System.Uri((Resolve-Path $Font).Path)
$regular = New-Object System.Windows.Media.GlyphTypeface($fontUri)
$bold = New-Object System.Windows.Media.GlyphTypeface($fontUri, [System.Windows.Media.StyleSimulations]::BoldSimulation)
$inv = [System.Globalization.CultureInfo]::InvariantCulture

function Num([double]$v) { [math]::Round($v, 2).ToString($inv) }

function Measure-Run($face, [string]$text, [double]$size) {
    $w = 0.0
    foreach ($c in $text.ToCharArray()) { $w += $face.AdvanceWidths[$face.CharacterToGlyphMap[[int]$c]] * $size }
    $w
}

# Il tracciato di piu' pezzi di testo (ognuno con il suo carattere e la sua misura), centrato su $cx.
function Get-TextPath($runs, [double]$cx, [double]$baseline) {
    $x = $cx - (($runs | ForEach-Object { Measure-Run $_.face $_.text $_.size } | Measure-Object -Sum).Sum / 2)
    $group = New-Object System.Windows.Media.GeometryGroup
    $group.FillRule = [System.Windows.Media.FillRule]::Nonzero
    foreach ($run in $runs) {
        foreach ($c in $run.text.ToCharArray()) {
            $glyph = $run.face.CharacterToGlyphMap[[int]$c]
            $outline = $run.face.GetGlyphOutline($glyph, $run.size, $run.size).Clone()
            $outline.Transform = New-Object System.Windows.Media.TranslateTransform($x, $baseline)
            if (-not $outline.IsEmpty()) { $group.Children.Add($outline) }
            $x += $run.face.AdvanceWidths[$glyph] * $run.size
        }
    }
    $data = [System.Windows.Media.PathGeometry]::CreateFromGeometry($group).ToString($inv) -replace '^F[01]', ''
    [regex]::Replace($data, '-?\d+\.\d+(E-?\d+)?', { param($m) Num ([double]::Parse($m.Value, $inv)) })
}

function Get-Path([string]$data, [string]$attributes) {
    "    <path`n        android:pathData=`"$data`"`n        $attributes />"
}

function Get-Fill([string]$data, [string]$color) { Get-Path $data "android:fillColor=`"@color/$color`"" }

function Get-Circle([double]$cx, [double]$cy, [double]$r) {
    "M$(Num ($cx - $r)),$(Num $cy)A$(Num $r),$(Num $r) 0 1,1 $(Num ($cx + $r)),$(Num $cy)A$(Num $r),$(Num $r) 0 1,1 $(Num ($cx - $r)),$(Num $cy)z"
}

function Get-RoundRect([double]$x, [double]$y, [double]$w, [double]$h, [double]$r) {
    "M$(Num ($x + $r)),$(Num $y)h$(Num ($w - 2 * $r))a$r,$r 0 0 1 $r,$($r)v$(Num ($h - 2 * $r))a$r,$r 0 0 1 -$r,$($r)h-$(Num ($w - 2 * $r))a$r,$r 0 0 1 -$r,-$($r)v-$(Num ($h - 2 * $r))a$r,$r 0 0 1 $r,-$($r)z"
}

# L'anello di lato $size centrato in ($cx, $cy), con la percentuale.
function Get-Ring([double]$cx, [double]$cy, [double]$size, [double]$fraction) {
    $u = $size / 64
    $stroke = 4 * $u
    $r = $size / 2 - $stroke / 2 - 1.9 * $u
    $sweep = 2 * [math]::PI * $fraction
    $gap = (4 * $u + $stroke) / $r
    $amp = 1.3 * $u * [math]::Min(1, $fraction / 0.1) * [math]::Min(1, (1 - $fraction) / 0.05)
    $waves = [math]::Max(6, [math]::Round(2 * [math]::PI * $r / (15 * $u)))
    $steps = [math]::Max(8, [math]::Round($sweep * $r / (1.5 * $u)))
    $start = -[math]::PI / 2

    $wave = -join $(for ($i = 0; $i -le $steps; $i++) {
        $t = $sweep * $i / $steps
        $rr = $r + $amp * [math]::Sin($waves * $t)
        $(if ($i -eq 0) { "M" } else { "L" }) + "$(Num ($cx + $rr * [math]::Cos($start + $t))),$(Num ($cy + $rr * [math]::Sin($start + $t)))"
    })
    $a0 = $start + $sweep + $gap
    $a1 = $a0 + (2 * [math]::PI - $sweep - 2 * $gap)
    $large = if (($a1 - $a0) -gt [math]::PI) { 1 } else { 0 }
    $track = "M$(Num ($cx + $r * [math]::Cos($a0))),$(Num ($cy + $r * [math]::Sin($a0)))A$(Num $r),$(Num $r) 0 $large,1 $(Num ($cx + $r * [math]::Cos($a1))),$(Num ($cy + $r * [math]::Sin($a1)))"

    $line = "android:strokeLineCap=`"round`"`n        android:strokeLineJoin=`"round`"`n        android:strokeWidth=`"$(Num $stroke)`""
    Get-Path $track "android:strokeColor=`"@color/widget_track`"`n        $line"
    Get-Path $wave "android:strokeColor=`"@color/widget_ring`"`n        $line"

    $text = "$([math]::Round($fraction * 100))%"
    $labelSize = $size * 0.2
    Get-Fill (Get-TextPath @(@{ face = $bold; text = $text; size = $labelSize }) $cx ($cy + $labelSize * 0.355)) "widget_on_fill_dark"

}

# Un catalogo (nome, anello, numeri) centrato in $cx. $of: "**%1$s** of %2$s", i pezzi tra ** in grassetto.
function Get-Half([double]$cx, [string]$title, [int]$owned, [int]$total, [string]$of) {
    Get-Fill (Get-TextPath @(@{ face = $bold; text = $title; size = 14.5 }) $cx 23) "widget_on_fill"
    Get-Ring $cx 84 104 ($owned / $total)
    $parts = $of.Replace('%1$s', "$owned").Replace('%2$s', "$total") -split '\*\*'
    if ($parts.Count -ne 3 -or $parts[0]) { throw "ring_owned_of non comincia con il numero in grassetto: $of" }
    $count = @(@{ face = $bold; text = $parts[1]; size = 18 }, @{ face = $regular; text = $parts[2]; size = 14 })
    Get-Fill (Get-TextPath $count $cx 158) "widget_on_fill"
}

function Write-Preview([string]$drawable, [string]$name, [int]$width, [int]$height, $paths) {
    $xml = @(
        '<?xml version="1.0" encoding="utf-8"?>'
        '<!-- Generato da scripts/make-widget-previews.ps1: non modificare a mano. -->'
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"'
        "    android:width=`"$($width)dp`""
        "    android:height=`"$($height)dp`""
        "    android:viewportWidth=`"$width`""
        "    android:viewportHeight=`"$height`">"
        (Get-Fill (Get-RoundRect 0 0 $width $height 24) "widget_fill")
        $paths
        '</vector>'
        ''
    ) -join "`n"
    [System.IO.File]::WriteAllText((Join-Path $drawable "$name.xml"), $xml, (New-Object System.Text.UTF8Encoding($false)))
    "$(Split-Path $drawable -Leaf)/$name.xml: $([math]::Round($xml.Length / 1024, 1)) KB"
}

# Le proporzioni dei riquadri dell'elenco dei widget: quadrato per i 2x2, circa 2,15 a 1 per il 4x2.
foreach ($values in Get-ChildItem $res -Directory -Filter "values*") {
    $file = Join-Path $values.FullName "strings.xml"
    if (-not (Test-Path $file)) { continue }
    $xml = New-Object System.Xml.XmlDocument
    $xml.Load($file)
    $text = @{}
    foreach ($key in "commemorative", "regular_issues_short", "ring_owned_of") {
        $text[$key] = $xml.SelectSingleNode("/resources/string[@name='$key']").InnerText
        if (-not $text[$key]) { throw "Manca $key in $file" }
    }
    $of = $text["ring_owned_of"]
    $drawable = Join-Path $res ($values.Name -replace '^values', 'drawable')
    New-Item -ItemType Directory -Force $drawable | Out-Null

    Write-Preview $drawable "widget_preview_commemorative" 170 170 (Get-Half 85 $text["commemorative"] 154 616 $of)
    Write-Preview $drawable "widget_preview_regular" 170 170 (Get-Half 85 $text["regular_issues_short"] 164 328 $of)
    $both = @(
        Get-Half 91 $text["commemorative"] 154 616 $of
        Get-Fill (Get-RoundRect 182.5 16 1 138 0.5) "widget_line"
        Get-Half 275 $text["regular_issues_short"] 164 328 $of
    )
    Write-Preview $drawable "widget_preview_both" 366 170 $both
}
