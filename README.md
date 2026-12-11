# Ponaro

Android app per tenere traccia delle galline del tuo pollaio, con nomi, foto, date, caratteristiche, razze e note. Di più in [funzionalità](#funzionalità).

<p align="center">
    <img src="readme_images/ponaro.png" width=300>
</p>


App Android in Kotlin + Jetpack Compose, architettura MVVM con Room.


## Index
1. [Funzionalità](#funzionalità)
2. [Installare l'app](#installare-lapp)
3. [Problemi e feature aggiuntive](#problemi-e-feature-aggiuntive)
4. [Build](#build)


## Funzionalità
Le funzioni principali fornite dall'applicazione sono:

- Gestione di **galline** e **galli** con 0-3 foto (galleria o fotocamera, ritagliabili e compresse in memoria interna), nome automatico, sesso, nascita, uova, razza, zona, ascendenza, ...

- **Note** libere per ogni gallina e **foto ingrandibili** a schermo intero.

- **Razze customizzabili** con caratteristiche predefinite (ovaiola, da carne, ornamentale, nana, gigante, particolarità), fino a 3 foto e razza ibrida con ascendenze scelte sulla gallina. Vi è un elenco pre-esistente di razze predefinite con immagini da `app/src/main/assets/breeds/<Nome_razza>/` (non modificabili dall'utente).

- **Backup** completo (database e foto) esportabile e importabile dalle Impostazioni.

- Schermata **Forno** per galline mangiate o vendute, con data di dipartita e possibilità di riportarle in vita.

- Vista a elenco o a griglia a2 colonne, ordinamento, verso e disposizione (elenco/griglia) configurabili dalle Impostazioni.

- **Zone** del pollaio con 8 colori fissi; `"Zona principale"` predefinita.

- **Covate** raggruppate per covatrice (gruppi comprimibili), durata 21 giorni o date personalizzate, nome derivato da covatrice e mese, funzionalità di sincronizzazione con calendario.


## Installare l'app
Per scaricare l'app aprire l'ultimo **release** e scaricare `Ponaro.apk`. Il release è anche raggiungibile al link: https://github.com/ErosM04/Ponaro/releases/latest

Oppure nei file del proggetto andare nella cartella `apk_release` e scaricare il file `Ponaro.apk`.

Una volta scaricato cliccare sul file per installarlo. Android potrebbe informare che l'app non è sicura perché scaricata non dal Play Store, selezionare "Installa comunque".


## Problemi e feature aggiuntive
Se riscontrate problemi con l'app o volete richiedere feature aggiuntive aprite un **Issue** su GitHub.


## Build
Per chi è interssato a modificare il proggeto le istruzioni di build sono le seguenti, maggiori informazioni in [ARCHITECTURE](ARCHITECTURE.md).

Per buildare aprire il progetto in Android Studio oppure:

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

Serve un JDK 17+ completo (con `jlink`). Il progetto usa AGP 9 con Kotlin integrato e KSP per Room.

Le immagini delle razze predefinite vanno in `app/src/main/assets/breeds/<Nome_razza>/`, ordinate per prefisso numerico (es. `Serama/1_Serama.jpg`, `Serama/2_Serama.jpg`). Sono supportati jpg, jpeg, png e webp.
