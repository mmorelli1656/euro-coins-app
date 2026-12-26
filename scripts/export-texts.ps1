<#
.SYNOPSIS
    Scrive app/src/main/assets/texts_<lang>.json: titoli e descrizioni tradotti di monete e serie.

.DESCRIPTION
    Legge i file translations_<lang>.jsonl e translations_regular_<lang>.jsonl della pipeline
    (scripts/build_translations.py) e li aggancia alle monete dei due asset inglesi, che NON cambiano: la chiave
    della moneta viene dal titolo inglese. Chiavi del file:

      coins         fonte|anno|paese|titolo inglese normalizzato  (Coin.naturalKey)
      series        paese|ordine cronologico                      (RegularIssueSeries.stableKey)
      regularCoins  paese|ordine cronologico|taglio

    Una moneta senza traduzione resta fuori e l'app la mostra in inglese: lo script la elenca. Le voci con
    "source": "manual" non vengono da una pagina BCE. Per un'altra lingua basta -Lang de, se la pipeline ha i dati.

    Da rilanciare dopo ogni modifica di coins.json o regular_issues.json. Guardiano: TranslatedTextsTest.
#>
param(
    [string]$Lang = 'it',
    [string]$PipelineDir = (Join-Path $PSScriptRoot '..\..\euro-coins-data-pipeline'),
    [string]$AssetsDir = (Join-Path $PSScriptRoot '..\app\src\main\assets')
)

$ErrorActionPreference = 'Stop'
$processed = Join-Path $PipelineDir 'data\processed'

function Read-Jsonl([string]$name) {
    Get-Content (Join-Path $processed $name) -Encoding UTF8 | Where-Object { $_.Trim() } | ForEach-Object { $_ | ConvertFrom-Json }
}
function Get-Slug([string]$text) { ($text.ToLowerInvariant() -creplace '[^a-z0-9]+', '-').Trim('-') }
function Get-Source([string]$fonte) { if ($fonte -eq 'ecb') { 'ecb' } else { 'manual' } }

$missing = @(); $counts = @{}
function Add-Count([string]$name) { $counts[$name] = 1 + [int]$counts[$name] }

# --- Commemorative ---
$byCoin = @{}
foreach ($t in (Read-Jsonl "translations_$Lang.jsonl")) { $byCoin["$($t.paese)|$($t.anno)|$($t.tema)"] = $t }
$coins = [ordered]@{}
foreach ($c in (Get-Content (Join-Path $AssetsDir 'coins.json') -Raw -Encoding UTF8 | ConvertFrom-Json)) {
    $t = $byCoin["$($c.paese)|$($c.anno)|$($c.tema)"]
    if (-not $t) { $missing += "$($c.paese) $($c.anno) $($c.tema)"; continue }
    $key = "$($c.fonte_dati)|$($c.anno)|$($c.paese)|$(Get-Slug $c.tema)"
    if ($coins.Contains($key)) { throw "Chiave doppia: $key" }
    $coins[$key] = [ordered]@{ title = $t.titolo; notes = $t.note; source = (Get-Source $t.fonte) }
    Add-Count "commemorative: $(Get-Source $t.fonte)"
}

# --- Regular Issues ---
$byRegular = @{}
foreach ($t in (Read-Jsonl "translations_regular_$Lang.jsonl")) { $byRegular["$($t.tipo)|$($t.paese)|$($t.serie)|$($t.taglio)"] = $t }
$series = [ordered]@{}; $regularCoins = [ordered]@{}
foreach ($s in (Get-Content (Join-Path $AssetsDir 'regular_issues.json') -Raw -Encoding UTF8 | ConvertFrom-Json)) {
    $id = "$($s.paese)|$($s.ordine_cronologico)"
    $t = $byRegular["serie|$id|"]
    if (-not $t) { $t = $byRegular["serie|$($s.paese)||"] }
    if ($t) { $series[$id] = [ordered]@{ text = $t.testo; source = (Get-Source $t.fonte) }; Add-Count "serie: $(Get-Source $t.fonte)" }
    else { $missing += "serie $id" }
    foreach ($i in $s.immagini) {
        $t = $byRegular["moneta|$id|$($i.taglio)"]
        if ($t) { $regularCoins["$id|$($i.taglio)"] = [ordered]@{ text = $t.testo; source = (Get-Source $t.fonte) }; Add-Count "monete di serie: $(Get-Source $t.fonte)" }
        else { $missing += "moneta $id $($i.taglio)" }
    }
}

$json = [ordered]@{ coins = $coins; series = $series; regularCoins = $regularCoins } | ConvertTo-Json -Compress -Depth 5
# ConvertTo-Json di PowerShell 5 scrive ' & < > come \u00XX: si rimettono i caratteri veri.
$json = [regex]::Replace($json, '\\u00(27|26|3c|3e)', { param($m) [string][char][Convert]::ToInt32($m.Groups[1].Value, 16) })
$path = Join-Path (Resolve-Path $AssetsDir) "texts_$Lang.json"
[System.IO.File]::WriteAllText($path, $json, [System.Text.UTF8Encoding]::new($false))

$counts.GetEnumerator() | Sort-Object Name | ForEach-Object { Write-Host ("  {0,-28} {1}" -f $_.Name, $_.Value) }
Write-Host "Senza traduzione (restano in inglese): $($missing.Count)"
$missing | ForEach-Object { Write-Host "  $_" }
Write-Host "Scritto $path ($([math]::Round((Get-Item $path).Length / 1KB)) KB)"
