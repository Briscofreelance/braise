package app.braise.ui

import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.braise.EtatAppli
import app.braise.R
import app.braise.domaine.ExercicePrevu
import app.braise.domaine.Programme
import app.braise.domaine.Score
import app.braise.domaine.SeancePrevue
import app.braise.donnees.Donnees
import app.braise.donnees.Exercice
import app.braise.donnees.Journee
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

private val DATE = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH)

enum class Fiche { SCORE, EAU, SOMMEIL, PROTEINES, PAS, SEANCES }

/** Échauffement de 6 minutes : cinq exercices du catalogue, avec leur durée. */
private val ECHAUFFEMENT = listOf("marche_sur_place" to "1 min 30", "cercles_bras" to "1 min", "squat_debout" to "1 min", "rotation_quatre_pattes" to "1 min 30", "balancier_jambe" to "1 min")

fun duree(minutes: Int): String = "%d h %02d".format(minutes / 60, minutes % 60)
fun milliers(n: Int): String = "%,d".format(Locale.FRENCH, n)

/** Douze athlètes, femmes et hommes en alternance : un nouveau chaque jour. */
private val FONDS = intArrayOf(
    R.drawable.fond_01, R.drawable.fond_02, R.drawable.fond_03, R.drawable.fond_04, R.drawable.fond_05, R.drawable.fond_06,
    R.drawable.fond_07, R.drawable.fond_08, R.drawable.fond_09, R.drawable.fond_10, R.drawable.fond_11, R.drawable.fond_12,
)

fun fondDuJour(jour: LocalDate): Int = FONDS[Math.floorMod(jour.toEpochDay(), FONDS.size)]

@Composable
fun EcranAujourdhui(etat: EtatAppli, donnees: Donnees, ouvrirSeance: () -> Unit, ouvrirReglages: () -> Unit) {
    val jour by etat.jour.collectAsStateWithLifecycle()
    val journee = donnees.jours[jour.toString()] ?: Journee(jour.toString())
    val seance = remember(donnees, jour) { Programme.seance(donnees, etat.catalogue, jour) }
    val prevues = seance?.totalSeries ?: 0
    val proteines = etat.objectifProteines(donnees)
    val score = Score.calculer(journee, donnees.reglages, proteines, prevues).total
    val suite = remember(donnees, jour) { Score.joursDAffilee(donnees, jour) { Programme.seance(donnees, etat.catalogue, it)?.totalSeries ?: 0 } }
    val actif = exerciceActif(seance, journee)
    var fiche by remember { mutableStateOf<Fiche?>(null) }

    Box(Modifier.fillMaxSize()) {
        // La photo déborde un peu de l'écran, puis se fond dans le noir sous le titre.
        Image(
            painterResource(fondDuJour(jour)), null,
            Modifier.align(Alignment.TopCenter).fillMaxWidth().fillMaxHeight(0.76f), contentScale = ContentScale.Crop, alignment = Alignment.TopCenter,
        )
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color(0x66070504), 0.12f to Color.Transparent, 0.38f to Color.Transparent, 0.6f to Braise.Nuit)))
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(bottom = HAUTEUR_BARRE).padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f).padding(start = 4.dp)) {
                    val semaine = Programme.numeroSemaine(donnees.debut?.let(LocalDate::parse) ?: jour, jour)
                    Text(jour.format(DATE).replaceFirstChar { it.uppercase() }, color = Braise.Blanc, style = MaterialTheme.typography.bodyMedium)
                    Text(if (seance?.allegee == true) "Semaine $semaine, allégée" else "Semaine $semaine", color = Braise.BlancDoux, style = MaterialTheme.typography.bodyMedium)
                }
                BoutonRond("Réglages", ouvrirReglages, taille = 48.dp) { Icon(painterResource(R.drawable.ic_reglages), null, Modifier.size(26.dp), tint = Braise.Blanc) }
            }
            Column(
                Modifier.clickable(remember { MutableInteractionSource() }, null, role = Role.Button) { fiche = Fiche.SCORE }
                    .semantics(mergeDescendants = true) { contentDescription = "Score du jour : $score sur 100. Voir le détail." }.padding(4.dp),
            ) {
                val taille = with(LocalDensity.current) { 104.dp.toSp() }
                Text(
                    "$score", color = Braise.Ambre,
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = taille, lineHeight = taille * 0.95f, shadow = Shadow(Color(0x99FF5A17), blurRadius = 60f)),
                )
                Text("sur 100 aujourd'hui", color = Braise.BlancDoux, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.weight(1f))
            BasicText(
                seance?.titre ?: "Jour de repos", Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                style = MaterialTheme.typography.displayMedium.copy(color = Braise.Blanc), maxLines = 1, autoSize = TextAutoSize.StepBased(26.sp, 50.sp),
            )
            Row(Modifier.padding(start = 4.dp, top = 2.dp, bottom = 12.dp).semantics(mergeDescendants = true) {}, Arrangement.spacedBy(8.dp)) {
                Text("$suite", Modifier.alignByBaseline(), color = Braise.Ambre, style = MaterialTheme.typography.headlineLarge)
                Text(if (suite > 1) "jours d'affilée" else "jour d'affilée", Modifier.alignByBaseline(), color = Braise.BlancDoux, style = MaterialTheme.typography.bodyLarge)
            }
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFF543926)).padding(1.dp), Arrangement.spacedBy(1.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                    val r = donnees.reglages
                    Dalle(R.drawable.dalle_eau, "${journee.eauVerres}", "/${r.objectifEau}", "Eau", fraction(journee.eauVerres, r.objectifEau), Modifier.weight(1f), COIN_HG) { fiche = Fiche.EAU }
                    Dalle(R.drawable.dalle_sommeil, if (journee.sommeilMinutes == 0) "–" else duree(journee.sommeilMinutes), "", "Sommeil", fraction(journee.sommeilMinutes, r.objectifSommeilMinutes), Modifier.weight(1f), COIN_HD) { fiche = Fiche.SOMMEIL }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                    Dalle(R.drawable.dalle_proteines, "${journee.proteinesG}", " g", "Protéines", fraction(journee.proteinesG, proteines), Modifier.weight(1f), COIN_BG) { fiche = Fiche.PROTEINES }
                    Dalle(R.drawable.dalle_pas, milliers(journee.pas), "", "Pas", fraction(journee.pas, donnees.reglages.objectifPas), Modifier.weight(1f), COIN_BD) { fiche = Fiche.PAS }
                }
            }
            Spacer(Modifier.height(14.dp))
            val faites = actif?.let { a -> journee.series.count { it.exercice == a.exercice.id } } ?: 0
            BoutonPrincipal(
                when {
                    seance == null -> "Faire une séance quand même"
                    actif == null -> "Séance terminée, revoir"
                    journee.series.isEmpty() -> "Commencer la séance"
                    else -> "Reprendre : ${actif.exercice.nom.lowercase()}, série ${faites + 1} sur ${actif.series}"
                },
                { if (seance == null) fiche = Fiche.SEANCES else ouvrirSeance() }, Modifier.fillMaxWidth(),
            )
        }
    }
    fiche?.let { FicheHabitude(it, etat, donnees, journee, proteines) { fiche = null } }
}

private val COIN_HG = RoundedCornerShape(topStart = 17.dp)
private val COIN_HD = RoundedCornerShape(topEnd = 17.dp)
private val COIN_BG = RoundedCornerShape(bottomStart = 17.dp)
private val COIN_BD = RoundedCornerShape(bottomEnd = 17.dp)

private fun exerciceActif(seance: SeancePrevue?, journee: Journee): ExercicePrevu? =
    seance?.exercices?.firstOrNull { p -> journee.series.count { it.exercice == p.exercice.id } < p.series }

@Composable
private fun Dalle(image: Int, valeur: String, unite: String, nom: String, progres: Float, modifier: Modifier, forme: Shape, surClic: () -> Unit) {
    Row(
        modifier.height(92.dp).clip(forme).background(Color(0xFF0D0908)).clickable(role = Role.Button, onClick = surClic)
            .clearAndSetSemantics { role = Role.Button; contentDescription = "$nom : $valeur$unite, ${(progres * 100).toInt().coerceAtMost(100)} % de l'objectif. Modifier."; onClick { surClic(); true } }
            .padding(start = 6.dp, end = 12.dp),
        Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
    ) {
        Image(painterResource(image), null, Modifier.size(76.dp), contentScale = ContentScale.Fit)
        Column(Modifier.weight(1f)) {
            Row {
                Text(valeur, Modifier.alignByBaseline(), color = Braise.Blanc, style = MaterialTheme.typography.titleLarge, maxLines = 1)
                if (unite.isNotEmpty()) Text(unite, Modifier.alignByBaseline(), color = Braise.BlancDoux, style = MaterialTheme.typography.titleLarge, fontSize = 17.sp, maxLines = 1)
            }
            Text(nom, color = Braise.BlancDoux, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
            Spacer(Modifier.height(5.dp))
            Jauge(progres, Modifier.fillMaxWidth(), 3.dp)
        }
    }
}

/** La séance en plein écran : un exercice à la fois mis en avant, le repos en grand. */
@Composable
fun EcranSeance(etat: EtatAppli, donnees: Donnees, fermer: () -> Unit) {
    val jour by etat.jour.collectAsStateWithLifecycle()
    val finRepos by etat.finRepos.collectAsStateWithLifecycle()
    val journee = donnees.jours[jour.toString()] ?: Journee(jour.toString())
    val seance = remember(donnees, jour) { Programme.seance(donnees, etat.catalogue, jour) }
    val actif = exerciceActif(seance, journee)
    var fiche by remember { mutableStateOf<Fiche?>(null) }
    var detail by remember { mutableStateOf<Exercice?>(null) }
    var echauffement by remember { mutableStateOf(false) }
    var etirements by remember { mutableStateOf(false) }

    // L'écran reste allumé du début à la fin de la séance (et pendant un repos lancé).
    val activite = LocalActivity.current
    val garderAllume = finRepos != null || (journee.series.isNotEmpty() && actif != null)
    DisposableEffect(garderAllume) {
        if (garderAllume) activite?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { activite?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    // La photo du jour reste en bas, visible quand la liste est courte.
    Box(Modifier.fillMaxSize()) {
        Image(
            painterResource(fondDuJour(jour)), null,
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.62f).graphicsLayer { alpha = 0.65f; compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent { drawContent(); drawRect(Brush.verticalGradient(0f to Color.Transparent, 0.35f to Color.Black, 0.75f to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn) },
            contentScale = ContentScale.Crop, alignment = Alignment.TopCenter,
        )
    }
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth().height(52.dp), verticalAlignment = Alignment.CenterVertically) {
            Lien("Retour", fermer)
            Spacer(Modifier.weight(1f))
            if (journee.series.isNotEmpty()) Lien("Annuler la série", etat::annulerDerniereSerie) else {
                Lien("M'échauffer") { echauffement = true }
                Lien("Étirer") { etirements = true }
                Lien("Changer") { fiche = Fiche.SEANCES }
            }
        }
        Text(seance?.titre ?: "Jour de repos", color = Braise.Blanc, style = MaterialTheme.typography.displayMedium)
        if (seance == null) {
            Text("Tes muscles se construisent pendant le repos. Marche, bois, dors bien.", Modifier.padding(vertical = 12.dp), color = Braise.Blanc)
            BoutonPrincipal("Faire une séance quand même", { fiche = Fiche.SEANCES }, Modifier.fillMaxWidth())
        } else {
            val faites = seance.exercices.sumOf { p -> journee.series.count { it.exercice == p.exercice.id }.coerceAtMost(p.series) }
            Text(if (actif == null) "Terminé, bravo." else "$faites série${if (faites > 1) "s faites" else " faite"} sur ${seance.totalSeries}", Modifier.padding(top = 4.dp, bottom = 8.dp), color = Braise.BlancDoux)
            Jauge(fraction(faites, seance.totalSeries), Modifier.fillMaxWidth())
            Spacer(Modifier.height(14.dp))
            finRepos?.let { Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) { MinuteurRepos(it, etat) } }
            val liste = rememberLazyListState()
            val rang = seance.exercices.indexOf(actif)
            LaunchedEffect(rang) { if (rang >= 0) liste.animateScrollToItem(rang) }
            LazyColumn(Modifier.weight(1f), liste, verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
                items(seance.exercices, key = { it.exercice.id }) { p ->
                    LigneExercice(p, journee, p == actif, etat, Modifier.clickable(onClickLabel = "Voir le mouvement") { detail = p.exercice })
                }
            }
            if (actif == null) BoutonPrincipal("Retour à ma journée", fermer, Modifier.fillMaxWidth().padding(bottom = 12.dp))
        }
    }
    fiche?.let { FicheHabitude(it, etat, donnees, journee, etat.objectifProteines(donnees)) { fiche = null } }
    if (echauffement) FicheMouvements(
        "Échauffement, 6 minutes",
        "Ne compte pas comme série. Commence ensuite par une série facile du premier exercice.",
        ECHAUFFEMENT.mapNotNull { (id, duree) -> etat.catalogue.parId[id]?.let { it to duree } },
        { echauffement = false },
    ) { echauffement = false; detail = it }
    if (etirements) FicheMouvements(
        "Cardio et étirements",
        "Hors programme de force : à faire à part, quand tu veux.",
        etat.catalogue.exercices.filter { !it.force }.sortedWith(compareBy({ it.chaine }, { it.niveau })).map { it to if (it.chaine == "cardio") "Cardio" else "Mobilité" },
        { etirements = false },
    ) { etirements = false; detail = it }
    detail?.let { FicheExercice(it, etat, donnees, seance, journee) { detail = null } }
}

@Composable
private fun Lien(texte: String, surClic: () -> Unit) {
    Text(
        texte, Modifier.clip(CircleShape).clickable(role = Role.Button, onClick = surClic).padding(horizontal = 10.dp, vertical = 12.dp),
        color = Braise.AmbreClair, style = MaterialTheme.typography.labelLarge,
    )
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.MinuteurRepos(fin: Long, etat: EtatAppli) {
    var maintenant by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(fin) {
        while (System.currentTimeMillis() < fin) { maintenant = System.currentTimeMillis(); delay(200) }
        etat.reposTermine()
    }
    val s = ((fin - maintenant + 999) / 1000).coerceAtLeast(0)
    Column(Modifier.weight(1f)) {
        Text("Repos", color = Braise.BlancDoux, style = MaterialTheme.typography.bodyMedium)
        Text("%d:%02d".format(s / 60, s % 60), color = Braise.Ambre, style = MaterialTheme.typography.displayLarge)
    }
    Lien("+30 s") { etat.prolongerRepos(30) }
    Lien("Passer", etat::arreterRepos)
}

@Composable
private fun LigneExercice(p: ExercicePrevu, journee: Journee, active: Boolean, etat: EtatAppli, modifier: Modifier) {
    val haptique = LocalHapticFeedback.current
    val series = journee.series.filter { it.exercice == p.exercice.id }
    var valeur by remember(p.exercice.id, p.cible, series.size) { mutableStateOf(series.lastOrNull()?.valeur ?: p.cible) }
    val pas = if (p.exercice.enSecondes) 5 else 1
    val unite = if (p.exercice.enSecondes) " s" else ""
    val forme = RoundedCornerShape(16.dp)
    val mot = if (p.exercice.enSecondes) "secondes" else "répétitions"
    Column(
        Modifier.fillMaxWidth().clip(forme).background(if (active) Color(0xFF1C120C) else Color(0xFF0F0B09))
            .border(1.dp, if (active) Braise.Ambre else Braise.Trait, forme).then(modifier).padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(vignette(p.exercice.musclePrincipal.groupe)), null, Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text(p.exercice.nom, color = Braise.Blanc, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val fait = if (series.isEmpty()) "${p.series} séries de ${p.cible}$unite" else "${series.size} série${if (series.size > 1) "s" else ""} sur ${p.series} : " + series.joinToString(" · ") { "${it.valeur}$unite" }
                Text(fait, color = Braise.BlancDiscret, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (!active && series.size >= p.series) Text("Fait", Modifier.padding(end = 8.dp), color = Braise.Vert, style = MaterialTheme.typography.labelLarge)
        }
        if (active) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Rond("−", "Moins") { valeur = (valeur - pas).coerceAtLeast(1) }
                Text("$valeur$unite", Modifier.width(64.dp), color = Braise.Blanc, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                Rond("+", "Plus") { valeur += pas }
                Spacer(Modifier.width(10.dp))
                Box(
                    Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).background(Braise.Feu)
                        .semantics { contentDescription = "Valider la série ${series.size + 1} : $valeur $mot" }
                        .clickable(role = Role.Button) { haptique.performHapticFeedback(HapticFeedbackType.LongPress); etat.validerSerie(p.exercice, valeur) },
                    Alignment.Center,
                ) { Text("Valider la série ${series.size + 1}", color = Braise.Encre, style = MaterialTheme.typography.labelLarge, maxLines = 1) }
            }
        }
    }
}

@Composable
fun Rond(signe: String, description: String, surClic: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(CircleShape).background(Color(0xFF2A1F18)).semantics { contentDescription = description }.clickable(role = Role.Button, onClick = surClic),
        Alignment.Center,
    ) { Text(signe, color = Braise.Blanc, fontSize = 20.sp) }
}

private fun fraction(fait: Int, objectif: Int): Float = if (objectif <= 0) 0f else fait / objectif.toFloat()
