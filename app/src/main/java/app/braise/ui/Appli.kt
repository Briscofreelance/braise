package app.braise.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.braise.EtatAppli

/** Hauteur de la barre du bas, hors barre de gestes du téléphone. */
val HAUTEUR_BARRE = 60.dp

private val ONGLETS = listOf("Aujourd'hui", "Muscles", "Corps")

@Composable
fun Appli(etat: EtatAppli) {
    val donnees by etat.donnees.collectAsStateWithLifecycle()
    val message by etat.message.collectAsStateWithLifecycle()
    var onglet by rememberSaveable { mutableStateOf(0) }
    var reglages by rememberSaveable { mutableStateOf(false) }
    var seance by rememberSaveable { mutableStateOf(false) }
    val barre = remember { SnackbarHostState() }
    LaunchedEffect(message) { message?.let { barre.showSnackbar(it); etat.messageLu() } }

    Box(Modifier.fillMaxSize().background(Braise.Nuit)) {
        // Une lueur de braise en haut de chaque écran ; l'écran du jour la recouvre de sa photo.
        Box(Modifier.fillMaxSize().drawBehind {
            drawRect(Brush.radialGradient(listOf(Color(0x59FF5A17), Color(0x1AFF5A17), Color.Transparent), Offset(size.width * 0.85f, 0f), size.width * 1.1f))
        })
        when {
            donnees.profil == null -> Accueil(etat::terminerAccueil)
            reglages -> { BackHandler { reglages = false }; EcranReglages(etat, donnees) { reglages = false } }
            seance -> { BackHandler { seance = false }; EcranSeance(etat, donnees) { seance = false } }
            else -> {
                BackHandler(onglet != 0) { onglet = 0 }
                Crossfade(onglet, label = "onglet") {
                    when (it) {
                        0 -> EcranAujourdhui(etat, donnees, { seance = true }) { reglages = true }
                        1 -> EcranMuscles(etat, donnees)
                        else -> EcranCorps(etat, donnees)
                    }
                }
                Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Braise.Nuit).navigationBarsPadding().height(HAUTEUR_BARRE)) {
                    ONGLETS.forEachIndexed { i, nom ->
                        val la = i == onglet
                        Box(
                            Modifier.weight(1f).fillMaxHeight().semantics { selected = la }.clickable(role = Role.Tab) { onglet = i }
                                .drawBehind { drawRect(if (la) Braise.Ambre else Braise.Trait, size = Size(size.width, (if (la) 2.dp else 1.dp).toPx())) },
                            Alignment.Center,
                        ) { Text(nom, color = if (la) Braise.Blanc else Braise.BlancDiscret, style = MaterialTheme.typography.labelLarge) }
                    }
                }
            }
        }
        SnackbarHost(barre, Modifier.align(Alignment.TopCenter).statusBarsPadding())
    }
}
