package ErosM04.ponaro.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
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

    @Query("SELECT id FROM zones WHERE name = 'Zona principale' LIMIT 1")
    suspend fun mainZoneId(): Long?

    @Query("SELECT id FROM zones ORDER BY id LIMIT 1")
    suspend fun firstZoneId(): Long?

    @Query("SELECT id FROM zones WHERE id != :exclude ORDER BY id LIMIT 1")
    suspend fun firstOtherZone(exclude: Long): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChicken(chicken: Chicken): Long

    @Query("DELETE FROM chickens WHERE id = :id")
    suspend fun deleteChicken(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBreed(breed: Breed): Long

    @Delete
    suspend fun deleteBreed(breed: Breed)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertZone(zone: Zone): Long

    @Delete
    suspend fun deleteZone(zone: Zone)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClutch(clutch: Clutch): Long

    @Delete
    suspend fun deleteClutch(clutch: Clutch)

    @Query("UPDATE chickens SET zoneId = :newZone WHERE zoneId = :oldZone")
    suspend fun reassignZone(oldZone: Long, newZone: Long)

    @Query("UPDATE chickens SET breedId = NULL WHERE breedId = :breedId")
    suspend fun clearBreed(breedId: Long)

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
