package app.braise.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.braise.EtatAppli
import app.braise.domaine.Corps
import app.braise.donnees.Donnees
import app.braise.donnees.Mesure
import app.braise.donnees.Sexe
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class Champ(val nom: String, val unite: String, val ou: String, val lire: (Mesure) -> Double?) {
    POIDS("Poids", "kg", "le matin, à jeun", { it.poidsKg }),
    TAILLE("Ventre", "cm", "au niveau du nombril, sans serrer", { it.taille }),
    POITRINE("Poitrine", "cm", "au plus large, bras relâchés", { it.poitrine }),
    BRAS("Bras", "cm", "contracté, au plus large, toujours le même", { it.bras }),
    CUISSE("Cuisse", "cm", "au plus large, debout", { it.cuisse }),
    COU("Cou", "cm", "juste sous la pomme d'Adam", { it.cou }),
    HANCHES("Hanches", "cm", "au plus large des fesses", { it.hanches }),
}

private val COURT = DateTimeFormatter.ofPattern("d MMM", Locale.FRENCH)
private fun un(v: Double) = "%.1f".format(Locale.FRENCH, v)

@Composable
fun EcranCorps(etat: EtatAppli, donnees: Donnees) {
    var saisie by remember { mutableStateOf(false) }
    var guide by remember { mutableStateOf(false) }
    var champ by rememberSaveable { mutableStateOf(Champ.POIDS) }
    val profil = donnees.profil ?: return
    val choisirPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { it?.let(etat::ajouterPhoto) }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 84.dp),
        Arrangement.spacedBy(12.dp),
    ) {
        Text("Corps", color = Braise.Blanc, style = MaterialTheme.typography.headlineLarge)
        BoutonPrincipal("Prendre mes mesures", { saisie = true }, Modifier.fillMaxWidth())
        TextButton({ guide = true }, Modifier.fillMaxWidth()) { Text("Comment mesurer ? Voir le schéma") }
        Bloc {
            Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
                Champ.entries.forEach { c -> FilterChip(champ == c, { champ = c }, { Text(c.nom) }) }
            }
            val points = Corps.serie(donnees.mesures, champ.lire)
            if (points.isEmpty()) Note("Pas encore de mesure.") else {
                val dernier = points.last().second
                Text("${un(dernier)} ${champ.unite}", color = Braise.Ambre, style = MaterialTheme.typography.headlineLarge)
                if (points.size > 1) {
                    val ecart = dernier - points.first().second
                    Text("${if (ecart > 0) "+" else ""}${un(ecart)} ${champ.unite} depuis le ${points.first().first.format(COURT)}", color = Braise.Blanc)
                    Courbe(points, champ.nom)
                    val recents = points.filter { it.first >= LocalDate.now().minusDays(42) }
                    // Une pente sur quelques jours ne veut rien dire : au moins deux semaines d'écart.
                    if (recents.size >= 3 && recents.last().first.toEpochDay() - recents.first().first.toEpochDay() >= 14)
                        Corps.tendanceParSemaine(recents)?.let { Note("Tendance sur six semaines : ${if (it > 0) "+" else ""}${"%.2f".format(Locale.FRENCH, it)} ${champ.unite} par semaine.") }
                } else Note("La courbe apparaît à la deuxième mesure.")
            }
        }
        Reperes(donnees)
        Bloc {
            Text("Photos avant / après", color = Braise.Blanc, style = MaterialTheme.typography.titleMedium)
            val photos = donnees.mesures.filter { it.photo != null }
            if (photos.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(photos.first(), photos.last()).distinct().forEach { m ->
                    Column(Modifier.weight(1f)) {
                        PhotoLocale(File(etat.dossierPhotos(), m.photo!!), "Photo du ${m.date}")
                        Note(LocalDate.parse(m.date).format(COURT))
                    }
                }
            }
            TextButton({ choisirPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Text("Ajouter la photo du jour") }
            Note("Copie gardée dans l'appli, sur ce téléphone seulement. Même lumière, même distance, même heure.")
        }
        if (donnees.mesures.size > 1) Bloc {
            Text("Historique", color = Braise.Blanc, style = MaterialTheme.typography.titleMedium)
            donnees.mesures.reversed().take(12).forEach { m ->
                Row {
                    Text(
                        LocalDate.parse(m.date).format(COURT) + " : " + Champ.entries.mapNotNull { c -> c.lire(m)?.let { "${c.nom.lowercase()} ${un(it)}" } }.joinToString(", ").ifEmpty { "photo" },
                        Modifier.weight(1f).padding(top = 12.dp), color = Braise.BlancDoux, style = MaterialTheme.typography.bodyMedium,
                    )
                    TextButton({ etat.supprimerMesure(m.date) }) { Text("Effacer") }
                }
            }
        }
    }
    if (saisie) FicheMesures(donnees.mesures, profil.sexe, { etat.ajouterMesure(it); saisie = false }, { guide = true }) { saisie = false }
    if (guide) GuideMesures { guide = false }
}

@Composable
private fun Reperes(donnees: Donnees) {
    val profil = donnees.profil ?: return
    fun dernier(c: Champ) = Corps.serie(donnees.mesures, c.lire).lastOrNull()?.second
    val ventre = dernier(Champ.TAILLE)
    Bloc {
        Text("Repères", color = Braise.Blanc, style = MaterialTheme.typography.titleMedium)
        val ratio = Corps.ratioTaille(profil.tailleCm, ventre)
        if (ratio == null) { Note("Ajoute ton tour de ventre pour voir ces repères."); return@Bloc }
        Text("Ventre / taille : ${"%.2f".format(Locale.FRENCH, ratio)}", color = Braise.Ambre, style = MaterialTheme.typography.titleLarge)
        Note(when { ratio < 0.5 -> "Sous 0,5 : c'est la zone saine."; ratio < 0.6 -> "Entre 0,5 et 0,6 : à faire baisser doucement."; else -> "Au-dessus de 0,6 : parles-en à ton médecin." })
        if (profil.sexe == Sexe.NON_PRECISE) Note("Pour estimer la masse grasse, précise homme ou femme dans les réglages : les formules diffèrent.") else {
            val estimations = listOfNotNull(
                Corps.graisseMarine(profil.sexe, profil.tailleCm, ventre, dernier(Champ.COU), dernier(Champ.HANCHES)),
                Corps.graisseRfm(profil.sexe, profil.tailleCm, ventre),
            )
            if (estimations.isNotEmpty()) {
                val bas = Math.round(estimations.min() - 3).coerceAtLeast(3)
                Text("Masse grasse : environ $bas à ${Math.round(estimations.max() + 3)} %", color = Braise.Blanc, style = MaterialTheme.typography.titleMedium)
                Note("Au mètre ruban, on ne peut pas être plus précis. Ce qui compte, c'est le sens de la courbe, toutes les deux à quatre semaines.")
            }
        }
    }
}

@Composable
private fun Bloc(contenu: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth().panneau(RoundedCornerShape(18.dp), Braise.Panneau).padding(16.dp), Arrangement.spacedBy(8.dp), content = contenu)

@Composable
private fun Courbe(points: List<Pair<LocalDate, Double>>, nom: String) {
    val min = points.minOf { it.second }
    val max = points.maxOf { it.second }
    Row {
        Canvas(Modifier.weight(1f).height(140.dp).padding(8.dp).semantics { contentDescription = "Courbe : $nom, de ${un(points.first().second)} à ${un(points.last().second)}" }) {
            val x0 = points.first().first.toEpochDay()
            val duree = (points.last().first.toEpochDay() - x0).coerceAtLeast(1)
            val etendue = (max - min).coerceAtLeast(0.5)
            val places = points.map { (d, v) -> Offset(size.width * (d.toEpochDay() - x0) / duree, (size.height * (1 - (v - min) / etendue)).toFloat()) }
            for (i in 0..2) drawLine(Braise.Trait, Offset(0f, size.height * i / 2), Offset(size.width, size.height * i / 2))
            val trace = Path().apply { places.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) } }
            drawPath(trace, Braise.Ambre, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
            places.forEach { drawCircle(Braise.AmbreClair, 4.dp.toPx(), it) }
        }
        Column(Modifier.height(140.dp), Arrangement.SpaceBetween) { Note(un(max)); Note(un(min)) }
    }
}

@Composable
private fun PhotoLocale(fichier: File, description: String) {
    val image by produceState<ImageBitmap?>(null, fichier) {
        value = withContext(Dispatchers.IO) { runCatching { decoder(fichier)?.asImageBitmap() }.getOrNull() }
    }
    image?.let { Image(it, description, Modifier.fillMaxWidth().height(240.dp).clip(RoundedCornerShape(16.dp)), contentScale = ContentScale.Crop) }
}

/** Lecture réduite et remise à l'endroit (les photos de téléphone sont souvent couchées). */
private fun decoder(fichier: File) = android.graphics.ImageDecoder.decodeBitmap(android.graphics.ImageDecoder.createSource(fichier)) { d, info, _ ->
    d.setTargetSampleSize((maxOf(info.size.width, info.size.height) / 1000).coerceAtLeast(1))
}

@Composable
private fun FicheMesures(anciennes: List<Mesure>, sexe: Sexe, enregistrer: (Mesure) -> Unit, ouvrirGuide: () -> Unit, fermer: () -> Unit) {
    val textes = remember { mutableStateMapOf<Champ, String>() }
    fun valeur(c: Champ) = textes[c]?.replace(',', '.')?.toDoubleOrNull()?.takeIf { it in 10.0..300.0 }
    FicheBas("Mesures du jour", fermer) {
        Note("Remplis seulement ce que tu veux. Même ruban, mêmes repères, le matin.")
        TextButton(ouvrirGuide) { Text("Où poser le mètre ? Voir le schéma") }
        Champ.entries.forEach { c ->
            val texte = textes[c].orEmpty()
            OutlinedTextField(
                texte, { textes[c] = it.filter { ch -> ch.isDigit() || ch == ',' || ch == '.' }.take(5) }, Modifier.fillMaxWidth(),
                label = { Text("${c.nom} (${c.unite})") },
                placeholder = { Corps.serie(anciennes, c.lire).lastOrNull()?.let { Text("Dernière : ${un(it.second)}") } },
                supportingText = { Text(if (c == Champ.TAILLE && sexe == Sexe.FEMME) "au plus étroit, sans serrer" else c.ou) },
                isError = texte.isNotEmpty() && valeur(c) == null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true,
            )
        }
        val pretes = Champ.entries.any { valeur(it) != null } && textes.none { (c, t) -> t.isNotEmpty() && valeur(c) == null }
        BoutonPrincipal("Enregistrer", {
            enregistrer(Mesure(LocalDate.now().toString(), valeur(Champ.POIDS), valeur(Champ.TAILLE), valeur(Champ.POITRINE), valeur(Champ.BRAS), valeur(Champ.CUISSE), valeur(Champ.COU), valeur(Champ.HANCHES)))
        }, Modifier.fillMaxWidth(), pretes)
    }
}
