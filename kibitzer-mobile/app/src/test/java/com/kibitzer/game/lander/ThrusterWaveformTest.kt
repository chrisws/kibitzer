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

package com.kibitzer.game.lander

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ThrusterWaveformTest {
  @Test
  fun `generates the requested number of samples`() {
    assertEquals(1000, ThrusterWaveform.generate(1000, 1L).size)
    assertEquals(0, ThrusterWaveform.generate(0, 1L).size)
  }

  @Test
  fun `is deterministic for a seed`() {
    val a = ThrusterWaveform.generate(500, 7L)
    val b = ThrusterWaveform.generate(500, 7L)
    assertTrue(a.contentEquals(b))
  }

  @Test
  fun `different seeds produce different audio`() {
    val a = ThrusterWaveform.generate(500, 1L)
    val b = ThrusterWaveform.generate(500, 2L)
    assertFalse(a.contentEquals(b))
  }

  @Test
  fun `has audible amplitude`() {
    val peak = ThrusterWaveform.generate(2000, 3L).maxOf { abs(it.toInt()) }
    assertTrue("peak was only $peak", peak > 1000)
  }

  @Test
  fun `does not clip`() {
    for (sample in ThrusterWaveform.generate(2000, 4L)) {
      assertTrue(abs(sample.toInt()) <= Short.MAX_VALUE)
    }
  }

  @Test
  fun `loop seam is continuous`() {
    val samples = ThrusterWaveform.generate(2000, 5L)
    val seam = abs(samples[0].toInt() - samples[samples.size - 1].toInt())
    var maxStep = 0
    for (i in 1 until samples.size) {
      maxStep = maxOf(maxStep, abs(samples[i].toInt() - samples[i - 1].toInt()))
    }
    assertTrue("seam step $seam exceeded the largest internal step $maxStep", seam <= maxStep)
  }

  @Test
  fun `pcm is little-endian 16-bit`() {
    val pcm = ThrusterWaveform.pcm()
    val samples = ThrusterWaveform.generate(ThrusterWaveform.LOOP_SAMPLES, 20261223L)
    assertEquals(ThrusterWaveform.LOOP_SAMPLES * 2, pcm.size)
    assertEquals(samples[0].toInt() and 0xFF, pcm[0].toInt() and 0xFF)
    assertEquals((samples[0].toInt() ushr 8) and 0xFF, pcm[1].toInt() and 0xFF)
  }
}