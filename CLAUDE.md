# euro-coins-app

App Android (Kotlin, Jetpack Compose) per sfogliare e collezionare le monete in euro: 2 € commemorative (2004-oggi, 616 monete) e
serie divisionali 1 cent - 2 euro per paese ("Regular Issues", 41 serie, 328 righe). I dati vengono da un repo privato separato,
**[euro-coins-data-pipeline](../euro-coins-data-pipeline)**: l'app non fa scraping né validazione.

**Questo file si legge in ogni chat: deve restare corto (sotto i 25 KB).** Una decisione nuova va qui in UNA riga, senza racconto; il perché, se serve, in
**[STORIA.md](STORIA.md)**, che non si legge tutto: si cerca (`grep -n "^##" STORIA.md`, o il nome della classe). Se i due non
coincidono vale questo. Un lavoro finito si toglie dallo Stato.

**Stack**: Compose Material 3, Room, Coil 3, kotlinx.serialization, Navigation Compose, Haze, Credential Manager + Drive REST, Play
Billing 9.1. Nessun framework di DI: singleton in `EuroCoinsApplication` e `viewModelFactory`. minSdk 26, target 37. Pacchetti: STORIA.md § Struttura.

## Come si lavora

- **Lingua**: chat, commenti/KDoc, documenti e commit in **italiano**. Il proprietario non è un programmatore: frasi corte, parole semplici.
- **Veloci**: risposte corte, comandi raggruppati, niente giri ripetuti. Per una misura, un colore o uno spazio si sceglie PRIMA dal
  mockup con più valori a confronto, poi UNA sola build da mostrare.
- **Test quando servono**, in base a cosa cambia; dire sempre cosa non è stato provato:
  - **Documenti, note**: niente.
  - **Testo, colore, spazio, una schermata**: i test di quella parte (15 secondi), poi UNA copia sul telefono e UN'occhiata al punto cambiato, in una lingua
    sola. Niente altre schermate, temi, caratteri grandi o TalkBack, salvo che la modifica li tocchi.
  - **Dati utente, database, backup, acquisti**: sempre a fondo, senza sconti.
  - **Suite intera**: una volta, prima di chiedere l'unione (30 secondi). Dopo un'unione senza conflitti non si rifà.
  - **Release con R8**: una volta per versione, con il .aab, o se cambiano regole R8 o dipendenze.
- **Più difetti insieme = una build sola.** Non si aspetta il telefono per proseguire, e un controllo già riuscito non si ripete.
- **Grafica**: prima un parere esplicito e motivato (da consulente UI/UX), poi un **mockup inline in chat** (`show_widget`), poi il codice. Se il
  proprietario chiede un comportamento preciso, la propria alternativa si dice ma non si applica senza il suo sì.
- **Rami**: **mai merge o push su `main` senza una richiesta esplicita del proprietario in QUELLA chat.** Ogni chat lavora sul suo ramo
  (o worktree); un ramo unito si cancella ovunque. Tag solo locali, da non pubblicare: `archive/closed-test-vc2`, `archive/main-pre-squash`.
- **Commit**: messaggio che spiega il perché e le alternative scartate, trailer `Co-Authored-By`. Mai `git add -A` in un albero condiviso: solo i propri file.
- **Arrivo agli utenti**: una modifica arriva su Play solo con un nuovo .aab con `versionCode` più alto. Ricordarlo a fine lavoro.

## Chat di coordinamento ("master")

- **Una chat coordina, le altre lavorano.** La master decide con il proprietario, apre le chat, controlla che il risultato sia committato e annotato,
  tiene aggiornato lo Stato e fa i passi d'insieme (.aab, Play Console).
- **Fine di un lavoro**: la chat che l'ha fatto unisce in `main` (solo con il sì) e **lo scrive subito alla master con `SendMessage`** (la nota
  automatica non parte se il sì glielo dà il proprietario lì): commit, test, cosa non ha provato, cosa blocca altre chat. La master controlla da sé, chiede al proprietario se archiviarla o se c'è altro da cambiare, e **sblocca da sola le chat che aspettavano**.
- **Le chat di lavoro le apre da sola**, senza chiedere, per ciò che il proprietario chiede; le idee proprie invece si propongono. Restano da
  chiedere ogni volta: merge, push, pubblicazioni, Play Console, scelte grafiche, archiviazione di una chat.
- **Quando aprirne una**: ricerca, dati, mockup, o più di un paio di modifiche. Nella master solo decisioni e correzioni di pochi minuti.
  Un ritocco torna nella chat che ha fatto il lavoro.
- **Brief completo**: obiettivo, file, cosa vuol dire "finito", autorizzazioni, id della master e resoconto con `SendMessage`. Una sola chat alla volta modifica questa cartella; in parallelo solo con worktree separati.
- **Modello e impegno li sceglie la master** e li dice: Sonnet low/medium per testi e ritocchi già decisi; Sonnet medium per prove e .aab; Opus
  medium per mockup e grafica; Opus high per database, backup, acquisti e bug difficili. Mai sopra l'impegno della master.
- **Avvisare da sola quando la master va ricreata**: dopo il secondo riassunto automatico, quando
  dimentica o ripete cose già decise, o a fine versione. Prima si scrive qui ciò che è aperto, poi si propone la chat nuova con il suo brief.
- **La memoria è nei file, non nelle chat**: una decisione che conta va in CLAUDE.md, STORIA.md o in un commit prima di chiudere.

## Testi

- L'app è in **inglese (base) e italiano**. Un testo nuovo = una riga in `res/values/strings.xml` E una in `res/values-it/strings.xml` (plurali in
  `<plurals>`), mai nel codice; si legge con `str(…)` o `plural(…)`. Prezzi, decimali e ordinali con `text/Formats.kt`, date con `Texts.locale`. Una `val` di
  primo livello con un testo vuole `get()`. `TextsTest` fallisce se manca una lingua. Glossario: STORIA.md § Lingua. Nel .aab `enableSplit = false`.
- **Corti, una riga, parole semplici**, in minuscolo con l'iniziale maiuscola. In italiano "Rimuovi", mai "Togli". Mai "Bought" né "comprata": una
  moneta si trova, si riceve, si eredita. "Reset" rimette com'era un pannello, "Azzera" cancella la collezione.
- **"Monaco di Baviera" sempre intero**: "Monaco" da solo è il Principato.
- **Testo che non ci sta**: `ShrinkingText`, mai i puntini (mai `TextOverflow.Ellipsis` insieme: rimpicciolisce tutto).

## Build e test

```bash
export JAVA_HOME="C:\Program Files\Microsoft\jdk-25.0.5.103-hotspot"
./gradlew.bat --offline :app:assembleDebug :app:testDebugUnitTest
```

- Sempre `--offline` (Material 3 fermo alla 1.3.2). Script del repo in PowerShell; Python solo con `uv`: `uv run --no-project --python 3.12 …`.
- 643 test JVM (2026-12-31), si rilanciano da soli anche se cambia un asset. Solo alcuni: `--tests '*NotStruckTest'`. Nessun test di UI né di Drive/Billing veri.
- Una build alla volta (il PC ha poca memoria). Se un giro passa il minuto senza un motivo (worktree nuovo, dipendenze), cercare perché: STORIA.md § Build e test più veloci.
- **Il lint non gira offline**: `lintVital*` si salta con `-x`. Non dire di averlo fatto.
- Worktree nuovo: copiare `local.properties` dalla cartella principale. Mai committarlo, né `keystore.properties`.

## Telefono (prove)

- Solo il telefono, **mai l'emulatore**. `adb` dell'SDK (non quello in `C:\adb`), `-s 487e0cf2`, `MSYS_NO_PATHCONV=1` da Git Bash.
- **È il telefono personale del proprietario e lo usa durante le prove.** Prima di OGNI tocco `dumpsys window | grep mCurrentFocus` deve contenere
  `com.michele.eurocoins`, altrimenti fermarsi. Uno screenshot di un'altra app si cancella e non si descrive.
- **Mai disinstallare l'app vera** (cancella la collezione) senza un backup Drive appena fatto e il sì del proprietario.
- L'app vera viene da Play: una build locale non si installa sopra e `run-as` non funziona. Si prova con la copia **"Euro Coins TEST"**
  (`com.michele.eurocoins.prova`, Pro acceso, niente accesso Google), che si aggiorna da sola con `adb install -r`: non chiedere di toccare
  "Installa". Non toglierla senza il suo sì. **Un comando solo**: `.\scripts\prova-telefono.ps1` (ramo in checkout, o `-Ramo main`): unisce il ramo nel
  worktree `.claude/worktrees/prova-telefono` (HEAD staccato, commit "SOLO PROVA" da non unire mai), compila senza R8 e installa. Va bene anche per le animazioni.
- **Timeout dello schermo**: a inizio sessione 30 minuti (`settings put system screen_off_timeout 1800000`); si rimette a `30000` SOLO quando il
  proprietario dice che ha finito. Uno schermo bloccato lo sblocca lui.
- Screenshot: `screencap -p /sdcard/s.png` + `adb pull` (non `exec-out`), poi cancellarlo. Font: `font_scale 1.3`, poi rimettere `1.0`.
- Monete di prova nell'app vera: prima spegnere il backup automatico, poi riaccenderlo dopo averle tolte.

## Dati

- **Commemorative**: `assets/coins.json`. **Mai rifare l'export intero**: per un anno `scripts\update-commemorative-year.ps1`, poi
  `scripts\export-mint-letters.ps1`; solo i designer con `scripts\merge-commemorative-designers.ps1`.
- **Regular Issues**: `assets/regular_issues.json` da `scripts\export-regular-issues.ps1` (`-ExcludeNumista` = piano B senza Numista). Gli script leggono la
  CARTELLA della pipeline, qualunque ramo sia in checkout.
- **Tirature delle serie, una regola sola**: la base è Numista; dove una fonte ufficiale (emittente, zecca, Gazzetta) dimostra che è sbagliato o
  incompleto vince quella, una riga per numero con il suo documento (`official_mintages/registro-*.csv` della pipeline). Nel dubbio non si tocca. Foto e
  commemorative restano della BCE. Mai sostituire Numista paese per paese. Giro: registro → `build_mintage_corrections.py` → i due export dell'app →
  `compare_mintage_assets.py` (pipeline). Gli enti stanno in `fonti_tirature` e nei crediti ("Mintages: Gazzetta Ufficiale").
- **Moneta barrata = non coniata, "—" = dato assente** (`non_coniate`, `NotStruckSign`): il simbolo solo con una fonte ufficiale, solo nelle tabelle per
  anno (sotto, la legenda spiega ogni segno presente, anche il solo "—"), mai nei conteggi; se c'è un numero vince il numero. Germania e Austria solo sotto Standard. Dato: `not_minted.py` della pipeline.
- **Tirature 2026**: una moneta con la sola fonte nazionale ha "—", mai il numero annunciato. La nota "More coins…" resta finché l'anno non è completo.
- **Una scheda Numista = una moneta** (lo controlla `RegularIssuesAssetTest`): gli abbinamenti sbagliati si fissano in `MANUAL_TYPE_OVERRIDES` della pipeline.
- **Foto**: BCE; dall'emittente nazionale solo Vaticano (CFN) e Lussemburgo 2026 (BCL: otto monete in una foto, `cutCoins`). Se la BCE pubblica la
  sua, vince la BCE. La fonte si ricava dall'indirizzo (`isCfnPhoto`), mai da `fonteDati`, che è nella chiave.
- **Chiavi congelate**: se una moneta pubblicata cambia fonte o titolo si aggiunge una riga a `FROZEN_COIN_KEYS`; mai togliere righe. A ogni .aab le
  chiavi nuove vanno in `published_coin_keys.txt`.
- **Zecche**: i Dettagli dicono le stesse della tabella per anno (`RegularIssueImage.displayMint`), mai l'elenco grezzo di Numista.
- **Seeding**: l'hash dell'asset decide se ripopolare (`ensureSeeded`). Gli id si rigenerano: i dati utente si agganciano a `stableKey`. Se una
  migrazione aggiunge una colonna già presente nel JSON, alzare `CoinRepository.SEED_VERSION`.
- **In interfaccia mai i campi grezzi**: `displayCountry()`, `displayTema()`, `displayMint()`, `displayImageLicense()`, `displaySourceName()`.
- **Immagini**: mai nell'APK. Di ogni foto si tengono due copie WebP (pacchetto `photos/`): miniatura e foto grande. Cambiate le miniature si alza
  `THUMBNAILS_VERSION`; **`LARGE_PHOTOS_VERSION` solo se indispensabile: ogni telefono riscarica 159 MB**. Download in anticipo **mai con i dati
  mobili**. Stato del segnaposto: `painter.state.collectAsState()`, MAI `.value`.
- **Testi italiani**: `assets/texts_it.json`, solo da mostrare (`tema` resta inglese: è nella chiave). Titoli fino a 100 caratteri (`titoli_corti` in `manual_it.json`); "2 €", mai "€2". Dopo un aggiornamento:
  `scripts/build_translations.py` nella pipeline, poi `scripts\export-texts.ps1`.
- **Descrizioni delle serie**: paragrafi scelti a mano in `SERIES_PARAGRAPH_STARTS`, fonti tutte in fondo con il link vero (`textSourceUrl`, mai indovinato).
- **Licenze**: foto BCE e dati Numista nel repo PUBBLICO: rischio noto e accettato. Restano sempre "Data: Numista N#…" e il link; sotto la stella
  greca (Robin Boitard, CC BY-SA 4.0) restano autore, licenza e "ritagliata".
- **Trappole**: per 7 paesi la tiratura BCE è un contingente; tirature Numista e BCE non si fondono mai; un campo nuovo in un JSON salvato in Room
  vuole un **default**, o l'app va in crash all'avvio. Il resto: STORIA.md § Cose da sapere sul dataset.
- **Controllo mensile** delle pagine BCE: attività `controllo-monete-mensile`, il 2 del mese; segnala e basta.

## Database e backup

- Room, versione **14**. **Migrazioni esplicite, mai `fallbackToDestructiveMigration`** (cancellerebbe la collezione). Si accodano, non si
  riscrivono; il SQL deve coincidere con `CoinDatabase_Impl.kt`. Cambiare chiave primaria = ricostruire la tabella copiando TUTTE le colonne.
- Dati utente separati dal catalogo: `collection_items` (`coinKey`, `quality`, `mint`) e `regular_collection_items` (`seriesKey`, `taglio`, `anno`,
  `quality`, `variety`, `mint`). `anno` 0 = "No year", `mint` "" = "No mint", `NO_FINISH` = "No finish". `copies` 1-99: la prima moneta nelle colonne,
  le altre in `others` (JSON, si leggono con `coins()`). Note generali in tabelle proprie, tolte nella stessa transazione dell'ultima voce. In
  salvataggio `others`, `coinNote` e nota `null` = "non toccare".
- **Backup su Drive** (`appDataFolder`): la versione del file è la più bassa che basta (`BackupFile.versionFor`, 4-8); un file più nuovo dell'app si
  rifiuta. Mai caricare una collezione vuota. Il salvataggio automatico sovrascrive solo un file scritto da questo telefono (`isOwn`); dopo un Reset
  aspetta un backup a mano. Un upload senza risposta resta `unconfirmed`.

## Funzioni: regole in vigore

- **Collezione**: pannello con Standard / BU / Proof; **niente già scelto**, né finitura né anno (`openingYear`: solo quello indicato o già posseduto), e "Save" spento finché mancano. Uscire con dati non salvati chiede
  conferma. **Simple mode** (`quick_add`): il tocco aggiunge o toglie "No finish"; togliere una moneta con dettagli chiede conferma.
- **Pro** (`euro_coins_pro`, 2,99 €, una tantum): Statistics, zecche tedesche A D F G J, doppioni e note, CSV. **Niente pubblicità, e i doppioni (numero
  compreso) restano a pagamento.** Si compra solo da `ProSheet`. Perdere il Pro non nasconde né cancella mai dati. Nelle build di sviluppo: Developer → "Pro source".
- **Doppioni**: ogni moneta uguale ha prezzo, data e nota suoi (`CoinPages.kt`); nel dettaglio UNA riga, mai l'elenco. I totali contano monete diverse, mai copie.
- **Statistics**: pagina sua, dal menu della Home; da Free è vera la prima card, poi l'invito e le altre sfocate (illeggibili). Ogni card ha qualcosa di cliccabile (tranne Duplicates vuota).
- **Medaglie** (gratis): 16 per tutti e 4 del Pro in fondo, non contate senza. Avviso (`BadgeCenter`) solo dopo un salvataggio a mano. I nomi di `BadgeId` non si cambiano. "100 monete" sono commemorative: lo dice la descrizione ("Colleziona…").
- **Insights** (History, Coins, Finishes): libere, parlano dell'euro e non della collezione. In Finishes solo fatti letti nelle fonti citate.
- **Primo avvio** (`WelcomeSheet`): una scheda e una domanda, niente Google. Simple mode accesa SOLO chiudendo il benvenuto: il valore di base di
  `quick_add` resta spento. La chiave resta `setup_tour`.
- **Promemoria di backup**: da 20 monete se mai salvata su Drive (`everSaved`); la X lo chiude per sempre.
- **Pagina della moneta**: la collezione sta subito sotto la foto (`CollectionBlock`), mai "Posseduta" sulla foto.
- **Ricerca** (`Search.kt`, `DescriptionSearch.kt`): trova sempre le monete, da ogni scheda; dentro un elenco cerca solo lì; le descrizioni in un gruppo a parte, nella lingua dell'app, per parole intere, le comuni in fondo. "Indietro" la svuota con `InterceptBack`, mai `BackHandler`. "Forse cercavi" (`SpellingSuggestion.kt`): una proposta, solo con zero risultati e se ne porta. `CommonNames.kt`: solo altri nomi della stessa cosa, mai associazioni.
- **Ordina e Filtri**: due pannelli uguali; il pallino sta **solo sui filtri**. "Reset" in tutti i pannelli, solo se c'è qualcosa da rimettere.
- **Lista delle mancanti**: gratis, testo semplice, mai tagliato.
- **Scelta della serie** (`SeriesShowcase`): vetrina verde con il 2 euro di ogni serie in un anello a **16 onde** (Home e widget 12). Una sola serie = dritti alle monete.
- **Navigazione**: schede con `TabPager` (la scheda la decide il pager); elenco e pagina nel `SavedStateHandle`, e la pagina passa sempre da `pageIn`, o riaprendo l'app va in crash.
- **Solo in verticale** (tablet esclusi); `MainActivity` non si ricrea per tema, caratteri o misura.
- **Designer**: solo "Designer", mai l'incisore; nome "probabile" con l'icona oro. Pillola "Joint", mai "Common issue".
- **Informazioni**: una libreria nuova si aggiunge a `assets/licenses.txt`.
- **Widget** (gratis): **mai il meta-data `miuiWidget`** (HyperOS toglie l'app dal suo elenco). Cambiato il disegno: `scripts\make-widget-previews.ps1`.

## Aspetto

- **Colori** (`Color.kt`, `Theme.kt`): fondi quasi neutri, UN colore d'azione verde-petrolio, **menta = "scelto"**, **oro** decorativo o dato
  incerto, rosso solo per ciò che distrugge.
- **Superfici**: card neutre SENZA contorno; i bordi solo dove dicono qualcosa. **Forme**: pillola = controllo o etichetta, rettangolo morbido =
  contenuto (22 dp schede della Home e foto, 14 dp le altre card).
- **Componenti obbligati**: `PillSegmented` (mai `SegmentedButton`), `AppSheet` (mai `ModalBottomSheet` a mano; gestisce anche la tastiera; si salva
  PRIMA, poi `sheet.close()`), `AppTopBar`, `EmptyState`, `CollectionProgressBar` e `CollectionProgressRing`.
- **Righe degli elenchi** (`ListRowParts.kt`): foto 84 dp, card 96 dp, titolo su 3 righe da 14 sp o 4 da 12; una misura sola ovunque.
- **Segni di tocco** (`TapSigns.kt`): `OpensArrow` = apre una pagina o un pannello, `ExpandArrow` = si allarga sul posto, "apri fuori" = sito, "+" =
  aggiunge. Nessun segno su pulsanti, chip, pillole, monete nelle liste, schede dei paesi. "Tocca…" solo con `TapHint`.
- **Simboli delle note**: "i" verde solo se si tocca; esclamativo oro = dato incerto; triangolo rosso = si perde qualcosa; il resto testo grigio.
- **Impostazioni** (`SettingsRows.kt`): una card per gruppo, icona grigia, al massimo un sottotitolo; Reset in fondo, da solo. Un pannello solo da leggere non ha "Chiudi".
- **Movimento**: durate e curve solo da `Motion.kt`. Le onde si muovono solo quando si apre la pagina o cambia un valore, poi si fermano.
- **Onda = quanto manca a un completamento** (`WaveBar`, anelli, Milestones); una quota o un conteggio ha la barra dritta (Shine, spesa per anno).
- **Caratteri grandi**: mai altezze fisse attorno a un testo (`heightIn(min = …)`), né ricavate da `lineHeight.toDp()`: misurare il testo.
- **Schermate che scorrono**: fino al bordo in basso, con lo spazio della barra dei gesti DENTRO lo scorrimento.
- **Tipografia**: serif (Fraunces) solo per titoli delle barre in alto, delle schede della Home e anni/tagli grandi; il resto sans. Un altro font richiede il sì del proprietario.
- **Home**: due schede verdi sempre alte uguali e con monete della stessa misura (`HomeStack`), che si stringono se i testi crescono (`HomeBand.kt`), quattro monete al giorno, "94 of 616" e anello; mai
  100% se manca una moneta. In alto, per tutti: pillola Medaglie ("4 / 16"), cerchio Menu (`HomeMenuPanel` sotto il tasto, mai dal basso né in una finestra: Statistics, Insights, Impostazioni). Una scheda senza monete dice cosa sono.

## Da non riproporre (il perché in STORIA.md)

- **Home**: mosaico 2×2 o schede basse, scheda di Statistics, "superficie unica", vetrina + due righe, due colonne, carosello, barra "liquido" piena, un colore diverso per
  Regular Issues, bordo semitrasparente, riga di totali o di Medaglie in fondo, anello a sinistra, cerchio con la freccia, quattro cerchi in alto, barra in basso.
- **Insights e Statistics**: scheda "Guida" sui casi particolari, lettere di zecca dentro Finishes, card "Come tenerle", evidenziare le monete della
  stessa famiglia in Coins, "Added over time", mappa a tessere, valore di mercato, rarità dalle tirature, medaglia "Shopping spree", invito al Pro bianco o fermo, Medaglie e Statistics insieme.
- **Pagina della moneta**: ritaglio a cerchio della foto, Engraver accanto a Designer, riga "Total (ECB)", pulsante sulla foto o fisso in basso, tirature a
  righe con FDC e FS per intero, elenco delle singole monete nella card, nota sulla divisione per zecca (Grecia 2002).
- **Collezione**: filtro per zecca e tocco sui cerchi A D F G J, Undo flottante, doppia collezione semplice e dettagliata, contatori delle copie sempre
  in vista, filtro "Duplicates", condivisione dei doppioni, doppioni gratis.
- **Scelta della serie**: chip in riga, pillola unica o che scorre, foto nei pulsanti, menu sotto il titolo, scheda in alto con pannello, serie che si
  aprono sul posto o in fila, album a griglia, schede con foto piccola, moneta gigante, linea del tempo, arrivo diretto alle monete.
- **Pro e avvio**: righe del Pro nella scheda delle Impostazioni, "What's included" con acquisto dal prezzo, pagina per le donazioni, accesso Google
  nel benvenuto, percorso guidato, benvenuto a pagina intera.
- **Altro**: pallini o frecce come indicatore di pagina, animazione "alla Tinder", nascondere la barra di ricerca, onde sempre in movimento; nei
  widget moneta del giorno, "+", sfondo finto e animazioni.

## Rilascio

- `versionCode` **6** nel test interno di Play dal 2026-12-28: il prossimo .aab ha **7 o più**. I .aab stanno in `C:\Users\mik16\EuroCoins-release\`.
- Chiave di upload in `C:\Users\mik16\EuroCoinsKeys\` (fuori dal repo, mai leggerla):
  `./gradlew.bat :app:bundleRelease -x lintVitalRelease -x lintVitalAnalyzeRelease -x lintVitalReportRelease`.
- `baseline-prof.txt` fa compilare l'app all'installazione: non toglierlo (transizioni a scatti).
- R8 attivo: dopo un cambio di regole o dipendenze provare una release sul telefono. `allowBackup="false"`: si ripristina solo da Drive.
- **Caricamento** (Claude dal browser dell'app, accesso Google del proprietario): Test interno → bozza → verifica → pubblica. Note solo in en-US.
- **Play Console**: dichiarati niente annunci né ID pubblicità, sicurezza dei dati, stato di commerciante (lo sceglie il proprietario). Se
  l'app manda fuori dati nuovi si aggiornano quella scheda E `docs/privacy/`, che si pubblica a ogni push di `main`. Le modifiche non sono inviate
  alla revisione. Produzione bloccata dal test chiuso (12 tester per 14 giorni): riprendere solo se lo chiede.

## Stato dei lavori (al 2026-12-31)

Solo ciò che è **aperto**.

- **Per la versione 7** (in `main`, non pushato): vedi `git log origin/main..main`. Poi: check finale con R8 e .aab.
- **Mai provato sul telefono per la 7**: release con R8; tutto ciò che si vede senza Pro; fluidità e contrasto; "Forse cercavi" nelle Regular; Medaglie con zero monete, mappe di Insights con i soli dati mobili; TalkBack; tabella tedesca senza Pro con la moneta barrata;
  foto grandi con il tema chiaro e oltre il 130%; Home con il promemoria di backup e onde con il tema chiaro, al 100% o senza Pro; in italiano e con caratteri grandi tutto, tranne elenchi, ricerca e Home.
- **Obiettivo prima di pubblicare**: almeno 8 per estetica e funzioni. Al 2026-12-31: estetica 8,5, **funzioni 7,5**, prima di ricerca tollerante e anno da scegliere.
- **Prima del lancio pubblico**, solo se lo chiede: scheda di Play in italiano, 12 tester (con App Hive; le app degli altri mai sul telefono con la
  collezione vera), commercialista per il Pro, permesso di Numista.
- **Da provare con l'app di Play**: ripristino vero con la 6, widget, invio della lista delle mancanti, acquisto nuovo del Pro, backup automatico e blocco tra due
  telefoni, voce di TalkBack, tastiera su Android 8-10, installazione da zero, soli dati mobili, microstati nascosti, card Duplicates con doppioni
  veri, "+" di Milestones, tasto di modifica dei widget in HyperOS (se non compare, togliere il link `miuiEditUri`).
- **Difetti piccoli**: filo bianco attorno ad alcune monete negli elenchi (Belgio 2024, Croazia 2025), da ritagliare solo se dà fastidio; bordo della barra di ricerca senza nome per TalkBack; con una tastiera collegata, Tab può passare alla moneta vicina.
- **Dati**: sui cent di Andorra BCE ("aquila reale") e Numista (gipeto) non concordano. Commemorative 2026: 10 senza tiratura (Croazia x2, Irlanda x2,
  Vaticano x2, San Marino x2, Finlandia Pietilä, Portogallo Gulbenkian), 8 senza foto; quando la BCE aggiorna: NOTES.md della pipeline § "Commemorative
  2026", poi lo script dell'app e una chiave congelata per ognuna.
- **Tirature ancora aperte**: Malta 2020-2026 (56 numeri pronti, la Banca centrale rifiuta l'accesso: serve una persona che apra le pagine); set tedeschi 2026
  (solo il massimo: aspettare la statistica); Finlandia 20 cent BU 2022 e Vaticano 50 cent BU 2018 e 2020 da ricontrollare; Malta 2009-2010 e Italia 1 e 2 cent 2018-2023
  forse non coniate, senza una riga ufficiale nel registro. `-ExcludeNumista` si ferma su Monaco 2 euro. Documento per il proprietario: `export_mintages_workbook.py` (pipeline).
- **Pipeline**: tutto sul ramo locale `commemorative-2026`, non unito né pushato (serve il sì): gli script dell'app vanno lanciati con quel ramo.
- **Rimandata, non bocciata**: vista a foto degli elenchi.
- **Noto, non toccato**: Reset, backup e ripristino contano le Regular per serie e taglio, la Home per riga (286 e 290).
