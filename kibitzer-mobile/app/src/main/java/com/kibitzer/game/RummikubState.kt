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

class RummikubState {
  data class Tile(
    val number: Int, // 1-13
    val color: Char, // R, O, G, B
  ) {
    val id: String get() = "$color$number"
    fun toJson(): String = """{"id":"$id","number":$number,"color":"$color"}"""
  }

  data class Row(
    val tiles: MutableList<Tile> = mutableListOf(),
  ) {
    fun score(): Int = tiles.sumOf { it.number }
    fun isValid(): Boolean {
      if (tiles.size < 3) return false
      // All same color AND consecutive numbers (run)
      val allSameColor = tiles.all { it.color == tiles[0].color }
      if (allSameColor) {
        val sorted = tiles.map { it.number }.sorted()
        for (i in 1 until sorted.size) {
          if (sorted[i] != sorted[i - 1] + 1) return false
        }
        return true
      }
      // All same number (triplet) - exactly 3 tiles
      if (tiles.size == 3 && tiles.all { it.number == tiles[0].number }) {
        return true
      }
      return false
    }
  }

  companion object {
    const val RACK_SIZE = 14
    const val FIRST_MOVE_SCORE = 30
    val COLORS = listOf('R', 'O', 'G', 'B')
    val NUMBERS = (1..13).toList()
  }

  var rack: MutableMap<Int, MutableList<Tile>> = mutableMapOf()
  var table: MutableList<Row> = mutableListOf()
  var pool: MutableList<Tile> = mutableListOf()
  var firstMoveDone: Boolean = false
  var currentPlayer: Int = -1
  var winner: Int = -1
  var gameOver: Boolean = false

  fun init(playerIds: List<Int>) {
    rack.clear()
    table.clear()
    pool.clear()
    firstMoveDone = false
    currentPlayer = playerIds.first()
    winner = -1
    gameOver = false

    // Create all 106 tiles (2 of each color-number combination)
    val allTiles = mutableListOf<Tile>()
    for (color in COLORS) {
      for (num in NUMBERS) {
        allTiles.add(Tile(num, color))
        allTiles.add(Tile(num, color))
      }
    }
    allTiles.shuffle()

    // Deal initial racks
    for (id in playerIds) {
      rack[id] = allTiles.take(RACK_SIZE).toMutableList()
      repeat(RACK_SIZE) { allTiles.removeAt(0) }
    }

    // Remaining tiles go to pool
    pool = allTiles.toMutableList()
  }

  fun drawTile(playerId: Int): Tile? {
    if (pool.isEmpty()) return null
    val tile = pool.removeAt(0)
    rack[playerId]!!.add(tile)
    return tile
  }

  fun placeTiles(
    playerId: Int,
    tileIds: List<String>,
    targetRow: Int = -1,
  ): PlaceResult {
    val playerRack = rack[playerId] ?: return PlaceResult.INVALID
    // Find tiles by id
    val tilesToPlace = mutableListOf<Tile>()
    for (id in tileIds) {
      val tile = playerRack.find { it.id == id }
        ?: return PlaceResult.INVALID
      tilesToPlace.add(tile)
    }

    // Validate the placement
    if (targetRow >= 0 && targetRow < table.size) {
      // Adding to existing row
      val row = table[targetRow]
      val newTiles = row.tiles + tilesToPlace
      val testRow = Row(newTiles.toMutableList())
      if (!testRow.isValid()) return PlaceResult.INVALID_ROW
    } else {
      // New row
      val newRow = Row(tilesToPlace.toMutableList())
      if (!newRow.isValid()) return PlaceResult.INVALID_ROW
      // First move must score 30+
      if (!firstMoveDone && table.isEmpty() && newRow.score() < FIRST_MOVE_SCORE) {
        return PlaceResult.FIRST_MOVE_TOO_LOW
      }
    }

    // Remove from rack
    for (tile in tilesToPlace) {
      playerRack.remove(tile)
    }

    // Place on table
    if (targetRow >= 0 && targetRow < table.size) {
      table[targetRow].tiles.addAll(tilesToPlace)
    } else {
      table.add(Row(tilesToPlace.toMutableList()))
    }

    if (!firstMoveDone && table.isNotEmpty()) {
      firstMoveDone = true
    }

    // Check win
    if (playerRack.isEmpty()) {
      gameOver = true
      winner = playerId
      return PlaceResult.WIN
    }

    return PlaceResult.PLACED
  }

  fun rackJson(playerId: Int): String {
    val r = rack[playerId] ?: return "[]"
    return r.joinToString(", ", prefix = "[", postfix = "]") { it.toJson() }
  }

  fun tableJson(): String {
    return table.joinToString(", ", prefix = "[", postfix = "]") { row ->
      row.tiles.joinToString(", ", prefix = "[", postfix = "]") { it.toJson() }
    }
  }

  fun poolSize(): Int = pool.size

  fun toJson(playerId: Int): String {
    val rackJson = rackJson(playerId)
    val tableJ = tableJson()
    val poolSz = poolSize()
    return """{"rack":$rackJson,"table":$tableJ,"pool":$poolSz,"firstMoveDone":$firstMoveDone,"currentPlayer":$currentPlayer,"winner":$winner,"gameOver":$gameOver}"""
  }

  enum class PlaceResult { PLACED, WIN, INVALID, INVALID_ROW, FIRST_MOVE_TOO_LOW }
}