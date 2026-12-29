# GitHub showcase handover: 0.39

For Codex and the owner. PR #114 was read at `9ef44b6cf` and **not changed**. The published version is in [PUBLICATION_EVIDENCE.md](PUBLICATION_EVIDENCE.md).

## Links to correct in PR #114

From 0.39, the iPhone **simulator app is no longer published**. The file `Race-Day-Dreams-latest-ios-simulator.zip` stays online so that old links work, but it **stays at 0.38.0** and will never be updated.
A page must not offer it as the latest version.

| File in PR #114 | Lines | Change |
| --- | --- | --- |
| `README.md` | 150–151 | Remove the simulator app and its checksum |
| | 123, 161 | "or run in the simulator" and "simulator installation": remove. The simulator app now has to be built from source |
| `SHOWCASE.md` | 167–168 | Remove the same two links |
| | 14, 138, 178 | The same wording |
| `TEST_BUILD.md` | 794 | The pull request keeps the simulator app for our own tests, for a limited time. It is not a public download |
| | 810–814 | Remove, or say "0.38.0 was the last published simulator app" |

"Checked by automated tests: iPhone simulator" (README 127, SHOWCASE 142) **stays true**. The other `latest` links, for Android, the standard IPA, the widget IPA and the iPhone ZIP, keep their names.

## What the public can be told

| | |
| --- | --- |
| Version | 0.39.0-test1, version code 57 |
| Exercise count | 516, unchanged |
| New pages or features | None |
| Permissions, privacy | Unchanged |

- Android and iPhone now save, back up and restore with the same code.
- The library that reads backups was updated to a version without a known low-rated weakness. **Do not write that the app is "secure" or "has no vulnerabilities".**

No picture needs replacing: no page changed its look.
