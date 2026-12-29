package app.braise.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

fun Modifier.panneau(forme: Shape, fond: Brush = Braise.Panneau, trait: Color = Braise.Trait): Modifier =
    this.clip(forme).background(fond).border(1.dp, trait, forme)

@Composable
fun CartePressable(
    modifier: Modifier = Modifier,
    forme: Shape = RoundedCornerShape(18.dp),
    fond: Brush = Braise.Panneau,
    surClic: (() -> Unit)? = null,
    contenu: @Composable BoxScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val appuye by interaction.collectIsPressedAsState()
    val echelle by animateFloatAsState(if (appuye) 0.97f else 1f, label = "appui")
    Box(
        modifier
            .scale(echelle)
            .panneau(forme, fond)
            .then(if (surClic != null) Modifier.clickable(interaction, null, role = Role.Button, onClick = surClic) else Modifier),
        content = contenu,
    )
}

/** Bouton rond translucide. */
@Composable
fun BoutonRond(description: String, surClic: () -> Unit, modifier: Modifier = Modifier, taille: Dp = 44.dp, contenu: @Composable BoxScope.() -> Unit) {
    CartePressable(
        modifier.size(taille).semantics { contentDescription = description },
        CircleShape,
        SolidColor(Color(0xB3120D0A)),
        surClic,
    ) { Box(Modifier.fillMaxSize(), Alignment.Center, content = contenu) }
}

/** Barre de progression fine. */
@Composable
fun Jauge(fraction: Float, modifier: Modifier = Modifier, hauteur: Dp = 4.dp) {
    val valeur by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(500), label = "jauge")
    Box(
        modifier.height(hauteur).clip(CircleShape).background(Braise.Creux).drawBehind {
            drawRoundRect(
                Brush.horizontalGradient(listOf(Braise.AmbreFonce, Braise.AmbreClair)),
                size = Size(size.width * valeur, size.height),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2),
            )
        },
    )
}

@Composable
fun BoutonPrincipal(texte: String, surClic: () -> Unit, modifier: Modifier = Modifier, actif: Boolean = true) {
    val forme = RoundedCornerShape(14.dp)
    Box(
        modifier
            .height(56.dp)
            .clip(forme)
            .background(if (actif) Braise.Feu else SolidColor(Color(0xFF241B16)))
            .clickable(enabled = actif, role = Role.Button, onClick = surClic),
        Alignment.Center,
    ) { Text(texte, color = if (actif) Braise.Encre else Braise.BlancDiscret, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 14.dp)) }
}

@Composable
fun Choix(texte: String, choisi: Boolean, surClic: () -> Unit, modifier: Modifier = Modifier, sousTexte: String? = null, contenu: @Composable RowScope.() -> Unit = {}) {
    val forme = RoundedCornerShape(14.dp)
    Row(
        modifier
            .clip(forme)
            .background(if (choisi) Color(0xFF3A1B0C) else Color(0xF20F0B09))
            .border(if (choisi) 2.dp else 1.dp, if (choisi) Braise.Ambre else Braise.Trait, forme)
            .clickable(role = Role.RadioButton, onClick = surClic)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
            Text(texte, color = Braise.Blanc, style = MaterialTheme.typography.titleMedium)
            if (sousTexte != null) Text(sousTexte, color = Braise.BlancDiscret, style = MaterialTheme.typography.bodyMedium)
        }
        contenu()
    }
}
