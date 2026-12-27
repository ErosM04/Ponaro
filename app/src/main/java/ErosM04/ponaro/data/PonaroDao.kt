package ErosM04.ponaro.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** Access to Ponaro's Room tables. */
@Dao
interface PonaroDao {

    /** List of all chickens in alphabetical order. */
    @Query("SELECT * FROM chickens ORDER BY name COLLATE NOCASE")
    fun chickens(): Flow<List<Chicken>>

    /** List of all breeds in alphabetical order. */
    @Query("SELECT * FROM breeds ORDER BY name COLLATE NOCASE")
    fun breeds(): Flow<List<Breed>>

    /** List of all zones. */
    @Query("SELECT * FROM zones ORDER BY id")
    fun zones(): Flow<List<Zone>>

    /** List of all clutches, most recent first. */
    @Query("SELECT * FROM clutches ORDER BY startDay DESC")
    fun clutches(): Flow<List<Clutch>>

    /** Observes a chicken by identifier. */
    @Query("SELECT * FROM chickens WHERE id = :id")
    fun chicken(id: Long): Flow<Chicken?>

    /** Returns a chicken by identifier. */
    @Query("SELECT * FROM chickens WHERE id = :id")
    suspend fun chickenOnce(id: Long): Chicken?

    /** Observes the clutches of a hen. */
    @Query("SELECT * FROM clutches WHERE henId = :henId ORDER BY startDay DESC")
    fun clutchesOf(henId: Long): Flow<List<Clutch>>

    /** Returns the clutches of a hen. */
    @Query("SELECT * FROM clutches WHERE henId = :henId ORDER BY startDay DESC")
    suspend fun clutchesOfOnce(henId: Long): List<Clutch>

    /** Returns the names of all chickens. */
    @Query("SELECT name FROM chickens")
    suspend fun allNames(): List<String>

    /** Returns all chickens. */
    @Query("SELECT * FROM chickens")
    suspend fun allChickensOnce(): List<Chicken>

    /** Returns all breeds. */
    @Query("SELECT * FROM breeds")
    suspend fun allBreedsOnce(): List<Breed>

    /** List of all movements, most recent first. */
    @Query("SELECT * FROM movements ORDER BY date DESC, id DESC")
    fun movements(): Flow<List<Movement>>

    /** Returns a movement by identifier. */
    @Query("SELECT * FROM movements WHERE id = :id")
    suspend fun movementOnce(id: Long): Movement?

    /** Inserts a movement and returns its id. */
    @Insert
    suspend fun insertMovement(movement: Movement): Long

    /** Updates an existing movement. */
    @Update
    suspend fun updateMovement(movement: Movement)

    /** Deletes a movement. */
    @Delete
    suspend fun deleteMovement(movement: Movement)

    /** Deletes the movement associated with a chicken, if it exists. */
    @Query("DELETE FROM movements WHERE chickenId = :chickenId")
    suspend fun deleteMovementByChicken(chickenId: Long)

    /** List of feed types already used, case-insensitive. */
    @Query("SELECT name FROM feed_types ORDER BY name COLLATE NOCASE")
    fun feedTypes(): Flow<List<String>>

    /** Saves a feed type ignoring duplicates. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFeedType(feedType: FeedType)

    /** Deletes feed types not referenced by any movement. */
    @Query("DELETE FROM feed_types WHERE NOT EXISTS (SELECT 1 FROM movements WHERE movements.feedType = feed_types.name)")
    suspend fun deleteUnusedFeedTypes()

    /** List of particularities already used for hybrid chickens, case-insensitive. */
    @Query("SELECT name FROM hybrid_traits ORDER BY name COLLATE NOCASE")
    fun hybridTraits(): Flow<List<String>>

    /** Returns all saved hybrid particularities. */
    @Query("SELECT name FROM hybrid_traits")
    suspend fun allHybridTraitsOnce(): List<String>

    /** Saves a hybrid particularity ignoring duplicates. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertHybridTrait(trait: HybridTrait)

    /** Deletes a hybrid particularity that is no longer referenced. */
    @Query("DELETE FROM hybrid_traits WHERE name = :name")
    suspend fun deleteHybridTrait(name: String)

    /** Particularity of chickens using a hybrid breed. */
    @Query(
        "SELECT c.particolarita FROM chickens c JOIN breeds b ON c.breedId = b.id " +
            "WHERE b.isHybrid = 1 AND c.particolarita IS NOT NULL",
    )
    suspend fun hybridChickenParticolarita(): List<String>

    /** Observes global settings. */
    @Query("SELECT * FROM app_settings WHERE id = 1")
    fun settings(): Flow<AppSettings?>

    /** Returns global settings. */
    @Query("SELECT * FROM app_settings WHERE id = 1")
    suspend fun settingsOnce(): AppSettings?

    /** Inserts global settings. */
    @Insert
    suspend fun insertSettings(settings: AppSettings)

    /** Updates global settings. */
    @Update
    suspend fun updateSettings(settings: AppSettings)

    /** Returns the id of the main zone, if it exists. */
    @Query("SELECT id FROM zones WHERE isMain = 1 LIMIT 1")
    suspend fun mainZoneId(): Long?

    /** Returns the id of the first zone by id. */
    @Query("SELECT id FROM zones ORDER BY id LIMIT 1")
    suspend fun firstZoneId(): Long?

    /** Returns the id of the first zone other than the given one. */
    @Query("SELECT id FROM zones WHERE id != :exclude ORDER BY id LIMIT 1")
    suspend fun firstOtherZone(exclude: Long): Long?

    /** Inserts a chicken and returns its id. */
    @Insert
    suspend fun insertChicken(chicken: Chicken): Long

    /** Updates an existing chicken. */
    @Update
    suspend fun updateChicken(chicken: Chicken)

    /** Deletes a chicken by identifier. */
    @Query("DELETE FROM chickens WHERE id = :id")
    suspend fun deleteChicken(id: Long)

    /** Inserts a breed and returns its id. */
    @Insert
    suspend fun insertBreed(breed: Breed): Long

    /** Updates an existing breed. */
    @Update
    suspend fun updateBreed(breed: Breed)

    /** Deletes a breed. */
    @Delete
    suspend fun deleteBreed(breed: Breed)

    /** Inserts a zone and returns its id. */
    @Insert
    suspend fun insertZone(zone: Zone): Long

    /** Updates an existing zone. */
    @Update
    suspend fun updateZone(zone: Zone)

    /** Deletes a zone. */
    @Delete
    suspend fun deleteZone(zone: Zone)

    /** Returns a clutch by identifier. */
    @Query("SELECT * FROM clutches WHERE id = :id")
    suspend fun clutchOnce(id: Long): Clutch?

    /** Counts chickens born from a clutch, excluding one chicken. */
    @Query("SELECT COUNT(*) FROM chickens WHERE originClutchId = :clutchId AND id != :excludeId")
    suspend fun countChicksOfClutch(clutchId: Long, excludeId: Long): Int

    /** Updates the birth date of chickens born from a clutch. */
    @Query("UPDATE chickens SET birthDate = :birthDate WHERE originClutchId = :clutchId")
    suspend fun updateClutchChicksBirthDate(clutchId: Long, birthDate: Long)

    /** Moves a chick's departure date to the new birth date when it would otherwise be earlier. */
    @Query(
        "UPDATE chickens SET deathDate = :birthDate " +
            "WHERE originClutchId = :clutchId AND deathDate IS NOT NULL AND deathDate < :birthDate",
    )
    suspend fun updateClutchChicksDeparture(clutchId: Long, birthDate: Long)

    /** Inserts a clutch and returns its id. */
    @Insert
    suspend fun insertClutch(clutch: Clutch): Long

    /** Updates an existing clutch. */
    @Update
    suspend fun updateClutch(clutch: Clutch)

    /** Deletes a clutch. */
    @Delete
    suspend fun deleteClutch(clutch: Clutch)

    /** Moves chickens from one zone to another. */
    @Query("UPDATE chickens SET zoneId = :newZone WHERE zoneId = :oldZone")
    suspend fun reassignZone(oldZone: Long, newZone: Long)

    /** Clears the breed of chickens using it. */
    @Query("UPDATE chickens SET breedId = NULL WHERE breedId = :breedId")
    suspend fun clearBreed(breedId: Long)

    /** Returns a breed by identifier. */
    @Query("SELECT * FROM breeds WHERE id = :id")
    suspend fun breedOnce(id: Long): Breed?

    /** Returns the chickens of a breed. */
    @Query("SELECT * FROM chickens WHERE breedId = :breedId")
    suspend fun chickensOfBreed(breedId: Long): List<Chicken>

    /** Clears the first ancestry pointing to a breed. */
    @Query("UPDATE breeds SET ancestry1Id = NULL WHERE ancestry1Id = :breedId")
    suspend fun clearAncestry1(breedId: Long)

    /** Clears the second ancestry pointing to a breed. */
    @Query("UPDATE breeds SET ancestry2Id = NULL WHERE ancestry2Id = :breedId")
    suspend fun clearAncestry2(breedId: Long)

    /** Clears the broody hen reference for a chicken. */
    @Query("UPDATE chickens SET broodyHenId = NULL WHERE broodyHenId = :henId")
    suspend fun clearBroodyHen(henId: Long)

    /** Clears the origin clutch reference. */
    @Query("UPDATE chickens SET originClutchId = NULL WHERE originClutchId = :clutchId")
    suspend fun clearOriginClutch(clutchId: Long)

    /** Deletes all clutches of a hen. */
    @Query("DELETE FROM clutches WHERE henId = :henId")
    suspend fun deleteClutchesOf(henId: Long)

    /** Clears references to a hen's clutches. */
    @Query("UPDATE chickens SET originClutchId = NULL WHERE originClutchId IN (SELECT id FROM clutches WHERE henId = :henId)")
    suspend fun clearOriginClutchesOf(henId: Long)
}
