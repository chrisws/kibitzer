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

/**
 * Drives Old Maid turns.
 *
 * A turn is one of two things:
 *  - discarding one or more complete pairs from the hand, or
 *  - drawing a single card from an opponent when no pairs remain.
 *
 * The round ends as soon as a single player still holds cards; that player
 * is stuck with the Old Maid and loses the round.
 */
class OldMaidHandler : GameHandler {
  override fun handlePutdown(
    controller: Controller,
    player: Player,
    hand: Hand,
  ): Message {
    val selected = hand.cards
    if (selected.isEmpty()) {
      return drawTurn(controller, player)
    }
    if (selected.any { it !in player.hand.cards }) {
      return Message("message", "${player.name()} does not hold all selected cards")
    }
    if (!OldMaidRules.isAllPairs(hand)) {
      return Message("message", "${player.name()} can only discard complete pairs")
    }

    player.hand.remove(hand)
    val pairs = selected.size / 2
    finishIfOver(controller)?.let { return it }
    if (player.hand.size == 0) {
      return controller.stateMessage(player, player.room, "${player.name()} is out of cards")
    }
    return controller.stateMessage(
      player,
      player.room,
      "${player.name()} discarded $pairs pair${if (pairs != 1) "s" else ""}",
    )
  }

  /** Draws one card from an opponent because the player has no pairs left. */
  private fun drawTurn(
    controller: Controller,
    player: Player,
  ): Message {
    val card = controller.drawFromNeighbour(player)
    if (card == null) {
      return finishIfOver(controller)
        ?: Message("message", "${player.name()} has no pairs and no cards to draw")
    }
    return controller.stateMessage(
      player,
      player.room,
      "${player.name()} had no pairs — drew ${card.code}",
    )
  }

  /**
   * Ends the round when exactly one player still holds cards.
   * Returns null while more than one player remains in the game.
   */
  private fun finishIfOver(controller: Controller): Message? {
    val room = controller.rooms[0]
    val active = activePlayers(controller, room)
    val holding = active.filter { it.hand.size > 0 }
    if (holding.size != 1) return null
    val safe = active.filter { it.hand.size == 0 }.minByOrNull { it.slot }
    return controller.endRound(safe ?: holding.first())
  }

  private fun activePlayers(
    controller: Controller,
    room: Room,
  ): List<Player> =
    room.slots
      .mapNotNull { sid -> sid.takeIf { it != -1 } }
      .mapNotNull { sid -> controller.findSession(sid) }
      .filter { it.state == PlayerState.DEALT }
}