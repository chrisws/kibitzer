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

package com.kibitzer.game.bb

import kotlin.random.Random

class StateGrid {
  enum class State { EMPTY, HIT, MISS, PROBE, DESTROYED, INVALID }

  private val grid = Array(3) { Array(10) { Array(10) { State.EMPTY } } }
  private val rng = Random.Default

  fun getState(
    sector: Int,
    x: Int,
    y: Int,
  ): State =
    if (sector in 0..2 && x in 0..9 && y in 0..9) {
      grid[sector][x][y]
    } else {
      State.INVALID
    }

  fun getState(cell: Cell): State = getState(cell.sector, cell.x, cell.y)

  fun setState(
    sector: Int,
    x: Int,
    y: Int,
    st: State,
  ) {
    val current = getState(sector, x, y)
    when (current) {
      State.MISS, State.DESTROYED -> { /* no-op */ }

      State.EMPTY -> {
        if (st in listOf(State.HIT, State.MISS, State.PROBE, State.DESTROYED)) {
          grid[sector][x][y] = st
        }
      }

      State.HIT -> {
        if (st == State.DESTROYED) {
          grid[sector][x][y] = st
        }
      }

      State.PROBE -> {
        if (st in listOf(State.HIT, State.DESTROYED)) {
          grid[sector][x][y] = st
        }
      }

      else -> { /* no-op */ }
    }
  }

  /**
   * Vertical scan: extend a hit line upward and downward.
   * Returns true if the cell should be treated as a "free" target
   * (i.e., no adjacent hits found in this direction).
   * Mutates rc to reflect the bounding box found.
   */
  private fun vScan(
    sector: Int,
    x: Int,
    y: Int,
    rc: Rect,
  ): Boolean {
    var numScan = 0
    var cy = y - 1
    when (getState(sector, x, cy)) {
      State.EMPTY -> {
        return true
      }

      State.HIT -> {
        numScan++
        cy--
        when (getState(sector, x, cy)) {
          State.EMPTY -> return true
          State.HIT -> numScan++
          else -> cy++
        }
      }

      else -> {
        cy++
      }
    }
    rc.top = cy

    if (numScan < 2) {
      cy = y + 1
      when (getState(sector, x, cy)) {
        State.EMPTY -> {
          return true
        }

        State.HIT -> {
          if (numScan == 0) {
            cy++
            when (getState(sector, x, cy)) {
              State.EMPTY -> {
                return true
              }

              State.HIT -> { /* continue */ }

              else -> {
                cy--
              }
            }
          }
        }

        else -> {
          cy--
        }
      }
    }
    rc.bottom = cy
    return false
  }

  /**
   * Horizontal scan: extend a hit line left and right.
   * (Mirror of vScan)
   */
  private fun hScan(
    sector: Int,
    x: Int,
    y: Int,
    rc: Rect,
  ): Boolean {
    var numScan = 0
    var cx = x - 1
    when (getState(sector, cx, y)) {
      State.EMPTY -> {
        return true
      }

      State.HIT -> {
        numScan++
        cx--
        when (getState(sector, cx, y)) {
          State.EMPTY -> return true
          State.HIT -> numScan++
          else -> cx++
        }
      }

      else -> {
        cx++
      }
    }
    rc.left = cx

    if (numScan < 2) {
      cx = x + 1
      when (getState(sector, cx, y)) {
        State.EMPTY -> {
          return true
        }

        State.HIT -> {
          if (numScan == 0) {
            cx++
            when (getState(sector, cx, y)) {
              State.EMPTY -> {
                return true
              }

              State.HIT -> { /* continue */ }

              else -> {
                cx--
              }
            }
          }
        }

        else -> {
          cx--
        }
      }
    }
    rc.right = cx
    return false
  }

  /**
   * Find the first EMPTY cell within the target rectangle.
   * Returns the cell coordinates or null if none found.
   */
  private fun emptyTarget(
    sector: Int,
    rc: Rect,
  ): Pair<Int, Int>? {
    for (x in rc.left..rc.right) {
      for (y in rc.top..rc.bottom) {
        if (getState(sector, x, y) == State.EMPTY) {
          return x to y
        }
      }
    }
    return null
  }

  /**
   * 3×3 area sweep: try vScan then hScan (random order),
   * then fill the bounding rect.
   * Returns target coordinates or null.
   */
  private fun sweepScan(
    sector: Int,
    x: Int,
    y: Int,
  ): Pair<Int, Int>? {
    val rc = Rect()
    if (rng.nextBoolean()) {
      if (vScan(sector, x, y, rc)) return null
      if (hScan(sector, x, y, rc)) return null
    } else {
      if (hScan(sector, x, y, rc)) return null
      if (vScan(sector, x, y, rc)) return null
    }
    return emptyTarget(sector, rc)
  }

  /**
   * Bounding-box scan: find the full extent of consecutive hits
   * around the cell, then look for empty cells inside.
   * Returns target coordinates or null.
   */
  private fun rectScan(
    sector: Int,
    x: Int,
    y: Int,
  ): Pair<Int, Int>? {
    val rc = Rect(x, y, x, y)

    var yy = y
    while (yy - 1 >= 0 && getState(sector, x, yy - 1) == State.HIT) {
      rc.top--
      yy--
    }
    yy = y
    while (yy + 1 <= 9 && getState(sector, x, yy + 1) == State.HIT) {
      rc.bottom++
      yy++
    }
    var xx = x
    while (xx - 1 >= 0 && getState(sector, xx - 1, y) == State.HIT) {
      rc.left--
      xx--
    }
    xx = x
    while (xx + 1 <= 9 && getState(sector, xx + 1, y) == State.HIT) {
      rc.right++
      xx++
    }

    return emptyTarget(sector, rc)
  }

  /**
   * Check if there is an active mission (a HIT cell we should
   * continue attacking).
   * Returns target coordinates or null.
   */
  private fun activeMission(mission: Cell): Pair<Int, Int>? {
    if (mission.isEmpty()) return null
    if (getState(mission) != State.HIT) return null

    val result = rectScan(mission.sector, mission.x, mission.y)
    if (result != null) return result
    return sweepScan(mission.sector, mission.x, mission.y)
  }

  /**
   * Validate a random target: must be on an EMPTY cell with
   * at least N empty neighbours. N decreases with retries:
   *   retries < 80  → need 8 empty neighbours
   *   retries < 110 → need 4 empty neighbours
   *   retries ≥ 110 → need 1 empty neighbour
   */
  private fun invalidTarget(
    sector: Int,
    x: Int,
    y: Int,
    loopMax: Int,
  ): Boolean {
    if (getState(sector, x, y) != State.EMPTY) return true

    var emptyNeighbours = 0
    val rc =
      Rect(
        maxOf(0, x - 1),
        maxOf(0, y - 1),
        minOf(9, x + 1),
        minOf(9, y + 1),
      )
    for (px in rc.left..rc.right) {
      for (py in rc.top..rc.bottom) {
        if (getState(sector, px, py) == State.EMPTY &&
          !(x == px && y == py)
        ) {
          emptyNeighbours++
        }
      }
    }

    val minNeighbours =
      when {
        loopMax < 80 -> 8
        loopMax < 110 -> 4
        else -> 1
      }
    return emptyNeighbours < minNeighbours
  }

  /**
   * Main entry point: determine the next target cell.
   * Priority: probes > active mission > random.
   */
  fun nextTarget(
    mission: Cell,
    probeCache: ProbeCache,
  ): Target {
    // 1. Unspent probe markers
    for (s in 0..2) {
      for (x in 0..9) {
        for (y in 0..9) {
          if (getState(s, x, y) == State.PROBE) {
            return Target(s, x, y, isProbe = false)
          }
        }
      }
    }

    // 2. Active mission
    val missionResult = activeMission(mission)
    if (missionResult != null) {
      return Target(mission.sector, missionResult.first, missionResult.second)
    }

    // 3. Random target
    val isProbe = probeCache.loadProbe()
    var sector = rng.nextInt(3)
    var x: Int
    var y: Int
    if (isProbe) {
      // Aim for 5×5 center: x,y in 2..7
      x = 2 + rng.nextInt(6)
      y = 2 + rng.nextInt(6)
      sector = probeCache.nextSector()
    } else {
      x = rng.nextInt(10)
      y = rng.nextInt(10)
    }

    var loopMax = 0
    while (invalidTarget(sector, x, y, ++loopMax)) {
      sector = rng.nextInt(3)
      if (isProbe) {
        x = 2 + rng.nextInt(6)
        y = 2 + rng.nextInt(6)
      } else {
        x = rng.nextInt(10)
        y = rng.nextInt(10)
      }
      if (loopMax > 10000) {
        // Safety net: board is effectively full, no valid targets remain
        break
      }
    }

    return Target(sector, x, y, isProbe = isProbe)
  }

  /**
   * Pick a random EMPTY cell. Returns (sector, x, y) or null.
   */
  fun randomEmptyCell(): Triple<Int, Int, Int>? {
    val empties = mutableListOf<Triple<Int, Int, Int>>()
    for (s in 0..2) {
      for (x in 0..9) {
        for (y in 0..9) {
          if (grid[s][x][y] == State.EMPTY) {
            empties.add(Triple(s, x, y))
          }
        }
      }
    }
    return empties.randomOrNull()
  }

  /**
   * Score a single EMPTY cell based on surrounding information.
   */
  private fun scoreCell(
    s: Int,
    x: Int,
    y: Int,
  ): Double {
    var score = 1.0

    // Adjacent HIT cells (4-neighborhood) — strong signal
    for ((dx, dy) in listOf(0 to 1, 0 to -1, 1 to 0, -1 to 0)) {
      val nx = x + dx
      val ny = y + dy
      if (nx in 0..9 && ny in 0..9 && grid[s][nx][ny] == State.HIT) {
        score += 3.0
      }
    }

    // Diagonal HIT cells — weaker signal
    for ((dx, dy) in listOf(1 to 1, 1 to -1, -1 to 1, -1 to -1)) {
      val nx = x + dx
      val ny = y + dy
      if (nx in 0..9 && ny in 0..9 && grid[s][nx][ny] == State.HIT) {
        score += 1.5
      }
    }

    // Adjacent MISS cells reduce likelihood
    for ((dx, dy) in listOf(0 to 1, 0 to -1, 1 to 0, -1 to 0)) {
      val nx = x + dx
      val ny = y + dy
      if (nx in 0..9 && ny in 0..9 && grid[s][nx][ny] == State.MISS) {
        score -= 2.0
      }
    }

    // Center bias: ships are more likely in the center
    if (x in 2..7 && y in 2..7) {
      score += 0.5
    }

    // PROBE-adjacent cells are interesting
    for ((dx, dy) in listOf(
      0 to 1, 0 to -1, 1 to 0, -1 to 0,
      1 to 1, 1 to -1, -1 to 1, -1 to -1,
    )) {
      val nx = x + dx
      val ny = y + dy
      if (nx in 0..9 && ny in 0..9 && grid[s][nx][ny] == State.PROBE) {
        score += 1.0
      }
    }

    return score
  }

  /**
   * Probability-weighted target selection for HARD difficulty.
   * Scores each EMPTY cell and picks the highest.
   * Uses a probe only when confidence is low (score < 3.0).
   */
  fun scoredTarget(probeCache: ProbeCache): Target {
    var bestScore = -1.0
    var bestS = 0
    var bestX = 0
    var bestY = 0

    for (s in 0..2) {
      for (x in 0..9) {
        for (y in 0..9) {
          if (grid[s][x][y] != State.EMPTY) continue
          val score = scoreCell(s, x, y)
          if (score > bestScore) {
            bestScore = score
            bestS = s
            bestX = x
            bestY = y
          }
        }
      }
    }

    if (bestScore < 0.0) {
      return Target(0, 0, 0)
    }

    val isProbe = if (bestScore < 3.0) probeCache.loadProbe() else false
    return Target(bestS, bestX, bestY, isProbe = isProbe)
  }

  /**
   * HARD difficulty targeting: probes > mission > scored.
   */
  fun nextTargetHard(
    mission: Cell,
    probeCache: ProbeCache,
  ): Target {
    // 1. Unspent probe markers
    for (s in 0..2) {
      for (x in 0..9) {
        for (y in 0..9) {
          if (getState(s, x, y) == State.PROBE) {
            return Target(s, x, y, isProbe = false)
          }
        }
      }
    }

    // 2. Active mission
    val missionResult = activeMission(mission)
    if (missionResult != null) {
      return Target(mission.sector, missionResult.first, missionResult.second)
    }

    // 3. Scored target
    return scoredTarget(probeCache)
  }

  /**
   * Serialize the grid to a compact JSON string.
   * Each sector is a 100-char string of state codes (0-4).
   */
  fun toJson(): String {
    val sb = StringBuilder("{")
    for (s in 0..2) {
      if (s > 0) sb.append(",")
      sb.append("\"").append(s).append("\":\"")
      for (x in 0..9) {
        for (y in 0..9) {
          sb.append(grid[s][x][y].ordinal)
        }
      }
      sb.append("\"")
    }
    sb.append("}")
    return sb.toString()
  }
}
