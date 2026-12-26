# Navigation (checkpoint 20B)

Taken from the published source (`app/src/main/java/org/racedaydreams/coach/navigation/`, 64 destinations) and checked against the running
Android app where screenshots exist. iPhone uses its own typed routes (`IosScreens.kt`) to the same shared screens; its maps were drawn from source and then walked in 20I (see the end).

## Overall

Five tabs are always visible at the top level. Settings is a cog on every page. Sub-pages have a back arrow and keep the title "Race Day Dreams".

```mermaid
flowchart LR
  subgraph Tabs
    H[Home] --- P[Plan] --- C[Calendar] --- G[Progress] --- S[Strength]
  end
  Cog[Settings cog, every page] --> Set[Settings]
  H --> W[Weekly review] & CI[Check-in] & RN[Run now] & GN[Gym now] & Race[Race page]
  P --> RP[Whole running plan] & WO[Planned run] & GS[Planned gym session] & Races[Races]
  C --> WO & GS & Races & A[Recorded activity]
  G --> T[Trends and PBs] & He[Health] & W
  S --> GN & Prog[Programme] & Lib[Exercises] & Goals[Strength goals] & B[Bouldering] & Race
```

## Running

```mermaid
flowchart LR
  Home --> RN[Run now] --> Live[Recording] --> Act[Activity detail]
  Home & Plan & Calendar --> WO[Planned run] --> Live
  WO -->|Log an indoor treadmill run| Act
  Plan --> RP[Whole running plan] --> WO
  Calendar --> Act
  Act -->|Correct, delete, shoes, feedback| Act
  Act --> Cool[Cool-down routine]
  Home --> Base[Running baseline] --> Assess[Assessment run]
```

## Strength and conditioning

```mermaid
flowchart LR
  Strength --> GN[Gym now]
  Strength --> Prog[Gym programme] --> Sess[Planned session] --> GN
  Strength --> Tmpl[Create programme] --> Rev[Preview and activate] --> Prog
  Prog --> Build[Programme builder] --> Tmpl
  GN --> Live[Live workout] --> Sum[Summary]
  GN --> WB[Workout builder and blocks] --> Live
  Strength --> Log[Log a past workout]
  Strength --> Lib[Exercises] --> Det[Exercise detail]
  Live --> Det
  Strength --> Goals[Strength goals] --> Goal[One goal]
  Progress --> PB[Strength PBs] --> Src[Workout it came from]
```

## HYROX and races

```mermaid
flowchart LR
  Plan & Calendar & Settings --> Races[Races]
  Home & Strength & Progress --> Race[Race page]
  Races --> Race
  Race -->|HYROX| Hy[Assessment, stations, pacing, race day, result]
  Hy --> Up[Preview a programme update] --> Prog[Gym programme]
  Hy --> WB[Workout builder]
  Hy --> PB[Bests] & Ex[Exercise detail]
  Race -->|Running race| Kit[Race day run and recovery]
```

## Bouldering

```mermaid
flowchart LR
  Strength & Home & Calendar --> B[Bouldering]
  B --> Live[Climbing session] --> Rev[Review] --> Det[Session detail]
  B --> Proj[Projects] --> One[Project] --> Det
  B --> Hist[History] --> Det
```

## Shared functions

```mermaid
flowchart LR
  Any[Any page] --> Set[Settings]
  Set --> Goals[Running goal] & Base[Baseline] & Health[Health sources] & Shoes & Widgets & Data[Data: backup, storage, diagnostics]
  Widget[Home-screen widget] --> Today[Home] & Race[Race page] & Cal[Calendar] & Sess[Planned gym session] & B[Bouldering]
  Alarm[Rest timer notification] --> Live[Live workout]
  Rec[Recording notification] --> Run[Recording]
  Upd[Update notice] --> Set
```

## Back, modal and conditional behaviour

- Back returns to the previous page; from a tab it returns Home. A saved run replaces its recording page, so Back does not reopen the recorder.
- A running recording or an open gym workout is offered again on Home and Gym now after a restart.
- Welcome appears only until set-up is finished. HYROX cards appear only with a HYROX race. A race page appears only with a race.
- Android accepts widget links only with its own scheme, a known discipline and an id under 256 characters. The app registers no public web or custom link.
- `strength/history` has no caller. `ui/MainActivity` is declared but not reachable by an athlete.

## Route to screen

Every screen's route is in the *route* column of [`data/screens.csv`](data/screens.csv).

## Information architecture

| Question | Finding |
|---|---|
| Are the tabs clear? | Plan and Calendar overlap: both show dated training and open the same sessions. Plan is almost only running, yet its name suggests everything. |
| Is bouldering findable? | Only by scrolling the Strength tab, from Home or from Calendar. A climber may not look under Strength. |
| Is HYROX findable? | After a HYROX race exists, yes: Home, Strength and Progress. Before that, only inside "Races". |
| Where are health readings? | Under Progress, with the connections in Settings. Reasonable. |
| Where do I start? | Home covers run, gym and climb. Good. |

A sixth tab is not recommended. Renaming Plan to "Running plan", or making it cover all sports, would remove the overlap. See NAV findings.

## Walked in 20I

The same destination was opened from every entry the app offers, on both platforms.

| Destination | From | Android | iPhone |
|---|---|---|---|
| Planned gym workout | Home, Strength, Gym now | Opens it | Opens it |
| Planned gym workout | Calendar | **Empty log form (NAV-01)** | Opens it, by route test; the day did not open for the walker |
| Finished gym workout | Strength, Progress | Opens it | Opens it |
| Finished gym workout | Plan | **Empty log form (NAV-05)** | **Blank page (NAV-05)** |
| Finished gym workout | Calendar | **Does not open (NAV-07)** | **Does not open (NAV-07)** |
| Finished run | Calendar | Opens it | Opens it |
| Finished run | Plan | **Does not open (NAV-07)** | **Does not open (NAV-07)** |
| Unfinished workout | Home, Gym now | Offered | Offered |
| Unfinished workout | Strength | **Not mentioned (NAV-08)** | **Not mentioned (NAV-08)** |
| Active gym programme | Strength, Home, Calendar | Shown | Shown |
| Active gym programme | Plan | **Not mentioned (NAV-06)** | **Not mentioned (NAV-06)** |
| HYROX practice workout | HYROX page | Refused once, then opens (FUNC-04) | **Never usable (FUNC-04)** |
| Race set-up | First start | Guided steps | **Empty Plan page (UX-08)** |

Back always returned to the page before. On iPhone, exercise and workout-builder pages offer two ways back, one above the other (UI-07).

```mermaid
flowchart LR
  subgraph iPhone now
    A[First start: train for a race] --> B[Empty Plan page] --> C[Edit goal and routine] --> D[Long form set to General Fitness]
  end
  subgraph Proposed, not built
    E[First start: train for a race] --> F[Your running] --> G[Race, approach, week] --> H[Verdict and first week]
  end
```
