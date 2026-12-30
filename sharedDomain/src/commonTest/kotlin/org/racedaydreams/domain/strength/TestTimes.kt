package org.racedaydreams.domain.strength

import org.racedaydreams.domain.time.*

/** `java.time.Instant.plusSeconds` does not exist on iPhone. */
internal fun later(at: Instant, seconds: Long) =
    Instants.ofEpochSecond(at.getEpochSecond() + seconds, at.getNano().toLong())
