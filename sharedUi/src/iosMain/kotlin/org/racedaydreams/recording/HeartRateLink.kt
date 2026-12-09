package org.racedaydreams.recording

/**
 * Keeps the runner's chosen heart-rate sensor connected for the recording (6D). The sensor's
 * identity is kept from the moment it is chosen until the recording releases it (finish, or the
 * session closing), so a dropped connection or Bluetooth switching off and on reconnects to the
 * same sensor. Reconnecting is a pending connection request to that one known sensor, never a scan,
 * and nothing is requested once it has been released.
 *
 * Generic over the peripheral so the policy is testable without Core Bluetooth.
 */
internal class HeartRateLink<P : Any>(private val port: Port<P>) {
    interface Port<P> {
        val poweredOn: Boolean

        fun connect(peripheral: P)

        fun cancel(peripheral: P)
    }

    /** The sensor the runner chose for this recording, while it is held. */
    var chosen: P? = null
        private set

    private var connected = false

    /** Connection requests made again after a drop or a Bluetooth restart. */
    var reconnections = 0
        private set

    fun choose(peripheral: P) {
        release()
        chosen = peripheral
        if (port.poweredOn) port.connect(peripheral)
    }

    fun connected(peripheral: P) {
        if (peripheral === chosen) connected = true
    }

    /** Returns whether [peripheral] is the chosen sensor (whose readings must now stop). */
    fun disconnected(peripheral: P): Boolean {
        if (peripheral !== chosen) return false
        connected = false
        if (port.poweredOn) {
            reconnections++
            port.connect(peripheral)
        }
        return true
    }

    /** Bluetooth changed state. Every connection ends when it powers off. */
    fun powerChanged(on: Boolean) {
        val peripheral = chosen ?: return
        if (!on) {
            connected = false
            return
        }
        if (!connected) {
            reconnections++
            port.connect(peripheral)
        }
    }

    fun release() {
        val peripheral = chosen ?: return
        chosen = null
        connected = false
        port.cancel(peripheral)
    }
}
