package ErosM04.ponaro

import android.app.Application
import android.content.Context
import androidx.core.content.edit
import ErosM04.ponaro.data.AppDefaults
import ErosM04.ponaro.data.DefaultTarget
import ErosM04.ponaro.data.MovementDefaults
import ErosM04.ponaro.data.MovementSortBy
import ErosM04.ponaro.data.OvenAppDefaults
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

/** Classe Application che inizializza database, repository e impostazioni. */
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
    private val _homeDefaults = MutableStateFlow(AppDefaults())
    private val _ovenDefaults = MutableStateFlow(OvenAppDefaults)
    private val _contiDefaults = MutableStateFlow(MovementDefaults())

    private val prefs by lazy { getSharedPreferences("ponaro_settings", Context.MODE_PRIVATE) }
    private val cleanupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Inizializza tema, impostazioni predefinite, repository e pulizia foto. */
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
        homeDefaults = _homeDefaults.asStateFlow()
        ovenDefaults = _ovenDefaults.asStateFlow()
        contiDefaults = _contiDefaults.asStateFlow()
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

    /** Salva e applica il tema scelto. */
    fun setTheme(mode: ThemeMode) {
        theme.value = mode
        prefs.edit { putString("theme", mode.name) }
    }

    /** Salva il criterio di ordinamento predefinito per la schermata indicata. */
    fun setDefaultSort(target: DefaultTarget, value: SortBy) {
        if (target == DefaultTarget.HOME) _homeDefaults.value = _homeDefaults.value.copy(sortBy = value)
        else _ovenDefaults.value = _ovenDefaults.value.copy(sortBy = value)
        prefs.edit { putString(if (target == DefaultTarget.HOME) "sortBy" else "sortByOven", value.name) }
    }

    /** Salva l'ordine predefinito per la schermata indicata. */
    fun setDefaultOrder(target: DefaultTarget, ascending: Boolean) {
        if (target == DefaultTarget.HOME) _homeDefaults.value = _homeDefaults.value.copy(ascending = ascending)
        else _ovenDefaults.value = _ovenDefaults.value.copy(ascending = ascending)
        prefs.edit { putBoolean(if (target == DefaultTarget.HOME) "ascending" else "ascendingOven", ascending) }
    }

    /** Salva la disposizione predefinita per la schermata indicata. */
    fun setDefaultLayout(target: DefaultTarget, grid: Boolean) {
        if (target == DefaultTarget.HOME) _homeDefaults.value = _homeDefaults.value.copy(grid = grid)
        else _ovenDefaults.value = _ovenDefaults.value.copy(grid = grid)
        prefs.edit { putBoolean(if (target == DefaultTarget.HOME) "grid" else "gridOven", grid) }
    }

    /** Salva l'ordinamento predefinito dei Conti. */
    fun setDefaultMovementSort(value: MovementSortBy) {
        _contiDefaults.value = _contiDefaults.value.copy(sortBy = value)
        prefs.edit { putString("sortByConti", value.name) }
    }

    /** Salva l'ordine predefinito dei Conti. */
    fun setDefaultMovementOrder(ascending: Boolean) {
        _contiDefaults.value = _contiDefaults.value.copy(ascending = ascending)
        prefs.edit { putBoolean("ascendingConti", ascending) }
    }

    /** Legge un criterio di ordinamento dalle preferenze. */
    private fun readSort(key: String, fallback: SortBy): SortBy =
        runCatching { SortBy.valueOf(prefs.getString(key, null) ?: fallback.name) }.getOrDefault(fallback)

    /** Settings included in the backup manifest. */
    fun exportSettings(): JSONObject {
        /** Costruisce il JSON delle preferenze predefinite. */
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
    }

    /** Restores settings from a backup manifest; missing values keep the current ones. */
    fun importSettings(settings: JSONObject?) {
        if (settings == null) return
        val mode = runCatching { ThemeMode.valueOf(settings.optString("theme")) }.getOrDefault(theme.value)
        val home = readDefaults(settings.optJSONObject("home"), homeDefaults.value)
        val oven = readDefaults(settings.optJSONObject("oven"), ovenDefaults.value)
        val conti = readMovementDefaults(settings.optJSONObject("conti"), contiDefaults.value)
        theme.value = mode
        _homeDefaults.value = home
        _ovenDefaults.value = oven
        _contiDefaults.value = conti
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
        }
    }

    /** Legge le preferenze predefinite dei Conti da un oggetto JSON. */
    private fun readMovementDefaults(json: JSONObject?, fallback: MovementDefaults): MovementDefaults {
        if (json == null) return fallback
        return MovementDefaults(
            sortBy = runCatching { MovementSortBy.valueOf(json.optString("sortBy")) }.getOrDefault(fallback.sortBy),
            ascending = json.optBoolean("ascending", fallback.ascending),
        )
    }

    /** Legge le preferenze predefinite da un oggetto JSON. */
    private fun readDefaults(json: JSONObject?, fallback: AppDefaults): AppDefaults {
        if (json == null) return fallback
        return AppDefaults(
            sortBy = runCatching { SortBy.valueOf(json.optString("sortBy")) }.getOrDefault(fallback.sortBy),
            ascending = json.optBoolean("ascending", fallback.ascending),
            grid = json.optBoolean("grid", fallback.grid),
        )
    }
}
