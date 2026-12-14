package ErosM04.ponaro.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PonaroDao {

    @Query("SELECT * FROM chickens ORDER BY name COLLATE NOCASE")
    fun chickens(): Flow<List<Chicken>>

    @Query("SELECT * FROM breeds ORDER BY name COLLATE NOCASE")
    fun breeds(): Flow<List<Breed>>

    @Query("SELECT * FROM zones ORDER BY id")
    fun zones(): Flow<List<Zone>>

    @Query("SELECT * FROM clutches ORDER BY startDay DESC")
    fun clutches(): Flow<List<Clutch>>

    @Query("SELECT * FROM chickens WHERE id = :id")
    fun chicken(id: Long): Flow<Chicken?>

    @Query("SELECT * FROM chickens WHERE id = :id")
    suspend fun chickenOnce(id: Long): Chicken?

    @Query("SELECT * FROM clutches WHERE henId = :henId ORDER BY startDay DESC")
    fun clutchesOf(henId: Long): Flow<List<Clutch>>

    @Query("SELECT * FROM clutches WHERE henId = :henId ORDER BY startDay DESC")
    suspend fun clutchesOfOnce(henId: Long): List<Clutch>

    @Query("SELECT name FROM chickens")
    suspend fun allNames(): List<String>

    @Query("SELECT * FROM chickens")
    suspend fun allChickensOnce(): List<Chicken>

    @Query("SELECT * FROM breeds")
    suspend fun allBreedsOnce(): List<Breed>

    @Query("SELECT * FROM app_settings WHERE id = 1")
    fun settings(): Flow<AppSettings?>

    @Query("SELECT * FROM app_settings WHERE id = 1")
    suspend fun settingsOnce(): AppSettings?

    @Insert
    suspend fun insertSettings(settings: AppSettings)

    @Update
    suspend fun updateSettings(settings: AppSettings)

    @Query("SELECT id FROM zones WHERE isMain = 1 LIMIT 1")
    suspend fun mainZoneId(): Long?

    @Query("SELECT id FROM zones ORDER BY id LIMIT 1")
    suspend fun firstZoneId(): Long?

    @Query("SELECT id FROM zones WHERE id != :exclude ORDER BY id LIMIT 1")
    suspend fun firstOtherZone(exclude: Long): Long?

    @Insert
    suspend fun insertChicken(chicken: Chicken): Long

    @Update
    suspend fun updateChicken(chicken: Chicken)

    @Query("DELETE FROM chickens WHERE id = :id")
    suspend fun deleteChicken(id: Long)

    @Insert
    suspend fun insertBreed(breed: Breed): Long

    @Update
    suspend fun updateBreed(breed: Breed)

    @Delete
    suspend fun deleteBreed(breed: Breed)

    @Insert
    suspend fun insertZone(zone: Zone): Long

    @Update
    suspend fun updateZone(zone: Zone)

    @Delete
    suspend fun deleteZone(zone: Zone)

    @Insert
    suspend fun insertClutch(clutch: Clutch): Long

    @Update
    suspend fun updateClutch(clutch: Clutch)

    @Delete
    suspend fun deleteClutch(clutch: Clutch)

    @Query("UPDATE chickens SET zoneId = :newZone WHERE zoneId = :oldZone")
    suspend fun reassignZone(oldZone: Long, newZone: Long)

    @Query("UPDATE chickens SET breedId = NULL WHERE breedId = :breedId")
    suspend fun clearBreed(breedId: Long)

    @Query(
        "UPDATE chickens SET ovaiola = :ovaiola, carne = :carne, ornamentale = :ornamentale, " +
            "nana = :nana, gigante = :gigante, particolarita = :particolarita WHERE breedId = :breedId",
    )
    suspend fun updateBreedTraits(
        breedId: Long,
        ovaiola: Boolean?,
        carne: Boolean?,
        ornamentale: Boolean?,
        nana: Boolean?,
        gigante: Boolean?,
        particolarita: String?,
    )

    @Query("UPDATE breeds SET ancestry1Id = NULL WHERE ancestry1Id = :breedId")
    suspend fun clearAncestry1(breedId: Long)

    @Query("UPDATE breeds SET ancestry2Id = NULL WHERE ancestry2Id = :breedId")
    suspend fun clearAncestry2(breedId: Long)

    @Query("UPDATE chickens SET broodyHenId = NULL WHERE broodyHenId = :henId")
    suspend fun clearBroodyHen(henId: Long)

    @Query("UPDATE chickens SET originClutchId = NULL WHERE originClutchId = :clutchId")
    suspend fun clearOriginClutch(clutchId: Long)

    @Query("DELETE FROM clutches WHERE henId = :henId")
    suspend fun deleteClutchesOf(henId: Long)
}
