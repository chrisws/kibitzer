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
 * Abstraction over game engines so that BLE transport is game-agnostic.
 * Both [Controller] (card games) and [com.kibitzer.game.bb.BattleBugsController]
 * implement this interface.
 */
interface GameBackend {
  /** Create a new player session. Returns the session ID. */
  fun createSession(): Int

  /** Remove a player session. Returns a farewell message or null. */
  fun destroySession(sessionId: Int): Message?

  /** Process a raw command from a player. Returns the response message. */
  fun handle(
    command: String,
    sessionId: Int,
  ): Message

  /** Serialize the current game state for a specific player (includes private data). */
  fun getStateJson(sessionId: Int): String

  /** Serialize the public player list. */
  fun getPlayersJson(): String

  /** Serialize the handshake payload for a newly connected player. */
  fun getHandshakeJson(sessionId: Int): String

  /** Human-readable game name for the handshake. */
  fun getGameName(): String
}
