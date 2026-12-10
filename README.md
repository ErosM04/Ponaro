# Ponaro

Tieni traccia delle galline del tuo pollaio, con foto, date, caratteristiche e note.

App Android in Kotlin + Jetpack Compose, architettura MVVM con Room.

## Funzioni

- Galline e galli con 0-3 foto (galleria o fotocamera, ritagliabili e compresse in memoria interna), nome automatico, sesso, nascita, uova, razza, zona, ascendenza.
- Razze con caratteristiche predefinite (ovaiola, da carne, ornamentale, nana, particolarità), fino a 3 foto e razza ibrida con ascendenze scelte sulla gallina.
- Razze predefinite con immagini da `app/src/main/assets/breeds/<Nome_razza>/` (non modificabili dall'utente) e razze utente con foto propria.
- Note libere per ogni gallina e foto ingrandibili a schermo intero.
- Backup completo (database e foto) esportabile e importabile dalle Impostazioni.
- Schermata Forno per galline mangiate o vendute, con data di dipartita e possibilità di riportarle in vita.
- Ordinamento, verso e disposizione (elenco/griglia) predefiniti configurabili dalle Impostazioni.
- Zone del pollaio con 8 colori fissi; "Zona principale" predefinita.
- Covate raggruppate per covatrice (gruppi comprimibili), durata 21 giorni o date personalizzate, nome derivato da covatrice e mese, aggiunta al calendario.
- Home con ordinamento reversibile, tile compatte espandibili, vista a elenco o a griglia 2 colonne, badge età con torta.
- Navigazione flottante e tema Material 3 caldo (arancio/marrone), chiaro e scuro.
- Impostazioni con scelta del tema: dispositivo (predefinito), chiaro o scuro.

## Build

Aprire il progetto in Android Studio oppure:

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

Serve un JDK 17+ completo (con `jlink`). Il progetto usa AGP 9 con Kotlin integrato e KSP per Room.

Le immagini delle razze predefinite vanno in `app/src/main/assets/breeds/<Nome_razza>/`, ordinate per prefisso numerico (es. `Serama/1_Serama.jpg`, `Serama/2_Serama.jpg`). Sono supportati jpg, jpeg, png e webp.
