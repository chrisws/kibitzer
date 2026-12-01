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

class RummikubHandler : GameHandler {
  override fun handlePutdown(
    controller: Controller,
    player: Player,
    hand: Hand,
  ): Message = Message("message", "use raw payload for rummikub")

  override fun handleRawPutdown(
    controller: Controller,
    player: Player,
    payload: String,
  ): Message {
    val room = controller.rooms[player.room]
    val state = room.rummikub ?: return Message("message", "rummikub not initialized")

    if (state.gameOver) {
      return Message("message", "game over")
    }
    if (state.currentPlayer != player.sessionId) {
      return Message("message", "wait for your turn!")
    }

    // Payload: tile IDs separated by commas, optionally with target row
    // Format: "tileId1,tileId2,..." or "tileId1,tileId2,:rowNum"
    val code = payload
    val parts = code.split(":")
    val tileIdsPart = parts[0]
    val targetRow = if (parts.size > 1) parts[1].trim().toIntOrNull() ?: -1 else -1

    val tileIds = tileIdsPart.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    if (tileIds.isEmpty()) {
      return Message("message", "no tiles specified")
    }

    val result = state.placeTiles(player.sessionId, tileIds, targetRow)
    val msg =
      when (result) {
        RummikubState.PlaceResult.PLACED -> "${player.name()} placed ${tileIds.size} tile(s) on the table"
        RummikubState.PlaceResult.WIN -> "${player.name()} emptied their rack — WIN!"
        RummikubState.PlaceResult.INVALID -> "invalid tiles"
        RummikubState.PlaceResult.INVALID_ROW -> "invalid row arrangement"
        RummikubState.PlaceResult.FIRST_MOVE_TOO_LOW -> "first move must score at least ${RummikubState.FIRST_MOVE_SCORE} points"
      }

    if (result == RummikubState.PlaceResult.WIN) {
      player.points++
    }

    // Advance turn (unless won)
    if (!state.gameOver) {
      val players = state.rack.keys.toList()
      val idx = players.indexOf(player.sessionId)
      state.currentPlayer = players[(idx + 1) % players.size]
    }

    return boardMessage(controller, player, msg)
  }

  fun handleDraw(
    controller: Controller,
    player: Player,
  ): Message {
    val room = controller.rooms[player.room]
    val state = room.rummikub ?: return Message("message", "rummikub not initialized")

    if (state.gameOver) {
      return Message("message", "game over")
    }
    if (state.currentPlayer != player.sessionId) {
      return Message("message", "wait for your turn!")
    }

    val tile = state.drawTile(player.sessionId)
    if (tile == null) {
      // No tiles left in pool - pass turn
      val players = state.rack.keys.toList()
      val idx = players.indexOf(player.sessionId)
      state.currentPlayer = players[(idx + 1) % players.size]
      return boardMessage(controller, player, "pool is empty — turn passed")
    }

    return boardMessage(controller, player, "${player.name()} drew tile ${tile.id}")
  }

  private fun boardMessage(
    controller: Controller,
    player: Player,
    message: String,
  ): Message {
    val room = controller.rooms[player.room]
    val state = room.rummikub!!

    val sb = StringBuilder("{")
    sb.append("\"message\":\"").append(message.replace("\"", "\\\"")).append("\"")
    sb.append(",\"rack\":").append(state.rackJson(player.sessionId))
    sb.append(",\"table\":").append(state.tableJson())
    sb.append(",\"pool\":").append(state.poolSize())
    sb.append(",\"firstMoveDone\":").append(state.firstMoveDone)
    sb.append(",\"currentPlayer\":").append(state.currentPlayer)
    sb.append(",\"winner\":").append(state.winner)
    sb.append(",\"gameOver\":").append(state.gameOver)
    sb.append(",\"sessionId\":").append(player.sessionId)
    sb.append("}")
    return Message("board", sb.toString())
  }
}