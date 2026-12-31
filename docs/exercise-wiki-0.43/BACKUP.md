# The Android backup button (OUT-09)

**Corrected:** the button used to collect the finished file in memory and then save it. Now the file is made in the app's private storage, checked there, and copied to the place the athlete chose in small blocks. The complete backup uses the same code. The format, the 128 MB ceiling, checking and restoring did not change.

## Memory

Invented workouts, on a computer with Android's code and a limited process. **Not measured on a phone.** The figures of 0.43 hold the whole test process with its simulated Android, so the app itself needs a little less.

| Workouts | File | 0.42 button | 0.43 button |
| ---: | ---: | ---: | ---: |
| 900 | 31 MB | 128 MB | Works in 224 MB, the smallest limit tried |
| 1,800 | 62 MB | 256 MB | Works in 224 MB, the smallest limit tried |
| 3,600 | 125 MB | 384 MB | **256 MB.** At 224 MB the app says that there is not enough free memory |

Memory still grows with the history, because the finished file is read back and checked before it is handed over. That part stays open.

## What can go wrong

`BackupButton043Test` runs in the ordinary Android tests, on an emulator. Its first journey presses the real button in Settings and receives the file as Android's file window would give it.

| Case | Result |
| --- | --- |
| 900 workouts, saved with the button and restored | All 900 are back |
| 1,800 and 3,600 (Android 15 only; the code is the same everywhere) | Saved, or refused in words when the device lacks memory; no workout is lost and no private file is left behind |
| The chosen place is full or closes halfway | The app says so; the training stays |
| The place cannot be opened | The app says so |
| A damaged file is restored | Refused before anything changes |
| A shorter backup over an older, longer file | The new file is complete, with nothing of the old one behind it |
| Older backups | The compatibility tests of earlier versions still run |

**Not tried:** a large backup on a real phone; the phone being switched off while it copies. An incomplete copy can then stay in the chosen place, and it is refused when restored.
