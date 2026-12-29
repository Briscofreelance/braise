package app.braise.donnees

import android.content.Context
import kotlinx.serialization.json.Json

/** Exercices embarqués dans l'appli (assets/exercices.json). */
class Catalogue(val exercices: List<Exercice>) {
    val parId: Map<String, Exercice> = exercices.associateBy { it.id }

    companion object {
        private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

        fun lire(texte: String): Catalogue = Catalogue(json.decodeFromString<List<Exercice>>(texte))

        fun charger(contexte: Context): Catalogue =
            lire(contexte.assets.open("exercices.json").bufferedReader().use { it.readText() })
    }
}
