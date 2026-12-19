# Race Day Dreams 0.26.2-test1

See your next running or strength workout from the Android home screen.

## What's new

- **Next training**, a small widget for the next planned workout, and **Training ahead**, a medium widget for up to two sessions. A hybrid day can show running and strength side by side.
- Strength widgets highlight the signature exercise and its prescription. Larger layouts also show the number of working exercises and a calculated workout estimate when available.
- Tap a session to open it. Rest days can show what comes next. A separate empty state tells you when no sessions are scheduled.

## Improvements

- The widgets work offline from the app’s current training schedule. Larger text and shallow layouts give priority to the exercise and prescription.
- Running and strength have light and dark treatments with distinct jade and violet accents and accompanying text labels.

## Fixes

- The widget resolves links against the current programme. If a workout has been removed, tapping its previous tile opens the relevant training screen.

## Known limitations

- Android launchers choose the final widget dimensions, and Android may delay refreshes. The full in-place device and screen-reader checklist is in the widget handover.
- The standard unsigned iPhone app and IPA remain the app-only distribution. A separate WidgetKit build from the same source uses an App Group provisioned for both the app and extension. The standard IPA can still be re-signed through the established process.
- Physical device acceptance for USER-BUG-001 and the earlier release checklists remains open.

## Data and privacy

- Widgets show only upcoming training on the device. They reuse the existing application schedule. Their cache can be rebuilt from the stored plan and is excluded from backups.
