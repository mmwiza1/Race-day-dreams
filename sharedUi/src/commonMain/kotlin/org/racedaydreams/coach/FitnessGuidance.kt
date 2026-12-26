package org.racedaydreams.coach

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

/** DOC-01: the same safety advice on both platforms, in Settings under privacy and safety. */
@Composable
fun FitnessGuidanceCard() =
    CoachCard {
        Text("Fitness guidance", style = MaterialTheme.typography.titleLarge)
        Text("The app recommends. The runner decides. The plan adapts.")
        Text(
            "This app provides fitness guidance, not medical care. Recommendations and estimates are not guarantees and do not promise to prevent injury."
        )
        Text(
            "If you experience chest pain, fainting, severe difficulty breathing or serious injury symptoms, stop exercise and seek appropriate medical advice."
        )
    }
