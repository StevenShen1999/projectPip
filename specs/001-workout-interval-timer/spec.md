# Feature Specification: Workout Interval Timer App

**Feature Branch**: `001-workout-interval-timer`
**Created**: 2026-06-10
**Status**: Draft
**Input**: User description: "I want to build a workout app in Jetpack Compose, for both ios and android, I want a few things, one is an interval training timer, I can specify for example 45 seconds for x amount of repetitions, interspersed with any break periods, there should be a chime to notify to get ready to start five seconds before, and then a chime to notify that the current set is complete. I should be able to modify by drag and dropping any additional variations or breaks as well, also allowing customisation of various different lengths. For example, 45 seconds plank -> 1 minute rest -> 45 seconds dead bug. Also allow for the insertion of some youtube videos about the proper forms for these exercises, along with a text description and some rough calories burnt. Also allow the recording for the reps too, for workout exercises like squatting"

## Clarifications

### Session 2026-06-10

- Q: How does the running timer advance past a rep-based segment? → A: Per-segment choice — each rep-based segment is configured as either timed (runs on a duration) or tap-to-advance (untimed; waits until the user marks it done).
- Q: When are rep counts entered? → A: Both — quick inline entry immediately after each rep-based set (pre-filled with the target rep count), plus an editable post-workout summary for adding or correcting entries.
- Q: What are calorie estimates based on? → A: Required profile — the user must enter their body weight (age and sex optional) before calorie estimates are shown; estimates are computed from this profile. The rest of the app works without a profile.
- Q: When does the "get ready" chime play if the segment before a work interval is shorter than 5 seconds? → A: Play early — the chime fires once at the start of that short segment; it never plays mid-interval or twice.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Run an Interval Training Timer (Priority: P1)

A person working out wants to run a timed interval session. They specify a work duration (e.g., 45 seconds), the number of repetitions (sets) of that interval, and break periods between them. When they start the workout, the app counts down each segment in sequence. Five seconds before each work interval begins, a "get ready" chime sounds; when a work interval completes, a completion chime sounds. The user can see the current segment, the time remaining, and what comes next, and can pause, resume, or end the session at any time.

**Why this priority**: The interval timer is the core of the product. Without it, nothing else (sequence editing, exercise info, rep logging) has a context to exist in. A working timer with audio cues alone is a usable, valuable app.

**Independent Test**: Can be fully tested by configuring a simple interval workout (e.g., 3 × 45 seconds work with 60 seconds rest), starting it, and verifying segments advance in order, chimes fire at the right moments, and pause/resume/end behave correctly.

**Acceptance Scenarios**:

1. **Given** a configured workout of 45 seconds work × 3 repetitions with 60 seconds rest between, **When** the user starts the workout, **Then** the app runs work and rest segments in the correct order and displays a live countdown for the current segment.
2. **Given** a work interval is about to begin, **When** 5 seconds remain before its start, **Then** a "get ready" chime plays.
3. **Given** a work interval is in progress, **When** the interval's time elapses, **Then** a completion chime plays and the app advances to the next segment.
4. **Given** a workout is in progress, **When** the user pauses it, **Then** the countdown halts and no chimes play until the user resumes.
5. **Given** a workout is in progress, **When** the user locks the screen or switches away from the app, **Then** the timer continues running and chimes still play at the correct times.
6. **Given** the final segment completes, **When** the workout ends, **Then** the app indicates the session is complete.

---

### User Story 2 - Build and Edit a Custom Workout Sequence (Priority: P2)

A user composes a workout as an ordered sequence of exercise segments and break segments — for example, 45 seconds plank → 1 minute rest → 45 seconds dead bug. They add segments, set each segment's duration individually, reorder segments by dragging and dropping, and remove segments they no longer want. Saved workouts can be reopened, run, and edited later.

**Why this priority**: This turns the single-interval timer into a flexible workout builder, which is the main differentiator the user described. It depends on the timer (P1) existing to be worth running.

**Independent Test**: Can be tested by creating a new workout, adding three segments of different types and durations, dragging one to a new position, saving, reopening, and confirming the sequence and durations persisted exactly.

**Acceptance Scenarios**:

1. **Given** an empty workout, **When** the user adds an exercise segment and a break segment, **Then** both appear in the sequence in the order added.
2. **Given** a workout with segments plank → rest → dead bug, **When** the user drags the dead bug segment above the rest segment, **Then** the sequence updates to plank → dead bug → rest.
3. **Given** any segment in the sequence, **When** the user edits its duration (e.g., changes 45 seconds to 60 seconds), **Then** the new duration is reflected in the sequence and used when the workout runs.
4. **Given** a saved workout, **When** the user reopens the app later, **Then** the workout is available with its full sequence intact.
5. **Given** a workout sequence, **When** the user runs it, **Then** the timer (User Story 1) executes the segments in the saved order with the saved durations and audio cues.

---

### User Story 3 - Exercise Details with Form Videos, Descriptions, and Calorie Estimates (Priority: P3)

A user viewing an exercise (e.g., plank, dead bug, squat) can attach and watch a YouTube video demonstrating proper form, read a text description of how to perform the exercise, and see a rough estimate of calories burnt for the exercise as configured in their workout.

**Why this priority**: Form guidance and calorie context add educational and motivational value, but the app is fully usable for training without them.

**Independent Test**: Can be tested by opening an exercise's detail view, adding a YouTube link and description, confirming the video is playable from within the app, and verifying a calorie estimate is shown for the exercise.

**Acceptance Scenarios**:

1. **Given** an exercise, **When** the user adds a YouTube video link to it, **Then** the video can be played from the exercise's detail view.
2. **Given** an exercise, **When** the user adds or edits a text description, **Then** the description is saved and shown whenever that exercise is viewed.
3. **Given** the user has entered their body weight and an exercise has a duration or rep count configured in a workout, **When** the user views the exercise or completed workout, **Then** a rough calorie-burn estimate is displayed.
4. **Given** no body weight has been entered, **When** the user views a place where a calorie estimate would appear, **Then** the estimate is hidden and a prompt to complete their profile is shown instead.
5. **Given** an invalid or unreachable video link, **When** the user tries to play it, **Then** the app shows a friendly error instead of failing silently.

---

### User Story 4 - Record Reps for Strength Exercises (Priority: P4)

For repetition-based exercises like squats, the user records how many reps they completed in a set. After (or during) a workout, they enter rep counts per set, and the app keeps a history of completed sessions with their recorded reps so progress can be reviewed later.

**Why this priority**: Rep logging adds tracking value over time but is not needed to plan or run a workout.

**Independent Test**: Can be tested by running a workout containing a rep-based exercise, entering rep counts for each set, completing the session, and confirming the recorded reps appear in the session history.

**Acceptance Scenarios**:

1. **Given** a workout containing a rep-based exercise (e.g., squats), **When** a set completes, **Then** the user is offered a quick inline entry pre-filled with the target rep count, confirmable in one tap or adjustable.
2. **Given** a finished workout, **When** the user views the post-workout summary, **Then** they can add or correct rep entries for any set before the session is saved, and edit them later from history.
3. **Given** a completed workout session with recorded reps, **When** the user views their history, **Then** the session shows each rep-based exercise with the reps recorded per set.
4. **Given** the user skips entering reps for a set, **When** the session is saved, **Then** the session is still recorded with that set marked as having no rep entry.

---

### Edge Cases

- What happens when a work or rest segment is shorter than 5 seconds? (Resolved: the "get ready" chime plays once at the start of the short preceding segment — see FR-003.)
- What happens when the user's device is in silent/do-not-disturb mode? (Chimes may be suppressed; the visual countdown must remain sufficient to follow the workout.)
- What happens if the app is force-closed or the device restarts mid-workout? (The in-progress session is lost by design — sessions are only persisted on completion or early end; saved workouts and past history must never be corrupted.)
- What happens when a user tries to start a workout with an empty sequence or zero-duration segments? (Starting must be blocked with a clear message, or zero-duration segments skipped.)
- What happens when the user drags a segment while the workout is running? (Editing during an active session should be prevented or clearly separated from the running view.)
- What happens when a YouTube video is region-blocked, deleted, or the device is offline? (Show a friendly error; the rest of the exercise detail remains usable.)
- What happens when a user enters an extreme value (e.g., 10,000 reps, 24-hour interval)? (Inputs are bounded with sensible limits and validation messages.)
- What happens when a tap-to-advance segment is reached while the screen is locked or the app is backgrounded? (The workout holds on that segment indefinitely without advancing; an audio/notification cue signals that input is awaited.)

## Requirements *(mandatory)*

### Functional Requirements

**Interval Timer**

- **FR-001**: System MUST let users configure an interval workout consisting of a work duration, a number of repetitions of that work interval, and break durations between repetitions.
- **FR-002**: System MUST run the configured sequence as a live countdown, displaying the current segment type (work or break), the exercise name where applicable, time remaining in the current segment, and the next segment.
- **FR-003**: System MUST play a "get ready" audio chime 5 seconds before each work interval begins. When the preceding segment is shorter than 5 seconds, the chime plays once at the start of that segment instead; it never plays after the work interval has begun and never plays twice for the same interval.
- **FR-004**: System MUST play a distinct completion audio chime when a work interval ends.
- **FR-005**: Users MUST be able to pause, resume, skip the current segment, and end a workout in progress.
- **FR-006**: System MUST continue the timer and play audio cues while the device screen is locked or the app is in the background.
- **FR-007**: System MUST prevent starting a workout whose sequence is empty, and MUST validate segment durations and rep counts against sensible bounds.

**Workout Builder**

- **FR-008**: Users MUST be able to compose a workout as an ordered sequence of exercise segments and break segments (e.g., 45 seconds plank → 1 minute rest → 45 seconds dead bug).
- **FR-009**: Users MUST be able to reorder segments via drag and drop, and to add, duplicate, and remove segments.
- **FR-010**: Users MUST be able to set each segment's duration independently. For rep-based segments, users MUST be able to choose per segment between two modes: **timed** (runs on a duration like any other segment) or **tap-to-advance** (untimed; the workout holds on the segment until the user marks it done, then plays the completion chime and runs a 5-second "get ready" lead-in before the next work interval). An optional target rep count can be set in either mode.
- **FR-011**: System MUST persist saved workouts on the device so they survive app restarts, and let users name, edit, and delete them.

**Exercise Details**

- **FR-012**: Users MUST be able to attach a YouTube video link to an exercise as a form/technique reference, and play that video from within the app.
- **FR-013**: Users MUST be able to add and edit a text description for each exercise.
- **FR-014**: System MUST display a rough calorie-burn estimate for each exercise based on its type, its configured duration or reps, and the user's profile (body weight required; age and sex optional refinements), clearly presented as an approximation.
- **FR-014a**: System MUST require the user to enter their body weight before showing any calorie estimate; until then, calorie figures are hidden and replaced with a prompt to complete the profile. All other functionality works without a profile.
- **FR-015**: System MUST handle unavailable videos (offline, deleted, region-blocked, malformed link) with a user-friendly error while keeping the rest of the exercise detail usable.

**Rep Recording & History**

- **FR-016a**: Users MUST be offered a quick inline rep entry immediately after each rep-based set, pre-filled with the segment's target rep count so it can be confirmed in one tap.
- **FR-016b**: Users MUST be able to add or correct rep counts for any set in an editable post-workout summary, before (or after) the session is saved.
- **FR-017**: System MUST save completed workout sessions — including date, workout performed, segments completed, recorded reps, and estimated calories — to a locally stored history the user can browse.
- **FR-018**: System MUST allow a session to be saved even when some rep entries are left blank.

**Platform**

- **FR-019**: The app MUST be available with equivalent core functionality on both iOS and Android phones.

### Key Entities

- **Exercise**: A reusable definition of a movement (e.g., plank, squat). Attributes: name, text description, optional YouTube video link, measurement type (time-based or rep-based), calorie-estimation basis.
- **Workout**: A named, ordered sequence of segments composed by the user. Can be saved, edited, duplicated, and deleted.
- **Segment**: One step within a workout — either an exercise segment (references an Exercise, with a duration for timed mode or tap-to-advance mode with an optional target rep count) or a break segment (duration only). Order within the workout matters.
- **Workout Session**: A record of one execution of a workout: date/time, segments completed or skipped, recorded reps per set, and total estimated calories.
- **Rep Record**: The count of repetitions performed for one set of a rep-based exercise within a session; may be empty if the user skipped entry.
- **User Profile**: Locally stored personal data used solely for calorie estimation: body weight (required for estimates), age and sex (optional). No account or identity is attached.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: A new user can configure and start a basic interval workout (work duration, repetitions, rest) in under 2 minutes without instructions.
- **SC-002**: Audio cues fire within 1 second of their scheduled moment ("get ready" at 5 seconds before a work interval; completion at interval end) in 100% of segments, including while the screen is locked.
- **SC-003**: Over a 30-minute workout, the displayed timer drifts less than 1 second from real elapsed time.
- **SC-004**: A user can build a 6-segment custom workout — including reordering at least one segment by drag and drop — in under 3 minutes, and the saved sequence matches what they arranged with 100% fidelity after an app restart.
- **SC-005**: 90% of users can find and play a form video for an exercise from its detail view on the first attempt.
- **SC-006**: After completing a workout with a rep-based exercise, a user can record reps for every set and find them in history in under 1 minute.
- **SC-007**: Saved workouts and session history survive app restarts and device reboots with zero data loss.

## Assumptions

- The app targets individual users on their own phones; no accounts, login, or multi-user support in this feature. All data (workouts, exercises, history) is stored locally on the device; cloud sync and cross-device sharing are out of scope.
- Rep counts are entered manually by the user; automatic rep detection via sensors or camera is out of scope.
- Calorie estimates are rough approximations derived from exercise type, duration/reps, and the user's profile (weight required; age/sex optional); medical-grade accuracy is explicitly not a goal. Profile data stays on the device.
- YouTube videos are referenced by links the user (or seeded content) provides and are streamed, not downloaded; watching them requires internet connectivity, while all timer and logging functionality works fully offline.
- The app ships with a small seeded library of common exercises (e.g., plank, dead bug, squat) that users can extend with their own; building a large curated exercise catalogue is out of scope.
- The "get ready" cue lead time is fixed at 5 seconds as described; making it configurable is a possible future enhancement.
- "Both iOS and Android" is a platform availability requirement; the specific cross-platform technology choice is deferred to the implementation plan.
- Phone form factor is the target; tablet and wearable support are out of scope for this feature.
