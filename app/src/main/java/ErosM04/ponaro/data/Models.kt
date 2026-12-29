package ErosM04.ponaro.data

import androidx.annotation.StringRes
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.ColumnInfo
import ErosM04.ponaro.R

/** Sex of a chicken. */
enum class Sex { MALE, FEMALE }

/** Editor input limits. Existing database values are not truncated by the editors. */
const val CHICKEN_NAME_MAX_CHARS = 50
const val CHICKEN_NOTES_MAX_CHARS = 500
const val PARTICOLARITA_MAX_CHARS = 80
const val BREED_NAME_MAX_CHARS = 50
const val MOVEMENT_NAME_MAX_CHARS = 50

/** Suffix added to custom breeds that collided with a default breed. */
internal const val CUSTOM_BREED_SUFFIX = " custom"

/** Renames a colliding custom breed, trimming the end to respect the limit. */
internal fun customCollisionBreedName(name: String): String =
    breedNameWithSuffix(name, CUSTOM_BREED_SUFFIX)

/** Appends [suffix] to the name, trimming from the end to stay within [BREED_NAME_MAX_CHARS]. */
internal fun breedNameWithSuffix(name: String, suffix: String): String =
    name.take((BREED_NAME_MAX_CHARS - suffix.length).coerceAtLeast(0)) + suffix

/** Returns true when a clutch has no chick slots left for the chickens already associated with it. */
internal fun clutchIsFull(chicks: Int?, associatedChickens: Int): Boolean =
    chicks != null && associatedChickens >= chicks

/** Returns the chickens whose departure date is earlier than [birthDay]. */
internal fun chickensWithDepartureBefore(chickens: List<Chicken>, birthDay: Long): List<Chicken> =
    chickens.filter { it.deathDate != null && it.deathDate < birthDay }

/** UI-only sentinel for choosing the incubator where a broody hen is expected; never stored in the DB. */
const val INCUBATOR_HEN_ID = -1L

/** Returns the photos kept when moving to the oven: at least the main one and at most all of them. */
internal fun ovenKeptPhotos(photos: List<String>, keepCount: Int): List<String> =
    photos.take(keepCount.coerceIn(1, photos.size.coerceAtLeast(1)))

/** Returns the increased chick count when adding a chicken to a full clutch, or null when no increase is needed. */
internal fun clutchChicksAfterAdding(clutch: Clutch, otherChicks: Int): Int? =
    if (clutchIsFull(clutch.chicks, otherChicks)) clutch.chicks?.plus(1) else null

/** Zone where chickens live. */
@Entity(tableName = "zones")
data class Zone(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorIndex: Int = 0,
    /** The main zone can't be deleted, even if renamed. */
    @ColumnInfo(defaultValue = "0")
    val isMain: Boolean = false,
    /** Pinned zones are listed before the others; [pinOrder] keeps the order they were pinned in. */
    @ColumnInfo(defaultValue = "0")
    val pinned: Boolean = false,
    @ColumnInfo(defaultValue = "0")
    val pinOrder: Long = 0,
)

/** Chicken breed with traits and photos. */
@Entity(
    tableName = "breeds",
    foreignKeys = [
        ForeignKey(
            entity = Breed::class,
            parentColumns = ["id"],
            childColumns = ["ancestry1Id"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = Breed::class,
            parentColumns = ["id"],
            childColumns = ["ancestry2Id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("ancestry1Id"), Index("ancestry2Id")],
)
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

/** Chicken registered in the app. */
@Entity(
    tableName = "chickens",
    foreignKeys = [
        ForeignKey(
            entity = Breed::class,
            parentColumns = ["id"],
            childColumns = ["breedId"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = Zone::class,
            parentColumns = ["id"],
            childColumns = ["zoneId"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = Clutch::class,
            parentColumns = ["id"],
            childColumns = ["originClutchId"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = Chicken::class,
            parentColumns = ["id"],
            childColumns = ["broodyHenId"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = Breed::class,
            parentColumns = ["id"],
            childColumns = ["ancestry1Id"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = Breed::class,
            parentColumns = ["id"],
            childColumns = ["ancestry2Id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index("breedId"),
        Index("zoneId"),
        Index("originClutchId"),
        Index("broodyHenId"),
        Index("ancestry1Id"),
        Index("ancestry2Id"),
    ],
)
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
    /** True when the broody hen is the incubator instead of a chicken. */
    @ColumnInfo(defaultValue = "0")
    val broodyIsIncubator: Boolean = false,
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

/** Clutch of a hen; [henId] is null when the clutch is in the incubator. */
@Entity(
    tableName = "clutches",
    foreignKeys = [
        ForeignKey(
            entity = Chicken::class,
            parentColumns = ["id"],
            childColumns = ["henId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("henId")],
)
data class Clutch(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** Broody hen identifier, or null when the clutch is in the incubator. */
    val henId: Long? = null,
    /** Epoch day. */
    val startDay: Long,
    /** Epoch day, null means 21 days from [startDay]. */
    val endDay: Long? = null,
    val eggs: Int? = null,
    val chicks: Int? = null,
)

/** Category of an economic movement. */
enum class MovementCategory(@StringRes val labelRes: Int) {
    EGGS(R.string.conti_category_eggs),
    FEED(R.string.conti_category_feed),
    MEAT(R.string.conti_category_meat),
    CHICKEN(R.string.conti_category_chicken),
    OTHER(R.string.conti_category_other),
}

/** Economic income or expense recorded in the Conti screen. */
@Entity(
    tableName = "movements",
    foreignKeys = [
        ForeignKey(
            entity = Chicken::class,
            parentColumns = ["id"],
            childColumns = ["chickenId"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = FeedType::class,
            parentColumns = ["name"],
            childColumns = ["feedType"],
            onDelete = ForeignKey.NO_ACTION,
        ),
    ],
    indices = [Index(value = ["chickenId"], unique = true), Index(value = ["feedType"])],
)
data class Movement(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: MovementCategory,
    val name: String,
    val quantity: Double = 1.0,
    /** True when [quantity] is expressed in kilograms instead of pieces. */
    val isKg: Boolean = false,
    /** Positive for income, negative for expense, zero for a neutral movement. */
    val amountCents: Long = 0,
    /** Epoch day. */
    val date: Long = 0,
    /** Chicken in the oven associated with this movement (Meat/Chicken); the unique index limits it to one movement. */
    val chickenId: Long? = null,
    /** Lowercase feed type key (Feed only), appended to [name] for the title; null when absent. */
    val feedType: String? = null,
)

/** Feed type already entered, stored in lowercase for case-insensitive comparison. */
@Entity(tableName = "feed_types")
data class FeedType(
    @PrimaryKey val name: String,
)

/** Particularity already used for a hybrid chicken, stored in lowercase for case-insensitive comparison. */
@Entity(tableName = "hybrid_traits")
data class HybridTrait(
    @PrimaryKey val name: String,
)

/** Global settings stored in the database. */
@Entity(tableName = "app_settings")
data class AppSettings(
    @PrimaryKey val id: Int = 1,
    /** Creates and uses smaller copies of the photos; stored in the DB so backups keep it. */
    @ColumnInfo(defaultValue = "0")
    val fastMode: Boolean = false,
)

/** Pinned zones first, in the order they were pinned; the others keep the order they already have. */
fun <T> pinnedZonesFirst(zoneOf: (T) -> Zone?): Comparator<T> =
    compareBy({ zoneOf(it)?.pinned != true }, { zoneOf(it)?.pinOrder ?: 0L })

/** Room converters for photo path lists. */
class Converters {
    /** Converts a list of paths into a newline-separated string. */
    @TypeConverter
    fun pathsToString(paths: List<String>?): String? = paths?.joinToString("\n")

    /** Converts a newline-separated string into a list of paths. */
    @TypeConverter
    fun stringToPaths(value: String?): List<String> =
        value?.split("\n")?.filter { it.isNotBlank() } ?: emptyList()
}
