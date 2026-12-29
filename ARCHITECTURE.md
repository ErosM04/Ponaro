# Architettura di Ponaro

## Index
1. [Cos'è Ponaro](#1-cosè-ponaro)
2. [Struttura del progetto](#2-struttura-del-progetto)
3. [Architettura e flusso dati](#3-architettura-e-flusso-dati)
4. [Modello dati](#4-modello-dati)
5. [Logiche da conoscere prima di modificare il codice](#5-logiche-da-conoscere-prima-di-modificare-il-codice)
6. [Build, test e release](#6-build-test-e-release)
7. [Come estendere l'app (guida per agenti)](#7-come-estendere-lapp-guida-per-agenti)
8. [Problemi noti e limiti attuali](#8-problemi-noti-e-limiti-attuali)
9. [Migliorie consigliate](#9-migliorie-consigliate-in-ordine-di-priorità)
10. [Riepilogo rapido per un agente](#10-riepilogo-rapido-per-un-agente)

## 1. Cos'è Ponaro

Ponaro è un'app Android per gestire le galline di un pollaio. Permette di registrare galline e galli con foto, dati anagrafici, razza, zona e caratteristiche, gestire le razze (incluse le razze ibride con ascendenze), le zone del pollaio e le covate.

Caratteristiche principali:

- Galline con 0-3 foto (galleria o fotocamera), ritagliabili, compresse e salvate nella memoria interna dell'app.
- Nome automatico `Gallina_X` / `Gallo_X` / `Gallx_X` quando non specificato.
- Sesso maschio / femmina / sconosciuto; l'uovo e il loro numero di covate sono mostrati e impostabili solo per le femmine.
- Razze con caratteristiche predefinite tri-stato (`ovaiola`, `da carne`, `ornamentale`, `nana`, `gigante`) più `particolarità`, e possibilità di sovrascriverle per la singola gallina; salvare una razza utente propaga le caratteristiche alle sue galline, lasciando intatte quelle personalizzate.
- Razza speciale "Ibrido" con caratteristiche nulle e due ascendenze selezionabili sulla singola gallina; nelle tile espanse di Home e Forno gli antenati della gallina ibrida compaiono nella parte alta della tile, subito sotto il nome della razza già presente, senza ripeterlo, con i rami `├──`/`└──` compatti (es. sotto `Ibrido`: `├── Padovana` e `└── Ibrido`, oppure `└── Marans` con una sola ascendenza). Nel form gallina la particolarità delle galline ibride propone come suggerimenti le frasi già usate e le rimuove quando nessuna gallina ibrida le usa più (stesso comportamento dei tipi di mangime). Prima e seconda ascendenza non possono essere uguali: ogni picker esclude l'altra già selezionata e `MIGRATION_12_13` azzera `chickens.ancestry2Id` quando coincide con `ancestry1Id` nei database vecchi.
- Razze con 0-3 foto (solo razze utente, da galleria o fotocamera); le razze predefinite leggono 1-3 immagini dalle cartelle in `assets/breeds` e non sono modificabili.
- Foto di galline e razze ingrandibili a schermo intero toccando l'immagine: niente chiusura al tocco, freccia indietro in alto o tasto/gesto indietro dello smartphone, pinch-to-zoom con trascinamento, e icona Download in alto a destra per salvare la foto nella cartella scelta (default Download, modificabile in Impostazioni → Download foto) con snackbar "Foto scaricata nella cartella [nome]"; le foto delle galline vengono salvate come `[nome pollo]_N[1-3]_[yyyy-MM-dd].[ext]`, i permessi di archiviazione vengono chiesti solo su Android 8-9 quando si salva in Download.
- Note libere per ogni gallina (massimo 500 caratteri); il nome della gallina e quello della razza sono limitati a 50 caratteri e la particolarità (razza o singola gallina) a 80. Il nome delle razze predefinite è bloccato e i nomi delle razze sono unici: un nome già usato (predefinito o custom) blocca il salvataggio mostrando la snackbar dedicata.
- Zone con 8 colori fissi e "Zona principale" predefinita, non eliminabile (flag `isMain`) anche se rinominata.
- Covate con durata di 21 giorni o date personalizzate, nome derivato da covatrice (o "Incubatrice") e mese, aggiunta al calendario del dispositivo. Nel dialog di creazione/modifica covata si può scegliere "Incubatrice" al posto di una gallina covatrice; in Covate le covate senza covatrice compaiono in un widget "Incubatrice" in cima, con l'icona dedicata (`assets/icons/egg-incubator.png`), espandibile come quelli delle galline. La covata dell'incubatore può essere scelta come covata di origine di un pollo e il picker mostra l'icona dell'incubatrice. Le covate dell'incubatrice non contano tra le covate delle galline e restano intatte se si elimina una gallina.
- Home con ordinamento, tile espandibili e due layout (elenco / griglia 2 colonne); con ordinamento per zona mostra una tile per zona (nome, numero di galline, colore della zona) che può nascondere le galline associate ed è fissabile con un pin, salvato nel DB.
- Trend accessibile da un FAB in Covate (icona Monitoring) che apre una schermata senza bottom bar con due grafici a curva (area sottesa trasparente): numero di covate per metà mese (data di inizio) e numero di pulcini nati per metà mese (data di fine), sommando tutti gli anni; l'asse del tempo etichetta ogni metà mese con giorni e mese (es. "1-15 Nov", "16-30 Nov", con il giorno in più sulla seconda metà dei mesi dispari). Se lo schermo è più largo che alto o in landscape il tempo è sull'asse delle ascisse, altrimenti sulle ordinate. Il titolo del primo grafico ha l'icona `assets/icons/broody_hen.png`, quello del secondo `assets/icons/chick.png`; l'altezza del grafico è 560 dp in verticale e 420 dp in orizzontale per distanziare le etichette dell'asse del tempo.
- Forno accessibile da un FAB rosso in Home sopra "Aggiungi": sostituisce Home nella prima voce della bottom bar (Conti resta nell'ultima); il Forno ha un FAB color Aggiungi con icona `chicken-coop.png` e testo Home che riporta alla Home. Il cambio Home/Forno resta cambiando scheda ma si azzera chiudendo l'app. Nelle tile delle galline in forno, accanto a Sesso/Fa uova/Età, un box mostra l'importo del movimento Carne/Pollo associato (formato compatto senza decimali inutili, verde se positivo, rosso se negativo, neutro se zero).
- Conti con sottotitolo "X movimenti", widget Bilancio, nella lista Movimenti, dopo i movimenti, una card resoconto per ogni anno passato che ha movimenti (escluso l'anno corrente): mostra bilancio iniziale/finale cumulativo, entrate e uscite iniziali/finali, numero di movimenti e, per ogni categoria presente, numero di movimenti e bilancio; toccando la card si espande e sotto compaiono i movimenti di quell'anno (nascosti di default), (in tema scuro color/border al 65%, in tema chiaro colori pieni; titolo grande bianco in tema scuro, valore attuale a destra che va sotto il titolo se troppo largo, valore precedente in piccolo sotto e icona Trending Up/Down colorata; in basso una riga "Entrate/Uscite tot." con "X € / Y €" a destra, X entrate in verde e Y uscite in rosso, oppure se non entra due righe separate "Entrate tot." e "Uscite tot."), elenco Movimenti in box con icona categoria (Wheat per Mangime, Restaurant per Mangiato, asset Coil per Carne/Pollo o foto della gallina associata con icona categoria sovraimpressa e immagine attenuata per Carne/Mangiato/Pollo; se la gallina non ha foto resta solo l'icona categoria, icone thematiche bianche in tema scuro e scure in chiaro), data, quantità (kg per Carne/Mangiato/Mangime, assente per Pollo) e prezzo unitario (al kg "10,00 €/kg" se in kg, "X €/l'uno" se a numero) su una riga se entra o una voce per riga se troppo lunga, importo colorato, cestino con conferma e modifica; ricerca, filtri (tipo, categoria, periodo con date Da/A, range di importo assoluto) con limiti ricalcolati sulla lista corrente e che seguono gli estremi, ordinamento per data (default), nome o categoria e direzione; nella top bar c'è l'icona `PonaroIcons.FileExport` (Material Symbols "file_export") prima dell'ingranaggio Impostazioni per esportare tutti i movimenti in CSV; Aggiungi diventa Annulla e apre le categorie Uova, Mangime, Carne, Mangiato, Pollo, Altro; editor con nome prodotto (per Mangime anche "Tipo di mangime" con suggerimenti dai valori già usati e nome finale "Nome prodotto Tipo di mangime"; per Carne/Mangiato/Pollo selettore "Nome pollo (dal Forno)" delle galline in forno con foto; quantità kg per Carne/Mangiato, assente per Pollo), quantità vuota di default (kg per Mangime, slider Numero/Kilogrammi solo per Altro), importo in € e slider Entrata/Uscita rosso/verde con barra sempre piena e pallino color inattivo dentro la barra dal lato dell'opzione non selezionata (per Mangiato al loro posto un box colorato centrato "Valore: X €/kg" con icona info che apre il dialog esplicativo), campo Data con date picker (default oggi in creazione, modificabile in modifica), errori sotto i singoli campi, tasto Conteggia e Elimina movimento in modifica.
- Swipe orizzontale tra le schermate principali (Home/Forno, Razze, Zone, Covate, Conti).
- Scorciatoie statiche dal long-press dell'icona: "Nuova gallina" apre il form di una nuova gallina, "Nuova covata" apre Covate con il dialogo di creazione già aperto, "Nuovo movimento" apre la pagina Conti; per ora tutte usano l'icona dell'app.
- Ricerca per nome in tutte le schermate principali (galline in Home e Forno, covate per nome della covatrice in Covate, razze in Razze, zone in Zone) con campo in cima alla schermata, sotto l'app bar, focus e tastiera automatici all'apertura e X che svuota e annulla il filtro.
- Filtri strutturati per le galline in Home e Forno: tasto a destra del campo di ricerca che apre un pannello con sesso, fa uova, zona, covate minime, razza, caratteristiche (senza particolarità), ascendenza (prima e seconda, con ordine indipendente), range di età con slider a due estremità e range delle date di nascita (più dipartita nel Forno), con limiti aggiornati sulla lista corrente. Anche i Conti hanno filtri strutturati con limiti adattivi per periodo e importo.
- Le liste delle schermate principali scorrono dietro la bottom bar flottante (visibili nei margini e sotto i bordi stondati), con padding finale calcolato per lasciare l'ultimo elemento sopra la barra; i FAB restano sopra la barra.
- Covate modificabili (date, uova, pulcini) con nome aggiornato automaticamente; se le date cambiano, un dialog elenca i polli associati e alla conferma aggiorna la loro data di nascita alla nuova fine della covata (spostando anche le date di dipartita allo stesso giorno se precedenti).
- Tema Material 3 caldo (arancio/marrone), chiaro e scuro, con scelta manuale in Impostazioni (Dispositivo/Chiaro/Scuro). I FAB usano `primary` in tema chiaro e `primaryContainer` in tema scuro.
- Esportazione e importazione complete dalle Impostazioni: un archivio ZIP con database, foto, preferenze (tema e ordinamenti) e manifest.
- Prestazioni: l'opzione "Velocizza app" (spenta di default, salvata nel DB) crea copie ridotte delle foto per le liste, con dimensione legata alla larghezza dello schermo; le versioni intere restano per viewer a schermo intero e cropper.
- Aggiornamenti in-app: all'avvio l'app interroga l'ultima release GitHub e, se più recente, mostra le novità e scarica/installa l'APK senza uscire dall'app.
- App bloccata in orientamento portrait (`android:screenOrientation="portrait"`).

Stack: Kotlin, Jetpack Compose, Material 3, Navigation Compose, Room, Coil 3, Storage Access Framework (`OpenDocument`), MVVM con `ViewModel` + `StateFlow`.

---

## 2. Struttura del progetto

```
app/src/main/
├── AndroidManifest.xml              Activity principale, Application, FileProvider per fotocamera e aggiornamenti
├── java/ErosM04/ponaro/
│   ├── MainActivity.kt              Entry point Compose, edge-to-edge, tema scelto dall'utente
│   ├── PonaroApp.kt                 Application: database, repository e preferenza del tema
│   ├── data/
│   │   ├── Models.kt                Entity Room (Chicken, Breed, Zone, Clutch, Movement, AppSettings), enum, Converters
│   │   ├── ChickenFilters.kt        Modello, enum e serializzazione dei filtri galline
│   │   ├── ChickenFilterEngine.kt   Motore puro `filterChickens`: range, normalizzazione e limiti adattivi
│   │   ├── ClutchTrends.kt          Bucket di mezzo mese e aggregazione covate/pulcini per la schermata Trend
│   │   ├── MovementLogic.kt         Modello/motore puro di filtri, ordinamento, importi e quantità dei movimenti
│   │   ├── MovementReports.kt       Resoconti annuali dei movimenti (YearReport, YearCategorySummary)
│   │   ├── MovementCsv.kt           Export CSV movimenti (UTF-8 con BOM, separatore `;`, escaping)
│   │   ├── ChickenSorting.kt        Ordinamento condiviso Home/Forno, ZoneGroup e raggruppamento per zona
│   │   ├── PonaroDao.kt             Query e operazioni Room
│   │   ├── PonaroDatabase.kt        Database, seed, registrazione delle migrazioni non distruttive
│   │   ├── Migrations.kt            Migrazioni Room 8→9, 9→10, 10→11, 11→12, 12→13 e 13→14
│   │   ├── PonaroRepository.kt      Logica di dominio: nomi automatici, cancellazioni a cascata, zone
│   │   ├── PhotoStore.kt            Import/compressione/crop/cancellazione foto e thumbnail
│   │   ├── PhotoExport.kt           Salvataggio foto in Download/MediaStore o albero SAF, nome file download e nome cartella
│   │   ├── Backup.kt                Backup ZIP (database, foto, manifest) con import (sostituisci/unisci) e riavvio
│   │   └── merge/
│   │       ├── BackupMerge.kt       Orchestrazione unione: migrazione DB importato, foto, transazione e riavvio
│   │       ├── BackupMergeReader.kt Lettura delle tabelle del DB importato in ImportedData
│   │       ├── BackupMergeWriter.kt Inserimento rimappato di zone, razze, galline, covate e movimenti
│   │       └── BackupMergeRules.kt  Regole pure di unione: chiave nomi, mappa id e ascendenze duplicate
│   ├── ui/
│   │   ├── PonaroNav.kt             PonaroRoot: NavHost e route
│   │   ├── PonaroNavParts.kt        Destination, LocalBottomBarInset, SwipeScreen, bottom bar e NavItem
│   │   ├── theme/Theme.kt           Palette calda, tipografia, 8 colori delle zone, enum ThemeMode
│   │   ├── components/SearchComponents.kt  SettingsIconButton, SearchIconButton, SearchField, matchesSearch, NoSearchResults
│   │   ├── components/Badges.kt     SexBadge, AgeBadge, EggBadge, ZoneBadge, ZoneSwatch (condiviso da editor e filtri)
│   │   ├── components/CharacteristicComponents.kt  ZoneHeaderTile, CharacteristicChip/Chips, TriStateField
│   │   ├── components/FormFields.kt limitText, SuggestionField, PickerField, DateField, CounterField, FormSection
│   │   ├── components/Dialogs.kt    ConfirmDialog, LoadingDialog, ErrorMessage, DialogConfirmButton, DialogDismissButton
│   │   ├── components/ChickenCardParts.kt  SortMenu generico (Home/Forno/Conti/Covate), Detail, ChickenPhoto e filterZoneGroups
│   │   ├── components/ChickenFilterSheet.kt Tasto filtri, pannello filtri e RangeSlider età
│   │   ├── components/ChickenFilterFields.kt  FilterSection, ChoiceChip, TriFilterRow
│   │   ├── components/ChickenFilterDateFields.kt  Campi data "Da"/"A" e calendari con limiti
│   │   ├── components/Snackbars.kt  PonaroSnackbar (show con dismiss della precedente) e host con l'icona dell'app
│   │   ├── components/PonaroIcons.kt Icone Material Symbols custom (Heart Plus, Oven Gen, Monitoring, Frame Bug, Line End Arrow Notch, Feature Seasonal and Gifts, Mobile, Steppers, GitHub)
│   │   ├── components/AssetIcon.kt AssetIcon: icona PNG da `assets/` caricata con Coil (cache condivisa e tinta opzionale)
│   │   ├── components/BreedAvatar.kt Miniatura razza (asset predefinito, foto utente o emoji)
│   │   ├── components/Photos.kt     Sorgenti foto (file/asset), immagine riusabile e viewer fullscreen
│   │   ├── components/ImageCropperDialog.kt  Ritaglio 4:3 con pan e pinch-zoom
│   │   ├── components/ChickTile.kt  Tile compatta condivisa da elenco covate e dialog date covata
│   │   ├── components/IncubatorIcon.kt IncubatorIcon (asset egg-incubator.png) e IncubatorAvatarSmall
│   │   ├── components/ClutchDialog.kt  Dialog creazione/modifica covata condiviso da Covate ed editor gallina
│   │   ├── home/                    HomeScreen + HomeCards (tile elenco/griglia, dettagli, stato vuoto) + HomeActions (FAB Forno/Aggiungi) + OvenSendDialog + HomeViewModel
│   │   ├── edit/                    EditChickenScreen + EditChickenComponents + EditChickenPhotoSection + EditChickenFormSections + EditChickenLineageSection + EditChickenViewModel + EditState + ListReorder
│   │   ├── breeds/                  BreedsScreen + BreedCard + BreedEditorSheet + BreedsViewModel
│   │   ├── zones/                   ZonesScreen + ZonesViewModel
│   │   ├── clutches/                ClutchesScreen + ClutchCards + ClutchGroupHeader + ClutchesViewModel
│   │   ├── conti/                   ContiScreen + ContiComponents (Bilancio, box valore Mangiato) + YearReportCard + MovementCard + ContiFilterSheet + ContiViewModel + MovementEditorScreen/ViewModel
│   │   ├── oven/                    OvenScreen + OvenCards (tile Forno, dettagli, stato vuoto) + OvenDialogs (conferma resurrezione) + OvenViewModel (galline mangiate/vendute)
│   │   ├── trend/                   TrendScreen + TrendChart (curva e area, assi adattivi) + TrendViewModel
│   │   ├── update/                  UpdateDialogs (dialoghi di aggiornamento)
│   │   └── settings/                SettingsScreen + SettingsPreferenceSections (tema, valore carne mangiata e default schermate) + SettingsComponents (righe impostazioni) + SettingsDialogs (conferme, valore carne mangiata/errori) + backup/info
│   ├── update/
│   │   ├── ReleaseNotes.kt          Parsing del body markdown delle release e confronto versioni
│   │   └── UpdateViewModel.kt       Controllo aggiornamenti, download APK in cache e installazione
│   └── util/
│       ├── Dates.kt                 Formattazione date, età compatta, nome covata, intent calendario
│       ├── Names.kt                 Generazione nomi automatici e rinomina in base al sesso
│       ├── NaturalSort.kt           Confronto naturale dei nomi con numeri interi
│       └── Assets.kt                Nome file immagine delle razze predefinite
├── assets/breeds/                   Cartelle delle razze predefinite (es. Serama/1_Serama.jpg)
├── assets/icons/                    Icone PNG (meat.png, chicken.png, chicken-coop.png, egg-incubator.png, broody_hen.png, chick.png) caricate con Coil tramite AssetIcon
├── res/
│   ├── drawable/ e drawable-nodpi/ Icona adattiva: sfondo azzurro (2/3) e verde (1/3) + pollaio foreground/monochrome
│   ├── values/strings.xml           Tutti i testi UI dell'app (stringhe, plurals, argomenti formattati)
│   ├── values/ e values-night/      Tema XML di base (solo window/status bar) e colori
│   └── xml/                         file_paths.xml (path cache fotocamera/APK) e shortcuts.xml (scorciatoie statiche)
└── test/java/ErosM04/ponaro/
    ├── PonaroLogicTest.kt           Test JVM su nomi, covate, durata, età, thumbnail, limiti e ordinamenti
    ├── MovementLogicTest.kt         Test JVM su movimenti, importi, filtri, ordinamento, resoconti annuali e nomi mangime/ibridi
    ├── MovementCsvTest.kt           Test JVM su export CSV movimenti (BOM, separatore, escaping, decimali)
    ├── ChickenFiltersTest.kt        Test JVM su filtri galline, ascendenza e caratteristiche
    ├── ChickenFiltersRangesTest.kt  Test JVM su range di età, date, covate e limiti adattivi
    ├── ClutchTrendsTest.kt          Test JVM su bucket di mezzo mese, tacche Trend e selezione del punto
    ├── ClutchSortingTest.kt         Test JVM sull'ordinamento dei gruppi Covate
    ├── NaturalSortTest.kt           Test JVM sull'ordinamento naturale dei nomi con numeri
    ├── ReleaseNotesTest.kt          Test JVM su parsing e formattazione inline delle note di rilascio
    └── BackupMergeTest.kt           Test JVM su regole pure di unione backup
```

File di configurazione:

- `app/build.gradle.kts` — moduli, Compose, KSP, dipendenze e `room.schemaLocation`.
- `app/schemas/` — schemi Room esportati, versionati insieme al codice.
- `gradle/libs.versions.toml` — version catalog (AGP 9, Kotlin/Compose plugin, Room, Navigation, Coil, ecc.).
- `gradle.properties` — `android.disallowKotlinSourceSets=false` è necessario perché KSP registra le sorgenti generate via `kotlin.sourceSets`, non supportato di default dal Kotlin integrato di AGP 9.
- `local.properties` — percorso SDK locale, non va versionato.

---

## 3. Architettura e flusso dati

L'app segue MVVM su tre livelli:

```
Composable (Screen)
      │  osserva StateFlow / invoca metodi
      ▼
ViewModel (per schermata)
      │  suspend / Flow
      ▼
PonaroRepository
      │
      ▼
PonaroDao → Room (ponaro.db)      PhotoStore (filesDir/photos)
```

- `PonaroApp` crea `PonaroDatabase` e `PonaroRepository`; le schermate li ottengono da `Application`. All'avvio `PonaroRoot` mostra il `LoadingDialog` condiviso (`ui/components/Dialogs.kt`) con titolo "Caricamento dati" finché i flussi principali di galline, razze, zone e covate non hanno emesso il primo caricamento dal DB; dopo un frame lascia visibile la UI già popolata, evitando la schermata vuota. Espone anche `theme`, uno `StateFlow<ThemeMode>` salvato in `SharedPreferences` e osservato da `MainActivity` per applicare subito il tema, e `homeDefaults` / `ovenDefaults` (`AppDefaults`: criterio, verso e disposizione), persistiti separatamente e osservati rispettivamente da Home e Forno, più `contiDefaults` (`MovementDefaults`) e `clutchesDefaults` (`ClutchDefaults`: criterio e verso): cambiare le impostazioni di una schermata aggiorna subito quella già aperta. Senza preferenze salvate Home parte con Nome, Crescente e Griglia, Forno con Data di dipartita, Decrescente ed Elenco, Covate con Data inizio ultima covata e Decrescente (i vecchi backup mantengono i propri valori salvati). Dalle Impostazioni si sceglie prima se configurare Home, Forno, Conti o Covate: Home non offre "Data di dipartita", Forno non offre "Data di aggiunta", Conti offre Data/Nome/Categoria e Crescente/Decrescente, Covate offre Nome/Data di nascita/Data inizio ultima covata/Data fine ultima covata e Crescente/Decrescente (senza Disposizione).
- I ViewModel sono creati con `viewModelFactory { initializer { ... } }`. `EditChickenViewModel` riceve l'id della gallina dalla route e usa `APPLICATION_KEY` per il contesto.
- Le liste sono esposte come `Flow` Room; Home combina galline, razze, zone e covate; Zone e Covate combinano più sorgenti con `combine`.
- Le modifiche sono sempre fatte tramite repository (`saveChicken`, `saveClutch`, `deleteZone`, ...), che centralizza regole e pulizia dei riferimenti.
- La UI non accede mai direttamente al DAO.

### Navigazione

Route in `ui/PonaroNav.kt`:

| Route | Schermata | Bottom bar |
|---|---|---|
| `home` | Home | sì |
| `breeds` | Razze | sì |
| `zones` | Zone | sì |
| `clutches` | Covate | sì |
| `conti` | Conti | sì |
| `oven` | Forno (raggiunto dal FAB rosso di Home o dalla prima voce in modalità Forno) | sì in modalità Forno |
| `trend` | Trend (raggiunta dal FAB Monitoring in Covate, freccia o gesto indietro per tornare) | no |
| `settings` | Impostazioni (aperta dall'icona ingranaggio in ogni schermata) | no |
| `edit?chickenId={id}` | Nuova/modifica gallina (`0` = nuova) | no |
| `movement?category={cat}&movementId={id}` | Nuovo/modifica movimento (`0` = nuovo) | no |

Il `PonaroRoot` applica sfondo gradiente e bottom bar, mentre ogni schermata ha il proprio `Scaffold`/`TopAppBar`. Il contenuto delle schede non viene più paddato sopra la barra: `LocalBottomBarInset` espone l'altezza della bottom bar alle schermate di primo livello, che usano `contentWindowInsets = WindowInsets(0)` e aggiungono l'inset al `contentPadding` inferiore delle liste e al `modifier` dei FAB (così le liste passano dietro la barra e l'ultimo elemento resta raggiungibile sopra di essa). La bottom bar è dinamica solo nella prima voce: in modalità Home mostra `[Home, Razze, Zone, Covate, Conti]`, in modalità Forno mostra `[Forno, Razze, Zone, Covate, Conti]` (Conti resta sempre nell'ultima voce). La modalità è uno stato locale (`remember`) di `PonaroRoot`: toccare il FAB rosso Forno in Home (o navigare a `oven`) imposta la modalità Forno, toccare il FAB Home nel Forno (o navigare a `home`) la azzera; resta invariata cambiando scheda, anche passando da Conti (es. Forno -> Zone -> Forno), ma si perde alla chiusura dell'app. Anche le route passate a `SwipeScreen` seguono l'ordine corrente delle schede.

Nella bottom bar le etichette restano su una riga con font serif bold da 11 sp (lo stesso carattere dei titoli): `NavLabel` le accorcia finché entrano e chiude con un punto (es. `Impost.`). Le voci sono componenti custom (`NavItem`) invece di `NavigationBarItem`: icone da 24 dp, box selezionato 52×30 dp e ripple del click limitato a quel box. L'icona della voce Home (e del FAB Home nel Forno) è `assets/icons/chicken-coop.png`; `Destination` supporta `icon` vettoriale oppure `assetIcon`. Tutte le icone in `assets/icons/` (meat, chicken, chicken-coop, egg-incubator, broody_hen, chick) passano da `AssetIcon`, che usa `AsyncImage` di Coil con `file:///android_asset/...` così sfrutta la cache immagini condivisa dell'app.

I FAB di Home, Razze, Zone e Covate condividono `ponaroFabColors()` (`ui/theme/Theme.kt`): in tema chiaro `primary`/`onPrimary`, in tema scuro `primaryContainer`/`onPrimaryContainer`. Il tema scuro è esposto alle schermate con il `CompositionLocal` privato `LocalPonaroDark`.

Quando la ricerca è attiva, Home e Forno mostrano una `Row` con `SearchField` a sinistra e `ChickenFilterButton` a destra, fuori dal campo di testo; il tasto usa `FilledTonalIconButton` con `primaryContainer` e icona `FilterList` quando ci sono filtri attivi. Il pannello è un `ModalBottomSheet` (`ChickenFilterSheet`) con sezioni, `FilterChip` e `RangeSlider` Material 3.

Le schermate di primo livello sono avvolte in `SwipeScreen` (`PonaroNavParts.kt`): uno swipe orizzontale oltre 72 dp passa alla scheda precedente o successiva con la stessa navigazione `saveState`/`restoreState` della bottom bar. La gesture usa `detectHorizontalDragGestures`, quindi lascia scorrere normalmente le liste verticali.

---

## 4. Modello dati

Tutte le entity sono in `data/Models.kt`; i riferimenti tra tabelle sono `Long?` con **foreign key Room** e un indice su ogni colonna figlia.

Le relazioni dichiarate sono:

| Colonna | Tabella | `ON DELETE` |
|---|---|---|
| `chickens.breedId` | `breeds.id` | `SET NULL` |
| `chickens.zoneId` | `zones.id` | `SET NULL` |
| `chickens.originClutchId` | `clutches.id` | `SET NULL` |
| `chickens.broodyHenId` | `chickens.id` | `SET NULL` |
| `chickens.ancestry1Id/2Id` | `breeds.id` | `SET NULL` |
| `breeds.ancestry1Id/2Id` | `breeds.id` | `SET NULL` |
| `clutches.henId` | `chickens.id` | `CASCADE` |
| `movements.chickenId` | `chickens.id` | `SET NULL` |

Le `SET NULL` fanno da rete di sicurezza: il repository continua a ripulire o riassegnare i riferimenti prima di cancellare, ma un percorso che lo bypassa non può più lasciare id orfani. `movements.chickenId` ha anche un indice unico: una stessa gallina può essere associata al massimo a un movimento (più movimenti senza gallina restano ammessi perché `NULL` non collide). `movements.feedType` ha un indice normale, non ha foreign key ed è `NULL` per le categorie diverse da Mangime o per un Mangime senza tipo.

### `Chicken` — tabella `chickens`

| Campo | Note |
|---|---|
| `id` | auto-generato |
| `name` | sempre valorizzato: se vuoto viene generato al salvataggio |
| `sex` | `MALE`, `FEMALE` o `null` = sconosciuto |
| `birthDate`, `addedAt` | epoch day / epoch millis; nascita opzionale |
| `laysEggs` | forzato `false` per maschi e sessi sconosciuti; il badge uovo compare solo per le femmine |
| `breedId`, `zoneId` | opzionali; zona default: quella con `isMain = true` |
| `photos` | lista di nomi file separati da newline, convertita da `Converters`; i file stanno in `filesDir/photos` |
| `ovaiola`, `carne`, `ornamentale`, `nana`, `gigante`, `particolarita` | copiati dalla razza al momento della selezione, poi indipendenti |
| `broodyHenId`, `broodyIsIncubator`, `originClutchId` | genitrice, flag incubatrice (default 0) e covata di origine opzionali; `broodyIsIncubator = 1` con `broodyHenId` null indica l'Incubatrice nel form |
| `ancestry1Id`, `ancestry2Id` | ascendenze della gallina; per una razza normale coincidono con la razza, per l'ibrido sono scelte liberamente e non possono essere uguali tra loro |
| `notes` | note libere, vuote di default |
| `inOven`, `deathDate` | la gallina è stata mangiata/venduta: non compare più in Home e resta nella schermata Forno, dove è modificabile (le foto si possono aggiungere, rimuovere e riordinare); `deathDate` è l'epoch day di dipartita, sempre vuoto o >= `birthDate` |

Il numero di covate non è un campo: è calcolato contando le righe di `clutches` con `henId` uguale all'id della gallina.

### `Breed` — tabella `breeds`

Campi anagrafici (`name`) e fino a 3 foto in `photos`; `photo` resta come colonna legacy per compatibilità dello schema ed è valorizzata con la prima foto. Entrambe contengono solo nomi file (non path). Più le cinque caratteristiche nullable (`ovaiola`, `carne`, `ornamentale`, `nana`, `gigante`) e `particolarita`. `isHybrid` identifica l'ibrido, con `ancestry1Id` / `ancestry2Id` verso altre razze (anche ibride). Per l'ibrido le caratteristiche sono sempre `null`. `isDefault` è interno: le razze predefinite mostrano il nome arancione, caricano le immagini dalle cartelle in `assets/breeds` e non sono modificabili dall'utente. L'ibrido è nascosto dalla schermata Razze ma resta selezionabile per le galline.

### `Zone` — tabella `zones`

`name` + `colorIndex` (0-7), mappato sulla palette `ZoneColors` in `ui/theme/Theme.kt`, più `isMain`: identifica la zona principale, che non può essere cancellata nemmeno se rinominata. Il flag non è esposto nell'editor, che lo conserva al salvataggio; ne esiste una sola e il seed la crea con `isMain = true`. `pinned` dice se la zona è fissata e `pinOrder` (millisecondi del momento del pin, 0 se non fissata) l'ordine nella lista: in Home e Forno le zone fissate stanno in cima in quell'ordine, le altre seguono. Anche `pinned`/`pinOrder` non sono nell'editor e vengono conservati al salvataggio; `PonaroRepository.toggleZonePin` li aggiorna e un nuovo pin finisce in fondo ai fissati.

### `Clutch` — tabella `clutches`

`henId` nullable (foreign key verso `chickens.id`, `CASCADE`; `null` = covata nell'incubatrice), `startDay` (epoch day), `endDay` opzionale (`null` = 21 giorni), `eggs`, `chicks`. Il nome non è salvato: è derivato da nome della covatrice (o "Incubatrice" quando `henId` è null) e mese con `clutchName(...)` in `util/Dates.kt`.

### `Movement` — tabella `movements`

`category` (`MovementCategory`: `EGGS`, `FEED`, `MEAT`, `EATEN`, `CHICKEN`, `OTHER`), `name` (nome prodotto; per Carne è `Carne di <nome gallina>`, per Mangiato `Pranzo con <nome gallina>`, per Pollo il nome della gallina; per Mangime è l'unione di nome prodotto e tipo di mangime), `quantity` (`Double`, default 1), `isKg` (true = kg, false = pezzi; Carne, Mangiato e Mangime sono sempre kg), `amountCents` (`Long` con segno: positivo entrata, negativo uscita, zero movimento neutro; per Mangiato è sempre positivo e ricalcolato da `quantity * app_settings.eatenMeatValueCents`), `date` (epoch day, default giorno di creazione), `chickenId` (foreign key opzionale verso `chickens.id`, unico; valorizzato solo per Carne/Mangiato/Pollo con una gallina in forno), `feedType` (chiave minuscola del tipo di mangime, `null` per le categorie diverse da Mangime o per un Mangime senza tipo; serve a ricostruire nome prodotto e tipo in modifica). Il nome mostrato è derivato: `Vend. <nome>` se `amountCents > 0`, `Acq. <nome>` se `< 0`, solo `<nome>` se zero; quindi per Carne diventa `Vend. Carne di <nome>` o `Acq. Carne di <nome>`, per Mangiato resta `Pranzo con <nome>` senza prefisso perché non è né venduto né acquistato.

### Suggerimenti mangime e particolarità ibride

Non esistono tabelle dedicate ai suggerimenti: i tipi di mangime sono ricavati con `SELECT DISTINCT feedType FROM movements WHERE category = 'FEED' AND feedType IS NOT NULL AND feedType != ''`, mentre le particolarità ibride sono ricavate con `SELECT DISTINCT c.particolarita FROM chickens c JOIN breeds b ON b.id = c.breedId WHERE b.isHybrid = 1 AND c.particolarita IS NOT NULL AND TRIM(c.particolarita) != ''`. `PonaroRepository.feedTypes()` e `hybridTraits()` normalizzano, eliminano i vuoti, deduplicano e ordinano i valori con `normalizeSuggestions`; l'editor Mangime mostra `feedTypeDisplay`, quello gallina `hybridTraitDisplay`. I suggerimenti spariscono da soli quando l'ultimo movimento o la sola gallina ibrida che li usava viene modificato/eliminato, senza pulizia nel repository né rischio di righe orfane. I vecchi valori già presenti nelle galline e nei movimenti vengono proposti subito, senza dover risalvare i record. `MIGRATION_11_12` e `MIGRATION_12_13` creano ancora le vecchie tabelle `feed_types`/`hybrid_traits` come passaggi intermedi, ma `MIGRATION_13_14` le elimina.

### `AppSettings` — tabella `app_settings`

Riga singola (`id = 1`) con `fastMode: Boolean` (opzione "Velocizza app") e `eatenMeatValueCents: Long` (valore al kg della carne mangiata, default 600 centesimi = 6 €/kg). È nel database (quindi inclusa nei backup), ma non contiene né nomi né dati delle thumbnail. `eatenMeatPriceCents(settings)` restituisce 600 quando la riga non esiste ancora; la riga viene creata al primo salvataggio di una delle due impostazioni.

### Seed e versioning

`PonaroDatabase.Seed` inserisce la zona `Zona principale` (colore 0, `isMain = true`, fissata con `pinned = true`, `pinOrder = 1`) e le razze predefinite (`isDefault = true`): Padovana, Ardennese, Livorno, Orpington, Moroseta, Andalusa blu, Brahma, Cocincina, Amrocks, New Hampshire, Marans, Sussex, Serama e Ibrido. `Brahma` e `Cocincina` hanno `gigante = true`, Serama `nana = true`; le altre hanno `gigante = false`.

Room esporta lo schema in `app/schemas/ErosM04.ponaro.data.PonaroDatabase/` (`exportSchema = true` e `room.schemaLocation` in `app/build.gradle.kts`). La versione corrente è 14; le migrazioni non distruttive vivono in `data/Migrations.kt` e sono tutte registrate in `PonaroDatabase.build` con `.addMigrations(...)`: `MIGRATION_8_9` ricrea le tabelle con foreign key e indici, copia i dati e azzera i riferimenti orfani; `MIGRATION_9_10` aggiunge `app_settings` e `zones.isMain` e imposta `isMain` sulla `Zona principale` esistente (o sulla prima zona); `MIGRATION_10_11` aggiunge `zones.pinned` e `zones.pinOrder`, fissa la zona principale (`pinned = 1`, `pinOrder = 1`), così un database vecchio parte con la zona principale pinnata, e risolve le collisioni dei nomi razza: le razze custom che collidevano con una predefinita ricevono il suffisso ` custom`, mentre due razze custom con lo stesso nome vengono distinte con `_1`, `_2`, ecc.; il nome viene troncato dalla fine se supera i 50 caratteri. La stessa pulizia viene eseguita da `Seed` a ogni apertura, così vale anche per database già alla versione 11 e per eventuali collisioni future. `MIGRATION_11_12` crea `feed_types` e poi `movements` con `chickenId` (foreign key e indice unico) e `feedType` nullable (foreign key verso `feed_types.name` e indice), unendo in 11-12 le modifiche che in sviluppo erano state numerate 13 e 14. `MIGRATION_12_13` crea la tabella `hybrid_traits` vuota per i database che migrano dalla versione 12 (verrà eliminata dalla 13-14) e azzera `chickens.ancestry2Id` dove coincide con `ancestry1Id`. `MIGRATION_13_14` aggiunge `chickens.broodyIsIncubator INTEGER NOT NULL DEFAULT 0`, aggiunge `app_settings.eatenMeatValueCents INTEGER NOT NULL DEFAULT 600`, ricrea `clutches` con `henId` nullable per le covate dell'incubatrice copiando id e dati e ricreando l'indice su `henId` senza perdere i riferimenti `chickens.originClutchId`, ricrea `movements` senza la foreign key verso `feed_types` (mantenendo `feedType`, indice e indice unico su `chickenId`), elimina `feed_types` e `hybrid_traits` (ora derivate da movimenti e galline) e aggiorna i vecchi nomi dei movimenti: aggiunge il prefisso `Carne di ` ai movimenti `MEAT` e `Pranzo con ` ai movimenti `EATEN` che non lo hanno già (evitando doppi prefissi). La 14 include tutte queste modifiche perché i DB reali sono al massimo alla 13. Non esiste più alcun reset distruttivo: un database di una versione precedente (dalla 8 alla 13) viene migrato alla 14 conservando i dati. La versione del database viene aumentata solo quando l'utente lo chiede esplicitamente; fino ad allora tutte le modifiche restano nell'ultima versione (entities, schema JSON corrente e migrazione che introduce quella versione aggiornati insieme). `Seed.onOpen` reintegra zona e razze predefinite a ogni apertura (idempotente per le razze, inserisce la zona solo se la tabella è vuota).

---

## 5. Logiche da conoscere prima di modificare il codice

### Nome automatico

`util/Names.kt::generateChickenName` usa il prefisso `Gallo`, `Gallina` o `Gallx` in base al sesso e cerca il primo intero libero tra i nomi esistenti che rispettano `^Prefisso_(\d+)$`. Viene invocato da `PonaroRepository.saveChicken` solo se il nome è vuoto.

Quando si modifica il sesso di una gallina già esistente con nome compilato che rispetta il pattern automatico (`Gallina_X`, `Gallo_X`, `Gallx_X`) e il prefisso non corrisponde al nuovo sesso, `EditChickenViewModel` propone un dialog (`NameChangeSuggestion` in `EditState`) che spiega il passaggio di sesso e mostra il nuovo nome suggerito (`sexMatchedAutoName` in `util/Names.kt`, a cui passa i nomi esistenti). Il numero originale viene mantenuto se libero; se il nome con quel numero è già preso, viene scelto il primo numero libero per il nuovo prefisso (es. `Gallx_1` → `Gallina_2` se `Gallina_1` esiste già). Se c'è anche la conferma per la cancellazione delle covate, il dialog del nome compare dopo la conferma del cambio sesso; premendo "Cambia il nome" il campo nome viene aggiornato, annullando resta il nome precedente.

### Ordinamento naturale dei nomi

`util/NaturalSort.kt` espone `naturalCompare` e `naturalNameComparator`: confrontano i nomi senza distinzione tra maiuscole e minuscole trattando ogni sequenza di cifre come un numero intero, quindi `Gallina_3` precede `Gallina_12`, `Abc4` e `Abc04` precedono `Abc12` e i numeri con zeri iniziali hanno lo stesso valore (a parità vince la stringa con meno zeri). È usato per l'ordinamento per nome (e come spareggio per zona) in `ChickenSorting.kt`, per i nomi dei movimenti in `sortMovements`, per gruppi/ galline/pulcini in `ClutchesViewModel`, per i pulcini elencati in `ClutchDialog`, per razze e zone nei picker dei filtri e per il catalogo razze in `BreedsViewModel`.

### Nome della covata

`util/Dates.kt` gestisce date e età: `shortAgeLabel` produce il formato compatto `2A 4M` usato dal badge torta in Home e arrotonda il mese parziale solo se è trascorsa più della metà. `clutchName` conta i giorni di ogni mese tra inizio e fine inclusi. Vince il mese con più giorni; in caso di parità vince il mese cronologicamente successivo ("secondo mese"). La fine effettiva è `startDay + 20` se `endDay` è null.

### Scorciatoie statiche e deep link

`res/xml/shortcuts.xml` (dichiarato nel manifest con `android.app.shortcuts`) definisce tre scorciatoie statiche con l'icona dell'app (`@mipmap/ic_launcher`): "Nuova gallina" con URI `ponaro://edit/0`, "Nuova covata" con URI `ponaro://clutches?newClutch=true` e "Nuovo movimento" con URI `ponaro://conti`. Le label stanno in `strings.xml`. `MainActivity` ha `launchMode="singleTop"`, raccoglie `intent.data` in un `MutableStateFlow` (`onCreate` solo se `savedInstanceState == null`, e `onNewIntent`) e lo passa a `PonaroRoot`, che interpreta l'URI e naviga esplicitamente con `navigate(...) { popUpTo("home") }`: `ponaro://edit/{id}` apre `edit?chickenId={id}`, `ponaro://clutches?...` apre `clutches?newClutch=true`, `ponaro://conti` apre `conti`. Si evita `NavController.handleDeepLink` perché il suo overload con `Intent` senza `FLAG_ACTIVITY_NEW_TASK` svuota il back stack e lascia la destinazione senza Home sotto, bloccando freccia e gesto indietro. La route `clutches?newClutch={newClutch}` fa aprire il `ClutchDialog` una sola volta quando `openNew = true` (consumato in `rememberSaveable`). La bottom bar confronta la route senza query.

### Covata di origine

Nel form gallina "Gallina covatrice" offre "Nessuna", tutte le galline femmine non in forno e l'opzione "Incubatrice" (`IncubatorAvatarSmall`). Scegliendo l'Incubatrice il picker "Covata di origine" filtra le covate a quelle dell'incubatrice (`henId` null); in stato `EditState.broodyHenId` usa il sentinella UI `INCUBATOR_HEN_ID = -1L`, convertito al salvataggio in `broodyHenId = null` e `broodyIsIncubator = true` (negli altri casi `false`). In caricamento il sentinella viene impostato solo se `chicken.broodyIsIncubator` è true, quindi l'Incubatrice resta selezionata anche senza covata di origine. Il merge legge/scarta `broodyHenId` in base al flag e lo riscrive. "Covata di origine" elenca tutte le covate tranne quelle della gallina stessa, filtrate sulla covatrice solo se ne è già stata scelta una; le covate delle galline in forno restano selezionabili quando la covatrice è vuota. Finché la covatrice non è scelta, ogni voce mostra la foto principale della gallina che ha fatto la covata o l'icona dell'incubatrice; poi le immagini spariscono. Scegliendo una covata viene impostata automaticamente anche la relativa gallina covatrice (o Incubatrice), anche se è in forno: in quel caso il picker la mostra come selezionata ma non la offre tra le opzioni. Svuotare la covata non cancella la covatrice. Scegliere una covata imposta anche la data di nascita alla fine della covata (`clutchEnd`, quindi 21 giorni di default) e mostra la snackbar "Data di nascita impostata a <data>"; la data resta modificabile a mano. Se i polli già associati alla covata (esclusa la gallina in modifica) raggiungono il numero di pulcini della covata (`clutchIsFull`), al posto di quella snackbar compare per 8 secondi `Salvando le modifiche il numero di pulcini della covata "<nome>" sarà aumentato di 1`. Al salvataggio `PonaroRepository.saveChicken` conta gli altri polli con lo stesso `originClutchId` escludendo la gallina in modifica e, se la covata è piena (`clutchChicksAfterAdding`), incrementa `chicks` di 1 nella stessa transazione.

### Particolarità delle galline ibride

Nel form di aggiunta/modifica gallina (sia da Home sia da Forno), la sezione Tipo mostra il campo "Particolarità razza" come `SuggestionField`: per una gallina con razza ibrida propone le particolarità già presenti nelle galline con razza Ibrido, derivate dalla query su `chickens`/`breeds` e normalizzate/deduplicate da `PonaroRepository.hybridTraits()`, filtrate mentre si digita; per le altre razze resta un campo normale senza suggerimenti. Il salvataggio memorizza solo `chickens.particolarita`: non ci sono tabelle né pulizie da mantenere. Il form in Razze (impostazioni di default dell'Ibrido) non mostra né alimenta questi suggerimenti.

### Forno

Dalla tile di una gallina in Home il pulsante Forno (icona `PonaroIcons.OvenGen`, la stessa del FAB Forno, con dialogo `OvenSendDialog` in `ui/home/`) chiama `PonaroRepository.sendToOven`: imposta `inOven = true`, `deathDate = oggi` e conserva quante più foto l'utente sceglie. Il dialogo di conferma spiega che per non occupare spazio si può scegliere con lo slider quante foto tenere e, se la gallina ha almeno una foto, mostra uno slider da 0 a N (default 1) per scegliere quante foto tenere (`ovenKeptPhotos`, che accetta anche 0); le foto oltre il numero scelto tornano al chiamante per la cancellazione da `PhotoStore`. Per galline senza foto il testo sulle foto e lo slider non compaiono. La Forno mostra solo `inOven = true` con tile grigio chiaro (tema chiaro) o più chiare della surface (tema scuro), data di dipartita nelle tile espanse; la tile espansa mostra le foto secondarie (dopo la principale) come nella Home, con apertura nel viewer e numero foto corretto per il download. Ogni tile ha l'icona Edit che apre la stessa schermata di modifica della Home: per le galline in forno la sezione Foto ha titolo "Foto", mostra le foto con rimozione e frecce di riordino come in Home; Galleria/Scatta, se c'è già una foto, chiedono conferma con il dialog "Sostituire la foto principale?" (spiega che viene sostituita la principale e che per sostituirne un'altra va prima spostata nel primo slot) e poi rimpiazzano solo il primo elemento della lista, conservando le altre foto (quella vecchia viene cancellata al salvataggio); sotto la data di nascita compare la data di dipartita, con snackbar e azzeramento della selezione se è precedente alla nascita. Il pulsante di resurrezione con l'icona Heart Plus (`PonaroIcons.HeartPlus`) e un dialogo di conferma chiama `resurrect`, che in un'unica transazione elimina l'eventuale movimento associato (`movements.chickenId`, `deleteMovementByChicken`) e azzera `inOven` e `deathDate`; `OvenViewModel` espone `movementChickenIds` e `movementAmounts` (importo del movimento Carne/Pollo per `chickenId`) e, se la gallina ha un movimento associato, il dialogo avvisa che verrà eliminato anche quel movimento nei Conti. Nelle tile (elenco e griglia), nella riga con Sesso/Fa uova/Età compare un box con l'importo del movimento Carne/Pollo associato, se presente: `formatCompactEuro` mostra `10€` per 1000 centesimi, `-4,3€` per -430 (omette la seconda cifra decimale se 0 e entrambe se entrambe 0); il box è verde se l'importo è positivo, rosso se negativo, neutro se zero. I dialoghi di ingresso e uscita dal Forno declinano il testo al maschile ("gallo") o al femminile ("gallina", usato anche per sesso sconosciuto). Il Forno si apre dal FAB rosso in Home (sopra "Aggiungi", icona `PonaroIcons.OvenGen`, titolo "Forno"); in modalità Forno la prima voce della bottom bar diventa Forno (attiva) mentre Conti resta l'ultima voce, il FAB "Aggiungi" non è presente, e il Forno mostra un FAB con gli stessi colori di Aggiungi, icona casa e titolo "Home" che riporta alla modalità normale. L'ordinamento è quello della Home più `DEPARTURE` e senza `ADDED` (un default salvato con `ADDED` ripiega su `NAME`); con `SortBy.ZONE` anche il Forno raggruppa le tile sotto le stesse `ZoneHeaderTile` colorate della Home, con conteggio e nascondi/mostra. Le galline in forno sono escluse da Home, dai picker delle covatrici e dalle new-clutch; in Covate restano visibili con colori dedicati, l'icona Oven Gen accanto al nome e un toggle in app bar che nasconde le loro covate (ma non le galline in forno nate da covate di galline non in forno).

### Trend

`data/ClutchTrends.kt` calcola `halfMonthBucket(epochDay)` (24 bucket: giorni 1-15 e 16-fine mese, indice 0-23) e due aggregazioni su tutti gli anni: `clutchCountTrend` somma 1 per ogni covata nel bucket della data di inizio, `clutchChicksTrend` somma `chicks` (null = 0) nel bucket della data di fine effettiva (`clutchEnd`). `TrendScreen` (`ui/trend/`) usa `TrendViewModel` per osservare tutte le covate e mostra due `TrendChart` in card, con icona asset colorata come la curva prima del titolo (`broody_hen.png` e `chick.png`): curva morbida Catmull-Rom (`smoothPath`, punti di controllo limitati al rettangolo del grafico) con area sottesa dello stesso colore al 22% di alpha, punti, griglia con tacche multiple sull'asse dei valori (`trendAxisTicks`: passo 1/2/3/5/10 × potenza di 10 per circa 5 intervalli, estremo superiore arrotondato al passo, es. 22 -> 0, 5, 10, 15, 20, 25) e 24 etichette di metà mese (`halfMonthDayRange` in `ClutchTrends.kt` + abbreviazione del mese, es. "1-15 Nov" e "16-30 Nov"; febbraio usa 28 nella seconda metà, i mesi da 31 giorni hanno "16-31"; font 11 sp). La disposizione dipende da `LocalConfiguration`: se la larghezza supera l'altezza o l'orientamento è landscape il tempo è sulle ascisse (etichette ruotate di -45°), altrimenti (portrait o schermo quadrato) sulle ordinate; le etichette di metà mese sono sull'asse del tempo e i valori sull'altro; l'altezza della tela è 560 dp in verticale e 420 dp in orizzontale per aumentare la distanza tra le etichette. Toccando un pallino (o entro 24 dp da esso, `nearestTrendPoint`) il punto si ingrandisce e accanto compare un fumetto con il valore numerico; toccando lontano dai punti la selezione sparisce. La route `trend` non è nella bottom bar e non modifica la modalità Forno; la freccia in alto e il tasto/gesto indietro dello smartphone tornano indietro. In Covate il FAB Trend (stessi colori di Nuova covata) sta sopra il FAB Nuova covata.

### Conti e movimenti

La schermata Conti (`ui/conti/`) ha il titolo "Conti" con sotto il conteggio totale (`pluralStringResource(conti_movement_count, state.movements.size, ...)`). In cima il widget Bilancio: titolo grande a sinistra (bianco in tema scuro), valore attuale in € a destra (verde se > 0, rosso se < 0, normale se 0) con icona Trending Up verde o Trending Down rossa se varia rispetto al valore precedente, e sotto il precedente valore in piccolo (calcolato escludendo l'ultimo movimento per data/id tra quelli visibili). In tema scuro `primaryContainer` e `outlineVariant` sono usati con alpha 0.65f; in tema chiaro sono pieni (alpha 1). Il layout usa un `Layout` che misura titolo e valori: se non entrano sulla stessa riga, il valore attuale con l'icona va su una riga sotto il titolo. Sotto il titolo "Movimenti" con una card per movimento: immagine (icona categoria; per Carne/Pollo con foto della gallina associata si mostra la foto attenuata con l'icona categoria sovraimpressa, mentre se la gallina non ha foto si mostra solo l'icona categoria come nelle altre tile), nome composto, dettagli in piccolo. I dettagli sono data, quantità e prezzo unitario: valore al kg arrotondato in centesimi (`movementPricePerKgCents`, `conti_unit_price_kg` in `%1$s/kg`) per i movimenti in kg, valore al pezzo (`movementUnitPriceCents`, `conti_unit_price_piece` in `%1$s/l'uno`) per quelli a numero; Pollo mostra solo la data. `MovementDetail` usa un `SubcomposeLayout`: se la riga unita con " · " entra resta su una riga, altrimenti ogni voce va su una riga dedicata. Importo con segno a destra (verde/rosso/normale), cestino (con `ConfirmDialog`) a sinistra di Edit. Il FAB "Aggiungi" diventa "Annulla" e mostra sopra le opzioni Uova, Mangime, Carne, Pollo, Altro; sceglierne una apre `MovementEditorScreen`.

Le icone delle categorie sono `MovementCategoryIcon` in `ContiComponents.kt`: `PonaroIcons.Wheat` (Material Symbols "wheat") per Mangime, `Icons.Rounded.Restaurant` per Mangiato, `Icons.Rounded.Egg` per Uova, `Icons.Rounded.Category` per Altro, e gli asset `assets/icons/meat.png` / `assets/icons/chicken.png` per Carne/Pollo caricati con Coil (`AsyncImage` su `file:///android_asset/...`) e tintati con `categoryIconTint()`: bianco in tema scuro, scuro (`#2A1B12`) in tema chiaro.

Nella stessa lista Movimenti, dopo i movimenti, la schermata mostra i resoconti annuali senza una sezione separata; i movimenti di un anno passato compaiono solo espandendo il relativo resoconto e sono esclusi dalla lista principale (che mostra solo l'anno corrente ed eventuali anni futuri); quando la ricerca è attiva (lente), invece, la lista principale mostra tutti i movimenti di tutti gli anni filtrati/ordinati e i widget resoconto spariscono. Ordinamento (data/nome/categoria) e direzione scelti si applicano sia alla lista principale sia ai movimenti dentro ogni resoconto espanso. Ricerca, filtri e Bilancio lavorano sull'intera lista filtrata: `movementYearReports(movements, currentYear)` in `data/MovementReports.kt` restituisce un `YearReport` per ogni anno strettamente precedente all'anno corrente che abbia almeno un movimento, ordinati dal più recente. Per ogni anno calcola il bilancio cumulativo all'inizio (`initialBalanceCents`, somma di tutti i movimenti di anni precedenti) e alla fine dell'anno (`finalBalanceCents`), gli stessi valori iniziale/finale per le sole entrate (`amountCents > 0`) e per le sole uscite (`amountCents < 0`, con segno negativo), il conteggio dei movimenti e per ogni categoria presente in quell'anno numero movimenti e somma con segno (`YearCategorySummary`). La card `YearReportCard` (`YearReportCard.kt`) segue lo stile del widget Bilancio (`primaryContainer` e `outlineVariant` al 65% in tema scuro, pieni in chiaro) con anno, conteggio e tabella Iniziale/Finale; lo stato espanso è locale (`rememberSaveable(report.year)`, nascosto di default) e quando espanso la card mostra sotto i movimenti dell'anno con l'ordinamento corrente come card `MovementCard` normali (stessi edit/elimina). I resoconti usano tutti i movimenti, indipendentemente da ricerca e filtri della lista principale.

Regole di dominio in `data/MovementLogic.kt`:

- Uova, Carne, Mangiato e Pollo sono entrate di default; Mangime e Altro uscite. Mangime, Carne e Mangiato usano sempre i kg; le altre categorie i pezzi, tranne Altro che ha lo slider Numero/Kilogrammi. Pollo non mostra la quantità (salvata come 1), mentre Carne e Mangiato la mostrano in kg.
- **Mangiato** (categoria `EATEN`, dopo Carne): nell'editor è uguale a Carne (selettore gallina dal Forno, quantità kg, data) ma al posto del campo importo e dello slider Entrata/Uscita mostra un box colorato con testo centrato `Valore: X €/kg` (`formatEuro` del valore corrente) e a destra un'icona info che apre un `InfoDialog` con solo OK e il testo completo composto da `eaten_meat_info_short` più `eaten_meat_info_edit` separati da una riga vuota (con "Valore carne mangiata" in grassetto). L'importo è sempre positivo ed è calcolato da `eatenMeatAmountCents(quantity, eatenMeatPriceCents(settings))` (arrotondato in centesimi) sia dall'editor sia in `PonaroRepository.saveMovement`, che forza anche `isKg = true`. Il nome salvato in `movements.name` è `Pranzo con <nome>` (creato da `chickenMovementName` e normalizzato da `normalizedMovementName`/`saveMovement`), quindi il titolo in lista è `Pranzo con <nome>` senza prefisso Vend./Acq. e la card mostra foto/icona Restaurant come Carne/Pollo. `PonaroRepository.setEatenMeatValueCents(value)` in un'unica transazione salva il valore in `app_settings` (creando la riga se assente) e ricalcola `amountCents` di tutti i movimenti `EATEN` passati con `eatenMeatAmountCents`; i prezzi al kg mostrati nelle card seguono di conseguenza. Il valore predefinito è 600 centesimi (6 €/kg).
- Il nome prodotto è prefilled con la label della categoria per Uova e Mangime, vuoto per Altro; per Carne, Mangiato e Pollo il campo diventa "Nome pollo (dal Forno)" con `PickerField` delle galline in forno (`inOven = true`) non ancora assegnate ad altri movimenti (`assignedChickenIds`, escluso il movimento in modifica), avatar/foto e nome in ogni voce. La scelta salva `chickenId` nel movimento e il nome in `name` tramite `chickenMovementName`: per Carne `Carne di <nome>`, per Mangiato `Pranzo con <nome>`, per Pollo il solo `<nome>`; `PonaroRepository.saveMovement` applica `normalizedMovementName` per non duplicare i prefissi e anche in modifica la selezione è tracciata per id. Per Mangime il campo "Nome prodotto" è in sola lettura (resta visibile con il testo) e sotto compare il campo libero "Tipo di mangime" (`conti_feed_type_label`, vuoto di default, con `ExposedDropdownMenu` dei tipi già usati filtrati mentre si digita); il nome salvato è l'unione dei due (`feedMovementName`, es. "Mangime" + "Mais " -> "Mangime Mais"), il tipo è salvato in minuscolo in `movements.feedType` (case-insensitive) e riproposto con l'iniziale della prima parola maiuscola (`feedTypeDisplay`); i suggerimenti sono i `feedType` distinti dei movimenti Mangime, quindi spariscono quando nessun movimento usa più quel tipo. In modifica `feedProductName` toglie dal nome il tipo accodato per rimetterlo nel campo "Tipo di mangime", evitando di duplicarlo al salvataggio. Il campo quantità è vuoto di default (non più "1") e va compilato per le categorie che lo mostrano; per Pollo, dove è nascosto, viene comunque salvato 1 come numero (non kg). L'importo è inserito come valore assoluto in euro e lo slider Entrata/Uscita applica il segno (`movementSignedCents`). Entrambi gli slider (`MovementOptionSlider`) hanno la barra sempre interamente colorata (rosso in Uscita, verde in Entrata, primary per la quantità), il pollice del colore attivo e un pallino solido del colore inattivo (mix 28% tra surface e colore attivo) dentro la barra, al bordo sinistro o destro dal lato dell'opzione non selezionata. Importi in centesimi interi (`parseEuroToCents` accetta virgola o punto, max 2 decimali); 0 è ammesso e non genera il prefisso Vend./Acq. nel titolo. Nome/quantità/importo non validi mostrano l'errore piccolo rosso subito sotto il rispettivo campo.
- Il titolo mostrato è `movementDisplayName`: `Vend. <nome>` se positivo, `Acq. <nome>` se negativo, `<nome>` se zero; per Carne il nome contiene già `Carne di <nome>` (quindi `Vend. Carne di <nome>` / `Acq. Carne di <nome>`), mentre Mangiato è sempre `Pranzo con <nome>` senza prefisso.
- Ricerca per nome mostrato, filtri per tipo (tutti/entrate/uscite), categorie multiple, periodo (date Da/A con `DatePickerDialog` limitato ai giorni della lista) e range di importo assoluto (`filterMovements`). Come per i filtri galline, i limiti di ciascun range sono calcolati dalla lista filtrata con tutti gli altri filtri (escluso il range stesso) e ricalcolati iterativamente: il minimo/massimo del range importo segue la lista corrente, la data minima/massima segue la lista corrente. I sentinella `FILTER_FOLLOW_MIN_DAY`/`FILTER_FOLLOW_MAX_DAY` (risolti da `resolveMovementFilterDay`) fanno seguire al filtro data gli estremi anche quando cambiano; per l'importo un estremo nullo significa "al limite corrente" e segue il nuovo limite quando la lista si allarga o si restringe (es. tolto il filtro Tipo il massimo sale e il filtro già al massimo si sposta al nuovo massimo). Il filtro importo lavora in valore assoluto; se minimo e massimo coincidono lo slider non viene mostrato ma il range è indicato. Ordinamento per data (default, decrescente), nome o categoria, in direzione crescente/decrescente (`sortMovements`); i default sono in `PonaroApp.contiDefaults` e si modificano in Impostazioni → Schermata → Conti.
- L'editor crea il movimento con data odierna e permette di scegliere la data tramite `DateField` (label `conti_date_label`), sia in creazione sia in modifica; in modifica carica i valori esistenti e conserva la categoria. Validazione: nome non vuoto, quantità > 0 (ignorata per Pollo perché salvata come 1), importo valido; errori mostrarli nel form.

### Impostazioni: salvataggio foto

Dopo la sezione "Schermata" con gli ordinamenti, Impostazioni mostra la sezione "Download foto": nell'header a destra c'è un'icona info compatta da 28 dp (`FormSection.headerTrailing`, senza il box da 48 dp di `IconButton` così il titolo resta allineato alle altre sezioni) che apre un `InfoDialog` con solo OK e il testo `settings_photo_info_text` ("Quando apri una foto dell'app a tutto schermo puoi decidere se installarla con l'apposito tasto. Questa impostazione serve a selezionare la cartella in cui salvarle."). La riga "Cartella di salvataggio" apre il picker di directory SAF (`OpenDocumentTree`) e salva URI persistibile e nome visualizzato in `PonaroApp.photoSaveFolder` (SharedPreferences `photoSaveFolderUri`/`photoSaveFolderName`, non incluse nel backup perché legate al dispositivo); se è attiva una cartella personalizzata compare anche "Usa Download" per tornare alla cartella pubblica Download. Il salvataggio (`data/PhotoExport.kt::savePhotoToDevice`) usa l'albero SAF scelto se presente, altrimenti `MediaStore.Downloads` su Android 10+ senza permessi, oppure la directory pubblica `Downloads` su Android 8-9 con `WRITE_EXTERNAL_STORAGE` dichiarato con `maxSdkVersion=28` e chiesto al primo Download solo se mancante. Per le foto delle galline il nome viene costruito da `photoDownloadFileName(nome, numero, data, estensione)` come `<nome>_N<numero>_<yyyy-MM-dd>.<estensione>` (caratteri non validi sostituiti con `_`); per gli asset delle razze o foto senza soggetto conserva il nome originale (con suffisso numerico in caso di collisione su Android 8-9).

### Export CSV movimenti

`data/MovementCsv.kt` espone `movementsCsv(movements, labels, categoryLabel)`: produce sempre **tutti** i movimenti passati (in Conti si passa `state.movements`, quindi ricerca, filtri, anno e ordinamento della lista non escludono nulla), con BOM UTF-8 (`\uFEFF`), separatore `;`, fine riga `CRLF`, date ISO `yyyy-MM-dd`, decimali con virgola (quantità da `formatQuantityInput`, importi e prezzi da `csvDecimal` con due decimali), unità `kg`/`pz`, tipo Entrata/Uscita/Neutro e nome mostrato da `movementDisplayName`. I campi con `;`, virgolette o a capo vengono racchiusi tra doppie virgolette con escape raddoppiato (`csvField`). Header e etichette sono in `strings.xml` (`conti_csv_header_*`, `conti_csv_type_neutral`, `conti_income`/`conti_expense`, `conti_unit_kg`/`conti_unit_pieces`); il pulsante nella top bar di Conti (`PonaroIcons.FileExport`, prima di Impostazioni) apre `CreateDocument("text/csv")` con nome `ponaro-movimenti-<data>.csv` e scrive il file in `Dispatchers.IO`, mostrando Toast di esito. Il backup ZIP continua a includere tutti i movimenti tramite `ponaro.db`.

### Impostazioni: valore carne mangiata

Subito dopo "Download foto" (prima di "Prestazioni"), Impostazioni mostra la sezione "Valore carne mangiata": nell'header a destra c'è la stessa icona info compatta da 28 dp usata per il download foto, che apre un `InfoDialog` con solo OK e il testo `eaten_meat_info_short` (primo paragrafo, senza le righe sulla modifica). La riga "Valore al kg" (icona Restaurant, sottotitolo `X,XX €/kg`) apre `EatenMeatValueDialog`, con campo "Valore" e suffisso "€/kg", validazione con `parseEuroToCents` (errore sotto il campo se non valido) e pulsanti OK/Annulla; OK chiama `PonaroRepository.setEatenMeatValueCents`, che propaga subito il nuovo valore a tutti i movimenti Mangiato passati. Il valore è salvato in `app_settings` (dentro `ponaro.db`), quindi è incluso nel backup.

### Impostazioni: ordinamenti

Nella sezione "Schermata" si sceglie Home, Forno, Covate o Conti. Il box colorato (`primaryContainer` al 75%) ingloba anche la sezione "Schermata": la card resta sopra il box e il colore si vede dietro i suoi bordi stondati inferiori, senza stacco. Le tre sezioni sottostanti (Ordinamento predefinito, Ordine predefinito, Disposizione predefinita) sono larghe il 93% della sezione "Schermata" e stanno nello stesso box, che prosegue poco sotto l'ultima sezione. Per Conti la sezione Disposizione non è mostrata e l'ordinamento offre Data/Nome/Categoria; per Covate non è mostrata e l'ordinamento offre Nome, Data di nascita (gallina), Data inizio ultima covata (default) e Data fine ultima covata.

### Foto e ritaglio

`PhotoStore.loadPreview` decodifica un'immagine orientata (max 1600 px) per `ImageCropperDialog`, che mostra un riquadro 4:3 con pan e pinch-zoom. L'orientamento EXIF è gestito per tutti gli 8 valori tramite la funzione pura `exifTransform(orientation)` (`ExifTransform`: flip orizzontale + rotazione oraria), applicando prima l'eventuale flip e poi la rotazione alla `Matrix` del bitmap. Il risultato viene passato a `PhotoStore.saveBitmap`, che scala a lato massimo 1200 px e salva JPEG qualità 82 in `filesDir/photos`, restituendo **solo il nome file**. `PhotoStore.file(context, name)` risolve il file, `PhotoStore.thumbFile(context, name)` restituisce la versione ridotta se esiste (altrimenti l'originale) e `PhotoStore.delete(context, name)` elimina entrambe: il database non contiene mai path assoluti, così un backup è portabile tra dispositivi. `PhotoStore.import` resta disponibile per import senza crop. La fotocamera usa un file temporaneo in `cacheDir/camera` esposto tramite FileProvider (`${applicationId}.fileprovider`). Le foto vengono eliminate quando si rimuove la gallina o una foto da un form esistente; se il form viene abbandonato, `EditChickenViewModel.onCleared` cancella le foto caricate ma non salvate. Se però un'aggiunta è ancora in corso in `addPhoto` o il processo termina prima di `onCleared`, il file può restare su disco fino alla pulizia all'avvio successivo. Nel form gallina le foto si riordinano con le frecce sui thumbnail: la prima è la principale mostrata in Home. Anche nel form di una gallina in forno le foto si possono rimuovere e riordinare con le stesse icone della Home; Galleria/Scatta sostituiscono solo la foto principale (primo slot) dopo un dialog di conferma, mantenendo le altre. Nella tile espansa della Home e in quella del Forno le foto extra escludono la principale, già visibile in cima alla tile, e si aprono nel viewer con il numero foto corretto (2, 3). All'avvio `PonaroApp` chiama `PhotoStore.deleteOrphans`, che elimina i file di `filesDir/photos` non referenziati da `chickens.photos`, `breeds.photos` o `breeds.photo` insieme alle relative thumbnail, e cancella le thumbnail senza originale referenziato.

### Thumbnail e “Velocizza app”

`PhotoStore` salva le versioni ridotte in `filesDir/thumbnails/<stesso nome>`. Il lato massimo è `max(600, larghezzaSchermoPx / 2)`, limitato a 1200 px: su un telefono da 1080 px sono 600 px, abbastanza per una tile a griglia larga circa metà schermo. Il calcolo avviene quando la thumbnail viene creata (`PhotoStore.thumbnailSidePx` è coperto da test JVM). Le thumbnail sono JPEG qualità 80.

- Le liste, le tile, gli avatar e le anteprime nel form usano `thumbFile`; `PhotoViewerDialog` e `PhotoCropperDialog` usano sempre `file`, quindi a schermo intero e nel ritaglio resta l'immagine originale.
- L'opzione è in Impostazioni → Prestazioni → “Velocizza app”, spenta di default, sottotitolo “Consigliato per telefoni molto lenti”. Attivandola compare un dialogo (Annulla / Procedi) che avvisa di un aumento di spazio dal 20 al 60% per ogni immagine e, dopo una riga vuota, mostra in rosso `⚠️ Attenzione: Questa funzione è sconsigliata per i dispositivi pieghevoli`; alla conferma parte lo stesso `LoadingDialog` con spinner (titolo "Ottimizzazione in corso"), `app_settings.fastMode` diventa `true` e vengono generate subito le thumbnail di tutte le foto referenziate (galline e razze utente). Se qualche conversione fallisce compare un dialog di errore con il numero di foto non ottimizzate. Disattivandola il flag torna `false` e tutte le thumbnail vengono cancellate.
- Le nuove foto create dal crop ricevono la thumbnail nello stesso salvataggio (`saveBitmap(..., withThumbnail = ...)`), sia dal form gallina sia da quello razza.
- All'avvio `PonaroApp` rigenera le thumbnail mancanti se `fastMode` è attivo, altrimenti elimina quelle residue; così un'importazione di un backup con opzione attiva crea le thumbnail al riavvio anche se l'archivio non le contiene.
- Le thumbnail non entrano mai nel database né nel backup ZIP. `Backup.import` in modalità sostituzione le cancella tutte dopo aver sostituito le foto, perché i nomi possono coincidere con contenuti diversi; in modalità unione le foto mancanti vengono copiate e all'avvio `PonaroApp` crea le thumbnail mancanti se `fastMode` è attivo.

### Dettaglio covata

In Covate il gruppo Incubatrice resta sempre in cima; i gruppi delle galline sono ordinati da `sortClutchGroups` (`ui/clutches/ClutchesViewModel.kt`) secondo `PonaroApp.clutchesDefaults` (o dal menu Ordina e dal tasto crescente/decrescente in app bar, che valgono per la visita corrente). I criteri sono nome della gallina (naturale, con numeri interi come in Home: `Gallina_4` prima di `Gallina_12`), data di nascita della gallina (senza data in fondo in crescente), data di inizio e data di fine effettiva (`clutchEnd`, quindi 21 giorni se manca la fine) dell'ultima covata della gallina, scelta per `startDay`/`id` massimi; default Data inizio ultima covata, Decrescente. Le covate dentro ogni gruppo restano ordinate per data di inizio decrescente. Le stesse preferenze sono esportate/importate nel backup manifest (`clutches`). Nella schermata Covate la tile di ogni covata è espandibile: mostra le galline e i galli con `originClutchId` uguale alla covata, ordinati per nome, usando la stessa tile compatta della Home (o quella del Forno, con foto e colori dedicati, per le galline in forno) ma senza espansione, modifica, invio in forno o resurrezione. Il toggle “nascondi galline in forno” nasconde solo i gruppi delle covatrici in forno: le galline in forno nate da una covata di una gallina non in forno restano sempre visibili.

Dall’elenco espanso il pulsante “Modifica covata” riapre `ClutchDialog(existing = ...)`: si possono cambiare inizio/fine, uova, pulcini e covatrice (gallina o Incubatrice). Il nome cambia da solo perché è derivato da covatrice e date. Nella schermata Covate i gruppi con `henId = null` formano il gruppo "Incubatrice", mostrato per primo solo se ha covate, con l'icona dedicata al posto della foto (box colorato visibile anche in tema chiaro: `primary` al 20% su header pesca, `primaryContainer` al 70% in tema scuro), conteggio delle covate al posto dell'età e le stesse azioni di espansione/modifica/eliminazione; la ricerca confronta anche "Incubatrice" e il toggle "galline in forno" non lo nasconde. Il dialog di creazione/aggiunta covata (da Covate o dal form gallina) include sempre l'opzione "Incubatrice" nel picker della covatrice, con `IncubatorAvatarSmall`; salvando con Incubatrice la covata ha `henId = null`. Anche il picker "Covata di origine" nel form gallina mostra le covate dell'incubatrice con l'icona dell'incubatrice e, scegliendone una, azzera la gallina covatrice. Se la fine effettiva della covata cambia (`clutchBirthDayChanged`, quindi cambia la data di nascita dei pulcini) e ci sono galline con `originClutchId` uguale alla covata, premere Salva mostra un unico `AlertDialog` di conferma con la nuova data di nascita e le stesse `ChickTile` dell'elenco espanso della covata (foto, sesso/uova/età, razza e zona). Se la nuova data di nascita supera il `deathDate` di almeno un pollo associato (`chickensWithDepartureBefore`), non cambia il dialog né l'elenco delle card: cambiano solo titolo e testo, usando `clutch_birth_dates_title_departure` e `clutch_birth_dates_text_departure` che aggiungono l'informazione che, per mantenere l'integrità, le date di dipartita che risulterebbero precedenti verranno spostate avanti allo stesso giorno di nascita. In entrambe le varianti la nuova data di nascita nel testo è in grassetto tramite `AnnotatedString`/`SpanStyle`. Le card elencate sono sempre tutte quelle dei polli associati. In `ChickTile` viene passata la nuova data di nascita: se `ageLabelChanged` rileva che il testo compatto dell'età cambia, la riga dei badge mostra solo sesso/uova e l'età passa in una nuova riga con `AgeBadge` vecchio barrato (`strikethrough`), freccia e `AgeBadge` nuovo; se il testo resta uguale la card resta normale. Il dialog si adatta al contenuto fino a un massimo dell'80% dell'altezza dello schermo; oltre tale limite scorre solo la lista dei polli, mentre testo esplicativo e pulsanti restano fissi (`AlertDialog` con `heightIn(max = 80%)` e colonna interna con `weight(1f, fill = false)` e `verticalScroll`). Annullando si torna al form, confermando si salva. `PonaroRepository.saveClutch` aggiorna la covata e, nella stessa transazione, imposta `birthDate` di tutte le galline nate da quella covata alla nuova `clutchEnd` e porta `deathDate` alla nuova data di nascita per quelle il cui `deathDate` non è nullo e sarebbe precedente; se le date non cambiano le date di nascita già presenti non vengono toccate.

### Razze predefinite e asset

Le razze con `isDefault = true` leggono le immagini da `assets/breeds/<Nome_con_underscore>/`, ordinate per prefisso numerico (`1_Serama.jpg`, `2_Serama.jpg`, ...). `util/Assets.kt::defaultBreedAssetPaths` supporta anche la vecchia variante a file singolo `Nome.png`. Se non c'è nulla si usa l'emoji di fallback. La cartella è `app/src/main/assets/breeds/` e contiene un `LEGGIMI.md`. Le razze predefinite non aprono l'editor: sono di sola lettura e il loro nome è bloccato (anche nell'editor e in `PonaroRepository.saveBreed`). Le razze create dall'utente usano fino a 3 foto in `filesDir/photos`, aggiungibili da galleria (`OpenMultipleDocuments`) o fotocamera (`TakePicture` con URI temporaneo in `cacheDir/camera`), con la prima come miniatura.

`ui/components/Photos.kt` astrae le sorgenti (`PhotoSource.Stored` / `PhotoSource.Asset`), espone `PhotoImage` per il rendering e `PhotoViewerDialog` per l'immagine a schermo intero. Il viewer non si chiude più al tocco: ha una freccia indietro in alto a sinistra, `Dialog.onDismissRequest` per tasto/gesto indietro, un'icona Download in alto a destra che salva la foto (mostra la snackbar dell'app per 5 secondi dentro il viewer con il nome della cartella), pinch-to-zoom (1x-5x) con pan limitato ai bordi e una snackbar locale (`PonaroSnackbarHost`) in basso. `PhotoViewerTarget` porta con sé `subjectName` e `photoNumber` (1-3) per generare il nome file di download delle foto delle galline; per le razze il nome resta quello originale. Le foto archiviate usano `thumbFile` (o `file` a schermo intero); gli asset delle razze predefinite vengono caricati da Coil con URI `file:///android_asset/...` e disk cache disattivata, così usano la memory cache condivisa e il ridimensionamento per composable. `rememberBreedPhotos` risolve le foto di una razza. `BreedAvatar` mostra la prima immagine nei menu a tendina e nelle tile.

### Modifica di una razza

`PonaroRepository.saveBreed`, aggiornando una razza utente non ibrida, propaga `ovaiola`, `carne`, `ornamentale`, `nana`, `gigante` e `particolarita` alle galline con quel `breedId`: per ogni campo, il valore della gallina viene sostituito solo se coincide con il valore precedente della razza. Le personalizzazioni della singola gallina restano quindi invariate, campo per campo, e una gallina può ereditare alcune modifiche e mantenerne altre. Nell'editor di razza salvare una razza esistente chiede conferma con un dialog che spiega che le personalizzazioni non vengono toccate; eliminare apre il dialog di conferma che avvisa che le galline resteranno con “Nessuna” come razza. L'ibrido è escluso perché ha caratteristiche sempre `null`; le razze predefinite non sono modificabili.

Nana e gigante sono mutuamente esclusivi: scegliere Sì su uno imposta No sull'altro, sia nell'editor di razza sia in quello di gallina. I database esistenti con entrambi a Sì non vengono normalizzati.

### Picker con immagine

`PickerField` accetta `optionLeading` / `selectedLeading`: i menu a tendina di razza, ascendenza, zona, gallina covatrice e covatrice della covata mostrano l'immagine principale accanto al nome; le opzioni "Incubatrice" usano `IncubatorAvatarSmall` (icona dell'incubatrice). Gli avatar piccoli (`BreedAvatarSmall`, `ChickenAvatarSmall`, `IncubatorAvatarSmall`) sono 34 dp e le voci del menu usano 18 sp.

### Home e raggruppamento per zona

Con `SortBy.ZONE` Home e Forno costruiscono `zoneGroups` (zona + galline) dalla lista già ordinata tramite `sortChickens` e `zoneGroupsOf` (`data/ChickenSorting.kt`); entrambe rendono la stessa `ZoneHeaderTile` condivisa (`ui/components/CharacteristicComponents.kt`), colorata col colore della zona, con nome, conteggio, pin e freccia per nascondere/mostrare le galline del gruppo (stato locale `hiddenZones`, salvato con `rememberSaveable` quindi mantenuto cambiando schermata). Le zone con `pinned = true` stanno in cima, ordinate per `pinOrder` (`pinnedZonesFirst` in `data/Models.kt`); le altre seguono l'ordine derivato dalle galline. Il pin del header è outlined quando la zona non è fissata e filled quando lo è: toccarlo chiama `PonaroRepository.toggleZonePin` senza chiudere il gruppo. In griglia la tile occupa entrambe le colonne (`GridItemSpan(maxLineSpan)`). Le galline senza zona finiscono in un gruppo "Senza zona" con colore neutro, senza pin. Negli altri ordinamenti `zoneGroups` è vuoto e si usa la lista piatta.

Nella tile espansa in griglia (2 colonne) Nascita, Aggiunta (Dipartita nel Forno) e Covate occupano una riga ciascuna, così i valori non vengono troncati; in elenco restano affiancati.

La Home riporta la lista in cima quando cambiano criterio o verso dell'ordinamento, non quando si torna da un form o da un dialogo: la posizione (`rememberLazyListState`/`rememberLazyGridState`) e l'ultimo ordinamento sono in `rememberSaveable`, e l'effetto confronta la chiave corrente con quella salvata prima di chiamare `scrollToItem(0)`. Lo stesso vale per la Forno.

### Filtri galline (Home e Forno)

I filtri sono disponibili solo con la ricerca aperta, dal tasto a destra del campo di ricerca. Lo stato `ChickenFilters` è in `rememberSaveable` nella schermata tramite `ChickenFiltersSaver` (stringa serializzata con `encode`/`decodeChickenFilters`); chiudendo la ricerca (X) si azzerano sia il testo sia i filtri. I filtri si applicano insieme alla ricerca per nome, prima del raggruppamento per zona, quindi i conteggi delle zone riflettono la lista filtrata.

`data/ChickenFilters.kt` contiene il modello, gli enum e la serializzazione; `data/ChickenFilterEngine.kt` contiene `filterChickens(base, filters, clutchCounts, today, includeDeath)`, che restituisce lista filtrata, filtri normalizzati e `FilterBounds`. I campi sono:

- **Sesso**: Tutti / Maschio / Femmina / Sconosciuto (`SexFilter`).
- **Fa uova**: Tutti / Sì / No (`laysEggs`).
- **Zona**: Tutte le zone, una zona per id o "Nessuna zona" (`FILTER_NO_ID`). Il `PickerField` mostra lo swatch del colore della zona a sinistra del nome sia nel valore selezionato sia nelle voci del menu, come nell'editor gallina.
- **Covate minime**: stepper da 0 (default, non filtra) al massimo della lista escluso questo filtro; il testo "Massimo nella lista: X" sta su una riga sotto lo stepper.
- **Razza**: Tutte le razze, una razza per id o "Nessuna razza" (`FILTER_NO_ID`); include anche l'Ibrido. Il `PickerField` mostra `BreedAvatarSmall` (foto/asset/emoji) a sinistra del nome nel valore selezionato e nel menu, come nell'editor gallina.
- **Caratteristiche**: Ovaiola, Da carne, Ornamentale, Nana, Gigante, ognuna con Tutti / Sì / No / ? (`TriFilter`, match esatto sul valore della gallina); la particolarità non è filtrabile.
- **Ascendenza**: due `PickerField` per Prima e Seconda ascendenza (`ancestry1Id`, `ancestry2Id`), con `BreedAvatarSmall` e "Tutte le razze" per azzerare. La Seconda è disabilitata finché la Prima è vuota e viene azzerata quando la Prima torna vuota; il motore comunque ignora `ancestry2Id` senza `ancestry1Id`. Per una gallina con razza normale la prima ascendenza usata dal filtro è la razza stessa, mentre per una con razza Ibrido (`breeds` passato a `filterChickens` da Home/Forno) usa `chicken.ancestry1Id`/`ancestry2Id`. Con solo la Prima selezionata il match controlla sia la prima sia la seconda ascendenza effettiva; con entrambe selezionate la gallina deve avere entrambe le razze tra le sue due ascendenze, indipendentemente da quale sia la prima e la seconda. Sotto i due menu un testo ricorda che l'ordine non conta. I due campi sono serializzati in coda a `encode`/`decodeChickenFilters`.
- **Età**: `RangeSlider` con due estremità da 0 al massimo tra le età della lista in mesi interi (`ChronoUnit.MONTHS`); il valore viene arrotondato al mese in `onValueChange`. Le galline senza data di nascita (o con data futura) contano come 0 mesi, quindi appena il minimo sale sopra 0 spariscono. Il valore massimo è espresso in mesi/anni con `monthsLabel`.
- **Data di nascita** (Home e Forno) e **Data di dipartita** (solo Forno): due campi "Da"/"A" con `DatePickerDialog`; le date selezionabili sono limitate al minimo e massimo tra le date della lista tramite `SelectableDates`, e ogni campo ha la X per rimuovere il limite. Se il campo non ha una data selezionata, il calendario "Da" si apre sul mese della data minima impostabile e il calendario "A" sul mese della data massima impostabile; se una data è selezionata si apre sul mese di quella data. Se non ci sono date nella lista i campi sono disabilitati. Zona e Razza hanno spaziatura verticale extra (8 dp sopra e sotto).

I limiti dei range non sono fissi: a ogni ricalcolo si parte dalla lista filtrata con tutti gli altri filtri (escluso il range stesso), così restringere un range non nasconde i valori per riaprirlo. Se un valore scelto è fuori dai nuovi limiti viene aggiornato: un minimo inferiore al nuovo minimo viene portato al nuovo minimo, mentre un valore già dentro i nuovi limiti resta com'è.

Per l'età valgono i comportamenti "segui il minimo" e "segui il massimo": `ageMinMonths = null` significa al minimo (0 mesi) e un minimo concreto a 0 viene normalizzato a `null`; `ageMaxMonths = null` significa al massimo corrente e un massimo uguale/oltre il massimo corrente viene normalizzato a `null`. Così un cursore lasciato al minimo o al massimo segue i nuovi limiti anche dopo che l'utente aveva mosso lo slider ed era tornato all'estremo. Con `ageMinMonths = null` e `ageMaxMonths = null` il filtro età non è attivo, quindi il tasto filtri torna normale e "Azzera" torna disabilitato se nessun altro filtro è impostato.

Per la **data di dipartita** (Forno) valgono gli stessi "segui min/max": scegliere come "Da" la data minima corrente salva il sentinella `FILTER_FOLLOW_MIN_DAY` (`Long.MIN_VALUE`), scegliere come "A" la data massima corrente salva `FILTER_FOLLOW_MAX_DAY` (`Long.MAX_VALUE`); anche una data concreta che viene portata al minimo/massimo dai limiti diventa il sentinella corrispondente. I sentinella mostrano la data risolta dai limiti correnti, seguono il minimo/massimo se cambia (in entrambe le direzioni), e nel filtro lasciano passare tutte le date non nulle (richiedono comunque una data di dipartita). Senza date di dipartita nella lista o in Home (`includeDeath = false`) i campi vengono azzerati a `null`. Le date di nascita restano invece valori concreti con clamp ai limiti.

Il calcolo si ripete fino a stabilizzarsi (max 8 passaggi) perché i range si influenzano tra loro; `LaunchedEffect` riscrive nella schermata i filtri normalizzati restituiti dal motore. `includeDeath = true` abilita il filtro e i limiti della data di dipartita nel Forno (in Home i campi dipartita vengono ignorati e azzerati). Il sheet ha "Azzera" per tornare ai filtri vuoti e "Applica" per chiudere.

### Limiti di input

`data/Models.kt` definisce `CHICKEN_NAME_MAX_CHARS = 50`, `CHICKEN_NOTES_MAX_CHARS = 500`, `PARTICOLARITA_MAX_CHARS = 80`, `BREED_NAME_MAX_CHARS = 50` e `MOVEMENT_NAME_MAX_CHARS = 50`. I campi usano `limitText(value, limit, onChange, onLimit)` (`ui/components/FormFields.kt`): il valore viene tagliato al limite e l'editor mostra la snackbar "Raggiunto il limite di X caratteri". I limiti valgono solo per l'immissione: i dati già presenti nei database vecchi non vengono troncati né migrati, tranne le razze custom che collidevano con una predefinita, rinominate con ` custom` e troncate a 50 caratteri. Usano il limite il nome e le note nel form gallina, la particolarità nel form gallina (Home e Forno, stessa schermata), nome e particolarità nell'editor razza e il nome prodotto nell'editor movimento (con snackbar nella schermata); l'editor razza ha una snackbar propria in fondo al `ModalBottomSheet`, il form gallina e l'editor movimento usano quella della schermata. Il nome delle razze predefinite è in sola lettura. Prima di salvare una razza, il nome viene confrontato con tutte le razze esistenti (esclusa se stessa): se coincide il salvataggio è bloccato e la snackbar mostra "Il nome della razza coincide con un nome già esistente".

### Backup e ripristino

`data/Backup.kt` esporta e importa un archivio ZIP con database, foto e `manifest.json`.

- Export (nome `ponaro-backup-<data>.zip`, `CreateDocument` `application/zip`): `PRAGMA wal_checkpoint(TRUNCATE)` svuota il WAL; il DB viene copiato in cache, si raccolgono i nomi foto referenziati (`chickens.photos`, `breeds.photos`, `breeds.photo`) via `SQLiteDatabase` read-only e si scrivono `ponaro.db`, `photos/<nome>` e il manifest `{format:1, dbVersion, appVersion, createdAt, photos, settings}`. `appVersion` è il `versionName` dell'app che ha creato il backup. `settings` contiene `theme`, `home`, `oven` (ognuno con `sortBy`, `ascending`, `grid`) e `conti` (`sortBy`, `ascending`) (da `PonaroApp.exportSettings()`); i backup senza `conti` mantengono i default attuali. Il valore carne mangiata e il flag Velocizza app sono in `app_settings` dentro `ponaro.db`; anche le thumbnail non vengono incluse: sono ricostruibili dal DB.
- Import: lo ZIP viene copiato in cache ed estratto con controllo zip-slip e limite di dimensione. Si richiede `format = 1`, si valida il DB (`user_version` tra 8 e la versione corrente; se coincide con la versione corrente si confronta anche l'`identity_hash` di `room_master_table`, tabelle `chickens`, `breeds`, `zones`, `clutches`; per schema >= 12 è richiesta anche `movements`). Il dialog `ImportBackupDialog` in `SettingsDialogs.kt` offre tre pulsanti: Sostituisci (`BackupImportMode.REPLACE`), Unisci (`BackupImportMode.MERGE`) e Annulla. Sostituisci e Unisci hanno lo stesso colore primario, Annulla è tonal; il testo spiega i due modi con una riga vuota tra loro e le etichette in grassetto. Dopo la conferma lo ZIP viene elaborato in `Dispatchers.IO` e l'app si riavvia con intent di launcher + `exitProcess(0)`; durante l'elaborazione non c'è un dialog di caricamento (resta visibile Impostazioni finché non avviene il riavvio o compare l'eventuale errore).
- Sostituisci: si copiano le foto (sovrascrivendo i nomi uguali), si chiude Room, si sostituisce `ponaro.db`, si eliminano `-wal`/`-shm`/`-journal`, si cancellano le foto non presenti nell'archivio, si eliminano tutte le thumbnail e si riapplicano le preferenze con `PonaroApp.importSettings()`. Al riavvio, se il DB importato ha `app_settings.fastMode = true`, le thumbnail vengono ricreate subito. Le foto vengono copiate prima di chiudere il DB: se falliscono, i dati attuali restano intatti. I backup precedenti senza `settings` mantengono le preferenze attuali. I backup con schema 8-13 vengono migrati automaticamente alla versione corrente 14 (nessun reset distruttivo); quelli con schema 14 restano invariati se l'`identity_hash` coincide. Schemi inferiori a 8 o superiori alla versione corrente vengono rifiutati.
- Unisci: `data/BackupMerge.kt` copia il DB dello ZIP in un database Room temporaneo (`PonaroDatabase.build(context, "ponaro-merge-temp.db")`), così Room applica automaticamente le migrazioni 8-13 → 14; legge tutte le tabelle migrate e poi inserisce i dati nel DB corrente in un'unica transazione (`database.withTransaction`) senza rimuovere righe esistenti. Zone e razze con lo stesso nome normalizzato (`mergeNameKey`: trim + minuscolo) vengono riutilizzate e gli id importati rimappati (`MergeIdMap`); le altre vengono inserite. Tutte le galline, le covate (comprese quelle dell'incubatrice con `henId = null`) e i movimenti dell'archivio vengono aggiunti con nuovi id e riferimenti rimappati (ascendenze duplicate azzerate da `resolveImportedAncestry`; un movimento è collegato alla nuova gallina importata; gli eventuali movimenti Mangiato importati vengono inseriti con `amountCents` ricalcolato dal valore carne mangiata corrente, così restano coerenti con le impostazioni che restano quelle attuali). La zona principale e i flag `isMain` esistenti restano; le foto mancanti vengono copiate senza sovrascrivere file omonimi già presenti; le impostazioni correnti (preferenze e `app_settings`, compreso il valore carne mangiata) non vengono toccate. Se la transazione fallisce, le foto appena copiate vengono eliminate e il DB corrente resta invariato. Anche l'unione termina con il riavvio dell'app.
- Import non compatibile: se il formato o la versione del database non sono supportati, `Backup.import` fallisce con `BackupImportException(backupAppVersion, ...)` senza chiudere né toccare il DB corrente. `SettingsScreen` chiude il dialogo di conferma prima di avviare l'import, poi intercetta il fallimento e mostra un `AlertDialog` con titolo "Errore nell'import del backup": se il manifest riporta `appVersion` X diversa da quella corrente Y, spiega che il backup è specificato per X, che l'app attuale è alla Y e consiglia di installare X, ri-effettuare l'export e riprovare con Y; se `appVersion` manca (backup vecchi), dice di provare ad aprire il backup con una versione differente dell'app. Altri errori di import mostrano lo stesso titolo con `ErrorMessage(message)` (`ui/components/Dialogs.kt`), lo stesso box rosso con messaggio scorrevole e pulsante "Copia" (negli appunti) usato dal dialog di errore di aggiornamento in `UpdateDialogs.kt`.
- `PonaroApp` espone `database` oltre a `repository`; il nome `ponaro.db` è `PonaroDatabase.NAME`.

### Cancellazioni e integrità

- Gallina: elimina le sue covate, azzera i riferimenti delle altre galline a lei (`broodyHenId`) e quelli alle sue covate; restituisce i nomi dei file foto da cancellare.
- Razza: azzera `breedId` delle galline e le ascendenze delle altre razze; le ascendenze delle galline vengono azzerate dalla foreign key. Poi cancella il record. La foto viene eliminata dal ViewModel.
- Zona: la zona con `isMain = true` non è cancellabile, anche se rinominata. Le galline della zona eliminata vengono spostate nella principale o nella prima zona disponibile.
- Covata: azzera gli `originClutchId` che la referenziano.
- Resurrezione dal Forno: elimina il movimento associato alla gallina (se presente) e la riporta tra le vive nella stessa transazione.

Queste operazioni restano nel repository e girano in transazione; le foreign key del database (`SET NULL`/`CASCADE`, vedi §4) fanno da rete di sicurezza se un percorso futuro dimentica la pulizia.

### Vincoli di sesso

- `saveChicken` forza `laysEggs = false` per maschi e sessi sconosciuti.
- La UI mostra lo switch uova e il badge uovo solo per le femmine; le altre selezioni lo azzerano.
- Le covate si possono aggiungere solo a galline femmine salvate (dalla schermata Covate o dal form gallina).
- Cambiare sesso a una femmina con covate da "Femmina" a "Maschio" o "?" mostra un dialog di conferma (Annulla / "Transizione 🏳️‍⚧️"): il nuovo sesso resta solo nello stato del form e al salvataggio `PonaroRepository.saveChickenClearingClutches` salva la gallina e cancella in un'unica transazione le sue covate, azzera `broodyHenId` delle altre galline che la indicavano come covatrice e `originClutchId` di quelle nate dalle sue covate; se il salvataggio fallisce non viene cancellato nulla. Chiudendo il form senza salvare non succede niente. Se il sesso torna femmina prima del salvataggio la pulizia non avviene (`originalSex` confrontato in `save`).

### Snackbar

`ui/components/Snackbars.kt` espone `rememberPonaroSnackbar()`, che restituisce un `PonaroSnackbar` con `show(message, long = false, durationMillis = null)`: dismissa l'eventuale snackbar visibile e ne mostra una nuova, senza accodare. Con `durationMillis` la snackbar resta esattamente quella durata (usata per 8 secondi dall'avviso di covata piena). `PonaroSnackbarHost(snackbar.hostState, modifier)` è l'host grafico: card con `secondaryContainer`, icona dell'app a sinistra e testo centrato. Le schermate lo mettono in un `Box` allineato in alto con `padding(top = calcolo della top bar)`, così la snackbar galleggia sotto l'app bar senza spostare il contenuto. La usano Covate (toggle "galline in forno") e il form gallina (data di dipartita non valida, data di nascita impostata dalla covata).

### Calendario

`addClutchToCalendar` apre il calendario con `Intent.ACTION_INSERT` su `CalendarContract.Events.CONTENT_URI`, evento all-day dal giorno di inizio alla fine inclusa. Non serve il permesso calendario perché l'inserimento è delegato all'app calendario. Errori/assenza di app vengono ignorati con `runCatching`.

### Aggiornamenti in-app

`update/UpdateViewModel` (creato in `MainActivity`) e `update/ReleaseNotes.kt` gestiscono il self-update; la UI dei dialoghi è `ui/update/UpdateDialogs.kt`.

- **Controllo**: all'avvio `GET https://api.github.com/repos/ErosM04/Ponaro/releases/latest` con `User-Agent` (obbligatorio per GitHub) e `HttpURLConnection`, senza librerie HTTP. Il tag viene confrontato numericamente con `versionName` letto da `PackageManager` (`isNewerVersion`), quindi `0.10.0` risulta maggiore di `0.9.9` e il prefisso `v` è ignorato. Offline, errori HTTP o tag non più recente non mostrano nulla. `/releases/latest` esclude già draft e prerelease; il codice controlla comunque `draft`/`prerelease`.
- **Note**: `parseReleaseNotes` legge il `body` markdown della release: i titoli (`#`, `##`, `###` o una riga di solo grassetto) aprono una sezione e solo le voci di elenco (`-`, `*`, `+` o numerate) diventano righe, quindi la prosa prima o dopo un elenco viene ignorata; le sezioni senza voci vengono scartate (così sparisce il titolo `## App - v1.0.0` in testa). Bullet e link markdown vengono rimossi; la formattazione inline viene riconosciuta in `NoteSpan` (`parseNoteSpans`): grassetto `**...**`, corsivo `*...*` e codice con backtick singoli o doppi (`` `...` `` / ``` ``...`` ```); `UpdateDialogs` compone un `AnnotatedString` con `FontWeight.Bold`, `FontStyle.Italic` e `FontFamily.Monospace` più sfondo tenue per il codice. Ogni sezione è una card tinta con l'icona del titolo, il numero di voci in un badge arrotondato a destra e ogni voce in un box più scuro (scrim nero al 10% in tema chiaro e al 35% in tema scuro sopra la card, così resta più scuro della sezione in entrambi i temi) con pallino `primary`; oltre 5 voci compare "Mostra tutto (N nascoste)" che espande la sezione e diventa "Mostra meno" (`rememberSaveable`). Le icone dipendono dal titolo: Feature Seasonal and Gifts per "funzionalità", Construction per "modifiche" / "cambiamenti" / "changes", Bug Report per "bug fix" e Frame Bug per "problemi noti" / "known problems" / "known bugs" (`PonaroIcons`). I dialoghi di aggiornamento si adattano all'altezza del contenuto e occupano al massimo il 90% dell'altezza dello schermo; le note scorrono nello spazio rimanente, quindi il formato è libero: basta usare titoli ed elenchi nel body della release.
- **Download**: al tocco di "Aggiorna" il file viene scaricato in `cacheDir/update/Ponaro.apk` con progresso determinato da `Content-Length` e dialog non dismissabile. La cartella viene svuotata all'avvio del ViewModel e prima di ogni tentativo; un download fallito cancella il parziale e mostra un dialog di errore con "Riprova". Il download riprende solo dopo che il permesso è concesso.
- **Permesso e installazione**: `REQUEST_INSTALL_PACKAGES` è dichiarato nel manifest, ma il consenso si chiede solo dopo "Aggiorna": se `canRequestPackageInstalls()` è falso si apre `ACTION_MANAGE_UNKNOWN_APP_SOURCES` per il package e, al ritorno in `onResume`, il download parte da solo se il permesso è stato concesso. A download finito l'APK viene esposto con il `FileProvider` esistente (`cache-path` `update/` in `file_paths.xml`) e aperto con `ACTION_VIEW` + `application/vnd.android.package-archive`, lasciando l'installazione ad Android.
- **Firma**: l'APK della release deve essere firmato con la stessa chiave dell'app installata e avere un `versionCode` maggiore, altrimenti Android rifiuta la sostituzione. I file in cache non vengono inclusi nel backup.

---

## 6. Build, test e release

I test unitari coprono nomi automatici, selezione polli con dipartita precedente alla nuova nascita (`chickensWithDepartureBefore`), rilevamento cambio età compatta (`ageLabelChanged`), nome covata, durata, rilevamento cambio data di nascita dei pulcini (`clutchBirthDayChanged`), età compatta, riordino foto, calcolo del lato thumbnail (`PhotoStore.thumbnailSidePx`), trasformazioni EXIF (`exifTransform` per tutti gli 8 valori), ordinamento delle zone fissate (`pinnedZonesFirst`), taglio dell'input ai limiti (`limitText`), rinomina delle razze custom in collisione (`customCollisionBreedName`), pienezza e crescita automatica di una covata piena (`clutchIsFull`, `clutchChicksAfterAdding`), movimenti (`parseEuroToCents`, `parseQuantity`, `formatSignedEuro`, `centsToInput`, `movementDisplayName`, `movementSignedCents`, `movementTotals`, `movementPricePerKgCents`, `movementUnitPriceCents`, `normalizeFeedType`/`feedTypeDisplay`/`feedMovementName`/`feedProductName`, `normalizeHybridTrait`/`hybridTraitDisplay`, `normalizeSuggestions`, `eatenMeatPriceCents`/`eatenMeatAmountCents`, `chickenMovementName`/`normalizedMovementName`, `formatCompactEuro`, `movementsCsv`/`csvField`/`csvDecimal` (`MovementCsvTest.kt`), `assignedChickenIds`, categorie di default (incluse Mangiato), `filterMovements` con limiti adattivi di importo/periodo e sentinelle data, `sortMovements`, round-trip `MovementFilters`, `movementYearReports` con anni passati, bilanci cumulativi, totali per sole entrate/uscite e statistiche per categoria), filtri galline (`filterChickens`: tutti i campi, filtro ascendenza con razza come prima ascendenza per le razze normali, ascendenze esplicite per Ibrido, match su entrambi i campi e indipendente dall'ordine, età senza data = 0 mesi, aggiornamento e clamp dei limiti dei range, età e data di dipartita che seguono minimo/massimo, range età completo inattivo, dipartita solo nel Forno, round-trip `encode`/`decodeChickenFilters`), ordinamento naturale dei nomi (`naturalCompare`), ordinamento dei gruppi Covate per nome, nascita, inizio e fine ultima covata (`sortClutchGroups`, `ClutchSortingTest.kt`), bucket di mezzo mese, intervalli giorni (`halfMonthDayRange`), tacche dell'asse valori Trend (`trendAxisTicks`), selezione del punto più vicino al tocco (`nearestTrendPoint`) e trend covate/pulcini (`halfMonthBucket`, `clutchCountTrend`, `clutchChicksTrend`), rinomina automatica in base al sesso (`sexMatchedAutoName`, incluso il primo numero libero), nome file delle foto scaricate (`photoDownloadFileName`), confronto versioni, parsing delle note di rilascio e formattazione inline (`parseNoteSpans` con grassetto, corsivo e codice).

Requisiti: JDK 17+ completo con `jlink` (Android Studio JBR va bene) e Android SDK con `compileSdk 37`.

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

Su Windows con PowerShell:

```powershell
$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :app:assembleDebug
```

APK di debug: `app/build/outputs/apk/debug/app-debug.apk`.

Punti importanti per il build:

- AGP 9 include Kotlin: **non applicare** `org.jetbrains.kotlin.android` (causa crash di configurazione).
- Il plugin Compose è `org.jetbrains.kotlin.plugin.compose`, allineato alla versione Kotlin del catalog.
- KSP è obbligatorio per Room; senza `android.disallowKotlinSourceSets=false` la configurazione fallisce.
- `ksp { arg("room.schemaLocation", ...) }` esporta lo schema in `app/schemas/`: i JSON vanno versionati e aggiornati a ogni cambio di schema.
- Non aggiornare le versioni di Compose/Room senza verificare la compatibilità con il Kotlin integrato in AGP.

### Release
(Nota: L'app originale è firmata con la chiave del creatore)

Su Windows con PowerShell:

```powershell
$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :app:assembleRelease
```

APK di release: `app/build/outputs/apk/release/app-release.apk`.

Perché l'aggiornamento in-app funzioni, ad ogni release vanno aumentati **sia** `versionName` sia `versionCode` in `app/build.gradle.kts`, l'APK va allegato alla release con nome `Ponaro.apk` (l'URL `releases/latest/download/Ponaro.apk` è fisso nel codice) e il testo delle novità va scritto nel body della release con titoli e elenchi, come descritto in §5.

---

## 7. Come estendere l'app (guida per agenti)

### Aggiungere un campo a una entity

1. Aggiungere il campo in `data/Models.kt`.
2. Incrementare `version` in `PonaroDatabase`, aggiungere una `Migration` e registrarla in `.addMigrations(...)`; il nuovo schema JSON viene generato in `app/schemas/` e va committato.
3. Aggiornare DAO se serve una query.
4. Aggiornare repository, ViewModel, schermata di modifica e le tile/dettagli.
5. Aggiungere o aggiornare i test in `app/src/test`.
6. La versione del database si aumenta solo quando l'utente lo chiede esplicitamente: in quel caso aggiungere una `Migration` non distruttiva, registrarla in `.addMigrations(...)` e committare il nuovo schema JSON. Altrimenti tutte le modifiche restano nell'ultima versione: aggiornare entities, schema JSON corrente e la migrazione che introduce quella versione, così anche i DB delle versioni precedenti approdano allo schema aggiornato.

### Aggiungere una schermata

1. Creare `ui/nome/NomeScreen.kt` e `NomeViewModel.kt`.
2. Aggiungere la route in `PonaroNav.kt`; se è di primo livello, aggiungerla a `topLevel` per la bottom bar.
3. Usare `viewModelFactory { initializer { NomeViewModel(repository) } }`.
4. Riusare i componenti in `ui/components/` prima di crearne di nuovi; i componenti usati da una sola schermata restano nella sua cartella.
5. I testi visibili sono in italiano e stanno nell'unico `res/values/strings.xml`: in Compose usare `stringResource`/`pluralStringResource`, fuori dai composable `context.getString`; gli enum con etichette UI (`SortBy`, `MovementSortBy`, `ClutchSortBy`, `DefaultTarget`, `ThemeMode`, `Destination`) espongono `@StringRes labelRes`. Restano in codice solo stringhe non-UI/dominio (seed DB, nomi automatici, chiavi/URL, formattazione date/età).

### Aggiungere una razza di default

Modificare `seedBreeds` in `PonaroDatabase.kt`. L'inserimento è idempotente (`insertDefaultBreeds`) e viene eseguito a ogni apertura del DB: basta aggiungere i nuovi nomi alla lista (la versione del DB si aumenta solo se richiesto).

### Convenzioni

- Un ViewModel per schermata, stato immutabile in un `data class`, esposizione con `StateFlow`.
- Errori di salvataggio mostrati nel form; niente eccezioni verso la UI.
- Le regole di dominio vanno nel repository, non nei Composable; la scelta della cartella Download è una preferenza locale di `PonaroApp` (`photoSaveFolder`).
- Mantenere l'uso di `suspend`/`Flow`; non bloccare il main thread.
- Usare Io (`Dispatchers.IO`) per import foto e operazioni su file.
- Non usare `@Insert(onConflict = REPLACE)` sulle entity con foreign key: in SQLite è un DELETE+INSERT e scatenerebbe le azioni `ON DELETE`. Usare `@Insert` per `id == 0` e `@Update` per gli id esistenti.

---

## 8. Problemi noti e limiti attuali
L'icona 🟢 indica che si tratta di un problema/limite di poca importanza e che per tale motivo potrebbe anche non venire sistemato.

### Dati e persistenza

- 🟢**Pulizia foto solo all'avvio**: `PhotoStore.deleteOrphans` gira in `PonaroApp.onCreate`; gli orfani creati durante una sessione restano fino al prossimo avvio.
- **Aggiunta foto asincrona**: `EditChickenViewModel.addPhoto` salva su `Dispatchers.IO`. Se il form viene chiuso o si preme Salva mentre l'operazione è ancora in corso, la foto può non essere inclusa nella gallina salvata e il file restare orfano fino al prossimo avvio.
- **Nessuna transazione foto/DB**: la vecchia foto razza viene cancellata al salvataggio ma senza transazione con il DB; un errore di salvataggio può perdere l'immagine.
- **Import backup non atomico**: in sostituzione foto e database vengono sostituiti in passi separati; un errore dopo la copia delle foto ma prima/durante la sostituzione del DB può lasciare foto e database disallineati. L'unione scrive il DB in transazione ma copia le foto prima, fuori transazione: se il processo viene terminato tra copia e commit restano file orfani fino alla pulizia all'avvio. Dopo un import riuscito il riavvio automatico può chiudere l'app sul launcher senza riaprirla (osservato su emulatore), richiedendo un avvio manuale.
- **Import backup senza dialog di caricamento**: dopo la conferma di Sostituisci/Unisci il dialog si chiude e l'elaborazione avviene in `Dispatchers.IO` senza spinner né blocco della UI; resta visibile Impostazioni finché l'app non si riavvia (o compare l'errore). Il `LoadingDialog` condiviso è usato solo all'avvio e per “Velocizza app”.
- **Caricamento iniziale senza fallback**: il `LoadingDialog` di avvio resta finché galline, razze, zone e covate non emettono il primo risultato; non ci sono timeout, pulsante di annullamento o messaggio dedicato se il DB non risponde o una query fallisce.
- **Pulizia delle covate legata al form**: le covate vengono cancellate solo se il sesso viene cambiato dalla form della gallina; modifiche future al sesso fatte altrove devono chiamare `PonaroRepository.saveChickenClearingClutches` (o `clearClutchesOf`) a mano.
- **Backup e unione**: Il manifest ha `format = 1` e le preferenze: nessuna cifratura né controllo di integrità dei singoli file.

### Funzionalità

- 🟢**Scorciatoie statiche**: "Nuova gallina", "Nuova covata" e "Nuovo movimento" non hanno icone dedicate (usano `@mipmap/ic_launcher`) e non possono cambiare senza un aggiornamento dell'app; il numero e la resa dipendono dal launcher. "Nuovo movimento" apre solo la schermata Conti, non il form di creazione.
- 🟢**Ricerca solo per nome**: ogni schermata principale ha il campo di ricerca sotto l'app bar; Home e Forno hanno anche i filtri strutturati descritti in §5, mentre Razze, Zone e Covate filtrano solo per nome. In Covate il filtro guarda solo il nome della covatrice, non quello dei pulcini.
- **Nessuna vista pedigree completa**: le ascendenze della gallina si scelgono da due menu, ma non c'è un **albero genealogico** approfondito, a parte le ascendenze mostrate nella tile espansa.
- **Foto**: ci sono ritaglio 4:3, viewer a schermo intero con pinch-zoom e download, e, nel form gallina (anche per galline in forno), rimozione e riordino con le frecce (la prima è la principale); nel Forno Galleria/Scatta sostituiscono solo la principale dopo conferma. Con "Velocizza app" le liste usano thumbnail da 600 px (o metà schermo), mentre viewer e cropper usano l'originale. Le foto delle razze non si riordinano e non c'è rotazione manuale; il download nella cartella scelta non gestisce esplicitamente gli errori del provider SAF oltre alla snackbar di errore e non compare nel backup delle impostazioni.
- **Trend**: i dati sommano tutti gli anni (febbraio è sempre etichettato `16-28`, anche negli anni bisestili) e il valore al tocco è un fumetto disegnato sul Canvas: mostra solo il numero, non mese/anno, e non è letto da TalkBack. Il tocco entro 24 dp sceglie il punto più vicino; con punti molto ravvicinati può essere difficile colpire quello voluto.
- 🟢**Covate**: il gruppo Incubatrice resta sempre in cima indipendentemente dall'ordinamento; con ordinamento per data di nascita decrescente le galline senza data finiscono prima di quelle con data (in crescente vanno in fondo). Il menu Ordina e il tasto crescente/decrescente in app bar valgono solo per la visita corrente e non salvano il default.
- **Ritaglio**: il crop è sempre 4:3 (non scelto dall'utente) e se l'immagine non decodifica resta solo lo spinner, senza messaggio d'errore.

### Prestazioni e thumbnail

- **Dimensione fissata alla creazione**: il warning per i dispositivi pieghevoli nel dialog di conferma è solo informativo e l'opzione resta attivabile; una thumbnail non viene rigenerata se cambia la dimensione dello schermo o la densità (es. foldable smartphones o rotazione); per aggiornarla bisogna disattivare e riattivare “Velocizza app”.
- **Generazione thumbnail solo in momenti precisi**: all'attivazione, dopo il crop e all'avvio se il flag è attivo. Se una thumbnail manca o fallisce, la UI usa l'originale senza accorgersene; durante l'attivazione un dialog di caricamento blocca la schermata e un eventuale fallimento viene mostrato con un dialog di errore. Il batch è serializzato con un lock, quindi un salvataggio foto concorrente aspetta.
- **Spazio**: su 11 foto campione (2,0 MB di originali) le thumbnail occupano 0,79 MB, cioè circa **+39%**. Il rapporto varia molto per foto: ~20-40% per immagini grandi, fino al 60-77% per foto già piccole o molto dettagliate; il dialog di conferma indica 20-60%. Necessario eseguire più test in contesti reali.
- 🟢**Backup**: le thumbnail non sono incluse; dopo un import vengono cancellate e ricreate all'avvio solo se l'opzione nel DB è attiva, con il costo iniziale della rigenerazione.

### UI/UX

- 🟢**Solo italiano**: i testi UI sono centralizzati in `res/values/strings.xml`, ma non c'è ancora una traduzione in altre lingue né una cartella `values-xx`; restano in codice stringhe di dominio/seed, nomi automatici e formattazione date/età.
- **Accessibilità**: non è stata fatta una revisione sistematica di contrasto, dimensioni minime e TalkBack; i pallini delle note di rilascio sono decorativi e non hanno descrizione, il fumetto del valore nei grafici Trend è disegnato sul Canvas e non viene letto, e i grafici non offrono navigazione da tastiera.
- **Tema**: il colore dinamico di Android non è supportato, per mantenere la palette calda.
- 🟢**Snackbar**: `PonaroSnackbarHost` usa un contenuto custom e ignora azioni e dismiss; galleggia sotto l'app bar e può coprire la prima riga della lista finché resta visibile.
- **Note di rilascio**: i box delle voci usano uno scrim nero con alpha diversa per tema (10% chiaro, 35% scuro); è una scelta visiva, non un ruolo del tema, quindi va ritoccata a mano se cambiano `surface`/`surfaceVariant`.

### Test e strumenti

- **Solo test unitari JVM** su logica pura (nomi, covate, età, thumbnail, limiti input, ordinamento zone fissate, filtri, totali bilancio, versioni, parsing note e formattazione inline, regole pure di unione `mergeNameKey`/`MergeIdMap`/`resolveImportedAncestry`, foto conservate in Forno `ovenKeptPhotos`). Non ci sono test di Room, repository o UI Compose: cancellazioni a cascata, cambio sesso con pulizia delle covate, migrazioni 8→14 (`MIGRATION_8_9` … `MIGRATION_13_14`), import/merge backup multi-schema, layout adattivo delle tile e flussi di ritaglio non sono coperti automaticamente.
- **Test su emulatore**: durante lo sviluppo un emulatore headless ha mostrato un ANR della System UI; l'app si avviava e renderizzava correttamente. Non è un problema dell'app, ma va tenuto presente per test automatici. Verificati su emulatore (build debug, dati azzerati): salvataggio/suggerimento/cancellazione delle particolarità ibride in `hybrid_traits`, box importo nel Forno in elenco e griglia con importo positivo (verde), negativo con un decimale (rosso); dialog di aggiornamento con grassetto (build temporanea 0.3.9). Corsivo e codice del dialog sono verificati solo dai test JVM; la migrazione 12→13 è stata verificata su emulatore con dati esistenti, mentre le altre migrazioni e l'import backup restano da provare su emulatore. Verificati su emulatore Pixel_10 (debug, DB reale v13→v14): migrazione 13→14 con dati preesistenti preservati, schermata Trend in portrait (tempo sulle ordinate, mesi a sinistra, curva e area visibili), widget Incubatrice in Covate con icona, creazione/modifica covata dell'incubatrice, opzione "Incubatrice" nel picker con galline presenti, dialog di rinomina automatica del nome cambiando sesso (`Gallx_1` → `Gallina_1`), ordinamento naturale in Home (`Abc4`, `Abc04`, `Abc12`, `Gallina_3`, `Gallina_12`), viewer a schermo intero (tap che non chiude, freccia indietro, download in Download con snackbar "Foto scaricata nella cartella Download" e file creato), dialog Forno con testo foto e slider 1-3 (trascinamento fino a "Foto da tenere: 3"), sezione Impostazioni → Salvataggio foto dopo gli ordinamenti con apertura del picker SAF. Non verificati su emulatore: pinch-zoom reale, salvataggio in una cartella SAF personalizzata, richiesta permesso Android 8-9, rotazione landscape (app bloccata in portrait), conferma del Forno con 3 foto e import/merge backup con covate dell'incubatrice. Le correzioni successive (Trend in Covate, etichette di metà mese, box icona in Covate in tema chiaro, rinomina con primo numero libero, Incubatrice come gallina covatrice, nome file download, info Download foto, foto secondarie, rimozione e riordino nel Forno, sostituzione della sola foto principale, ordinamento in Covate e relativa sezione Impostazioni, slider foto 0 nel dialog Forno, nuove tacche dell'asse valori Trend, fumetto del valore al tocco di un punto, dialog di caricamento all'avvio, suggerimenti mangime/ibride derivati senza tabelle, nuova `MIGRATION_13_14` con rebuild di `movements` e rimozione di `feed_types`/`hybrid_traits`, categoria Mangiato con box valore/info, sezione Impostazioni valore carne mangiata e propagazione ai movimenti passati, ricalcolo dei Mangiato importati in unione) sono coperte da build e test JVM ma non sono state riverificate su emulatori o con backup reali.
- **Modularità**: i file sorgente principali sono stati riportati sotto le 400 righe estraendo `LoadingDialog` in `components/Dialogs.kt`, il `SortMenu` generico in `components/ChickenCardParts.kt` (usato da Home, Forno, Conti e Covate), `ClutchGroupHeader` in `ui/clutches/`, `withItemMoved` in `ui/edit/ListReorder.kt` e i resoconti annuali in `data/MovementReports.kt`. Restano alcuni file vicini alle 400 righe (es. `EditChickenViewModel.kt`, `HomeCards.kt`, `OvenScreen.kt`, `TrendChart.kt`), da tenere d'occhio nelle prossime modifiche.
- **Lint/CI assenti**: nessun workflow o controllo automatico oltre alla build.

---

## 9. Migliorie consigliate (in ordine di priorità)

1. **Conti**: modifica di categoria in modifica ed export CSV.
2. **Test automatici di migrazioni e backup**: test strumentati/Room per `MIGRATION_8_9` … `MIGRATION_12_13` e per l'import di backup con schemi 8-12, più test UI Compose per layout adattivi (Bilancio, dettagli tile) e flussi principali.
3. **Test di sorting/raggruppamento galline** (`sortChickens`, `zoneGroupsOf`, `filterZoneGroups`) e dei componenti condivisi, oggi coperti solo indirettamente.
4. **Backup più robusto**: import/merge atomico con foto e DB insieme, riavvio affidabile, deduplica opzionale nell'unione e manifest più ricco (hash dei file, cifratura opzionale).
5. **Notifiche** per la fine covata (giorno 21) e promemoria opzionali.
6. **Albero genealogico** delle ascendenze, utile per la selezione.

---

## 10. Riepilogo rapido per un agente

- La UI è Compose; lo stato arriva dai ViewModel; il dominio sta nel repository.
- Non toccare la configurazione Gradle senza motivo: Kotlin è integrato in AGP 9 e KSP richiede il flag in `gradle.properties`.
- Il DB usa solo migrazioni non distruttive registrate in `PonaroDatabase.build` (`MIGRATION_8_9` ... `MIGRATION_13_14`): non reintrodurre reset distruttivi. Aumenta la versione e aggiungi una `Migration` solo quando l'utente lo chiede esplicitamente; altrimenti tieni tutte le modifiche nell'ultima versione, aggiornando lo schema JSON corrente e la migrazione che la introduce.
- Le foto orfane vengono ripulite all'avvio; `EditChickenViewModel.onCleared` elimina le foto non salvate del form, ma un'aggiunta asincrona ancora in corso o un processo terminato prima del cleanup può lasciare orfani fino al prossimo avvio.
- Le thumbnail per “Velocizza app” stanno in `filesDir/thumbnails`, non nel DB né nei backup; `thumbFile` fa fallback sull'originale. Attivare/disattivare l'opzione e l'import cancellano o rigenerano le copie.
- Rispettare le regole già centralizzate: nomi automatici, forzatura uova=false per i maschi, pulizia dei riferimenti nelle cancellazioni, gestione file foto.
- I filtri galline passano da `filterChickens` in `data/ChickenFilterEngine.kt`: Home usa `includeDeath = false`, Forno `includeDeath = true`; i valori normalizzati vanno riscritti nello stato della schermata. I filtri movimenti passano da `filterMovements` in `data/MovementLogic.kt` e restituiscono anche i limiti correnti di importo e data; anche lì i filtri normalizzati vanno riscritti nello stato. Le schede di primo livello leggono `LocalBottomBarInset` da `PonaroNav.kt` per far scorrere le liste dietro la barra e posizionare i FAB sopra di essa.
- Le relazioni sono foreign key Room con indice sulle colonne figlie: salvare con `@Insert` per id `0` e `@Update` per gli id esistenti, mai `REPLACE`.
- Dopo ogni modifica eseguire `:app:assembleDebug` e `:app:testDebugUnitTest`.
