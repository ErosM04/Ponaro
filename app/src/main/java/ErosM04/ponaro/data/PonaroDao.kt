package ErosM04.ponaro.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** Accesso alle tabelle Room di Ponaro. */
@Dao
interface PonaroDao {

    /** Elenco di tutte le galline in ordine alfabetico. */
    @Query("SELECT * FROM chickens ORDER BY name COLLATE NOCASE")
    fun chickens(): Flow<List<Chicken>>

    /** Elenco di tutte le razze in ordine alfabetico. */
    @Query("SELECT * FROM breeds ORDER BY name COLLATE NOCASE")
    fun breeds(): Flow<List<Breed>>

    /** Elenco di tutte le zone. */
    @Query("SELECT * FROM zones ORDER BY id")
    fun zones(): Flow<List<Zone>>

    /** Elenco di tutte le covate, dalla più recente. */
    @Query("SELECT * FROM clutches ORDER BY startDay DESC")
    fun clutches(): Flow<List<Clutch>>

    /** Osserva una gallina per identificativo. */
    @Query("SELECT * FROM chickens WHERE id = :id")
    fun chicken(id: Long): Flow<Chicken?>

    /** Restituisce una gallina per identificativo. */
    @Query("SELECT * FROM chickens WHERE id = :id")
    suspend fun chickenOnce(id: Long): Chicken?

    /** Osserva le covate di una gallina. */
    @Query("SELECT * FROM clutches WHERE henId = :henId ORDER BY startDay DESC")
    fun clutchesOf(henId: Long): Flow<List<Clutch>>

    /** Restituisce le covate di una gallina. */
    @Query("SELECT * FROM clutches WHERE henId = :henId ORDER BY startDay DESC")
    suspend fun clutchesOfOnce(henId: Long): List<Clutch>

    /** Restituisce i nomi di tutte le galline. */
    @Query("SELECT name FROM chickens")
    suspend fun allNames(): List<String>

    /** Restituisce tutte le galline. */
    @Query("SELECT * FROM chickens")
    suspend fun allChickensOnce(): List<Chicken>

    /** Restituisce tutte le razze. */
    @Query("SELECT * FROM breeds")
    suspend fun allBreedsOnce(): List<Breed>

    /** Elenco di tutti i movimenti, dal piu recente. */
    @Query("SELECT * FROM movements ORDER BY date DESC, id DESC")
    fun movements(): Flow<List<Movement>>

    /** Restituisce un movimento per identificativo. */
    @Query("SELECT * FROM movements WHERE id = :id")
    suspend fun movementOnce(id: Long): Movement?

    /** Inserisce un movimento e ne restituisce l'id. */
    @Insert
    suspend fun insertMovement(movement: Movement): Long

    /** Aggiorna un movimento esistente. */
    @Update
    suspend fun updateMovement(movement: Movement)

    /** Elimina un movimento. */
    @Delete
    suspend fun deleteMovement(movement: Movement)

    /** Elimina il movimento associato a una gallina, se esiste. */
    @Query("DELETE FROM movements WHERE chickenId = :chickenId")
    suspend fun deleteMovementByChicken(chickenId: Long)

    /** Elenco dei tipi di mangime gia usati, senza distinzione maiuscole. */
    @Query("SELECT name FROM feed_types ORDER BY name COLLATE NOCASE")
    fun feedTypes(): Flow<List<String>>

    /** Salva un tipo di mangime ignorando i duplicati. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFeedType(feedType: FeedType)

    /** Elimina i tipi di mangime non referenziati da nessun movimento. */
    @Query("DELETE FROM feed_types WHERE NOT EXISTS (SELECT 1 FROM movements WHERE movements.feedType = feed_types.name)")
    suspend fun deleteUnusedFeedTypes()

    /** Elenco delle particolarita gia usate per galline ibride, senza distinzione maiuscole. */
    @Query("SELECT name FROM hybrid_traits ORDER BY name COLLATE NOCASE")
    fun hybridTraits(): Flow<List<String>>

    /** Restituisce tutte le particolarita ibride salvate. */
    @Query("SELECT name FROM hybrid_traits")
    suspend fun allHybridTraitsOnce(): List<String>

    /** Salva una particolarita ibrida ignorando i duplicati. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertHybridTrait(trait: HybridTrait)

    /** Elimina una particolarita ibrida non piu referenziata. */
    @Query("DELETE FROM hybrid_traits WHERE name = :name")
    suspend fun deleteHybridTrait(name: String)

    /** Particolarita delle galline che usano una razza ibrida. */
    @Query(
        "SELECT c.particolarita FROM chickens c JOIN breeds b ON c.breedId = b.id " +
            "WHERE b.isHybrid = 1 AND c.particolarita IS NOT NULL",
    )
    suspend fun hybridChickenParticolarita(): List<String>

    /** Osserva le impostazioni globali. */
    @Query("SELECT * FROM app_settings WHERE id = 1")
    fun settings(): Flow<AppSettings?>

    /** Restituisce le impostazioni globali. */
    @Query("SELECT * FROM app_settings WHERE id = 1")
    suspend fun settingsOnce(): AppSettings?

    /** Inserisce le impostazioni globali. */
    @Insert
    suspend fun insertSettings(settings: AppSettings)

    /** Aggiorna le impostazioni globali. */
    @Update
    suspend fun updateSettings(settings: AppSettings)

    /** Restituisce l'id della zona principale, se esiste. */
    @Query("SELECT id FROM zones WHERE isMain = 1 LIMIT 1")
    suspend fun mainZoneId(): Long?

    /** Restituisce l'id della prima zona per id. */
    @Query("SELECT id FROM zones ORDER BY id LIMIT 1")
    suspend fun firstZoneId(): Long?

    /** Restituisce l'id della prima zona diversa da quella indicata. */
    @Query("SELECT id FROM zones WHERE id != :exclude ORDER BY id LIMIT 1")
    suspend fun firstOtherZone(exclude: Long): Long?

    /** Inserisce una gallina e ne restituisce l'id. */
    @Insert
    suspend fun insertChicken(chicken: Chicken): Long

    /** Aggiorna una gallina esistente. */
    @Update
    suspend fun updateChicken(chicken: Chicken)

    /** Elimina una gallina per identificativo. */
    @Query("DELETE FROM chickens WHERE id = :id")
    suspend fun deleteChicken(id: Long)

    /** Inserisce una razza e ne restituisce l'id. */
    @Insert
    suspend fun insertBreed(breed: Breed): Long

    /** Aggiorna una razza esistente. */
    @Update
    suspend fun updateBreed(breed: Breed)

    /** Elimina una razza. */
    @Delete
    suspend fun deleteBreed(breed: Breed)

    /** Inserisce una zona e ne restituisce l'id. */
    @Insert
    suspend fun insertZone(zone: Zone): Long

    /** Aggiorna una zona esistente. */
    @Update
    suspend fun updateZone(zone: Zone)

    /** Elimina una zona. */
    @Delete
    suspend fun deleteZone(zone: Zone)

    /** Inserisce una covata e ne restituisce l'id. */
    @Insert
    suspend fun insertClutch(clutch: Clutch): Long

    /** Aggiorna una covata esistente. */
    @Update
    suspend fun updateClutch(clutch: Clutch)

    /** Elimina una covata. */
    @Delete
    suspend fun deleteClutch(clutch: Clutch)

    /** Sposta le galline da una zona a un'altra. */
    @Query("UPDATE chickens SET zoneId = :newZone WHERE zoneId = :oldZone")
    suspend fun reassignZone(oldZone: Long, newZone: Long)

    /** Azzera la razza delle galline che la usano. */
    @Query("UPDATE chickens SET breedId = NULL WHERE breedId = :breedId")
    suspend fun clearBreed(breedId: Long)

    /** Restituisce una razza per identificativo. */
    @Query("SELECT * FROM breeds WHERE id = :id")
    suspend fun breedOnce(id: Long): Breed?

    /** Restituisce le galline di una razza. */
    @Query("SELECT * FROM chickens WHERE breedId = :breedId")
    suspend fun chickensOfBreed(breedId: Long): List<Chicken>

    /** Azzera il primo antenato che punta a una razza. */
    @Query("UPDATE breeds SET ancestry1Id = NULL WHERE ancestry1Id = :breedId")
    suspend fun clearAncestry1(breedId: Long)

    /** Azzera il secondo antenato che punta a una razza. */
    @Query("UPDATE breeds SET ancestry2Id = NULL WHERE ancestry2Id = :breedId")
    suspend fun clearAncestry2(breedId: Long)

    /** Azzera il riferimento alla chioccia per una gallina. */
    @Query("UPDATE chickens SET broodyHenId = NULL WHERE broodyHenId = :henId")
    suspend fun clearBroodyHen(henId: Long)

    /** Azzera il riferimento alla covata di origine. */
    @Query("UPDATE chickens SET originClutchId = NULL WHERE originClutchId = :clutchId")
    suspend fun clearOriginClutch(clutchId: Long)

    /** Elimina tutte le covate di una gallina. */
    @Query("DELETE FROM clutches WHERE henId = :henId")
    suspend fun deleteClutchesOf(henId: Long)

    /** Azzera i riferimenti alle covate di una gallina. */
    @Query("UPDATE chickens SET originClutchId = NULL WHERE originClutchId IN (SELECT id FROM clutches WHERE henId = :henId)")
    suspend fun clearOriginClutchesOf(henId: Long)
}
