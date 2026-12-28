# 7. What an ordinary change needs

**Not in force.** Today every ready pull request runs everything.

## Sets

| Set | Contents | Linux / Mac minutes |
| --- | --- | --- |
| **F** Fast | Scripts, formatting, schema, all host tests including the critical journeys, guidance, Android and iPhone test compile | about 12 / 0 |
| **D** Data core | Device database, backup, migration and recording, on Android 15 | about 10 / 0 |
| **A15** | Whole device suite on Android 15; includes D | about 45 / 0 |
| **A+** | Android 9 and 16 | about 80 / 0; 50 without the picture tour |
| **O** | Optimised suite | about 20 / 0 |
| **I1** | iPhone shared tests, build, launch | 0 / 27 |
| **I2** | iPhone on-screen tests | 0 / 48 |
| **P** | iPhone release files | 0 / 51 |
| **W** | Walk of the changed pages, both platforms | by size |
| **R** | Rehearsal, signing, signed upgrade, checksums, download check | about 9 / 0 |

Minutes of F and D are estimates put together from today's step times.

**A release always needs F, A15, A+, O, I1, I2, P, W for changed pages, and R**, each run or proved. The table says what a change needs before it may merge without being a release.

## By change

| Change | Needed | Pictures | Compatibility and security | May wait for the release | May never wait |
| --- | --- | --- | --- | --- | --- |
| Documents | Script tests, link check | – | No private data in a public repository | Everything else | – |
| Exercise artwork | F (guidance, picture sizes) | Changed pictures, both themes | App size | A15, I2 | A look at every changed picture |
| Catalogue facts | F, D | Changed guides | Old workouts still show the exercise | A+, I2 | Host tests; saved exercise names |
| Android-only screen | F, A15 | Changed pages, light, dark, largest text | – | A+, O | A15 |
| Native iPhone screen | F, I1, I2 | Changed pages, small and large phone | – | P | I2 |
| Shared screen | F, A15, I1, **I2** | Changed pages on both | – | A+, O | iPhone. Shared means both |
| Running calculations | F, D, I1 | If a figure or page changed | Old runs keep their figures | A+, O, I2 | Host tests; a long history |
| Strength analytics | F, D, I1 | Changed charts | Old bests unchanged | A+, O, I2 | Real-storage journeys |
| Coaching rules | F with simulations, D, I1 | Changed advice | Accepted changes survive | A+, O, I2 | Three half marathons; strength goal; `CriticalJourneysTest` |
| Database migration | F, A15, **A+**, **O**, I1 | – | Every old schema; upgrade rehearsal; old backup restored | I2 | **Nothing about data** |
| Backup format | F, A15, **A+**, I1 | Restore pages | Every old format; damaged file; Android to iPhone and back | I2 | Same |
| GPS recording | F, A15, **A+**, O, I1, **I2** | Live page | Battery, permissions | – | Recovery after the app is stopped; phone checklist |
| Health integration | F, A15, **A+**, O, I1, I2 | Permission pages | Permission text; what is shared | – | Refusal and withdrawal; duplicates; phone checklist |
| Widgets | F, A15, **A+**, O, I1, I2 | Every style, size, theme | – | – | Android 9, because of 0.31 |
| Dependency or build tool | **Everything** | A sample | Vulnerabilities, licences, R8 rules, app size | – | O |
| Release tools and workflows | F, own positive and negative tests, rehearsal | – | Who can see the key; permissions | App suites, if no app file changed | Proof that a bad case is refused |
| New feature | F, A15, I1, I2 | Every new page and state | Real-storage journey with a goal, a race and a backup active | A+, O | That journey; an inventory entry |
| **Unknown or mixed** | **Everything** | – | – | – | – |

A change of two kinds needs both rows together.

## How linked parts are not missed

1. **By module, not by guess.** The build's own dependency graph decides. A change in `sharedDomain`, `sharedStorage`, `sharedHealth` or `sharedUi` affects both platforms. The filter
   may only ever leave out: iPhone jobs for Android-only files and documents, and Android jobs for iPhone-only files and documents.
2. **A list of what is safe, never a list of what is dangerous.** Any file not on the list means everything runs. New folders are therefore covered on the first day.
3. **No choosing of single tests inside a suite** as the reason to merge. "Changed tests first" only decides the order. The 0.33 goal fault broke Gym Now, which no list of
   changed features would have named.
4. **Real-storage journeys always run (F).** They join the features together.
5. **Releases run every suite.** A wrong decision during development is caught before publication.
6. **The filter can only add at a person's request.** A label may ask for more checks, never for fewer.
7. **The rules have tests**, with real past changes as examples: 0.31's widget layout must select Android 9; 0.33's goal change must select the journeys.
