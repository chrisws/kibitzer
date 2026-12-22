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
package com.kibitzer.game.tilt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
class TiltDifficultyTest {
  @Test
  fun `default is easy`() {
    assertEquals(TiltDifficulty.EASY, TiltDifficulty.DEFAULT)
  }
  @Test
  fun `level one uses the base size`() {
    assertEquals(9, TiltDifficulty.EASY.sizeFor(1))
    assertEquals(11, TiltDifficulty.MEDIUM.sizeFor(1))
    assertEquals(13, TiltDifficulty.HARD.sizeFor(1))
  }
  @Test
  fun `starting health shrinks as the difficulty rises`() {
    assertTrue(TiltDifficulty.EASY.startingHealth > TiltDifficulty.MEDIUM.startingHealth)
    assertTrue(TiltDifficulty.MEDIUM.startingHealth > TiltDifficulty.HARD.startingHealth)
    assertTrue(TiltDifficulty.HARD.startingHealth >= 1)
  }
  @Test
  fun `ghost count grows with the level`() {
    assertTrue(TiltDifficulty.EASY.ghostCountFor(1) >= 1)
    assertTrue(TiltDifficulty.HARD.ghostCountFor(1) >= TiltDifficulty.EASY.ghostCountFor(1))
    assertTrue(TiltDifficulty.HARD.ghostCountFor(9) > TiltDifficulty.HARD.ghostCountFor(1))
  }
  @Test
  fun `ghost count never exceeds the kinds available`() {
    for (difficulty in TiltDifficulty.entries) {
      for (level in 1..30) {
        val ghosts = difficulty.ghostCountFor(level)
        assertTrue("${difficulty.name} level $level", ghosts in 1..TiltGhostKind.entries.size)
      }
    }
  }
  @Test
  fun `levels grow the maze`() {
    assertTrue(TiltDifficulty.EASY.sizeFor(2) > TiltDifficulty.EASY.sizeFor(1))
    assertTrue(TiltDifficulty.HARD.sizeFor(4) > TiltDifficulty.HARD.sizeFor(1))
  }
  @Test
  fun `sizes never exceed the maximum`() {
    for (difficulty in TiltDifficulty.entries) {
      for (level in 1..30) {
        assertTrue("${difficulty.name} level $level", difficulty.sizeFor(level) <= difficulty.maxSize)
      }
    }
  }
  @Test
  fun `sizes are always odd and at least three`() {
    for (difficulty in TiltDifficulty.entries) {
      for (level in 1..30) {
        val size = difficulty.sizeFor(level)
        assertTrue(size % 2 == 1)
        assertTrue(size >= 3)
      }
    }
  }
  @Test
  fun `levels below one use the base size`() {
    assertEquals(TiltDifficulty.EASY.baseSize, TiltDifficulty.EASY.sizeFor(0))
    assertEquals(TiltDifficulty.EASY.baseSize, TiltDifficulty.EASY.sizeFor(-5))
  }
  @Test
  fun `physics carries the difficulty friction`() {
    for (difficulty in TiltDifficulty.entries) {
      assertEquals(difficulty.friction, difficulty.physics().friction, 1e-9)
    }
  }
  @Test
  fun `fromName is case insensitive`() {
    assertEquals(TiltDifficulty.EASY, TiltDifficulty.fromName("easy"))
    assertEquals(TiltDifficulty.HARD, TiltDifficulty.fromName("HARD"))
  }
  @Test
  fun `fromName falls back to the default`() {
    assertEquals(TiltDifficulty.DEFAULT, TiltDifficulty.fromName(null))
    assertEquals(TiltDifficulty.DEFAULT, TiltDifficulty.fromName(""))
    assertEquals(TiltDifficulty.DEFAULT, TiltDifficulty.fromName("nope"))
  }
  @Test
  fun `every difficulty is fully described`() {
    for (difficulty in TiltDifficulty.entries) {
      assertTrue(difficulty.displayName.isNotEmpty())
      assertTrue(difficulty.blurb.isNotEmpty())
      assertTrue(difficulty.totalLevels >= 1)
    }
  }
}