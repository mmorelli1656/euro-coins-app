<#
.SYNOPSIS
    Esporta app/src/main/assets/regular_issues.json unendo i tre dataset della pipeline dati.

.DESCRIPTION
    Sorgenti (repo euro-coins-data-pipeline, data/processed/):
      - ec_national_sides.jsonl                    una riga per SERIE nazionale (testo EC, immagini BCE)
      - numista_divisional.jsonl                   un record per TYPE Numista (descrizione, incisore,
                                                   zecca, tirature per anno e qualità)
      - ecb_national_sides_coin_descriptions.jsonl testo BCE per (paese, taglio): ripiego di Numista
      - regular_mintage_corrections.jsonl          tirature decise dal proprietario: vincono su Numista
                                                   (nella pipeline: scripts/build_mintage_corrections.py)
      - regular_not_minted.jsonl                   monete non coniate secondo una fonte ufficiale (stesso script):
                                                   campo non_coniate, mai un numero

    Numista non conosce le "serie" dell'UE: spezza i type anche per i cambi del lato comune europeo
    ("1st map"/"2nd map") e, per alcuni paesi, in modo più fine (Belgio). Si abbina quindi per ANNI:
      1. di ogni serie si calcola l'intervallo [inizio, inizio_successiva - 1] (la prima serie parte
         da -infinito, l'ultima va a +infinito). L'inizio viene dall'anno nell'intestazione della serie
         ("2014 - second series"), oppure da $StartOverrides dove l'intestazione non lo dice.
      2. ogni type va per intero alla serie con cui ha più anni in comune (non riga per riga: il 2005
         vaticano esiste sia come Giovanni Paolo II sia come Sede Vacante, type distinti).
      3. tirature = unione delle righe dei type assegnati; descrizione/incisore/disegnatore/zecca
         = quelli del type con più anni nella serie ("type principale").
    Per ogni taglio partecipano all'intervallo solo le serie che hanno un'immagine di quel taglio
    (Francia 2022: solo 1 e 2 euro) o che non ne hanno affatto (com'era il Vaticano 2026 prima delle foto CFN:
    segnaposto che "assorbe" il type 2026 invece di lasciarlo alla serie precedente).

    Dove Numista non ha il type (Bulgaria, Monaco 2025 cent) si ripiega sul testo BCE, salvo per le
    serie la cui fonte è più recente della BCE (bcl = Lussemburgo 2026): lì meglio nessun testo che
    quello della serie precedente.

    -ExcludeNumista: esporta solo ciò che non viene da Numista (testo BCE, niente tirature/zecca (anche per anno)/
    incisore/disegnatore). Il gate sulla ridistribuzione di Numista è descritto in STORIA.md
    (§ Backlog) e in NOTES.md della pipeline: serve questo interruttore se andrà ripreso.
#>
param(
    [string]$PipelineDir = (Join-Path $PSScriptRoot '..\..\euro-coins-data-pipeline'),
    [string]$Output = (Join-Path $PSScriptRoot '..\app\src\main\assets\regular_issues.json'),
    [switch]$ExcludeNumista
)

$ErrorActionPreference = 'Stop'
$processed = Join-Path $PipelineDir 'data\processed'

function Read-Jsonl([string]$name) {
    Get-Content (Join-Path $processed $name) -Encoding UTF8 |
        Where-Object { $_.Trim() } |
        ForEach-Object { $_ | ConvertFrom-Json }
}

# Anno d'inizio delle serie la cui intestazione non lo contiene (chiave "paese|ordine_cronologico").
# Verificati sui type Numista (cambio di ritratto/stemma = nuovo type a quell'anno).
$StartOverrides = @{
    'Monaco|2' = 2006; 'Monaco|3' = 2025
    "Citt$([char]0xE0) del Vaticano|2" = 2005; "Citt$([char]0xE0) del Vaticano|3" = 2006; "Citt$([char]0xE0) del Vaticano|4" = 2014
    "Citt$([char]0xE0) del Vaticano|5" = 2017; "Citt$([char]0xE0) del Vaticano|6" = 2026
    'Lussemburgo|2' = 2026
}
# Serie la cui fonte è più recente della BCE: il testo BCE descriverebbe la serie PRECEDENTE.
$NoEcbFallbackSources = @('bcl', 'vaticanstate_cfn')
# Testi scritti a mano dalla pagina dell'emittente, dove Numista non ne ha uno usabile: vincono su Numista e BCE.
# Lussemburgo 2026: Numista ha per tutti gli otto tagli la stessa frase in francese ("(fr) Portrait du Grand Duc..."),
# ma i disegni sono tre. Fonte: BCL, "New national faces of Luxembourg euro coins". In italiano: manual_it.json.
$Letz = "L$([char]0xCB)TZEBUERG"
$BclUrl = 'https://www.bcl.lu/en/Banknotes-and-Coins/billets_pieces/car_pieces/nouvelles-faces/index.html'
$ManualTexts = @(
    @{ Serie = 'Lussemburgo|2'; Tagli = @('1 cent', '2 cent', '5 cent'); Fonte = 'bcl'; Url = $BclUrl
        Testo = "On the left, a partial portrait of Grand Duke Guillaume in profile, facing left. In the centre, the name $Letz reads upwards; on the right, a stylised flag of Luxembourg with the year. The twelve stars of the European flag surround the design." }
    @{ Serie = 'Lussemburgo|2'; Tagli = @('10 cent', '20 cent', '50 cent'); Fonte = 'bcl'; Url = $BclUrl
        Testo = "On the right, the full portrait of Grand Duke Guillaume in profile, facing a stylised flag of Luxembourg. The name $Letz curves along the left side and the year is at the bottom right. The twelve stars of the European flag surround the design." }
    @{ Serie = 'Lussemburgo|2'; Tagli = @('1 euro', '2 euro'); Fonte = 'bcl'; Url = $BclUrl
        Testo = "On the right, the full portrait of Grand Duke Guillaume in profile, facing left. On the left, part of a stylised Luxembourg lion; between the two, the name $Letz and the year, both written vertically. The twelve stars of the European flag are on the outer ring." }
)
# La pagina BCE di Monaco racconta tutte e tre le serie: sulle monete della terza si tiene il testo da qui in poi.
$EcbTextStart = @{ 'Monaco|3' = 'The third series' }
$NegInf = -9999
$PosInf = 9999

# Tagli della STESSA serie con lo STESSO disegno nazionale (ottobre 2026, richiesta del proprietario): Numista ha un
# type per taglio e i testi li scrivono gli utenti, quindi la stessa immagine arriva con descrizioni diverse
# (Belgio serie 3: 340, 235, 114 e 72 caratteri per lo stesso ritratto). Dentro ogni gruppo tutti i tagli ricevono il
# testo (e la sua fonte) del taglio "Donor", scelto a mano come il più ricco di dettaglio tra quelli che non citano
# cose valide per un solo taglio (es. l'"anello esterno" dei bimetallici sui centesimi). Il resto dei dati (numero
# Numista, tirature, zecca, incisore) resta del taglio. I gruppi sono stati ricavati dalle foto (somiglianza dei
# contorni, soglia 0.70) e RILETTI A MANO: la somiglianza da sola sbagliava (Portogallo: tre sigilli diversi,
# Croazia: mappa e Tesla, San Marino: un soggetto per moneta) e quei casi NON sono qui. Non va esteso senza guardare
# le foto: un testo copiato su un disegno diverso scrive il falso. Vale solo per i testi Numista (con
# -ExcludeNumista il testo BCE è già per taglio e il gruppo non si applica). Chiave "paese|ordine_cronologico".
$Cents = @('1 cent', '2 cent', '5 cent', '10 cent', '20 cent', '50 cent')
$AllCoins = $Cents + @('1 euro', '2 euro')
$Vat = "Citt$([char]0xE0) del Vaticano"
$SameDesign = @(
    @{ Serie = 'Belgio|1'; Donor = '1 euro'; Tagli = $AllCoins }
    @{ Serie = 'Belgio|2'; Donor = '1 euro'; Tagli = $AllCoins }
    @{ Serie = 'Belgio|3'; Donor = '1 euro'; Tagli = $AllCoins }
    @{ Serie = 'Cipro|1'; Donor = '1 cent'; Tagli = @('1 cent', '2 cent', '5 cent') }
    @{ Serie = 'Cipro|1'; Donor = '10 cent'; Tagli = @('10 cent', '20 cent', '50 cent') }
    @{ Serie = 'Estonia|1'; Donor = '2 euro'; Tagli = $AllCoins }
    @{ Serie = 'Finlandia|1'; Donor = '1 cent'; Tagli = $Cents }
    @{ Serie = 'Francia|1'; Donor = '50 cent'; Tagli = @('10 cent', '20 cent', '50 cent') }
    @{ Serie = 'Francia|1'; Donor = '1 euro'; Tagli = @('1 euro', '2 euro') }
    @{ Serie = 'Germania|1'; Donor = '1 cent'; Tagli = @('1 cent', '2 cent', '5 cent') }
    @{ Serie = 'Germania|1'; Donor = '50 cent'; Tagli = @('10 cent', '20 cent', '50 cent') }
    @{ Serie = 'Irlanda|1'; Donor = '5 cent'; Tagli = $AllCoins }
    @{ Serie = 'Lituania|1'; Donor = '1 cent'; Tagli = $AllCoins }
    @{ Serie = 'Lussemburgo|1'; Donor = '1 cent'; Tagli = @('1 cent', '2 cent', '5 cent') }
    @{ Serie = 'Lussemburgo|1'; Donor = '20 cent'; Tagli = @('10 cent', '20 cent', '50 cent') }
    @{ Serie = 'Lussemburgo|1'; Donor = '2 euro'; Tagli = @('1 euro', '2 euro') }
    @{ Serie = 'Malta|1'; Donor = '2 cent'; Tagli = @('1 cent', '2 cent', '5 cent') }
    @{ Serie = 'Malta|1'; Donor = '50 cent'; Tagli = @('10 cent', '20 cent', '50 cent') }
    @{ Serie = 'Malta|1'; Donor = '2 euro'; Tagli = @('1 euro', '2 euro') }
    @{ Serie = 'Monaco|2'; Donor = '20 cent'; Tagli = @('10 cent', '20 cent', '50 cent') }
    @{ Serie = 'Monaco|2'; Donor = '2 cent'; Tagli = @('1 cent', '2 cent', '5 cent') }
    @{ Serie = 'Monaco|3'; Donor = '2 euro'; Tagli = @('1 euro', '2 euro') }
    @{ Serie = 'Paesi Bassi|1'; Donor = '50 cent'; Tagli = $Cents }
    @{ Serie = 'Paesi Bassi|1'; Donor = '1 euro'; Tagli = @('1 euro', '2 euro') }
    @{ Serie = 'Paesi Bassi|2'; Donor = '1 cent'; Tagli = $AllCoins }
    @{ Serie = 'Portogallo|1'; Donor = '1 cent'; Tagli = @('1 cent', '2 cent', '5 cent') }
    @{ Serie = 'Slovacchia|1'; Donor = '2 cent'; Tagli = @('1 cent', '2 cent', '5 cent') }
    @{ Serie = 'Slovacchia|1'; Donor = '2 euro'; Tagli = @('1 euro', '2 euro') }
    @{ Serie = "$Vat|1"; Donor = '2 euro'; Tagli = $AllCoins }
    @{ Serie = "$Vat|2"; Donor = '10 cent'; Tagli = $Cents }
    @{ Serie = "$Vat|3"; Donor = '5 cent'; Tagli = @('1 cent', '2 cent', '5 cent') }
    @{ Serie = "$Vat|3"; Donor = '2 euro'; Tagli = @('1 euro', '2 euro') }
    @{ Serie = "$Vat|4"; Donor = '20 cent'; Tagli = @('10 cent', '20 cent', '50 cent') }
    @{ Serie = "$Vat|4"; Donor = '2 euro'; Tagli = @('1 euro', '2 euro') }
    @{ Serie = "$Vat|5"; Donor = '1 cent'; Tagli = $AllCoins }
    @{ Serie = "$Vat|6"; Donor = '2 cent'; Tagli = @('1 cent', '2 cent', '5 cent') }
    @{ Serie = "$Vat|6"; Donor = '50 cent'; Tagli = @('10 cent', '20 cent', '50 cent') }
)
# Ultimo anno di una serie quando le monete datate si sovrappongono alla serie successiva: il
# Vaticano ha coniato monete di Giovanni Paolo II ANCHE datate 2005 (type Numista 2002-2005),
# oltre alla Sede Vacante 2005 (serie 2). Chiave "paese|ordine_cronologico".
$EndOverrides = @{ "Citt$([char]0xE0) del Vaticano|1" = 2005 }

# Primo anno con monete DATATE per paese (anno d'inizio della prima serie, per l'elenco degli anni
# nel pannello di collezione): ingresso nell'euro, o il 1999 per chi ha coniato monete datate
# prima del 2002 (Belgio, Finlandia, Francia, Paesi Bassi, Spagna; Monaco 2001). Fatti pubblici,
# NON dati Numista (i valori sono stati confrontati coi type Numista, ma sono noti da sempre):
# restano quindi anche con -ExcludeNumista. Bulgaria: nessun type Numista, ingresso nel 2026.
$FirstDatedYear = @{
    'Andorra' = 2014; 'Austria' = 2002; 'Belgio' = 1999; 'Bulgaria' = 2026; 'Cipro' = 2008; 'Croazia' = 2023
    'Estonia' = 2011; 'Finlandia' = 1999; 'Francia' = 1999; 'Germania' = 2002; 'Grecia' = 2002; 'Irlanda' = 2002
    'Italia' = 2002; 'Lettonia' = 2014; 'Lituania' = 2015; 'Lussemburgo' = 2002; 'Malta' = 2008; 'Monaco' = 2001
    'Paesi Bassi' = 1999; 'Portogallo' = 2002; 'San Marino' = 2002; 'Slovacchia' = 2009; 'Slovenia' = 2007; 'Spagna' = 1999
    "Citt$([char]0xE0) del Vaticano" = 2002
}

$series = @(Read-Jsonl 'ec_national_sides.jsonl')
$numista = if ($ExcludeNumista) { @() } else { @(Read-Jsonl 'numista_divisional.jsonl') }
$ecb = @{}
foreach ($d in (Read-Jsonl 'ecb_national_sides_coin_descriptions.jsonl')) { $ecb["$($d.paese)|$($d.taglio)"] = $d }

function Get-SeriesStart($s) {
    if ($s.ordine_cronologico -eq 1) { return $NegInf }
    $key = "$($s.paese)|$($s.ordine_cronologico)"
    if ($StartOverrides.ContainsKey($key)) { return [int]$StartOverrides[$key] }
    if ($s.intestazione_raw -match '(\d{4})') { return [int]$Matches[1] }
    throw "Anno d'inizio sconosciuto per $key (intestazione '$($s.intestazione_raw)'): aggiungerlo a `$StartOverrides"
}

function Get-Overlap([int]$a1, [int]$a2, [int]$b1, [int]$b2) {
    [Math]::Max(0, [Math]::Min($a2, $b2) - [Math]::Max($a1, $b1) + 1)
}

function Get-TypeYears($t) {
    $start = $t.anno_inizio; $end = $t.anno_fine
    if ($null -eq $start -or $null -eq $end) {
        $years = @($t.tirature_per_anno | ForEach-Object { $_.anno })
        if ($years.Count -eq 0) { throw "Type N#$($t.numista_id) senza anni" }
        $m = $years | Measure-Object -Minimum -Maximum
        if ($null -eq $start) { $start = $m.Minimum }
        if ($null -eq $end) { $end = $m.Maximum }
    }
    return @([int]$start, [int]$end)
}

# Intervalli: per (paese, taglio) le serie partecipanti, in ordine, con inizio e fine.
function Get-Participants([string]$paese, [string]$taglio) {
    $all = @($series | Where-Object { $_.paese -eq $paese } | Sort-Object ordine_cronologico)
    $part = @($all | Where-Object {
            $_.immagini.Count -eq 0 -or @($_.immagini | Where-Object { $_.taglio -eq $taglio }).Count -gt 0
        })
    $result = @()
    for ($i = 0; $i -lt $part.Count; $i++) {
        $end = if ($i + 1 -lt $part.Count) { (Get-SeriesStart $part[$i + 1]) - 1 } else { $PosInf }
        $result += [pscustomobject]@{ Series = $part[$i]; Start = (Get-SeriesStart $part[$i]); End = $end }
    }
    return , $result
}

# Anni in cui un taglio di una serie esiste: dal primo anno della serie (il primo anno datato del paese
# per la prima serie) fino all'anno prima della serie successiva; $null = serie ancora aperta.
# Per il pannello di collezione: l'utente sceglie l'anno da questa lista invece di scriverlo.
function Get-YearRange([string]$paese, [string]$taglio, [int]$ordine) {
    $parts = Get-Participants $paese $taglio   # (assegnato, non in @(...): la funzione restituisce l'array avvolto)
    $p = $parts | Where-Object { $_.Series.ordine_cronologico -eq $ordine } | Select-Object -First 1
    if (-not $p) { throw "Serie $paese #$ordine senza intervallo per $taglio" }
    $start = if ($p.Start -eq $NegInf) { [int]$FirstDatedYear[$paese] } else { [int]$p.Start }
    $end = if ($EndOverrides.ContainsKey("$paese|$ordine")) { [int]$EndOverrides["$paese|$ordine"] } elseif ($p.End -eq $PosInf) { $null } else { [int]$p.End }
    return @($start, $end)
}

# Tirature decise a mano: ogni riga va all'unica serie con quel numero (ordine dell'app o numero ufficiale: per Belgio,
# Francia e Spagna sono diversi) che ha quel taglio in quell'anno. Zero o due serie = errore, mai una scelta a caso.
function Get-HomeSeries($row) {
    $homes = @($series | Where-Object {
            $_.paese -eq $row.paese -and ($_.ordine_cronologico -eq $row.serie -or $_.numero_serie_ipotesi -eq $row.serie) -and
            @($_.immagini | Where-Object { $_.taglio -eq $row.taglio }).Count -gt 0
        } | Where-Object {
            $r = Get-YearRange $row.paese $row.taglio $_.ordine_cronologico
            $row.anno -ge $r[0] -and ($null -eq $r[1] -or $row.anno -le $r[1])
        })
    if ($homes.Count -ne 1) { throw "Riga senza una serie sola ($($homes.Count)): $($row.paese) $($row.serie) $($row.taglio) $($row.anno)" }
    return $homes[0]
}
$corrections = @{}   # "paese|ordine|taglio" -> righe
$moves = @{}         # "paese|taglio|anno" -> righe "sposta": il numero va tolto da dove Numista lo mette
$correctionRows = if ($ExcludeNumista) { @() } else { @(Read-Jsonl 'regular_mintage_corrections.jsonl') }
foreach ($c in $correctionRows) {
    $key = "$($c.paese)|$((Get-HomeSeries $c).ordine_cronologico)|$($c.taglio)"
    if (-not $corrections.ContainsKey($key)) { $corrections[$key] = @() }
    $corrections[$key] += $c
    if ($c.decisione -eq 'sposta') { $moves["$($c.paese)|$($c.taglio)|$($c.anno)"] = @{ Row = $c; Target = $key; Removed = 0 } }
}

# Monete non coniate: qualita nulla = nessuna finitura, zecche = solo quelle (Germania).
$notMinted = @{}     # "paese|ordine|taglio" -> righe
$notMintedRows = if ($ExcludeNumista) { @() } else { @(Read-Jsonl 'regular_not_minted.jsonl') }
foreach ($n in $notMintedRows) {
    $key = "$($n.paese)|$((Get-HomeSeries $n).ordine_cronologico)|$($n.taglio)"
    if (-not $notMinted.ContainsKey($key)) { $notMinted[$key] = @() }
    $notMinted[$key] += $n
}
$notMintedWritten = 0

# type -> serie assegnata, per (paese, taglio): chiave "paese|taglio" -> lista di {Type, Participant, Overlap}
$assignments = @{}
$unassigned = @()
foreach ($grp in ($numista | Group-Object { "$($_.paese)|$($_.taglio)" })) {
    $first = $grp.Group[0]
    $participants = Get-Participants $first.paese $first.taglio
    $list = @()
    foreach ($t in $grp.Group) {
        $years = Get-TypeYears $t
        $best = $null; $bestOverlap = 0
        foreach ($p in $participants) {
            $ov = Get-Overlap $years[0] $years[1] $p.Start $p.End
            if ($ov -ge $bestOverlap -and $ov -gt 0) { $best = $p; $bestOverlap = $ov }   # a parità, la serie più recente
        }
        if ($null -eq $best -or $best.Series.immagini.Count -eq 0) {
            $unassigned += "N#$($t.numista_id) $($t.paese) $($t.taglio) $($years[0])-$($years[1])"
            continue
        }
        $list += [pscustomobject]@{ Type = $t; Series = $best.Series; Overlap = $bestOverlap }
    }
    $assignments[$grp.Name] = $list
}

# Anni la cui tiratura la fonte divide tra zecche di PAESI diversi (oggi solo Grecia 2002: zecca
# nazionale + Parigi/Madrid/Finlandia per i pezzi aggiuntivi): per_zecca della pipeline, ridotto ai
# gruppi con una zecca nota e almeno una tiratura. Le zecche dello stesso paese non contano come
# divisione (5 zecche tedesche, due voci romane, "FI"/"Fi" finlandesi): qui basta riconoscere le
# tedesche, l'app applica comunque la regola completa con MintNames.kt (yearMintParts).
function Get-MintCountryKey([string]$mint) {
    if ($mint -match '^(Berlin|Munich|Hamburg Mint|State Mint)') { return 'Germany' }
    return $mint
}

function Get-MintSplit($row) {
    $groups = @($row.per_zecca | Where-Object {
            @($_.zecche_anno | Where-Object { $_ }).Count -gt 0 -and
            ($null -ne $_.tiratura_standard -or $null -ne $_.tiratura_bu -or $null -ne $_.tiratura_proof)
        })
    $countries = @($groups | ForEach-Object { (@($_.zecche_anno | ForEach-Object { Get-MintCountryKey $_ }) | Sort-Object -Unique) -join '+' } | Sort-Object -Unique)
    if ($countries.Count -lt 2) { return @() }
    $result = @()
    foreach ($g in $groups) {
        $s = [ordered]@{ zecche = @($g.zecche_anno | Where-Object { $_ } | Select-Object -Unique) }
        if ($null -ne $g.tiratura_standard) { $s['standard'] = [long]$g.tiratura_standard }
        if ($null -ne $g.tiratura_bu) { $s['bu'] = [long]$g.tiratura_bu }
        if ($null -ne $g.tiratura_proof) { $s['proof'] = [long]$g.tiratura_proof }
        $result += [pscustomobject]$s
    }
    return , $result
}

function Clean([string]$text) {
    if ([string]::IsNullOrWhiteSpace($text)) { return $null }
    return $text.Trim()
}

# Autore del lato nazionale: il campo consolidato della pipeline (`autore_retro`: tabella ufficiale
# EC/BCE/BSI/banche centrali > Numista designers > incisore Numista). Il livello 'certo' vince sul grezzo
# Numista; il 'probabile' (l'incisore Numista usato come ipotesi) si esporta solo se Numista non ha un
# designer suo e con `disegnatore_probabile = $true`: l'app lo mostra in corsivo con la nota "ruolo
# approssimativo" (scelta del proprietario, 2026-10-18; prima non si mostrava affatto). Senza il campo
# (file vecchio) si ripiega sul grezzo Numista.
function Get-DesignerInfo($type) {
    $name = Clean $type.autore_retro
    if ($name -and $type.autore_retro_livello -eq 'certo') { return @{ name = $name; probable = $false } }
    $raw = Clean $type.disegnatore_retro_raw
    if ($name -and $type.autore_retro_livello -eq 'probabile' -and -not $raw) { return @{ name = $name; probable = $true } }
    return @{ name = $raw; probable = $false }
}

function Clean-Mints([string]$raw) {
    if ([string]::IsNullOrWhiteSpace($raw)) { return $null }
    $parts = @($raw -split ';' | ForEach-Object { $_.Trim() } | Where-Object { $_ } | Select-Object -Unique)
    if ($parts.Count -eq 0) { return $null }
    return ($parts -join '; ')
}

$qualityOrder = @('STANDARD', 'BU', 'PROOF')
$report = @()
foreach ($s in $series) {
    foreach ($img in $s.immagini) {
        $key = "$($s.paese)|$($img.taglio)"
        $mine = @()
        if ($assignments.ContainsKey($key)) {
            $mine = @($assignments[$key] | Where-Object { $_.Series.ordine_cronologico -eq $s.ordine_cronologico })
        }

        # tirature: unione delle righe dei type assegnati, una voce per (anno, qualità) non nulla
        $tirature = @()
        $seen = @{}
        foreach ($m in $mine) {
            foreach ($row in $m.Type.tirature_per_anno) {
                $values = @{ STANDARD = $row.tiratura_standard; BU = $row.tiratura_bu; PROOF = $row.tiratura_proof }
                foreach ($q in $qualityOrder) {
                    if ($null -eq $values[$q]) { continue }
                    $k = "$($row.anno)|$q"
                    if ($seen.ContainsKey($k)) {
                        # Lo stesso (anno, qualità) in due type: non è un doppione ma due monete diverse
                        # dello stesso anno (Germania 20 cent 2007: type 2002-2007 con la sola F, 200.000, e
                        # type 2007+ con le cinque zecche, 108,9 milioni). Si SOMMA: tenere la prima mostrava
                        # 200.000 per un anno da 109 milioni.
                        $tirature[$seen[$k]].tiratura += [long]$values[$q]
                        Write-Warning "Stesso anno e qualità in due type, sommati: $key $k (N#$($m.Type.numista_id))"
                        continue
                    }
                    $seen[$k] = $tirature.Count
                    $tirature += [pscustomobject][ordered]@{ anno = [int]$row.anno; quality = $q; tiratura = [long]$values[$q] }
                }
            }
        }

        # Correzioni: prima si tolgono i numeri spostati altrove, poi si scrivono quelli decisi.
        $imageKey = "$($s.paese)|$($s.ordine_cronologico)|$($img.taglio)"
        $tirature = @($tirature | Where-Object {
                $move = $moves["$key|$($_.anno)"]
                $away = $move -and $move.Target -ne $imageKey -and $_.tiratura -eq $move.Row.tiratura
                if ($away) { $move.Removed++ }
                -not $away
            })
        $mintageSources = @()
        foreach ($c in @($corrections[$imageKey] | Where-Object { $_ })) {
            $old = $tirature | Where-Object { $_.anno -eq $c.anno -and $_.quality -eq $c.qualita } | Select-Object -First 1
            $expected = if ($c.decisione -eq 'correggi') { $c.numista } else { $null }
            $was = if ($old) { $old.tiratura } else { $null }
            if ($was -ne $expected -and $was -ne $c.tiratura) {
                Write-Warning "Numista e' cambiata, correzione da rivedere: $imageKey $($c.anno) $($c.qualita) era '$expected', ora '$was', si scrive $($c.tiratura)"
            }
            if ($old) { $old.tiratura = [long]$c.tiratura }
            else { $tirature += [pscustomobject][ordered]@{ anno = [int]$c.anno; quality = $c.qualita; tiratura = [long]$c.tiratura } }
            # Senza type (Monaco 2025, centesimi) il numero Numista si accredita qui: nei crediti deve restare "Numista N#...".
            if ($c.fonte_sigla) { $mintageSources += $c.fonte_sigla } elseif ($mine.Count -eq 0) { $mintageSources += "numista:$($c.numista_id)" }
        }
        # Dalla fonte che da' piu' numeri; a parita' l'ordine alfabetico, cosi' l'asset non cambia da una corsa all'altra.
        $mintageSources = @($mintageSources | Group-Object | Sort-Object @{ Expression = 'Count'; Descending = $true }, Name | ForEach-Object { $_.Name })
        $tirature = @($tirature | Sort-Object anno, @{ Expression = { $qualityOrder.IndexOf($_.quality) } })

        # Un numero vince sempre: se la moneta "non coniata" ne ha uno il simbolo non si scrive, e il caso va guardato.
        $nonConiate = @()
        foreach ($n in @($notMinted[$imageKey] | Where-Object { $_ } | Sort-Object anno)) {
            $entry = [ordered]@{ anno = [int]$n.anno }
            if ($n.qualita) { $entry['quality'] = $n.qualita }
            if ($n.zecche) { $entry['zecche'] = @($n.zecche) }
            elseif (@($tirature | Where-Object { $_.anno -eq $n.anno -and (-not $n.qualita -or $_.quality -eq $n.qualita) }).Count -gt 0) {
                Write-Warning "Non coniata secondo la fonte, ma un numero c'e': $imageKey $($n.anno) ($($n.fonte))"
                continue
            }
            $nonConiate += [pscustomobject]$entry
        }
        $notMintedWritten += $nonConiate.Count

        # zecca per anno: solo per gli anni con una tiratura (sono quelli della tabella "by year"),
        # una voce per anno con le zecche certe (zecche_anno) e/o probabili (zecche_anno_probabili);
        # senza voce = zecca non nota. Campi vuoti omessi (il default dell'app è la lista vuota).
        $zecchePerAnno = @()
        $seenYears = @{}
        $tirYears = @{}
        foreach ($t in $tirature) { $tirYears[[int]$t.anno] = $true }
        foreach ($m in $mine) {
            foreach ($row in $m.Type.tirature_per_anno) {
                $anno = [int]$row.anno
                if (-not $tirYears.ContainsKey($anno) -or $seenYears.ContainsKey($anno)) { continue }
                $cert = @($row.zecche_anno | Where-Object { $_ } | Select-Object -Unique)
                $prob = @($row.zecche_anno_probabili | Where-Object { $_ } | Select-Object -Unique)
                if ($cert.Count -eq 0 -and $prob.Count -eq 0) { continue }
                $seenYears[$anno] = $true
                $entry = [ordered]@{ anno = $anno }
                if ($cert.Count -gt 0) { $entry['zecche'] = $cert }
                if ($prob.Count -gt 0) { $entry['probabili'] = $prob }
                $split = Get-MintSplit $row
                if ($split.Count -gt 0) { $entry['per_zecca'] = $split }
                $zecchePerAnno += [pscustomobject]$entry
            }
        }
        $zecchePerAnno = @($zecchePerAnno | Sort-Object anno)

        # type principale: più anni nella serie, a parità il più recente
        $main = $null
        if ($mine.Count -gt 0) {
            $main = ($mine | Sort-Object @{ Expression = 'Overlap'; Descending = $true }, @{ Expression = { $_.Type.anno_inizio }; Descending = $true } | Select-Object -First 1).Type
        }

        $descrizione = $null; $descFonte = $null; $fonteUrl = $null
        if ($main) {
            $descrizione = Clean $main.descrizione_retro
            if ($descrizione) { $descFonte = 'numista'; $fonteUrl = [string]$main.numista_url }
        }
        if (-not $descrizione -and ($NoEcbFallbackSources -notcontains $s.fonte_dati)) {
            $e = $ecb[$key]
            if ($e -and (Clean $e.descrizione_taglio)) {
                $descrizione = Clean $e.descrizione_taglio; $descFonte = 'ecb'; $fonteUrl = [string]$e.url_fonte
                $marker = $EcbTextStart["$($s.paese)|$($s.ordine_cronologico)"]
                if ($marker) {
                    $from = $descrizione.IndexOf($marker)
                    if ($from -lt 0) { throw "EcbTextStart: '$marker' non c'e' piu' nel testo BCE di $key" }
                    $descrizione = $descrizione.Substring($from)
                }
            }
        }
        $manual = $ManualTexts | Where-Object { $_.Serie -eq "$($s.paese)|$($s.ordine_cronologico)" -and $_.Tagli -contains $img.taglio } | Select-Object -First 1
        if ($manual) { $descrizione = $manual.Testo; $descFonte = $manual.Fonte; $fonteUrl = $manual.Url }

        $yearRange = Get-YearRange $s.paese $img.taglio $s.ordine_cronologico
        $designer = if ($main) { Get-DesignerInfo $main } else { @{ name = $null; probable = $false } }
        $extra = [ordered]@{
            descrizione      = $descrizione
            descrizione_fonte = $descFonte
            fonte_url        = $fonteUrl
            numista_id       = if ($main) { [int]$main.numista_id } else { $null }
            zecca_fisica_raw = if ($main) { Clean-Mints $main.zecca_fisica_raw } else { $null }
            incisore_raw     = if ($main) { Clean $main.incisore_retro_raw } else { $null }
            disegnatore_raw  = if ($main) { $designer.name } else { $null }
            disegnatore_probabile = if ($main) { [bool]$designer.probable } else { $false }
            tirature         = $tirature
            zecche_per_anno  = $zecchePerAnno
            anno_inizio      = $yearRange[0]
            anno_fine        = $yearRange[1]
        }
        if ($mintageSources.Count -gt 0) { $extra['fonti_tirature'] = $mintageSources }
        if ($nonConiate.Count -gt 0) { $extra['non_coniate'] = $nonConiate }
        foreach ($name in $extra.Keys) {
            $img | Add-Member -NotePropertyName $name -NotePropertyValue $extra[$name] -Force
        }

        $report += [pscustomobject]@{
            Serie = "$($s.paese) #$($s.ordine_cronologico)"; Taglio = $img.taglio
            Types = ($mine | ForEach-Object { "N#$($_.Type.numista_id)" }) -join ' '
            Righe = $tirature.Count; Desc = $descFonte
            ZecchePerAnno = $zecchePerAnno.Count; Zecca = [bool]$extra.zecca_fisica_raw; Inc = [bool]$extra.incisore_raw; Dis = [bool]$extra.disegnatore_raw
        }
    }
}

foreach ($k in $moves.Keys) {
    if ($moves[$k].Removed -gt 1) { throw "Spostamento ambiguo: $k ha $($moves[$k].Removed) numeri uguali" }
    if ($moves[$k].Removed -eq 0) { Write-Warning "Spostamento: $k non c'e' piu' nella serie di partenza (Numista l'ha gia' sistemato?)" }
}
Write-Host "Tirature decise a mano: $($correctionRows.Count) numeri; monete non coniate: $notMintedWritten di $($notMintedRows.Count)"

# Testo condiviso tra i tagli con lo stesso disegno (vedi $SameDesign). Solo da testi Numista: il testo BCE è già
# scritto per taglio ("The 5 cent coin features...") e non si copia.
$sharedChanged = 0
foreach ($g in $SameDesign) {
    $paese, $ordine = $g.Serie -split '\|'
    $serie = $series | Where-Object { $_.paese -eq $paese -and [string]$_.ordine_cronologico -eq $ordine } | Select-Object -First 1
    if (-not $serie) { throw "SameDesign: serie $($g.Serie) inesistente" }
    $donor = $serie.immagini | Where-Object { $_.taglio -eq $g.Donor } | Select-Object -First 1
    if (-not $donor) { throw "SameDesign: $($g.Serie) non ha il taglio $($g.Donor)" }
    if ($donor.descrizione_fonte -ne 'numista' -or -not $donor.descrizione) { continue }
    foreach ($im in $serie.immagini) {
        if ($im.taglio -eq $g.Donor -or $g.Tagli -notcontains $im.taglio) { continue }
        if ($im.descrizione -ne $donor.descrizione) {
            $im.descrizione = $donor.descrizione
            $im.descrizione_fonte = $donor.descrizione_fonte
            $im.fonte_url = $donor.fonte_url
            $sharedChanged++
        }
    }
}
Write-Host "Testi condivisi tra tagli con lo stesso disegno: $sharedChanged tagli aggiornati"

$json = ConvertTo-Json -InputObject @($series) -Compress -Depth 8
[System.IO.File]::WriteAllText($Output, $json, [System.Text.UTF8Encoding]::new($false))

Write-Host "Scritto $Output ($([Math]::Round($json.Length / 1KB)) KB, $($series.Count) serie, $($report.Count) tagli)"
Write-Host ("Tagli con tirature: {0}; descrizione Numista: {1}; descrizione BCE: {2}; senza descrizione: {3}" -f
    @($report | Where-Object { $_.Righe -gt 0 }).Count,
    @($report | Where-Object { $_.Desc -eq 'numista' }).Count,
    @($report | Where-Object { $_.Desc -eq 'ecb' }).Count,
    @($report | Where-Object { -not $_.Desc }).Count)
if ($unassigned.Count -gt 0) { Write-Host "Type Numista non abbinati a nessuna immagine (attesi: serie senza foto):"; $unassigned | ForEach-Object { Write-Host "  $_" } }
$noNumista = @($report | Where-Object { -not $_.Types })
if (-not $ExcludeNumista -and $noNumista.Count -gt 0) {
    Write-Host "Tagli senza type Numista (ripiego BCE o nulla):"
    $noNumista | ForEach-Object { Write-Host ("  {0} {1} -> {2}" -f $_.Serie, $_.Taglio, $(if ($_.Desc) { $_.Desc } else { 'nessun testo' })) }
}
