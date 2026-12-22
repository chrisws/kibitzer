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
  fun `sound files have a supported extension`() {
    for (sound in GameSoundPlayer.SOUND_FILES) {
      assertTrue(
        "Expected .mp3 or .wav but got: $sound",
        sound.endsWith(".mp3") || sound.endsWith(".wav"),
      )
    }
  }

  @Test
  fun `sound constants are non-empty`() {
    for (sound in GameSoundPlayer.SOUND_FILES) {
      assertTrue("Sound name should not be empty", sound.isNotEmpty())
    }
  }

  @Test
  fun `sound constants are unique`() {
    val sounds = GameSoundPlayer.SOUND_FILES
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

  @Test
  fun `tilt and hangman effects are registered`() {
    val expected = listOf(
      GameSoundPlayer.TILT_COIN,
      GameSoundPlayer.TILT_POTION,
      GameSoundPlayer.TILT_GEM,
      GameSoundPlayer.TILT_FOOD,
      GameSoundPlayer.TILT_GHOST,
      GameSoundPlayer.TILT_LEVEL,
      GameSoundPlayer.TILT_GAME_OVER,
      GameSoundPlayer.HANGMAN_CORRECT,
      GameSoundPlayer.HANGMAN_WRONG,
      GameSoundPlayer.HANGMAN_COLLAPSE,
      GameSoundPlayer.HANGMAN_WIN,
    )
    for (sound in expected) {
      assertTrue("$sound not registered", sound in GameSoundPlayer.SOUND_FILES)
    }
  }
}