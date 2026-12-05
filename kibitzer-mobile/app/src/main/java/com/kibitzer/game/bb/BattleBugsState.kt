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

class BattleBugsState(
  val localFleet: Fleet,
) {
  val remoteGrid = StateGrid()
  val probeCache = ProbeCache()
  var mission: Cell = Cell.EMPTY
  var active: Boolean = true
  var lastActionWasProbe: Boolean = false

  enum class Mode { REMOTE, REVIEW, ATTACK, LOCAL }

  var mode: Mode = Mode.REMOTE
    private set

  fun beginAttack() {
    mode = Mode.ATTACK
  }

  fun beginReview() {
    mode = Mode.REVIEW
  }

  fun beginRemote() {
    mode = Mode.REMOTE
  }

  fun beginLocal() {
    mode = Mode.LOCAL
  }

  /**
   * Process an incoming fire/probe from the opponent.
   * Returns the response packet.
   */
  fun onIncomingFire(
    sector: Int,
    x: Int,
    y: Int,
  ): String {
    val result = localFleet.incomingFire(sector, x, y)
    mode = Mode.REVIEW
    return when (result) {
      is FireResult.Miss -> {
        "M${result.sector}${result.x}${result.y}"
      }

      is FireResult.Hit -> {
        "H${result.sector}${result.x}${result.y}"
      }

      is FireResult.Destroyed -> {
        val r = result
        if (r.shipsRemaining == 0) {
          active = false
        }
        "D${r.sector}${r.x}${r.y}${r.shipIndex}" +
          String.format("%02d", r.setup) +
          "${r.left}${r.top}${r.shipsRemaining}"
      }
    }
  }

  /**
   * Process an incoming probe from the opponent.
   */
  fun onIncomingProbe(
    sector: Int,
    x: Int,
    y: Int,
  ): String {
    val xBegin = maxOf(0, x - 1)
    val yBegin = maxOf(0, y - 1)
    val xEnd = minOf(9, x + 1)
    val yEnd = minOf(9, y + 1)

    var hits = 0
    for (i in xBegin..xEnd) {
      for (j in yBegin..yEnd) {
        if (localFleet.ptOverBug(sector, i, j) != -1) {
          hits++
        }
      }
    }

    mode = Mode.REVIEW
    return "P${sector}${x}${y}${String.format("%02d", hits)}"
  }

  /**
   * Process the result of our outgoing fire/probe.
   */
  fun onFireResult(packet: String) {
    when (packet[0]) {
      'M' -> {
        remoteGrid.setState(
          packet[1].digitToInt(),
          packet[2].digitToInt(),
          packet[3].digitToInt(),
          StateGrid.State.MISS,
        )
      }

      'H' -> {
        val s = packet[1].digitToInt()
        val x = packet[2].digitToInt()
        val y = packet[3].digitToInt()
        remoteGrid.setState(s, x, y, StateGrid.State.HIT)
        if (mission.isEmpty()) mission = Cell(s, x, y)
      }

      'D' -> {
        onBugDestroyed(packet)
      }

      'P' -> {
        onProbeResult(packet)
      }

      'S' -> {
        mode = Mode.REMOTE
      }
    }
  }

  private fun onBugDestroyed(packet: String) {
    val sector = packet[1].digitToInt()
    val setup = packet.substring(5, 7).toInt()
    val left = packet[7].digitToInt()
    val top = packet[8].digitToInt()
    val right = left + BugSpec.width(setup) - 1
    val bottom = top + BugSpec.height(setup) - 1

    for (i in left..right) {
      for (j in top..bottom) {
        remoteGrid.setState(sector, i, j, StateGrid.State.DESTROYED)
      }
    }

    mission = Cell.EMPTY

    // Find next active mission (any remaining HIT cell)
    for (s in 0..2) {
      for (x in 0..9) {
        for (y in 0..9) {
          if (remoteGrid.getState(s, x, y) == StateGrid.State.HIT) {
            mission = Cell(s, x, y)
            return
          }
        }
      }
    }
  }

  private fun onProbeResult(packet: String) {
    val sector = packet[1].digitToInt()
    val x = packet[2].digitToInt()
    val y = packet[3].digitToInt()
    // nHits = packet.substring(4, 6).toInt() — count only, no coords

    // Mark 3×3 area as PROBE (unknown status)
    val xBegin = maxOf(0, x - 1)
    val yBegin = maxOf(0, y - 1)
    val xEnd = minOf(9, x + 1)
    val yEnd = minOf(9, y + 1)
    for (i in xBegin..xEnd) {
      for (j in yBegin..yEnd) {
        if (remoteGrid.getState(sector, i, j) == StateGrid.State.EMPTY) {
          remoteGrid.setState(sector, i, j, StateGrid.State.PROBE)
        }
      }
    }
  }

  /**
   * Reset tracking state for a new game (fleet is preserved).
   */
  fun reset() {
    remoteGrid.reset()
    probeCache.reset()
    mission = Cell.EMPTY
    lastActionWasProbe = false
    active = true
    mode = Mode.REMOTE
  }

  /**
   * Reset all state including fleet (for a completely new setup).
   */
  fun resetAll() {
    reset()
    localFleet.reset()
  }

  /**
   * Generate the next attack command (called in ATTACK mode).
   * Returns "P{sector}{x}{y}" or "F{sector}{x}{y}".
   */
  fun nextAttack(): String {
    val target = remoteGrid.nextTarget(mission, probeCache)
    mode = Mode.LOCAL
    lastActionWasProbe = target.isProbe
    val prefix = if (target.isProbe) "P" else "F"
    return prefix + "${target.sector}${target.x}${target.y}"
  }

  /**
   * EASY: random cell, always fire, no probes.
   */
  fun easyAttack(): String {
    val cell = remoteGrid.randomEmptyCell()
    mode = Mode.LOCAL
    lastActionWasProbe = false
    if (cell == null) return "F000"
    return "F${cell.first}${cell.second}${cell.third}"
  }

  /**
   * HARD: probability-weighted targeting with strategic probes.
   */
  fun hardAttack(): String {
    val target = remoteGrid.nextTargetHard(mission, probeCache)
    mode = Mode.LOCAL
    lastActionWasProbe = target.isProbe
    return target.toCommand()
  }
}
