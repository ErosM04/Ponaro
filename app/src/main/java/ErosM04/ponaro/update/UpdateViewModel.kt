package ErosM04.ponaro.update

import android.app.Application
import android.content.Intent
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import ErosM04.ponaro.R
import androidx.lifecycle.viewModelScope
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import androidx.core.net.toUri

private const val RELEASE_URL = "https://api.github.com/repos/ErosM04/Ponaro/releases/latest"
private const val APK_URL = "https://github.com/ErosM04/Ponaro/releases/latest/download/Ponaro.apk"
private const val USER_AGENT = "Ponaro"

/** Fasi del processo di aggiornamento. */
enum class UpdatePhase { IDLE, AVAILABLE, NEED_PERMISSION, DOWNLOADING, ERROR }

/** Stato osservabile del controllo e download aggiornamenti. */
data class UpdateState(
    val phase: UpdatePhase = UpdatePhase.IDLE,
    val current: String = "",
    val latest: String = "",
    val notes: List<NoteSection> = emptyList(),
    /** 0..1, null while the server has not sent a length yet. */
    val progress: Float? = null,
    val error: String? = null,
)

/** Checks GitHub for a newer release and downloads the APK into the app's own cache. */
class UpdateViewModel(app: Application) : AndroidViewModel(app) {
    private val _state = MutableStateFlow(UpdateState())
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    private val downloadDir: File get() = File(getApplication<Application>().cacheDir, "update")
    private val apkFile: File get() = File(downloadDir, "Ponaro.apk")

    init {
        // The installer reads the APK asynchronously, so stale files are swept at the next launch.
        viewModelScope.launch(Dispatchers.IO) { downloadDir.deleteRecursively() }
        check()
    }

    /** Controlla su GitHub se esiste una versione più recente. */
    fun check() {
        viewModelScope.launch {
            val current = installedVersion()
            val release = runCatching {
                withContext(Dispatchers.IO) { fetchLatest() }
            }.getOrNull() ?: return@launch
            if (!isNewerVersion(release.tag, current)) return@launch
            _state.value = UpdateState(
                phase = UpdatePhase.AVAILABLE,
                current = current.removePrefix("v"),
                latest = release.tag.removePrefix("v"),
                notes = release.notes,
            )
        }
    }

    /** Chiude la finestra di aggiornamento se non è in corso un download. */
    fun dismiss() {
        if (_state.value.phase != UpdatePhase.DOWNLOADING) {
            _state.value = _state.value.copy(phase = UpdatePhase.IDLE, error = null)
        }
    }

    /** Avvia l'aggiornamento richiedendo il permesso o scaricando l'APK. */
    fun update() {
        if (!canInstall()) {
            // The system permission is asked only here, after the user chose to update.
            _state.value = _state.value.copy(phase = UpdatePhase.NEED_PERMISSION)
            openInstallSettings()
        } else {
            download()
        }
    }

    /** Apre le impostazioni di sistema per consentire l'installazione di APK. */
    fun openInstallSettings() {
        val app = getApplication<Application>()
        runCatching {
            app.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    "package:${app.packageName}".toUri())
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    /** Called when the activity resumes: a granted permission resumes the download the user asked for. */
    fun onResume() {
        if (_state.value.phase != UpdatePhase.NEED_PERMISSION) return
        if (canInstall()) download() else _state.value = _state.value.copy(phase = UpdatePhase.AVAILABLE)
    }

    /** Indica se l'app può installare APK da fonti sconosciute. */
    private fun canInstall(): Boolean = getApplication<Application>().packageManager.canRequestPackageInstalls()

    /** Scarica l'APK e avvia l'installazione. */
    private fun download() {
        _state.value = _state.value.copy(phase = UpdatePhase.DOWNLOADING, progress = null, error = null)
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    downloadDir.deleteRecursively()
                    downloadDir.mkdirs()
                    downloadApk()
                }
                install()
            }.onSuccess {
                _state.value = UpdateState()
            }.onFailure {
                runCatching { apkFile.delete() }
                _state.value = _state.value.copy(
                    phase = UpdatePhase.ERROR,
                    progress = null,
                    error = it.message ?: getApplication<Application>().getString(R.string.update_download_failed),
                )
            }
        }
    }

    /** Apre il pacchetto APK scaricato con il gestore di installazione. */
    private fun install() {
        val app = getApplication<Application>()
        val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", apkFile)
        app.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    /** Scarica l'APK aggiornando la percentuale di avanzamento. */
    private fun downloadApk() {
        val connection = (URL(APK_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("User-Agent", USER_AGENT)
        }
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                error(getApplication<Application>().getString(R.string.update_error_http, connection.responseCode))
            }
            val total = connection.contentLengthLong.takeIf { it > 0 }
            apkFile.outputStream().use { output ->
                connection.inputStream.use { input ->
                    val buffer = ByteArray(64 * 1024)
                    var copied = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        copied += read
                        _state.update { it.copy(progress = total?.let { size -> (copied.toFloat() / size).coerceIn(0f, 1f) }) }
                    }
                }
            }
            if (apkFile.length() == 0L) error(getApplication<Application>().getString(R.string.update_download_failed))
        } finally {
            connection.disconnect()
        }
    }

    /** Dati essenziali di una release GitHub. */
    private data class Release(val tag: String, val notes: List<NoteSection>)

    /** Recupera l'ultima release stabile dall'API GitHub. */
    private fun fetchLatest(): Release {
        val connection = (URL(RELEASE_URL).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/vnd.github+json")
        }
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                error(getApplication<Application>().getString(R.string.update_error_http, connection.responseCode))
            }
            val json = JSONObject(connection.inputStream.bufferedReader().readText())
            // /releases/latest already skips drafts and prereleases; this is just a safety net.
            if (json.optBoolean("draft") || json.optBoolean("prerelease")) {
                error(getApplication<Application>().getString(R.string.update_error_unstable))
            }
            val defaultTitle = getApplication<Application>().getString(R.string.update_default_notes_title)
            return Release(json.getString("tag_name"), parseReleaseNotes(json.optString("body"), defaultTitle))
        } finally {
            connection.disconnect()
        }
    }

    /** Restituisce la versione installata dell'app. */
    @Suppress("DEPRECATION")
    private fun installedVersion(): String = runCatching {
        val app = getApplication<Application>()
        app.packageManager.getPackageInfo(app.packageName, 0).versionName
    }.getOrNull().orEmpty()
}
