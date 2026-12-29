package app.braise.sons

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import app.braise.R
import app.braise.donnees.Depot

/**
 * Sons courts liés à une action, jamais de fond sonore. Ils suivent le volume « système / notifications »
 * du téléphone (donc se taisent en mode silencieux) et se coupent dans les réglages.
 * Fichiers synthétisés avec ffmpeg le 27/12/2026, aucun son tiers.
 */
object Sons {
    enum class Son(val ressource: Int) {
        SERIE(R.raw.son_serie),
        REPOS(R.raw.son_repos),
        SEANCE(R.raw.son_seance),
        OBJECTIF(R.raw.son_objectif),
    }

    private var pool: SoundPool? = null
    private val ids = mutableMapOf<Son, Int>()
    private val prets = mutableSetOf<Int>()

    @Synchronized
    fun precharger(contexte: Context) {
        if (pool != null) return
        val attributs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val p = SoundPool.Builder().setMaxStreams(2).setAudioAttributes(attributs).build()
        p.setOnLoadCompleteListener { _, id, statut -> if (statut == 0) synchronized(this) { prets += id } }
        Son.entries.forEach { ids[it] = p.load(contexte.applicationContext, it.ressource, 1) }
        pool = p
    }

    fun jouer(contexte: Context, son: Son) {
        if (!Depot.obtenir(contexte).donnees.value.reglages.sons) return
        precharger(contexte)
        val id = synchronized(this) { ids[son]?.takeIf { it in prets } } ?: return
        pool?.play(id, 0.8f, 0.8f, 1, 0, 1f)
    }
}
