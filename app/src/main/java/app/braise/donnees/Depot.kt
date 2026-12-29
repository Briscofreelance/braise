package app.braise.donnees

import android.content.Context
import android.util.AtomicFile
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json

/**
 * Toutes les données tiennent dans un fichier JSON privé de l'appli. Rien ne part sur Internet.
 * L'écriture passe par un fichier temporaire : une coupure ne peut pas abîmer la sauvegarde.
 */
class Depot private constructor(private val fichier: AtomicFile) {
    private val _donnees = MutableStateFlow(lireFichier())
    val donnees: StateFlow<Donnees> = _donnees.asStateFlow()

    private val portee = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val verrou = Mutex()

    fun modifier(transformer: (Donnees) -> Donnees) {
        _donnees.update(transformer)
        portee.launch { ecrire() }
    }

    fun modifierJour(jour: LocalDate, transformer: (Journee) -> Journee) = modifier { d ->
        val cle = jour.toString()
        d.copy(jours = d.jours + (cle to transformer(d.jours[cle] ?: Journee(cle))))
    }

    /** Écriture immédiate (widget, rappels) : à appeler hors du fil principal. */
    suspend fun ecrire() = verrou.withLock {
        val flux = fichier.startWrite()
        try {
            flux.write(json.encodeToString(Donnees.serializer(), _donnees.value).toByteArray())
            fichier.finishWrite(flux)
        } catch (e: Exception) {
            fichier.failWrite(flux)
            throw e
        }
    }

    fun exporter(): String = joli.encodeToString(Donnees.serializer(), _donnees.value)

    /** Remise à zéro : l'appli repart comme à la première ouverture. */
    fun toutEffacer() = modifier { Donnees() }

    /** Remplace tout par une sauvegarde ; lève une exception si le fichier n'est pas valide. */
    fun importer(texte: String) {
        val lues = json.decodeFromString(Donnees.serializer(), texte)
        modifier { lues }
    }

    private fun lireFichier(): Donnees = try {
        json.decodeFromString(Donnees.serializer(), String(fichier.readFully()))
    } catch (_: java.io.FileNotFoundException) {
        Donnees()
    } catch (e: Exception) {
        // Fichier illisible : on le garde de côté au lieu de l'écraser en silence.
        fichier.baseFile.let { it.copyTo(File(it.parentFile, "braise-illisible-${System.currentTimeMillis()}.json"), overwrite = true) }
        Donnees()
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; coerceInputValues = true }
        private val joli = Json { prettyPrint = true; encodeDefaults = true }

        @Volatile private var instance: Depot? = null

        fun obtenir(contexte: Context): Depot = instance ?: synchronized(this) {
            instance ?: Depot(AtomicFile(File(contexte.applicationContext.filesDir, "braise.json"))).also { instance = it }
        }
    }
}
