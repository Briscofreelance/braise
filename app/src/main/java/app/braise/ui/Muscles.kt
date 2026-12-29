package app.braise.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.braise.EtatAppli
import app.braise.domaine.Energie
import app.braise.domaine.Recuperation
import app.braise.donnees.Donnees
import app.braise.donnees.Groupe
import java.time.DayOfWeek

/** Nombre de séries hebdomadaires à partir duquel un groupe est pleinement allumé. */
private const val SERIES_SEMAINE = 10

@Composable
fun EcranMuscles(etat: EtatAppli, donnees: Donnees) {
    val jour by etat.jour.collectAsStateWithLifecycle()
    var recuperation by rememberSaveable { mutableStateOf(false) }
    var deDos by rememberSaveable { mutableStateOf(false) }
    val semaine = remember(jour) { (0L..6L).map { jour.with(DayOfWeek.MONDAY).plusDays(it).toString() }.toSet() }
    val series = remember(donnees, semaine) { Recuperation.seriesParGroupe(donnees, etat.catalogue.parId, semaine) }
    val chaleur = remember(donnees) { Recuperation.parGroupeCorrige(donnees, etat.catalogue.parId, System.currentTimeMillis()) }
    val ressentis = remember(donnees) { Recuperation.ressentisActifs(donnees, etat.catalogue.parId, System.currentTimeMillis()) }
    val affichee = if (recuperation) chaleur else series.mapValues { (_, n) -> if (n == 0) 0f else (0.3f + 0.7f * n / SERIES_SEMAINE).coerceAtMost(1f) }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 84.dp),
        Arrangement.spacedBy(10.dp),
    ) {
        Text("Muscles", color = Braise.Blanc, style = MaterialTheme.typography.headlineLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Choix("Cette semaine", !recuperation, { recuperation = false }, Modifier.weight(1f))
            Choix("Récupération", recuperation, { recuperation = true }, Modifier.weight(1f))
        }
        Mannequin(affichee, deDos, Modifier.fillMaxWidth().height(430.dp))
        Row(Modifier.fillMaxWidth(), Arrangement.Center) {
            BoutonPrincipal(if (deDos) "Voir de face" else "Voir de dos", { deDos = !deDos }, Modifier.fillMaxWidth(0.6f))
        }
        Column(Modifier.fillMaxWidth().panneau(androidx.compose.foundation.shape.RoundedCornerShape(18.dp), Braise.Panneau).padding(16.dp), Arrangement.spacedBy(12.dp)) {
            Groupe.entries.forEach { g ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(painterResource(vignette(g)), null, Modifier.size(56.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp)))
                    Column(Modifier.weight(1f).padding(start = 12.dp), Arrangement.spacedBy(6.dp)) {
                        Row {
                            Text(g.nom, Modifier.weight(1f), color = Braise.Blanc, style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (recuperation) Recuperation.libelle(chaleur.getValue(g)) else series.getValue(g).let { "$it série${if (it > 1) "s" else ""}" },
                                color = Braise.AmbreClair, style = MaterialTheme.typography.labelLarge,
                            )
                        }
                        Jauge(if (recuperation) chaleur.getValue(g) else series.getValue(g) / SERIES_SEMAINE.toFloat(), Modifier.fillMaxWidth())
                        if (recuperation) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val r = ressentis[g]
                            FilterChip(r?.courbatures == true, { etat.ressenti(g, if (r?.courbatures == true) null else true) }, { Text("Courbatures") }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Braise.Ambre.copy(alpha = 0.35f), selectedLabelColor = Braise.Blanc))
                            FilterChip(r?.courbatures == false, { etat.ressenti(g, if (r?.courbatures == false) null else false) }, { Text("Récupéré") }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Braise.Ambre.copy(alpha = 0.35f), selectedLabelColor = Braise.Blanc))
                        }
                    }
                }
            }
            Note(
                if (recuperation) "Un muscle refroidit en 72 heures environ. C'est un repère courant, pas une mesure. Si ton corps dit autre chose, touche « Courbatures » ou « Récupéré » : ton ressenti prime pendant 48 heures, ou jusqu'à ta prochaine séance de ce muscle."
                else "La jauge est pleine à $SERIES_SEMAINE séries par semaine, un bon repère pour progresser.",
            )
        }
        donnees.profil?.let { profil ->
            val faites = semaine.flatMap { donnees.jours[it]?.series.orEmpty() }
            val kcal = Energie.kcalSeances(faites, etat.catalogue.parId, profil.poidsKg, donnees.reglages.secondesRepos)
            val oublie = Groupe.entries.filter { series.getValue(it) == 0 }
            Column(Modifier.fillMaxWidth().panneau(androidx.compose.foundation.shape.RoundedCornerShape(18.dp), Braise.Panneau).padding(16.dp), Arrangement.spacedBy(6.dp)) {
                Text("Bilan de la semaine", color = Braise.Blanc, style = MaterialTheme.typography.titleMedium)
                val nbSeances = semaine.count { donnees.jours[it]?.series?.isNotEmpty() == true }
                Text("${faites.size} série${if (faites.size > 1) "s" else ""}, $nbSeances séance${if (nbSeances > 1) "s" else ""}, environ $kcal kcal.", color = Braise.Blanc)
                if (faites.isNotEmpty() && oublie.isNotEmpty()) Text("Pas encore travaillé : ${oublie.joinToString { it.nom.lowercase() }}.", color = Braise.AmbreClair)
                Note("Calories en plus du repos, estimées à 20 ou 30 % près. La plupart des applis affichent davantage, car elles comptent aussi ce que tu brûlerais assis.")
            }
        }
    }
}
