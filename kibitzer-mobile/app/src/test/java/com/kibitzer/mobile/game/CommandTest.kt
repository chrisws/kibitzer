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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CommandTest {
  @Test
  fun `fromPrefix CHAT`() {
    assertEquals(Command.CHAT, Command.fromPrefix("chat:"))
  }

  @Test
  fun `fromPrefix DEAL`() {
    assertEquals(Command.DEAL, Command.fromPrefix("deal:"))
  }

  @Test
  fun `fromPrefix EXCHANGE`() {
    assertEquals(Command.EXCHANGE, Command.fromPrefix("exch:"))
  }

  @Test
  fun `fromPrefix INIT`() {
    assertEquals(Command.INIT, Command.fromPrefix("init:"))
  }

  @Test
  fun `fromPrefix JOIN`() {
    assertEquals(Command.JOIN, Command.fromPrefix("join:"))
  }

  @Test
  fun `fromPrefix NICKNAME`() {
    assertEquals(Command.NICKNAME, Command.fromPrefix("nicn:"))
  }

  @Test
  fun `fromPrefix PICKUP`() {
    assertEquals(Command.PICKUP, Command.fromPrefix("picu:"))
  }

  @Test
  fun `fromPrefix PUTDOWN`() {
    assertEquals(Command.PUTDOWN, Command.fromPrefix("putd:"))
  }

  @Test
  fun `fromPrefix ROOM`() {
    assertEquals(Command.ROOM, Command.fromPrefix("room:"))
  }

  @Test
  fun `fromPrefix SHUFFLE`() {
    assertEquals(Command.SHUFFLE, Command.fromPrefix("shuf:"))
  }

  @Test
  fun `fromPrefix SKIP`() {
    assertEquals(Command.SKIP, Command.fromPrefix("skip:"))
  }

  @Test
  fun `fromPrefix GAME`() {
    assertEquals(Command.GAME, Command.fromPrefix("game:"))
  }

  @Test
  fun `fromPrefix BID`() {
    assertEquals(Command.BID, Command.fromPrefix("bid:"))
  }

  @Test
  fun `fromPrefix CHEAT`() {
    assertEquals(Command.CHEAT, Command.fromPrefix("cheat:"))
  }

  @Test
  fun `fromPrefix ASK`() {
    assertEquals(Command.ASK, Command.fromPrefix("ask:"))
  }

  @Test
  fun `fromPrefix unknown returns null`() {
    assertNull(Command.fromPrefix("xxxx:"))
  }

  @Test
  fun `fromPrefix empty string returns null`() {
    assertNull(Command.fromPrefix(""))
  }

  @Test
  fun `fromPrefix case sensitive`() {
    assertNull(Command.fromPrefix("CHAT:"))
    assertNull(Command.fromPrefix("Chat:"))
  }

  @Test
  fun `all commands have unique prefixes`() {
    val prefixes = Command.entries.map { it.prefix }
    assertEquals(prefixes.size, prefixes.toSet().size)
  }

  @Test
  fun `all commands have non-empty prefix`() {
    for (cmd in Command.entries) {
      assertNotNull(cmd.prefix)
      assertTrue(cmd.prefix.isNotEmpty())
      assertTrue(cmd.prefix.endsWith(":"))
    }
  }
}