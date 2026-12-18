/*
 * This file is part of kibitzer
 *
 * Copyright (C) 2026 Chris Warren-Smith. All rights reserved.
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
package com.kibitzer.ui.calc
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.kibitzer.game.calc.PlotSpec
import kotlin.math.max
import kotlin.math.min
/**
 * Renders a [PlotSpec] produced by `PlotBuilder`: the curves as polylines,
 * markers as dots (labels shown as a caption below), and an optional shaded
 * [com.kibitzer.game.calc.PlotRegion] drawn as one rectangle per subinterval.
 *
 * Colours are resolved in the composable scope and passed into the plain
 * [DrawScope] drawing helpers, which stay free of @Composable calls.
 */
@Composable
fun PlotCanvas(
  spec: PlotSpec,
  modifier: Modifier = Modifier,
) {
  val axisColor = MaterialTheme.colorScheme.onSurfaceVariant
  val curveColor = MaterialTheme.colorScheme.primary
  val curve2Color = MaterialTheme.colorScheme.tertiary
  val regionColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
  val markerColor = MaterialTheme.colorScheme.error
  val labelColor = MaterialTheme.colorScheme.secondary
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Text(
      text = spec.title,
      style = MaterialTheme.typography.titleSmall,
      color = axisColor,
    )
    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(220.dp),
    ) {
      drawRegion(spec, regionColor)
      drawAxes(spec, axisColor)
      drawCurves(spec, curveColor, curve2Color)
      drawMarkers(spec, markerColor)
    }
    if (spec.markers.isNotEmpty()) {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        spec.markers.forEach { marker ->
          Text(
            text = "• ${marker.label}",
            style = MaterialTheme.typography.bodySmall,
            color = labelColor,
          )
        }
      }
    }
  }
}
// ------------------------------------------------------------- coordinates
private fun DrawScope.px(spec: PlotSpec, x: Double): Float =
  ((x - spec.xMin) / (spec.xMax - spec.xMin) * size.width).toFloat()
private fun DrawScope.py(spec: PlotSpec, y: Double): Float =
  (size.height - (y - spec.yMin) / (spec.yMax - spec.yMin) * size.height).toFloat()
// ------------------------------------------------------------------- layers
private fun DrawScope.drawRegion(spec: PlotSpec, color: Color) {
  val region = spec.region ?: return
  val width = (region.to - region.from) / region.rectangles
  val baseline = py(spec, 0.0)
  region.heights.forEachIndexed { i, height ->
    val x0 = region.from + i * width
    val x1 = x0 + width
    val top = py(spec, height)
    val left = px(spec, x0)
    val right = px(spec, x1)
    val rectTop = min(baseline, top)
    val rectBottom = max(baseline, top)
    drawRect(
      color = color,
      topLeft = Offset(left, rectTop),
      size = Size(right - left, rectBottom - rectTop),
    )
  }
}
private fun DrawScope.drawAxes(spec: PlotSpec, color: Color) {
  if (spec.yMin <= 0.0 && 0.0 <= spec.yMax) {
    drawLine(
      color,
      Offset(px(spec, spec.xMin), py(spec, 0.0)),
      Offset(px(spec, spec.xMax), py(spec, 0.0)),
    )
  }
  if (spec.xMin <= 0.0 && 0.0 <= spec.xMax) {
    drawLine(
      color,
      Offset(px(spec, 0.0), py(spec, spec.yMin)),
      Offset(px(spec, 0.0), py(spec, spec.yMax)),
    )
  }
}
private fun DrawScope.drawCurves(spec: PlotSpec, first: Color, second: Color) {
  spec.curves.forEachIndexed { index, curve ->
    val color = if (index == 0) first else second
    val path = Path()
    curve.points.forEachIndexed { i, point ->
      val x = px(spec, point.x)
      val y = py(spec, point.y)
      if (i == 0) {
        path.moveTo(x, y)
      } else {
        path.lineTo(x, y)
      }
    }
    drawPath(path, color)
  }
}
private fun DrawScope.drawMarkers(spec: PlotSpec, color: Color) {
  val radius = 6.dp.toPx()
  spec.markers.forEach { marker ->
    drawCircle(color, radius = radius, center = Offset(px(spec, marker.x), py(spec, marker.y)))
  }
}