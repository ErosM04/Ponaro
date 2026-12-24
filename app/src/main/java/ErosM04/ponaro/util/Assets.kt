package ErosM04.ponaro.util

import android.content.Context

/** Folder under assets/breeds for a default breed: "New Hampshire" -> "New_Hampshire". */
fun breedAssetFolder(name: String): String = name.trim().replace(" ", "_")

/**
 * Image paths of a default breed from `assets/breeds/<Name>/`, sorted by the numeric prefix
 * (`1_Name.jpg`, `2_Name.jpg`, ...). Falls back to the legacy single file `<Name>.png`.
 */
fun defaultBreedAssetPaths(context: Context, name: String): List<String> {
    val folder = breedAssetFolder(name)
    val dir = "breeds/$folder"
    val files = runCatching { context.assets.list(dir)?.toList().orEmpty() }.getOrDefault(emptyList())
    if (files.isNotEmpty()) {
        return files
            .filter { it.substringAfterLast('.', "").lowercase() in setOf("jpg", "jpeg", "png", "webp") }
            .sorted()
            .map { "$dir/$it" }
    }
    return listOf("breeds/$folder.png").filter { path ->
        runCatching { context.assets.open(path).close(); true }.getOrDefault(false)
    }
}
