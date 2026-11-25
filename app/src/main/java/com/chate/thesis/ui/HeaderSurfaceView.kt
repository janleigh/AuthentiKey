package com.chate.thesis.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.SystemClock
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.chate.thesis.HeaderEffect
import com.chate.thesis.R
import com.google.android.material.color.MaterialColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Ambient header surface inspired by JingMatrix/Vector's ambient renderers
 * (CircuitRenderer, MazeRenderer, MatrixRenderer) plus Snow.
 */
class HeaderSurfaceView
    @JvmOverloads
    constructor(
        context: Context,
        attrs: AttributeSet? = null,
        defStyleAttr: Int = 0,
    ) : View(context, attrs, defStyleAttr) {
        private var currentEffect: HeaderEffect = HeaderEffect.NOTHING
        private var isPaused: Boolean = false
        private var lastFrameMs: Long = 0L

        // Theme tint (onPrimaryContainer over the primaryContainer hero banner)
        private var accentColor: Int =
            MaterialColors.getColor(
                this,
                com.google.android.material.R.attr.colorOnPrimaryContainer,
                ContextCompat.getColor(context, R.color.md_theme_onPrimaryContainer),
            )
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val gradientPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        private val textPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.MONOSPACE
                textAlign = Paint.Align.LEFT
            }
        private val clipPath = Path()
        private val clipRect = RectF()

        // =========================================================================
        // 1. Snow effect state
        // =========================================================================
        private data class Snowflake(
            var x: Float,
            var y: Float,
            var radius: Float,
            var speedY: Float,
            var swayOffset: Float,
            var alpha: Int,
        )

        private val snowflakes = mutableListOf<Snowflake>()

        // =========================================================================
        // 2. Vector-inspired Maze effect state (DFS carved + braided + 1 wanderer)
        // =========================================================================
        private val mazeCols = 13
        private val mazeRows = 5
        private val mazeBraid = 0.45f
        private val mazeSpeed = 3.4f // cells per second
        private val mazeTrailMax = 14
        private val mazeDirections = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
        private val mazeRandom = Random(0x4D5A)
        private var mazeRight = Array(mazeCols) { BooleanArray(mazeRows) }
        private var mazeDown = Array(mazeCols) { BooleanArray(mazeRows) }
        private val mazeLeftDoors = mutableListOf<Int>()
        private val mazeRightDoors = mutableListOf<Int>()
        private var mazeCx = 0
        private var mazeCy = 0
        private var mazeDx = 1
        private var mazeDy = 0
        private var mazeStep = 0f
        private var mazeTravelling = false
        private var mazeRestDelayMs = 0f
        private val mazeTrail = ArrayDeque<Pair<Int, Int>>()

        // =========================================================================
        // 3. Vector-inspired Circuit effect state (routed lattice + mitred elbows)
        // =========================================================================
        private data class Pt(val x: Float, val y: Float)

        private class CircuitPad(val center: Pt, val distance: Float)

        private class CircuitTrace(val points: List<Pt>) {
            val lengths: List<Float> = points.zipWithNext { a, b -> hypot(b.x - a.x, b.y - a.y) }
            val total: Float = lengths.sum().coerceAtLeast(1f)
            val pads: List<CircuitPad> =
                buildList {
                    var travelled = 0f
                    for (i in lengths.indices) {
                        val a = points[i]
                        val b = points[i + 1]
                        if (abs(b.x - a.x) > 0.5f && abs(b.y - a.y) > 0.5f) {
                            add(
                                CircuitPad(
                                    Pt((a.x + b.x) / 2f, (a.y + b.y) / 2f),
                                    travelled + lengths[i] / 2f,
                                ),
                            )
                        }
                        travelled += lengths[i]
                    }
                }

            fun pointAt(distance: Float): Pt {
                var remaining = distance.coerceIn(0f, total)
                for (i in lengths.indices) {
                    if (remaining <= lengths[i]) {
                        val t = if (lengths[i] == 0f) 0f else remaining / lengths[i]
                        val a = points[i]
                        val b = points[i + 1]
                        return Pt(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
                    }
                    remaining -= lengths[i]
                }
                return points.last()
            }
        }

        private class CircuitPulse(val trace: CircuitTrace, var distance: Float, val phase: Float) {
            val litPads = mutableMapOf<Int, Float>()
        }

        private val circuitBaseLanes = 10
        private val circuitBaseColumns = 12
        private val circuitJogChance = 0.42f
        private val circuitHomeDrift = 2
        private val circuitHomePull = 0.75f
        private val circuitEdgeStartChance = 0.6f
        private val circuitTerminateChance = 0.3f
        private val circuitSidestepReach = 3
        private val circuitPulseSpeed = 0.3f
        private val circuitTailLength = 0.11f
        private val circuitTailSteps = 20
        private val circuitTailWidth = 5.2f
        private val circuitTailSwell = 0.12f
        private val circuitPulseIntervalMs = 5_000f
        private val circuitRouteIntervalMs = 60_000f

        private var circuitTraces: List<CircuitTrace> = emptyList()
        private val circuitPulses = mutableListOf<CircuitPulse>()
        private val circuitRandom = Random(0xC1AC17)
        private var circuitReveal = 1f
        private var circuitWag = 0f
        private var circuitLayoutSeed = 1
        private var circuitNextPulseMs = 1_200f
        private var circuitNextRouteMs = circuitRouteIntervalMs
        private val circuitTailPath = Path()
        private val circuitTailEdge = FloatArray((circuitTailSteps + 1) * 2)

        // =========================================================================
        // 4. Vector-inspired Code Rain effect state (dense katakana + golden-ratio lanes)
        // =========================================================================
        private class MatrixColumn(
            val lane: Float,
            var head: Float,
            val weight: Float,
            val length: Int,
            val glyphs: CharArray,
        )

        private val matrixColumnsCount = 80
        private val matrixGlyphAdvance = 0.6f
        private val matrixGlyphHeight = 0.82f
        private val matrixRandom = Random(0x4D41)
        private val matrixColumns = mutableListOf<MatrixColumn>()
        private var matrixLanesTaken = 0
        private val matrixAlphabet: CharArray =
            buildList {
                for (c in 'ｱ'..'ﾝ') add(c)
                for (c in '0'..'9') add(c)
                addAll("AUTHENTIKEY".toList())
            }.toCharArray()

        fun setEffect(effect: HeaderEffect) {
            if (currentEffect != effect) {
                currentEffect = effect
                lastFrameMs = 0L
                reinitializeCurrentEffect()
                invalidate()
            }
        }

        fun getEffect(): HeaderEffect = currentEffect

        fun setAccentColor(color: Int) {
            accentColor = color
            invalidate()
        }

        fun pauseAnimation() {
            isPaused = true
        }

        fun resumeAnimation() {
            if (isPaused) {
                isPaused = false
                lastFrameMs = 0L
                if (currentEffect != HeaderEffect.NOTHING && isShown) {
                    postInvalidateOnAnimation()
                }
            }
        }

        override fun onSizeChanged(
            w: Int,
            h: Int,
            oldw: Int,
            oldh: Int,
        ) {
            super.onSizeChanged(w, h, oldw, oldh)
            if (w <= 0 || h <= 0) return

            clipPath.reset()
            clipRect.set(0f, 0f, w.toFloat(), h.toFloat())
            val cornerRadius = 32f * resources.displayMetrics.density
            clipPath.addRoundRect(
                clipRect,
                floatArrayOf(0f, 0f, 0f, 0f, cornerRadius, cornerRadius, cornerRadius, cornerRadius),
                Path.Direction.CW,
            )

            reinitializeCurrentEffect()
        }

        private fun reinitializeCurrentEffect() {
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) return

            when (currentEffect) {
                HeaderEffect.NOTHING -> {
                    snowflakes.clear()
                    mazeTrail.clear()
                    circuitTraces = emptyList()
                    circuitPulses.clear()
                    matrixColumns.clear()
                }
                HeaderEffect.SNOW -> initSnow(w, h)
                HeaderEffect.MAZE -> buildMaze()
                HeaderEffect.CIRCUIT -> {
                    circuitPulses.clear()
                    routeCircuit(w, h)
                    circuitReveal = 0f
                    circuitNextPulseMs = 900f
                    circuitNextRouteMs = circuitRouteIntervalMs
                }
                HeaderEffect.CODE_RAIN -> initMatrix(w, h)
            }
        }

        private fun withAlpha(
            color: Int,
            alphaFraction: Float,
        ): Int {
            val a = (alphaFraction.coerceIn(0f, 1f) * 255f).roundToInt()
            return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color))
        }

        // =========================================================================
        // 1. Snow Init & Draw
        // =========================================================================
        private fun initSnow(
            w: Float,
            h: Float,
        ) {
            snowflakes.clear()
            val count = (w / 12f).toInt().coerceIn(30, 60)
            for (i in 0 until count) {
                snowflakes.add(
                    Snowflake(
                        x = Random.nextFloat() * w,
                        y = Random.nextFloat() * h,
                        radius = Random.nextFloat() * 2.5f + 1.2f,
                        speedY = Random.nextFloat() * 1.5f + 0.8f,
                        swayOffset = Random.nextFloat() * 3.14f * 2f,
                        alpha = Random.nextInt(60, 160),
                    ),
                )
            }
        }

        private fun drawSnow(canvas: Canvas) {
            val h = height.toFloat()
            val w = width.toFloat()
            paint.style = Paint.Style.FILL

            for (flake in snowflakes) {
                flake.y += flake.speedY
                flake.swayOffset += 0.03f
                val curX = flake.x + sin(flake.swayOffset.toDouble()).toFloat() * 4f
                if (flake.y > h + 10f) {
                    flake.y = -10f
                    flake.x = Random.nextFloat() * w
                }
                paint.color = Color.WHITE
                paint.alpha = flake.alpha
                canvas.drawCircle(curX, flake.y, flake.radius, paint)
            }
        }

        // =========================================================================
        // 2. Vector-inspired Maze Init, Update & Draw
        // =========================================================================
        private fun buildMaze() {
            mazeRight = Array(mazeCols) { BooleanArray(mazeRows) }
            mazeDown = Array(mazeCols) { BooleanArray(mazeRows) }

            for (x in 0 until mazeCols) {
                for (y in 0 until mazeRows) {
                    mazeRight[x][y] = x < mazeCols - 1
                    mazeDown[x][y] = y < mazeRows - 1
                }
            }

            val visited = Array(mazeCols) { BooleanArray(mazeRows) }
            val stack = ArrayDeque<Pair<Int, Int>>()
            var sx = mazeRandom.nextInt(mazeCols)
            var sy = mazeRandom.nextInt(mazeRows)
            visited[sx][sy] = true
            stack.addLast(sx to sy)

            while (stack.isNotEmpty()) {
                val (x, y) = stack.last()
                val unvisited =
                    mazeDirections.filter { (ddx, ddy) ->
                        val nx = x + ddx
                        val ny = y + ddy
                        nx in 0 until mazeCols && ny in 0 until mazeRows && !visited[nx][ny]
                    }
                if (unvisited.isEmpty()) {
                    stack.removeLast()
                    continue
                }
                val (ddx, ddy) = unvisited.random(mazeRandom)
                carveMazeWall(x, y, ddx, ddy)
                sx = x + ddx
                sy = y + ddy
                visited[sx][sy] = true
                stack.addLast(sx to sy)
            }

            // Braid ~45% of dead ends into loops/junctions
            for (x in 0 until mazeCols) {
                for (y in 0 until mazeRows) {
                    val exits = mazeDirections.count { (ddx, ddy) -> isMazeOpen(x, y, ddx, ddy) }
                    if (exits <= 1 && mazeRandom.nextFloat() < mazeBraid) {
                        val closed =
                            mazeDirections.filter { (ddx, ddy) ->
                                val nx = x + ddx
                                val ny = y + ddy
                                nx in 0 until mazeCols && ny in 0 until mazeRows && !isMazeOpen(x, y, ddx, ddy)
                            }
                        closed.randomOrNull(mazeRandom)?.let { (ddx, ddy) -> carveMazeWall(x, y, ddx, ddy) }
                    }
                }
            }

            mazeLeftDoors.clear()
            mazeRightDoors.clear()
            val candidates = (0 until mazeRows).toMutableList()
            candidates.shuffle(mazeRandom)
            val doorCount = 2 + mazeRandom.nextInt(2)
            mazeLeftDoors += candidates.take(doorCount)
            candidates.shuffle(mazeRandom)
            mazeRightDoors += candidates.take(doorCount)

            mazeTrail.clear()
            mazeTravelling = false
            mazeRestDelayMs = 0f
        }

        private fun carveMazeWall(
            x: Int,
            y: Int,
            ddx: Int,
            ddy: Int,
        ) {
            when {
                ddx == 1 -> mazeRight[x][y] = false
                ddx == -1 -> mazeRight[x - 1][y] = false
                ddy == 1 -> mazeDown[x][y] = false
                ddy == -1 -> mazeDown[x][y - 1] = false
            }
        }

        private fun isMazeOpen(
            x: Int,
            y: Int,
            ddx: Int,
            ddy: Int,
        ): Boolean =
            when {
                ddx == 1 -> x < mazeCols - 1 && !mazeRight[x][y]
                ddx == -1 -> x > 0 && !mazeRight[x - 1][y]
                ddy == 1 -> y < mazeRows - 1 && !mazeDown[x][y]
                else -> y > 0 && !mazeDown[x][y - 1]
            }

        private fun enterMazeWanderer() {
            val fromLeft = mazeRandom.nextBoolean() || mazeRightDoors.isEmpty()
            if (fromLeft && mazeLeftDoors.isNotEmpty()) {
                mazeCx = 0
                mazeCy = mazeLeftDoors.random(mazeRandom)
                mazeDx = 1
            } else if (mazeRightDoors.isNotEmpty()) {
                mazeCx = mazeCols - 1
                mazeCy = mazeRightDoors.random(mazeRandom)
                mazeDx = -1
            } else {
                mazeRestDelayMs = 1_000f
                return
            }
            mazeDy = 0
            mazeStep = 0f
            mazeTravelling = true
            mazeTrail.clear()
            mazeTrail.addLast(mazeCx to mazeCy)
        }

        private fun turnMazeWanderer() {
            val options =
                mazeDirections.filter { (ndx, ndy) ->
                    !(ndx == -mazeDx && ndy == -mazeDy) && isMazeOpen(mazeCx, mazeCy, ndx, ndy)
                }
            val pick =
                when {
                    options.isNotEmpty() -> options.random(mazeRandom)
                    isMazeOpen(mazeCx, mazeCy, -mazeDx, -mazeDy) -> -mazeDx to -mazeDy
                    else -> null
                }
            if (pick == null) {
                mazeTravelling = false
                mazeRestDelayMs = 900f
                return
            }
            mazeDx = pick.first
            mazeDy = pick.second
        }

        private fun updateAndDrawMaze(
            canvas: Canvas,
            dtMs: Float,
        ) {
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) return
            if (mazeLeftDoors.isEmpty() && mazeRightDoors.isEmpty()) buildMaze()

            if (!mazeTravelling) {
                mazeRestDelayMs -= dtMs
                if (mazeRestDelayMs <= 0f) enterMazeWanderer()
            } else {
                mazeStep += mazeSpeed * dtMs / 1000f
                while (mazeStep >= 1f) {
                    mazeStep -= 1f
                    val nx = mazeCx + mazeDx
                    val ny = mazeCy + mazeDy

                    if (nx < 0 || nx >= mazeCols) {
                        mazeTravelling = false
                        mazeRestDelayMs = 700f + mazeRandom.nextFloat() * 900f
                        break
                    }

                    mazeCx = nx
                    mazeCy = ny
                    mazeTrail.addLast(mazeCx to mazeCy)
                    while (mazeTrail.size > mazeTrailMax) mazeTrail.removeFirst()

                    val leaving =
                        (mazeCx == 0 && mazeDx == -1 && mazeCy in mazeLeftDoors) ||
                            (mazeCx == mazeCols - 1 && mazeDx == 1 && mazeCy in mazeRightDoors)
                    if (!leaving) turnMazeWanderer()
                }
            }

            val cellW = w / mazeCols
            val cellH = h / mazeRows
            val strokePx = 1.6f * resources.displayMetrics.density

            // Walls (faint setting)
            paint.style = Paint.Style.STROKE
            paint.strokeCap = Paint.Cap.SQUARE
            paint.strokeWidth = strokePx
            paint.color = withAlpha(accentColor, 0.16f)

            for (x in 0 until mazeCols) {
                for (y in 0 until mazeRows) {
                    if (mazeRight[x][y]) {
                        canvas.drawLine((x + 1) * cellW, y * cellH, (x + 1) * cellW, (y + 1) * cellH, paint)
                    }
                    if (mazeDown[x][y]) {
                        canvas.drawLine(x * cellW, (y + 1) * cellH, (x + 1) * cellW, (y + 1) * cellH, paint)
                    }
                }
            }

            // Outer frame minus doors
            for (y in 0 until mazeRows) {
                if (y !in mazeLeftDoors) {
                    canvas.drawLine(0f, y * cellH, 0f, (y + 1) * cellH, paint)
                }
                if (y !in mazeRightDoors) {
                    canvas.drawLine(w, y * cellH, w, (y + 1) * cellH, paint)
                }
            }
            canvas.drawLine(0f, 0f, w, 0f, paint)
            canvas.drawLine(0f, h, w, h, paint)

            if (!mazeTravelling) return

            // Fading quadratic trail behind the wanderer
            paint.style = Paint.Style.FILL
            val dotBase = min(cellW, cellH)
            mazeTrail.forEachIndexed { index, (tx, ty) ->
                val age = (index + 1f) / mazeTrail.size
                paint.color = withAlpha(accentColor, 0.10f * age * age)
                canvas.drawCircle((tx + 0.5f) * cellW, (ty + 0.5f) * cellH, dotBase * 0.16f, paint)
            }

            // Wanderer head
            val headX = (mazeCx + 0.5f + mazeDx * mazeStep) * cellW
            val headY = (mazeCy + 0.5f + mazeDy * mazeStep) * cellH
            paint.color = withAlpha(accentColor, 0.42f)
            canvas.drawCircle(headX, headY, dotBase * 0.17f, paint)
        }

        // =========================================================================
        // 3. Vector-inspired Circuit Routing, Update & Draw
        // =========================================================================
        private fun routeCircuit(
            w: Float,
            h: Float,
        ) {
            val random = Random(0xB0A2D + circuitLayoutSeed * 7919)
            val lanes = circuitBaseLanes
            val columns = circuitBaseColumns

            val top = h * 0.12f
            val laneGap = (h * 0.76f) / (lanes - 1)
            val columnWidth = w / columns
            val cut = min(laneGap * 0.45f, columnWidth * 0.32f)

            val takenRuns = HashSet<Int>()
            val takenSteps = HashSet<Int>()

            circuitTraces =
                buildList {
                    for (start in (0 until lanes).shuffled(random)) {
                        var lane = start
                        var column =
                            if (random.nextFloat() < circuitEdgeStartChance) {
                                0
                            } else {
                                random.nextInt(1, maxOf(2, columns / 2))
                            }
                        val end =
                            if (random.nextFloat() < circuitTerminateChance) {
                                columns - random.nextInt(1, 3)
                            } else {
                                columns
                            }
                        if (end - column < 2) continue

                        val corners = mutableListOf(column to lane)
                        while (column < end) {
                            if (lane * 64 + column in takenRuns) {
                                var stepped = false
                                aside@ for (reach in 1..circuitSidestepReach) {
                                    for (step in intArrayOf(reach, -reach)) {
                                        val next = lane + step
                                        if (next !in 0 until lanes) continue
                                        if (next * 64 + column in takenRuns) continue
                                        if (!claimCircuitStep(takenSteps, column, lane, next)) continue
                                        corners += column to lane
                                        lane = next
                                        corners += column to lane
                                        stepped = true
                                        break@aside
                                    }
                                }
                                if (!stepped) break
                            }
                            takenRuns.add(lane * 64 + column)
                            column++
                            if (column >= end) break
                            if (random.nextFloat() >= circuitJogChance) continue

                            val away = lane - start
                            val first =
                                if (abs(away) >= circuitHomeDrift && random.nextFloat() < circuitHomePull) {
                                    if (away > 0) -1 else 1
                                } else if (random.nextBoolean()) {
                                    1
                                } else {
                                    -1
                                }
                            for (step in intArrayOf(first, -first)) {
                                val next = lane + step
                                if (next !in 0 until lanes) continue
                                if (next * 64 + column in takenRuns) continue
                                if (!claimCircuitStep(takenSteps, column, lane, next)) continue
                                corners += column to lane
                                lane = next
                                corners += column to lane
                                break
                            }
                        }
                        corners += column to lane

                        val points = mutableListOf<Pt>()
                        corners.forEach { (atColumn, atLane) ->
                            val point = Pt(atColumn * columnWidth, top + atLane * laneGap)
                            if (points.lastOrNull() != point) points += point
                        }
                        if (points.size > 1) add(CircuitTrace(mitreCircuit(points, cut)))
                    }
                }
        }

        private fun claimCircuitStep(
            taken: HashSet<Int>,
            column: Int,
            from: Int,
            to: Int,
        ): Boolean {
            val low = min(from, to)
            val high = maxOf(from, to)
            for (lane in low until high) if (column * 64 + lane in taken) return false
            for (lane in low until high) taken.add(column * 64 + lane)
            return true
        }

        private fun mitreCircuit(
            points: List<Pt>,
            cut: Float,
        ): List<Pt> {
            if (points.size < 3) return points
            val out = mutableListOf(points.first())
            for (i in 1 until points.size - 1) {
                val before = points[i - 1]
                val corner = points[i]
                val after = points[i + 1]
                val into = hypot(corner.x - before.x, corner.y - before.y)
                val away = hypot(after.x - corner.x, after.y - corner.y)
                if (into < 0.001f || away < 0.001f) continue
                val back = min(cut, into * 0.45f) / into
                val on = min(cut, away * 0.45f) / away
                out += Pt(corner.x + (before.x - corner.x) * back, corner.y + (before.y - corner.y) * back)
                out += Pt(corner.x + (after.x - corner.x) * on, corner.y + (after.y - corner.y) * on)
            }
            out += points.last()
            return out
        }

        private fun fireCircuitPulse(
            trace: CircuitTrace,
            start: Float,
        ) {
            if (circuitPulses.size >= 6) circuitPulses.removeAt(0)
            circuitPulses += CircuitPulse(trace, start, circuitRandom.nextFloat() * 2f * PI.toFloat())
        }

        private fun updateAndDrawCircuit(
            canvas: Canvas,
            dtMs: Float,
        ) {
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) return
            if (circuitTraces.isEmpty()) routeCircuit(w, h)

            val seconds = dtMs / 1000f
            if (circuitReveal < 1f) {
                circuitReveal = (circuitReveal + dtMs / 420f).coerceAtMost(1f)
            }
            circuitWag += dtMs / 150f

            circuitNextPulseMs -= dtMs
            if (circuitNextPulseMs <= 0f && circuitTraces.isNotEmpty()) {
                circuitNextPulseMs = circuitPulseIntervalMs * (0.65f + circuitRandom.nextFloat() * 0.7f)
                fireCircuitPulse(circuitTraces.random(circuitRandom), 0f)
            }

            circuitNextRouteMs -= dtMs
            if (circuitNextRouteMs <= 0f) {
                circuitNextRouteMs = circuitRouteIntervalMs
                circuitLayoutSeed++
                circuitPulses.clear()
                routeCircuit(w, h)
                circuitReveal = 0f
            }

            val travel = w * circuitPulseSpeed * seconds
            circuitPulses.forEach { pulse ->
                val before = pulse.distance
                pulse.distance += travel

                pulse.trace.pads.forEachIndexed { index, pad ->
                    if (pad.distance in before..pulse.distance) pulse.litPads[index] = 1f
                }
                pulse.litPads.keys.toList().forEach { key ->
                    val decayed = pulse.litPads.getValue(key) - dtMs / 700f
                    if (decayed <= 0f) pulse.litPads.remove(key) else pulse.litPads[key] = decayed
                }
            }
            circuitPulses.removeAll { it.distance > it.trace.total && it.litPads.isEmpty() }

            val strokeW = maxOf(1.1f * resources.displayMetrics.density, h * 0.005f)
            val traceColor = withAlpha(accentColor, 0.13f)
            val landColor = withAlpha(accentColor, 0.20f)

            circuitTraces.forEachIndexed { traceIndex, trace ->
                val stagger = (circuitReveal * circuitTraces.size - traceIndex).coerceIn(0f, 1f)
                if (stagger <= 0f) return@forEachIndexed

                paint.style = Paint.Style.STROKE
                paint.strokeCap = Paint.Cap.ROUND
                paint.strokeWidth = strokeW
                paint.color = traceColor

                var drawn = 0f
                val target = trace.total * stagger
                for (i in 0 until trace.points.size - 1) {
                    if (drawn >= target) break
                    val a = trace.points[i]
                    val b = trace.points[i + 1]
                    val seg = trace.lengths[i]
                    val frac = if (seg <= 0f) 1f else ((target - drawn) / seg).coerceIn(0f, 1f)
                    canvas.drawLine(a.x, a.y, a.x + (b.x - a.x) * frac, a.y + (b.y - a.y) * frac, paint)
                    drawn += seg
                }

                if (stagger < 1f) return@forEachIndexed

                // Terminal ring lands
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = strokeW * 0.9f
                paint.color = landColor
                val firstPt = trace.points.first()
                val lastPt = trace.points.last()
                canvas.drawCircle(firstPt.x, firstPt.y, strokeW * 2.6f, paint)
                canvas.drawCircle(lastPt.x, lastPt.y, strokeW * 2.6f, paint)

                // Elbow vias (flare when crossed by a signal)
                paint.style = Paint.Style.FILL
                trace.pads.forEachIndexed { index, pad ->
                    var lit = 0f
                    circuitPulses.forEach { pulse ->
                        if (pulse.trace === trace) {
                            lit = maxOf(lit, pulse.litPads[index] ?: 0f)
                        }
                    }
                    paint.color = withAlpha(accentColor, 0.17f + 0.45f * lit)
                    canvas.drawCircle(pad.center.x, pad.center.y, strokeW * (1.6f + 2.4f * lit), paint)
                }
            }

            // Tapered breathing signal ribbons
            circuitPulses.forEach { pulse ->
                if (pulse.distance > pulse.trace.total) return@forEach

                val tail = w * circuitTailLength
                val swell = 1f + circuitTailSwell * sin(circuitWag + pulse.phase)
                var samples = 0
                circuitTailPath.reset()
                for (i in 0..circuitTailSteps) {
                    val along = i / circuitTailSteps.toFloat()
                    val behind = pulse.distance - tail * along
                    if (behind < 0f) break
                    val point = pulse.trace.pointAt(behind)
                    val ahead = pulse.trace.pointAt(behind + strokeW)
                    val dx = ahead.x - point.x
                    val dy = ahead.y - point.y
                    val length = hypot(dx, dy).coerceAtLeast(0.001f)
                    val half = strokeW * circuitTailWidth * swell * (1f - along) * (1f - along) / 2f
                    val acrossX = -dy / length * half
                    val acrossY = dx / length * half
                    if (samples == 0) {
                        circuitTailPath.moveTo(point.x + acrossX, point.y + acrossY)
                    } else {
                        circuitTailPath.lineTo(point.x + acrossX, point.y + acrossY)
                    }
                    circuitTailEdge[samples * 2] = point.x - acrossX
                    circuitTailEdge[samples * 2 + 1] = point.y - acrossY
                    samples++
                }

                val head = pulse.trace.pointAt(pulse.distance)
                if (samples > 1) {
                    for (i in samples - 1 downTo 0) {
                        circuitTailPath.lineTo(circuitTailEdge[i * 2], circuitTailEdge[i * 2 + 1])
                    }
                    circuitTailPath.close()
                    val tailEnd = pulse.trace.pointAt((pulse.distance - tail).coerceAtLeast(0f))
                    val gradLen = hypot(head.x - tailEnd.x, head.y - tailEnd.y)
                    if (gradLen > 0.5f) {
                        gradientPaint.shader =
                            LinearGradient(
                                head.x,
                                head.y,
                                tailEnd.x,
                                tailEnd.y,
                                intArrayOf(
                                    withAlpha(accentColor, 0.85f),
                                    withAlpha(accentColor, 0.38f),
                                    withAlpha(accentColor, 0f),
                                ),
                                floatArrayOf(0f, 0.4f, 1f),
                                Shader.TileMode.CLAMP,
                            )
                        canvas.drawPath(circuitTailPath, gradientPaint)
                        gradientPaint.shader = null
                    }
                }

                // Soft glow halo + flush rounded head
                paint.style = Paint.Style.FILL
                paint.color = withAlpha(accentColor, 0.10f)
                canvas.drawCircle(head.x, head.y, strokeW * 3.4f, paint)
                paint.color = withAlpha(accentColor, 0.92f)
                canvas.drawCircle(head.x, head.y, strokeW * circuitTailWidth / 2f, paint)
            }
        }

        // =========================================================================
        // 4. Vector-inspired Code Rain Init, Update & Draw
        // =========================================================================
        private fun randomMatrixGlyph(): Char = matrixAlphabet[matrixRandom.nextInt(matrixAlphabet.size)]

        private fun nextMatrixLane(): Float {
            matrixLanesTaken++
            return (matrixLanesTaken * 0.618_034f) % 1f
        }

        private fun newMatrixColumn(h: Float): MatrixColumn {
            val length = 3 + matrixRandom.nextInt(6)
            return MatrixColumn(
                lane = nextMatrixLane(),
                head = -matrixRandom.nextFloat() * h * 1.6f,
                weight = 0.45f + matrixRandom.nextFloat() * 0.85f,
                length = length,
                glyphs = CharArray(length + 1) { randomMatrixGlyph() },
            )
        }

        private fun initMatrix(
            w: Float,
            h: Float,
        ) {
            if (w <= 0f || h <= 0f) return
            matrixColumns.clear()
            matrixLanesTaken = 0
            repeat(matrixColumnsCount) { matrixColumns += newMatrixColumn(h) }
        }

        private fun updateAndDrawCodeRain(
            canvas: Canvas,
            dtMs: Float,
        ) {
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) return
            if (matrixColumns.isEmpty()) initMatrix(w, h)

            val cell = w / (matrixColumnsCount * matrixGlyphAdvance * matrixGlyphHeight)
            val glyphSize = cell * matrixGlyphHeight
            if (glyphSize < 2f) return

            val seconds = dtMs / 1000f
            textPaint.textSize = glyphSize

            for (column in matrixColumns) {
                column.head += cell * column.weight * 1.5f * seconds

                if (matrixRandom.nextFloat() < dtMs / 340f) {
                    column.glyphs[matrixRandom.nextInt(column.glyphs.size)] = randomMatrixGlyph()
                }

                if (column.head - column.length * cell > h) {
                    column.head = -matrixRandom.nextFloat() * h * 0.6f
                    for (i in column.glyphs.indices) column.glyphs[i] = randomMatrixGlyph()
                }

                val x = column.lane * w
                if (x < -cell || x > w + cell) continue
                val weightAlpha = (column.weight / 1.3f).coerceIn(0.25f, 1f)

                for (i in 0..column.length) {
                    val y = column.head - i * cell
                    if (y < -cell || y > h + cell) continue

                    val fade = 1f - i / (column.length + 1f)
                    val alpha = (if (i == 0) 0.50f else 0.26f * fade * fade) * weightAlpha
                    if (alpha < 0.005f) continue

                    textPaint.color = withAlpha(accentColor, alpha)
                    canvas.drawText(column.glyphs[i].toString(), x, y, textPaint)
                }
            }
        }

        // =========================================================================
        // Main Draw Loop
        // =========================================================================
        override fun onDraw(canvas: Canvas) {
            if (currentEffect == HeaderEffect.NOTHING) return

            val now = SystemClock.uptimeMillis()
            val dtMs =
                if (lastFrameMs == 0L) {
                    16f
                } else {
                    (now - lastFrameMs).coerceIn(1L, 50L).toFloat()
                }
            lastFrameMs = now

            canvas.save()
            canvas.clipPath(clipPath)

            when (currentEffect) {
                HeaderEffect.SNOW -> drawSnow(canvas)
                HeaderEffect.MAZE -> updateAndDrawMaze(canvas, dtMs)
                HeaderEffect.CIRCUIT -> updateAndDrawCircuit(canvas, dtMs)
                HeaderEffect.CODE_RAIN -> updateAndDrawCodeRain(canvas, dtMs)
                HeaderEffect.NOTHING -> {}
            }

            canvas.restore()

            if (!isPaused && isShown) {
                postInvalidateOnAnimation()
            }
        }

        override fun onAttachedToWindow() {
            super.onAttachedToWindow()
            lastFrameMs = 0L
            if (currentEffect != HeaderEffect.NOTHING && !isPaused) {
                postInvalidateOnAnimation()
            }
        }

        override fun onDetachedFromWindow() {
            super.onDetachedFromWindow()
            isPaused = true
        }

        override fun onVisibilityChanged(
            changedView: View,
            visibility: Int,
        ) {
            super.onVisibilityChanged(changedView, visibility)
            if (visibility == VISIBLE && !isPaused && currentEffect != HeaderEffect.NOTHING) {
                lastFrameMs = 0L
                postInvalidateOnAnimation()
            }
        }

        override fun onWindowVisibilityChanged(visibility: Int) {
            super.onWindowVisibilityChanged(visibility)
            if (visibility == VISIBLE && !isPaused && currentEffect != HeaderEffect.NOTHING) {
                lastFrameMs = 0L
                postInvalidateOnAnimation()
            }
        }
    }
