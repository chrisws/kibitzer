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

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.kibitzer.R
import com.kibitzer.model.SettingsManager

/**
 * Manages game sound effects using [SoundPool] for low-latency playback.
 *
 * Sounds are loaded from `assets/sounds/` and can be played concurrently.
 */
class GameSoundPlayer(
  context: Context,
) {
  companion object {
    private const val MAX_SOUNDS = 10

    const val EXPLOSION_SMALL = "explosion_small.mp3"
    const val EXPLOSION_LARGE = "explosion_large.mp3"
    const val RADAR_ALERT = "radar_alert.mp3"
    const val RADAR_PING = "radar_ping.mp3"
    const val LASER = "laser.mp3"
    const val HIT = "hit.mp3"

    // Tilt game effects.
    const val TILT_COIN = "tilt_coin.wav"
    const val TILT_POTION = "tilt_potion.wav"
    const val TILT_GEM = "tilt_gem.wav"
    const val TILT_FOOD = "tilt_food.wav"
    const val TILT_GHOST = "tilt_ghost.wav"
    const val TILT_LEVEL = "tilt_level.wav"
    const val TILT_GAME_OVER = "tilt_gameover.wav"

    // Hangman effects.
    const val HANGMAN_CORRECT = "hangman_correct.wav"
    const val HANGMAN_WRONG = "hangman_wrong.wav"
    const val HANGMAN_COLLAPSE = "hangman_collapse.wav"
    const val HANGMAN_WIN = "hangman_win.wav"

    /** Every effect file name, used by the asset validation test. */
    val SOUND_FILES = listOf(
      EXPLOSION_SMALL,
      EXPLOSION_LARGE,
      RADAR_ALERT,
      RADAR_PING,
      LASER,
      HIT,
      TILT_COIN,
      TILT_POTION,
      TILT_GEM,
      TILT_FOOD,
      TILT_GHOST,
      TILT_LEVEL,
      TILT_GAME_OVER,
      HANGMAN_CORRECT,
      HANGMAN_WRONG,
      HANGMAN_COLLAPSE,
      HANGMAN_WIN,
    )
  }

  private val soundPool: SoundPool
  private val soundIds = mutableMapOf<String, Int>()
  private var loaded = false

  init {
    val attributes =
      AudioAttributes
        .Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    soundPool =
      SoundPool
        .Builder()
        .setMaxStreams(MAX_SOUNDS)
        .setAudioAttributes(attributes)
        .build()

    loadSounds(context)
  }

  private fun loadSounds(context: Context) {
    val resources =
      mapOf(
        EXPLOSION_SMALL to R.raw.explosion_small,
        EXPLOSION_LARGE to R.raw.explosion_large,
        RADAR_ALERT to R.raw.radar_alert,
        RADAR_PING to R.raw.radar_ping,
        LASER to R.raw.laser,
        HIT to R.raw.hit,
        TILT_COIN to R.raw.tilt_coin,
        TILT_POTION to R.raw.tilt_potion,
        TILT_GEM to R.raw.tilt_gem,
        TILT_FOOD to R.raw.tilt_food,
        TILT_GHOST to R.raw.tilt_ghost,
        TILT_LEVEL to R.raw.tilt_level,
        TILT_GAME_OVER to R.raw.tilt_gameover,
        HANGMAN_CORRECT to R.raw.hangman_correct,
        HANGMAN_WRONG to R.raw.hangman_wrong,
        HANGMAN_COLLAPSE to R.raw.hangman_collapse,
        HANGMAN_WIN to R.raw.hangman_win,
      )

    for ((name, resId) in resources) {
      val id = soundPool.load(context, resId, 1)
      soundIds[name] = id
    }
    loaded = true
  }

  fun playExplosionSmall(volume: Float = 0.7f) = play(EXPLOSION_SMALL, volume)

  fun playExplosionLarge(volume: Float = 0.7f) = play(EXPLOSION_LARGE, volume)

  fun playRadarAlert(volume: Float = 0.7f) = play(RADAR_ALERT, volume)

  fun playRadarPing(volume: Float = 0.7f) = play(RADAR_PING, volume)

  fun playLaser(volume: Float = 0.7f) = play(LASER, volume)

  fun playHit(volume: Float = 0.7f) = play(HIT, volume)

  fun playTiltCoin(volume: Float = 0.7f) = play(TILT_COIN, volume)

  fun playTiltPotion(volume: Float = 0.7f) = play(TILT_POTION, volume)

  fun playTiltGem(volume: Float = 0.7f) = play(TILT_GEM, volume)

  fun playTiltFood(volume: Float = 0.7f) = play(TILT_FOOD, volume)

  fun playTiltGhost(volume: Float = 0.7f) = play(TILT_GHOST, volume)

  fun playTiltLevel(volume: Float = 0.7f) = play(TILT_LEVEL, volume)

  fun playTiltGameOver(volume: Float = 0.8f) = play(TILT_GAME_OVER, volume)

  fun playHangmanCorrect(volume: Float = 0.6f) = play(HANGMAN_CORRECT, volume)

  fun playHangmanWrong(volume: Float = 0.6f) = play(HANGMAN_WRONG, volume)

  fun playHangmanCollapse(volume: Float = 0.8f) = play(HANGMAN_COLLAPSE, volume)

  fun playHangmanWin(volume: Float = 0.7f) = play(HANGMAN_WIN, volume)

  fun isReady(): Boolean = loaded

  private fun play(
    fileName: String,
    volume: Float,
  ) {
    if (!SettingsManager.soundEffects) return
    val id = soundIds[fileName] ?: return
    soundPool.play(id, volume, volume, 1, 0, 1.0f)
  }

  fun release() {
    soundPool.release()
    soundIds.clear()
    loaded = false
  }
}
