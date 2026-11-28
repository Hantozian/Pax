package com.example.paxik.ui_config.notes

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

object GraphLayout {
    const val SIZE = 1000f

    fun <K> compute(ids: List<K>, edges: List<Pair<K, K>>): Map<K, Offset> {
        val n = ids.size
        if (n == 0) return emptyMap()
        if (n == 1) return mapOf(ids[0] to Offset(SIZE / 2, SIZE / 2))

        val index = HashMap<K, Int>()
        ids.forEachIndexed { i, id -> index[id] = i }
        val pairs = ArrayList<Pair<Int, Int>>()
        for ((a, b) in edges) {
            val ia = index[a]
            val ib = index[b]
            if (ia != null && ib != null && ia != ib) pairs.add(ia to ib)
        }

        val center = SIZE / 2
        val px = FloatArray(n)
        val py = FloatArray(n)
        for (i in 0 until n) {
            val angle = (2.0 * PI * i / n).toFloat()
            val radius = SIZE * 0.35f * (0.6f + 0.4f * ((i % 3) / 2f))
            px[i] = center + cos(angle) * radius
            py[i] = center + sin(angle) * radius
        }

        val k = sqrt(SIZE * SIZE / n) * 0.7f
        var temperature = SIZE / 8f
        val dx = FloatArray(n)
        val dy = FloatArray(n)

        repeat(250) {
            dx.fill(0f)
            dy.fill(0f)

            for (i in 0 until n) {
                for (j in i + 1 until n) {
                    var ddx = px[i] - px[j]
                    var ddy = py[i] - py[j]
                    var dist = sqrt(ddx * ddx + ddy * ddy)
                    if (dist < 0.01f) {
                        ddx = 0.1f * (i - j)
                        ddy = 0.1f
                        dist = sqrt(ddx * ddx + ddy * ddy)
                    }
                    val force = k * k / dist
                    val fx = ddx / dist * force
                    val fy = ddy / dist * force
                    dx[i] += fx
                    dy[i] += fy
                    dx[j] -= fx
                    dy[j] -= fy
                }
            }

            for ((a, b) in pairs) {
                val ddx = px[a] - px[b]
                val ddy = py[a] - py[b]
                val dist = max(sqrt(ddx * ddx + ddy * ddy), 0.01f)
                val force = dist * dist / k
                val fx = ddx / dist * force
                val fy = ddy / dist * force
                dx[a] -= fx
                dy[a] -= fy
                dx[b] += fx
                dy[b] += fy
            }

            for (i in 0 until n) {
                dx[i] -= (px[i] - center) * 0.06f
                dy[i] -= (py[i] - center) * 0.06f
                val disp = sqrt(dx[i] * dx[i] + dy[i] * dy[i])
                if (disp > 0f) {
                    val limited = min(disp, temperature)
                    px[i] = (px[i] + dx[i] / disp * limited).coerceIn(20f, SIZE - 20f)
                    py[i] = (py[i] + dy[i] / disp * limited).coerceIn(20f, SIZE - 20f)
                }
            }
            temperature *= 0.96f
        }

        val result = HashMap<K, Offset>()
        ids.forEachIndexed { i, id -> result[id] = Offset(px[i], py[i]) }
        return result
    }
}

/**
 * Runs a lightweight force simulation on top of the initial graph layout.
 *
 * The model combines three graph forces (soft node repulsion, spring-like link
 * attraction and an anchor/center force) with a slow ambient drift. This keeps
 * the graph visibly alive like a force-directed graph view without allowing it
 * to fly apart. Dragged nodes are pinned while the pointer is down; after release
 * their new position becomes the anchor for the simulation.
 */
class GraphSimulation<K>(
    private val ids: List<K>,
    radii: Map<K, Float>,
    edges: List<Pair<K, K>> = emptyList()
) {
    private val nodeRadii = FloatArray(ids.size) { index ->
        radii[ids[index]] ?: 18f
    }
    private val velocityX = FloatArray(ids.size)
    private val velocityY = FloatArray(ids.size)
    private val accelerationX = FloatArray(ids.size)
    private val accelerationY = FloatArray(ids.size)
    private val currentX = FloatArray(ids.size)
    private val currentY = FloatArray(ids.size)
    private val hasPosition = BooleanArray(ids.size)

    private val edgeIndices: List<Pair<Int, Int>> = run {
        val indexById = HashMap<K, Int>(ids.size)
        ids.forEachIndexed { index, id -> indexById[id] = index }

        val seen = HashSet<Pair<Int, Int>>()
        edges.mapNotNull { (from, to) ->
            val first = indexById[from] ?: return@mapNotNull null
            val second = indexById[to] ?: return@mapNotNull null
            if (first == second) return@mapNotNull null

            val pair = minOf(first, second) to maxOf(first, second)
            pair.takeIf(seen::add)
        }
    }

    fun step(
        positions: MutableMap<K, Offset>,
        anchors: Map<K, Offset>,
        deltaSeconds: Float,
        elapsedSeconds: Float,
        pinnedNode: K? = null
    ) {
        val dt = deltaSeconds.coerceIn(0f, MAX_FRAME_SECONDS)
        if (dt <= 0f || ids.isEmpty()) return

        accelerationX.fill(0f)
        accelerationY.fill(0f)
        for (i in ids.indices) {
            val point = positions[ids[i]]
            hasPosition[i] = point != null
            if (point != null) {
                currentX[i] = point.x
                currentY[i] = point.y
            }
        }

        // Soft repulsion acts before nodes actually collide, so the graph keeps
        // breathing room instead of only reacting after two circles overlap.
        for (i in ids.indices) {
            if (!hasPosition[i]) continue
            for (j in i + 1 until ids.size) {
                if (!hasPosition[j]) continue

                var dx = currentX[j] - currentX[i]
                var dy = currentY[j] - currentY[i]
                val minDistance = max(
                    MIN_NODE_DISTANCE,
                    (nodeRadii[i] + nodeRadii[j]) * NODE_DISTANCE_FACTOR + NODE_GAP
                )
                val interactionRange = max(REPULSION_RANGE, minDistance * 2f)
                val distanceSquared = dx * dx + dy * dy
                if (distanceSquared >= interactionRange * interactionRange) continue

                var distance = sqrt(distanceSquared)
                if (distance < 0.001f) {
                    val angle = i * GOLDEN_ANGLE
                    dx = cos(angle)
                    dy = sin(angle)
                    distance = 1f
                }

                val proximity = ((interactionRange - distance) / interactionRange)
                    .coerceIn(0f, 1f)
                var force = REPULSION_STRENGTH * proximity * proximity

                // Collision avoidance is stronger than the long-range repulsion.
                val overlap = minDistance - distance
                if (overlap > 0f) {
                    force += overlap * COLLISION_STRENGTH
                }

                val forceX = dx / distance * force
                val forceY = dy / distance * force
                accelerationX[i] -= forceX
                accelerationY[i] -= forceY
                accelerationX[j] += forceX
                accelerationY[j] += forceY
            }
        }

        // Links behave like elastic bands: they pull distant connected nodes
        // together and gently push nodes apart when compressed too tightly.
        for ((first, second) in edgeIndices) {
            if (!hasPosition[first] || !hasPosition[second]) continue

            val dx = currentX[second] - currentX[first]
            val dy = currentY[second] - currentY[first]
            val distance = sqrt(dx * dx + dy * dy)
            if (distance < 0.001f) continue

            val force = (distance - LINK_DISTANCE) * LINK_STRENGTH
            val forceX = dx / distance * force
            val forceY = dy / distance * force
            accelerationX[first] += forceX
            accelerationY[first] += forceY
            accelerationX[second] -= forceX
            accelerationY[second] -= forceY
        }

        val damping = exp(-DAMPING * dt)
        for (i in ids.indices) {
            if (!hasPosition[i]) continue
            val id = ids[i]
            val x = currentX[i]
            val y = currentY[i]

            if (id == pinnedNode) {
                velocityX[i] = 0f
                velocityY[i] = 0f
                continue
            }

            val anchor = anchors[id]
            val anchorX = anchor?.x ?: x
            val anchorY = anchor?.y ?: y
            val phase = i * GOLDEN_ANGLE

            // Two slow, differently phased waves create organic motion without
            // the synchronized bobbing that makes a graph feel mechanical.
            val ambientX =
                sin(elapsedSeconds * FLOAT_X_SPEED + phase) * FLOAT_X_FORCE +
                    cos(elapsedSeconds * SECONDARY_X_SPEED + phase * 0.73f) * FLOAT_SECONDARY_FORCE
            val ambientY =
                cos(elapsedSeconds * FLOAT_Y_SPEED + phase * 1.17f) * FLOAT_Y_FORCE +
                    sin(elapsedSeconds * SECONDARY_Y_SPEED + phase * 0.91f) * FLOAT_SECONDARY_FORCE

            val forceX = accelerationX[i] +
                (anchorX - x) * ANCHOR_STRENGTH + ambientX
            val forceY = accelerationY[i] +
                (anchorY - y) * ANCHOR_STRENGTH + ambientY

            velocityX[i] = ((velocityX[i] + forceX * dt) * damping)
                .coerceIn(-MAX_SPEED, MAX_SPEED)
            velocityY[i] = ((velocityY[i] + forceY * dt) * damping)
                .coerceIn(-MAX_SPEED, MAX_SPEED)

            // No hard world-bound clamping: a manually moved node may live
            // outside the initial 1000×1000 layout and must stay there.
            positions[id] = Offset(
                x + velocityX[i] * dt,
                y + velocityY[i] * dt
            )
        }
    }

    private companion object {
        const val MAX_FRAME_SECONDS = 0.032f
        const val MIN_NODE_DISTANCE = 112f
        const val NODE_DISTANCE_FACTOR = 1.25f
        const val NODE_GAP = 48f

        const val REPULSION_RANGE = 360f
        const val REPULSION_STRENGTH = 6f
        const val COLLISION_STRENGTH = 0.40f
        const val LINK_DISTANCE = 200f
        const val LINK_STRENGTH = 0.05f

        const val ANCHOR_STRENGTH = 0.14f
        const val DAMPING = 2.0f
        const val FLOAT_X_FORCE = 27f
        const val FLOAT_Y_FORCE = 25f
        const val FLOAT_SECONDARY_FORCE = 7f
        const val FLOAT_X_SPEED = 0.37f
        const val FLOAT_Y_SPEED = 0.32f
        const val SECONDARY_X_SPEED = 0.17f
        const val SECONDARY_Y_SPEED = 0.23f
        const val MAX_SPEED = 60f
        const val GOLDEN_ANGLE = 2.3999632f
    }
}
