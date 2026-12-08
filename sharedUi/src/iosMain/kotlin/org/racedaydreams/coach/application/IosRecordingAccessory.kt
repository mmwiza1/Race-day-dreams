package org.racedaydreams.coach.application

import org.racedaydreams.domain.recording.RunMetricsEngine
import platform.UIKit.UITabBarController

/**
 * The native recording accessory (6D): on iOS 26 and later a `UITabAccessory` set as the tab bar
 * controller's `bottomAccessory`, shown while a recording is minimised. Kotlin/Native's UIKit
 * bindings predate iOS 26, so the app's Swift code implements this and registers it with
 * [registerNativeRecordingAccessory] only when `UITabAccessory` is available; otherwise the shell
 * keeps the 6B "Return to recording" banner.
 */
interface IosRecordingAccessory {
    /** Sets the accessory on [tabs]; tapping it calls [onTap]. */
    fun show(tabs: UITabBarController, onTap: () -> Unit)

    /** Updates the text and its accessibility label and value; no layout or timer of its own. */
    fun update(
        title: String,
        detail: String,
        accessibilityLabel: String,
        accessibilityValue: String,
    )

    /** Removes the accessory and releases its tap action. */
    fun hide(tabs: UITabBarController)
}

/** Swift registers the iOS 26 accessory at launch (before the shell is created). */
fun registerNativeRecordingAccessory(accessory: IosRecordingAccessory) {
    IosRecordingAccessories.native = accessory
}

internal object IosRecordingAccessories {
    var native: IosRecordingAccessory? = null
}

/**
 * What the accessory says, from the recorder's published status only: no timer of its own, no extra
 * location updates and never an estimated distance (the recorded distance, or nothing).
 */
internal data class RecordingAccessoryContent(
    val title: String,
    val detail: String,
    val accessibilityLabel: String,
    val accessibilityValue: String,
) {
    companion object {
        fun of(
            status: RunMetricsEngine.Status?,
            finishing: Boolean,
            imperial: Boolean,
        ): RecordingAccessoryContent {
            val title =
                when {
                    finishing -> "Saving run"
                    status?.paused() == true -> "Recording paused"
                    else -> "Recording"
                }
            if (status == null)
                return RecordingAccessoryContent(title, "Return", "Return to recording", title)
            val time = recordingTime(status.elapsedMillis())
            val metres = status.metres()
            val distance =
                if (metres <= 0.0) null
                else if (imperial) "${recordingDecimal(metres / 1_609.344)} mi"
                else "${recordingDecimal(metres / 1_000)} km"
            val spokenDistance = distance?.replace(" mi", " miles")?.replace(" km", " kilometres")
            return RecordingAccessoryContent(
                title,
                listOfNotNull(time, distance).joinToString(" · "),
                "Return to recording",
                listOfNotNull(title, time, spokenDistance).joinToString(", "),
            )
        }
    }
}
