# Checkpoint 14C.1: widget research and design

Research and design only. No production code, version, schema or backup change. No CI.

- **Recommended:** the Stride design; four widgets (Today, Race countdown, This week, Week plan) and Bouldering last.
- **Previews:** 20 sheets in `widget-previews/`, drawn by Android's own views off-device with invented data. Not
  screenshots of finished widgets.
- **Checks:** 1,212 previews with nothing cut off; lowest text contrast 4.57:1.
- **Found:** no shared function gives planned weekly distance, and climbing projects are not in the shared app state.
  Both are small additions for 14C.2.
- **iPhone:** widgets stay out of the public IPA. Free-account use is possible but unproven and must not be promised.
- **Not verified:** real launchers, any iPhone rendering, TalkBack, VoiceOver, battery behaviour.

Decisions needed are at the end of `WIDGET_DESIGN_PROPOSALS.md`. Next: owner review, then 14C.2.
