# Pax source update

## Fix

`app/src/main/java/com/example/paxik/ui_config/notes/GraphScreen.kt` now applies `Modifier.clipToBounds()` to the graph workspace container. Graph nodes and edges therefore cannot be drawn over the filter chips (`«Все пространства»` and `«Структура»`) when dragged beyond the visible graph area.

No graph models, ViewModels, navigation, coordinate transforms, or gesture handling were changed.

## Packaging

This archive contains the project source and Gradle wrapper, including the other source changes that were already present in the uploaded project. Machine-specific `local.properties`, VCS metadata, IDE settings, Gradle caches, and generated build output are excluded.

## Space emoji

- Added `Space.emoji` with the default value `📁` and Room migration `6 → 7`; existing spaces keep their data and receive the default emoji.
- Space creation now accepts a name and a single emoji grapheme. The space action sheet can change the emoji later.
- The saved emoji is shown in the spaces drawer, home-screen space tiles, graph space nodes, and relation lists.
- Added unit tests for common emoji grapheme sequences and graph labels.

## Validation notes

- Verified the Room migration SQL against a SQLite database containing pre-existing spaces and confirmed that old rows receive `📁` while new rows can store a custom emoji.
- Compiled and ran the pure-Kotlin emoji normalization checks for flags, skin-tone modifiers, keycaps/variation marks, and ZWJ family sequences.
- Ran static wiring checks for the DAO, ViewModel, creation/edit sheets, drawer, home tiles, graph labels, and the previous graph clipping fix.
- A full Gradle/Android build could not be run in this environment because the Gradle 9.5 wrapper distribution could not be downloaded (DNS/network unavailable); Compose compilation is therefore not certified here.


## Bulk space deletion

- Long-press a space in the drawer to enter multi-selection; tap other spaces to add/remove them from the selection.
- Per-space actions remain available through the overflow button when not selecting.
- The drawer displays a selected count and a delete action. Deleting all spaces is disabled, and the ViewModel independently enforces that at least one space remains.
- `NotesRoute` asks for confirmation before deleting the selected spaces.
- `NotesViewModel` serializes bulk-delete requests with a `Mutex`, reads a fresh space snapshot from Room, switches away from the active space when needed, deletes spaces through one Room transaction, then removes orphan links.
- `SpaceDao` deletes notes, folders, and spaces by selected IDs in the same transaction.

## Validation notes for bulk deletion

- Verified with SQLite that deleting multiple spaces removes their notes and folders, retains the remaining space and its content, and removes only links that reference deleted nodes.
- Reviewed the selection state transitions, last-space guard, active-space fallback, DAO transaction, and link cleanup flow.
- A full Gradle/Android build could not be run because the Gradle 9.5 wrapper distribution is unavailable locally and `services.gradle.org` cannot be resolved in this environment.


## Graph floating motion and drag latency

- Added `GraphSimulation` on top of the existing force-directed initial layout. Nodes now receive a low-amplitude, continuously changing floating force; nodes that get too close gently repel each other. A weak spring keeps nodes near their current anchors without clamping them to the initial 1000×1000 world, so manually dragged positions remain valid outside it.
- The simulation runs from Compose's frame clock outside the Canvas draw lambda and reuses arrays for velocities/forces.
- The node being dragged is pinned so physics cannot fight the finger. On release/cancel, the node's current location becomes its new anchor and it does not snap back to the original layout.
- Replaced the default long-press drag recognizer with an `awaitEachGesture` handler using a 380 ms hold threshold. Tap actions and one-finger canvas panning / multi-touch zoom remain separate behaviors. The previous `clipToBounds()` protection stays in place.
- Added `GraphLayoutTest` coverage for soft separation, floating amplitude, initial layout bounds, pinning, and preserving the new position after a drag both inside and outside the initial world.

## Validation notes for graph motion

- Compiled `GraphLayout.kt` and `GraphLayoutTest.kt` with Kotlin/JVM against minimal Compose/JUnit stubs; all 8 test cases passed, including soft separation, floating amplitude, pinning, re-anchoring, and preserving positions outside the initial world.
- Ran a 30-node simulation for 1,200 frames; all coordinates remained finite and the maximum displacement from an anchor was approximately 29.37 world units.
- Reviewed the Compose gesture API signatures (`awaitEachGesture`, `awaitFirstDown`, `AwaitPointerEventScope.withTimeoutOrNull`, and `PointerEventPass`) against the Android Developers API reference.
- A full Android/Compose Gradle build remains unavailable because the Gradle wrapper distribution and Android SDK are not installed locally and network access to Gradle distribution hosts is unavailable. The UI source therefore still requires a full project build in Android Studio for end-to-end compile confirmation.


## Graph animation refinement — 2026-11-28

- Increased the ambient drift so node motion is visible without manually bringing nodes together.
- Added medium-range repulsion, not only collision response.
- Added elastic link/structure-edge springs to keep connected nodes visually grouped.
- Kept anchor force, damping, drag pinning, re-anchoring and unclamped world coordinates.
- Expanded `GraphLayoutTest` for visible ambient motion, link attraction and multi-node stability.

## Validation notes for graph animation refinement

- Compiled `GraphLayout.kt` and `GraphLayoutTest.kt` with Kotlin/JVM against minimal Compose/JUnit stubs; all 10 graph-layout tests passed.
- A single isolated node moves more than 35 and less than 100 world units over five seconds, making ambient motion visible without requiring collisions.
- A 30-node ring simulation ran for 1,200 frames with finite coordinates and a maximum displacement below 200 world units from each anchor.
- Verified that a connected pair is pulled closer by its elastic link force and that drag pinning/re-anchoring and out-of-bounds positions remain stable.
- A full Android/Compose Gradle build remains unverified because the Gradle wrapper distribution cannot be downloaded in this environment.
