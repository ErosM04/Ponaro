package ErosM04.ponaro

import android.app.Application
import android.content.Context
import androidx.core.content.edit
import ErosM04.ponaro.data.AppDefaults
import ErosM04.ponaro.data.PonaroDatabase
import ErosM04.ponaro.data.PonaroRepository
import ErosM04.ponaro.data.SortBy
import ErosM04.ponaro.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PonaroApp : Application() {
    lateinit var database: PonaroDatabase
        private set

    lateinit var repository: PonaroRepository
        private set

    lateinit var theme: MutableStateFlow<ThemeMode>
        private set

    lateinit var defaults: StateFlow<AppDefaults>
        private set
    private val _defaults = MutableStateFlow(AppDefaults())

    private val prefs by lazy { getSharedPreferences("ponaro_settings", Context.MODE_PRIVATE) }

    override fun onCreate() {
        super.onCreate()
        theme = MutableStateFlow(
            runCatching { ThemeMode.valueOf(prefs.getString("theme", null) ?: ThemeMode.SYSTEM.name) }
                .getOrDefault(ThemeMode.SYSTEM),
        )
        _defaults.value = AppDefaults(
            sortBy = runCatching { SortBy.valueOf(prefs.getString("sortBy", null) ?: SortBy.NAME.name) }
                .getOrDefault(SortBy.NAME),
            ascending = prefs.getBoolean("ascending", true),
            grid = prefs.getBoolean("grid", false),
        )
        defaults = _defaults.asStateFlow()
        repository = PonaroRepository(PonaroDatabase.build(this).also { database = it })
    }

    fun setTheme(mode: ThemeMode) {
        theme.value = mode
        prefs.edit { putString("theme", mode.name) }
    }

    fun setDefaultSort(value: SortBy) {
        _defaults.value = _defaults.value.copy(sortBy = value)
        prefs.edit { putString("sortBy", value.name) }
    }

    fun setDefaultOrder(ascending: Boolean) {
        _defaults.value = _defaults.value.copy(ascending = ascending)
        prefs.edit { putBoolean("ascending", ascending) }
    }

    fun setDefaultLayout(grid: Boolean) {
        _defaults.value = _defaults.value.copy(grid = grid)
        prefs.edit { putBoolean("grid", grid) }
    }
}
