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

package com.kibitzer.mobile.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerTest {
  @Test
  fun `default nickname is session id with hash`() {
    val player = Player(42)
    assertEquals("#42", player.nickname)
  }

  @Test
  fun `nickname setter strips double quotes`() {
    val player = Player(1)
    player.nickname = "\"Alice\""
    assertEquals("Alice", player.nickname)
  }

  @Test
  fun `nickname setter strips multiple quotes`() {
    val player = Player(1)
    player.nickname = "\"Al\"ice\""
    assertEquals("Alice", player.nickname)
  }

  @Test
  fun `nickname setter allows normal names`() {
    val player = Player(1)
    player.nickname = "Bob"
    assertEquals("Bob", player.nickname)
  }

  @Test
  fun `name returns nickname in parentheses`() {
    val player = Player(1)
    player.nickname = "Alice"
    assertEquals("(Alice)", player.name())
  }

  @Test
  fun `name with default nickname`() {
    val player = Player(7)
    assertEquals("(#7)", player.name())
  }

  @Test
  fun `default slot is -1`() {
    val player = Player(1)
    assertEquals(-1, player.slot)
  }

  @Test
  fun `default points is 0`() {
    val player = Player(1)
    assertEquals(0, player.points)
  }

  @Test
  fun `default room is 0`() {
    val player = Player(1)
    assertEquals(0, player.room)
  }

  @Test
  fun `default state is LURK`() {
    val player = Player(1)
    assertEquals(PlayerState.LURK, player.state)
  }

  @Test
  fun `default isAi is false`() {
    val player = Player(1)
    assertFalse(player.isAi)
  }

  @Test
  fun `default hand is empty`() {
    val player = Player(1)
    assertEquals(0, player.hand.size)
  }

  @Test
  fun `toJson lurk player is not active`() {
    val player = Player(5)
    player.nickname = "Test"
    val json = player.toJson()
    assertTrue(json.contains("\"active\":false"))
    assertTrue(json.contains("\"sessionId\":5"))
    assertTrue(json.contains("\"nic\":\"Test\""))
    assertTrue(json.contains("\"ai\":false"))
  }

  @Test
  fun `toJson joined player is active`() {
    val player = Player(5)
    player.nickname = "Test"
    player.state = PlayerState.JOINED
    player.slot = 0
    val json = player.toJson()
    assertTrue(json.contains("\"active\":true"))
  }

  @Test
  fun `toJson dealt player is active`() {
    val player = Player(5)
    player.state = PlayerState.DEALT
    player.slot = 1
    val json = player.toJson()
    assertTrue(json.contains("\"active\":true"))
  }

  @Test
  fun `toJson ai player flag`() {
    val player = Player(5)
    player.isAi = true
    player.state = PlayerState.JOINED
    player.slot = 0
    val json = player.toJson()
    assertTrue(json.contains("\"ai\":true"))
  }

  @Test
  fun `toJson with slot -1 is not active even if joined`() {
    val player = Player(5)
    player.state = PlayerState.JOINED
    player.slot = -1
    val json = player.toJson()
    assertTrue(json.contains("\"active\":false"))
  }
}