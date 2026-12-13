package org.racedaydreams.coach

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import org.racedaydreams.domain.strength.TechniqueIllustrations

@Composable
internal actual fun ConfiguredGuidanceArtwork(artwork: TechniqueIllustrations.Artwork) {
    val context = LocalContext.current
    val id =
        remember(context, artwork.asset()) {
            context.resources.getIdentifier(artwork.asset(), "drawable", context.packageName)
        }
    if (id != 0)
        Image(
            painterResource(id),
            artwork.description(),
            Modifier.fillMaxWidth().aspectRatio(1.5f),
            contentScale = ContentScale.Fit,
        )
}
