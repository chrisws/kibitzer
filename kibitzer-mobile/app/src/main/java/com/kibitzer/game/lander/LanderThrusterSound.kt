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
import kotlin.math.sin
import kotlin.random.Random

/**
 * Generates the thruster loop as 16-bit PCM.
 *
 * The rumble is synthesised rather than shipped as an audio asset: low-passed
 * noise for the hiss, plus a low sub tone for body. The tail is crossfaded into
 * the head so the loop point is seamless.
 *
 * Kept separate from the [AudioTrack] plumbing so the timbre can be unit
 * tested without an Android runtime.
 */
object ThrusterWaveform {
  const val SAMPLE_RATE = 22_050

  /** Loop length in samples (0.5 s). */
  const val LOOP_SAMPLES = 11_025

  /** Samples crossfaded at the loop point to hide the seam. */
  const val FADE_SAMPLES = 1_102

  /** One-pole low-pass coefficient; lower means more rumble, less hiss. */
  private const val LOW_PASS = 0.12f
  private const val NOISE_GAIN = 0.55f
  private const val SUB_GAIN = 0.35f
  private const val SUB_HZ = 55.0

  /** The loop as little-endian 16-bit PCM bytes. */
  fun pcm(seed: Long = 20261223L): ByteArray {
    val samples = generate(LOOP_SAMPLES, seed)
    val bytes = ByteArray(samples.size * 2)
    for (i in samples.indices) {
      val value = samples[i].toInt() and 0xFFFF
      bytes[i * 2] = (value and 0xFF).toByte()
      bytes[i * 2 + 1] = ((value ushr 8) and 0xFF).toByte()
    }
    return bytes
  }

  /** [samples] of audio, crossfaded so looping is seamless. */
  fun generate(
    samples: Int,
    seed: Long,
  ): ShortArray {
    val random = Random(seed)
    val raw = FloatArray(samples + FADE_SAMPLES)
    var filtered = 0f
    for (i in raw.indices) {
      val noise = random.nextFloat() * 2f - 1f
      filtered += LOW_PASS * (noise - filtered)
      val sub = sin(2.0 * PI * SUB_HZ * i / SAMPLE_RATE).toFloat()
      raw[i] = filtered * NOISE_GAIN + sub * SUB_GAIN
    }

    val out = ShortArray(samples)
    for (i in 0 until samples) {
      out[i] = clamp(raw[i])
    }
    // Overlap the tail onto the head so index 0 continues from the last sample.
    val fade = minOf(FADE_SAMPLES, samples)
    for (i in 0 until fade) {
      val t = i.toFloat() / fade
      out[i] = clamp(raw[i] * t + raw[samples + i] * (1f - t))
    }
    return out
  }

  private fun clamp(value: Float): Short {
    return (value.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
  }
}

/**
 * Continuous thruster rumble.
 *
 * Played on repeat while the thrusters fire, with the volume tracking the
 * thrust magnitude so gentle corrections are quieter than full burn.
 */
class LanderThrusterSound(context: Context) {
  private val track: AudioTrack? = createTrack()
  private var playing = false

  private fun createTrack(): AudioTrack? {
    return try {
      val pcm = ThrusterWaveform.pcm()
      val minBuffer =
        AudioTrack.getMinBufferSize(
          ThrusterWaveform.SAMPLE_RATE,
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
              .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
              .build(),
          )
          .setAudioFormat(
            AudioFormat
              .Builder()
              .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
              .setSampleRate(ThrusterWaveform.SAMPLE_RATE)
              .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
              .build(),
          )
          .setBufferSizeInBytes(maxOf(minBuffer, pcm.size * 2))
          .setTransferMode(AudioTrack.MODE_STATIC)
          .build()
      built.write(pcm, 0, pcm.size)
      built
    } catch (e: Exception) {
      // Audio is optional; the game must still run without it.
      null
    }
  }

  /** Starts or stops the rumble, scaling volume by [magnitude]. */
  fun update(
    thrusting: Boolean,
    magnitude: Float,
  ) {
    val track = track
    if (track == null || !thrusting || !SettingsManager.soundEffects) {
      stop()
      return
    }
    if (!playing) {
      try {
        track.stop()
        track.play()
        playing = true
      } catch (e: IllegalStateException) {
        return
      }
    }
    try {
      val volume = magnitude.coerceIn(0.15f, 1f)
      track.setVolume(volume)
    } catch (e: IllegalStateException) {
      // The track may have been released underneath us.
    }
  }

  private fun stop() {
    val track = track ?: return
    if (!playing) {
      return
    }
    try {
      track.pause()
      track.stop()
    } catch (e: IllegalStateException) {
      // Ignore.
    }
    playing = false
  }

  fun release() {
    stop()
    try {
      track?.release()
    } catch (e: IllegalStateException) {
      // Ignore.
    }
  }
}