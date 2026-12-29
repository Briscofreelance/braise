package app.braise.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.braise.donnees.Materiel
import app.braise.donnees.Objectif
import app.braise.donnees.Profil
import app.braise.donnees.Sexe

private const val QUESTIONS = 6

/** Six questions, puis le programme est prêt. Sert aussi à refaire son programme. */
@Composable
fun Accueil(terminer: (Profil) -> Unit, depart: Profil = Profil(), annuler: (() -> Unit)? = null) {
    var etape by remember { mutableIntStateOf(0) }
    var profil by remember { mutableStateOf(depart) }
    var poids by remember { mutableStateOf(if (annuler != null) depart.poidsKg.toString().removeSuffix(".0") else "") }
    var taille by remember { mutableStateOf(if (annuler != null) depart.tailleCm.toString().removeSuffix(".0") else "") }
    BackHandler(etape > 0 || annuler != null) { if (etape > 0) etape-- else annuler?.invoke() }
    val kg = poids.replace(',', '.').toDoubleOrNull()?.takeIf { it in 30.0..250.0 }
    val cm = taille.replace(',', '.').toDoubleOrNull()?.takeIf { it in 120.0..230.0 }

    Column(
        Modifier.fillMaxSize().background(Color(0x99070504)).systemBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(20.dp),
        Arrangement.spacedBy(12.dp),
    ) {
        Note("Question ${etape + 1} sur $QUESTIONS")
        Jauge((etape + 1f) / QUESTIONS, Modifier.fillMaxWidth())
        val large = Modifier.fillMaxWidth()
        @Composable fun question(texte: String) = Text(texte, color = Braise.Blanc, style = MaterialTheme.typography.headlineLarge)
        when (etape) {
            0 -> {
                question("Combien de jours par semaine ?")
                listOf(2 to "Corps entier, idéal pour reprendre", 3 to "Corps entier, le meilleur départ", 4 to "Haut et bas du corps, deux fois", 5 to "Un muscle par jour : pectoraux, dos, jambes, épaules, bras", 6 to "Pousser, tirer, jambes, deux fois").forEach { (n, t) ->
                    Choix("$n jours", profil.joursParSemaine == n, { profil = profil.copy(joursParSemaine = n) }, large, t)
                }
            }
            1 -> {
                question("Quel est ton objectif ?")
                Objectif.entries.forEach { o -> Choix(o.nom, profil.objectif == o, { profil = profil.copy(objectif = o) }, large) }
            }
            2 -> {
                question("Combien de pompes propres d'affilée ?")
                Note("Mains au sol, corps droit. Une estimation suffit, l'appli s'ajuste ensuite toute seule.")
                listOf(0 to "Aucune pour l'instant", 5 to "1 à 5", 15 to "6 à 15", 30 to "16 à 30", 50 to "31 à 50", 60 to "Plus de 50").forEach { (n, t) ->
                    Choix(t, profil.pompesMax == n, { profil = profil.copy(pompesMax = n) }, large)
                }
            }
            3 -> {
                question("De quoi disposes-tu ?")
                Materiel.entries.filter { it != Materiel.RIEN }.forEach { m ->
                    val la = m in profil.materiel
                    Choix(m.nom, la, { profil = profil.copy(materiel = if (la) profil.materiel - m else profil.materiel + m) }, large)
                }
                Note("Rien de tout ça ? Continue sans cocher : tu n'auras que des exercices au sol et contre un mur. Le dos et les biceps se travaillent en tirant, donc ils progressent bien moins vite sans table, porte ou barre.")
            }
            4 -> {
                question("Combien de temps par séance ?")
                listOf(15, 30, 45, 60).forEach { d -> Choix("$d minutes", profil.dureeMinutes == d, { profil = profil.copy(dureeMinutes = d) }, large) }
            }
            else -> {
                question("Ton poids et ta taille ?")
                val clavier = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                OutlinedTextField(poids, { poids = it.take(5) }, large, label = { Text("Poids (kg)") }, isError = poids.isNotEmpty() && kg == null, keyboardOptions = clavier, singleLine = true)
                OutlinedTextField(taille, { taille = it.take(5) }, large, label = { Text("Taille (cm)") }, isError = taille.isNotEmpty() && cm == null, keyboardOptions = clavier, singleLine = true)
                Row(large, Arrangement.spacedBy(8.dp)) {
                    listOf(Sexe.HOMME to "Homme", Sexe.FEMME to "Femme", Sexe.NON_PRECISE to "Passer").forEach { (s, t) ->
                        Choix(t, profil.sexe == s, { profil = profil.copy(sexe = s) }, Modifier.weight(1f))
                    }
                }
                Note("Sert à l'objectif de protéines et aux estimations du corps. Tout reste sur ton téléphone.")
                Note("Problème de cœur ou de tension, douleur dans la poitrine, malaise dans l'année ? Vois un médecin avant de commencer.")
            }
        }
        val dernier = etape == QUESTIONS - 1
        BoutonPrincipal(
            if (dernier) "Créer mon programme" else "Continuer",
            { if (dernier) terminer(profil.copy(poidsKg = kg!!, tailleCm = cm!!)) else etape++ },
            large, !dernier || (kg != null && cm != null),
        )
    }
}
