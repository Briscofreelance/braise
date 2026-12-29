package app.braise.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import app.braise.R

/** Un endroit où poser le mètre. Les coordonnées sont en pixels de `mannequin_face.webp` (508 × 1260). */
private class Repere(val n: Int, val nom: String, val aide: String, val gauche: Float, val droite: Float, val y: Float, val etiquetteAGauche: Boolean)

private const val LARGEUR_IMAGE = 508f
private const val HAUTEUR_IMAGE = 1260f

private val REPERES = listOf(
    Repere(1, "Cou", "Juste sous la pomme d'Adam, regard droit devant, mètre horizontal.", 224f, 292f, 222f, false),
    Repere(2, "Poitrine", "À hauteur des tétons, sous les aisselles, bras relâchés le long du corps, après une expiration normale.", 142f, 372f, 338f, false),
    Repere(3, "Bras", "Biceps contracté (bras plié, poing serré), à l'endroit le plus large. Toujours le même bras.", 94f, 156f, 372f, true),
    Repere(4, "Ventre", "À hauteur du nombril, debout, ventre relâché : ne le rentre pas. Pour une femme : au plus étroit du buste, comme demandé à la saisie.", 172f, 343f, 487f, false),
    Repere(5, "Hanches", "Au plus large des fesses, pieds joints, mètre bien horizontal.", 156f, 362f, 588f, false),
    Repere(6, "Cuisse", "Au plus large, debout, le poids réparti sur les deux jambes. Toujours la même cuisse.", 150f, 256f, 702f, true),
)

@Composable
fun GuideMesures(fermer: () -> Unit) = FicheBas("Comment prendre tes mesures", fermer) {
    Note("Il te faut un mètre de couturier souple. Pose-le à plat sur la peau, sans serrer ni creuser.")
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Figure(Modifier.width(170.dp))
        Column(Modifier.weight(1f), Arrangement.spacedBy(12.dp)) {
            REPERES.forEach { r ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Numero(r.n)
                    Column {
                        Text(r.nom, color = Braise.Blanc, style = MaterialTheme.typography.titleMedium)
                        Text(r.aide, color = Braise.BlancDoux, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
    Text("Pour que les mesures se comparent", color = Braise.Ambre, style = MaterialTheme.typography.titleMedium)
    Note("• Poids : le matin, après les toilettes, avant de manger, sur la même balance.")
    Note("• Mesures : le matin aussi, au même endroit, avec le même mètre. Le mètre reste parallèle au sol ; un miroir ou un proche aide.")
    Note("• Mesure deux fois. Si les deux valeurs diffèrent de plus d'un centimètre, recommence une troisième fois.")
    Note("• Une fois toutes les une à deux semaines suffit : le corps change lentement, et la balance ou le mètre bougent d'un jour à l'autre.")
}

@Composable
private fun Numero(n: Int, modifier: Modifier = Modifier) {
    Box(modifier.size(22.dp).clip(CircleShape).background(Braise.Ambre), Alignment.Center) {
        Text("$n", color = Braise.Encre, fontSize = 13.sp, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun Figure(modifier: Modifier) {
    BoxWithConstraints(modifier.aspectRatio(LARGEUR_IMAGE / HAUTEUR_IMAGE).semantics { contentDescription = "Mannequin de face avec six repères numérotés : cou, poitrine, bras, ventre, hanches, cuisse." }) {
        val k = maxWidth / LARGEUR_IMAGE
        Image(painterResource(R.drawable.mannequin_face), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        Canvas(Modifier.fillMaxSize()) {
            val s = size.width / LARGEUR_IMAGE
            REPERES.forEach { r ->
                // Le mètre, vu en perspective légère : une ellipse plate autour du corps.
                val haut = 18f * s
                drawOval(
                    Braise.Ambre, Offset(r.gauche * s, r.y * s - haut / 2), Size((r.droite - r.gauche) * s, haut),
                    style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
        REPERES.forEach { r ->
            val x = if (r.etiquetteAGauche) k * r.gauche - 26.dp else k * r.droite + 4.dp
            Numero(r.n, Modifier.offset(x = x, y = k * r.y - 11.dp))
        }
    }
}
