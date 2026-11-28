package com.example.paxik.ui_config.notes

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class GraphLayoutTest {
    @Test
    fun emptyGraphHasNoPositions() {
        assertTrue(GraphLayout.compute(emptyList<Long>(), emptyList()).isEmpty())
    }

    @Test
    fun singleNodeIsCentered() {
        val result = GraphLayout.compute(listOf(7L), emptyList())

        assertEquals(GraphLayout.SIZE / 2, result.getValue(7L).x, 0.001f)
        assertEquals(GraphLayout.SIZE / 2, result.getValue(7L).y, 0.001f)
    }

    @Test
    fun everyNodeGetsPositionInsideCanvas() {
        val ids = listOf("a", "b", "c", "d")
        val edges = listOf("a" to "b", "b" to "c", "x" to "a")

        val result = GraphLayout.compute(ids, edges)

        assertEquals(ids.toSet(), result.keys)
        assertTrue(result.values.all { it.x in 20f..GraphLayout.SIZE - 20f })
        assertTrue(result.values.all { it.y in 20f..GraphLayout.SIZE - 20f })
    }

    @Test
    fun floatingSimulationGentlySeparatesNearbyNodes() {
        val ids = listOf("first", "second")
        val positions = mutableMapOf(
            "first" to Offset(490f, 500f),
            "second" to Offset(510f, 500f)
        )
        val anchors = positions.toMap()
        val simulation = GraphSimulation(ids, mapOf("first" to 18f, "second" to 18f))
        val initialDistance = distance(positions.getValue("first"), positions.getValue("second"))

        repeat(600) { frame ->
            simulation.step(
                positions = positions,
                anchors = anchors,
                deltaSeconds = 1f / 60f,
                elapsedSeconds = frame / 60f
            )
        }

        val finalDistance = distance(positions.getValue("first"), positions.getValue("second"))
        assertTrue("Nearby nodes should move apart", finalDistance > initialDistance + 20f)
        assertTrue("Repulsion must remain soft", finalDistance < 180f)
        assertTrue(positions.values.all { it.x in 20f..GraphLayout.SIZE - 20f })
        assertTrue(positions.values.all { it.y in 20f..GraphLayout.SIZE - 20f })
    }

    @Test
    fun pinnedNodeDoesNotMoveDuringSimulation() {
        val ids = listOf("fixed", "moving")
        val fixedPosition = Offset(490f, 500f)
        val positions = mutableMapOf(
            "fixed" to fixedPosition,
            "moving" to Offset(510f, 500f)
        )
        val anchors = positions.toMap()
        val simulation = GraphSimulation(ids, mapOf("fixed" to 18f, "moving" to 18f))

        repeat(120) { frame ->
            simulation.step(
                positions = positions,
                anchors = anchors,
                deltaSeconds = 1f / 60f,
                elapsedSeconds = frame / 60f,
                pinnedNode = "fixed"
            )
        }

        assertEquals(fixedPosition, positions.getValue("fixed"))
        assertTrue(positions.getValue("moving").x > 510f)
    }

    @Test
    fun floatingMotionIsClearlyVisibleWithoutCollisions() {
        val ids = listOf("single")
        val anchor = Offset(500f, 500f)
        val positions = mutableMapOf("single" to anchor)
        val simulation = GraphSimulation(ids, mapOf("single" to 18f))

        repeat(300) { frame ->
            simulation.step(
                positions = positions,
                anchors = mapOf("single" to anchor),
                deltaSeconds = 1f / 60f,
                elapsedSeconds = frame / 60f
            )
        }

        val displacement = distance(anchor, positions.getValue("single"))
        assertTrue("Floating motion should be visible even when the node has no neighbors", displacement > 35f)
        assertTrue("Ambient motion must remain controlled around its anchor", displacement < 100f)
    }

    @Test
    fun linksApplyAnElasticAttraction() {
        val ids = listOf("first", "second")
        val initialPositions = mapOf(
            "first" to Offset(400f, 500f),
            "second" to Offset(700f, 500f)
        )
        val anchors = initialPositions.toMap()
        val linkedPositions = initialPositions.toMutableMap()
        val unlinkedPositions = initialPositions.toMutableMap()
        val linkedSimulation = GraphSimulation(
            ids = ids,
            radii = mapOf("first" to 18f, "second" to 18f),
            edges = listOf("first" to "second")
        )
        val unlinkedSimulation = GraphSimulation(
            ids = ids,
            radii = mapOf("first" to 18f, "second" to 18f)
        )

        repeat(60) {
            linkedSimulation.step(
                positions = linkedPositions,
                anchors = anchors,
                deltaSeconds = 1f / 60f,
                elapsedSeconds = 0f
            )
            unlinkedSimulation.step(
                positions = unlinkedPositions,
                anchors = anchors,
                deltaSeconds = 1f / 60f,
                elapsedSeconds = 0f
            )
        }

        assertTrue(
            "A connected pair should be pulled closer by its link spring",
            distance(linkedPositions.getValue("first"), linkedPositions.getValue("second")) <
                distance(unlinkedPositions.getValue("first"), unlinkedPositions.getValue("second"))
        )
    }


    @Test
    fun simulationRemainsStableForAThirtyNodeGraph() {
        val ids = (0 until 30).toList()
        val anchors = ids.associateWith { index ->
            val angle = (2.0 * Math.PI * index / ids.size).toFloat()
            Offset(
                x = 500f + cos(angle) * 350f,
                y = 500f + sin(angle) * 350f
            )
        }
        val positions = anchors.toMutableMap()
        val edges = ids.map { it to ((it + 1) % ids.size) }
        val simulation = GraphSimulation(
            ids = ids,
            radii = ids.associateWith { 18f },
            edges = edges
        )

        repeat(1_200) { frame ->
            simulation.step(
                positions = positions,
                anchors = anchors,
                deltaSeconds = 1f / 60f,
                elapsedSeconds = frame / 60f
            )
        }

        assertTrue("Every node must retain finite coordinates", positions.values.all {
            it.x.isFinite() && it.y.isFinite()
        })
        val maximumDisplacement = ids.maxOf { id ->
            distance(anchors.getValue(id), positions.getValue(id))
        }
        assertTrue(
            "The force simulation must keep a larger graph near its original shape",
            maximumDisplacement < 200f
        )
    }

    @Test
    fun draggedPositionCanBecomeTheNewAnchor() {
        val ids = listOf("node")
        val initial = Offset(400f, 400f)
        val draggedPosition = Offset(720f, 280f)
        val positions = mutableMapOf("node" to initial)
        val anchors = mutableMapOf("node" to initial)
        val simulation = GraphSimulation(ids, mapOf("node" to 18f))

        // This is the same re-anchoring performed when the pointer drag ends.
        positions["node"] = draggedPosition
        anchors["node"] = draggedPosition
        repeat(300) { frame ->
            simulation.step(
                positions = positions,
                anchors = anchors,
                deltaSeconds = 1f / 60f,
                elapsedSeconds = frame / 60f
            )
        }

        assertTrue(distance(draggedPosition, positions.getValue("node")) < 100f)
        assertTrue(
            "The node must remain around its dragged anchor, not return to its old position",
            distance(draggedPosition, positions.getValue("node")) <
                distance(initial, positions.getValue("node"))
        )
    }

    @Test
    fun draggedPositionOutsideInitialWorldRemainsStable() {
        val ids = listOf("node")
        val draggedPosition = Offset(1_250f, -180f)
        val positions = mutableMapOf("node" to draggedPosition)
        val anchors = mutableMapOf("node" to draggedPosition)
        val simulation = GraphSimulation(ids, mapOf("node" to 18f))

        repeat(300) { frame ->
            simulation.step(
                positions = positions,
                anchors = anchors,
                deltaSeconds = 1f / 60f,
                elapsedSeconds = frame / 60f
            )
        }

        val result = positions.getValue("node")
        assertTrue(result.x.isFinite() && result.y.isFinite())
        assertTrue(
            "A manually dragged node must not be clamped back into the initial world",
            distance(draggedPosition, result) < 100f
        )
    }

    private fun distance(first: Offset, second: Offset): Float {
        val dx = first.x - second.x
        val dy = first.y - second.y
        return sqrt(dx * dx + dy * dy)
    }
}
