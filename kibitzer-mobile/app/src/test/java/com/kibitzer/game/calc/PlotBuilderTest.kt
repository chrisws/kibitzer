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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
class PlotBuilderTest {
  private val poly = Polynomial(listOf(1.0, 0.0, 1.0)) // x^2 + 1
  @Test
  fun `sample returns the requested number of points`() {
    val points = PlotBuilder.sample({ it * it }, 0.0, 2.0, samples = 5)
    assertEquals(5, points.size)
    assertEquals(0.0, points.first().x, 1e-9)
    assertEquals(2.0, points.last().x, 1e-9)
  }
  @Test
  fun `sample evaluates the function at each point`() {
    val points = PlotBuilder.sample({ it * 2 }, 0.0, 1.0, samples = 3)
    assertEquals(0.0, points[0].y, 1e-9)
    assertEquals(1.0, points[1].y, 1e-9)
    assertEquals(2.0, points[2].y, 1e-9)
  }
  @Test
  fun `functionPlot has one curve and no region`() {
    val spec = PlotBuilder.functionPlot("f", poly, -2.0, 2.0)
    assertEquals(1, spec.curves.size)
    assertNull(spec.region)
    assertTrue(spec.xMin < spec.xMax)
    assertTrue(spec.yMin < spec.yMax)
  }
  @Test
  fun `limitPlot marks the target point`() {
    val spec = PlotBuilder.limitPlot(poly, 1.0)
    assertEquals(1, spec.markers.size)
    assertEquals(1.0, spec.markers[0].x, 1e-9)
    assertEquals(poly.evaluate(1.0), spec.markers[0].y, 1e-9)
    assertNull(spec.region)
  }
  @Test
  fun `derivativePlot draws the function and its derivative`() {
    val spec = PlotBuilder.derivativePlot(poly, 1.0)
    assertEquals(2, spec.curves.size)
    assertEquals("f(x)", spec.curves[0].label)
    assertEquals("f'(x)", spec.curves[1].label)
    val slope = spec.markers[0].y
    assertEquals(poly.derivative().evaluate(1.0), slope, 1e-9)
  }
  @Test
  fun `integralPlot shades a region with one height per rectangle`() {
    val spec = PlotBuilder.integralPlot(poly, 0.0, 2.0, rectangles = 4)
    val region = spec.region
    assertNotNull(region)
    region!!
    assertEquals(4, region.rectangles)
    assertEquals(4, region.heights.size)
    assertEquals(Riemann.Sample.MIDPOINT, region.sample)
    assertEquals(0.0, region.from, 1e-9)
    assertEquals(2.0, region.to, 1e-9)
  }
  @Test
  fun `integralPlot estimate matches the Riemann sum`() {
    val spec = PlotBuilder.integralPlot(poly, 0.0, 2.0, rectangles = 6)
    val region = spec.region!!
    val expected = Riemann.sum({ poly.evaluate(it) }, 0.0, 2.0, 6, Riemann.Sample.MIDPOINT)
    assertEquals(expected, region.estimate, 1e-9)
  }
  @Test
  fun `integralPlot heights match the sample strategy`() {
    val spec = PlotBuilder.integralPlot(poly, 0.0, 2.0, rectangles = 2)
    val region = spec.region!!
    val heights = region.heights
    val mid0 = poly.evaluate(0.5)
    val mid1 = poly.evaluate(1.5)
    assertEquals(mid0, heights[0], 1e-9)
    assertEquals(mid1, heights[1], 1e-9)
    val width = (region.to - region.from) / region.rectangles
    assertEquals(1.0, width, 1e-9)
  }
}