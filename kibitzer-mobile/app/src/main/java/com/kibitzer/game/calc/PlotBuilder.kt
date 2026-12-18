/*
 * kibitzer-mobile — a mobile client for the Kibitzer game server.
 * Copyright (C) 2026  Christopher Wright
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.kibitzer.game.calc
import kotlin.math.abs
/**
 * Builds [PlotSpec]s for calculus problems, reusing [LimitTable] and [Riemann]
 * so the graphics and the numeric helpers stay in sync. Pure logic with no
 * Android dependencies, so the generated plots can be unit tested.
 */
object PlotBuilder {
  private const val DEFAULT_SAMPLES = 61
  private const val SPAN = 2.0
  private const val Y_PAD_FRACTION = 0.1
  private const val MIN_Y_SPAN = 1.0
  private const val DEFAULT_RECTANGLES = 6
  /** Sample [f] across [xMin]..[xMax], inclusive of both ends. */
  fun sample(
    f: (Double) -> Double,
    xMin: Double,
    xMax: Double,
    samples: Int = DEFAULT_SAMPLES,
  ): List<PlotPoint> {
    require(samples >= 2) { "need at least two samples" }
    val step = (xMax - xMin) / (samples - 1)
    return (0 until samples).map { i ->
      val x = xMin + i * step
      PlotPoint(x, f(x))
    }
  }
  /** A single labelled curve of [f] over [xMin]..[xMax]. */
  fun curve(
    label: String,
    f: (Double) -> Double,
    xMin: Double,
    xMax: Double,
    samples: Int = DEFAULT_SAMPLES,
  ): PlotCurve = PlotCurve(label, sample(f, xMin, xMax, samples))
  /** Plain curve of a polynomial — used when no special annotation applies. */
  fun functionPlot(
    title: String,
    poly: Polynomial,
    xMin: Double,
    xMax: Double,
  ): PlotSpec {
    val curves = listOf(curve("f(x)", { poly.evaluate(it) }, xMin, xMax))
    return spec(title, curves, emptyList(), null, xMin, xMax)
  }
  /**
   * Limits: the curve of [poly] around [target], with a marker at the point
   * being approached. The marker label quotes the nearest [LimitTable] sample
   * so the player can see the values settling.
   */
  fun limitPlot(
    poly: Polynomial,
    target: Double,
  ): PlotSpec {
    val xMin = target - SPAN
    val xMax = target + SPAN
    val limit = poly.evaluate(target)
    val rows = LimitTable.build({ poly.evaluate(it) }, target, steps = 3)
    val nearest = rows.minByOrNull { abs(it.x - target) }?.fX ?: limit
    val curves = listOf(curve("f(x)", { poly.evaluate(it) }, xMin, xMax))
    val markers = listOf(
      PlotMarker(target, limit, "x→${fmt(target)}: f(x)→${fmt(limit)}"),
    )
    val title = "lim x→${fmt(target)} of ${poly} (nearest sample ${fmt(nearest)})"
    return spec(title, curves, markers, null, xMin, xMax)
  }
  /**
   * Derivatives: [poly] and its derivative plotted together, with a marker at
   * the slope of the tangent at [at].
   */
  fun derivativePlot(
    poly: Polynomial,
    at: Double,
  ): PlotSpec {
    val xMin = at - SPAN
    val xMax = at + SPAN
    val derived = poly.derivative()
    val slope = derived.evaluate(at)
    val curves = listOf(
      curve("f(x)", { poly.evaluate(it) }, xMin, xMax),
      curve("f'(x)", { derived.evaluate(it) }, xMin, xMax),
    )
    val markers = listOf(
      PlotMarker(at, slope, "f'(${fmt(at)}) = ${fmt(slope)}"),
    )
    val title = "d/dx of ${poly} at x = ${fmt(at)}"
    return spec(title, curves, markers, null, xMin, xMax)
  }
  /**
   * Integrals: [poly] with the region from [a] to [b] shaded using a
   * [Riemann] midpoint sum of [rectangles] rectangles.
   */
  fun integralPlot(
    poly: Polynomial,
    a: Double,
    b: Double,
    rectangles: Int = DEFAULT_RECTANGLES,
  ): PlotSpec {
    require(rectangles > 0) { "need at least one rectangle" }
    val xMin = minOf(a, b) - 1.0
    val xMax = maxOf(a, b) + 1.0
    val f: (Double) -> Double = { poly.evaluate(it) }
    val sample = Riemann.Sample.MIDPOINT
    val estimate = Riemann.sum(f, a, b, rectangles, sample)
    val heights = Riemann.heights(f, a, b, rectangles, sample)
    val region = PlotRegion(a, b, sample, rectangles, estimate, heights)
    val curves = listOf(curve("f(x)", f, xMin, xMax))
    val markers = listOf(
      PlotMarker(a, f(a), "a = ${fmt(a)}"),
      PlotMarker(b, f(b), "b = ${fmt(b)}"),
    )
    val title = "∫ ${poly} dx from ${fmt(a)} to ${fmt(b)} ≈ ${fmt(estimate)}"
    return spec(title, curves, markers, region, xMin, xMax)
  }
  // --------------------------------------------------------------- helpers
  private fun fmt(value: Double): String = ProblemBank.fmt(value)
  /** Assemble a [PlotSpec], deriving padded y bounds from the plotted data. */
  private fun spec(
    title: String,
    curves: List<PlotCurve>,
    markers: List<PlotMarker>,
    region: PlotRegion?,
    xMin: Double,
    xMax: Double,
  ): PlotSpec {
    val ys = curves.flatMap { c -> c.points.map { it.y } } + markers.map { it.y } + listOf(0.0)
    var lo = ys.min()
    var hi = ys.max()
    if (hi - lo < MIN_Y_SPAN) {
      val mid = (hi + lo) / 2
      lo = mid - MIN_Y_SPAN / 2
      hi = mid + MIN_Y_SPAN / 2
    }
    val pad = (hi - lo) * Y_PAD_FRACTION
    return PlotSpec(
      title = title,
      curves = curves,
      markers = markers,
      region = region,
      xMin = xMin,
      xMax = xMax,
      yMin = lo - pad,
      yMax = hi + pad,
    )
  }
}