@file:OptIn(kotlin.experimental.ExperimentalNativeApi::class)

package org.racedaydreams.coach.application

import kotlin.native.ref.WeakReference
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import org.racedaydreams.coach.HostConfirmationRequest
import org.racedaydreams.domain.time.Instants
import org.racedaydreams.domain.time.Offsets
import platform.Foundation.NSDate
import platform.Foundation.NSTimeZone
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.defaultTimeZone
import platform.Foundation.setDefaultTimeZone
import platform.Foundation.timeZoneWithName
import platform.UIKit.UIViewController

class IosHostPresentationTest {
    private val originalZone = NSTimeZone.defaultTimeZone

    @AfterTest
    fun restoreZone() {
        NSTimeZone.setDefaultTimeZone(originalZone)
    }

    private val days =
        listOf(
            "2026-01-01",
            "2024-02-29",
            // Daylight-saving changes in Europe and North America, and the year's last day.
            "2026-03-29",
            "2026-10-25",
            "2026-03-08",
            "2026-11-01",
            "2026-12-31",
        )

    @Test
    fun dateOnlyValuesRoundTripInEveryTimeZone() {
        listOf(
                "UTC",
                "Europe/London",
                "America/Los_Angeles",
                "Pacific/Kiritimati", // UTC+14
                "Pacific/Pago_Pago", // UTC−11
                "Australia/Lord_Howe", // 30-minute daylight saving
            )
            .forEach { zone ->
                NSTimeZone.setDefaultTimeZone(NSTimeZone.timeZoneWithName(zone)!!)
                days.forEach { day ->
                    val date = IosDateOnly.toDate(day)!!
                    assertEquals(day, IosDateOnly.toIso(date), "$day in $zone")
                }
            }
    }

    @Test
    fun aMeasurementTimeIsWrittenInWords() {
        val at = Instants.ofEpochSecond(1_798_327_113L)
        // The zone it was recorded in wins; otherwise the page's own zone is used.
        assertEquals("26 Dec 2026 · 23:18", dateAndTime(at, Offsets.ofTotalSeconds(0)))
        assertEquals("27 Dec 2026 · 01:18", dateAndTime(at, Offsets.ofTotalSeconds(7_200)))
    }

    @Test
    fun invalidTextHasNoDate() {
        listOf("", "Not set", "2026-02-30", "07/12/2026").forEach {
            assertNull(IosDateOnly.toDate(it), it)
            assertNull(IosDateOnly.label(it), it)
        }
    }

    @Test
    fun todayIsTheDevicesOwnCalendarDay() {
        // 2026-03-29 00:30 UTC: the 29th in London (00:30 GMT, half an hour before the clocks
        // change),
        // still the 28th in Los Angeles, and the 29th in Kiritimati.
        val instant = NSDate.dateWithTimeIntervalSince1970(1_774_744_200.0)
        assertEquals("2026-03-29", IosDateOnly.today(zone("Europe/London"), instant))
        assertEquals("2026-03-28", IosDateOnly.today(zone("America/Los_Angeles"), instant))
        assertEquals("2026-03-29", IosDateOnly.today(zone("Pacific/Kiritimati"), instant))
        assertEquals("2026-03-28", IosDateOnly.today(zone("Pacific/Pago_Pago"), instant))
    }

    @Test
    fun labelsMatchTheRestOfTheAppAndNeverShiftTheDay() {
        NSTimeZone.setDefaultTimeZone(zone("Pacific/Pago_Pago"))
        assertEquals("7 Dec 2026", IosDateOnly.label("2026-12-07"))
    }

    @Test
    fun onceRunsOnlyTheFirstCallback() {
        val once = IosOnce()
        val calls = mutableListOf<String>()
        once.run { calls += "confirm" }
        once.run { calls += "cancel" }
        once.run { calls += "confirm" }
        assertEquals(listOf("confirm"), calls)
        assertFalse(once.claim())
    }

    @Test
    fun aConfirmationWithoutAVisibleHostIsCancelledExactlyOnce() {
        val request = HostConfirmationRequest("Delete?", "Gone for good.", "Delete", "Cancel")
        var confirmed = 0
        var cancelled = 0
        val presentedBefore = IosShellDiagnostics.confirmationsPresented.value
        // A controller that is not in a window, as a covered tab's screen is.
        val offscreen = UIViewController(nibName = null, bundle = null)
        val withdraw =
            IosConfirmations(WeakReference(offscreen))
                .present(request, { confirmed++ }, { cancelled++ })
        withdraw()
        withdraw()
        assertEquals(0, confirmed)
        assertEquals(1, cancelled)
        assertEquals(presentedBefore, IosShellDiagnostics.confirmationsPresented.value)
    }

    private fun zone(name: String) = NSTimeZone.timeZoneWithName(name)!!
}
