package ErosM04.ponaro.data.merge

/** Normalized key used to match zones and breeds by name during a backup merge. */
internal fun mergeNameKey(name: String): String = name.trim().lowercase()

/** Maps row ids from an imported backup database to ids in the current database. */
internal class MergeIdMap {
    private val ids = mutableMapOf<Long, Long>()

    /** Records that the imported row [sourceId] now corresponds to [targetId]. */
    fun link(sourceId: Long, targetId: Long) {
        ids[sourceId] = targetId
    }

    /** Returns the current id for [sourceId], or null when the imported row was not merged. */
    fun resolve(sourceId: Long?): Long? = sourceId?.let { ids[it] }
}

/** Resolves imported ancestry ids and drops a second ancestry that repeats the first. */
internal fun resolveImportedAncestry(
    ancestry1Id: Long?,
    ancestry2Id: Long?,
    ids: MergeIdMap,
): Pair<Long?, Long?> {
    val first = ids.resolve(ancestry1Id)
    val second = ids.resolve(ancestry2Id)?.takeIf { it != first }
    return first to second
}
