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

package com.kibitzer.game.lander

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.kibitzer.model.SettingsManager
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Synthesises the crash boom as 16-bit PCM.
 *
 * A short, sharp impact: a fast attack into an exponential decay, carrying
 * low-passed noise for the debris hiss over a downward-sweeping sub tone for
 * the body of the blast. Generated rather than shipped as an asset so the
 * timbre can be unit tested without an Android runtime.
 */
object CrashWaveform {
  const val SAMPLE_RATE = 22_050

  /** Length of the one-shot in seconds. */
  const val DURATION_SECONDS = 1.2

  /** Total samples in the boom. */
  const val SAMPLES = (SAMPLE_RATE * DURATION_SECONDS).toInt()

  /** One-pole low-pass coefficient; lower means more thump, less hiss. */
  private const val LOW_PASS = 0.18f
  private const val NOISE_GAIN = 0.8f
  private const val SUB_GAIN = 0.6f
  private const val SUB_START_HZ = 120.0
  private const val SUB_END_HZ = 35.0

  /** Exponential decay rate; higher fades faster. */
  private const val DECAY = 4.5f

  /** Attack time in seconds before the decay begins. */
  private const val ATTACK_SECONDS = 0.008

  /** The boom as little-endian 16-bit PCM bytes. */
  fun pcm(seed: Long = 20261223L): ByteArray {
    val samples = generate(SAMPLES, seed)
    val bytes = ByteArray(samples.size * 2)
    for (i in samples.indices) {
      val value = samples[i].toInt() and 0xFFFF
      bytes[i * 2] = (value and 0xFF).toByte()
      bytes[i * 2 + 1] = ((value ushr 8) and 0xFF).toByte()
    }
    return bytes
  }

  /** [samples] of crash audio with a sharp attack and exponential decay. */
  fun generate(
    samples: Int,
    seed: Long,
  ): ShortArray {
    val random = Random(seed)
    val out = ShortArray(samples)
    var filtered = 0f
    var phase = 0.0
    for (i in 0 until samples) {
      val t = i / SAMPLE_RATE.toDouble()
      val attack = min(1.0, t / ATTACK_SECONDS)
      val envelope = (attack * exp(-DECAY * t)).toFloat()

      // Low-passed noise for the debris hiss.
      val noise = random.nextFloat() * 2f - 1f
      filtered += LOW_PASS * (noise - filtered)

      // Sub tone sweeping downward for the body of the blast.
      val hz = SUB_START_HZ + (SUB_END_HZ - SUB_START_HZ) * (t / DURATION_SECONDS)
      phase += 2.0 * PI * hz / SAMPLE_RATE
      val sub = sin(phase).toFloat()

      out[i] = clamp((filtered * NOISE_GAIN + sub * SUB_GAIN) * envelope)
    }
    return out
  }

  private fun clamp(value: Float): Short {
    return (value.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
  }
}

/**
 * One-shot crash boom.
 *
 * Played a single time at the moment of impact; not looped. Audio is optional
 * and the game must still run when no [AudioTrack] can be created.
 */
class LanderCrashSound(context: Context) {
  private val track: AudioTrack? = createTrack()

  private fun createTrack(): AudioTrack? {
    return try {
      val pcm = CrashWaveform.pcm()
      val minBuffer =
        AudioTrack.getMinBufferSize(
          CrashWaveform.SAMPLE_RATE,
          AudioFormat.CHANNEL_OUT_MONO,
          AudioFormat.ENCODING_PCM_16BIT,
        )
      val built =
        AudioTrack
          .Builder()
          .setAudioAttributes(
            AudioAttributes
              .Builder()
              .setUsage(AudioAttributes.USAGE_GAME)
              .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
              .build(),
          )
          .setAudioFormat(
            AudioFormat
              .Builder()
              .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
              .setSampleRate(CrashWaveform.SAMPLE_RATE)
              .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
              .build(),
          )
          .setBufferSizeInBytes(maxOf(minBuffer, pcm.size))
          .setTransferMode(AudioTrack.MODE_STATIC)
          .build()
      built.write(pcm, 0, pcm.size)
      built
    } catch (e: Exception) {
      // Audio is optional; the game must still run without it.
      null
    }
  }

  /** Plays the crash boom once. */
  fun play() {
    val track = track ?: return
    if (!SettingsManager.soundEffects) {
      return
    }
    try {
      track.stop()
      track.setVolume(1f)
      track.play()
    } catch (e: IllegalStateException) {
      // The track may have been released underneath us.
    }
  }

  fun release() {
    try {
      track?.release()
    } catch (e: IllegalStateException) {
      // Ignore.
    }
  }
}