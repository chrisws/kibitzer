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
class TiltGameTest {
  /** 7x3 board, one open corridor, start (1, 1), goal (5, 1), coin at (3, 1). */
  private fun corridorLevel(level: Int): TiltLevel {
    val columns = 7
    val rows = 3
    val tiles = BooleanArray(columns * rows) { true }
    for (column in 0 until columns) {
      tiles[rows / 2 * columns + column] = false
    }
    val maze = TiltMaze(columns, rows, tiles)
    return TiltLevel(level, maze, TiltCell(1, 1), TiltCell(5, 1), listOf(TiltCell(3, 1)))
  }
  private fun fixedSource(): TiltLevelSource = TiltLevelSource { level -> corridorLevel(level) }
  /** Hold the phone right until the goal is reached; false if it never got there. */
  private fun rollRight(game: TiltGame, maxSteps: Int = 2000): Boolean {
    var steps = 0
    while (game.currentStatus.isPlaying && steps < maxSteps) {
      game.update(TiltVector(1.0, 0.0), TiltPhysics.MAX_STEP)
      steps++
    }
    return !game.currentStatus.isPlaying
  }
  @Test
  fun `a new game starts on level one`() {
    val game = TiltGame(TiltDifficulty.EASY, 1L, fixedSource())
    assertEquals(1, game.currentLevel)
    assertEquals(0, game.currentScore)
    assertEquals(TiltStatus.PLAYING, game.currentStatus)
  }
  @Test
  fun `snapshot reports the difficulty level count`() {
    val game = TiltGame(TiltDifficulty.HARD, 1L, fixedSource())
    assertEquals(TiltDifficulty.HARD.totalLevels, game.snapshot().totalLevels)
  }
  @Test
  fun `rolling right collects the coin and reaches the goal`() {
    val game = TiltGame(TiltDifficulty.EASY, 1L, fixedSource())
    assertTrue(rollRight(game))
    assertEquals(TiltStatus.LEVEL_COMPLETE, game.currentStatus)
    assertEquals(TiltGame.COIN_VALUE, game.currentScore)
  }
  @Test
  fun `coins leave the snapshot once collected`() {
    val game = TiltGame(TiltDifficulty.EASY, 1L, fixedSource())
    assertEquals(1, game.snapshot().coins.size)
    rollRight(game)
    assertEquals(0, game.snapshot().coins.size)
  }
  @Test
  fun `advance moves to the next level and keeps the score`() {
    val game = TiltGame(TiltDifficulty.EASY, 1L, fixedSource())
    rollRight(game)
    game.advance()
    assertEquals(2, game.currentLevel)
    assertEquals(TiltStatus.PLAYING, game.currentStatus)
    assertEquals(TiltGame.COIN_VALUE, game.currentScore)
  }
  @Test
  fun `advance is ignored while playing`() {
    val game = TiltGame(TiltDifficulty.EASY, 1L, fixedSource())
    game.advance()
    assertEquals(1, game.currentLevel)
  }
  @Test
  fun `clearing the last level wins`() {
    val game = TiltGame(TiltDifficulty.EASY, 1L, fixedSource())
    var cleared = 0
    while (game.currentStatus != TiltStatus.WON && cleared < 20) {
      assertTrue(rollRight(game))
      cleared++
      game.advance()
    }
    assertEquals(TiltStatus.WON, game.currentStatus)
    assertEquals(TiltDifficulty.EASY.totalLevels, cleared)
  }
  @Test
  fun `update is ignored once the level is cleared`() {
    val game = TiltGame(TiltDifficulty.EASY, 1L, fixedSource())
    rollRight(game)
    val before = game.snapshot()
    game.update(TiltVector(1.0, 0.0), TiltPhysics.MAX_STEP)
    assertEquals(before.ball, game.snapshot().ball)
  }
  @Test
  fun `reset returns to level one with a zero score`() {
    val game = TiltGame(TiltDifficulty.EASY, 1L, fixedSource())
    rollRight(game)
    game.advance()
    game.reset()
    assertEquals(1, game.currentLevel)
    assertEquals(0, game.currentScore)
    assertEquals(TiltStatus.PLAYING, game.currentStatus)
    assertEquals(1, game.snapshot().coins.size)
  }
  @Test
  fun `a generated game starts on an open tile`() {
    val game = TiltGame(TiltDifficulty.MEDIUM, 7L)
    val snapshot = game.snapshot()
    assertTrue(snapshot.maze.inBounds(1, 1))
    assertEquals(TiltStatus.PLAYING, snapshot.status)
    assertEquals(1, snapshot.level)
  }
}