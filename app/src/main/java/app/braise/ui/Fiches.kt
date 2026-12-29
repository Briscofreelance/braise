package app.braise.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.braise.EtatAppli
import app.braise.domaine.Energie
import app.braise.domaine.Programme
import app.braise.domaine.SeancePrevue
import app.braise.domaine.Score
import app.braise.donnees.Donnees
import app.braise.donnees.Exercice
import app.braise.donnees.Journee

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FicheBas(titre: String, fermer: () -> Unit, contenu: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(fermer, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = Braise.NuitClaire) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 20.dp).navigationBarsPadding(),
            Arrangement.spacedBy(14.dp),
        ) {
            Text(titre, color = Braise.Blanc, style = MaterialTheme.typography.headlineMedium)
            contenu()
        }
    }
}

/** Ordres de grandeur courants (aliments cuits, sauf mention). L'emballage fait foi. */
private val EQUIVALENCES: List<Pair<String, List<Pair<String, Int>>>> = listOf(
    "Viandes et poissons" to listOf(
        "Poulet cuit, 100 g" to 30, "Bœuf haché cuit, 100 g" to 26, "Steak cuit, 100 g" to 27,
        "Jambon blanc, 2 tranches (80 g)" to 16, "Thon au naturel, 100 g égoutté" to 25, "Saumon cuit, 100 g" to 25,
    ),
    "Œufs et produits laitiers" to listOf(
        "Œuf, 1 gros" to 7, "Yaourt nature, 1 pot (125 g)" to 5, "Skyr, 150 g" to 16,
        "Fromage blanc 0 %, 100 g" to 8, "Lait, 1 verre (25 cl)" to 8, "Emmental, 30 g" to 8,
    ),
    "Légumineuses et végétal" to listOf(
        "Lentilles cuites, 100 g" to 9, "Pois chiches cuits, 100 g" to 8, "Haricots rouges cuits, 100 g" to 8,
        "Tofu ferme, 100 g" to 12, "Amandes, 30 g" to 6, "Beurre de cacahuète, 1 c. à soupe (20 g)" to 5,
    ),
    "Féculents" to listOf(
        "Pâtes cuites, 100 g" to 5, "Riz cuit, 100 g" to 3, "Pain, 2 tranches (50 g)" to 4, "Flocons d'avoine, 40 g" to 5,
    ),
    "Compléments" to listOf("Poudre de protéines, 1 dose (30 g)" to 24),
)

@Composable
private fun EquivalencesProteines(ajouter: (Int) -> Unit) {
    Note("Ordres de grandeur, pas des mesures exactes. Si l'emballage indique une valeur, c'est lui qui fait foi. Touche une ligne pour ajouter ses protéines.")
    EQUIVALENCES.forEach { (titre, lignes) ->
        Text(titre, color = Braise.Ambre, style = MaterialTheme.typography.titleMedium)
        lignes.forEach { (nom, g) ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { ajouter(g) }.padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(nom, Modifier.weight(1f), color = Braise.Blanc)
                Text("$g g", color = Braise.Ambre, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FicheHabitude(fiche: Fiche, etat: EtatAppli, donnees: Donnees, journee: Journee, objectifProteines: Int, fermer: () -> Unit) {
    val r = donnees.reglages
    when (fiche) {
        Fiche.SCORE -> FicheBas("Ton score du jour", fermer) {
            Text("Une note sur 100 qui résume ta journée. Chaque habitude en rapporte une part, au prorata de ton objectif atteint.", color = Braise.Blanc)
            val e = Score.ENTRAINEMENT
            val z = Score.REPOS
            Text("Jour d'entraînement", color = Braise.Ambre, style = MaterialTheme.typography.titleMedium)
            Text("Séance ${e.seance} · Sommeil ${e.sommeil} · Protéines ${e.proteines} · Eau ${e.eau} · Pas ${e.pas}", color = Braise.Blanc)
            Text("Jour de repos", color = Braise.Ambre, style = MaterialTheme.typography.titleMedium)
            Text("Sommeil ${z.sommeil} · Protéines ${z.proteines} · Pas ${z.pas} · Eau ${z.eau}", color = Braise.Blanc)
            Note("Exemple : 4 verres d'eau sur 8 donnent la moitié des points de l'eau. Le score repart de zéro chaque jour.")
        }
        Fiche.EAU -> FicheBas("Eau", fermer) {
            GrandChiffre("${journee.eauVerres} verres sur ${r.objectifEau}", journee.eauVerres / r.objectifEau.toFloat())
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton({ etat.eau(-1) }, Modifier.weight(1f)) { Text("Retirer") }
                BoutonPrincipal("+ 1 verre", { etat.eau(1) }, Modifier.weight(2f))
            }
            Note("Un verre = 25 cl. L'objectif compte ce que tu bois ; les aliments apportent le reste.")
        }
        Fiche.SOMMEIL -> FicheBas("Sommeil de la nuit", fermer) {
            var minutes by remember { mutableFloatStateOf((if (journee.sommeilMinutes == 0) 450 else journee.sommeilMinutes).toFloat()) }
            GrandChiffre(duree(minutes.toInt()), minutes / r.objectifSommeilMinutes)
            Slider(minutes, { minutes = it }, valueRange = 180f..720f, steps = 35)
            BoutonPrincipal("Enregistrer", { etat.sommeil((Math.round(minutes / 15) * 15)); fermer() }, Modifier.fillMaxWidth())
            Note("Repère pour un adulte : 7 heures ou plus.")
        }
        Fiche.PROTEINES -> FicheBas("Protéines", fermer) {
            var aide by remember { mutableStateOf(false) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { GrandChiffre("${journee.proteinesG} g sur $objectifProteines g", journee.proteinesG / objectifProteines.toFloat()) }
                BoutonRond(if (aide) "Fermer les équivalences" else "Équivalences en protéines", { aide = !aide }) {
                    Text(if (aide) "×" else "?", color = Braise.Blanc, fontSize = 20.sp)
                }
            }
            if (aide) {
                EquivalencesProteines { g -> etat.proteines(g) }
                return@FicheBas
            }
            var saisie by remember { mutableStateOf("") }
            val ajout = saisie.toIntOrNull()
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    saisie, { saisie = it.filter(Char::isDigit).take(3) }, Modifier.weight(1f), label = { Text("Protéines à ajouter (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true,
                )
                BoutonPrincipal("Ajouter", { etat.proteines(ajout ?: 0); saisie = "" }, Modifier.width(120.dp), ajout != null && ajout > 0)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 10, 20, 30, 40).forEach { g -> OutlinedButton({ etat.proteines(g) }) { Text("+$g g") } }
                OutlinedButton({ etat.proteines(-5) }) { Text("−5 g") }
            }
            Note("Tape les grammes de protéines écrits sur l'emballage, ou touche un raccourci. Aucun calcul : le total du jour s'additionne tout seul. Le « ? » donne des équivalences courantes.")
            if (r.suivreCalories) {
                Text("Calories mangées : ${journee.caloriesMangees} kcal", color = Braise.Blanc)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(50, 100, 250, 500).forEach { k -> OutlinedButton({ etat.calories(k) }) { Text("+$k") } }
                    OutlinedButton({ etat.calories(-50) }) { Text("−50") }
                }
            }
            Note("Objectif : ${"%.1f".format(if (donnees.profil != null) objectifProteines / donnees.profil.poidsKg else 1.6)} g par kilo. C'est un journal, pas un médecin : en cas de maladie des reins, demande un avis médical.")
        }
        Fiche.PAS -> FicheBas("Pas", fermer) {
            GrandChiffre("${milliers(journee.pas)} sur ${milliers(r.objectifPas)}", journee.pas / r.objectifPas.toFloat())
            donnees.profil?.let { Note("Environ ${Energie.kcalPas(journee.pas, it.poidsKg, it.tailleCm) / 10 * 10} kcal dépensées en marchant, en plus du repos. C'est une estimation.") }
            var texte by remember { mutableStateOf("") }
            if (r.healthConnect) Note("Pas lus dans Health Connect.") else {
                OutlinedTextField(texte, { texte = it.filter(Char::isDigit).take(6) }, Modifier.fillMaxWidth(), label = { Text("Saisir mes pas") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                BoutonPrincipal("Enregistrer", { etat.pas(texte.toInt()); fermer() }, Modifier.fillMaxWidth(), texte.isNotEmpty())
                Note("Pour les avoir tout seuls : Réglages, Pas automatiques.")
            }
        }
        Fiche.ECHAUFFEMENT -> FicheBas("Échauffement, 6 minutes", fermer) {
            listOf(
                "1 min 30 : marche sur place, genoux de plus en plus hauts.",
                "1 min : grands cercles d'épaules, puis poignets dans les deux sens.",
                "1 min : squats lents, sans descendre à fond.",
                "1 min : pompes contre un mur, sans forcer.",
                "1 min 30 : à quatre pattes, tends bras et jambe opposés, en alternant.",
            ).forEach { Text(it, color = Braise.Blanc) }
            Note("Commence ensuite par une série facile du premier exercice. Elle ne compte pas.")
            BoutonPrincipal("Je suis chaud", fermer, Modifier.fillMaxWidth())
        }
        Fiche.SEANCES -> FicheBas("Choisir une séance", fermer) {
            Programme.titres.forEach { (id, nom) -> Choix(nom, false, { etat.choisirSeance(id); fermer() }, Modifier.fillMaxWidth()) }
        }
    }
}

@Composable
fun FicheExercice(exercice: Exercice, etat: EtatAppli, donnees: Donnees, seance: SeancePrevue?, journee: Journee, fermer: () -> Unit) {
    val unite = if (exercice.enSecondes) "secondes" else "répétitions"
    FicheBas(exercice.nom, fermer) {
        val demo3d = exercice.clip3d
        if (demo3d != null) Demonstration3d(demo3d) else IllustrationMouvement(exercice)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Image(painterResource(vignette(exercice.musclePrincipal.groupe)), null, Modifier.size(72.dp).clip(RoundedCornerShape(14.dp)))
            Column {
                Text(exercice.tousLesMuscles.joinToString { it.nom.lowercase() }.replaceFirstChar { it.uppercase() }, color = Braise.Blanc)
                Note("Niveau ${exercice.niveau} sur 6 · ${exercice.repsMin} à ${exercice.repsMax} $unite")
            }
        }
        exercice.consignes.forEachIndexed { i, c -> Text("${i + 1}. $c", color = Braise.Blanc) }
        if (exercice.erreurs.isNotEmpty()) Text("À éviter : ${exercice.erreurs.joinToString(" ")}", color = Braise.AmbreClair)
        val derniere = donnees.jours.entries.filter { it.key < journee.date }.sortedByDescending { it.key }.firstNotNullOfOrNull { (_, j) -> j.series.filter { it.exercice == exercice.id }.ifEmpty { null } }
        if (derniere != null) Text("La dernière fois : ${derniere.joinToString(", ") { "${it.valeur}" }} $unite", color = Braise.Blanc)
        val materiel = donnees.profil?.let(Programme::materielPossible) ?: setOf("aucun")
        etat.catalogue.exercices.filter { it.piste == exercice.piste && it.niveau > exercice.niveau && it.faisableAvec(materiel) }.minByOrNull { it.niveau }?.let {
            Note("Étape suivante : ${it.nom.lowercase()}, après deux séances de suite à ${exercice.repsMax} $unite partout.")
        }
        val presents = seance?.exercices.orEmpty().map { it.exercice.id }
        if (exercice.id in presents && journee.series.none { it.exercice == exercice.id }) {
            val autres = etat.catalogue.exercices.filter { it.force && it.musclePrincipal == exercice.musclePrincipal && it.faisableAvec(materiel) && it.id !in presents }
                .sortedBy { kotlin.math.abs(it.niveau - exercice.niveau) }.take(5)
            if (autres.isNotEmpty()) Text("Remplacer aujourd'hui par", color = Braise.Blanc, style = MaterialTheme.typography.titleMedium)
            autres.forEach { a -> Choix(a.nom, false, { etat.remplacer(exercice, a); fermer() }, Modifier.fillMaxWidth(), "Niveau ${a.niveau}") }
        }
        Note("Garde une ou deux répétitions en réserve. Douleur dans la poitrine, vertige ou essoufflement anormal : arrête. Si ça persiste, appelle le 15 ou le 112.")
    }
}

@Composable
private fun GrandChiffre(texte: String, fraction: Float) {
    Text(texte, color = Braise.Ambre, style = MaterialTheme.typography.headlineLarge)
    Jauge(fraction, Modifier.fillMaxWidth())
}

@Composable
fun Note(texte: String) = Text(texte, color = Braise.BlancDiscret, style = MaterialTheme.typography.bodyMedium)

/** Illustration Flux du mouvement, seulement si elle a été validée (assets/mouvements/<id>.webp) : pas d'image plutôt qu'une image fausse. */
@Composable
private fun IllustrationMouvement(exercice: Exercice) {
    val contexte = LocalContext.current
    val image = remember(exercice.id) {
        runCatching { contexte.assets.open("mouvements/${exercice.id}.webp").use { BitmapFactory.decodeStream(it)?.asImageBitmap() } }.getOrNull()
    } ?: return
    Image(
        image, "Illustration : ${exercice.nom.lowercase()}",
        Modifier.fillMaxWidth().aspectRatio(3f / 2f).clip(RoundedCornerShape(18.dp)), contentScale = ContentScale.Crop,
    )
}
