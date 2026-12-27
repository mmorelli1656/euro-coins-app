package com.michele.eurocoins.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.lifecycleScope
import com.michele.eurocoins.EuroCoinsApplication
import com.michele.eurocoins.R
import com.michele.eurocoins.text.str
import com.michele.eurocoins.text.applyChosenLanguage
import com.michele.eurocoins.ui.components.PillSegmented
import com.michele.eurocoins.ui.components.WidgetBackgroundSlider
import com.michele.eurocoins.ui.theme.EuroCoinsTheme
import com.michele.eurocoins.ui.theme.ThemeMode
import kotlinx.coroutines.launch

/**
 * Colori e sfondo di UN widget: il launcher la apre quando lo si aggiunge e, dove lo permette, tenendolo premuto
 * (`widgetFeatures="reconfigurable"`). Uscendo senza salvare un widget nuovo non viene aggiunto.
 */
class WidgetConfigActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        applyChosenLanguage(newBase)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as EuroCoinsApplication
        // Da Android l'id arriva come extra, dal tasto di modifica di Xiaomi dentro il link.
        // `isHierarchical`: su un link di un'altra app fatto diversamente ("mailto:") leggere il parametro è un crash.
        val id = intent?.data?.takeIf { it.isHierarchical }?.getQueryParameter(XIAOMI_ID_PARAMETER)?.toIntOrNull()
            ?: intent?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        setResult(RESULT_CANCELED, result)
        // L'activity è esportata (la apre il launcher): si lavora solo su un widget di Euro Coins.
        if (!CollectionWidgets.isOurs(this, id)) {
            finish()
            return
        }
        // Dietro la barra di stato c'è lo sfondo del telefono: icone chiare.
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))

        val initial = WidgetStyles.get(this, id) ?: WidgetStyle()
        setContent {
            val themeMode by app.themePreference.mode.collectAsState()
            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            var colors by rememberSaveable { mutableStateOf(initial.colors) }
            var opacity by rememberSaveable { mutableIntStateOf(initial.opacity) }
            var state by remember { mutableStateOf<WidgetState?>(null) }
            LaunchedEffect(Unit) { state = app.loadedWidgetState() }
            // Con "Phone" anche i controlli della schermata prendono i colori del telefono: si vede cosa si sta scegliendo.
            EuroCoinsTheme(darkTheme = darkTheme, dynamicColor = colors == WidgetColors.PHONE) {
                ConfigScreen(
                    id = id,
                    state = state,
                    style = WidgetStyle(colors, opacity),
                    onColors = { colors = it },
                    onOpacity = { opacity = it },
                    onSave = {
                        WidgetStyles.set(this, id, WidgetStyle(colors, opacity))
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

/**
 * In alto il widget sopra lo sfondo vero del telefono, così colori e trasparenza si vedono come saranno; in basso il
 * pannello con le scelte.
 */
@Composable
private fun ConfigScreen(
    id: Int,
    state: WidgetState?,
    style: WidgetStyle,
    onColors: (WidgetColors) -> Unit,
    onOpacity: (Int) -> Unit,
    onSave: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier.fillMaxWidth().weight(1f).statusBarsPadding(),
            contentAlignment = Alignment.Center,
        ) {
            WidgetPreview(id, state, style)
        }
        Surface(
            color = MaterialTheme.colorScheme.background,
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(start = 16.dp, top = 20.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(str(R.string.widget_screen_title), style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Default))
                if (WidgetColors.phoneAvailable) {
                    Text(str(R.string.colors), style = MaterialTheme.typography.titleMedium)
                    PillSegmented(options = WidgetColors.entries, selected = style.colors, label = { it.label }, onSelect = onColors)
                }
                WidgetBackgroundSlider(percent = style.opacity, onChange = onOpacity)
                Button(onClick = onSave, modifier = Modifier.fillMaxWidth()) { Text(str(R.string.save)) }
            }
        }
    }
}

/** Il widget vero, disegnato con le stesse istruzioni che riceve il launcher. Qui non si tocca. */
@Composable
private fun WidgetPreview(id: Int, state: WidgetState?, style: WidgetStyle) {
    val (width, height) = CollectionWidgets.previewSize(LocalContext.current, id)
    Box(Modifier.width(width.dp).height(height.dp).clearAndSetSemantics {}) {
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
