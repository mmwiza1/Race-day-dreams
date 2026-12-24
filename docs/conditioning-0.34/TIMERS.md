# How the block clock behaves

There is one clock: the workout's own active time, kept by `GymExecution` from the monotonic clock of the phone. `BlockClock.at(block, elapsed)`
turns it into what the screen shows. Nothing counts ticks, so nothing can drift, and Android and iPhone use the same code.

| Situation | What happens |
| --- | --- |
| Pause | Active time stops, so the block and interval clocks stop too. Resume continues from the same second. |
| Phone locked, or the app in the background | Time goes on. On return the screen shows the correct interval at once. No alarm, service or polling runs for it. |
| A block ends unseen | It shows "Time is up" and waits. The block's recorded time stops at its length. The athlete says how it ended. |
| Several intervals pass unseen | They stay "not recorded yet". Nothing is assumed done; they can be answered one by one or together. |
| Rotation | Nothing changes; the state is not in the screen. |
| The app is closed by the system | The start of the block was saved when it happened. The workout reopens with the right time if the phone has not restarted. |
| The phone restarts | The monotonic clock starts again, so the time away cannot be known. The workout asks to be recovered and does not count the gap. |
| The date or time is changed | No effect: the wall clock is not used for elapsed time. |

The screen refreshes once a second while the workout is visible and not otherwise. Sound and vibration are off until chosen, use the
notification volume, and work only while the workout is on the screen; a signal from a locked phone would need an exact alarm, which this
does not justify. During a recorded run the gym signals stay silent.

Checked by automated tests of the shared clock and engine. Not checked on a physical phone: sound, vibration, battery use and long locks.
