# Ponaro

Tieni traccia delle galline del tuo pollaio, con foto, date, caratteristiche e note.

App Android in Kotlin + Jetpack Compose, architettura MVVM con Room.

## Funzioni

- Galline e galli con 0-3 foto (galleria o fotocamera, ritagliabili e compresse in memoria interna), nome automatico, sesso, nascita, uova, razza, zona, ascendenza.
- Razze con caratteristiche predefinite (ovaiola, da carne, ornamentale, nana, particolarità), foto e razza ibrida con ascendenze scelte sulla gallina.
- Razze predefinite con immagine da `app/src/main/assets/breeds/` (non modificabile dall'utente) e razze utente con foto propria.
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

Le immagini delle razze predefinite vanno in `app/src/main/assets/breeds/` con nome `Nome_razza.png` (es. `Padovana.png`, `Andalusa_blu.png`).
