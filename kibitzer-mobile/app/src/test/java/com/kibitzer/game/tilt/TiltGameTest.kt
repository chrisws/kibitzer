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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
class TiltGameTest {
  /**
   * 7x3 board, one open corridor along row 1, start (1, 1), goal (5, 1).
   *
   * Pickups and ghosts default to none so each test opts into what it needs.
   */
  private fun corridor(
    level: Int,
    coins: List<TiltCell> = listOf(TiltCell(3, 1)),
    items: List<TiltCell> = emptyList(),
    gems: List<TiltCell> = emptyList(),
    food: List<TiltCell> = emptyList(),
    ghosts: List<TiltGhostSpawn> = emptyList(),
  ): TiltLevel {
    val columns = 7
    val rows = 3
    val tiles = BooleanArray(columns * rows) { true }
    for (column in 0 until columns) {
      tiles[rows / 2 * columns + column] = false
    }
    val maze = TiltMaze(columns, rows, tiles)
    return TiltLevel(
      level,
      maze,
      TiltCell(1, 1),
      TiltCell(5, 1),
      coins,
      items,
      gems,
      food,
      ghosts,
    )
  }
  private fun fixedSource(): TiltLevelSource = TiltLevelSource { corridor(it) }
  /** Roll right until a level is cleared; false if the goal was never reached. */
  private fun rollUntilCleared(game: TiltGame, maxSteps: Int = 500): Boolean {
    val before = game.levelsCleared
    var steps = 0
    while (game.levelsCleared == before && steps < maxSteps) {
      game.update(TiltVector(1.0, 0.0), TiltPhysics.MAX_STEP)
      steps++
    }
    return game.levelsCleared > before
  }
  /** Roll right until the run ends; false if it never ended. */
  private fun rollUntilOver(game: TiltGame, maxSteps: Int = 20000): Boolean {
    var steps = 0
    while (game.currentStatus.isPlaying && steps < maxSteps) {
      game.update(TiltVector(1.0, 0.0), TiltPhysics.MAX_STEP)
      steps++
    }
    return !game.currentStatus.isPlaying
  }
  /** Hold the phone level for [steps] frames. */
  private fun idle(game: TiltGame, steps: Int) {
    repeat(steps) { game.update(TiltVector.ZERO, TiltPhysics.MAX_STEP) }
  }
  /** Roll right until the ball sits in [cell]; false if it never got there. */
  private fun rollTo(game: TiltGame, cell: TiltCell, maxSteps: Int = 500): Boolean {
    var steps = 0
    while (!TiltPhysics.isInTile(game.snapshot().ball, cell) && steps < maxSteps) {
      game.update(TiltVector(1.0, 0.0), TiltPhysics.MAX_STEP)
      steps++
    }
    return TiltPhysics.isInTile(game.snapshot().ball, cell)
  }
  /**
   * Hold the phone level until a wandering ghost costs health.
   *
   * Ghosts patrol rather than sit still, so a hit takes a while to land.
   */
  private fun idleUntilHurt(game: TiltGame, maxSteps: Int = 4000): Boolean {
    val before = game.currentHealth
    var steps = 0
    while (game.currentHealth == before && steps < maxSteps) {
      game.update(TiltVector.ZERO, TiltPhysics.MAX_STEP)
      steps++
    }
    return game.currentHealth < before
  }
  @Test
  fun `a new game starts on level one with full health`() {
    val game = TiltGame(TiltDifficulty.EASY, 1L, fixedSource())
    assertEquals(1, game.currentLevel)
    assertEquals(0, game.currentScore)
    assertEquals(TiltDifficulty.EASY.startingHealth, game.currentHealth)
    assertEquals(TiltStatus.PLAYING, game.currentStatus)
  }
  @Test
  fun `snapshot reports the difficulty level count`() {
    val game = TiltGame(TiltDifficulty.HARD, 1L, fixedSource())
    assertEquals(TiltDifficulty.HARD.totalLevels, game.snapshot().totalLevels)
    assertEquals(TiltDifficulty.HARD.startingHealth, game.snapshot().maxHealth)
  }
  @Test
  fun `rolling right collects the coin and reaches the goal`() {
    val game = TiltGame(TiltDifficulty.EASY, 1L, fixedSource())
    assertTrue(rollUntilCleared(game))
    assertEquals(TiltGame.COIN_VALUE + TiltGame.LEVEL_BONUS, game.currentScore)
  }
  @Test
  fun `clearing a level keeps the game playing and loads the next one`() {
    val game = TiltGame(TiltDifficulty.EASY, 1L, fixedSource())
    assertTrue(rollUntilCleared(game))
    assertEquals(TiltStatus.PLAYING, game.currentStatus)
    assertEquals(2, game.currentLevel)
    assertEquals(1, game.levelsCleared)
  }
  @Test
  fun `clearing a level reports a status message`() {
    val game = TiltGame(TiltDifficulty.EASY, 1L, fixedSource())
    rollUntilCleared(game)
    assertNotNull(game.snapshot().message)
  }
  @Test
  fun `the status message fades once its time is up`() {
    val game = TiltGame(TiltDifficulty.EASY, 1L, fixedSource())
    rollUntilCleared(game)
    assertNotNull(game.snapshot().message)
    idle(game, 100)
    assertNull(game.snapshot().message)
  }
  @Test
  fun `coins leave the snapshot once collected`() {
    val game = TiltGame(TiltDifficulty.EASY, 1L, fixedSource())
    assertEquals(1, game.snapshot().coins.size)
    assertTrue(rollTo(game, TiltCell(3, 1)))
    assertEquals(0, game.snapshot().coins.size)
    assertEquals(TiltGame.COIN_VALUE, game.currentScore)
  }
  @Test
  fun `clearing the last level wins`() {
    val game = TiltGame(TiltDifficulty.EASY, 1L, fixedSource())
    assertTrue(rollUntilOver(game))
    assertEquals(TiltStatus.WON, game.currentStatus)
    assertEquals(TiltDifficulty.EASY.totalLevels, game.levelsCleared)
  }
  @Test
  fun `update is ignored once the run is over`() {
    val game = TiltGame(TiltDifficulty.EASY, 1L, fixedSource())
    rollUntilOver(game)
    val before = game.snapshot()
    game.update(TiltVector(1.0, 0.0), TiltPhysics.MAX_STEP)
    assertEquals(before.ball, game.snapshot().ball)
  }
  @Test
  fun `reset returns to level one with a zero score and full health`() {
    val game = TiltGame(TiltDifficulty.EASY, 1L, fixedSource())
    rollUntilOver(game)
    game.reset()
    assertEquals(1, game.currentLevel)
    assertEquals(0, game.currentScore)
    assertEquals(TiltDifficulty.EASY.startingHealth, game.currentHealth)
    assertEquals(TiltStatus.PLAYING, game.currentStatus)
    assertEquals(0, game.levelsCleared)
    assertEquals(1, game.snapshot().coins.size)
  }
  @Test
  fun `a potion scores points and reports a status`() {
    val game = TiltGame(
      TiltDifficulty.EASY,
      1L,
      TiltLevelSource { corridor(it, coins = emptyList(), items = listOf(TiltCell(3, 1))) },
    )
    rollUntilCleared(game, 60)
    assertTrue(game.currentScore >= TiltGame.ITEM_VALUE)
    assertNotNull(game.snapshot().message)
  }
  @Test
  fun `a ghost parked on the start tile costs health`() {
    val game = TiltGame(
      TiltDifficulty.EASY,
      1L,
      TiltLevelSource {
        corridor(it, ghosts = listOf(TiltGhostSpawn(TiltGhostKind.BLINKY, TiltCell(1, 1))))
      },
    )
    assertTrue(idleUntilHurt(game))
    assertEquals(TiltDifficulty.EASY.startingHealth - 1, game.currentHealth)
    assertEquals(TiltStatus.PLAYING, game.currentStatus)
    assertEquals(1, game.currentLevel)
  }
  @Test
  fun `a potion restores health lost to a ghost`() {
    val game = TiltGame(
      TiltDifficulty.EASY,
      1L,
      TiltLevelSource {
        corridor(
          it,
          coins = emptyList(),
          items = listOf(TiltCell(3, 1)),
          ghosts = listOf(TiltGhostSpawn(TiltGhostKind.BLINKY, TiltCell(1, 1))),
        )
      },
    )
    assertTrue(idleUntilHurt(game))
    assertEquals(TiltDifficulty.EASY.startingHealth - 1, game.currentHealth)
    assertTrue(rollUntilCleared(game, 60))
    assertEquals(TiltDifficulty.EASY.startingHealth, game.currentHealth)
  }
  @Test
  fun `losing all health ends the run`() {
    val game = TiltGame(
      TiltDifficulty.EASY,
      1L,
      TiltLevelSource {
        corridor(it, ghosts = listOf(TiltGhostSpawn(TiltGhostKind.BLINKY, TiltCell(1, 1))))
      },
    )
    idle(game, 2000)
    assertEquals(TiltStatus.GAME_OVER, game.currentStatus)
    assertEquals(0, game.currentHealth)
  }
  @Test
  fun `a generated game starts on an open tile`() {
    val game = TiltGame(TiltDifficulty.MEDIUM, 7L)
    val snapshot = game.snapshot()
    assertTrue(snapshot.maze.inBounds(1, 1))
    assertEquals(TiltStatus.PLAYING, snapshot.status)
    assertEquals(1, snapshot.level)
    assertFalse(snapshot.ghosts.isEmpty())
  }
  @Test
  fun `a gem boosts the ball and emits an event`() {
    val events = mutableListOf<TiltEvent>()
    val game = TiltGame(
      TiltDifficulty.EASY,
      1L,
      TiltLevelSource { corridor(it, coins = emptyList(), gems = listOf(TiltCell(3, 1))) },
      onEvent = { events.add(it) },
    )
    assertTrue(rollTo(game, TiltCell(3, 1)))
    assertTrue(TiltEvent.GEM in events)
    assertTrue(game.snapshot().boostSeconds > 0.0)
    assertEquals(TiltGame.GEM_VALUE, game.currentScore)
    assertEquals(0, game.snapshot().gems.size)
  }
  @Test
  fun `food slows the ball and emits an event`() {
    val events = mutableListOf<TiltEvent>()
    val game = TiltGame(
      TiltDifficulty.EASY,
      1L,
      TiltLevelSource { corridor(it, coins = emptyList(), food = listOf(TiltCell(3, 1))) },
      onEvent = { events.add(it) },
    )
    assertTrue(rollTo(game, TiltCell(3, 1)))
    assertTrue(TiltEvent.FOOD in events)
    assertTrue(game.snapshot().slowSeconds > 0.0)
    assertEquals(TiltGame.FOOD_VALUE, game.currentScore)
    assertEquals(0, game.snapshot().food.size)
  }
  @Test
  fun `a gem cancels sluggishness`() {
    val game = TiltGame(
      TiltDifficulty.EASY,
      1L,
      TiltLevelSource {
        corridor(
          it,
          coins = emptyList(),
          food = listOf(TiltCell(3, 1)),
          gems = listOf(TiltCell(4, 1)),
        )
      },
    )
    assertTrue(rollTo(game, TiltCell(3, 1)))
    assertTrue(game.snapshot().slowSeconds > 0.0)
    assertTrue(rollTo(game, TiltCell(4, 1)))
    val snapshot = game.snapshot()
    assertEquals(0.0, snapshot.slowSeconds, 1e-9)
    assertTrue(snapshot.boostSeconds > 0.0)
  }
  @Test
  fun `the boost expires after its duration`() {
    val game = TiltGame(
      TiltDifficulty.EASY,
      1L,
      TiltLevelSource { corridor(it, coins = emptyList(), gems = listOf(TiltCell(3, 1))) },
    )
    assertTrue(rollTo(game, TiltCell(3, 1)))
    assertTrue(game.snapshot().boostSeconds > 0.0)
    idle(game, 200)
    assertEquals(0.0, game.snapshot().boostSeconds, 1e-9)
  }
  @Test
  fun `reset clears any active power-up`() {
    val game = TiltGame(
      TiltDifficulty.EASY,
      1L,
      TiltLevelSource { corridor(it, coins = emptyList(), gems = listOf(TiltCell(3, 1))) },
    )
    assertTrue(rollTo(game, TiltCell(3, 1)))
    game.reset()
    assertEquals(0.0, game.snapshot().boostSeconds, 1e-9)
    assertEquals(0.0, game.snapshot().slowSeconds, 1e-9)
  }
}