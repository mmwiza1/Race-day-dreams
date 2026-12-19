# Audit scope and methodology (post-0.26 product assurance)

## 1. Baseline

| Item | Value |
|---|---|
| Published release | 0.26.0-test1 / version code 39, `development` release (the only release tag) |
| Production source | `3ac6a252` (squash merge of PR #69, locked to its validated head `cdaf3a03`; production code identical to the validated `16c4ed25`) |
| Main at audit start | `17f1f880` (adds documentation only, `[skip ci]`) |
| Published APK | 29,576,214 bytes, SHA-256 `49c4213d47b1dbb0a3316e8061f388ee54c0c2914911cdb6b6ec17957938077b`, signing certificate SHA-256 `e7af758a…d929d` |
| Database schema | version 20 |
| Catalogue | 382 exercises, 382 guides |
| Audit branch | `audit/post-0.26-product-assurance`, branched from `17f1f880` |

The audit is limited to the audit branch: documentation, development-only audit tests under `src/*Test/**/audit/` and evidence files under `docs/post-0.26-product-assurance/`. No production source, build configuration, CI workflow, version or release is changed. Audit tests are test source sets and are never packaged into the application.

## 2. Environment and its limits

These limits shape what the audit can honestly claim.

| Capability | Available | Consequence |
|---|---|---|
| JVM tests: shared domain, storage, health, UI unit tests; retained Java suites | Yes (4 CPU, 15 GB) | Production domain, persistence (SQLite via JDBC driver) and shared UI unit paths are executed directly |
| Android emulator | **No** (`/dev/kvm` missing; software emulation is impractical) | No interactive Android UI execution in this audit. UI evidence comes from the 533 canonical emulator screenshots and the instrumentation results CI produced **on this exact source** (`16c4ed25`, main run 49448212942) |
| Apple simulator / Xcode | **No** (Linux) | iOS evidence is the 0.26 CI Apple job (25 XCTests, Kotlin/Native and Xcode build on the validated source) plus source inspection. Shared Kotlin compiling is never treated as proof of iOS behaviour |
| Physical Galaxy S24 / iPhone | **No** | GPS reliability, background execution, battery optimisation, TalkBack, VoiceOver, Dynamic Type and real performance stay **owner acceptance**, recorded in OUTSTANDING_OWNER_ACCEPTANCE.md |
| Health Connect / Apple Health providers | **No** | Executed only through the existing provider-neutral import policy and fake gateways. Provider behaviour is not claimed |
| Network to external services | Restricted | No owner data, backups or location history leave the container. No external infrastructure is tested |

## 3. Execution classes

Every audit claim and every journey step carries one class:

| Class | Meaning |
|---|---|
| **UI-CI** | Executed through production UI by CI instrumentation or screenshot suites on this source. The audit reviewed the recorded output. |
| **Domain** | Executed in this audit through production domain logic (generators, coaching, analytics, preparation). |
| **Persistence** | Executed in this audit through production storage (SQLite schema 20, repositories, backup envelope) or integration tests. |
| **Source** | Verified by reading source only. |
| **Simulated** | Behaviour modelled in an audit fixture, not production code. Used only for user decisions (for example "the user misses week 4"). |
| **Not executable** | Requires a device, provider or simulator not available here. |

A source-code walkthrough is never presented as an executed journey.

## 4. Methods

1. **Baseline regression:** run every local suite on the published source and record counts (A1).
2. **Inventory:** derive features from the navigation graphs, manifest and domain packages. Each feature gets a planned method in A1 and a confirmed outcome in A6.
3. **Previous findings:** each open or deferred item from the 0.22–0.26 registers is re-checked against current source or test output. Closed items are not reopened without new evidence.
4. **Focused audit tests:** development-only tests in `audit` packages call production code with deterministic synthetic fixtures and fixed dates. Each finding cites the test or source line that demonstrates it.
5. **Journeys:** nine synthetic profiles run through production generators, coaching review and adaptation, persistence and analytics over simulated calendars. No real-time waiting and no owner data.
6. **Visual review:** risk-based review of CI screenshots and catalogue illustrations, with the exact count reviewed recorded.
7. **Performance:** desktop JVM timings only, labelled as such, at five fixture sizes with median and slow-tail values. Never presented as phone timing.
8. **Security:** manifest and exported components, permissions, backup contents, logging, network use, signing and release configuration, dependency review, file import validation. Theoretical risks are separated from confirmed ones.

## 5. Findings rules

- IDs are `PA26-NNN`. Each carries classification, severity, separate priority, evidence, reproduction, source, root cause where known, recommendation, complexity, regression test and confidence.
- Severities follow the owner's definitions (Critical, High, Medium, Low). Severity is not inflated.
- An absent optional capability is a **feature gap**, not a defect.
- Unexecuted acceptance tests are recorded as **unverified** or owner acceptance, never as passes or bugs.
- Findings sharing a root cause are merged.

## 6. Scoring rubric (defined before scoring)

Each area is scored 0–100 against the evidence:

| Band | Meaning |
|---|---|
| 90–100 | Correct and robust across executed scenarios; no Medium or higher defects; good test coverage |
| 75–89 | Works well; isolated Medium issues or notable gaps with workarounds |
| 60–74 | Works for the main path; several Medium issues, or one High |
| 40–59 | Material defects or gaps affecting common use |
| 0–39 | Broken or largely missing |

Deductions: High −10 to −15, Medium −4 to −6, Low −1 to −2, and a material feature gap −3 to −8 depending on how central it is. Each score also states **coverage** (share of the area's features with Executed or UI-CI evidence) and **confidence** (High, Medium or Low). An area that was mainly inspected or unverified cannot score above 74, and its confidence is Low.

Journey scores use the same bands across eight criteria: task completion, discoverability, ease of use, functional correctness, coaching suitability, analytical usefulness, reliability and error recovery.
