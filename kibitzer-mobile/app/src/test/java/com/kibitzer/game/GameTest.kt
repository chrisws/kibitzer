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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
class GameTest {
  @Test
  fun `fromName PRESIDENT`() {
    assertEquals(Game.PRESIDENT, Game.fromName("PRESIDENT"))
  }
  @Test
  fun `fromName FREE`() {
    assertEquals(Game.FREE, Game.fromName("FREE"))
  }
  @Test
  fun `fromName CRAZY_EIGHTS`() {
    assertEquals(Game.CRAZY_EIGHTS, Game.fromName("CRAZY_EIGHTS"))
  }
  @Test
  fun `fromName CHEAT`() {
    assertEquals(Game.CHEAT, Game.fromName("CHEAT"))
  }
  @Test
  fun `fromName OLD_MAID`() {
    assertEquals(Game.OLD_MAID, Game.fromName("OLD_MAID"))
  }
  @Test
  fun `fromName GO_FISH`() {
    assertEquals(Game.GO_FISH, Game.fromName("GO_FISH"))
  }
  @Test
  fun `fromName is case insensitive`() {
    assertEquals(Game.PRESIDENT, Game.fromName("president"))
    assertEquals(Game.PRESIDENT, Game.fromName("President"))
    assertEquals(Game.CRAZY_EIGHTS, Game.fromName("crazy_eights"))
    assertEquals(Game.GO_FISH, Game.fromName("go_fish"))
  }
  @Test
  fun `fromName unknown returns null`() {
    assertNull(Game.fromName("NOT_A_GAME"))
    assertNull(Game.fromName(""))
    assertNull(Game.fromName("presidents"))
  }
  @Test
  fun `all games have minPlayers of 2`() {
    for (game in Game.entries) {
      if (game == Game.SOLITAIRE || game == Game.HANGMAN || game == Game.CALCULUS) continue
      assertEquals(2, game.minPlayers)
    }
  }
  @Test
  fun `all card games have maxPlayers of 6`() {
    for (game in Game.entries) {
      if (game == Game.BATTLE_BUGS || game == Game.SOLITAIRE ||
        game == Game.HANGMAN || game == Game.CALCULUS
      ) continue
      assertEquals(6, game.maxPlayers)
    }
  }
  @Test
  fun `all games have non-empty description`() {
    for (game in Game.entries) {
      assertTrue(game.description.isNotEmpty())
    }
  }
  @Test
  fun `there are exactly 10 games`() {
    assertEquals(10, Game.entries.size)
  }
  @Test
  fun `selectableGames excludes Cheat and Go Fish`() {
    assertTrue(Game.selectableGames.none { it == Game.CHEAT })
    assertTrue(Game.selectableGames.none { it == Game.GO_FISH })
  }
  @Test
  fun `selectableGames keeps the playable card games`() {
    assertTrue(Game.selectableGames.contains(Game.PRESIDENT))
    assertTrue(Game.selectableGames.contains(Game.FREE))
    assertTrue(Game.selectableGames.contains(Game.CRAZY_EIGHTS))
    assertTrue(Game.selectableGames.contains(Game.OLD_MAID))
  }
  @Test
  fun `selectableGames keeps single player games`() {
    assertTrue(Game.selectableGames.contains(Game.SOLITAIRE))
    assertTrue(Game.selectableGames.contains(Game.HANGMAN))
    assertTrue(Game.selectableGames.contains(Game.CALCULUS))
  }
  @Test
  fun `selectableGames is a subset of entries`() {
    assertTrue(Game.selectableGames.all { it in Game.entries })
    assertTrue(Game.selectableGames.size < Game.entries.size)
  }
}