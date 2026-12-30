# The owner's addition to 0.41: exercise and rest timers, 30 December 2026

Word for word. It joins the existing checkpoints; it is not a separate release.

---

Additional 0.41 requirement — exercise and rest timers.

Review the existing GymRestTimer, structured workout timers, alert handling and workout session coordinator before implementing anything new.

Extend existing functionality where necessary to provide a consistent timer experience across Android and iPhone.

Requirements:

- Optional preparation countdown before starting an exercise.
- Individual exercise countdown and stopwatch functionality.
- Optional rest countdown between sets and exercises.
- Coach-recommended rest durations, with user overrides.
- Configurable automatic or manual rest timer activation.
- Work, rest and transition timers for structured workouts.
- Appropriate automatic transitions for EMOMs and interval workouts.
- Configurable sound, vibration and visual start/stop cues.
- Pause, resume, skip, reset and extend controls.
- Reliable handling of backgrounding, screen locking and interruptions, within platform restrictions.
- Clear indication of the current exercise and upcoming exercise.
- Optional timers must never prevent users from logging sets manually.

Ensure timers do not automatically fabricate completed sets, repetitions or exercise results.

Reuse the existing timing architecture and avoid introducing duplicate timer engines or unnecessary background processing.

Integrate this requirement into the existing 0.41 checkpoints, particularly flexible measurements, structured workout coaching and user experience.

Use targeted regression tests and existing CI sessions for verification. Retain physical-device sound, vibration and locked-screen verification in the outstanding assurance checklist.

Do not restart completed checkpoints unnecessarily or create a separate release.
