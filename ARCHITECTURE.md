# Architettura di Ponaro

## 1. Cos'è Ponaro

Ponaro è un'app Android per gestire le galline di un pollaio. Permette di registrare galline e galli con foto, dati anagrafici, razza, zona e caratteristiche, gestire le razze (incluse le razze ibride con ascendenze), le zone del pollaio e le covate.

Caratteristiche principali:

- Galline con 0-3 foto (galleria o fotocamera), ritagliabili, compresse e salvate nella memoria interna dell'app.
- Nome automatico `Gallina_X` / `Gallo_X` / `Gallx_X` quando non specificato.
- Sesso maschio / femmina / sconosciuto, con uova e numero covate non modificabili per i maschi.
- Razze con caratteristiche predefinite tri-stato (`ovaiola`, `da carne`, `ornamentale`, `nana`) più `particolarità`, e possibilità di sovrascriverle per la singola gallina.
- Razza speciale "Ibrido" con caratteristiche nulle e due ascendenze selezionabili sulla singola gallina.
- Razze con 0-3 foto (solo razze utente); le razze predefinite leggono 1-3 immagini dalle cartelle in `assets/breeds` e non sono modificabili.
- Foto di galline e razze ingrandibili a schermo intero toccando l'immagine.
- Note libere per ogni gallina.
- Zone con 8 colori fissi e "Zona principale" predefinita.
- Covate con durata di 21 giorni o date personalizzate, nome derivato da covatrice e mese, aggiunta al calendario del dispositivo.
- Home con ordinamento, tile espandibili e due layout (elenco / griglia 2 colonne); con ordinamento per zona mostra una tile per zona (nome, numero di galline, colore della zona) che può nascondere le galline associate.
- Tema Material 3 caldo (arancio/marrone), chiaro e scuro, con scelta manuale in Impostazioni (Dispositivo/Chiaro/Scuro). I FAB usano `primary` in tema chiaro e `primaryContainer` in tema scuro.
- Esportazione e importazione del database dalle Impostazioni (solo dati, le foto non sono incluse).
- App bloccata in orientamento portrait (`android:screenOrientation="portrait"`).

Stack: Kotlin, Jetpack Compose, Material 3, Navigation Compose, Room, Coil 3, Storage Access Framework (`OpenDocument`), MVVM con `ViewModel` + `StateFlow`.

---

## 2. Struttura del progetto

```
app/src/main/
├── AndroidManifest.xml              Activity principale, Application, FileProvider per la fotocamera
├── java/ErosM04/ponaro/
│   ├── MainActivity.kt              Entry point Compose, edge-to-edge, tema scelto dall'utente
│   ├── PonaroApp.kt                 Application: database, repository e preferenza del tema
│   ├── data/
│   │   ├── Models.kt                Entity Room (Chicken, Breed, Zone, Clutch), enum Sex, Converters
│   │   ├── PonaroDao.kt             Query e operazioni Room
│   │   ├── PonaroDatabase.kt        Database, seed iniziale, migrazione 1→2
│   │   ├── PonaroRepository.kt      Logica di dominio: nomi automatici, cancellazioni a cascata, zone
│   │   ├── PhotoStore.kt            Import/compressione/crop/cancellazione foto
│   │   └── Backup.kt                Esporta/importa il file del database e riavvia l'app
│   ├── ui/
│   │   ├── PonaroNav.kt             NavHost, route, bottom bar
│   │   ├── theme/Theme.kt           Palette calda, tipografia, 8 colori delle zone, enum ThemeMode
│   │   ├── components/Common.kt     Componenti riusabili (badge, chip, picker, date field, dialoghi)
│   │   ├── components/BreedAvatar.kt Miniatura razza (asset predefinito, foto utente o emoji)
│   │   ├── components/Photos.kt     Sorgenti foto (file/asset), immagine riusabile e viewer fullscreen
│   │   ├── components/ImageCropperDialog.kt  Ritaglio 4:3 con pan e pinch-zoom
│   │   ├── home/                    HomeScreen + HomeViewModel
│   │   ├── edit/                    EditChickenScreen + EditChickenViewModel
│   │   ├── breeds/                  BreedsScreen + BreedsViewModel
│   │   ├── zones/                   ZonesScreen + ZonesViewModel
│   │   ├── clutches/                ClutchesScreen + ClutchesViewModel + ClutchDialog
│   │   └── settings/                SettingsScreen (tema, esporta/importa database)
│   └── util/
│       ├── Dates.kt                 Formattazione date, età compatta, nome covata, intent calendario
│       ├── Names.kt                 Generazione nomi automatici
│       └── Assets.kt                Nome file immagine delle razze predefinite
├── assets/breeds/                   Cartelle delle razze predefinite (es. Serama/1_Serama.jpg)
├── res/
│   ├── drawable/ e drawable-nodpi/ Icona adattiva: gradiente di sfondo + pollaio foreground/monochrome
│   ├── values/ e values-night/      Tema XML di base (solo window/status bar)
│   └── xml/file_paths.xml           Path cache per le foto della fotocamera
└── test/java/ErosM04/ponaro/
    └── PonaroLogicTest.kt           Test JVM su nomi automatici, nome covata, durata ed età compatta
```

File di configurazione:

- `app/build.gradle.kts` — moduli, Compose, KSP, dipendenze.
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

- `PonaroApp` crea `PonaroDatabase` e `PonaroRepository`; le schermate li ottengono da `Application`. Espone anche `theme`, uno `StateFlow<ThemeMode>` salvato in `SharedPreferences` e osservato da `MainActivity` per applicare subito il tema.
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
| `settings` | Impostazioni | sì |
| `edit?chickenId={id}` | Nuova/modifica gallina (`0` = nuova) | no |

Il `PonaroRoot` applica sfondo gradiente e bottom bar, mentre ogni schermata ha il proprio `Scaffold`/`TopAppBar`.

Nella bottom bar le etichette restano su una riga con font serif bold da 11 sp (lo stesso carattere dei titoli): `NavLabel` le accorcia finché entrano e chiude con un punto (es. `Impost.`). Le voci sono componenti custom (`NavItem`) invece di `NavigationBarItem`: icone da 24 dp, box selezionato 52×30 dp e ripple del click limitato a quel box.

I FAB di Home, Razze, Zone e Covate condividono `ponaroFabColors()` (`ui/theme/Theme.kt`): in tema chiaro `primary`/`onPrimary`, in tema scuro `primaryContainer`/`onPrimaryContainer`. Il tema scuro è esposto alle schermate con il `CompositionLocal` privato `LocalPonaroDark`.

---

## 4. Modello dati

Tutte le entity sono in `data/Models.kt`; i riferimenti tra tabelle sono **logici** (`Long?`), non ci sono foreign key Room.

### `Chicken` — tabella `chickens`

| Campo | Note |
|---|---|
| `id` | auto-generato |
| `name` | sempre valorizzato: se vuoto viene generato al salvataggio |
| `sex` | `MALE`, `FEMALE` o `null` = sconosciuto |
| `birthDate`, `addedAt` | epoch day / epoch millis; nascita opzionale |
| `laysEggs` | forzato `false` per i maschi |
| `breedId`, `zoneId` | opzionali; zona default "Zona principale" |
| `photos` | lista di path separati da newline, convertita da `Converters` |
| `ovaiola`, `carne`, `ornamentale`, `nana`, `particolarita` | copiati dalla razza al momento della selezione, poi indipendenti |
| `broodyHenId`, `originClutchId` | genitrice e covata di origine opzionali |
| `ancestry1Id`, `ancestry2Id` | ascendenze della gallina; per una razza normale coincidono con la razza, per l'ibrido sono scelte liberamente |
| `notes` | note libere, vuote di default |

Il numero di covate non è un campo: è calcolato contando le righe di `clutches` con `henId` uguale all'id della gallina.

### `Breed` — tabella `breeds`

Campi anagrafici (`name`) e fino a 3 foto in `photos`; `photo` resta come colonna legacy per compatibilità dello schema ed è valorizzata con la prima foto. Più le quattro caratteristiche nullable e `particolarita`. `isHybrid` identifica l'ibrido, con `ancestry1Id` / `ancestry2Id` verso altre razze (anche ibride). Per l'ibrido le caratteristiche sono sempre `null`. `isDefault` è interno: le razze predefinite mostrano il nome arancione, caricano le immagini dalle cartelle in `assets/breeds` e non sono modificabili dall'utente. L'ibrido è nascosto dalla schermata Razze ma resta selezionabile per le galline.

### `Zone` — tabella `zones`

`name` + `colorIndex` (0-7), mappato sulla palette `ZoneColors` in `ui/theme/Theme.kt`.

### `Clutch` — tabella `clutches`

`henId`, `startDay` (epoch day), `endDay` opzionale (`null` = 21 giorni), `eggs`, `chicks`. Il nome non è salvato: è derivato da nome della covatrice e mese con `clutchName(...)` in `util/Dates.kt`.

### Seed iniziale e migrazioni

`PonaroDatabase.Seed` viene eseguito solo alla creazione del DB; `insertDefaultBreeds` è riusato anche dalla migrazione 1→2 per aggiornare un'installazione esistente.

- Zona `Zona principale` (colore 0).
- Razze predefinite (`isDefault = true`): Padovana, Ardennese, Livorno, Orpington, Moroseta, Andalusa blu, Brahma, Cocincina, Amrocks, New Hampshire, Marans, Sussex, Serama e Ibrido.

Le migrazioni sono cumulative:

- 1→2: aggiunge `breeds.isDefault`, `chickens.ancestry1Id`, `chickens.ancestry2Id` e inserisce le razze predefinite mancanti.
- 2→3: aggiunge `chickens.notes`.
- 3→4: aggiunge `breeds.photos` e copia la vecchia `photo` nella nuova lista.

Il database è alla versione 4.

---

## 5. Logiche da conoscere prima di modificare il codice

### Nome automatico

`util/Names.kt::generateChickenName` usa il prefisso `Gallo`, `Gallina` o `Gallx` in base al sesso e cerca il primo intero libero tra i nomi esistenti che rispettano `^Prefisso_(\d+)$`. Viene invocato da `PonaroRepository.saveChicken` solo se il nome è vuoto.

### Nome della covata

`util/Dates.kt` gestisce date e età: `shortAgeLabel` produce il formato compatto `2A 4M` usato dal badge torta in Home e arrotonda il mese parziale solo se è trascorsa più della metà. `clutchName` conta i giorni di ogni mese tra inizio e fine inclusi. Vince il mese con più giorni; in caso di parità vince il mese cronologicamente successivo ("secondo mese"). La fine effettiva è `startDay + 20` se `endDay` è null.

### Foto e ritaglio

`PhotoStore.loadPreview` decodifica un'immagine orientata (max 1600 px) per `ImageCropperDialog`, che mostra un riquadro 4:3 con pan e pinch-zoom. Il risultato viene passato a `PhotoStore.saveBitmap`, che scala a lato massimo 1200 px e salva JPEG qualità 82 in `filesDir/photos`. `PhotoStore.import` resta disponibile per import senza crop. La fotocamera usa un file temporaneo in `cacheDir/camera` esposto tramite FileProvider (`${applicationId}.fileprovider`). Le foto vengono eliminate quando si rimuove la gallina o una foto da un form esistente; se il form viene abbandonato, `EditChickenViewModel.onCleared` cancella le foto caricate ma non salvate.

### Razze predefinite e asset

Le razze con `isDefault = true` leggono le immagini da `assets/breeds/<Nome_con_underscore>/`, ordinate per prefisso numerico (`1_Serama.jpg`, `2_Serama.jpg`, ...). `util/Assets.kt::defaultBreedAssetPaths` supporta anche la vecchia variante a file singolo `Nome.png`. Se non c'è nulla si usa l'emoji di fallback. La cartella è `app/src/main/assets/breeds/` e contiene un `LEGGIMI.md`. Le razze predefinite non aprono l'editor: sono di sola lettura. Le razze create dall'utente usano fino a 3 foto in `filesDir/photos`, con la prima come miniatura.

`ui/components/Photos.kt` astrae le sorgenti (`PhotoSource.Stored` / `PhotoSource.Asset`), espone `PhotoImage` per il rendering e `PhotoViewerDialog` per l'immagine a schermo intero (tap per chiudere). `rememberBreedPhotos` risolve le foto di una razza. `BreedAvatar` mostra la prima immagine nei menu a tendina e nelle tile.

### Picker con immagine

`PickerField` accetta `optionLeading` / `selectedLeading`: i menu a tendina di razza, ascendenza, zona e gallina covatrice mostrano l'immagine principale accanto al nome. Gli avatar piccoli (`BreedAvatarSmall`, `ChickenAvatarSmall`) sono 34 dp e le voci del menu usano 18 sp.

### Home e raggruppamento per zona

Con `SortBy.ZONE` il ViewModel costruisce `zoneGroups` (zona + galline) dalla lista già ordinata; la Home rende una `ZoneHeaderTile` colorata col colore della zona, con nome, conteggio e freccia per nascondere/mostrare le galline del gruppo (stato locale `hiddenZones`). In griglia la tile occupa entrambe le colonne (`GridItemSpan(maxLineSpan)`). Le galline senza zona finiscono in un gruppo "Senza zona" con colore neutro. Negli altri ordinamenti `zoneGroups` è vuoto e si usa la lista piatta.

La Home riporta la lista in cima quando cambiano il criterio o il verso dell'ordinamento (`LaunchedEffect(state.ascending, state.sortBy)`).

### Backup e ripristino

`data/Backup.kt` esporta e importa il solo database (`ponaro.db`), non le foto.

- Export: `PRAGMA wal_checkpoint(FULL)` per svuotare il WAL, poi copia del file DB sull'URI scelto con `CreateDocument` (nome `ponaro-backup-<data>.db`).
- Import: il file scelto viene copiato in cache e validato con `SQLiteDatabase` (`user_version` tra 1 e la versione corrente, tabelle `chickens`, `breeds`, `zones`, `clutches`). Solo dopo la validazione il database Room viene chiuso, il file sostituito, eliminati `-wal`/`-shm`/`-journal` e l'app riavviata con un intent di launcher + `exitProcess(0)`.
- `PonaroApp` espone `database` oltre a `repository`; il nome `ponaro.db` è `PonaroDatabase.NAME`.

### Cancellazioni e integrità

- Gallina: elimina le sue covate, azzera i riferimenti delle altre galline a lei (`broodyHenId`) e quelli alle sue covate; restituisce i path delle foto da cancellare.
- Razza: azzera `breedId` delle galline e le ascendenze delle altre razze, poi cancella il record. La foto viene eliminata dal ViewModel.
- Zona: "Zona principale" non è cancellabile. Le galline della zona eliminata vengono spostate nella principale o nella prima zona disponibile.
- Covata: azzera gli `originClutchId` che la referenziano.

### Vincoli di sesso

- `saveChicken` forza `laysEggs = false` per i maschi.
- La UI disabilita lo switch uova per i maschi.
- Le covate si possono aggiungere solo a galline femmine salvate (dalla schermata Covate o dal form gallina).

### Calendario

`addClutchToCalendar` apre il calendario con `Intent.ACTION_INSERT` su `CalendarContract.Events.CONTENT_URI`, evento all-day dal giorno di inizio alla fine inclusa. Non serve il permesso calendario perché l'inserimento è delegato all'app calendario. Errori/assenza di app vengono ignorati con `runCatching`.

---

## 6. Build e test

I test unitari coprono nomi automatici, nome covata, durata e età compatta.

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
- Non aggiornare le versioni di Compose/Room senza verificare la compatibilità con il Kotlin integrato in AGP.

---

## 7. Come estendere l'app (guida per agenti)

### Aggiungere un campo a una entity

1. Aggiungere il campo in `data/Models.kt`.
2. Incrementare `version` in `PonaroDatabase` e aggiungere una `Migration`, aggiungendola ad `addMigrations` (vedi problemi noti).
3. Aggiornare DAO se serve una query.
4. Aggiornare repository, ViewModel, schermata di modifica e le tile/dettagli.
5. Aggiungere o aggiornare i test in `app/src/test`.
6. Se il cambiamento rompe installazioni esistenti, prevedere una migrazione, non `fallbackToDestructiveMigration`.

### Aggiungere una schermata

1. Creare `ui/nome/NomeScreen.kt` e `NomeViewModel.kt`.
2. Aggiungere la route in `PonaroNav.kt`; se è di primo livello, aggiungerla a `topLevel` per la bottom bar.
3. Usare `viewModelFactory { initializer { NomeViewModel(repository) } }`.
4. Riusare i componenti in `ui/components/Common.kt` prima di crearne di nuovi.
5. Le stringhe visibili sono in italiano e attualmente hardcoded: mantenere lo stesso stile.

### Aggiungere una razza di default

Modificare `seedBreeds` in `PonaroDatabase.kt`. L'inserimento è idempotente (`insertDefaultBreeds`), usato sia dal seed sia dalla migrazione: per installazioni esistenti aggiungere i nuovi nomi alla lista e bumpare la versione con una migrazione che richiami `insertDefaultBreeds`.

### Convenzioni

- Un ViewModel per schermata, stato immutabile in un `data class`, esposizione con `StateFlow`.
- Errori di salvataggio mostrati nel form; niente eccezioni verso la UI.
- Le regole di dominio vanno nel repository, non nei Composable.
- Mantenere l'uso di `suspend`/`Flow`; non bloccare il main thread.
- Usare Io (`Dispatchers.IO`) per import foto e operazioni su file.

---

## 8. Problemi noti e limiti attuali

### Dati e persistenza

- **Migrazioni senza test**: `exportSchema = false` e nessun test di migrazione. Le catene 1→2, 2→3 e 3→4 esistono, ma ogni futura modifica deve aggiungere una `Migration` e verificarla su un DB reale.
- **Nessuna foreign key**: l'integrità è mantenuta a mano nel repository. Query o codice futuro che bypassano il repository possono lasciare riferimenti orfani.
- **Foto orfane nell'editor razza**: le foto importate e poi abbandonate nell'editor razza restano su disco. Il form gallina invece le cancella in `onCleared`; non esiste comunque una pulizia periodica.
- **Nessuna transazione foto/DB**: la vecchia foto razza viene cancellata al salvataggio ma senza transazione con il DB; un errore di salvataggio può perdere l'immagine.
- **Caratteristiche copiate**: modificare una razza non aggiorna le galline già assegnate. È una scelta consapevole, ma va ricordata.
- **Zona principale identificata per nome**: se l'utente la rinomina può poi cancellarla; il fallback usa la prima altra zona. Meglio un flag `isMain` esplicito.
- **Cambio sesso non pulisce le covate**: una femmina con covate convertita in maschio le mantiene nel DB (nascoste), e la schermata Covate può ancora raggrupparle.
- **Seed non idempotente per le zone**: le razze mancanti vengono reintegrate dalla migrazione, ma cancellare la Zona principale non la ricrea.
- **Backup solo dati**: l'export contiene il database ma non le foto; un import sostituisce tutte le tabelle e non fa merge, quindi le foto restano quelle del dispositivo.
- **Razze predefinite bloccate**: non sono modificabili, quindi non si può cambiarne nome o caratteristiche né aggiungerne di nuove al catalogo predefinito. Per farlo servirebbe un campo `assetKey` separato dal nome.

### Funzionalità

- **Covate non modificabili**: si possono solo aggiungere ed eliminare. `ClutchDialog` accetta già un parametro `existing`, ma nessun chiamante lo usa.
- **Calendario "best effort"**: se non c'è un'app calendario o l'utente annulla, non c'è feedback. Non viene salvato un riferimento all'evento creato.
- **Nessuna ricerca/filtro**: la Home ordina soltanto; con molti animali non c'è ricerca per nome, razza o zona.
- **Nessuna vista pedigree completa**: le ascendenze della gallina si scelgono da due menu, ma non c'è un albero genealogico.
- **Solo 8 colori zona**: voluto dalle specifiche; non c'è personalizzazione.
- **Foto**: c'è il ritaglio 4:3 e il viewer a schermo intero (senza zoom), ma niente riordino o rotazione manuale; non ci sono thumbnail separate, quindi Coil decodifica immagini fino a 1200 px anche nelle liste.
- **EXIF**: vengono gestite le rotazioni 90/180/270, non le orientazioni con flip.
- **Ritaglio**: il crop è sempre 4:3 (non scelto dall'utente) e se l'immagine non decodifica resta solo lo spinner, senza messaggio d'errore.

### UI/UX

- **Stato iniziale Home**: parte con lista vuota e può mostrare per un attimo "Il pollaio è vuoto" prima dell'emissione del Flow.
- **Testi hardcoded**: non sono in `strings.xml`; niente localizzazione oltre l'italiano.
- **File UI grandi**: `HomeScreen.kt` (~496 righe), `EditChickenScreen.kt` (~509), `BreedsScreen.kt` (~403) andrebbero spezzati in componenti.
- **Accessibilità**: non è stata fatta una revisione sistematica di contrasto, dimensioni minime e TalkBack.
- **Conteggio "galline"**: la Home usa il femminile anche quando ci sono galli.
- **Tema**: il colore dinamico di Android non è supportato, per mantenere la palette calda.

### Test e strumenti

- **Solo test unitari JVM** su logica pura (nomi, covate, età). Non ci sono test di Room, repository o UI Compose; il flusso di ritaglio è stato verificato manualmente su emulatore.
- **Test su emulatore**: durante lo sviluppo un emulatore headless ha mostrato un ANR della System UI; l'app si avviava e renderizzava correttamente. Non è un problema dell'app, ma va tenuto presente per test automatici.
- **Lint/CI assenti**: nessun workflow o controllo automatico oltre alla build.

---

## 9. Migliorie consigliate (in ordine di priorità)

1. **`exportSchema = true` e test di migrazione** (la 1→2 esiste già): prerequisito per evolvere il modello senza perdere dati.
2. **Pulizia foto orfane** con una strategia di staging (file temporanei promossi solo al salvataggio) o un job WorkManager che confronta i file con i path nel DB.
3. **Foreign key e indici** su `chickens.breedId`, `chickens.zoneId`, `clutches.henId`, `breeds.ancestry*Id`, con `onDelete` coerente; in alternativa, mantenere il repository come unico punto di scrittura e aggiungere test che verifichino l'integrità.
4. **Modifica delle covate** riusando `ClutchDialog(existing = ...)`, con ID già supportato dal modello.
5. **Flag `isMain` per la zona** e chiave asset separata (o nome bloccato) per le razze predefinite.
6. **Ricerca e filtri** in Home (nome, razza, zona, solo ovaiole, solo maschi).
7. **Feedback calendario** con ActivityResult e messaggio se non esiste un'app compatibile.
8. **Thumbnail delle foto** (es. 256 px) per ridurre memoria e lavoro di Coil nelle liste.
9. **Test di repository** con Room in-memory, test di migrazione e test Compose per i flussi principali (creazione gallina, crop, espansione tile, aggiunta covata).
10. **Estrarre le stringhe** in `strings.xml`, revisione accessibilità e supporto a un secondo schermo/screen reader.
11. **Dividere le schermate grandi** in file più piccoli e spostare i componenti comuni in `ui/components`.
12. **Backup completo con foto** (ZIP con database e `filesDir/photos`) e import con validazione, riusando `data/Backup.kt`.
13. **Notifiche** per la fine covata (giorno 21) e promemoria opzionali.
14. **Albero genealogico** delle ascendenze, utile per la selezione.
15. **Propagazione opzionale** delle modifiche razza alle galline, con dialogo "aggiornare anche le galline esistenti?".

---

## 10. Riepilogo rapido per un agente

- La UI è Compose; lo stato arriva dai ViewModel; il dominio sta nel repository.
- Non toccare la configurazione Gradle senza motivo: Kotlin è integrato in AGP 9 e KSP richiede il flag in `gradle.properties`.
- Prima di aggiungere campi, progettare la migrazione del DB.
- Rispettare le regole già centralizzate: nomi automatici, forzatura uova=false per i maschi, pulizia dei riferimenti nelle cancellazioni, gestione file foto.
- Dopo ogni modifica eseguire `:app:assembleDebug` e `:app:testDebugUnitTest`.
