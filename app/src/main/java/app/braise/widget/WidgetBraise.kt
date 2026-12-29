package app.braise.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import app.braise.MainActivity
import app.braise.domaine.Energie
import app.braise.domaine.Programme
import app.braise.domaine.Score
import app.braise.donnees.Catalogue
import app.braise.donnees.Depot
import app.braise.donnees.Journee
import java.time.LocalDate

/** Widget : score, séance du jour, et un verre d'eau en une touche. */
class WidgetBraise : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val catalogue = Catalogue.charger(context)
        val flux = Depot.obtenir(context).donnees
        // Suivi en direct : tant que la session du widget vit, un simple « update » ne relit rien.
        provideContent {
            val donnees by flux.collectAsState()
            val jour = LocalDate.now()
            val journee = donnees.jours[jour.toString()] ?: Journee(jour.toString())
            val seance = Programme.seance(donnees, catalogue, jour)
            val proteines = donnees.profil?.let { Energie.objectifProteines(it, donnees.reglages) } ?: 100
            val prevues = seance?.totalSeries ?: 0
            val score = Score.calculer(journee, donnees.reglages, proteines, prevues).total
            val reste = (prevues - journee.series.size).coerceAtLeast(0)
            val sousTitre = if (prevues == 0) "Repos" else if (reste == 0) "Séance terminée" else "$reste séries restantes"
            Contenu(score, seance?.titre ?: "Jour de repos", sousTitre, "${journee.eauVerres} / ${donnees.reglages.objectifEau}")
        }
    }

    @Composable
    private fun Contenu(score: Int, titre: String, sousTitre: String, eau: String) {
        fun style(taille: Int, couleur: Color, gras: Boolean = false) =
            TextStyle(ColorProvider(couleur), taille.sp, if (gras) FontWeight.Bold else FontWeight.Normal)
        Column(
            GlanceModifier.fillMaxSize().background(Color(0xFF0D0908)).cornerRadius(24.dp).padding(14.dp).clickable(actionStartActivity<MainActivity>()),
        ) {
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("$score", style = style(34, Color(0xFFFF8A32), true))
                Text(" / 100", style = style(13, Color(0xFFB0A398)))
            }
            Text(titre, style = style(16, Color.White, true), maxLines = 1)
            Text(sousTitre, style = style(13, Color(0xFFCBBFB4)), maxLines = 1)
            Spacer(GlanceModifier.height(8.dp))
            Text(
                "+ 1 verre d'eau ($eau)",
                GlanceModifier.background(Color(0xFFFF8A32)).cornerRadius(14.dp).padding(horizontal = 12.dp, vertical = 8.dp).clickable(actionRunCallback<AjouterVerre>()),
                style = style(13, Color(0xFF1A0A02), true),
                maxLines = 1,
            )
        }
    }

    companion object {
        suspend fun actualiser(contexte: Context) = WidgetBraise().updateAll(contexte)
    }
}

class AjouterVerre : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val depot = Depot.obtenir(context)
        depot.modifierJour(LocalDate.now()) { it.copy(eauVerres = it.eauVerres + 1) }
        depot.ecrire()
        WidgetBraise.actualiser(context)
    }
}

class RecepteurWidget : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WidgetBraise()
}
