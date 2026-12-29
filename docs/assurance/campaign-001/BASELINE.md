# Baseline

| | |
| --- | --- |
| Version | 0.39.0-test1 / 57, published 29 December 2026, 13:12 UTC |
| Released commit | `25f148265` on `main` (PR #122) |
| Built from | `05baa9acd04ddafb8005af028ab4b447b855ec33`, run [52511149099](https://github.com/mmwiza1/Race-day-dreams/actions/runs/52511149099) |
| Since then on `main` | Documents and the publication record only (`78957e4ee`) |
| Database, backup | Schema 26, format 19 |

| Published file | Size in bytes | SHA-256 |
| --- | ---: | --- |
| Android APK | 37,640,662 | `069220442fd30a5594015e9b159d697bcb1e40c871a694a99a5afaa6e669162d` |
| iPhone IPA, unsigned | 64,564,620 | `7aebe5d75fbb0ca7319cc6a605434849e821cc99757d2b3bb99bb794188ccab3` |
| iPhone IPA with widgets, unsigned | 65,282,143 | `4238c80b53b9f30641e56ebaf72f182c4b544500cbe557ed50c6a9a8a7d07455` |
| iPhone ZIP, unsigned | 64,555,012 | `2b0144167cfec1fd251645cb47cef294771516202bee03e24ee0fa323e8bd04f` |

- **Android** is walked with the published APK itself. The walker checks its SHA-256 first.
- **iPhone** has no published file a simulator can open. The walker uses the simulator app that the same run built from the same commit (`experimental-ios-simulator-app`). It is a debug build, so it
  says nothing about the speed of the published one.
- Android emulators: Pixel 2 profile, Android 15 first; 9 and 16 where the version matters. iPhone: iPhone 17 simulator, Xcode 26.6.

## Evidence carried in

Same code, same files, so not run again:

| Evidence | Where | What it proves |
| --- | --- | --- |
| Full check of the release, all jobs passed | Run 52511149099 | Host, Android 9/15/16, shared iPhone tests and 37 on-screen iPhone tests |
| Signed update 56 to 57 | Run 52527016406 | 279 rows and every setting kept |
| Android walk `r39` | Run 52524451265 | Six journeys, 24 pictures |

The iPhone walk 52491834087 used a slightly earlier commit, so it does not count here.

## The nine photographs

They did not reach this session: no picture was attached, and none is in the repository. The six sessions are therefore written from the owner's transcription alone and marked so. **Needed from the
owner:** the nine pictures, attached to a message.

## Machine runs of the campaign

| Run | What | Result |
| --- | --- | --- |
| 52533699874 | android androidrun, android closing, android deepgym, android deepother, android deepprog, android extra, android gym, android last, android lengths,  | 14 cancelled, 1 success |
| 52535398678 | android chain, android updates1, android updates2, android updates3, android updates4 | 1 failure, 4 success |
| 52536409972 | android androidrun, android api28, android api36, android chain, android closing, android deepgym, android deepother, android deepprog, android extra, | 20 success |
| 52537534518 | android api28, android api36six, android six | 3 success |
| 52538211215 | android chain | 1 failure |
| 52538341197 | ios closing, ios deepgym, ios deepother, ios extra, ios gaps, ios gym, ios last, ios other, ios plans, ios programme, ios run, ios six, ios start, ios | 12 never got a machine, 1 failure, 1 success |
| 52538958631 | android old1, android old2, android old3 | 3 failure |
| 52539205853 | android perf | 1 success |
| 52540044768 | android hard | 1 success |
| 52540176441 | android api36, android race | 2 success |
| 52540987962 | android gaps2 | 1 success |
| 52541899927 | android owner | 1 success |
| 52541925334 | ios owner | 1 success |
| 52543811798 | android gaps4 | 1 success |
| 52543816168 | ios gapsx, ios six | 1 never got a machine, 1 success |
| 52544938007 | android owner2 | 1 success |
| 52544942449 | ios owner2 | 1 success |
| 52545372492 | ios crash | 1 success |
| 52546138634 | android named | 1 success |
| 52546390090 | android hard2 | 1 success |
| 52546417504 | ios owner3 | 1 never got a machine |
| 52546550710 | ios closing, ios deepgym, ios deepother, ios extra, ios gaps, ios gym, ios last, ios other, ios plans, ios programme, ios run, ios start | 11 never got a machine, 1 success |
| 52546739128 | android owner4 | 1 success |
| 52547024604 | android six2 | 1 success |
| 52547665557 | android data1, android data2, android data3 | 3 success |
| 52548468947 | android leave | 1 success |
| 52548499180 | ios leave | 1 never got a machine |
| 52548609432 | android full | 1 success |
| 52551191018 | ios long1, ios long2, ios long3 | 1 failure, 2 success |
| 52551383859 | android gaps5 | 1 success |
| 52552803660 | android leave2 | 1 success |
| 52554532895 | android leave2 | 1 success |
| 52557257265 | ios sixb | 1 success |
| 52585885329 | ios last | 1 never got a machine |
| 52585907544 | android last | 1 success |
| 52587340343 | ios last | 1 success |
| 52592977711 | ios tread | 1 success |
| 52593004013 | android tread | 1 success |
| 52594114426 | android tread | 1 success |
| 52594719412 | ios part1, ios part2, ios part3 | 3 success |
| 52595133725 | android tread | 1 success |
| 52596421973 | android tread | 1 success |
| 52601541779 | ios tread | 1 success |
| 52601737326 | ios backup | 1 success |
| 52605745481 | ios backup2 | 1 success |
| 52615544388 | ios backup3 | 1 success |

`success` means the machine finished. Whether each walk passed was read in its own log: [pictures.csv](data/pictures.csv), column `walk_finished`. Minutes: [runs.csv](data/runs.csv).
