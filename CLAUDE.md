# euro-coins-app

App Android (Kotlin, Jetpack Compose) per sfogliare e collezionare le monete in euro: le 2 € commemorative
(2004-oggi, 616 monete) e le serie divisionali 1 cent - 2 euro per paese ("Regular Issues", 41 serie, 328 righe).
I dati vengono dalla pipeline in un repo separato, **[euro-coins-data-pipeline](../euro-coins-data-pipeline)**
(privato): l'app non fa scraping né validazione dati.

**Questo file è corto di proposito.** Il racconto completo (perché, mockup scartati, prove sul telefono, dettagli di ogni
funzione) è in **[STORIA.md](STORIA.md)**, il vecchio CLAUDE.md intero: non leggerlo tutto, cercarci la sezione o la parola
che serve (`grep -n "^##" STORIA.md`, o il nome della funzione/classe). Se i due file non coincidono vale questo. Una
decisione nuova va qui in UNA riga; il racconto, se serve, in STORIA.md nella sezione giusta.

**Stack**: Compose Material 3 (nessuna View/XML), Room, Coil 3 (+ `coil-network-okhttp`), kotlinx.serialization,
Navigation Compose, Haze (vetro della barra di ricerca), Credential Manager + Drive REST diretto, Play Billing 9.1. Nessun
framework di DI: singleton in `EuroCoinsApplication` e `viewModelFactory`. minSdk 26, compile/target 37. Mappa dei
pacchetti in STORIA.md § Struttura del progetto.

## Convenzioni di lavoro

- **Lingua**: chat con il proprietario, commenti/KDoc, CLAUDE.md, STORIA.md e commit in **italiano**. L'app è in **inglese
  (base) e italiano**, secondo la lingua del telefono (altre lingue = inglese) o la voce "Lingua" delle Impostazioni
  (`LanguagePreference`). Nel .aab le lingue non si dividono (`enableSplit = false`), o la scelta non avrebbe i testi.
- **Testo nuovo**: una riga in `res/values/strings.xml` E una in `res/values-it/strings.xml` (plurali in `<plurals>`), mai nel
  codice; si legge con `str(R.string.x, …)` o `plural(…)` da qualunque punto (`text/Texts.kt`). Prezzi, decimali e ordinali con
  `text/Formats.kt`, date con `Texts.locale`. Una `val` di primo livello con un testo dentro vuole `get()`, o resta nella lingua
  di partenza. `TextsTest` fallisce se manca una lingua. Glossario e lingua nuova: STORIA.md § Lingua.
- **Testi dell'app**: corti, una riga, niente a capo; parole semplici (niente slang né giochi di parole, chi legge può sapere
  poco inglese; in italiano "Rimuovi", mai "Togli", colloquiale); in minuscolo con l'iniziale maiuscola (niente MAIUSCOLO); mai "Bought" (una moneta si trova, si riceve, si
  eredita); in italiano mai "comprata".
- **"Monaco di Baviera" sempre intero**, anche su due righe: "Monaco" da solo è il Principato, che ha i suoi euro.
- **Testo che non ci sta** in uno spazio fisso: `ShrinkingText`, che lo rimpicciolisce, mai i puntini. Mai aggiungergli
  `TextOverflow.Ellipsis`: rimpicciolisce tutto. In italiano il chip "No mint" è "Nessuna".
- **Rami**: dal 2026-10-07 l'app è su Google Play. **Mai merge o push su `main` senza una richiesta esplicita del
  proprietario in QUELLA chat.** Ogni chat lavora sul suo ramo (o worktree). Un ramo unito a `main` si cancella (locale,
  remoto, worktree). Tag solo locali da non pubblicare: `archive/closed-test-vc2`, `archive/main-pre-squash`.
- **Più chat sullo stesso repo**: mai `git add -A` in un albero condiviso, committare solo i propri file; worktree se altri
  hanno lavoro non committato.
- **Commit**: messaggio lungo che spiega il perché e le alternative scartate, trailer `Co-Authored-By`.
- **Grafica**: prima un parere esplicito e motivato (da consulente UI/UX, non un elenco neutro di pro e contro), poi un
  **mockup inline in chat** (`show_widget`), poi il codice. Se il proprietario chiede un comportamento preciso, la propria
  alternativa si dice ma non si applica senza il suo sì.
- **Arrivo agli utenti**: una modifica arriva su Play solo con un nuovo .aab con `versionCode` più alto (vedi Rilascio).
  Ricordarlo a fine lavoro.

## Build e test

```bash
export JAVA_HOME="C:\Program Files\Microsoft\jdk-25.0.5.103-hotspot"
./gradlew.bat --offline :app:assembleDebug :app:testDebugUnitTest
```

- Sempre `--offline` (cache Gradle; Material 3 fermo alla 1.3.2). Gli script di questo repo sono PowerShell. Python c'è solo
  tramite `uv` (3.12), e serve alla pipeline: `uv run --no-project --python 3.12 --with-requirements requirements.txt python …`.
- Unit test JVM in `app/src/test` (589 al 2026-12-29). I test che leggono gli asset non si rilanciano da soli se cambia
  solo l'asset: `:app:cleanTestDebugUnitTest`. Nessun test di UI né di Drive/Billing veri.
- **Il lint non gira offline** (`lint-gradle` non è in cache): `lintVital*` si salta con `-x`. Non dire di averlo fatto.
- Worktree nuovo: copiare `local.properties` (`sdk.dir`, `google.webClientId`) dalla cartella principale; senza, il login
  Google è spento e la build non va installata sul telefono del proprietario. Mai committare `local.properties` né
  `keystore.properties`.

## Telefono (prove)

- Solo il telefono, **mai l'emulatore** (richiesta del proprietario). `adb -s 487e0cf2`, `MSYS_NO_PATHCONV=1` da Git Bash.
- **È il telefono personale del proprietario e lo usa durante le prove.** Prima di OGNI tocco: `adb shell dumpsys window |
  grep mCurrentFocus` deve contenere `com.michele.eurocoins`, altrimenti fermarsi. Uno screenshot di un'altra app si
  cancella e non si descrive.
- **Timeout dello schermo**: a inizio sessione portarlo a 30 minuti (`settings put system screen_off_timeout 1800000`); se
  torna corto a metà sessione, riallungarlo subito. **Valore di partenza: `30000`** (letto il
  2026-12-27): si rimette SOLO quando il proprietario dice che la sessione è finita. Uno schermo bloccato lo sblocca lui.
- **Sul telefono c'è l'app di Google Play** (dal 2026-12-28, versione 6): una build locale NON si installa più sopra (firma diversa,
  `INSTALL_FAILED_UPDATE_INCOMPATIBLE`) e `run-as` non funziona. Le prove si fanno con una **copia a parte** (altro `applicationId`, nome
  "Euro Coins TEST"), da togliere alla fine; l'app vera si aggiorna solo da Play con un nuovo .aab. Nella copia non funziona l'accesso Google.
- **Mai disinstallare l'app** (cancella la collezione vera) senza un backup Drive appena fatto e il sì del proprietario.
- Screenshot: `screencap -p /sdcard/s.png` + `adb pull` (non `exec-out`: corrompe il PNG), poi cancellarlo dal telefono.
- Tema per le prove, nella copia (se è una build di debug): `run-as <applicationId della copia>` e `shared_prefs/theme.xml` (`<string name="mode">LIGHT</string>`;
  cancellarlo = System). Font: `settings put system font_scale 1.3`, poi rimettere `1.0`.
- Prima di aggiungere monete di prova spegnere "Back up automatically" nelle Impostazioni: uscendo dall'app finirebbero nel
  backup vero su Drive. Riaccenderlo dopo averle tolte.
- Giudicare le animazioni su una release firmata con la chiave di debug, non sulla debug (STORIA.md § Rilascio).

## Dati

- **Commemorative**: `app/src/main/assets/coins.json`, export a mano di `coins_with_mintages.jsonl` della pipeline (comando
  in STORIA.md § Come i dati arrivano nell'app). **Non si rifà l'export intero: per un anno si usa
  `scripts\update-commemorative-year.ps1`** (default 2026), che lascia identici gli altri anni e riapplica da solo le regole
  delle monete nazionali (note in inglese dell'asset, nessuna tiratura); poi `scripts\export-mint-letters.ps1`. Il solo
  designer si aggiorna con `scripts\merge-commemorative-designers.ps1`. Guardiani: `NewCoinNotesTest`, `CoinImageDuplicatesTest`.
- **2026** (dal 2026-12-23): 32 monete, 22 dalla pagina BCE con foto e tiratura, 10 solo dell'emittente nazionale con "—"
  (mai il numero annunciato, nemmeno se lo riporta Numista) e, tranne le 2 vaticane, il segnaposto. La nota "More coins…" resta
  finché l'anno non è completo.
- **Foto dall'emittente nazionale solo per il Vaticano e il Lussemburgo 2026** (riga sotto). Vaticano (dal CFN, 2026-12-26: 6 commemorative e la serie 6), solo la foto e mai
  la tiratura annunciata; se la BCE pubblica la sua, vince la BCE. La fonte della foto si ricava dall'indirizzo (`isCfnPhoto`),
  mai da `fonteDati`, che è nella chiave. Ritaglio proprio: `PaperPhotoFrame`. STORIA.md § Foto del Vaticano dal CFN.
- **Foto del Lussemburgo 2026** (2026-12-28): otto monete in UNA foto BCL da 6 MB; ogni taglio ha l'indirizzo con il suo riquadro (`#xywh=`), il file
  si scarica una volta e `cutCoins` le taglia tutte. L'asset ha ancora i vecchi disegni: li sostituisce `withUsableImages` in lettura. STORIA.md § Foto del Lussemburgo.
- **Chiavi congelate**: se una moneta già pubblicata cambia fonte o titolo si aggiunge una riga a `FROZEN_COIN_KEYS`
  (`data/FrozenCoinKeys.kt`) e tiene la prima chiave: niente migrazioni, backup vecchi e nuovi compatibili. Mai togliere
  righe. `PublishedCoinKeysTest` controlla `published_coin_keys.txt`: le chiavi nuove si aggiungono lì a ogni .aab.
- **Zecche di un taglio** (2026-12-29): i Dettagli dicono le stesse della tabella per anno (`RegularIssueImage.displayMint`), mai l'elenco grezzo di Numista (l'Irlanda ne
  aveva sei, cinque senza riscontro); l'elenco resta solo dove per qualche anno non si sa (Lettonia). Finlandia: dal 2025 zecca olandese (Banca di Finlandia).
- **Regular Issues**: `assets/regular_issues.json` da `scripts\export-regular-issues.ps1` (unisce tre file della pipeline;
  stampa un riepilogo da leggere). `-ExcludeNumista` = piano B senza dati Numista. Zecche tedesche:
  `assets/mint_letters.json` da `scripts\export-mint-letters.ps1` (asset opzionale).
- Gli script leggono la CARTELLA della pipeline, qualunque ramo sia in checkout.
- **Cosa c'è di nuovo** (2026-12-26): nella pipeline `scripts/check_updates.py` confronta una volta al mese le pagine BCE col
  dataset e scrive un riepilogo, senza modificare nulla: aggiornare il catalogo si decide dopo (NOTES.md § Controllo mensile). Lo lancia
  l'attività pianificata `controllo-monete-mensile` dell'app Claude, il 2 di ogni mese alle 18.
- **Seeding**: a ogni avvio l'hash SHA-256 dell'asset decide se ripopolare il catalogo (`ensureSeeded`). Gli id delle
  monete si rigenerano: i dati utente si agganciano a chiavi naturali (`Coin.stableKey`, `RegularIssueSeries.stableKey`).
  Se una migrazione aggiunge una colonna già presente nel JSON, alzare `CoinRepository.SEED_VERSION`.
- **In interfaccia mai i campi grezzi**: paese con `displayCountry()`, titolo con `displayTema()`, zecca con `displayMint()`
  (nome del paese della zecca), licenza con `displayImageLicense()`, fonte con `displaySourceName()`.
- **Immagini**: mai nell'APK, hotlink alla fonte (BCE, BCL, CFN). Di ogni foto si tengono due copie WebP in `noBackupFilesDir`
  (pacchetto `photos/`): la miniatura pronta (`thumbnails`, si chiede con `thumbnailRequest(CoinThumbnail)`) e la **foto grande**
  (`photos`, `LargePhotoStore`: intera, senza ritagli né nitidezza, qualità 85, lato massimo 1080). L'originale si butta appena fatte
  (dal 2026-12-26): i ritagli si applicano leggendo la foto grande, che `DownloadQueue` serve al posto della rete.
  Cambiato il modo di preparare le miniature si alza `THUMBNAILS_VERSION` (si rifanno da sole, senza rete);
  **`LARGE_PHOTOS_VERSION` solo se indispensabile: ogni telefono riscarica 159 MB**. Tutte le foto (914) si scaricano in anticipo ad
  app aperta, **solo con rete non a consumo e mai con i dati mobili** (`PhotoDownloader`; gli errori si contano per sito, fuori
  dalla BCE una foto alla volta). Stato del segnaposto: `painter.state.collectAsState()`, MAI `.value`.
- **Testi italiani delle monete**: `assets/texts_it.json` (`CoinTexts`), dalle pagine italiane della BCE; tradotti da noi solo
  quelli elencati in `TranslatedTextsTest`. Sono solo da mostrare: `tema` resta inglese perché da lì viene la chiave. Dopo ogni
  aggiornamento del catalogo: `scripts/build_translations.py` nella pipeline, poi `scripts\export-texts.ps1` (il test dice cosa manca).
- **Licenze**: foto BCE "uso editoriale" e dati Numista nell'asset e nel repo PUBBLICO: rischio noto, accettato dal
  proprietario (2026-10-05/06). Nell'app restano sempre "Data: Numista N#…" e il link.
- Trappole del dataset (STORIA.md § Cose da sapere sul dataset): per 7 paesi la tiratura BCE è un contingente; le tirature
  Numista per finitura non si fondono mai con quella BCE; il bucket Numista "altro" non è mostrato; un campo nuovo su un
  blob JSON salvato in Room (`RegularIssueImage`…) deve avere un **default**, o l'app va in crash all'avvio.

## Database e backup

- Room, versione **14**. **Migrazioni esplicite, mai `fallbackToDestructiveMigration`** (cancellerebbe la collezione). Si
  accodano, non si riscrivono; il SQL deve coincidere con quello generato da Room (`CoinDatabase_Impl.kt`). Cambiare una
  chiave primaria = ricostruire la tabella (come `MIGRATION_8_9` e `MIGRATION_10_11`), copiando TUTTE le colonne.
- Dati utente in tabelle separate dal catalogo: `collection_items` (chiave `coinKey`, `quality`, `mint`) e
  `regular_collection_items` (`seriesKey`, `taglio`, `anno`, `quality`, `variety`, `mint`). `anno` 0 = "No year",
  `mint` "" = "No mint", qualità `NO_FINISH` = "No finish". Ogni voce ha `copies` (1-99): la prima moneta sta
  nelle colonne di sempre (`priceCents`, `purchasedOn`, `coinNote`), le altre come JSON in `others`; si leggono con
  `coins()`. Un campo nuovo di `CoinCopy` vuole un default. Le note GENERALI stanno in
  `collection_notes` (`coinKey`) e `regular_collection_notes` (`seriesKey`, `taglio`, `anno`, `variety`), e si tolgono nella
  stessa transazione che toglie l'ultima voce della moneta. In salvataggio `others`, `coinNote` e nota `null` = "non toccare".
- **Backup su Google Drive** (`appDataFolder`, file JSON versionato, più una copia "precedente" di almeno 24 ore). La
  versione si scrive solo quando serve, così un telefono più vecchio può ancora ripristinare: 8 con copie o note, 7 con "No finish", 6 con
  obiettivi, 5 con zecche, altrimenti 4 (`BackupFile.versionFor`). Un file più nuovo dell'app si rifiuta. Mai caricare una
  collezione vuota. Il salvataggio automatico parte all'uscita dall'app solo con modifiche e un backup già fatto da QUESTO
  telefono, e **sovrascrive solo un file scritto da questo telefono** (2026-12-27, `isOwn`; a mano si può sempre); dopo un Reset aspetta
  un backup a mano o un ripristino. Login e Drive veri non sono provabili dai test. Un upload senza risposta resta segnato
  (`BackupSnapshotStore.unconfirmed`) e fino al prossimo backup riuscito "Up to date" si dice solo se è vero in ogni caso.

## Funzioni in vigore (in breve)

- **Collezione**: casella/pulsante su ogni riga, pannello dal basso con Standard / BU / Proof, prezzo e data per finitura;
  nessuna finitura preselezionata, "Save" spento finché non c'è una spunta; "Remove" toglie tutto ciò che il pannello vede.
  Nelle Regular l'anno si sceglie da una striscia di chip; la Grecia 2002 ha la varietà "2002 EFS".
- **Simple mode** (impostazione, chiave `quick_add`): il tocco aggiunge o toglie "No finish" e il pannello non si apre mai;
  una moneta con dettagli si vede in sola lettura. Togliere una moneta con dettagli chiede conferma.
- **Doppioni e note** (Pro, 2026-12-25): ogni moneta uguale ha prezzo, data e nota SUOI. Una sola moneta: pannello di sempre.
  Con più monete la riga del pannello dice numero e totale e apre la pagina "Coin 1, 2, 3" (`ui/components/CoinPages.kt`);
  nel dettaglio UNA riga, mai l'elenco nella card, e il tocco apre l'elenco da leggere. "Add a coin" aggiunge una moneta
  vuota; "No finish" ha solo il numero. In più una nota generale per moneta (nelle Regular per anno e varietà). La spesa somma
  le singole monete. "×N" nelle liste conta solo le voci doppie; card e pagina "Duplicates" in Statistics ("spare" = copie
  oltre la prima). I totali contano monete diverse, mai copie. CSV: una riga per moneta. Senza Pro si legge e non si cambia. Il tondo "×1" ha il contorno
  verde del calendario; con più monete senza prezzi niente "—" (2026-12-28).
- **Pro** (acquisto una tantum `euro_coins_pro`, 2,99 €): sblocca **Statistics**, **zecche tedesche A D F G J**
  (tirature e registrazione per lettera), **doppioni e note** ed **export CSV**. **Niente pubblicità dal 2026-12-19** (tolti AdMob e UMP).
  Perdere il Pro non nasconde né cancella mai dati registrati. Nelle build di sviluppo, Impostazioni → Developer → "Pro
  source" Play / Pro / Free (l'account del proprietario ha già comprato il Pro di prova).
- **Pannello Pro** (`ProSheet`, 2026-12-26): l'unico posto da cui si compra. Lo aprono la scheda "Go Pro" delle Impostazioni
  (prezzo compreso) e ogni invito dell'app, senza lasciare la schermata; cinque righe con icone dello stesso stile (mai emoji).
- **Statistics** (Pro): pagina sua, a un tocco dalla Home (2026-12-26, `StatisticsScreen`, rotta `statistics`; prima era la terza
  scheda di Insights). Card personalizzabili ("Customize" in fondo, a portata di pollice); da Free pagina sfocata con l'invito,
  "non si deve leggere nulla". Ogni card deve avere qualcosa di cliccabile (tranne Duplicates vuota, che resta con una frase).
- **Insights** ("Scopri"): History, Coins e Finishes, libere: parlano dell'euro, non della collezione. Una scheda in più = una voce di `InsightsTab`.
- **Finishes** ("Finiture", 2026-12-26): solo Standard / BU / Proof, con due foto della STESSA moneta (2 € Vaticano 2026, CFN), un accenno ai tondelli e le stesse tre
  domande per ogni finitura (com'è fatta, come si riconosce, dove si trova). Solo fatti letti nelle fonti citate; un credito solo per le due foto.
- **Lettere sulle monete** (2026-12-26): la foto sta dove si sceglie la lettera, nel riquadro di "What's EFS?" (Grecia 2002) e in quello di
  "Where?" sotto le zecche tedesche (aperto anche senza Pro). La stella greca è di Robin Boitard, CC BY-SA 4.0: **autore, licenza e "ritagliata"
  restano sempre scritti sotto**. Wikimedia rifiuta il nome di rete predefinito: si passa da `CoinCrop`.
- **Belgio**: le serie restano 3; nella descrizione comune una frase NOSTRA sul 2008 (`belgium_series_note`), e il credito sotto lo dice ("with our note on 2008").
- **Promemoria di backup** (2026-12-27, `BackupReminder`): riga bassa sopra le schede della Home da 20 monete diverse, se la collezione non è mai
  stata su Drive (`everSaved`: resta vero uscendo dall'account, lo toglie solo Azzera). La X lo chiude per sempre, "Salva" no.
- **Primo avvio** (2026-12-28, `WelcomeSheet`): una scheda sola, cosa fa l'app e una domanda (solo le monete o anche i dettagli); niente Google.
  Chi è nuovo parte con la Simple mode, accesa SOLO chiudendo il benvenuto: il valore di base di `quick_add` resta spento. "Ripristina" non lo tocca.
  La chiave resta `setup_tour`, o chi aggiorna lo rivedrebbe.
- **Home vuota** (2026-12-28): una scheda senza monete dice cosa sono al posto della riga dei numeri, che torna con la prima moneta.
- **Pagina della moneta** (2026-12-28): la collezione sta subito sotto la foto (`CollectionBlock`): solo il pulsante se manca, card "In
  collezione" con "Modifica" o "Rimuovi" se c'è. Niente "Posseduta" sulla foto, che si stringe (`heroPhotoSize`, mai sotto 180 dp) solo per far vedere quella riga.
- Dettaglio a pagine (`HorizontalPager` con animazione a "mazzo" e suggerimento di scorrimento al massimo 3 volte), barra
  di ricerca flottante che si nasconde scorrendo, liste che tornano sulla moneta guardata.
- **Ricerca** (2026-12-28): trova sempre le monete, da ogni scheda e nei due cataloghi; dentro un elenco cerca solo lì. Regola in `Search.kt`; "indietro" la svuota con `InterceptBack`, mai un `BackHandler`.
- **Ricerca nelle descrizioni** (2026-12-28): sotto i risultati di sempre, col titoletto "Nella descrizione". Mai numeri, paesi o parole comuni; nelle
  ordinarie solo il testo del taglio (`DescriptionSearch.kt`).
- **Lista delle mancanti** (2026-12-28, gratis): "Condividi" col filtro Mancanti; testo semplice, mai tagliato (`MissingList.kt`). Il CSV resta Pro.
- **Uscire dal pannello della collezione** con dati non salvati chiede conferma (`hasUnsavedChanges`, 2026-12-28); "Annulla" no.
- **Ordina e Filtri** (2026-12-28): due cerchi uguali e due pannelli; il filtro acceso è una pillola con la X sopra l'elenco. Il pallino sta **solo sui filtri** (mancano delle monete), mai sull'ordine. "Reset" in tutti i pannelli (`SheetTitle`, anche "Personalizza"), solo se c'è qualcosa da rimettere com'era; "Azzera" resta la parola di chi cancella la collezione (2026-12-29).
- **Swipe tra le schede** (2026-12-25): Commemorative, Regular Issues e Insights (History, Coins, Finishes) si cambiano anche con uno swipe
  (`ui/components/TabPager.kt`): la scheda la decide il pager, il ViewModel la ricorda e non la rimanda indietro.
- **Scelta della serie** (2026-12-28, "vetrina", `SeriesShowcase`): un paese con più serie si apre su una scheda verde come quelle della Home, con
  il 2 euro di ogni serie grande dentro un anello ondulato: le monete sono le protagoniste. L'anello ha **16 onde** (`CoinWave`; Home e widget 12),
  sale da zero all'apertura e poi **sta fermo**; tornando da una serie si muove solo la differenza. Il tocco apre le 8 monete. La scheda prende l'altezza che avanza; sotto, le descrizioni in secondo piano (2 righe grigie e freccia), ognuna una volta sola. Tra le serie anche uno
  swipe, con il pager e la pillola "4 / 6" del dettaglio. Con una serie sola si va dritti alle monete, con la descrizione in fondo.
- **Paragrafi nelle descrizioni delle serie** (2026-12-29): gli a capo stanno in `SERIES_PARAGRAPH_STARTS`, scelti a mano (serie dopo, o altro gruppo di tagli: euro, 50-20-10, 5-2-1);
  le parole delle fonti non si toccano. Un testo nuovo lungo senza a capo fa fallire `SeriesParagraphsTest`.
- **Fonti delle descrizioni delle serie** (2026-12-28): tutte insieme in fondo alla pagina, mai tra una descrizione e l'altra; se sono più di una dicono la
  serie ("Series 1–5: ECB"). `SourceCredits` con il link alla pagina di QUEL testo (`textSourceUrl`): Commissione in inglese, BCE in italiano, la fonte dell'originale se tradotto da noi. Mai un indirizzo indovinato; serie nuova = `SeriesTextSourceTest`.
- **Solo in verticale** (2026-12-27; i tablet girano lo stesso): `MainActivity` non si ricrea se cambiano tema, caratteri o misura (`configChanges`).
- **Liste sfogliabili**: elenco e pagina stanno nel `SavedStateHandle`, e la pagina passa sempre da `pageIn`, o riaprendo l'app va in crash.
- **Informazioni** (Impostazioni, 2026-12-27): privacy, licenze (`assets/licenses.txt`: una libreria nuova si aggiunge lì) e versione.
- **Designer**: in interfaccia solo "Designer" (mai l'incisore); un nome "probabile" ha l'icona di attenzione in oro.
- **"Joint"** (2026-12-25): la pillola sulla card dell'anno (mai "Common issue"); dove c'è spazio "Joint issue".
- **Widget** (2026-12-26, gratis): Commemorative e Regular Issues (2×2) e Both (4×2), anello e "x of y" come la Home; tutto
  il widget apre il catalogo. Colori "Euro Coins" / "Phone" (Android 12+) e sfondo con slider 0-100% (traccia dell'anello al 45%, in Home 22%), solo
  nella schermata "Widget" del singolo widget, che ha dietro lo sfondo del telefono: niente sezione nelle Impostazioni
  (tolta il 2026-12-26, inutile per chi non ha widget). **Mai il meta-data `miuiWidget`**: HyperOS toglie l'app dal suo elenco dei widget. Cambiato il disegno, rifare
  le anteprime con `scripts\make-widget-previews.ps1` (una serie per lingua, `drawable-it`).

## Aspetto (restyling del 2026-12-19, ramo `palette`)

- **Palette** (`ui/theme/Color.kt`, `Theme.kt`): fondi quasi neutri, UN colore d'azione verde-petrolio, **menta = "scelto"**
  (chip, selezioni), **oro** solo decorativo (segnaposto €) e per l'avviso del designer incerto, rosso solo per ciò che
  distrugge. `onSurfaceVariant` è il testo secondario grigio.
- **Superfici**: le card neutre NON hanno contorno (si staccano per tono); i bordi restano solo dove dicono qualcosa
  (posseduta, finitura spuntata, Pro attivo, barra di ricerca). Pannelli dal basso su `surface`, tranne quelli
  della collezione e delle tirature per anno.
- **Controlli**: ogni selettore a segmenti è `PillSegmented` (pillola che scorre; menta nello scuro, bianca con ombra nel
  chiaro). Nessun `SegmentedButton` di Material.
- **Forme**: pillola = controllo o etichetta; rettangolo con angoli morbidi = contenuto. Angoli 22 dp (schede della Home,
  foto del dettaglio), 14 dp per le altre card.
- **Segni di tocco** (2026-12-26, `ui/components/TapSigns.kt`): un segno, un significato. `OpensArrow` (freccia grigia a destra) =
  apre una pagina o un pannello; `ExpandArrow` (in giù) = si allarga sul posto; "apri fuori" = sito esterno; "+" = aggiunge.
  Nessun segno su pulsanti (anche se aprono un pannello), chip, pillole, monete nelle liste, schede dei paesi e azioni (Reset).
  "Tocca…" solo con `TapHint` (dito davanti), dove una freccia non si può mettere: bandiere, medaglie, monete disegnate.
- **Simboli delle note**: "i" verde solo se si tocca e apre una spiegazione; punto esclamativo oro = dato incerto; triangolo
  rosso = si sta per perdere qualcosa. Ogni altra nota è testo grigio senza simbolo (`InfoNote`).
- **Impostazioni** (2026-12-26, `SettingsRows.kt`): una card per gruppo, titoli piccoli e grigi, icona grigia per ogni riga, al
  massimo un sottotitolo, che va anche su due o tre righe se accorciarlo toglie un'informazione; Reset in fondo, da solo.
- **Pannelli dal basso** (2026-12-28): sempre `AppSheet`, mai `ModalBottomSheet` a mano. Un pulsante chiude con `sheet.close()`, che lo fa scivolare; si
  salva PRIMA, subito. Un pannello solo da leggere non ha "Chiudi".
- **Tastiera nei pannelli** (2026-12-29): la gestisce solo `AppSheet` (`SheetKeyboard`): chiudendo, tastiera e pannello scendono insieme, con lo spazio della
  tastiera tenuto fermo. Un pannello nuovo con un campo di testo non deve fare niente.
- **Movimento** (2026-12-28): durate e curve solo da `Motion` (`ui/theme/Motion.kt`), mai numeri nuovi né molle. Fuori apposta: la dissolvenza tra le
  pagine e i 2000 ms delle barre a onda. Il gesto "indietro" tra le pagine lo gestisce `BackDragHandler`, non Navigation.
- **Barra in alto**: sempre `AppTopBar`. **Nessun risultato** in un elenco: sempre `EmptyState`. Una schermata che scorre arriva fino al bordo in basso, con
  lo spazio della barra dei gesti DENTRO lo scorrimento.
- **Altezze**: mai fisse attorno a un testo che può crescere (`heightIn(min = …)`).
- **Caratteri grandi** (2026-12-28): mai altezze da `lineHeight.toDp()` né sp moltiplicati (da Android 14 non crescono tutti uguali): misurare il testo.
- **Tipografia**: serif solo per i titoli delle barre in alto, i titoli delle due schede della Home e gli
  anni/tagli grandi di Years e Values; il resto sans.
  Il serif è **Fraunces 9pt SemiBold** (SIL OFL, un solo file in `res/font`, 108 KB; scelto il 2026-12-20 dopo mockup).
  Scaricare un altro font richiede il sì del proprietario.
- **Home**: due schede verdi di pari peso (Commemorative, Regular Issues) con 4 monete a rotazione giornaliera centrate in
  alto (sovrapposte di 30 dp, con ombra morbida), titolo, riga di dati. In alto tre cerchi
  tonali UGUALI: Insights (libro), Statistics (barre), Impostazioni. Statistics non è menta: la menta vuol dire "scelto" (2026-12-26).
  Dietro le monete una luce morbida (ellisse bianca sfumata, 2026-12-25).
- **L'onda si muove solo quando succede qualcosa** (si apre la pagina o cambia un valore), poi si ferma, in Home, vetrina e barre; mai onde sempre in movimento (2026-12-28).
- **Barre a onda** nelle card di Anni, Paesi e Tagli (`CollectionProgressBar`): ogni scheda sale la prima volta che la si guarda, poi si muove solo la differenza; 0% solo traccia, 100% liscia, un pallino menta segna sempre l'arrivo.
- **Avanzamento della Home** (variante B2 del 2026-12-20): "**94** of 616 / collected" a sinistra e a destra un anello
  ondulato in stile Material 3 Expressive disegnato a mano (`CollectionProgressRing`: tratto menta ondulato, spazio,
  traccia piatta; percentuale intera, mai 100% se manca una moneta). Niente cerchio con la freccia (scelta del
  proprietario). Scartati: anello a sinistra (metà scheda vuota), contatori di paesi/anni/serie in Home, nuovi impianti.
- **Le due schede della Home sono sempre alte uguali, con le monete della stessa misura** (2026-12-28, `HomeStack` e `CoinRoom`), anche col promemoria
  di backup e i caratteri grandi: un testo che va a capo in una allunga tutte e due.
- **Invito al Pro in Statistics** (2026-12-25): banner verde pieno come le schede della Home, "Go Pro" menta, ombra morbida.

## Da non riproporre (il perché in STORIA.md)

Mosaico 2×2 o schede basse nella Home; in Insights una scheda "Guida" con casi particolari (Belgio, microstati, emissioni comuni) o le lettere di zecca dentro Finishes (2026-12-26); in Finishes la card "Come tenerle" (tolta il 2026-12-27); una scheda bassa di Statistics nella Home (2026-12-26); "superficie unica" della Home; vetrina + due righe, due colonne o carosello al
posto delle due schede (2026-12-20); barra "liquido" piena; ritaglio a cerchio della foto del dettaglio; filtro
per zecca nella card Collection e tocco sui cerchi A D F G J; evidenziare le monete della stessa famiglia in Coins; card
"Added over time", mappa a tessere, valore di mercato e rarità dalle tirature in Statistics; medaglia "Shopping spree";
pallini o frecce come indicatore di pagina; animazione "alla Tinder"; Undo flottante; doppia collezione semplice e
dettagliata; interruttore per nascondere la barra di ricerca; Engraver accanto a Designer; riga "Total (ECB)" nella card
Mintages (2026-12-25: totali diversi da quelli Numista); le righe del Pro dentro la scheda delle Impostazioni, "What's included" accanto a "Restore Pro" con acquisto diretto dal prezzo e
una pagina per le donazioni (2026-12-26); per scegliere la serie i chip in riga, la pillola unica, le pillole che scorrono,
le foto nei pulsanti, il menu ancorato sotto il titolo e la freccia in giù (2026-12-26), la scheda in alto con il pannello
dal basso, le serie che si aprono sul posto o tutte in fila, l'album a griglia, le schede larghe con la foto
piccola, una moneta gigante per serie, la linea del tempo e l'arrivo diretto alle monete senza pagina di mezzo (2026-12-28); contatori delle copie sempre in vista sotto le finiture, filtro
"Duplicates" nelle liste e condivisione dei doppioni; elenco delle singole monete nella card del dettaglio (2026-12-25); banner dell'invito bianco con ombra e velo (2026-12-25); un colore diverso per Regular Issues, il bordo semitrasparente
sulle schede della Home e la riga di totali in fondo (2026-12-25); nella pagina della moneta il pulsante sulla foto o fisso in basso, e le
tirature a righe con FDC e FS per intero (2026-12-28); accesso Google nel benvenuto, percorso guidato nelle Impostazioni e benvenuto a
pagina intera (2026-12-28); nei widget la moneta del giorno con foto, il "+"
(nemmeno come unico punto cliccabile), lo sfondo finto nella schermata di scelta e le animazioni (2026-12-26).

## Rilascio

- `versionCode` **6** nel test interno di Play dal 2026-12-28: il prossimo .aab deve avere **7 o più**. I .aab stanno in
  `C:\Users\mik16\EuroCoins-release\`.
- .aab firmato con la chiave di upload (`C:\Users\mik16\EuroCoinsKeys\`, fuori dal repo):
  `./gradlew.bat :app:bundleRelease -x lintVitalRelease -x lintVitalAnalyzeRelease -x lintVitalReportRelease`.
- R8 attivo: dopo ogni cambio di regole o dipendenze, provare una release sul telefono (il rischio è il parsing JSON o
  Room rotto in silenzio). `allowBackup="false"`: l'unico ripristino è il backup su Drive.
- **Play Console** (2026-12-27): dichiarati niente annunci, niente ID pubblicità, sicurezza dei dati (email e contenuti dell'utente per il
  backup, facoltativi, non condivisi) e stato di commerciante (lo sceglie il proprietario). Se l'app manda fuori dati nuovi si aggiornano
  quella scheda E `docs/privacy/`. L'app AdMob si può eliminare. Le modifiche NON sono inviate alla revisione: si fa con il test chiuso, solo se lo chiede.
- L'informativa (`docs/privacy/`, GitHub Pages) si pubblica da sola a ogni push di `main`: pushare insieme al .aab che descrive.
- **Provati dall'app di Play** (2026-12-27): aggiornamento da 4 a 5, accesso Google, ripristino, backup, Pro già acquistato, cambio di lingua.
- **Caricamento** (lo fa Claude dal browser dell'app, accesso Google del proprietario): Test interno → bozza → verifica → pubblica. Le note di rilascio sono
  solo in en-US, lingua della scheda. Con la 6 i 25 dispositivi esclusi dal blocco in verticale sono tornati; resta l'avviso innocuo sui simboli di debug.
- **Versione 6 provata da Play** (2026-12-28): aggiornamento dalla 5 con collezione (94 e 196), backup, accesso e Pro intatti; foto vere del Lussemburgo 2026 al
  posto dei vecchi disegni; ricerca.
- Produzione bloccata dal test chiuso (12 tester per 14 giorni): sospeso dal proprietario, riprendere solo se lo chiede.

## Chat di coordinamento ("master", dal 2026-12-23)

- **Una chat coordina, le altre lavorano.** La master decide con il proprietario il prossimo lavoro, apre una chat per
  lavoro con un brief completo, controlla a fine turno che il risultato sia davvero committato e annotato, tiene aggiornata
  la sezione qui sotto e archivia le chat finite SOLO con il sì del proprietario. Fa lei i passi d'insieme (unione in
  `main`, .aab, guida alla Play Console), sempre con le autorizzazioni di "Rami".
- Mockup, scelte grafiche, codice e prove stanno nella chat di quel lavoro: il proprietario risponde lì. Un ritocco torna
  nella chat che ha fatto il lavoro, non in una nuova.
- **Una sola chat alla volta modifica questa cartella**; due in parallelo solo con worktree separati.
- **La memoria è nei file, non nelle chat**: una decisione che conta va in CLAUDE.md, STORIA.md o in un commit prima di
  chiudere la chat. Se la master diventa pesante se ne apre un'altra, che riparte da qui.

## Stato dei lavori (al 2026-12-28)

Qui sta solo ciò che è **aperto**. Un lavoro finito si toglie da qui: il racconto va in STORIA.md nella sezione della sua funzione,
le regole nuove nelle sezioni qui sopra. Elenco dei lavori finiti: STORIA.md § Lavori finiti fino alla versione 5.

- **Rami**: tutto è unito a `main` e pushato con la versione 6 (2026-12-28). Racconto e prove: STORIA.md § Correzioni prima della versione 6, § Ultimi
  ritocchi prima della versione 6, § Versione 6: codice e ultime prove.
- **Per la versione 7** (in `main`, solo sul computer, non pushato): la tastiera scende insieme al pannello; pallino solo sui filtri e "Reset" anche lì (2026-12-29). Sul ramo
  `claude/tre-correzioni`, da provare sul telefono e unire: tastiera chiusa subito a ogni cambio di pagina, paragrafi nelle descrizioni delle serie, zecche corrette. Il proprietario sta cercando altri difetti: si raccolgono qui.
- **Copia "Euro Coins TEST"** (`com.michele.eurocoins.prova`): sul telefono dal 2026-12-29 con la correzione della tastiera e il Pro sempre acceso; il proprietario la tiene per vedere le correzioni, non toglierla senza il suo sì. Per rifarla: worktree `.claude/worktrees/prova-telefono` (HEAD
  staccato, con un commit "SOLO PROVA" da non unire mai), unendo lì `main`. Parte senza monete.
- **Poi**, prima del lancio pubblico, solo se il proprietario lo chiede: scheda di Play in
  italiano, test chiuso con 12 tester, parere di un commercialista sulla vendita del Pro, permesso di Numista per i dati. **Tester**: il
  proprietario vuole trovarli con l'app di scambio App Hive (`com.codignia.apphive`, scelta del 2026-12-27), a versione 6 pronta; le app
  degli altri vanno su un altro telefono, mai su quello con la collezione vera.
- **Obiettivo prima di pubblicare** (proprietario, 2026-12-28): almeno 8 per estetica e funzioni, estetica superiore alle altre app. Valutazione di quel giorno,
  da una chat che non sapeva cosa era cambiato: generale 8,3 (prima 7,4), estetica 9, **funzioni 7,5**, rispetto allo store 8,3. Tra le app per l'euro nessuna
  sembra batterla in estetica (le altre giudicate solo dalle immagini).
- **Da provare con la versione 6 di Play**: ripristino vero, widget, invio vero della lista delle mancanti. TalkBack: provati selezione e attivazione,
  mai ascoltata la voce.
- **Difetti piccoli da correggere**: il bordo della barra di ricerca è toccabile ma senza nome per TalkBack; con una tastiera collegata, Tab nella pagina
  della moneta può passare alla moneta vicina.
- **Doppioni, numero compreso, solo nel Pro** (proprietario, 2026-12-28): l'app è senza pubblicità e vive del Pro. Non riproporre di renderli gratis.
- **Rimandata dal proprietario (2026-12-28), non bocciata**: vista a foto degli elenchi (tre monete per riga). La nuova ricerca copre quasi tutto, e due
  aspetti per lo stesso elenco cambiavano lo stile dell'app. Se ne riparla solo se manca un modo per trovare una moneta di cui non si riconoscono né
  paese né anno: ripartire da card bianche come Anni e Paesi, solo commemorative, con miniature nuove fatte dalle foto già sul telefono.
- **Non provato dal vivo**: un acquisto nuovo del Pro (l'account del proprietario l'ha già), il backup automatico dall'app di Play e il suo
  blocco tra due telefoni con lo stesso account, TalkBack, la tastiera su Android 8-10, l'installazione da zero, i soli dati mobili, i
  microstati nascosti e rimostrati, la card Duplicates con doppioni veri, il "+" del suggerimento di Milestones, il grassetto nel sottotesto
  di Simple mode, i widget nelle due lingue, il tasto di modifica di HyperOS tenendo premuto (senza `miuiWidget` forse non compare: in quel
  caso si toglie il link `miuiEditUri`).
- **Dati da correggere**: due commemorative hanno i dati Numista di un'altra moneta dello stesso anno, Lussemburgo 2012 "dynasty" (giusta N#29640) e Andorra 2021
  "seniors" (giusta N#302815): schede da leggere con l'API o a mano (`KNOWN_SHARED` nei test). Visti traducendo: sui cent di Andorra BCE ("aquila reale") e Numista (gipeto) non concordano.
- **Noto, non toccato**: le finestre di Reset, backup e ripristino contano le Regular per serie e taglio, la Home per riga: i numeri
  differiscono (286 e 290 per la stessa collezione) e non manca niente.
- **Pipeline**: il ramo locale `commemorative-2026` contiene i dati BCE 2026, le zecche corrette del 2026-12-29 e i testi italiani (`italian-texts`,
  unito lì il 2026-12-26), non unito a `main` né pushato: serve il sì. Finché
  non è unito, gli script dell'app vanno lanciati con quel ramo in checkout.
- **Commemorative 2026 ancora da completare**: 10 senza tiratura (Croazia x2, Irlanda x2, Vaticano x2, San Marino x2,
  Finlandia Pietilä, Portogallo Gulbenkian), 8 anche senza foto (le vaticane l'hanno dal CFN). Quando la BCE aggiorna la pagina: passi in NOTES.md della pipeline
  § "Commemorative 2026", poi lo script dell'app e una riga di chiave congelata per ognuna.
