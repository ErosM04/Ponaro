package ErosM04.ponaro.ui.trend

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ErosM04.ponaro.R
import ErosM04.ponaro.data.PonaroRepository
import ErosM04.ponaro.data.clutchChicksTrend
import ErosM04.ponaro.data.clutchCountTrend

/** Screen showing the half-month distribution charts for clutches and born chicks. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrendScreen(repository: PonaroRepository, onBack: () -> Unit) {
    val viewModel: TrendViewModel = viewModel(factory = viewModelFactory {
        initializer { TrendViewModel(repository) }
    })
    val clutches by viewModel.clutches.collectAsStateWithLifecycle()
    val configuration = LocalConfiguration.current
    val timeOnXAxis = configuration.screenWidthDp > configuration.screenHeightDp ||
        configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val clutchCounts = remember(clutches) { clutchCountTrend(clutches) }
    val chickCounts = remember(clutches) { clutchChicksTrend(clutches) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.trend_back))
                    }
                },
                title = { Text(stringResource(R.string.trend_title), style = MaterialTheme.typography.headlineMedium) },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TrendChart(
                title = stringResource(R.string.trend_clutches_title),
                values = clutchCounts,
                timeOnXAxis = timeOnXAxis,
                color = MaterialTheme.colorScheme.primary,
                iconPath = "icons/broody_hen.png",
            )
            TrendChart(
                title = stringResource(R.string.trend_chicks_title),
                values = chickCounts,
                timeOnXAxis = timeOnXAxis,
                color = MaterialTheme.colorScheme.tertiary,
                iconPath = "icons/chick.png",
            )
        }
    }
}
