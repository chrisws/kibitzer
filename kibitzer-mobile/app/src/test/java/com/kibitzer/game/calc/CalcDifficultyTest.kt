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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
class CalcDifficultyTest {
  @Test
  fun `default is easy`() {
    assertEquals(CalcDifficulty.EASY, CalcDifficulty.DEFAULT)
  }
  @Test
  fun `easy reproduces the historical behaviour`() {
    val easy = CalcDifficulty.EASY
    assertEquals(1, easy.pointMultiplier)
    assertEquals(1, easy.coefficientScale)
    assertFalse(easy.extraGenerators)
  }
  @Test
  fun `higher levels scale points coefficients and unlock generators`() {
    assertEquals(2, CalcDifficulty.MEDIUM.pointMultiplier)
    assertEquals(2, CalcDifficulty.MEDIUM.coefficientScale)
    assertTrue(CalcDifficulty.MEDIUM.extraGenerators)
    assertEquals(3, CalcDifficulty.HARD.pointMultiplier)
    assertEquals(3, CalcDifficulty.HARD.coefficientScale)
    assertTrue(CalcDifficulty.HARD.extraGenerators)
  }
  @Test
  fun `scaling increases monotonically with level`() {
    val levels = CalcDifficulty.entries
    for (i in 1 until levels.size) {
      assertTrue(levels[i].pointMultiplier > levels[i - 1].pointMultiplier)
      assertTrue(levels[i].coefficientScale >= levels[i - 1].coefficientScale)
    }
  }
  @Test
  fun `fromName resolves case insensitively`() {
    assertEquals(CalcDifficulty.HARD, CalcDifficulty.fromName("HARD"))
    assertEquals(CalcDifficulty.HARD, CalcDifficulty.fromName("hard"))
    assertEquals(CalcDifficulty.MEDIUM, CalcDifficulty.fromName("Medium"))
  }
  @Test
  fun `fromName falls back to default for unknown or null`() {
    assertEquals(CalcDifficulty.DEFAULT, CalcDifficulty.fromName(null))
    assertEquals(CalcDifficulty.DEFAULT, CalcDifficulty.fromName("bogus"))
  }
  @Test
  fun `every level has a display name and blurb`() {
    for (level in CalcDifficulty.entries) {
      assertTrue(level.displayName.isNotEmpty())
      assertTrue(level.blurb.isNotEmpty())
    }
  }
}