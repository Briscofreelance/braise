package app.braise.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.braise.R
import app.braise.donnees.Groupe

private val COUCHES_FACE = listOf(
    Groupe.JAMBES to R.drawable.lueur_face_jambes,
    Groupe.ABDOS to R.drawable.lueur_face_abdos,
    Groupe.BRAS to R.drawable.lueur_face_bras,
    Groupe.EPAULES to R.drawable.lueur_face_epaules,
    Groupe.PECTORAUX to R.drawable.lueur_face_pectoraux,
)
private val COUCHES_DOS = listOf(
    Groupe.JAMBES to R.drawable.lueur_dos_jambes,
    Groupe.BRAS to R.drawable.lueur_dos_bras,
    Groupe.DOS to R.drawable.lueur_dos_dos,
    Groupe.EPAULES to R.drawable.lueur_dos_epaules,
)

/** Le mannequin et ses muscles allumés : une image de base, une couche transparente par groupe. */
@Composable
fun Mannequin(chaleur: Map<Groupe, Float>, deDos: Boolean, modifier: Modifier = Modifier) {
    val souffle by rememberInfiniteTransition(label = "souffle").animateFloat(
        0.86f, 1f, infiniteRepeatable(tween(1800), RepeatMode.Reverse), label = "souffle",
    )
    val allumes = chaleur.filterValues { it > 0.2f }.keys.joinToString { it.nom.lowercase() }
    val description = "Mannequin vu de ${if (deDos) "dos" else "face"}. " + if (allumes.isEmpty()) "Aucun muscle allumé." else "Muscles allumés : $allumes."
    Crossfade(deDos, modifier.semantics { contentDescription = description }, tween(500), label = "vue") { dos ->
        Box(Modifier.fillMaxSize(), Alignment.BottomCenter) {
            // Ombre au sol, pour que les pieds soient posés.
            Canvas(Modifier.fillMaxWidth(0.62f).height(26.dp)) {
                scale(1f, size.height / size.width) {
                    drawCircle(Brush.radialGradient(listOf(Color(0xB3080A14), Color.Transparent), radius = size.width / 2), size.width / 2)
                }
            }
            Image(painterResource(if (dos) R.drawable.mannequin_dos else R.drawable.mannequin_face), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            for ((groupe, image) in if (dos) COUCHES_DOS else COUCHES_FACE) key(groupe) {
                val force by animateFloatAsState(chaleur[groupe] ?: 0f, tween(900), label = "chaleur")
                Image(
                    painterResource(image), null,
                    Modifier.fillMaxSize().graphicsLayer { alpha = (force * souffle).coerceIn(0f, 1f) },
                    contentScale = ContentScale.Fit,
                    // Une braise tiède est rouge, une braise vive est dorée.
                    colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToScale(1f, 0.45f + 0.55f * force.coerceIn(0f, 1f), 0.6f, 1f) }),
                )
            }
        }
    }
}

fun vignette(groupe: Groupe): Int = when (groupe) {
    Groupe.PECTORAUX -> R.drawable.vig_pectoraux
    Groupe.DOS -> R.drawable.vig_dos
    Groupe.JAMBES -> R.drawable.vig_jambes
    Groupe.EPAULES -> R.drawable.vig_epaules
    Groupe.BRAS -> R.drawable.vig_bras
    Groupe.ABDOS -> R.drawable.vig_abdos
}
