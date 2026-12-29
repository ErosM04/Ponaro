# Ponaro

Android app per tenere traccia delle galline del tuo pollaio, con nomi, foto, date, caratteristiche, razze e note. Di più in [funzionalità](#funzionalità).

<p align="center">
    <img src="readme_images/ponaro.png" width=300>
</p>


App Android in Kotlin + Jetpack Compose, architettura MVVM con Room.


## Indice
1. 🐓[Funzionalità](#funzionalità)
2. 📥[Installare l'app](#installare-lapp)
3. 🚧[Problemi e feature aggiuntive](#problemi-e-feature-aggiuntive)
4. 🏗️[Build](#build)


## 🐓Funzionalità
Le funzioni principali fornite dall'applicazione sono:

- 🐔Gestione di **galline** e **galli** con 0-3 foto (galleria o fotocamera, ritagliabili e compresse in memoria interna), nome automatico, sesso, nascita, uova, razza, zona, ascendenza, ...

- 📝**Note** libere per ogni pollo e **foto ingrandibili** a schermo intero.

- 📈Lista **Movimenti** con nome, prezzo, quantità e categoria (Uova, Mangime, Carne, ...) e resoconti annuali, con export in `.csv`.

- 🐓**Razze customizzabili** con caratteristiche predefinite (ovaiola, da carne, ornamentale, nana, gigante, particolarità), fino a 3 foto e razza ibrida con ascendenze scelte sulla gallina. Vi è un elenco pre-esistente di razze predefinite (con immagini da `app/src/main/assets/breeds/<Nome_razza>/`) non modificabili dall'utente.

- ♨️Schermata **Forno** per galline mangiate o vendute, con data di dipartita e possibilità di riportarle in vita.

- 📤**Backup** completo (database e foto) esportabile e importabile dalle Impostazioni.

- ⫶☰ Disposizione a elenco o a griglia a 2 colonne, ordinamento e verso configurabili dalle Impostazioni.

- 🗺️**Zone** del pollaio con 8 colori fissi; `"Zona principale"` predefinita.

- 🐣**Covate** raggruppate per gallina covatrice o incubatrice, durata 21 giorni o date personalizzate, nome derivato da covatrice e mese, funzionalità di sincronizzazione con calendario📆 e trend📈 dei periodi di covata.

Potete trovare più informazioni in [ARCHITECTURE](ARCHITECTURE.md).

Esempi di schermata Home:
<p align="center">
    <img src="readme_images/home_dark_theme.jpg" width=200>
    <img src="readme_images/home_light_theme.jpg" width=200>
</p>

Esempi di schermata Conti:
<p align="center">
    <img src="readme_images/conti_dark_theme.jpg" width=200>
    <img src="readme_images/conti_light_theme.jpg" width=200>
</p>

## 📥Installare l'app
Per scaricare l'app aprire l'ultimo **release** (in questa pagina) e scaricare `Ponaro.apk`. Il release è anche raggiungibile al link:
https://github.com/ErosM04/Ponaro/releases/latest

Oppure nei file del proggetto andare nella cartella `apk_release` e scaricare il file `Ponaro.apk`.

Una volta scaricato cliccare sul file per installarlo. Android potrebbe informare che l'app non è sicura perché non scaricata dal Play Store, selezionare **"Installa comunque"**.

> [!NOTE]
Potrebbe essere necessario sospendere temporaneamente le funzioni di ispezione del **Play Store**. Nel Play Store selezionare l'icona del profilo e aprire il menù **Play Protect**, da lì aprire l'icona delle Impostazioni⚙️ e disattivare temporaneamente l'opzione `Scansiona app con Play Protect`.


## 🚧Problemi e feature aggiuntive
Se riscontrate problemi con l'app o volete richiedere features aggiuntive aprite un [**Issue**](https://github.com/ErosM04/Ponaro/issues) su GitHub.


## 🏗️Build
Per chi fosse interessato a modificare il progetto, le istruzioni di build sono le seguenti, maggiori informazioni in [ARCHITECTURE](ARCHITECTURE.md).

Per buildare l'app aprire il progetto in Android Studio oppure usare:

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

Serve un JDK 17+ completo (con `jlink`). Il progetto usa AGP 9 con Kotlin integrato e KSP per Room.

Le immagini delle razze predefinite vanno in `app/src/main/assets/breeds/<Nome_razza>/`, ordinate per prefisso numerico (es. `Serama/1_Serama.jpg`, `Serama/2_Serama.jpg`). Sono supportati jpg, jpeg, png e webp.