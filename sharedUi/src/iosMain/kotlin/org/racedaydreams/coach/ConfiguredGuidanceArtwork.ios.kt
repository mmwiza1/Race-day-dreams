package org.racedaydreams.coach

import androidx.compose.runtime.Composable
import org.racedaydreams.coach.application.AppleGuidanceArtwork
import org.racedaydreams.domain.strength.TechniqueIllustrations

@Composable
internal actual fun ConfiguredGuidanceArtwork(artwork: TechniqueIllustrations.Artwork) {
    AppleGuidanceArtwork(artwork)
}
