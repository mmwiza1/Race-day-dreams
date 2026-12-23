# The two iPhone files

Both are built in one CI job from the same commit, version and build number.

| | Standard | With widgets (experimental) |
| --- | --- | --- |
| File | `Race-Day-Dreams-<version>-unsigned.ipa` | `Race-Day-Dreams-<version>-widgets-experimental-unsigned.ipa` |
| Contents | The app | The app and `PlugIns/TrainingWidget.appex` |
| Signature | None | Ad-hoc: records which abilities it asks for; names no Apple account |
| Who should use it | Everyone | People who want to try widgets |

**Why ad-hoc:** the app passes data to its widget through an App Group. Signing tools read that request from inside the
two programs. An ad-hoc signature is the normal way to put it there. It does not let the file install.

**Signing:** use a tool that signs the app *and* its extension, with your own Apple ID, and gives both the same App
Group. The app and widget accept a group name changed by the tool. A free Apple ID has a limit on app identifiers;
the widget uses a second one, and the signature lasts seven days.

**Not proven:** installing, the App Group, the gallery and refreshing on a real iPhone. A simulator build and tests do
not show any of these.

**Checks:** `development-assets.py` refuses a standard file that contains any extension, and a widget file without
exactly that one. CI reads the App Group back from both programs.
