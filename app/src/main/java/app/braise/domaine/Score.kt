package app.braise.domaine

import app.braise.donnees.Donnees
import app.braise.donnees.Journee
import app.braise.donnees.Reglages
import java.time.LocalDate

/** Part de chaque habitude dans le score du jour (total 100). */
data class Repartition(val seance: Int, val eau: Int, val sommeil: Int, val proteines: Int, val pas: Int)

data class ScoreJour(val total: Int, val seance: Float, val eau: Float, val sommeil: Float, val proteines: Float, val pas: Float)

object Score {
    val ENTRAINEMENT = Repartition(seance = 50, eau = 10, sommeil = 15, proteines = 15, pas = 10)
    val REPOS = Repartition(seance = 0, eau = 20, sommeil = 30, proteines = 25, pas = 25)

    fun calculer(journee: Journee, reglages: Reglages, objectifProteines: Int, seriesPrevues: Int): ScoreJour {
        val parts = if (seriesPrevues > 0) ENTRAINEMENT else REPOS
        val seance = if (seriesPrevues > 0) (journee.series.size.toFloat() / seriesPrevues).coerceIn(0f, 1f) else 0f
        val eau = fraction(journee.eauVerres, reglages.objectifEau)
        val sommeil = fraction(journee.sommeilMinutes, reglages.objectifSommeilMinutes)
        val proteines = fraction(journee.proteinesG, objectifProteines)
        val pas = fraction(journee.pas, reglages.objectifPas)
        val total = parts.seance * seance + parts.eau * eau + parts.sommeil * sommeil + parts.proteines * proteines + parts.pas * pas
        return ScoreJour(Math.round(total), seance, eau, sommeil, proteines, pas)
    }

    private fun fraction(fait: Int, objectif: Int): Float = if (objectif <= 0) 0f else (fait.toFloat() / objectif).coerceIn(0f, 1f)

    /**
     * Jours d'affilée. Un jour d'entraînement compte si la moitié des séries est faite ;
     * un jour de repos ne casse jamais la série et compte s'il a été rempli.
     * Aujourd'hui n'est jamais compté contre l'utilisateur tant que la journée n'est pas finie.
     */
    fun joursDAffilee(donnees: Donnees, aujourdhui: LocalDate, prevues: (LocalDate) -> Int): Int {
        val premier = donnees.jours.keys.minOrNull()?.let(LocalDate::parse) ?: return 0
        var total = 0
        var jour = aujourdhui
        while (!jour.isBefore(premier)) {
            val journee = donnees.jours[jour.toString()]
            val attendues = prevues(jour)
            val tenu = when {
                attendues > 0 -> (journee?.series?.size ?: 0) * 2 >= attendues
                else -> journee != null && (journee.series.isNotEmpty() || journee.eauVerres > 0 || journee.sommeilMinutes > 0 || journee.proteinesG > 0)
            }
            when {
                tenu -> total++
                jour == aujourdhui || attendues == 0 -> Unit
                else -> return total
            }
            jour = jour.minusDays(1)
        }
        return total
    }
}
