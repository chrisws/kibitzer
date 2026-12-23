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
import com.kibitzer.ui.components.GameIcon
import com.kibitzer.ui.components.icon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameIconsTest {
  @Test
  fun `every game maps to an icon`() {
    for (game in Game.entries) {
      assertNotNull(game.icon())
    }
  }
  @Test
  fun `no two games share an icon`() {
    val icons = Game.entries.map { it.icon() }
    assertEquals(icons.size, icons.toSet().size)
  }
  @Test
  fun `icon mapping is stable across repeated calls`() {
    for (game in Game.entries) {
      assertEquals(game.icon(), game.icon())
    }
  }
  @Test
  fun `every icon is used by exactly one game`() {
    val used = Game.entries.map { it.icon() }.toSet()
    assertEquals(GameIcon.entries.toSet(), used)
  }
  @Test
  fun `known games map to their expected icons`() {
    assertEquals(GameIcon.CROWN, Game.PRESIDENT.icon())
    assertEquals(GameIcon.BUG, Game.BATTLE_BUGS.icon())
    assertEquals(GameIcon.ROCKET, Game.LUNAR_LANDER.icon())
  }
  @Test
  fun `icon count matches the game count`() {
    assertEquals(Game.entries.size, GameIcon.entries.size)
    assertTrue(Game.entries.size > 0)
  }
}