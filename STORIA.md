# euro-coins-app: storia e dettagli

Questo file era il CLAUDE.md completo fino al 2026-12-20, spostato qui INTATTO per non caricarlo per intero in ogni chat
(circa 100 mila token). Le regole e le decisioni in vigore sono in CLAUDE.md, in breve; qui c'è il perché, i mockup scartati,
le prove sul telefono e i dettagli di ogni funzione. **Non si legge tutto**: si cerca la sezione o la parola che serve
(`grep -n` sulle intestazioni o sul nome della funzione). **Dove questo file e CLAUDE.md non coincidono vale CLAUDE.md.**
Le decisioni nuove si scrivono in CLAUDE.md (una riga) e, se serve il racconto, qui in fondo alla sezione giusta.


## Scopo del progetto

App Android per sfogliare il catalogo delle monete da 2€ commemorative
dell'Eurozona (2004-oggi) e, da settembre 2026, anche le serie divisionali
(1 cent - 2 euro) per paese — "Regular Issues" nella Home. Consuma i
dataset prodotti dalla pipeline dati in un repo separato —
**[euro-coins-data-pipeline](../euro-coins-data-pipeline)** — e non fa
scraping né validazione dati di persona: quella responsabilità resta
interamente nella pipeline.

## Come i dati arrivano nell'app

1. La pipeline produce `data/processed/coins_with_mintages.jsonl` (i record
   BCE/Wikipedia/EUR-Lex-Cellar di `ecb_coins.jsonl` — schema pydantic
   `MonetaCommemorativa`, vedi `src/models.py` in quel repo — arricchiti con
   le tirature per finitura da Numista, `tiratura_numista_*`). È il file da
   usare, non `ecb_coins.jsonl` da solo: è un suo superset, stessi 584
   record più questi campi.
2. Quel JSONL viene esportato come array JSON unico in
   `app/src/main/assets/coins.json` (vedi comando sotto). **Non è generato
   automaticamente da uno script di questo repo** — va rieseguito a mano
   quando il dataset della pipeline cambia:

   ```bash
   python -c "
   import json
   records = [json.loads(l) for l in open(r'..\euro-coins-data-pipeline\data\processed\coins_with_mintages.jsonl', encoding='utf-8')]
   json.dump(records, open('app/src/main/assets/coins.json', 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
   "
   ```

   Se `python` non è disponibile sulla macchina (capitato: solo lo stub
   Microsoft Store su `PATH`), lo stesso risultato in PowerShell:

   ```powershell
   $records = Get-Content "..\euro-coins-data-pipeline\data\processed\coins_with_mintages.jsonl" -Encoding UTF8 | ForEach-Object { $_ | ConvertFrom-Json }
   $json = $records | ConvertTo-Json -Compress -Depth 5
   [System.IO.File]::WriteAllText("app\src\main\assets\coins.json", $json, [System.Text.UTF8Encoding]::new($false))
   ```

   Differenza innocua rispetto all'output Python: `ConvertTo-Json` esegue
   l'escape di alcuni caratteri come l'apice (diventa la sequenza `'`)
   che Python lascerebbe letterale — JSON valido in entrambi i casi,
   kotlinx.serialization li legge identici.

   **Autore del lato nazionale (2026-10-16)**: la pipeline ha un campo unico `autore_retro` (+ `_livello`,
   `_fonte`, `_nota`, su `main` della pipeline dal 2026-11-29): il designer se una fonte ufficiale
   (BCE, Commissione, Gazzetta, Banka Slovenije) o Numista `designers` lo dichiara, altrimenti l'incisore
   Numista come livello "probabile". `disegnatore_retro_raw` e `incisore_retro_raw` restano i grezzi Numista.
   **Non si rifà l'export di `coins.json`** per averlo (annullerebbe le correzioni a mano delle 2026, della
   foto di Monaco 2025, ecc.): si rilancia

   ```powershell
   powershell -NoProfile -ExecutionPolicy Bypass -File scripts\merge-commemorative-designers.ps1
   ```

   che aggiunge SOLO `autore_retro` e `autore_retro_livello` a ogni record, abbinando per (paese, anno,
   tema); lo script si ferma se il dataset non ha `autore_retro` (cartella o branch sbagliati). **Gli script
   leggono la CARTELLA della pipeline, qualunque branch sia in checkout: nessun push serve all'app.**
   `CoinJson.toEntity()` mostra come Designer l'`autore_retro` "certo", e il "probabile" solo se Numista non ha un designer suo (vedi sotto, "Designer incerto"); altrimenti il
   grezzo Numista (`Coin.disegnatoreRetroRaw` tiene il valore mostrato: nessuna migrazione Room). `export-regular-issues.ps1` fa lo stesso per i tagli
   (`Get-DesignerInfo`). **Fonti nazionali (2026-10-18)**: la pipeline (commit d2da663, su `main` dal 2026-11-29) ha importato dalle banche
   centrali/zecche/ministeri 58 commemorative e 89 tagli Regular (`autore_retro_fonte` = `banca_centrale`, URL e frase nella nota;
   ricerca e CSV in `C:\Users\mik16\EuroCoins-release\designers\`, `LEGGIMI.md`). Non si citano nell'app. Risultato:
   **525/613 commemorative con un nome (377 certi + 148 probabili)** e **287/303 tagli Regular (257 + 30 probabili)**; prima
   319 e 176 (e 182/25 senza il campo consolidato). Buchi: 88 commemorative (le 29 del 2026 in parte, Andorra, Monaco, Francia…).
   **Designer incerto** (2026-10-18/19, quattro giri di mockup con il proprietario): l'etichetta è SEMPRE "Designer" e il nome ha lo
   stesso aspetto di un nome certo; un nome "probabile" (le fonti nominano l'incisore e non dicono se ha ideato il disegno) ha in più
   un cerchio con il punto esclamativo in BRONZO (`Icons.Outlined.ErrorOutline`, `colorScheme.secondary`) accanto all'etichetta
   (`DesignerValue`, `ui/detail/DesignerCredit.kt`); il tocco sulla riga apre il dialog "About this credit" (la stessa icona accanto al
   titolo; "The sources credit this artist, but the role may be approximate." / "Got it", due righe con "may be approximate."
   unito da spazi non separabili; prima erano quattro, poi tre con "approximate." da solo a capo); un'etichetta "Designer" con l'icona accanto sembrava non allineata al nome, quindi a
   sinistra c'è uno spazio vuoto grande come l'icona che la tiene centrata; senza nome "Designer: —". **Storia**: icona ⓘ attaccata al nome (spostava il nome), poi nome in corsivo con
   "Designer ⓘ" verdigris (troppi segnali), poi solo l'ⓘ verde: il proprietario ha notato che chi guarda la legge come "maggiori
   informazioni sul designer" e non nota che alcuni nomi ce l'hanno e altri no. **Il bronzo era già nella palette** (`secondary`, solo
   decorativo: euro del segnaposto, icone `€` delle righe); qui prende il significato "attenzione", è il suo unico uso (non il rosso del
   distruttivo). Scartati: triangolo (dice "errore", ma il nome non è sbagliato), punto interrogativo verde (si confonde con un aiuto
   generico), icona tonale, etichetta con una domanda, corsivo.
   Dato: `Coin.autoreRetroLivello` (colonna nullable dalla v12, `MIGRATION_11_12`) e `RegularIssueImage.disegnatoreProbabile` (blob JSON,
   default false); un probabile non cancella mai un designer Numista già presente. Scartate l'etichetta neutra "Credited to" e una nota
   fissa sotto il nome. **zwei-euro.com NON c'è più** (2026-10-16): per ~250 monete era l'unica fonte, ma la sua
   nota legale ammette copie solo per uso privato non commerciale e la pipeline l'ha rimossa; per una
   settimana scarsa di prove l'app (non pubblicata) li aveva avuti (566 monete), tolti prima del push.
   Buchi: nessuna fonte ufficiale o Numista per 109 commemorative con "—" (le 29 del 2026, Andorra, Monaco,
   Francia, ecc.). **Solo il Designer in interfaccia** (2026-10-18, decisione del proprietario: "l'unica figura che vorrò esporre sarà quella del designer"): la scheda DETAILS mostra Mint e Designer (`DetailsSection(mint, designer)`, etichetta "Designers" con più nomi), l'Engraver NON si mostra più. Storia: prima due colonne Engraver/Designer, poi (2026-10-16, mockup) una riga unica con `creditRoles()`/`sameCredit()`, tolta perché i dati dicono che i due ruoli sono quasi sempre la stessa persona (251 commemorative su 328 con entrambi i nomi) e il proprietario vuole un solo ruolo. L'incisore resta nel database e nel JSON (`incisoreRetroRaw`, `incisore_raw`), solo non si mostra. Conseguenza accettata: dove c'è il solo incisore (17 commemorative, 111 tagli Regular) compare "—" finché la ricerca su fonti nazionali non trova il designer; ordine deciso: prima le Regular (fatto di serie, circa 20 ricerche), poi le commemorative paese per paese. Le fonti trovate si tengono nel dataset (URL e frase, in pipeline) ma non si citano nell'app.

3. A ogni avvio `CoinRepository.ensureSeeded()` confronta l'hash SHA-256
   dell'asset con quello salvato (SharedPreferences `dataset`): se è il primo
   avvio o l'asset è cambiato, ripopola il database Room locale (`coins.db`)
   in una transazione (`CoinDao.replaceAll`), altrimenti non fa nulla. Senza
   questo, un telefono che aveva già seminato una versione precedente
   mostrava per sempre i dati vecchi. **Gli id delle monete vengono
   rigenerati a ogni ripopolamento**: i futuri dati utente (posseduta,
   qualità, prezzo) NON vanno agganciati a `Coin.id` ma a una chiave naturale
   stabile, in una tabella separata.
4. **Le immagini non sono bundlate nell'APK**: vengono caricate on-demand
   con Coil direttamente dagli URL originali della fonte
   (`Coin.urlImmagineFonte`, salvato così com'era in `data/processed/`),
   con cache su disco automatica di Coil dopo il primo caricamento (dal
   2026-12-26 anche in anticipo, in Wi-Fi: § Foto più veloci). Scelta
   deliberata (vedi conversazione che ha avviato questo repo): APK leggero
   a scapito di richiedere rete la prima volta che si vede un'immagine.
5. **Serie divisionali: tre file della pipeline, uniti da uno script.** La
   pipeline produce `data/processed/ec_national_sides.jsonl` (schema pydantic
   `SezioneSerieDivisionale`/`ImmagineTaglio`, vedi `src/models.py` in quel
   repo — una riga per "serie" nazionale delle monete 1c-2€, non per
   moneta), più due file per TAGLIO che da ottobre 2026 arricchiscono ogni
   immagine di serie: `numista_divisional.jsonl` (un record per type Numista:
   descrizione, incisore/disegnatore, zecca, tirature per anno e qualità) e
   `ecb_national_sides_coin_descriptions.jsonl` (testo BCE per paese+taglio,
   ripiego dove Numista non ha il type). Non è più un export diretto di un
   solo JSONL: l'unione è nello script, che scrive
   `app/src/main/assets/regular_issues.json`:

   ```powershell
   powershell -NoProfile -ExecutionPolicy Bypass -File scripts\export-regular-issues.ps1
   ```

   Stampa un riepilogo (tagli con tirature, fonte dei testi, type Numista
   non abbinati, tagli senza type) da leggere ogni volta che i dataset
   cambiano. Le regole di abbinamento per anni sono in § Regular Issues,
   MINTAGES. L'interruttore `-ExcludeNumista` esporta solo ciò che NON viene
   da Numista (testo BCE, niente tirature/zecca/incisore/disegnatore): è il
   piano B se il gate Numista (§ Backlog) obbligasse a toglierli. Lo script
   è in PowerShell perché su questa macchina non c'è Python; la logica di
   abbinamento sarebbe da spostare nella pipeline (§ Backlog).

   Il file completo pesa ~855 KB con la zecca per anno (era ~650; 330 senza Numista, era 130): le tirature sono la maggior parte
   (fino a 84 voci per taglio). Il `-Depth 8` dello script è necessario
   (serie → immagini → tirature → voce = 4 livelli, il margine è per
   campi futuri). Stesso meccanismo di seeding (`RegularIssueRepository.ensureSeeded()`,
   hash SHA-256 dell'asset, SharedPreferences separate `regular_issues_dataset`)
   e stessa scelta sulle immagini (hotlink, non bundlate).

   **L'asset COMMITTATO è l'export COMPLETO** (senza `-ExcludeNumista`: testo Numista,
   tirature, zecche per anno, incisore, disegnatore). **Decisione del proprietario del
   2026-10-05, che ribalta la precedente**: il repo `euro-coins-app` è PUBBLICO su GitHub
   (verificato il 2026-10-03; la pipeline è privata) e pubblicarvi dati Numista è
   distribuzione, che i Termini API vietano (§3/§11) — rischio noto e accettato
   consapevolmente (§ Backlog, "Gate da ricontrollare"), come per `coins.json`, già
   pubblicato con dati Numista. La cronologia git conserva comunque le versioni precedenti
   (ridotte): un eventuale ritorno al piano B vale solo da lì in poi. **Piano B sempre
   pronto**: `scripts\export-regular-issues.ps1 -ExcludeNumista` scrive l'export senza
   dati Numista (testo BCE soltanto) e l'app lo gestisce (card "—", niente riga Numista,
   `RegularIssuesAssetTest` salta i 7 test sui dati Numista); in quel caso va ricordato che
   installare sul telefono un'APK costruita con l'asset ridotto fa sembrare che tirature,
   zecche per anno e testi Numista manchino. Nell'app restano comunque visibili "Source:
   Numista N#…" e il link (§4 dei Termini API). Dopo ogni modifica ai dataset della pipeline
   si rilancia lo script (senza opzioni) e si committa l'asset.
## Stack tecnico

- Kotlin, Jetpack Compose (Material 3) — nessuna View/XML per la UI
- Room per la persistenza locale
- Coil 3 (`coil3.compose.AsyncImage`) per il caricamento immagini on-demand
- kotlinx.serialization per il parsing di `coins.json`
- Navigation Compose per la navigazione tra schermate
- Haze (`dev.chrisbanes.haze`) per il blur reale della barra flottante
- Credential Manager + Play Services Auth per il login Google del backup; Drive
  via REST diretto (nessuna libreria client Google)
- Coil con `coil-network-okhttp` (Coil 3 non include il client di rete)
- Google Play Billing 9.1 (`billing-ktx`) per il Pro (§ Pro e pubblicità; Mobile Ads e UMP tolti il 2026-12-19: l'app non ha pubblicità)
  per il Pro e la pubblicità (§ Pro e pubblicità)
- minSdk 26, target/compileSdk 37, AGP 9.4.0, Gradle 9.6.0 — stessi valori
  usati in BtAuto, per coerenza tra i progetti Android di questa macchina

Nessuna dependency injection framework (niente Hilt): singleton manuali in
`EuroCoinsApplication` + `viewModelFactory { initializer { ... } }` per i
ViewModel. Sufficiente per la dimensione attuale dell'app; da rivalutare se
cresce.

## Struttura del progetto

```
app/src/main/java/com/michele/eurocoins/
├── MainActivity.kt
├── EuroCoinsApplication.kt   # singleton di repository/database
├── data/
│   ├── Coin.kt               # @Entity Room
│   ├── CoinJson.kt           # forma di assets/coins.json + mapping a Coin
│   ├── CoinDao.kt
│   ├── CoinDatabase.kt
│   ├── CoinRepository.kt     # seeding da asset + esposizione Flow
│   ├── CountryNames.kt       # Coin.displayCountry() — nome paese in UI
│   ├── CoinTitle.kt          # Coin.displayTema() — titolo in UI (ordinali "550Th" → "550th")
│   ├── CoinCredits.kt        # Coin.displayMint()/displayEngraver()/displayDesigner()
│   ├── MintNames.kt          # zecca grezza → paese ("Rome" → "Italy"), solo in visualizzazione
│   ├── CountryFlags.kt       # Coin.flagEmoji() — bandiera da codice ISO
│   ├── CollectionProgress.kt # Progress (x / y possedute)
│   ├── CoinKey.kt            # Coin.stableKey — chiave stabile per la collezione
│   ├── CoinQuality.kt        # Standard / BU / Proof
│   ├── CollectionItem.kt     # @Entity: moneta posseduta in una qualità
│   ├── CollectionDao.kt
│   ├── Microstates.kt        # MICROSTATE_PAESI + Coin.isMicrostate (filtro "Hide microstates")
│   ├── RegularIssue.kt       # @Entity RegularIssueSeries + RegularIssueImage (TypeConverter JSON)
│   ├── RegularIssueJson.kt   # forma di assets/regular_issues.json + mapping a RegularIssueSeries
│   ├── RegularIssueDao.kt
│   ├── RegularIssueRepository.kt   # seeding da asset + esposizione Flow, dataset separato da CoinRepository
│   ├── RegularIssueCountryNames.kt # RegularIssueSeries.displayCountry() — mappa esaustiva (no zeccaRaw inglese qui)
│   ├── RegularIssueKey.kt    # RegularIssueSeries.stableKey — chiave stabile per la collezione (paese + ordineCronologico)
│   ├── RegularCollectionItem.kt # @Entity: taglio posseduto in un'annata+qualità+varietà + RegularCollectionEntry (bozza pannello)
│   ├── RegularVarieties.kt   # tabella fissa delle varietà (Grecia 2002 EFS), RegularIssueSeries.varietyFor()
│   ├── RegularCollectionDao.kt
│   ├── RegularMintageSummary.kt # summarizeMintages()/groupMintagesByYear() — logica pura, testata
│   ├── RegularYearMints.kt   # yearMintLabels(): etichette "Mint · …" per periodo (certa/probabile/non nota), logica pura, testata
│   ├── RegularSeriesDenominations.kt # denominationsOf(): gli 8 tagli di una serie, quelli invariati ereditati dalla precedente, ritagliati alla finestra di anni della serie
│   ├── RegularDenominationRows.kt # denominationRows(): le righe di un taglio in tutti i paesi (una per serie), per l'elenco di un taglio e le card Denominations
│   ├── RegularAllRows.kt     # allDenominationRows()/RegularAllSort/matchesAllQuery(): l'elenco di tutte le righe (scheda All), ordine e ricerca, logica pura, testata
│   ├── RegularIssueText.kt   # displayDescription() (senza la frase sul bordo esterno), seriesTitle()/seriesPeriod() — titoli e periodo delle serie
│   ├── MintLetters.kt        # tirature per lettera di zecca (Germania) da assets/mint_letters.json, asset opzionale; mintLetterCity()
│   ├── MintLetterTable.kt    # mintLetterTable()/formatCompactMintage(): la tabella a zecche affiancate, logica pura, testata
│   ├── backup/               # BackupFile, GoogleAccountManager, DriveBackupClient, BackupService
│   └── pro/                  # Pro: ProBilling (Play Billing), ProState (logica pura testata); niente pubblicità dal 2026-12-19
└── ui/
    ├── theme/                # palette "verdigris/bronzo" coerente col
    │                         # report di riconciliazione della pipeline dati
    ├── components/           # CollectionProgressBar, CollectionSheet (qualità + prezzo),
    │                         # RegularCollectionSheet (come CollectionSheet + selettore anno a griglia, Regular Issues),
    │                         # PriceFormat, FloatingSearchBar (vetro/Haze), FilterSheet,
    │                         # CoinThumbnailRing (anello, qualità di ridimensionamento e contrasto delle miniature),
    │                         # ThumbnailSharpen/DetailSharpen + UnsharpMask (nitidezza locale di miniature e foto grande del dettaglio, logica pura testata)
    ├── home/                 # ingresso: due tile (commemorative / regular issues)
    ├── browse/               # commemorative: Years / Countries / All
    ├── list/                 # elenco filtrato (CoinFilter), CoinListOptions, ricerca
    ├── regular/               # Regular Issues: schede Denominations/Countries/All + elenco di un taglio + serie del paese + collezione per taglio
    │                         # + RegularDenominationDetailScreen (dettaglio taglio, building
    │                         # block riusati da ui/detail/)
    ├── settings/             # SettingsScreen unificata + CatalogSettingsScreen (sottopagina Catalogs), SettingsViewModel, UserSettings (prefs `settings`)
    ├── backup/               # BackupSection (sezione account/backup di Settings), BackupViewModel
    ├── detail/                # dettaglio moneta, licenza/attribuzione immagine — DetailCard/
    │                         # SectionLabel/OwnedBadge/FooterLine/ValueLabel/DetailsSection
    │                         # esportati, riusati dal dettaglio taglio di Regular Issues
    └── navigation/           # home -> browse -> lista filtrata -> dettaglio; home -> regular issues -> dettaglio taglio; home -> backup
```

Navigazione: `HomeScreen` (start) → `BrowseScreen` (selettore Years /
Countries / All) → `CoinListScreen` filtrato per anno o paese (`CoinFilter`)
→ `CoinDetailScreen`. Years e Countries sono griglie di card; "All" è
l'elenco completo. **Emissioni comuni** (le 5 monete coniate congiuntamente
da tutti i paesi dell'Eurozona — 2007 Trattato di Roma, 2009 EMU, 2012 dieci
anni di euro, 2015 bandiera UE, 2022 Erasmus, `Coin.emissioneComune`): nella
griglia Years, l'anno con un'emissione comune ha **due card** invece di una
— quella normale (solo le monete del singolo paese, `CoinFilter.Year(year)`)
e una seconda identica con la pillola "COMMON ISSUE" (`CommonIssueBadge` in
`BrowseScreen.kt`) ancorata nell'angolo in alto a destra fuori dal flusso del
testo (`CoinFilter.Year(year, commonOnly = true)`) — in riga con la cifra
dell'anno cambiava l'altezza della card e rompeva l'allineamento con le
altre, scartato dopo un mockup. Nell'elenco (sia "All" sia per paese), le
monete di un'emissione comune hanno una piccola icona a globo accanto a
"Paese · Anno", tinta come quel testo (`primary`)
per leggersi come parte dell'etichetta invece che un accento nuovo. **Barra
flottante in basso** (dal 2026-12-28 ricerca, ordine e filtri funzionano in un altro modo: § Decisioni di prodotto, "Ricerca: trova sempre le monete" e "Ordina e Filtri"; qui resta com'era) (`FloatingSearchBar`: pillola con ricerca + pulsante FILTER, sfondo vetro con blur reale via libreria Haze, `hazeSource` sulla lista/griglia sottostante; sotto Android 12 resta il solo fondo semitrasparente) in ogni scheda di Browse e in ogni lista filtrata; ogni scheda ha query e filtri propri. **Aspetto del pannello (ottobre 2026, dopo mockup)**: titolo "Filter & sort" centrato con Reset a destra, ogni sezione ha il titolo centrato e i chip su una riga a LARGHEZZA UGUALE (`ChoiceSection`/`MultiChoiceSection`, `FilterChip` con angoli da rettangolo morbido: le pillole tonde sono state scartate), altezza che si anima quando una sezione compare e scorrimento se non sta. Le sheet con due assi (Commemorative All, Regular All) hanno due gruppi con intestazione piccola e un filetto per lato, `FilterGroupHeader`: **Sort** ("Sort first by", Country order, Year/Value order, tre scelte indipendenti: `CoinGroup`/`RegularAllGroup`, vedi `sortAll()` e `allDenominationRows()`) e **Filter**; con il predefinito (anno decrescente, paese A → Z) l'elenco di Commemorative All resta nell'ordine del database; **Owned quality compare solo con Collection = Owned** in tutte le liste e uscendone si azzera. Le liste di un anno o di un paese restano con un solo "Sort by" (l'altro asse è costante), senza intestazioni di gruppo, **e senza il pulsante "Default"** (tolto il 2026-10-08: coincideva con la prima voce, "Country A → Z" in un anno e "Newest first" in un paese, perché l'ordine di base è anno decrescente e poi nome del paese mostrato; `CoinSort.DEFAULT` resta solo come valore interno "non scelto", così Reset e pallino del FILTER non cambiano; `CoinSortChoicesTest` lo dimostra su tutto il dataset). Il pannello FILTER (`FilterSheet`) contiene anche l'ordinamento (Years: dal più recente / dal 2004; Countries: A → Z / Z → A; liste: per anno o paese) più filtri Collection (All/Incomplete/Complete sulle griglie, All/Owned/Missing + qualità sulle liste); il pallino sul pulsante segnala un filtro attivo. Liste e griglie lasciano `floatingBarClearance()` di padding in fondo. La griglia (e ora anche l'elenco) torna in cima a ogni cambio d'ordine: lo stato di scorrimento si ricrea con `key(...)` nella stessa composizione, NON con un `LaunchedEffect`, che arrivava un fotogramma dopo e faceva vedere l'ordine nuovo scorso a metà (scritte che sembravano sovrapporsi). **Elenco monete**: card ad **altezza FISSA 80 dp** (`RowHeight`, era 72 dp: non varia con la lunghezza del titolo; miniatura **64 dp** (`ThumbnailSize`; era 52, prima ancora 46 in area 52), MA il cerchio lilla del segnaposto è 62 dp (`PlaceholderSize`, era 50 su 52): a pari riquadro il lilla pieno sembrava più grande della moneta (misurato sullo screenshot: 169 px contro 162-165, dopo 163; **la nota storica parlava di un margine bianco attorno alla moneta, ma misurato il 2026-10-04 su 3 foto BCE la moneta occupa il 97-98% del quadrato: nessun margine da ritagliare**), sottotitolo 13 sp Bold in `primary`, titolo `bodyMedium` SemiBold max 2 righe con ellissi, il testo intero sta nel dettaglio; scelta dopo mockup A+Y, scartate 88 dp a 3 righe e sottotitolo in pillola lilla); il tocco sulla miniatura apre il dettaglio come il resto della riga. Titolo e paese passano da `displayTema()`/`displayCountry()`; testi con 12 dp a destra (prima della casella). Senza foto o foto che non si carica (anche offline con cache svuotata): la stessa icona `€`; MENTRE la foto arriva solo il cerchio lilla, senza icona (il `€` a ogni riapertura sembrava un riscaricamento; vedi § Decisioni di prodotto, "Stato di `SubcomposeAsyncImage`"). L'icona è `Icons.Filled.EuroSymbol` (il glifo pieno: l'outline sottile `Outlined.Euro` "sembrava strano"; scartate anche la 2€ disegnata e una moneta con € dentro) su cerchio lilla, non più SOTTO la foto ma solo dove serve: niente icone diverse per "non pubblicata" e "non caricata". `CoinImageDialog` (foto grande, "Close"/"Details"), scollegato da tempo, è stato tolto il 2026-11-29 (pulizia del codice): se servisse di nuovo è nella cronologia git prima del commit di pulizia. Riga, misure e segnaposto lilla degli elenchi sono in comune tra commemorative e Regular Issues (`ListRowHeight`, `ListThumbnailSize`, `ListEuroPlaceholder`, `ui/components/ListRowParts.kt`). `PrefetchThumbnails` (`ui/components/ThumbnailPrefetch.kt`, condiviso con le liste Regular Issues) accoda in Coil le foto delle 24 righe oltre l'ultima visibile e le porta fino alla cache IN MEMORIA: riga e precaricamento costruiscono la richiesta con la stessa `thumbnailRequest` (dimensione esplicita 64 dp in px, stesse trasformazioni nello stesso ordine), perché la chiave di memoria le contiene — prima il precaricamento non aveva `ThumbnailSharpen` e scaldava solo il disco, e la riga rifaceva lettura, decodifica e nitidezza all'arrivo; la dimensione esplicita evita anche che `AsyncImage` aspetti la misura. NON misurato (telefono bloccato) (le foto pesano ~130 KB l'una da BCE, vedi Decisioni di prodotto). Regular Issues (§ omonima più sotto) riusa questo stesso trattamento di caricamento/fallback per le immagini dei tagli, non questo elenco: ha una sua schermata. Dettagli della barra non ovvi: **si nasconde scorrendo** (ottobre 2026, `FloatingBarState`/`rememberFloatingBarState` in `FloatingSearchBar.kt`): scorrendo la lista verso il basso scivola fuori dal bordo (40 dp di spostamento: partito da 24, che scattava troppo presto; provato anche 64, troppo; 300 ms, `offset` e non `graphicsLayer` perché Haze legge la posizione dal layout), scorrendo verso l'alto (16 dp) o tornando in cima riappare. Conta solo lo scorrimento REALE della lista (`consumed` di un `NestedScrollConnection` messo con `nestedScroll` sul Box che contiene lista e barra), quindi una lista che non scorre la lascia visibile; con la tastiera aperta resta sempre visibile (si guarda l'IME, non il focus, che il campo tiene anche dopo il tasto indietro) e il focus sul campo la rimostra. Una barra di stato per scheda (`rememberFloatingBarState(state.mode)`). **Niente interruttore nelle Impostazioni, per scelta**: valutati un "Show search bar" e un pulsante FILTER tondo flottante o nella barra in alto (scartato: fuori dalla portata del pollice), l'auto-nascondi copre da solo il bisogno di scorrere senza barra di mezzo; l'interruttore si aggiunge solo se qualcuno chiede di toglierla del tutto. Il padding in fondo (`floatingBarClearance()`) resta fisso. Non verificato sul telefono (non collegato). **Testo e cursore vivono nella barra** (`TextFieldValue` locale, `query` vale solo come valore iniziale): il valore che tornava da un StateFlow del ViewModel arrivava con qualche fotogramma di ritardo e un `BasicTextField(String)` che riceve un valore vecchio riporta indietro testo e cursore (cursore dopo la terza lettera, caratteri persi, blocco in Years); tutta la metà sinistra (lente, margini, altezza intera) è cliccabile e porta il focus al campo (`FocusRequester` + `keyboard.show()`), perché il `BasicTextField` è alto quanto una riga di testo e toccare sopra, sotto o sulla lente non apriva la tastiera; alta 72 dp e larga quasi tutto lo schermo (margini 8 dp) per coprire per intero la riga sottostante; fondo molto opaco (0.84 scuro, 0.78 chiaro; era 0.94/0.88, ridotto a vista) perché con testo chiaro su fondo scuro il solo blur lascia il testo leggibile; sta in un Box esterno a schermo intero che assorbe i tocchi ("zona morta", `BarDeadZone` sopra + margine sotto) per non aprire monete vicine per errore (blocca anche il trascinamento iniziato lì). **Tastiera**: `MainActivity` ha `windowSoftInputMode="adjustNothing"` e la barra si solleva con `WindowInsets.ime`/`navigationBars` via `offset`, senza `imePadding()` e senza molle: con il ridimensionamento della finestra attivo l'altezza della tastiera veniva contata due volte, e una molla sopra l'animazione di sistema partiva in ritardo.
**Dettaglio a pagine** (ottobre 2026, dopo mockup; scelta la variante A): il dettaglio di una moneta
è un `HorizontalPager` (`CoinDetailScreen`), si scorre a sinistra/destra tra le monete della lista di
provenienza, NON in stile Tinder (lì lo swipe è una decisione; qui è solo navigazione, e la pagina segue
il dito mostrando la vicina). **Contatore "4 / 12"** nella barra in alto, pillola lilla a destra
(`PagePositionPill`, cifre tabulari; con una moneta sola non compare); scartati i pallini sotto la barra
(B: con 584 monete in All sono una finestra di 7 che non dice dove sei) e le frecce sulla foto (C: coprono
i bordi e ripetono il contatore). La barra (paese · anno) segue la pagina corrente. **Un solo "indietro"**:
le pagine non sono rotte, dopo 10 swipe il gesto/pulsante indietro riporta comunque alla lista (il gesto
di sistema dal bordo resta del sistema: uno swipe che parte dentro la card cambia moneta). **Lista
fotografata al tocco** (`CoinPagerSession`, `ViewModel` dell'Activity: sopravvive alla rotazione, dopo
la morte del processo ripiega su una pagina sola): copia degli id nell'ordine/filtro/ricerca della lista,
non un riferimento vivo, così con "Missing" attivo spuntare una moneta non sposta le pagine. Viene da
`CoinListViewModel` sia nelle liste filtrate sia nella scheda All. **Al ritorno la lista si apre sulla
moneta in cui si è finiti** (`CoinListViewModel.scrollTo` → `ScrollToViewedCoin` in `CoinListContent`:
centra la riga solo se non è già tutta visibile, aspetta il primo layout; **se la lista ha dovuto scorrere**, la riga arrivata ha un contorno verdigris da 2 dp che compare dopo 150 ms, resta pieno mezzo secondo e sfuma in un secondo (`returnHighlight` + `ReturnHighlight`, `ui/components/ScrollToRequestedItem.kt`; mockup B, scartato lo sfondo lilla perché il lilla è la selezione di un controllo; se la riga era già visibile nessun lampo; la chiave si azzera dopo 2 s o una riga che rientra nella composizione rifarebbe l'effetto)). Un `CoinDetailViewModel` per moneta, chiave `detail-<id>`,
`beyondViewportPageCount = 1` (la foto della prossima è già carica quando entra). **Animazione "mazzo"** (dopo mockup A/B/C, scelta B): la pagina che esce scorre sopra, quella dopo resta ferma al centro sotto di lei a scala 94% e opacità 55% e cresce a 100% man mano che viene scoperta, anche all'indietro (`stackedPage` in `CoinDetailScreen.kt`: `graphicsLayer` sull'offset del pager che annulla la traslazione delle pagine a destra + `zIndex` a indice decrescente + sfondo opaco `background` sulla pagina); a riposo la pagina centrale è identica a prima, nessuno spazio perso. Scartati: scorrimento piatto con vuoto tra le card (A) e striscia sotto anche a riposo (C: pagina più bassa di ~24 dp con bordo e angoli, e suggerisce un mazzo di 2-3 carte quando sono 12 o 584); niente rotazione né uscita "alla Tinder" (lì la card scartata è una decisione). **Rotazione e alzata** (variante D del mockup, dopo "sembra ancora uno scorrimento laterale"): la pagina in cima si inclina di 5° attorno al bordo in basso nel verso del dito, si alza di 8 dp con ingrandimento dell'1,2%, ha ombra (12 dp di elevazione) e angoli da 22 dp, tutto in proporzione e a zero a riposo (rampa su un terzo di pagina); la pagina sotto viene spenta con una velatura del colore di sfondo e NON con `alpha` del layer, che forza il disegno fuori schermo di tutta la pagina a ogni fotogramma. Costanti `STACK_UNDER_SCALE`/`STACK_UNDER_ALPHA`/`STACK_TILT_DEGREES`/`STACK_LIFT_DP`/`STACK_SHADOW_DP`. Prove di fluidità: la build debug è molto più a scatti di una release, giudicare l'animazione su una release firmata con la chiave di debug (`assembleRelease -x lintVital*`, `zipalign` + `apksigner`, installa sopra senza perdere i dati).
 **Suggerimento di scorrimento** (2026-10-08, variante A dopo mockup, `SwipeHint.kt` + `SwipeHintEffect` in `DetailPager.kt`, quindi vale anche per Regular Issues): nessuno capiva che la card si scorre (il contatore "4 / 12" da solo non basta). A pagina ferma da 700 ms la card si sposta di 56 dp verso la pagina che c'è (indietro sull'ultima) e torna in UN solo movimento continuo di 1,5 s fatto di TRE RIMBALZI SMORZATI (`swipeHintBounce`: come una palla, ampiezza 1, 0,38 e 0,15 e durate 1, 0,62 e 0,38 rispetto al primo; mai sotto zero; il primo parte dolce con `sin²`, ogni rimbalzo riparte dalla velocità con cui è arrivato il precedente, quindi nessuna pausa; `SwipeHintCurveTest`). Proposto dal proprietario dopo aver visto la versione a un solo rimbalzo ("è meglio e più smooth, ma con uno smorzamento e un terzo rimbalzo?"); l'effetto "mazzo" scopre la pagina vicina. **La prima versione (quattro `animateScrollBy` in fila con pause e un secondo rimbalzo) fu giudicata "macchinosa e poco smooth"**: ogni tratto partiva e arrivava da fermo. Ora `PagerState.scroll {}` con un ciclo a ogni fotogramma (`withFrameNanos`); misurato con un log temporaneo del `currentPageOffsetFraction`: la versione a un rimbalzo saliva senza interruzioni fino a 0,149 a ~540 ms e scendeva simmetrica fino a zero a ~1,08 s. Si muove il pager solo in UNA direzione (un rimbalzo oltre lo zero farebbe entrare la pagina dall'altro lato): la pagina assestata non cambia, quindi NON conta come moneta guardata e non avvicina l'annuncio. Il tocco o il trascinamento dell'utente lo interrompe da solo. **Regola** (`shouldShowSwipeHint`, `SwipeHintTest`): solo con più di una pagina, solo finché l'utente non ha mai scorso, **al massimo 3 volte** (scelta del proprietario; SharedPreferences `swipe_hint`: `times_shown`, `has_swiped`), mai con le animazioni di sistema disattivate (`ANIMATOR_DURATION_SCALE` = 0, in quel caso non conta). Non ogni avvio: diventerebbe fastidioso. Scartata la didascalia "Swipe for the next coin" (variante B), aggiungibile dopo se il solo rimbalzo non basta. Fornito da `MainActivity` con `LocalSwipeHint`.
 **Anche Regular Issues** (`RegularDenominationDetailScreen`): stesso pager, stessa animazione e stesso contatore, codice condiviso in `ui/detail/DetailPager.kt` (`StackedPager`, `stackedPage`, `PagePositionPill`). Le pagine sono righe (serie GUARDATA + taglio, `RegularPageKey`, chiave String salvabile) nell'ordine della lista di origine, tre contesti: gli 8 tagli di una serie (schermata del paese, ordine per valore decrescente), un taglio in tutti i paesi (elenco di un taglio, con ricerca e filtro correnti), tutte le righe (scheda All, con ordine e filtro correnti); `RegularPagerSession` (ViewModel dell'Activity, copia delle righe al tocco, un solo "indietro") fa da `CoinPagerSession`. Al ritorno la lista di un taglio e la scheda All si aprono sulla riga in cui si è finiti (`ScrollToRequestedItem`, `ui/components/`, helper unico ora usato anche da `CoinListContent`); la schermata del paese NON scorre da sola (Column con `verticalScroll`, non una lista lazy, mantiene la posizione). Un `RegularDenominationDetailViewModel` per riga, chiave `regular-denomination-paese-ordine-taglio`. Non verificato sul telefono.
Il paese si passa in rotta come `Coin.paese` (valore stabile, non il nome
mostrato) con `Uri.encode`, perché "Città del Vaticano" e "Paesi Bassi"
hanno spazi/accenti.

### Home

Due schede di **pari peso** (14 dp tra le due; altezza: vedi sotto, con scroll di riserva),
stessa struttura (`CardContent`): fascia di 4 monete a
bordo scheda (fascia FISSA da 153 dp (era 160: -10% di aria sopra/sotto le monete). ALTEZZA delle schede: `heightIn(min = (spazio - 14 dp) / 2)` con tetto `CardMaxHeight` = 320 dp — dividono lo spazio disponibile, sugli schermi alti l'avanzo resta libero in fondo, e mai sotto il contenuto; la colonna ha `verticalScroll` di riserva per schermi bassi. L'avanzo dentro la scheda va tra i testi (`SpaceEvenly`), non alla fascia. Storia: la fascia che prendeva tutto l'avanzo (~185 dp) lasciava le monete "perse in un deserto" (sono limitate dalla larghezza), schede compatte da 128 dp lasciavano la pagina vuota e la variante "superficie unica" con card `wrapContent` e monete su fondo pulito è stata provata e bocciata; 160 dp è il compromesso; cerchi sovrapposti di 14 dp, i due centrali più grandi), titolo,
**riga unica di dati** (`StatsLine`, 15 sp, titolo 26 sp, numeri in grassetto: "**584** coins · **24** countries · **2004–2025**") e
footer. La riga unica ha sostituito una griglia di tre statistiche a 22 sp (le colonne non
stavano centrate e costavano ~50 dp che ora vanno alla fascia; in cambio i numeri pesano
meno: se servisse più peso, tornare alla griglia — commit 48df1ca). Scelta dopo mockup (X fascia in alto, scartata Y foto a sinistra + griglia
2×2; prima ancora A numero grande, B medaglione disegnato, C tre statistiche): le
foto stanno in una fascia orizzontale perché il mosaico 2×2/3×3 e le schede basse
davano problemi di proporzioni/spazio vuoto — non riproporli. Foto = **cerchi
ritagliati** dalle foto BCE, scelte da `pickShowcase` (a rotazione giornaliera, vedi § Impostazioni "Rotate home coins"), zoom 1.05 (taglia l'anello bianco; qualche moneta può
risultare poco centrata, accettato). Nessun contatore globale. **Commemorative**
(attiva, cliccabile per intero, angoli 22 dp, fondo `primary`): riga dati con gli anni come
**intervallo** e barra "x / y collected" con onda — numeri dal database. **Regular Issues**
(attiva dal dataset `ec_national_sides`, § omonima più sotto; stesso trattamento pieno di
Commemorative, non più tratteggiata/"Coming soon"): fascia di 4 **foto reali** di tagli diversi,
di paesi diversi, con la STESSA rotazione giornaliera di Commemorative e la stessa impostazione
("Rotate home coins" — vedi sotto), moneta disegnata (`RegularCoin`/`RegularCoins`, non più
`FallbackCoins`: tematicamente sono proprio le monete circolanti) come ripiego se la foto manca o
non carica; riga dati "**N** coins · **M** countries · **P** series" (in quest'ordine: "coins" qui
sono le righe dei tagli di tutte le serie (8 per serie, anche i tagli invariati: la somma dei
totali delle card dei paesi), non le 4 monete della fascia — coerente con "584 coins" di
Commemorative, il totale del catalogo; terzo valore "series", non un intervallo di anni: nessuno
è affidabile per le serie, vedi § dataset), e sotto la STESSA barra "liquido" di Commemorative,
ora reale come quella di Commemorative: conta le righe possedute su N
(`HomeViewModel.regularIssueOwnedCount`, `regularProgress`, vedi § Regular Issues per il dettaglio). La home è anche dove parte il
seeding di ENTRAMBI i database (`HomeViewModel` chiama `repository.ensureSeeded()` e
`regularIssueRepository.ensureSeeded()`; il Mutex in ciascun repository evita il doppio
inserimento se più ViewModel lo chiamano). In alto
a destra un'icona ingranaggio apre le Impostazioni (unico accesso: la pillola del tema e l'icona profilo non ci sono più).

### Promemoria di backup (2026-12-27)

Chi non apre mai le Impostazioni può avere centinaia di monete solo sul telefono, senza saperlo. Idea della revisione completa,
approvata dal proprietario; mockup in due versioni, chiaro e scuro.

- **Scelta la riga bassa** ("Collezione senza backup / È solo su questo telefono", pulsante "Salva" e X). Scartata la scheda con
  titolo, frase e due pulsanti sotto ("Non ora", "Salva"): alta circa il doppio, faceva uscire dallo schermo la seconda scheda. Mai
  una finestra: interrompe.
- **Quando** (`needsBackupReminder`): 20 monete diverse, commemorative e ordinarie insieme, senza contare copie, finiture e anni (è il
  conto di `localCoinCount`, lo stesso del dialogo di sovrascrittura; comprende i microstati nascosti, che nel backup ci vanno).
- **Chi ha già un backup non lo vede mai.** L'istantanea non bastava: si dimentica anche uscendo dall'account e ripristinando la versione
  precedente. C'è un segno a parte, `BackupSnapshotStore.everSaved` (file vuoto `backup_ever_saved`), messo da un backup riuscito o da
  un ripristino. Chi aggiorna l'app con un'istantanea già presente ce l'ha da subito.
- **Dopo "Azzera" può tornare**, a 20 monete nuove: il backup automatico è fermo, quindi le monete nuove non sono salvate davvero.
- **"Salva" senza completare** (accesso annullato, rete assente): il promemoria resta. Solo la X lo toglie, per sempre.
- **Misure**: `HomeStack` misura prima il promemoria e divide il resto tra le due schede. Non bastava: sul telefono del proprietario la
  seconda usciva di circa 50 dp. Con il promemoria (`compact`) monete e spazi tra i testi si stringono un po', e la Home sta esattamente
  in una schermata; chiuso il promemoria torna tutto come prima. Con schermo stretto o caratteri grandi sparisce
  la nuvola, i testi vanno a capo e la Home scorre. L'ultimo stato si ricorda (`backup_reminder_shown`): all'apertura le schede non
  si spostano quando il database risponde.
- **Monete più centrate e schede sempre alte uguali (2026-12-28)**: al proprietario le schede sotto il promemoria sembravano schiacciate e
  diverse. Misurate sul telefono erano identiche (914 px), ma le monete centrali stavano a 9 dp dal bordo alto: la fila scende di 6 dp
  (`CompactBandDrop`, mockup approvato), solo col promemoria. Con i caratteri a 1.3 invece le altezze sarebbero state diverse davvero (la riga
  "616 monete · 24 paesi · 2004–2026" va a capo, l'altra no): `HomeStack` chiede l'altezza minima a tutte e due e dà la più alta, e le monete
  restano della stessa misura (`CoinRoom`): nella scheda col testo più corto l'avanzo è aria.

- **Una regola sola per la fascia delle monete (2026-12-31, `HomeBand.kt`)**: con i caratteri al 130% e al 150% la Home usciva di 50-80 dp.
  Ora la fascia prende ciò che i testi lasciano, senza scalini da 153 a 110 dp (monete da 113 a 80 dp); sotto, la Home scorre. Vale
  anche per il promemoria, che aveva una fascia minima sua di 126 dp, e per gli schermi bassi. La fila scende (`bandDrop`) appena la fascia
  si stringe, non più solo col promemoria: sopra le monete restano sempre almeno 14 dp. Sul telefono sta in una pagina fino al 150%, in
  italiano e in inglese; al 100% è identica al pixel. Scartato: lasciar scorrere (nascondeva "3 of 328") e stringere i testi.
- **Riga dei dati a capo tra un dato e l'altro** (`wrapAtDots`): "616 coins · 24 countries" e sotto "2004–2026". Il puntino a fine riga sparisce;
  con i soli spazi fissi restava appeso, sopra o sotto.

### Pillola "Joint" e luce nella Home (2026-12-25)

La pillola "Common issue" sulla card dell'anno era a 9 sp, illeggibile, e scritta più grande copriva l'anno: ora è
"Joint" a 12 sp. Dove c'è spazio i testi dicono "Joint issue". Scartata "Common": per un collezionista vuol dire "non rara".

Nelle due schede della Home, dietro le monete, un'ellisse bianca tenue sfumata a zero le stacca dal verde (soprattutto
quelle color rame). Scelta sul mockup ("solo la luce"): scartati un colore diverso per Regular Issues, un bordo
semitrasparente e una riga di totali in fondo.

### Foto più veloci (2026-12-26, ramo `fast-photos`)

Richiesta del proprietario: "il caricamento delle monete sulla home e nelle varie liste non è fulmineo e non mi piace che si
veda il caricamento". Quando l'ha detto aveva sul telefono una build di DEBUG, molto più lenta di quella di Play.

**Misure** (telefono del proprietario, release R8 firmata con la chiave di debug, tempi dall'avvio del processo o dalla
comparsa della prima riga; strumentazione temporanea mai committata). La rete della BCE varia moltissimo da una prova
all'altra, quindi con la cache vuota contano solo gli intervalli:

| | Prima | Dopo |
|---|---|---|
| Home, foto già sul telefono | 50-76 ms | 50-55 ms |
| Prima schermata di Commemorative / Regular, foto già sul telefono | 40 / 34 ms | 20 / 28 ms |
| Righe che mostrano il cerchio vuoto scorrendo in fretta, foto già sul telefono | 170 su 170 (un fotogramma) | 5 (la prima schermata) |
| Home a cache vuota | 0,7-2,1 s | 0,6-2,4 s |
| Prima schermata di Commemorative a cache vuota | 1,3-2,7 s | 0,7-2,0 s |
| Prima schermata di Regular Issues a cache vuota | 1,2-1,4 s | 1,0-1,5 s |
| File scaricati per la prima Home (16 foto) | 24-32 | 16 |

Lettura onesta: **a cache vuota decide la rete, non il codice**; lettura, decodifica e nitidezza insieme costavano già solo
12-16 ms a foto. Quello che toglie davvero l'attesa è avere le foto PRIMA: scaricarle tutte è durato meno di un minuto in
Wi-Fi, 899 foto, zero errori.

**Com'è fatto** (pacchetto `photos/`):
- `CoinThumbnail` (URL, misura, stile) è il dato della richiesta Coil; `CoinThumbnailFetcher` guarda in `ThumbnailStore` e
  solo se manca prepara la miniatura dall'originale e la salva (WebP, qualità 92). La cartella è in `noBackupFilesDir` e non
  in cache, che Android svuota per prima; tetto di 40 MB, via le più vecchie. Il nome del file è l'impronta di URL, misura e
  `cacheKey` delle trasformazioni: se cambia uno di questi la miniatura si rifà da sola; per il resto c'è
  `THUMBNAILS_VERSION`.
- `PhotoDownloader` (acceso da `MainActivity` solo in primo piano): 2 foto alla volta, parte dopo 4 secondi e prima di ogni
  foto aspetta che nessuna schermata ne stia aspettando una. Solo con rete convalidata, non a consumo e NON cellulare (certi
  operatori dichiarano "non a consumo" anche i dati mobili). Si ferma a 4 errori di fila, subito su 403/429/503, e sotto 1 GB
  libero (Android comincia a svuotare le cache attorno ai 500 MB). Salta ciò che c'è già, quindi riprende da solo; finito il
  giro salva l'impronta dell'elenco e non ricontrolla più finché il catalogo non cambia. Se poi Android svuota la cache le
  miniature restano, e le foto grandi si riscaricano una alla volta quando servono. Niente WorkManager né notifiche: basta
  mentre si usa l'app. Nessun permesso nuovo (`ACCESS_NETWORK_STATE` c'era già, dalle librerie).
- Anche le foto della **Home** sono copie pronte (stili `HOME` e `HOME_REGULAR`, 540 px, senza nitidezza): con 899 foto nella
  cache di Coil il solo indice costa ~25 ms all'avvio, e lette da lì le monete arrivavano a ~80 ms, dopo il primo fotogramma
  e quindi con la dissolvenza. Dalle copie pronte sono in memoria prima del primo disegno.
- La cache di Coil resta quella predefinita (2% del disco, tra 10 e 250 MB): le originali sono 158 MB, contate una per una,
  non i 130 stimati all'inizio.
- `DownloadQueue`: la stessa foto chiesta due volte insieme si scarica una volta (Coil 3.1 lo faceva due volte: precaricamento
  e schermata). Le foto di domani della Home partono solo quando quelle di oggi sono arrivate.
- `PrefetchThumbnails` annulla le righe ormai lontane; chi ha già iniziato a scaricare finisce, perché interrompere a metà
  chiude anche la connessione.
- `CoinThumbnailPhoto` (unico per elenchi, podio e doppioni) disegna subito una miniatura già in memoria: con
  `SubcomposeAsyncImage` anche quelle passavano per un fotogramma di cerchio vuoto.
- **Dissolvenza** di 120 ms, solo quando la foto arriva dalla rete o dal disco, anche nella Home. In passato lì era stata
  scartata perché le monete comparivano una dopo l'altra: con le foto precaricate in `onCreate` di norma non si vede.

**Provato sul telefono**: chiusura a metà scaricamento e ripresa senza ripetere nessuna foto; riapertura a giro finito senza
nessuna richiesta di rete; modalità aereo con Home ed elenchi scorsi in fretta, zero foto mancanti. **Non provato dal vivo**:
passaggio dal Wi-Fi ai dati mobili a metà scaricamento e poco spazio (coperti solo dagli unit test sulle regole).

**Non fatto**: più scaricamenti insieme (era nel piano approvato). Con 10 invece di 5, prove alternate: nessuna differenza, e
si pesa di più sul sito della BCE.

### Foto più leggere (2026-12-26, ramo `claude/light-photos-c82630`)

Le foto occupavano circa 185 MB (159 di originali nella cache di Coil, 20 di miniature): troppo per un catalogo, richiesta del
proprietario. Obiettivo 60-70 MB senza perdere velocità né qualità visibile.

**La scoperta che ha deciso tutto**: su 815 originali misurati sul PC quasi tutti sono già di 270 o 540 px, solo 14 superano i
700. Pesava la compressione JPEG (fino a 280 KB per 540 px), non la misura: ridurre il lato non serve, basta ricomprimere.

| Copia WebP, 909 foto | Peso | Somiglianza media / peggiore |
|---|---|---|
| qualità 80 | 33 MB | 0,946 / 0,913 |
| **qualità 85** | **41 MB** | 0,962 / 0,939 |
| qualità 88 | 47 MB | 0,972 / 0,953 |
| qualità 90 | 53 MB | 0,977 / 0,960 |

(Somiglianza SSIM dopo la nitidezza del dettaglio, su 68 foto.) Affiancate alla grandezza del dettaglio, a 80 il viso di Monaco
2022 comincia a lisciarsi, a 85 cambia solo la grana più fine. Lato massimo 1080 px: il riquadro del dettaglio è di 1038 px
su questo telefono (non 840, come scritto altrove). Su un tablet perdono qualcosa solo quelle 14.

**Com'è fatto**: `LargePhotoStore` tiene in `noBackupFilesDir/photos` una copia per indirizzo, **intera, senza ritagli né
nitidezza**. L'originale passa dalla cache di Coil; `PhotoDownloader` ne fa miniatura e foto grande e poi lo toglie
(`CoinPhotos.keepLarge`). `DownloadQueue` serve la foto grande al posto della rete, quindi dettaglio, miniature e Home non sanno
niente del cambio.
- Scartata la foto salvata già ritagliata e nitida (l'idea di partenza): ogni ritocco a ritagli o nitidezza sarebbe costato
  159 MB di scaricamento a telefono, e lo stesso indirizzo può servire a più monete. Così ritagli e miniature si rifanno senza
  rete; solo `LARGE_PHOTOS_VERSION` obbliga a riscaricare.
- Scartata la cache per le foto grandi: quella di questo telefono era stata svuotata (1 MB rimasto), e il dettaglio
  scaricava di nuovo le foto una per una.
- **Chi ha già l'app**: gli originali si riusano, anche senza rete. Solo a giro finito la cache di Coil scende a 10 MB (ci
  passano le due mappe del 50 cent): abbassarla prima li avrebbe buttati.
- Un file vuoto o tagliato si riconosce dalla lunghezza scritta nel WebP e vale come mancante.
- **Miniature**: le nuove a qualità 85 invece di 92 (circa 4 MB in meno, indistinguibili anche al doppio); le vecchie restano, non
  vale rifarle. Il tetto della cartella ora vale solo per le monete della Home (4 MB): se ne aggiungono 8 al giorno, e col
  tetto unico di prima dopo qualche settimana avrebbero spinto fuori le miniature degli elenchi.
- La pulizia guarda il catalogo INTERO: i flussi dei repository non hanno i microstati quando sono nascosti, e la prima
  versione ne avrebbe cancellato le foto.
- Foto sostituita alla fonte: con un indirizzo nuovo si scarica e la vecchia si toglie; con lo stesso indirizzo resta la
  vecchia, come prima (Coil non ricontrolla).

**Misure** (telefono del proprietario, release R8 con la chiave di debug; originali ricostruiti dalle copie della pipeline, 810 su
909, per non riscaricarli dai siti):

| | Prima | Dopo |
|---|---|---|
| Dati dell'app (contati da Android) | 167 MB (con 810 originali; con tutti circa 180) | 63,5 MB |
| App | 2,9 MB | 2,9 MB |
| Home, foto già sul telefono | 47-55 ms | 47-59 ms (mediana 52 e 54) |
| Prime righe di Commemorative | 10-12 ms | 7-10 ms |
| Dettaglio, foto dal disco | 25-34 ms | 28-34 ms |
| Conversione degli originali | - | 810 in circa 15 s, 23 ms di scrittura a foto |

**Qualità decisa il 2026-12-26**: visto il confronto prima/dopo, il proprietario non distingue a occhio e si è affidato al parere
di chi ha fatto il lavoro: 85. Se un giorno sembrasse poco, 90 costa circa 12 MB in più e un nuovo scaricamento a telefono.

Provati: conversione e poi Home, elenchi e dettaglio in modalità aereo; interruzione a metà e ripresa; Francia 1 euro 2022
(fondo nero) e Vaticano 2026 (foglio bianco); chiaro e scuro. I bordi dei ritagli Regular cambiano al massimo dell'1% (2% su una
foto di 143 px). **Non provati dal vivo**: un'installazione da zero, i soli dati mobili, i microstati nascosti e rimostrati, un tablet.

### Widget della schermata del telefono (2026-12-25/26)

Tre widget gratis: Commemorative e Regular Issues (2×2), Both (4×2), con il nome, l'anello ondulato della Home e "x of y".

- **Tecnica**: `AppWidgetProvider` + `RemoteViews` (Glance non è nella cache offline), pacchetto `widget/`. L'anello è
  disegnato in due bitmap bianche da colorare, con la geometria di `RingGeometry.kt` usata anche dalla Home. Finché il
  processo è vivo aggiorna l'Application, ad app chiusa il receiver; nessun aggiornamento periodico. Il tocco arriva a
  `MainActivity` (singleTop) e apre il catalogo sopra la Home.
- **Anteprime nell'elenco**: HyperOS mostra solo `previewImage`, quindi un vettoriale per widget con le scritte fatte di
  tracciati (`scripts\make-widget-previews.ps1`).
- **Il "+"**, nel primo progetto: apriva la scheda All con la tastiera; poi la scheda iniziale delle Impostazioni, e a
  quel punto faceva quasi la stessa cosa del resto del widget. Tolto, con il parametro di ricerca delle rotte. Scartato
  lasciare cliccabile solo il "+": un widget che non risponde al tocco sembra rotto.
- **Colori e sfondo**: "Euro Coins" o "Phone" (risorse risolte dal launcher con `RemoteViews.setColor`). Il colore delle
  forme sta nel drawable: un `tint` nel layout vinceva sul colore scelto. Sfondo prima a tre scalini, poi slider 40-100%
  (sotto il 40% su uno sfondo chiaro le scritte si perdono) e infine 0-100%: il proprietario ha voluto anche il fondo
  assente. La parte vuota dell'anello è al 45% e non al 22% della Home: al 22% lo sfondo del telefono ci passava
  attraverso e sembrava sfocata insieme al fondo.
- **Schermata "Widget"** (`WidgetConfigActivity`): si apre aggiungendo il widget; è esportata e lavora solo sui nostri
  widget. La finestra mostra lo sfondo vero del telefono (`windowShowWallpaper`, senza permessi): sul fondo scuro
  dell'app la trasparenza quasi non si vedeva, e il riquadro dietro l'anteprima cambiava con i colori scelti.
- **Sezione "Widgets" nelle Impostazioni**, tolta il 2026-12-26 su richiesta del proprietario: inutile per chi non ha widget.
  Valeva per tutti i widget e azzerava le scelte singole; con lei sono spariti `UserSettings.widgetStyle` e `WidgetState.style`.
  Scartato mostrarla solo a chi ha un widget. Conseguenza: dove il tasto di modifica non compare (HyperOS), per cambiare
  aspetto si toglie il widget e si rimette.
- **HyperOS e il tasto di modifica**: quello di Android non compare. Con i meta-data `miuiWidget` e `miuiWidgetVersion` e
  l'opzione `miuiEditUri` ([guida Xiaomi](https://dev.mi.com/xiaomihyperos/documentation/detail?pId=1584)) compariva, ma i
  widget piccoli diventavano quadrati senza dirlo nelle opzioni (testi tagliati) e soprattutto **Euro Coins spariva
  dall'elenco dei widget**, dove HyperOS tiene i widget Xiaomi solo se approvati. Tolti: non rimetterli. Resta il link
  `eurocoins://widget/edit`; se così il tasto non compare si possono togliere link e intent-filter.
- Il nome dell'app sotto i widget lo scrive il launcher.
- **Animazioni** (l'ondina che si carica): chieste il 2026-12-26, sconsigliate e non fatte. `RemoteViews` non anima
  liberamente e l'app non sa quando il widget viene guardato.

### Statistics a un tocco dalla Home (2026-12-26)

Statistics, la funzione principale del Pro, era la terza scheda di Insights, che si apre sempre su History: due passaggi, e
nessun segno in Home che esistesse. Ora ha un cerchio suo nella barra della Home e una pagina sua (`StatisticsScreen`, rotta
`statistics`; `statistics/duplicates` per i doppioni). Insights resta con History e Coins e lo swipe tra le due. La divisione
segue l'argomento: **History e Coins parlano dell'euro, Statistics della propria collezione**.

- **Dal 2026-12-31 la barra è un'altra** (pillola Medaglie, Statistics, Menu): vedi § Medaglie gratis e menu in Home, in fondo.
- **Cerchi**: Insights (libro, `MenuBook`), Statistics (barre, `BarChart`, la stessa icona del pannello Pro), Impostazioni. La
  vecchia icona di Insights era un grafico: accanto a quella di Statistics si sarebbero confuse. Nel mockup approvato il
  cerchio di Statistics era menta; nel codice è uguale agli altri, perché nell'app la menta vuol dire "scelto" e da Free un
  cerchio colorato sembrerebbe pubblicità.
- **Scartata la versione 2 del mockup**, una scheda bassa di Statistics sotto le due verdi: toglie spazio alle monete e da Free
  sembrerebbe pubblicità.
- **Nessun lucchetto in Home** da Free: la pagina sfocata con l'invito dice già che è del Pro.
- **"Customize" resta in fondo alla pagina**, come deciso il 2026-11-01 (a portata di pollice), non nella barra.
- **Codice**: `InsightsViewModel` è diventato `StatisticsViewModel` (serve solo a Statistics e Duplicates), `StatisticsTab.kt` è
  `StatisticsContent.kt`. `InsightsScreen` non ha più un ViewModel. Calcoli, preferenze e database non cambiano.
- **Provato sul telefono (2026-12-26, build debug)**: Home in italiano chiara, e scura con font 1.3 (il titolo avanza molto
  spazio anche a 360 dp), Home inglese; Statistics con il Pro (chiara, scura con font 1.3) e da Free (chiara e scura), "Go Pro" apre il pannello e
  indietro torna alla pagina; lista di un paese, obiettivo e moneta delle Spese: al ritorno la pagina è alla stessa altezza;
  "Customize"; Insights con lo swipe tra le due schede. **Non provati**: il tasto dentro una medaglia (stessa destinazione della riga del
  paese, provata), la pagina Duplicates (nessun doppione nella collezione vera), TalkBack dal vivo (i nomi dei cerchi ci
  sono nelle due lingue) e una release R8.

### Finiture e lettere sulle monete (2026-12-26)

Il pannello della collezione chiede di scegliere tra Standard, BU e Proof, e per Germania e Grecia 2002 anche una lettera, ma
nell'app non c'era scritto che cosa fossero né dove guardare.

- **Scheda "Finishes" di Insights** (`FinishesTab`): due foto affiancate, una frase per finitura. Le foto sono della stessa moneta e
  della stessa fonte (2 € Vaticano 2026 dal CFN): due monete o due luci diverse non sarebbero un confronto onesto. Quelle grandi
  (circa 500 e 620 KB), perché nelle piccole la moneta è di 340 px. Si caricano solo aprendo la scheda, non con `PhotoDownloader`.
- **Il nome**: la prima proposta era "Guida", con anche i "casi particolari". Il proprietario ha preferito "Finiture" e solo quelle:
  "Guida" è vago; i microstati sono già in History, le emissioni comuni si spiegano nella pagina della moneta, il Belgio sta
  meglio nella sua serie e le zecche non c'entrano con le finiture.
- **Le lettere si spiegano dove si scelgono** (mockup approvato): la foto della stella in cima a "What's EFS?" e, sotto i chip delle
  zecche tedesche, una riga uguale ("Look for the letter on the coin · Where?", `MintLetterHint`) con la "D" da vicino e le
  città. Si apre anche senza Pro. La frase parla solo della moneta in foto: sulle commemorative la lettera può stare altrove.
- **Fonte della stella**: le foto BCE della Grecia non mostrano la lettera. Quella di Wikimedia Commons è di Robin Boitard,
  CC BY-SA 4.0, approvata dal proprietario con autore e licenza in vista. Scartate le foto di Numista, dei negozi e dei
  collezionisti senza licenza. Wikimedia risponde 403 al nome di rete predefinito di OkHttp: `CoinCrop` ne manda uno generico
  dell'app, senza dati personali. Come le altre foto è un hotlink: il ritaglio si fa disegnando, non si salva niente.
- **Il testo delle finiture** (secondo giro, stessa sera): la prima versione aveva una frase per finitura, "può essere migliorato
  con qualche dettaglio in più". Ora un accenno al tondello (richiesta sua) e per ognuna le stesse tre righe: com'è fatta, come si
  riconosce, dove si trova; in fondo una card su come tenerle. Fonti lette: Monnaie de Paris (stampi nuovi per le BU, tondelli
  scelti e coniatura una alla volta per le Proof) e Royal Canadian Mint (bordo, niente pulizia). Scartati i colpi di pressa e le
  monete al minuto: le pagine che li davano (US Mint, Royal Australian Mint) non si aprivano.
- **Ritocchi del proprietario** (2026-12-27, dopo la versione 5): via la card "Come tenerle" e la scritta "2 euro Vaticano 2026"; nomi
  estesi allineati alle risposte; un credito solo per le due foto, che apre la pagina della moneta FDC sul sito del CFN (non esiste una
  pagina con tutte e due le foto). Riscritti anche i materiali di Coins ("molto didascalica e poco connessa"), stessi fatti di prima.
- **Tirature per zecca, "Monaco di Baviera" tagliato** (stesso giorno): la colonna era fissa a 104 dp con una riga sola. Ora il nome sta su
  due righe; scartata la colonna larga (132 dp), che a 320 dp o con i caratteri grandi non lascia posto ai numeri. La tabella cresce con
  i caratteri di sistema solo finché i numeri ci stanno (`MintGridScale`). Anche i tre numeri della card Tirature delle commemorative si
  rimpiccioliscono insieme se il più largo non sta nel suo terzo; il conto va fatto in dp, perché gli sp non crescono in proporzione.
- **Belgio**: nel 2008 il re ha un ritratto diverso e dal 2009 torna quello di prima, così altrove le serie sono quattro. Qui restano
  tre (cambiarle toccherebbe le chiavi della collezione). La frase era sopra la card, solo nella serie 2; il proprietario la voleva
  "integrata con il resto della descrizione": ora sta dentro il testo, subito prima della serie del 2014, in tutte e tre le
  serie perché la descrizione è una sola. Il credito dice che la nota è nostra. `SeriesOwnNoteTest` controlla le due lingue.
- **Provato sul telefono (2026-12-26, build debug, con le foto leggere di `main`)**: Finiture in italiano scuro e in inglese chiaro con
  font 1.3 (i tre nomi delle schede ci stanno); swipe tra le schede; Belgio serie 1 (senza frase) e 2; pannello e riquadro della Germania
  con il Pro e da Free; riquadro EFS della Grecia. I primi cerchi del CFN lasciavano un filo bianco del foglio: rifatti misurando il
  bordo della moneta. Poi, a parte: il testo
  nuovo delle finiture (italiano, e inglese con font 1.3) e la frase del Belgio dentro la descrizione. La colonna delle etichette era in
  `sp` e da Android 14 le misure grandi in `sp` non crescono: ora è sei volte il testo. Rivista
  in italiano con font 1.3: a posto. **Non provati**: il pannello di una commemorativa tedesca (stesso componente), i link delle fonti, l'app
  senza rete, TalkBack e una release R8.

## Collezione utente

Ogni moneta ha una **casella** nell'elenco (vuota / piena con spunta). Un
tocco apre un pannello dal basso (`CollectionSheet`) con le tre qualità —
**Standard, BU, Proof**, anche più di una insieme — e, per ciascuna
spuntata, il prezzo pagato (facoltativo, in euro, salvato in centesimi).
Lo stesso pannello si apre dal dettaglio ("Add to collection" / "Edit collection"
nella card COLLECTION), così c'è un solo modo di registrare.

- Il pannello lavora su una **bozza** e scrive solo con "Save": chiuderlo
  senza salvare non cambia nulla (un tocco sbagliato non cancella un
  prezzo). Alla prima apertura di una moneta non posseduta NESSUNA finitura è
  spuntata e "Save" è spento finché non c'è una spunta (2026-10-13, come le
  Regular Issues; prima "Standard" era già spuntata: vedi § Collezione su Regular Issues).
- Una moneta conta come "posseduta" (casella piena, barre "x / y collected"
  di home/anni/paesi) se ha almeno una qualità.
- **Il controllo a destra di ogni riga cambia con la modalità** (2026-10-15, parere UX, variante A dopo mockup,
  `CollectionControl` in `ui/components/`, usato da `CoinRow` e `RegularCoinRow`): con Quick add acceso resta la casella
  quadrata con la spunta (è un interruttore vero); in modalità dettaglio è un pulsante rotondo, "+" a contorno se non
  posseduta e cerchio verde pieno con la matita se posseduta. Motivo: la casella con la spunta promette "tocco =
  spengo", e in dettaglio su una moneta già spuntata apriva un modulo (il proprietario lo trovava fuorviante: "posso
  cliccare un oggetto già spuntato"). + e matita sono gli stessi glifi di "Add / Edit collection" della card
  COLLECTION, e lo stato non dipende dal solo colore (cambia il glifo). Scartato "sempre +" (lo stato resterebbe
  nel solo riempimento, e "+" su una posseduta promette un secondo esemplare che l'app non ha). Le caselle DENTRO il
  pannello (finiture) restano caselle: lì un tocco su una spuntata la spegne davvero.
- Il salvataggio sostituisce in blocco le qualità della moneta
  (`CollectionDao.replaceForCoin`, transazione) e conserva `addedAt` delle
  voci già esistenti.
- **Tastiera nel pannello**: il contenuto usa
  `windowInsetsPadding(navigationBars.union(ime))` e non `navigationBarsPadding()` +
  `imePadding()` insieme, che contavano due volte la barra di navigazione (già inclusa
  nell'altezza della tastiera). Verificato con la tastiera aperta sul telefono il 2026-12-29 (§ Tastiera che si chiude con il pannello).
- **Layout del pannello** (`CollectionSheet.kt`): titolo a max 2 righe,
  sottotitolo "Paese · Anno", fondo grigio-verde del tema. Una **card da 64 dp
  per finitura** (Standard "Circulation", BU "Uncirculated" (era "Brilliant Uncirculated", che con il tondo della data si troncava sulla finitura non spuntata), Proof
  "Mirror finish"): checkbox + etichette a sinistra, prezzo a destra. Il
  campo prezzo è SEMPRE presente (non spuntata: testo piatto al 38%, non
  editabile), così il pannello non cambia altezza a ogni tocco. Dettagli non
  ovvi, tutti scelti dopo mockup e prove su telefono:
  - **Card spuntata: solo bordo, mai fondo pieno** (`FinishCard`): prima il fondo
    diventava `secondaryContainer` (lilla) a tutta card; con la spunta verde già
    presente il lilla pieno era ridondante ("pesante" secondo l'utente) e competeva
    con il verde come segnale di stato. Ora il fondo resta sempre `colors.surface`
    (bianco/nero della card) e solo il bordo cambia: 2.5 dp pieno (non più 1.5 dp al
    40% di opacità) quando spuntata, trasparente quando no — su fondo bianco un
    bordo sottile e sbiadito si vedeva poco. Stesso trattamento sulla pillola
    "COLLECTION" del dettaglio (§ Dettaglio moneta, sotto), bordo lì 2 dp.
  - **Campo prezzo = pillola a dimensioni FISSE** (altezza 40 dp, larghezza
    misurata su "0000.00" con `rememberTextMeasurer`), bordo viola
    (`PurpleField*` in `Color.kt`, contrasto ~3.4:1 sul lilla, varianti chiare
    per il tema scuro, verificato su telefono) e "€" viola scuro nello stesso
    `decorationBox`, con lo stesso stile delle cifre. Larghezza legata al testo
    scartata: cambiava a ogni cifra e disallineava le card; l'altezza va
    fissata perché il segnaposto "0.00" (al 50% dell'inchiostro: prima era dello stesso colore delle cifre e un BU senza prezzo accanto a uno da 3.00 si leggeva uguale) fa più altezza del campo con una cifra
    e la pillola si assottigliava appena si scriveva. Un `BasicTextField` a
    riga singola si allarga a tutto lo spazio libero: la larghezza va sempre
    imposta dall'esterno.
  - **Tetto 9999.99** (`sanitizePrice`: solo cifre e un separatore, max 4
    intere e 2 decimali); `,` e `.` accettati ma nel box compare sempre `.`. Un
    valore già salvato oltre il tetto non entra nella pillola e non viene
    modificato finché non si riscrive.
  - **Tocco**: l'intera card è `toggleable` (dopo il `clip` a 16 dp, un solo
    ripple); il campo prezzo attivo prende i propri tocchi (focus + tastiera
    numerica), quello disattivato lascia passare il tocco alla card e la
    spunta. Nessun focus automatico alla spunta (aprirebbe la tastiera a ogni
    tocco). Scartato il solo lato sinistro: un ripple ritagliato su quell'area
    lasciava un sottorettangolo visibile. Effetto collaterale: per TalkBack la
    card è un unico elemento e il campo non è separato.

- **Tasto "Remove" nei pannelli della collezione** (2026-10-08, mockup approvato, `RemoveFromCollection.kt`, `RemoveMessageTest`): in
  basso a SINISTRA, in testo rosso senza riquadro (il rosso è del distruttivo, come "Reset collection"; lontano da Cancel e Save),
  **solo se la moneta ha già qualcosa di salvato** (alla prima apertura non c'è nulla da togliere). Toglie TUTTO ciò che il pannello
  vede per quella moneta, dopo una conferma che dice cosa si perde: nelle commemorative le finiture ("This removes Standard and BU
  for …"), nelle Regular le annate con il conto ("This removes all 3 years of 2 euro for Croatia · Series 1: 2023, 2024 and 2025.",
  una sola annata nominata, oltre 6 abbreviata con "…", la varietà come "2002 EFS"). **Nelle Regular vale per il taglio della serie
  GUARDATA**, cioè le annate nella sua finestra: quelle di un'altra serie (stessa moneta, altra riga) restano, come già fa il
  salvataggio. Non serve nessuna funzione nuova nel database: è il salvataggio con zero spunte, che già sostituiva tutto (prima era
  l'unico modo, ma poco scopribile e con una spunta per ogni annata nelle Regular). Verificato sul telefono con Croazia 2 euro (2023 e
  2025) e una commemorativa del 2026: Cancel nella conferma non cambia niente, Remove riporta la riga a "Not owned", i contatori
  della Home tornano a quelli di prima.
- **Tabella separata `collection_items`** (`CollectionItem`), chiave
  primaria (`coinKey`, `quality`): sono dati dell'utente, non del catalogo, e
  non vengono mai toccati dal ripopolamento di `coins`.
- **Chiave della moneta = `Coin.stableKey`** (`CoinKey.kt`: fonte + anno +
  paese + tema normalizzato), NON `Coin.id`, che viene rigenerato a ogni
  aggiornamento del dataset. Univoca sulle 584 monete. Punto debole noto: se
  la pipeline correggesse il testo di `tema`, la chiave cambierebbe e le voci
  resterebbero orfane; per questo ogni voce conserva anche anno/paese/tema di
  quando è stata salvata. Soluzione definitiva: un id stabile emesso dalla
  pipeline dati.
- **Migrazioni Room esplicite** (DB versione 13: `MIGRATION_12_13` aggiunge copie e note; `MIGRATION_11_12` aggiunge `coins.autoreRetroLivello`; la 11 mette la zecca
  nella chiave, § Zecche tedesche), `CoinDatabase.kt`), mai
  `fallbackToDestructiveMigration`: distruggerebbe anche la collezione
  dell'utente. `MIGRATION_1_2` (tabella `collection_items`), `MIGRATION_2_3`
  (`coins.emissioneComune`), `MIGRATION_3_4` (`coins.tiraturaNumista{Standard,Bu,Proof}`,
  colonne nullable, niente `DEFAULT`), `MIGRATION_4_5`
  (`coins.incisoreRetroRaw`/`disegnatoreRetroRaw`, stesso pattern nullable),
  `MIGRATION_5_6` (`CREATE TABLE regular_issue_series`, § Regular Issues —
  tabella nuova, non un `ALTER` su `coins`), `MIGRATION_6_7`
  (`CREATE TABLE regular_collection_items`, § Regular Issues — collezione
  utente sulle monete circolanti, stesso motivo), `MIGRATION_7_8` (`coins.numistaId`, nullable:
  il N# per i crediti Numista), `MIGRATION_8_9` (`regular_collection_items.variety` nella chiave primaria:
  tabella ricostruita, vedi § Collezione su Regular Issues), `MIGRATION_9_10` (`purchasedOn INTEGER`
  nullable su `collection_items` e `regular_collection_items`, due ALTER senza DEFAULT: le voci
  esistenti restano senza data; verificata sul telefono installando sopra la v9 popolata). **Una migrazione che aggiunge una colonna che il JSON già
  contiene (come la 8) NON cambia `coins.json`, quindi l'hash non farebbe ripopolare**:
  `CoinRepository.SEED_VERSION` entra nella chiave salvata (`hash:v2`) e va incrementata in
  quei casi. Ogni migrazione aggiunta va accodata,
  mai riscritta sopra una già rilasciata (anche in sviluppo: una volta
  installata su un telefono di prova, quel numero di versione è "usato"). Il
  valore delle nuove colonne conta poco: `ensureSeeded()` ripopola comunque
  `coins` da zero appena l'hash dell'asset cambia, la migrazione serve solo a
  far coincidere lo schema SQLite con l'entity Kotlin nel frattempo. Il SQL
  di ogni migrazione deve coincidere con quello generato da Room
  (`build/generated/ksp/.../CoinDatabase_Impl.kt`).
- **Data di acquisto** (ottobre 2026, `purchasedOn`, `PurchaseDates.kt`, `PurchaseDateButton`):
  facoltativa e **vuota di default** (chi registra la collezione che ha già non ricorda quando ha
  comprato: "oggi" sarebbe un dato sbagliato). Giorni dall'epoca (`LocalDate.toEpochDay()`), senza
  ora né fuso. **Una data per FINITURA** (corretto il 2026-10-05: prima era UNA per moneta, e una
  finitura aggiunta dopo ereditava in silenzio la data dell'altra, o la sovrascriveva salvando; nelle
  Regular era una per annata e varietà, stesso difetto). **UI** (`FinishCard`, usata anche dal pannello
  delle Regular; scelta dopo cinque giri di mockup): un TONDO da 40 dp (`PurchaseDateButton`) tra le
  scritte e il campo prezzo, solo sulle finiture spuntate (spazio riservato altrimenti: le scritte non
  cambiano larghezza a ogni tocco). Senza data: bordo e icona verdigris su un fondo appena tinto,
  calendario con "+"; con la data: tondo pieno con il calendario spuntato in bianco, e la data scritta
  sulla seconda riga sotto il nome, al posto del sottotitolo ("Circulation"...). Le icone sono
  `calendar-plus`/`calendar-check` di Tabler (MIT, `CalendarIcons.kt`: Material non ha il calendario con
  il più). La data si toglie con "Remove" nel selettore; in bozza si conserva se si toglie e rimette la
  spunta. La card resta da 64 dp (padding verticale 8). **Larghezza**: il telefono dell'utente è 375 dp,
  la card 343; con checkbox da 48 dp, tondo e prezzo la colonna delle scritte era di 89 dp e
  "Brilliant Uncirculated" si tagliava, quindi la casella è compatta (24 dp, `LocalMinimumInteractiveComponentSize`
  azzerato: l'intera card è già `toggleable`) e la colonna ne ha ~120. Scartati: scritta "Add date" da
  12-14 sp sotto il nome (troppo piccola da toccare anche a 32 dp), chip da 32/36 dp, striscia a tutta
  larghezza (+34 dp per card), tondo fantasma senza bordo, la riga della data sul sottotitolo "Paese ·
  Anno" / accanto all'anno nelle Regular. Nessuna migrazione e nessun cambio di backup: nel database la data era già per
  voce (`FinishEntry` = prezzo e data di una finitura, passato da `CollectionSheet` a
  `saveCollection`). Un modello a più ESEMPLARI della stessa finitura (funzione Pro, rimandata: Play
  Billing assente) dovrà cambiare la chiave primaria (indice dell'esemplare, come `variety` in
  `MIGRATION_8_9`) e il backup (v4). Il selettore è quello di Material (`DatePickerDialog` con fondo
  `surface`): dal 1° gennaio 1999 a oggi, niente date future. **Senza data si apre con OGGI
  preselezionato** (dopo mockup): "Add date" + OK basta per "l'ho presa/trovata oggi"; la data resta
  vuota finché non si preme OK, e il default vuoto è deliberato (chi registra la collezione che ha già
  non deve ritrovarsi date inventate, indistinguibili da quelle vere). **Dettaglio**: la riga di ogni finitura
  (e annata, nelle Regular) ha una seconda riga piccola, icona del calendario + "12 Mar 2026" o "No
  date" in grigio (`PurchaseDateLine`, `purchaseDateLabel`; **mai "Bought"**: una moneta può essere
  trovata, ricevuta o ereditata, non solo comprata, e lo stesso vale per ogni testo visibile);
  compare su TUTTE le righe della card solo se almeno una ha la data
  (`anyPurchaseDate`), così chi non usa le date non vede "No date" ripetuto e le righe restano da 44
  dp (con la data 58 dp). La data conta come modifica per lo stato del backup e viaggia nel backup
  v3. `PurchaseDatesTest`. Non ancora fatto: valuta diversa dall'euro (l'export CSV c'è dal 2026-12-19, Pro; esemplari
  multipli e note dal 2026-12-25, sotto).

### Doppioni con i dati di ogni moneta (2026-12-25, Pro)

Lo stesso giorno della sezione qui sotto, provandola, il proprietario ha chiesto se ogni doppione potesse avere nota, data e
costo suoi: un prezzo e una data in comune erano "molto limitanti". Dove le due sezioni si contraddicono vale questa.

- **Pannello**: con una moneta sola niente cambia. Con più di una la riga dice "3 coins", "×3", il totale e una freccia; il
  tocco apre nello stesso pannello la pagina delle monete (`CoinsPage`), una card per moneta con data, prezzo, nota e ×, e in
  fondo "Add a coin". Ci si arriva anche dal tondo "×1". Si salva solo con "Save"; "Done" torna alle finiture. Con la pagina
  aperta "indietro" torna alle finiture, e trascinare o toccare fuori non chiude il pannello (`CollectionBottomSheet`), perché
  si perderebbero i dati di molte monete.
- **Dettaglio**: una riga con numero e totale, lunga uguale con 2 monete o con 20. Il primo mockup elencava le monete nella
  card, con "Show all" oltre tre: scartato dal proprietario. Il tocco apre l'elenco da leggere, anche in Simple mode e senza Pro.
- **Scelte**: "Add a coin" aggiunge una moneta VUOTA (un prezzo copiato per sbaglio falserebbe la spesa); "No finish" resta
  solo un numero, con il riquadro − / +, e scegliendo una finitura vera diventa altrettante monete vuote (`coinsWhenTicked`);
  una moneta rimasta sola ma con una nota sua continua ad aprire la pagina, o la nota non si vedrebbe più; togliere la spunta a
  una finitura con i dati di più monete chiede conferma. Scartati gli "acquisti" raggruppati (×2 a 3 €, ×1 a 5 €): utili con
  molte monete uguali, ma un concetto in più da capire. Fuori: foto delle monete e valute diverse dall'euro.
- **Dati**: Room 14 (`MIGRATION_13_14`): `coinNote` per la prima moneta e `others` (JSON di `CoinCopy`) per le altre, nella
  STESSA riga. Scartata una tabella delle copie, da tenere allineata a ogni salvataggio, ripristino e cancellazione. La
  migrazione ripete prezzo e data su ogni copia, perché prima valevano per ognuna. Backup sempre versione 8, che nessuna app
  pubblicata ha mai scritto; un file della 8 con solo `copies` si legge ripetendo prezzo e data.
- **Statistics**: totale, media, copertura e colonne per anno contano le singole monete; nel podio ogni moneta fa per sé. In
  Duplicates il totale accanto alla finitura. **CSV**: una riga per moneta, "Copy" (1, 2, 3…) e "Coin note".
- **Provato sul telefono** (2026-12-25): migrazione sulla collezione vera (94 commemorative e 205 voci Regular identiche riga per
  riga, prima, dopo e a fine prove); pannello, pagina, dettaglio ed elenco con 2, 3 e 20 monete; tastiera, × e "indietro";
  Duplicates ed Expenses; Simple mode, senza Pro, chiaro, scuro, caratteri a 1.3. **Non provato**: ripristino da Drive con le
  copie, CSV sul telefono, copie con le zecche tedesche, release R8.
- **Trappole nelle prove**: uscendo dall'app con monete di prova in collezione parte il backup automatico, che le carica su
  Drive: prima delle prove spegnere "Back up automatically" (è successo il 2026-12-25). Quella volta il file è arrivato ma la
  risposta no: l'app ha scritto "Network unavailable" e ha tenuto come riferimento il backup di prima, e tolte le monete di
  prova diceva "Up to date" con su Drive un file diverso. Difetto già presente prima, corretto il 2026-12-26 (§ Backup su
  Google Drive, "Caricamento senza risposta"). Cambiando
  `font_scale` la finestra si ricrea e per un attimo `mCurrentFocus` è vuoto: non è un'altra app.

### Doppioni e note (2026-12-25, Pro)

Progetto approvato dal proprietario dopo i mockup ("Sì, così"). Prezzo, data e riquadro − / + sono stati rifatti lo stesso
giorno: vedi la sezione sopra.

- **Pannello**: un tondo da 40 dp "×1" tra il nome della finitura e il calendario, grigio con una copia e menta da due in su;
  il tocco apre un riquadro con − N + e "Price is for one coin" (`CopiesButton`, `ui/components/CopiesAndNotes.kt`). Scartata
  l'**opzione B**, contatori sempre in vista sotto le finiture: allungava il pannello a tutti per una cosa che usano in pochi.
  Dal 2026-12-28 il "×1" ha il contorno verde del calendario vuoto: grigio, nessuno capiva che si tocca. Con più monete senza prezzi il "—" non
  c'è più, nel pannello e nel dettaglio: accanto a "×2" sembrava un pulsante per toglierne una.
  Spuntando una finitura vera al posto di "No finish" il numero passa a quella (`copiesWhenTicked`): sono le stesse monete.
- **Prezzo**: uno per finitura e vale per UNA moneta. In Expenses totale, media e colonne per anno moltiplicano per le copie;
  il podio "Most expensive" no.
- **Nota**: una per commemorativa, una per anno e varietà nelle Regular (ogni anno è una moneta diversa), massimo 200 caratteri.
  Non per finitura né per zecca. Sotto, nel pannello, resta posto per eventuali foto. Le note arrivano alle schermate con
  `LocalCollectionNotes` (da `MainActivity`), per non passarle da sette ViewModel.
- **Togliere**: la conferma dice quante monete sono in tutto e che la nota va via; compare anche togliendo tutte le spunte e
  premendo Save, se c'è una nota. In Simple mode una moneta con più copie o con una nota chiede sempre conferma.
- **Liste**: "×N" sull'angolo della foto somma SOLO le voci doppie (`duplicateCount`): 2002 ×2, 2003 e 2004 dice ×2, non ×4.
- **Duplicates**: card in Statistics (dal 2026-12-26 sempre, anche senza doppioni: "No duplicates yet…"), che apre una pagina unica per i due cataloghi
  (`ui/insights/Duplicates.kt`, `data/Duplicates.kt`), una riga per voce. Scartati il filtro nelle liste, che li divideva in due
  posti, e la condivisione.
- **Senza Pro**: una sola riga con il lucchetto in fondo al pannello. Con il Pro perso copie e note si leggono ("Edit copies and
  notes with Pro"), salvare non le tocca e la pagina Duplicates si chiude.
- **Dati**: Room 13 (`MIGRATION_12_13`: `copies INTEGER NOT NULL DEFAULT 1` nelle due tabelle e due tabelle per le note), provata
  nei test su SQLite vero (`CollectionMigrationTest`). Backup **versione 8** solo con una copia in più o una nota; un file più
  vecchio vale una copia per voce e NON cancella le note delle monete che restano. CSV: "Copies" prima del prezzo, "Note" in fondo,
  ripetuta su ogni voce della moneta.
- **Dalle prove sul telefono**: a 1.3 "Standard" aveva 57 dp su 87, quindi con i caratteri ingranditi si stringono gli spazi e il
  campo del prezzo e la data diventa "25 Dec ’26" (scartata una card più alta); nello scuro il riquadro − / + è più chiaro delle
  card; card e nota scorrono sopra la tastiera, con i pulsanti fermi.
- **Provato** (2026-12-25) sulla collezione vera: 94 commemorative e 205 voci Regular identiche dopo la migrazione; copie e note
  sui due cataloghi, Simple mode, Pro perso. **Non provato**: backup e ripristino veri su Drive, CSV sul telefono, copie con le
  zecche tedesche, spesa in Expenses con più copie, release R8.
- **Trappola nelle prove**: il riquadro − / + è una finestra a sé e `mCurrentFocus` non mostra il nome del pacchetto; il
  proprietario della finestra si legge da `dumpsys window windows`. Una notifica che scende copre la barra in alto: prima di
  toccare lì, `headsUpPinned=false` in `dumpsys activity service com.android.systemui/.SystemUIService`. Per copiare il database
  sul PC usare `base64` (anche `exec-out run-as cat` altera i file) e confrontare l'md5.

### Simple mode (2026-12-19, prima "Quick add")

**Diventata una modalità vera** (mockup approvato dal proprietario, ramo `simple-mode`). Prima il Quick add era "una modalità
dettagliata ma nascosta" (parole del proprietario): il tocco salvava uno "Standard" inventato e dal dettaglio si potevano
comunque aggiungere finitura, anno, prezzo e data. Ora:
- **Nome e testi**: "Simple mode" / "Only track which coins you have", nota "One tap adds or removes a coin. Turn it off to add
  finish, year, price and date."; percorso del primo avvio "Simple mode is on/off: …". La chiave salvata resta `quick_add`
  (`UserSettings.quickAdd`, `LocalQuickAdd`): nessuna migrazione delle preferenze.
- **Nuova qualità `CoinQuality.NO_FINISH` ("No finish")**, il pari di "No year" e "No mint": è ciò che salva il tocco (nelle
  Regular insieme a `NO_YEAR`). Prima della costante nell'enum: l'ordinale cambia, ma Room e il backup salvano per NOME.
  `CoinQuality.FINISHES` (Standard, BU, Proof) sostituisce `entries` ovunque si parli di finiture vere: colonne delle tirature,
  filtri "Owned quality", tabelle per zecca, Shine di Statistics (che contava già solo le tre). Le voci "Standard" dei Quick add
  di prima restano Standard (non si distinguono da uno Standard scelto) e restano "semplici" per il tocco (`isSimple`).
- **Con la Simple mode il pannello non si apre MAI.** Dettaglio (commemorative e Regular): "Add to collection" aggiunge "No
  finish"; una moneta con la sola voce "No finish" (`isOnlyNoFinish`/`isOnlyNoFinishRegular`) mostra "In your collection" e un
  pulsante a contorno "Remove from collection" (`SimpleOwnedContent`); una con dettagli li mostra in SOLA LETTURA, senza "Edit
  collection", con la nota "Turn off Simple mode to edit details." (`SIMPLE_MODE_DETAILS_NOTE`). Cornice comune
  `OwnedCollectionFrame` (`CoinDetailScreen.kt`). Togliere dalla lista una moneta con dettagli chiede ancora conferma.
- **Modalità dettagliata**: la riga "No finish" nella card COLLECTION non ha prezzo (niente trattino); nel pannello la card "No
  finish" / "Added in Simple mode" compare PRIMA delle tre finiture SOLO se la moneta l'ha salvata (per quella zecca, e anno
  nelle Regular), senza data né prezzo (`panelFinishes`); spuntare una finitura vera la spegne e viceversa
  (`finishesExcludedBy`). Messaggio di rimozione con la sola "No finish": "This removes <titolo> from your collection."
- **Backup v7** scritto SOLO se c'è almeno una voce "No finish" (`BackupFile.versionFor(…, hasNoFinish)`: 7 > 6 obiettivi > 5
  zecche > 4); un'app più vecchia lo rifiuta come "più nuovo" (non conosce la qualità). Ripristino e stato del backup invariati.
- **Verificato sul telefono (2026-12-19, build debug, tema scuro, commemorativa Croazia 2026 "City of Vukovar")**: card delle
  Impostazioni; "Add to collection" → "In your collection" senza pannello; Simple mode spenta → riga "No finish" e pannello con la
  card in cima; BU che spegne "No finish"; Simple mode riaccesa → BU in sola lettura con la nota; tocco sulla casella → conferma
  "This removes BU for City of Vukovar." e rimozione; contatori Home tornati a 93 / 613 e 195 / 328. **Anche il dettaglio
  Regular** (Bulgaria 1 euro): "In your collection", la riga "No finish · No year", il pannello con "No finish" spuntata sul chip
  "No year" (e assente sul 2026), BU 2026 in sola lettura con i chip degli anni, conferma e rimozione. Il testo della conferma
  contava "No year" come un anno ("all 2 years … no year and 2026", già così dal Quick add): ora conta ed elenca solo gli anni
  veri ("This removes 2026 of 1 euro for …"), `RemoveMessageTest`. **Non verificati**: tema
  chiaro, font ingrandito, il backup v7 con Drive vero.
- **Il Pro non c'entra** (il proprietario ha messo da parte la divisione Free/Pro su prezzi e date).

La sezione qui sotto è la storia del Quick add; dove contraddice quella sopra vale quella sopra.

### Quick add (2026-10-10)

Impostazione GLOBALE (Impostazioni → sezione "Collection", interruttore "Quick add", spento di default,
`UserSettings.quickAdd`, fornita alle schermate con `LocalQuickAdd` da `MainActivity`): il tocco sulla casella di
una moneta aggiunge o toglie la voce più semplice senza aprire il pannello. **Dentro la stessa card**, sotto un filetto,
(tolta il 2026-12-26, § Impostazioni) una `InfoNote` su più righe (icona allineata alla prima, `InfoNote(AnnotatedString, verticalAlignment = Top)`): "A coin
with **BU or Proof, a year, a price or a date** asks you to confirm before it's removed." (2026-10-10,
variante A dopo mockup, poi il verbo cambiato quando il tocco ha smesso di aprire il pannello (era "opens its details instead, so nothing is removed by mistake"): prima era fuori dalla card e diceva "Coins with a price, date or extra details still open the
form", giudicata poco esplicativa: "extra details" non dice quali e "the form" non è un nome che l'utente conosce, il
pannello si chiama My collection; scartata la variante B, tutto nel sottotitolo, che andava su tre righe strette).

**Decisione presa dopo tre giri (da ricordare): UNA collezione sola, due modi di toccarla.** Prima si era
pensato a due liste separate ("semplice" e "dettagliata", che non si parlano), poi scartato su parere UX: due fonti
di verità obbligano a migrare i dati quando si cambia modalità, a raddoppiare backup e Reset, e chi ha già una
collezione la ritroverebbe vuota. Il modello adottato: il possesso è il dato di base, finitura/anno/prezzo/data sono
dettagli facoltativi sopra; l'on/off è il caso più semplice dello stesso dato. Cambiare impostazione non fa
comparire né sparire monete; barre, filtri, Home, backup e Reset sono identici in entrambi i modi.

- **Regola del tocco** (`QuickAdd.kt`, `quickTapFor`/`quickTapForRegular`, `QuickAddTest`): **la casella vuol dire
  sempre "ce l'ho / non ce l'ho" e non apre mai il pannello** (2026-10-10, scelta dell'utente: prima, con dettagli, il
  tocco apriva il pannello, un gesto con due esiti secondo uno stato che non si vede, "strano"). Nulla in collezione →
  `ADD` (Standard senza prezzo né data; per le Regular la voce senza anno); solo la voce semplice → `REMOVE`, subito;
  qualunque altra cosa (BU, Proof, prezzo, data, un anno vero, la varietà EFS) → `CONFIRM_REMOVE`: dialog "Remove from
  collection?" (`RemoveConfirmDialog`, lo stesso del "Remove" dei pannelli, con `commemorativeRemovalMessage`/
  `regularRemovalMessage` che dicono cosa si perde); Cancel lascia tutto, Remove toglie tutto ciò che la riga vede
  (il salvataggio con zero voci). La conferma è solo una protezione per il caso raro in cui togliere farebbe perdere
  dati scritti a mano; i dettagli si modificano dal dettaglio ("Edit collection"). Nessun Undo (il messaggio
  flottante starebbe sopra la barra di ricerca e l'utente voleva farne a meno). `CoinRepository.quickToggle` /
  `RegularIssueRepository.quickToggle` fanno ADD e REMOVE; la schermata mostra la conferma e, se confermata, salva con
  `onSaveCollection(…, vuoto)`. Punti coperti: elenco commemorative (e scheda All) e le tre schermate Regular con la
  casella (serie del paese, elenco di un taglio, All). **Il dettaglio non cambia**: la card COLLECTION e i suoi
  pulsanti aprono sempre il pannello completo (è lì che si aggiungono i dettagli a una voce semplice).
- **"Anno non indicato" per le Regular** (`NO_YEAR = 0` in `RegularCollectionItem.anno`; il tocco semplice non può
  inventare un anno). Una voce senza anno appartiene alla riga GUARDATA, non alla serie di origine: un taglio
  rimasto invariato è la stessa moneta in più serie (il 5 cent francese è della serie 1 e compare nelle righe delle
  serie 2 e 3) e senza anno non si sa in quale finestra cada. Quindi `SeriesDenomination.viewed` (la serie in cui
  compare la riga) e la voce senza anno si salva con la chiave della serie GUARDATA (`RegularIssueRepository.
  saveCollection`: due scritture se la serie guardata ≠ quella di origine). **Una sola funzione dice quali voci
  sono di una riga**: `SeriesDenomination.rowItems`/`rowItemsFrom` (annate vere nella finestra, più le voci senza
  anno della serie guardata); la usano `regularProgress`, `denominationRows` e i ViewModel delle schermate Regular.
  `SeriesDenomination.contains(NO_YEAR)` è sempre falso.
- **Testo e pannello**: la riga dice "Owned" se ha solo la voce senza anno (non "0 years owned"), "N years owned" con
  anni veri. Nel pannello, `YearOption(NO_YEAR)` ha etichetta "No year" ed è il PRIMO chip, ma solo se la riga ha
  già quella voce (`regularYearOptions` la include tra le voci già possedute): non è un'opzione per chi non usa Quick
  add. Il pannello si apre su di essa. Card COLLECTION del dettaglio: "Standard · No year" (`chipLabel`). Il testo di
  conferma di "Remove" non nomina l'anno quando la voce è solo quella.
- **Backup versione 4** (`BackupFile.SCHEMA_VERSION`): le voci Regular possono avere `anno` 0. Un file v4 non si
  apre con un'app più vecchia (rifiutato come "più nuovo"). Nessun cambio al database (nessuna migrazione: `anno`
  è già un intero nella chiave).
- **Verificato sul telefono** (2026-10-10, build debug, senza salvare dati veri: monete non possedute aggiunte e subito
  tolte, contatori della Home tornati a 93 / 613 e 194 / 328): tocco su una commemorativa (Monaco: la casella si
  riempie, nessun pannello, il secondo tocco la svuota); riga Regular ereditata (Francia 5 cent serie 2: diventa
  "Owned", la serie 1 resta "1 year owned", la serie 3 "Not owned", il secondo tocco la toglie); card COLLECTION
  "Standard · No year"; chip "No year" nel pannello; moneta con un anno vero (Grecia 2 euro, 2002 e 2002 EFS): il
  tocco apriva il pannello (dal 2026-10-10 chiede invece la conferma di rimozione: vedi sopra, ancora da provare sul telefono). **Bug trovato e corretto**: il chip del pannello mostrava "0" (aveva un'etichetta sua);
  ora c'è un'unica `YearOption.chipLabel()` in `RegularYearOptions.kt` usata da pannello e dettaglio.
- **Non fatto**: pulsante "Remove" o conferma per le voci semplici, feedback aptico (valutato e lasciato fuori), un
  modo di convertire le voci senza anno in un anno vero in blocco.

### Primo avvio (2026-12-28, ramo `claude/first-run-f0f0c7`)

La revisione del 2026-12-28: "chi non sa nulla non capisce in un minuto a cosa serve". Il benvenuto parlava di "due impostazioni
veloci" senza nominare le monete e chiedeva subito l'accesso a Google, quando non c'era ancora niente da salvare; poi la Home
mostrava due zeri. Mockup approvato dal proprietario ("Sì, va bene").

- **Una sola scheda** (`WelcomeSheet`): due monete segnate e un posto vuoto (disegni, non foto), "Le tue monete in euro / Segna quelle
  che hai e scopri quali ti mancano.", una domanda e "Inizia". Con i caratteri da 1,5 in su le monete spariscono e la scheda scorre.
- **La domanda è "Cosa vuoi segnare?"** perché è l'unica che cambia ogni tocco dopo: solo le monete (Simple mode) o anche i dettagli. Non dice
  "Modalità semplice", che chi è nuovo non conosce. La prima risposta è già segnata: per chi installa da zero la Simple mode parte accesa.
- **Il valore di base di `quick_add` resta spento.** Si accende solo chiudendo il benvenuto (`finishWelcome`): cambiando il valore di base si
  accenderebbe anche a chi aggiorna senza averla mai toccata.
- **Chiudere la scheda in qualunque modo vale "Inizia"**: si salva la scelta che si vede. "Hai già un backup? Ripristina" porta alle Impostazioni,
  dove account e ripristino stanno in cima, e NON tocca `quick_add`: chi torna con una collezione piena di dettagli non deve trovarsi la Simple mode.
- **App chiusa con la scheda aperta**: non si è salvato niente, alla prossima apertura il benvenuto ricompare da capo. È già il valore
  `PENDING` di prima; nessuno stato a metà.
- **Chi aggiorna non lo vede** (`resolveWelcome`, `WelcomeTest`): la chiave resta `setup_tour`, il nome del vecchio percorso. La versione 5 la metteva a
  DONE al primo tocco, quindi anche chi ha lasciato il percorso a metà non rivede niente. Lo rivede solo chi, con la versione 5, ha chiuso
  l'app senza mai rispondere alla scheda: non aveva ancora iniziato.
- **Tolto il percorso di due passi** nelle Impostazioni (schede dei passi, zone attenuate, `settings?tour=true`): il primo passo era Google e il
  secondo è diventato la domanda. Si perde solo il vedere dov'è l'interruttore, e lo dice la nota "Puoi cambiare nelle Impostazioni.".
- **Google e backup**: basta il promemoria a 20 monete, più la riga per chi cambia telefono.
- **Scartati**: una pagina verde intera senza domanda (chi è nuovo finiva davanti a Standard, FDC e FS alla prima moneta); la domanda al primo "+"
  (interrompe). Per rivederlo: Impostazioni → Developer → "Rivedi il benvenuto" (solo build di sviluppo).

**Home vuota** (stesso giorno): finché una scheda non ha monete, al posto di "616 monete · 24 paesi · 2004–2026" dice cosa sono ("Monete da 2 euro
con disegni speciali", "Monete normali, da 1 cent a 2 euro"). Ogni scheda decide per sé (`isEmptyCollection`), solo a dati arrivati. Conteggio e
anello a 0% restano. Una riga ne sostituisce un'altra: alla prima moneta la pagina non si sposta. Scartati: una riga in più (allunga le schede) e la
spiegazione al posto di "0 su 616".
Con i caratteri a 2.0 il titolo "Commemorative" si spezzava ("Commemorativ-e"): i titoli delle due schede ora sono `ShrinkingText`.

**Provato sul telefono** (debug, due copie a parte): installazione da zero e aggiornamento con una collezione (impostazioni e monete come prima); "Inizia",
scheda trascinata giù, tocco fuori, "indietro", "Ripristina" fino alle Impostazioni, app chiusa con la scheda aperta; prima moneta (nessuna
riga si sposta con i caratteri normali); chiaro, scuro, italiano, inglese; caratteri a 1.3 e 2.0 su 360 dp, 320 dp a 1.0 e la Home a
2.0; nessun lampo della spiegazione all'apertura per chi ha monete (video, fotogramma per fotogramma). **Non provati**: la release con R8, TalkBack
acceso (letto solo l'albero: le due risposte sono un gruppo a scelta singola), un ripristino vero dopo "Ripristina", un aggiornamento dalla versione 5 vera.

### Primo avvio con il percorso guidato (2026-10-19, tolto il 2026-12-28)

Un utente nuovo vede la Home come sempre e, sopra, una scheda dal basso "Welcome to Euro Coins" ("Two quick settings and
you're ready to start your collection.", **Set up** / **Later**). "Set up" porta alle Impostazioni (`settings?tour=true`)
con un percorso di DUE passi: (1) Account and backup evidenziata ("Sign in to back up your collection and restore it on a
new phone.", Skip / Next), (2) la card Quick add ("Quick add is on/off: …", il testo segue l'interruttore, che si può
provare; Back / Done). Done e Skip riportano alla Home. **Scelto dopo due giri di mockup** (`SetupTour.kt`):
la prima idea (due schermate di benvenuto con login e scelta della modalità) è stata sostituita da questa perché usa i
controlli veri nel posto dove si ritrovano e non lascia schermate finte da tenere allineate; il salto alle Impostazioni
parte da un tocco ("Set up"), non da solo (un cambio di schermata senza gesto disorienta). **Evidenziazione senza
spotlight**: bordo da 2,5 dp nel colore primario con un alone, disegnato FUORI dai limiti (4 dp, il contenuto non si sposta);
le altre zone (card Pro, Catalogs, Appearance, Danger zone) a 38% e con i tocchi assorbiti da un `clickable` (non da un (dal 2026-12-26 si evidenzia solo la riga di Simple mode, § Impostazioni)
`pointerInput` che consuma: impedirebbe lo scorrimento da lì); la pagina scorre da sola alla zona (`positionInParent`
della sezione Collection), con 220 dp di spazio in fondo per la scheda del passo. "Skip" chiude tutto il percorso.
- **Stato**: `UserSettings.setupTour` (`PENDING`/`DONE`, chiave `setup_tour`), solo "da fare / fatto"; il passo vive nella
  schermata (`rememberSaveable`). "Set up" e "Later" (anche chiudere la scheda) lo mettono a DONE subito: se il processo muore
  a metà non ricompare. **Installazioni esistenti non vedono nulla** (te, i tester, chi aggiorna): senza valore salvato, se
  l'hash del catalogo c'è già in SharedPreferences `dataset` è DONE (`resolveSetupTour`). Si decide alla prima lettura delle
  preferenze, PRIMA del seeding, e si salva subito: altrimenti alla seconda apertura anche un'installazione nuova sembrerebbe
  esistente. Verificato sul telefono: aggiornando sopra l'app esistente il valore è DONE. **Per rivedere il percorso**: nella
  sezione Developer delle Impostazioni (solo build di sviluppo) c'è "Replay setup tour": rimette il valore a PENDING
  (`UserSettings.restartSetupTour`) e torna alla Home, dove ricompare la scheda. Senza, con `adb` e l'app ferma:
  `run-as com.michele.eurocoins sed -i 's/setup_tour">DONE</setup_tour">PENDING</' shared_prefs/settings.xml`.
- **Consenso UMP**: in UE il modulo compare allo stesso avvio, quindi la scheda aspetta `AdsConsent.settled` (modulo chiuso,
  non richiesto o errore) oppure il Pro. Ordine: consenso, poi benvenuto.
- Il testo del passo "account" non cambia se l'utente è già collegato (non succede al primo avvio). Nessun "rivedi il tutorial"
  nelle Impostazioni (non chiesto). `SetupTourTest`. **Verificato sul telefono (2026-10-19, build debug, tema scuro, account
  già collegato)**: scheda sulla Home, passo 1 con cornice e alone, passo 2 con il testo che passa da "off" a "on" toccando
  l'interruttore, Done che riporta alla Home senza che la scheda ricompaia (`setup_tour` = DONE). Non verificati: tema
  chiaro, font ingrandito, utente non collegato (la card account mostra l'invito invece dell'email), Skip e il tasto
  indietro a metà percorso.

### Insights (2026-10-25, unito a `main` il 2026-11-02)

**Dal 2026-12-26 Statistics non è più qui**: è una pagina sua (§ Statistics a un tocco dalla Home). Sotto, dove si legge "scheda
Statistics", ora è la pagina; il contenuto delle card è lo stesso.

Pagina raggiunta dall'icona grafico accanto all'ingranaggio della Home (`ROUTE_INSIGHTS`, `ui/insights/`), con **tre
schede a segmenti** (stessa grammatica di Years / Countries / All): **History** (si apre per prima: la storia, gli stati
per accordo, la mappa del 2007), **Coins** (di che metalli sono fatte le monete) e **Statistics** (Pro, lucchetto
sull'etichetta da Free). Divisione scelta con il proprietario il 2026-10-25: la pagina era arrivata a più di quattro
schermate con due argomenti scollegati, la storia (da leggere) e i materiali (da toccare); il selettore sta fermo in alto
mentre si scorre, ogni scheda ha le sue fonti e riparte dall'alto. **Statistics** (Pro, `StatisticsTab.kt`, conti
puri in `data/CollectionStats.kt` con `CollectionStatsTest`, `InsightsViewModel`): una sola scheda e non Collection e
Spending separate, per non avere quattro segmenti. Pagina unica con segmenti e non una voce a parte (con lo scorrimento
unico il lucchetto sarebbe finito a metà pagina). Non ancora fatto: aprire da Pro sull'ultima scheda vista (ora si apre
sempre su History). Il nome "Insights" è provvisorio (questione di secondo ordine).

**Contenuto di Statistics** (deciso con il proprietario il 2026-10-25 dopo due giri di mockup), in quest'ordine: **Your
collection** (totale e le due barre: 93 / 613 e 195 / 328 = 288 / 941, gli stessi conti della Home), **By country** (un
elenco, non la mappa a tessere, "non mi fa impazzire": bandiera, nome, barra, "x / y · n missing"; chip
Commemorative / Regular Issues; ordine "Closest to complete" (completi in fondo) o A to Z; 6 paesi e "Show all"; il tocco
apre la lista del paese già su Missing, o la schermata Regular del paese), **Milestones** (paesi, anni, serie Regular e
emissioni comuni completi), **By year** (completamento commemorative 2004-2026), **By finish** (Standard / BU / Proof, una
moneta con più finiture conta in ciascuna) e **Spending** (solo se almeno una voce ha un prezzo; "Based on N of M items with a
price"; spesa per anno solo con prezzo e data). **Free o Pro: tutta la scheda è Pro**, con un'anteprima sfocata di "Your
collection" e l'invito (il blur c'è da Android 12; sotto resta attenuata). Scartate: **Added over time** (le monete si
registrano a gruppi, grafico a scalini), la mappa a tessere, il valore di mercato (nessuna fonte, sfiora il consiglio
finanziario) e la classifica di rarità dalle tirature (7 paesi hanno un contingente, non una tiratura). La spesa conta anche
le voci di monete nascoste (microstati): i soldi sono spesi comunque; i progressi no. `CoinListViewModel(startMissing)` e la
rotta `coins/{kind}/{value}?missing=true` servono al tocco su un paese. **Provata sul telefono (2026-10-25)**: numeri uguali
alla Home, il tocco su Italia apre la lista su Missing (3 monete), il chip Regular e il tocco su Spagna aprono la serie.
**Rifiniture del 2026-10-25** (mockup approvato): (1) nelle due righe di Your collection **conteggio e percentuale pesano
uguale**, "93 / 613 · 15.2%" con il puntino come nel totale (prima solo il conteggio, in piccolo); (2) **Spending ha
"Most expensive"** (`SpendingPodium.kt`, `SpendingStats.ranking`, `SpentItem`): con **almeno tre voci con prezzo** un podio a
tre gradini 2° · 1° · 3° con la foto del lato nazionale di ciascuna (miniature degli elenchi: stessa nitidezza, anello e
segnaposto), prezzo sul gradino; sotto "See all N" apre un pannello di sola lettura con **TUTTE** le voci con prezzo, dalla
più cara (rango, foto, "Paese · anno" o "Paese · taglio · anno", finitura e data, prezzo). Con una o due voci solo le righe,
niente podio né pulsante. **Si classificano le voci** (finitura, annata, zecca), non le monete: la stessa moneta in BU a 35 € e
Standard a 5 € sono due righe. Altezze dei gradini fisse (non proporzionali al prezzo: con 35 € e 10 € il terzo si
schiaccerebbe), tinte del primario (1° pieno, gli altri più trasparenti) e niente oro/argento/bronzo (il bronzo vale
"attenzione"). I microstati nascosti restano in classifica ma senza foto. Podio e pannello **provati sul telefono con una
build temporanea che duplicava le 2 voci reali** (la collezione vera ha solo 2 prezzi su 298); non verificati tema chiaro (il
testo bianco sui gradini più trasparenti potrebbe avere poco contrasto) e font ingrandito. Il tocco su una riga del pannello
NON apre la moneta (proposto, non chiesto). Da rivedere con lo stesso metodo le altre card, una per volta.
**Tocco sulle voci e prove (2026-10-25, richiesta del proprietario)**: ogni gradino del podio e ogni riga del pannello apre il
dettaglio della moneta, **a pagina sola** (`CoinPagerSession.openSingle()`, `RegularPagerSession.open(una riga)`: niente
contatore, nessuna lista di provenienza da cui scorrere). `SpentItem.target` (`SpentTarget`): commemorativa = `Coin.id`; Regular =
la serie GUARDATA che contiene l'anno (`viewedDenomination`), non quella di origine, perché un taglio invariato compare in più
serie e ogni annata cade nella finestra di una sola (5 cent francese 2023: salvato con la serie 1, si apre la serie 2; senza
anno resta la serie della voce). Senza destinazione (microstato nascosto) la riga non è cliccabile. Il pannello **non si chiude**
al tocco: al ritorno dal dettaglio si ritrova aperto sulla stessa lista (lo stato `sheetOpen` è `rememberSaveable`). Provato
sul telefono con una build temporanea che aggiungeva voci finte (anche una Regular): Belgio 2006 e "France · Series 2" si aprono
giusti. **Provati anche**: font di sistema a 130% (corretti: il numero del terzo gradino si tagliava, ora i gradini crescono con
`fontScale`; i due riquadri Total/Average hanno la stessa altezza con `IntrinsicSize.Min`), tema chiaro (terzo gradino più scuro,
alpha .8, e alto 46 dp: il testo bianco aveva poco contrasto), "Show all 24 countries" (ok), tocco su Italia/Spagna (ok).
**Anteprima da Free corretta (2026-10-25, variante A dopo mockup)**: l'invito ("Statistics is part of Pro", `LockedPreview`)
era sovrapposto alla card sfocata di "Your collection" e, più alto di lei, la copriva quasi tutta: restavano solo i bordi
sfumati. Ora la card sfocata (blur 4 dp, alpha .6) sta intera in alto e l'invito è un blocco SEPARATO sotto, centrato, con
la frase completa e "Go Pro". Scartata la B (invito compatto sulla metà bassa): copriva proprio le due barre per catalogo e col
font grande sarebbe tornato a coprire tutto. Verificato sul telefono, tema scuro e chiaro (spegnendo "Simulate Pro"); non con il
font ingrandito.
**Da Free: la pagina VERA, sfocata, con l'invito fermo al centro (2026-10-25, su idea del proprietario; sostituisce la pila di
tre card sotto l'invito, "sembra vuoto", e prima ancora la sola prima card)**: `StatisticsLocked` mostra le stesse sei card del Pro
(`StatisticsCards`, un solo elenco per i due casi) dentro una colonna che scorre, e sopra di essa `InviteCard` compatta
("Statistics is part of Pro" / "Progress, milestones and spending. No ads." / "Go Pro") centrata nell'area della scheda e ferma
mentre la pagina scorre sotto; i titoli passano dietro la card, come in ogni paywall. **Titolo nitido e corpo sfocato**: ogni
card è uno `StatCard(titolo) { corpo }`, il corpo è un `CardBody` che da Free (`LocalLockedStats`) si sfoca a **12 dp**
(`LockedBlur`) con alpha .85 e `clearAndSetSemantics`; il titolo sta fuori e resta leggibile. **La sfocatura è un requisito,
"davvero importante, non si deve leggere nulla"**: a 4 dp il "288" e le percentuali si intuivano ancora; sfocare l'intera card
nascondeva anche i titoli, per questo il blur sta sul corpo e non sulla card. **Tocchi spenti**: callback vuote e "See all"
disattivato (`MostExpensive` legge `LocalLockedStats`), altrimenti si aprirebbe la classifica leggibile. **Sotto Android 12** il blur
non esiste: il corpo non si disegna e resta un riquadro spento (i numeri veri non si leggono mai). Verificato sul telefono in
tema scuro, tutte le sei card, tocco su una riga che non fa nulla, da Pro la scheda è invariata; NON verificati tema chiaro, font
ingrandito (la card dell'invito potrebbe coprire molto), Android sotto 12 (nessun dispositivo) e le prestazioni su telefoni lenti
(blur su sei card).

**Card "Progress" al posto di By country e By year (2026-11-01, mockup cliccabile approvato)**: una sola card con titolo
"Progress" e riga "The closest to complete first. Tap one to see what's missing.", due chip per il catalogo (Commemorative /
Regular Issues) e un selettore dell'asse **Country | Year** per le commemorative e **Country | Value** per le Regular Issues
(il secondo segmento cambia nome con il catalogo; chip e selettore hanno la stessa larghezza, due metà uguali, bordi allineati:
prima i chip erano più stretti e "non centrati"). **Sempre dalle più vicine al completamento** (frazione più alta, complete in
fondo, a pari avanzamento l'anno più recente, poi il nome): niente chip di ordinamento (scelta del proprietario), 6 righe e "Show all N
countries/years" per le liste lunghe; i tagli sono 8 e stanno tutti. Righe: bandiera per i paesi, niente per gli anni, la moneta
disegnata in scala per i tagli (`DenominationCoin`). **Perché Value e non Year per le Regular**: una riga è un taglio di una
serie e una serie copre anni diversi, quindi un anno non esiste (come nel catalogo Regular, dove al posto di Years c'è Values);
Year forzato avrebbe richiesto un anno di inizio serie e il tocco non avrebbe aperto una lista coerente. **Anni con emissione
comune**: due righe, quella dei singoli paesi e quella con la pillola COMMON ISSUE, come la griglia Years di Browse
(`YearStat.joint`, `CollectionStats.yearRows`; `years` aggregato resta per i traguardi). `CollectionStats.values`
(`ValueStat`) = `denominationRows()` per taglio, 41 righe ciascuno, gli stessi totali della Home. **Tocco**: paese commemorativo →
lista del paese su Missing (come prima); paese Regular → schermata del paese; anno → `coins/year/<anno>?missing=true` (o
`year-common`); taglio → `regular-denominations/<taglio>?missing=true` (`RegularDenominationListViewModel(startMissing)`,
nuovo). La card "By year" a grafico è tolta (le righe la sostituiscono). **Non fatto**: By finish dentro Your collection e
la revisione di Milestones (restano card a sé). **Verificato sul telefono (tema scuro)**: chip e selettore allineati, righe
Year con la pillola COMMON ISSUE, righe Value con le monete in scala, e i tre tocchi nuovi (anno 2005 → lista su Missing con 2
monete; taglio 20 cent → elenco dei paesi su Missing; "2007 · Common issue" → 7 monete, come dice la riga). Non provati: tema chiaro,
font ingrandito, la vista Free (la card si sfoca come le altre) e "Show all" in Year.

**Regola per tutta la scheda Statistics (2026-11-01, richiesta del proprietario)**: **ogni card deve avere qualcosa di cliccabile,
nessuna è fine a sé stessa**. Progress, Spending, By finish, Milestones e Your collection lo sono.

**Your collection cliccabile (2026-11-01, variante A dopo mockup)**: la riga di ogni catalogo (`CatalogRow`) ha un chevron dopo
la percentuale e apre ciò che si possiede, già su Owned: le commemorative nella scheda All (`coins/all/all?owned=true`,
`CoinListViewModel.startOwned`), le Regular nella scheda All di Regular Issues (`regular-issues?owned=true`,
`RegularIssuesViewModel.startOwned`: scheda ALL e `allOwnership` OWNED). Con niente di posseduto la riga non si tocca e la
freccia manca (lo spazio resta, i numeri non si spostano). Progress apre su Missing, questa su Owned: le due card si completano.
Scartata la B (riga "View owned" sotto ogni catalogo: +2 righe e un invito che le altre card non hanno). **Verificato sul
telefono (tema scuro)**: Commemorative apre "93 coins found" tutte con la matita, Regular la scheda All con tutte le righe
possedute, e il FILTER ha il pallino; indietro riporta a Statistics. Non provati: tema chiaro, font ingrandito, vista Free.

**Badges (2026-11-01, mockup cliccabile approvato, `data/Badges.kt` + `ui/insights/BadgesCard.kt`)**: card dopo Milestones (dal
2026-12-31 una pagina sua, gratis e con venti medaglie: § Medaglie gratis e menu in Home).
**Sedici medaglie DERIVATE dalla collezione ogni volta, mai salvate** (niente backup, niente migrazioni, non si perdono
ripristinando; `badgesOf`, `BadgesTest`). Dodici "badge" tonde con progresso (First coin, 100/250/500 coins, First BU, First
Proof, Common issue, First country, 5 countries, First series, 10 series, Five mints) e quattro "Just for fun" a QUADRATO MORBIDO
(il cerchio dice "soglia", il quadrato "battuta"): **Big spender** (€100 spesi), **Triple threat** (la stessa
moneta in Standard, BU e Proof), **Pocket change** (una moneta registrata al valore facciale o meno, come una 2 euro trovata nel resto: €2.00 le
commemorative, il taglio per le Regular, `faceValueCents`; ex "Lucky find", rinominata perché nome, icona a coriandoli e "face
value" non dicevano cosa fare: ora portafoglio e "Price it at €2.00 or less"), **Letter hunter** (tutta la serie EFS: gli otto tagli della Grecia 2002 con la lettera nella stella, progresso x / 8 con "Still to find: 1 cent, 1 euro."; ex "Letter spotter" che bastava una moneta sola; simbolo la scritta "EFS" nel quadrato, come i numeri delle soglie). **Soglie delle monete (2026-11-01, mockup approvato "molto meglio")**: First coin conta ogni moneta, ma 100 / 250 / 500 contano
SOLO le commemorative (613 oggi; 50 era troppo basso per chi ne ha già 93) e mostrano il NUMERO dentro la medaglia al posto di tre
icone scollegate (salvadanaio, livelli, medaglia): una scala sola. Le Regular restano fuori dalle soglie (un equivalente, per
esempio 100 e 250 righe su 328, sarebbe 18 medaglie: non chiesto). Scartata la Scartata la **Shopping spree** (cinque monete con
la stessa data) su giudizio del proprietario. Conquistata = cerchio pieno `primary`; da fare = bordo tratteggiato e il progresso
sotto ("37 / 40": per le "prime" la barra segue il candidato più vicino, non un vuoto 0 / 1; per i soldi la percentuale). Il tocco
apre SOTTO la griglia (non un pannello) il perché, e se non conquistata barra, progresso, riga "X is the closest: 3 to go" e un
tasto verso ciò che manca (stesse destinazioni di Milestones e di "Most expensive", risolte in `EuroCoinsNavHost`; nessun tasto per
BU, Proof, Big spender e Pocket change: non c'è niente da aprire). **Sempre tutte e sedici** (2026-11-01, correzione del proprietario):
la prima versione nascondeva le medaglie che dipendono da dati facoltativi (prezzi → Big spender e Pocket change; una lettera di
zecca → Five mints) finché non erano usati, per non mostrare un traguardo bloccato per sempre; sul telefono il contatore diceva
"15" e il proprietario ne ha contate 15 su 16: nasconderle toglieva anche la scoperta della funzione. Ora restano visibili con una
nota che dice come arrivarci ("Add prices to your coins to get started.", "Record the mint of your German coins to get started.";
Five mints senza dati apre le commemorative tedesche). **Il filetto "Just for fun" è tolto**: una griglia sola, le quattro
chiudono l'ultima riga e la forma (quadrato morbido) basta a distinguerle. Da Free la card si sfoca come le altre. **Verificato
sul telefono (tema scuro, dati veri)**: cerchi pieni e tratteggiati, quadrati morbidi, tocco su "First country" (barra 37 / 40,
"Italy is the closest: 3 to go") e il tasto che apre le 3 monete italiane mancanti; dopo la correzione le sedici medaglie
con Five mints ("0 / 5", "Show the German coins" apre "16 coins found" su Missing). Con le soglie nuove: numeri "100", "250", "500" dentro i cerchi e "93 / 100" sotto, Pocket change con il portafoglio e il suo testo ("5 of 16 earned").
Non provato il font ingrandito sui numeri nel cerchio da 52 dp. Una riga tutta conquistata non riserva la
riga vuota del progresso (gli spazi si allargavano). Non provati: tema chiaro, font ingrandito, vista Free, il tasto delle altre
medaglie. **Non fatto**: medaglie nascoste/segrete, notifiche al conseguimento, un posto
fuori da Statistics dove mostrarle (idea: nella Home accanto al contatore), "Customize" per nascondere le card (parere dato:
nascondere sì, riordinare no, da fare con il numero di card definitivo).

**Testo della card Pro (2026-11-01)**: da "No ads · German mints" a **"No ads · Statistics · Mints"** (il Pro ora sblocca anche la scheda Statistics di Insights, e la card non lo diceva): è il testo accanto alla pillola del prezzo, quindi corto e su UNA riga. **La prima versione "Statistics · German mints · No ads" (33 caratteri) si TRONCAVA sul telefono e perdeva proprio "No ads", la promessa principale**: ora 27 caratteri, "German mints" accorciato in "Mints" (il resto dell'app lo nomina ancora "German mints"), visibile per intero a 375 dp con il font normale. **Non provato con il font ingrandito**: lì potrebbe troncarsi; se capita, accorciare ancora (per esempio "No ads · Statistics"). Prima di un nuovo .aab restano un `versionCode` più alto di 2 e niente `-PallowTestAds`.

**Titoli delle card (2026-11-01)**: "By finish" → **Shine** (scelta del proprietario tra Shine, Finishes e Polish: BU e Proof sono le finiture lucide) e "Spending" → **Money**. "Splurge" era la proposta ma il proprietario ha notato che è slang poco comprensibile a chi sa poco inglese: **per i testi usare parole semplici**, niente slang né giochi di parole che richiedano un buon inglese. I nomi interni nel codice (FinishCard, SpendingCard) non sono cambiati.

**Milestones con anelli e sottotesti accorciati (2026-11-01, variante A dopo mockup)**: ogni traguardo è UNA riga toccabile, un anello di avanzamento con il numero di set completi a sinistra, il nome con "x / y" e sotto "Closest Italy · 3 to go" (o "All done", senza tocco), freccia a destra; prima erano una barra più una riga tinta (due blocchi per traguardo, barre quasi vuote che sembravano fredde). I nomi sono Countries, Years, Regular series, Common issues. **Sottotesti sotto i titoli accorciati su richiesta** ("Closest first. Tap one to see what's missing.", "Commemorative coins by finish. Tap to see them.", "Based on 2 of 298 items with a price.", "Your collection in numbers. No ads." nell'invito al Pro) e quello di Milestones tolto: le righe si spiegano da sole.

**Milestones = OBIETTIVI PERSONALI scelti dall'utente (2026-11-01, mockup cliccabile dopo tre giri; `data/Goals.kt`, `GoalStore`, `MilestonesCard.kt`, `GoalsTest`)**: i quattro traguardi fissi ("0 / 24 paesi", a zero per quasi tutti, nessun dopo, doppioni di Progress e delle medaglie) sono TOLTI (i `Milestones` di `CollectionStats` restano perché le medaglie li usano). Ora la card ha una riga per obiettivo (anello, nome, "x / y · N to go" o "Done · well played", freccia verso ciò che manca, X per toglierlo), la pillola "New milestone" in fondo e, a card vuota, un invito con il suggerimento più vicino. **Quattro tipi**: paese, anno, serie Regular, numero di monete (solo commemorative). **L'utente non scrive mai niente** (il proprietario temeva "cose stupide e potenzialmente dannose"): si sceglie da elenchi chiusi generati dal catalogo che offrono SOLO ciò che si può ancora completare, dal più vicino (come Progress), con "Already added" sul già presente; i numeri di monete partono sopra quelli posseduti (scala di 25 in 25, al massimo sei valori) e si fermano al catalogo. **Niente soldi né scadenze**, di proposito (spingerebbero a spendere o metterebbero fretta). Al massimo 5 attivi ("Up to 5 at a time"). **Un obiettivo raggiunto resta raggiunto per sempre** (`Goal.doneAt` = giorno, segnato dal `InsightsViewModel` una volta sola): se il catalogo cresce o si tolgono monete non si riapre; un bersaglio che non c'è più nel catalogo mostrato (paese nascosto) non si disegna ma resta salvato. Chiave NATURALE (paese stabile, anno, `RegularIssueSeries.stableKey`, numero), mai un id. Salvati in SharedPreferences `goals`. **Backup su Drive, formato v6 (2026-11-01)**: gli obiettivi viaggiano nel backup (`BackupFile.goals`, `BackupGoal`: tipo come stringa e chiave naturale, un tipo sconosciuto si salta). **La versione 6 si scrive SOLO se c'è almeno un obiettivo** (`versionFor(hasMints, hasGoals)`: 6 con obiettivi, 5 con sole zecche, 4 altrimenti), come le zecche: chi non li usa non obbliga un secondo telefono ad aggiornare; un'app più vecchia rifiuta il v6 come "più nuovo". **Il ripristino sostituisce gli obiettivi SOLO se il file è v6** (`includesGoals`): un backup più vecchio non cancella quelli del telefono (come il v1 con le Regular). Gli obiettivi contano per lo stato "N changes not backed up" (aggiunto, tolto o raggiunto = una modifica; un'istantanea v5 o più vecchia li fa risultare "non salvati", mai "aggiornato" per dati che su Drive non ci sono), quindi il salvataggio automatico parte anche solo per loro. Un backup NON parte mai con la sola presenza di obiettivi (la collezione vuota resta vietata). Il dialog di ripristino NON elenca gli obiettivi (scelta: tenerlo com'è; il ripristino li sostituisce con quelli del file). Il Reset della collezione NON li tocca. `BackupGoalsTest`. **Non verificato con Drive vero** (serve l'account). **Pannello a schermata unica con bandiere e pile (2026-11-01, mockup approvato)**: il pannello "New milestone" non ha più due passi (tipo, poi scelta) né il testo "Back" (in alto a sinistra, il punto più lontano dal pollice, e il gesto indietro di sistema chiudeva tutto): in cima lo STESSO selettore a segmenti di Progress (Country, Year, Series, Coins), sotto l'elenco di quel tipo, con altezza minima fissa così cambiando tipo il pannello non si ridimensiona. Davanti al nome: la BANDIERA per paesi e serie (`GoalOption.paese`), la PILA DI MONETE per i numeri (le stesse delle medaglie, `coinStackFor`: una colonna fino a 249, due fino a 499, tre da 500), NIENTE per gli anni (il numero è già il suo simbolo; il cerchio di stelle per le emissioni comuni scartato dal proprietario, "c'è già la scritta"; e nell'elenco non c'è nessuna scritta "common issue", nel mockup l'avevo aggiunta io). Nelle righe della card nessuna icona: l'anello è già il simbolo. **Verificato sul telefono (tema scuro)**: quattro segmenti, bandiere allineate al nome in Country e Series, anni solo numero, pile in Coins; il pannello ha altezza FISSA (440 dp per l'elenco): con un minimo e basta il tipo Coins, di sei righe, restava più basso e il pannello saltava cambiando tipo. **Le pile di Coins crescono di una moneta a ogni riga** (da una a sei, `pileSize`, `drawCoinColumn`; verificato sul telefono): prima ogni riga prendeva la pila della medaglia più vicina e le sei scelte (100..225, sotto la soglia di 250) erano tutte uguali, il simbolo non diceva niente. **Verificato sul telefono (tema scuro, dati veri)**: card vuota con l'invito e il suggerimento "Complete Italy" (toccandolo diventa l'obiettivo e il suggerimento sparisce), il pannello a due passi con i quattro tipi, le liste dal più vicino (Germany 19 / 35, 2005 con 6 / 8, Spain Series 3 con 7 / 8), "Already added" sull'Italy, la scala 100, 125, 150… per le monete, il limite a cinque con la pillola spenta e "Up to 5 at a time. Remove one to add another.", il tocco su una riga (apre la Spagna sulla Series 3) e la X. Non provati: un obiettivo che si chiude davanti ai tuoi occhi, il tema chiaro, il font ingrandito, la vista Free.

**Customize: mostrare, nascondere e RIORDINARE le card di Statistics (2026-11-01, mockup approvato, `StatsLayout`, `CustomizeSheet`)**: un'icona regolazioni (`Tune`) nella barra in alto a destra, solo sulla scheda Statistics e solo da Pro (da Free la pagina sfocata mostra sempre tutto, con l'ordine di fabbrica); nella barra e non accanto al selettore perché lì comparirebbe e sparirebbe cambiando la larghezza dei segmenti. Apre un pannello dal basso con una riga per card: maniglia a TRE LINEE (`Reorder`, scelta del proprietario al posto dei sei puntini) che si trascina, simbolo, nome, interruttore; "Reset" in alto a destra (parola del "Filter & sort", si spegne se non si è cambiato niente; "Show all" scartato perché col riordino non basta), "N hidden. Your data stays as it is." sotto. **Il riordino lo ha voluto il proprietario** ("abbastanza gratis" nel pannello): il mio parere era "nascondere sì, riordinare no" perché pensavo al trascinamento nella pagina; dentro un pannello con sei righe fisse costa poco. Your collection non si spegne mai. Salvato in SharedPreferences `settings` (`stats_layout`, `UserSettings.statsLayout`) come testo tollerante ("collection,progress,...;shine": nomi sconosciuti ignorati, card nuove accodate in fondo), NON nel backup. Il trascinamento passa solo dalla maniglia (il pannello si chiude dal bordo in alto) e ogni riga ha "Move up/Move down" per TalkBack. `StatsCard.title/icon` sono la fonte unica dei titoli delle card. `StatsLayoutTest`. **Dove sta il comando (2026-11-01, domanda del proprietario "abbiamo sempre cercato di mettere questo tipo di pulsanti a portata di dito")**: PRIMA un'icona `Tune` nella barra in alto a destra, il punto più lontano dal pollice; ORA una pillola a contorno "Customize" in FONDO alla pagina Statistics, centrata dopo l'ultima card (arrivati in fondo il pollice è già lì), e la barra in alto non ha più l'icona. Costo accettato: si scopre scorrendo, per un'impostazione che si fa una volta. Con tutte le card spente il pulsante è nel messaggio "No cards to show", quindi non se ne mostra un secondo. Verificato sul telefono. **Aggiornamento (2026-11-01, scelta del proprietario)**: ogni card si può spegnere, anche Your collection (il blocco era una difesa contro la pagina vuota ma l'icona nella barra resta sempre e Reset rimette tutto), e la scritta "N hidden. Your data stays as it is." è TOLTA (inutile: nessuno pensa che spegnere una card cancelli dati). Se si spengono tutte e sei la pagina mostra "No cards to show" con il pulsante "Customize" che riapre il pannello (l'ultimo interruttore NON si blocca: uno che non risponde confonde più di una pagina vuota). **Verificato sul telefono (tema scuro)**: l'icona in barra, il pannello con Your collection bloccata, il trascinamento dalla maniglia (anche verso l'alto, sul pannello aperto senza chiuderlo), Reset che rimette ordine e card, "1 hidden. Your data stays as it is.", la pagina che segue subito. Le maniglie sono le TRE BARRE di `Icons.Filled.Menu` (`Reorder` si leggeva come cinque righe fitte). Una volta l'ordine salvato è uscito mescolato dopo una sequenza trascinamento, Reset e interruttore, **non riproducibile**: sospetto la copia di lavoro del pannello, che si riallineava in modo asincrono al layout salvato con `LaunchedEffect` e con gesti rapidi poteva tornare a un valore vecchio; ora parte dal layout salvato e non si riallinea più (il pannello è l'unico a scrivere mentre è aperto). Se capita ancora, guardare `stats_layout` con `run-as`. Non provati: font ingrandito, tema chiaro, TalkBack e il riavvio dell'app con un layout personalizzato.

**Titoli di card con simbolo (2026-11-01, variante A dopo mockup)**: davanti al titolo di ogni card di Statistics un'icona Material a tratto sottile in verdigris (24 dp, `StatCard(title, icon)`): Your collection `Inventory2`, Progress `TrendingUp`, Milestones `Flag`, Badges `MilitaryTech`, Shine `Flare`, Expenses `Receipt`. Scartata la B (icona in un quadrato tinto: sei elementi colorati in più). Solo Statistics, non History e Coins. "Money" → **Expenses** (il proprietario voleva "una roba tipo Expense"; plurale perché è la card delle spese). **Progress**: i due selettori (catalogo e asse) sono ora lo STESSO componente a segmenti, prima chip da una parte e segmenti dall'altra. Verificato sul telefono (tema scuro): icone davanti ai titoli, selettori di Progress identici, Shine ed Expenses. Non provati: font ingrandito, tema chiaro, vista Free.

**Badges: dettaglio sotto la riga (2026-11-01)**: il dettaglio di una medaglia non sta più sotto tutta la griglia (quattro righe più in basso, spesso fuori schermo, con l'`animateContentSize` che il proprietario non amava) ma SUBITO SOTTO la riga toccata, con la stessa apertura dall'alto con dissolvenza della History (`Reveal`). Riga e dettaglio sono un solo elemento della colonna: con lo spazio tra gli elementi un dettaglio chiuso lascerebbe 10 dp in più.

**Prova da Play, versione 3 (2026-11-02)**: il pacchetto `euro-coins-1.0-vc3.aab` (firmato con la chiave di upload, ID AdMob veri, senza `-PallowTestAds`) caricato nel TEST INTERNO e installato dal link; verificato sul telefono con la build di Play (installer `com.android.vending`): accesso Google, ripristino da Drive (collezione e obiettivi tornano, formato v6), acquisto del Pro con la carta di prova (Statistics si sblocca, la card diventa "Euro Coins Pro"). **Lezione**: l'account che testa gli acquisti va aggiunto in Play Console → Gestisci account → Test licenza (spuntare la lista "Io"), altrimenti la finestra di acquisto addebita sul saldo Google Play: la lista dei tester del test interno è una cosa diversa. Annunci: nessun annuncio sul telefono ("Ad failed to load : 3", no fill) finché l'app non è collegata allo store in AdMob; dopo la pubblicazione registrare il telefono come dispositivo di test. Non provati: TalkBack (attivato per errore dall'utente e disattivato da adb, i servizi BtAuto e Bitwarden non toccati), Restore Pro su un'installazione nuova, il rimborso. Il merge su `main` NON è stato fatto. **Giro di controllo finale (2026-11-01)**: 371 test verdi, release R8 compilata (mapping: enum e classi serializzabili nuove intatte), nessun residuo di debug. Sul telefono verificati in tema scuro e chiaro: Home, Browse, All, dettaglio con il "mazzo", Regular (Values, paese, dettaglio), Impostazioni, Insights (History, Coins, Statistics intera). **Trovato e corretto un difetto con il font al 130%**: "5 countries" si spezzava a metà parola nelle medaglie; ora il testo delle etichette cresce al massimo del 115% (`MAX_LABEL_FONT_SCALE`). **Completato il giorno dopo**: a font 130% Customize regge; in "New milestone" il segmento "Country" si tagliava in "Countr" (corretto: etichette dei quattro segmenti al massimo 115%); la vista Free di Statistics regge (pagina sfocata con l'invito); la card Pro a 130% mostra "No ads · Statistics" (la parola "Mints" non entra: accettato, perde il pezzo meno importante); nell'invito Free "Your collection in numbers. No ads." va a capo lasciando "ads." da sola (cosmetico, non corretto). **Secondo giro a font 130% e tema chiaro (2026-11-02)**: verificati Browse (Countries, All), dettaglio commemorativa, pannello di collezione con finiture attive, Regular Issues (Values, Countries, schermata del paese con chip delle serie, pannello con la striscia degli anni e "Remove", dettaglio con tirature), "View by year", FILTER, Customize e "New milestone". **Trovato e corretto**: la tabella a zecche affiancate (Germania) a 130% andava a capo sull'anno ("200" / "2") e tagliava i numeri ("367.9 N"): la sola griglia (intestazione e righe) ora resta a font normale, selettore e legenda seguono il font. **Rifiniture dello stesso giorno**: l'email nelle Impostazioni resta a corpo normale (a font 130% diventava "jacko1656@gmai…", anche al 115% "jacko1656@gmail.c…"; il resto della riga segue il font), "No ads." dell'invito Free non si separa più (spazio non separabile) e i due importi di Expenses stanno sulla stessa linea in basso. Troncature ACCETTATE e già documentate: segnaposto delle barre di ricerca ("Filter by countr…") e titoli lunghi negli elenchi (card da 80 dp fisse). Non provati a font grande: i dialog di conferma, il percorso guidato del primo avvio, la sottopagina Catalogs. **Non verificati**: il backup con Drive vero, l'acquisto, TalkBack, le animazioni in movimento (solo un fotogramma del "mazzo").

**Badges: ordine e simboli (2026-11-01, tre giri di mockup con il proprietario: "devono essere catchy", gamification)**: la griglia è
in QUATTRO RIGHE PER TEMA, l'ordine lo decide `BadgeId` (non il calcolo; `BadgesTest.theBadgesComeInFourThemedRowsOfFour`):
(1) monete commemorative: First coin, 100, 250, 500; (2) set commemorativi: First country, 5 countries, Common issue, Five mints;
(3) Regular: First series, 10 series, ΕΥΡΩ hunter, Pocket change (le monete trovate nel resto sono le circolanti); (4) finiture e
soldi: First BU, First Proof, Triple threat, Big spender. **Niente scritte nei simboli** (tolti "100", "250", "EFS"): le monete si
IMPILANO e crescono di forma (una moneta, una colonna da 4, due colonne, tre colonne: provato 1/3/5/7 monete in una colonna e tra
250 e 500 c'era "poca differenza"), disegnate in `ui/insights/BadgeArt.kt` su una griglia di 34 unità a tratto sottile; Common
issue = il cerchio delle dodici stelle europee (non il mondo); First series = il tassello di puzzle di Material (`Extension`: "chiudi
il set"). **Scartati per First series**, in ordine: l'icona `Collections`, una fila di monete di taglio crescente, la griglia 4 × 2 di
otto monete in scala reale (troppo piccola a 52 dp, anche in tre file) e quattro tagli, un francobollo con moneta, tre pannelli,
un album, l'ottagono con moneta e un tassello disegnato a mano: **qualunque simbolo fatto di monete piccole non funziona a 52 dp**.
Letter spotter → **ΕΥΡΩ hunter** (la serie EFS greca intera, otto tagli, "ΕΥΡΩ" in lettere greche: proposta del proprietario) con il
tempio (`AccountBalance`: la Grecia), Five mints con la fabbrica (`Factory`) perché la banca va alla Grecia, Triple threat con
tre strati (`Layers`, non più il "3"). Le etichette hanno `widthIn(max = 68.dp)`: "Big spender" e "Triple threat" riempivano la
cella e si toccavano, ora vanno a capo. **Verificato sul telefono (tema scuro)**: quattro righe, colonne di monete che crescono, tassello, tempio, "EYPΩ hunter" a capo su due righe ("ΕΥΡΩ" in maiuscole greche si legge come E Y P Ω), "Big spender" e "Triple threat" non si toccano più. First coin è una MONETA DI FRONTE (cerchio e anello), non di taglio: la barretta sola sembrava un segno "meno"; il cerchio delle stelle è stato ingrandito (raggio 13, punti da 2). Non provati: font ingrandito, tema chiaro, vista Free.

**Milestones come "prossimi traguardi" (2026-11-01, mockup cliccabile approvato)**: i quattro traguardi (paesi, anni, serie
Regular, emissioni comuni) hanno ognuno la barra come prima e SOTTO una riga toccabile col PIÙ VICINO da completare ("Closest
Italy · 3 to go"; "All done" se il traguardo è raggiunto, niente riga se non c'è nulla da proporre). Più vicino = **meno
monete (o righe) mancanti**, a parità il nome (l'anno più recente per gli anni). `Milestones.nextCountry/nextYear/nextSeries/
nextJoint` (`MilestoneNext`, `MilestoneTarget`). Dove porta: paese commemorativo → lista su Missing; anno → lista su Missing,
**quella dei singoli paesi se ha ancora monete mancanti, altrimenti quella dell'emissione comune** (l'anno si conta con tutte le
sue monete, quindi "2012 · 5 to go" può aprire una lista con meno monete); emissione comune → la sua lista; serie Regular →
schermata del paese GIÀ SULLA SERIE giusta (prima si apriva sempre sulla Series 1 e bisognava toccare il chip: nuova rotta
`regular-issues/{paese}?series=N`, 1-based, e `RegularIssueCountryViewModel(startIndex)`; `MilestoneTarget.RegularCountry`
porta `seriesNumber`). Un paese con più
serie si nomina "Spain, Series 2", uno con una serie sola solo "Germany". Costo: nessuna rotta nuova. **Idea in coda, concordata
col proprietario**: medaglie ("badge") sbloccate da obiettivi, calcolate dalla collezione (nessun dato da salvare, backup
invariato), in una seconda parte della card Milestones, con le bloccate in grigio e il progresso; il tocco apre un pannello
con come si ottengono e porta a ciò che manca. Mockup ancora da fare. **Verificato sul telefono (tema scuro)**: By finish (78 / 15 /
0, "None yet" non toccabile, BU apre "All coins" con 15 monete e Owned + BU già attivi nel filtro), Milestones con le quattro righe
"Closest", tocco su "2005 · 2 to go" (lista del 2005 su Missing, 2 monete) e su "Spain, Series 3" (schermata aperta sulla Series 3,
2 euro mancante in cima). Non provati: tema chiaro, font ingrandito, "2007 · 7 to go" e la vista Free.

**Idea valutata, non fatta (2026-11-01)**: dare al Pro la scelta di nascondere e riordinare le card di Statistics. Parere:
nascondere sì (poco costo), riordinare no finché le card sono 5-6. Vedi la conversazione; se si fa, un tasto "Customize" in fondo
alla scheda con un pannello a interruttori, preferenza di dispositivo (SharedPreferences `settings`, fuori dal backup).

**By finish a righe toccabili (2026-11-01, mockup cliccabile approvato)**: non più tre numeri in colonna ma tre righe come in
Progress (`FinishRow`): numero grande, nome della finitura, barra con la quota sulle commemorative possedute ("84% of your 93";
una moneta può avere più finiture, quindi le quote non sommano 100%) e la freccia. Il tocco apre l'elenco di TUTTE le commemorative
già su Owned e su quella finitura: nuova rotta `coins/all/all?quality=BU` (`KIND_ALL`, `ARG_QUALITY`) e
`CoinListViewModel(startQuality)`. Una finitura a zero (oggi Proof) non si tocca e dice "None yet". **Cambio di parere**: avevo
proposto di piegare By finish dentro Your collection, con righe toccabili conviene tenerla a sé (le card restano cinque).
**Non verificato sul telefono** (bloccato): da guardare layout, allineamento delle barre e che la lista si apra su Owned + BU/Standard
con il filtro "Owned quality" già attivo.

**Rifiniture di History e Coins (2026-10-26, richiesta del proprietario)**: (1) **animazione dei due contenuti a comparsa**
di History ("1957–1998", i sei passi, e "Compare the old and the new map"): "non mi fa impazzire, più leggera e anche in
chiusura". Era un `animateContentSize` con la molla di sistema dentro una `TimelineRow` che usava `height(IntrinsicSize.Min)`:
le dimensioni intrinseche vedono il contenuto già aperto, quindi la riga saltava subito all'altezza finale e il contenuto si
animava dentro un riquadro già grande (in chiusura spariva subito e restava il vuoto). Ora `Reveal` (`AnimatedVisibility`,
220 ms in apertura e 180 in chiusura, `expandFrom`/`shrinkTowards` ANCORATI IN ALTO, dissolvenza con `LinearOutSlowIn` che sale
con l'altezza, freccia che gira in 200 ms) e `TimelineRow` disegna linea e pallino sulla riga stessa (nessuna dimensione
intrinseca): l'altezza segue l'animazione e la chiusura è la stessa cosa al contrario. Provata sul telefono con fotogrammi presi
a ridosso del tocco (apertura e chiusura dei sei passi); la mappa usa lo stesso componente, non provata a parte. Se serve ancora
più leggera: `tween` in `Reveal`. (2) **Pillola magnetica rimessa** nella scheda Coins (`MagnetPill.kt`): era nei mockup e
nella prima versione, poi era diventata una riga "Magnet" della tabella. Sta SEMPRE SOTTO il titolo del materiale: la prima
versione la metteva accanto e andava a capo solo dove non ci stava, e il proprietario voleva la stessa posizione ovunque (accanto
non ci starebbe per "Copper-covered steel" né per "Centre slightly magnetic"). Icona calamita, barrata se non è magnetica
(`MagnetIcons`, tratto Tabler "magnet" più diagonale); tre tinte (neutra, verde del primario al 40%, lilla per il solo
centro del 1 e 2 euro) e il significato non sta nel solo colore. `CoinMaterial.magnetism`
è ora un enum (`Magnetism`) e la riga "Magnet" è tolta. Valutata e scartata dal proprietario (2026-10-26): evidenziare con un
anello le monete della stessa famiglia e una riga "Same metal: 2 cent, 5 cent" nel pannello (la scheda resta con una card che
cambia, una moneta per volta; **non riproporre**). (3) **Inviti a toccare** (2026-11-01, mockup approvato, `TapHint` in
`EuroTab.kt`): bandiere e monete sembravano testo fisso e "Tap" in una frase grigia non si notava. Ora l'invito sta su una RIGA
SUA, con l'icona del dito (`Icons.Outlined.TouchApp`), "Tap" in grassetto nel colore primario e il resto in grigio: in History il
sottotesto di "The story of the Euro" è su due righe ("From the Treaty of Rome to 21 countries." e "Tap a country for its dates
and rate."), in Coins "Tap a coin.". Bandiere e monete restano senza riquadro (21 bordi sarebbero troppo). Passo successivo, solo
se ancora poco evidente: un bordo leggero sul primo elemento. Verificato sul telefono (tema scuro): le due righe, l'icona e il
"Tap" in History e in Coins escono come nel mockup; non provato in chiaro né con il font ingrandito.

**"The euro"** (`EuroTab.kt`, dati fissi in `EuroFacts.kt`, `EuroFactsTest`): non viene dalla pipeline né da Numista, sono
fatti pubblici verificati sulle pagine BCE, Commissione e Bundesbank (URL in `HISTORY_SOURCES` e `COIN_SOURCES`, una lista per scheda, mostrati come `SourceCredits`).
Due card più le fonti: (1) **"The story of the Euro"** (con la E maiuscola nel titolo, su richiesta): timeline con una sola tinta. **Ogni voce è un anno con un
sottotesto, SEMPRE, e la stessa forma (anno, sottotesto, paesi); niente titoli** (scelta del 2026-10-25: con titoli solo su
alcune voci sembrava disomogenea; poi anche le voci con solo anno e bandiere "stonavano" accanto a quelle con il
sottotesto, e il layout compatto con l'anno a sinistra è stato tolto: `EuroFactsTest` controlla che nessuna voce sia senza
testo). Per gli ingressi il sottotesto è il numero d'ordine ("The 16th country joins."), che non ripete i nomi dei
paesi e dice quanti sono; un titolo li ripeterebbe. "1957–1998 · 6 steps to the single currency" è chiusa di default (le 6
tappe si aprono con un tocco), poi 1999 ("The euro starts, as money in accounts and payments. Coins and notes come later."
: senza questo "1999" faceva pensare che l'euro circolasse da allora), 2001 Grecia, **2002 "Coins and notes begin, in the
12 countries"** (una tappa senza paesi: è qui che l'euro arriva in tasca) e gli ingressi dal 2007, con bandiera e nome
per intero (due per riga). **Il confronto della mappa del
lato comune sta nella voce del 2007** (la Slovenia è la prima a usare il disegno nuovo, il 1° gennaio 2007): una riga lilla
"Compare the old and the new map" la apre, chiusa di default, e le due foto si scaricano solo allora. **I titoli delle card
sono 20 sp Bold nel colore del testo** (`InsightsTitle`, come le Impostazioni; l'etichetta piccola in verde non bastava). **Il tocco su un paese apre il riquadro con date, vecchia valuta e tasso** (Joined the
euro, Coins and notes, Replaced, Rate: **quattro righe uguali per tutti**; c'era una quinta, "Only euro from", l'ultimo
giorno di doppia circolazione, solo dal 2007 perché per i primi 12 la data non era verificata: tolta il 2026-10-25 perché
disomogenea e poco chiara, e anche dai dati), come nel mockup: la versione con una frase sola era stata una
semplificazione di troppo e al proprietario piaceva il riquadro; **gli stati per accordo stanno in una card a parte, "Also using the euro", NON in fondo alla timeline** (scelta del
2026-10-25: come ultima voce, dopo il 2026, sembrava un fatto avvenuto dopo; non ha una data, Monaco, San Marino e il
Vaticano usano l'euro dal 1999, Andorra dal 2002): per Andorra, Monaco, San Marino e Vaticano ha un riquadro con **le stesse righe degli altri** (Uses the euro since, Coins and notes, Replaced, Rate: scelta
del 2026-10-25, "nella scheda non compaiono le stesse info degli altri stati") più le due solo loro (Own euro coins from,
Agreement). Monaco sostituì il franco francese (6,55957), San Marino e Vaticano la lira (1.936,27); Andorra non aveva una
moneta sua e usava franco e peseta senza corso legale, quindi mostra entrambe le monete con la sigla e i due tassi, ciascuno su una riga (un valore lungo andava
a capo a metà frase), e "2002" come anno d'uso (l'accordo è del 2011, applicato dal 1° aprile 2012). **Semplificata su richiesta**
("troppo pesante e prolissa, con troppi indicatori"): scartati cerchi con il conteggio, legenda a quattro fasi colorate,
barra di avanzamento e 11 tappe prima del 1999. (2) **materiali**: otto monete in scala (`DenominationCoin`) in due
righe e, sotto, UNA CARD che spiega il materiale della moneta toccata (nome, spiegazione con cupronichel e ottone al nichel
dentro la frase, diametro, peso, spessore, bordo, magnete): è la versione del primo mockup, che al proprietario piaceva più
delle tre famiglie con il glossario a parte ("buttato a caso"); la BCE e la Bundesbank non danno le percentuali delle leghe
e non si inventano. **Lato comune** (dentro la voce del 2007): le foto BCE del 50 cent prima e dopo il 2007 in hotlink,
ritagliate sull'area della mappa (`MapPhoto`: la foto è disegnata più grande e spostata; `requiredSize` la CENTRA, lo
spostamento parte dalla metà dell'eccedenza), con una frase (prima: 15 paesi come pezzi separati; dopo: un'Europa continua;
perché: l'allargamento del 1° maggio 2004). Il copyright del lato comune è dell'UE: la Commissione ammette riproduzioni piatte
"non pregiudizievoli per l'immagine dell'euro" e non parla di app né di uso commerciale; stesso rischio accettato per le
altre foto BCE. **Da verificare**: l'anno delle prime monete di San Marino (2002) non è confermato dalla pagina BCE; il
"serpente" del 1972 è stato tolto dall'elenco (fonte debole). Dettaglio dei tassi: Germania e Bulgaria hanno lo stesso,
1,95583. Provato sul telefono (2026-10-25, tema scuro): icona d'ingresso, timeline con titoli, riquadro di un paese, card dei
materiali, ritaglio della mappa (corretto: `requiredSize` centra la foto). Non provati: tema chiaro, font ingrandito,
senza rete (le due foto BCE mancherebbero).

**Banner dell'invito verde** (2026-12-25, `InviteCard`): da Free l'invito aveva lo stesso fondo delle card sfocate sotto, e nel
tema chiaro era bianco su bianco. Il proprietario ha scelto la variante B del mockup: fondo delle schede della Home nei due temi,
testo chiaro (almeno 5:1), "Go Pro" menta nel chiaro e verde chiaro nello scuro, ombra morbida. Scartata la A, bianca con ombra e
velo sulla pagina. Testi, posizione, misure e sfocatura invariati. Provato in chiaro, scuro, a 1.3 e scorrendo.

### Impostazioni

**Riordino del 2026-12-26 (disegno approvato dal proprietario: "un po' caotiche", soprattutto sottotesti e note con i
simbolini)**. Dove non coincide con i paragrafi sotto vale questo. Prima: cinque titoli da 20 sp (due con una riga sola),
icone solo su alcune righe, Simple mode spiegata due volte, Reset tutto rosso con il bordo. Ora quattro blocchi: **Account and
backup** con sotto la scheda del Pro; **Collection**, UNA card con Simple mode, Catalogs ed Export to CSV; **Appearance** (Theme,
Language, "Different coins every day"); **Reset collection** in fondo, da sola e senza titolo, rossi solo icona e nome. I pezzi
stanno in `ui/settings/SettingsRows.kt` (`SettingsGroup`, `ActionRow`, `SwitchRow`, `ChoiceRow`): icona a tratto grigia per ogni
riga, al massimo un sottotitolo, filetto allineato ai nomi, titoli dei gruppi a 13 sp in grigio. Grigie e non verdi le icone:
in una pagina con interruttori verdi e selettori menta il verde deve restare a ciò che è acceso.
- **Righe con interruttore**: si tocca tutta la riga e TalkBack legge un interruttore solo con il suo nome (prima l'interruttore
  non aveva nome).
- **CSV**: l'esito ("Saved 298 entries.") compare come sottotitolo della riga, in rosso se fallisce, e TalkBack lo legge da solo.
- **Catalogs**: il sottotitolo dice cosa c'è dentro o, se qualcosa è nascosto, quello (`catalogsHiddenNote`).
- **Sottopagina Catalogs**: stesso stile. La nota lunga delle zecche è una frase, "Record the mint and see mintages for each";
  da Free al posto dell'interruttore spento c'è la pillola "Pro" con il lucchetto, la stessa del CSV, e la riga apre il Pro.
- **Percorso guidato** (tolto il 2026-12-28): evidenziava SOLO la riga di Simple mode, non tutta la card: Catalogs e CSV sono attenuate e non si toccano,
  o porterebbero fuori dal percorso. Per questo la card non ritaglia il contenuto (la cornice esce di 4 dp) e lo fa ogni riga.
- **Scartati**: la nota con la "i" sotto Simple mode, "Danger zone" (la conferma protegge già), la sezione Catalogs con una riga sola.

Schermata principale (`SettingsScreen`), sezioni: Account and backup (con la card Go Pro
sotto, senza titolo proprio; § Pro e pubblicità), **Collection** (Quick add, § omonima sotto), **Catalogs** (una sola riga
che apre la sottopagina `CatalogSettingsScreen`, vedi sotto), Appearance, Danger zone.

**Riorganizzazione (2026-10-11, dopo mockup)**: la pagina era arrivata a ~2,6 schermate (le card di backup e Pro
sono alte e Quick add aveva aggiunto una sezione). I cinque controlli che si toccano una volta sola, microstati nascosti
e scheda iniziale di ciascun catalogo, stanno ora in una SOTTOPAGINA "Catalogs" (`CatalogSettingsScreen`, route
`settings/catalogs`, le stesse due `CatalogCard` di prima più la card "German mints", una schermata intera), raggiunta
da una riga che è UNA FRASE sul contenuto, uguale per Free e Pro: "Microstates, start tab and German mints"
(`CATALOGS_ROW_TITLE`; variante A scelta il 2026-10-13 dopo mockup). **Storia**: la riga si chiamava "Catalog options"
(ripeteva il titolo della sezione "Catalogs") e sotto aveva il riepilogo dei valori correnti ("Commemorative: Countries
/ Regular Issues: Countries": prolisso, e la scheda iniziale si cambia una volta sola); da Free non diceva che le zecche
tedesche stanno là dentro. Ora le zecche si nominano anche da Free (è l'unico punto dove si scopre che esistono) e
sotto compare una riga SOLO se qualcosa è nascosto (`catalogsHiddenNote`: "Microstates hidden in Commemorative / Regular
Issues / both", "German mints hidden", perché cambia ciò che si vede e i totali). Spazio non separabile (U+00A0) tra
"German" e "mints": senza, a capo dopo "German" lasciava "mints" da solo. `CatalogsSummaryTest`. **Quick add resta IN LINEA sulla principale** (scelta dell'utente, variante "card in linea": è la funzione
nuova e si accende/spegne per provarla, non va cercata in una sottopagina). Appearance resta in linea: una
sottopagina per due controlli sarebbe solo attrito. Scartate: sezioni a fisarmonica (nasconde senza accorciare) e una
sottopagina per sezione (troppo frammentata). Costo: un tocco in più per cambiare uno dei cinque controlli spostati.
Ordine interno delle card, uguale in ogni sezione: prima gli interruttori (`SwitchRow`), poi i selettori a segmenti (`SegmentedChoice`), separati da un filetto. Titoli con "and", non "&" (coerenza con "Account and backup").

**Palette: tre livelli visibili** — neutro (sfondi, testi, titoli), lilla (selezioni) e
rosso (distruttivo), con il verdigris riservato alle azioni (avatar, "Back up now",
"Restore", "Sign out", switch acceso). Scelta fatta su mockup (l'alternativa, tutto
l'interattivo in lilla, avrebbe tolto peso a "Back up now", perché un lilla pallido non
regge un pulsante pieno):
- **Titoli di sezione** in `onSurface` Bold, NON verdigris (sembravano azioni); anche
  "Danger zone" è neutro, il rosso sta solo sulla card di reset (bordo, icona, titolo e
  sottotitolo).
- **`SegmentedButton`** (Default tab, Theme): selezionato `secondaryContainer` (lilla),
  inattivo trasparente, bordo `onSurfaceVariant` al 40% — l'`outline` del tema scuro
  (`34351F`) è quasi uguale alla card e il bordo spariva —, `icon = {}` (la spunta di
  default spostava l'etichetta e sbilanciava le larghezze) e larghezza = testo MISURATO (`rememberTextMeasurer`, minimo 64 dp) + padding, SIMMETRICA (il più largo tra il segmento e il suo opposto): con tre segmenti uguali "Denominations" andava a capo nelle Impostazioni, con pesi diversi sui due lati quello di mezzo non stava al centro, e contando i caratteri "Countries" di mezzo andava a capo a sua volta; i selettori con etichette corte restano pari). **Stessa
  scelta nei selettori di Browse (Years / Countries / All) e di Regular Issues** (`icon = {}`): con
  la spunta "Years" risultava visibilmente decentrato; il segmento selezionato si riconosce già dal
  lilla.
- **Switch** "Hide microstates": colori espliciti anche da spento (bordo e pallino
  `onSurfaceVariant`, traccia `background`) per lo stesso motivo; spunta nel pallino solo
  da acceso.


- **Hide microstates** (Andorra, Monaco, San Marino, Città del Vaticano,
  `MICROSTATE_PAESI`; il sottotesto dice "Andorra, Monaco, San Marino, Vatican", senza "City", per stare su una riga accanto allo switch nel layout standard delle righe con interruttore: con "Vatican City" andava a capo lasciando "City" da solo, uno spazio non separabile spostava solo il problema e il sottotesto a tutta larghezza sotto lo switch (provato) staccava la riga dalle altre. Scartata anche la riduzione a 12 sp): il filtro sta in `CoinRepository.coins`/`paesi`
  (`combine` con `UserSettings.hideCommemorativeMicrostates`), quindi elenchi, griglie,
  ricerca e home lo rispettano tutti e i totali "x / y collected" escludono
  i microstati nascosti. Le monete già possedute restano nella collezione e
  nel backup. **Impostazione INDIPENDENTE per catalogo** (ottobre 2026): Regular Issues ha la sua
  (`hideRegularMicrostates`, filtro in `RegularIssueRepository.series`), così si possono nascondere
  solo da uno, dall'altro o da entrambi. **Struttura: una sezione per catalogo** ("Commemorative" e
  "Regular Issues", `CatalogCard`), ognuna con interruttore + scheda iniziale, al posto della vecchia
  "Catalog and display" (variante A scelta dopo mockup; scartata la B, una sola card con un selettore a
  4 stati Off/Comm./Regular/Both: etichette abbreviate, segmenti stretti, due "Default tab" da
  distinguere). La chiave `hide_microstates` resta e vale per le commemorative; quella delle Regular
  (`hide_regular_microstates`) finché non viene toccata EREDITA il valore delle commemorative
  (`resolveHideRegularMicrostates`), così chi aveva l'interruttore acceso non vede cambiare niente.
- **Default tab**: scheda di Commemorative che si apre per prima
  (`UserSettings.defaultTab`, letto alla creazione del `BrowseViewModel`).
  Scartato il riordino completo dei segmenti: i segmenti restano Years /
  Countries / All. **Anche Regular Issues ha la sua** (`UserSettings.defaultRegularTab`, chiave
  `default_regular_tab`, Denominations / Countries / All, predefinito Countries, letta alla creazione di
  `RegularIssuesViewModel`: cambiarla da Impostazioni vale dalla prossima apertura della schermata,
  come per Commemorative). `UserSettingsTest` copre ereditarietà e valore di ripiego.
- **Rotate home coins** (sezione Appearance, interruttore, **acceso di default**;
  `UserSettings.rotateHomeCoins`): le 4 monete della fascia della Home cambiano ogni giorno.
  Solo on/off, senza scegliere la frequenza (scelta dell'utente; scartati "a ogni apertura",
  che scarica 4 foto nuove a ogni avvio, e "settimanale"). `pickShowcase` (`HomeShowcase.kt`)
  sceglie con seme = `LocalDate.toEpochDay()`: DETERMINISTICO (stesso giorno = stesse monete,
  niente da salvare, foto in cache di Coil), una moneta per paese, solo con foto, rispetta Hide
  microstates perché parte da `repository.coins`. Spento: set fisso (i primi 4 paesi). La Home
  precarica in Coil le foto del set di DOMANI (`nextShowcase`): domani è già pronta, anche
  offline se oggi l'app è stata aperta online. **Foto che non si carica: catena per moneta** (`ShowcaseCoin`): foto di oggi → foto dello stesso slot dell'ultimo set mostrato per intero (`UserSettings.lastShowcase`, salvato quando le 4 sono arrivate; sta già nella cache su disco di Coil, quindi regge anche offline) → moneta DISEGNATA (2€ bimetallica, `FallbackCoins`) se non c'è altro. NON ci sono foto BCE nell'APK come set predefinito: licenza "uso editoriale", da chiarire prima di pubblicare (§ Backlog). **NESSUNA animazione di entrata** (scelta dell'utente: la dissolvenza per moneta di Coil dava comparse scaglionate; una dissolvenza coordinata dopo aver atteso tutte le foto risultava "lenta"; le monete devono esserci all'apertura, come prima della rotazione). Per esserci al primo fotogramma la Home non aspetta il database: `UserSettings` salva gli URL del set di OGGI e di DOMANI (`saveShowcaseUrls`, chiavi `showcase_day_<giorno>`) e `HomeViewModel` li usa subito all'avvio (ripiego: l'ultimo set mostrato); quando arriva il database il set calcolato coincide e non si nota nulla. Le foto sono già nella cache su disco perché la Home le precarica il giorno prima. **Decodifica già in `onCreate`** (2026-10-06, `preloadHomeShowcase`, `HomeShowcase.kt`): misurato su release a freddo, `AsyncImage` partiva solo dopo il layout (60-160 ms dopo `onCreate`) e la foto arrivava ~40 ms più tardi dalla cache su disco, quindi il primo fotogramma usciva coi tondi vuoti e le monete comparivano dopo. Ora `MainActivity` accoda le 8 foto prima di `setContent`, in parallelo alla composizione, e la Home le trova in memoria (`MEMORY_CACHE`, pronte prima del primo disegno). Funziona perché la richiesta è costruita in un punto solo (`showcaseRequest`) con una misura fissa (`Size.ORIGINAL`; dal 2026-12-26 540 px, § Foto più veloci): la chiave della cache in memoria contiene la dimensione, e con quella del layout il precaricamento non potrebbe indovinarla; cambiare la richiesta in `ShowcaseCoin` senza passare da lì rompe l'incontro. Gli URL sono quelli del primo fotogramma (`firstFrameShowcaseUrls`, gli stessi del ViewModel). (Prima non gestito: foto che non si carica il
  giorno stesso.) **Vale anche per la fascia di Regular Issues** (stessa impostazione, stesso
  `ShowcaseCoin`): `pickShowcase` è stato scomposto in un nucleo generico `pickByCountry`
  (paese → elemento, stessa logica "una scelta per paese, deterministica sul giorno") più due
  funzioni sottili in cima, `pickShowcase` (commemorative, invariata) e
  `pickRegularIssueShowcaseUrls` (appiattisce `RegularIssueSeries.immagini` di tutte le serie in
  coppie paese/URL, perché lì non esiste un'entità "moneta" singola come `Coin`). **Regular Issues
  ha ORA la stessa catena di ripiego/precaricamento di Commemorative** (allineata su richiesta
  esplicita, "devono seguire la stessa logica per coerenza e uniformità dell'app" — prima era
  un'estensione minima con solo "foto di oggi → moneta disegnata", `onLoaded` un no-op che non
  registrava mai l'ultimo set mostrato): `HomeViewModel` calcola anche `regularIssueNextShowcase`
  (precaricato in Coil da un secondo `LaunchedEffect` in `HomeScreen`, accanto a quello di
  Commemorative) e `regularShown`/`regularIssueLastShowcaseUrls` tracciano e salvano l'ultimo set
  mostrato per intero, stesso meccanismo di `shown`/`lastShowcaseUrls`. **Le funzioni equivalenti
  in `UserSettings.kt` lavorano su `List<String?>`, non `List<String>` come quelle Commemorative**:
  a differenza delle commemorative (`pickShowcase` restituisce sempre 4 monete dense, mai meno),
  una fascia di taglio di `pickRegularIssueShowcaseUrls` può restituire `null` (nessuna serie ha
  una foto per quella fascia) — filtrare i null prima di salvare sposterebbe gli URL nelle
  posizioni sbagliate rispetto al confronto posizionale di `ShowcaseCoin` (slot per slot), quindi
  `regularIssueLastShowcase`/`regularIssueShowcaseUrlsFor`/`saveRegularIssueShowcaseUrls` non
  filtrano le righe vuote come fanno gli equivalenti Commemorative, le preservano come `null`.
  **Prefisso delle chiavi "giorno" deliberatamente diverso**: `regular_showcase_day_` e non
  `showcase_day_regular_`, per non essere un sottoinsieme del prefisso Commemorative
  `showcase_day_` né viceversa — altrimenti il filtro a prefisso che pulisce le chiavi dei giorni
  passati in uno dei due `saveShowcaseUrls` avrebbe cancellato anche le chiavi dell'altro. Test:
  `HomeShowcaseTest` (solo `pickShowcase`, invariato dal refactoring — nessun test aggiunto per
  `pickRegularIssueShowcaseUrls`, anche dopo questo allineamento).
- **Reset collection**: la riga nella Danger zone dice solo il totale ("Removes 6 coins from this device", una riga sola: con il dettaglio per sezione andava su tre righe); il dialog di conferma con il numero di monete, diviso per sezione (un ELENCO: "This removes the following coins:" e una voce per sezione, "• 85
  Commemorative", "• 4 Regular Issues", `OwnedCounts.rows()`, `OwnedCountsTest`: i nomi dei cataloghi come nel resto dell'app, senza "coins" in coda (lo dice l'intestazione: niente plurale da accordare, scelta dell'utente), la sezione vuota saltata. La frase andava a capo male ("85 coins from Commemorative and 4 coins from Regular Issues", 71 caratteri: a capo dopo "from", visto sul telefono; la versione accorciata "85 Commemorative and 4 Regular Issues coins" non è stata verificata a schermo prima di passare all'elenco); le righe dell'elenco sono corte e non si spezzano. Con una sezione sola resta un elenco di una voce, stessa forma sempre); svuota
  `collection_items` **e** `regular_collection_items` (`CoinRepository.resetCollection` +
  `RegularIssueRepository.resetCollection`). Prima toglieva solo le commemorative e lasciava
  le righe Regular senza dirlo. I tagli Regular si contano distinti per (serie, taglio), non per
  annata. Il backup su Drive non viene toccato: un nuovo backup dopo il reset lo sovrascrive.
  **Aspetto del dialog (2026-10-10, mockup approvato, scelta dell'utente: "adatterei il Reset al Replace e non il
  viceversa")**: stessa grammatica del dialog di ripristino ("Replace your collection?", § Backup). Frase "This removes
  your collection from this phone.", riquadro "THIS REMOVES" con una riga per catalogo e il Total
  (`CountsBox`/`coinsText`, `ui/components/DialogParts.kt`, condivisi con il ripristino: non possono divergere), poi la
  nota sul backup (`resetBackupNote`). **La nota è rossa con icona (`DialogWarning`) solo se qualcosa andrebbe perso**
  (non collegato, modifiche non salvate, nessun backup: `resetBackupNoteIsWarning`), testo normale se il backup è
  aggiornato (una rassicurazione non è un avviso). Sostituisce l'elenco puntato "This removes the following coins:"
  descritto sopra; il testo scorre con il font ingrandito.

### Segni di tocco e simboli delle note (2026-12-26, disegno approvato)

Il proprietario: "l'indicazione di tap che a volte ha un simbolo altre no". C'erano due frecce diverse (`ChevronRight` e
`KeyboardArrowRight`) in tre colori, la freccia in giù su pulsanti che aprono un pannello, e "Tap…" scritto anche accanto alla
freccia. La regola è in CLAUDE.md § Aspetto, i segni in `ui/components/TapSigns.kt`. Cosa è cambiato, schermata per schermata:
- **Statistics**: "See all" accanto alla freccia tolto da Duplicates; via "Tap…" da Progress e By finish (la freccia c'è); "Show all
  N countries" ora ha la freccia in giù, perché si allarga lì ("See all" della spesa no: apre un pannello); il suggerimento di
  Milestones ha un "+", perché il tocco aggiunge; nelle medaglie "Tap a badge" è una riga sua con il dito, come nelle altre schede.
- **History**: l'invito a toccare anche nella card degli stati per accordo, con lo stesso dito.
- **Dettagli**: "View by year" e "View by mint" senza freccia: sono pulsanti e aprono un pannello dal basso, non un menu lì sotto.
- **Impostazioni**: freccia grigia su Catalogs e CSV; Reset senza freccia, è un'azione.
- **Restano senza segno** le righe della spesa e dei doppioni: sono monete in un elenco, come in tutte le liste.
- **Non toccato** il tasto della scelta della serie, da riprendere a parte.
- **TalkBack**: le righe da cui è sparita la frase sono dichiarate pulsanti.

**Note**: `InfoNote` aveva la "i" verde, la stessa della riga EFS che però si tocca. Ora è testo e basta (monete in arrivo, tirature
mancanti, Simple mode nel dettaglio, base della spesa). Restano il punto esclamativo oro del designer incerto e il triangolo rosso.
Scartati: un'icona grigia davanti alle note (un simbolo che non dice niente), la freccia su ogni pulsante che apre un pannello.

**Provato sul telefono** (2026-12-26, build debug): Impostazioni e Cataloghi (chiaro in italiano; scuro in inglese con font 1.3; con
e senza Pro), guida iniziale (le righe spente non rispondono), History, Statistics, lista 2026, dettaglio di una commemorativa
tedesca e di una Regular. Corretti lì: titolo delle righe a 16 sp, "Un tocco, senza dettagli" (andavano a capo) e il libro di
Cataloghi, `AutoStories` al posto di `MenuBook` (mezza pagina piena, pesava più delle altre icone). Non visti: il "+" del
suggerimento di Milestones (c'è solo senza obiettivi, e toglierli avrebbe cambiato il backup vero) e TalkBack dal vivo.

**Ripresa dei sottotesti** (2026-12-26): il proprietario ha trovato troppo corto quello di Simple mode ("prima era più esplicativo"),
e così anche CSV e zecche. Tornati completi, anche su due o tre righe: cosa manca in Simple mode, "Your collection as a
spreadsheet", le lettere A D F G J e, con il Pro, che nascondere le zecche non toglie i dati. Un sottotesto si accorcia solo se
non toglie un'informazione. Restano tolti "Tap…" accanto a una freccia, "Danger zone" e "Opens first in…" (lo dice il titolo).
In Simple mode tornano in evidenza "finish, year, price and date" (`**` nel testo, mezzo grassetto): il proprietario se lo ricordava.
La card **Duplicates** ora c'è sempre: senza doppioni spariva, e il proprietario l'ha cercata senza trovarla. Visti sul telefono in italiano, chiaro.

### Backup su Google Drive

Sezione "Account and backup" della schermata Impostazioni (ingranaggio in
alto a destra nella home; la vecchia schermata Backup è stata assorbita): login con Google (Credential Manager) e backup/ripristino della
collezione su Drive.

- **UI** (`BackupSection`): senza accesso una card d'invito + "Sign in with
  Google"; con l'accesso l'email, una card di stato in evidenza (barra di
  avanzamento durante le operazioni), "Back up now"
  (2/3 della riga, pieno) e "Restore" (1/3, a contorno: è quello che
  sovrascrive), sotto un filetto l'interruttore "Back up automatically". "Sign out" è un TextButton nel colore primario a destra
  dell'email, sulla stessa riga.
- **Stato del backup, calcolato in locale** (ottobre 2026, `BackupStatus`/`backupStatus()`): l'app
  tiene una copia dell'ultimo file caricato o ripristinato (`BackupSnapshotStore`, `filesDir/
  backup_snapshot.json`, nel formato del backup; `exportedAt` = data dell'ultimo backup da questo
  telefono) e la confronta con le voci attuali, senza chiamare Drive e quindi anche offline. Tre
  stati: **"Up to date"** (coincidono), **"N changes not backed up"** (voci aggiunte, tolte o
  modificate: una voce = una finitura, o anno+finitura+varietà nelle Regular; un reset compare come
  "tutte tolte"), e **non verificabile** (nessuna istantanea: titolo "Backup found" + data, o "Not
  backed up yet"). Un'istantanea v1 non conteneva Regular Issues, quindi tutte le righe Regular
  locali risultano "non salvate": non si afferma mai "aggiornato" per dati che su Drive non ci sono.
  Il ripristino della versione precedente cancella l'istantanea (la collezione locale non
  coincide con l'attuale su Drive); la disconnessione pure (appartiene all'account). Scartato un
  pallino sull'ingranaggio della Home: con il backup automatico il caso "dimenticato per
  settimane" quasi non esiste. **Collezione vuota** (`BackupUiState.localEmpty`): la card non
  invita a fare un backup (che non avrebbe senso, errore trovato dall'utente: "che senso ha farmi
  fare il backup se non ci sono monete?") ma dice "Nothing to back up yet" / "Add coins to your
  collection first.", o, se c'è un backup, "Collection is empty" + "Your last backup (data) is
  still on Google Drive." (vale anche dopo un reset, al posto di "N changes not backed up").
  "Back up now" a collezione vuota NON carica niente (`EMPTY_COLLECTION_MESSAGE`, controllato prima
  del dialog di sovrascrittura e di nuovo in `BackupService.backup`): un backup vuoto non serve e
  cancellerebbe quello buono. Conseguenza accettata: non si può svuotare di proposito il backup su
  Drive dall'app.
- **Caricamento senza risposta** (2026-12-26, dopo il caso del 2026-12-25): se la rete cade dopo che Drive ha ricevuto il
  file, l'app legge un errore ma su Drive c'è già il contenuto nuovo. Prima l'istantanea restava quella vecchia e, tolte le
  modifiche, lo stato diceva "Up to date" con su Drive altro. Stessa cosa, **senza nemmeno un errore**, uscendo dalle
  Impostazioni a caricamento in corso: il ViewModel muore, la coroutine si annulla e l'istantanea non si salvava. Ora un
  attimo prima di scrivere il file attuale lo si segna in `filesDir/backup_unconfirmed.json`
  (`BackupSnapshotStore.markUnconfirmed`), e lo toglie solo `save`. Finché c'è, `backupStatus` confronta la collezione con
  tutti e due i file e tiene il numero più alto: "Up to date" solo se è vero qualunque cosa sia arrivata, altrimenti
  "N changes not backed up", che fa anche ripartire il salvataggio automatico. **Nessun testo nuovo** e formato del backup
  identico. Scartato un semplice sì/no "esito incerto": con la collezione uguale all'istantanea non ci sarebbe stato un
  numero da mostrare e serviva un quarto stato con il suo testo. Scartato anche rileggere il file da Drive dopo l'errore:
  la rete è appena caduta.
  - Il segno si mette dopo le letture e la copia "precedente", non all'inizio: offline il file non parte, e non si deve
    dare un falso allarme. Un secondo tentativo fallito non sostituisce un dubbio che conta con uno uguale all'istantanea.
  - Un backup partito si finisce anche se la schermata si chiude (`NonCancellable`), e "Sign out" lo aspetta: altrimenti
    riscriverebbe l'istantanea del vecchio account.
  - **Ripristino**: l'istantanea si dimentica PRIMA di sostituire la collezione e si riscrive alla fine. Interrotto a metà
    lascia "non verificabile", quindi niente salvataggio automatico di una collezione ripristinata a pezzi.
  - **Copia precedente**: regola delle 24 ore invariata. Un nuovo tentativo entro un giorno sovrascrive il file incerto e non
    tocca la precedente; dopo un giorno il file incerto la sostituisce, come qualunque altro backup.
  - Primo backup in assoluto senza risposta: resta "non verificabile" e il salvataggio automatico non parte, come prima (non
    si sovrascrive in silenzio ciò che potrebbe essere di un altro telefono). Si rifà a mano.
  - Prove: `BackupLostResponseTest`, 15 test con un Drive finto (`DriveTransport`) che riceve il file e perde la risposta.
    **Non provato** sul telefono né su Drive vero.
- **Salvataggio automatico** (`AutoBackup`, ottobre 2026): quando l'utente esce dall'app
  (`MainActivity.onStop`) e la collezione è cambiata (`Pending`), carica in silenzio il backup
  (token Drive senza schermate: `GoogleAccountManager.silentDriveToken`; se serve il consenso non
  parte e mostra l'errore). Solo gli stati **Pending**: con "non verificabile" questo telefono non
  ha mai fatto un backup e non sovrascrive in silenzio quello di un altro telefono (lì decide
  l'utente col backup manuale e la sua conferma). **Mai una collezione vuota** (dopo un Reset
  caricherebbe il niente sopra un backup buono: il caso da cui è nato tutto questo). Almeno 15
  minuti tra un tentativo e l'altro, anche dopo un errore (`AUTO_BACKUP_MIN_INTERVAL_MS`; l'avevo
  proposto "qualche ora", ma il file è di pochi KB e un backup che aspetta ore lascia le modifiche
  esposte). **Interruttore**: se l'utente non lo ha mai toccato è acceso solo per chi ha già un
  backup da questo telefono (`resolveAutoBackupEnabled`); la sua scelta vince sempre; con
  l'interruttore acceso ma senza backup precedente la scritta dice "Starts after your first backup"
  (altrimenti "When you leave the app": sottotesti corti, stanno su una riga). L'errore dell'ultimo tentativo si mostra nella card ("Automatic backup failed:
  …", icona e tinta d'errore) solo se è più recente dell'ultimo backup riuscito. **Senza WorkManager**:
  non è nella cache Gradle offline (andrebbe scaricato con la rete) e non serve la regolarità di un
  lavoro periodico; il limite è che il sistema può fermare il processo subito dopo `onStop`, ma il
  salvataggio dura un secondo e riparte alla prossima uscita.
- **Versione precedente su Drive** (`DriveBackupClient.upload`): oltre al file attuale
  (`euro-coins-collection.json`) c'è `euro-coins-collection-previous.json`. Prima di sovrascrivere,
  l'attuale diventa "precedente" SOLO se ha almeno 24 ore (`shouldRotatePrevious`) o se la
  precedente non esiste: così salvataggi ravvicinati, anche automatici, non cancellano subito la
  copia buona (un reset seguito da pochi acquisti non porta via la collezione di prima: chi se ne
  accorge ha un giorno). Limite: dopo 24 ore la precedente è quella dell'ultimo salvataggio di più di
  un giorno fa, non una cronologia.
- **Dialog di "Restore"** (`RestoreDialog.kt`, 2026-10-10, mockup approvato): dice COSA si ripristina. Al tocco su
  "Restore" l'app scarica i due file di Drive (pochi KB, `BackupService.restorePreview`, pulsante occupato per
  ~1 s; non si scarica nulla aprendo le Impostazioni) e conta le monete distinte come il Reset
  (`BackupFile.contents()`: una commemorativa con più finiture conta 1, un taglio Regular con più annate o la
  varietà EFS conta 1). Riquadro "THE BACKUP CONTAINS": Commemorative, Regular Issues e Total. **"Anything added since
  will be lost." è in rosso con icona** (scelta dell'utente: è un avviso di perdita dati, il rosso è già il colore
  del distruttivo). Un backup della versione 1 non porta le Regular Issues e il ripristino non le tocca: lo dice
  una riga ("Regular Issues aren't in this backup: yours stay as they are") invece di mostrare "0". **La versione
  precedente è una sezione separata da un filetto**, "OLDER COPY ON DRIVE", con data, contenuto e
  "Restore this one instead": prima era un link senza spiegazione e l'utente non capiva che su Drive ci sono due copie
  (l'ultimo backup e quella di almeno un giorno prima). Non è un `TextButton`: la forma a pillola ritagliava i bordi
  del testo a capo; è un `Text` cliccabile. Se la precedente non si legge (assente, rete, file rovinato) la sezione non
  compare ma l'ultimo backup deve leggersi. Il dialog sta nell'area del testo (sopra Cancel/Replace: AlertDialog non
  ammette una sezione sotto i pulsanti) e scorre con il font ingrandito.
  **La nota sulla perdita dipende dallo stato del backup** (`restoreNote`, `RestoreNoteTest`; stesso criterio del
  Reset: il rosso solo dove qualcosa va perso davvero): collezione aggiornata → testo normale "Your collection is
  already up to date with this backup."; modifiche non salvate → rosso "N changes not backed up will be lost." (le
  parole della card di stato); stato non verificabile → il generico "Anything added since will be lost.". Prima era
  sempre rossa, anche quando telefono e backup coincidevano e non c'era niente da perdere. Rifiniture: il link
  "Restore this one instead" alto 44 dp (era 48, lasciava troppo vuoto sopra i pulsanti); nella nota del Reset la data
  senza parentesi con "from"/"on" davanti ("…backup from 9 Oct 2026, 07:52 has them…"), perché la data tra parentesi,
  tenuta intera da spazi non separabili, andava a capo lasciando una prima riga corta.
- **Pro e pubblicità**: card Go Pro sotto quella del backup, banner nella Home e annuncio a tutto
  schermo — vedi § Pro e pubblicità.
- **Sovrascrittura del backup**: "Back up now" controlla prima se su Drive
  esiste già un backup (`BackupViewModel.execute`, flag `confirmed`); se sì
  apre "Overwrite existing backup?" con la data e il numero di monete locali
  che lo sostituirebbero, e carica solo con "Overwrite". Motivo: su un telefono
  nuovo la collezione locale è vuota e cancellerebbe il backup. Il controllo
  sta nel ViewModel perché serve il token Drive, e il consenso potrebbe non
  esserci ancora.
- **Errori e stato di caricamento**: mai testo tecnico all'utente (niente
  `e.message`, DNS o JSON di Drive): `DriveBackupClient`/`GoogleAccountManager`/
  `BackupViewModel` producono messaggi d'uso ("Network unavailable. Please check your
  connection."). L'esito è un banner `InlineNotice` DENTRO la card dell'account (errore
  in rosso, successo in verdigris), non testo libero sotto le card: appariva e spariva
  causando layout shift. Durante il primo controllo su Drive lo `StatusBox` mostra
  spinner + "Checking backup status…" invece di "Not backed up yet". "Back up now" e
  "Restore" disabilitati hanno colori/bordo espliciti per restare leggibili.
- **Restore disabilitato solo se Drive è stato interrogato** e non ha un
  backup (`BackupUiState.backupChecked`). Senza consenso Drive (telefono
  nuovo, appena fatto l'accesso) la data resta null anche se il backup esiste:
  disabilitarlo lì bloccherebbe il caso d'uso principale del ripristino.
  Senza file su Drive, Restore mostra "No backup found on this Google account.".

- **Formato**: un unico JSON versionato (`BackupFile`, `schemaVersion`) con
  le voci di `collection_items`, agganciate a `coinKey` (= `stableKey`) —
  mai il catalogo. JSON e non CSV perché deve poter crescere (note, data di
  acquisto) senza rompere i backup vecchi. **Versione 3** (ottobre 2026): aggiunge `purchasedOn`
  (facoltativo, default vuoto) a entrambi i tipi di voce; i file v1 e v2 si leggono ancora, con le voci
  senza data, e un file v3 non si apre con un'app più vecchia (rifiutato come "più nuovo", meglio che
  perdere le date in silenzio). **Versione 4** (2026-10-10): le voci Regular possono avere `anno` 0 ("anno non indicato", § Quick add). **Versione 2** (ottobre 2026): aggiunge
  `regularItems` (`RegularBackupItem`: `seriesKey`, taglio, anno, qualità, varietà, prezzo,
  paese, `addedAt`), cioè `regular_collection_items`; prima Regular Issues non era nel backup e
  perdere il telefono voleva dire perdere tutte le righe. **Un file v1 si legge ancora ma NON
  porta Regular** (`BackupFile.includesRegularIssues`, `schemaVersion >= 2`): ripristinarlo
  lascia la collezione Regular locale com'è invece di azzerarla; un v2 con `regularItems` vuoto
  invece è un dato vero e sostituisce. Il conteggio "N entries" di backup/ripristino somma le due
  sezioni, il dialog di sovrascrittura conta monete distinte (commemorative + tagli Regular).
  Non verificato end-to-end con Drive reale (serve l'account): coperto da `BackupFileTest`.
- **Storage**: cartella `appDataFolder` di Drive (scope `drive.appdata`):
  privata e nascosta, l'app non vede altri file dell'utente. Un solo file
  (`euro-coins-collection.json`), ogni backup lo sovrascrive. Chiamate REST
  dirette in `DriveBackupClient` (nessuna libreria client Google).
- **Ripristino = sostituzione** della collezione locale
  (`CollectionDao.replaceAll` e, per un backup v2, `RegularCollectionDao.replaceAll`), con
  dialog di conferma. Le due sostituzioni sono due transazioni consecutive, non una sola.
- **Login** in due passaggi distinti: identità (`signIn`) e autorizzazione
  Drive (`authorizeDrive`, con schermata di consenso la prima volta).
- **Configurazione richiesta** (non versionata): `google.webClientId=...`
  in `local.properties` (client OAuth "Web application"), più un client
  OAuth "Android" nella stessa Google Cloud Console con package
  `com.michele.eurocoins` e lo SHA-1 della chiave di firma. Senza client ID
  la schermata lo segnala e il login resta disabilitato.
- Codice in `data/backup/` (`BackupFile`, `GoogleAccountManager`,
  `DriveBackupClient`, `BackupService`) e `ui/backup/`.

## Regular Issues

Catalogo delle serie divisionali (1 cent - 2 euro, il disegno nazionale di
ogni taglio) per paese, arrivato dopo le commemorative (dataset
`ec_national_sides` della pipeline, § "Come i dati arrivano nell'app").
Prima versione deliberatamente **minima**: solo consultazione, riusando
dove possibile quanto già costruito per le commemorative, non un secondo
catalogo completo.

- **Dataset diverso da `coins.json`**: una riga per **serie** (il "blocco"
  nazionale di 8 tagli con uno stesso disegno), non per moneta — alcuni
  paesi ne hanno più di una (cambio di ritratto/stemma: Belgio 3, Monaco 3,
  Città del Vaticano 6). `paese`/`zeccaEmittente` sono lo stesso valore
  stabile già usato da `Coin.paese`: `CountryFlags.kt`
  (`flagEmojiForCountry`, generalizzata da `Coin.flagEmoji()` per servire
  entrambi i dataset) e `Microstates.kt` si applicano diretti. `zeccaRaw`
  invece qui è lo slug minuscolo della pagina sorgente EC (es. "andorra"),
  non un nome inglese come nelle commemorative: **non è riusabile** da
  `Coin.displayCountry()`, che userebbe quello slug come ripiego. Per
  questo `RegularIssueCountryNames.kt` ha una mappa **esaustiva** (25
  paesi, incluso `Bulgaria`, appena entrata nell'euro) invece di un
  override parziale come `CANONICAL_COUNTRY_NAMES`.
- **`RegularIssueSeries`** (Room, tabella `regular_issue_series`, DB
  versione 6, `MIGRATION_5_6`): `immagini` (fino a 8 `RegularIssueImage`,
  uno per taglio) e `anniCitati` sono liste, serializzate a stringa JSON
  con un `TypeConverter` (`RegularIssueConverters`) — niente tabella
  separata, sono sempre lette/scritte insieme alla serie. `anniCitati` non
  è affidabile come "anno di inizio serie" (verificato caso per caso solo
  nella pipeline per Belgio; per gli altri paesi resta una lista grezza):
  non è usata per ordinare o mostrare intervalli di anni in questa UI.
  **Lezione imparata nel giro che ha aggiunto `RegularIssueImage.fonteDati`
  (sotto)**: un campo NUOVO su una classe salvata come blob JSON in Room
  (qui, non su una tabella con colonne SQL vere) deve avere un default,
  non solo essere nullable — kotlinx.serialization lancia
  `MissingFieldException` e l'app va in crash all'avvio leggendo righe già
  salvate col JSON vecchio, PRIMA che `ensureSeeded()` faccia in tempo a
  ripopolarle col nuovo asset (la corsa tra "prima lettura" e "reseed" si
  perde quasi sempre). Vale per qualunque campo futuro su `RegularIssueImage`
  o `anniCitati`: qui le migrazioni Room esplicite (sopra) non proteggono,
  perché la colonna SQL resta `TEXT` e non cambia — il contratto è tutto
  nella classe Kotlin.
- **Immagini quasi tutte dalla BCE, non dalla fonte EC**: la fonte EC
  serviva miniature disomogenee (62-400 px a seconda del file, 100×100 per
  4 tagli su 8 — verificato confrontando le 8 monete italiane). Un secondo
  arricchimento (`enrich_divisional_images_from_ecb.py` nella pipeline)
  sostituisce quelle URL con le pagine BCE per taglio (`coins/2euro`,
  `coins/1euro`, ...), uniformi a 540×540: **295 immagini su 303 sono ora
  `ecb`, le 8 del Lussemburgo restano `bcl`** (il Granduca Guglielmo non è
  ancora sulla BCE; **le immagini BCL sono 3 file di gruppo e quella di 1 e 2 euro,
  `1-2-euro.png`, ha DUE monete affiancate (417×211)**: ritagliata a cerchio mostrava un pezzo di
  ciascuna, e fino al 2026-12-28 al suo posto c'era il segnaposto. Ora tutte e otto hanno la foto vera, vedi
  § Foto del Lussemburgo). **Una sola immagine BCE ha lo sfondo NERO**,
  `France_1euro_2022.jpg` (1 euro della serie 2022 e, per eredità, della 2024; segnalata dall'utente
  come "strano riquadro nero" nel dettaglio; scansionati gli angoli di tutti i 295 URL BCE: le altre
  hanno lo sfondo bianco o sono ritagliate a filo): sulla card bianca del dettaglio era un quadrato
  nero (nell'elenco non si vede perché la miniatura è un cerchio). `RegularIssueImageTrim` rileva i
  quattro angoli scuri (`hasDarkBackground`, `CoinDiscDetection.kt`), ricava il disco della moneta
  (`findCoinDisc`: diametro = lato più lungo dei pixel non scuri, perché il bordo in alto e in basso è
  più scuro: 537 px in larghezza e 527 in altezza) e lo ridisegna come cerchio anti-aliasing su fondo
  TRASPARENTE (raggio −1,5 px: il jpeg sfuma verso il nero e lascerebbe un filo scuro); vale anche per
  la fascia Home. Verificato sul telefono. `CoinDiscDetectionTest` copre la logica sui pixel; il
  rendering con `Bitmap` non è testabile in JVM. Per questo `RegularIssueImage` ha un proprio
  `fonteDati` (default `""`, vedi lezione sopra), distinto da quello della
  serie: testo (`RegularIssueSeries.fonteDati`, sempre dalla fonte EC) e
  immagini di una stessa sezione possono avere provenienza diversa. Il
  passaggio ha aggiunto anche due tagli mai pubblicati dalla fonte EC
  (Andorra 1 euro, Monaco 50 cent 2025) — da qui "coins" nella scheda Home
  è salito da 292 a 303 (sotto). **`RegularIssueImageTrim`
  (`ui/regular/RegularIssueImageTrim.kt`, `coil3.transform.Transformation`)
  resta comunque**, applicata sia alla fascia Home sia al dettaglio del
  paese: anche con la BCE il margine attorno alla moneta non è sempre a
  filo (misurato fino al 12% per lato su alcuni file EC ancora in uso, un
  caso BCE noto a 220×223 invece di 540×540 per Monaco 50 cent — vedi
  NOTES.md della pipeline). Senza il ritaglio, `ContentScale.Crop` riempie
  comunque il riquadro ma CON quel margine incluso: la moneta risultava più
  piccola del cerchio, con un alone del colore di sfondo intorno e
  dimensioni non uniformi tra le 4 posizioni della fascia — bug reale,
  trovato isolandolo con uno sfondo rosso temporaneo sulla sola foto (non
  sul contenitore) per vedere se il gap veniva dal layout o dal contenuto.
- **`RegularIssueRepository`**, non un'estensione di `CoinRepository`:
  dataset e ciclo di vita separati (stesso pattern hash SHA-256 + mutex di
  `CoinRepository.ensureSeeded()`, asset `regular_issues.json`,
  SharedPreferences proprie `regular_issues_dataset`). Seeding avviato da
  `HomeViewModel` insieme a quello delle commemorative.
- **Navigazione**: `HomeScreen` → `RegularIssuesScreen` → `RegularIssueCountryScreen` (route
  `regular-issues/{paese}`, `Uri.encode` come per le commemorative) oppure
  `RegularDenominationListScreen` (route `regular-denominations/{taglio}`, vedi sotto).
- **`RegularIssuesScreen`: tre schede, Denominations / Countries / All** (**etichetta mostrata "Values", non "Denominations"**: nel selettore delle Impostazioni, con tre segmenti, la parola lunga andava a capo anche misurando le larghezze; "Values" è la parola già usata da "Sort by value" e "Filter by value…"; il nome interno `RegularBrowseMode.DENOMINATIONS` e il resto di questo file restano "Denominations") (nell'ordine di Years / Countries / All di Commemorative: Denominations occupa il posto di Years, Countries resta in mezzo; il predefinito è comunque Countries; selettore segmentato come
  Years / Countries / All di Browse) **con la stessa barra flottante di ricerca + FILTER delle
  commemorative**, query/ordine/filtro propri di ogni scheda (`RegularGridPrefs`). Riusa i mattoni di
  `BrowseScreen.kt` (`BrowseCard`, `CardGrid`, `CardFooter`, `Progress.matches`, `FloatingSearchBar`,
  `FilterSheet`): resi `internal` invece di duplicarli (prima la griglia dei paesi aveva la sua
  `CountryCard` copiata). **Countries**: la griglia dei paesi, ricerca per nome, FILTER = ordine
  A→Z/Z→A + Collection (All/Incomplete/Complete). **Denominations**: 8 card (2 euro → 1 cent,
  "41 coins" + barra "x / 41 collected", `headlineMedium` come l'anno in Years) **con la moneta
  disegnata in alto a sinistra, nella posizione della bandiera delle card Countries** (stessa
  grammatica tra le due schede, stessa altezza, nessuna collisione con "50 cent" che occupa ~99 dp
  su 149 utili: provata e scartata la moneta nell'angolo in alto a destra, ~12 dp di margine e
  collisione a font grande, e la lista a righe, che avrebbe fatto di Denominations un secondo
  elenco; scelta dell'utente dopo mockup A/B/C). `DenominationCoin` (`ui/regular/DenominationCoin.kt`): **in scala
  reale** — la 2 euro riempie 44 dp, le altre sono proporzionali ai mm veri (25,75 / 24,25 / 23,25 /
  22,25 / 21,25 / 19,75 / 18,75 / 16,25: la 5 cent è più grande della 10 cent, la 50 cent più della
  1 euro) — nei metalli veri (rame, oro nordico, bimetallica: la 1 euro ha l'anello oro e il centro argento, la 2 euro l'anello argento e il centro oro; invertiti per errore nel primo mockup e nella Home, corretto), nello stesso
  riquadro alto 44 dp così i titoli restano allineati. Disegnata e non foto: un taglio ha 41 disegni
  nazionali e la foto di un solo paese direbbe "la 2 euro è questa"; niente rete né licenza.
  Colori duplicati da `RegularCoin` della Home (là attenuata al 62% perché è un ripiego): se i
  metalli cambiano, cambiarli in entrambi. `DenominationCoinTest`. Ricerca per valore
  ("2 euro", "euro", "cent": `matchesDenomination`, senza badare a maiuscole e spazi), FILTER = ordine
  Largest/Smallest first + Collection. **Niente "Years"**: l'anno non è un dato della moneta qui (una
  serie copre decenni, l'anno lo sceglie l'utente al salvataggio). Mockup approvato prima del codice.
  Senza risultati: messaggio senza il pulsante "Search all" di Commemorative (le griglie non portano
  alla scheda All, che si sceglie dal selettore).
  **Scheda All** (ottobre 2026): tutte le 328 righe in un elenco, per coerenza con Years / Countries /
  All di Commemorative. Era stata tolta ("non verrebbe mai utilizzata", niente dati d'uso) e rimessa
  su richiesta dell'utente: è l'unico posto dove cercare una moneta precisa ("Italy 2 euro") e dove
  il filtro Missing vale su tutto il catalogo. **Implementata senza mockup, per scelta dell'utente**
  ("schermata molto derivativa"): è `RegularCoinRow` (80 dp, stessa casella e stesso pannello) dentro
  la schermata di Countries/Denominations, con le righe di `denominationRows()` appiattite
  (`allDenominationRows`, `RegularAllRows.kt`). **Riga come `CoinRow`**: sopra, in `primary` Bold,
  "🇧🇪 Belgium · Series 2" (lo slot di "Paese · Anno"), titolo il taglio ("2 euro"); il paese NON è il
  titolo come nell'elenco di un taglio, perché qui il taglio è ciò che distingue le righe. La serie
  c'è sempre: la Francia ha lo stesso 5 cent in tre serie con la stessa foto, senza "Series N" le tre
  righe sembrerebbero un duplicato. Il tocco apre il dettaglio della serie guardata, la casella il
  pannello (stessa chiave e finestra dell'elenco di un taglio). **FILTER**: gruppo **Sort** con tre scelte INDIPENDENTI
  (`RegularAllOrder`: "Sort first by" Country / Value = quale asse ha la precedenza — era "Group by", rinominato il 2026-10-06 perché prometteva intestazioni di sezione che non ci sono: è solo un ordine; le intestazioni di anno/paese restano un lavoro a parte, con 584 righe sarebbero utili ma toccano lista, scorrimento e pager, "Country order" A → Z / Z → A,
  "Value order" Largest / Smallest first; predefinito paese A → Z, dentro la serie dal taglio più grande =
  il vecchio "Country A → Z"; era un solo "Sort by" a quattro voci che non permetteva di combinare paese e valore)
  + gruppo **Filter** con Collection All/Owned/Missing (`OwnershipFilter`) + "Owned quality" Standard/BU/Proof a scelta multipla come nelle liste di Commemorative (la riga passa se ha almeno un'annata, dentro la finestra della serie, in una delle qualità scelte: `ownsAnyQuality`). **"Owned quality" compare solo con Collection = Owned** e uscendone le qualità spuntate si azzerano (non restano attive di nascosto). **Ricerca**
  (`DenominationRow.matchesAllQuery`): paese, serie, periodo, taglio; "series 2" e un taglio per
  intero ("5 cent", "2euro") devono coincidere ESATTAMENTE con la riga (altrimenti "5" troverebbe i 50
  cent e "2" tutte le serie con un 2 negli anni), il resto è testo libero in paese/serie/periodo;
  "euro"/"cent" da soli trovano tutti i tagli di quel tipo. Segnaposto "Country, value, series…" (non
  misurato sul telefono). Il Default tab nelle Impostazioni ha il terzo segmento. **Miniature**:
  precaricate come in Commemorative (`PrefetchThumbnails` condiviso, `ThumbnailPrefetch.kt`), anche nell'elenco di un taglio;
  non verificato su telefono.
  `RegularAllRowsTest`.
- **`RegularDenominationListScreen`**: un taglio in tutti i paesi, una riga per serie (41),
  `denominationRows()` (`RegularDenominationRows.kt`, stesso conto di `regularProgress`: ordine per paese
  e poi per serie, riga posseduta = almeno un'annata nella finestra della serie). **Il PAESE è il
  titolo** ("🇧🇪 Belgium") e "Series 2 · 2008 – 2013" la riga piccola sopra: il taglio è già nella
  barra in alto, ripeterlo 41 volte sarebbe rumore. Riga = `RegularCoinRow` (estratta da
  `RegularIssueCountryScreen` in `RegularCoinRow.kt`, stessa 80 dp con stato/titolo parametrici): il
  tocco apre il dettaglio taglio della serie GUARDATA, la casella il `RegularCollectionSheet` (chiave
  = serie di origine, titolo = serie guardata, salvataggio con la finestra). Barra flottante:
  ricerca per paese/serie/periodo, FILTER Collection All/Owned/Missing (`OwnershipFilter`).
  `RegularDenominationRowsTest`.
- **Ogni card paese ha la barra di avanzamento**
  (stessa `CollectionProgressBar` dritta di Years/Countries nelle commemorative, sotto "N series":
  "x / y collected"): `regularProgress()` (`CollectionProgress.kt`, usata anche dalla Home, un
  solo conto) = **le RIGHE che l'utente vede nelle schermate delle serie**, cioè ogni taglio di
  ogni serie (`denominationsOf`: 8 per serie, anche i tagli invariati): **Francia 24 (3 × 8),
  Spagna 24, Vaticano 48** (6 serie, anche la 2026 senza foto, vedi sotto): 41 serie × 8 = **328**
  in tutto. **Errore corretto il 2026-10-04**: la prima
  versione contava i DISEGNI distinti (Francia 13, Spagna 18), un numero che non corrisponde a
  niente di visibile — "dovrebbero essere 24 monete" (utente). Una riga è posseduta se il taglio
  ha almeno un'annata in collezione DENTRO la finestra di quella serie (lo stesso criterio della
  casella spuntata nella riga): il 5 cent francese del 2005 riempie la riga della serie 1,
  quello del 2023 la riga della serie 2 (stessa moneta, finestre diverse). **Conta righe, non
  annate**: un taglio con tre annate nella stessa serie conta 1, e la Germania (8 righe) arriva
  al 100% con una moneta per taglio anche se mancano gli altri anni. Senza mockup: componente
  esistente nella stessa posizione di `CardFooter` in `BrowseScreen.kt`. `RegularProgressTest`.
- **`RegularIssueCountryScreen`**: con più di una serie per il paese (Belgio
  3, Monaco 3, Città del Vaticano 6...) si apre su **una scheda per serie**, che porta alle sue monete — con una
  sola serie si va dritti alle monete.
  - **Vetrina delle serie (2026-12-28, dopo altri tre giri di mockup; al posto delle schede larghe della voce sotto)**: provate sul
    telefono, le schede larghe non convincevano ("le serie sono troppo in alto e ci sono schermate, vedi San Marino, in cui
    sembra essere il testo il protagonista"). La pagina di mezzo con le descrizioni va bene, ma le protagoniste devono
    essere le monete. Ora è **una scheda verde come quelle della Home** (`SeriesShowcase`; forma, colori e ombra in comune in
    `CoinTile.kt`) con il 2 euro di ogni serie, "Series 4", periodo e "3 / 8". Due serie affiancate, tre due sopra e una sotto al
    centro, sei in due file da tre; sui tablet tutte in fila. La scheda prende l'altezza che i testi lasciano libera
    (`ShowcaseStack`), con le monete al centro: niente vuoto in fondo. Conta l'altezza dei testi chiusi, così aprendone uno le
    monete non si spostano. Niente luce dietro le monete, che in Home c'è: qui finirebbe dietro ai testi.
    **Anello attorno alla moneta** (parere chiesto dal proprietario): è il solo segno a colpo d'occhio di quanto è completa una
    serie, e in Home e nei widget quell'onda vuol dire già "quante ne hai"; liscio sarebbe sembrato una cornice. Da fermo **non si
    muove** (`CoinProgressRing`, stesso disegno di `CollectionProgressRing`): sei onde che scorrono attorno alle foto porterebbero
    l'occhio via dalle monete. Attorno alle monete piccole (Vaticano) è più sottile, in proporzione. A 0 solo la traccia, a 8 su 8 liscio.
    **16 onde** (`CoinWave`, scelta del proprietario tra cinque versioni animate): con onde della misura della Home, su un anello
    fino a due volte e mezzo più grande, ce ne stavano 32 e sembrava "troppo fitta". Il numero ora è fisso, uguale a ogni misura, e sono
    due onde per moneta: il tratto finisce sempre a un'onda intera. Scartate 20 (ancora zigrinata), 12 come in Home (un tappo di
    bottiglia), 8 (un cerchio storto).
    **Animazione** (idea del proprietario): all'apertura della pagina gli anelli salgono insieme da zero in 1,6 secondi (0,9 e 1,3 erano troppo veloci per il proprietario), con
    l'onda che scorre un giro e si ferma dov'era partita. Il valore mostrato resta con la pagina (`rememberSaveable`), quindi
    tornando da una serie si muove solo la differenza (1 secondo), e se non è cambiato niente sta tutto fermo. I numeri non contano.
    **Descrizioni in secondo piano**: `NotesCard(compact = true)`, 2 righe grigie e la freccia accanto al titolo; si tocca tutta la card.
    **Foto**: quasi tutte da 540 px; le più piccole (Monaco 3 e Paesi Bassi 2, 245-270 px) a questa misura reggono. Senza foto, l'euro
    d'oro al centro (il segnaposto delle liste ha una misura fissa e finiva nell'angolo).
    **Scartati** in questo giro: schede grandi neutre con quattro monete finte e schede centrate con il testo dietro una riga ("tutte
    terribili"); arrivo diretto alle monete con lo swipe, una moneta gigante per serie e la linea del tempo ("non mi piace").
  - **Scelta della serie a schede larghe (2026-12-28, dopo quattro giri di mockup; schede tolte lo stesso giorno, il resto vale ancora)**: la scheda in alto con il pannello
    dal basso (voce più sotto), usandola, era "estremamente innaturale" e inaspettata (proprietario).
    Ora la pagina del paese ha una scheda larga per serie (foto del 2 euro, "Series 4", periodo, la barra "3 / 8
    collected" delle schede dei paesi) e sotto le descrizioni; il tocco apre le 8 monete, la pagina di sempre.
    È il percorso di Countries, Years e Values: schede, poi righe. Dai paesi alla serie 1 c'è un tocco in più (2
    invece di 1), a ogni altra serie uno in meno (2 invece di 3).
    **Schede larghe e non a due colonne**: con 2 serie (Lussemburgo) metà schermo restava vuoto e con 3
    c'era un buco. Le descrizioni sono salite nella pagina del paese per lo stesso motivo, e così un testo comune
    (Belgio 1–3) si legge una volta sola (`seriesWithDistinctTexts`); quello di una serie sola dice quale
    ("About series 6"). Arrivando a una serie da una medaglia o da un obiettivo la descrizione non c'è.
    **Swipe tra le serie**: `StackedPager`, lo stesso del dettaglio di una moneta, quindi stesso suggerimento le prime
    volte e stessa pillola "4 / 6". "Indietro" torna da dove si è arrivati: la pagina del paese, o Statistics.
    La rotta è sempre `regular-issues/{paese}?series=N`; senza `series` si vedono le schede. Il ViewModel tiene tutte le
    serie del paese, quella guardata la sa solo il pager; il pager nasce a dati letti, o dopo la chiusura
    dell'app in sottofondo perderebbe la pagina.
    **Scartati**: serie che si aprono sul posto, tutte chiuse o con la prima aperta (questa spinge le altre fuori
    schermo), e tutte aperte in fila (48 righe per il Vaticano): "non mi fanno impazzire"; album con le 8 monete in
    griglia: ha senso ma non è coerente con il resto dell'app, dove le monete stanno sempre in righe. Una barra
    con i soli numeri 1–6 è stata nominata, non disegnata: è la pillola unica già scartata.
  - **Fonte del testo con il link (2026-12-28)**: era una riga a sinistra senza link; ora è nel formato comune
    (`SourceCredits`), e la nota nostra sul Belgio sta nella riga sotto. I nomi diversi erano giusti: il testo inglese è
    della Commissione europea, quello italiano della BCE, che ha una pagina per paese
    (`/euro/coins/html/be.it.html`; codici non ISO: Estonia `et`, Slovenia `sl`, Monaco `mo`). San Marino
    in italiano è tradotto da noi dalla Commissione. Per CFN, BCL e Monaco Tribune il link va alla pagina inglese. Verifica
    del 2026-12-28: le 25 pagine della Commissione contengono ogni frase dei testi inglesi; quelle della BCE i
    testi italiani, tranne poche frasi che la pipeline riunisce da più tagli. La Commissione risponde 429 se si va
    veloci: 4 secondi tra una pagina e l'altra. `SeriesTextSourceTest`.
    **Tutte in fondo** (stesso giorno, idea del proprietario): con due descrizioni la fonte della prima
    stava in mezzo e spezzava le schede. Ora chiudono la pagina, come nel dettaglio di una moneta, e se sono più di una
    l'etichetta dice di quali serie parlano ("Series 1–5: ECB", "Series 6: Vatican City State (CFN)"): Vaticano,
    Lussemburgo e Monaco. San Marino ha due testi dalla stessa pagina: una voce sola (`seriesTextCredits`).
  - **Scelta della serie, versione precedente (2026-12-26, dopo cinque mockup; tolta il 2026-12-28)**: al posto della riga di
    `FilterChip` ("Series 2 · 2022"), che con 6 serie scorreva fuori schermo. Scheda con "Series 4",
    il periodo sotto e a destra una pillola menta "4 of 6" con il simbolo a due punte (`UnfoldMore`);
    si tocca tutta, e per TalkBack è un solo pulsante ("Series 4, 2014 – 2016, 4 of 6, Choose
    series"). Il pannello dal basso ha una riga per serie: numero, periodo completo e monete possedute
    ("3 coins", "–"), quella scelta in menta; il tocco sceglie e chiude. **Il conto per serie**
    (`ownedPerSeries`) è quello della card del paese: le righe spuntate aprendo quella serie, mai
    annate o copie, quindi la somma è il totale del paese e un taglio invariato conta nella serie in
    cui è spuntata la casella. Scartati: pillola unica (con 6 serie si stringe), pillole separate che
    scorrono (troppo simili ai chip), foto delle monete nei pulsanti, menu ancorato sotto il titolo
    (nell'app tutto si apre dal basso), freccia in giù (indica un menu che si apre lì sotto).
    **Provato sul telefono** (release R8): Belgio (8 + 4 + 4 = le 16 della card), Vaticano (6 serie,
    anche la 2026 senza foto), Austria (una serie), chiaro e scuro, italiano e inglese, caratteri a
    1.3. Non provati dal vivo: l'arrivo su una serie precisa (ci portano solo la medaglia di una
    serie non ancora ottenuta o un obiettivo, e la collezione del proprietario ha già le medaglie) e
    TalkBack (letta solo l'etichetta della scheda dall'albero di accessibilità).
  - **Titoli: "Series 2" con il periodo sotto**
    ("2022 – 2023", "2024 – today", solo "2005" se è un anno solo; `onSurfaceVariant`). **Dimensioni: titolo 20 sp Bold
    (come i titoli di sezione delle Impostazioni), periodo 15 sp, 8 dp prima della prima card**:
    a 16 / 13 sp il titolo non staccava dal testo delle card sotto (14 / 13 sp) ed era più piccolo del
    titolo della barra (suggerito dall'utente guardando il telefono). Titolo ancora verdigris (non
    c'è niente di cliccabile vicino), neutro se sembrasse un link. Variante A scelta dopo mockup, scartata B (tutto su una riga,
    "Series 2 · 2022 – 2023"): il periodo non deve competere col titolo. **Mai
    `intestazioneRaw`** ("2022 – second series 1 and 2 euro coins"...: lunga e disomogenea
    da paese a paese, l'utente non la voleva) e **mai l'anno da solo al posto del numero**:
    due serie del Vaticano partono entrambe nel 2005, avrebbero lo stesso nome. Il testo
    sta in `RegularIssueText.kt` (`seriesTitle`, `seriesPeriod`), usato
    anche dal sottotitolo di `RegularCollectionSheet` ("Paese · Series N", senza anno).
    **Periodo** (`seriesPeriod`): inizio = primo anno delle immagini, mai prima del 2002
    (le monete datate 1999-2001 di Belgio/Francia/Monaco non fanno partire una serie), senza
    immagini (il Vaticano 2026 fino alle foto CFN) l'anno dopo la fine della precedente; fine = la più tarda tra le
    fini esplicite se TUTTE le immagini ne hanno una, altrimenti la vigilia della serie
    successiva (Francia 1: 2021, perché i 5 cent non sono mai cambiati) o aperta.
    **Il numero "Series
    N" è la posizione (1-based) della serie nella lista del paese**, NON
    `RegularIssueSeries.numeroSerieIpotesi`: quel campo
    raggruppa varianti minori sotto lo stesso numero (Belgio: 2002 e 2008 sono
    entrambe "1" nel dataset, un ritocco minore non classificato come nuova
    serie) e con più di 2 serie per paese può ripetersi — bug reale, trovato
    sul telefono (due chip del Belgio dicevano entrambi "Series 1").
  - **La descrizione della serie è una card espandibile** ("ABOUT THIS SERIES"), non più un
    muro di testo che spingeva i tagli fuori schermo, **e sta SOTTO la lista dei tagli** (con
    la sua riga della fonte): qui si usano i tagli e le caselle, il testo è contesto da leggere
    una volta, come ABOUT THIS COIN nel dettaglio (ultima card dopo dati e collezione); in
    cima restano titolo e periodo, e il primo taglio parte subito. Spostata su
    richiesta senza mockup (componente invariato). Costo noto: sta a ~650 dp dal titolo, sotto
    la piega. È `NotesCard` di Commemorative tale e
    quale (4 righe + "Show more", giustificato, animazione a mano — nessun disegno nuovo,
    per questo senza mockup), come ABOUT THIS COIN nel dettaglio taglio. **La fonte
    sta FUORI dalla card**, sempre visibile anche a card chiusa:
    l'attribuzione non deve dipendere da un tocco. La pagina è una `Column` con
    `verticalScroll`, non più una `LazyColumn`: `NotesCard` scorre la pagina per centrarsi in
    espansione e vuole uno `ScrollState`; i tagli sono al massimo 8, la lista lazy non
    risparmiava nulla. Senza descrizione né card né riga della fonte.
    **Il testo è lo stesso per tutte le serie di un paese in 18 serie su 41** (Belgio 3, Francia 3,
    Spagna 3, Paesi Bassi 2, Vaticano 1-5, Monaco 1-2): la Commissione europea pubblica UN testo
    per paese e la pipeline lo copia su ogni serie (Francia: un unico testo che parla della prima
    serie, dei 1-2 euro 2022 e dei 10-20-50 cent 2024, sotto ogni chip). Non è un bug dell'app.
    Soluzione adottata (opzione A): `seriesTextLabel()` (`RegularIssueText.kt`) mette
    "ABOUT SERIES 1–3" al posto di "ABOUT THIS SERIES" quando lo stesso testo (già passato da
    `displayDescription()`) è identico su più serie del paese, con i numeri dei chip (elenco
    "1, 3" se non consecutive); il testo proprio (Lussemburgo 2, San Marino, Monaco 3, Vaticano 6)
    resta "ABOUT THIS SERIES". Scartate: la card unica sopra i chip (sbagliata per Monaco e Vaticano,
    dove la serie nuova ha un testo suo) e lo spezzare il testo per serie nella pipeline (solo la
    Francia ha paragrafi marcati; Belgio e Paesi Bassi sono narrativi, e sarebbe una correzione a
    mano contro la regola 5 della pipeline). **Il rimedio vero sarebbe una fonte con un testo per
    serie**: gli avvisi della Gazzetta ufficiale UE "New national sides of euro circulation
    coins" (uno per serie, riuso con attribuzione; già usati dalla pipeline per il Belgio 2014,
    ma i più recenti non sono indicizzati e il testo è breve) o Wikipedia (CC BY-SA, da
    attribuire). Lavoro nella pipeline (scraper + abbinamento avviso → serie per paese e anno +
    export che preferisce il testo per serie): nessuna modifica all'app, la card funziona già e
    `seriesTextLabel` diventa il ripiego per le serie senza fonte propria. Copertura non ancora
    verificata. (Numista non è più esclusa dall'asset pubblico dal 2026-10-05, § Come i dati arrivano nell'app.)
    **`displayDescription()`** (`RegularIssueText.kt`) toglie la frase standard "The coin's outer
    ring depicts the 12 stars of the European flag." (identica in 7 serie su 41, uguale su tutte
    le monete: non dice niente della serie) SOLO in visualizzazione, `descrizione` resta com'è nel
    dato e nel database (nessun ripopolamento). **Toglie anche la frase GENERICA sul bordo del
    2 euro** ("The edge lettering on the €2 coin is ‘2**’ repeated six times, alternately upright
    and inverted", in tutte le sue 8 forme di scrittura: 22 serie su 41, uguale su quasi tutte le
    monete). **Le iscrizioni SPECIFICHE restano** (12 serie: Germania, Grecia, Finlandia, Lettonia,
    Lituania, Bulgaria, Paesi Bassi, Portogallo, Slovenia, Estonia, Austria — "EINIGKEIT UND RECHT
    UND FREIHEIT", "SUOMI FINLAND ***"...): sono parte dell'identità della moneta, e il bordo è già
    nel testo di 30 dei 2 euro nel dettaglio taglio. Nel testo di San Marino 2017 la frase è la
    coda di una frase più lunga dopo un punto e virgola: si toglie lasciando il punto. Non tocca
    la frase belga "not in the outer
    ring" né quella spagnola sulle dodici stelle (un'altra frase, e descrive una scelta di
    disegno): da aggiungere alla stessa regola se l'utente le vuole togliere.
  - **Ogni serie mostra sempre tutti e 8 i tagli** (`denominationsOf`,
    `RegularSeriesDenominations.kt`), anche quelli che non ha cambiato: la Francia 2022 cambia
    solo 1 e 2 euro e la 2024 solo 10-20-50 cent, la Spagna 2015 solo 1 e 2 euro, ma nel
    portafoglio c'è sempre il set intero (prima la serie francese 2 aveva 2 monete). Un taglio
    non cambiato viene dalla serie precedente più recente in cui è ancora in circolazione
    (`annoFine` vuoto o ≥ inizio della serie guardata: i 10-20-50 cent francesi a "seminatore"
    finiscono nel 2023, quindi sono nella serie 2022 ma non nella 2024). Il dato c'era già:
    `annoInizio`/`annoFine` per immagine.
    **Non è una copia ma la STESSA moneta**: stessa chiave di collezione (`SeriesDenomination.series`
    = serie di ORIGINE), stesso conteggio in Home, nessun dato doppio. **Ogni serie è però una
    FINESTRA di tempo** — dal suo primo anno alla vigilia della serie successiva che ha
    immagini — e tutto si ferma ai suoi confini: il 5 cent francese è 1999-2021 nella serie 1,
    2022-2023 nella 2 e 2024-oggi nella 3 (errore reale trovato sul telefono: nella serie 2
    partiva dal 1999, con tirature e zecche della serie 1). `denominationsOf` restituisce
    l'immagine GIÀ ritagliata alla finestra (`annoInizio`/`annoFine`, `tirature` e
    `zecchePerAnno` filtrate), quindi elenco anni del pannello, somme e tabella "by year" sono
    giusti senza che ogni schermata ci pensi. Un'immagine ancora aperta finisce alla vigilia della
    serie successiva; una con fine esplicita la mantiene (il Vaticano 2005 appartiene sia alla
    serie 1 sia alla 2: tagliarla sull'inizio della successiva perderebbe l'annata).
    **Salvataggio** (`RegularIssueRepository.saveCollection(..., window)`): il pannello vede solo gli
    anni della finestra, quindi sostituisce solo quelli e lascia le voci fuori finestra (le annate
    della serie 1 non spariscono salvando dalla 2). Il dettaglio taglio riceve la serie GUARDATA
    nella rotta (`ordine`) e risolve da lì serie di origine e finestra
    (`RegularDenominationDetailViewModel`). **Una serie senza immagini proprie NON eredita
    niente** (Vaticano 2026: i tagli cambiano tutti) **ma ha comunque le sue 8 righe**
    (`REGULAR_DENOMINATIONS`, immagine "vuota" con `urlImmagineFonte = null` e `annoInizio` = inizio
    della serie da `seriesPeriod`, 2026): segnaposto `€` come ogni taglio senza foto, spuntabili. Senza
    righe le 8 monete non si sarebbero potute registrare e la barra del paese non sarebbe mai
    arrivata al 100% (l'utente contava 328 = 41 × 8; il primo conto dava 320 perché la serie 6 non
    aveva righe). Il dettaglio di questi tagli non ha foto, tirature, testo né riga della licenza. (Dal 2026-12-26 la serie
    ha le foto CFN e i testi; il caso senza immagini resta nel codice e nei test.)
    Non segnalato in UI che un taglio viene da un'altra serie (la riga è identica alle altre):
    un "Series 1 design" nella riga di stato è un'opzione proposta, non decisa.
  Sotto, **una card per taglio** (non più una riga
  orizzontale scorrevole dentro un'unica card di serie — cambiato su
  richiesta, riusa la struttura di `CoinRow` in `CoinListScreen.kt`: card ad
  altezza fissa 80 dp, miniatura 64 dp/segnaposto lilla 62 dp, testo,
  casella a destra), **ordinate per valore DECRESCENTE, dal 2 euro all'1 cent** (`RegularIssueCountryViewModel`,
  `denominationRank`; richiesta dell'utente il 2026-10-04: "di solito i tagli più grossi hanno disegni più
  belli", e non c'è un FILTER con l'ordinamento in questa schermata; coerente con la scheda Denominations,
  che parte da "Largest first"; prima 1 cent → 2 euro): `RegularIssueSeries.immagini` non è
  garantita in quest'ordine — i tagli aggiunti dal secondo arricchimento BCE
  (es. Andorra 1 euro, mai pubblicato dalla fonte EC, vedi sotto) restano in
  coda alla lista originale invece di essere inseriti al posto giusto — bug
  reale, trovato sul telefono (1 euro dell'Andorra in fondo alla lista). Un
  taglio non riconosciuto finisce in fondo invece di far fallire
  l'ordinamento. Stesso trattamento di caricamento/fallback delle
  commemorative: `SubcomposeAsyncImage` + `painter.state.collectAsState()`
  (MAI `.value`, vedi § Decisioni di prodotto) + icona
  `Icons.Filled.EuroSymbol` su cerchio lilla se l'URL manca o il
  caricamento fallisce. Quando `immagini` è vuota (Città del Vaticano,
  serie 2026 non ancora fotografata dalla fonte) la lista era VUOTA (verificato in
  emulatore/telefono); dal 2026-10-04 mostra le 8 righe con il segnaposto, vedi sotto.
- **`RegularDenominationDetailScreen`** (route `regular-issues/{paese}/{ordine}/{taglio}`,
  `ordineCronologico` e non `seriesKey` diretto — eviterebbe il separatore `|` in un argomento di
  rotta): il tocco sulla riga di un taglio (non più solo la casella) apre un dettaglio a schermo
  intero, stessa struttura di `CoinDetailScreen` — Hero con foto grande (è lo "zoom": nessun
  dialog di ingrandimento separato, come nel dettaglio Commemorative, che non ce l'ha nemmeno lui,
  vedi § Dettaglio moneta più sotto), MINTAGES+DETAILS, COLLECTION, ABOUT THIS COIN, crediti. **La
  descrizione della SERIE (ABOUT THIS SERIES) NON è in questa schermata**: tolta su richiesta
  dell'utente (2026-10-03), resta solo nell'intestazione di `RegularIssueCountryScreen`; ripeterla
  qui duplicava il testo con ABOUT THIS COIN. **DETAILS (Mint/Engraver/Designer) viene da Numista per (serie, taglio)**
  (`RegularIssueImage.zeccaFisicaRaw`/`incisoreRaw`/`disegnatoreRaw`, formattate da
  `displayMint()`/`displayEngraver()`/`displayDesigner()` in `CoinCredits.kt`, zecca come
  nome del paese della zecca come nelle commemorative, § Dettaglio moneta/DETAILS): "—" dove Numista non ha il campo
  (il disegnatore manca su 348 type su 381; l'incisore su 31) o non ha il type (Bulgaria). Prima
  era sempre vuota, ora no. **MINTAGES è dinamica** (§ omonima più sotto) e ora piena. **ABOUT THIS
  COIN** (`RegularIssueImage.descrizione`): descrizione del disegno nazionale di QUEL taglio,
  dopo COLLECTION, **riusa `NotesCard` di Commemorative tale e quale**
  (esportata, etichetta parametrica: 4 righe + "Show more", giustificato, animazione a mano —
  nessun disegno nuovo, per questo nessun mockup) e compare solo se il testo esiste. **Finisce
  sempre con un punto** (`displayCoinDescription()`, `RegularIssueText.kt`): 124 testi Numista su
  303 nell'export completo si fermano senza ("…the twelve stars of Europe"; scritti da utenti) e
  uno BCE finisce con una parentesi. Si aggiunge "." dove manca ".", "!" o "?", anche se seguito da
  una chiusura di virgolette/parentesi; solo in visualizzazione, come le altre pulizie. **I
  paragrafi si uniscono in un blocco solo** (`LINE_BREAKS`: ogni a-capo/riga vuota → uno spazio):
  163 testi su 295 della BCE sono scritti a paragrafi separati da `\n\n` e nella card a 4 righe
  la quarta cadeva spesso sulla riga vuota, con l'ellissi "…" da sola e uno spazio morto (visto sul
  1 cent belga); le note commemorative non hanno mai a-capo. Verificato che non ci sono elenchi
  né a-capo nei testi di serie. Le
  commemorative hanno 2 note su 584 senza punto (Portogallo 2021 finisce con un'iscrizione tra
  virgolette, Malta 2022 si ferma a "…are the inscriptions": troncata dalla fonte): non toccate.
  Il testo è
  Numista (verbatim, inglese, scritto da utenti: più ricco della BCE) o, dove Numista non ha il
  type, la pagina BCE del taglio (`descrizioneFonte` = "numista"/"ecb"; il testo BCE è uno per
  paese e a volte descrive più serie insieme). **Stesso disegno = stesso testo** (2026-10-13, richiesta del
  proprietario, `$SameDesign` in `scripts/export-regular-issues.ps1`): Numista ha un type per taglio e i testi li
  scrivono gli utenti, quindi lo stesso ritratto arrivava con descrizioni diverse (Belgio serie 3: 340, 235, 114 e 72
  caratteri). Una tabella a mano di gruppi (serie + tagli + "donor") copia nei tagli dello stesso disegno il testo
  del più ricco di dettaglio, che non citi cose di un solo taglio (l'"anello esterno" dei bimetallici sui
  centesimi); 86 tagli su 303, solo `descrizione` e `fonte_url` cambiano (verificato confrontando i JSON campo per
  campo). **I gruppi sono ricavati dalle foto (somiglianza dei contorni a 48 px, soglia 0.70) e rivisti a mano, non
  vanno estesi a occhio**: la somiglianza da sola sbagliava (Portogallo ha tre sigilli diversi, Croazia mappa e
  Tesla, San Marino un soggetto per moneta, Spagna Santiago e Cervantes) e quei casi non sono nella tabella; un testo
  copiato su un disegno diverso scrive il falso. Tre cose da sapere: le foto con lo stesso contenuto (hash) erano
  solo 7 gruppi e già coerenti, quindi "stessa immagine" è il disegno e non il file; `numista_id`, tirature, zecca e
  incisore restano del taglio (il link "Data: Numista N#…" dei crediti punta al type del taglio, non a quello del
  testo; l'app non mostra `fonte_url`); i testi BCE (per taglio, "The 5 cent coin features…") non si copiano.
  `RegularIssuesAssetTest.coinsWithTheSameDesignShareTheSameText`. (Lussemburgo 2026 2 euro non aveva testo finché Numista non ha avuto il type, N#585823, ottobre 2026: né
  Numista né BCE, che descriverebbe la serie precedente: la card mancava). `RegularDenominationDetailViewModel` rilegge reattivamente da `RegularIssueRepository.series`/
  `collectionItems` (come `RegularIssueCountryViewModel`), non un fetch singolo come
  `CoinDetailViewModel.getById`: qui non serve un id stabile per riga, il taglio è già una chiave
  dentro la serie. Building block riusati da `CoinDetailScreen.kt` (esportati, non più `private`):
  `DetailCard`, `SectionLabel`, `OwnedBadge`, `FooterLine`, `sansTitleMedium`, `ValueLabel`,
  `NO_VALUE`; `DetailsSection` non prende più un `Coin` ma tre stringhe già pronte (mint, engraver,
  designer), per essere chiamabile anche con tre `NO_VALUE` fissi. Nuova
  `RegularIssueImage.displayImageLicense()` in `ImageLicenseNames.kt` (stessa mappa
  italiano→inglese di `Coin.displayImageLicense()`). **Crediti nel formato comune a tutti i
  dettagli (`SourceCredits`, `ui/detail/`)**: una riga centrata `Source: ECB ↗  Data: Numista
  N#… ↗` (voci distanziate, senza "·": andando a capo restava a inizio riga; `FlowRow` perché con
  font ingrandito non sta su una riga) e sotto `License: … · Credit: …`. Testo del taglio e
  immagine con la stessa fonte (BCE) → una voce "Source"; se differiscono (testo BCE di
  ripiego + immagine BCL del Lussemburgo) due voci "Text"/"Image". "Data: Numista N#<id>"
  (link alla pagina del type) compare ogni volta che esiste un type Numista ed è il minimo che
  chiedono i Termini API (§4: N# visibile e attribuzione): non va tolto. Nomi leggibili in
  `displaySourceName()` (`SourceNames.kt`: `ec_national_sides` → "European Commission"), mai
  lo slug grezzo. **Il testo introduttivo della serie viene dalla Commissione europea** (pagina
  "National sides of euro coins", NON dalla BCE) ed è accreditato dove compare, sotto la
  descrizione in `RegularIssueCountryScreen` ("Series text: European Commission"); non nel
  dettaglio del taglio, dove non c'è più. La BCE ha un testo di paese equivalente
  (`contesto_paese`, 19 paesi su 25) ma uno solo per tutte le serie: tenuta EC su richiesta
  dell'utente (2026-10-03), passare alla BCE è un lavoro da fare nella pipeline.
- **MINTAGES: una tiratura per (anno, qualità), non una per qualità.** A differenza delle
  commemorative, dove un anno = una tiratura per qualità, qui una serie copre più anni (spesso
  decenni) e ogni qualità può avere una tiratura diversa per anno — `RegularIssueImage.tirature`
  (`RegularIssueMintage`: `anno`+`quality`+`tiratura`, `data/RegularIssue.kt`), lista vuota di
  default per lo stesso motivo di `fonteDati` (un campo nuovo su un blob JSON Room deve avere un
  default, non solo essere nullable, o kotlinx.serialization crasha leggendo righe vecchie prima
  che `ensureSeeded()` faccia in tempo a ripopolarle — vedi § Regular Issues, lezione su
  `RegularIssueImage.fonteDati`). `CoinQuality` è ora `@Serializable` (wire format = nome della
  costante Kotlin, "STANDARD"/"BU"/"PROOF") solo per questo: non tocca il salvataggio Room di
  `CollectionItem`/`RegularCollectionItem`, che restano sul proprio `TypeConverter`.
  - **Card compatta invariata nella forma** (3 colonne Standard/BU/Proof, stessa posizione): ogni
    colonna mostra la **somma** delle tirature di quella qualità (`summarizeMintages` in
    `data/RegularMintageSummary.kt`, con test in `RegularMintageSummaryTest.kt`), con una
    didascalia piccola sotto — **"all years" con più annate, l'anno stesso con una sola** (mai
    "all years" quando non c'è nulla da sommare, per non far leggere l'anno singolo come
    un'aggregazione). Senza questa distinzione una somma tra più anni si legge come la tiratura di
    un anno solo, un ordine di grandezza fuorviante per chi guarda la card — punto sollevato
    dall'utente come consulenza UI/UX (vedi § Convenzioni di lavoro, "Pareri su UI/UX").
    **Formato dei numeri** (2026-10-13, `formatCardMintage`): con almeno due anni (cioè quando "View by year"
    esiste) le tre colonne sono SEMPRE compatte a UNA cifra decimale, "14.2 B", "10.1 M", "19.0 k" (la stessa
    `formatCompactMintage` delle tabelle per zecca); con un anno solo i numeri sono esatti ("12,345,678"), perché
    non c'è nessun altro posto dove leggerli e sono tutti dello stesso ordine di grandezza. Motivo: prima le somme
    erano a 3 cifre significative con "≈" (`formatApproxTotal`, tolta) e un anno solo restava esatto, quindi una
    card poteva mostrare "≈ 14.2 B · ≈ 10.1 M · 19,000" ("poco armonioso", segnalato dal proprietario). **Scelte
    dell'utente**: una cifra decimale (non tre significative: "7.9 B" invece di "7.87 B", per coerenza con le
    zecche) e **nessuna riga Total nella tabella "by year"** (proposta e scartata): la somma esatta di una
    qualità non è scritta da nessuna parte, si legge solo arrotondata nella card. Le commemorative non cambiano
    (una tiratura per qualità, al massimo 8 cifre, nessuna tabella dove leggere l'esatto).
  - **"View by year" compare solo se ci sono almeno due anni distinti in totale** (su qualunque
    qualità): con un solo anno la somma coincide già col dato di quell'anno, un pulsante per
    aprire una tabella da una riga sola sarebbe solo attrito.
  - **`RegularMintageHistorySheet`: bottom sheet di sola lettura**, non un pannello che si espande
    dentro la pagina (scartato dopo un giro di mockup): con uno sheet l'unica superficie che
    scorre mentre è aperto è lui stesso, niente ambiguità tra lo scroll della pagina sotto e un
    riquadro con altezza fissa dentro — un problema reale di scroll annidato su Android, non solo
    estetico.
  - **Una riga PER ANNO, tre colonne Standard/BU/Proof affiancate** (`groupMintagesByYear` in
    `data/RegularMintageSummary.kt`, ordine crescente) — NON tre elenchi separati impilati per
    qualità (prima proposta, scartata dall'utente): con Standard su 20 anni e BU/Proof su pochi,
    impilare per qualità avrebbe voluto dire scorrere tutti gli anni di Standard prima di arrivare
    a BU — con le righe per anno il totale è al massimo quanti sono gli anni distinti, non la
    somma dei conteggi per qualità. Include solo gli anni con almeno un dato: una serie uscita nel
    2009 e finita nel 2015 non genera righe fuori da quell'intervallo, per costruzione (non serve
    un campo "anno inizio/fine serie" — `anniCitati` tra l'altro non è affidabile per quello, vedi
    sopra).
  - **Dati reali dal 2026-10-02** (Numista, `numista_divisional.jsonl` della pipeline: 381 type,
    3954 righe anno; 280 tagli su 303 con almeno una tiratura). Il file è **per type Numista**,
    non per serie, quindi `scripts/export-regular-issues.ps1` li abbina alle serie **per anni**:
    ogni serie ha un intervallo [inizio, inizio della successiva − 1] (inizio dall'anno
    nell'intestazione, o dalla tabella `$StartOverrides` per Monaco/Vaticano/Lussemburgo, dove
    l'intestazione non lo dice) e **ogni type va per intero alla serie con cui ha più anni in
    comune** — non riga per riga, perché il 2005 vaticano esiste come Giovanni Paolo II e come
    Sede Vacante in due type distinti. Per ogni taglio partecipano solo le serie che hanno
    un'immagine di quel taglio (la Francia 2022 cambia solo 1 e 2 euro) o che non ne hanno
    nessuna (Vaticano 2026, che "assorbe" i suoi 8 type invece di lasciarli alla serie
    precedente; poi li scarta perché non ha foto). Descrizione/zecca/incisore/disegnatore sono
    quelli del type con più anni nella serie.
  - **`tiratura` è `Long`**: la Germania 2002 ha 4 miliardi di 1 cent standard e anche le somme
    su tutti gli anni sfondano `Int` (2,1 miliardi) — la prima versione con `Int` avrebbe
    sommato in overflow in silenzio. (Cambiare `Int`→`Long` sul blob JSON Room è sicuro: i
    vecchi numeri si leggono uguale.)
  - **Didascalia "N of M years"**: "all years" solo se quella qualità ha un dato in ogni anno in
    cui il taglio ne ha uno per qualunque qualità. Numista spesso non ha lo standard di un anno,
    e BU/Proof esistono in pochi anni: "all years" su una somma incompleta sarebbe un totale
    falso scritto come esatto. Non distinguibile se il buco è "non coniata" o "dato mancante",
    quindi la didascalia dichiara solo su quanti anni poggia il numero.
  - **Solo Standard/BU/Proof**, come le commemorative: la categoria `tiratura_altro` di Numista
    (809 righe su 3954, quasi tutte "In sets"/lotti/varianti con mintmark) non è mostrata —
    stessa scelta e stesso motivo di § dataset. Conseguenza visibile: a volte la circolazione di
    un anno finisce in `altro` (es. Italia 10 cent 2002, 1,14 miliardi con nota "Type A: small
    signature"), e in quella riga Standard compare "—". Non corretto a mano (regola 5 della
    pipeline).
  - **Numeri a 10+ cifre** (verificato sul telefono, Germania 1 cent): la somma Standard arriva
    a 12.475.760.000 e in una colonna da un terzo andava a capo a metà cifra. `ValueLabel(...,
    shrinkToFit = true)` la tiene su una riga riducendo il corpo oltre 12 caratteri (le colonne
    restano di larghezza uguale, vedi § Dettaglio moneta); nel pannello per anno Standard pesa
    1.5 contro 1 (`columnWeight`), BU/Proof per anno non superano il milione. Esempio di "—"
    che è il dato e non un bug: Vaticano serie 2 (Sede Vacante) 1 cent, 60.000 pezzi tutti in
    `altro` ("In Sets only").
  - **Zecca per anno** (dal 2026-10-04; `RegularIssueImage.zecchePerAnno`, `RegularIssueYearMint`:
    anno + zecche certe + zecche probabili; il file passa da 670 a ~855 KB). Viene dalla pipeline
    (`zecche_anno`/`zecche_anno_probabili` per anno: lettera, marchio, commento, tabelle ufficiali
    di banche centrali, regole nazionali; livello "probabile" da Wikipedia/inferenza dichiarata;
    3731 combinazioni certe, 126 probabili, 63 senza zecca, tutte Lettonia) ed è nello stesso
    stesso export delle tirature (con `-ExcludeNumista` non c'è e la tabella resta com'era).
    Un anno senza voce = zecca NON nota ("not known"), mai "nessuna zecca" (regola 7 della
    pipeline: il probabile non va mai presentato come certo). **UI**: nella tabella "by year"
    un'etichetta pillola `Mint · Finland` sopra il primo anno di ogni periodo con la stessa
    zecca (`MintPeriodLabel`; layout B scelto dall'utente dopo mockup, scartata la zecca in
    seconda riga sotto l'anno); probabile in corsivo con "?" e nota in fondo ("? Probable: from
    Wikipedia or inferred from official data, not confirmed."); non noto spento con solo il bordo.
    **Compare solo se la zecca varia** (`yearMintLabels()`, `RegularYearMints.kt`): più di un
    paese noto negli anni, o almeno un anno non noto accanto a uno noto; con zecca unica
    (Italia, Austria, Germania con le sue 5 zecche che per paese sono una) nessuna etichetta —
    71 type su 381 (Andorra, Belgio, Cipro, Estonia, Grecia, Lussemburgo, Malta, Slovenia, 2 della
    Lettonia). Il dettaglio per lettera (`per_zecca`) è usato solo per l'anno diviso qui sotto
    (non per le 5 zecche tedesche). Il blocco DETAILS resta la lista delle zecche del type Numista
    (`displayMint`), con l'etichetta "Mints" al plurale se sono più paesi: può non coincidere con
    la tabella per anno (es. i type irlandesi elencano 6 zecche ma la regola nazionale della
    pipeline dà la zecca irlandese certa per tutti gli anni: nessuna etichetta, DETAILS sì).
  - **Anno diviso tra zecche** (`per_zecca` della pipeline → `RegularIssueYearMint.perZecca`,
    `RegularIssueMintShare`; logica `yearMintParts()` in `RegularYearMints.kt`). Oggi **solo
    Grecia 2002** (8 tagli): zecca nazionale più Parigi (1-10, 50 cent), Madrid (20 cent) o
    Finlandia (1-2 euro) per i pezzi aggiuntivi, ognuna con le sue tirature. Nella tabella "by
    year" la riga dell'anno resta il TOTALE (coerente con card compatta e somme) e sotto ci sono
    le parti, una riga per paese, più piccole/spente/rientrate su fondo leggermente diverso
    (variante X scelta dall'utente dopo mockup; scartata Y, anno come titolo senza totale).
    **Regola: si divide solo con almeno due PAESI diversi, ognuno con un dato** — le 5 zecche
    tedesche sono un solo paese, le due voci di Italia 2002/2026 e San Marino 2026 sono
    entrambe Roma, "FI"/"Fi" della Finlandia 2022 sono la stessa zecca, i gruppi di Malta e
    Slovenia 2007 senza zecca nota si ignorano: non direbbero niente. Lo script di export
    applica un filtro grossolano (riconosce solo le zecche tedesche) e scrive `per_zecca` solo
    dove passa; l'app riapplica la regola completa con `MintNames.kt`. (La nota sotto la tabella è stata
    tolta il 2026-12-29: si capiva poco, il proprietario.) I BU senza lettera sono contati con la zecca nazionale e comprendono
    pezzi dei set (la pipeline segnala 5.000 BU "Dutch Mint - Set" per taglio in 2002).
  - **Buchi noti**: Bulgaria (nessun type Numista: tirature vuote, testo BCE; nel dettaglio sotto i tre trattini di MINTAGES compare la stessa `InfoNote` con "Mintage data isn't available yet.", per ogni taglio con `tirature` vuote), Francia 2022 2 euro
    (Lussemburgo 2026 2 euro ora presente, N#585823), Monaco serie 3 dei centesimi (Numista
    tiene i cent 2025 nel type della serie 2 e dice che cambiano solo 1/2 euro, la BCE dice tutti
    gli 8: conflitto della pipeline non risolto — le tirature 2025 dei cent restano alla serie 2,
    il testo della serie 3 è quello BCE). Un type può includere anni con dati pre-euro
    (Belgio/Finlandia/Spagna dal 1999): sono monete datate, non vengono tagliati.
- **Scheda Home**: "**N** coins · **M** countries · **P** series" (`RegularIssuesStatsLine` in
  `HomeScreen.kt`, non il generico `StatsLine` di Commemorative: lì il terzo valore è un
  intervallo di anni senza etichetta, qui serve la parola "series"). "Coins" = le righe dei tagli
  di tutte le serie, **8 per serie anche per i tagli rimasti invariati** (`regularProgress().total`:
  328 = 41 serie × 8: 311 immagini, comprese dal 2026-12-26 le 8 del Vaticano 2026, e 17 righe
  ereditate da Francia e Spagna; era 303 = `RegularIssueImage`, cioè i disegni distinti, cambiato il 2026-10-04
  perché la barra del paese deve dire 24 per la Francia e la Spagna, come le righe che si vedono),
  non le 4 monete della fascia. Fascia con foto reali (BCE, sopra) e rotazione giornaliera come Commemorative (§
  Impostazioni "Rotate home coins"). **Ordine dei 4 tagli**: `1-5 cent · 1€ · 2€ · 10-50 cent`
  (`DENOMINATION_TIERS` in `HomeShowcase.kt`), non crescente — le due bimetalliche (1€/2€, "di
  pregio") stanno nelle due posizioni centrali più grandi di `BandRatios`, i centesimi monometallici
  (rame/oro nordico, colori caldi) fanno da cornice ai lati; scelta dell'utente dopo aver notato che
  l'ordine crescente sprecava la 2€ nel bordo piccolo. **Set fisso** (rotazione spenta,
  `CURATED_DEFAULTS`): non "il primo trovato in ordine alfabetico" (dava sempre Andorra) ma 4 paesi
  scelti a mano — Finlandia, Germania, Grecia, Paesi Bassi — con foto BCE verificate nitide a piena
  risoluzione; Italia (Uomo Vitruviano) e Spagna (Cervantes) scartate perché le foto BCE stesse sono
  leggermente sfocate, non un problema di ridimensionamento dell'app. Sotto, la stessa barra "liquido" di Commemorative
  (`CollectionProgressBar` con `animation`, animazione separata nel `HomeViewModel` — `lastShownRegularOwned`,
  stesso pattern di `lastShownOwned` per Commemorative), **ora reale**: conta `regularIssueOwnedCount` (§
  Collezione su Regular Issues) su `regularIssueCoinsCount`.
- **Fuori scope di questa prima versione** (vedi anche § Backlog):
  gestione di `possibileIncongruenza` in UI
  (oggi sempre `false` nel dataset). La catena di ripiego/precaricamento della fascia Home è stata
  allineata a Commemorative (vedi sopra, § Impostazioni "Rotate home coins").

### Collezione su Regular Issues

A differenza delle commemorative, dove `Coin.stableKey` (fonte + anno + paese + tema) identifica
la moneta esatta perché l'anno è nel dataset, qui il dataset descrive solo il **disegno** di un
taglio per una serie — non esiste un anno: lo stesso disegno viene coniato per anni, spesso
decenni. "Moneta posseduta" qui è quindi (serie, taglio, **anno scelto dall'utente da una lista**[, qualità]),
e un utente può avere più annate dello stesso taglio (es. Belgio serie 2, 1 euro, sia 2018 sia
2020) — non è un riuso di `CollectionItem`/`CollectionSheet`, serve un modello diverso.

- **`RegularIssueSeries.stableKey`** (`RegularIssueKey.kt`): `paese` + `ordineCronologico`, stesso
  motivo di `Coin.stableKey` (`RegularIssueSeries.id` si rigenera a ogni reseed). `ordineCronologico`
  e non `numeroSerieIpotesi` perché quest'ultimo NON è univoco per paese (vedi sopra, Belgio).
- **Tabella separata `regular_collection_items`** (`RegularCollectionItem`, chiave primaria
  composita `seriesKey`+`taglio`+`anno`+`quality`+`variety` (quest'ultima dalla v9, `MIGRATION_6_7` la crea, `MIGRATION_8_9` la estende): permette più
  annate E più qualità sullo stesso taglio, mai duplicati sull'identico (anno, qualità). `paese` è
  una copia di quando la voce è stata salvata, stesso scopo "riconoscere un orfano" di
  `CollectionItem.anno/paese/tema`. `RegularIssueRepository.saveCollection(seriesKey, taglio,
  paese, entries)` sostituisce in blocco le voci **di quel taglio** (`RegularCollectionDao
  .replaceForDenomination`, transazione), conserva `addedAt` delle voci esistenti — stesso pattern
  di `CoinRepository.saveCollection`/`CollectionDao.replaceForCoin`.
- **Un taglio conta come "posseduto"** (casella piena nella card, `regularProgress`, barra della
  Home e di ogni paese) se ha almeno un'annata in una qualsiasi qualità DENTRO la finestra della
  serie guardata — **conta le righe, non le annate**: un utente con 2 annate dello stesso taglio
  nella stessa serie fa avanzare la barra di 1, non di 2. Il totale ("N coins" in Home) sono le
  righe di tutte le serie, non i disegni distinti (vedi § Regular Issues, Scheda Home).
- **Punto di ingresso**: una casella a destra di ogni card taglio in `RegularIssueCountryScreen`
  (`CollectionBox`, duplicata da `CoinListScreen.kt` — stesso approccio di `BrowseCard`, non
  condivisa), stessa spunta verdigris di Commemorative. Sopra il titolo del taglio, una riga di
  stato riusa la posizione di "Paese · Anno" di `CoinRow`: "Not owned" (neutro) o "N years owned"
  (`primary` Bold) — dà un'informazione utile invece di ripetere il paese, già nella barra in alto.
  Anche la card COLLECTION di `RegularDenominationDetailScreen` (§ omonima più sopra) apre lo
  stesso pannello con "Add to collection"/"Edit collection": due punti di ingresso allo stesso
  pannello, come nelle commemorative. **Card COLLECTION con più anni** (ottobre 2026, scelta
  dell'utente dopo quattro mockup): la lista piatta finitura × anno × varietà arrivava a 30 righe
  (~1.700 dp) con 10 anni e 3 finiture. Con UN solo anno (o varietà) è identica alla card delle
  commemorative (righe per finitura con data e prezzo, anno nell'etichetta "Standard · 2008"); con
  PIÙ anni in cima ci sono gli anni come `FilterChip` (stile del selettore dell'anno e del FILTER,
  scelto in lilla; "2002 EFS" per la varietà) in ordine CRONOLOGICO dal più vecchio (come la griglia
  degli anni del pannello; scartati il più recente per primo e l'ordine di inserimento, che darebbe
  una fila casuale), e all'apertura è scelto l'ULTIMO AGGIUNTO (`addedAt` più recente, a parità
  l'anno più recente; si ricalcola solo se cambia l'insieme degli anni) e sotto le righe solo per l'anno
  scelto: l'altezza non cresce con gli anni, date e prezzi restano visibili, `animateContentSize`
  smorza il cambio. Oltre i primi 8 chip c'è "+N" / "Less" (numero FISSO, `YearChipsCollapsed`; un
  anno scelto oltre i primi resta visibile). **Non usare `FlowRowOverflow.expandOrCollapseIndicator`**:
  provato, legge `shownItemCount` nella composizione e lancia `IllegalStateException` a ogni apertura
  del dettaglio con più anni (crash sul telefono, 2026-10-05); servirebbe `ContextualFlowRow`. L'altezza delle righe (44 o 58 dp
  con le date) è la stessa per tutti gli anni, calcolata su TUTTE le voci. "Edit collection" apre il
  pannello sull'anno scelto (`RegularCollectionSheet(initialYear)`). Scartati: tabella anni × finiture
  (celle miste di date, pallini e trattini: "un mischione"), tessere uniformi, una riga per anno che si
  apre, lista tipografica, riepilogo con elenco a parte. Non verificato con tanti anni sul telefono.
- **`RegularCollectionSheet`** (`ui/components/RegularCollectionSheet.kt`): **il pannello delle
  commemorative più UN selettore dell'anno** (riscritto il 2026-10-04 su richiesta: prima era una
  lista di righe anno-più-prezzo da digitare, con "Add year" e rimozione, "troppo diversa" dall'altro
  pannello). Le tre card Standard/BU/Proof con il prezzo a destra sono la STESSA `FinishCard`
  (esportata da `CollectionSheet.kt`, non una copia: il campo prezzo squadrato a 12 dp è quello
  vero, nel mockup avevo disegnato per sbaglio una pillola tonda). In cima "Year" e una STRISCIA di
  chip degli anni (`YearStrip`, vedi sotto).
  - **L'anno si sceglie da una lista, non si scrive** (`regularYearOptions` in
    `data/RegularYearOptions.kt`): dal primo anno del taglio nella serie fino all'ultimo, o all'anno
    corrente se la serie è aperta. Niente anni impossibili né doppi (prima due righe con lo stesso
    anno si sovrascrivevano in silenzio). Include anche gli anni GIÀ in collezione fuori
    intervallo, per non perdere voci vecchie. L'intervallo viene da `RegularIssueImage.annoInizio`/
    `annoFine` (scritti da `export-regular-issues.ps1`: intestazioni delle serie + tabella del primo
    anno datato per paese `$FirstDatedYear` + `$EndOverrides` per il Vaticano 2005): **non sono
    dati Numista**, restano nell'asset pubblico. Nella lista c'è anche un anno in cui quel taglio
    non fu coniato (es. alcuni cent): il prezzo di non dipendere da Numista.
  - **Nessun anno già scelto** (2026-12-31, scelta del proprietario; `openingYear`). Si apre su un anno solo se è già
    indicato: quello scelto nella scheda della moneta, o il primo in collezione. Altrimenti "Anno" diventa "Scegli l'anno" in verde, finiture
    e zecche si vedono spente e "Salva" si accende con un anno e una finitura. Fino ad allora era già scelto il primo anno della serie (non
    prima del 2002): un'ipotesi quasi sempre sbagliata, che chi non guardava la striscia salvava come sua. Vale anche per le quattro serie di
    un anno solo: un tocco in più, ma una regola sola. Scartato: nascondere le finiture finché non c'è l'anno (il pannello si allungava sotto
    il dito). "Senza anno" compare solo se è già salvato. La Simple mode non cambia.
    **Nessuna finitura preselezionata** (2026-10-09; prima c'era Standard già spuntata sull'anno di partenza, tolta). Storia
    in quattro tempi, tutti con lo stesso nodo: la spunta preselezionata è un'ipotesi sull'anno (il primo della serie,
    spesso sbagliato) e non si distingue da una scelta dell'utente, quindi chi voleva "2002 e 2003" e chi voleva "solo
    il 2004" facevano lo stesso gesto: (1) restava sull'anno di partenza (fino all'8 ottobre: si temeva che "Save" la
    scrivesse di nascosto); (2) la si fece SPOSTARE sull'anno scelto (per registrare Grecia 2002 e 2002 EFS serviva
    deselezionare e riselezionare); (3) la si fece SPARIRE al primo cambio di anno (per tenere il 2002 e aggiungere il 2003
    bisognava tornare indietro); (4) lasciata ferma e vera (per registrare solo il 2004 si doveva togliere il 2002). **Da allora**
    il pannello si apre con tutto vuoto (dal 2026-12-31 anche l'anno); registrare un anno costa tre tocchi (apri, spunta, Save), più
    anni si spuntano uno per uno senza toccare niente due volte, e il puntino verde sul chip mostra quali anni hanno
    qualcosa. Scelta consigliata e approvata dal proprietario. Scartata: una spunta "suggerita" con aspetto diverso
    (tratteggiata, sparisce se si spunta un altro anno senza averla toccata): risolverebbe entrambi i casi ma aggiunge
    uno stato visivo nuovo per risparmiare un tocco a chi registra l'anno iniziale. **Preselezione tolta anche
    nelle commemorative (2026-10-13, richiesta del proprietario "per uniformità")**: prima lì "Standard" era già
    spuntata ("la moneta è una sola, nessuna ambiguità"), ma chi compra una commemorativa solo in BU o Proof, come
    capita con i set, registrava in più una Standard che non ha senza accorgersene. Il costo è un tocco in più
    (apri, spunta, Save); chi vuole solo "ce l'ho" usa Quick add. **"Save" spento** in entrambi i pannelli finché
    la moneta non è in collezione e nessuna finitura è spuntata (`canSaveCollection`, `CollectionSave.kt`); con
    qualcosa di salvato resta acceso, perché tutto deselezionato + Save toglie (c'è anche il tasto Remove). Sparita
    con la preselezione la logica "morbida" delle zecche (`isSoftDefaultActive`, `noMintTouched`), e con lei la
    classe di bug del doppione "Standard" + "Standard · D".
  - **Bozza per anno + Save**: le spunte e i prezzi sono in mappe chiave (anno, varietà, finitura);
    cambiare anno non li perde, "Save" scrive tutti gli anni insieme, chiudere senza salvare non
    cambia nulla.
  - **`YearStrip`: striscia di chip scorrevole nel pannello** (ottobre 2026, scelta dopo quattro
    mockup; sostituisce `YearGridDialog`, la finestra con la griglia a 5 colonne, che era una finestra
    sopra un pannello, un tocco in più e celle piccole). Stessi `FilterChip` della card COLLECTION del
    dettaglio (rettangoli con angoli morbidi, scelto in lilla), un tocco per cambiare anno, il
    pannello non cresce; puntino verde DAVANTI all'anno se ha finiture spuntate (la bozza non salvata
    conta); si centra sull'anno scelto (`LazyRow` + `animateScrollToItem`) e attraversa il margine
    laterale del pannello per far capire che scorre. Scartate: decenni + griglia nel pannello (+70 dp),
    stepper con frecce, elenco verticale con le finiture. Prima ancora, scartati il menu a tendina
    standard di Material (lista lunga, grigio fuori palette) e una riga di chip senza bordi.
  - **La varietà EFS è una voce a parte dell'elenco**, non un controllo in più: il 2002 greco ha
    due chip, "2002" e "2002 EFS" subito dopo (due monete, l'utente può averle entrambe). Così il
    pannello resta tre card per finitura anche lì.
  - **Il suggerimento sull'EFS** (2026-10-11, mockup approvato, `VarietyInfo.kt`): chi non conosce il collezionismo
    greco non sa cosa sia "2002 EFS". **Compare SOLO con la varietà EFS scelta** (`EfsHint`, una riga sotto i chip
    dell'anno nel pannello e nella card COLLECTION del dettaglio): "Look for the letter **S** in a star · **What's EFS?**",
    con la lettera giusta per il taglio che si ha davanti (`greekEfsLetterFor`), senza aprire niente; il tocco sulla riga
    apre `EfsInfoDialog`. **"What's EFS?" è nel colore dei link** perché la riga con sola icona e testo grigio non faceva
    capire che si tocca (domanda dell'utente, 2026-10-11; variante C dopo mockup, scartati "Learn more" che andava a capo
    e la pillola con freccia, che accanto ai chip sembra una scelta d'anno). **Prima era una "i" accanto a "Year", visibile su ogni anno e con troppo testo** (paragrafo,
    frase personalizzata, tabella, nota: corretto su segnalazione dell'utente). Il dialog ora è una frase con **E**, **F**,
    **S** in grassetto ("Greek 2002 coins minted abroad carry a letter in a star: E Spain, F France, S Suomi (Finland).
    Athens coins have none.") e la tabella raggruppata per lettera (`greekEfsLetterGroups()`, derivata dalla stessa
    tabella `GREEK_EFS_LETTER` che offre la varietà, così non diverge; riga del taglio corrente evidenziata). L'altezza
    della riga nel pannello si anima per non far saltare le card sotto. **Non dice su quale stella cade la lettera**: il
    dato non c'è e non si inventa (servirebbe una fonte verificata e foto). `EfsLetterGroupsTest`. Scartata l'icona
    dentro il chip: il suo tocco serve a sceglierlo.
  - **Card spuntata: solo bordo (2.5 dp pieno)**, mai fondo lilla: viene da `FinishCard`, quindi
    non può più restare indietro rispetto alle commemorative come era successo con la card
    duplicata.
- **Varietà EFS della Grecia 2002** (`variety` nella chiave di `regular_collection_items`, DB
  versione 9, `MIGRATION_8_9`). Le monete greche del 2002 coniate all'estero hanno una lettera
  nella stella (E = Madrid sul 20 cent, F = Parigi su 1-2-5-10-50 cent, S = Finlandia su 1-2
  euro) e sono diverse da quelle coniate ad Atene: stesso anno e qualità, due monete, e l'utente
  può averle entrambe. `RegularCollectionItem.variety` è `""` per la moneta normale e `"EFS"`
  (`VARIETY_EFS`) per la variante; sta nella chiave primaria, quindi la migrazione **ricostruisce
  la tabella** (SQLite non cambia una chiave con ALTER: crea `_new`, copia con varietà `''`,
  drop, rename) — verificata sul telefono installando sopra la v8 popolata (5 voci regolari e 96
  commemorative intatte, `PRAGMA integrity_check` ok). **Dove si offre**: tabella FISSA in codice
  (`RegularVarieties.kt`, `RegularIssueSeries.varietyFor(taglio, anno)`: Grecia, serie 1, 2002,
  lettera per taglio), NON derivata da `zecchePerAnno`, che è dato Numista, assente con
  l'export `-ExcludeNumista`: la funzione sparirebbe con il piano B; un test sul dataset completo controlla che
  le lettere coincidano con la zecca estera del dato. **UI**: vedi `YearOption` sopra, una voce
  "2002 · EFS variety" nell'elenco degli anni (con "letter S in the star" nell'accessibilità). La
  card COLLECTION del dettaglio mostra "Standard · 2002 · EFS". Il conteggio "N years owned" della
  lista del paese conta gli anni distinti (2002 normale + 2002 EFS = 1 anno), la barra della home
  conta i tagli: invariati. `anno + qualità + varietà` è la chiave: il pannello non può più
  produrre due voci uguali (una cella per anno, una spunta per finitura).
- **Backup e reset** (ottobre 2026): la collezione Regular è nel backup Drive (v2, varietà EFS
  compresa) e il Reset la svuota insieme alle commemorative, vedi § Backup su Google Drive e
  § Impostazioni.
- **Non ancora fatto** (vedi anche § Backlog): nessun "due esemplari dello stesso anno e finitura"
  (una voce per anno, finitura e varietà, come per le commemorative).

## Pro e pubblicità

**L'APP NON HA PIÙ PUBBLICITÀ (2026-12-19, decisione del proprietario: "l'app sarà ad free e il Pro sbloccherà solo
funzioni in più").** Tolti banner della Home, annuncio a tutto schermo, consenso UMP ("Ad privacy" nella card Pro),
le librerie `play-services-ads` e `user-messaging-platform`, l'ID app AdMob nel manifest, gli ID e il controllo
`checkAdmobIds`/`-PallowTestAds` nel build (il manifest unito non ha più `AD_ID`, `ACCESS_ADSERVICES_*`, `WAKE_LOCK`).
`Monetization` non c'è più: `EuroCoinsApplication.proBilling` (`ProBilling`) è passato direttamente. Testi: card Pro
"Statistics · German mints", poi "Statistics · Mints · CSV" (Pro attivo: "Thank you for your support!", pillola di ripiego "Unlock"), inviti "Part of Euro Coins
Pro." senza "with no ads", invito Free di Statistics "Your collection in numbers.", "Simulate Pro" → "Unlocks Pro. Not in
release.". Privacy policy aggiornata (`docs/privacy/`, sezione 4 "No advertising"). **Fuori dal repo, da fare**: Play Console
(dichiarazione "contiene annunci" = no, Data safety senza ID pubblicitario e dati AdMob, ID pubblicità = no) e l'app in AdMob
(si può eliminare). `admob.*` in `local.properties` non si legge più. Il resto di questa sezione sugli annunci è STORIA.
**Selettore "Pro source" (2026-12-19)**: nelle build di sviluppo l'interruttore "Simulate Pro" della sezione Developer è
diventato un selettore **Play / Pro / Free** (`DebugProMode`, `effectivePro`, chiave `debug_pro_mode` in `pro.xml`; la vecchia
`debug_pro` accesa vale come "Pro"). "Free" serve a vedere l'app gratuita con l'account del proprietario, che ha comprato il
Pro di prova il 2026-11-02: Play lega l'acquisto all'account, quindi ogni installazione lo ritrova. Nella release non esiste.
Verificato sul telefono: Free blocca Statistics e mostra "Go Pro" a 2,99 €, Play ridà il Pro.
**Export CSV (Pro, 2026-12-19, mockup approvato)**: riga "Export to CSV" / "Your collection as a spreadsheet" in Impostazioni →
Collection, card a sé sotto Quick add (`ExportCsvRow`). Con il Pro apre il "Salva con nome" di sistema
(`ActivityResultContracts.CreateDocument`, nessun permesso; nome proposto `euro-coins-collection-AAAA-MM-GG.csv`) e sotto la card
dice "Saved 298 entries." (rosso solo se fallisce); a collezione vuota "Add coins to your collection first." senza aprire niente.
Senza Pro: pillola lilla "Pro" con lucchetto, il tocco apre `CsvExportProPrompt` e "Go Pro" scorre alla card del prezzo in cima
alla pagina. **Contenuto** (`data/CollectionCsv.kt`, `CollectionCsvTest`): SOLO ciò che si possiede (le mancanti proposte e
lasciate per dopo), una riga per VOCE (finitura, zecca, annata, varietà), colonne Catalog, Country, Year, Coin, Series, Finish,
Mint, Variety, Price (EUR), Date, Added; testi come nell'app (`displayCountry`, `displayTema`, "Series N" della serie GUARDATA
che contiene l'annata, come `viewedDenomination`), commemorative nell'ordine del catalogo e poi le Regular per paese, serie e
taglio dal più grande. Catalogo INTERO (anche i microstati nascosti: `exportSnapshot()` dei due repository). RFC 4180 con BOM
UTF-8 e righe CRLF, date ISO. Non si reimporta (per quello c'è il backup). **Separatore dalla lingua del telefono**
(`CsvFormat.forLocale`, scelta del proprietario al posto di un'opzione): dove i decimali si scrivono con la virgola (italiano,
tedesco, francese, spagnolo, olandese…) punto e virgola tra le colonne e prezzi "3,00", altrimenti virgola e "3.00": è la regola
di Excel, che con il formato sbagliato e un doppio clic mette tutto in una colonna. Resta il caso raro di Excel in una lingua
diversa dal telefono; Sheets e Numbers riconoscono entrambi. Scartata la riga `sep=;` (Sheets la mostra come dato).
Card Pro da Free: "Statistics · Mints · CSV" (una riga a 375 dp). Verificato sul telefono: file in Download con 298 righe
(93 + 205, come il backup), invito da Free e "Go Pro" che torna alla card.

**Scheda Pro e pannello (2026-12-26, approvati dopo tre mockup).** La scheda delle Impostazioni elencava le funzioni in due
righe fitte ("Statistics · Mints · CSV" / "Duplicates and notes") e la pillola comprava subito, senza dire cosa si ottiene. Ora
dice "Go Pro" / "Statistics and more" e tutta la parte alta, prezzo compreso, è un solo pulsante che apre un pannello dal basso
(`ui/components/ProSheet.kt`): "Euro Coins Pro", una riga per funzione, "Unlock for" con il prezzo di Play (senza prezzo solo
"Unlock") e "Pay once, keep it forever". **Si compra solo da lì** (`ProBilling.purchase` ha un solo chiamante). "Restore Pro"
resta nella scheda; con il Pro attivo la scheda non cambia.
- **Un pannello solo, in `MainActivity`** sopra la navigazione: `ProAccess.onGoPro` lo apre da qualunque schermata, senza più
  portare alle Impostazioni (`openSettings()` tolta). I testi degli inviti sono quelli di prima; in Catalogs la card "German
  mints" bloccata ora si tocca (diceva "Go Pro to unlock." e non portava da nessuna parte).
- **Esiti**: il messaggio (Play non raggiungibile, pagamento in attesa) prende il posto di "Pay once…", accanto al pulsante. Un
  pagamento in attesa è uno stato (`ProState.pending`) e non solo un messaggio: resta scritto e il pulsante resta spento anche
  riaprendo il pannello, o si inviterebbe a pagare due volte. Una verifica silenziosa non tocca più `busy`: poteva finire a metà
  di un acquisto e riaccendere il pulsante. Con il Pro attivo il pannello si chiude da solo.
- **Rischio nato con l'acquisto sul posto, coperto**: comprando con il pannello di una moneta aperto, "Save" passava a valere per
  tutte le zecche con una bozza che vedeva solo "No mint", e avrebbe cancellato le voci con zecca rimaste da un Pro perso. Ora
  entrano nella bozza appena il Pro si sblocca (`missingFromDraft`, provato in `CollectionMintsTest`).
- **Difetto vecchio corretto**: l'esito di "Restore Pro" si sovrapponeva alla scheda (`TourSpotBox` è un Box).
- **"Support the developer" / "Help the app grow"**: era una riga grigia sotto il titolo, "Pro also supports the developer"; vista
  sul telefono non si leggeva e il proprietario l'ha voluta come quinta riga. Provata con l'emoji 🙏 e scartata (i suoi colori
  stonano): icona `VolunteerActivism`, una mano con un cuore, dello stesso stile delle altre.
- **Scartati**: le righe dentro la scheda (troppo alta); "What's included" accanto a "Restore Pro" con acquisto diretto dal prezzo
  (si comprava senza vedere cosa include); una pagina o scheda per le donazioni (concorrenza al Pro, regole di Google sui
  pagamenti), semmai una mancia più avanti con molti utenti.
- **Provato sul telefono** (build di sviluppo): scheda, prezzo, "Restore Pro", tutti gli inviti (CSV, Catalogs, Statistics, zecca e
  note dal pannello della moneta, "View by mint", zecca e "View by year" nelle Regular), scuro a 1.0, chiaro a 1.3, chiusura da
  solo quando Play ritrova l'acquisto. **Non provati**: l'acquisto vero, il pagamento in attesa o annullato, senza rete, TalkBack.

Deciso il 2026-10-06 dal proprietario (la mia raccomandazione era togliere il banner "Go Pro" dalla v1
e riaggiungerlo quando c'è qualcosa da vendere; scelto invece di costruire tutto prima della
pubblicazione). Codice in `data/pro/`, solo librerie Google (Billing 9.1, Mobile Ads 25.5, UMP 4.0).

- **Cosa compra il Pro: l'assenza di pubblicità e, dal 2026-10-11, le tirature per zecca tedesca** (vedi
  sotto). Prodotto in-app NON consumabile
  `euro_coins_pro` (`BuildConfig.PRO_PRODUCT_ID`, da creare con lo stesso ID in Play Console: un ID
  eliminato non si riusa). Funzioni Pro future (più esemplari della stessa moneta, quantità, export
  CSV) non esistono ancora: se arrivano, lo stesso acquisto le sblocca (la card dice ancora solo
  "Remove all ads": **da aggiornare quando le zecche arrivano agli utenti**).
- **Zecche tedesche A/D/F/G/J (Pro, 2026-10-11, unite a `main` il 2026-10-15).** Prima funzione Pro oltre ai banner. Tre
  fasi concordate: (1) dati, (2) visualizzazione, (3) registrazione per lettera. **Fatte la 1 e la 2; la 3 NO**
  (chiede una migrazione di `collection_items`, backup v5, regole del Quick add; per le Regular basta `variety`,
  già nella chiave). Principi decisi: **i totali (barre, Home, "N coins") NON cambiano** (la lettera sarà un
  dettaglio sopra il "posseduto", come qualità/prezzo/data); **mai nascondere o cancellare ciò che l'utente ha
  registrato se perde il Pro**; solo Germania ma con struttura generica.
  - **Dato**: `assets/mint_letters.json` (75 KB) da `scripts/export-mint-letters.ps1`, FILE SEPARATO da
    `coins.json`/`regular_issues.json` perché sono dati Numista (piano B = togliere solo questo file; l'app lo
    tratta come opzionale, `MintLetters.load` → `EMPTY`). Circolanti da `numista_divisional.jsonl`
    (`per_zecca`, più il totale dell'anno quando la lettera è una sola) sommando i type che condividono un anno;
    commemorative dai `data/raw/numista/issues_<N#>.json` (la pipeline li somma in un numero), con i `numista_id`
    di `coins.json`. Chiave: circolanti `(paese, taglio, anno)`, commemorative `(numistaId, anno)`. Lo script
    CONTROLLA le somme per lettera contro `coins.json` e `MintLettersAssetTest` contro i totali del catalogo
    Regular: vanno rilanciati entrambi se cambiano i dataset. Non in Room (statico, nessun dato utente).
    Buchi noti: 2 € circolante 2007/2009/2012/2013/2015/2018 (nessun dato Numista), 1 €/10 cent/50 cent 2026
    (lettere senza numeri, non esportati), 2 commemorative 2026 senza N#, una riga "In Sets" senza lettera
    (20 cent 2019, 78.400 pezzi, ignorata, bucket `altro` non mostrato).
  - **Visualizzazione** (mockup approvato, variante C): nel pannello "by year" di un taglio con lettere, in Pro, una
    riga per anno e UNA COLONNA PER LETTERA con selettore Standard/BU/Proof in cima (`MintLetterMatrix`,
    `mintLetterTable()`, legenda "A Berlin · D Munich …"). **Numeri sempre a UNA cifra decimale** con
    `formatCompactMintage` ("960.0 M", "119.4 M", "85.0 k", "4.0 B"; scelta del proprietario: coerenza e più spazio
    tra le colonne; "125.37 M" diventa "125.4 M", il numero esatto sta nella card e nella tabella dei totali).
    **Il totale dell'anno è l'ULTIMA COLONNA**, in Medium, separata da un filetto verticale. Storia: la prima
    versione non lo aveva (il proprietario lo ha notato); poi una seconda riga sotto l'anno ("Total 600,000,000",
    "· 2 of 5 mints"), scartata dopo averla vista sul telefono ("stona": un elemento diverso dalla griglia);
    scelta l'ultima colonna sul mockup a 375 dp, scartata "subito dopo l'anno" (sembrava una lettera in più). È la
    somma delle zecche con il dato: i "—" accanto dicono quali mancano, per questo non c'è "N of 5".
    **Separazione tra le colonne** (variante C del mockup, dopo "ancora poco netta"): filetto verticale tra le
    zecche e tra queste e il totale (`MatrixLine`), colonna Total su un velo chiaro (`surface` al 50%, la tinta
    delle righe "parte" della Grecia); nessun filetto tra anno e prima zecca. Numeri a **11 sp** e anno a 38 dp:
    a 12 sp "800.0 M" toccava i filetti sul telefono (375 dp). Scartate: fondo alternato per colonna (affollato
    con i filetti orizzontali). **Il pannello si chiude trascinando solo da maniglia, titolo e sottotitolo**
    (`protectFromSheetDrag`, `keepScrollInside` in `ui/components/KeepScrollInside.kt`): prima ogni punto fuori
    dalla lista era una maniglia e la riga "Year" chiudeva tutto; provato con `adb` prima e dopo.
    **Nessuna evidenziazione della zecca più bassa**: il bronzo fu proposto nel mockup e scartato dal proprietario
    (colore nuovo per i dati). **Nessun segmento "Sets"** (i pezzi "In Sets" di Numista, bucket `altro`, 122 anni su
    191 per la Germania, proposto e scartato dal proprietario il 2026-10-11): la tabella resta Standard/BU/Proof.
  - **Perché tanti "—" (Standard 62 anni su 191, BU 123): non sono dati mancanti.** Controllato il 2026-10-11 con la
    lista "Vom Bundesministerium der Finanzen erteilte Aufträge zur Prägung von Euro-Umlaufmünzen" della Bundesbank
    (PDF, aggiornato all'08.12.2025, URL `bundesbank.de/resource/blob/599312/…/praegung-euro-umlaufmuenzen-data.pdf`;
    anno, lettera e taglio in milioni di pezzi, **ordini di coniazione, non tirature effettive**; testo leggibile
    inflando gli stream, nessun OCR): tutti i 62 anni senza Standard su Numista NON hanno nessun ordine (10 cent
    2005-2016, 50 cent 2005-2021, 1 euro dal 2006…: la Germania aveva scorte e coniò solo set da collezione), e i 9
    anni con meno di 5 lettere hanno ordini solo per quelle (1 euro 2003: solo A e J). Dove i due elenchi si
    sovrappongono (607 combinazioni anno/lettera/taglio) 483 sono IDENTICI, 74 entro il 5%, 50 differiscono di più
    (2019 e 2020 soprattutto, NON indagati). Il PDF NON è stato importato: non aggiunge nessun anno a Numista. Sotto
    Standard quegli anni hanno ora la moneta barrata (§ Moneta barrata per le non coniate). Il BU "—" è altro: Numista conta i BU dei
    set come "In Sets" (bucket `altro`, non mostrato), per questo la maggioranza manca. Lo script di estrazione
    non è nel repo (era uno strumento di verifica); rifarlo se serve: i filetti spessi a tutta larghezza (x≈77,
    w≈637) separano gli anni, le lettere A D F G J a x≈207 raggruppano gli ordini, i tagli sono otto colonne a
    x≈250…670, e un'etichetta ruotata con "(" nel blocco marca la 2 € commemorativa.
  - Nelle commemorative, "View by mint" sotto i tre numeri di MINTAGES
    (`CoinMintLettersEntry`) apre un pannello con una riga per lettera e il totale (colonna della lettera a
    larghezza fissa: con "  Città" in coda la città partiva dove finiva la lettera e non si allineava, 2026-10-13). **Senza Pro**: nella tabella by
    year una riga lilla "Go Pro to split by mint (A, D, F, G, J)" (`ProLockedRow`), nelle commemorative il
    pulsante lilla con lucchetto; il tocco apre `MintLettersProPrompt` ("Not now" / "Go Pro"). **Testi del blocco
    (2026-10-13)**: dove qualcosa è bloccato l'invito è un'azione ("Go Pro to unlock." nella nota di Impostazioni →
    Catalogs → German mints, "Go Pro to split by mint …" nella riga), non "Part of Pro": stesso verbo del
    pulsante "Go Pro"; "Become Pro" scartato (suona come un'iscrizione, è un acquisto una tantum) e niente "!".
    Invariati i dialog ("Part of Euro Coins Pro, with no ads.": il pulsante "Go Pro" è già lì) e le etichette
    del badge/TalkBack. **"Go Pro" portava alle
    Impostazioni** (`ProAccess.onGoPro` → `openSettings()`; dal 2026-12-26 apre il pannello `ProSheet`), non avvia l'acquisto. `LocalProAccess` e `LocalMintLetters` sono forniti da `MainActivity` (il `NavController` è stato
    sollevato lì). **Non verificato sul telefono.**
  - **Bug trovato e corretto di passaggio** in `export-regular-issues.ps1`: Germania 20 cent 2007 Standard
    mostrava 200.000 invece di 108.900.000 ("Doppione… tenuta la prima": due type Numista per lo stesso anno,
    lato comune vecchio e nuovo). Ora le righe con lo stesso (anno, qualità) si SOMMANO. Era l'unico caso.
  - **FASE 3 — registrare la lettera in collezione: FATTA (2026-10-12, unita a
    `main` il 2026-10-15).** Passi 1-5 fatti e provati sul telefono, tema chiaro compreso e backup/ripristino su Drive vero
    (vedi sotto); **non provato**: il backup v5 dalla build di RELEASE (R8) installata. **Passi 2-5 (2026-10-12)**: riga **Mint** (`MintStrip`,
    chip a peso: "No mint" 2,2 e le lettere 1, non scorrevole, la J usciva di lato) nei pannelli delle commemorative
    (sotto il sottotitolo) e delle Regular (sotto la striscia degli anni); bozza per (zecca, finitura) / (anno,
    varietà, zecca, finitura); si apre sulla zecca che ha qualcosa; puntino sul chip dove c'è una finitura in bozza.
    **Con Pro** il pannello vede e salva TUTTE le voci (`editableMints = null`); **senza Pro** vede solo "No mint",
    le lettere sono bloccate (lucchetto "Mint 🔒 Pro", tocco = invito "Record the mint") e il salvataggio le lascia
    intatte (verificato sul telefono: salvare un BU semplice senza Pro non cancella "Standard · D"). **Nessuna
    preselezione** (dal 2026-10-13; prima ce n'era una "morbida" di "Standard" senza zecca, che spariva se si
    spuntava qualcosa in una lettera per non salvare il doppione "Standard" + "Standard · D"). Rimozione: il "Remove" del pannello toglie ciò che il pannello vede, la
    conferma del Quick add toglie TUTTO (`onRemoveAll`); i testi nominano le zecche ("This removes BU and Standard
    (D) for …", "… Mint D is included."). Card COLLECTION dei dettagli: una riga per finitura e zecca ("Standard · D")
    e i cinque cerchi A D F G J con "1 of 5 mints" (`MintLetterBadges`; solo con Pro o dove c'è già una lettera: un
    Pro scaduto non nasconde i dati). **I cerchi sono SOLO informativi, nessun filtro per zecca e nessun tocco** (decisione del 2026-10-15, dopo due prove scartate dal proprietario). Provati e tolti: (1) il tocco su una lettera che apriva il pannello su quella zecca (e41a487, revert d55660f): duplicava "Edit collection"; (2) il filtro per zecca come i chip degli anni (769fbc9, revert 510f224): per un anno una moneta ha al massimo 15 righe (3 finiture per 5 zecche, circa 750 dp, il caso del collezionista che ha tutto), tipicamente 1-5, e il filtro aggiungeva una modalità (cerchi pieni, vuoti e scelti, messaggio vuoto) per un problema che quasi nessuno ha. I chip degli anni servivano per 30 righe. **Non riproporre** senza un caso reale di card troppo lunga. Lezione: se il proprietario chiede un comportamento esplicito la raccomandazione alternativa va detta ma non sostituita senza il suo via libera. **Testo della card Pro** (2026-10-12): "No ads · German mints" (era "Remove
    all ads"; una riga, accanto alla pillola del prezzo: da controllare che non si tronchi con il font ingrandito).
    **Interruttore "German mints"** (Impostazioni → Catalogs → card "German mints", "Show mints", acceso di
    default, `UserSettings.showMints`, `LocalShowMints`; spostato da "Collection" il 2026-10-12: nasconde una parte
    dei cataloghi come "Hide microstates", non è un comportamento come Quick add; "Collection" resta col solo Quick
    add, e la riga di Catalogs nelle Impostazioni nomina "German mints hidden" solo se nascoste): è un'**opzione del Pro**, senza
    Pro è attenuata e non si tocca, mostra "acceso" (valore effettivo) e la funzione si vede sempre, bloccata e con
    gli inviti; il valore salvato torna a valere col Pro. Spento (con Pro) nasconde la FUNZIONE (riga Mint, cerchi,
    "View by mint", tabella a zecche affiancate, inviti al Pro), MAI i dati: le voci con zecca restano, il pannello
    vede solo "No mint" e le salva intatte, e nella card COLLECTION si leggono con la loro lettera. **Build di release (R8)**
    costruita il 2026-10-12: le classi `@Serializable` nuove (`BackupItem`, `RegularBackupItem`, `MintLettersJson`…)
    sono tenute e non rinominate (`mapping.txt`/`seeds.txt`); non installata sul telefono. **Backup verificato
    sul telefono con Drive vero (2026-10-12, build debug)**: con "Standard · D" registrata, "Back up now" scrive
    `schemaVersion` 5 con `"mint":"D"` (94 + 205 voci, stato "Up to date"; la copia locale è
    `files/backup_snapshot.json`, leggibile con `run-as`), il dialog "Restore" dice 94 commemorative + 191 Regular
    ("up to date"), "Replace" ripristina 299 voci e la zecca D sopravvive; tolta la voce e rifatto il backup, il file
    torna a `schemaVersion` 4, nessuna zecca, 93 + 205 voci (Drive di nuovo "pulito"). **Tema chiaro verificato**:
    riga Mint (chip lilla selezionato, puntino), cerchi A D F G J nella card COLLECTION, "View by mint" e tabella a
    zecche affiancate (filetti e velo sul totale leggibili), interruttore "German mints". **Interruttore spento**
    (provato): niente riga Mint né pulsante né cerchi, la voce "Standard · D" resta elencata nella card, e un Save
    senza modifiche non la tocca. **Card Pro in Free**: "No ads · German mints" sta su una riga con la pillola
    "2,99 €". Nei test su telefono: in Free il layout delle Impostazioni cambia (la card Pro è più alta), le
    coordinate vanno prese dal dump di uiautomator e non a memoria.
    **Passo 1 (2026-10-11)**: `mint` nelle due
    entity e nella chiave (`NO_MINT = ""`, `MintFinish`), `MIGRATION_10_11` (SQL in `CollectionMigration.kt`),
    pianificatori puri `planCommemorativeSave`/`planRegularSave` (`CollectionSave.kt`, con `editableMints`: le zecche
    che il pannello può cambiare; i ViewModel passano `{NO_MINT}`, quindi i pannelli di oggi non toccano le voci con
    zecca), `mintLettersFor(paese)`, Quick add (la zecca è un dettaglio), backup v5 scritta SOLO con almeno una zecca
    (`BackupFile.versionFor`), chiavi di `BackupStatus` con la zecca. **Verificato**: `CollectionMigrationTest`
    confronta lo SQL con quello generato da Room; sul telefono, installando sopra la v10 popolata: `user_version`
    11, `integrity_check` ok, 93 + 204 voci, tutte con `mint = ''`, Home 93/613 e 194/328 invariate; la copia di
    `purchasedOn`/prezzi/`addedAt` provata anche su una copia del database con date e prezzi messi a mano (sulle
    voci vere sono tutte vuote) con `sqlite-jdbc` dalla cache Gradle. **Lacune volute del passo 1**: i pannelli
    non hanno ancora la riga Mint; "Remove" e la conferma del Quick add passano da `onSaveCollection(…, vuoto)` con
    scope `{NO_MINT}`, quindi con voci con zecca NON le toglierebbero (da rivedere al passo 4); le card COLLECTION dei
    dettagli mostrano la prima voce per qualità. Nessuna voce con zecca esiste finché non c'è la UI.
    **Decisioni** (mockup approvato dal proprietario): nei pannelli di collezione una riga
    "Mint" con i chip **"No mint"** (sempre presente, PRIMO e predefinito, nome parallelo a "No year"; "None" scartato:
    ambiguo in una riga di lettere) e A D F G J; puntino verde sulle lettere con qualcosa in bozza. Nelle Regular la
    riga sta SOTTO la striscia degli anni ed è sempre visibile (spenta finché non c'è un anno, dal 2026-12-31: farla comparire
    solo dopo un tocco sull'anno cambierebbe l'altezza del pannello e nasconderebbe la funzione). **Ogni zecca è una
    moneta**: prezzo e data per (zecca, finitura). **Il tocco rapido resta "No mint"** (la voce semplice). I totali
    NON cambiano (una moneta posseduta conta una volta). **Senza Pro** le lettere già registrate restano visibili e
    nella scheda di dettaglio i cinque cerchi A D F G J (pieni = posseduta, "3 of 5 mints") restano; aggiungere o
    cambiare una lettera apre l'invito al Pro. La riga Mint compare solo per i paesi con lettere (`mintLettersFor`,
    oggi la Germania), anche senza dati di tirature.
  - **Modello e migrazione 10 → 11.** `mint: String = ""` NELLA CHIAVE di entrambe le tabelle (`""` = "No mint", poi
    "A".."J"): `collection_items` PK (coinKey, quality, mint); `regular_collection_items` PK (seriesKey, taglio, anno,
    quality, variety, mint). Riuso di `variety` scartato (mescola due concetti, backup ambiguo). Una sola
    `MIGRATION_10_11` che RICOSTRUISCE le due tabelle come la 8 → 9 (CREATE `_new` con la PK nuova, INSERT … SELECT con
    `mint = ''`, DROP, RENAME): SQLite non cambia una chiave con ALTER. **Attenzione**: la 8 → 9 non copiava
    `purchasedOn` (arrivato dopo con la 9 → 10), la 10 → 11 DEVE copiarlo, insieme a `priceCents` e `addedAt`. Il SQL
    deve coincidere con quello generato da Room (`build/generated/ksp/.../CoinDatabase_Impl.kt`): se differisce l'app
    non parte per NESSUNO. Verifica come le altre: installare la build sopra la v10 popolata sul telefono (copia del
    database sul PC prima), controllare i conteggi (stesse righe, tutte con `mint = ''`) e `PRAGMA integrity_check`.
    **Non si torna indietro**: con il database a v11 una build v10 non parte (Room non scende di versione) senza
    rimettere il file del database dalla copia.
  - **Codice da toccare.** `CollectionItem`/`RegularCollectionItem`/`RegularCollectionEntry` (campo `mint`),
    `CoinRepository.saveCollection` (da `Map<CoinQuality, FinishEntry>` a una mappa su (zecca, finitura), `existing`
    per (zecca, qualità)) e `RegularIssueRepository.saveCollection` (la chiave diventa anno+varietà+zecca+qualità,
    `addedAt` conservato per quella chiave), `QuickAdd.kt` (la voce semplice richiede ANCHE `mint == ""`: una voce con
    zecca è `CONFIRM_REMOVE`, e `commemorativeRemovalMessage`/`regularRemovalMessage` nominano le lettere),
    `BackupFile`/`BackupStatus` (`mint` nelle chiavi di confronto), `CollectionSheet`/`RegularCollectionSheet` (bozza su
    (zecca, anno, varietà, finitura) e riga Mint), card COLLECTION dei due dettagli (riga per finitura con zecca,
    cerchi A D F G J), `joinQualities` (con più zecche le qualità si ripetono: distinte), e i punti che raggruppano per
    moneta (`regularProgress`, barre, `ownsAnyQuality`): vanno solo VERIFICATI con un test, devono già contare una volta.
  - **Backup.** `mint` default `""` in `BackupItem` e `RegularBackupItem`; i file v1-v4 si leggono con zecca vuota.
    **Versione 5 scritta SOLO se almeno una voce ha una zecca**, altrimenti si continua a scrivere la 4: chi non usa le
    lettere non obbliga un secondo telefono ad aggiornare per ripristinare (un v5 si rifiuta come "più nuovo", come
    per v3 e v4). `BackupStatus`: le chiavi di confronto includono la zecca (le istantanee vecchie hanno `""`, quindi
    nessuna modifica spuria dopo l'aggiornamento).
  - **Free dopo un Pro scaduto: attenzione al salvataggio.** `replaceForCoin`/`replaceForDenomination` SOSTITUISCONO
    tutte le voci della moneta: se il pannello senza Pro edita solo le voci "No mint" e salva, cancellerebbe le voci con
    zecca. Quindi: senza Pro la bozza parte con TUTTE le voci (quelle con zecca in sola lettura, intatte) e il
    salvataggio le riscrive identiche; "Remove" nel pannello toglie solo le voci "No mint". Da coprire con un test.
  - **Ordine di lavoro**: (1) modello, migrazione, DAO e repository con test sulla logica pura (Quick add, backup
    v4/v5 e ordine di versione, chiavi di `BackupStatus`, conteggi); (2) pannello commemorative; (3) pannello Regular;
    (4) card di dettaglio e messaggi; (5) Pro/Free; (6) prova sul telefono sopra la v10 popolata, ripristino di un
    backup v4 e v5 (il parsing; Drive vero non è provabile qui), reset. Prima di pubblicare: nuovo .aab con
    `versionCode` più alto e card Pro aggiornata.
- **`ProBilling`**: Play è l'unica fonte di verità, in locale c'è una copia (SharedPreferences `pro`,
  `is_pro`) perché un utente Pro offline non deve rivedere gli annunci. Riallineamento a ogni ritorno in
  primo piano (`MainActivity`, `repeatOnLifecycle(STARTED)`) e dal pulsante Restore. **Una verifica
  fallita non toglie il Pro** (`resolveCachedPro`: solo un esito certo di "nessun acquisto", cioè un
  rimborso, lo toglie); un pagamento in sospeso non sblocca niente; gli acquisti completati si
  confermano (`acknowledgePurchase`: senza, Play rimborsa dopo 3 giorni). **Nessuna verifica lato
  server delle ricevute**: per un acquisto che toglie un banner è un rischio accettato; da rivedere se
  il Pro sbloccasse funzioni a pagamento. Debug: la chiave `debug_pro` in `shared_prefs/pro.xml` simula
  il Pro (solo `BuildConfig.DEBUG`, sparisce in release). **Interruttore "Simulate Pro"** (2026-10-08, mockup A): nelle
  Impostazioni delle build di sviluppo, sezione "Developer" con etichetta "DEBUG ONLY" e bordo tratteggiato, prima di
  Danger zone (`DeveloperSection`, `ProBilling.setDebugProSimulated`): toglie banner e annuncio a tutto schermo e fa
  diventare "Euro Coins Pro" la card Pro subito, senza `adb` né riavvio. Serve a vedere l'app con e senza pubblicità.
  Nella release non esiste (`BuildConfig.DEBUG` falso, R8 toglie il ramo). Per vedere gli annunci della VERSIONE DI
  PLAY senza rischio, registrare il telefono come dispositivo di test in AdMob (Impostazioni → Dispositivi di test, ID
  dal log: `Use RequestConfiguration.Builder().setTestDeviceIds(...)`): mai cliccare gli annunci veri.
  **Provato sul telefono (release)**: connessione a Play, "Restore purchase" ("No purchase found…") e
  tocco su Go Pro senza prodotto in Play (messaggio d'uso, nessun crash). **NON provato: l'acquisto
  vero** (serve l'app in Play Console con il prodotto attivo e un tester di licenza), il rimborso, il
  pagamento in sospeso.
- **`AdsConsent`** (UMP): il messaggio di consenso e i testi si configurano nella console AdMob
  (Privacy e messaggi → GDPR; senza non compare nessun modulo). `MobileAds.initialize` parte SOLO
  dopo `canRequestAds` (l'SDK raccoglie dati da quando parte). "Ad privacy" nelle Impostazioni
  compare solo dove UMP lo richiede (UE/Regno Unito). **Un utente Pro non passa dal consenso.** Provato
  sul telefono (in Italia) con il messaggio di test di Google: il modulo compare, rifiutando non
  compare nessun annuncio, con il consenso arrivano gli annunci. Così deve essere: chi rifiuta non vede
  pubblicità (non è un difetto).
- **Banner** (`ui/components/AdBanner.kt`): adattivo ancorato, SOLO nella Home, nel `bottomBar` dello
  Scaffold (le due schede si dividono lo spazio che resta: con il banner entrano ancora per intero sul
  telefono dell'utente). Spazio riservato mentre carica (le schede non saltano quando arriva), altezza 0
  se non c'è nessun annuncio, nuovo tentativo dopo 15 s, poi 30, poi 60 (`bannerRetryDelayMs`). **La vista vive FUORI dalla
  composizione** (`BannerAd` in `data/pro/`, tenuta da `Monetization`, con un `MutableContextWrapper` che punta
  all'Activity solo mentre la Home è agganciata): prima la `AdView` nasceva a ogni ingresso nella Home e ogni
  ritorno rifaceva la richiesta, quindi "ogni tanto solo lo spazio" per qualche secondo (misurato nei log
  dell'SDK: 3 ritorni = 3 richieste; ora 0). Una nuova richiesta parte solo se l'annuncio ha più di 2 minuti o
  l'ultimo tentativo è fallito. Scartato negli elenchi e nei dettagli: dove si
  consulta e si registra, e collide con la barra flottante di ricerca/filtri.
  `getCurrentOrientationAnchoredAdaptiveBannerAdSize` è deprecata in favore di
  `getLargeAnchoredAdaptiveBannerAdSize` (più alta, ~40 dp in più alla Home): se sparisse dall'SDK, passare
  a quella e rivedere l'altezza delle schede.
- **Annuncio a tutto schermo** (`InterstitialAds`): ogni **6 monete guardate E almeno 30 secondi**
  dall'ultimo annuncio, `isInterstitialDue`, costanti `INTERSTITIAL_EVERY_COINS`/`INTERSTITIAL_MIN_GAP_MS`.
  **Riscritto il 2026-10-08** (prima 10 monete e 3 minuti, solo all'uscita dal dettaglio, tutto in memoria):
  l'utente lo vedeva "molto di rado e dopo più di 10 monete". Tre cause, tutte corrette: (1) compariva SOLO uscendo
  dal dettaglio, ma il dettaglio a pagine serve proprio a sfogliare senza uscire, quindi chi guardava 30 monete di
  fila lo vedeva una volta sola, all'uscita; (2) contatore e orologio ripartivano a ogni avvio dell'app e i 3
  minuti si contavano dall'apertura: una sessione sotto i 3 minuti non lo vedeva mai (ora salvati in
  SharedPreferences `interstitial`, `coins_since_last` e `last_shown_at` con l'orologio di sistema; alla prima
  installazione l'orologio parte da ora; orario del telefono portato indietro = si riparte da zero,
  `elapsedSince`); (3) se l'annuncio non era pronto saltava il turno senza ritentare il caricamento a dovere
  (ora ritenta alla moneta successiva, non più spesso di ogni 30 s, e scarta quelli scaduti dopo 55 minuti,
  Google li invalida a un'ora). **6 monete e non 10 perché una serie Regular Issues ne ha 8** (scelta
  dell'utente: con 10 chi guarda una serie sola non lo vedrebbe mai; `InterstitialPolicyTest` lo fissa). Si conta
  ogni moneta guardata (si entra nel dettaglio, si scorre a una pagina nuova), NON i tocchi: spuntare una casella
  o salvare non lo avvicina. **Compare in due punti**: uscendo dal dettaglio (un unico
  `OnDestinationChangedListener` in `EuroCoinsNavHost`: copre freccia e gesto indietro) e SFOGLIANDO, SUBITO appena una
  pagina si assesta (`showWhenSettled`; scelta del proprietario del 2026-10-08: la prima versione aspettava 1,5 s di
  pagina ferma, ma ogni scorrimento successivo annullava l'attesa e chi sfogliava di continuo, 23 monete di fila, lo
  vedeva solo quando si fermava; rischio noto: l'annuncio può comparire mentre inizia lo scorrimento successivo e un
  tocco può finirci sopra, cosa che le policy di Google non gradiscono, da tenere d'occhio). Mai mentre si scrive o si
  registra, mai all'apertura, mai
  se l'app non è in primo piano. Si precarica a metà strada; se non è pronto non compare (nessuna attesa).
  **Pausa portata da 90 a 30 secondi il 2026-10-08** (scelta del proprietario): a ~4 s a moneta le 6 monete sono
  pronte dopo ~24 s e comandava la pausa, quindi l'annuncio compariva dopo ~23 monete, non ogni 6 (misurato dai
  log dell'SDK: partito esattamente 90 s dopo l'azzeramento di prova). Con 30 s parte ogni ~7-8 monete a quel
  ritmo; ancora un freno contro due annunci ravvicinati. Altre pause valutate: 20 s (più fastidioso), 60 s (rado),
  nessuna (sconsigliato). Il contatore perde al massimo una moneta con scorrimenti simulati molto veloci (10 su 11).
  Scelta del proprietario ("dopo un certo numero di tocchi o di monete aperte"); le soglie vanno ritoccate
  guardando il feedback reale. Verificato sul telefono con gli ID di test: dopo la pausa e 6 monete sfogliate
  l'annuncio compare da solo, senza uscire dal dettaglio, e contatore e orario si azzerano. Non provato con
  gli ID veri (riempimento basso finché l'app non è pubblicata e collegata allo store in AdMob).
- **AdMob: app e unità create il 2026-10-07** (app "Euro Coins", Android, "non ancora pubblicata"; stato "Richiede revisione" normale finché non è collegata allo store). Gli ID veri sono già in `local.properties` della cartella principale (non versionato); sono identificativi pubblici, finiscono comunque nell'app. **Dopo la pubblicazione su Play**: in AdMob collegare l'app alla scheda dello store, così parte la revisione per gli annunci veri (di solito un paio di giorni; fino ad allora gli annunci veri sono limitati). Primo .aab con gli ID veri: `~/EuroCoins-release/euro-coins-1.0-vc1.aab` (versionCode 1, firmato con la chiave di upload, nessun ID di test dentro).
- **ID AdMob**: `local.properties` (non versionato) `admob.appId`, `admob.bannerUnitId`,
  `admob.interstitialUnitId`. **Debug usa SEMPRE gli ID di test pubblici di Google** (mai impressioni
  né clic veri durante lo sviluppo: rischio di sospensione dell'account AdMob); la release usa quelli
  veri se ci sono, altrimenti quelli di test. `bundleRelease` FALLISCE senza ID veri
  (`checkAdmobIds`), salvo `-PallowTestAds`: **dal 2026-10-08 il flag FORZA gli ID di test anche se local.properties ha quelli veri**
  (prima saltava solo il controllo e, con gli ID veri presenti, la release usava i veri: un .aab "di prova" avrebbe avuto annunci
  veri). Serve al test chiuso: un clic di un tester su un annuncio vero conta come traffico non valido per il TUO account AdMob.
  Un .aab con gli annunci di test non va pubblicato in produzione. **Mai cliccare sugli annunci veri dal proprio telefono.** Il manifest ha l'ID app
  (`com.google.android.gms.ads.APPLICATION_ID`, obbligatorio: senza l'SDK manda in crash l'app).
- **Card nelle Impostazioni** (`ProSection`/`ProCard`, dopo due giri di mockup, 2026-10-08; superata dalla scheda con pannello del 2026-12-26): sotto il backup,
  "Go Pro" / "Remove all ads", a destra un **pulsante pieno verdigris a pillola col prezzo di Play, nella
  valuta dell'utente** ("Remove ads" se il prodotto non si carica): è l'unico invito a pagare e SOLO lui avvia
  l'acquisto (prima la riga intera, con una freccia `>` che prometteva una navigazione e non un pagamento).
  Sotto un filetto e DUE METÀ uguali con le scritte centrate, separate da un filetto verticale corto da 18 dp: "Restore Pro" e "Ad privacy" (solo UE/UK; fuori,
  Restore occupa tutta la larghezza), testo verdigris. Provati e scartati come piede: scritte agli estremi (a sinistra/destra, "non allineate e amalgamate": due cose a caso), centrate con un punto, sull'asse del testo senza filetto. Testi accorciati: "Restore purchase"
  non diceva cosa si recupera, "Ad privacy choices" era gergo legale; scartato "Manage ad consent", troppo
  lungo. Prima erano due `TextButton` liberi sul fondo che "sembravano messi a caso": la prima versione del piede era già a
  due metà ma con filetto a tutta altezza (48 dp), poi alleggerita. Scartate: B pulsante a tutta
  larghezza o a misura di testo sotto il titolo (centrato, allineato al testo, a destra: "non mi piace
  nessuna"), C azioni nella riga sotto il testo, card a righe con icona e freccia, due pulsanti a contorno.
  L'esito di un ripristino o acquisto è una riga di testo sotto la card. Verificato sul telefono (tema scuro, UE; pillola con padding 22×10 dp, resa più larga su richiesta); non il
  tema chiaro né il font ingrandito. Con il Pro attivo la card diventa "Euro
  Coins Pro" / "No ads. Thank you!", bordo 2 dp e cerchio verdigris, spunta a destra, e sparisce la riga
  dei pulsanti. L'icona è sempre `WorkspacePremium` (non una corona). Regola del proprietario per questi
  testi: corti, una riga, niente a capo.
- **Privacy**: gli annunci aggiungono al manifest `AD_ID`, `ACCESS_ADSERVICES_*`, `WAKE_LOCK`, più
  `com.android.vending.BILLING`. La **scheda Data safety** di Play Console e la **privacy policy** vanno
  scritte di conseguenza (identificatore pubblicitario, dati di utilizzo e del dispositivo raccolti da
  AdMob, acquisti): non è lavoro di questo repo.

## Rilascio

Costruire e pubblicare su Google Play. Stato al 2026-10-06. **Il lint NON è stato eseguito**
(`lint-gradle` non è in cache offline): `lintVital*` si salta con `-x`. Non dire di averlo fatto.

- **Versione**: `versionCode = 5`, `versionName = "1.0"` in `app/build.gradle.kts` (5 dal 2026-12-27; 4 dal 2026-11-29, pulizia del codice; 3 dal 2026-11-02; il 2 dal 2026-10-08: il telefono di prova ha
  l'app con `versionCode` 2, e Android RIFIUTA di installare sopra una versione più bassa — `INSTALL_FAILED_VERSION_DOWNGRADE` — mentre
  disinstallare cancellerebbe la collezione; quindi `main` non deve scendere sotto il numero installato sul telefono). Ogni pacchetto
  caricato su Play deve avere un `versionCode` PIÙ ALTO del precedente (il test interno ha il 1; il pacchetto del test chiuso è il 2, conservato nel tag locale `archive/closed-test-vc2`; la prova da Play è il 3; il 4 (`euro-coins-1.0-vc4.aab`, pulizia del codice) è nel test interno dal 2026-11-29 ed è sul telefono del proprietario, installato da Play). **Il telefono ora ha l'app da Play, firmata da Google: una build locale (debug o release firmata a mano) NON si installa sopra** (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`, e disinstallare cancella la collezione) e `run-as` non funziona (app non debuggable, niente copia del database): le prove sul telefono passano da un nuovo .aab caricato nel test interno.
- **R8** (`optimization { enable = true }` + `proguardFiles("proguard-rules.pro")`): codice, risorse e
  offuscamento. Le regole dell'app (`app/proguard-rules.pro`) tengono i serializzatori
  `kotlinx.serialization` delle classi `@Serializable` (`CoinJson`, `RegularIssueJson`, `BackupFile`, i blob
  JSON di Room come `RegularIssueImage`), i nomi delle costanti degli enum salvati per nome (`CoinQuality`,
  `ThemeMode`…), Room, e i `-dontwarn` attesi di OkHttp; le altre librerie (Billing, Ads, UMP, Credential
  Manager, Coil, Haze, Compose) portano le loro. **Il rischio vero è che R8 rompa in silenzio il parsing JSON o
  Room**: dopo ogni modifica delle regole o delle dipendenze si prova una release sul telefono (sotto).
  Il `mapping.txt` (~76 MB, comprende tutte le librerie) viaggia dentro l'.aab
  (`BUNDLE-METADATA/…/proguard.map`) e Play lo usa per decodificare gli stack trace. Nessun avviso di R8
  nell'ultima build.
- **Chiave di upload**: `C:\Users\mik16\EuroCoinsKeys\euro-coins-upload.jks` (PKCS12, RSA 4096, alias
  `euro-coins-upload`, valida fino al 2054), con `keystore.properties` accanto (percorso e password,
  generate casualmente). **Fuori dal repo e ignorati da git** (`*.jks` e `keystore.properties` in
  `.gitignore`); `app/build.gradle.kts` legge `keystore.properties` dalla radice del progetto: in un
  worktree o in un altro clone va copiato lì (il percorso del `.jks` è assoluto, il file si copia tale e
  quale). **Fare subito un backup sicuro del `.jks` e del suo `keystore.properties`** (gestore di password,
  non il repo): perderli vuol dire non poter più firmare gli aggiornamenti con la stessa chiave. Con Play
  App Signing (obbligatorio per i nuovi .aab) la perdita della chiave di UPLOAD si risolve con un reset
  chiesto a Play, ma la chiave di FIRMA vera la tiene Google. Per rigenerarla: `keytool -genkeypair -v
  -keystore <file>.jks -alias euro-coins-upload -keyalg RSA -keysize 4096 -validity 10000` (in PKCS12 la
  password della chiave è quella del keystore: `keyPassword` = `storePassword`).
- **Build del pacchetto per Play** (.aab firmato con la chiave di upload):

  ```bash
  export JAVA_HOME="C:\Program Files\Microsoft\jdk-25.0.5.103-hotspot"
  ./gradlew.bat :app:bundleRelease -x lintVitalRelease -x lintVitalAnalyzeRelease -x lintVitalReportRelease
  ```

  Esce in `app/build/outputs/bundle/release/app-release.aab` (~10 MB). Verificare la firma:
  `jarsigner -verify -certs app-release.aab` (deve nominare `CN=Euro Coins Upload`; l'avviso "invalid
  certificate chain" è normale, il certificato è autofirmato).
- **Cartella di lavoro nuova (worktree) = copiare `local.properties`** da `C:\Users\mik16\Github\euro-coins-app\local.properties`
  (`sdk.dir`, `google.webClientId`, ID AdMob; non è nel repo). Senza, la build non trova l'SDK o ha il login Google
  disabilitato ("Google sign-in isn't set up"): una build così NON va installata sul telefono del proprietario.
  Il worktree ha anche la sua cartella `build`: il primo build è lento. `keystore.properties` serve solo per
  l'.aab di Play (percorso della chiave di upload già dentro).
- **Prova sul telefono: MAI con la chiave di upload.** Il telefono ha l'app firmata con la chiave di
  DEBUG; una firma diversa non si installa sopra (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`) e l'unica via
  sarebbe disinstallare, che CANCELLA la collezione reale. **Non disinstallare mai l'app.** Per le prove si
  costruisce la release e la si firma a mano con la chiave di debug:

  ```bash
  ./gradlew.bat :app:assembleRelease -x lintVitalRelease -x lintVitalAnalyzeRelease -x lintVitalReportRelease
  BT="$LOCALAPPDATA/Android/Sdk/build-tools/36.0.0"
  "$BT/zipalign.exe" -f -p 4 app/build/outputs/apk/release/app-release.apk allineato.apk   # app-release-unsigned.apk senza keystore.properties
  "$BT/apksigner.bat" sign --ks ~/.android/debug.keystore --ks-pass pass:android --key-pass pass:android \
      --ks-key-alias androiddebugkey --out prova.apk allineato.apk
  adb -s 487e0cf2 install -r prova.apk
  ```

  Prima di installare, copia del database sul PC (`adb shell "run-as com.michele.eurocoins base64
  databases/coins.db" | tr -d '\r' | base64 -d`, anche `-wal`/`-shm`). Con `keystore.properties` presente
  `assembleRelease` firma già con la chiave di upload: l'`apksigner sign` sopra la RIFIRMA (sostituisce la
  firma). **Per esercitare il seeding da zero sotto R8 senza toccare la collezione** (è in tabelle
  separate): aggiungere un a-capo finale a `coins.json` e `regular_issues.json` in una build di prova (l'hash
  cambia, le tabelle del catalogo si ripopolano), poi `git checkout` degli asset. **Il telefono è
  condiviso con altre sessioni**: se un'altra build è stata installata nel frattempo la schermata è quella
  sbagliata (controllare `dumpsys package com.michele.eurocoins | grep lastUpdateTime`). Lo schermo si
  blocca da solo dopo poco: da script non si sblocca, ma il timeout si allunga (§ Verifica su emulatore e telefono, "Timeout dello schermo").
- **Verificato sul telefono con la release ottimizzata (R8, ID di test)**: avvio, seeding di
  `coins.json` e `regular_issues.json` (584 monete, 328 righe Regular, hash cambiato), collezione intatta
  (2 commemorative, 4 Regular), Home con banner, Countries, elenco di un paese con le foto di Coil, dettaglio
  a pagine con tirature e dati Numista, Impostazioni con la card Pro, Restore purchase, Go Pro senza
  prodotto, modulo di consenso UMP, serie e dettaglio di un taglio Regular (Andorra: tirature, zecche, dati Numista,
card COLLECTION con gli anni, pannello di collezione aperto e annullato), annuncio a tutto schermo (dopo 10
monete guardate e 3 minuti, uscendo dal dettaglio: compare, si chiude con la X, si torna alla lista).
- **`allowBackup="false"`** (scelta del proprietario, raccomandata): senza, Android ripristinerebbe da solo
  su un telefono nuovo il database, l'istantanea `backup_snapshot.json` e le preferenze, incoerenti con il
  catalogo seminato e con il backup su Drive (che resta l'unica via di ripristino: si accede con Google e si
  usa Restore). Costo: tema e scheda iniziale non tornano da soli su un telefono nuovo; niente
  trasferimento da telefono a telefono dei dati dell'app.
- **Controlli finali fatti**: `debuggable` assente nel manifest unito della release (falso); nome app "Euro
  Coins" e icona adattiva con monocromatica (`mipmap-anydpi-v26`, minSdk 26 quindi nessun PNG di ripiego);
  nessun `Log.*` né `println` nel codice; permessi del manifest unito: INTERNET, BILLING, AD_ID,
  ACCESS_ADSERVICES_*, WAKE_LOCK, ACCESS_NETWORK_STATE, USE_BIOMETRIC/FINGERPRINT (queste ultime dalle
  librerie Google, da riportare nella Data safety).

### Checklist OAuth / Google Sign-In in produzione (non fattibile da codice)

Il client OAuth **Android** della Google Cloud Console è legato a package + SHA-1 della chiave di
firma. Con Play App Signing l'app installata dallo store è firmata con la chiave di Google, non con
quella di upload né con quella di debug:

1. Play Console → l'app → Test e rilascio → **Integrità dell'app** (App integrity) → "Firma delle app":
   copiare lo **SHA-1 del certificato di firma** (e anche quello del certificato di upload).
2. Google Cloud Console → API e servizi → Credenziali → il client OAuth **Android** `com.michele.eurocoins`:
   aggiungere (o creare un secondo client Android con) lo SHA-1 della chiave di firma di Play. Lo SHA-1
   della chiave di DEBUG di questa macchina è `84:FF:C7:96:40:B6:51:AC:10:64:4A:08:EC:CA:EE:03:22:7E:02:81`
   (serve alle build locali: verificare che ci sia già nel client, il login in debug funziona oggi).
3. **Schermata di consenso OAuth** → portarla da "Test" a **"In produzione"**: in test i token scadono
   dopo 7 giorni e può accedere solo chi è tra gli utenti di test. Lo scope `drive.appdata` è
   "non sensibile": di solito non richiede la verifica di Google, ma va controllato in console.
4. Provare il login e il backup da una build installata da Play (test interno), non da quella locale.

**Stato della checklist (2026-10-08): passi 1-3 FATTI, il 4 NO.** Progetto Google Cloud **"Euro App"** (Google Auth Platform):
- **Passo 1-2**: SHA-1 del certificato di FIRMA di Play `83:55:2F:28:6B:D1:26:06:F8:E0:68:97:BD:51:19:5C:75:EF:F0:4A` (la si trova in Play Console
  → Protetto con Play → "Proteggi la chiave di firma dell'app" → "Gestisci la firma dell'app di Google Play"; la voce "Integrità dell'app" è stata spostata
  lì e non contiene più la firma). Registrata in un **secondo client OAuth Android** (un client Android ammette UN solo SHA-1, quindi non si modifica
  quello esistente): pacchetto `com.michele.eurocoins`. Il client Android originale (SHA-1 di debug) e quello "Applicazione web" (`google.webClientId`)
  NON vanno toccati. La SHA-1 della chiave di CARICAMENTO è `0C:61:5E:9F:C2:77:70:4D:C6:BB:1D:97:E1:7B:50:17:1F:45:05:04` e non serve. Un client nuovo può
  impiegare **alcune ore** per attivarsi.
- **Passo 3**: schermata di consenso **In produzione** (era "Test": solo utenti di prova elencati e accesso che scade dopo 7 giorni). Per poter premere
  "Pubblica app" non bastavano nome app e email: **Google ha richiesto anche "Home page" e "Link alle norme sulla privacy"** (senza asterisco ma
  necessari, finché mancavano il pulsante restava grigio con il messaggio "completa la configurazione nella pagina Branding") e il dominio
  `mmorelli1656.github.io` tra i **Domini autorizzati**. Entrambi i link puntano a `https://mmorelli1656.github.io/euro-coins-app/privacy/` (la radice del
  sito dà 404: non esiste una vera home page). Nome mostrato "Euro Coins", email di assistenza e di contatto `jacko1656@gmail.com`; nessun logo (un logo
  avvierebbe la verifica del marchio) e nessun termine di servizio. Il permesso `drive.appdata` è non sensibile: nessuna verifica di Google richiesta.
- **Passo 4 (da fare)**: provare login e backup da un'app installata da Play, dopo qualche ora dall'attivazione del client. Non verificato finora.
- Nota: `keytool` su questa macchina (lingua italiana) fallisce con `MissingFormatArgumentException`: aggiungere `-J-Duser.language=en`.

### Versione 5 nel test interno (2026-12-27)

- **Push e informativa**: `main` pushato (da46301) prima del caricamento, così l'informativa online non parlava più di pubblicità quando il
  .aab senza annunci è arrivato su Play.
- **Errori di Play Console al caricamento**: (1) la dichiarazione "ID pubblicità" era rimasta a "Sì" e bloccava la release: messa a "No",
  con "la mia app non contiene annunci"; (2) "25 dispositivi non più supportati" (18 auto, 6 tablet, 1 TV): `screenOrientation="portrait"`
  rende obbligatoria `android.hardware.screen.portrait`. Ignorato per il test interno, si corregge nel manifest della prossima versione;
  (3) i soliti simboli di debug del codice nativo, innocuo.
- **Sicurezza dei dati**: diceva "nessun dato raccolto". Per Google raccogliere vuol dire far uscire dati dal telefono, e la guida non
  chiarisce se il Drive dell'utente sia escluso: scelta la strada prudente. Dichiarati indirizzo email (funzioni dell'app, gestione
  dell'account) e altri contenuti generati dagli utenti (funzioni dell'app), facoltativi, non temporanei, non condivisi, cifrati in transito,
  eliminabili con le istruzioni dell'informativa. Nessun account creato nell'app; si entra con un account Google esistente.
- **Stato di commerciante**: Google lo chiede a tutti entro il 1 febbraio 2027 (answer/17594752). Lo dichiara il proprietario e si può cambiare;
  un commerciante con account personale ha indirizzo e telefono pubblici. Da rivedere prima di vendere il Pro al pubblico.
- **Passaggio dall'app locale a quella di Play**: backup su Drive riletto dalla finestra "Ripristina" ("La collezione è già uguale a questo
  backup"), CSV e apk di riserva in `EuroCoins-release\csv-backup-2026-12-27`, poi disinstallata con il sì del proprietario. Play ha dato prima la
  versione 4 e un minuto dopo l'aggiornamento alla 5: **controllare `versionCode` prima di ripristinare**, la 4 non legge un backup della 5.
- **Provato con la firma di Play**: percorso di benvenuto, accesso Google, ripristino (300 voci, stessi numeri in Home e Statistics), nuovo
  backup, Pro riconosciuto senza ricomprarlo, italiano e inglese; nessun crash. Non provati un acquisto nuovo e il backup automatico.

### Stato della pubblicazione (aggiornato il 2026-10-07)

**Fatto**
- Account sviluppatore Play (nome pubblico `mik1656`), app "Euro Coins" creata in Play Console con
  package `com.michele.eurocoins`, gratuita. Da verificare che sia stata creata come "App" e non come
  "Gioco" (i testi della Dashboard dicono "gioco"; la voce "Impostazioni dello store" si vede solo dopo
  le attività iniziali).
- **Test interno**: caricato `euro-coins-1.0-vc1.aab` (versione 1, 1.0), tester = lista "Io" (l'email
  del Play Store del telefono). Un solo avviso, innocuo: mancano i simboli di debug del codice nativo
  (si possono aggiungere più avanti per leggere meglio crash e ANR). Play App Signing accettato.
- **Prodotto Pro**: "Prodotti a pagamento singolo" → ID prodotto `euro_coins_pro` (verificato identico
  a `BuildConfig.PRO_PRODUCT_ID`), nome "Euro Coins Pro", opzione di acquisto `acquisto-pro` (tipo
  "Acquista", con "compatibilità con le versioni precedenti"), ATTIVO in 174 paesi. **Prezzo: 2,99 €**
  deciso dal proprietario, con i prezzi ritoccati a mano per paese perché Google aveva letto il 2,99
  come NETTO e aggiunto l'IVA (Italia 3,69 €): verificare in tabella che Italia e area euro mostrino
  il prezzo finale voluto. Il prezzo si cambia dopo senza ricreare il prodotto, vale per i nuovi acquisti.
- **Profilo pagamenti** completato (nome sull'estratto conto "EURO COINS APP"; dati fiscali e conto
  bancario inseriti dal proprietario, non passano da qui). **Registrato alla commissione di servizio del
  15%** (gruppo di account creato, nessun account associato). Questioni fiscali (partita IVA, imposte
  sugli incassi): il proprietario deve sentire un commercialista, l'assistente non può consigliare.
- **AdMob**: app e unità create, messaggio GDPR (UMP, Google CMP) **pubblicato** il 2026-10-07 con
  "Nega il consenso" in primo piano, link alla privacy policy, elenco predefinito di 198 partner e
  "aggiungi automaticamente le origini annuncio"; l'anteprima diceva "0 partners" ma l'elenco è
  quello predefinito. Il modulo può comparire nell'app fino a un'ora dopo.
- **Privacy policy** pubblicata (vedi sopra) e ID AdMob veri già nell'app (`euro-coins-1.0-vc1.aab`).

**Aggiornamento serale del 2026-10-07**
- Scheda dello store compilata (EN), icona, immagine in primo piano e screenshot caricati (file in
  `C:\Users\mik16\EuroCoins-release\store\`, 9:16 per i tablet in `tablet-9x16\`); categoria "Libri e
  consultazione" (l'app era stata creata come "Gioco" e il proprietario l'ha corretta in "App"); pubblico
  13+; classificazione contenuti, annunci, sicurezza dei dati, ID pubblicità e le altre dichiarazioni sono
  compilati e in "Modifiche non ancora inviate per la revisione" (si inviano solo dopo i passaggi del test chiuso).
- **BLOCCO ATTUALE: test chiuso.** L'account è personale e recente: servono 12 tester attivi per 14 giorni
  CONSECUTIVI prima di poter richiedere la produzione (se scendono sotto 12 il conto riparte). Il pulsante
  "Invia app per la revisione" resta grigio finché non si configura il canale "Test chiusi - Alpha" (paesi,
  tester, release; riusare l'.aab 1.0 da libreria). **Il proprietario non ha ancora i tester e ha
  sospeso questa parte** ("mi è passata la voglia"): non insistere, riprendere solo se lo chiede.
  Valutato AppHive (scambio di test tra sviluppatori, Google Group `apphive-testers@googlegroups.com`):
  probabilmente 16 app sempre le stesse da aprire ogni giorno per 14 giorni, da NON fare sul profilo
  principale (telefono personale con la collezione vera); non verificato. Servizi a pagamento: sconsigliati.
  Alternativa: persone conosciute e gruppi di collezionisti.
- Il codice dell'app NON è cambiato oggi dopo `euro-coins-1.0-vc1.aab` (versionCode 1): ogni nuovo .aab
  per Play deve avere versionCode > 1 (e `-PallowTestAds` NON va usato per quello da pubblicare).

**Da fare, in quest'ordine**
1. **Dichiarazioni dell'app** (Dashboard di Play Console): privacy policy (URL sopra), annunci = sì,
   accesso all'app = nessun login obbligatorio (il login Google è facoltativo, solo per il backup),
   classificazione dei contenuti (questionario), pubblico di destinazione = non bambini, e la **scheda
   Data safety** (identificatore pubblicitario e dati AdMob, acquisti, email per il login, nessuna
   analisi propria; coerente con la privacy policy).
2. **Prova del modulo di consenso sul telefono** con la release che ha gli ID veri (`rel4.apk` nello
   scratchpad della sessione, già costruita ma NON installata; la release `rel3` oggi sul telefono ha gli
   ID di test). Non cliccare mai sul banner con gli ID veri; meglio registrare il telefono come
   dispositivo di test in AdMob.
3. **Prova dell'acquisto vero** dal link del test interno, con il proprio account come tester di licenza.
4. **Test chiuso**: se l'account è personale e recente, 12 tester per 14 giorni prima della produzione.
5. Dopo la pubblicazione: collegare l'app alla scheda dello store in AdMob; checklist OAuth/SHA-1 di
   Play App Signing (§ Checklist OAuth sopra) e schermata di consenso OAuth in produzione.
6. Scheda dello store (testi EN/IT, icona 512, grafica 1024×500, schermate), `versionCode` più alto per
   ogni nuovo .aab.

### Cosa resta in Play Console (fuori da questo repo)

- Creare l'app, il prodotto in-app `euro_coins_pro` (non consumabile, prezzo) e attivarlo; aggiungere i
  tester di licenza per provare l'acquisto; collegare l'app all'ID app AdMob e creare le unità annuncio
  (banner e interstitial, poi i loro ID in `local.properties`); configurare il messaggio GDPR in AdMob
  (Privacy e messaggi) e `app-ads.txt` se c'è un sito.
- **Privacy policy: FATTA il 2026-10-07**, pubblicata con GitHub Pages (cartella `docs/` di `main`, sorgente `docs/privacy/index.html`, EN + IT) all'URL `https://mmorelli1656.github.io/euro-coins-app/privacy/`: è quello da incollare in Play Console. Contatto pubblico `jacko1656@gmail.com`, sviluppatore "mik1656". **Va aggiornata** (e la data in cima ritoccata) se l'app cambia: nuovi SDK, analisi dei crash, nuovi dati. Restano la scheda **Data safety** classificazione dei contenuti; categoria;
  materiali dello store (icona 512, grafica in primo piano, schermate).
- **Test chiuso**: con un account personale recente servono almeno 12 tester per 14 giorni prima di
  poter richiedere l'accesso alla produzione.
- Dati: le commemorative del 2026 mancano nel dataset (lavoro della pipeline).
- Accessibilità: ci sono ~24 `contentDescription = null` da rivedere; non verificati tema chiaro, font
  ingrandito, landscape e TalkBack sulla build di rilascio.
- **Licenze**: foto BCE in hotlink ("uso editoriale") e dati Numista nell'asset e nel repo pubblico:
  decisione del proprietario del 2026-10-06 (§ Backlog, "Gate da ricontrollare").

### Non provato con la release ottimizzata (da fare prima di pubblicare)

Rotazione e ripresa dell'app, acquisto vero (§ Pro e pubblicità), salvataggio di una moneta dal
pannello (si è solo aperto e annullato, per non toccare la collezione reale), backup/ripristino su Drive (il parsing di `BackupFile` sotto R8 è coperto solo dalle regole,
non da una prova: serve un backup vero), `-ExcludeNumista`.

## Lingua

Fino al 2026-12-26 l'app era solo in inglese, con le frasi scritte nel codice. Ora è in inglese e in italiano: menu, widget,
descrizioni per TalkBack e testi delle monete insieme, perché menu italiani con descrizioni inglesi sembrano un lavoro a metà.

- **Quale lingua**: quella del telefono se è l'italiano, altrimenti l'inglese; oppure quella scelta in Impostazioni → Aspetto → "Lingua" (Italiano /
  English, chiesta dal proprietario il 2026-12-26 cercandola nell'app). Niente "Sistema": con due lingue è un doppione; chi
  non tocca niente segue il telefono, e nell'elenco di domani potrà tornare come "Lingua del telefono". Ogni lingua è scritta con il suo nome.
  Scelta nostra e non la "lingua per app" di Android: quella c'è solo da Android 13 e cambierebbe anche separatori e
  decimali del CSV, che restano quelli del telefono. Al cambio si ricrea l'activity; i widget seguono `Texts.language`.
  Google Play di suo manda solo i testi della lingua del telefono: `bundle { language { enableSplit = false } }`, un difetto
  che con un APK locale non si vedrebbe.
- **Testi scritti da noi**: `values/strings.xml` (inglese, la base) e `values-it/strings.xml`, letti con `str()` e `plural()`
  (`text/Texts.kt`). Scartato `stringResource` con un `Context` passato altrove: metà delle frasi nasce in funzioni pure di
  `data/` (medaglie, statistiche, CSV, errori del backup) e ci sarebbero stati due modi di fare la stessa cosa. Date, numeri e
  plurali seguono la lingua dei testi, non quella del telefono: un telefono francese vede tutto in inglese.
- **Testi delle monete**: titoli e storie dalle pagine ITALIANE della BCE, non da un traduttore (616 commemorative: 604 BCE,
  12 nostre; 41 serie: 36 BCE, 5 nostre). Stanno in `assets/texts_it.json`, non in Room: nessuna migrazione, e un testo che
  manca si vede in inglese. Come si rifanno: NOTES.md della pipeline e `scripts/export-texts.ps1`.
- **La collezione non dipende dalla lingua**: la chiave viene dal titolo inglese; nel database e nei backup qualità, zecche,
  "No year" e "No finish" restano codici. Cambia solo ciò che si mostra.
- **Nomi dei paesi**: una sola tabella (`data/Countries.kt`), chiave sul `paese` italiano del dataset. Prima erano tre, e le
  commemorative mostravano `zeccaRaw` con le eccezioni di Vaticano, Paesi Bassi e Irlanda; i nomi inglesi sono gli stessi.
- **Ricerca**: trova una moneta con le parole inglesi e italiane in tutte e due le lingue, senza badare ad accenti e
  apostrofi (`data/Search.kt`).
- **CSV**: intestazioni e valori nella lingua dell'app; separatori come prima, dalle impostazioni del telefono.
- **Una lingua in più** (es. tedesco): `values-de/strings.xml`, `texts_de.json`, la lingua in `TRANSLATED_LANGUAGES`
  (`CoinTexts`), in `Texts` (locale e formati), in `AppLanguage` (la voce nelle Impostazioni: con
  la terza lingua la barra a segmenti va sostituita da una riga "Lingua · Italiano ›" che apre un elenco, chiesto dal
  proprietario il 2026-12-26) e in `localeFilters` di `app/build.gradle.kts`.
- **Glossario**: Regular Issues = Emissioni ordinarie ("Ordinarie" dove lo spazio è poco: widget e
  Statistics; scartato "Emissioni regolari", scelta del proprietario del 2026-12-26); Mintage = Tiratura; Mint = Zecca; BU = FDC; Proof = FS, con "Fondo specchio" sotto (dal 2026-12-27, come FDC; prima restava "Proof"); No finish = Senza
  finitura; Joint issue = Emissione comune; Duplicates e spare = Doppioni; copy = pezzo; Designer = Autore; Owned = Posseduta (scartato "Ce l'ho"); Owned / Missing nei
  filtri = Mie / Mancanti ("Possedute" andava a capo con i caratteri grandi); Incomplete = Da finire; Vatican City = Vaticano; Values = Tagli; Insights = Scopri; Milestones = Obiettivi; Badges = Medaglie; Simple mode = Modalità
  semplice; Go Pro = Passa a Pro; EFS variety = Variante EFS; Shine = Finiture; Expenses = Spese.
- **Licenza dell'immagine → `Coin.displayImageLicense()`
  ([ImageLicenseNames.kt](app/src/main/java/com/michele/eurocoins/data/ImageLicenseNames.kt))**,
  non `licenzaImmagine` direttamente. La pipeline salva un valore **italiano**
  (enum `LicenzaImmagine`) e, a differenza del nome paese, non conserva un
  originale inglese: la mappa è quindi una traduzione nostra (oggi solo 2 valori:
  580 monete "Copyright zecca emittente (uso editoriale)" → "Copyright of the
  issuing mint (editorial use)", 4 "Sconosciuta - da verificare" → "Unknown, to
  be verified"). Prima non la facevamo per il rischio di disallineamento con
  l'enum; il ripiego sul testo originale lo copre (un valore nuovo compare in
  italiano, si nota e si aggiunge una riga). Soluzione definitiva: la pipeline
  emette anche il testo inglese.

## Cose da sapere sul dataset (non ovvie dal codice)

### Foto del Vaticano dal CFN e Lussemburgo 2023 (2026-12-26, ramo `claude/vatican-coins-ba1403`)

Richiesta del proprietario: "completiamo la serie". La BCE non aveva la foto di 6 commemorative vaticane (Marconi 2024;
Michelangelo, Sede vacante e Giubileo 2025; Magistero di Leone XIV e 400 anni della Basilica 2026) né della serie divisionale di
Leone XIV. **Eccezione, solo per il Vaticano**: la foto si prende dal CFN, l'ufficio numismatico vaticano, in hotlink come le
altre. Vale solo per la foto: la tiratura resta "—", mai il numero annunciato. Appena la BCE pubblica la sua, vince la BCE
(passi in NOTES.md della pipeline § Foto del Vaticano dal CFN).

- **Il totale delle Regular resta 328**: le 8 righe del Vaticano 2026 c'erano già dal 2026-10-04 con il segnaposto. Crescono i
  disegni con foto (da 303 a 311) e chi aveva segnato quelle monete le ritrova: stessa serie, stesso taglio, stesso anno.
- **La fonte della foto si ricava dall'indirizzo** (`isCfnPhoto`, `Coin.imageSource()`). `fonteDati` fa parte della chiave della
  moneta e non si tocca. Scartato un campo nuovo: voleva una migrazione Room per dieci foto. Dove testo e foto vengono da due
  posti i crediti lo dicono, "Text" e "Image"; per le due del 2026 c'è una sola voce.
- **Ritaglio** (`PaperCoin.kt`, `PaperPhotoFrame.kt`): sul sito la moneta è piccola al centro di un foglio bianco, e le
  commemorative non avevano nessun ritaglio. Si cerca la moneta dall'alto, riga per riga; la Marconi poggia su un pavimento grigio
  con il riflesso, e lì si tiene solo il disco. Un granello isolato non conta. Se non si trova una moneta intera, la foto resta com'è.
- **Scaricamento in anticipo**: gli errori si contano sito per sito, e fuori dalla BCE si scarica una foto alla volta. Prima un
  rifiuto del CFN avrebbe fermato anche le quasi 900 foto della BCE. Ora sono 909 foto, 159 MB.
- **Scartati**: la foto grande del sito (2000x2485, fino a 850 KB: sul telefono quasi non si distingue da quella media, 41-66 KB);
  copiare le foto nell'app o su un nostro spazio (contro la regola del solo hotlink); la stessa cosa per Croazia, Irlanda, San
  Marino, Portogallo e Finlandia.

**Lussemburgo 2023**: il titolo inglese era solo "Luxembourg", perché nella pagina BCE sta fuori dal paragrafo. Ora è "The 25th
anniversary of the membership of Grand Duke Henri to the International Olympic Committee". Corretto il lettore nella pipeline, non
il dato. La chiave nasce dal titolo, quindi c'è una riga in `FROZEN_COIN_KEYS`: chi ha la moneta la tiene, e un backup vecchio la
ritrova (`PublishedCoinKeysTest.theLuxembourg2023CoinWithTheWrongTitleIsStillOwned`).

**Provato sul telefono**: serie 6 del Vaticano, commemorative vaticane (Marconi senza pavimento), Lussemburgo 2023 in italiano e
inglese, tema chiaro e scuro, Home (616 e 328); lo scaricamento in anticipo è arrivato in fondo, foto CFN comprese. Collezione
identica riga per riga (94 e 206 voci) dopo il ripopolamento del catalogo. Sulla release R8 solo Home ed elenco del 2026.
**Non provato dal vivo**: Lussemburgo 2023 già in collezione e un ripristino da Drive (il proprietario non ha quella moneta: ci
sono solo i test).

- **616 monete dal 2026-12-23** (584 + 32 del 2026). La BCE ha pubblicato la pagina 2026 con 22 monete: 19 sono quelle che
  avevamo dagli emittenti nazionali, 3 sono nuove (Monaco Valentinois, Belgio 100 anni NMBS/SNCB, Lituania indipendenza
  energetica). I 19 abbinamenti sono stati verificati uno per uno (soggetto, descrizione, e la foto guardata) e
  confermati dai 22 avvisi in Gazzetta UE del 28 ottobre 2026, stesse tirature. Restano 10 senza foto né tiratura: Croazia x2,
  Irlanda x2, Vaticano x2, San Marino x2, Finlandia Pietilä, Portogallo Gulbenkian. Numista ha tutte e 32 (N#, zecca, e quasi
  sempre il designer); **per le 10 i suoi numeri per finitura non si mostrano**: prima di una fonte UE possono essere il volume
  annunciato, diviso (Croazia Vukovar 490 000 + 5 000 + 5 000 = i 500 000 della banca centrale): stessa regola del 2026-10-09.
  `mint_letters.json` ha le due tedesche in più (35). Asset aggiornato con `scripts/update-commemorative-year.ps1`, 584 vecchie
  identiche campo per campo.
  **Limite noto**: per 9 monete (Italia x2, Lussemburgo x2, Malta x2, Piccolo Principe, Monaco, Belgio) la riga Standard dice "—"
  anche se la BCE dà un totale (Italia 3 000 000), perché il numero BCE compare solo quando Numista non ha nessuna finitura
  (regola di sempre: le due fonti non si fondono). Per tutte e 22 Numista ne ha almeno una: **le tirature 2026 visibili sono
  quindi tutte di Numista**. Per la Finlandia Yle la loro somma (180 000) è il volume annunciato, la BCE dice 204 000.
  **Riga "Total (ECB)" sotto le finiture: bocciata dal proprietario il 2026-12-25** dopo un mockup: si vedrebbero totali diversi
  (in 125 monete su 447 la somma Numista supera il totale BCE, es. Belgio 157 000 contro 132 000).
  **Collezione**: fonte e titolo delle 19 sono cambiati, quindi sarebbe cambiata `Coin.stableKey`. Scelta la **chiave
  congelata** (`FROZEN_COIN_KEYS`): la moneta tiene la prima chiave pubblicata e nel database, nell'istantanea e nei backup non
  si riscrive niente. Scartata la riscrittura delle chiavi (migrazione Room o ripopolamento): tocca dati veri, va ripetuta nel
  ripristino e nell'istantanea, e un telefono con l'app vecchia non riconoscerebbe un backup fatto dalla nuova. Gli obiettivi
  usano paese, anno e serie, mai la chiave di una moneta. Prova sul telefono: 94 monete prima e dopo, tabelle identiche riga per
  riga, Brema 2026 (già segnata) ancora posseduta, ora con foto. Un ripristino vero da Drive non è stato provato (solo test).
  **Foto delle 10 mancanti dai siti nazionali: non adottate.** Croazia (hnb.hr) pubblica i due lati affiancati in un'immagine
  larga e le sue condizioni d'uso non si sono potute leggere; Irlanda (centralbank.ie) permette il riuso citando la
  fonte, ma ha la moneta in capsula e, per gli U2, la foto della band. Servirebbe ritagliarle e ospitarle noi, contro la regola
  del solo hotlink: si aspetta la BCE.
- **613 monete dal 2026-10-08** (584 + 29 del 2026; storia fino al 2026-12-23). **Nota nella lista dell'anno 2026** (`InfoNote`, `ui/components/`; dal 2026-12-26 senza icona: icona "i" `primary` da 16 dp + testo grigio da 13 sp, senza riquadro; scelta dopo mockup, testo C): "More coins and details are on the way." sotto "N coins", solo per `CoinFilter.Year(2026)` senza `commonOnly` (`IN_PROGRESS_YEAR`/`IN_PROGRESS_NOTE` in `CoinListScreen.kt`, `headerNote`); a 2026 completo si cancellano le due costanti. Scartati i testi più lunghi (andavano a due righe) e "coming soon". **Come sono entrate**: la BCE non ha ancora la pagina
  2026, quindi la pipeline le ha prese dagli emittenti nazionali (`fonte_dati = "emittente_nazionale"`,
  mostrato come "National issuer" nei crediti; `eurlex_notice` = "EU Official Journal" quando usciranno gli
  avvisi UE). **Senza foto** (`url_immagine_fonte` nullo: segnaposto `€`), **senza dati Numista** (tirature per
  finitura, zecca, incisore: "—"), e **TUTTE con `tiratura` nulla dal 2026-10-09** (scelta del proprietario:
  meglio "—" che un numero non vero; quello degli emittenti nazionali è un volume annunciato o un
  contingente, es. Germania 30 milioni, e la riga Standard lo mostrava come tiratura; 22 azzerate a mano
  nel `coins.json`, 7 lo erano già: **rifacendo l'export vanno azzerate di nuovo**, `NewCoinNotesTest`
  fallisce se tornano). Tolti anche i segni editoriali tra parentesi quadre dalle due note di San Marino
  ("[...]", "[from …]", stesso test). **Il testo sul "contingente autorizzato" non rimanda più a `NOTES.md`
  della pipeline** (era una nota di sviluppo mostrata all'utente, anche sulle monete vecchie). **Le note delle 2026 sono state sistemate nel dato**, non in
  visualizzazione (scelta del proprietario: la regola "iniziale maiuscola e punto finale" vale solo per le nuove
  2026, le 584 vecchie restano com'erano): 22 note con testo; 12 erano in spagnolo/francese/italiano (7 con
  prefisso `[es]`/`[fr]`/`[it]`, 5 riassunti italiani "Sintesi…" della pipeline) e sono state **tradotte in
  inglese a mano** (traduzione nostra, non della fonte), 6 solo maiuscola (4 già a posto). Le traduzioni sono
  solo in `coins.json`: `ecb_coins.jsonl` ha ancora gli originali, quindi **rifacendo l'export vanno
  riapplicate** (`NewCoinNotesTest` fallisce se tornano testi non inglesi o minuscoli). 7 monete 2026 non hanno
  nota (Malta x2, Italia Collodi, Lussemburgo x2, Vaticano x2). Mancano ancora Lituania, Grecia, Belgio, Andorra, Monaco, Lettonia (elenco in
  `NOTES.md` della pipeline). **`coins_with_mintages.jsonl` NON include ancora le 2026** (il passo Numista
  richiede Python e la chiave API, non disponibili qui): l'export di `coins.json` è stato fatto unendo a mano
  i 584 record di `coins_with_mintages.jsonl` con i 29 record 2026 di `ecb_coins.jsonl` (PowerShell,
  `@($m) + @($new)`). **Non usare `ecb_coins.jsonl` da solo**: `scrape_ecb.py` lo riscrive da zero e perde tutti
  i campi Numista. Quando la pipeline rigenera `coins_with_mintages.jsonl` con le 2026 (e le loro foto), si
  riesporta col comando di § Come i dati arrivano nell'app. Le chiavi di collezione dei record vecchi non
  cambiano.
- **584 monete (fino al 2025)**, non 499: include le 85 delle 5 emissioni congiunte
  dell'Eurozona (`Coin.emissioneComune = true` — 2007 Trattato di Roma, 2009
  EMU, 2012 dieci anni di euro, 2015 bandiera UE, 2022 Erasmus), aggiunte
  dalla pipeline via Wikipedia/EUR-Lex-Cellar/BCE dopo che l'app le ha
  richieste (la BCE le pubblica raggruppate sotto un'unica voce "Euro area
  countries" invece che per paese, storicamente escluse per questo). Anche
  **San Marino 2012** ("Ten years of the euro"), il gap storico documentato
  qui fino a poco fa, è stato risolto allo stesso modo (confermato dal campo
  "Issuing date" del carosello immagini BCE). Dettagli e fonti in `NOTES.md`
  nella pipeline dati.
- **La tiratura per 7 paesi** (Italia, Slovacchia, Slovenia, Grecia,
  Germania, Lituania, Lussemburgo) è quasi certamente un contingente
  autorizzato, non la tiratura reale della singola moneta — l'app lo
  segnala in UI nel dettaglio moneta (`PAESI_TIRATURA_SOSPETTA` in
  `CoinDetailScreen.kt`), ma **solo quando la riga "Standard" mostra
  davvero quel numero BCE** (`Coin.tiratura`), non quando Numista ha un
  proprio valore indipendente per la finitura standard — il pattern
  "contingente" è stato osservato sul dato BCE, non ha senso applicarlo a
  un numero che viene da un'altra fonte. Se estendi quella logica altrove
  tienilo a mente. Dettaglio completo in `NOTES.md` nella pipeline dati.
- **Tirature per finitura da Numista** (`tiraturaNumistaStandard/Bu/Proof`,
  fonte indipendente da `tiratura` BCE, mai fusa con essa — coperte 420-453
  monete su 584 a seconda della finitura). La riga "Standard" del dettaglio
  cade sul numero BCE solo se Numista non ha **nessun** dato per quella
  moneta (né standard, né BU, né proof): se Numista distingue BU/proof ma
  non ha una riga standard, di solito è perché la moneta non ne ha una
  (l'intera tiratura è divisa tra BU e proof) — cadere comunque sul numero
  BCE in quel caso mostrerebbe quella somma come una terza tiratura
  inventata (bug reale, trovato e corretto durante lo sviluppo di questa
  funzione). Il dataset della pipeline ha anche un quarto bucket Numista,
  `tiratura_numista_altro` (tirature con un commento non classificabile
  come standard/BU/proof, es. lotti in rotoli o coincard — a volte è la
  maggioranza della tiratura reale), **non mappato in `CoinJson`/`Coin`**:
  scelta deliberata per ora, non è una quarta "qualità" pari alle altre tre
  e mostrarlo richiede una decisione di UI a sé — vedi § Backlog.
- **Zecca fisica, incisore e disegnatore** (`zeccaFisicaRaw`/`incisoreRetroRaw`/
  `disegnatoreRetroRaw`, fonte Numista `GET /types/{id}`, mai dalla BCE — le sue pagine
  non hanno mai campi strutturati `Designer`/`Engraver`/`Mint`): copertura 96% zecca
  fisica, 59% incisore, 31% disegnatore, 86% almeno uno dei due sul disegno commemorativo.
  **Incisore e disegnatore sono ruoli distinti, non un ripiego l'uno dell'altro**: 25
  monete su 584 hanno entrambi valorizzati con persone diverse (es. Lettonia 2014-2017:
  incisore sempre "Jānis Strupulis", disegnatore diverso ogni anno) — mostrarne solo uno
  perderebbe l'informazione sull'altro. Il lato comune europeo (`incisoreFronteRaw`/
  `disegnatoreFronteRaw`, quasi sempre "Luc Luycx") non è mappato in `CoinJson`/`Coin`:
  non distingue le monete tra loro. Dettaglio completo (inversione terminologica
  obverse/reverse di Numista rispetto alla convenzione IPZS di questo progetto, caso
  Malta 2022) in `NOTES.md` nella pipeline dati.
- 4 monete hanno `immaginePlaceholder = true` (BCE non ha ancora
  pubblicato l'immagine reale): l'app lo gestisce mostrando un'icona al
  posto dell'immagine, non un errore.
- **Foto duplicate (controllo del 2026-10-09)**: hash del contenuto di tutti gli 877 URL immagine
  (commemorative e Regular Issues). **Un solo errore vero: Monaco 2025**, dove la pagina BCE usa
  `comm_2025/Monaco.jpg` (il Marquisat des Baux) anche per il Comté de Carladès: nel `coins.json`
  il Carladès è stato lasciato **senza foto** (`url_immagine_fonte` nullo, `immagine_placeholder`
  vero, licenza "Sconosciuta - da verificare", come i 4 del Vaticano) finché la BCE non pubblica la
  sua. **Rifacendo l'export dalla pipeline va riapplicato** (`CoinImageDuplicatesTest` fallisce se
  due monete tornano a condividere una foto); da correggere anche nella pipeline. Gli altri
  duplicati sono legittimi: tagli diversi con lo stesso disegno nazionale (Bulgaria 2/5 cent,
  Vaticano serie 5 1/2/5 cent, Monaco serie 1 10/20 cent, i file di gruppo BCL del Lussemburgo per i
  centesimi: monete singole, solo quello di 1 e 2 euro ne ha due, già gestito). Nota a margine: le
  foto BCE della Bulgaria sono da ~7000×7000 px (non 540), pesanti da scaricare.
- **Distinto da quanto sopra**: un `urlImmagineFonte` presente ma che
  fallisce il caricamento a runtime (link scaduto, rete assente) usa la
  STESSA icona `€` (elenco e dettaglio: prima il dettaglio mostrava un
  `MonetizationOn` a dollaro e l'elenco un vuoto offline). La distinzione sta
  solo nel testo del dettaglio: "Image not yet published by the source"
  (dato) contro "Couldn't load this image" (rete/link); mentre carica, o se
  il caricamento resta in sospeso senza rete, solo l'icona senza testo. Misure: 26 dp nell'elenco;
  **nel dettaglio (commemorative e Regular Issues) dal 2026-10-09 è un TONDO lilla con l'euro bronzo**
  (`HeroPlaceholder`, `ui/detail/HeroPlaceholder.kt`, variante B dopo mockup: tondo al 76% della larghezza
  della foto, euro al 45% del tondo, messaggio sotto), come nell'elenco ma in scala grande, per
  uniformarsi al resto dell'app; prima era l'euro nudo al 40% della larghezza (22,5% ancora prima).
  Colori FISSI (`LilacLight`/`BronzeLight`, non del tema): la Hero card è bianca anche nello scuro e il
  lilla scuro starebbe male su bianco. Scartati il tondo al 58% (più piccolo della moneta che
  sostituisce) e al 96% (un disco lilla pieno e pesante, con il messaggio costretto dentro). Vedi
  `AsyncImagePainter.State` in `CoinListScreen.kt`/`CoinDetailScreen.kt`. La pipeline dati ha uno
  script (`scripts/validate_image_links.py`) che controlla periodicamente
  se qualcuno dei 495 URL delle monete originali è morto, per distinguere
  "capita raramente in rete" da "gap permanente nei dati" prima di
  documentarlo in NOTES.md — non ancora esteso alle 85 emissioni comuni
  (immagini BCE aggiunte più di recente).
- **`note_storiche` non contiene più la frase "Issue date"/"Data di
  emissione"**: la pipeline la aggiungeva in coda alla descrizione, è stata
  tolta del tutto. Il mese di emissione esiste come `issuing_date_raw` durante
  lo scraping ma non è salvato in nessun campo: se serve (es. ordinare dentro
  un anno) va aggiunto come campo dedicato nella pipeline, non reinserito nel
  testo libero.
- **Tutti i 495 URL immagine erano raggiungibili** (controllo con
  `scripts/validate_image_links.py`, settembre 2026): i "buchi" visibili nell'app
  sono le 4 monete Vaticano non ancora pubblicate, non link morti.
- Il numero di monete per paese/anno mostrato nelle card è quello del
  database, mai un valore fisso nel codice.

### Foto del Lussemburgo (serie 2026, 2026-12-28, ramo `claude/luxembourg-2026-photos-3ba72f`)

Richiesta del proprietario: mancavano 1 e 2 euro, e le altre immagini erano "molto finte" (tre disegni digitali del 2025). La BCL ha
pubblicato la foto vera, ma una sola con le otto monete in fila: JPEG 9430x2831, 6,2 MB. File singoli o più leggeri non ce ne sono (nel
PDF della brochure le monete sono di 300-700 px); la pagina BCE il 2026-12-28 mostra ancora Enrico.

- **Un indirizzo per moneta**: `…-WebFile-01.jpg#xywh=x,y,larghezza,altezza`, sintassi standard dei Media Fragments. Le copie salvate sono
  legate all'indirizzo, quindi miniature, foto grandi, impronta del catalogo e pulizia funzionano senza sapere niente dei ritagli. I
  riquadri (`LUXEMBOURG_2026_COINS`) sono misurati sull'originale con la stessa soglia di bianco di `RegularIssueImageTrim`.
- **Uno scaricamento per otto monete**: in `DownloadQueue` le otto richieste aspettano lo stesso file; la prima lo scarica e `cutCoins`
  (`photos/PhotoStrip.kt`) salva tutte le foto grandi, circa 0,9 MB in tutto, poi l'originale si butta. `BitmapRegionDecoder` legge solo
  il riquadro, a piena risoluzione: intera la foto occuperebbe oltre 100 MB di memoria. Se il file cambia misura resta il segnaposto.
- **Sostituzione in lettura** (`withUsableImages`), non nell'asset: un nuovo export non la annulla, il database non si ripopola e chi
  aggiorna la vede subito. Riconosce solo i vecchi disegni: con le foto BCE nell'asset vince la BCE.
- **Trappola**: la pulizia delle foto legge `RegularIssueRepository.exportSnapshot`, che dava gli indirizzi grezzi dell'asset. Avrebbe
  cancellato i ritagli a ogni avvio e tenuto i vecchi disegni; ora passa anche lui da `withUsableImages`.
- **Nei crediti** il link apre la pagina della BCL, non il file (`creditUrl`).
- **Costo**: anche con i dati mobili, la prima moneta guardata scarica 6,2 MB (una volta sola). Nessuna versione alzata.
- **Scartati**: ritagliare a ogni lettura come `CoinCrop` (la copia salvata è larga 1080 px: ogni moneta ne avrebbe un centinaio) e
  otto file nostri nell'APK o su un sito (le foto restano alla fonte).

## Convenzioni di lavoro

- **Lingua**: commenti/KDoc, `CLAUDE.md` e messaggi di commit in italiano; testi
  mostrati dall'app in inglese e in italiano (vedi § Lingua).
- **Commit**: messaggi lunghi che spiegano il *perché* e le alternative scartate,
  con il trailer `Co-Authored-By`. **Dal 2026-10-07 (app in pubblicazione su Google Play) NON si
  pubblica più direttamente su `main`**: ogni chat lavora su un ramo/worktree suo e NON fa merge né
  push su `main` senza che il proprietario lo chieda esplicitamente in quella chat (un'approvazione
  data in un'altra chat non vale). Motivo: `main` è ciò da cui si costruisce il pacchetto per Play, e una
  modifica non voluta o non provata finirebbe in produzione. Il proprietario fa il merge da sé o
  autorizza la chat a farlo.
- **Modifiche all'app che devono arrivare agli utenti** (grafica, funzioni, correzioni): dopo il merge
  serve un NUOVO pacchetto per Play con `versionCode` PIÙ ALTO di quello caricato (oggi 1 → 2, e così via;
  `versionName` a piacere), firmato con la chiave di upload (§ Rilascio).
  Ricordarlo al proprietario a fine lavoro: fino al nuovo .aab, la modifica resta solo nel repo. Prima di un
  nuovo .aab: test, release di prova sul telefono firmata con la chiave di debug (§ Rilascio), e mai
  disinstallare l'app dal telefono.
- **Pareri su UI/UX**: quando si chiede un parere su una scelta grafica o di
  interazione (forme, colori, gerarchie, layout), dare sempre una raccomandazione
  tecnica esplicita e motivata, come un consulente UI/UX — non limitarsi a
  elencare pro e contro in modo neutro. Riferirsi quando pertinente alla
  grammatica visiva già stabilita in questo file (es. § Raggi dei bordi a tre
  livelli: pillola = controllo azionabile o etichetta/badge, rettangolo con
  angoli morbidi = contenuto/card). Il parere precede il mockup, non lo
  sostituisce: prima l'opinione motivata, poi comunque il confronto visivo
  prima di toccare il codice (vedi i mockup sparsi nel file, es. § Barra "x / y
  collected" della home, "Nota sul processo").
- **Più sessioni Claude lavorano su questo repo insieme** (una per funzione:
  collezione, ricerca/filtri, backup). Regole per non sovrascriversi, imparate
  a caro prezzo (`CollectionDao` toccato da due chat contemporaneamente):
  - lavorare in un `git worktree` su un ramo dedicato se altre chat hanno lavoro
    non committato nella cartella principale;
  - committare **solo i propri file**, mai `git add -A` in un albero condiviso
    (porta dentro il lavoro a metà degli altri); per un file toccato da due chat
    si prepara la propria versione e la si mette in stage a parte
    (`git hash-object -w` + `git update-index --cacheinfo`);
  - non pubblicare commit non propri senza chiedere;
  - se l'albero contiene lavoro altrui, verificare che il proprio commit compili
    da solo costruendo una copia pulita di `HEAD` (worktree) prima del push;
  - file di contesto come questo si modificano con un commit breve e mirato
    (`git commit CLAUDE.md`), perché tutte le chat lo aggiornano.
- **Cartelle e rami: tenere in ordine** (pulizia del 2026-11-29, richiesta del proprietario, a cui davano
  fastidio le cartelle in più in `Github`). Due repo e due sole cartelle: `euro-coins-app` (pubblica) e
  `euro-coins-data-pipeline` (privata: chiave e dati grezzi Numista), entrambe su `main`; non unirle (una
  delle due cambierebbe visibilità). **Un worktree o un ramo, una volta unito a `main`, si toglie** (worktree,
  ramo locale e remoto), senza lasciare cartelle `euro-coins-app-<qualcosa>` accanto. Prima di togliere un
  worktree: `git status` pulito e ramo contenuto in `main`; i suoi `local.properties`/`keystore.properties`
  sono copie di quelli della cartella principale. `git worktree remove` su Windows fallisce con "Filename too
  long" per le cartelle `build`: git lo sgancia comunque, i file si tolgono con `cmd /c rd /s /q
  "\\?\<percorso assoluto>"`. Due rami con contenuto non in `main` sono conservati come tag SOLO LOCALI:
  `archive/closed-test-vc2` (pacchetto del test chiuso, versionCode 2) e `archive/main-pre-squash`.

## Build e test più veloci (2026-12-30)

Il proprietario: "ci metti troppo". Misurato, non indovinato (`--profile`, tempi negli XML dei test):

- **Copia per il telefono, da 2 minuti a 30 secondi**: quasi tutto era R8, che serve solo al .aab. Nel worktree di prova è spento e la firma di debug la
  mette Gradle. Il primo giro dopo un cambio di dipendenze resta di un paio di minuti. Scartata la copia come build di debug: animazioni a scatti.
- **Suite intera, da 1-2 minuti a mezzo minuto**: `XmlTexts.english()` rileggeva tutto `strings.xml` a ogni parola cercata (da sola `SearchTest` prendeva 28-65
  secondi). Ora una lettura per lingua. Era solo nei test: l'app usa le risorse Android.
- **`org.gradle.caching`** per i worktree nuovi. Scartati i test in parallelo: restano 15 secondi di test veri, e il PC ha 3 GB liberi.
- Il resto era il modo di lavorare (schermate guardate due volte, lingue e paesi in più): la regola è in CLAUDE.md § Come si lavora.

## Test

Unit test JVM in `app/src/test` (`./gradlew.bat --offline :app:testDebugUnitTest`).
`ProStateTest` (proprietà del Pro, una verifica fallita non lo toglie, pagamento in sospeso) e
`InterstitialPolicyTest` (6 monete E 30 secondi, né una né l'altra da sole, più l'orologio portato indietro) coprono la logica pura di Pro e
annuncio a tutto schermo; il billing e gli annunci veri non sono testabili in JVM. Oggi 290 test, nessuno saltato (`CoinDesignersTest`: autore certo vs probabile, 319 designer nel catalogo; `CollectionMintsTest`: salvataggio per zecca, Quick add, backup v5; `CollectionMigrationTest`: SQL della migrazione 10-11 contro lo schema di Room) (`MintLettersAssetTest` incrocia `mint_letters.json` con gli altri due asset, `MintLetterTableTest` la tabella e i numeri compatti).
`UnsharpMaskTest` copre `unsharpMask()` (immagine uniforme invariata, intensità 0 = identità, bordo
netto accentuato dai due lati e invariato lontano, valori nel campo 0-255, alfa intatta); il
rendering con `Bitmap` di `ThumbnailSharpen` non è testabile in JVM.
`BackupFileTest` copre il formato v2 (andata e ritorno con varietà e prezzo, un v1 che si legge
ma non porta Regular, un v2 con Regular vuota che invece sostituisce, qualità sconosciuta saltata,
versione più nuova rifiutata). `BackupStatusTest` copre il confronto con l'ultimo backup (ordine
irrilevante, aggiunte/tolte/modificate, finiture, chiave delle Regular, reset, istantanea v1) e la
rotazione della versione precedente; `AutoBackupPolicyTest` le regole del salvataggio automatico
(mai vuota, solo `Pending`, intervallo minimo, interruttore predefinito).
`MicrostatesTest` legge il `coins.json` vero e controlla che i nomi in
`MICROSTATE_PAESI` esistano (24 paesi -> 20 nascondendoli) e che `stableKey` sia
unica. `RegularMintageSummaryTest` copre `summarizeMintages()`/`groupMintagesByYear()`
con dati sintetici: somma vs. anno singolo, qualità che non si mescolano, ordine
crescente, anni con più qualità che si fondono in una riga sola, somma oltre `Int`
(miliardi), didascalia "N of M years". `RegularIssuesAssetTest` legge il
`regular_issues.json` vero con le stesse classi dell'app (se lo script cambia forma o un
campo nuovo perde il default, il test lo dice prima del crash all'avvio sul telefono) e
fissa le scelte di abbinamento: Vaticano 2005 diviso tra le serie 1 e 2, Belgio a tre
intervalli senza sovrapposizioni, Germania 4 miliardi, zecche come paese e deduplicate, zecca per anno
(Lussemburgo/Slovenia con etichette, Italia/Germania/Austria senza; Grecia 2002 divisa, solo quella).
`RegularYearMintsTest` e
`MintNamesTest` coprono `yearMintLabels()` e la mappa zecca → paese; `RegularVarietiesTest` la tabella EFS. `RegularSeriesDenominationsTest` (+ `RegularSeriesWindowTest`, nello stesso file) fissa gli 8 tagli di Francia serie 2/3 e Spagna serie 3, il Vaticano 2026 che non eredita ma ha le sue 8 righe, e le finestre senza sovrapposizioni (5 cent francese 1999-2021 / 2022-2023 / 2024-oggi); `SeriesPeriodTest` i periodi dei titoli; `RegularIssueTextTest` la frase tolta dalle descrizioni; `RegularIssueImagesTest` il segnaposto del Lussemburgo 1/2 euro (solo quelle due immagini cambiano nel catalogo); `RegularProgressTest` i conti 24/24/48 e il totale 328; `RegularDenominationRowsTest` le righe per taglio (41 ciascuno, ordine, finestre, ricerca); `SeriesTextLabelTest` (nello stesso file di `SeriesPeriodTest`) le etichette "ABOUT SERIES 1–3". Gli unit test che leggono gli
asset si rilanciano da soli se cambia l'asset (dal 2026-12-30, `inputs.dir` in `build.gradle.kts`). Non ci sono test
di UI
né di backup (serve un account Google reale). Il lint non gira offline
(`lint-gradle` non è in cache): serve la rete.

## Verifica su emulatore e telefono

Non descritta nei file di build, utile per non rifare gli stessi giri. **Richiesta esplicita del proprietario (2026-10-06): niente emulatore, solo il telefono** (la sezione sull'emulatore sotto resta come riferimento storico). Il telefono è condiviso con altre sessioni e si blocca da solo: vedi § Rilascio.


- **Analisi di una registrazione schermo** (`adb shell screenrecord`, 60 s max, schermo sbloccato): senza ffmpeg né python si serve la cartella con `jwebserver.exe` del JBR (`-d <cartella> -p 8765`) e una pagina con `<video>` + `requestVideoFrameCallback` che disegna i fotogrammi su un canvas, poi si legge lo screenshot nel browser integrato. Il seek non funziona (il server non supporta Range): si riproduce il video, e a riquadro nascosto si mette in pausa da solo (rilanciare `play()`).
- **Emulatore**: AVD `euro_coins_test` (Pixel 6, Android 15 / API 35,
  `google_apis` x86_64), creato con i `cmdline-tools` installati in
  `%LOCALAPPDATA%\Android\Sdk\cmdline-tools\latest`. Avvio senza finestra:
  `emulator -avd euro_coins_test -no-window -no-audio -gpu swiftshader_indirect -no-snapshot`;
  attendere `sys.boot_completed`.
- **L'emulatore è rumoroso, non l'app**: l'immagine `google_apis` carica in
  background l'intera suite Google e produce dialoghi "X isn't responding"
  (Pixel Launcher, System UI, a volte anche Euro Coins) che bloccano i tocchi.
  Verificato con la traccia ANR (`/data/anr`): il thread principale era fermo
  nel `Looper`, senza codice dell'app in esecuzione. Con `adb root` +
  `adb shell settings put global hide_error_dialogs 1` non compaiono più. Sul
  telefono reale l'app è fluida: il lag visto all'inizio era dell'emulatore.
- Dopo l'installazione il primo avvio è lento (fino a un paio di minuti): la home
  mostra "0 coins" finché il database non risponde. Non è un errore.
- **Coordinate dei tocchi**: gli screenshot letti dagli strumenti possono essere
  ridotti (900×2000 invece di 1080×2400): moltiplicare per 1.2 prima di
  `adb shell input tap`.
- **adb**: se compare "server version (32) doesn't match this client (41)",
  `adb kill-server` + `adb start-server` e ritentare l'install in ciclo.
- **Screenshot dall'emulatore**: `adb exec-out screencap -p > file.png` da Git
  Bash corrompe il PNG (CRLF). Usare `adb shell screencap -p /sdcard/s.png` +
  `adb pull` (con `MSYS_NO_PATHCONV=1`, altrimenti Git Bash riscrive
  `/sdcard`). Gli strumenti rifiutano immagini oltre 2000 px: con
  `adb shell wm size 720x1600` e `wm density 280` lo schermo è leggibile e le
  coordinate dei tocchi sono quelle dello screenshot (ripristinare con
  `wm size reset` / `wm density reset`).
- **Emulatore con finestra**: se è già acceso in `-no-window`, `emu kill` può non
  bastare; terminare `qemu-system-x86_64-headless.exe` con `taskkill //F` e
  riavviare `emulator -avd euro_coins_test -gpu swiftshader_indirect`. L'emulatore
  mostra "3G": è lento sulla rete, le foto arrivano piano.
- **Più dispositivi**: con telefono ed emulatore collegati usare
  `adb -s <serial> install -r` (telefono: `487e0cf2`). Se `adb devices` non
  vede il telefono, `adb kill-server` + `adb start-server`. Dopo un build
  controllare che l'APK sia stato rigenerato (data del file): alcune volte
  `grep BUILD` non stampava nulla e si installava l'APK vecchio.
- **Cache immagini di Coil**: `cache/coil3_disk_cache` nel dato dell'app
  (`adb shell "run-as com.michele.eurocoins ls cache/coil3_disk_cache | wc -l"`,
  2 file per immagine + il journal): per verificare il precaricamento svuotarla
  con l'app ferma e riaprire un elenco senza scorrere.
- **Migrazioni e ripopolamento**: si verificano installando la nuova build *sopra*
  una vecchia con il database già popolato (`adb install -r`), non su dati
  vuoti — è lo scenario reale del telefono. I dati dell'utente sopravvivono
  all'aggiornamento; controllare sempre che le monete restino tante quante
  nel dataset corrente (584 a oggi), non il doppio.
- **Foto offline e ripieghi della Home** (verificato dall'utente sul telefono): modalità aereo +
  Impostazioni Android → App → Euro Coins → Archiviazione → **Svuota cache** (NON "Cancella dati":
  azzera anche la collezione). Senza cache né rete le monete della Home diventano le 2€ disegnate e
  l'elenco/dettaglio mostrano l'icona `€`. Per provare il ripiego "ultimo set mostrato": aperta
  l'app online, modalità aereo e data del telefono avanti di 2 giorni (il set di domani è già
  precaricato), poi riattivare la data automatica. Da `adb` (con lo schermo sbloccato: da script
  non si sblocca): `cache/coil3_disk_cache` si svuota con `run-as`, vedi punto sulla cache di Coil.
- **Telefono**: debug USB attivo. Con lo schermo bloccato lo screenshot è nero: non
  sbloccarlo da script.
- **Il telefono è quello personale del proprietario, che lo usa anche durante le prove** (2026-12-19: una serie di
  `input tap` pensata per l'app è finita dentro WhatsApp, aprendo due chat). **Prima di OGNI tocco** controllare che
  l'app sia in primo piano (`adb shell dumpsys window | grep mCurrentFocus` deve contenere `com.michele.eurocoins`)
  e fermarsi se non lo è; uno screenshot che mostra un'altra app si cancella subito e non si descrive.
- **Timeout dello schermo durante lo sviluppo** (regola del proprietario, 2026-12-19): all'inizio di una sessione di
  lavoro sul telefono si può allungare lo spegnimento dello schermo, così non si blocca a metà delle prove:
  `adb -s 487e0cf2 shell settings put system screen_off_timeout 1800000` (30 minuti). **Valore di partenza del
  proprietario: `30000` (30 secondi, letto il 2026-12-20; prima era `60000`)**; prima di cambiarlo, leggerlo (`settings get system screen_off_timeout`) e, se è
  diverso, scriverlo qui. **Se il timeout è tornato corto a metà sessione (succede: il telefono lo rimette), riallungarlo subito, senza aspettare che si blocchi. Si rimette il valore di partenza SOLO quando il proprietario dice che la sessione è finita**
  (`settings put system screen_off_timeout 30000`), non da soli a fine turno. Se lo schermo è già bloccato serve
  comunque che lo sblocchi lui.
- **Build da Git Bash**: `JAVA_HOME` sul JDK Microsoft 25
  (`C:\Program Files\Microsoft\jdk-25.0.5.103-hotspot`; il JBR di Android Studio non c'è più sulla macchina dal 2026-12) e
  `./gradlew.bat --offline :app:assembleDebug`. Senza `JAVA_HOME` lo stub Oracle
  su `PATH` fa fallire `gradlew.bat`.

## Decisioni di prodotto già prese (con il perché)

- **Registrare una moneta** = una casella accanto a ogni moneta + pannello dal
  basso con Standard/BU/Proof e prezzo. Scartati: chip nel dettaglio (troppo
  nascosto) e tre caselle S/B/P in ogni riga (bersagli minuscoli, e mostrerebbe
  BU/Proof anche dove non esistono).
- **Barre di avanzamento** sulle card: parte del progetto dall'inizio, ora
  collegate alla collezione vera.
  - **A onda (2026-12-28, proposta del proprietario, scelta su mockup)**: le card di Anni, Paesi e Tagli usano lo stesso
    linguaggio degli anelli. La barra sale da zero all'apertura della scheda ondeggiando (2 s; erano 1,1 e poi 1,6, ancora veloci per il proprietario), poi **resta ferma** con la
    forma a onda. Scartate: la barra dritta di prima e l'onda sempre in movimento (tante onde insieme distraggono e consumano).
    Tratto 4 dp in 12 dp di altezza, ampiezza 1,7 dp, lunghezza d'onda 14 dp, spenta alle estremità e nei valori molto bassi;
    0% solo traccia, 100% liscia, finché manca una moneta resta un punto di traccia (`WaveBarGeometry.kt`,
    `WaveBarGeometryTest`). La card è alta come prima (7+12+1 dp invece di 10+6+4).
    **Un orologio per scheda, non uno per card** (`BarTab`): chi entra scorrendo è già piena. **Cambiando scheda** (swipe o
    selettore) ogni scheda sale la prima volta che diventa quella scelta; poi è già ferma. Le schede solo attraversate non
    partono. **Tornando da un elenco** si muove solo la differenza (`BarMemory`, 1,2 s). Salendo al 100% l'onda si distende e lo spazio si chiude nella seconda parte della salita
    (`completing`): prima l'ultimo pezzo compariva di colpo, poi l'onda si appiattiva tutta nell'ultimo 5%. **Il pallino in fondo** (menta, largo quanto il tratto) è tornato su richiesta del proprietario: lo aveva la barra
    di Material e segna dove si arriva. Durante il movimento si ridisegna
    soltanto; da ferma zero fotogrammi (misurato sul telefono con `dumpsys gfxinfo`).
  - **Anche gli anelli della Home si fermano (2026-12-28)**: l'onda scorreva senza fine. Un movimento che non finisce
    sembra un caricamento, porta l'occhio via dalle monete e consuma. Ora scorre quando si arriva sulla Home e quando il
    valore cambia, per 2,8 s rallentando fino a zero; tornando dallo sfondo non riparte (la scelta più semplice). Widget e
    vetrina invariati. La regola vale per tutta l'app: l'onda si muove solo quando succede qualcosa, poi si ferma.
  - **Onda anche in Statistics (2026-12-31)**: regola del proprietario, l'onda dice quanto manca a un completamento, una quota o un
    conteggio resta dritto. Onda in "Your collection", Progress e nel dettaglio di una medaglia da conquistare; dritte Shine (quante monete in una
    finitura) e la spesa per anno. `WaveBar` è la barra di `CollectionProgressBar` senza "x / y collected": un disegno solo. In Progress ogni
    vista (catalogo + asse) è come una scheda di Anni e Paesi: sale la prima volta che si guarda, poi è già ferma, anche tornando da
    un elenco; "Show all" trova le barre piene. TalkBack non legge la barra, perché il numero è già nel testo accanto.
    **Onda più lunga in Statistics** (`PageWave`, 20 dp per 1,9; nelle card resta 14 per 1,7): le barre sono larghe il doppio e Big spender
    al 79% mostrava 17 onde, troppo fitte per il proprietario. Una misura sola per la pagina; scartati i 26 dp, con cui Croazia (1 su 7) aveva
    una gobba sola. **Anellini di Milestones a onda** (sì del proprietario su mockup): sono un completamento anche loro. 8 onde
    (`GoalWave`) perché sono da 48 dp e le 12 della Home sarebbero fitte; fermi, come prima; raggiunto l'obiettivo, lisci con la spunta.
- **Catalogo per anno/paese** = griglie di card con selettore Years / Countries /
  All, non una lista con etichette di sezione (bocciata: "restava sempre una
  lista").
- **Emissioni comuni: card separata in Years, non un'etichetta sulla stessa
  riga dell'anno.** Primo tentativo (etichetta "COMMON ISSUE" accanto alla
  cifra dell'anno, o riga a parte sopra il conteggio) scartato dopo un
  mockup: cambiava l'altezza della card e rompeva l'allineamento con le
  altre nella griglia a 2 colonne. Pillola ancorata nell'angolo in alto a
  destra, fuori dal flusso del testo (`Box` con `Alignment.TopEnd`): stessa
  altezza della card standard in ogni caso. Nell'elenco (dove lo spazio
  verticale non è un vincolo) un'icona inline basta, tinta come il testo
  della riga invece di un colore nuovo.
- **Immagini in hotlink** dalla fonte BCE con cache locale, mai ospitate
  (licenza "copyright zecca emittente, uso editoriale"): con attribuzione sempre
  visibile e link alla fonte. Le foto BCE sono JPEG quadrati (i campioni
  controllati: 270×270, ~100-260 KB), con sfondo **bianco puro** (255,255,255)
  e senza trasparenza. Conseguenze: nell'elenco pesano molto per un cerchio da
  64 dp (da qui il precaricamento); WebP non serve finché non le serviamo noi.
- **Foto della moneta**: nell'ingrandimento è un quadrato bianco con angoli
  arrotondati (16 dp); nel dettaglio è in una **card bianca pura fissa**
  (`Color.White`, angoli 24 dp, bordo 1 dp, senza secondo riquadro dentro): lo
  sfondo delle foto è bianco puro, quindi la moneta sembra appoggiata sulla card.
  Bianco FISSO e testi di fallback scuri fissi anche nel tema scuro (il bianco
  crema di una card mostrerebbe il bordo della foto). **Ritaglio a cerchio scartato**: le monete non sono centrate
  né grandi uguale nelle foto e risultavano "storte", anche con zoom fisso o con
  un riquadro calcolato sui pixel non bianchi (provato su telefono). Non
  riprovarlo senza un dato migliore dalla pipeline (es. centro/raggio della
  moneta).
- **Foto più grande negli elenchi: 84 dp** (2026-12-31, scelta del proprietario dopo il mockup con foto vere a 64, 76, 84 e 96 dp).
  Nelle commemorative elaborate il disegno si vedeva poco e bisognava aprire la moneta. Foto da 64 a **84 dp** (+72% di superficie),
  card da 80 a **96 dp**, **titolo fino a tre righe da 14 sp**, altrimenti quattro da 12 (prima due e tre), 4 dp invece di 12 tra testo
  e pulsante. Stima con un font simile, su 616 titoli per lingua: rimpiccioliti da 132 a 54 in italiano e da 152 a 57 in inglese,
  tagliati da 31 a 18 e da 36 a 16. Con la sola foto più grande sarebbero peggiorati (38 e 46). Il prezzo: circa una moneta in meno
  per schermata. Scartati: 76 (cambia poco), 96 (titoli stretti, e circa 130 foto BCE da 270 px o meno verrebbero ingrandite), foto
  fino al bordo della card (una moneta tonda sembra tagliata), griglia di foto, misura diversa per le Regular. Altezza con i
  caratteri grandi: `80 dp × scala + 10` (con 76, al 130%, la quarta riga non entrava: visto sul telefono). La frase della ricerca sta sotto la riga, fuori dai 96 dp: la regola del titolo è una sola.
  Le miniature si rifanno dalle foto grandi già salvate, senza rete; `THUMBNAILS_VERSION` a 2 toglie subito quelle da 64 dp, che
  altrimenti restavano fino a 4 MB. Le misure qui sotto sono quelle di prima.
- **Visibilità delle miniature negli elenchi** (commemorative e Regular Issues, 2026-10-04).
  Misurato prima di intervenire: foto BCE 270×270, la moneta ne occupa il 97-98% (niente margine
  da ritagliare); la miniatura ne usa ~140-190 px fisici, quindi il limite non è la risoluzione ma
  la grandezza sullo schermo; le monete sono chiare (luminanza media 187-213/255) su una card
  bianca e il contorno si perdeva. Quattro interventi: (1) **miniatura 64 dp, card 80 dp** (era 52/72:
  +23% di diametro, ~10% di densità dell'elenco in meno), l'unico che aggiunge dettaglio vero;
  (2) **anello da 1 dp** (`onSurfaceVariant` al 35%, `CoinThumbnailRing` in `ui/components/`)
  disegnato SOPRA la foto e solo a foto caricata (non sul segnaposto lilla); (3)
  **`FilterQuality.Medium`** (`ThumbnailFilterQuality`) sulle `SubcomposeAsyncImage` delle miniature:
  Coil non riduce da 270 px alla misura del riquadro (precisione inesatta), la riduzione la fa
  Compose e con la qualità bassa di default era morbida (ipotesi, valutata a occhio sul
  telefono: "va meglio"); (4) **nitidezza locale + contrasto 1.2** (2026-10-06, dopo i primi tre).
  Il primo tentativo fu il solo contrasto globale (`ColorFilter` con `ColorMatrix`, `THUMBNAIL_CONTRAST`
  1.2, poi 1.35: troppo poca differenza, "funziona meglio sulle monete già luminose"; scuriva ancora
  le ombre delle monete scure, dove i dettagli già si perdevano). Confronto su 14 monete prese dalla
  cache Coil del telefono, simulato sul PC con la stessa matrice (originale / contrasto 1.2 / solo
  nitidezza / nitidezza + 1.2): la nitidezza locale (unsharp mask) rende leggibili scritte, stelle e
  rilievi, il contrasto globale no. **Scelta dell'utente: nitidezza + 1.2** (il parere dell'assistente
  era la sola nitidezza, differenza marginale: l'anello esterno delle bimetalliche si scurisce un po').
  `ThumbnailSharpen` (`ui/components/`, `coil3.transform.Transformation`): riduce la foto alla misura
  richiesta (168 px sul telefono dell'utente, mai ingrandisce) e SOLO DOPO applica
  `unsharpMask()` (`UnsharpMask.kt`, logica pura testata: due passate del kernel 3×3 gaussiano, sigma
  ~1,2 px, `THUMBNAIL_SHARPEN_AMOUNT` = 0.9, l'alfa non cambia): fatta a 270/540 px verrebbe sfocata
  dal ridimensionamento successivo di Compose. Il risultato sta nella cache in memoria di Coil (la
  chiave contiene la trasformazione). Il contrasto resta un `ColorFilter` (`ThumbnailColorFilter`,
  perno sui chiari a 170/255 e non a 128, altrimenti i chiari si schiarirebbero verso il bianco dello
  sfondo; `THUMBNAIL_CONTRAST` = 1.2, 1.0 lo spegne, oltre ~1.4 l'argento brucia). Solo le
  miniature degli elenchi; nelle Regular Issues la nitidezza viene dopo `RegularIssueImageTrim`;
  dal 2026-12-26 la miniatura pronta si salva anche su disco (§ Foto più veloci). Valori da
  ritoccare: `THUMBNAIL_SHARPEN_AMOUNT` (sopra ~1.2 compare un alone sui bordi) e `THUMBNAIL_CONTRAST`.
  Punto debole noto: nel ritaglio a fondo trasparente della 1 euro francese 2022 (`RegularIssueImageTrim`
  su sfondo nero) la nitidezza lavora anche sul bordo con alfa parziale: non verificato sul telefono.
  Le due liste hanno la STESSA misura per scelta dell'utente: provato
  68/60 dp con 4 dp tra le card per far stare le 8 monete di una serie in una schermata (calcolo:
  8 × 72 = 576 dp contro ~590 visibili sul suo telefono), poi scartato per tenere le liste
  identiche; **con 80/64 le 8 righe di una serie non ci stanno più tutte insieme** e l'ultima esce
  in parte. A 68 dp i titoli commemorativi su due righe sforerebbero (serve togliere il padding
  verticale della colonna di testo). Scartato il tocco prolungato per ingrandire (un'azione in più
  chiesta all'utente). Il boost di contrasto, scartato in un primo momento perché altera i colori
  reali della moneta, è stato poi provato su richiesta dell'utente e tenuto a 1.2 insieme alla
  nitidezza (vedi (4)). La fascia Home non è stata toccata.
  **(5) Foto grande del dettaglio: solo nitidezza 0.45, niente contrasto** (2026-10-06, su
  domanda dell'utente "ha senso anche nella moneta grande?"). Il problema lì è diverso dalle
  miniature: non la perdita di dettaglio per la RIDUZIONE ma la morbidezza di un INGRANDIMENTO (foto
  BCE commemorative da 270 px in un riquadro di ~840 px sul telefono dell'utente: circa 3 volte; le
  Regular Issues hanno 540 px, circa 1,5 volte). Il contrasto non si applica: a quella grandezza il
  bordo si legge già e alterare i colori reali dell'argento si nota molto di più (e in un'app da
  collezionisti è un difetto). `DetailSharpen` (stesso file di `ThumbnailSharpen`,
  `DETAIL_SHARPEN_AMOUNT` = 0.45) lavora sulla foto alla sua risoluzione ORIGINALE, senza
  ridimensionarla, e lascia l'ingrandimento a Compose: fatta dopo, gli aloni sarebbero larghi tre
  volte. Confronto su tre monete (Germania 2006 chiara e pulita, Finlandia EMU 2009 spenta, Turingia
  2022 scura da 540 px) con 0.4 e 0.6 sulla foto mostrata a 620 px: su quelle da 270 px 0.4 rende più
  definite scritte, stelle e rilievi senza aloni, a 0.6 compaiono contorni più duri; sulla Turingia
  (540 px) la differenza è minima e la nitidezza non schiarisce le ombre. Applicata a
  `CoinDetailScreen` (`CoinHero`) e `RegularDenominationDetailScreen` (dopo `RegularIssueImageTrim`);
  nelle Regular Issues dà poco perché le foto sono quasi sempre da 540 px. Non verificato sul telefono
  con un confronto affiancato.
- **Ingrandimento senza rotella di caricamento**: con `SubcomposeAsyncImage`
  la prima apertura non tornava mai a Success e la rotella girava per sempre
  sopra la foto già visibile. Causa poi chiarita (vedi sotto): `painter.state` è uno `StateFlow`. Solo icona di errore.
- **Stato di `SubcomposeAsyncImage`: `painter.state.collectAsState()`, MAI
  `painter.state.value`.** In Coil 3 `state` è un `StateFlow`: leggerlo con `.value`
  dentro il contenuto non sottoscrive nulla, quindi se la foto arriva DOPO il primo
  disegno (lettura dal disco dopo un avvio a freddo, cache in memoria vuota) la UI
  resta sul segnaposto finché qualcos'altro la ridisegna. Sintomi visti: cerchi
  vuoti o `€` grande nel dettaglio per secondi anche con la foto già in cache (sembrava
  un riscaricamento, ma il log Coil mostrava tutto da DISK in ~100 ms, zero rete),
  e la rotella infinita dell'ingrandimento. Applicato a `CoinListScreen`,
  `CoinDetailScreen` e al vecchio `CoinImageDialog` (tolto il 2026-11-29). Come si è trovato: `EventListener`/`DebugLogger`
  temporanei di Coil + registrazione schermo con adb; se torna un dubbio simile,
  prima guardare se la richiesta è `success` nel log.
- **Transizioni di navigazione: fade-through** (`EuroCoinsNavHost.kt`): uscita 120 ms
  lineare, entrata 420 ms dopo una pausa di 90 ms con `cubic-bezier(0.05, 0.7, 0.1, 1)`
  (la frenata finale è ciò che dà la sensazione "burrosa"). Storia: il default di
  Navigation Compose (700 ms) sembrava un ritardo dopo il tocco -> 280/120 ms -> troppo
  veloce e "a scatti" -> fade-through; l'entrata è stata allungata da 340 a 420 ms su
  richiesta e si può portare a ~500, oltre sembra lenta. Confrontate con un mockup
  animato tre varianti: la terza (fade-through + scorrimento laterale di 24 dp) non si
  distingueva dalla seconda e costa di più (il blur Haze di Browse verrebbe ricalcolato a
  ogni fotogramma), scartata. **Il `Surface` di `MainActivity` usa `background`, non
  `surface`**: nella pausa tra le due schermate si vede il fondo, e col bianco del tema
  chiaro comparirebbe un lampo bianco.
- **Browse ed elenchi si aprono già pieni.** `CoinRepository.coins` e `collectionItems` sono
  `SharedFlow` caldi (`shareIn` `Eagerly`, replay 1) e `BrowseViewModel` / `CoinListViewModel`
  calcolano lo stato iniziale subito (`coinsNow`/`collectionNow`, sul thread principale:
  ~584 monete, pochi ms). Prima lo stato iniziale era vuoto e i dati arrivavano qualche
  fotogramma dopo (griglia vuota o "0 coins" e poi le card di colpo, e un primo tentativo di
  fade dei contenuti girava a scatti sopra il lavoro di composizione). Il ripiego "non
  caricato" (`BrowseUiState.loaded`, `CoinListUiState.loading`) con fade di 220 ms resta
  per quando Room non ha ancora risposto. Lo stato iniziale di `BrowseViewModel` deve
  usare la scheda scelta in Impostazioni: con `BrowseUiState()` predefinito si vedeva
  Years per un istante e poi Countries.
- **Tema: segmented button System / Light / Dark nelle Impostazioni** (Appearance), System predefinito = segue il telefono. `ThemePreference` salva la
  scelta in SharedPreferences (`theme`); `MainActivity` riapplica
  `enableEdgeToEdge` a ogni cambio (altrimenti le icone delle barre di sistema
  seguono il tema del telefono e spariscono con un tema forzato). Scartati:
  pillola nella barra della home (sostituita quando le impostazioni sono state unificate), pillola a due stati (non si tornerebbe a
  "segui il telefono"). L'ordine è System, Light, Dark; "System" e non "Auto" perché è la dicitura di Android e "Auto" farebbe pensare a un cambio a orari.
- **Palette rifatta il 2026-12-19 (ramo `palette`, mockup "ora / nuova" approvato; primo passo del restyling:
  poi bordi e superfici, controlli, Home).** Il resto di questo punto e del successivo è STORIA dove contraddice.
  Fondi quasi neutri (`F3F5F1` chiaro, `0E1211` scuro, card `FFFFFF` / `1A201E`) così il colore lo portano le
  foto; UN colore d'azione, verde-petrolio (`2F6B57` / `86D3B4`), in due intensità: pieno per le azioni, menta
  tenue (`MintLight D3E8DC` / `MintDark 24483C`) per le selezioni al posto del lilla (e del grigio-viola
  predefinito di Material nello scuro); campo prezzo e bordo della finitura spuntata verdi (`PriceField*`, era
  `PurpleField*`); accento oro "nordic gold" (`GoldLight A97A1F` / `GoldDark E2B95C`, era il bronzo), solo
  decorativo (€ dei segnaposto, avviso del designer incerto) più la pillola "Centre slightly magnetic" di Coins
  (con la menta si confondeva col verde dei magnetici). **`onSurfaceVariant` è ora un testo secondario grigio**
  (`56635B` / `A1AEA7`, ~6:1): prima coincideva con l'inchiostro e la pagina non aveva gerarchia; tocca ~85 punti.
  Contorni più chiari (`A9B5AC` / `3D4945`, non oltre: molti filetti li usano al 20-40%). Definiti anche
  `primaryContainer`, `surfaceContainer*`, `outlineVariant`, `tertiary`: senza, Material mette i suoi lavanda.
  Tile scura della Home `1E4A3C`, pillola OWNED su bianco `OwnedBadgeLight 1E5443`, link `245644`, icone dei
  crediti `1C4537`. Verificato sul telefono in chiaro e scuro (Home, Years, All, filtro, dettaglio, Impostazioni);
  non viste: Insights, Regular, pannello di collezione aperto (in Simple mode non si apre), font ingrandito.
- **Bordi e superfici, secondo passo del restyling (2026-12-19, variante A del mockup "ora / A / B").** Le card neutre
  NON hanno più il contorno da 1 dp (righe degli elenchi, `BrowseCard`, `DetailCard` e Hero, `SettingsCard`, righe di
  Catalogs ed Export CSV, card Pro non attiva, scheda del primo avvio): si staccano solo per tono, e per questo il fondo
  chiaro è sceso da `F3F5F1` a `EEF1EC`. **Restano i bordi che dicono qualcosa**: posseduta e finitura spuntata
  (verdi), Pro attivo, Reset (rosso), barra di ricerca flottante, riquadro tratteggiato Developer, foto delle mappe in
  History, riquadri dentro i dialog. **Pannelli rialzati** su `surface`: filtri, Customize, New milestone, classifica
  delle spese, zecche per lettera; **restano sul fondo** il pannello della collezione (commemorative e Regular) e le
  tirature per anno, perché le loro card bianche e il velo `surface` della colonna Total servono a staccarsi da lì.
  **Chip del filtro** (`EqualChip`) pieni di `surfaceContainerHigh`, senza contorno; scelto in menta. Verificato sul
  telefono in chiaro e scuro (Years, All, filtro, dettaglio). Il selettore Years / Countries / All resta bordato: è
  del passo sui controlli.
- **Controlli, terzo passo del restyling (2026-12-19, variante A del mockup "controlli").** **Ogni selettore a segmenti
  è ora `PillSegmented`/`PillSegmentedRow`** (`ui/components/PillSegmented.kt`): traccia piena `surfaceContainerHighest`
  senza bordi né divisori, pillola MENTA (`secondaryContainer`, menta = "scelto" come i chip) che scorre con una molla
  sulla voce scelta, disegnata in `drawBehind` sulla posizione misurata di ogni segmento (vale anche con larghezze
  diverse: `weights`, usati da `SegmentedChoice` delle Impostazioni con le larghezze misurate di prima). Sostituisce
  TUTTI i `SegmentedButton` di Material (Browse e Regular via `ModeSelector`, Impostazioni, schede di Insights col
  lucchetto, Progress, New milestone, Standard/BU/Proof della tabella per zecca): nessuno rimasto. Scartata la pillola
  bianca (B). **Testi in minuscolo con l'iniziale maiuscola**: "Filter" (era FILTER), titoli delle card del dettaglio
  (`SectionLabel`: "Mintages", "Details", "Collection", "About this coin", "About this series" / "About series 1–3";
  ora 15 sp grassetto nel colore del testo, non più maiuscoletto verde spaziato), badge "Owned" e "Common issue",
  intestazioni "Sort"/"Filter" del pannello, "My collection", "Mintages by mint/year", "The backup contains", "This
  removes", "Older copy on Drive", "Debug only". **Il resto di questo file cita ancora i vecchi testi in maiuscolo**: è
  storia. Verificato sul telefono in scuro (Years, dettaglio, Impostazioni, Insights) e in chiaro con font al 130%
  (Statistics, Progress, New milestone a quattro segmenti, Impostazioni): nessun segmento va a capo. **Nel CHIARO la pillola è
  BIANCA con un'ombra morbida** (due rettangoli tenui sotto, non `shadow()`) su una traccia più scura `DCE2DB` e testo
  nell'inchiostro: la menta `D3E8DC` sulla traccia `E4E9E3` quasi non si vedeva (prova sul telefono, proposta accettata
  dal proprietario). Nello scuro resta menta. È la variante B scartata al mockup, ma solo per il chiaro.
- **Home, quarto passo del restyling (2026-12-19, variante A del mockup "Home": tile verde rifinita; scartata la B, card
  chiare con vetrina menta, che toglieva il blocco verde, l'unico elemento personale della Home).** Le schede restano
  verdi piene, stesse misure e stessa riga di dati, ma: **niente velo** dietro le monete (`CoinBand` senza `veil`: la
  fascia più chiara tagliava la scheda in due), le due monete centrali **salgono di 6 dp** (`BandLift`), accanto al
  titolo un **cerchio con la freccia** (`OpenArrow`, solo decorativo: si tocca la scheda), la barra a onda ha il
  **riempimento menta** (`VerdigrisDark`) su traccia al 22% (era bianco su traccia al 45%), e nella barra in alto
  Insights e Impostazioni sono **cerchi tonali** (`FilledTonalIconButton` su `surface`). Verificato sul telefono in
  scuro e chiaro. **Monete centrate** (2026-12-20, richiesta del proprietario): senza il velo, l'avanzo della scheda
  messo tra i testi lasciava ~80 dp vuoti sotto le monete, che sembravano staccate. Ora la fascia prende l'avanzo
  (`weight`, minimo `BandHeight`) e le monete ci stanno al centro, della STESSA misura (calcolata su `BandHeight`, non
  sull'altezza vera); titolo, dati e barra stanno insieme in basso a 14 dp l'uno dall'altro.
- **Home, anello "wavy" al posto della barra "liquido" (2026-12-20, variante B2, dopo tre giri di mockup).** Il
  proprietario trovava la Home "ancora poco moderna" e voleva l'onda in stile Google (lo schermo Download del Play Store:
  anelli attorno alle icone, tratto sottile ondulato per il fatto, traccia piatta e tenue per il resto). **Parere dato**:
  la gerarchia era al contrario ("94 / 613 collected" a 12 sp, il testo più piccolo della scheda, sotto "613 coins" a
  15 sp), la pillola "liquido" da 15 dp sembrava un effetto di dieci anni fa e le monete sembravano adesivi. **Giro 1**:
  A onda lineare (`LinearWavyProgressIndicator` disegnato a mano), B anello con il numero accanto e ombra sotto le
  monete (consigliata), C anello attorno alla freccia (sconsigliata: un anello attorno a un'icona nel Play Store vuol
  dire "sto scaricando"). **Giro 2**, perché "sono proprio le due schede grosse una sull'altra" a non convincere: vetrina
  verde "Coins of the day" + due righe compatte (consigliata: le schede basse erano state bocciate per la pagina vuota,
  qui la riempie la vetrina), due colonne con "Recently added", carosello. **Tutti e tre scartati** ("lasciamo stare"),
  si torna all'onda. **B provata sul telefono**: "le schede sembrano vuote". Misurato: anello e testo a sinistra
  lasciavano vuota la metà destra in basso (la barra prendeva tutta la larghezza), e le monete, limitate dalla
  larghezza a ~104 dp, lasciavano ~45 dp di verde nella fascia da 153 dp. **B2**: numero a sinistra, anello a DESTRA, e
  monete sovrapposte di 30 dp invece di 14 (crescono a ~113 dp, il tetto dato dall'altezza della fascia: né la fascia né
  le schede cambiano misura). Il proprietario ha chiesto di **togliere il cerchio con la freccia** accanto al titolo
  (parere dato: era stato messo perché il blocco verde non diceva "si apre"; ora anello e numero rendono la scheda meno
  decorativa, rischio piccolo; la scheda resta toccabile per intero). Proposti e **scartati** anche i contatori multipli
  (paesi/anni completi, serie complete: tre anelli uguali o un anello grande e due piccoli), con due nodi aperti mai
  decisi: "monete negli anni" delle Regular era ambiguo, e quei traguardi sono di Statistics (Pro). **Tecnica**:
  `CollectionProgressRing.kt`, anello 64 dp, tratto 4 dp a cappucci tondi, onda radiale (ampiezza 1,3 dp a riposo e
  1,9 dp al picco di velocità del riempimento, spenta vicino a 0% e 100% come in Material; lunghezza d'onda 15 dp
  arrotondata a un numero intero di onde sul giro), spazio di 4 dp tra fatto e traccia; a 100% un cerchio pieno e
  liscio. Stesse animazioni di prima (`rememberProgressAnimation`: riempimento e conteggio dal valore mostrato l'ultima
  volta, impulso sul testo; la fase dal 2026-12-28 si ferma, vedi "Barre di avanzamento"). Percentuale intera, mai "100%" con una moneta mancante né "0%" con una
  posseduta (`ringPercentLabel`, `RingPercentLabelTest`); col font di sistema cresce al massimo del 115% (a 130% "59%"
  riempiva già l'anello). **Ombra delle monete** disegnata a mano (sfumatura radiale nera al 34%, spostata in basso del
  14% del raggio), non `Modifier.shadow`: l'ombra di sistema dipende dalla luce del dispositivo e sul verde scuro quasi
  non si vede. La barra "liquido" e il ramo animato di `CollectionProgressBar` sono stati tolti (la barra dritta di
  Years/Countries resta). Verificato sul telefono in scuro, in chiaro e a font 130%. A font 130% la riga dei dati va a
  capo ("2004–2026" e "series" sulla seconda riga): era già così, non toccato.
- **Palette del tema chiaro: grigio-verde, non crema.** Il beige/crema faceva
  sembrare tutto piatto e con poco contrasto tra card e fondo (rapporto ~1.13).
  Ora fondo `BEC8BB` (era `D0D7CE`, scurito per staccare le card), card `FFFFFF` (bianco puro, come le foto BCE), outline
  `8A968A` (era `A9B3A8`), inchiostro `1F2620` (rapporto fondo/card ~1.7). L'outline è anche
  traccia delle barre di avanzamento. Un **lilla** (`LilacLight`, `E2D9F3`) resta
  come piccolo accento su segmento attivo del selettore, chip selezionati e cerchi
  delle monete senza foto (`secondaryContainer`). Tema scuro (riallineato dopo un giro sul telefono: card e fondo erano quasi lo stesso nero, rapporto ~1.07): fondo `0F110B`, card `20231A` (~1.3), outline `4A4F3A` (~2:1 sulle card), bordo 1 dp; la tile Commemorative della Home è verde profondo `2F4A38` (`TileDark`) con testo crema, non più il salvia chiaro `primary` (troppo luminoso), mentre FILTER, spunte, barre e badge restano salvia. La card con la foto resta `Color.White` anche nello scuro (sfondo bianco delle foto BCE). `FilterSheet` usa `background` come il pannello di modifica collezione e gli `AlertDialog` usano `surface` (`containerColor` esplicito): senza, Material metteva il suo grigio-viola `1E1D24`, fuori palette.
- **Card ovunque**: Years/Countries (bordo 1 dp) e **una card bianca per moneta
  nell'elenco** (angoli 14 dp, 8 dp tra le card): senza, le righe stavano
  direttamente sul fondo e l'elenco era piatto. La barra del titolo ha lo stesso
  colore dello sfondo (`appBarColors()`), altrimenti una fascia chiara spezzava
  la schermata.
- **Barra di ricerca flottante nel tema chiaro**: fondo meno opaco del tema scuro
  (0.78 contro 0.84 dopo la riduzione del 10%) perché il blur si veda, ma non meno: a 0.72 il testo sotto si
  leggeva ancora; contorno scuro da 2 dp. Nel tema scuro 0.84 e bordo 1 dp.
- **Ricerca: trova sempre le monete** (2026-12-28; sostituisce "griglie filtrano i contenitori, liste cercano le monete"). La
  vecchia regola restringeva le card di Years, Countries e Values, e chi scriveva "carabinieri" lì finiva in un vicolo cieco
  con il pulsante "Search all coins for…". Ora, da ogni scheda e nei due cataloghi, i risultati prendono il posto delle schede
  mentre si scrive: conteggio, scorciatoie, monete, e in fondo UNA riga con quante ce ne sono nell'altro catalogo
  (`OtherCatalogRow`: apre la stessa ricerca di là, "indietro" riporta di qua). Dentro un elenco già aperto (anno, paese,
  taglio) si cerca solo lì, come prima.
  - **Regola** (`data/Search.kt`, funzioni pure, `SearchTest` sui dati veri): tutte le parole, dall'INIZIO della parola, senza
    accenti né apostrofi, in inglese e italiano. Numeri di 1-2 cifre solo interi; un taglio ("1 cent", "20 centesimi") e una serie
    ("serie 2") scritti per intero valgono come una cosa sola: con `contains`, "1 cent" trovava i centenari. Nelle commemorative
    "2 euro" le trova tutte, un altro taglio nessuna. Nell'elenco di un taglio il taglio non si cerca (`inTaglioList`).
  - **Scorciatoie** (`searchShortcuts`, al massimo 4): il paese se tutte le parole che non sono un anno stanno nel nome, l'anno
    con 4 cifre (due card se c'è l'emissione comune), il taglio per intero.
  - **I risultati sono un elenco a parte** (`foundCoinsViewModel`, `RegularIssuesViewModel.found`) con lo STESSO filtro e ordine
    della scheda All. Cercando dentro la scheda, svuotando il testo non si sarebbe più trovata dov'era. Le schede tolte dallo
    schermo tengono lo scorrimento in un `SaveableStateHolder`; la barra è UNA per schede e risultati, o il campo perderebbe
    il cursore alla prima lettera.
  - La ricerca sta nel `SavedStateHandle`: resta se Android chiude l'app in sottofondo.
  - **Anche nelle descrizioni** (2026-12-28, dopo mockup; `data/DescriptionSearch.kt`): "cavallo" trovava una moneta sola, ma altre sei ce l'hanno
    disegnato sopra. I risultati di sempre restano identici e per primi; sotto, dopo il titoletto "Nella descrizione · N"
    (`DescribedHeader`), quelli che hanno la parola solo lì. Vale da ogni scheda, nei due cataloghi e dentro un elenco aperto.
    Regola: nelle descrizioni contano le parole da 4 lettere in su; i numeri e i nomi dei paesi si cercano solo in titolo, paese e anno
    ("italia 2014" resta di 2 monete); le parole comuni ("stelle" sta in 545 monete su 616) non si pretendono e non trovano niente. Comune = in
    più di un testo su 10, contando una volta il testo uguale delle emissioni comuni; nelle ordinarie su 5, perché un soggetto vale spesso per otto
    tagli. Nelle ordinarie solo il testo del singolo taglio, mai quello della serie: li farebbe uscire tutti e otto. Dal 2026-12-31 le regole sono cambiate: § Ricerca nelle descrizioni.
    `DescriptionIndexes` prepara le parole in sottofondo quando si apre un catalogo. Con il titoletto in mezzo la posizione di una riga la dà
    `listIndexOf`; l'elenco del dettaglio a pagine invece è uno solo.
- **Lista delle mancanti** (2026-12-28, dopo mockup, **gratis** per scelta del proprietario; `data/MissingList.kt`): con il filtro Mancanti, "Condividi"
  a destra del conteggio apre il pannello di Android con un testo semplice. Contiene le monete che si vedono, filtro e ricerca compresi (la ricerca è
  scritta nella seconda riga). Commemorative per anno o per paese come l'elenco; ordinarie sempre per paese, una riga per serie con i tagli in fila.
  Mai tagliata: chi la riceve crederebbe che le altre non manchino; intera sta sotto i 60.000 caratteri. Il file CSV resta nel Pro.
  - **Indietro** (gesto, tasto, freccia in alto): tastiera, poi ricerca, poi pagina. Non un `BackHandler` nella pagina: tra due
    gestori accesi risponde l'ultimo registrato, e l'ordine cambia tornando dallo sfondo. `BackDragHandler` resta l'unico e
    chiede alla pagina mostrata (`InterceptBack`). Provato sul telefono anche dopo lo sfondo.
- **Ordina e Filtri: due cerchi uguali** (2026-12-28; prima un pulsante "Filter" con dentro anche l'ordine). 48 dp, solo simbolo,
  pallino su quello non al predefinito. Pannello Filtri (`CollectionFilterSheet`): una scelta sola, si chiude da sé, tranne con
  "Owned" che mostra le finiture; niente azzeramento. Pannello Ordina (`SortSheet`): "Reset" non tocca i filtri. Nell'elenco di
  un taglio c'è un ordine solo e il cerchio Ordina non c'è. **Dal 2026-12-29** (proprietario) il pallino resta solo sui filtri:
  avverte che mancano delle monete, mentre cambiando l'ordine non sparisce niente. I Filtri hanno "Reset" come Ordina: vale "Tutte" (toglie anche le
  finiture) e chiude il pannello; in Ordina resta aperto. "Reset" compare solo se c'è qualcosa da rimettere com'era, anche in "Personalizza" (prima si
  spegneva in grigio). In italiano era "Azzera", la parola che nelle Impostazioni cancella la collezione: lì resta (`reset_confirm`). Il filtro acceso è scritto in una pillola menta con la X
  (`ActiveFilterPill`) nella riga del conteggio; nelle griglie ha una riga sua, solo con un filtro acceso.
  Scartati: All / Owned / Missing in vista sotto le schede ("non mi convince far uscire un filtro dalla schermata di filtri") e
  il nome del filtro sul pulsante.
  Scartati anche un filtro per le emissioni comuni e trovarle scrivendo "comune" (proprietario, 2026-12-28): sono 85 monete in 5
  emissioni, e in Years hanno già la loro card con l'avanzamento.
  Trappola: accendendo un filtro la griglia restava agganciata alla prima card e la pillola finiva nascosta sopra. Rifare solo lo
  stato di scorrimento non basta, `CardGrid` rifà la griglia intera.
- **Rifiniture dopo il giro in tema chiaro e scuro**: (a) il segnaposto del dettaglio senza
  foto (allora `CoinHeroFallback`, ora `HeroPlaceholder`, tondo lilla): l'icona aveva `fillMaxWidth(0.4f).aspectRatio(1f)` in QUESTO ordine, prima era invertito
  e il `€` riempiva tutta la card spingendo fuori il messaggio "Image not yet published by the
  source" (invisibile in entrambi i temi); (b) titoli di sezione delle Impostazioni 20 sp Bold,
  sopra i titoli delle voci (17 sp), che prima erano quasi uguali; (c) titoli dei dialog con
  `DialogTitle` (`components/DialogTitle.kt`, 20 sp Bold) invece del default Material da 24 sp a
  peso normale; (d) pillola "COMMON ISSUE" a 9 sp (era 8): a 10-11 sp toccava o copriva l'anno
  "2022" della card, non c'è spazio in quell'angolo. Poi sistemati: bordo della barra di ricerca nello scuro (1.5 dp al 40%, era 1 dp al 15%), bordo delle righe del pannello di modifica viola come le pillole del dettaglio (era `secondary` bronzo, che sul lilla sembrava rosato), padding inferiore della card COLLECTION 6 dp (era 16: sotto "Edit collection" c'era il doppio dello spazio che sopra). Bandiere con bianco (Cipro, Estonia) sulla card bianca nel chiaro: valutate e lasciate com'erano su decisione dell'utente.
- **Raggi dei bordi a tre livelli**: 22 dp per le card "grandi" (tile della Home `CardShape`, card con la
  foto del dettaglio), 14 dp per tutte le altre card (elenco, Impostazioni, backup, card del dettaglio,
  righe del pannello di modifica, card di Browse: `BrowseCard` ha `shape` esplicito, prima usava il
  default Material da 12 dp), pillola (`RoundedCornerShape(50)`) per finiture e pulsanti. Prima c'erano
  12, 14, 16 e 24 fianco a fianco senza un criterio. Elementi interni piccoli (10 dp del box di stato
  del backup, 7 dp delle caselle, 12 dp del campo prezzo) restano: sono annidati, non card.
- **Font di sistema ingrandito (prova a 130%, `adb shell settings put system font_scale 1.3`, poi
  riportare a 1.0)**: quattro rotture trovate e sistemate senza cambiare nulla a 1.0: "Restore" a una
  riga sola con padding 12 dp (`maxLines = 1`, `softWrap = false`: andava a capo come "Restor/e"),
  riga di statistiche della tile Home fino a 2 righe (`maxLines = 2`: l'intervallo di anni veniva
  tagliato), titolo delle tile Home con `padding(end = 8.dp)` verso la pillola "Coming soon" (ora
  può andare a capo, non la tocca), pillola "COMMON ISSUE" che NON scala con il font
  (`CompositionLocalProvider(LocalDensity ... fontScale = 1f)`: cresceva e copriva l'anno). Restano
  accettabili: titoli dell'elenco tagliati a una riga (card da 80 dp fissi) e email accorciata.
  Non verificati: landscape, TalkBack, schermi molto piccoli.
- **Tipografia: serif solo per l'identità "catalogo", sans per tutto il resto**
  (`Type.kt`; via di mezzo scelta dopo mockup, su suggerimento di un altro assistente
  di rimuovere quasi tutta la serif: la serif su numeri e titoli grandi non è un
  problema di leggibilità e dà il carattere numismatico all'app). Serif =
  `titleLarge` (titolo delle barre in alto, "Euro Coins" compreso) e `headlineMedium`
  (anni grandi delle card Years). Sans = `titleMedium`, corpo, etichette e
  `labelSmall` (i contatori "27 / 36 collected" erano monospace). I `titleLarge`
  che NON sono barre (tile Home, invito backup, "Filter & sort") passano da
  `.copy(fontFamily = FontFamily.Default)`. Pesi alti (headlineMedium e titleLarge
  Bold, titleMedium e labelLarge SemiBold): un serif Medium risultava sottile.
  - **Il serif è Fraunces 9pt SemiBold (2026-12-20, ultimo passo del restyling, ramo
    `palette`)**. Prima era `FontFamily.Serif`, cioè Noto Serif di sistema. Mockup inline
    con barra "Euro Coins", titolo "Commemorative", anno "2026" e taglio "50 cent", in scuro e
    chiaro, contro: Noto Serif (oggi), **Fraunces**, Newsreader, Source Serif 4, DM Serif
    Display, Instrument Serif e "tutto sans" (Roboto Bold). Perché Fraunces: è l'unico con
    un carattere "da moneta" (grazie morbide, cifre piene, come le scritte incise e i vecchi
    cataloghi) pur essendo disegnato di recente; sta su due stili soli, quindi la
    personalità non stanca. Scartati: Newsreader e Source Serif 4 (in SemiBold a 21 sp
    quasi uguali a Noto Serif: 100-450 KB per una differenza che non si vede); DM Serif
    Display e Instrument Serif (solo Regular, filetti sottilissimi: lo stesso difetto del
    serif Medium; Instrument in più da rivista di moda); tutto sans (già scartato, l'app
    perde l'unica nota numismatica). **Taglia ottica 9pt e non 72pt** (i file statici
    esistono solo a 9, 72 e 144 pt; secondo mockup con le due): il 9pt ha meno contrasto,
    regge meglio nel tema scuro e con il font al 130%. **SemiBold e non Bold**: il SemiBold
    di Fraunces ha già la presenza del Bold di Noto; gli stili chiedono SemiBold, e siccome
    la famiglia ha UN solo file non c'è grassetto sintetico. **Il file**:
    `res/font/fraunces_9pt_semibold.ttf`, 107.888 byte, scaricato (sì del proprietario) dal
    repository ufficiale `github.com/undercasetype/Fraunces` (`fonts/ttf/Fraunces9pt-SemiBold.ttf`)
    in una cartella vuota e controllato: stesso hash git del file nel repository
    (`a8e7dfd0`), TrueType, licenza SIL OFL 1.1 (copyright e licenza sono nei metadati del
    file, come chiede l'OFL; l'app non ha una schermata delle licenze). Non i font
    scaricabili di Google Play Services: servirebbe la rete al primo avvio. Google Fonts
    offre solo il file variabile (360 KB). **Verificato sul telefono** (build debug): Home,
    Years e Values in scuro e chiaro, e a font 130% Home, Years, Countries, schermata del
    paese e la barra lunga "Belgium · Series 1" (entra intera). A 130% i titoli grandi
    crescono poco (Android scala meno i corpi grandi). Non provati: barre ancora più lunghe
    ("Netherlands · Series 2" può troncarsi con l'ellissi come prima), la release R8.
  - **Fraunces anche nei titoli delle due schede della Home (2026-12-23, variante A dopo mockup)**:
    il proprietario ha notato che "Euro Coins" sembrava di un altro font. Era vero: nella Home era
    l'unica scritta in serif, piccola, sopra due titoli più grandi in sans, e "Commemorative"
    cambiava font aprendo la scheda. Ora `CardContent` usa `headlineMedium` (stessi 26 sp di prima);
    numeri, percentuali e righe di dati restano sans. **La scritta "Euro Coins" resta**: toglierla
    (variante B) non libera spazio, perché la barra serve a Insights e Impostazioni, e lascia un
    vuoto a sinistra; un totale delle monete al suo posto ripeterebbe le due schede. Verificato sul
    telefono (build debug) in scuro, in chiaro e a font 130%: titoli su una riga, layout invariato.
- **Dettaglio moneta = Hero card (foto + titolo) + tre card bianche + crediti in
  una riga** (`CoinDetailScreen.kt`, deciso dopo una lunga serie di mockup). Tutte le
  card sono **bianche** (`colorScheme.surface`; la Hero è `Color.White` fisso perché
  le foto BCE hanno sfondo bianco puro) su fondo grigio-verde, 12 dp tra l'una e
  l'altra; scartate le card grigio-verdi (`surfaceVariant`): il contrasto card/fondo
  scendeva. Il paese non c'è (è nell'header).
  - **La collezione subito sotto la foto (2026-12-28, ramo `claude/coin-page-225d3a`; vale più di ciò che segue)**, uguale in
    commemorative e ordinarie. "Aggiungi alla collezione", l'azione più importante, stava dopo tirature e dettagli, fuori dallo
    schermo. Ordine nuovo: foto e titolo, collezione, tirature e dettagli, "Su questa moneta", fonti (`CollectionBlock.kt`).
    **Moneta che manca**: solo il pulsante pieno, senza card, titolo né "Non ancora in collezione". **Moneta posseduta**: card
    con bordo verde, "In collezione" e "Modifica" sulla prima riga (in Simple mode "Rimuovi"; con dettagli chiede conferma come
    prima), poi anni, zecche, voci e nota; le voci sono separate da un filetto e non hanno più il loro riquadro (due bordi verdi
    uno dentro l'altro). Segnata solo con il tocco, la card è alta come il pulsante e la pagina non si sposta. A TalkBack l'azione dice
    "Modifica collezione" / "Rimuovi dalla collezione". Tolta la pillola "Posseduta" dalla foto (`HeroOwnedBadge`): copriva
    l'angolo e lo stato ora è scritto subito sotto.
    **Misura della foto** (`heroPhotoSize`, con test): intera, e si stringe solo di quanto serve per far vedere quella riga senza
    scorrere, mai sotto 180 dp; se non bastano resta intera e si scorre. Conta solo schermo e titolo, mai la collezione né la foto che
    arriva, quindi non cambia davanti agli occhi. La pagina aspetta anche le voci di collezione (`items` null finché non sono
    lette), o "Aggiungi" lampeggerebbe su una moneta posseduta.
    **Scartati** dal proprietario o nei mockup: pulsante nell'angolo della foto (copre la moneta), pulsante fisso in basso (toglie
    spazio e resta fermo mentre la moneta cambia), tirature a righe con FDC e FS per intero e zecca e autore in riga ("Lascia le
    sigle": quel pannello resta com'è). **Provato sul telefono** con la copia (debug): chiaro e scuro, italiano e inglese, titolo di 5
    righe, zecche tedesche, tre anni, doppioni con nota, aggiunta dal pannello, Simple mode con e senza dettagli, caratteri 1.3 e 2.0,
    schermo 360x640 dp (lì, con caratteri 1.3 e titolo lungo, la foto scende a circa 220 dp e le vicine restano intere). Non provati: TalkBack
    acceso (solo l'albero di accessibilità), fluidità su una release, Grecia "2002 EFS", oltre 8 anni.
  - **Hero**: foto a tutta larghezza della card (padding 12 dp) e titolo sempre
    intero sotto (`titleMedium` Bold, centrato, 2-3 righe). Scartati: titolo con
    ellissi + espansione con freccia (complessità inutile) e titolo fuori dalla card.
    **Stato "posseduta" in alto** (2026-10-06, variante A dopo mockup): `HeroOwnedBadge`, la stessa
    pillola `✓ OWNED` della card COLLECTION, sull'angolo in alto a destra della foto (anche nel
    dettaglio taglio Regular), perché la card COLLECTION sta ~1.700 px sotto e chi arrivava da una
    lista non vedeva se la moneta era posseduta senza scorrere. Sta DENTRO la pagina, quindi segue lo
    swipe del pager senza altro (verificato). **Sempre con i colori del tema chiaro** (`OwnedBadge(dark
    = false)`: verde `2F4A38`, testo bianco): la Hero è bianca fissa anche nello scuro e la versione
    scura (salvia chiaro) su bianco si leggerebbe male. La moneta è un disco inscritto nel quadrato
    della foto, quindi l'angolo è libero (a distanza ravvicinata ma senza sovrapposizione, visto sul
    telefono). Scartati: **B** solo spunta tonda (senza testo, si confonde con la casella delle
    liste), **C** pillola nella barra accanto al contatore (stretta con titolo e "1 / 584" e
    richiede di portare lo stato della pagina corrente fino alla `TopAppBar`), **D** pillola più
    bordo verdigris sulla Hero (secondo segnale per la stessa informazione). Non verificato nel tema chiaro.
    **Riga della licenza** (`FooterLine`): su UNA riga. Andava a capo lasciando "use)" da solo; un primo
    tentativo con `LineBreak.Heading` (interruzione bilanciata) la spezzava in due righe uguali, ma la
    causa era il margine: `SourceCredits` dava 8 dp per lato alla colonna (oltre ai 16 dp della pagina) e la
    riga ("License: Copyright of the issuing mint (editorial use)", ~330 dp a 13 sp) non stava nei 327 dp.
    Ora il margine sta solo sulla riga delle fonti. Con un credito in coda va comunque a capo; `Heading`
    resta per quel caso. Verificato sul telefono (Croatia).
  - **Etichette di sezione** identiche: `MINTAGES`, `COLLECTION`,
    `ABOUT THIS COIN` (`SectionLabel`: `labelLarge` Bold, maiuscolo, `linkColor()`). **Si chiamava
    "HISTORICAL NOTES", rinominata il 2026-10-04** per uniformarla alle Regular Issues: il testo
    BCE di una commemorativa descrive il disegno e le iscrizioni ("The design shows a
    CARABINIER…"), lo stesso genere dei testi Numista dei tagli, non storia; il nome veniva dal
    campo `noteStoriche`. Stessa etichetta nel dettaglio taglio; la serie è "ABOUT THIS SERIES" o
    "ABOUT SERIES 1–3".
  - **Tipografia solo sans** in questa schermata: `titleMedium` era serif
    e `labelSmall` monospace: `sansTitleMedium()` e `.copy(fontFamily = FontFamily.Default)` lo
    imponevano localmente; ora il tema è già sans su quegli stili e restano solo ridondanti.
  - **MINTAGES**: tre colonne di larghezza UGUALE (`weight(1f)`), cifra sopra ed
    etichetta sotto centrate sull'asse della propria colonna, senza filetti; cifre
    tutte nello stesso stile (`"tnum"`, mai ridotte anche per `12,600,000`).
    Provati `SpaceEvenly` con colonne larghe quanto il contenuto (decentrato: la
    colonna più larga sposta il baricentro) e i filetti (stringevano le cifre).
    Standard/BU/Proof mostrano le tirature per finitura da Numista quando
    esistono, "—" quando mancano (mai una riga nascosta: non si sa se "manca il dato"
    o "la moneta non ha mai avuto quella finitura"). Niente quarta riga "Other" per
    ora — vedi § dataset e § Backlog.
  - **DETAILS** (zecca fisica, incisore, disegnatore): stessa card di MINTAGES, sotto
    un `HorizontalDivider` leggero (`outline` al 40%) — non una card a parte (risparmia
    bordo/padding, e MINTAGES aveva già un blocco opzionale sotto i numeri, l'avviso sul
    contingente autorizzato). **Non una griglia a 3 colonne pari** come Standard/BU/Proof
    sopra (scartata dopo un mockup): con un solo campo presente si sbilanciava, e i nomi
    di zecche istituzionali lunghe (es. Lettonia, coniata da una zecca tedesca in
    subappalto: "State Mint of Stuttgart / State Mints of Baden-Württemberg") si
    schiacciavano in un terzo di card. Scartata anche la variante a righe impilate
    (etichetta sopra, valore sotto, larghezza intera per tutti e tre): risolveva la
    leggibilità ma triplicava l'altezza della card e rompeva la coerenza visiva con la
    griglia di MINTAGES appena sopra. **Scelta finale, ibrida**: Mint su una riga intera
    (`ValueLabel`, l'unico campo davvero lungo) + Engraver/Designer affiancati in 2
    colonne sotto (nomi di persona, quasi sempre corti) — una sola riga in più rispetto
    alla griglia a 3, non il triplo. Engraver e Designer sono ruoli DISTINTI (chi ha
    inciso il conio contro chi ha ideato il soggetto), mai l'uno il ripiego dell'altro —
    vedi § dataset. **Zecca = nome del paese della zecca** (`MintNames.kt`, `mintCountry()`:
    "Rome" → "Italy", "Monnaie de Paris" → "France", "Royal Dutch Mint" → "Netherlands",
    "Kremnica" → "Slovakia", "Royal Mint" → "United Kingdom"...), non il testo grezzo che
    mescolava città, istituzioni e nomi lunghissimi. Scelto il nome del paese e non
    l'aggettivo ("Italian"): prima implementato con gli aggettivi, poi cambiato su richiesta
    (coerenza con `displayCountry()`); il prezzo è che "Germany" su una moneta lettone si
    confonde col paese emittente, ma è la scelta dell'utente. Senza la parola "Mint" nel
    valore: l'etichetta DETAILS già la dice. Risponde a "dove è stata coniata", non a chi ha
    emesso: Vaticano e San Marino → "Italy", Lettonia → "Germany". Zecche multiple (unite
    dalla pipeline con "; ") → paesi distinti dopo la mappatura, separati da ", ": le 5 zecche
    regionali tedesche (mintmark A/D/F/G/J, su ogni moneta tedesca) collassano da sole in un
    solo "Germany", per questo non esiste più il conteggio "N mints". **Le stringhe grezze
    restano in `zeccaFisicaRaw` e nel dataset della pipeline** (la mappa agisce solo in
    visualizzazione: servono per usi futuri, es. zecca per anno); una zecca non in tabella
    compare grezza e `MintNamesTest`/`RegularIssuesAssetTest` falliscono finché non si aggiunge
    una riga. Il lato comune europeo
    (incisore/disegnatore quasi sempre "Luc Luycx") resta fuori: valore quasi nullo
    ripetuto su 584 monete.
  - **COLLECTION** (`CollectionCard`): non posseduta = card bianca, messaggio
    centrato e "Add to collection" pieno (48 dp, l'unica azione piena); posseduta =
    card bianca con **bordo verdigris da 2 dp** (`colorScheme.primary`, come badge OWNED e spunte: verde = "posseduta"; era viola `PurpleField*`, cambiato su richiesta lasciando lilla le pillole delle finiture), badge `✓ OWNED` verde
    scuro in alto a destra, **solo le finiture possedute** (una riga per finitura: nome a
    sinistra in colore normale del testo, prezzo in grassetto viola a destra, `—` se
    assente o 0.00) e "Edit collection" (TextButton compatto) a destra. **Riga SOLO
    bordo** (2 dp pieno, non più al 40% di opacità), fondo bianco come il resto della
    card: prima era `LilacLight` a tutta pillola, un terzo blocco di colore pieno nella
    stessa card che ha già il bordo verde e il badge OWNED — "pesante" secondo l'utente,
    cambiato su richiesta (stesso trattamento della card spuntata in `CollectionSheet`,
    sotto). **Angoli a 14 dp, non più pillola ovale** (`RoundedCornerShape(50)`): nell'app
    la pillola è riservata a controlli azionabili ed etichette/badge (pulsanti, FILTER,
    selettore tema, OWNED, COMMON ISSUE), mai a un dato statico non cliccabile — la riga
    finitura+prezzo non lo è (solo "Edit collection" apre il pannello), e la pillola
    suggeriva "si tocca" quando non era così. Ora stessa forma della `FinishCard` del
    pannello di modifica, che mostra lo stesso dato (finitura+prezzo) in modo editabile:
    la card letta e quella modificabile hanno finalmente la stessa forma. Scartati: sfondo
    verde pieno (alternava colori tra le card), righe non possedute tratteggiate,
    pulsante Edit a tutta larghezza.
  - **ABOUT THIS COIN** (già HISTORICAL NOTES): `bodyMedium` 14 sp / 20 sp, `TextAlign.Justify` con
    `LineBreak.Paragraph` e `Hyphens.Auto` (bordo destro regolare; la sillabazione
    spezza anche "Croa-tia", dizionario di sistema). 4 righe con ellissi e "Show
    more ∨" / "Show less ∧" centrato in fondo, visibile solo se il testo è
    troncato. **Animazione fatta a mano** (495 ms `FastOutSlowIn`), NON con
    `animateContentSize`: in chiusura il testo tornava subito a 4 righe e le righe
    in più sparivano di colpo lasciando uno spazio vuoto che si restringeva (lo
    scatto). `showFull` tiene il testo a righe piene finché l'altezza animata non
    arriva alle 4 righe. In espansione un `LaunchedEffect` scorre la pagina a ogni
    fotogramma per **centrare la card** nella zona visibile (se è più alta, il bordo
    superiore resta a filo). Scartati: `BringIntoViewRequester` con ritardo fisso e
    `BringIntoViewSpec` lenta (scatto finale), e "scorri solo se il bordo inferiore
    esce" (su schermi alti non scorreva mai).
  - **Crediti** (`SourceCredits`, lo stesso formato delle Regular Issues): `Source: ECB ↗  Data:
    Numista N#… ↗` e sotto `License: … · Credit: …`. "Source" = testo e immagine BCE (link
    all'immagine, icona `OpenInNew`, `linkColor()`); "Data" = tirature, zecca e incisore, che
    sono Numista: l'attribuzione con N# mancava (la regola dei Termini API §4), il campo
    `Coin.numistaId` (colonna dalla v8, `numista_id` in `coins.json`) serve a questo. Le poche
    monete senza abbinamento Numista non hanno la voce "Data". La licenza resta il testo vero
    (non "Public domain"). **Leggibilità sul fondo chiaro** (2026-10-06): i crediti stanno sul
    fondo grigio-verde, non in una card bianca, e nel tema chiaro erano l'unico testo piccolo (12 sp,
    peso normale) scuro su un mezzo tono. Misurato sullo screenshot del telefono: testo ~9:1
    (inchiostro `1F2620` su `C0C8BC`) contro ~15:1 nel tema scuro, icone di link ~5:1 contro ~8:1; sopra le
    soglie WCAG, ma nel chiaro "affondavano" (il problema è il peso visivo, non il colore). Ora testo
    **13 sp Medium** (`SourceCredits`, `FooterLine` per la licenza, e la riga "Series text: …" di
    `RegularIssueCountryScreen`, stesso fondo) e icone **16 dp** con `creditIconColor()`
    (`LinkColor.kt`, verdigris `253A2D`, ~7:1; nel tema scuro resta il primario). `linkColor()` non è
    stato scurito: serve anche alle etichette di sezione e ai pulsanti testuali nelle card bianche,
    dove va bene. Scartati: un inchiostro più scuro (da 9 a 11:1, esce dalla palette) e, come
    ripiego se non bastasse, i crediti in una card bianca (15:1 come il resto, ma un blocco più
    pesante di quanto serva a una riga di fonti). Non verificato con uno screenshot reale del tema scuro.
  - Tocco sulla foto per ingrandirla: non c'è nel dettaglio (solo nell'elenco).
  - **Nitidezza leggera sulla foto grande** (`DetailSharpen`, 0.45, alla risoluzione originale
    prima dell'ingrandimento; niente contrasto): vedi § Decisioni di prodotto, "Visibilità delle
    miniature", punto (5).
- **Nomi paese in inglese** presi da `zeccaRaw`, non tradotti nell'app. (Superata il 2026-12-26: vedi § Lingua.)
- **STORIA dal 2026-12-20**: la barra "liquido" descritta qui sotto non c'è più, sostituita dall'anello "wavy"
  (punto "Home, anello wavy" più sopra); restano le sue animazioni (`rememberProgressAnimation`) e le ragioni dei tempi.
- **Barra "x / y collected" della home: animata, con onda vettoriale disegnata a
  mano** (`CollectionProgressBar.kt`/`rememberProgressAnimation`), non il
  `LinearWavyProgressIndicator` ufficiale di Material 3 (esiste solo dalla 1.4,
  ancora alfa; questo progetto è fermo alla 1.3.2 in cache, build sempre
  `--offline` — servirebbe rete per aggiornare la libreria in tutta l'app).
  Tre casi gestiti: primo avvio (`lastShownOwned` nullo nel `HomeViewModel` →
  parte da 0), si torna alla home nello stesso processo (si anima solo la
  differenza dal valore mostrato l'ultima volta, salvato nel ViewModel, non in
  un `remember` che sparirebbe uscendo dalla schermata), il valore cambia a
  schermata aperta (stesso trattamento). "Resume da RAM" non ha bisogno di
  codice: finché il processo resta vivo l'Activity non viene distrutta.
  **Forma attuale: barra "liquido" sottile.** Il testo sta in una `Row` SOPRA la
  barra ("77 / 584 collected" a sinistra, percentuale a un decimale a destra,
  "13.2%"), la barra è un `Canvas` alto **15 dp** con angoli da 7.5 dp (clip
  sull'intero Canvas, traccia vuota compresa) e dentro **due onde** che sono
  percorsi CHIUSI (superficie sinusoidale + curva di raccordo a destra di 8.75
  dp, non un taglio verticale; ampiezza smorzata al 35% negli ultimi 12.5 dp): una frontale
  piena e una di sfondo al 38% della stessa tinta, sfasata di 90° e a 0.7× di
  velocità (parallasse). Sostituisce la barra da 22 dp con testo sotto
  (troppo alta e pesante nella tile) e, prima ancora, un tratto sinusoidale
  con `stroke` e un riflesso scorrevole (scartato: non era l'onda vettoriale
  richiesta). Stati limite: a 0% nessun percorso (una cresta sul bordo vuoto
  sembrava una sbavatura), a 100% riempimento pieno con gli angoli del clip.
  **Un solo `Path` riusato** (`remember`) con `reset()` a ogni disegno: niente
  allocazioni per fotogramma. Tutto ciò che varia per fotogramma (fasi,
  valore, agitazione) è letto dentro il blocco di disegno, non nella
  composizione: la barra si ridisegna senza ricomporre. Il testo usa
  `onPrimary` (`labelColor` passato dalla home): 5.9:1 nel tema chiaro e 6.2:1
  nello scuro, mentre `onSurface` darebbe 2.6:1 e 2.0:1 perché la tile è
  colorata, non una superficie — `onSurface` richiesto due volte, rifiutato
  due volte con i numeri.
  **Ampiezza legata alla velocità reale** del riempimento: `agitation` =
  |velocity| / velocità di picco attesa (2.75 × differenza / durata, la
  pendenza massima della FastOutSlowIn), quindi un salto di 1 moneta e uno da 0
  a 77 si agitano allo stesso modo relativo; continua perché la curva ha
  derivata nulla a inizio e fine. Ampiezza 1.25 dp a riposo e 1.9 dp al massimo
  (scelta dell'utente: la differenza tra "in salita" e "ferma" è poca, l'onda
  a riposo continua a scorrere piano — fase infinita con
  `rememberInfiniteTransition`, non si appiattisce più a linea dritta come
  nel giro precedente; costo: un ridisegno continuo di un Canvas piccolo
  finché la home è visibile, il frame clock si ferma da solo in background).
  **Altezza 15 dp = i 12 dp originali +25%, con TUTTA l'onda in proporzione**
  (ampiezze, lunghezza d'onda, curva del bordo, smorzamento, angoli): l'utente
  ha visto un mockup del +50% (18 dp) e ha scelto di restare a 15, perché 18 dp
  si avvicina alla pillola da 22 dp già giudicata troppo pesante nella tile.
  Per cambiare ancora l'altezza scalare TUTTE le costanti `Wave*` insieme, non
  solo `WaveBoxHeight`. "Larghezza" nel senso di spessore, non orizzontale: in
  orizzontale la barra occupa già tutta la tile.
  Lunghezza d'onda FISSA in dp (`WaveWavelength`, 20 dp, non proporzionale alla
  larghezza — con "N creste sull'intera barra" a inizio riempimento si
  vedeva una sola gobba, perché nella parte colorata ci stava meno di una
  lunghezza d'onda intera). Years/Countries restano con la barra dritta di
  Material (`animation = null`): centinaia di onde insieme sarebbe rumore.
  **Temporizzazione**: riempimento `FastOutSlowInEasing` (1100 ms al primo
  avvio, preceduto da un'attesa di 450 ms dopo che i dati sono pronti, perché
  l'animazione di apertura dell'app ne copriva l'inizio; 600 ms per un
  aggiornamento, senza attesa); fase dell'onda `LinearEasing` (1800 ms a
  ciclo — valori più bassi provati e scartati, "vibravano"); pulse finale
  (`EmphasizedEasing`, cubic-bezier 0.2,0,0,1) **solo sul testo**, non sul
  `Canvas`: scalare in verticale un disegno che contiene un'onda la stira per un
  istante, ed è quello il "salto"/"sobbalzo" segnalato una volta
  dall'utente, non un difetto della sinusoide.
  **Nota sul processo**: l'utente chiede un mockup di ogni modifica grafica
  PRIMA del codice (vedi memoria), e i mockup animati vanno fatti col pulsante
  "Riavvia animazione" (era sparito in un giro e l'ha richiesto).
- **Swipe tra le schede** (2026-12-25, approvato senza mockup: un gesto si giudica sul telefono). Commemorative, Regular
  Issues e Insights hanno un `HorizontalPager` piatto (niente "mazzo", quello è del dettaglio), senza giro continuo né
  indicatori; la pillola del selettore segue il dito (`position` di `PillSegmentedRow`, letta nel disegno; senza, la
  pillola scorre con la sua molla come prima: Impostazioni, Statistics e dettaglio non cambiano). **Comanda solo il
  pager** (`rememberTabPagerState`): il ViewModel riceve la scheda a movimento finito e non la rimanda indietro,
  altrimenti un tocco da Years ad All passerebbe per Countries e rimbalzerebbe. Etichette, barra di ricerca e filtri
  cambiano a metà strada (dopo un tocco, subito sulla destinazione); al cambio la tastiera si chiude. Ogni scheda ricorda
  lo scorrimento, anche in Insights (prima ripartiva dall'alto); "Search all coins" riporta invece la lista All in cima
  (`scrollResetKey`). In Insights nessun conflitto: nelle tre schede non c'è nulla che scorra di lato, e Statistics da
  Free resta sfocata anche a metà gesto. Ogni pagina resta sorgente di Haze per conto suo (più sorgenti nello stesso
  stato): il vetro sfoca anche durante lo scorrimento. Release R8 firmata con la chiave di debug: meno dell'1% di
  fotogrammi in ritardo, anche verso All con 616 monete, quindi niente pagine precomposte. (Dal 2026-12-26 le schede di Insights sono due: Statistics è una pagina a sé.) **Trappola nelle prove**:
  `adb shell "run-as … sh -c 'cat > shared_prefs/…'"` resta in attesa di input e blocca la chat; le preferenze si
  scrivono con `adb push` in `/data/local/tmp/` e `run-as … cp`, ad app chiusa.

### Correzioni dalla revisione (2026-12-27)

Una chat ha riletto tutta l'app prima del .aab e il proprietario ha chiesto di correggere tutto ciò che aveva trovato.

- **Crash alla riapertura**: Android chiude l'app in sottofondo mentre si guarda la quarta moneta di una lista; alla riapertura
  `rememberPagerState` ricordava "pagina 4", ma l'elenco stava solo in memoria e tornava di una moneta. Ora `CoinPagerSession` e
  `RegularPagerSession` lo tengono nel `SavedStateHandle`, e `pageIn` limita la pagina a quelle che ci sono.
- **Doppio "indietro"**: due tocchi veloci chiudevano due schermate, fino a una pagina vuota. `back(entry)` nel NavHost torna indietro
  solo se la schermata che lo chiede è ancora quella in cima.
- **Backup automatico e due telefoni**: il vecchio telefono, con una sola modifica, copriva in silenzio il backup del nuovo. Ora prima
  di scrivere legge il file su Drive e si ferma se non l'ha scritto lui (`BackupSnapshotStore.isOwn`: confronta `exportedAt` con
  quelli mandati, comprese le risposte perse) e lo dice nelle Impostazioni. A mano si può sempre. Scartato unire i due file: una
  moneta tolta su un telefono tornerebbe dall'altro.
- **Dopo un Reset** il telefono dimentica di avere un backup suo, quindi quello automatico non riparte finché non si fa un backup a
  mano o un ripristino: prima la prima moneta nuova copriva la collezione vera.
- **Solo verticale**: in orizzontale si vedevano due righe. `configChanges` tiene aperto il pannello della collezione se cambiano tema o
  caratteri. Una bozza si perde ancora se Android chiude l'app: salvarla ogni volta non valeva la complicazione.
- **Finiture sugli schermi stretti**: il pannello misura il nome più lungo; se non ci sta stringe prezzo e data, e se non basta (320 dp)
  mette data e prezzo in una seconda riga della sola finitura spuntata. A 375 dp, il telefono del proprietario, resta com'era.
- **Caratteri grandi**: righe degli elenchi più alte, nome e numero su due righe in Statistics quando non ci stanno, e nella Home è la
  scheda ad allungarsi, non la fascia delle monete a schiacciarsi.
- **Spesa per anno**: la cifra intera sopra ogni colonna; con molti anni scorre di lato, partendo dai più recenti.
- **Privacy**: l'informativa diceva che le foto si caricano "quando servono", ma dal 2026-12-26 si scaricano tutte in anticipo. Si
  pubblica da sola con il push di `main`.
- **Provato sul telefono** con una copia a parte: riapertura dopo la chiusura di Android (commemorative e ordinarie, anche R8), doppio
  "indietro", ricerca, pannello a 320, 360 e 375 dp con caratteri 1.0 e 1.3, bozza salva al cambio di tema e caratteri, Statistics,
  Storia, Home. Le prove hanno trovato altri cinque difetti, corretti: lettere delle zecche a metà a 320 dp, prezzo di quattro cifre
  invisibile con i caratteri grandi, "Fondo specch", titoli degli elenchi ancora su una riga (Android ingrandisce meno le misure
  grandi: l'altezza si calcola con `fontScale`, non convertendo gli sp) e "Commemorative" tagliato nei selettori.
- **Noto**: se Android chiude l'app mentre si guarda una moneta, tornando indietro l'elenco riparte dall'inizio.
- **Da provare dal vero**: l'account scelto per Drive e il blocco del backup (servono login veri), la tastiera su Android 8-10, TalkBack.

### Correzioni prima della versione 6 (2026-12-28, ramo `claude/pre-v6-fixes-0a071c`)

Dalle revisioni della versione 5 il proprietario ha approvato 25 correzioni. Il perché di ognuna è nel suo commit; qui solo ciò
che serve sapere dopo.

- **Conferma con "Salva"**: `hasCoinDetails` conta anche prezzo e data. Senza dati scritti a mano non si chiede niente.
- **Filtri senza risultati**: `EmptyState`, uno per tutti e due i cataloghi. "Rimuovi i filtri" è una parola diversa da "Azzera", che nelle
  Impostazioni cancella la collezione.
- **Statistiche → catalogo**: `coins/all/all?…` non esiste più. Si apre `browse?owned=…|quality=…|missing=…` (`browseRoute`), cioè il catalogo
  vero sulla scheda Tutte già filtrata. Un paese delle ordinarie apre sempre la sua vetrina.
- **Pannelli** (`AppSheet`): "Salva" scrive e poi il pannello scende; `whileOpen` tiene fermo ciò che mostra, o con i dati nuovi
  cambierebbero righe e pulsanti durante la discesa. Con la pagina delle monete aperta né il dito né un tocco fuori chiudono (`mayHide`).
- **Tema all'avvio**: la prima schermata la disegna il sistema con il tema del TELEFONO. Con un tema scelto nell'app glielo si dice con
  `UiModeManager.setApplicationNightMode` (Android 12+), che il sistema ricorda.
- **Barra in alto**: Material 3 ne anima il colore con una molla; `key(background)` la rifà da capo al cambio di tema.
- **Gesto "indietro"**: Navigation 2.8.9 fa scorrere sotto il dito le stesse transizioni del tocco. La nostra dissolvenza toglie la pagina
  nel primo quarto, quindi a metà gesto lo schermo era quasi vuoto. `BackDragHandler` sta dopo il NavHost e risponde prima di lui: la pagina
  si rimpicciolisce (8%) e la dissolvenza parte al rilascio. Scartato aggiornare la libreria.
- **Card sfogliata**: `stackTopRise` calcola di quanto salirebbe l'angolo inclinato e abbassa la pagina di altrettanto. L'alzata di 8 dp
  (`STACK_LIFT_DP`) non c'è più.
- **Titoli lunghi negli elenchi** (dopo mockup): `CoinTitle`, due righe da 14 sp o tre da 12 se non bastano, card alta uguale. Scartati i
  puntini e la card più alta. Bandiera nel titolo dell'elenco di un paese, pulsante "Rimuovi i filtri" negli elenchi vuoti (mai "Togli":
  troppo colloquiale per il proprietario), pillola "Comune" piena e uguale anche in Statistics.
- **Caratteri al massimo** (2.0): `ShrinkingText` si fermava a 9 sp, cioè 18 dp, e "Mancanti", "Nessuna" e "Salva" uscivano tagliati: ora scende
  fino a 12 dp. Negli elenchi paese e anno stanno su una riga.
- **Prove dei movimenti**: `screenrecord` e fotogrammi contati, sulla release. Il tema cambia in un fotogramma solo. Avvii a freddo puliti, anche con
  il tema dell'app diverso da quello del telefono; al primissimo, subito dopo l'installazione, un quarto di secondo quasi bianco (251,253,251: non è un
  colore dell'app) che non si è più ripetuto in sette avvii. Causa non trovata.
- **TalkBack**: il controllo di ogni riga dice anche di quale moneta è; le zone spente del percorso guidato per TalkBack non esistono.

### Ultimi ritocchi prima della versione 6 (2026-12-28, ramo `claude/final-fixes-f5bed3`)

Dalla valutazione finale (8,3). Ricerca nelle descrizioni e lista delle mancanti: § Decisioni di prodotto; "×1": § Doppioni e note.

- **Dati scritti e persi**: un gesto "indietro", un tocco fuori o un trascinamento chiudevano il pannello della collezione buttando prezzi e note.
  Ora chiede "Uscire senza salvare?" (`hasUnsavedChanges`, `LeaveConfirmDialog`), solo se c'è qualcosa da perdere: una sola spunta nuova, senza altro,
  non chiede niente. "Annulla" non chiede mai: chi lo tocca ha già deciso.
- **Vaticano**: la BCE scrive "Attualmente circolano cinque serie", l'app ne mostra sei. La frase si toglie in lettura (`displayDescription`), l'asset resta.
- **Caratteri al massimo**: da Android 14 l'ingrandimento non è uguale per tutte le misure, un numero piccolo di sp cresce di più. Perciò mai calcolare
  altezze con `lineHeight.toDp()` né ridurre un carattere moltiplicando gli sp: si misura il testo, o si passa dai pixel. Per questo "Circolante" usciva
  minuscolo e l'anno toccava la pillola "Comune".
- **Card Doppioni**: tutta toccabile, prima solo la riga.
- **Velocità della ricerca**: stessa prova sulle due release (due parole scritte e cancellate, tre giri): fotogrammi in ritardo dallo 0,8 al 7% con le
  descrizioni, dal 3,5 al 14% nella versione prima. I giri variano molto tra loro: dice solo che non rallenta, non che sia più veloce.

### Versione 6: codice e ultime prove (2026-12-28, ramo `claude/version-6-e7252f`)

Codice: `versionCode` 6 e `uses-feature screen.portrait` non obbligatorio. Dal `versionCode` 5 (`58c789c`) non cambiano catalogo e chiavi delle monete,
database (14), formato del backup, permessi, dipendenze, regole R8 e dati mandati fuori (la condivisione della lista passa dal pannello di Android,
la sceglie l'utente; l'informativa cita già BCL e CFN). 584 test.

Provato sul telefono, release R8 con la copia TEST: primo avvio (sei avvii registrati, chiaro e scuro, nessun lampo bianco), benvenuto, Home vuota,
dati intatti dopo l'aggiornamento, storie e licenze (italiano e inglese), ricerca, "Uscire senza salvare?" nelle ordinarie (indietro, tocco fuori,
trascinamento, cambio di anno), Grecia 2002 EFS, moneta con 10 anni, "Condividi" lunga e corta fino al pannello di Android, vetrina delle serie.
Sulla build di debug (serve il Pro): doppioni senza prezzo, avviso con la pagina delle monete aperta, Statistiche, export CSV fino al pannello.

**Come si prova TalkBack dal computer** (scoperto qui): i tocchi di `adb input` scavalcano TalkBack e gli swipe non fanno niente; Tab
(`keyevent 61`) e Invio (`keyevent 66`) muovono la selezione, che TalkBack segue. La voce non si sente: i nomi si controllano con
`uiautomator dump` a TalkBack spento. Si accende con `settings put secure enabled_accessibility_services`, annotando prima tutte le impostazioni.
`uiautomator dump` e TalkBack fermano o fanno ripartire gli altri servizi di accessibilità del telefono: controllarli alla fine.

Visto e lasciato così:
- il bordo della barra di ricerca (quello che fa comparire la tastiera) è toccabile ma senza nome per l'accessibilità;
- con una tastiera collegata, Tab nella pagina di una moneta può passare alla moneta vicina (e nella prova con TalkBack non si staccava dalla freccia).

### Tastiera che si chiude con il pannello (2026-12-29, ramo `claude/sheet-keyboard-close-2ed1bf`)

Segnalato dal proprietario sulla versione 6: scritto il prezzo e premuto "Salva", pannello e tastiera si accavallavano.

- **Causa** (vista nei fotogrammi): nessuno mandava via la tastiera. Il pannello affondava dietro la tastiera ancora ferma, spariva, e solo allora la
  tastiera scendeva da sola, circa 300 ms dopo.
- **Perché non bastava chiudere la tastiera insieme**: Material 3 1.3.2 mette `imePadding` attorno a tutto il pannello. Con la tastiera che scende
  cambiano a ogni fotogramma il punto d'arrivo e l'altezza del contenuto, e l'animazione del pannello riparte ogni volta (letto nel bytecode).
- **Soluzione**, tutta in `AppSheet.kt`: il pannello riprende l'intera altezza dello schermo (`fullHeight`) e lo spazio della tastiera diventa un margine
  in fondo al contenuto (`keyboardMargin`). Alla chiusura `SheetKeyboard.leave()` manda via la tastiera e tiene fermo quel margine: il punto d'arrivo non
  si muove più e niente si riordina. Vale per ogni chiusura: pulsanti (`close`) e dito o tocco fuori (il permesso `confirmValueChange`).
- **Dito che riprende il pannello**: appena torna su, il margine si richiude in `Motion.NORMAL` e la tastiera si riapre toccando un campo.
- **Il cursore resta nel campo** se la tastiera è aperta: toglierlo la faceva passare dai numeri alle lettere, più alta, all'inizio della discesa. Si
  toglie solo a tastiera già chiusa, per non farla riaprire quando si chiude una conferma.
- **Scartati**: aspettare che la tastiera sia scesa prima di muovere il pannello (attesa percepibile) e ritocchi in ogni pannello.
- **Prove** (telefono del proprietario, release con la chiave di debug, fotogrammi prima e dopo): commemorative e ordinarie; prezzo e nota; "Salva",
  "Annulla", trascinamento, conferma di uscita, "Rimuovi"; "Fatto" della pagina delle monete; dito che riprende il pannello; apertura della tastiera;
  "Salva", indietro e tocco fuori a tastiera chiusa; caratteri a 1.3. **Non provati**: tocco fuori con la tastiera aperta (il pannello riempie quasi tutto lo
  schermo), tema chiaro, Android prima di 11, tastiere diverse da quella del proprietario.

## Lavori finiti fino alla versione 5 (archivio, 2026-12-27)

Righe tolte INTATTE da CLAUDE.md § Stato dei lavori il 2026-12-27, per alleggerire il file che ogni chat legge per intero. Sono una
fotografia di quel giorno: i "non provato" e i "da fare" ancora validi stanno in CLAUDE.md § Stato dei lavori.

- **Rami**: il 2026-12-26 `ad-free`, `csv-export`, `simple-mode` e `palette` sono stati uniti a `main` e cancellati.
  **`main` è stato pushato il 2026-12-27** (da46301), con la nuova informativa sulla privacy. Nessun ramo di lavoro aperto.
- **Impostazioni, note e segni di tocco** (2026-12-26, ramo `claude/settings-tidy-5d39d5` unito a `main` con il sì del proprietario):
  regole in § Aspetto, racconto in STORIA.md. Non visti dal vero il "+" del suggerimento di Milestones, la card Duplicates con
  doppioni veri e il grassetto nel sottotesto di Simple mode.
- **Foto più leggere** (2026-12-26, ramo `claude/light-photos-c82630`, unito a `main` con il sì del proprietario): dati dell'app da circa 180 a 63,5 MB, stessi
  tempi. Non provati dal vivo: installazione da zero, soli dati mobili, microstati nascosti e rimostrati. STORIA.md § Foto più leggere.
- **Foto veloci** (2026-12-26, ramo `fast-photos` unito a `main`): miniature pronte, scaricamento in anticipo, dissolvenza di
  120 ms. Racconto e misure in STORIA.md § Foto più veloci.
- **Statistics a un tocco dalla Home** (2026-12-26, unito a `main` con il sì del
  proprietario): racconto e prove in STORIA.md § Statistics a un tocco dalla Home.
- **Finiture, foto delle lettere e nota sul Belgio** (2026-12-26, ramo `claude/finishes-tab`, unito a
  `main` con il sì del proprietario). Racconto e prove in STORIA.md § Finiture e lettere sulle monete.
- **Chip "No mint"** (2026-12-26): in italiano è "Nessuna" ("Senza zecca" era tagliata; scartata "No zecca"), e con i caratteri grandi la
  scritta si rimpicciolisce da sola. Visto sul telefono in italiano, font 1.0 e 1.3.
- **Testo che non ci sta** (2026-12-26): in uno spazio fisso si usa `ShrinkingText`, che lo rimpicciolisce, mai i puntini. Nel pannello della
  collezione "Fondo specchio" usciva "Fondo spe…" con font 1.3: corretto e visto sul telefono (1.0 e 1.3). Mai aggiungergli `TextOverflow.Ellipsis`: rimpicciolisce tutto.
- **Correzioni dalla revisione completa** (2026-12-27, ramo `claude/app-review-09b3b0`, unito a `main` con il sì del proprietario): crash alla riapertura, backup tra due
  telefoni, schermi piccoli, caratteri grandi, TalkBack, privacy. Provate sul telefono (R8 compresa) tranne il blocco tra due telefoni, la tastiera
  su Android 8-10 e TalkBack dal vivo. Racconto in STORIA.md § Correzioni dalla revisione.
- **Promemoria di backup e versione 5** (2026-12-27, ramo `claude/app-review-09b3b0`, unito a `main` con il sì del proprietario): installata sul suo telefono; provato con una copia a parte (R8, tema chiaro e scuro,
  italiano e inglese, 320 dp, font 1.3). STORIA.md § Promemoria di backup.
- **Fatto**: niente pubblicità, export CSV, Simple mode, restyling (palette, bordi e superfici, controlli, Home con anello
  ondulato), titoli in Fraunces, foto e tirature delle commemorative 2026 (616 monete), swipe tra le schede, doppioni e
  note, banner verde dell'invito, pillola "Joint", luce nella Home, widget.
- **App in italiano** (2026-12-26, unita a `main`): interfaccia, widget, testi BCE, ricerca nelle due lingue, voce "Lingua"
  (Italiano / English). Provata sul telefono (release R8, anche con font 1.3 e cambio di lingua ad app aperta); non provati i
  widget nelle due lingue e TalkBack. La privacy policy è già nelle due lingue; resta in inglese la scheda di Google Play.
- **Foto del Vaticano dal CFN e titolo di Lussemburgo 2023** (2026-12-26, unito a `main`, provato sul
  telefono). Le Regular restano 328: le 8 righe c'erano già senza foto.
- **Provato il 2026-12-26 sulla release R8**: cataloghi, foto 2026, tirature per zecca tedesca, due monete uguali con
  prezzo e nota (salvate e rilette), Statistics, CSV, widget, schermata "Widget", slider nelle Impostazioni, tema chiaro
  con i colori del telefono; widget a posto dopo il riavvio. Collezione identica prima e dopo.
- **Non provato**: un acquisto nuovo del Pro (l'account del proprietario l'ha già), il backup automatico dall'app di Play, due telefoni con lo
  stesso account, TalkBack dal vivo, il tasto di modifica di HyperOS tenendo premuto (senza `miuiWidget` forse non compare: in quel caso si
  toglie il link `miuiEditUri`).

## Backlog e decisioni aperte

Nella **pipeline dati** (repo separato, va fatto lì):
- **Id stabile per moneta** emesso dalla pipeline: sostituirebbe `Coin.stableKey`
  (che si rompe se un `tema` viene corretto). Al momento del cambio va migrata
  la collezione esistente (mappa chiave vecchia → id).
- **Tirature per qualità**: fatto per Standard/BU/Proof (Numista,
  `tiratura_numista_*` — vedi § dataset). Resta aperto solo il bucket
  "Other" (`tiratura_numista_altro`, tirature con commento non
  classificabile): deliberatamente non mostrato in UI per ora, decidere se
  e come rappresentarlo (una quarta riga? solo quando supera Standard+BU+
  Proof messi insieme? nessuna riga, solo nel footer come nota?) prima di
  mapparlo in `CoinJson`/`Coin`.
- Mese di emissione come campo dedicato; meccanismo per "supplementi manuali
  verificati" se emergono altri gap nel dataset (San Marino 2012 era l'unico
  noto, risolto — vedi § dataset).

Nell'**app**:
- **Regular Issues, fuori scope della prima versione** (§ omonima):
  gestione di `possibileIncongruenza` in UI.
- **Collezione su Regular Issues** (§ omonima): export CSV fatto (Pro, § Pro e pubblicità). Il backup su Drive e il
  reset la coprono dal v2 (§ Backup su Google Drive). Il problema della deduplicazione dell'anno
  scritto a mano non esiste più (anno scelto da lista).
- **Regular Issues: spostare l'abbinamento nella pipeline.** Oggi l'unione dei tre file
  (type Numista → serie per anni, § MINTAGES) vive in `scripts/export-regular-issues.ps1`
  perché su questa macchina non c'è Python; è logica sui dati, quindi il posto giusto è la
  pipeline (un `ec_national_sides_enriched.jsonl` come `coins_with_mintages.jsonl`, e questo
  repo tornerebbe a un export diretto). Da farlo quando Python è disponibile. Da sistemare
  lì anche: conflitto Monaco 2025 cent (Numista vs BCE), 2 euro 2026 del Lussemburgo e 2 euro
  2022 della Francia non ancora su Numista, Bulgaria senza type.
- **Regular Issues: righe "per anno" ancora non mostrate**: bucket `altro` di Numista (quasi
  sempre "In sets") e lettere di zecca per anno; il blocco DETAILS mostra la zecca del type
  principale, non quella di ogni anno.
- Note libere sulla collezione; valuta diversa dall'euro.
- **Data di emissione (mese) nel dettaglio**: oggi non c'è (non è salvata in nessun
  campo, vedi § dataset) e "zecca" nei dati coincide con il paese: per mostrarla
  serve prima un campo dedicato nella pipeline.
- **Miniature nell'APK (WebP, ~3-6 KB l'una)** invece di scaricare le foto BCE:
  darebbe elenco istantaneo e offline, ma sono copie di immagini con licenza
  "uso editoriale": chiarire prima il permesso con la BCE (serve prima di
  pubblicare l'app) e farle produrre dalla pipeline dati.
- **Gate da ricontrollare prima di pubblicare l'app (o rendere pubblico il
  repo pipeline)**: le tirature Numista (`tiratura_numista_*`) — e ora anche
  zecca fisica/incisore/disegnatore (`zeccaFisicaRaw`/`incisoreRetroRaw`/
  `disegnatoreRetroRaw`, stessa fonte `GET /types/{id}`) — sono state
  raccolte con l'API ufficiale sotto l'eccezione "Personal Project" del suo
  ToS (Sezione 8.4) — eccezione che riguarda **solo** la conservazione dei
  dati, non la Sezione 11 ("Prohibited uses"), che vieta comunque
  l'estrazione sistematica del catalogo senza eccezioni. Rischio accettato
  consapevolmente finché repo pipeline privato e app non pubblicata (vedi
  `NOTES.md` § Tirature Numista nella pipeline). Da ridecidere esplicitamente
  a quel punto: permesso scritto da Numista, o togliere quei campi da quanto
  finisce in `coins.json` **e in `regular_issues.json`** (da ottobre 2026 anche le
  divisionali portano dati Numista: tirature per anno, zecca, incisore, disegnatore e il
  testo del taglio; la regola 6 della pipeline dice esplicitamente "niente dati Numista
  nell'app senza autorizzazione scritta" — scelta consapevole del proprietario, stessa
  logica del rischio già accettato). Per le divisionali il piano B è già pronto:
  `scripts/export-regular-issues.ps1 -ExcludeNumista` — **ma dal 2026-10-05 l'asset committato è l'export COMPLETO** (decisione del proprietario, repo pubblico: `regular_issues.json` e `coins.json` su GitHub contengono dati Numista, rischio noto e accettato). Nell'app restano visibili "Source:
  Numista N#…" e il link (§4 dei Termini API).
  **Decisione del proprietario del 2026-10-06, per la pubblicazione su Google Play**: si assume lui la
  responsabilità delle licenze, cioè le foto BCE in hotlink (licenza "uso editoriale", mai ospitate) e i
  dati Numista nell'asset e nel repo pubblico. Non è un compito dell'assistente: il gate non è chiuso da un
  permesso ma da questa scelta. Il piano B per le divisionali resta pronto (`-ExcludeNumista`).
- Backup: fatto il confronto con la collezione locale ("Up to date"), il salvataggio automatico e
  la versione precedente su Drive (§ Backup su Google Drive). Non verificati end-to-end con un account
  Drive reale; il salvataggio automatico in particolare dipende dal sistema che lascia vivere il
  processo qualche secondo dopo l'uscita dall'app. Il Reset mostra nel dialog se la collezione è
  ripristinabile e da quando (`resetBackupNote`, `ResetBackupNoteTest`): due paragrafi (l'elenco "This removes the following coins:" e l'esito sul backup, con spazi non separabili dentro la data perché a capo non resti "07:44)" da solo, visto sul telefono). **Nessun consiglio**: c'era "Restore before adding new coins: the next backup replaces this one." e si è tolto (decisione del 2026-10-06): il dialog conferma un'azione voluta, la frase serviva a chi si pente dopo, e il testo non risolve il rischio vero, cioè che dopo un reset il backup automatico, appena si aggiunge una moneta, sovrascrive quello buono (la copia precedente su Drive resta solo se il file aveva più di 24 ore). Se il rischio preoccupa, il rimedio è nel comportamento (sospendere il salvataggio automatico dopo un reset finché non c'è un backup manuale o un restore), non nel testo: **fatto il 2026-12-27** (§ Correzioni dalla revisione). Prima era un blocco unico che chiudeva con la nota tecnica "(the previous version stays on Drive)", e la ripeteva anche senza backup. Verificato sul telefono solo il caso "backup aggiornato"; gli altri tre sono coperti dal test.
- Monetizzazione: fatti Play Billing, banner, annuncio a tutto schermo e consenso UMP (§ Pro e pubblicità);
  restano da provare end-to-end in Play Console. Funzioni Pro future (più esemplari della stessa moneta,
  quantità) oggi NON esistono; dal 2026-12-19 il Pro sblocca Statistics, zecche tedesche ed export CSV (niente pubblicità).

## Setup

Richiede Android Studio con SDK 37 installato. `local.properties` (non
versionato) deve puntare al tuo Android SDK:

```
sdk.dir=C:\\Users\\<utente>\\AppData\\Local\\Android\\Sdk
```

```bash
./gradlew.bat :app:assembleDebug
```

Nota: su questa macchina `gradlew.bat` da shell fallisce con "-classpath
requires class path specification" (`CLASSPATH` vuoto nello script). Da Android
Studio funziona; da terminale si può lanciare il jar del wrapper direttamente:

```bash
java -Dorg.gradle.appname=gradlew -jar gradle/wrapper/gradle-wrapper.jar :app:assembleDebug
```

## Tre difetti trovati dal proprietario (2026-12-29, per la versione 7)

**Le zecche irlandesi.** Nei Dettagli di ogni moneta irlandese c'erano sei zecche (Austria, Irlanda, Finlandia, Francia, Paesi Bassi,
Regno Unito) e nella tabella per anno nessuna. Le due informazioni venivano da posti diversi: i Dettagli da `zecca_fisica_raw`, l'elenco
che Numista mette in cima alla scheda senza dire gli anni; gli anni da `zecche_per_anno`, lavoro della pipeline. Per l'Irlanda il
proprietario aveva già deciso il 2026-10-04, dopo ricerca, che è tutto coniato in Irlanda: gli anni lo dicevano, i Dettagli no.

Confrontati tutti i 311 tagli, i due posti non coincidevano in 7 paesi, in tre modi diversi:
- zecche in più senza riscontro: Irlanda (tutti i tagli), Grecia 2 e 5 cent, Estonia 5 cent;
- zecche mancanti nei Dettagli, perché lo script usa una sola scheda Numista per taglio: Grecia (Francia, Finlandia, Spagna nel
  2002), Lussemburgo (Finlandia), Estonia 20 cent (Lituania), Slovenia;
- anni sbagliati, corretti nella pipeline: la Finlandia dal 2025 fa coniare le monete alla zecca olandese (Banca di Finlandia e
  ministero delle Finanze; la sigla "FI" sulla moneta ingannava la regola) e il Lussemburgo 2023 e 2026 conia anche a Parigi.

Ora `RegularIssueImage.displayMint` parte dagli anni. L'elenco di Numista resta dove per qualche anno la zecca non si sa (Lettonia) o non
c'è ancora nessuna tiratura (Vaticano 2026). Scartato: togliere solo le zecche irlandesi, che lasciava gli altri casi e i prossimi.
Per le commemorative non c'è una tabella per anno, quindi niente da confrontare: l'Irlanda 2019 mostra ancora le tre di Numista.

Cercando gli altri casi è uscito che quattro commemorative avevano la scheda Numista di un'altra moneta. Corrette Lussemburgo 2004 (aveva
la 2 euro ordinaria: 35 milioni di pezzi invece di 2,4) e Lussemburgo 2020 "Prince Henri". Lette con l'API
e corrette anche Lussemburgo 2012 "dynasty" (700.000 pezzi, non 1,2 milioni) e Andorra 2021 "seniors" (non esiste in FS).

**La tastiera dopo una ricerca.** Toccando una moneta trovata la tastiera restava aperta sopra la pagina nuova per mezzo secondo: nessuno la
chiudeva, spariva con la pagina vecchia alla fine della dissolvenza (510 ms). Ora la chiude `EuroCoinsNavHost` a ogni cambio di
pagina. Un punto solo, invece di un `hide()` in ogni riga di ogni elenco, che la prossima lista avrebbe dimenticato.

**I testi delle serie.** Fino a 2.500 caratteri in un blocco solo. Ora vanno a capo dove comincia la serie dopo, o un altro gruppo di
tagli se la serie è una (`SeriesParagraphs.kt`), con 2 punti di spazio in più di una riga normale (scelta del proprietario dal
mockup: 9 e poi 5 erano troppi; a zero, se l'ultima riga è piena, l'a capo non si vede). I gruppi sono sempre 2-1 euro, 50-20-10 e
5-2-1 cent: la prima versione spezzava l'Austria moneta per moneta e poi univa le ultime tre. Provata prima una regola automatica sulle parole: spezzava Monaco
a ogni taglio e lasciava uniti i pezzi francesi. Chiusa, la card mostra il testo di seguito: una riga vuota tra le prime due o quattro
sprecherebbe lo spazio.

## Tirature corrette con le fonti ufficiali (2026-12-30, ramo `claude/tirature-corrette`)

Il proprietario ha approvato la regola (base Numista, vince il documento ufficiale dove dimostra un errore o riempie un vuoto) e "solo le correzioni e le
aggiunte sicure". 570 numeri: 260 corretti, 304 aggiunti, 6 spostati. Copertura (taglio e anno, monete coniate): da 3844 a 3936 su 4027.

- **Le correzioni non stanno nel file di Numista** ma in uno a parte della pipeline (`regular_mintage_corrections.jsonl`), che l'export unisce. Scartato: scriverle
  nel JSONL di Numista. Uno scarico nuovo le avrebbe cancellate, e il numero originale non si sarebbe più letto.
- **`fonti_tirature`** (campo nuovo, vuoto di base): gli enti dei numeri applicati. Nei crediti una voce per ente, "Mintages: Gazzetta Ufficiale", con il link al
  sito dell'ente: ogni anno ha un documento suo, e un link per anno avrebbe riempito la pagina.
- **Zecche tedesche (Pro)**: nei set 2016-2025 Numista scriveva il totale su ogni zecca. Le lettere che non danno il totale ufficiale sono
  tolte da `mint_letters.json`. Dal 2021 la statistica ufficiale dà ogni zecca e quei numeri sono nell'app (BU e proof, tutti gli otto tagli); nel 2016-2020 dà
  D, F, G e J insieme, e la tabella mostra "—" per zecca e il totale giusto (`MintLetterYearRow.yearTotal`).
- **BU tedeschi 2002-2015** (ramo `claude/bu-tedeschi`, 50 numeri): Numista scrive solo "In Sets", ma zecca per zecca il numero è quello che segna BU sul
  10 cent dello stesso anno: stesso set, quindi BU. Riempiti 47 vuoti e corretti tre 1 cent (2005, 2006, 2015) che contavano solo alcune zecche.
  Fermi 10 casi dove i due numeri sono diversi (2004, 2011-2013) e il 2 cent 2012, che non c'è.
- **Monaco 2025, centesimi**: i 7.000 pezzi stavano nella serie 2 come Standard, ora nella 3 come BU. Nessuna migrazione: gli anni del pannello non dipendono
  dalle tirature, e la serie 2 si è sempre fermata al 2024 (da quando l'anno si sceglie, 2026-10-04). La serie 3 non ha una scheda Numista sua: il
  credito arriva da `numista:5028` in `fonti_tirature`, perché `numista_id` ripetuto romperebbe "una scheda = una moneta".
- **Non applicati**: set tedeschi 2026 (massimi annunciati). "Non coniata" ha poi avuto il suo simbolo, vedi sotto.

## Moneta barrata per le non coniate (2026-12-30, ramo `claude/non-coniata-255839`)

"—" voleva dire sia "non coniata" sia "non sappiamo", e il proprietario li ha confusi guardando la Germania. "Non coniata" per intero non sta nelle
colonne: tra moneta barrata, croce, cerchio vuoto e zero ha scelto la moneta barrata, grigia, con la legenda sotto la tabella.

- **Il dato**: `non_coniate` in `regular_issues.json` (anno, finitura facoltativa, zecche facoltative), 245 righe: Monaco 86, Estonia 71, Germania 77,
  Finlandia 6, Austria 5. Dentro il JSON di Room con un valore di base vuoto: nessuna migrazione. Scartata una tiratura 0: entrava in somme e conteggi.
- **Una finitura sola dove la fonte parla solo di quella**: la Bundesbank e la zecca austriaca contano la circolazione, non i set, quindi il simbolo sta solo
  sotto Standard. Estonia (la tabella conta anche i 20.000 pezzi dei set 2016), Finlandia e Monaco contano tutto: vale per le tre finiture.
- **Germania**: riletto il documento della Bundesbank dell'11-12-2026, otto pagine, taglio per taglio e zecca per zecca. Nessun ordine nei 62 anni che erano
  vuoti e nei sei delle 2 euro che non avevano nemmeno la riga. Nove anni sono parziali (10 cent 2004: D, F e G sì, A e J no) e lì il simbolo sta
  sulla singola zecca. Coincide con Numista in tutte le caselle dal 2002 al 2025. Il 2026 non è chiuso: resta "—". Nota: i totali in fondo al
  documento non danno la somma delle righe per 2 euro (31 milioni in meno) e 1 cent (30 in più); non cambia quali anni sono vuoti.
- **Fuori**: Malta 2009-2010 (15 righe del registro), che viene da Wikipedia.
- **La riga dell'anno compare anche senza numeri** (`mintageYearRows`), ma riassunti, "N of M years" e anni della collezione leggono solo `tirature`. Un anno
  non coniato si può sempre aggiungere. L'etichetta "Mint · …" non si ripete dopo un anno non coniato.
- **Legenda anche per il solo "—"** (2026-12-30, segnalato dal proprietario sull'1 euro tedesco): compariva solo con una moneta barrata, quindi sotto BU e Proof
  il trattino restava muto. Ora "— No data" c'è in ogni tabella per anno con un "—" (297 monete su 311). Scartato: solo per la Germania, una regola in più.

## Ricerca nelle descrizioni e finiture da scorrere (2026-12-31, per la versione 7, ramo `claude/ricerca-e-scorrimento-ac465b`)

Chiesti dal proprietario: "nave" e "ship" davano quasi gli stessi risultati, e di alcuni non si capiva il motivo.

- **Solo nella lingua dell'app** (`displayNotes()`, `displayCoinDescription()`): prima contavano le parole delle due lingue. Titoli e paesi restano nelle due. Scartato
  tenere le due lingue: la frase mostrata sarebbe in un'altra. Prezzo accettato: con l'app in inglese "nave" trova solo il Portogallo 2019 ("NAVEGAÇÃO").
- **Parole intere** (`sameWord`, `formsOf`): se la parola scritta esiste nelle descrizioni vale solo quella, al singolare e al plurale ("nave" e "navi", non "navegação"; "ship"
  e "ships", non "shipping"). Se non esiste la si sta ancora scrivendo e vale l'inizio ("cava" trova "cavallo"). È la scelta tra le due richieste in contrasto: una parola
  intera non trova più quelle che cominciano uguale. Nessun dizionario: i plurali irregolari ("uomo", "uomini") restano fuori; "colomba" non è Colombo.
- **La frase sotto la riga** (`excerptOf`, `ListCard`), con la parola in verde: variante B del mockup, a tutta larghezza, scelta dal proprietario. Il parere era A (sotto il titolo,
  card più bassa); scartata anche C (card alta come prima, titoli tagliati). Comincia poco prima della parola, così sta sempre nelle due righe.
- **Le emissioni comuni in fondo** (`dedicatedFirst`), dopo l'ordine scelto: per "nave" 18 risultati su 21 erano i dieci anni dell'euro del 2012.
- Una parola è comune se sta in più di un testo su 9 (era 10): "stemma" con "stemmi" sta in 54 testi su 534 e non si sarebbe più cercato.
- Risultati: "nave" in italiano 21 commemorative e 4 Regular, "ship" in inglese 23 e 4.
- **Zecche tedesche**: Standard, BU e Proof si cambiano anche scorrendo di lato (`MintLetterMatrix`, `TabPagerState`). Lo scorrimento in verticale è uno solo, fuori dal pager:
  l'anno in vista resta lo stesso. Scartate tre liste da tenere allineate.

## Medaglie gratis e menu in Home (2026-12-31, per la versione 7, ramo `claude/medaglie-40bf70`)

Le medaglie stavano in Statistics, cioè dietro il Pro. Servono a far crescere la collezione, quindi valgono per tutti: ora sono gratis e con una pagina loro
(`BadgesScreen`, rotta `badges`). Sette giri di mockup con il proprietario, quasi tutti su dove metterle.

- **Barra della Home**, uguale per Free e Pro (`HomeActions`): pillola con la medaglia e il conto ("4 / 16") e cerchio Menu. Il menu è un riquadro
  sotto il pulsante (`HomeMenu`): Statistics, Scopri, Impostazioni. Icona a tre linee, non
  tre punti: è un menu di pagine, non di azioni. Il promemoria di backup e "Ripristina" del benvenuto portano ancora dritti alle Impostazioni.
- **Statistics nel menu** (ultimo cambio, scelto dal proprietario): aveva un cerchio suo per non chiedere due tocchi, ma accanto alla pillola larga la barra era troppo piena,
  e da Free in Home c'era un tasto verso una pagina quasi tutta chiusa. Con il menu sotto il dito il secondo tocco è vicino, e la voce ha il nome; "Pro" accanto solo a chi non ce l'ha.
  Scartati tre cerchi uguali (sparisce il conto delle medaglie) e di nuovo la pagina unica.
- **Il menu sta DENTRO la Home** (`HomeMenuPanel`, sopra lo `Scaffold`), mai in una finestra sua. Tre tentativi: `DropdownMenu` chiuso insieme alla pagina nuova (a scatti); pagina
  nuova dopo la chiusura (150 ms di attesa e due movimenti); `Popup` che sfuma con lo stesso orologio della Home: regolare nei numeri, ma nei fotogrammi sotto il riquadro mezzo
  trasparente ricompariva la Home ("si va per un istante alla Home", il proprietario). Una transizione si giudica dai fotogrammi, non solo dai tempi. "Indietro" lo chiude con un
  `BackHandler`: `InterceptBack` nella Home, la prima pagina, non funziona.
- **Il resto degli scatti era il codice non compilato** (misurato con una copia che apriva le pagine da sola, contando i fotogrammi persi e la registrazione dello schermo): costruire
  una pagina bloccava 50-83 ms, e la dissolvenza della Home (120 ms) spariva quasi in un fotogramma. Compilata, 33 ms o meno e la dissolvenza è regolare. Perciò `baseline-prof.txt` con tutte
  le classi dell'app (nella release R8 lo espande in 8.957 righe; le librerie avevano già il loro) e `cmd package compile` in `prova-telefono.ps1`: `adb` non compila, e la copia TEST
  scattava più dell'app vera. Scartato ritardare la dissolvenza: 60 ms di attesa in più a ogni pagina. Non misurato: l'effetto su un'installazione vera da Play.
- **Menu dal basso, tolto lo stesso giorno**: si toccava in alto e si apriva in basso, lo stesso difetto della scelta della serie (parole del proprietario). Regola: un pulsante della
  barra in alto apre lì accanto o una pagina, mai un pannello dal basso. Scartati un riquadro largo con una riga di spiegazione (copre metà scheda) e un pannello da destra.
- **Scartate**: Medaglie e Statistics in una pagina con due schede, o in una pagina sola ("un mischione"); Insights spostata nelle Impostazioni (nascosta);
  Statistics solo per chi ha il Pro (la Home cambierebbe con l'acquisto); quattro cerchi; una riga Medaglie in fondo alla Home (toglie 35 dp alle schede); una barra in basso con quattro voci (schede più basse, e per Free una su
  quattro chiusa).
- **Statistics da Free** (`StatisticsLocked`): la prima card è vera e si tocca, perché dice numeri che la Home dà già; poi l'invito "Sblocca tutte le statistiche"
  nella pagina e le altre card sfocate con il titolo nitido. Prima era sfocato tutto, con l'invito fermo al centro: un'icona in Home che portava a una pagina chiusa.
- **Venti medaglie**. Solo "Cinque zecche" non era raggiungibile senza Pro. Al suo posto, tra quelle per tutti, una
  sugli anni: prima "20 annate" (un numero a caso, e arrivava da sola), poi "Primo decennio", una commemorativa per ogni anno dal 2004 al 2013.
- **Traguardi che non si spostano** (richiesta del proprietario): "Primo paese" e "5 paesi" chiedevano TUTTE le commemorative, e una moneta nuova spegneva una medaglia già ottenuta. Ora
  "Paese preferito" (10 dello stesso paese, solo tra i paesi che ne hanno almeno 10) e "Giro d'Europa" (15 paesi diversi). Stima pesata sulle tirature: circa 25-30 e 50 monete.
  Scartato salvare "ottenuta per sempre": le medaglie si derivano e non vanno nel backup. I paesi completi restano in Statistics.
- **Nomi italiani**: "A caccia di ΕΥΡΩ" (scartati "Caccia a ΕΥΡΩ" e "Stella greca") e "Mani bucate" (erano "Spesa grande", poi "Spendaccione": una parola sola, troppo larga per la cella).
- **"Monetine" al posto di "Spiccioli"**: la moneta da 1 cent di 10 paesi (`SMALL_CHANGE`). "Spiccioli" chiedeva di registrare un prezzo pari o sotto al valore della moneta: riscritto tre
  volte, non si capiva mai cosa fare. Il difetto era l'idea, non la frase. La nuova non chiede prezzi, va anche in Simple mode e il tasto apre gli 1 cent che mancano.
- **Mappe del 2007 in Scopri**: arrivavano un attimo dopo aver aperto il confronto, perché erano fuori dal catalogo e si scaricavano solo lì. Ora `PhotoDownloader` le prepara per prime
  (`INSIGHTS_PHOTOS`, 130 KB, solo Wi-Fi) e la scheda le mette in memoria quando si apre. `LARGE_PHOTOS_VERSION` non cambia: nessuno riscarica le altre.
- **Quinta riga, solo con Pro**: 10 doppioni, Diario (una nota su 10 monete), Stessa zecca (10 tedesche), Cinque zecche. Una riga come le altre, con un piccolo lucchetto
  sul disco di chi non ha il Pro, nei colori della pillola "Pro" (prima dorato: l'oro vuol dire "dato incerto"): fuori dal conto e senza dire a che punto si è; il tocco spiega e porta al Pro. D'oro solo quando sono ottenute. Provati sul telefono e
  tolti il filetto con il titolo "Solo con Pro" e il tratteggio dorato (sembrava un reparto chiuso); scartato mescolarle per tema alle altre: il proprietario le vuole in fondo. Scartata "obiettivo raggiunto": sparirebbe rimuovendo l'obiettivo.
- **Collezione vuota**: "Prima moneta" è già aperta, con il suo tasto. In Simple mode le medaglie che chiedono dettagli (`needsDetails`) dicono di spegnerla.
- **L'avviso** (`BadgeCenter`, `BadgeNotice`): 4 secondi sotto la barra in alto, non blocca niente, il tocco apre Medaglie; due medaglie insieme, un avviso solo. Si salva solo
  l'elenco di quelle già viste, che può solo crescere, in un file di preferenze suo (`badges`): niente database né backup. Si annuncia solo ciò che arriva entro 5 secondi da
  `saveCollection` (le schermate); ripristino, aggiornamento, microstati e acquisto del Pro riempiono l'elenco in silenzio. "Azzera" lo svuota, e i conti ancora in
  viaggio della collezione di prima si ignorano finché non arriva quella vuota. Scartato confrontare la collezione prima e dopo: un ripristino con una moneta
  in più sembrerebbe un'aggiunta.
- **Provato sul telefono** (copia TEST, 2026-12-31): barra della Home, menu, Medaglie e Statistics con e senza Pro, tema chiaro, 130%, italiano e inglese; avviso completando una serie
  e un paese, il suo tocco, e nessun avviso rimettendo la stessa moneta. Non provati: zero monete, ripristino vero, TalkBack, schermo stretto.
- **I conti sono uno solo per tutta l'app** (`EuroCoinsApplication.collectionStats`): prima li rifaceva ogni `StatisticsViewModel`, la prima volta sul thread principale.

## "Forse cercavi", nomi d'uso e titoli corti (2026-12-31, per la versione 7, ramo `claude/ricerca-titoli-testi-ea7497`)

- **"Forse cercavi"** (`SpellingSuggestion.kt`): una proposta sola, solo se non c'è nessun risultato, descrizioni e altro catalogo compresi, e solo se porta a qualcosa. Il
  tocco la scrive al posto della ricerca. Si corregge solo una parola che non sta in nessun testo, da 5 lettere in su (due errori da 9), con la stessa iniziale e della
  lingua dell'app; tra due correzioni buone, niente. Con un filtro acceso il consiglio resta toglierlo. Dentro un elenco guarda solo lì. Prova su 1.500 errori
  inventati: proposta nel 98% dei casi, sempre giusta. Limite noto: una parola vera che manca può somigliare a un'altra ("pizza" propone "pezza").
  Scelta la pillola al posto del consiglio grigio; scartati la parola verde nella frase e la ricerca che si corregge da sola.
- **Nomi d'uso** (`CommonNames.kt`): "Grace Kelly", "El Greco", "Pompieri" trovano la moneta come se fossero nel titolo. Solo un altro nome della stessa cosa, mai
  un'associazione. Le lettere barrate si cercano come le normali ("Ħal", "Wojtyła").
- **Titoli italiani**: 33 erano sopra i 100 caratteri e uscivano con "…"; accorciati nella pipeline (`titoli_corti`), senza toccare `tema`. Corretto Vaticano 2021 (700º di
  Dante, non 750º). In italiano "2 €", non "€2": anche gli inizi in `SeriesParagraphs.kt`. I titoli inglesi tagliati (23) restano: sono il testo della BCE.
- **Testi**: le medaglie 100, 250 e 500 si chiamano "100 monete" (scelta del proprietario; provato "100 commemorative") e la descrizione dice
  "Colleziona 100 monete commemorative", perché contano solo quelle; "16 su 19 anni" è "noti 16 anni su 19".
