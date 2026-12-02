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

package com.kibitzer.model

import com.kibitzer.game.Card
import com.kibitzer.game.Game
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameStateTest {
  @Test
  fun `default screen is HOME`() {
    val state = GameState()
    assertEquals(Screen.HOME, state.screen)
  }

  @Test
  fun `default game is PRESIDENT`() {
    val state = GameState()
    assertEquals(Game.PRESIDENT, state.game)
  }

  @Test
  fun `default gameMode is BLE`() {
    val state = GameState()
    assertEquals(GameMode.BLE, state.gameMode)
  }

  @Test
  fun `default players is empty`() {
    val state = GameState()
    assertTrue(state.players.isEmpty())
  }

  @Test
  fun `default mySessionId is -1`() {
    val state = GameState()
    assertEquals(-1, state.mySessionId)
  }

  @Test
  fun `default myHand is empty`() {
    val state = GameState()
    assertTrue(state.myHand.isEmpty())
  }

  @Test
  fun `default discardPile is empty`() {
    val state = GameState()
    assertTrue(state.discardPile.isEmpty())
  }

  @Test
  fun `default currentTurn is -1`() {
    val state = GameState()
    assertEquals(-1, state.currentTurn)
  }

  @Test
  fun `default message is empty`() {
    val state = GameState()
    assertEquals("", state.message)
  }

  @Test
  fun `default faceDown is false`() {
    val state = GameState()
    assertFalse(state.faceDown)
  }

  @Test
  fun `default isGameOver is false`() {
    val state = GameState()
    assertFalse(state.isGameOver)
  }

  @Test
  fun `default winner is empty`() {
    val state = GameState()
    assertEquals("", state.winner)
  }

  @Test
  fun `default cheatPhase is BIDDING`() {
    val state = GameState()
    assertEquals(CheatPhase.BIDDING, state.cheatPhase)
  }

  @Test
  fun `default activeSuit is null`() {
    val state = GameState()
    assertNull(state.activeSuit)
  }

  @Test
  fun `default connectionState is DISCONNECTED`() {
    val state = GameState()
    assertEquals(ConnectionState.DISCONNECTED, state.connectionState)
  }

  @Test
  fun `default chatLog is empty`() {
    val state = GameState()
    assertTrue(state.chatLog.isEmpty())
  }

  @Test
  fun `default discoveredGames is empty`() {
    val state = GameState()
    assertTrue(state.discoveredGames.isEmpty())
  }

  // --- myTurn ---

  @Test
  fun `myTurn is true when currentTurn matches mySessionId`() {
    val state =
      GameState(
        mySessionId = 5,
        currentTurn = 5,
      )
    assertTrue(state.myTurn)
  }

  @Test
  fun `myTurn is false when currentTurn does not match`() {
    val state =
      GameState(
        mySessionId = 5,
        currentTurn = 3,
      )
    assertFalse(state.myTurn)
  }

  @Test
  fun `myTurn is false when no turn active`() {
    val state =
      GameState(
        mySessionId = 5,
        currentTurn = -1,
      )
    assertFalse(state.myTurn)
  }

  // --- myPlayer ---

  @Test
  fun `myPlayer returns matching player`() {
    val p1 = PlayerInfo(sessionId = 1, nickname = "Alice")
    val p2 = PlayerInfo(sessionId = 2, nickname = "Bob")
    val state =
      GameState(
        mySessionId = 2,
        players = listOf(p1, p2),
      )
    assertNotNull(state.myPlayer)
    assertEquals("Bob", state.myPlayer!!.nickname)
  }

  @Test
  fun `myPlayer returns null when not found`() {
    val p1 = PlayerInfo(sessionId = 1, nickname = "Alice")
    val state =
      GameState(
        mySessionId = 99,
        players = listOf(p1),
      )
    assertNull(state.myPlayer)
  }

  @Test
  fun `myPlayer returns null with empty players`() {
    val state =
      GameState(
        mySessionId = 1,
        players = emptyList(),
      )
    assertNull(state.myPlayer)
  }

  // --- PlayerInfo defaults ---

  @Test
  fun `PlayerInfo defaults`() {
    val info = PlayerInfo()
    assertEquals(-1, info.sessionId)
    assertEquals("", info.nickname)
    assertFalse(info.active)
    assertFalse(info.isAi)
    assertEquals(0, info.handSize)
    assertEquals(0, info.points)
  }

  // --- DiscoveredGame ---

  @Test
  fun `DiscoveredGame defaults`() {
    val game = DiscoveredGame(address = "192.168.1.5")
    assertEquals("192.168.1.5", game.address)
    assertEquals("", game.name)
  }
}
