package app.braise.domaine

import app.braise.donnees.Donnees
import app.braise.donnees.Exercice
import app.braise.donnees.Groupe
import app.braise.donnees.Muscle
import app.braise.donnees.Ressenti

/** Chaleur d'un muscle : 1 juste après l'effort, 0 une fois récupéré (72 h). */
object Recuperation {
    const val HEURES_RECUPERATION = 72.0
    /** Nombre de séries (équivalent muscle principal) qui met un muscle au maximum. */
    private const val SERIES_PLEINES = 4.0
    private const val PART_SECONDAIRE = 0.5

    fun parMuscle(donnees: Donnees, exercices: Map<String, Exercice>, maintenant: Long): Map<Muscle, Float> {
        val chaleur = mutableMapOf<Muscle, Double>()
        for (journee in donnees.jours.values) for (serie in journee.series) {
            val heures = (maintenant - serie.instant) / 3_600_000.0
            if (heures < 0 || heures >= HEURES_RECUPERATION) continue
            val exercice = exercices[serie.exercice] ?: continue
            val reste = 1 - heures / HEURES_RECUPERATION
            for (muscle in exercice.tousLesMuscles) {
                val part = if (muscle == exercice.musclePrincipal) 1.0 else PART_SECONDAIRE
                chaleur.merge(muscle, part * reste / SERIES_PLEINES, Double::plus)
            }
        }
        return Muscle.entries.associateWith { (chaleur[it] ?: 0.0).coerceIn(0.0, 1.0).toFloat() }
    }

    fun parGroupe(parMuscle: Map<Muscle, Float>): Map<Groupe, Float> =
        Groupe.entries.associateWith { groupe -> parMuscle.filterKeys { it.groupe == groupe }.values.maxOrNull() ?: 0f }

    /** Un ressenti compte 48 h, sauf si le groupe a été retravaillé depuis. */
    const val HEURES_RESSENTI = 48.0

    fun parGroupeCorrige(donnees: Donnees, exercices: Map<String, Exercice>, maintenant: Long): Map<Groupe, Float> {
        val ressentis = ressentisActifs(donnees, exercices, maintenant)
        return parGroupe(parMuscle(donnees, exercices, maintenant)).mapValues { (groupe, chaleur) ->
            val r = ressentis[groupe] ?: return@mapValues chaleur
            if (r.courbatures) maxOf(chaleur, 0.6f) else 0f
        }
    }

    fun ressentisActifs(donnees: Donnees, exercices: Map<String, Exercice>, maintenant: Long): Map<Groupe, Ressenti> {
        val derniere = mutableMapOf<Groupe, Long>()
        for (journee in donnees.jours.values) for (serie in journee.series) {
            val groupe = exercices[serie.exercice]?.musclePrincipal?.groupe ?: continue
            derniere.merge(groupe, serie.instant, ::maxOf)
        }
        return Groupe.entries.mapNotNull { g -> ressentiActif(donnees, g, derniere[g], maintenant)?.let { g to it } }.toMap()
    }

    private fun ressentiActif(donnees: Donnees, groupe: Groupe, derniereSerie: Long?, maintenant: Long): Ressenti? {
        val r = donnees.ressentis[groupe.name] ?: return null
        val heures = (maintenant - r.instant) / 3_600_000.0
        if (heures < 0 || heures >= HEURES_RESSENTI) return null
        if ((derniereSerie ?: 0L) > r.instant) return null
        return r
    }

    fun libelle(chaleur: Float): String = when {
        chaleur >= 0.6f -> "En feu"
        chaleur >= 0.25f -> "Récupère"
        chaleur > 0.05f -> "Presque prêt"
        else -> "Prêt"
    }

    /** Séries de la semaine par muscle principal (repère habituel : 10 à 20 par semaine et par groupe). */
    fun seriesParGroupe(donnees: Donnees, exercices: Map<String, Exercice>, jours: Set<String>): Map<Groupe, Int> {
        val total = mutableMapOf<Groupe, Int>()
        for (jour in jours) for (serie in donnees.jours[jour]?.series.orEmpty()) {
            val groupe = exercices[serie.exercice]?.musclePrincipal?.groupe ?: continue
            total.merge(groupe, 1, Int::plus)
        }
        return Groupe.entries.associateWith { total[it] ?: 0 }
    }
}
