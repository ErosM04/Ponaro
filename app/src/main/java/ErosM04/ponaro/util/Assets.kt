package ErosM04.ponaro.util

import android.content.Context

/** Folder under assets/breeds for a default breed: "New Hampshire" -> "New_Hampshire". */
fun breedAssetFolder(name: String): String = name.trim().replace(" ", "_")

/**
 * Image paths of a default breed, sorted by the numeric prefix. Supports both
 * `assets/breeds/Serama/1_Serama.jpg` and the legacy single-file `assets/breeds/Serama.png`.
 */
fun defaultBreedAssetPaths(context: Context, name: String): List<String> {
    val folder = breedAssetFolder(name)
    val candidates = listOf("breeds/$folder", "breeds/1_$folder")
    val dir = candidates.firstOrNull { candidate ->
        runCatching { context.assets.list(candidate)?.isNotEmpty() == true }.getOrDefault(false)
    }
    if (dir != null) {
        val files = runCatching { context.assets.list(dir)?.toList().orEmpty() }.getOrDefault(emptyList())
        return files
            .filter { it.substringAfterLast('.', "").lowercase() in setOf("jpg", "jpeg", "png", "webp") }
            .sorted()
            .map { "$dir/$it" }
    }
    return listOf("breeds/$folder.png").filter { path ->
        runCatching { context.assets.open(path).close(); true }.getOrDefault(false)
    }
}
