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
/** One sampled point on a plotted curve. */
data class PlotPoint(
  val x: Double,
  val y: Double,
)
/** A labelled curve to draw on the plot canvas. */
data class PlotCurve(
  val label: String,
  val points: List<PlotPoint>,
)
/** A highlighted point, e.g. the limit target or the evaluation point. */
data class PlotMarker(
  val x: Double,
  val y: Double,
  val label: String,
)
/**
 * A shaded region under a curve, estimated with a [Riemann] sum. The canvas
 * draws one rectangle per subinterval using [heights] (one entry per
 * rectangle, matching [sample]).
 */
data class PlotRegion(
  val from: Double,
  val to: Double,
  val sample: Riemann.Sample,
  val rectangles: Int,
  val estimate: Double,
  val heights: List<Double>,
) {
  init {
    require(heights.size == rectangles) { "heights must match the rectangle count" }
  }
}
/**
 * Everything the plot canvas needs to draw one problem: the curves, the
 * markers, an optional shaded region, and the axis bounds to use.
 *
 * Pure data — built by [PlotBuilder] and rendered by the Compose canvas in
 * `ui/calc/PlotCanvas.kt`.
 */
data class PlotSpec(
  val title: String,
  val curves: List<PlotCurve>,
  val markers: List<PlotMarker>,
  val region: PlotRegion?,
  val xMin: Double,
  val xMax: Double,
  val yMin: Double,
  val yMax: Double,
) {
  init {
    require(curves.isNotEmpty()) { "a plot needs at least one curve" }
    require(xMax > xMin) { "xMax must be greater than xMin" }
    require(yMax > yMin) { "yMax must be greater than yMin" }
  }
}