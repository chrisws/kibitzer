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
import java.util.Random
/** Where the game stands: rolling, between levels, or finished. */
enum class TiltStatus {
  PLAYING,
  LEVEL_COMPLETE,
  WON,
  ;
  /** True when the game loop should keep stepping physics. */
  val isPlaying: Boolean
    get() = this == PLAYING
}
/** Immutable view of a [TiltGame] for the UI to render. */
data class TiltSnapshot(
  val level: Int,
  val totalLevels: Int,
  val score: Int,
  val status: TiltStatus,
  val ball: TiltBall,
  val maze: TiltMaze,
  val goal: TiltCell,
  val coins: List<TiltCell>,
)
/** Supplies the maze for a level. Injected so tests can use a fixed board. */
fun interface TiltLevelSource {
  fun create(level: Int): TiltLevel
}
/** Builds levels from a seeded [Random] for the given [TiltDifficulty]. */
class TiltRandomLevelSource(
  private val difficulty: TiltDifficulty,
  seed: Long,
) : TiltLevelSource {
  private val random = Random(seed)
  override fun create(level: Int): TiltLevel = TiltLevel.create(difficulty, level, random)
}
/**
 * Tilt game state: roll a ball through a maze of [difficulty.totalLevels] levels.
 *
 * [update] advances the physics and resolves coins and the goal; [advance] moves
 * on after a level is cleared. Levels come from an injected [TiltLevelSource],
 * so a seeded source reproduces a game exactly in tests.
 */
class TiltGame(
  val difficulty: TiltDifficulty = TiltDifficulty.DEFAULT,
  seed: Long = DEFAULT_SEED,
  private val levelSource: TiltLevelSource = TiltRandomLevelSource(difficulty, seed),
) {
  private var level: TiltLevel = levelSource.create(1)
  private var ball: TiltBall = level.startBall()
  private var collected: MutableSet<TiltCell> = mutableSetOf()
  private var score: Int = 0
  private var status: TiltStatus = TiltStatus.PLAYING
  val currentLevel: Int
    get() = level.level
  val currentScore: Int
    get() = score
  val currentStatus: TiltStatus
    get() = status
  /** Step physics by [dt] seconds under the given tilt, then resolve tiles. */
  fun update(
    tilt: TiltVector,
    dt: Double,
  ) {
    if (!status.isPlaying) {
      return
    }
    ball = TiltPhysics.step(ball, tilt, dt, level.maze, difficulty.physics())
    collectCoins()
    if (TiltPhysics.isInTile(ball, level.goal)) {
      finishLevel()
    }
  }
  /** Move to the next level. Ignored unless the current one was cleared. */
  fun advance() {
    if (status != TiltStatus.LEVEL_COMPLETE) {
      return
    }
    level = levelSource.create(level.level + 1)
    ball = level.startBall()
    collected = mutableSetOf()
    status = TiltStatus.PLAYING
  }
  /** Restart from level 1 with a fresh maze and a zeroed score. */
  fun reset() {
    level = levelSource.create(1)
    ball = level.startBall()
    collected = mutableSetOf()
    score = 0
    status = TiltStatus.PLAYING
  }
  fun snapshot(): TiltSnapshot = TiltSnapshot(
    level = level.level,
    totalLevels = difficulty.totalLevels,
    score = score,
    status = status,
    ball = ball,
    maze = level.maze,
    goal = level.goal,
    coins = level.coins.filter { it !in collected },
  )
  private fun collectCoins() {
    val hit = level.coins.firstOrNull { it !in collected && TiltPhysics.isInTile(ball, it) }
    if (hit != null) {
      collected.add(hit)
      score += COIN_VALUE
    }
  }
  private fun finishLevel() {
    status = if (level.level >= difficulty.totalLevels) {
      TiltStatus.WON
    } else {
      TiltStatus.LEVEL_COMPLETE
    }
  }
  companion object {
    /** Points awarded per coin. */
    const val COIN_VALUE = 10
    /** Fixed seed so tests are deterministic; the UI passes its own. */
    const val DEFAULT_SEED = 1L
  }
}