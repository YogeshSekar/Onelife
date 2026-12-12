# OneLife V1 — repository assessment and implementation plan
**Prepared:** 12 December 2026 · **Status:** proposal, read-only assessment  
**Repository:** [YogeshSekar/Onelife](https://github.com/YogeshSekar/Onelife) · main @ `16f0e0cbe13293e486793ba8fddd938104ab137f`

## 1. Product decision

OneLife should help its owner execute today's life, plan ahead and review progress. It is not a unified checklist where a missed walk looks like an overdue visa task. V1 validates that separation and meal-planning convenience before investing in full health, finance or relationship databases.

**Included:** Today / Planner / My Life navigation; quick add; tasks and optional one-level subtasks; standalone and linked reminders; unlimited habits; multi-step routines; one completion record shared with linked habits; life-area tags; weekly meal map, food library and reusable week templates; weekly review; pause/skip; local export/import; tests and APK.
**Later:** quantitative health metrics, goals, finances/transactions, contacts, relationship management, grocery ingredient aggregation, widgets, calendar integration, cloud sync and AI. Life-area cards in V1 filter existing data rather than pretend to implement domain modules. Basic calendar is a read projection of due tasks, reminders, routines and meals, not an event/calendar-sync engine.

## 2. Verified current repository

- Only one source Kotlin file: [MainActivity.kt](https://github.com/YogeshSekar/Onelife/blob/16f0e0cbe13293e486793ba8fddd938104ab137f/app/src/main/java/com/onelife/tasks/MainActivity.kt). Contains `Task(id,title,notes,done)`, `TaskRepository`, `TasksViewModel`, MainActivity and TaskScreen. Task CRUD uses UUIDs, a JSON array under Preferences DataStore name `tasks`, key `tasks_json`. Flow collection is lifecycle-aware. The task screen has a LazyColumn, checkbox, edit/add dialogs, delete confirmation, count, empty state, and an extended FAB.
- [app/build.gradle.kts](https://github.com/YogeshSekar/Onelife/blob/16f0e0cbe13293e486793ba8fddd938104ab137f/app/build.gradle.kts): Kotlin 2.0.21, AGP 8.7.3, Gradle 8.10.2, Java 17, Compose BOM 2024.11.00, Material3, activity-compose 1.9.3, DataStore 1.1.1, Lifecycle 2.8.7, minSdk 29, compile/target SDK 35; applicationId and namespace com.onelife.tasks. Single :app module. No Room, KSP, Navigation Compose, WorkManager or test dependencies declared.
- Manifest: launcher activity and allowBackup=true. No notification/alarm/boot permissions or receivers. Light/dark MaterialTheme selection lives inside MainActivity; XML theme uses transparent status/navigation bars.
- [Build workflow](https://github.com/YogeshSekar/Onelife/blob/16f0e0cbe13293e486793ba8fddd938104ab137f/.github/workflows/build.yml) runs :app:assembleDebug on pushes, PRs and dispatch, uploads one-life-debug-apk. [Latest workflow](https://github.com/YogeshSekar/Onelife/actions/runs/43605065271) succeeded for this exact commit; prior run failed. No test source directories were present. This is source inspection and CI history, not a local build or device test.
- Not implemented: navigation, proper relational schema, scheduling, separate life items, logging, import/export and review.

### Reuse vs replace

Keep Kotlin, Compose, Material3, lifecycle-aware Flow observation, UUIDs, task CRUD semantics, simple visual components, Gradle and Actions. Extract the task screen/editor into feature/tasks and reuse as the full task management destination plus a compact Today row. Move theme/app shell out of MainActivity. Replace JSON task persistence with Room; use DataStore only for UI preferences and user settings. Refactor suspend ViewModel methods into actions using viewModelScope and explicit UiState/loading/error. The current JSON parsing silently returns empty data on failures; new migration must distinguish corruption from genuinely empty data. Keep applicationId, signing identity and namespace to preserve upgrade path; do not uninstall existing app. Existing debug APK signatures may vary with build machines; verify installed signing compatibility before attempting upgrade.

## 3. Navigation and interaction contract

Exactly three persistent bottom destinations (Today, Planner, My Life), one contextual quick-add FAB/bottom sheet. No nav bar on modal/full-screen editors or routine session detail if space is needed; back restores the previous tab and selection.

| Destination | V1 content | Secondary screens |
|---|---|---|
| Today | Date, urgent due/reminder alert, separate collapsible Routines / Habits / Tasks & Responsibilities / Reminders / Today's Meals. Order/hide preferences. | Routine session, habit detail, task editor, reminder editor, selected meal/day |
| Planner | Week/date selector, daily agenda read projection, management shortcuts | Task list (inbox/upcoming/completed), reminder list, habit list/history, routine list/editor, Food Menu Map, food library, template editor |
| My Life | Area cards Health, Finance, Relationships, Growth, Career, Life Admin; area-level summaries, weekly review. | Area-filtered activities and review, area editor, settings/backup |
| Quick add | Task (default), Reminder, Habit, Routine, Meal/food | Opens dedicated editor; minimal required fields, optional detail expansion |

### Today layout
Priority alert appears only when a critical deadline is near. Routine card: title, time window, completed/total steps, start/resume; expand to step checklist. Habits: one-tap completion, weekly progress; linked habits update automatically. Tasks: overdue/due today first, undated inbox preview optional; completed collapsed. Reminder: next time and dismiss/snooze actions. Meals: breakfast/lunch/dinner slots and quick swap. Show empty states and progress per domain; no universal life score. Today has a single LazyColumn; use stable keys, accessible labels, distinct icons and non-color cues. Preserve scroll and editor drafts across rotation and navigation; support large font sizes and dark mode.

### Food Menu Map
Weekly grid/day selector; mobile default uses seven-day horizontal selector plus selected-day slots. Each slot can hold a composed meal (e.g. rice + sambar + poriyal) from personal library or free-text quick entry; optional notes and qualitative protein/fibre/carbohydrate tags. Add/edit/replace meals, copy day, save week as template, apply template to selected week with explicit overwrite confirmation for occupied dates. Keep planned meals distinct from consumed food; optional skip/ate status, no mandatory calories, nutrient database or logging. Preserve historical name snapshots if a saved meal gets renamed. Empty days visible without fake completeness. Grocery list automation deferred until structured ingredients exist.

## 4. Architecture

One Gradle :app module with feature packages, not separate microservices or Gradle modules. Local-first. Compose -> screen ViewModel -> domain/repository -> Room; DataStore for preferences; notification scheduler behind interface. Flow/StateFlow for observable state, viewModelScope writes, collectAsStateWithLifecycle. Explicit UI effects for snackbar/navigation. Use AppContainer constructor injection; no Hilt needed in V1. Inject Clock and ZoneId provider for deterministic date tests. Compose screens are stateless with callbacks when practical. Separate domain models from database entities when conversion is useful; avoid unnecessary abstraction layers.

```
com.onelife.tasks/
  MainActivity.kt
  app/OneLifeApp.kt, AppContainer.kt, Navigation.kt
  core/database/OneLifeDatabase.kt, entity/, dao/, migration/
  core/preferences/
  core/time/DateProvider.kt
  core/scheduling/RecurrenceEngine.kt, ReminderScheduler.kt
  core/completion/CompletionService.kt
  core/designsystem/Theme.kt, components/
  data/repository/
  feature/today/
  feature/planner/
  feature/mylife/
  feature/tasks/
  feature/reminders/
  feature/habits/
  feature/routines/
  feature/meals/
  feature/review/
```

Dependencies to add in compatible pinned versions after Gradle sync: Navigation Compose, Room runtime/ktx + compiler via KSP compatible with Kotlin 2.0.21, lifecycle-viewmodel-ktx if needed, kotlinx-coroutines-test, JUnit, Room testing, Compose UI testing. Add WorkManager only for deferrable reconciliation/review work if necessary; not for precise reminders. Avoid unrelated version upgrades during refactor. Declare schemas in version control and configure KSP export. Use java.time (minSdk 29 supports it). Manual app container owns a singleton DB and repos using application context.

## 5. Room schema proposal (initial Room schema version 1)

UUID TEXT PK for user objects; use epoch day for local calendar dates and epoch milliseconds for instants. Foreign keys and indexed joins; archive rather than delete definitions with history. Schema names illustrative; implement explicit converters and constraints.

| Table | Key fields and constraints |
|---|---|
| life_area | id PK, name, icon, color, sortOrder, archived; stable seeded default IDs |
| task | id PK (preserve legacy), title, notes, done, createdAt nullable for legacy, completedAt nullable, dueDate nullable, priority, areaId nullable FK, parentTaskId nullable self FK; one-level subtasks; index (done,dueDate), areaId, parentTaskId |
| reminder | id PK, title, notes, areaId nullable, taskId nullable FK; date/time, zone policy, recurrence fields, nextFireAt, snoozeUntil, priority, enabled, acknowledgedAt; notification identity derived from ID/occurrence. Index enabled,nextFireAt |
| habit | id PK, name, areaId, type BOOLEAN in V1, schedule spec, weeklyTarget optional, startDate, active/archived, pause range(s) |
| routine | id PK, name, areaId, localTime optional, schedule spec, startDate, active/archived, pause range(s) |
| routine_step | id PK, routineId FK, order, title, estimatedMinutes optional, linkedHabitId nullable FK; one link per habit per routine; unique(routineId,order) |
| habit_day | habitId FK, date, schedule/target snapshot, eligibility status, composite PK(habitId,date); records expected days independently of completion |
| activity_completion | id PK, habitId nullable FK, routineSessionStepId nullable reference for unlinked step, date, completedAt, source, status. Enforce unique(habitId,date) for linked entry; unique(routineSessionStepId) for unlinked. Prefer two explicit unique key columns, with invariant exactly one owner. |
| routine_session | id PK, routineId FK, date, scheduledTime snapshot, title snapshot, status, unique(routineId,date) in V1, index(date) |
| routine_session_step | id PK, sessionId FK, templateStepId, title snapshot, order, linkedHabitId snapshot, skip state; unique(sessionId,order) |
| schedule_revision / pause_period | stable owner ID/type validated by repository or separate typed tables; effectiveFrom, rule snapshot, pauseStart/end; edits are prospective |
| meal_definition | id PK, name, notes, tags, archived, areaId optional; saved named complete meal |
| planned_meal | id PK, date, slot enum (BREAKFAST/LUNCH/DINNER), mealId nullable FK, name/notes snapshot, optional ate/skip status, unique(date,slot) |
| meal_template | id PK, name |
| meal_template_slot | templateId FK, weekday, slot, mealId nullable, name snapshot, unique(templateId,weekday,slot) |
| review | weekStart PK (Monday local date), optional reflection, nextWeekFocus, reviewedAt |
| import_state | source PK, importedAt, legacy checksum/count, completion status; used for durable idempotent migration |

Use Room transactions for multi-row writes. A routine's status can be derived from its session steps; no independent competing completion flag. If storing cached statuses, derive them within the same transaction. Do not use a generic JSON mega-table or generic Task(type=HABIT/ROUTINE/MEAL). Actual Room schema can split/normalize schedule tables thoughtfully. Keep legacy completed task timestamp null; never fabricate completion dates. Tasks without due date go to inbox.

### DataStore migration (highest risk)
DataStore 'tasks' / 'tasks_json' is not a Room migration; implement one-time importer before first real dashboard state. Read old JSON once, validate every record, preserve id/title/notes/done exactly, default new fields safely, preserve list order if needed via sortOrder. In one DB transaction insert/upsert by legacy ID and write import_state marker. On interruption, retry without duplicates. If invalid JSON, report recoverable error, preserve original bytes and do not silently accept empty list. No destructive fallback; do not delete legacy store until verified and explicit retention policy is decided. Seed life areas independently idempotently. Test fresh empty install, valid JSON with completed/open tasks, duplicate fields/IDs, malformed data, restart during import and reinstall/restore. Preserve APK identity/signature; test upgrade from original APK on a test device.

Room schema version starts 1, later upgrades use explicit Migration or verified auto migrations with exported schemas and migration test fixtures; don't call fallbackToDestructiveMigration.

## 6. Recurrence, completion and review contracts

### Scheduling semantics
V1 supports daily, selected weekdays, weekly target N completions (habit only), one-time reminders, weekly repeating reminders; no cron/full RRULE, multiple daily habit occurrences, or arbitrary monthly recurrence initially. Store local schedule date/time separately from derived timestamp. User chooses floating local time for recurring daily habits/routines; critical one-time reminders can be pinned to chosen zone. Show which mode is used. Resolve DST gaps/overlaps deterministically (next valid instant / earlier overlap offset); do not change past logged dates when timezone changes. Recompute pending notifications after timezone/time changes and app restart. Pure recurrence engine enumerates expected dates; create session/step snapshots and habit-day eligibility lazily and reconcile missed days on resume/review from versioned schedule history. Edits only affect future dates by default. Pause/skip explicit and separate from completed/missed. Missed routines and habits do not become overdue tasks.

### Shared completion
A habit is boolean once per local day for V1. Routine template step can optionally link to a daily habit. For a given date, the canonical habit completion key is (habitId, date); linked routine steps derive done from that same completion. An unlinked step has its own completion keyed to session step ID. If user completes a linked step, use a transaction to upsert the habit completion; standalone habit view updates automatically via Flow. Completing habit directly checks linked steps for that date, with visible link marker. Undo from either view removes/reverses that same completion, updates linked steps, prompts if multiple sessions affected; no double count. Multiple linked sessions are intentionally satisfied by the single daily habit completion. Restrict link to compatible schedule days or display 'not scheduled' and let unlinked execution remain session-specific; decide at session generation, not after the fact. Archive templates without orphaning snapshots. For partial routine skip, mark uncompleted steps skipped; do not retroactively erase habit completion from another source. Test race/retry/idempotency; completion state survives restart.

### Reminder reliability
Use notification channels, POST_NOTIFICATIONS runtime permission on supported Android; clearly surface disabled notification state. AlarmManager inexact for ordinary reminders, explicit exact mode with SCHEDULE_EXACT_ALARM and canScheduleExactAlarms check only when precision requested and allowed. If permission denied/revoked, use approximate fallback with clear UI and retain in-app reminder. A BroadcastReceiver posts notification, handles actions via appropriate PendingIntents; schedule next occurrence without accumulating missed notifications. Keep unique stable notification/alarm IDs and cancel/reschedule on edit, delete, complete linked task, snooze. Reschedule from Room after boot (RECEIVE_BOOT_COMPLETED), package replacement, time zone changes and exact alarm access changes. Persist state first, reconcile scheduled side effects after process death; reject stale events by ID and expected trigger/version. Deep link to relevant detail. No guarantees under force-stop, notification denial, OEM battery restrictions or OS delays; validate on the user's device (Android 17) plus API 29/33/35+ emulator. Ordinary habit/routine reminders opt-in; avoid per-step notification floods.

### Weekly review
Monday–Sunday based on local dates. Per habit scheduled completed/eligible (pause/skip shown separately); flexible target counts completion days toward N rather than penalizing every day. Routine sessions complete/partial/skipped/missed; report step-level progress separately. Tasks: completed during week if timestamp known, open overdue, upcoming. Reminders acknowledged/remaining and meals planned coverage (not actual dietary intake). Display area-filter summaries, short optional reflection and 1–3 next-week priorities. No universal life score; distinguish no data, missed, skipped and paused. Avoid historic schedule edit altering previous reports.

## 7. Prioritized implementation backlog

Estimate is rough solo development time including tests, not a promise. Sequence commits in small independently buildable increments. No work has been performed on GitHub.

| ID | Priority | Task | Depends on | Acceptance criteria | Estimate |
|---|---|---|---|---|---|
| V1-01 | P0 | Baseline + smoke tests, CI | — | Existing CRUD passes; debug APK builds; unit/lint jobs added | 3–5h |
| V1-02 | P0 | Extract app shell/task components/theme | 01 | Existing UI works; no behavior/data regression | 4–6h |
| V1-03 | P0 | Room DB, DAO, legacy importer | 02 | Legacy records preserved; migration idempotent, corruption handled | 8–12h |
| V1-04 | P0 | 3-tab navigation + global add | 02 | Exactly Today/Planner/My Life; tab back/restore; task editor reused | 5–8h |
| V1-05 | P0 | Life areas, task due dates/subtasks, inbox | 03,04 | Task no due date allowed; due and overdue correct; area filter optional | 6–10h |
| V1-06 | P0 | Today dashboard skeleton & preferences | 04,05 | Distinct sections; collapse/reorder/hide persisted; no empty fake data | 5–8h |
| V1-07 | P0 | Recurrence engine, dated snapshots, pause/skip | 03 | Pure tests for dates, timezone, weekly schedules and revisions | 7–11h |
| V1-08 | P0 | Habits list/editor, completion/history | 05,07 | Unlimited boolean habits; no overdue backlog; weekly target progress | 7–11h |
| V1-09 | P0 | Routine editor, ordered steps & sessions | 07,08 | Create/edit/reorder; complete/skip per step; next session fresh | 9–14h |
| V1-10 | P0 | Shared completion transaction + Today integration | 08,09 | Linked habit/step both update; undo works; repeated writes don't double count | 7–11h |
| V1-11 | P0 | Standalone/linked reminders + permissions & alarms | 05,07 | Create/snooze/acknowledge; edits cancel old alarms; fallback/reboot tested | 10–16h |
| V1-12 | P0 | Food Menu Map, library, templates | 03,04 | 21 weekly slots, copy/swap, template apply confirmation, Today reflects plan | 10–15h |
| V1-13 | P1 | My Life and weekly review, Planner agenda | 08–12 | Accurate dated stats, area filters, reflection and next-week focus | 6–10h |
| V1-14 | P0 | Backup/restore, privacy, device regression | 03,05–13 | Export versioned data via SAF, validate import before replace, confirm destructive restore, reschedule alarms; sensitive data not logged | 8–14h |
| V1-15 | P0 | Release candidate + 30-day usage trial | all above | Install/upgrade signed APK; all critical acceptance tests pass; feedback captured | 4–7h + trial |

Total engineering estimate roughly 99–158 hours (12–27 weeks at 6–8 hours/week; varies with testing and UI polish), plus 30 days' trial. To get value faster, ship an intermediate alpha after V1-10 with tasks/habits/routines dashboard, then integrate reminders and meals. Do not replace TickTick or rely on critical reminders until permission and reboot behavior verified. The full V1 release includes reminders, food map and review.

### Test checklist (release gates)
- CRUD: create/edit/delete/complete/undo, parent/subtask policy, due dates and overdue state, rotation/process restart.
- Data migration: preserve old task IDs and exact fields; detect malformed legacy input; no duplicates; no destructive Room fallback.
- Recurrence: weekdays, weekly targets, midnight rollover, travel/timezone and DST, pause/skip, editing future schedule vs old log.
- Completion: routine-linked habit and standalone habit update once, reverse consistently, partial session, archive, concurrent repeated writes.
- Reminder: real device notification delivery, denied permissions, reboot, time zone shift, edit/delete/snooze, task completion cancels, duplicate or stale alarm, offline.
- Meals: swap one slot, template copy, conflict prompt, edit library without history rewrite, empty week, next week/day transitions.
- Review: zero eligible days, missing logs, future days excluded, partial routine, weekly boundaries and legacy timestamp absence.
- UI: light/dark, large fonts, TalkBack, scrolling, empty/loading/error, back stack, quick-add speed.
- Backup: encrypted export option/passphrase with clear recovery warning or keep manual plaintext export explicitly labeled and user-confirmed; restore preview and version validation, no silent merge, backup current data before replace. Configure Android backup inclusion/exclusion deliberately rather than leaving all sensitive data backed up by default. Local-first, no telemetry or cloud integrations in V1. Do not store health or finance records until privacy design is ready.
- CI: unit tests and lint plus assembleDebug; device/instrumented tests in emulator workflow or manual release gate. Keep app installable throughout.

## 8. Validation and first next step
Trial goals: daily upkeep <=3 minutes, quick capture <=10 seconds, weekly planning/review <=15 minutes, use 25/30 days, no duplicate manual completion, fewer missed important items, reduced meal decision fatigue. Record pain points weekly, not an overall life score. If you still use TickTick for habits or paper for routine checklists, prioritize that friction before new modules. Build health, finance, people/relationships, goals and measurements only after V1 shows real value.

When authorized to implement, start V1-01 and V1-02 in a dedicated branch, preserving original main and current install data. Then V1-03 before new features and V1-04 immediately after. Avoid designing the entire future database now.

## References and assumptions
Source inspection linked above; no repository write, issue, branch creation, local build or device run performed. Android implementation guidance: [architecture recommendations](https://developer.android.com/topic/architecture/recommendations), [schedule alarms](https://developer.android.com/develop/background-work/services/alarms), [Android 14 exact alarm access](https://developer.android.com/about/versions/14/changes/schedule-exact-alarms). Dependency versions to be verified at implementation. UI examples and times/estimates are proposed, not verified existing behavior. Earlier conceptual screenshots are design references, not functional specifications; this plan uses the subsequently agreed three-tab navigation.
