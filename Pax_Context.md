# Pax / Paxik — Context File for AI

**Purpose of this document**  
This is a structured, high-level + mid-level analysis of the entire project. Use it as the primary context when working on any task (bugfix, feature, refactor). Do not rely only on a single file — always keep the overall architecture in mind.

---

## 1. Project Overview

**Name**: Pax / Paxik  
**Type**: Android note-taking application with hierarchical organization and graph visualization.  
**Core idea**: Notes live inside Folders, Folders live inside Spaces. Users can create free links between any nodes (Note / Folder / Space). There is a dedicated Graph screen that visualizes both hierarchical structure and free links.

**Language / UI**: 100% Kotlin + Jetpack Compose (Material 3)  
**Architecture style**: Classic MVVM + Room + unidirectional data flow via StateFlow. No complex DI (ViewModels created via `viewModel()`). Single Activity.

**Current state**: Working prototype / early product. Dark graphite theme. Russian UI strings.

---

## 2. Tech Stack

- Kotlin
- Jetpack Compose + Material 3
- Navigation Compose
- Room (with KSP)
- ViewModel + StateFlow / combine
- Canvas for custom graph rendering
- Force-directed layout (custom implementation in `GraphLayout`)

**minSdk**: 24  
**target / compileSdk**: 37  
**Package**: `com.example.paxik`

---

## 3. High-Level Structure

```
app/src/main/java/com/example/paxik/
├── MainActivity.kt                 // Single Activity + NavHost
├── data/                           // Room layer
│   ├── AppDatabase.kt
│   ├── Note.kt / NoteDao.kt / NoteBrief.kt
│   ├── Folder.kt / FolderDao.kt
│   ├── Space.kt / SpaceDao.kt
│   ├── Link.kt / LinkDao.kt
│   └── TodoTask.kt / TodoDao.kt
├── notifications/                  // Optional task reminders and receivers
│   ├── TodoReminderScheduler.kt
│   └── TodoReminderReceivers.kt
├── ui/theme/                       // Dark graphite theme
│   ├── Color.kt, Theme.kt, Type.kt
└── ui_config/
    ├── View.kt                     // Old / experimental helpers (mostly unused)
    └── notes/                      // Main feature module
        ├── NotesRoute.kt           // Entry point for notes list + drawer
        ├── NotesScreen.kt
        ├── NotesViewModel.kt
        ├── NoteEditorScreen.kt + NoteEditorViewModel.kt
        ├── SpacesDrawer.kt
        ├── SpaceEmoji.kt           // Single-grapheme emoji input normalization
        ├── FolderUi.kt, NoteCard.kt
        ├── Sheets.kt               // Shared bottom sheets & dialogs
        ├── GraphScreen.kt          // ★ Graph visualization
        ├── GraphModel.kt           // Domain models for graph
        ├── GraphLayout.kt          // Initial force-directed layout + runtime floating simulation
        ├── LinksViewModel.kt
        ├── LinkSheets.kt
        ├── TodoScreen.kt + TodoViewModel.kt
        └── RichText.kt + MarkdownVisualTransformation.kt
```

---

## 4. Data Model (Room)

### Entities

| Entity   | Key fields                                      | Notes |
|----------|--------------------------------------------------|-------|
| **Space**   | `id`, `name`, `emoji`                         | Top-level container. Default "Главная" is seeded; each space stores one user-selected emoji. |
| **Folder**  | `id`, `name`, `parentId?`, `spaceId`            | Hierarchical (parent can be another folder or null → space root). |
| **Note**    | `id`, `title`, `text` (markdown), `folderId?`, `spaceId`, `spans` | `spans` stores rich-text metadata. |
| **Link**    | `id`, `fromType`, `fromId`, `toType`, `toId`    | Free links between any NodeType. Unique index on (from, to). |
| **TodoTask** | `id`, `title`, `description`, `spaceId`, `createdAt`, `dueAt?`, `isCompleted`, `reminderEnabled` | Standalone task assigned to a Space; Todo tasks are not graph `NodeType` nodes. |

**NodeType** enum: `SPACE`, `FOLDER`, `NOTE`

### Important relationships
- Note → Folder? → Space
- Folder → parent Folder? or Space
- Links are completely free (any type to any type)
- TodoTask → Space (each task belongs to one Space)
- Space content, including Todo tasks, is deleted manually through Room DAO transactions; `LinkDao.deleteOrphans()` removes links to deleted graph nodes after the transaction

Database version: **8** (migration 6 → 7 adds `spaces.emoji`; migration 7 → 8 creates indexed `todo_tasks`). Existing spaces and notes are preserved. Todo tasks are removed together with the contents of a deleted Space.

---

## 5. Navigation & Main Flows

**Routes** (NavHost in `MainActivity`):
- `"notes"` → `NotesRoute` (main list + spaces drawer)
- `"graph"` → `GraphScreen`
- `"todo"` → `TodoRoute` (global task list with per-task Space assignment)
- `"note/{id}"` → `NoteEditorScreen`

**Key callbacks**:
- Opening a node from graph:
  - NOTE → navigate to editor
  - FOLDER / SPACE → call `NotesViewModel.reveal()` + pop back to notes list

**Active space** is managed in `NotesViewModel` (`activeSpaceId`).

---

## 6. Main Screens & Responsibilities

### NotesRoute + NotesScreen + NotesViewModel
- Master list of notes & folders for the current space / current folder.
- Multi-selection, move, delete.
- Spaces drawer (`SpacesDrawer`), which displays each space's saved emoji. Long-press enters multi-selection; taps toggle selected spaces, while the per-space overflow menu preserves links/rename/emoji actions.
- Bulk space deletion is confirmed in `NotesRoute`; at least one space must remain, deleting the active space switches to a remaining space, and the ViewModel serializes deletions before re-reading the current spaces from Room.
- Space creation accepts a name and emoji; the space action sheet also allows changing the emoji later.
- Opening graph via navigation.
- `reveal(NodeRef)` — navigates hierarchy to show a specific folder/space.

### NoteEditorScreen + NoteEditorViewModel
- Full-screen editor for a single note.
- Supports markdown + custom spans (rich text).
- Title + body.

### TodoRoute + TodoScreen + TodoViewModel
- Global task list with Active / All / Completed filters.
- Tasks have a title, optional description, due date/time, Space assignment and optional reminder.
- Reminder permission is requested on Android 13+ only when the user enables a reminder; alarms are inexact and restored after reboot.
- Reminder notifications open the Todo route. Completing/deleting tasks or deleting a Space cancels their pending alarms and visible notifications.

### GraphScreen + LinksViewModel + GraphModel + GraphLayout
**This is the most complex visual part.**

- `LinksViewModel` exposes `StateFlow<GraphData>` built from spaces + folders + note briefs + links.
- `GraphData` contains list of `GraphNode` + list of `Link`.
- `GraphNode` has `ref: NodeRef`, title, space info, `glyph` (custom emoji for SPACE nodes; type glyph for folders/notes), and `parent` (for structure edges).
- Initial layout: custom force-directed algorithm in `GraphLayout.compute()` (Fruchterman-Reingold style).
- Runtime motion: `GraphSimulation` runs a continuous force simulation outside Canvas drawing. It combines medium-range node repulsion, collision avoidance, elastic attraction along visible links/structure edges, an anchor force that preserves the overall layout, and multi-frequency ambient drift. Motion is intentionally visible without requiring nodes to overlap, while damping and anchors prevent the graph from scattering. It reuses per-node arrays and preserves manually dragged positions (including positions outside the original 1000×1000 layout) as new anchors. It does not clamp runtime positions; `clipToBounds()` limits only the drawing area.
- Rendering: pure `Canvas` with:
  - Dot grid background
  - Structure edges (dashed) and link edges
  - Nodes of different sizes/colors by type
  - Labels
- Interactions:
  - Pinch-to-zoom + pan (`detectTransformGestures`)
  - Tap → action bottom sheet
  - Hold for 380 ms + drag → move node (updates `positions` map); the shorter threshold is implemented with `awaitEachGesture`
  - Continuous `GraphSimulation` adds clearly visible, slow floating motion, soft repulsion before nodes touch, and elastic pull along visible edges (force-directed behaviour similar in principle to Obsidian). An anchor spring and damping keep the overall layout stable; a node is pinned while dragged, and its released position becomes its new anchor.
- Filters (top of content):
  - «Все пространства» (show nodes from all spaces)
  - «Структура» (show hierarchical parent edges)

**Current layout of GraphScreen**:
```
Scaffold (TopAppBar "Граф")
└── Column
    ├── Row (FilterChips: "Все пространства", "Структура")
    └── Box (weight 1f)
        └── Canvas (graph) + bottom help text
```

Positions of nodes live in a `mutableStateMapOf<NodeRef, Offset>` (world coordinates). Screen position = `world * scale + offset`.

---

## 7. Shared UI Components

- `Sheets.kt` — `AppBottomSheet`, `SheetTitle`, `SheetAction`, dialogs, rename dialogs etc.
- `LinkSheets.kt` — UI for managing links of a node (outgoing / incoming / candidates).
- Dark graphite theme (`PaxikTheme`) with carefully chosen colors (almost black backgrounds, muted accents).
- Consistent use of `ModalBottomSheet` for actions.

---

## 8. Important Conventions & Patterns

- Almost everything is reactive via `StateFlow` + `collectAsState()`.
- ViewModels are AndroidViewModel or regular ViewModel obtained via `viewModel()`.
- No Hilt / Koin — simple constructor or `viewModel()`.
- Manual orphan link cleanup after deletes. Space content deletion is transactional; orphan links are cleaned immediately afterward.
- Graph layout is recalculated when the set of nodes/edges changes (`layoutVersion`); runtime floating simulation starts from that layout and is cancelled/recreated with the graph data.
- Russian UI strings are hardcoded (no string resources for most text).
- Canvas drawing is performance-sensitive — avoid heavy work inside `draw` scope.
- Edge-to-edge enabled.

---

## 9. Known Areas of Complexity / Fragility

1. **GraphScreen layout & z-order**  
   Filter chips live in a `Row` above the `Box` containing `Canvas`. Dragging nodes or panning can create visual/interactive overlap with the chips. This area requires careful handling of layering, clipping, and hit-testing.

2. **Force-directed layout and runtime physics**  
   Initial positions are calculated in a fixed 1000×1000 world space and fitted to the canvas. `GraphSimulation` runs on the Compose frame clock and combines medium-range repulsion, collision avoidance, link springs, anchor force and ambient drift. Keep simulation work outside Canvas drawing, retain damping/anchor stability, and preserve drag pinning/re-anchoring.

3. **Hierarchy vs free links**  
   Structure edges come from `parent` field of `GraphNode`. Free links come from `Link` table. Both are drawn differently.

4. **Multi-space support**  
   Graph can show one space or all spaces. Filtering happens in `GraphScreen` based on `allSpaces` flag.

5. **Rich text / spans**  
   Stored as string in Note. Custom `MarkdownVisualTransformation` + `RichText`.

---

## 10. Testing

There are a few unit tests:
- `GraphDataTest`
- `GraphLayoutTest` (initial layout, visible ambient motion, soft repulsion, link attraction, 30-node stability, drag pinning, re-anchoring, and positions outside the initial world)
- `RichTextTest`
- `SpaceEmojiTest`
- `TodoTaskTest` (optional reminder eligibility rules)

Not comprehensive.

---

## 11. How an AI should work with this project

1. Always start by understanding the **overall architecture** (this document + data layer + navigation).
2. When changing UI — check both the visual layer **and** the data flow / ViewModel.
3. Prefer minimal, focused changes.
4. After any change — mentally (or actually) verify:
   - Navigation still works
   - Graph interactions (drag, pan, zoom, filters, sheets)
   - Data consistency (links, hierarchy, deletes)
5. Keep the dark theme and existing visual language.
6. Do not introduce new libraries unless absolutely necessary.

---

**End of context file.**  
Use this as the foundation. When fixing bugs or adding features, reason about the whole system, not isolated files.


## 12. Todo feature (added)

### Files
- `data/TodoTask.kt` — Room entity with `id`, `title`, `description`, `spaceId`, `createdAt`, nullable `dueAt`, `isCompleted`, and `reminderEnabled`.
- `data/TodoDao.kt` — observable task list, CRUD operations, and queries for pending reminders.
- `ui_config/notes/TodoScreen.kt` — dark graphite Todo screen, task editor, filters and deadline controls.
- `ui_config/notes/TodoViewModel.kt` — task persistence and reminder scheduling coordination; mutations are serialized to keep Room state and scheduled alarms in sync.
- `notifications/TodoReminderScheduler.kt` — inexact AlarmManager scheduling and notification channel.
- `notifications/TodoReminderReceivers.kt` — reminder delivery and restoration after device boot/package replacement.

### Behaviour
- The Todo route is `todo` and is reachable from the main screen's Quick Access row. Tapping a task reminder notification opens this route, including when the app is already running.
- Tasks can be assigned to any existing Space. The Todo list is global and shows each task's Space emoji and name.
- Filters: Active, All, Completed. Tasks support create, edit, complete and delete; completing a task disables its reminder.
- A task can have an optional due date/time and an optional reminder. The reminder fires at the task's due time.
- Android 13+ notification permission is requested only when the user saves a task with reminders enabled. When permission is denied, the task is saved with reminders disabled.
- Reminders use `AlarmManager.setAndAllowWhileIdle()`; they are inexact and may be deferred by Android during Doze/battery saving. No exact-alarm special access is requested.
- Reminder receivers re-read the current task from Room and ignore stale alarms after edits, completion or deletion. Pending alarms are restored after boot/package replacement.
- Disabling/completing/deleting a task removes both its pending alarm and any already displayed notification. Rescheduling a future deadline clears a previously displayed notification; restoring overdue tasks after process start keeps an already displayed notification visible.
- Deleting a Space also deletes its Todo tasks in the same Room transaction, then cancels all corresponding alarms/notifications, including notifications for completed tasks.

### Database and tests
- Database version 8; migration 7 → 8 creates `todo_tasks` and indices for `spaceId` and `isCompleted`.
- `TodoTaskTest` covers reminder eligibility for future, disabled, completed, missing-deadline and past-deadline tasks.


## 13. Application branding and launcher icon

- The launcher logo is the supplied white connected-node emblem on a pure black background.
- `app/src/main/assets/branding/pax_logo.png` stores a high-resolution transparent master of the mark for future reuse.
- `app/src/main/res/drawable-nodpi/ic_launcher_foreground.png` is the enlarged transparent foreground layer used by adaptive icons.
- `app/src/main/res/drawable/ic_launcher_background.xml` supplies a solid black adaptive-icon background.
- `mipmap-anydpi-v26/ic_launcher.xml` and `ic_launcher_round.xml` provide adaptive icons; the transparent logo foreground and separate monochrome alpha layer are explicit drawable resources.
- Density-specific WebP files in `mipmap-mdpi`, `mipmap-hdpi`, `mipmap-xhdpi`, `mipmap-xxhdpi`, and `mipmap-xxxhdpi` provide enlarged legacy launcher icons (regular and round); all are generated from the same user-supplied logo source.
- The application manifest continues to reference `@mipmap/ic_launcher` and `@mipmap/ic_launcher_round`; no navigation, database, or notification behavior is changed by the branding update.
