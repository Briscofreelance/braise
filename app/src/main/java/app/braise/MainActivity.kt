package app.braise

import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import app.braise.rappels.Rappels
import app.braise.ui.Appli
import app.braise.ui.ThemeBraise

class MainActivity : ComponentActivity() {
    private val etat: EtatAppli by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Le fond de démarrage (flamme et nom) n'a servi que le temps du lancement.
        window.setBackgroundDrawable(ColorDrawable(0xFF070504.toInt()))
        val barre = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(barre, barre)
        Rappels.programmer(this, etat.donnees.value.reglages)
        setContent { ThemeBraise { Appli(etat) } }
    }

    override fun onStart() { super.onStart(); visible = true; etat.actualiser() }
    override fun onStop() { visible = false; super.onStop() }

    companion object { @Volatile var visible = false }
}
