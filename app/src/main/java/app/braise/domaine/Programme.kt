package app.braise.domaine

import app.braise.donnees.Catalogue
import app.braise.donnees.Donnees
import app.braise.donnees.Exercice
import app.braise.donnees.Groupe
import app.braise.donnees.Materiel
import app.braise.donnees.Muscle
import app.braise.donnees.Profil
import app.braise.donnees.LigneSeance
import app.braise.donnees.Progression
import app.braise.donnees.SeanceFigee
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Un exercice inscrit dans une séance, avec le nombre de séries et la cible par série. */
data class ExercicePrevu(val exercice: Exercice, val series: Int, val cible: Int)

data class SeancePrevue(
    val id: String,
    val titre: String,
    val sousTitre: String,
    val groupes: List<Groupe>,
    val exercices: List<ExercicePrevu>,
    val allegee: Boolean = false,
) {
    val totalSeries: Int get() = exercices.sumOf { it.series }
}

/** Modèle de séance : liste de muscles visés, dans l'ordre d'exécution. */
private data class Modele(val id: String, val titre: String, val sousTitre: String, val muscles: List<Muscle>, val seriesImposees: Int? = null)

private val PECTORAUX = Modele("pectoraux", "Jour pectoraux", "Pousser, triceps et abdos", listOf(Muscle.PECTORAUX, Muscle.PECTORAUX, Muscle.TRICEPS, Muscle.ABDOS, Muscle.PECTORAUX))
private val DOS = Modele("dos", "Jour dos", "Tirer, bas du dos et biceps", listOf(Muscle.DOS, Muscle.DOS, Muscle.LOMBAIRES, Muscle.BICEPS, Muscle.DOS))
private val JAMBES = Modele("jambes", "Jour jambes", "Cuisses, fessiers et mollets", listOf(Muscle.QUADRICEPS, Muscle.FESSIERS, Muscle.ISCHIOS, Muscle.QUADRICEPS, Muscle.MOLLETS))
private val EPAULES = Modele("epaules", "Jour épaules", "Épaules et obliques", listOf(Muscle.EPAULES, Muscle.EPAULES, Muscle.OBLIQUES, Muscle.PECTORAUX, Muscle.LOMBAIRES))
private val BRAS = Modele("bras", "Jour bras", "Bras et abdos", listOf(Muscle.TRICEPS, Muscle.BICEPS, Muscle.ABDOS, Muscle.TRICEPS, Muscle.OBLIQUES))
private val CORPS_A = Modele("corps_a", "Corps entier A", "Tout le corps, un peu de tout", listOf(Muscle.PECTORAUX, Muscle.DOS, Muscle.QUADRICEPS, Muscle.ABDOS, Muscle.FESSIERS))
private val CORPS_B = Modele("corps_b", "Corps entier B", "Tout le corps, autres variantes", listOf(Muscle.QUADRICEPS, Muscle.EPAULES, Muscle.DOS, Muscle.ISCHIOS, Muscle.OBLIQUES))
private val CORPS_C = Modele("corps_c", "Corps entier C", "Tout le corps, dernier de la semaine", listOf(Muscle.PECTORAUX, Muscle.FESSIERS, Muscle.DOS, Muscle.MOLLETS, Muscle.ABDOS))
private val HAUT = Modele("haut", "Haut du corps", "Pousser et tirer", listOf(Muscle.PECTORAUX, Muscle.DOS, Muscle.EPAULES, Muscle.DOS, Muscle.TRICEPS))
private val BAS = Modele("bas", "Bas du corps", "Jambes et abdos", listOf(Muscle.QUADRICEPS, Muscle.FESSIERS, Muscle.ABDOS, Muscle.ISCHIOS, Muscle.MOLLETS))
private val POUSSER = Modele("pousser", "Pousser", "Pectoraux, épaules, triceps", listOf(Muscle.PECTORAUX, Muscle.EPAULES, Muscle.PECTORAUX, Muscle.TRICEPS, Muscle.ABDOS))
/** Jour chargé : trois exercices, deux séries chacun, soit une dizaine de minutes avec les repos. */
private val EXPRESS = Modele("express", "Séance express, 10 min", "Haut, bas et dos, deux séries chacun", listOf(Muscle.PECTORAUX, Muscle.QUADRICEPS, Muscle.DOS), seriesImposees = 6)
private val TIRER = Modele("tirer", "Tirer", "Dos et biceps", listOf(Muscle.DOS, Muscle.LOMBAIRES, Muscle.DOS, Muscle.BICEPS, Muscle.OBLIQUES))

private const val DOS_AU_SOL = "dos_sol/dos"

object Programme {
    private val calendrier: Map<Int, List<Pair<DayOfWeek, Modele>>> = mapOf(
        2 to listOf(DayOfWeek.MONDAY to CORPS_A, DayOfWeek.THURSDAY to CORPS_B),
        3 to listOf(DayOfWeek.MONDAY to CORPS_A, DayOfWeek.WEDNESDAY to CORPS_B, DayOfWeek.FRIDAY to CORPS_C),
        4 to listOf(DayOfWeek.MONDAY to HAUT, DayOfWeek.TUESDAY to BAS, DayOfWeek.THURSDAY to HAUT, DayOfWeek.FRIDAY to BAS),
        5 to listOf(DayOfWeek.MONDAY to PECTORAUX, DayOfWeek.TUESDAY to DOS, DayOfWeek.WEDNESDAY to JAMBES, DayOfWeek.THURSDAY to EPAULES, DayOfWeek.FRIDAY to BRAS),
        6 to listOf(DayOfWeek.MONDAY to POUSSER, DayOfWeek.TUESDAY to TIRER, DayOfWeek.WEDNESDAY to JAMBES, DayOfWeek.THURSDAY to POUSSER, DayOfWeek.FRIDAY to TIRER, DayOfWeek.SATURDAY to JAMBES),
    )

    /** Semaine numérotée à partir de 1. */
    fun numeroSemaine(debut: LocalDate, jour: LocalDate): Int {
        val lundi = debut.with(DayOfWeek.MONDAY)
        return (ChronoUnit.DAYS.between(lundi, jour).coerceAtLeast(0) / 7).toInt() + 1
    }

    /** Une semaine sur cinq est allégée : on garde le geste, on baisse le volume. */
    fun semaineAllegee(numero: Int): Boolean = numero % 5 == 0

    fun joursEntrainement(jours: Int): List<DayOfWeek> = calendrier.getValue(jours.coerceIn(2, 6)).map { it.first }

    fun seanceDuJour(donnees: Donnees, exercices: List<Exercice>, jour: LocalDate): SeancePrevue? {
        val profil = donnees.profil ?: return null
        val (_, modele) = calendrier.getValue(profil.joursParSemaine.coerceIn(2, 6)).firstOrNull { it.first == jour.dayOfWeek } ?: return null
        val debut = donnees.debut?.let(LocalDate::parse) ?: jour
        if (jour.isBefore(debut)) return null
        val semaine = numeroSemaine(debut, jour)
        return construire(modele, profil, donnees.progressions, exercices, semaineAllegee(semaine), semaine)
    }

    /** Séance réelle d'un jour : celle qui a été figée, sinon celle du programme. */
    fun seance(donnees: Donnees, catalogue: Catalogue, jour: LocalDate): SeancePrevue? {
        val figee = donnees.jours[jour.toString()]?.seance ?: return seanceDuJour(donnees, catalogue.exercices, jour)
        val prevus = figee.lignes.mapNotNull { l -> catalogue.parId[l.exercice]?.let { ExercicePrevu(it, l.series, l.cible) } }
        return SeancePrevue(figee.id, figee.titre, "", prevus.map { it.exercice.musclePrincipal.groupe }.distinct(), prevus, figee.allegee)
    }

    fun figer(s: SeancePrevue) = SeanceFigee(s.id, s.titre, s.exercices.map { LigneSeance(it.exercice.id, it.series, it.cible) }, s.allegee)

    /** Séance libre, choisie à la main un jour de repos. */
    fun seanceLibre(id: String, donnees: Donnees, exercices: List<Exercice>): SeancePrevue? {
        val profil = donnees.profil ?: return null
        val modele = tous.firstOrNull { it.id == id } ?: return null
        return construire(modele, profil, donnees.progressions, exercices, allegee = false)
    }

    val titres: List<Pair<String, String>> get() = tous.map { it.id to it.titre }
    private val tous = listOf(EXPRESS, PECTORAUX, DOS, JAMBES, EPAULES, BRAS, CORPS_A, CORPS_B, CORPS_C, HAUT, BAS, POUSSER, TIRER)

    private fun construire(
        modele: Modele,
        profil: Profil,
        progressions: Map<String, Progression>,
        exercices: List<Exercice>,
        allegee: Boolean,
        semaine: Int = 1,
    ): SeancePrevue {
        val total = modele.seriesImposees ?: nombreSeries(profil.dureeMinutes).let { if (allegee) (it * 0.6).toInt().coerceAtLeast(4) else it }
        val nbExercices = if (modele.seriesImposees != null) modele.muscles.size else (total / 3).coerceIn(2, modele.muscles.size)
        val vus = mutableMapOf<Muscle, Int>()
        val choisis = mutableListOf<Exercice>()
        for (muscle in modele.muscles) {
            if (choisis.size == nbExercices) break
            val rang = vus.getOrDefault(muscle, 0)
            vus[muscle] = rang + 1
            val exercice = choisir(muscle, rang, profil, progressions, exercices, choisis, semaine) ?: continue
            choisis += exercice
        }
        val base = if (choisis.isEmpty()) 0 else total / choisis.size
        val reste = if (choisis.isEmpty()) 0 else total % choisis.size
        val prevus = choisis.mapIndexed { i, exercice ->
            val series = (base + if (i < reste) 1 else 0).coerceIn(2, 5)
            ExercicePrevu(exercice, series, cible(exercice, progressions))
        }
        return SeancePrevue(
            id = modele.id,
            titre = modele.titre,
            sousTitre = modele.sousTitre,
            groupes = choisis.map { it.musclePrincipal.groupe }.distinct(),
            exercices = prevus,
            allegee = allegee,
        )
    }

    fun nombreSeries(dureeMinutes: Int): Int = (dureeMinutes / 2.5).toInt().coerceIn(6, 20)

    /** Niveau de départ (1 à 6) d'après le nombre de pompes d'affilée. */
    fun niveauDepart(pompesMax: Int): Int = when {
        pompesMax <= 0 -> 1
        pompesMax <= 5 -> 2
        pompesMax <= 15 -> 3
        pompesMax <= 30 -> 4
        pompesMax <= 50 -> 5
        else -> 6
    }

    fun materielPossible(profil: Profil): Set<String> = buildSet {
        add("aucun")
        if (Materiel.CHAISE in profil.materiel) add("chaise")
        if (Materiel.TABLE in profil.materiel) add("table")
        if (Materiel.BARRE in profil.materiel) add("barre")
        if (Materiel.PORTE in profil.materiel) add("porte")
        if (Materiel.SERVIETTE in profil.materiel) add("serviette")
        if (Materiel.MARCHE in profil.materiel) add("marche")
        if (Materiel.HALTERES in profil.materiel) add("halteres")
        if (Materiel.KETTLEBELL in profil.materiel) add("kettlebell")
        if (Materiel.ELASTIQUE in profil.materiel) add("elastique")
        if (Materiel.CAISSE in profil.materiel) add("caisse")
        if (Materiel.PLAQUE in profil.materiel) add("plaque")
    }

    /** Chaque semaine, on passe à la piste suivante du muscle et à une autre variante de même niveau : tout le catalogue finit par servir. */
    private fun choisir(
        muscle: Muscle,
        rang: Int,
        profil: Profil,
        progressions: Map<String, Progression>,
        exercices: List<Exercice>,
        dejaChoisis: List<Exercice>,
        semaine: Int,
    ): Exercice? {
        val permis = materielPossible(profil)
        val chaines = exercices
            .filter { it.force && it.musclePrincipal == muscle && it.faisableAvec(permis) && it !in dejaChoisis }
            .groupBy { it.piste }
            .toList()
            // À plat ventre, le dos travaille moins qu'en tirant : seulement si rien ne permet de tirer.
            .let { pistes -> pistes.filterNot { it.first == DOS_AU_SOL }.ifEmpty { pistes } }
            .sortedWith(compareByDescending<Pair<String, List<Exercice>>> { it.second.size }.thenBy { it.first })
        if (chaines.isEmpty()) return null
        // Une variante ne change qu'après un tour complet des pistes, sinon les deux rotations se calent et en oublient.
        val tour = (semaine - 1) / chaines.size
        val (piste, variantes) = chaines[(rang + semaine - 1) % chaines.size]
        val enCours = progressions[piste]?.let { p -> variantes.firstOrNull { it.id == p.exercice } }
        if (enCours != null) return variantes.tournante(enCours.niveau, tour)
        // Hors poussée, on démarre un cran plus bas : les pompes ne disent rien des tractions.
        val pousser = muscle in setOf(Muscle.PECTORAUX, Muscle.TRICEPS, Muscle.EPAULES)
        val niveau = (niveauDepart(profil.pompesMax) - if (pousser) 0 else 1).coerceIn(1, if (pousser) 6 else 4)
        val depart = variantes.filter { it.niveau <= niveau }.maxOfOrNull { it.niveau } ?: variantes.minOf { it.niveau }
        return variantes.tournante(depart, tour)
    }

    private fun List<Exercice>.tournante(niveau: Int, tour: Int): Exercice =
        filter { it.niveau == niveau }.let { it[tour % it.size] }

    fun cible(exercice: Exercice, progressions: Map<String, Progression>): Int =
        progressions[exercice.id]?.cible?.coerceIn(1, exercice.repsMax) ?: exercice.repsMin

    /**
     * Double progression : on monte en répétitions jusqu'au haut de la fourchette, puis on passe
     * à la variante plus dure après deux séances réussies d'affilée.
     */
    fun apresSeance(
        exercice: Exercice,
        valeurs: List<Int>,
        progressions: Map<String, Progression>,
        exercices: List<Exercice>,
        materiel: Set<String>,
    ): Map<String, Progression> {
        if (valeurs.isEmpty()) return progressions
        val actuelle = progressions[exercice.id] ?: Progression(exercice.id, exercice.repsMin)
        val piste = exercices.filter { it.piste == exercice.piste && it.faisableAvec(materiel) }.sortedBy { it.niveau }
        val plusDur = piste.firstOrNull { it.niveau > exercice.niveau }
        val plusFacile = piste.lastOrNull { it.niveau < exercice.niveau }
        val enCours = progressions[exercice.piste]?.let { p -> piste.firstOrNull { it.id == p.exercice } }
        val reussie = valeurs.all { it >= exercice.repsMax }
        val tropDur = valeurs.max() < exercice.repsMin * 0.6

        if (reussie) {
            val reussites = actuelle.reussites + 1
            val suivi = progressions + (exercice.id to actuelle.copy(cible = exercice.repsMax, reussites = reussites))
            val monte = reussites >= 2 && plusDur != null && plusDur.niveau > (enCours?.niveau ?: 0)
            return if (monte) suivi + (exercice.piste to Progression(plusDur!!.id, plusDur.repsMin)) else suivi
        }
        if (tropDur && plusFacile != null && (enCours == null || enCours.niveau == exercice.niveau)) {
            return progressions + (exercice.piste to Progression(plusFacile.id, plusFacile.repsMin)) +
                (exercice.id to actuelle.copy(cible = exercice.repsMin, reussites = 0))
        }
        val pas = if (exercice.enSecondes) 5 else 1
        val cible = if (valeurs.average() >= actuelle.cible) actuelle.cible + pas else actuelle.cible
        return progressions + (exercice.id to actuelle.copy(cible = cible.coerceIn(1, exercice.repsMax), reussites = 0))
    }
}
