package app.braise.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import app.braise.EtatAppli
import app.braise.donnees.Donnees
import app.braise.sante.Sante
import java.time.LocalDate
import java.util.Locale

@Composable
fun EcranReglages(etat: EtatAppli, donnees: Donnees, fermer: () -> Unit) {
    val contexte = LocalContext.current
    val r = donnees.reglages
    var programme by remember { mutableStateOf(false) }
    var aRestaurer by remember { mutableStateOf<android.net.Uri?>(null) }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { it?.let(etat::exporter) }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { aRestaurer = it }
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val sante = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) { etat.santeAutorisee(it.isNotEmpty()) }

    if (programme) { Accueil({ etat.changerProfil(it); programme = false }, donnees.profil!!) { programme = false }; return }
    Column(
        Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp),
        Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Réglages", Modifier.weight(1f), color = Braise.Blanc, style = MaterialTheme.typography.headlineLarge)
            TextButton(fermer) { Text("Fermer") }
        }
        Choix("Refaire mon programme", false, { programme = true }, Modifier.fillMaxWidth(), "Jours, matériel, durée, poids, taille")

        Rubrique("Objectifs")
        Compteur("Eau", "${r.objectifEau} verres") { d -> etat.changerReglages { it.copy(objectifEau = (it.objectifEau + d).coerceIn(4, 16)) } }
        Compteur("Sommeil", duree(r.objectifSommeilMinutes)) { d -> etat.changerReglages { it.copy(objectifSommeilMinutes = (it.objectifSommeilMinutes + 15 * d).coerceIn(360, 600)) } }
        Compteur("Pas", milliers(r.objectifPas)) { d -> etat.changerReglages { it.copy(objectifPas = (it.objectifPas + 500 * d).coerceIn(2000, 20000)) } }
        Compteur("Protéines par kilo", "%.1f g".format(Locale.FRENCH, r.proteinesParKg)) { d -> etat.changerReglages { it.copy(proteinesParKg = (Math.round(it.proteinesParKg * 10 + d) / 10.0).coerceIn(1.2, 2.2)) } }
        Bascule("Suivre aussi les calories", r.suivreCalories) { v -> etat.changerReglages { it.copy(suivreCalories = v) } }

        Rubrique("Séance")
        Compteur("Repos entre séries", "${r.secondesRepos} s") { d -> etat.changerReglages { it.copy(secondesRepos = (it.secondesRepos + 15 * d).coerceIn(30, 240)) } }
        Bascule("Vibrer à la fin du repos", r.vibration) { v -> etat.changerReglages { it.copy(vibration = v) } }
        Bascule("Sons (série, fin du repos, objectif atteint)", r.sons) { v -> etat.changerReglages { it.copy(sons = v) } }
        Bascule("Rappel de séance", r.rappelHeure != null) { v ->
            if (v && Build.VERSION.SDK_INT >= 33) notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
            etat.changerReglages { it.copy(rappelHeure = if (v) 18 else null) }
        }
        r.rappelHeure?.let { h -> Compteur("Heure du rappel", "$h h %02d".format(r.rappelMinute)) { d ->
            etat.changerReglages { val m = Math.floorMod(h * 60 + it.rappelMinute + 15 * d, 1440); it.copy(rappelHeure = m / 60, rappelMinute = m % 60) }
        } }

        Rubrique("Pas automatiques")
        if (Sante.disponible(contexte)) {
            Bascule("Lire mes pas et mon sommeil", r.healthConnect) { v -> if (v) sante.launch(Sante.permissions) else etat.changerReglages { it.copy(healthConnect = false) } }
            Note("Via Health Connect, qui remplace Google Fit. Il faut qu'une appli ou une montre y écrive tes pas.")
        } else Note("Health Connect n'est pas installé ou pas à jour sur ce téléphone. Tu peux saisir tes pas à la main.")

        Choix("Poser le widget sur l'écran d'accueil", false, {
            android.appwidget.AppWidgetManager.getInstance(contexte)
                .requestPinAppWidget(android.content.ComponentName(contexte, app.braise.widget.RecepteurWidget::class.java), null, null)
        }, Modifier.fillMaxWidth(), "Score, séance et verre d'eau en une touche")

        Rubrique("Mes données")
        Choix("Enregistrer une sauvegarde", false, { exporter.launch("braise-${LocalDate.now()}.json") }, Modifier.fillMaxWidth(), "Fichier à garder où tu veux, sans les photos")
        Choix("Restaurer une sauvegarde", false, { importer.launch(arrayOf("application/json", "text/*", "application/octet-stream")) }, Modifier.fillMaxWidth())
        Note("Aucun compte, aucune pub, aucun accès à Internet. Si tu désinstalles l'appli, tout est effacé : pense à la sauvegarde.")
        Note("C'est un journal, pas un médecin.")
    }
    aRestaurer?.let { uri ->
        AlertDialog(
            { aRestaurer = null }, { TextButton({ etat.importer(uri); aRestaurer = null }) { Text("Remplacer") } },
            dismissButton = { TextButton({ aRestaurer = null }) { Text("Annuler") } },
            title = { Text("Remplacer tes données ?") }, text = { Text("Tout ce qui est dans l'appli sera remplacé par le contenu de la sauvegarde.") },
        )
    }
}

@Composable
private fun Rubrique(nom: String) = Text(nom, Modifier.padding(top = 8.dp), color = Braise.AmbreClair, style = MaterialTheme.typography.titleMedium)

@Composable
private fun Compteur(nom: String, valeur: String, changer: (Int) -> Unit) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
    Text(nom, Modifier.weight(1f), color = Braise.Blanc)
    Rond("−", "$nom : moins") { changer(-1) }
    Text(valeur, color = Braise.Blanc, style = MaterialTheme.typography.labelLarge)
    Rond("+", "$nom : plus") { changer(1) }
}

@Composable
private fun Bascule(nom: String, active: Boolean, changer: (Boolean) -> Unit) = Row(Modifier.fillMaxWidth().toggleable(active, role = Role.Switch, onValueChange = changer), verticalAlignment = Alignment.CenterVertically) {
    Text(nom, Modifier.weight(1f), color = Braise.Blanc)
    Switch(active, null)
}
