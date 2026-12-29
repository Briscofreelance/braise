package app.braise.rappels

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import app.braise.MainActivity
import app.braise.R
import app.braise.sons.Sons
import app.braise.domaine.Programme
import app.braise.donnees.Catalogue
import app.braise.donnees.Depot
import app.braise.donnees.Reglages
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** Rappel quotidien et fin du minuteur de repos. */
object Rappels {
    private const val SEANCE = "app.braise.SEANCE"
    private const val REPOS = "app.braise.REPOS"

    private fun intention(c: Context, action: String): PendingIntent = PendingIntent.getBroadcast(
        c, action.hashCode(), Intent(c, RecepteurRappel::class.java).setAction(action), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    fun programmer(c: Context, r: Reglages) {
        val alarmes = c.getSystemService(AlarmManager::class.java)
        val heure = r.rappelHeure
        if (heure == null) { alarmes.cancel(intention(c, SEANCE)); return }
        var quand = LocalDateTime.now().withHour(heure).withMinute(r.rappelMinute).withSecond(0).withNano(0)
        if (!quand.isAfter(LocalDateTime.now())) quand = quand.plusDays(1)
        poser(alarmes, quand.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), intention(c, SEANCE))
    }

    fun programmerRepos(c: Context, fin: Long) {
        poser(c.getSystemService(AlarmManager::class.java), fin, intention(c, REPOS))
    }

    /** À l'heure juste si le téléphone le permet, sinon Android peut décaler jusqu'à une heure. */
    private fun poser(alarmes: AlarmManager, quand: Long, intention: PendingIntent) {
        val exacte = Build.VERSION.SDK_INT < 31 || alarmes.canScheduleExactAlarms()
        if (exacte) alarmes.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, quand, intention)
        else alarmes.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, quand, intention)
    }

    /** Déclarée comme une notification : sans cela, Android ignore la vibration quand l'appli est en arrière-plan. */
    private fun vibrer(c: Context) {
        val vibreur = c.getSystemService(Vibrator::class.java) ?: return
        val effet = VibrationEffect.createWaveform(longArrayOf(0, 250, 150, 250), -1)
        if (Build.VERSION.SDK_INT >= 33) vibreur.vibrate(effet, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_NOTIFICATION))
        else @Suppress("DEPRECATION") vibreur.vibrate(effet, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).build())
    }

    fun annulerRepos(c: Context) = c.getSystemService(AlarmManager::class.java).cancel(intention(c, REPOS))

    fun recevoir(c: Context, action: String?) {
        val depot = Depot.obtenir(c)
        val donnees = depot.donnees.value
        when (action) {
            REPOS -> {
                if (donnees.reglages.vibration) vibrer(c)
                if (MainActivity.visible) Sons.jouer(c, Sons.Son.REPOS)
                else notifier(c, "repos", "Repos terminé", "C'est reparti pour la série suivante.")
            }
            SEANCE -> {
                val jour = LocalDate.now()
                val seance = Programme.seance(donnees, Catalogue.charger(c), jour)
                val faites = donnees.jours[jour.toString()]?.series?.size ?: 0
                if (seance != null && faites < seance.totalSeries)
                    notifier(c, "seance", seance.titre, "${seance.totalSeries - faites} séries t'attendent.")
                programmer(c, donnees.reglages)
            }
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> programmer(c, donnees.reglages)
        }
    }

    private fun notifier(c: Context, canal: String, titre: String, texte: String) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val gestion = NotificationManagerCompat.from(c)
        gestion.createNotificationChannel(NotificationChannel(canal, if (canal == "repos") "Minuteur de repos" else "Rappel de séance", NotificationManager.IMPORTANCE_HIGH))
        val ouvrir = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        gestion.notify(
            canal.hashCode(),
            NotificationCompat.Builder(c, canal).setSmallIcon(R.drawable.ic_flamme).setContentTitle(titre).setContentText(texte)
                .setContentIntent(ouvrir).setAutoCancel(true).setPriority(NotificationCompat.PRIORITY_HIGH).build(),
        )
    }
}

class RecepteurRappel : BroadcastReceiver() {
    override fun onReceive(contexte: Context, intention: Intent) = Rappels.recevoir(contexte.applicationContext, intention.action)
}
