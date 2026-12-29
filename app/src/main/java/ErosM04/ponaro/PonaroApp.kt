package ErosM04.ponaro

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.edit
import ErosM04.ponaro.data.AppDefaults
import ErosM04.ponaro.data.ClutchDefaults
import ErosM04.ponaro.data.ClutchSortBy
import ErosM04.ponaro.data.DefaultTarget
import ErosM04.ponaro.data.MovementDefaults
import ErosM04.ponaro.data.MovementSortBy
import ErosM04.ponaro.data.OvenAppDefaults
import ErosM04.ponaro.data.PhotoSaveFolder
import ErosM04.ponaro.data.PonaroDatabase
import ErosM04.ponaro.data.PonaroRepository
import ErosM04.ponaro.data.PhotoStore
import ErosM04.ponaro.data.SortBy
import ErosM04.ponaro.ui.theme.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject

/** Application class that initializes the database, repository and settings. */
class PonaroApp : Application() {
    lateinit var database: PonaroDatabase
        private set

    lateinit var repository: PonaroRepository
        private set

    lateinit var theme: MutableStateFlow<ThemeMode>
        private set

    lateinit var homeDefaults: StateFlow<AppDefaults>
        private set

    lateinit var ovenDefaults: StateFlow<AppDefaults>
        private set

    lateinit var contiDefaults: StateFlow<MovementDefaults>
        private set

    lateinit var clutchesDefaults: StateFlow<ClutchDefaults>
        private set

    lateinit var photoSaveFolder: StateFlow<PhotoSaveFolder>
        private set
    private val _homeDefaults = MutableStateFlow(AppDefaults())
    private val _ovenDefaults = MutableStateFlow(OvenAppDefaults)
    private val _contiDefaults = MutableStateFlow(MovementDefaults())
    private val _clutchesDefaults = MutableStateFlow(ClutchDefaults())
    private val _photoSaveFolder = MutableStateFlow(PhotoSaveFolder())

    private val prefs by lazy { getSharedPreferences("ponaro_settings", Context.MODE_PRIVATE) }
    private val cleanupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Initializes theme, default settings, repository and photo cleanup. */
    override fun onCreate() {
        super.onCreate()
        theme = MutableStateFlow(
            runCatching { ThemeMode.valueOf(prefs.getString("theme", null) ?: ThemeMode.SYSTEM.name) }
                .getOrDefault(ThemeMode.SYSTEM),
        )
        _homeDefaults.value = AppDefaults(
            sortBy = readSort("sortBy", SortBy.NAME),
            ascending = prefs.getBoolean("ascending", true),
            grid = prefs.getBoolean("grid", true),
        )
        _ovenDefaults.value = OvenAppDefaults.copy(
            sortBy = readSort("sortByOven", OvenAppDefaults.sortBy),
            ascending = prefs.getBoolean("ascendingOven", OvenAppDefaults.ascending),
            grid = prefs.getBoolean("gridOven", OvenAppDefaults.grid),
        )
        _contiDefaults.value = MovementDefaults(
            sortBy = runCatching {
                MovementSortBy.valueOf(prefs.getString("sortByConti", null) ?: MovementSortBy.DATE.name)
            }.getOrDefault(MovementSortBy.DATE),
            ascending = prefs.getBoolean("ascendingConti", false),
        )
        _clutchesDefaults.value = ClutchDefaults(
            sortBy = runCatching {
                ClutchSortBy.valueOf(prefs.getString("sortByClutches", null) ?: ClutchSortBy.LAST_START.name)
            }.getOrDefault(ClutchSortBy.LAST_START),
            ascending = prefs.getBoolean("ascendingClutches", false),
        )
        homeDefaults = _homeDefaults.asStateFlow()
        ovenDefaults = _ovenDefaults.asStateFlow()
        contiDefaults = _contiDefaults.asStateFlow()
        clutchesDefaults = _clutchesDefaults.asStateFlow()
        val folderUri = prefs.getString("photoSaveFolderUri", null)
        _photoSaveFolder.value = PhotoSaveFolder(
            treeUri = folderUri,
            displayName = if (folderUri == null) null else prefs.getString("photoSaveFolderName", null),
        )
        photoSaveFolder = _photoSaveFolder.asStateFlow()
        repository = PonaroRepository(PonaroDatabase.build(this).also { database = it })
        // shortcut: startup sweep only, new orphans wait for the next launch.
        cleanupScope.launch {
            runCatching {
                val names = repository.referencedPhotoNames()
                PhotoStore.deleteOrphans(this@PonaroApp, names)
                if (repository.fastModeEnabled()) {
                    PhotoStore.createThumbnails(this@PonaroApp, names)
                } else {
                    PhotoStore.deleteAllThumbnails(this@PonaroApp)
                }
            }
        }
    }

    /** Saves and applies the chosen theme. */
    fun setTheme(mode: ThemeMode) {
        theme.value = mode
        prefs.edit { putString("theme", mode.name) }
    }

    /** Saves the default sort criterion for the given screen. */
    fun setDefaultSort(target: DefaultTarget, value: SortBy) {
        if (target == DefaultTarget.HOME) _homeDefaults.value = _homeDefaults.value.copy(sortBy = value)
        else _ovenDefaults.value = _ovenDefaults.value.copy(sortBy = value)
        prefs.edit { putString(if (target == DefaultTarget.HOME) "sortBy" else "sortByOven", value.name) }
    }

    /** Saves the default order for the given screen. */
    fun setDefaultOrder(target: DefaultTarget, ascending: Boolean) {
        if (target == DefaultTarget.HOME) _homeDefaults.value = _homeDefaults.value.copy(ascending = ascending)
        else _ovenDefaults.value = _ovenDefaults.value.copy(ascending = ascending)
        prefs.edit { putBoolean(if (target == DefaultTarget.HOME) "ascending" else "ascendingOven", ascending) }
    }

    /** Saves the default layout for the given screen. */
    fun setDefaultLayout(target: DefaultTarget, grid: Boolean) {
        if (target == DefaultTarget.HOME) _homeDefaults.value = _homeDefaults.value.copy(grid = grid)
        else _ovenDefaults.value = _ovenDefaults.value.copy(grid = grid)
        prefs.edit { putBoolean(if (target == DefaultTarget.HOME) "grid" else "gridOven", grid) }
    }

    /** Saves the default Conti sort criterion. */
    fun setDefaultMovementSort(value: MovementSortBy) {
        _contiDefaults.value = _contiDefaults.value.copy(sortBy = value)
        prefs.edit { putString("sortByConti", value.name) }
    }

    /** Saves the default Conti order. */
    fun setDefaultMovementOrder(ascending: Boolean) {
        _contiDefaults.value = _contiDefaults.value.copy(ascending = ascending)
        prefs.edit { putBoolean("ascendingConti", ascending) }
    }

    /** Saves the default Covate sort criterion. */
    fun setDefaultClutchSort(value: ClutchSortBy) {
        _clutchesDefaults.value = _clutchesDefaults.value.copy(sortBy = value)
        prefs.edit { putString("sortByClutches", value.name) }
    }

    /** Saves the default Covate order. */
    fun setDefaultClutchOrder(ascending: Boolean) {
        _clutchesDefaults.value = _clutchesDefaults.value.copy(ascending = ascending)
        prefs.edit { putBoolean("ascendingClutches", ascending) }
    }

    /** Saves the chosen photo download folder; a null [uri] restores the public Downloads folder. */
    fun setPhotoSaveFolder(uri: String?, displayName: String?) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        if (uri != null) {
            runCatching { contentResolver.takePersistableUriPermission(Uri.parse(uri), flags) }
        } else {
            _photoSaveFolder.value.treeUri?.let { old ->
                runCatching { contentResolver.releasePersistableUriPermission(Uri.parse(old), flags) }
            }
        }
        _photoSaveFolder.value = PhotoSaveFolder(uri, if (uri == null) null else displayName)
        prefs.edit {
            if (uri == null) {
                remove("photoSaveFolderUri")
                remove("photoSaveFolderName")
            } else {
                putString("photoSaveFolderUri", uri)
                putString("photoSaveFolderName", displayName)
            }
        }
    }

    /** Reads a sort criterion from preferences. */
    private fun readSort(key: String, fallback: SortBy): SortBy =
        runCatching { SortBy.valueOf(prefs.getString(key, null) ?: fallback.name) }.getOrDefault(fallback)

    /** Settings included in the backup manifest. */
    fun exportSettings(): JSONObject {
        /** Builds the JSON of the default preferences. */
        fun defaults(d: AppDefaults) = JSONObject()
            .put("sortBy", d.sortBy.name)
            .put("ascending", d.ascending)
            .put("grid", d.grid)
        return JSONObject()
            .put("theme", theme.value.name)
            .put("home", defaults(homeDefaults.value))
            .put("oven", defaults(ovenDefaults.value))
            .put("conti", JSONObject()
                .put("sortBy", contiDefaults.value.sortBy.name)
                .put("ascending", contiDefaults.value.ascending))
            .put("clutches", JSONObject()
                .put("sortBy", clutchesDefaults.value.sortBy.name)
                .put("ascending", clutchesDefaults.value.ascending))
    }

    /** Restores settings from a backup manifest; missing values keep the current ones. */
    fun importSettings(settings: JSONObject?) {
        if (settings == null) return
        val mode = runCatching { ThemeMode.valueOf(settings.optString("theme")) }.getOrDefault(theme.value)
        val home = readDefaults(settings.optJSONObject("home"), homeDefaults.value)
        val oven = readDefaults(settings.optJSONObject("oven"), ovenDefaults.value)
        val conti = readMovementDefaults(settings.optJSONObject("conti"), contiDefaults.value)
        val clutches = readClutchDefaults(settings.optJSONObject("clutches"), clutchesDefaults.value)
        theme.value = mode
        _homeDefaults.value = home
        _ovenDefaults.value = oven
        _contiDefaults.value = conti
        _clutchesDefaults.value = clutches
        // The app restarts right after an import, so write synchronously.
        prefs.edit(commit = true) {
            putString("theme", mode.name)
            putString("sortBy", home.sortBy.name)
            putBoolean("ascending", home.ascending)
            putBoolean("grid", home.grid)
            putString("sortByOven", oven.sortBy.name)
            putBoolean("ascendingOven", oven.ascending)
            putBoolean("gridOven", oven.grid)
            putString("sortByConti", conti.sortBy.name)
            putBoolean("ascendingConti", conti.ascending)
            putString("sortByClutches", clutches.sortBy.name)
            putBoolean("ascendingClutches", clutches.ascending)
        }
    }

    /** Reads the default Covate preferences from a JSON object. */
    private fun readClutchDefaults(json: JSONObject?, fallback: ClutchDefaults): ClutchDefaults {
        if (json == null) return fallback
        return ClutchDefaults(
            sortBy = runCatching { ClutchSortBy.valueOf(json.optString("sortBy")) }.getOrDefault(fallback.sortBy),
            ascending = json.optBoolean("ascending", fallback.ascending),
        )
    }

    /** Reads the default Conti preferences from a JSON object. */
    private fun readMovementDefaults(json: JSONObject?, fallback: MovementDefaults): MovementDefaults {
        if (json == null) return fallback
        return MovementDefaults(
            sortBy = runCatching { MovementSortBy.valueOf(json.optString("sortBy")) }.getOrDefault(fallback.sortBy),
            ascending = json.optBoolean("ascending", fallback.ascending),
        )
    }

    /** Reads default preferences from a JSON object. */
    private fun readDefaults(json: JSONObject?, fallback: AppDefaults): AppDefaults {
        if (json == null) return fallback
        return AppDefaults(
            sortBy = runCatching { SortBy.valueOf(json.optString("sortBy")) }.getOrDefault(fallback.sortBy),
            ascending = json.optBoolean("ascending", fallback.ascending),
            grid = json.optBoolean("grid", fallback.grid),
        )
    }
}
