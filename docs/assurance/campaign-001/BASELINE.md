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
