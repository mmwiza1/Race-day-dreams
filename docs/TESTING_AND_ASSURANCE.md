# Testing and assurance policy

**The one place for these rules.** Approved by the owner on 28 December 2026. They apply equally to Claude, Codex and every future agent. If another document disagrees, this one is right:
correct the other. Why these choices were made, with the measurements: [testing strategy review](testing-strategy/README.md).

## Philosophy

1. **Test intelligently, not repetitively.** Repeat a test when something it depends on changed, never because a commit, branch or merge is new. *Test the code, not the branch.*
2. **Comprehensive testing stays comprehensive.** Every app release has every suite, run or proved. Whole-product campaigns are not replaced by CI.
3. **Protect what is essential.** Athlete data, real storage, known past faults, recording recovery, old backups, security, signing, the origin of files, the signed update, release integrity. These
   are never traded for minutes.
4. **Evidence over assumption.** Before removing or adding a check, look at the risk, what it has found, its cost, what depends on it, what happens if it is missing, and what else would notice.
5. **Improve the whole process.** Reliability, waiting time, machine time, simplicity and the quality of evidence together. Fewer minutes alone is not success.

Never skip, disable or quarantine a test, weaken an assertion, or call a check passed that did not run.

## What runs, and when

| Situation | What runs |
| --- | --- |
| Working on a piece | Focused local tests. Push checkpoints and documents with `[skip ci]`. Never use it to avoid a check that the change needs |
| Before pushing shared code or tests | `bash scripts/check-ios-kotlin.sh`, and compile the Android tests |
| Draft pull request, ordinary push | Quick checks, a focused Android 15 set, iPhone shared tests, and iPhone on-screen tests if native iPhone code changed. **Never merge approval** |
| Ready pull request, ordinary push | The plan below, then one gate |
| `main`, app version changed | The same plan, promoted files, then signing and publication |
| `main`, no app version changed | Merge with `[skip ci]` in the title. Nothing to publish |
| Version tag | Everything, always |

A ready pull request runs in this order:

1. **`release-ready`**, about a minute: every script test, then the plan.
2. **`formatting`, `host-tests`, `code-check`**, side by side on Linux, about ten minutes. Host tests include the coaching simulations, database, backups and real-storage journeys. `code-check`
   compiles the app and all tests for Android, and type-checks them for iPhone.
3. **Android 9, 15 and 16, and the iPhone jobs**, side by side. They start only when step 2 passed or is proved.
4. **`Release gate`**. The only check that decides.

A failure in one job never stops or repeats another.

### Proportion: documents and infrastructure

Decided by the owner on 28 December 2026.

| The pull request changes | What runs |
| --- | --- |
| Only documents or pictures of the app | **No app test at all.** Script tests, formatting and the gate: a few minutes |
| Only tools: scripts, workflows, formatting rules | Script tests, formatting, the gate, and **only the checks that use the changed tool or whose own workflow job changed** |
| Anything in the app, or a file nobody has classified | The full plan above, with reuse |

Examples: the release gate needs no app test; `run-android-gate.sh` needs the three Android versions and no Mac; `check-ios-kotlin.sh` needs the compile check and the iPhone jobs; a new script that nobody
has classified needs everything. The groups are in `test-evidence.py`, and the gate works the answer out again.

**Before starting an emulator or Mac for an infrastructure change, tell the owner what is affected and why smaller tests are not enough.** Prove new decision logic with made-up cases first. Merge such a
change without another run on `main`.

**Android versions.** Every app release is tested on Android 9, 15 and 16. The picture tour (`CoachingScreenshotTest`) runs on Android 15 only. Android 9 and 16 keep the seven parts of it that depend
on the version: phone colours, window sizes, permission and installer pages, very large text, and one walk through the real app. `scripts/run-android-gate.sh` lists them. A new test
that depends on the Android version goes in that list. Leaving out Android 9 or 16 by risk is still being studied and **needs the owner's approval**.

## Looking and using: four levels

Requested by the owner on 29 December 2026. **Seeing that a page looks right and proving that it works are different activities.** Use the lowest level that gives enough evidence for the change and its
risk. Do not start an emulator or simulator only to look at a few pages when valid pictures exist.

| Level | Enough for | Never proves |
| --- | --- | --- |
| **1. Look at what exists**: artwork files, valid pictures, the owner's screenshots | Illustrations before integration; finding or describing a visual fault; pages that a change did not touch | That a changed page is now right |
| **2. Fresh pictures of the affected pages only** | Alignment, spacing, typography, colours, wording, illustrations in place | Anything in the list below |
| **3. Use it**: a device test or a walk of the affected journey | New or changed behaviour | The rest of the app |
| **4. Whole-product assurance** | A campaign the owner approved | A real phone |

**A picture never proves** navigation, the keyboard, names and order for a screen reader, saved data, that a control works, recording, links between features, or any other behaviour. Those need level 3.

**A level never replaces a gate.** The levels choose the extra looking and walking around a change. Every suite in "What runs, and when" still runs or is proved.

**An old picture counts** only if all of this is unchanged since it was taken: the page's code and shared parts, its words, pictures and theme, the display (platform, size, light or dark, text size), and
the state shown. Either `python3 scripts/screenshot-source.py` prints the source recorded with the picture, or the person compares the files and records both commits. In doubt, take a new one. So an old
picture can show a fault, but **the changed page itself always needs a fresh one**.

**Getting a fresh picture,** cheapest first:

1. The pictures the ordinary checks make: `docs/screenshots` and the artifacts `actual-build-screenshots-api-35` and `ios-review-screenshots`. If the page is missing, add it to that tour in the same pull
   request, not to a separate walk.
2. Extra pictures in an emulator or simulator session that is needed anyway. Collect the requests and take them together.
3. A session of its own, for the affected pages and states only. Record why 1 and 2 were not enough.

**Main new pages need a picture before release** (owner, 31 December 2026). Three kinds of evidence, never called by each other's name:

| Kind | What it is | Counts for this rule |
| --- | --- | --- |
| **Preview made from code** | The page drawn on a computer, without the running app: [example](connected-workouts-0.42/pictures/README.md) | No. Useful early and beside the others. Always labelled as a preview |
| **Screenshot of the app** | The page in the real app, on an emulator, simulator or phone | Yes, once it is collected and somebody has looked at it |
| **Used** | The page operated by a test, a walk or a person | It proves behaviour (level 3). It needs a picture as well |

Representative is enough: the main pages in their main state, on both platforms where they differ. This asks for no walk for every visual change and no extra CI job: use the tour, the sessions that run anyway, the kept apps and evidence that still fits.

**Take the higher level when** a "visual" change can alter behaviour: wording that a screen reader speaks or a test looks for, a control that moves, shrinks or can be covered by the keyboard, or text
that must still fit at the largest size. Look on both platforms when the page is drawn differently on each: page frame, date pickers, keyboard, permission pages, widgets.

**In a campaign** the approved interactive coverage stays. A page only looked at is counted as **V**, or **E** if the picture is older, never as **I**.

**Before a walk starts (0.42),** `scripts/audit/check-walks.py` looks at its plan, in seconds and before any emulator or Mac. Each part must say what it *proves* that only a running app can show. A part that
only opens pages is refused, unless it says why the ordinary pictures are not enough. Words it presses that are not in the app are listed. Also:

- Walk only the journeys whose code changed since the last walk that passed, not the whole list again.
- After a failed walk, correct and repeat that part only.
- Walk an iPhone after the Android walk of the same journey passed: most faults in a script show there first.

Measurements and reasons: [visual and functional verification](assurance/VISUAL_VERIFICATION.md), [the walks of 0.41](connected-workouts-0.42/EFFICIENCY.md).

## The release pictures

`docs/screenshots` belongs to a release: the Android 15 job makes it, and the release page shows it. The gate line **Release pictures** says whether it still fits. All other pictures (walks, reports, iPhone review pictures) are
reusable evidence with their own origin, and are never asked for here.

| What changed | Answer |
| --- | --- |
| Notes, storage, imports, recording, iPhone code, tests, scripts, other jobs | Not needed. The pictures stay valid |
| A page, its words, art or theme, the coaching rules it shows, the picture tour, or the Android job itself | The pictures of this source must be there. The Android 15 job, which such a change needs anyway, makes them, and `canonical-screenshots` adds them |
| New code of a kind nobody has listed | Counts as visible, until it is added to `NOT_SHOWN` in `scripts/screenshot-source.py` |

No emulator or simulator is ever started for this check. Look yourself with `python3 scripts/screenshot-source.py --check`: it names the changed files and what to do. **It cannot judge looks.** A change to a rule may alter no
picture and still ask for the set; that costs one short job.

## When an earlier result counts

`scripts/test-evidence.py` decides for one job at a time. **All** of this must hold:

| | |
| --- | --- |
| Complete | That job passed, with every step in its list. Another job of the same run may have failed |
| Ours | A pull request run of `android.yml` in this repository, never a fork |
| Recent | Finished at most 14 days ago, because GitHub changes its machines under the same name |
| Same | No changed file can affect that job, and its own part of the workflow is identical |
| Known | Every changed file belongs to a folder somebody has classified. **A new folder means everything runs** |

The lists name what is *safe*, never what is dangerous. Data under `docs/` that a test reads counts as source. The owner can set the repository variable `RDD_FULL_VALIDATION` to `true`: then
nothing is reused.

Release files follow *build once, verify and promote*: see [Reusing release files](DEVELOPMENT_WORKFLOW.md#reusing-release-files). Signing, the signed update, checksums and the download check always
run on `main`.

**By hand:** when a person reuses evidence outside these scripts, record the tested commit, the run, the result and the comparison.

## The gate

`scripts/release-gate.py` runs after everything, even after failures. It asks GitHub what really happened, and checks reused evidence a second time.

| Answer | Accepted |
| --- | --- |
| Passed | Yes |
| Valid evidence reused | Yes |
| Not needed: only documents or tools changed, and none that this check uses (pull requests only) | Yes |
| Failed · cancelled · missing · expired · incompatible · untrusted origin · skipped · unclassified | **No** |

**A skipped job is never a passed test.** A failure in the current run is never covered by older evidence. If the gate cannot ask GitHub, it refuses. On a draft it has another name, so that a draft
can never satisfy a branch rule.

**Every requirement of the release (0.42).** C1-05 was planned for 0.41, forgotten, and noticed only after publication. So the gate also reads the release's `docs/*/RECONCILIATION.md` with `scripts/release-requirements.py`.
It refuses when a part of the brief, a finding planned for this version or a line of `OUTSTANDING.md` is missing from that page, or has no answer:

| State | Accepted when |
| --- | --- |
| `done` | The last column names the proof |
| `partly`, `unverified`, `deferred by the owner` | The last column begins with the owner's approval and its date. The line also stays in the register it came from |
| `after the merge` | Only for publication itself |

**Two lines belong in every release's `RECONCILIATION.md`** (owner, 31 December 2026), because 0.43 was merged without its rehearsal:

| Line | Done when |
| --- | --- |
| The [list before "ready"](DEVELOPMENT_WORKFLOW.md#before-a-pull-request-is-marked-ready) | It was gone through before the first full run |
| The [rehearsal of the publication](DEVELOPMENT_WORKFLOW.md#reusing-release-files) | Its run number stands there, **before** the merge. A publication that went well does not replace it |

A missed step is recorded as a deviation and is never marked done afterwards.

It runs inside the existing gate; there is no extra job. A pull request that does not raise the app version does not need it. The script finds what is missing, not whether an answer is true: read the proof.

**A proof must go the way the athlete goes** (owner, 31 December 2026). Evidence for something the athlete does must cover the app's own production path, from the button's code to the result. A test of the storage function below it is not enough alone. C1-20 was called
done in 0.42 because the storage code passed, while the Android button above it lost the saving.

- It matters most for import, backup, restore, saving, editing, deletion and making a programme. Name the path in the last column of `RECONCILIATION.md`.
- Keep it in proportion: a computer test through the same platform class is often enough. It does not ask for a walk or a new job.

## iPhone: six different things

The December 2026 rule "iPhone simulator tests only when iPhone functionality changes" stays, and is now exact: **a change that cannot affect the iPhone app reuses the last iPhone result. It does not
go without one.**

| | When |
| --- | --- |
| 1. **Fresh native tests** (`apple-shared`): shared tests on iPhone, start, on-screen tests | Shared code, native iPhone code, build files or their tests changed, or no valid result exists |
| 2. **Reused iPhone result** | Only Android code, Android tests, host tests or documents changed since |
| 3. **Packaging a new IPA** (`apple-device`) | A file that goes into the app changed. A corrected iPhone test alone does not need it |
| 4. **Checking a promoted IPA** | Every release: commit, version, contents and checksums, even if nothing was rebuilt |
| 5. **Simulator app for our own use** | Built by `apple-shared` whenever it runs, kept as `experimental-ios-simulator-app`. Walks use it whenever it still fits and build one only otherwise: [how](assurance/VISUAL_VERIFICATION.md#v-1-as-built-29-december-2026) |
| 6. **Simulator app for the public** | **No longer published**, from the next release. Older ones stay where they are |

Public iPhone files are the standard unsigned IPA, the experimental widget IPA and the unsigned ZIP. Both IPAs come from one build.

### What the Linux check can and cannot find

`scripts/check-ios-kotlin.sh` type-checks about 1,140 shared files, app and tests, for the iPhone simulator, in two to three minutes and without a Mac.

| Finds (each tried with a planted fault) | Cannot find |
| --- | --- |
| A call that exists only on Android or the JVM, such as `String.format` or `java.io.File` | A fault in Swift, or between Swift and Kotlin |
| A name or type error in shared iPhone code or its tests | A fault in `AppleSqliteDatabase.kt`, which is replaced by a stand-in |
| A test name that iPhone does not allow | Linking, packaging, permissions text, widgets |
| An `expect` without its `actual` | **Any behaviour.** It runs no test |

It never replaces the native tests, the simulator, or packaging.

## Stage 2: observation only

Proposed: run Android 15 first, and let Android 9, 16 and the Macs wait or be left out during development when the change allows it. **It changes nothing yet.** After every ready run the gate writes a
table with `scripts/ci-report.py --observe`: what ran, what Stage 2 would have done, the minutes, and any failure it would have missed.

During 0.39, copy each table into the release evidence. At the end present: jobs it would have run and left out, evidence reused, failures found earlier, minutes and waiting time, wrong
classifications, missed dependencies and real faults it could have missed. **The owner decides. It never switches itself on.**

## Whole-product assurance

- [Plan](assurance/PLAN.md): modules, athletes, linked features, planted faults.
- [Inventory](assurance/INVENTORY.md) and [the list](assurance/coverage.csv): every feature, page and journey with its last evidence.
- [Real gym sessions](assurance/REFERENCE_WORKOUTS.md) to compare generated workouts with.
- [When to recommend it](assurance/WHEN_TO_RECOMMEND.md) and [the record of assessments and deferrals](assurance/RECORD.md).

Duties of every agent:

1. A pull request that adds, removes, renames or changes a feature, page, state or journey updates `coverage.csv` **in the same pull request**.
2. Every release report has the two sections of the [template](assurance/RELEASE_REPORT_TEMPLATE.md).
3. After **five** published app versions, or earlier when a listed sign appears, assess and recommend. Never start a campaign without the owner.
4. If the owner defers, record it. Do not ask again without something new. A deferral never relaxes a release check.
5. Never say "comprehensive" while an important gap is open. Reading code is not testing a page, and an emulator is not a phone.

## Measuring

`python3 scripts/ci-report.py --branch NAME` makes the CI table. It counts each job once: GitHub lists finished jobs again after a retry, and reports before December 2026 counted those copies. For
0.38 the real figure is 1,307 minutes, not 1,610. Corrected figures: [runner use](testing-strategy/02-RUNNER-USAGE.md).

Keep three things apart: **machine time** (all jobs added), **waiting time** (first to last), **money** (nothing: the repository is public).

**Review of this policy:** after five app versions published under it, starting with 0.39, write a separate assessment: minutes and waiting time against the
[baseline](testing-strategy/11-SAVINGS.md), what each layer found, faults that got through, and changes worth making. No further reduction happens by itself.

## Before the first full run

Run `scripts/before-full-run.sh`. It runs what stopped or spoiled three of the four full runs of 0.41: the release scripts, the version numbers, the older suites, both compilers, and a list of words and numbers
that the branch took out of the app while tests still use them. Correct such a test so that it demands the new behaviour. **Never remove or weaken a check to get a pass.**

## After a failure

1. Read the log. Find out whether the app, the test or the machine is at fault.
2. Reproduce and correct it locally, then search for the same outdated wording or class in the other suites, on both platforms.
3. Push once. Passed jobs that the correction cannot affect are reused.
4. If the correction changed only tests, tools or documents, the app is the same: repeat only the suites that failed or that the change affects. The plan decides this.
5. A job that never got a machine may be requested again. A real failure is not repeated in the hope that it passes: one repeat at most, and say so.

## Going back

- **At once:** set the repository variable `RDD_FULL_VALIDATION` to `true`. Every ready run and `main` then run everything.
- **Completely:** revert the merge commit of the pull request that introduced this policy. Nothing in the app depends on it.
- Go back if a published version has a fault that a left-out check would have caught, or if the gate accepts something it should refuse.
