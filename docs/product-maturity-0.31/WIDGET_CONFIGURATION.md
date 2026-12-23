# Setting up widgets

**Settings → Widgets** holds the standard setup and a live preview drawn by the widget's own code.

| | Android | iPhone |
| --- | --- | --- |
| Standard setup | Used by every new widget | Used by every widget without a named setup |
| Different widgets | Each placed widget is listed and can differ; also from the launcher's own edit control | Up to a fixed number of named setups, picked by holding a Training widget and choosing Edit Widget (iOS 17) |
| Arrows | Yes | iOS 17 and later |
| iOS 16 | – | Standard setup, no arrows |
| Keep one page | Yes, until undone | Make a named setup with one page |

Choices: smart, in turn (30 minutes, 1 or 2 hours) or one page; pages and their order; which race; style; app colours;
light, dark or the phone's; less detail; arrows; page marks. Nothing changes until **Save**, and a setup with no page,
no name or no race cannot be saved.

**Backups** carry the standard setup and named setups in the existing settings table, so the backup format is still 15 and
the database schema 21. A placed Android widget's own differences and held page stay on that phone, because launcher
numbers mean nothing on another one. Unknown values from a newer version are ignored.

**iPhone limit:** iOS gives a widget no identity, so two widgets of the same size with the same setup turn together.
