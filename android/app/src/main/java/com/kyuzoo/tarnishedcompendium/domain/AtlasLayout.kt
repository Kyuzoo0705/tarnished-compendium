package com.kyuzoo.tarnishedcompendium.domain

import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** Maps master-image boss coordinates onto percentage positions of a map tab crop. */
object AtlasLayout {
    const val MIN_U = 8f
    const val MAX_U = 92f
    const val MIN_V = 10f
    const val MAX_V = 90f

    fun pinPositions(
        points: Map<String, Pair<Double, Double>>,
        crop: List<Double>,
        sep: Float = 3.2f
    ): Map<String, Pair<Float, Float>> {
        if (crop.size < 4 || points.isEmpty()) return emptyMap()
        val x0 = min(crop[0], crop[2])
        val x1 = max(crop[0], crop[2])
        val y0 = min(crop[1], crop[3])
        val y1 = max(crop[1], crop[3])
        val spanX = x1 - x0
        val spanY = y1 - y0
        if (spanX <= 0.0 || spanY <= 0.0) return emptyMap()

        val ids = points.keys.sorted()
        val xs = FloatArray(ids.size)
        val ys = FloatArray(ids.size)
        ids.forEachIndexed { i, id ->
            val (x, y) = points.getValue(id)
            xs[i] = (((x - x0) / spanX * 100.0).toFloat()).coerceIn(MIN_U, MAX_U)
            ys[i] = (((y - y0) / spanY * 100.0).toFloat()).coerceIn(MIN_V, MAX_V)
        }

        repeat(48) {
            for (i in ids.indices) {
                for (j in i + 1 until ids.size) {
                    var dx = xs[i] - xs[j]
                    var dy = ys[i] - ys[j]
                    var dist = hypot(dx, dy)
                    if (dist >= sep) continue
                    if (dist < 0.0001f) {
                        val angle = (i * 1.7f + j * 2.3f)
                        dx = cos(angle)
                        dy = sin(angle)
                        dist = 1f
                    }
                    val push = (sep - dist) * 0.5f
                    val nx = dx / dist * push
                    val ny = dy / dist * push
                    xs[i] = (xs[i] + nx).coerceIn(MIN_U, MAX_U)
                    ys[i] = (ys[i] + ny).coerceIn(MIN_V, MAX_V)
                    xs[j] = (xs[j] - nx).coerceIn(MIN_U, MAX_U)
                    ys[j] = (ys[j] - ny).coerceIn(MIN_V, MAX_V)
                }
            }
        }
        return ids.indices.associate { ids[it] to (xs[it] to ys[it]) }
    }

    /** Maps full master-image coordinates to percentages of the whole-map plate. */
    fun wholeMapPositions(
        points: Map<String, Pair<Double, Double>>,
        masterWidth: Int,
        masterHeight: Int
    ): Map<String, Pair<Float, Float>> {
        if (masterWidth <= 0 || masterHeight <= 0 || points.isEmpty()) return emptyMap()
        return points.mapValues { (_, point) ->
            val u = (point.first / masterWidth * 100.0).toFloat().coerceIn(2f, 98f)
            val v = (point.second / masterHeight * 100.0).toFloat().coerceIn(2f, 98f)
            u to v
        }
    }
}
