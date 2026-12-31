# Research for 0.42: gym workouts from watches

Read on 30 December 2026. Constants were read from the library the app uses (Health Connect 1.1.0), not from memory.
**No statement here means that a real watch was tried.**

## Four levels of certainty

| Fact | 1. The phone's health app can hold it | 2. The maker says it sends it | 3. What this app can link to one workout |
| --- | --- | --- | --- |
| Start, end, kind, source app | Both | Samsung: "Exercise, session" | Yes, always |
| Device | Optional on both | Not stated | Only when given |
| Identifier, change and deletion | Health Connect: identifier and a change feed. Apple: identifier; a change is a new record and a deletion | Samsung "inserts or updates" | Yes. On a new phone the identifier changes, so the app also compares source, start and end |
| Heart rate | Both, as separate readings | Samsung: yes. Garmin: in reported lists | Health Connect: same source app and inside the workout's time. Apple: readings attached to the workout |
| Active calories | Both | Apple Watch: yes. **Samsung lists only total calories** | Same rule |
| Total calories | Health Connect. Apple only as active plus resting | Samsung: yes | Same rule, needs one more optional permission |
| Distance | Both | Samsung: yes | Shown only for machines such as rowing |
| Parts of a workout with repetitions | Health Connect "segments": squat, deadlift, pull-up and about 60 more, times and repetitions; **no weight in the version used here** | **Not in Samsung's list** | Only when the record has them, and only as a suggestion |
| Sets, weights, repetitions | Apple: no standard field | No maker found that sends them | No. The athlete adds them |
| Active time without pauses | Apple: yes. Health Connect: only through pause segments | Not stated | Only when given |

Sources: [Samsung, February 2025](https://developer.samsung.com/health/blog/en/accessing-samsung-health-data-through-health-connect) and its
[questions page](https://developer.samsung.com/health/health-connect-faq.html);
[Health Connect sessions](https://developer.android.com/reference/androidx/health/connect/client/records/ExerciseSessionRecord),
[segments](https://developer.android.com/reference/androidx/health/connect/client/records/ExerciseSegment),
[workouts guide](https://developer.android.com/health-and-fitness/health-connect/experiences/workouts);
[Apple workout kinds](https://developer.apple.com/documentation/healthkit/hkworkoutactivitytype/traditionalstrengthtraining),
[Apple data types](https://developer.apple.com/documentation/healthkit/data-types).

**Samsung.** Data goes watch, Samsung Health on the phone, Health Connect; the watch part follows Samsung's own timing. What kind a
*circuit training* session gets in Health Connect is not documented. So the app keeps the original kind, treats "other workout" as
unknown and lets the athlete say what it was. Samsung Health also *reads* Health Connect, so a workout this app wrote may be known there too.

**Garmin** sends one way, after the person allows it. Press lists ([Android Central](https://www.androidcentral.com/wearables/garmin/heres-everything-garmin-will-and-wont-share-with-google-health-connect),
[Tom's Guide](https://www.tomsguide.com/wellness/fitness-trackers/garmin-clarifies-what-data-its-sharing-with-google-health-connect-heres-the-full-list))
name calories and heart rate; none mentions sets or repetitions. **Fitbit, now Google Health**, lists exercise and total calories; its fields for strength were not found.

**History.** Health Connect gives the last 30 days, or more with the history permission the app already offers. Reading needs the app to be open.
Apple never tells an app that reading was refused; an empty answer is not proof that nothing exists.

## What other apps do

Hevy writes its workouts to Apple Health and records on the watch itself. Users of several apps report the same trouble: two apps save one workout, and it counts twice
([Athlytic](https://athlyticapp.helpscoutdocs.com/article/45-duplicate-workouts), [a Strongsplit request](https://strongsplit.userjot.com/board/p/duplicate-copies-from-apple-health)).
The usual advice is to switch one source off. No official description of adding exercises to an imported workout was found.

## What heart rate, time, calories and effort can say

| Statement | Label |
| --- | --- |
| Wrist heart rate is less reliable in resistance work: in circuit weight training 35 % of readings were within 5 beats, against 92 % in cycling ([2017](https://pubmed.ncbi.nlm.nih.gov/29135785/)). Another study found one watch good in all five activities ([2023](https://pubmed.ncbi.nlm.nih.gov/34957939/)) | Evidence, small studies, mixed |
| Calories from the wrist were poor in every activity: typical error 13 to 30 % ([2023](https://pubmed.ncbi.nlm.nih.gov/34957939/)) | Evidence |
| Heart rate says something about the heart and lungs, not about load on a muscle | Coaching custom, plain physiology |
| Length and effort together (session effort) describe a whole workout roughly | Custom, widely used |
| Rules of this app: calories are shown and never used by the coach; heart rate is shown and never decides strength progress or tiredness of a muscle | Our choice |
