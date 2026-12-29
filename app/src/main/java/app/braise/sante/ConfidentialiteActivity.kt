package app.braise.sante

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.braise.ui.ThemeBraise

class ConfidentialiteActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ThemeBraise {
                Surface(Modifier.fillMaxSize()) {
                    Text(
                        "Braise lit tes pas et ton sommeil pour remplir ta journée. Ces données restent sur ce téléphone : l'appli n'a pas accès à Internet et n'écrit rien dans Health Connect.",
                        Modifier.safeDrawingPadding().padding(24.dp),
                    )
                }
            }
        }
    }
}
