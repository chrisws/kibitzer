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
package com.kibitzer.ui

import com.kibitzer.game.Game
import com.kibitzer.ui.screens.PlayMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayModeTest {
  @Test
  fun `friends mode offers the friends games`() {
    assertEquals(Game.friendsGames, PlayMode.FRIENDS.games)
  }
  @Test
  fun `ai mode offers the selectable games`() {
    assertEquals(Game.selectableGames, PlayMode.AI.games)
  }
  @Test
  fun `friends mode contains no single player game`() {
    assertTrue(PlayMode.FRIENDS.games.none { it.kind.isSinglePlayer })
  }
  @Test
  fun `ai mode contains the single player games`() {
    assertTrue(PlayMode.AI.games.contains(Game.SOLITAIRE))
    assertTrue(PlayMode.AI.games.contains(Game.HANGMAN))
    assertTrue(PlayMode.AI.games.contains(Game.CALCULUS))
    assertTrue(PlayMode.AI.games.contains(Game.TILT))
    assertTrue(PlayMode.AI.games.contains(Game.LUNAR_LANDER))
  }
  @Test
  fun `friends games are a subset of ai games`() {
    assertTrue(PlayMode.FRIENDS.games.all { it in PlayMode.AI.games })
  }
  @Test
  fun `fromName resolves each mode`() {
    assertEquals(PlayMode.FRIENDS, PlayMode.fromName("FRIENDS"))
    assertEquals(PlayMode.AI, PlayMode.fromName("AI"))
  }
  @Test
  fun `fromName is case insensitive`() {
    assertEquals(PlayMode.FRIENDS, PlayMode.fromName("friends"))
    assertEquals(PlayMode.AI, PlayMode.fromName("ai"))
  }
  @Test
  fun `fromName defaults to friends`() {
    assertEquals(PlayMode.FRIENDS, PlayMode.fromName(null))
    assertEquals(PlayMode.FRIENDS, PlayMode.fromName(""))
    assertEquals(PlayMode.FRIENDS, PlayMode.fromName("NOT_A_MODE"))
  }
}