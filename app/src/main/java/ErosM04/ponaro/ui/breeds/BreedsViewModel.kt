package ErosM04.ponaro.ui.breeds

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import ErosM04.ponaro.data.Breed
import ErosM04.ponaro.data.PhotoStore
import ErosM04.ponaro.data.PonaroRepository
import ErosM04.ponaro.util.naturalNameComparator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Breed catalog ViewModel: exposes breeds and handles saving and deletion. */
class BreedsViewModel(
    private val repository: PonaroRepository,
    application: Application,
) : AndroidViewModel(application) {

    val breeds = repository.breeds()
        .let { flow -> flow.map { list -> list.sortedWith(naturalNameComparator { it.name }) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Saves the breed and invokes the callback when done. */
    fun save(breed: Breed, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.saveBreed(breed)
            onDone()
        }
    }

    /** Deletes the breed and its saved photos. */
    fun delete(breed: Breed) {
        viewModelScope.launch {
            repository.deleteBreed(breed)
            (breed.photos + listOfNotNull(breed.photo)).distinct().forEach {
                PhotoStore.delete(getApplication(), it)
            }
        }
    }

    /** Saves the cropped photo to disk and returns its path. */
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

    /** Deletes the given photo from disk. */
    fun deletePhoto(path: String?) {
        PhotoStore.delete(getApplication(), path)
    }
}
