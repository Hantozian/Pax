# PAX motion pass

This update adds a restrained motion layer to the existing Jetpack Compose UI.

## Included

- Navigation transitions for the notes, graph, and note editor destinations.
- Animated appearance of the selection app bar and a crossfade/slide between normal and selection bottom bars.
- Lazy-list item placement/appearance animations for notes, folders, and spaces.
- Animated selection colors for note cards, folder cards, space tiles, and drawer items.
- A subtle fade-in for the graph canvas after its layout is ready.
- A fade + upward slide for the Markdown formatting toolbar when the body field receives focus.
- A small scale/fade treatment for the active-space marker.

## Motion principles

The effects use short tweens (roughly 120–360 ms), low-amplitude movement, and native Compose/Material components. Text input itself is not animated, so cursor movement and typing remain stable.

## Build verification

The Kotlin sources were reviewed after the changes. A Gradle compile could not be run in this environment because the wrapper distribution was not cached and the environment could not resolve `services.gradle.org`.

## Graph motion (updated 2026-11-28)

The graph uses a continuous force simulation inspired by the force controls in Obsidian Graph View:

- Medium-range repulsion keeps unrelated nodes from bunching together before they collide.
- Collision avoidance prevents nodes from overlapping.
- Visible hierarchy and free-link edges act as elastic springs.
- An anchor force and damping preserve the general layout.
- Two slow, independently phased ambient waves make nodes visibly float even when there are no nearby nodes.

Nodes are pinned during manual drag; on release, their new positions become their anchors. The simulation runs from the Compose frame clock and performs no force calculations inside the Canvas draw block.
