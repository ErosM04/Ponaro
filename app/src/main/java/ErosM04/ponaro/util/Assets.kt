package ErosM04.ponaro.util

/** Nome del file immagine nelle assets per una razza predefinita: "New Hampshire" -> "New_Hampshire.png". */
fun breedAssetFile(name: String): String = name.trim().replace(" ", "_") + ".png"
