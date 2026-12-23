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
  fun `fromName TILT`() {
    assertEquals(Game.TILT, Game.fromName("TILT"))
    assertEquals(Game.TILT, Game.fromName("tilt"))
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
      if (game.kind.isSinglePlayer) continue
      assertEquals(2, game.minPlayers)
    }
  }
  @Test
  fun `all card games have maxPlayers of 6`() {
    for (game in Game.entries) {
      if (game == Game.BATTLE_BUGS || game.kind.isSinglePlayer) continue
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
  fun `there are exactly 12 games`() {
    assertEquals(12, Game.entries.size)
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
    assertTrue(Game.selectableGames.contains(Game.TILT))
  }
  @Test
  fun `selectableGames is a subset of entries`() {
    assertTrue(Game.selectableGames.all { it in Game.entries })
    assertTrue(Game.selectableGames.size < Game.entries.size)
  }
  @Test
  fun `every game has a kind`() {
    for (game in Game.entries) {
      assertNotNull(game.kind)
    }
  }
  @Test
  fun `singlePlayerGames matches the kind discriminator`() {
    assertEquals(Game.entries.filter { it.kind.isSinglePlayer }.toSet(), Game.singlePlayerGames.toSet())
    assertTrue(Game.singlePlayerGames.all { it.kind.isSinglePlayer })
  }
  @Test
  fun `tilt is single player`() {
    assertEquals(GameKind.TILT, Game.TILT.kind)
    assertTrue(Game.TILT.kind.isSinglePlayer)
    assertEquals(1, Game.TILT.minPlayers)
    assertEquals(1, Game.TILT.maxPlayers)
  }
  @Test
  fun `card games are not single player`() {
    assertFalse(Game.PRESIDENT.kind.isSinglePlayer)
    assertFalse(Game.FREE.kind.isSinglePlayer)
    assertFalse(Game.CRAZY_EIGHTS.kind.isSinglePlayer)
    assertFalse(Game.OLD_MAID.kind.isSinglePlayer)
    assertFalse(Game.CHEAT.kind.isSinglePlayer)
    assertFalse(Game.GO_FISH.kind.isSinglePlayer)
  }
  @Test
  fun `battle bugs is not single player`() {
    assertEquals(GameKind.BATTLE_BUGS, Game.BATTLE_BUGS.kind)
    assertFalse(Game.BATTLE_BUGS.kind.isSinglePlayer)
  }
  @Test
  fun `solitaire hangman and calculus are single player`() {
    assertTrue(Game.SOLITAIRE.kind.isSinglePlayer)
    assertTrue(Game.HANGMAN.kind.isSinglePlayer)
    assertTrue(Game.CALCULUS.kind.isSinglePlayer)
  }
  @Test
  fun `friendsGames excludes single player games`() {
    assertTrue(Game.friendsGames.none { it.kind.isSinglePlayer })
  }
  @Test
  fun `friendsGames excludes games with minPlayers of 1`() {
    assertTrue(Game.friendsGames.none { it.minPlayers == 1 })
  }
  @Test
  fun `friendsGames excludes Cheat and Go Fish`() {
    assertTrue(Game.friendsGames.none { it == Game.CHEAT })
    assertTrue(Game.friendsGames.none { it == Game.GO_FISH })
  }
  @Test
  fun `friendsGames keeps the playable card games and battle bugs`() {
    assertTrue(Game.friendsGames.contains(Game.PRESIDENT))
    assertTrue(Game.friendsGames.contains(Game.FREE))
    assertTrue(Game.friendsGames.contains(Game.CRAZY_EIGHTS))
    assertTrue(Game.friendsGames.contains(Game.OLD_MAID))
    assertTrue(Game.friendsGames.contains(Game.BATTLE_BUGS))
  }
  @Test
  fun `friendsGames is a subset of selectableGames`() {
    assertTrue(Game.friendsGames.all { it in Game.selectableGames })
  }
  @Test
  fun `friendsPlayable false set matches the single player games`() {
    val notFriends = Game.entries.filter { !it.friendsPlayable }.toSet()
    assertEquals(Game.singlePlayerGames.toSet(), notFriends)
  }
}