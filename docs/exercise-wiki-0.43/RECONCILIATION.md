# Every requirement of 0.43

**Done** needs a proof; anything else needs the owner's word. States: open, done, partly, unverified, deferred by the owner, after the merge.

| ID | Requirement | State | Proof |
| --- | --- | --- | --- |
| A1 | Exercise science | done | [Research](RESEARCH.md) |
| A2 | Competitor research | done | [Research](RESEARCH.md), competitors |
| A3 | Codex preparation | done | [Research](RESEARCH.md), Codex; [standard](STANDARD.md); [plan](ARCHITECTURE.md) |
| B1 | Single authoritative exercise catalogue | done | [Architecture](ARCHITECTURE.md); lessons use catalogue IDs only: `ExerciseLessonsTest` |
| B2 | Educational content model | done | `ExerciseLessons`; [standard](STANDARD.md) |
| B3 | Shared implementation | done | Lessons, search and pages in shared code; both phones open the same article |
| C1 | Catalogue-wide coverage | done | 517 of 517: `everySelectableExerciseHasOneCompleteArticle` |
| C2 | Content quality | done | [Content review](CONTENT_REVIEW.md) |
| C3 | Technique and common mistakes | done | Every mistake has its correction: `ExerciseLessonsTest` |
| C4 | Regressions and progressions | done | `easierAndHarderLeadToRealExercisesAndNeverContradict` |
| C5 | Quality review | done | Tests on all; 118 read by hand, all 51 first ones among them: [content review](CONTENT_REVIEW.md) |
| D1 | Navigation | open |  |
| D2 | Wiki home | open |  |
| D3 | Exercise article | open |  |
| D4 | Navigation between exercises | open |  |
| D5 | Accessibility | open |  |
| E1 | Search by desired capability | done | `CapabilitySearchTest`, [ten people](ASSURANCE.md) |
| E2 | Training benefit taxonomy | done | 19 fixed words: `TrainingBenefit`, `everyBenefitCanBeBrowsed` |
| E3 | Search relevance | done | Main benefits first, each with its reason: `mainBenefitsComeFirstAndEveryResultSaysWhy` |
| E4 | Existing exercise search | done | Names win over wishes: `ordinaryNamesAreNotReadAsQuestions`, `gymWordsAndMisspellingsStillFindTheExercise` |
| F1 | Running | done | Lessons, sport filter; limits in [research](RESEARCH.md) R9, R10 |
| F2 | Strength training | done | Lessons, sport filter |
| F3 | Bouldering and climbing | done | `climbingWordsKeepGeneralStrengthApartFromFingers` |
| F4 | HYROX and hybrid training | done | Only real stations are called so; [research](RESEARCH.md) R12 |
| F5 | Exercise selection | done | Every article ends with when another exercise fits better; nothing changes a programme |
| G1 | Independent artwork review | done | [Artwork](ARTWORK.md) |
| G2 | Owner-specific exercise descriptions | done | [Artwork](ARTWORK.md) |
| G3 | Exercise identities and configurations | done | [Artwork](ARTWORK.md); `CatalogueAdditions043Test` |
| G4 | Historical identities | done | Five kept, 517 to choose from: [artwork](ARTWORK.md) |
| G5 | Outstanding candidates | done | [Register](../assurance/MISSING_EXERCISES.md) |
| G6 | Additional instructional panels | done | None needed: [artwork](ARTWORK.md) |
| H1 | Production correction | done | [Backup](BACKUP.md) |
| H2 | Production-path assurance | open |  |
| H3 | Remaining scalability limitations | done | [OUT-09](../assurance/OUTSTANDING.md) stays open for the rest |
| I1 | Imported workout pages | open |  |
| I2 | Physical-device limitations | done | [Outstanding](../assurance/OUTSTANDING.md), [phone checks](../assurance/campaign-001/DEVICE_CHECKLIST.md) |
| I3 | Other outstanding items | done | [Outstanding](../assurance/OUTSTANDING.md); no speculative GPS change |
| J1 | Educational assurance | done | [Content review](CONTENT_REVIEW.md) |
| J2 | Representative educational scenarios | done | [Ten people](ASSURANCE.md), `ExerciseWiki043Test` |
| J3 | Regression assurance | open |  |
| J4 | Permanent assurance rules | open |  |
| J5 | Visual evidence | open |  |
| J6 | Release efficiency | open |  |
| K1 | Acceptance reconciliation | open |  |
| K2 | Final acceptance conditions | open |  |
| K3 | Release preparation | open |  |
| K4 | Publication | after the merge | |
| K5 | Final delivery report | open |  |
| C1-30 | Overhead Dumbbell Lunge picture corrected | done | [Artwork](ARTWORK.md) |
| OUT-08 | Imported workout pages really seen | open |  |
| OUT-09 | Android backup button copies in blocks | open |  |
