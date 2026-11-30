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

package com.kibitzer.mobile.ui

import com.kibitzer.mobile.game.Game
import com.kibitzer.mobile.ui.screens.displayName
import com.kibitzer.mobile.ui.screens.rulesSections
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameRulesScreenTest {

  @Test
  fun `displayName replaces underscores with spaces`() {
    assertEquals("PRESIDENT", Game.PRESIDENT.displayName())
    assertEquals("FREE", Game.FREE.displayName())
    assertEquals("CRAZY_EIGHTS".replace("_", " "), Game.CRAZY_EIGHTS.displayName())
    assertEquals("CHEAT", Game.CHEAT.displayName())
    assertEquals("OLD_MAID".replace("_", " "), Game.OLD_MAID.displayName())
    assertEquals("GO_FISH".replace("_", " "), Game.GO_FISH.displayName())
  }

  @Test
  fun `rulesSections returns non-empty list for all games`() {
    for (game in Game.entries) {
      val sections = game.rulesSections()
      assertTrue(
        "Game ${game.name} should have rules sections",
        sections.isNotEmpty(),
      )
    }
  }

  @Test
  fun `rulesSections always includes Objective`() {
    for (game in Game.entries) {
      val sections = game.rulesSections()
      val titles = sections.map { it.first }
      assertTrue(
        "Game ${game.name} should have an Objective section",
        titles.contains("Objective"),
      )
    }
  }

  @Test
  fun `rulesSections always includes How to Play`() {
    for (game in Game.entries) {
      val sections = game.rulesSections()
      val titles = sections.map { it.first }
      assertTrue(
        "Game ${game.name} should have a How to Play section",
        titles.contains("How to Play"),
      )
    }
  }

  @Test
  fun `president rules include wild cards section`() {
    val sections = Game.PRESIDENT.rulesSections()
    val titles = sections.map { it.first }
    assertTrue(titles.contains("Wild Cards"))
  }

  @Test
  fun `president rules include clearing the pile section`() {
    val sections = Game.PRESIDENT.rulesSections()
    val titles = sections.map { it.first }
    assertTrue(titles.contains("Clearing the Pile"))
  }

  @Test
  fun `crazy eights rules include eights section`() {
    val sections = Game.CRAZY_EIGHTS.rulesSections()
    val titles = sections.map { it.first }
    assertTrue(titles.contains("Eights"))
  }

  @Test
  fun `cheat rules include bluffing section`() {
    val sections = Game.CHEAT.rulesSections()
    val titles = sections.map { it.first }
    assertTrue(titles.contains("Bluffing"))
  }

  @Test
  fun `old maid rules include losing section`() {
    val sections = Game.OLD_MAID.rulesSections()
    val titles = sections.map { it.first }
    assertTrue(titles.contains("Losing"))
  }

  @Test
  fun `go fish rules include sets section`() {
    val sections = Game.GO_FISH.rulesSections()
    val titles = sections.map { it.first }
    assertTrue(titles.contains("Sets"))
  }

  @Test
  fun `free game does not have wild cards section`() {
    val sections = Game.FREE.rulesSections()
    val titles = sections.map { it.first }
    assertFalse(titles.contains("Wild Cards"))
  }

  @Test
  fun `all rule bodies are non-empty`() {
    for (game in Game.entries) {
      for ((title, body) in game.rulesSections()) {
        assertTrue(
          "Game ${game.name} section '$title' should have non-empty body",
          body.isNotBlank(),
        )
      }
    }
  }

  @Test
  fun `all section titles are unique per game`() {
    for (game in Game.entries) {
      val titles = game.rulesSections().map { it.first }
      assertEquals(
        "Game ${game.name} should have unique section titles",
        titles.size,
        titles.toSet().size,
      )
    }
  }
}