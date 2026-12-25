package com.michele.eurocoins.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.lifecycleScope
import com.michele.eurocoins.EuroCoinsApplication
import com.michele.eurocoins.ui.components.PillSegmented
import com.michele.eurocoins.ui.theme.appBarColors
import com.michele.eurocoins.ui.theme.EuroCoinsTheme
import com.michele.eurocoins.ui.theme.ThemeMode
import kotlinx.coroutines.launch

/**
 * Colori e sfondo di UN widget: il launcher la apre quando lo si aggiunge e, dove lo permette, tenendolo premuto
 * (`widgetFeatures="reconfigurable"`). Uscendo senza salvare un widget nuovo non viene aggiunto.
 */
class WidgetConfigActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as EuroCoinsApplication
        // Da Android l'id arriva come extra, dal tasto di modifica di Xiaomi dentro il link.
        val id = intent?.data?.getQueryParameter(XIAOMI_ID_PARAMETER)?.toIntOrNull()
            ?: intent?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        setResult(RESULT_CANCELED, result)
        // L'activity è esportata (la apre il launcher): si lavora solo su un widget di Euro Coins.
        if (!CollectionWidgets.isOurs(this, id)) {
            finish()
            return
        }
        enableEdgeToEdge()

        val initial = WidgetStyles.get(this, id) ?: app.userSettings.widgetStyle.value
        setContent {
            val themeMode by app.themePreference.mode.collectAsState()
            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            var colors by rememberSaveable { mutableStateOf(initial.colors) }
            var background by rememberSaveable { mutableStateOf(initial.background) }
            var state by remember { mutableStateOf<WidgetState?>(null) }
            LaunchedEffect(Unit) { state = app.loadedWidgetState() }
            // Con "Phone" anche i controlli della schermata prendono i colori del telefono: si vede cosa si sta scegliendo.
            EuroCoinsTheme(darkTheme = darkTheme, dynamicColor = colors == WidgetColors.PHONE) {
                ConfigScreen(
                    id = id,
                    state = state,
                    style = WidgetStyle(colors, background),
                    onColors = { colors = it },
                    onBackground = { background = it },
                    onSave = {
                        WidgetStyles.set(this, id, WidgetStyle(colors, background))
                        lifecycleScope.launch {
                            CollectionWidgets.updateOne(app, id, app.loadedWidgetState())
                            setResult(RESULT_OK, result)
                            finish()
                        }
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConfigScreen(
    id: Int,
    state: WidgetState?,
    style: WidgetStyle,
    onColors: (WidgetColors) -> Unit,
    onBackground: (WidgetBackground) -> Unit,
    onSave: () -> Unit,
) {
    Scaffold(
        topBar = { TopAppBar(colors = appBarColors(), title = { Text("Widget") }) },
        bottomBar = {
            Button(
                onClick = onSave,
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
            ) { Text("Save") }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            WidgetPreview(id, state, style)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    // Nei colori del telefono "surface" coincide con lo sfondo e il riquadro sparirebbe.
                    .background(MaterialTheme.colorScheme.run { if (style.colors == WidgetColors.PHONE) surfaceContainer else surface })
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (WidgetColors.phoneAvailable) {
                    Text("Colors", style = MaterialTheme.typography.titleMedium)
                    PillSegmented(options = WidgetColors.entries, selected = style.colors, label = { it.label }, onSelect = onColors)
                }
                Text("Background", style = MaterialTheme.typography.titleMedium)
                PillSegmented(options = WidgetBackground.entries, selected = style.background, label = { it.label }, onSelect = onBackground)
            }
        }
    }
}

/** Il widget vero, disegnato con le stesse istruzioni che riceve il launcher. Qui non si tocca. */
@Composable
private fun WidgetPreview(id: Int, state: WidgetState?, style: WidgetStyle) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(16.dp)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        val (width, height) = CollectionWidgets.previewSize(androidx.compose.ui.platform.LocalContext.current, id)
        Box(Modifier.width(width.dp).height(height.dp)) {
            AndroidView(
                factory = { FrameLayout(it) },
                update = { parent ->
                    parent.removeAllViews()
                    CollectionWidgets.preview(parent.context, id, state, style)?.let { parent.addView(it.apply(parent.context, parent)) }
                },
                modifier = Modifier.fillMaxSize(),
            )
            // Sopra l'anteprima: senza, un tocco aprirebbe il catalogo come sul widget vero.
            Box(Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, indication = null) {})
        }
    }
}
