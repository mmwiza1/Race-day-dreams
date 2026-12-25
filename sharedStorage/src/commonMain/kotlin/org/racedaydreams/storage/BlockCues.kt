package org.racedaydreams.storage

import org.racedaydreams.domain.settings.SettingsRepository

/** 0.34: optional signals when an interval or block changes while the workout is on screen. */
data class BlockCues(val sound: Boolean = false, val vibration: Boolean = false) {
    companion object {
        const val KEY = "strength.block-cues"

        fun read(settings: SettingsRepository): BlockCues {
            val chosen = settings.getSetting(KEY)?.split(',').orEmpty()
            return BlockCues("SOUND" in chosen, "VIBRATION" in chosen)
        }

        fun save(settings: SettingsRepository, cues: BlockCues) {
            val chosen =
                listOfNotNull("SOUND".takeIf { cues.sound }, "VIBRATION".takeIf { cues.vibration })
            if (chosen.isEmpty()) settings.removeSetting(KEY)
            else settings.putSetting(KEY, chosen.joinToString(","))
        }
    }
}
