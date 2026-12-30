# Habit & Study Tracker (Android) - v8.3

A modern, offline-first Android application built with **Kotlin** and **Jetpack Compose (Material Design 3)** for daily habit tracking, NEET preparation schedules, a swipe-down 24-hour zoomable timeline, interactive time tracking, syllabus completion with toggle-and-counter chips, an offline NEET Questions & interactive MCQ test system with column-accurate OCR, whole-page toggle & diagram/table cropping, chapter segregation, official Google Tasks OAuth sync with auto-sync, automatic day ratings, home screen widgets, enhanced offline On-Device AI insights with 5/10/15-year weightage trends, an offline OCR Test Prep Planner, organized study notes with fuzzy search & highlighting, and productivity analytics.

---

## 📱 Pre-Built APKs (v8.3 & Version History)

The compiled Android application packages are available directly in the repository, preserving all historical releases:
- **v8.3 Latest Release (Full-Page Toggle for Visual/Match/A-R Questions, Bulk Select & Delete, Google Tasks OAuth & Auto-Sync, Auto Day Rating, Completed Notification Fix & Full-Width Tracker Titles with Expandable Notes)**: [`apk/habit-tracker-v8.3.apk`](apk/habit-tracker-v8.3.apk)
- **v8.2 Release (Column-Accurate OCR & Diagram/Table Cropper, Single-Chapter Header Lock, Auto/Manual Segregation, Move Question(s) Between Chapters & Aspect-Preserving Visuals)**: [`apk/habit-tracker-v8.2.apk`](apk/habit-tracker-v8.2.apk)
- **v8.1 Release (NEET Questions & Interactive MCQ Test System, App-Matched Transparent Glass Theme, Event Subtask Timer Crash Fix, 24h Auto-Scheduling, Clean Task Titles & Notes, Timeline Zoom Toolbar Fix)**: [`apk/habit-tracker-v8.1.apk`](apk/habit-tracker-v8.1.apk)
- **v8.0 Release (Timer Sync Fix, Toggle+Counter Chips, Swipe-Down 24h Zoomable Timeline, 5/10/15Y NEET Weightage & Aesthetic Offline Test Prep Planner)**: [`apk/habit-tracker-v8.0.apk`](apk/habit-tracker-v8.0.apk)
- **v7.9 Release (Calendar Sync Separation, Offline AI Analysis Sheet, Multi-Line Notification, Unified Hamburger, Larger Tab Headings & Notes Fuzzy Search)**: [`apk/habit-tracker-v7.9.apk`](apk/habit-tracker-v7.9.apk)
- **v7.8 Release (Edge-to-Edge Chrome, Simultaneous Bar Hide, Snapshot Cache, AI Overrides & Voice Sync)**: [`apk/habit-tracker-v7.8.apk`](apk/habit-tracker-v7.8.apk)
- **v7.7 Release (Unified Timeline, Month Selector, Inline Headers, Floating Nav & Task Sync)**: [`apk/habit-tracker-v7.7.apk`](apk/habit-tracker-v7.7.apk)
- **v7.6 Release (Instant App Opening, Lag-Free Tabs, Stopwatch Notification & Themed Pills)**: [`apk/habit-tracker-v7.6.apk`](apk/habit-tracker-v7.6.apk)
- **v7.5 Release**: [`apk/habit-tracker-v7.5.apk`](apk/habit-tracker-v7.5.apk)
- **v7.4 Release**: [`apk/habit-tracker-v7.4.apk`](apk/habit-tracker-v7.4.apk)
- **v7.3 Release**: [`apk/habit-tracker-v7.3.apk`](apk/habit-tracker-v7.3.apk)
- **v7.2 Release**: [`apk/habit-tracker-v7.2.apk`](apk/habit-tracker-v7.2.apk)
- **v7.1 Release**: [`apk/habit-tracker-v7.1.apk`](apk/habit-tracker-v7.1.apk)
- **v7.0 Release**: [`apk/habit-tracker-v7.0.apk`](apk/habit-tracker-v7.0.apk)
- **v6.5.2 Release**: [`apk/habit-tracker-v6.5.2.apk`](apk/habit-tracker-v6.5.2.apk)
- **v6.5 Release**: [`apk/habit-tracker-v6.5.apk`](apk/habit-tracker-v6.5.apk)
- **v6.2 Release**: [`apk/habit-tracker-v6.2.apk`](apk/habit-tracker-v6.2.apk)
- **v6.1 Release**: [`apk/habit-tracker-v6.1.apk`](apk/habit-tracker-v6.1.apk)
- **v6.0 Release**: [`apk/habit-tracker-v6.apk`](apk/habit-tracker-v6.apk)
- **v5.4 Release**: [`apk/habit-tracker-v5.4.apk`](apk/habit-tracker-v5.4.apk)
- **v5.3 Release**: [`apk/habit-tracker-v5.3.apk`](apk/habit-tracker-v5.3.apk)
- **v5.1 Release**: [`apk/habit-tracker-v5.1.apk`](apk/habit-tracker-v5.1.apk)
- **v5 Release**: [`apk/habit-tracker-v5.apk`](apk/habit-tracker-v5.apk)
- **v3 Release**: [`apk/habit-tracker-v3.apk`](apk/habit-tracker-v3.apk)
- **v2 Release**: [`apk/habit-tracker-v2.apk`](apk/habit-tracker-v2.apk)
- **Universal Standard Link**: [`apk/habit-tracker.apk`](apk/habit-tracker.apk)
- **Debug/Signed APK Output**: `app/build/outputs/apk/debug/app-debug.apk`
- **Compatibility**: Android 7.0+ (API level 24+)
- **Architecture**: Universal APK
- **Version**: `8.3` (Version Code 27)

---

## 🚀 Release v8.3 - Whole-Page Question Toggle, Bulk Delete, Google Tasks Auto-Sync, Auto Day Ratings & Tracker Polish

Built as the successor to **v8.2** with updated **v8.3** version badge in Settings & Hub:

### 1. Whole-Page View Toggle & Safe Bulk Delete in NEET Questions
- **Cropped / Full Page Toggle**: Questions containing a **table**, **diagram/image**, **Match-the-Column**, or **Assertion-Reason / Statement-I/II** block now preserve their full source page (Room DB **v21** `sourcePagePath` & `showWholePage`) with a one-tap **Cropped / Full Page** toggle across Import Review, Chapter Editor, and Test Mode.
- **Select All & Custom Multi-Delete**: Added **Select** mode inside the Chapter Editor with **Select All / Clear All**, per-question checkboxes, and a confirmed **Delete (N)** action that uses reference-counted cleanup so shared source page images remain intact for surviving questions.

### 2. Calendar & Google Tasks Sync (with Auto-Sync)
- **Official Google Sign-In OAuth Integration**: Renamed the menu entry to **Calendar & Google Tasks Sync** (**Calendar & Tasks Sync** header) and added a dedicated **Google Tasks Sync** glass card using Google OAuth (`tasks.readonly`) to connect/disconnect, import open Google Tasks, and remove them separately from Phone Calendar events and AI Task Allocations.
- **Auto-Sync with Tracker**: Added a persisted **Auto-Sync with Tracker** switch (with last-synced timestamp) that silently imports new open Google Tasks on launch, app resume, toggle-on, right after sign-in, and every 10 minutes while open.

### 3. Automatic Day Rating & Completed Notification Fix
- **Auto Day Rating (>4h / >1h)**: Days automatically rate as **Best** (`> 4 hours`) or **Average** (`> 1 hour`) with an **AUTO** indicator badge. Manual user ratings always take priority, and days `≤ 1 hour` stay unrated.
- **No More Stale Task Notifications**: Dismisses active reminders immediately upon marking a task complete, cancels both alarm broadcasts and posted notifications on deletion/cancel, validates live DB status inside `TaskAlarmReceiver`, and sweeps stale notifications on startup.

### 4. Tracker Task Readability & Expandable Notes
- **Full Task Names**: Reduced task title size (`13.5.sp`) and removed ellipsis truncation with `Goal:` and `Google Task` pills moved below the title so long task names read completely.
- **Expandable Task Notes**: Tasks with text notes now display a compact collapsible bar with an expand/collapse arrow to reveal or hide full notes inline.

---

## 🚀 Release v8.2 - Column-Accurate OCR, Smart Diagram/Table Cropping, Auto/Manual Segregation & Move Controls

Built as the successor to **v8.1** with updated **v8.2** version badge in Settings & Hub:

### 1. Two-Column Layout Engine & Accurate Question Cropping
- **Column-First Reading Order**: Upgraded `OfflineMcqParser` to detect vertical column gutters automatically, separate top chapter banners, Left/Right columns, and full-width bottom `Answer Key` sections, and preserve cross-column question continuations without mixing opposite-column text.
- **Watermark-Free Diagram & Table Cropping**: Replaced global cropping with column-scoped detection (`McqDiagramStorage`) that ignores faint center watermarks and text lines, crops true diagrams and bordered Match-the-Column/List-I tables accurately, and keeps simple text questions clean.
- **Pre-Framed Recrop & Aspect-Preserving Display**: Opening **Crop Question / Recrop** pre-frames directly around that question's column and vertical band; Test Mode, Import Review, and Chapter Editor now render visuals with `ContentScale.Fit` and adaptive height limits so tables and diagrams are never distorted.
- **Accurate Multi-Column Answer Keys**: Verified against real 5-page NEET PYQ papers (65-question grids, inline options, subtopic bars, and exam year-tag stripping).

### 2. Fixed Chapter Classification & Auto/Manual Segregation
- **Document Header Lock & Weighted Keywords**: Enriched **Cell: The Unit of Life** keywords and upgraded `NeetWeightageKnowledge.matchChapter` to weighted word-boundary scoring plus Page 1 banner / running-header locking so questions are no longer misclassified into **Cell Cycle and Cell Division**.
- **Auto-Detect or Manual Chapter Import**: Added a **Chapter Segregation** card in Upload Question File allowing **Auto-Detect Chapters** or **Select Chapter Manually** via a searchable chapter picker before importing.
- **Live Segregation Summary & Change All**: The Import Review screen clearly displays the detected/manual target chapter, per-chapter question counts, `Diagram` / `Table` / `Text Q` badges, and a one-tap **Change All** button to reassign every extracted question.

### 3. Move Questions Between Chapters
- **Single & Bulk Move**: Added a visible **Move** button on every question card and a **Move All** header action inside the Chapter Editor with a searchable chapter picker—transferring questions to another chapter while keeping their mapped answer key, diagram/table, bookmark, and spaced-repetition review status intact.

---

## 🚀 Release v8.1 - Timer Crash Fix, 24h Auto-Scheduling & Clean Task Notes

Built as the successor to **v8.0** with updated **v8.1** version badge in Settings & Hub:

### 1. Fixed Timer Crash on Event Subtasks
- **No More Foreign-Key Force Close**: Routed timer persistence for synthetic event-subtask IDs directly into each subtask's JSON record (`timeSpentSeconds`) and guarded all repository log writes and `TimerManager` calls against missing task IDs so starting, ticking, pausing, or stopping timers never closes the app.

### 2. Automatic 24-Hour Day Grid Placement
- **Auto-Slotted Generated & Existing Tasks**: Saved scheduled start minutes and duration directly on each `PlanSubtask` and added backwards-compatible parsing so both new and legacy already-created plans immediately arrange at their planned hour slots instead of piling up in `Unscheduled`.
- **Full Timeline Control**: Dragging, placing, resizing, editing, and deleting event subtasks on the 24-hour timeline now persist directly back to the parent event.

### 3. Clean Task Names, Structured Notes & Toolbar Fix
- **No Time or Test Name Clutter in Titles**: Stripped timestamps (e.g., `8:00 AM •`) and unit test names (e.g., `Unit Test- 7:`) from task titles and placed test name, scheduled time range, duration, chapter/subject, priority, and rationale into clean per-task notes (replacing the raw `"Generated offline..."` summary note).
- **Zoom Toolbar Layout Fix**: Fixed right-edge clipping of the `+` zoom button on the 24-Hour Day Grid header while keeping full `48.dp` touch targets.

### 4. NEET Questions & Interactive MCQ Test System (Replaces Tally)
- **Full-Screen NEET Exam Interface**: Choose chapters and either **Count-Up** or **Countdown** timer before starting; features a live top timer, Submit dialog (Pause / Finish / Continue), swipeable question number row highlighting the active question, zoomable extracted diagrams, bookmarks, and 4 options (`+4` correct, `−1` wrong, `0` skipped).
- **Summary & Spaced Wrong Mastery**: Chapter-wise Wrong, Skipped, Correct, and Bookmarked summary tiles plus previous attempt history (date/time, marks, accuracy, and time taken). Questions answered wrong remain in **Wrong** until answered correctly **2 consecutive times at least 7 days apart**.
- **Offline OCR Importer & Smart Diagram Cropper**: Upload PDFs or images with optional answer keys; automatically segregates chapters on-device via ML Kit OCR and `PdfRenderer`, auto-crops diagrams, and lets you manually map answers, recrop/replace/remove diagrams, edit questions, or delete items per chapter (synced with Test Mode).
- **App-Matched Transparent Glass Theme**: Restyled the Questions hub, Start Test/Summary/Upload/Chapter cards, full-screen Test interface, Answer Review, Import Reviewer, Diagram Cropper, and Chapter Editor to use transparent bordered glass cards and your active dynamic theme color.
- **Tally Removed Cleanly**: Completely removed Tally counters from the app UI, backups, and database via non-destructive Room DB **v19** migration.

---

## 🚀 Release v8.0 - Timer Notification Sync, Toggle+Counter Chips, Swipe-Down 24h Timeline, 5/10/15Y Weightage & Aesthetic Offline Test Prep Planner

Built as the successor to **v7.9** with updated **v8.0** version badge in Settings & Hub:

### 1. Bulletproof Timer Notification Pause / Resume / Stop Sync
- **Exact State Sequencing**: Added synchronized state sequence tracking and immediate synchronous persistence (`commit()`) in `TimerManager`, capturing exact wall-clock elapsed seconds before pausing or stopping.
- **No Stale Running Notifications**: Switched `TimerForegroundService` to `START_NOT_STICKY`, validated live/persisted state on every service intent, and explicitly halted the hidden `Chronometer` when paused so stopped/paused timers never resurrect or show stale paused values.

### 2. Combined Toggle + Counter Chapter Chips
- **3-Way Custom Chip Builder**: Updated NEET chapter button customization to support **Toggle**, **Counter**, and combined **Toggle + Counter** chips (`isToggleWithCounter`) with independent checkmark toggle pills and `− / count / +` stepper controls (`48.dp` touch targets).

### 3. Swipe-Down 24-Hour Zoomable Tracker Timeline
- **Gesture-Driven Switching**: Replaced the large mode toggle buttons in Tracker with a smooth **swipe-down gesture** (plus a subtle pull handle) to reveal the 24-hour day grid, and a compact swipe/tap handle on top of the timeline to return to your task list.
- **Precision Scheduling**: Features a 24-hour left-side ruler, two-finger pinch and `+/−` zoom with dynamic sub-hour ticks (`60m`/`30m`/`15m`/`5m`), exact minute drag-to-move (`15m`/`5m`/`1m` snap), bottom-edge resize handle, overlap lanes, live current-time line, and collapsible unscheduled task tray backed by non-destructive Room DB **v18** (`scheduledStartMinutes`).

### 4. Offline 5-, 10-, and 15-Year NEET Weightage Knowledge
- **Curated Historical Dataset**: Added `NeetWeightageKnowledge` covering Physics, Chemistry, Botany, and Zoology across 5-year (2020–2024), 10-year (2015–2024), and 15-year (2010–2024) windows with topic-wise percentage breakdowns, trends, and average marks/questions.
- **Analytics & AI Integration**: Added an interactive `WeightageExplorerCard` (`5Y | 10Y | 15Y`) and wired historical weightages directly into `OnDeviceAiEngine` preset reports and priority scoring.

### 5. Aesthetic Offline Test Prep Planner (Image OCR / PDF / Text)
- **On-Device OCR & Smart Scheduler**: Integrated offline **ML Kit Text Recognition** + `PdfRenderer` multi-page scanning (`OfflineScheduleOcrParser`) and `TestPrepScheduleGenerator` to detect test dates and chapters, analyze NEET progress, notes, mock scores, and time logs, and arrange daily study blocks into open 24-hour slots around existing tasks while prioritizing high-weightage chapters without skipping lower-weightage ones.
- **Robust Abbreviation Parser**: Automatically resolves test syllabus shorthands and abbreviations (e.g. `Wave` -> Wave Optics / Waves, `K.T.G.` -> Kinetic Theory, `Calometry` -> Calorimetry) against the NEET chapter database.
- **Clean Task Naming & Notes**: Generates clean task titles without metadata prefixes (e.g., `Wave Optics: Learn & Notes`) and places priority, marks, and revision details in task notes.
- **Event Subtasks as Tracker Tasks**: Plan event subtasks automatically appear and function as active tasks in the Tracker tab on their assigned dates.
- **Swipe-Up Timeline Return**: Swiping up anywhere on the 24-hour timeline smoothly returns you to the normal Task List view.
- **Redesigned Visual Experience**: Crafted an atmospheric gradient hero banner in Analytics with balanced icon action tiles (**Scan Image**, **Import PDF**, **Paste Text**), plus a redesigned 3-step setup dialog featuring an animated progress stepper, drop-zone import cards, elevated configuration cards, priority-accented chapter rows, and structured timeline preview blocks.

---

## 🚀 Release v7.9 - Calendar Sync Separation, Enhanced On-Device AI, Multi-Line Notifications, Notes Fuzzy Search & UI Alignment

Built as the successor to **v7.8** with updated **v7.9** version badge in Settings & Hub:

### 1. Calendar Sync Management & User-Only AI Task Allocations
- **Clean Imported vs. User Task Tracking**: Added non-destructive Room DB v17 column `isFromCalendar` (plus backup archive support) so phone calendar imports never mix with user-created study tasks or get re-exported back to the device calendar.
- **Separate Removal Controls**: Split Calendar Sync cleanup in Settings & Hub into two buttons—**Remove Exported Events from Phone Calendar** and **Remove Imported Calendar Tasks from App**—with live counts for user tasks vs. imported events, cleaning up Tracker, Planner, Analytics, and disk snapshots.
- **AI Task Allocations Popup Enhancements**: Excluded imported phone calendar events completely, displayed task dates, and added a **Go to Task's Day** button alongside persistent subject category overrides.

### 2. Offline On-Device AI Insights (Cloud AI & Chat Removed)
- **100% On-Device Analysis**: Removed Cloud AI calls, model toggles, and chat history UI from Analytics in favor of an upgraded offline `OnDeviceAiEngine`.
- **12 Preset Analyses + Popup Sheet**: Tapping any curated or live-personalized prompt (Readiness Score 0–100, linear mock trend & 650+ gap, subject time balance vs. 50/25/25 NEET weightage, chapter priority ranker, PYQ/Ex/A&R/NCERT audit, spaced repetition queue, rating correlation, 7-day plan, and subject playbooks) opens a full structured analysis report in a bottom sheet.

### 3. Notification, Header & Tab Heading Optimizations
- **Full Multi-Line Task Name in Notification**: Re-laid out the expanded stopwatch notification so long task names wrap cleanly at full width without truncation while keeping the collapsed view compact.
- **Unified Hamburger Placement & Drawer**: Aligned hamburger position, padding, size (`48.dp`), and top alignment identically across Tracker, Planner, and NEET/Analytics, with all three triggering the same shared drawer.
- **Larger Timeline / NEET / Analytics Headings**: Removed restrictive default inner `Tab` horizontal padding so all three tab headings and icons render noticeably larger, bolder, and cleanly on a single line.

### 4. Notes Fuzzy Search & Match Highlighting
- **Typo-Tolerant Search**: Added bounded Damerau-Levenshtein fuzzy search (`NotesFuzzySearch`) allowing 1–2 typos (0 for 1–2 chars, 1 for 3–5 chars, 2 for 6+ chars) across titles, folders, and note content on a background thread.
- **Exact & Close-Match Highlighting**: Exact matches rank first with stronger inline highlights; fuzzy matches rank below with softer highlights, snippets, and a *Close match* badge.

---

## 🚀 Release v7.8 - Edge-to-Edge Chrome, Snapshot Hydration, AI Overrides & Planner Polish

Built as the successor to **v7.7** with updated **v7.8** version badge in Settings & Hub:

### 1. Edge-to-Edge Transparent Navigation Chrome
- **Removed Black Bar Behind Bottom Navigation**: Enabled true edge-to-edge rendering (`enableEdgeToEdge` + disabled system nav bar contrast enforcement) so Tracker, Planner, and NEET & AI extend cleanly behind the floating transparent bottom bar on every screen.
- **Simultaneous Hide Animations**: **Rate this day** now slides and fades out on the exact same timing curve (`220ms`) as the bottom navigation icons and indicator.
- **Flush-Left Symmetric Headers**: Pushed the hamburger icon flush against the left screen edge across Tracker, Planner, and NEET & AI so inline header controls align cleanly.
- **Fixed Analytics Tab Label Distortion**: Compacted tab typography and icon spacing on a single non-wrapping line so **Analytics** displays crisply beside the hamburger button.

### 2. Disk Snapshot Caching & Startup Reliability
- **Instant First-Launch Hydration**: Persisted lightweight JSON snapshots on disk (`AnalyticsSnapshotCache`) for Timeline, Planner, Weeks, Months, Subject Breakdown, and AI Task Allocations so the app opens with cached data immediately instead of blank/zeroed flashes.
- **Background-Only Recomputations**: Kept analytics flows eagerly warm and moved disk snapshot persistence to `Dispatchers.IO` with debouncing, only writing when source data actually changes.
- **Startup Crash Fix**: Reordered Timeline snapshot persistence collectors into an `init` block after all analytics `StateFlow` declarations to prevent `NullPointerException` on launch.

### 3. AI Task Allocations (Recent First & Persistent Overrides)
- **Most Recent Tasks on Top**: Sorted AI Task Allocations by latest logged activity date (falling back to target date) and newest task ID.
- **Tap to Change Subject Category**: Tapping any task row opens a subject category picker (`Physics`, `Chemistry`, `Botany`, `Zoology`, `Habits & Tasks`, or `Reset to AI Auto`). Manual selections persist across the entire app by normalized task name.

### 4. Planner Polish & Voice Sync Fixes
- **UI Fixes**: Removed duplicate `+` prefixes on **Set Goal** and **Add Event**, hid empty cleared goal cards, gated `All Tasks (0)` / empty-state flashes until data loads, and moved collapsible headers outside `LazyColumn` to eliminate scroll snap-back.
- **Voice Command Sync**: Reordered voice intent matching so `"delete task"` / `"remove task"` executes deletion before generic `"task"` creation, added Planner-only task deletion fallback, and ensured voice-created and voice-deleted tasks stay synced with Planner.

---

## 🚀 Release v7.7 - Unified Timeline, Month Selector, Inline Headers & Task Sync

Built on the stable **v7.5** baseline with updated **v7.7** version badge in Settings & Hub:

### 1. Unified Timeline View & Month Selector
- **Single Streamlined Timeline**: Removed Day/Week cycling mode toggles from the Timeline tab in favor of a unified scrollable overview.
- **Top-to-Bottom Summary Layout**:
  - **Current Week** card showing total active time and daily status on top.
  - **Current Month** calendar grid card below it.
  - **Current Year Overview** card below the current month displaying total active time and emoji rating counts (Best, Average, Worst) calculated across all 365/366 days of the year (`DateUtils.getDaysInCurrentYear` & `yearDaysAnalytics`).
  - **Interactive Month Selector**: Replaced the full-year grid with filter chips to select and view any available month's calendar box, inspect tasks for any day, and jump directly to that date in the Tracker.

### 2. Compact Inline Headers & Floating Bottom Navigation
- **Floating Bottom Navigation Bar**: Removed the solid background container behind the bottom navigation bar so Tracker, Plan, and NEET & AI sit transparently above the wallpaper with proper system bar insets.
- **Same-Line Tracker Header**: Placed the previous day, total time, and next day controls inline on the same row as the hamburger menu button.
- **Same-Line Detail Tabs Header**: Placed the Timeline, NEET, and Analytics tabs inline on the same row right beside the hamburger menu button.

### 3. Bidirectional Task Synchronization
- **Tracker ↔ Planner Sync**: Expanded `updateTask` and added `updatePlannedTask` in `HabitViewModel` to sync task updates (title, target date/time, notes, starred status) between Tracker and Planner views alongside existing completion and deletion sync.

### 4. Performance & Stopwatch Notifications
- **Off-Main-Thread Analytics & Data**: Derived timeline, week, month, and full-year calculations run on `Dispatchers.Default` with `StateFlow` caching (`SharingStarted.WhileSubscribed`).
- **Warm Tab Compositions**: Tracker, Planner, and NEET & AI tabs stay mounted cleanly in memory for fast, responsive switching.
- **Stopwatch Status & Themed Pills**: Notification bar shows live stopwatch time or paused state with theme-matched pill controls that persist until dismissed or resumed.

---

## 🚀 Release v7.4 - Enhanced Natural Language Understanding, Task Deletion & Detailed Voice Progress Stats

### 1. Robust Task Deletion & Chapter Matching
- **Cross-Scope Task Resolution**: Voice assistant now searches both scheduled day tasks and all database tasks for reliable task deletion with confirmation rules.
- **Fuzzy Chapter Matching**: Advanced substring and case-insensitive matching across all 79 NEET chapters for marking chapters, PYQs, Exercises, and Assertion-Reason (A&R) sections complete/undone.

### 2. Comprehensive Voice Progress Reporting
- **Detailed Stats Query**: Asking *"Check today's progress"* via voice or text now reports exact counts for tasks, total chapters completed, PYQs solved, A&R done, and exercises finished.

---

## 🚀 Release v6.5 - Dynamic Transparency, Unified Scroll Hiding, Background Tracking, High-Yield Specific AI Mentor, Calendar Synchronization, Timer Audio Alerts & Robust Schema Migrations

### 1. Unified Calendar Sync (Sync with Phone Calendar)
- **Task & Event Integration**: Added direct support for **Android CalendarContract API** sync. Users can sync any single planned task or multi-day preparation event directly to their physical device calendar.
- **Runtime Permissions**: Integrated modern, dynamic runtime permission requests (`READ_CALENDAR` and `WRITE_CALENDAR`). The app prompts users gracefully only upon action selection.
- **Auto-Discovery & Visual Indicators**: Dynamically queries the device to identify the user's primary calendar and registers events with precise target duration and notes. Synced items automatically update with a green `Icons.Default.EventAvailable` badge and Toast notification.

### 2. Live Background Timer Audio Alerts (Notification Sound)
- **Pleasant Acoustic Feedback**: Implemented satisfying, one-time audio chimes using the system's native `RingtoneManager` sound framework.
- **Smart Trigger Logic**: Sounds are triggered explicitly upon major timer actions—**Start, Resume, Pause, and Save & Stop**. 
- **Non-Annoying Design**: Because background service timers update notifications frequently (every 5 seconds) to ensure wall-clock precision, the foreground service channel itself uses `IMPORTANCE_LOW` to remain silent. The chime sound is executed only on initial state transition to completely prevent annoying continuous repeating beeps.

### 3. Robust Schema-Preserving Migrations (No Data Deletions!)
- **What Went Wrong Previously**: Prior versions used Room's `.fallbackToDestructiveMigration()` which automatically drops and recreates all SQLite database tables whenever there is an incremental schema update (such as adding new fields or entities like chats, archives, and tasks). This caused historical user data to be deleted during app updates.
- **The v6.5 Solution**: We implemented a complete suite of seamless, non-destructive, dynamic schema migrations from every previous database version (V1 through V9) to the current version (V10).
- **Graceful DB Upgrades**: Missing columns are added via `ALTER TABLE` statements (safely wrapped in try-catch), and missing tables are created via `CREATE TABLE IF NOT EXISTS`, fully protecting your tracking history, habits, test scores, chapters, and presets during updates.
- **Added Protection**: Enabled `.fallbackToDestructiveMigrationOnDowngrade()` instead of general fallback destructive migration to prevent accidental data wipes on system upgrade paths.

### 4. Unified Scroll-Aware Hiding of Top & Bottom Menus
- **Maximized Focal Space**: Scrolling down across any list screen (Tracker, Plan, NEET Detail) triggers a coordinated slide/fade collapse of **both** the top Day Navigation / header bar and the bottom Navigation bar. They smoothly re-expand when you scroll upwards or tap near the top of the screen.

### 5. Glassmorphic Transparency Synchronization
- **Dynamic Opacity Matching**: The bottom tab navigation bar now binds perfectly to your custom UI transparency slider. It transitions flawlessly from a modern frosted obsidian layout to a highly transparent overlay, matching any background wallpaper.

### 6. Bulletproof Background Study Tracker
- **Wall-Clock Precision Epoch**: Time tracking is based on actual system epoch timestamps (`System.currentTimeMillis() - startEpoch`) rather than approximate coroutine intervals. Minimized app state or CPU throttling will never cause your active session timer to lose track.
- **Notification Drawer Shortcuts**: Start, Pause, Resume, and Stop & Save operations can be handled directly from the ongoing system notification drawer without needing to bring the app to the foreground.
- **Power Management (Partial WakeLock)**: Acquired safely to keep the tracking daemon running reliably during high-stakes study and focus blocks.

### 7. Advanced High-Yield Subject Mentoring
- **Topic-Specific Blueprints**: Revamped `GeminiAiService` content routing. Asking questions on key chapters (e.g., "Current Electricity", "Genetics", "Coordination Chemistry") instantly bypasses generic suggestions, delivering precise physics formulas, NCERT checklist diagrams, and actionable high-yield targets.

---

## 🚀 Release v6.2 - UI Styling Consistency, Wallpaper Opacity, Scroll-Hide Bottom Nav, Edge-Swipe Menu, Text Scaling & Progressive AI Chat

### 1. Settings & Hub Clean Glass Styling (No Cloudy Boxes)
- **Unified Transparent Glass**: Completely redesigned the **Settings & Hub** drawer and dialog pages (`Past Tasks`, `Theme & Styling`, `Data Backup`, `Presets`) to follow the app's clean obsidian glassmorphism with delicate slate borders (`BorderStroke(1.dp, outlineVariant)`), eradicating all cloudy white/black box fills.
- **Version Identifier**: Updated visual branding badges and metadata to **v6.2**.

### 2. Wallpaper Opacity & Transparency Control
- **Direct Wallpaper Transparency**: The UI transparency effect slider now directly controls the opacity/alpha of your custom background wallpaper image alongside container translucency, giving full control over image visibility.

### 3. Scroll-Aware Auto-Hiding Bottom Menu
- **Maximized Vertical Space**: Added root-level `NestedScrollConnection` and animated transitions (`slideInVertically` / `slideOutVertically`) that hide the bottom navigation bar on downward scrolling across all screens (`Tracker`, `Plan`, `Detail`) and reveal it on upward scroll.

### 4. Edge-Swipe Gesture for Hamburger Menu
- **Universal Left-Edge Swipe**: Users can swipe inwards from the left screen edge on ANY screen to instantly open the Settings & Hub menu.

### 5. Settings Text Size Control Function
- **Dynamic Text Scaling**: Added a dedicated **Text Size & Font Scale** controller in Settings with an interactive slider (80% to 135%), quick preset chips (*Small 85%*, *Default 100%*, *Large 115%*, *XL 130%*), and a live preview card. Scaling applies seamlessly across all screens and persists across app restarts.

### 6. Progressive Magnifying Glass AI Chat & Personalized Suggestions
- **Expanding Search Bar**: Replaced the static full-width chat input with a compact magnifying glass icon on the bottom left that smoothly expands in width as you type.
- **Same-Line Dynamic Suggestions**: In the exact same line alongside the magnifying glass, dynamic suggestion chips offer **personalized prompts derived from real student data** (uncompleted chapters, mock score breakdowns, subject time ratios) and universal high-yield NEET strategies.
- **Keyboard Handling & Draft Preservation**: The chat bar moves up above the software keyboard using `imePadding()`, and typed text is preserved as a draft across screen navigation and app pauses.

---

## 🚀 Release v6.1 - Fixed Widget, Swipe Across Tabs, Clean Transparent UI, Scroll-Hide Tabs & Max FPS

### 1. Fixed Home Screen Widget
- **RemoteViews Inflation Fix**: Fixed the widget failure by replacing unsupported XML layout tags with RemoteViews-compliant FrameLayout separators.
- **Immediate Data Sync & Launch Handler**: Tapping the widget opens the app directly into the NEET Detail screen.

### 2. Removed Pin Button & Pin Text
- **Clean Interface**: Completely removed the "Pin Widget" text and action button from the NEET and Analytics sections; users can add the widget directly from their phone's home screen widget picker.

### 3. Swipe Across Tabs Feature
- **Horizontal Pager Integration**: Added smooth horizontal gesture swiping between the 3 main detail tabs (Timeline, NEET, and Analytics), fully synchronized with the tab navigation bar.

### 4. Eliminated Whitish / Blackish Tint Boxes & True UI Transparency
- **Unified Clean Styling**: Replaced cloudy white/black card fills across Tracker, Plan, NEET, and Analytics screens with clean transparent containers and thin slate borders, matching the beloved Timeline tab aesthetic.
- **Disabled Artificial M3 Surface Tint**: Removed Material 3's automatic surface tint overlay, allowing custom background colors and wallpaper transparency to shine through without milky washed-out boxes.

### 5. Scroll-Aware Auto-Hiding Top Navigation
- **Maximized Content Space**: Positioned the tab bar and header at the top of the page with smooth scroll detection—tucking away when scrolling down and revealing when scrolling up.

### 6. Boosted Display Refresh Rate (Max FPS)
- **Fluid High-FPS Mode**: Dynamically configures window attributes to run at the device's highest supported display refresh rate (90Hz / 120Hz / 144Hz) for buttery-smooth scrolling and animations.

---

## 🚀 Release v6.0 - NEET Home Screen Widget, UI Refinements & Analytics

### 1. NEET Home Screen Widget
- **Live Syllabus Overview**: Dedicated Glance / RemoteViews AppWidget displaying live completion metrics for Chapters, PYQs, and NCERT read progress out of total milestones.
- **One-Tap Quick Launch**: Direct tap interaction on widget to jump straight to NEET details and tracker.

### 2. Streamlined Detail Page Cycling
- **Tab-Style Time Horizon Switching**: Simplified period cycling to clean, direct tab-click switching (Day / Week / Month) eliminating cumbersome multiple selection controls.

### 3. Hamburger Button Visual Polish
- **Removed White Halo / Circle**: Cleaned up the navigation drawer trigger icon button styling to blend seamlessly with custom theme background colors and transparency.

### 4. Comprehensive Productivity Analytics
- **Multi-Faceted Progress Metrics**: Refined analytics dashboard featuring completion breakdowns, subject progress, streak counts, and streamlined AI recommendations without clutter.

---

---

## 🚀 Release v5.4 - Hex Color Themes, Alarms & Reminders, Goal Milestones & Full-Screen Viewer

### 1. Hexadecimal Theme System with Transparency
- **Complete Hex Palette**: Integrated a 90-swatch Hexadecimal Colour Chart for UI elements, background, and text colors.
- **Custom Hex Code Input**: Type or paste any 6-digit hex code with instant swatch preview and validation.
- **Glassmorphism Preview**: Real-time transparent card effect preview and custom wallpaper support.

### 2. Task Alarms & Sound Notifications
- **Exact Alarms**: Schedule reminder times for tasks directly from Add Task and Edit Task dialogs.
- **Audio & Haptic Alerts**: High-priority notifications with sound and vibration powered by Android's exact alarm scheduler.

### 3. Future Goal Countdown
- **Target Date Tracking**: Set milestone goals with future dates from Tracker and Plan screens.
- **Clean Inline Days Indicator**: Displays remaining days count directly on the right side of Habits & Tasks in the Tracker.

### 4. Full-Screen Image Viewer
- **Modal Viewer**: Tap any image attachment or note thumbnail to open an interactive full-screen image viewer with pinch-to-zoom and pan.

### 5. Presets Experience in Hamburger Menu
- **Streamlined Add Task**: Presets consolidated into the Hamburger Menu.
- **Continuous Addition**: "Add to Day" keeps the presets dialog open for rapid multi-task creation with instant checkmark feedback.

### 6. Modernized Time Tracking Notification
- **Refined Foreground Notification**: Enhanced layout with elapsed chronometer time, clean action buttons, and high visibility.

---

## 🚀 Release v5.3 - Real-Calendar Month Analytics & Multi-Date Planning

### 1. Real-World Calendar Alignment in Monthly Analytics
- **Accurate Weekday Alignment**: Computed exact day-of-week offsets for the 1st day of every month against the `M`, `T`, `W`, `T`, `F`, `S`, `S` headers.
- **True Calendar Grid**: Inserted alignment spacer cells so that dates match the actual calendar (e.g., September 1, 2026 starts correctly on Tuesday).

### 2. Direct Keyboard Auto-Focus on Add Task
- **Instant Input Readiness**: Tapping "Add Habit / Task" in Tracker or "Plan New Task" in Plan automatically focuses the task title input field and opens the software keyboard immediately.

### 3. Multi-Date Selection in Plan Tab
- **Batch Schedule Across Days**: Easily schedule a planned task across multiple dates in one step using the quick "Today", "Tomorrow", and "+ Select Multiple Dates" interactive calendar picker.
- **Tag Management**: View all chosen target dates with individual chip removal (`X`) and a count indicator on the "Save Plan" action.

---

## 🚀 Release v5.2 - Background Timer & UI Polish

### 1. Continuous Background Time Tracking
- **Foreground Service Integration**: Live chronometer and ongoing notification via `TimerForegroundService` and `TimerManager`.
- **Background Persistence**: Wall-clock synchronization ensures elapsed study and habit intervals continue accurately even when the app is minimized.

### 2. Transparent Multi-Tier Analytics
- **Modern Outline Aesthetic**: Summary cards, day grids, and emoji rating badges across Day, Week, and Month analytics feature transparent backgrounds with subtle borders matching the active dynamic palette.

---

## 🚀 Release v5.1 - Collapsible Event Subtasks in Tracker & Plan

### 1. Collapse / Expand Icon Beside Event Name
- **Interactive Header Controls**: Added dedicated collapse/expand icons (`KeyboardArrowDown` / `KeyboardArrowUp`) directly beside each event name.
- **Live Counter Badges**: Displays completed subtask counts `(X/Y)` next to the expand icon so progress is immediately visible.
- **Bidirectional Status Sync**: Toggle any subtask complete in Tracker or Plan with instant state synchronization.

---

## 🚀 Release v5 - Major Features & Foundation

### 1. Event Subtasks with Granular Date Assignments
- **Flexible Scheduling**: Subtasks can be assigned to specific dates within the event period or set to recur daily across the entire event duration.
- **Daily Tracker Integration**: Today's active event subtasks appear directly in the Daily Tracker under their parent event.

### 2. Collapsible Day Grouping in Plan Screen
- **Chronological Grouping**: Planned tasks are organized by day with expandable/collapsible headers.
- **Task Archiving**: Completed and historic plans can be archived without cluttering active planning views.

### 3. Dedicated Task Presets Architecture
- **Isolated Templates**: Standalone `TaskPreset` entity and DAO decoupled from daily habit routines.
- **Quick Preset Selector**: Save and apply reusable task templates with target durations, study notes, and attached image notes.

### 4. NEET Class 11 & Class 12 Syllabus & Tally Counter
- **NCERT Chapters**: Preloaded with complete Class 11 and Class 12 Physics, Chemistry, and Biology syllabus chapters (Concept, PYQs, Revision).
- **Interactive Tally Counters**: Tactile haptic tally counters for tracking questions solved, study intervals, or revision repetitions.

### 5. Dynamic App Theme Color Picker
- **Color Themes**:
  - 💛 Yellow
  - 🏆 Golden
  - 🖤 Deep Black (AMOLED)
  - 🩶 Sleek Grey
  - 🌿 Emerald Green
  - 🌊 Ocean Blue
  - 💜 Royal Purple

---

## 🛠️ Tech Stack & Architecture

- **UI Framework**: Jetpack Compose with Material Design 3 (M3)
- **Programming Language**: Kotlin (100%)
- **Architecture**: MVVM (Model-View-ViewModel) + Repository Pattern
- **Local Persistence**: Jetpack Room Database (SQLite) v21 (non-destructive migrations v1 → v21)
- **Cloud Task Sync**: Official Google Sign-In OAuth + Google Tasks REST v1 (`tasks.readonly`, optional)
- **On-Device OCR**: ML Kit Latin Text Recognition + Android `PdfRenderer` (100% offline)
- **Background Processing**: Android Foreground Service (`TimerForegroundService`)
- **State Management**: StateFlow & `collectAsStateWithLifecycle`
- **Asynchronous Execution**: Kotlin Coroutines & Flow
- **Image Handling**: Coil & Android Photo Picker
- **Navigation**: Jetpack Navigation Compose
- **Theme Persistence**: SharedPreferences via ThemePreferences

---

## 📂 Project Structure

```
├── apk/
│   ├── habit-tracker-v8.3.apk    # Latest v8.3 APK release
│   ├── habit-tracker-v8.2.apk    # Historical v8.2 APK
│   ├── habit-tracker-v8.1.apk    # Historical v8.1 APK
│   ├── habit-tracker-v8.0.apk    # Historical v8.0 APK
│   ├── habit-tracker-v7.9.apk    # Historical v7.9 APK
│   ├── habit-tracker-v7.8.apk    # Historical v7.8 APK
│   ├── habit-tracker-v7.7.apk    # Historical v7.7 APK
│   ├── habit-tracker-v7.6.apk    # Historical v7.6 APK
│   ├── habit-tracker-v7.5.apk    # Historical v7.5 APK
│   ├── habit-tracker-v7.4.apk    # Historical v7.4 APK
│   ├── habit-tracker-v7.3.apk    # Historical v7.3 APK
│   ├── habit-tracker-v7.2.apk    # Historical v7.2 APK
│   ├── habit-tracker-v7.1.apk    # Historical v7.1 APK
│   ├── habit-tracker-v7.0.apk    # Historical v7.0 APK
│   ├── habit-tracker-v6.5.2.apk  # Historical v6.5.2 APK
│   ├── habit-tracker-v6.5.apk    # Historical v6.5 APK
│   ├── habit-tracker-v6.2.apk    # Historical v6.2 APK
│   ├── habit-tracker-v6.1.apk    # Historical v6.1 APK
│   ├── habit-tracker-v6.apk      # Historical v6.0 APK
│   ├── habit-tracker-v5.4.apk    # Historical v5.4 APK
│   ├── habit-tracker-v5.3.apk    # Historical v5.3 APK
│   ├── habit-tracker-v5.1.apk    # Historical v5.1 APK
│   ├── habit-tracker-v5.apk      # Historical v5 APK
│   ├── habit-tracker-v3.apk      # Historical v3 APK
│   ├── habit-tracker-v2.apk      # Historical v2 APK
│   └── habit-tracker.apk         # Universal standard link
├── app/
│   ├── src/main/
│   │   ├── java/com/example/
│   │   │   ├── MainActivity.kt
│   │   │   ├── data/             # Room Database, DAOs, and Models
│   │   │   ├── ui/
│   │   │   │   ├── components/   # Dialogs, theme picker, calendar pickers
│   │   │   │   ├── screens/      # Tracker, Plan, Analytics screens
│   │   │   │   └── theme/        # Dynamic M3 palettes & typography
│   │   │   └── util/             # Date utilities, TimerManager, Foreground Service
│   │   └── res/                  # Android icons & resources
│   └── build.gradle.kts
├── metadata.json
└── README.md
```

---

## 🔨 How to Build from Source

1. Clone or export this repository.
2. Open in **Android Studio** (Ladybug or newer).
3. Sync Gradle dependencies.
4. Run the app or compile via command line:
   ```bash
   gradle assembleDebug
   ```
   The generated APK will be located in `app/build/outputs/apk/debug/app-debug.apk`.
