# Immagini delle razze predefinite

Ogni razza predefinita ha una cartella dedicata dentro `app/src/main/assets/breeds/`.

## Nome della cartella

- È il nome della razza con gli spazi sostituiti da `_`.
- Esempi: `Padovana/`, `Andalusa_blu/`, `New_Hampshire/`, `Amrocks/`.
- Non usare prefissi numerici o suffissi nel nome della cartella.

## Immagini dentro la cartella

- Da 1 a 3 immagini per razza.
- Il nome del file è un numero progressivo, un underscore e il nome della razza:
  - `1_Serama.jpg`
  - `2_Serama.jpg`
  - `3_Serama.jpg`
- Formati supportati: `jpg`, `jpeg`, `png`, `webp`. Il formato consigliato è `jpg`.
- Le immagini vengono ordinate per numero: la prima (`1_...`) è quella usata come icona della razza; tutte vengono mostrate nella tile espansa.
- Se la cartella o le immagini mancano, l'app mostra l'emoji di fallback.

## Note

- Queste immagini sono interne all'app e non sono modificabili dall'utente.
- Le razze aggiunte dall'utente usano fino a 3 foto scelte nell'app (galleria, ritaglio e compressione).
