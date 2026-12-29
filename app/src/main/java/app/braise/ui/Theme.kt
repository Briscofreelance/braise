package app.braise.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.braise.R

/** Contre-jour : noir chaud, crème, et une seule couleur vive, la braise. */
object Braise {
    val Ambre = Color(0xFFFF8A32)
    val AmbreClair = Color(0xFFFFC061)
    val AmbreFonce = Color(0xFFFF5A17)
    val Nuit = Color(0xFF070504)
    val NuitClaire = Color(0xFF14100D)
    val Encre = Color(0xFF1A0A02)
    val Blanc = Color(0xFFF6EFE8)
    val BlancDoux = Color(0xFFCBBFB4)
    val BlancDiscret = Color(0xFFB0A398)
    val Trait = Color(0xFF3A2A20)
    val Creux = Color(0xFF3A2F28)
    val Vert = Color(0xFF8FCF8B)
    val Rouge = Color(0xFFFF7A6B)

    val Panneau = SolidColor(Color(0xFF0F0B09))
    val Feu = Brush.linearGradient(listOf(AmbreFonce, Color(0xFFFFA640)))
}

val Condensee = FontFamily(Font(R.font.barlow_condensed_bold, FontWeight.Bold), Font(R.font.barlow_condensed_semibold, FontWeight.SemiBold))
private val Texte = FontFamily(Font(R.font.barlow_regular), Font(R.font.barlow_medium, FontWeight.Medium), Font(R.font.barlow_semibold, FontWeight.SemiBold))

private fun titre(taille: Int) = TextStyle(fontFamily = Condensee, fontSize = taille.sp, lineHeight = (taille * 1.05f).sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.005).em)
private fun texte(taille: Double, gras: FontWeight = FontWeight.Normal) = TextStyle(fontFamily = Texte, fontSize = taille.sp, lineHeight = (taille * 1.38).sp, fontWeight = gras)

private val typographie = Typography(
    displayLarge = titre(64),
    displayMedium = titre(50),
    headlineLarge = titre(40),
    headlineMedium = titre(32),
    titleLarge = titre(26),
    titleMedium = texte(17.0, FontWeight.SemiBold),
    bodyLarge = texte(16.0),
    bodyMedium = texte(14.5),
    labelLarge = texte(15.0, FontWeight.SemiBold),
    labelMedium = texte(13.5, FontWeight.Medium),
    labelSmall = texte(12.5, FontWeight.Medium),
)

@Composable
fun ThemeBraise(contenu: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Braise.Ambre,
            onPrimary = Braise.Encre,
            secondary = Braise.AmbreClair,
            background = Braise.Nuit,
            onBackground = Braise.Blanc,
            surface = Braise.NuitClaire,
            onSurface = Braise.Blanc,
            surfaceVariant = Color(0xFF241B16),
            onSurfaceVariant = Braise.BlancDoux,
            secondaryContainer = Color(0xFF4A2412),
            onSecondaryContainer = Braise.Blanc,
            outline = Color(0xFF6E5748),
            outlineVariant = Braise.Trait,
            surfaceContainerHigh = Braise.NuitClaire,
            error = Braise.Rouge,
        ),
        typography = typographie,
        content = contenu,
    )
}
