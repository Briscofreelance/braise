package app.braise

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.braise.domaine.Energie
import app.braise.domaine.Programme
import app.braise.domaine.SeancePrevue
import app.braise.donnees.Catalogue
import app.braise.donnees.Depot
import app.braise.donnees.Donnees
import app.braise.donnees.Exercice
import app.braise.donnees.Groupe
import app.braise.donnees.Journee
import app.braise.donnees.LigneSeance
import app.braise.donnees.Mesure
import app.braise.donnees.Profil
import app.braise.donnees.Reglages
import app.braise.donnees.Ressenti
import app.braise.donnees.SerieFaite
import app.braise.sons.Sons
import app.braise.rappels.Rappels
import app.braise.sante.Sante
import app.braise.widget.WidgetBraise
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class EtatAppli(application: Application) : AndroidViewModel(application) {
    private val depot = Depot.obtenir(application)
    val catalogue = Catalogue.charger(application)
    val donnees: StateFlow<Donnees> = depot.donnees

    init { Sons.precharger(application) }

    private val _jour = MutableStateFlow(LocalDate.now())
    val jour: StateFlow<LocalDate> = _jour.asStateFlow()

    /** Fin du repos en cours (millisecondes), ou null. */
    private val _finRepos = MutableStateFlow<Long?>(null)
    val finRepos: StateFlow<Long?> = _finRepos.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()
    fun messageLu() { _message.value = null }

    /** À chaque retour dans l'appli : la date a pu changer, les pas aussi. */
    fun actualiser() {
        _jour.value = LocalDate.now()
        if (donnees.value.reglages.healthConnect) lireSante()
    }

    fun terminerAccueil(profil: Profil) = depot.modifier {
        it.copy(
            profil = profil,
            debut = it.debut ?: LocalDate.now().toString(),
            mesures = it.mesures.ifEmpty { listOf(Mesure(LocalDate.now().toString(), poidsKg = profil.poidsKg)) },
        )
    }

    fun changerProfil(profil: Profil) = depot.modifier { it.copy(profil = profil) }

    fun changerReglages(f: (Reglages) -> Reglages) {
        depot.modifier { it.copy(reglages = f(it.reglages)) }
        Rappels.programmer(getApplication(), donnees.value.reglages)
    }

    private fun jourActuel(f: (Journee) -> Journee) {
        _jour.value = LocalDate.now()
        depot.modifierJour(_jour.value, f)
        rafraichirWidget()
    }

    /** courbatures = true / false ; null efface le ressenti. */
    fun ressenti(groupe: Groupe, courbatures: Boolean?) = depot.modifier { d ->
        d.copy(ressentis = if (courbatures == null) d.ressentis - groupe.name else d.ressentis + (groupe.name to Ressenti(System.currentTimeMillis(), courbatures)))
    }

    fun eau(delta: Int) = avecObjectif({ it.eauVerres }, donnees.value.reglages.objectifEau) { it.copy(eauVerres = (it.eauVerres + delta).coerceIn(0, 30)) }
    fun sommeil(minutes: Int) = avecObjectif({ it.sommeilMinutes }, donnees.value.reglages.objectifSommeilMinutes) { it.copy(sommeilMinutes = minutes.coerceIn(0, 16 * 60)) }
    fun proteines(delta: Int) = avecObjectif({ it.proteinesG }, objectifProteines(donnees.value)) { it.copy(proteinesG = (it.proteinesG + delta).coerceIn(0, 500)) }
    fun calories(delta: Int) = jourActuel { it.copy(caloriesMangees = (it.caloriesMangees + delta).coerceIn(0, 15000)) }
    /** Joue le son d'objectif au moment où l'habitude franchit son objectif du jour. */
    private fun avecObjectif(lire: (Journee) -> Int, objectif: Int, f: (Journee) -> Journee) {
        val avant = donnees.value.jours[LocalDate.now().toString()]?.let(lire) ?: 0
        jourActuel(f)
        val apres = donnees.value.jours[LocalDate.now().toString()]?.let(lire) ?: 0
        if (objectif > 0 && avant < objectif && apres >= objectif) Sons.jouer(getApplication(), Sons.Son.OBJECTIF)
    }

    fun pas(total: Int) = jourActuel { it.copy(pas = total.coerceIn(0, 200_000)) }

    fun seance(): SeancePrevue? = Programme.seance(donnees.value, catalogue, LocalDate.now())

    fun validerSerie(exercice: Exercice, valeur: Int) {
        val seance = seance() ?: return
        val prevu = seance.exercices.firstOrNull { it.exercice.id == exercice.id } ?: return
        val dejaFaites = donnees.value.jours[LocalDate.now().toString()]?.series.orEmpty().count { it.exercice == exercice.id }
        if (dejaFaites >= prevu.series) return
        jourActuel {
            it.copy(
                series = it.series + SerieFaite(exercice.id, valeur, System.currentTimeMillis()),
                seance = it.seance ?: Programme.figer(seance),
            )
        }
        if (dejaFaites + 1 == prevu.series && !seance.allegee) progresser(exercice)
        val restantes = seance.totalSeries - (donnees.value.jours[LocalDate.now().toString()]?.series?.size ?: 0)
        Sons.jouer(getApplication(), if (restantes > 0) Sons.Son.SERIE else Sons.Son.SEANCE)
        if (restantes > 0) demarrerRepos(donnees.value.reglages.secondesRepos) else arreterRepos()
    }

    private fun progresser(exercice: Exercice) = depot.modifier { d ->
        val profil = d.profil ?: return@modifier d
        val valeurs = d.jours[LocalDate.now().toString()]?.series.orEmpty().filter { it.exercice == exercice.id }.map { it.valeur }
        val apres = Programme.apresSeance(exercice, valeurs, d.progressions, catalogue.exercices, Programme.materielPossible(profil))
        val nouvelle = apres[exercice.piste]?.exercice
        if (nouvelle != null && nouvelle != d.progressions[exercice.piste]?.exercice) {
            catalogue.parId[nouvelle]?.let {
                _message.value = if (it.niveau > exercice.niveau) "Niveau gagné : prochaine fois, ${it.nom.lowercase()}." else "La prochaine fois, on repart sur ${it.nom.lowercase()}."
            }
        }
        d.copy(progressions = apres)
    }

    fun annulerDerniereSerie() {
        jourActuel { it.copy(series = it.series.dropLast(1)) }
        arreterRepos()
    }

    fun remplacer(ancien: Exercice, nouveau: Exercice) {
        val seance = seance() ?: return
        val figee = Programme.figer(seance)
        val lignes = figee.lignes.map {
            if (it.exercice == ancien.id) LigneSeance(nouveau.id, it.series, Programme.cible(nouveau, donnees.value.progressions)) else it
        }
        jourActuel { it.copy(seance = figee.copy(lignes = lignes)) }
    }

    fun choisirSeance(id: String) {
        val seance = Programme.seanceLibre(id, donnees.value, catalogue.exercices) ?: return
        jourActuel { it.copy(seance = Programme.figer(seance)) }
    }

    fun demarrerRepos(secondes: Int) {
        val fin = System.currentTimeMillis() + secondes * 1000L
        _finRepos.value = fin
        Rappels.programmerRepos(getApplication(), fin)
    }

    fun prolongerRepos(secondes: Int) {
        val fin = maxOf(_finRepos.value ?: 0, System.currentTimeMillis()) + secondes * 1000L
        _finRepos.value = fin
        Rappels.programmerRepos(getApplication(), fin)
    }

    fun arreterRepos() {
        _finRepos.value = null
        Rappels.annulerRepos(getApplication())
    }

    /** Le minuteur est arrivé au bout : on le retire de l'écran, l'alarme fait vibrer. */
    fun reposTermine() { _finRepos.value = null }

    fun ajouterMesure(mesure: Mesure) = depot.modifier { d ->
        val ancienne = d.mesures.firstOrNull { it.date == mesure.date }
        val fusion = if (ancienne == null) mesure else Mesure(
            mesure.date, mesure.poidsKg ?: ancienne.poidsKg, mesure.taille ?: ancienne.taille, mesure.poitrine ?: ancienne.poitrine,
            mesure.bras ?: ancienne.bras, mesure.cuisse ?: ancienne.cuisse, mesure.cou ?: ancienne.cou, mesure.hanches ?: ancienne.hanches,
            mesure.photo ?: ancienne.photo,
        )
        val mesures = (d.mesures.filter { it.date != mesure.date } + fusion).sortedBy { it.date }
        val poids = mesures.lastOrNull { it.poidsKg != null }?.poidsKg
        d.copy(mesures = mesures, profil = d.profil?.let { p -> if (poids != null) p.copy(poidsKg = poids) else p })
    }

    fun supprimerMesure(date: String) = depot.modifier { d -> d.copy(mesures = d.mesures.filter { it.date != date }) }

    fun dossierPhotos(): File = File(getApplication<Application>().filesDir, "photos").apply { mkdirs() }

    fun ajouterPhoto(source: Uri) = viewModelScope.launch {
        val nom = "${System.currentTimeMillis()}.jpg"
        val copiee = withContext(Dispatchers.IO) {
            runCatching {
                getApplication<Application>().contentResolver.openInputStream(source)!!.use { e -> File(dossierPhotos(), nom).outputStream().use { e.copyTo(it) } }
            }.isSuccess
        }
        if (copiee) ajouterMesure(Mesure(LocalDate.now().toString(), photo = nom)) else _message.value = "Photo illisible."
    }

    fun exporter(cible: Uri) = viewModelScope.launch {
        val ok = withContext(Dispatchers.IO) {
            runCatching { getApplication<Application>().contentResolver.openOutputStream(cible, "wt")!!.use { it.write(depot.exporter().toByteArray()) } }.isSuccess
        }
        _message.value = if (ok) "Sauvegarde enregistrée (sans les photos)." else "La sauvegarde a échoué."
    }

    fun importer(source: Uri) = viewModelScope.launch {
        val ok = withContext(Dispatchers.IO) {
            runCatching { depot.importer(getApplication<Application>().contentResolver.openInputStream(source)!!.use { String(it.readBytes()) }) }.isSuccess
        }
        _message.value = if (ok) "Données restaurées." else "Ce fichier n'est pas une sauvegarde Braise."
    }

    /** Efface tout : données, photos, rappels. Les sauvegardes enregistrées par l'utilisateur ne sont pas touchées. */
    fun toutEffacer() {
        arreterRepos()
        depot.toutEffacer()
        Rappels.programmer(getApplication(), Reglages())
        dossierPhotos().deleteRecursively()
        rafraichirWidget()
        _message.value = "Appli remise à zéro."
    }

    fun santeAutorisee(accordee: Boolean) {
        changerReglages { it.copy(healthConnect = accordee) }
        if (accordee) lireSante() else _message.value = "Accès aux pas refusé. Tu peux les saisir à la main."
    }

    private fun lireSante() = viewModelScope.launch {
        val lu = Sante.lireJour(getApplication(), LocalDate.now())
        if (lu.pas == null && lu.sommeilMinutes == null) return@launch
        jourActuel {
            it.copy(
                pas = lu.pas ?: it.pas,
                // Une nuit déjà saisie à la main n'est pas remplacée.
                sommeilMinutes = if (it.sommeilMinutes == 0) lu.sommeilMinutes ?: 0 else it.sommeilMinutes,
            )
        }
    }

    private fun rafraichirWidget() = viewModelScope.launch { runCatching { depot.ecrire(); WidgetBraise.actualiser(getApplication()) } }

    fun objectifProteines(d: Donnees): Int = d.profil?.let { Energie.objectifProteines(it, d.reglages) } ?: 100
}
