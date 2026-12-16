package joshxviii.plantz.client.gui

import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.resources.Identifier
import java.util.Arrays
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

class SpiderChart(
    private val axes: List<Axis>,
    private val radius: Int,
    private val min: Double = -0.5,
    private val max: Double = 2.0,
    private val rings: Int = 2,
    private val baseline: Double? = 0.0,
    private val iconSize: Int = 10,
    private val iconGap: Int = 2,
    private val gridColor: Int = 0x403F2A14,
    private val baselineColor: Int = 0x803F2A14.toInt(),
) {
    class Axis(val icon: Identifier)

    class Series(val values: List<Double>, val fillColor: Int, val lineColor: Int)

    private val count = axes.size
    private val cosines = DoubleArray(count) { cos(angle(it)) }
    private val sines = DoubleArray(count) { sin(angle(it)) }
    private val iconLeft = IntArray(count)
    private val iconTop = IntArray(count)

    val width: Int
    val height: Int
    private val originX: Int
    private val originY: Int

    init {
        val iconCenter = radius + iconGap + iconSize / 2.0
        var minX = 0
        var maxX = 0
        var minY = 0
        var maxY = 0
        for (i in 0 until count) {
            iconLeft[i] = (cosines[i] * iconCenter - iconSize / 2.0).roundToInt()
            iconTop[i] = (sines[i] * iconCenter - iconSize / 2.0).roundToInt()
            minX = minOf(minX, iconLeft[i], (cosines[i] * radius).roundToInt())
            maxX = maxOf(maxX, iconLeft[i] + iconSize, (cosines[i] * radius).roundToInt())
            minY = minOf(minY, iconTop[i], (sines[i] * radius).roundToInt())
            maxY = maxOf(maxY, iconTop[i] + iconSize, (sines[i] * radius).roundToInt())
        }
        width = maxX - minX
        height = maxY - minY
        originX = -minX
        originY = -minY
    }

    private fun angle(index: Int) = -Math.PI / 2 + index * 2 * Math.PI / count

    private fun fraction(value: Double) = ((value - min) / (max - min)).coerceIn(0.0, 1.0)

    fun extract(graphics: GuiGraphicsExtractor, left: Int, top: Int, series: List<Series>, mouseX: Int, mouseY: Int): Int {
        val cx = left + originX
        val cy = top + originY

        for (ring in 1..rings) polygon(graphics, cx, cy, ring.toDouble() / rings, gridColor)
        if (baseline != null) polygon(graphics, cx, cy, fraction(baseline), baselineColor)
        for (i in 0 until count) {
            line(graphics, cx, cy, cx + (cosines[i] * radius).roundToInt(), cy + (sines[i] * radius).roundToInt(), gridColor)
        }

        for (entry in series) {
            val xs = IntArray(count) { cx + (cosines[it] * radius * fraction(entry.values[it])).roundToInt() }
            val ys = IntArray(count) { cy + (sines[it] * radius * fraction(entry.values[it])).roundToInt() }
            fillPolygon(graphics, xs, ys, entry.fillColor)
            outline(graphics, xs, ys, entry.lineColor)
        }

        var hovered = -1
        for (i in 0 until count) {
            val x = cx + iconLeft[i]
            val y = cy + iconTop[i]
            graphics.blit(RenderPipelines.GUI_TEXTURED, axes[i].icon, x, y, 0f, 0f, iconSize, iconSize, iconSize, iconSize)
            if (mouseX in x until x + iconSize && mouseY in y until y + iconSize) hovered = i
        }
        return hovered
    }

    private fun polygon(graphics: GuiGraphicsExtractor, cx: Int, cy: Int, scale: Double, color: Int) {
        val xs = IntArray(count) { cx + (cosines[it] * radius * scale).roundToInt() }
        val ys = IntArray(count) { cy + (sines[it] * radius * scale).roundToInt() }
        outline(graphics, xs, ys, color)
    }

    private fun outline(graphics: GuiGraphicsExtractor, xs: IntArray, ys: IntArray, color: Int) {
        for (i in xs.indices) {
            val j = (i + 1) % xs.size
            line(graphics, xs[i], ys[i], xs[j], ys[j], color)
        }
    }

    private fun fillPolygon(graphics: GuiGraphicsExtractor, xs: IntArray, ys: IntArray, color: Int) {
        val hits = DoubleArray(xs.size)
        for (y in ys.min() until ys.max()) {
            val sampleY = y + 0.5
            var n = 0
            for (i in xs.indices) {
                val j = (i + 1) % xs.size
                if ((ys[i] <= sampleY) != (ys[j] <= sampleY)) {
                    hits[n++] = xs[i] + (sampleY - ys[i]) * (xs[j] - xs[i]) / (ys[j] - ys[i])
                }
            }
            Arrays.sort(hits, 0, n)
            var k = 0
            while (k + 1 < n) {
                val from = ceil(hits[k] - 0.5).toInt()
                val to = ceil(hits[k + 1] - 0.5).toInt()
                if (to > from) graphics.fill(from, y, to, y + 1, color)
                k += 2
            }
        }
    }

    private fun line(graphics: GuiGraphicsExtractor, x0: Int, y0: Int, x1: Int, y1: Int, color: Int) {
        val dx = x1 - x0
        val dy = y1 - y0
        val horizontal = abs(dx) >= abs(dy)
        val length = if (horizontal) abs(dx) else abs(dy)
        if (length == 0) {
            graphics.fill(x0, y0, x0 + 1, y0 + 1, color)
            return
        }
        val majorStart = if (horizontal) x0 else y0
        val minorStart = if (horizontal) y0 else x0
        val majorStep = if (horizontal) Integer.signum(dx) else Integer.signum(dy)
        val minorDelta = if (horizontal) dy else dx

        fun minorAt(t: Int) = minorStart + (t * minorDelta / length.toDouble()).roundToInt()

        fun emit(from: Int, to: Int, minor: Int) {
            val a = majorStart + majorStep * from
            val b = majorStart + majorStep * to
            val lo = minOf(a, b)
            val hi = maxOf(a, b) + 1
            if (horizontal) graphics.fill(lo, minor, hi, minor + 1, color) else graphics.fill(minor, lo, minor + 1, hi, color)
        }

        var runStart = 0
        var runMinor = minorAt(0)
        for (t in 1..length) {
            val minor = minorAt(t)
            if (minor != runMinor) {
                emit(runStart, t - 1, runMinor)
                runStart = t
                runMinor = minor
            }
        }
        emit(runStart, length, runMinor)
    }
}
