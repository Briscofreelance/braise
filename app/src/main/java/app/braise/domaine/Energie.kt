package app.braise.domaine

import app.braise.donnees.Exercice
import app.braise.donnees.Objectif
import app.braise.donnees.Profil
import app.braise.donnees.Reglages
import app.braise.donnees.SerieFaite

/**
 * Dépense estimée. kcal/min = MET × 3,5 × poids / 200. On retire 1 MET (ce que le corps
 * brûlerait de toute façon au repos) pour ne pas gonfler le chiffre.
 */
object Energie {
    const val SECONDES_PAR_REPETITION = 4
    private const val MET_REPOS_ENTRE_SERIES = 1.8

    fun kcalParMinute(metNet: Double, poidsKg: Double): Double = metNet.coerceAtLeast(0.0) * 3.5 * poidsKg / 200

    fun kcalSeances(series: List<SerieFaite>, exercices: Map<String, Exercice>, poidsKg: Double, secondesRepos: Int): Int {
        var total = 0.0
        for (serie in series) {
            val exercice = exercices[serie.exercice] ?: continue
            val minutes = (if (exercice.enSecondes) serie.valeur else serie.valeur * SECONDES_PAR_REPETITION) / 60.0
            total += kcalParMinute(exercice.met - 1, poidsKg) * minutes
            total += kcalParMinute(MET_REPOS_ENTRE_SERIES - 1, poidsKg) * secondesRepos / 60.0
        }
        return Math.round(total).toInt()
    }

    /** Marche : foulée ≈ 0,414 × taille ; coût net ≈ 0,5 kcal par kg et par km. */
    fun kcalPas(pas: Int, poidsKg: Double, tailleCm: Double): Int {
        val km = pas * 0.414 * tailleCm / 100_000
        return Math.round(0.5 * poidsKg * km).toInt()
    }

    /** Objectif de protéines arrondi à 5 g. */
    fun objectifProteines(profil: Profil, reglages: Reglages): Int {
        val parKg = if (profil.objectif == Objectif.PERTE) maxOf(reglages.proteinesParKg, 1.8) else reglages.proteinesParKg
        return (Math.round(profil.poidsKg * parKg / 5) * 5).toInt()
    }
}
