package ErosM04.ponaro.ui.breeds

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ErosM04.ponaro.R
import ErosM04.ponaro.data.Breed
import ErosM04.ponaro.data.PonaroRepository
import ErosM04.ponaro.ui.LocalBottomBarInset
import ErosM04.ponaro.ui.components.NoSearchResults
import ErosM04.ponaro.ui.components.PhotoSource
import ErosM04.ponaro.ui.components.PhotoViewerDialog
import ErosM04.ponaro.ui.components.SearchField
import ErosM04.ponaro.ui.components.SearchIconButton
import ErosM04.ponaro.ui.components.SettingsIconButton
import ErosM04.ponaro.ui.components.matchesSearch
import ErosM04.ponaro.ui.theme.PonaroShape
import ErosM04.ponaro.ui.theme.ponaroFabColors

/** Schermata del catalogo razze con ricerca, modifica e creazione. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BreedsScreen(repository: PonaroRepository, onOpenSettings: () -> Unit) {
    val viewModel: BreedsViewModel = viewModel(factory = viewModelFactory {
        initializer {
            BreedsViewModel(
                repository,
                this[androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]!!,
            )
        }
    })
    val breeds by viewModel.breeds.collectAsStateWithLifecycle()
    val catalog = breeds.filter { !it.isHybrid }
    var searchActive by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val visibleBreeds = catalog.filter { matchesSearch(it.name, query) }
    val (fabContainer, fabContent) = ponaroFabColors()
    val bottomInset = LocalBottomBarInset.current
    var editor by remember { mutableStateOf<Breed?>(null) }
    var expanded by remember { mutableStateOf(setOf<Long>()) }
    var viewer by remember { mutableStateOf<PhotoSource?>(null) }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                title = {
                    Column {
                        Text(stringResource(R.string.breed_title), style = MaterialTheme.typography.headlineMedium)
                        Text(
                            pluralStringResource(R.plurals.breed_catalog_count, catalog.size, catalog.size),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                actions = {
                    SearchIconButton(searchActive) {
                        searchActive = !searchActive
                        if (!searchActive) query = ""
                    }
                    SettingsIconButton(onOpenSettings)
                },
            )
            if (searchActive) {
                SearchField(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = stringResource(R.string.breed_search_placeholder),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                )
            }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editor = Breed(name = "") },
                containerColor = fabContainer,
                contentColor = fabContent,
                shape = PonaroShape,
                modifier = Modifier.padding(bottom = bottomInset),
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.breed_new)) },
            )
        },
    ) { padding ->
        if (catalog.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding).padding(bottom = bottomInset), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.breed_empty), color = Color.Black)
            }
        } else if (visibleBreeds.isEmpty()) {
            NoSearchResults(stringResource(R.string.breed_no_results), Modifier.padding(padding).padding(bottom = bottomInset))
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 100.dp + bottomInset),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(visibleBreeds, key = { it.id }) { breed ->
                    BreedCard(
                        breed = breed,
                        expanded = breed.id in expanded,
                        onToggle = {
                            expanded = if (breed.id in expanded) expanded - breed.id else expanded + breed.id
                        },
                        onEdit = { editor = breed },
                        onOpenPhoto = { viewer = it },
                    )
                }
            }
        }
    }

    editor?.let { breed ->
        BreedEditorSheet(
            breed = breed,
            isNameTaken = { candidate, id ->
                breeds.any { it.id != id && it.name.trim() == candidate.trim() }
            },
            onDismiss = { editor = null },
            onSaveCroppedPhoto = viewModel::saveCroppedPhoto,
            onSave = { saved -> viewModel.save(saved) { editor = null } },
            onDelete = { viewModel.delete(it) },
            onDeletePhoto = viewModel::deletePhoto,
        )
    }

    viewer?.let { source ->
        PhotoViewerDialog(source = source, onDismiss = { viewer = null })
    }
}
