package ErosM04.ponaro.ui.breeds

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import ErosM04.ponaro.data.Breed
import ErosM04.ponaro.data.PhotoStore
import ErosM04.ponaro.data.PonaroRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** ViewModel del catalogo razze: espone le razze e gestisce salvataggio ed eliminazione. */
class BreedsViewModel(
    private val repository: PonaroRepository,
    application: Application,
) : AndroidViewModel(application) {

    val breeds = repository.breeds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Salva la razza e invoca il callback al termine. */
    fun save(breed: Breed, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.saveBreed(breed)
            onDone()
        }
    }

    /** Elimina la razza e le sue foto salvate. */
    fun delete(breed: Breed) {
        viewModelScope.launch {
            repository.deleteBreed(breed)
            (breed.photos + listOfNotNull(breed.photo)).distinct().forEach {
                PhotoStore.delete(getApplication(), it)
            }
        }
    }

    /** Salva su disco la foto ritagliata e restituisce il percorso. */
    fun saveCroppedPhoto(bitmap: Bitmap, onDone: (String?) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val path = PhotoStore.saveBitmap(
                getApplication(),
                bitmap,
                withThumbnail = repository.fastModeEnabled(),
            )
            withContext(Dispatchers.Main) { onDone(path) }
        }
    }

    /** Elimina dal disco la foto indicata. */
    fun deletePhoto(path: String?) {
        PhotoStore.delete(getApplication(), path)
    }
}
