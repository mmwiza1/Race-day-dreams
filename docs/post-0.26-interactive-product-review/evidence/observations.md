# Interactive observations log (E1–E4)

Raw, dated observations taken from the published 0.26.0-test1 APK on emulator-5554 (API 28, TCG).
Each line: screen/flow · observation · screenshot. Classified later in FINDINGS_REGISTER / STRENGTHS_REGISTER.

## Profile HYB (Running + strength, Half Marathon "Spring Half" 18 Apr 2027, Finish, 3 runs Tue/Thu/Sat, gym Mon/Wed) — created through UI
- Starting path · four choices, no bouldering/climbing path (PA26-009 reproduced) · e1-hyb-01 / e0 shots
- Baseline step · "Performance-focused training" heading shown for a user with no history; the details explain it is *not yet supported*. Headline reads like an assignment → confusing wording (new, Low) · e1-hyb-02-status-why
- Baseline step · thresholds explicitly labelled "transparent product heuristics, not universal training rules" (strength: honest coaching copy) · e1-hyb-02
- Goal step · race name + platform date picker work; date picker opens on tomorrow, earlier dates disabled · e1-hyb-04/05
- Approach step · Finish / Target Time / Maximum Performance + "What do these mean?" + strategy "Distance First" · e1-hyb-06
- Week step · runs-per-week dropdown, running days and gym days grids, "Running and gym training can share a day" · e1-hyb-08
- Review · clear plain-language summary of all choices · e1-hyb-09
- Home · Today's run Easy 15 min Light; Start with Live Coach; next 7 days shows 3 runs, **gym days (Mon 21) are not marked** in the 7-day strip although the profile has gym Mon/Wed · e1-hyb-10/11
- Home · Coming up: Thu Easy 15 min, **Sat "Long run" 15 min** — long run equals the easy run in week 1 for a no-history half-marathon user (conservative low-confidence start; label "Long run" for 15 min may read oddly) · e1-hyb-11
- Home · race countdown card "124 days Spring Half", Run now / Gym now shortcuts, "How am I doing? Still learning your training 0/0" · e1-hyb-12
- Home · "Log and adjust" offers Log strength / Add weight / Not feeling 100% / Review running baseline; no bouldering entry on Home · e1-hyb-14
- Home (TalkBack descriptions) · Monday 21 Dec is announced "rest day, nothing scheduled" although Monday is a selected gym day; gym days never appear in the 7-day strip · e1-hyb-11, dump after e2-boulder-05
- Strength · onboarding gym days Mon/Wed do **not** create a strength programme; Strength shows "No strength programme" + Create programme. Gym-day selection has no visible effect on Strength · e1-hyb-15
- Strength · bouldering reachable only at Strength → scroll ×3 → More detail → Bouldering (PA26-009 reproduced: 3 scrolls + 1 tap from Strength tab, absent from Home and starting path) · e1-hyb-17, e2-boulder-01

## Bouldering live session (UI-executed)
- Live session screen: timer, Attempts/Sends/Flashes, Add problem, Finish and review · e2-boulder-02
- Add problem sheet: V-scale/Font toggle, VB–V17 grid, attempts stepper, Flash/Sent/Not sent, Save. Logging a problem = 3 taps minimum (Add, grade, Save) + (attempts−1) taps · e2-boulder-03
- Logged V2 (1 attempt, default "Sent"), V3 (3 attempts, Sent), V4 (5 attempts, Not sent) → totals 9/2/0 correct · e2-boulder-04
- Default outcome is "Sent" even at 1 attempt; a 1-attempt send is recorded as Sent rather than Flash unless the user changes it (minor semantics/UX; user can choose Flash) · e2-boulder-04
- Process kill (am kill + force-stop) mid-session → relaunch opens Home with **no indication of the unsaved climbing session**; the Bouldering screen shows "Unsaved session · In progress… · 3 problems · Resume session" and the draft is intact (draft persistence: strength; resurfacing: weak) · e2-boulder-05/06
- Finish and review: date with earlier/later day, climbing time pre-filled 5 min (elapsed), location optional, problem list; Save session → confirmation "Bouldering session saved." with summary · e2-boulder-07/08
