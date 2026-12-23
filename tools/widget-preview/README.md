# Widget previews (development only)

Draws the app's real widgets as Android `RemoteViews`, off-device, with invented data. It compiles the code in
`app/src/main/java/org/racedaydreams/widgets`, so the pictures cannot differ from it. It is a separate Gradle project
and nothing here ships.

`tools/widget-preview/run.sh build/sheets ../../docs/product-maturity-0.31/widget-previews` draws every page in three
styles, light and dark, at normal and 200% text. It fails on shortened, clipped, hidden or mid-word-broken text, and on
any visible difference from the approved sheets.

These are **not** phone screenshots: fonts are Android's Roboto, and a phone maker's font and launcher corners differ.
Text contrast is covered by the shared `WidgetSetupTest`. `settings.js` drew the 14C.1 Settings concepts.
