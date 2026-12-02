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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MultiplayerTest {
  // --- Turn alternation ---

  @Test
  fun `two player president alternates turns`() {
    val (ctrl, id1, id2) = setupTwoPlayer(Game.PRESIDENT)

    assertEquals(id1, ctrl.getCurrentTurn())
    playOneCard(ctrl, id1)
    assertEquals(id2, ctrl.getCurrentTurn())
    advanceTurn(ctrl, id2)
    assertEquals(id1, ctrl.getCurrentTurn())
  }

  @Test
  fun `two player free alternates turns`() {
    val (ctrl, id1, id2) = setupTwoPlayer(Game.FREE)

    assertEquals(id1, ctrl.getCurrentTurn())
    playOneCard(ctrl, id1)
    assertEquals(id2, ctrl.getCurrentTurn())
  }

  @Test
  fun `two player crazy eights alternates turns`() {
    val (ctrl, id1, id2) = setupTwoPlayer(Game.CRAZY_EIGHTS)

    assertEquals(id1, ctrl.getCurrentTurn())
    playOneCard(ctrl, id1)
    assertEquals(id2, ctrl.getCurrentTurn())
  }

  // --- Card conservation ---

  @Test
  fun `two player president conserves all 52 cards`() {
    val (ctrl, id1, id2) = setupTwoPlayer(Game.PRESIDENT)

    assertEquals(52, totalCards(ctrl))
    playOneCard(ctrl, id1)
    assertEquals(52, totalCards(ctrl))
    ctrl.handle("picu:1", id2)
    assertEquals(52, totalCards(ctrl))
  }

  @Test
  fun `two player free conserves all 52 cards`() {
    val (ctrl, id1, id2) = setupTwoPlayer(Game.FREE)

    assertEquals(52, totalCards(ctrl))
    playOneCard(ctrl, id1)
    assertEquals(52, totalCards(ctrl))
    ctrl.handle("picu:1", id2)
    assertEquals(52, totalCards(ctrl))
  }

  // --- Game over detection ---

  @Test
  fun `two player game over when one player empties hand`() {
    val (ctrl, id1, id2) = setupTwoPlayer(Game.PRESIDENT)

    val p1 = ctrl.findSession(id1)!!
    val p2 = ctrl.findSession(id2)!!
    while (p1.hand.size > 1) {
      p2.hand.add(p1.hand.pop())
    }
    ctrl.rooms[0].turn = id1

    assertFalse(ctrl.isGameOver())
    playOneCard(ctrl, id1)
    assertTrue(ctrl.isGameOver())
  }

  @Test
  fun `game over not triggered before deal`() {
    val ctrl = Controller()
    ctrl.setGame(Game.PRESIDENT)
    val id1 = ctrl.createSession()
    val id2 = ctrl.createSession()
    ctrl.handle("join:0", id1)
    ctrl.handle("join:1", id2)

    assertFalse("Game should not be over before deal", ctrl.isGameOver())
  }

  // --- Go Fish multiplayer ---

  @Test
  fun `two player go fish ai ask uses session id not slot`() {
    val (ctrl, id1, _) = setupTwoPlayer(Game.GO_FISH)

    val ai = AiPlayer(seed = 42L)
    val cmd = ai.decide(ctrl, id1)

    if (cmd.startsWith("ask:")) {
      val parts = cmd.split(":")
      val targetId = parts[1].toIntOrNull()
      assertNotNull("ask target should be a valid number", targetId)
      val target = ctrl.findSession(targetId!!)
      assertNotNull(
        "ask target $targetId should be a valid session ID (not a slot index)",
        target,
      )
      assertTrue("ask target should not be self", targetId != id1)
    }
  }

  @Test
  fun `two player go fish ask advances turn`() {
    val (ctrl, id1, id2) = setupTwoPlayer(Game.GO_FISH)

    assertEquals(id1, ctrl.getCurrentTurn())
    val rankChar = rankToChar(0)
    ctrl.handle("ask:$id2:$rankChar", id1)
    assertEquals("Turn should advance after ask", id2, ctrl.getCurrentTurn())
  }

  @Test
  fun `two player go fish go fish draws from deck`() {
    val (ctrl, id1, id2) = setupTwoPlayer(Game.GO_FISH)

    val p1 = ctrl.findSession(id1)!!
    val p2 = ctrl.findSession(id2)!!

    val p2Ranks =
      p2.hand
        .toList()
        .map { rank2A(it) }
        .toSet()
    val missingRank = (0..12).first { it !in p2Ranks }
    val rankChar = rankToChar(missingRank)

    val handSizeBefore = p1.hand.size
    val msg = ctrl.handle("ask:$id2:$rankChar", id1)

    assertTrue("Should say go fish: ${msg.data}", msg.data.toString().contains("Go fish"))
    assertEquals(
      "Player should have drawn a card on go fish",
      handSizeBefore + 1,
      p1.hand.size,
    )
  }

  // --- Old Maid multiplayer ---

  @Test
  fun `two player old maid ai uses putd not picu`() {
    val (ctrl, id1, _) = setupTwoPlayer(Game.OLD_MAID)

    val ai = AiPlayer(seed = 99L)
    val cmd = ai.decide(ctrl, id1)

    assertTrue(
      "Old Maid AI should use putd: not picu: (got: $cmd)",
      cmd.startsWith("putd:"),
    )
  }

  @Test
  fun `two player old maid putdown advances turn`() {
    val (ctrl, id1, id2) = setupTwoPlayer(Game.OLD_MAID)

    assertEquals(id1, ctrl.getCurrentTurn())
    ctrl.handle("putd:[]", id1)
    assertEquals("Turn should advance after old maid putdown", id2, ctrl.getCurrentTurn())
  }

  // --- AI vs AI full game simulation ---

  @Test
  fun `two player president ai vs ai makes progress`() {
    val (ctrl, id1, id2) = setupTwoPlayer(Game.PRESIDENT)
    val ai1 = AiPlayer(seed = 1L)
    val ai2 = AiPlayer(seed = 2L)

    var turns = 0
    var stuck = 0
    while (turns < 100 && !ctrl.isGameOver()) {
      val turn = ctrl.getCurrentTurn()
      if (turn == -1) break
      val ai = if (turn == id1) ai1 else ai2
      val cmd = ai.decide(ctrl, turn)
      ctrl.handle(cmd, turn)
      if (ctrl.getCurrentTurn() == turn) {
        stuck++
        if (stuck > 10) break
      } else {
        stuck = 0
      }
      turns++
    }
    assertTrue("Game should make progress (turns=$turns, stuck=$stuck)", turns > 5)
  }

  @Test
  fun `two player free ai vs ai makes progress`() {
    val (ctrl, id1, id2) = setupTwoPlayer(Game.FREE)
    val ai1 = AiPlayer(seed = 10L)
    val ai2 = AiPlayer(seed = 20L)

    var turns = 0
    var stuck = 0
    while (turns < 100 && !ctrl.isGameOver()) {
      val turn = ctrl.getCurrentTurn()
      if (turn == -1) break
      val ai = if (turn == id1) ai1 else ai2
      val cmd = ai.decide(ctrl, turn)
      ctrl.handle(cmd, turn)
      if (ctrl.getCurrentTurn() == turn) {
        stuck++
        if (stuck > 10) break
      } else {
        stuck = 0
      }
      turns++
    }
    assertTrue("Game should make progress (turns=$turns, stuck=$stuck)", turns > 5)
  }

  @Test
  fun `two player crazy eights ai vs ai makes progress`() {
    val (ctrl, id1, id2) = setupTwoPlayer(Game.CRAZY_EIGHTS)
    val ai1 = AiPlayer(seed = 30L)
    val ai2 = AiPlayer(seed = 40L)

    var turns = 0
    var stuck = 0
    while (turns < 100 && !ctrl.isGameOver()) {
      val turn = ctrl.getCurrentTurn()
      if (turn == -1) break
      val ai = if (turn == id1) ai1 else ai2
      val cmd = ai.decide(ctrl, turn)
      ctrl.handle(cmd, turn)
      if (ctrl.getCurrentTurn() == turn) {
        stuck++
        if (stuck > 10) break
      } else {
        stuck = 0
      }
      turns++
    }
    assertTrue("Game should make progress (turns=$turns, stuck=$stuck)", turns > 5)
  }

  @Test
  fun `two player go fish ai vs ai makes progress`() {
    val (ctrl, id1, id2) = setupTwoPlayer(Game.GO_FISH)
    val ai1 = AiPlayer(seed = 50L)
    val ai2 = AiPlayer(seed = 60L)

    var turns = 0
    var stuck = 0
    while (turns < 100 && !ctrl.isGameOver()) {
      val turn = ctrl.getCurrentTurn()
      if (turn == -1) break
      val ai = if (turn == id1) ai1 else ai2
      val cmd = ai.decide(ctrl, turn)
      ctrl.handle(cmd, turn)
      if (ctrl.getCurrentTurn() == turn) {
        stuck++
        if (stuck > 10) break
      } else {
        stuck = 0
      }
      turns++
    }
    assertTrue("Go Fish should make progress (turns=$turns, stuck=$stuck)", turns > 5)
  }

  @Test
  fun `two player old maid ai vs ai makes progress`() {
    val (ctrl, id1, id2) = setupTwoPlayer(Game.OLD_MAID)
    val ai1 = AiPlayer(seed = 70L)
    val ai2 = AiPlayer(seed = 80L)

    var turns = 0
    var stuck = 0
    while (turns < 100 && !ctrl.isGameOver()) {
      val turn = ctrl.getCurrentTurn()
      if (turn == -1) break
      val ai = if (turn == id1) ai1 else ai2
      val cmd = ai.decide(ctrl, turn)
      ctrl.handle(cmd, turn)
      if (ctrl.getCurrentTurn() == turn) {
        stuck++
        if (stuck > 10) break
      } else {
        stuck = 0
      }
      turns++
    }
    assertTrue("Old Maid should make progress (turns=$turns, stuck=$stuck)", turns > 5)
  }

  // --- Helpers ---

  private fun setupTwoPlayer(game: Game): Triple<Controller, Int, Int> {
    val ctrl = Controller()
    ctrl.setGame(game)
    val id1 = ctrl.createSession()
    val id2 = ctrl.createSession()
    ctrl.handle("join:0", id1)
    ctrl.handle("join:1", id2)
    ctrl.handle("shuf:", id1)
    ctrl.handle("deal:", id1)
    return Triple(ctrl, id1, id2)
  }

  private fun totalCards(ctrl: Controller): Int {
    val room = ctrl.rooms[0]
    val handCards =
      room.slots
        .filter { it != -1 }
        .sumOf { sid -> ctrl.findSession(sid)?.hand?.size ?: 0 }
    return handCards + room.deck.packSize + room.deck.discardSize
  }

  private fun playOneCard(
    ctrl: Controller,
    sessionId: Int,
  ) {
    val player = ctrl.findSession(sessionId)!!
    val card = player.hand.pop()
    val hand = Hand().apply { add(card) }
    ctrl.handle("putd:${hand.toJson()}", sessionId)
  }

  private fun advanceTurn(
    ctrl: Controller,
    sessionId: Int,
  ) {
    val player = ctrl.findSession(sessionId)!!
    if (player.hand.size > 0) {
      playOneCard(ctrl, sessionId)
    } else {
      ctrl.handle("picu:1", sessionId)
    }
  }
}
