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

class CrashWaveformTest {
  @Test
  fun `generates the requested number of samples`() {
    assertEquals(1000, CrashWaveform.generate(1000, 1L).size)
    assertEquals(0, CrashWaveform.generate(0, 1L).size)
  }

  @Test
  fun `is deterministic for a seed`() {
    val a = CrashWaveform.generate(500, 7L)
    val b = CrashWaveform.generate(500, 7L)
    assertTrue(a.contentEquals(b))
  }

  @Test
  fun `different seeds produce different audio`() {
    val a = CrashWaveform.generate(500, 1L)
    val b = CrashWaveform.generate(500, 2L)
    assertFalse(a.contentEquals(b))
  }

  @Test
  fun `has audible amplitude`() {
    val peak = CrashWaveform.generate(2000, 3L).maxOf { abs(it.toInt()) }
    assertTrue("peak was only $peak", peak > 1000)
  }

  @Test
  fun `does not clip`() {
    for (sample in CrashWaveform.generate(2000, 4L)) {
      assertTrue(abs(sample.toInt()) <= Short.MAX_VALUE)
    }
  }

  @Test
  fun `decays to near silence by the end`() {
    val samples = CrashWaveform.generate(CrashWaveform.SAMPLES, 5L)
    val headPeak = samples.take(2000).maxOf { abs(it.toInt()) }
    val tailPeak = samples.takeLast(2000).maxOf { abs(it.toInt()) }
    assertTrue("tail peak $tailPeak was not quieter than head peak $headPeak", tailPeak < headPeak / 4)
  }

  @Test
  fun `pcm is little-endian 16-bit`() {
    val pcm = CrashWaveform.pcm()
    val samples = CrashWaveform.generate(CrashWaveform.SAMPLES, 20261223L)
    assertEquals(CrashWaveform.SAMPLES * 2, pcm.size)
    assertEquals(samples[0].toInt() and 0xFF, pcm[0].toInt() and 0xFF)
    assertEquals((samples[0].toInt() ushr 8) and 0xFF, pcm[1].toInt() and 0xFF)
  }
}