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
import org.junit.Assert.assertTrue
import org.junit.Test

class GameSoundPlayerTest {
  @Test
  fun `all sound constants are mp3 files`() {
    val sounds =
      listOf(
        GameSoundPlayer.EXPLOSION_SMALL,
        GameSoundPlayer.EXPLOSION_LARGE,
        GameSoundPlayer.RADAR_ALERT,
        GameSoundPlayer.RADAR_PING,
        GameSoundPlayer.LASER,
        GameSoundPlayer.HIT,
      )
    for (sound in sounds) {
      assertTrue("Expected .mp3 but got: $sound", sound.endsWith(".mp3"))
    }
  }

  @Test
  fun `sound constants are non-empty`() {
    val sounds =
      listOf(
        GameSoundPlayer.EXPLOSION_SMALL,
        GameSoundPlayer.EXPLOSION_LARGE,
        GameSoundPlayer.RADAR_ALERT,
        GameSoundPlayer.RADAR_PING,
        GameSoundPlayer.LASER,
        GameSoundPlayer.HIT,
      )
    for (sound in sounds) {
      assertTrue("Sound name should not be empty", sound.isNotEmpty())
    }
  }

  @Test
  fun `sound constants are unique`() {
    val sounds =
      listOf(
        GameSoundPlayer.EXPLOSION_SMALL,
        GameSoundPlayer.EXPLOSION_LARGE,
        GameSoundPlayer.RADAR_ALERT,
        GameSoundPlayer.RADAR_PING,
        GameSoundPlayer.LASER,
        GameSoundPlayer.HIT,
      )
    assertEquals(sounds.size, sounds.toSet().size)
  }

  @Test
  fun `explosion small differs from explosion large`() {
    assertTrue(GameSoundPlayer.EXPLOSION_SMALL != GameSoundPlayer.EXPLOSION_LARGE)
  }

  @Test
  fun `radar alert differs from radar ping`() {
    assertTrue(GameSoundPlayer.RADAR_ALERT != GameSoundPlayer.RADAR_PING)
  }
}
