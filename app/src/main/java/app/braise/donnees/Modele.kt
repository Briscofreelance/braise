package app.braise.donnees

import kotlinx.serialization.Serializable

/** Groupes musculaires (mêmes identifiants que dans assets/exercices.json). */
enum class Muscle(val id: String, val nom: String, val groupe: Groupe) {
    PECTORAUX("pectoraux", "Pectoraux", Groupe.PECTORAUX),
    DOS("dos", "Dos", Groupe.DOS),
    LOMBAIRES("lombaires", "Lombaires", Groupe.DOS),
    EPAULES("epaules", "Épaules", Groupe.EPAULES),
    BICEPS("biceps", "Biceps", Groupe.BRAS),
    TRICEPS("triceps", "Triceps", Groupe.BRAS),
    AVANT_BRAS("avant_bras", "Avant-bras", Groupe.BRAS),
    ABDOS("abdos", "Abdominaux", Groupe.ABDOS),
    OBLIQUES("obliques", "Obliques", Groupe.ABDOS),
    FESSIERS("fessiers", "Fessiers", Groupe.JAMBES),
    QUADRICEPS("quadriceps", "Quadriceps", Groupe.JAMBES),
    ISCHIOS("ischios", "Ischio-jambiers", Groupe.JAMBES),
    MOLLETS("mollets", "Mollets", Groupe.JAMBES);

    companion object {
        fun depuis(id: String): Muscle? = entries.firstOrNull { it.id == id }
    }
}

/** Groupes affichés sur le mannequin. */
enum class Groupe(val id: String, val nom: String, val titreJour: String) {
    PECTORAUX("pectoraux", "Pectoraux", "Jour pectoraux"),
    DOS("dos", "Dos", "Jour dos"),
    JAMBES("jambes", "Jambes", "Jour jambes"),
    EPAULES("epaules", "Épaules", "Jour épaules"),
    BRAS("bras", "Bras", "Jour bras"),
    ABDOS("abdos", "Abdominaux", "Jour abdos");
}

@Serializable
data class Exercice(
    val id: String,
    val nom: String,
    val chaine: String,
    val niveau: Int,
    val materiel: String,
    val muscles: List<String>,
    val principal: String,
    val mode: String = "reps",
    val repsMin: Int = 8,
    val repsMax: Int = 12,
    val met: Double = 3.8,
    val consignes: List<String> = emptyList(),
    val erreurs: List<String> = emptyList(),
    /** Identifiant du clip 3D (TalktoFit 3D Exercises, MIT) dans assets/3d, s'il y en a un. */
    val clip3d: String? = null,
) {
    /** Une piste = une chaîne de progression pour un muscle donné (la chaîne « traction » en couvre plusieurs). */
    val piste: String get() = "$chaine/$principal"
    /** Le matériel s'écrit « table+chaise » quand l'exercice en demande plusieurs ; le sol et les murs ne comptent pas. */
    fun faisableAvec(permis: Set<String>): Boolean = materiel.split("+").all { it in permis }
    /** Échauffement, étirements et cardio ne sont pas choisis comme exercices de force. */
    val force: Boolean get() = chaine != "mobilite" && chaine != "cardio"
    val enSecondes: Boolean get() = mode == "secondes"
    val musclePrincipal: Muscle get() = Muscle.depuis(principal) ?: Muscle.PECTORAUX
    val tousLesMuscles: List<Muscle> get() = (listOf(principal) + muscles).distinct().mapNotNull { Muscle.depuis(it) }
}

@Serializable
enum class Sexe { HOMME, FEMME, NON_PRECISE }

@Serializable
enum class Objectif(val nom: String) {
    MUSCLE("Prendre du muscle"),
    PERTE("Perdre du gras"),
    FORME("Être en forme"),
}

@Serializable
enum class Materiel(val nom: String) {
    RIEN("Rien"),
    CHAISE("Une chaise ou un banc"),
    TABLE("Une table solide ou un meuble lourd"),
    BARRE("Une barre de traction"),
    PORTE("Un cadre de porte solide"),
    SERVIETTE("Une serviette"),
    MARCHE("Une marche ou un escalier"),
    HALTERES("Des haltères"),
    KETTLEBELL("Une kettlebell"),
    ELASTIQUE("Un élastique de résistance"),
    CAISSE("Une caisse ou un step solide"),
    PLAQUE("Un disque de musculation"),
}

@Serializable
data class Profil(
    val joursParSemaine: Int = 4,
    val objectif: Objectif = Objectif.FORME,
    /** Nombre de pompes complètes d'affilée au test de départ. */
    val pompesMax: Int = 10,
    val materiel: List<Materiel> = listOf(Materiel.CHAISE),
    val dureeMinutes: Int = 30,
    val poidsKg: Double = 75.0,
    val tailleCm: Double = 175.0,
    val sexe: Sexe = Sexe.NON_PRECISE,
)

@Serializable
data class SerieFaite(
    val exercice: String,
    /** Répétitions, ou secondes pour les exercices tenus. */
    val valeur: Int,
    /** Instant de validation, en millisecondes. */
    val instant: Long,
)

@Serializable
data class Journee(
    /** Date ISO, ex. 2026-12-27. */
    val date: String,
    val eauVerres: Int = 0,
    val sommeilMinutes: Int = 0,
    val proteinesG: Int = 0,
    val caloriesMangees: Int = 0,
    val pas: Int = 0,
    val series: List<SerieFaite> = emptyList(),
    /** Séance figée dès la première série ou le premier changement : elle ne bouge plus de la journée. */
    val seance: SeanceFigee? = null,
)

@Serializable
data class LigneSeance(val exercice: String, val series: Int, val cible: Int)

@Serializable
data class SeanceFigee(val id: String, val titre: String, val lignes: List<LigneSeance>, val allegee: Boolean = false)

@Serializable
data class Mesure(
    val date: String,
    val poidsKg: Double? = null,
    val taille: Double? = null,
    val poitrine: Double? = null,
    val bras: Double? = null,
    val cuisse: Double? = null,
    val cou: Double? = null,
    val hanches: Double? = null,
    val photo: String? = null,
)

@Serializable
data class Reglages(
    val objectifEau: Int = 8,
    val objectifSommeilMinutes: Int = 8 * 60,
    val objectifPas: Int = 7000,
    /** Grammes de protéines par kilo de poids de corps. */
    val proteinesParKg: Double = 1.6,
    val suivreCalories: Boolean = false,
    val rappelHeure: Int? = null,
    val rappelMinute: Int = 0,
    val vibration: Boolean = true,
    /** Sons courts (série validée, fin du repos, séance finie, objectif atteint). */
    val sons: Boolean = true,
    val secondesRepos: Int = 30,
    val healthConnect: Boolean = false,
)

/**
 * Rangée sous deux sortes de clés : la piste (« pompe/pectoraux ») donne la variante en cours,
 * l'identifiant d'un exercice donne sa cible et ses réussites.
 */
@Serializable
data class Progression(
    val exercice: String,
    /** Répétitions (ou secondes) visées à la prochaine séance. */
    val cible: Int,
    /** Séances d'affilée où toutes les séries ont atteint le haut de la fourchette. */
    val reussites: Int = 0,
)

/** Ce que l'utilisateur ressent pour un groupe, qui corrige l'estimation de récupération pendant 48 h. */
@Serializable
data class Ressenti(val instant: Long, val courbatures: Boolean)

@Serializable
data class Donnees(
    val version: Int = 1,
    val profil: Profil? = null,
    val reglages: Reglages = Reglages(),
    val jours: Map<String, Journee> = emptyMap(),
    val mesures: List<Mesure> = emptyList(),
    val progressions: Map<String, Progression> = emptyMap(),
    /** Date ISO du début du programme (pour numéroter les semaines). */
    val debut: String? = null,
    /** Clé : nom du groupe (Groupe.name). */
    val ressentis: Map<String, Ressenti> = emptyMap(),
)
