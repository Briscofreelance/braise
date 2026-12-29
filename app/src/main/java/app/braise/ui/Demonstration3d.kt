package app.braise.ui

import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import app.talktofit.exerciseplayer.ExerciseLibrary
import app.talktofit.exerciseplayer.ExercisePlayer
import app.talktofit.exerciseplayer.ExerciseSex
import app.talktofit.exerciseplayer.ExerciseTheme
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState

/** Essai : démonstration 3D (TalktoFit 3D Exercises, MIT) pour les exercices copiés dans assets/3d. */
@Composable
fun Demonstration3d(id: String) {
    val contexte = LocalContext.current
    val charge by produceState<Pair<app.talktofit.exerciseplayer.Exercise, ExerciseLibrary>?>(null, id) {
        value = withContext(Dispatchers.IO) {
            val lib = ExerciseLibrary(contexte.assets, "3d")
            lib.exercises().firstOrNull { it.id == id }?.let { it to lib }
        }
    }
    val (exercice, bibliotheque) = charge ?: return
    ExercisePlayer(
        exercice, bibliotheque,
        Modifier.fillMaxWidth().aspectRatio(3f / 2f).clip(RoundedCornerShape(18.dp)),
        sex = ExerciseSex.FEMALE, theme = ExerciseTheme.DARKEST, accent = androidx.compose.ui.graphics.Color(0xFFE8160C),
    )
}
