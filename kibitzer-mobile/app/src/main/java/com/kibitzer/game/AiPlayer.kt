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

import kotlin.random.Random

class AiPlayer(
  private val seed: Long = 0L,
  private val difficulty: Difficulty = Difficulty.MEDIUM,
) {
  enum class Difficulty { EASY, MEDIUM, HARD }

  enum class Personality(
    val description: String,
  ) {
    AGGRESSIVE("plays boldly, takes risks"),
    CAUTIOUS("plays safe, avoids risks"),
    CHATTY("talks a lot, gives hints"),
    QUIET("barely speaks, focused"),
    COMPETITIVE("wants to win at all costs"),
    RELAXED("takes it easy, enjoys the game"),
  }

  val name: String = NAMES.random()
  val personality: Personality = Personality.entries.random()

  private val rng = Random(seed)

  companion object {
    private val NAMES =
      listOf(
        "Ace",
        "Blaze",
        "Cleo",
        "Duke",
        "Echo",
        "Finn",
        "Gwen",
        "Hank",
        "Iris",
        "Jax",
        "Kira",
        "Luna",
        "Milo",
        "Nina",
        "Oscar",
        "Pip",
        "Quinn",
        "Rex",
        "Sage",
        "Tess",
        "Umbra",
        "Vex",
        "Wren",
        "Xena",
        "Yuri",
        "Zara",
      )
  }

  fun decide(
    controller: Controller,
    sessionId: Int,
  ): String {
    val player =
      controller.findSession(sessionId)
        ?: return "skip:"
    val room = controller.rooms[player.room]

    // Board games use their own AI logic
    return when (controller.getCurrentGame()) {
      Game.BATTLESHIP -> battleshipMove(controller, player, room)
      Game.RUMMIKUB -> rummikubMove(controller, player, room)
      else -> {
        val rules = room.rules
        when (rules) {
          is PresidentRules -> presidentMove(controller, player, room)
          is FreeRules -> freeMove(controller, player, room)
          is CrazyEightsRules -> crazyEightsMove(controller, player, room)
          is CheatRules -> cheatMove(controller, player, room)
          is OldMaidRules -> oldMaidMove(controller, player, room)
          is GoFishRules -> goFishMove(controller, player, room)
          else -> "skip:"
        }
      }
    }
  }

  private fun battleshipMove(
    controller: Controller,
    player: Player,
    room: Room,
  ): String {
    val state = room.battleship ?: return "skip:"
    return when (state.phase) {
      BattleshipState.Phase.PLACING -> aiPlace(state, player.sessionId)
      BattleshipState.Phase.PLAYING -> aiAttack(state, player.sessionId)
      BattleshipState.Phase.OVER -> "skip:"
    }
  }

  private fun aiPlace(
    state: BattleshipState,
    aiId: Int,
  ): String {
    if (state.placingPlayer != aiId) return "skip:"
    val def = BattleshipState.SHIP_DEFS.getOrNull(state.placingShipIndex) ?: return "skip:"
    for (attempt in 1..500) {
      val sector = Random.nextInt(0, BattleshipState.SECTOR_MAX)
      val row = Random.nextInt(0, BattleshipState.GRID_SIZE)
      val col = Random.nextInt(0, BattleshipState.GRID_SIZE)
      val orient =
        if (Random.nextBoolean()) BattleshipState.Orientation.H
        else BattleshipState.Orientation.V
      if (state.canPlace(aiId, sector, row, col, orient, def.width, def.height)) {
        val o = if (orient == BattleshipState.Orientation.H) "H" else "V"
        return "putd:$sector:$row:$col:$o"
      }
    }
    return "skip:"
  }

  private fun aiAttack(
    state: BattleshipState,
    aiId: Int,
  ): String {
    if (state.currentPlayer != aiId) return "skip:"
    val targetId = state.ships.keys.find { it != aiId } ?: return "skip:"
    val shots = state.shots[aiId] ?: emptySet()
    val reveals = state.probeReveals[aiId] ?: emptySet()

    // 1. Fire at probe-revealed cells not yet shot
    val unrevealed = reveals.filter { it !in shots }
    if (unrevealed.isNotEmpty()) {
      val target = unrevealed.random()
      return "putd:$target"
    }

    // 2. Active mission: find hit cells not part of sunk ships
    val mission = findActiveMission(state, targetId)
    if (mission != null) {
      val (s, r, c) = mission
      val target = rectScanOrSweep(state, targetId, s, r, c)
      if (target != null) {
        return "putd:${target.first}:${target.second}:${target.third}"
      }
    }

    // 3. Use probe if available and no active mission
    val probeCache = state.probeCaches[aiId]
    if (probeCache != null && probeCache.count > 0 && mission == null) {
      val sector = probeCache.nextSector()
      val row = 2 + Random.nextInt(0, 6)
      val col = 2 + Random.nextInt(0, 6)
      return "putd:probe:$sector:$row:$col"
    }

    // 4. Random with neighbor awareness
    val target = randomTargetWithNeighbors(state, aiId, targetId)
    if (target != null) {
      return "putd:${target.first}:${target.second}:${target.third}"
    }

    return "skip:"
  }

  private fun findActiveMission(
    state: BattleshipState,
    targetId: Int,
  ): Triple<Int, Int, Int>? {
    val grid = state.grids[targetId] ?: return null
    val sunkCells = mutableSetOf<String>()
    for (ship in state.ships[targetId] ?: emptyList()) {
      if (ship.sunk) {
        for ((r, c) in ship.cells()) {
          sunkCells.add(BattleshipState.shotKey(ship.sector, r, c))
        }
      }
    }
    for (s in 0 until BattleshipState.SECTOR_MAX) {
      for (r in 0 until BattleshipState.GRID_SIZE) {
        for (c in 0 until BattleshipState.GRID_SIZE) {
          if (grid[s][r][c] == 'X') {
            val key = BattleshipState.shotKey(s, r, c)
            if (key !in sunkCells) {
              return Triple(s, r, c)
            }
          }
        }
      }
    }
    return null
  }

  private fun rectScanOrSweep(
    state: BattleshipState,
    targetId: Int,
    sector: Int,
    row: Int,
    col: Int,
  ): Triple<Int, Int, Int>? {
    val grid = state.grids[targetId] ?: return null
    val shots = state.shots[state.ships.keys.find { it != targetId } ?: -1] ?: emptySet()

    fun cellState(s: Int, r: Int, c: Int): Char {
      if (s < 0 || s >= BattleshipState.SECTOR_MAX) return 'i'
      if (r < 0 || r >= BattleshipState.GRID_SIZE) return 'i'
      if (c < 0 || c >= BattleshipState.GRID_SIZE) return 'i'
      val key = BattleshipState.shotKey(s, r, c)
      if (key in shots) return grid[s][r][c]
      return '.'
    }

    // rectScan: find bounding box of consecutive hits, then empty cell inside
    var top = row; var bottom = row; var left = col; var right = col
    var r = row - 1
    while (r >= 0 && cellState(sector, r, col) == 'X') { top = r; r-- }
    r = row + 1
    while (r < BattleshipState.GRID_SIZE && cellState(sector, r, col) == 'X') { bottom = r; r++ }
    var c = col - 1
    while (c >= 0 && cellState(sector, row, c) == 'X') { left = c; c-- }
    c = col + 1
    while (c < BattleshipState.GRID_SIZE && cellState(sector, row, c) == 'X') { right = c; c++ }

    // Randomly choose scan direction: row-major (v-first) or col-major (h-first)
    if (rng.nextBoolean()) {
      for (r in top..bottom) {
        for (c in left..right) {
          if (cellState(sector, r, c) == '.') {
            return Triple(sector, r, c)
          }
        }
      }
    } else {
      for (c in left..right) {
        for (r in top..bottom) {
          if (cellState(sector, r, c) == '.') {
            return Triple(sector, r, c)
          }
        }
      }
    }

    // sweepScan: 3x3 area around the hit
    val rMin = maxOf(0, row - 1)
    val rMax = minOf(BattleshipState.GRID_SIZE - 1, row + 1)
    val cMin = maxOf(0, col - 1)
    val cMax = minOf(BattleshipState.GRID_SIZE - 1, col + 1)
    for (r in rMin..rMax) {
      for (c in cMin..cMax) {
        if (cellState(sector, r, c) == '.') {
          return Triple(sector, r, c)
        }
      }
    }

    return null
  }

  private fun randomTargetWithNeighbors(
    state: BattleshipState,
    aiId: Int,
    targetId: Int,
  ): Triple<Int, Int, Int>? {
    val grid = state.grids[targetId] ?: return null
    val shots = state.shots[aiId] ?: emptySet()
    val reveals = state.probeReveals[aiId] ?: emptySet()

    fun isKnown(s: Int, r: Int, c: Int): Boolean {
      val key = BattleshipState.shotKey(s, r, c)
      return key in shots || key in reveals
    }

    // Collect all unknown cells with neighbor counts
    val scored = mutableListOf<Pair<Triple<Int, Int, Int>, Int>>()
    for (s in 0 until BattleshipState.SECTOR_MAX) {
      for (r in 0 until BattleshipState.GRID_SIZE) {
        for (c in 0 until BattleshipState.GRID_SIZE) {
          if (!isKnown(s, r, c)) {
            var neighbors = 0
            for (dr in -1..1) {
              for (dc in -1..1) {
                if (dr == 0 && dc == 0) continue
                val nr = r + dr; val nc = c + dc
                if (nr in 0 until BattleshipState.GRID_SIZE &&
                    nc in 0 until BattleshipState.GRID_SIZE &&
                    !isKnown(s, nr, nc)
                ) {
                  neighbors++
                }
              }
            }
            scored.add(Triple(s, r, c) to neighbors)
          }
        }
      }
    }
    if (scored.isEmpty()) return null

    // Escalating neighbor threshold: 8 → 4 → 1
    for (threshold in intArrayOf(8, 4, 1)) {
      val candidates = scored.filter { it.second >= threshold }
      if (candidates.isNotEmpty()) {
        return candidates.random().first
      }
    }
    // Fallback: any unknown cell
    return scored.random().first
  }

  private fun rummikubMove(
    controller: Controller,
    player: Player,
    room: Room,
  ): String {
    val state = room.rummikub ?: return "skip:"
    if (state.gameOver) return "skip:"
    if (state.currentPlayer != player.sessionId) return "skip:"

    val rack = state.rack[player.sessionId] ?: return "skip:"
    if (rack.isEmpty()) {
      // Draw a tile
      return "picu:"
    }

    // Try to find a valid run (3+ consecutive same color)
    for (color in RummikubState.COLORS) {
      val colorTiles = rack.filter { it.color == color }.sortedBy { it.number }
      for (i in 0..colorTiles.size - 3) {
        val three = colorTiles.subList(i, i + 3)
        if (three[1].number == three[0].number + 1 && three[2].number == three[1].number + 1) {
          val ids = three.joinToString(",") { it.id }
          // Check first move score requirement
          if (!state.firstMoveDone && room.rummikub!!.table.isEmpty()) {
            val score = three.sumOf { it.number }
            if (score < RummikubState.FIRST_MOVE_SCORE) continue
          }
          return "putd:$ids"
        }
      }
    }

    // Try to find a valid triplet (3 same number)
    val byNumber = rack.groupBy { it.number }
    for ((num, tiles) in byNumber) {
      if (tiles.size >= 3) {
        val three = tiles.take(3)
        val ids = three.joinToString(",") { it.id }
        if (!state.firstMoveDone && room.rummikub!!.table.isEmpty()) {
          val score = three.sumOf { it.number }
          if (score < RummikubState.FIRST_MOVE_SCORE) continue
        }
        return "putd:$ids"
      }
    }

    // No valid play, draw a tile
    return "picu:"
  }

  private fun presidentMove(
    controller: Controller,
    player: Player,
    room: Room,
  ): String {
    val hand = player.hand
    val deck = room.deck

    val clearPlay = findClearPlay(hand)
    if (clearPlay != null) {
      return "putd:${clearPlay.toJson()}"
    }

    val last = deck.lastPlay
    val lastRank = last?.let { rank32(it) }
    val neededSize = if (deck.discardSize == 0) 1 else deck.lastSize

    val byRank = hand.toList().groupBy { rank32(it) }

    val validPlays =
      byRank
        .filter { (rank, cards) ->
          cards.size >= neededSize && isValidPresidentRank(rank, lastRank)
        }.map { (rank, cards) ->
          Hand().apply { cards.take(neededSize).forEach { add(it) } }
        }

    val nonEmptyPlays = validPlays.filter { it.size > 0 }
    if (nonEmptyPlays.isNotEmpty()) {
      val play = nonEmptyPlays.minBy { rank32(it.toList().first()) }
      return "putd:${play.toJson()}"
    }

    return "picu:1"
  }

  private fun isValidPresidentRank(
    rank: Int,
    lastRank: Int?,
  ): Boolean {
    if (rank == rank32(Card.TWO_CLUBS)) return true
    if (lastRank == null) return true
    if (lastRank == rank32(Card.TWO_CLUBS)) return true
    return rank > lastRank
  }

  private fun findClearPlay(hand: Hand): Hand? {
    val byRank = hand.toList().groupBy { rank32(it) }
    for ((rank, cards) in byRank) {
      if (rank == rank32(Card.TWO_CLUBS) && cards.size >= 1) {
        return Hand().apply { add(cards[0]) }
      }
    }
    return null
  }

  private fun freeMove(
    controller: Controller,
    player: Player,
    room: Room,
  ): String {
    val hand = player.hand
    val deck = room.deck

    if (hand.size == 0) return "skip:"

    val last = deck.lastPlay
    if (last == null) {
      val lowest = hand.toList().minBy { rank2A(it) }
      return "putd:[\"${lowest.code}\"]"
    }

    val validCards = hand.toList().filter { rank2A(it) > rank2A(last) }
    if (validCards.isNotEmpty()) {
      val card = validCards.minBy { rank2A(it) }
      return "putd:[\"${card.code}\"]"
    }

    return "picu:1"
  }

  private fun crazyEightsMove(
    controller: Controller,
    player: Player,
    room: Room,
  ): String {
    val hand = player.hand
    val deck = room.deck

    val eights = hand.toList().filter { it.code[0] == '8' }
    val last = deck.lastPlay

    if (last == null) {
      if (eights.isNotEmpty() && difficulty == Difficulty.HARD) {
        return "putd:[\"${eights[0].code}\"]"
      }
      val lowest = hand.toList().minBy { rank2A(it) }
      return "putd:[\"${lowest.code}\"]"
    }

    val matching = hand.toList().filter { rank2A(it) == rank2A(last) || it.suit == last.suit }
    if (matching.isNotEmpty()) {
      val card = matching.minBy { it.ordinal }
      return "putd:[\"${card.code}\"]"
    }

    if (eights.isNotEmpty()) {
      return "putd:[\"${eights[0].code}\"]"
    }

    return "picu:1"
  }

  private fun cheatMove(
    controller: Controller,
    player: Player,
    room: Room,
  ): String {
    val hand = player.hand
    val cheatState = room.cheatState

    when (cheatState.phase) {
      CheatState.Phase.BIDDING -> {
        val matching = hand.toList().count { rank2A(it) == cheatState.currentRank }
        val bid =
          if (difficulty == Difficulty.EASY && rng.nextBoolean()) {
            matching + 1
          } else {
            matching.coerceAtMost(hand.size)
          }
        return "bid:$bid"
      }
      CheatState.Phase.PLAYING -> {
        val toPlay =
          hand
            .toList()
            .filter { rank2A(it) == cheatState.currentRank }
            .take(cheatState.bid)
        val final =
          if (toPlay.size >= cheatState.bid) {
            toPlay
          } else {
            toPlay +
              hand
                .toList()
                .filter { rank2A(it) != cheatState.currentRank }
                .take(cheatState.bid - toPlay.size)
          }
        if (final.isEmpty()) return "skip:"
        val h = Hand().apply { final.forEach { add(it) } }
        return "putd:${h.toJson()}"
      }
      CheatState.Phase.RESOLVING -> { }
    }
    return "skip:"
  }

  private fun oldMaidMove(
    controller: Controller,
    player: Player,
    room: Room,
  ): String = "putd:[]"

  private fun goFishMove(
    controller: Controller,
    player: Player,
    room: Room,
  ): String {
    val hand = player.hand
    val room2 = controller.rooms[player.room]

    val myRanks = hand.toList().map { rank2A(it) }.toSet()
    if (myRanks.isEmpty()) return "picu:1"

    val targetRank = myRanks.toList().randomElement(rng)

    val opponents =
      room2.slots
        .filter { sid -> sid != -1 && sid != player.sessionId }
        .shuffled(rng)

    if (opponents.isEmpty()) return "picu:1"

    val targetId = opponents.first()
    val rankChar = rankToChar(targetRank)
    return "ask:$targetId:$rankChar"
  }
}
