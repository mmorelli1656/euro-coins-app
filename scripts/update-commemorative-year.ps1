<#
    Aggiorna in assets/coins.json le commemorative di UN anno (default 2026) dalla pipeline, senza rifare l'export.

        powershell -NoProfile -ExecutionPolicy Bypass -File scripts\update-commemorative-year.ps1

    Legge coins_with_mintages.jsonl dalla CARTELLA della pipeline (qualunque ramo sia in checkout). Le monete degli altri
    anni restano quelle dell'asset, campo per campo: non si perdono le correzioni fatte a mano. Per l'anno scelto:

    - fonte BCE o Gazzetta UE: tutti i campi della pipeline, tiratura compresa (come per gli altri anni);
    - fonte emittente_nazionale: tirature SEMPRE nulle, anche quelle Numista per finitura (prima di una fonte UE sono il
      numero annunciato dall'emittente, diviso: Croazia Vukovar 490 000 + 5 000 + 5 000 = i 500 000 annunciati; scelta
      del proprietario del 2026-10-09: meglio "-"), mentre zecca, designer e N# di Numista si usano; e `note_storiche` dell'asset, tradotta in inglese a mano. Una moneta nazionale che
      l'asset non ha ancora entra senza nota, con un avviso: la nota va scritta a mano in inglese. La foto si usa: ce l'hanno
      solo le vaticane, dal sito del CFN (src/sources/vatican_cfn.py della pipeline).

    Una moneta che cambia fonte o titolo ha bisogno di una riga in FrozenCoinKeys.kt: lo dice PublishedCoinKeysTest.
    Idempotente.
#>
param(
    [int]$Year = 2026,
    [string]$PipelineDir = (Join-Path $PSScriptRoot '..\..\euro-coins-data-pipeline'),
    [string]$Asset = (Join-Path $PSScriptRoot '..\app\src\main\assets\coins.json')
)

$ErrorActionPreference = 'Stop'
function Key($c) { "$($c.paese)|$($c.anno)|$($c.tema)" }

$source = Get-Content (Join-Path $PipelineDir 'data\processed\coins_with_mintages.jsonl') -Encoding UTF8 |
    Where-Object { $_.Trim() } | ForEach-Object { $_ | ConvertFrom-Json } | Where-Object { $_.anno -eq $Year }
if (-not $source) { throw "Nessuna moneta $Year in coins_with_mintages.jsonl: ramo della pipeline sbagliato?" }

$coins = Get-Content $Asset -Raw -Encoding UTF8 | ConvertFrom-Json
$others = @($coins | Where-Object { $_.anno -ne $Year })
$current = @{}
foreach ($c in $coins) { if ($c.anno -eq $Year) { $current[(Key $c)] = $c } }

# Stessi campi e stesso ordine dei record gia' nell'asset.
$fields = @($coins[-1].PSObject.Properties.Name)

$new = foreach ($src in $source) {
    if (-not ($src.PSObject.Properties.Name -contains 'autore_retro')) { throw "Manca autore_retro: rilanciare enrich_commemorative_designers.py ($(Key $src))" }
    $o = [ordered]@{}
    foreach ($f in $fields) { $o[$f] = $src.$f }
    if ($src.fonte_dati -eq 'emittente_nazionale') {
        foreach ($f in 'tiratura', 'tiratura_numista_standard', 'tiratura_numista_bu', 'tiratura_numista_proof', 'tiratura_numista_altro', 'tiratura_numista_altro_nota') { $o[$f] = $null }
        $old = $current[(Key $src)]
        if ($old) { $o['note_storiche'] = $old.note_storiche }
        else { $o['note_storiche'] = $null; Write-Warning "Nuova moneta nazionale senza nota in inglese: $(Key $src)" }
    }
    [pscustomobject]$o
}

# L'anno resta dov'era nel file (in fondo se e' nuovo): rifare un anno passato non cambia l'ordine degli altri.
$at = 0; while ($at -lt $coins.Count -and $coins[$at].anno -ne $Year) { $at++ }
$before = @($coins[0..($at - 1)] | Where-Object { $at -gt 0 })
$after = @($coins | Select-Object -Skip $at | Where-Object { $_.anno -ne $Year })
$json = @($before + @($new) + $after) | ConvertTo-Json -Compress -Depth 5
[System.IO.File]::WriteAllText((Resolve-Path $Asset), $json, [System.Text.UTF8Encoding]::new($false))

Write-Host ("Monete: {0} ({1} invariate, {2} del {3}, prima {4})" -f ($others.Count + @($new).Count), $others.Count, @($new).Count, $Year, $current.Count)
Write-Host ("  con foto: {0}; con tiratura: {1}; con Numista: {2}" -f @($new | Where-Object url_immagine_fonte).Count, @($new | Where-Object tiratura).Count, @($new | Where-Object numista_id).Count)
