package org.racedaydreams.storage

import org.racedaydreams.domain.settings.SettingsRepository

/** Optional signals of every workout timer while the workout is on screen (0.34, 0.41). */
data class BlockCues(
    val sound: Boolean = false,
    val vibration: Boolean = false,
    /** 0.41: the signals also count down the last three seconds. */
    val countdown: Boolean = false,
    /** 0.41: the last three seconds and the change stand out in colour. */
    val colour: Boolean = true,
) {
    val any: Boolean
        get() = sound || vibration

    companion object {
        const val KEY = "strength.block-cues"

        fun read(settings: SettingsRepository): BlockCues {
            val chosen = settings.getSetting(KEY)?.split(',').orEmpty()
            return BlockCues(
                "SOUND" in chosen,
                "VIBRATION" in chosen,
                "COUNTDOWN" in chosen,
                "NO_COLOUR" !in chosen,
            )
        }

        fun save(settings: SettingsRepository, cues: BlockCues) {
            val chosen =
                listOfNotNull(
                    "SOUND".takeIf { cues.sound },
                    "VIBRATION".takeIf { cues.vibration },
                    "COUNTDOWN".takeIf { cues.countdown },
                    "NO_COLOUR".takeIf { !cues.colour },
                )
            if (chosen.isEmpty()) settings.removeSetting(KEY)
            else settings.putSetting(KEY, chosen.joinToString(","))
        }
    }
}
