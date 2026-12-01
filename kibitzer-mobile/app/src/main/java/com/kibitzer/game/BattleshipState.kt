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

package com.kibitzer.game

class BattleshipState {
  enum class Phase { PLACING, PLAYING, OVER }
  enum class Orientation { H, V }

  data class ShipDef(
    val name: String,
    val width: Int,
    val height: Int,
  )

  data class Ship(
    val name: String,
    val width: Int,
    val height: Int,
    val sector: Int,
    val row: Int,
    val col: Int,
    val orientation: Orientation,
    var sunk: Boolean = false,
  ) {
    fun cells(): List<Pair<Int, Int>> {
      val w = if (orientation == Orientation.H) width else height
      val h = if (orientation == Orientation.H) height else width
      val result = mutableListOf<Pair<Int, Int>>()
      for (r in 0 until h) {
        for (c in 0 until w) {
          result.add((row + r) to (col + c))
        }
      }
      return result
    }
  }

  class ProbeCache {
    var count: Int = MAX_PROBES
    private var nextSector: Int = SECTOR_MAX

    fun load(): Boolean {
      if (count > 0) {
        count--
        return true
      }
      return false
    }

    fun incr() {
      if (count < MAX_PROBES) count++
    }

    fun nextSector(): Int {
      nextSector = if (nextSector == SECTOR_MAX) 0 else nextSector + 1
      return nextSector
    }
  }

  data class ProbeResult(
    val sector: Int,
    val centerRow: Int,
    val centerCol: Int,
    val hitCells: List<Pair<Int, Int>>,
  )

  companion object {
    const val GRID_SIZE = 10
    const val SECTOR_MAX = 3
    const val MAX_PROBES = 4
    val SHIP_DEFS = listOf(
      ShipDef("Mega Bug", 3, 3),
      ShipDef("Jumbo Bug", 2, 3),
      ShipDef("Squad Bug", 2, 2),
      ShipDef("Nano Bug", 1, 3),
    )

    fun shotKey(sector: Int, row: Int, col: Int): String = "$sector:$row:$col"
  }

  var phase: Phase = Phase.PLACING
  val ships: MutableMap<Int, MutableList<Ship>> = mutableMapOf()
  val grids: MutableMap<Int, Array<Array<Array<Char>>>> = mutableMapOf()
  val shots: MutableMap<Int, MutableSet<String>> = mutableMapOf()
  val probeCaches: MutableMap<Int, ProbeCache> = mutableMapOf()
  val probeReveals: MutableMap<Int, MutableSet<String>> = mutableMapOf()
  var placingPlayer: Int = -1
  var placingShipIndex: Int = 0
  var currentPlayer: Int = -1
  var winner: Int = -1

  fun init(playerIds: List<Int>) {
    phase = Phase.PLACING
    ships.clear()
    grids.clear()
    shots.clear()
    probeCaches.clear()
    probeReveals.clear()
    placingPlayer = playerIds.first()
    placingShipIndex = 0
    currentPlayer = -1
    winner = -1
    for (id in playerIds) {
      ships[id] = mutableListOf()
      grids[id] = Array(SECTOR_MAX) { Array(GRID_SIZE) { Array(GRID_SIZE) { '.' } } }
      shots[id] = mutableSetOf()
      probeCaches[id] = ProbeCache()
      probeReveals[id] = mutableSetOf()
    }
  }

  fun canPlace(
    playerId: Int,
    sector: Int,
    row: Int,
    col: Int,
    orientation: Orientation,
    width: Int,
    height: Int,
  ): Boolean {
    if (sector < 0 || sector >= SECTOR_MAX) return false
    if (row < 0 || col < 0) return false
    val grid = grids[playerId] ?: return false
    val w = if (orientation == Orientation.H) width else height
    val h = if (orientation == Orientation.H) height else width
    if (row + h > GRID_SIZE || col + w > GRID_SIZE) return false
    for (r in 0 until h) {
      for (c in 0 until w) {
        if (grid[sector][row + r][col + c] != '.') return false
      }
    }
    // Max 2 ships per sector
    val sectorShipCount = ships[playerId]!!.count { it.sector == sector }
    if (sectorShipCount >= 2) return false
    // Hot zone: even ships avoid 4x4 center, odd ships avoid 2x2 center
    val zTop: Int; val zBottom: Int; val zLeft: Int; val zRight: Int
    if (placingShipIndex % 2 == 0) {
      zTop = 3; zBottom = 6; zLeft = 3; zRight = 6
    } else {
      zTop = 4; zBottom = 5; zLeft = 4; zRight = 5
    }
    if (row <= zBottom && row + h - 1 >= zTop &&
        col <= zRight && col + w - 1 >= zLeft
    ) {
      return false
    }
    return true
  }

  fun placeShip(
    playerId: Int,
    sector: Int,
    row: Int,
    col: Int,
    orientation: Orientation,
  ): Ship? {
    val def = SHIP_DEFS[placingShipIndex]
    if (!canPlace(playerId, sector, row, col, orientation, def.width, def.height)) return null
    val ship = Ship(def.name, def.width, def.height, sector, row, col, orientation)
    val grid = grids[playerId]!!
    for ((r, c) in ship.cells()) {
      grid[sector][r][c] = 'S'
    }
    ships[playerId]!!.add(ship)
    placingShipIndex++
    if (placingShipIndex >= SHIP_DEFS.size) {
      val allPlayers = ships.keys.toList()
      val allDone = allPlayers.all { ships[it]!!.size >= SHIP_DEFS.size }
      if (allDone) {
        phase = Phase.PLAYING
        currentPlayer = allPlayers.first()
      } else {
        val nextPlayer = allPlayers.find { ships[it]!!.size < SHIP_DEFS.size }
        placingPlayer = nextPlayer ?: playerId
        placingShipIndex = 0
      }
    }
    return ship
  }

  fun fire(
    shooterId: Int,
    targetId: Int,
    sector: Int,
    row: Int,
    col: Int,
  ): FireResult {
    if (sector < 0 || sector >= SECTOR_MAX) return FireResult.INVALID
    if (row < 0 || row >= GRID_SIZE || col < 0 || col >= GRID_SIZE) {
      return FireResult.INVALID
    }
    val key = shotKey(sector, row, col)
    if (shots[shooterId]!!.contains(key)) {
      return FireResult.ALREADY_FIRED
    }
    shots[shooterId]!!.add(key)
    // Clear probe reveal for this cell
    probeReveals[shooterId]!!.remove(key)
    val grid = grids[targetId]!!
    if (grid[sector][row][col] == 'S') {
      grid[sector][row][col] = 'X'
      for (ship in ships[targetId]!!) {
        if (ship.sector == sector && ship.cells().all { (r, c) -> grid[sector][r][c] == 'X' }) {
          ship.sunk = true
          // Return a probe when a ship is destroyed
          probeCaches[shooterId]!!.incr()
        }
      }
      if (ships[targetId]!!.all { it.sunk }) {
        phase = Phase.OVER
        winner = shooterId
        return FireResult.WIN
      }
      return FireResult.HIT
    } else {
      grid[sector][row][col] = 'O'
      return FireResult.MISS
    }
  }

  fun fireProbe(
    shooterId: Int,
    targetId: Int,
    sector: Int,
    row: Int,
    col: Int,
  ): ProbeResult? {
    if (sector < 0 || sector >= SECTOR_MAX) return null
    if (row < 0 || row >= GRID_SIZE || col < 0 || col >= GRID_SIZE) return null
    val cache = probeCaches[shooterId] ?: return null
    if (!cache.load()) return null

    // Scan 5x5 area around (row, col)
    val rMin = maxOf(0, row - 2)
    val rMax = minOf(GRID_SIZE - 1, row + 2)
    val cMin = maxOf(0, col - 2)
    val cMax = minOf(GRID_SIZE - 1, col + 2)
    val grid = grids[targetId]!!
    val hitCells = mutableListOf<Pair<Int, Int>>()
    for (r in rMin..rMax) {
      for (c in cMin..cMax) {
        if (grid[sector][r][c] == 'S') {
          hitCells.add(r to c)
        }
      }
    }

    // Mark revealed cells and the rest of the 5x5 as misses in shooter's knowledge
    val reveals = probeReveals[shooterId]!!
    for (r in rMin..rMax) {
      for (c in cMin..cMax) {
        val key = shotKey(sector, r, c)
        if (grid[sector][r][c] == 'S') {
          reveals.add(key)
        } else {
          shots[shooterId]!!.add(key)
        }
      }
    }

    return ProbeResult(sector, row, col, hitCells)
  }

  fun gridJson(playerId: Int, forViewer: Int): String {
    val gridsArr = grids[playerId] ?: return "[]"
    val isOwner = playerId == forViewer
    val reveals = if (!isOwner) probeReveals[forViewer] else null
    val sectors = mutableListOf<String>()
    for (s in 0 until SECTOR_MAX) {
      val rows = mutableListOf<String>()
      for (r in 0 until GRID_SIZE) {
        val cells = mutableListOf<Char>()
        for (c in 0 until GRID_SIZE) {
          val cell = gridsArr[s][r][c]
          val key = shotKey(s, r, c)
          val display =
            when {
              cell == 'X' -> 'X'
              cell == 'O' && !isOwner -> 'O'
              cell == 'S' && isOwner -> 'S'
              reveals?.contains(key) == true -> 'P'
              else -> '.'
            }
          cells.add(display)
        }
        rows.add(cells.joinToString(""))
      }
      sectors.add(rows.joinToString(", ", prefix = "[", postfix = "]"))
    }
    return sectors.joinToString(", ", prefix = "[", postfix = "]")
  }

  fun shotsJson(playerId: Int): String {
    val s = shots[playerId] ?: return "[]"
    return s.joinToString(", ", prefix = "[", postfix = "]") { "\"$it\"" }
  }

  fun shipsJson(playerId: Int): String {
    val s = ships[playerId] ?: return "[]"
    return s.joinToString(", ", prefix = "[", postfix = "]") {
      """{"name":"${it.name}","width":${it.width},"height":${it.height},"sector":${it.sector},"row":${it.row},"col":${it.col},"orientation":"${it.orientation}","sunk":${it.sunk}}"""
    }
  }

  fun probeCount(playerId: Int): Int = probeCaches[playerId]?.count ?: 0

  enum class FireResult { HIT, MISS, WIN, INVALID, ALREADY_FIRED }
}