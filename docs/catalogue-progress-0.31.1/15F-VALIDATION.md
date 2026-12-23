# 15F: validation record

| Candidate | Result |
| --- | --- |
| `830bf263b`, run 51441905176 and 51441905116 | **Failed.** Android 9 passed in full and Android 16 passed its device tests. Two causes, both fixed in `eef132157` |

**Causes**

1. A strength session's explanation printed the guide's own phrase for 35 kinds of exercise, such as "posterior trunk
   endurance". The sentence now uses the exercise's role. The older domain suite that caught it checks this for every session.
2. A new shared test used a date function that iPhone does not have. Only the test changed.

Both could have been found before CI. `CONTINUE_CODEX.md` now lists the three local checks to run before pushing shared changes.

**Local checks on `eef132157`:** all 48 older domain suites, all shared Gradle suites, iPhone compile of every shared module and
its tests, formatting.
