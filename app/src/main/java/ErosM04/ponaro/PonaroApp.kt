package ErosM04.ponaro

import android.app.Application
import android.content.Context
import ErosM04.ponaro.data.PonaroDatabase
import ErosM04.ponaro.data.PonaroRepository
import ErosM04.ponaro.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow

class PonaroApp : Application() {
    lateinit var database: PonaroDatabase
        private set

    lateinit var repository: PonaroRepository
        private set

    lateinit var theme: MutableStateFlow<ThemeMode>
        private set

    private val prefs by lazy { getSharedPreferences("ponaro_settings", Context.MODE_PRIVATE) }

    override fun onCreate() {
        super.onCreate()
        theme = MutableStateFlow(
            runCatching { ThemeMode.valueOf(prefs.getString("theme", null) ?: ThemeMode.SYSTEM.name) }
                .getOrDefault(ThemeMode.SYSTEM),
        )
        repository = PonaroRepository(PonaroDatabase.build(this).also { database = it })
    }

    fun setTheme(mode: ThemeMode) {
        theme.value = mode
        prefs.edit().putString("theme", mode.name).apply()
    }
}
