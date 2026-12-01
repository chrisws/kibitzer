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

class BattleshipHandler : GameHandler {
  override fun handlePutdown(
    controller: Controller,
    player: Player,
    hand: Hand,
  ): Message = Message("message", "use raw payload for battleship")

  override fun handleRawPutdown(
    controller: Controller,
    player: Player,
    payload: String,
  ): Message {
    val room = controller.rooms[player.room]
    val state = room.battleship ?: return Message("message", "battleship not initialized")

    return when (state.phase) {
      BattleshipState.Phase.PLACING -> handlePlacement(controller, player, state, payload)
      BattleshipState.Phase.PLAYING -> {
        if (payload.startsWith("probe:")) {
          handleProbe(controller, player, state, payload.removePrefix("probe:"))
        } else {
          handleFire(controller, player, state, payload)
        }
      }
      BattleshipState.Phase.OVER -> Message("message", "game over")
    }
  }

  private fun handlePlacement(
    controller: Controller,
    player: Player,
    state: BattleshipState,
    payload: String,
  ): Message {
    // Payload format: sector:row:col:orientation (H or V)
    val parts = payload.split(":")
    if (parts.size < 4) {
      return Message("message", "invalid placement format: use sector:row:col:orientation")
    }
    val sector = parts[0].trim().toIntOrNull() ?: return Message("message", "invalid sector")
    val row = parts[1].trim().toIntOrNull() ?: return Message("message", "invalid row")
    val col = parts[2].trim().toIntOrNull() ?: return Message("message", "invalid col")
    val orientation =
      when (parts[3].trim().uppercase()) {
        "H" -> BattleshipState.Orientation.H
        "V" -> BattleshipState.Orientation.V
        else -> return Message("message", "invalid orientation: use H or V")
      }

    if (state.placingPlayer != player.sessionId) {
      return Message("message", "wait for your turn to place ships!")
    }

    val shipName =
      if (state.placingShipIndex < BattleshipState.SHIP_DEFS.size) {
        BattleshipState.SHIP_DEFS[state.placingShipIndex].name
      } else {
        return Message("message", "all ships placed")
      }

    val ship = state.placeShip(player.sessionId, sector, row, col, orientation)
    if (ship == null) {
      return Message("message", "cannot place ${shipName} at s$sector $row:$col (${orientation})")
    }

    val msg = "${player.name()} placed ${ship.name} at s$sector $row:$col (${ship.orientation})"
    return boardMessage(controller, player, msg)
  }

  private fun handleFire(
    controller: Controller,
    player: Player,
    state: BattleshipState,
    payload: String,
  ): Message {
    // Payload format: sector:row:col
    val parts = payload.split(":")
    if (parts.size < 3) {
      return Message("message", "invalid target format: use sector:row:col")
    }
    val sector = parts[0].trim().toIntOrNull() ?: return Message("message", "invalid sector")
    val row = parts[1].trim().toIntOrNull() ?: return Message("message", "invalid row")
    val col = parts[2].trim().toIntOrNull() ?: return Message("message", "invalid col")

    if (state.currentPlayer != player.sessionId) {
      return Message("message", "wait for your turn!")
    }

    val targetId = state.ships.keys.find { it != player.sessionId }
      ?: return Message("message", "no opponent found")

    val result = state.fire(player.sessionId, targetId, sector, row, col)
    val msg =
      when (result) {
        BattleshipState.FireResult.HIT -> "${player.name()} fired at s$sector $row:$col — HIT!"
        BattleshipState.FireResult.MISS -> "${player.name()} fired at s$sector $row:$col — miss"
        BattleshipState.FireResult.WIN -> "${player.name()} destroyed the last bug — WIN!"
        BattleshipState.FireResult.INVALID -> "invalid target"
        BattleshipState.FireResult.ALREADY_FIRED -> "already fired at s$sector $row:$col"
      }

    if (result == BattleshipState.FireResult.WIN) {
      player.points++
    }

    // Advance turn
    if (result == BattleshipState.FireResult.HIT) {
      // Hit = shoot again
      // state.currentPlayer stays the same
    } else if (result != BattleshipState.FireResult.WIN) {
      state.currentPlayer = targetId
    }

    return boardMessage(controller, player, msg)
  }

  private fun handleProbe(
    controller: Controller,
    player: Player,
    state: BattleshipState,
    payload: String,
  ): Message {
    // Payload format: sector:row:col
    val parts = payload.split(":")
    if (parts.size < 3) {
      return Message("message", "invalid probe format: use sector:row:col")
    }
    val sector = parts[0].trim().toIntOrNull() ?: return Message("message", "invalid sector")
    val row = parts[1].trim().toIntOrNull() ?: return Message("message", "invalid row")
    val col = parts[2].trim().toIntOrNull() ?: return Message("message", "invalid col")

    if (state.currentPlayer != player.sessionId) {
      return Message("message", "wait for your turn!")
    }

    val targetId = state.ships.keys.find { it != player.sessionId }
      ?: return Message("message", "no opponent found")

    val result = state.fireProbe(player.sessionId, targetId, sector, row, col)
    if (result == null) {
      return Message("message", "no probes remaining")
    }

    val hitCount = result.hitCells.size
    val msg =
      if (hitCount > 0) {
        "${player.name()} probed s$sector $row:$col — $hitCount ship cell${if (hitCount > 1) "s" else ""} found!"
      } else {
        "${player.name()} probed s$sector $row:$col — clear"
      }

    // Probe does NOT advance turn (same as a hit)
    return boardMessage(controller, player, msg)
  }

  private fun boardMessage(
    controller: Controller,
    player: Player,
    message: String,
  ): Message {
    val room = controller.rooms[player.room]
    val state = room.battleship!!
    val targetId = state.ships.keys.find { it != player.sessionId } ?: -1

    val sb = StringBuilder("{")
    sb.append("\"message\":\"").append(message.replace("\"", "\\\"")).append("\"")
    sb.append(",\"phase\":\"").append(state.phase.name).append("\"")
    sb.append(",\"currentPlayer\":").append(state.currentPlayer)
    sb.append(",\"placingPlayer\":").append(state.placingPlayer)
    sb.append(",\"placingShipIndex\":").append(state.placingShipIndex)
    sb.append(",\"myGrid\":").append(state.gridJson(player.sessionId, player.sessionId))
    if (targetId != -1) {
      sb.append(",\"opponentGrid\":").append(state.gridJson(targetId, player.sessionId))
    }
    sb.append(",\"myShots\":").append(state.shotsJson(player.sessionId))
    sb.append(",\"myShips\":").append(state.shipsJson(player.sessionId))
    sb.append(",\"probeCount\":").append(state.probeCount(player.sessionId))
    sb.append(",\"winner\":").append(state.winner)
    sb.append(",\"sessionId\":").append(player.sessionId)
    sb.append("}")
    return Message("board", sb.toString())
  }
}