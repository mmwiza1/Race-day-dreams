# Widget design previews (development only)

Draws the 0.31 widget proposals as real Android `RemoteViews`, off-device, with invented data. It is a separate
Gradle project: the app never includes it, and nothing here ships.

`tools/widget-preview/run.sh docs/product-maturity-0.31/widget-previews/dynamic` (about a minute; needs the Android SDK,
Python 3 and Pillow) draws every design, then fails or reports on:

- text under 4.5:1 contrast (`contrast.py`)
- shortened, clipped, hidden or mid-word-broken text, and clipped icons or bars (`build/previews/cut-off-*.csv`)

`Data.kt` holds the scenes, `Directions.kt` the three designs, `Kit.kt` the view builder and fitting steps.
Fonts are Android's Roboto; a phone maker's font and launcher corners will differ.

`Dynamic.kt` adds page controls around the same three designs, `Policy.kt` is the tested prototype of the page rules,
and `settings.js` draws the Settings concept screens in HTML with those previews inside. The approved baseline is
`widget-previews/*.png` at commit `6a426887e`; `run.sh DIR approved` redraws it for comparison.
