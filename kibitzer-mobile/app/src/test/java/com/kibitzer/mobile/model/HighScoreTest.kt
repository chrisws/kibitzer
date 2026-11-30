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

package com.kibitzer.mobile.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HighScoreTest {
  @Test
  fun `HighScore stores all fields`() {
    val score =
      HighScore(
        game = "PRESIDENT",
        player = "Alice",
        score = 5,
        numPlayers = 4,
        won = true,
        timestamp = 1700000000000L,
      )
    assertEquals("PRESIDENT", score.game)
    assertEquals("Alice", score.player)
    assertEquals(5, score.score)
    assertEquals(4, score.numPlayers)
    assertTrue(score.won)
    assertEquals(1700000000000L, score.timestamp)
  }

  @Test
  fun `MAX_SCORES is 10`() {
    assertEquals(10, HighScore.MAX_SCORES)
  }

  // --- manageScores ---

  @Test
  fun `manageScores adds to empty list`() {
    val score = HighScore("FREE", "Bob", 3, 2, true, 1L)
    val result = HighScoreManager.manageScores(emptyList(), score)
    assertEquals(1, result.size)
    assertEquals(score, result[0])
  }

  @Test
  fun `manageScores sorts by score descending`() {
    val s1 = HighScore("FREE", "A", 1, 2, false, 1L)
    val s2 = HighScore("FREE", "B", 5, 2, true, 2L)
    val s3 = HighScore("FREE", "C", 3, 2, false, 3L)
    val result = HighScoreManager.manageScores(listOf(s1, s2), s3)
    assertEquals(listOf(s2, s3, s1), result)
  }

  @Test
  fun `manageScores trims to MAX_SCORES`() {
    val existing = (1..10).map { HighScore("FREE", "P$it", it, 2, false, it.toLong()) }
    val newScore = HighScore("FREE", "New", 7, 2, true, 11L)
    val result = HighScoreManager.manageScores(existing, newScore)
    assertEquals(HighScore.MAX_SCORES, result.size)
    // The lowest score (1) should be dropped
    assertTrue(result.none { it.score == 1 })
  }

  @Test
  fun `manageScores keeps top scores when new score is low`() {
    val existing = (5..14).map { HighScore("FREE", "P$it", it, 2, false, it.toLong()) }
    val newScore = HighScore("FREE", "Low", 1, 2, false, 15L)
    val result = HighScoreManager.manageScores(existing, newScore)
    assertEquals(HighScore.MAX_SCORES, result.size)
    // The new low score should not be in the list
    assertTrue(result.none { it.player == "Low" })
  }

  @Test
  fun `manageScores handles equal scores`() {
    val s1 = HighScore("FREE", "A", 5, 2, true, 1L)
    val s2 = HighScore("FREE", "B", 5, 2, false, 2L)
    val result = HighScoreManager.manageScores(listOf(s1), s2)
    assertEquals(2, result.size)
    assertEquals(5, result[0].score)
    assertEquals(5, result[1].score)
  }

  @Test
  fun `manageScores with zero score`() {
    val score = HighScore("OLD_MAID", "Loser", 0, 3, false, 1L)
    val result = HighScoreManager.manageScores(emptyList(), score)
    assertEquals(1, result.size)
    assertEquals(0, result[0].score)
    assertFalse(result[0].won)
  }
}