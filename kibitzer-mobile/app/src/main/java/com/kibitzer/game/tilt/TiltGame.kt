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
/**
 * Where the game stands.
 *
 * Clearing a level is not a state of its own: the next level loads immediately
 * and the completion is reported through [TiltSnapshot.message], so the ball
 * never stops rolling between levels. Only winning or running out of health
 * ends the run.
 */
enum class TiltStatus {
  PLAYING,
  WON,
  GAME_OVER,
  ;
  /** True when the game loop should keep stepping physics. */
  val isPlaying: Boolean
    get() = this == PLAYING
}
/**
 * Discrete happenings on the board, emitted to the UI so it can play a sound
 * effect. Keeping this as a callback leaves [TiltGame] free of Android types.
 */
enum class TiltEvent {
  COIN,
  POTION,
  GHOST_HIT,
  LEVEL_CLEARED,
  GAME_OVER,
  WON,
  ;
}
/** Immutable view of a [TiltGame] for the UI to render. */
data class TiltSnapshot(
  val level: Int,
  val totalLevels: Int,
  val score: Int,
  val status: TiltStatus,
  val health: Int,
  val maxHealth: Int,
  val ball: TiltBall,
  val maze: TiltMaze,
  val goal: TiltCell,
  val coins: List<TiltCell>,
  val items: List<TiltCell>,
  val ghosts: List<TiltGhost>,
  /** Transient status line, null once it has faded. */
  val message: String?,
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
 * Tilt game state: roll a ball through [difficulty.totalLevels] maze levels
 * while dodging ghosts and collecting coins and health items.
 *
 * [update] advances the physics and resolves everything on the board. Reaching
 * the goal loads the next level straight away and reports it as a status
 * message rather than pausing; a ghost contact costs one health and returns the
 * ball to the start with a short grace period. The run ends only on [WON] or
 * [GAME_OVER].
 *
 * Levels come from an injected [TiltLevelSource], so a seeded source reproduces
 * a game exactly in tests.
 */
class TiltGame(
  val difficulty: TiltDifficulty = TiltDifficulty.DEFAULT,
  seed: Long = DEFAULT_SEED,
  private val levelSource: TiltLevelSource = TiltRandomLevelSource(difficulty, seed),
  private val onEvent: (TiltEvent) -> Unit = {},
) {
  /** Everything that is replaced when a level loads. */
  private data class RunState(
    val level: TiltLevel,
    val ball: TiltBall,
    val ghosts: List<TiltGhost>,
    val takenCoins: Set<TiltCell>,
    val takenItems: Set<TiltCell>,
  )
  private val random = Random(seed + GHOST_SEED_OFFSET)
  private var run: RunState = newRun(1)
  private var score: Int = 0
  private var health: Int = difficulty.startingHealth
  private var status: TiltStatus = TiltStatus.PLAYING
  private var cleared: Int = 0
  private var message: String? = null
  private var messageSeconds: Double = 0.0
  private var graceSeconds: Double = GRACE_SECONDS
  val currentLevel: Int
    get() = run.level.level
  val currentScore: Int
    get() = score
  val currentStatus: TiltStatus
    get() = status
  val currentHealth: Int
    get() = health
  /** Levels cleared so far, including the one just finished. */
  val levelsCleared: Int
    get() = cleared
  /** Step physics by [dt] seconds under the given tilt, then resolve the board. */
  fun update(
    tilt: TiltVector,
    dt: Double,
  ) {
    if (!status.isPlaying) {
      return
    }
    val safeDt = dt.coerceIn(0.0, TiltPhysics.MAX_STEP)
    if (safeDt <= 0.0) {
      return
    }
    val moved = TiltPhysics.step(run.ball, tilt, safeDt, run.level.maze, difficulty.physics())
    val ghosts = TiltGhostMovement.stepAll(run.ghosts, safeDt, run.level.maze, moved, random)
    run = run.copy(ball = moved, ghosts = ghosts)
    tick(safeDt)
    collectCoins()
    collectItems()
    checkGhosts()
    checkGoal()
  }
  /** Restart from level 1 with a fresh maze, full health and a zeroed score. */
  fun reset() {
    run = newRun(1)
    score = 0
    health = difficulty.startingHealth
    status = TiltStatus.PLAYING
    cleared = 0
    message = null
    messageSeconds = 0.0
    graceSeconds = GRACE_SECONDS
  }
  fun snapshot(): TiltSnapshot = TiltSnapshot(
    level = run.level.level,
    totalLevels = difficulty.totalLevels,
    score = score,
    status = status,
    health = health,
    maxHealth = difficulty.startingHealth,
    ball = run.ball,
    maze = run.level.maze,
    goal = run.level.goal,
    coins = run.level.coins.filter { it !in run.takenCoins },
    items = run.level.items.filter { it !in run.takenItems },
    ghosts = run.ghosts,
    message = message,
  )
  private fun newRun(levelNumber: Int): RunState {
    val created = levelSource.create(levelNumber)
    return RunState(
      level = created,
      ball = created.startBall(),
      ghosts = created.spawnGhosts(),
      takenCoins = emptySet(),
      takenItems = emptySet(),
    )
  }
  /** Count down the status message and the post-hit grace period. */
  private fun tick(dt: Double) {
    messageSeconds = (messageSeconds - dt).coerceAtLeast(0.0)
    if (messageSeconds == 0.0) {
      message = null
    }
    graceSeconds = (graceSeconds - dt).coerceAtLeast(0.0)
  }
  private fun collectCoins() {
    val hit = run.level.coins.firstOrNull { it !in run.takenCoins && inTile(it) }
    if (hit != null) {
      run = run.copy(takenCoins = run.takenCoins + hit)
      score += COIN_VALUE
      onEvent(TiltEvent.COIN)
    }
  }
  /** A health item restores one health, or scores points when already full. */
  private fun collectItems() {
    val hit = run.level.items.firstOrNull { it !in run.takenItems && inTile(it) } ?: return
    run = run.copy(takenItems = run.takenItems + hit)
    score += ITEM_VALUE
    onEvent(TiltEvent.POTION)
    if (health < difficulty.startingHealth) {
      health += 1
      announce("Potion! +1 health")
    } else {
      announce("Potion! +$ITEM_VALUE")
    }
  }
  /** A ghost contact costs health, unless the grace period is still running. */
  private fun checkGhosts() {
    if (graceSeconds > 0.0) {
      return
    }
    val caught = TiltGhostMovement.anyCatches(run.ball, run.ghosts) ?: return
    hurt(caught.kind)
  }
  private fun hurt(kind: TiltGhostKind) {
    health -= 1
    if (health <= 0) {
      health = 0
      status = TiltStatus.GAME_OVER
      onEvent(TiltEvent.GHOST_HIT)
      onEvent(TiltEvent.GAME_OVER)
      announce("${kind.displayName} caught you! Game over")
      return
    }
    run = newRun(run.level.level)
    graceSeconds = GRACE_SECONDS
    onEvent(TiltEvent.GHOST_HIT)
    announce("${kind.displayName} hit! -1 health")
  }
  /** Reaching the goal loads the next level, or wins the run on the last one. */
  private fun checkGoal() {
    if (!inTile(run.level.goal)) {
      return
    }
    cleared += 1
    score += LEVEL_BONUS
    if (run.level.level >= difficulty.totalLevels) {
      status = TiltStatus.WON
      onEvent(TiltEvent.WON)
      announce("All ${difficulty.totalLevels} levels cleared!")
      return
    }
    run = newRun(run.level.level + 1)
    graceSeconds = GRACE_SECONDS
    onEvent(TiltEvent.LEVEL_CLEARED)
    announce("Level $cleared cleared! +$LEVEL_BONUS")
  }
  private fun inTile(cell: TiltCell): Boolean = TiltPhysics.isInTile(run.ball, cell)
  private fun announce(text: String) {
    message = text
    messageSeconds = MESSAGE_SECONDS
  }
  companion object {
    /** Points awarded per coin. */
    const val COIN_VALUE = 10
    /** Points awarded per health item. */
    const val ITEM_VALUE = 5
    /** Points awarded for clearing a level. */
    const val LEVEL_BONUS = 50
    /** Seconds of immunity after a ghost hit or a level change. */
    const val GRACE_SECONDS = 1.5
    /** Seconds a status message stays on screen. */
    const val MESSAGE_SECONDS = 2.5
    /** Keeps ghost randomness independent of the level seed. */
    const val GHOST_SEED_OFFSET = 7919L
    /** Fixed seed so tests are deterministic; the UI passes its own. */
    const val DEFAULT_SEED = 1L
  }
}