package org.racedaydreams.recording

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** 6D: the recording keeps its chosen heart-rate sensor, and only that one, until released. */
class HeartRateLinkTest {
    private class Sensor(val name: String)

    private class Radio : HeartRateLink.Port<Sensor> {
        override var poweredOn = true
        val requests = mutableListOf<String>()

        override fun connect(peripheral: Sensor) {
            requests += "connect ${peripheral.name}"
        }

        override fun cancel(peripheral: Sensor) {
            requests += "cancel ${peripheral.name}"
        }
    }

    private val radio = Radio()
    private val link = HeartRateLink(radio)
    private val strap = Sensor("strap")
    private val other = Sensor("other")

    @Test
    fun aDroppedConnectionReconnectsToTheSameSensorWithoutScanning() {
        link.choose(strap)
        link.connected(strap)
        assertTrue(link.disconnected(strap))
        assertSame(strap, link.chosen, "The sensor identity was lost on a drop")
        assertEquals(listOf("connect strap", "connect strap"), radio.requests)
        assertEquals(1, link.reconnections)
        // Another device's events never affect the recording's sensor.
        assertFalse(link.disconnected(other))
        link.connected(other)
        assertEquals(2, radio.requests.size)
    }

    @Test
    fun bluetoothSwitchedOffAndOnReconnectsOnceAndNotWhileOff() {
        link.choose(strap)
        link.connected(strap)
        radio.poweredOn = false
        link.powerChanged(false)
        assertTrue(link.disconnected(strap))
        assertEquals(listOf("connect strap"), radio.requests, "Asked to connect while off")
        radio.poweredOn = true
        link.powerChanged(true)
        link.connected(strap)
        link.powerChanged(true) // A repeated state callback while connected.
        assertEquals(listOf("connect strap", "connect strap"), radio.requests)
    }

    @Test
    fun releasingEndsTheConnectionAndNothingReconnectsAfterwards() {
        link.choose(strap)
        link.connected(strap)
        link.release()
        assertNull(link.chosen)
        assertFalse(link.disconnected(strap))
        link.powerChanged(true)
        link.release()
        assertEquals(listOf("connect strap", "cancel strap"), radio.requests)
    }

    @Test
    fun choosingAnotherSensorReleasesTheFirst() {
        link.choose(strap)
        link.choose(other)
        assertSame(other, link.chosen)
        assertEquals(listOf("connect strap", "cancel strap", "connect other"), radio.requests)
    }

    @Test
    fun withoutAChosenSensorNothingIsEverRequested() {
        link.powerChanged(true)
        link.powerChanged(false)
        link.release()
        assertTrue(radio.requests.isEmpty())
        assertEquals(0, link.reconnections)
    }
}
