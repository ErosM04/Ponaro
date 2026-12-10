package ErosM04.ponaro.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.ColumnInfo

enum class Sex { MALE, FEMALE }

@Entity(tableName = "zones")
data class Zone(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorIndex: Int = 0,
)

@Entity(tableName = "breeds")
data class Breed(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** Legacy single photo file name, kept for schema compatibility. Use [photos]. */
    val photo: String? = null,
    /** File names inside `filesDir/photos`, in display order. */
    @ColumnInfo(defaultValue = "")
    val photos: List<String> = emptyList(),
    val ovaiola: Boolean? = null,
    val carne: Boolean? = null,
    val ornamentale: Boolean? = null,
    val nana: Boolean? = null,
    val gigante: Boolean? = null,
    val particolarita: String? = null,
    val isHybrid: Boolean = false,
    val ancestry1Id: Long? = null,
    val ancestry2Id: Long? = null,
    /** True for the breeds shipped with the app: image comes from assets and can't be changed. */
    @ColumnInfo(defaultValue = "0")
    val isDefault: Boolean = false,
)

@Entity(tableName = "chickens")
data class Chicken(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val sex: Sex? = null,
    /** Epoch day, null when unknown. */
    val birthDate: Long? = null,
    val addedAt: Long = System.currentTimeMillis(),
    val laysEggs: Boolean = false,
    val breedId: Long? = null,
    val zoneId: Long? = null,
    /** File names inside `filesDir/photos`, in display order. */
    val photos: List<String> = emptyList(),
    val ovaiola: Boolean? = null,
    val carne: Boolean? = null,
    val ornamentale: Boolean? = null,
    val nana: Boolean? = null,
    val gigante: Boolean? = null,
    val particolarita: String? = null,
    val broodyHenId: Long? = null,
    val originClutchId: Long? = null,
    val ancestry1Id: Long? = null,
    val ancestry2Id: Long? = null,
    @ColumnInfo(defaultValue = "")
    val notes: String = "",
    /** True once the chicken has been eaten or sold: it moves to the Forno screen. */
    @ColumnInfo(defaultValue = "0")
    val inOven: Boolean = false,
    /** Epoch day of departure, set together with [inOven]. */
    val deathDate: Long? = null,
)

@Entity(tableName = "clutches")
data class Clutch(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val henId: Long,
    /** Epoch day. */
    val startDay: Long,
    /** Epoch day, null means 21 days from [startDay]. */
    val endDay: Long? = null,
    val eggs: Int? = null,
    val chicks: Int? = null,
)

class Converters {
    @TypeConverter
    fun pathsToString(paths: List<String>?): String? = paths?.joinToString("\n")

    @TypeConverter
    fun stringToPaths(value: String?): List<String> =
        value?.split("\n")?.filter { it.isNotBlank() } ?: emptyList()
}
