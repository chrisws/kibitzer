/*
 * kibitzer-mobile — sound asset validation.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package com.kibitzer.game

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards the sound effects in `app/src/main/res/raw`. Every effect named by
 * [GameSoundPlayer] must exist, and the synthesised WAV files must carry a
 * valid RIFF/WAVE header so SoundPool can decode them.
 */
class SoundAssetsTest {
  @Test
  fun everySoundConstantHasAnAsset() {
    val dir = rawDir()
    assertTrue("res/raw not found", dir.isDirectory)
    assertTrue(GameSoundPlayer.SOUND_FILES.isNotEmpty())
    for (name in GameSoundPlayer.SOUND_FILES) {
      assertTrue("$name missing", File(dir, name).isFile)
    }
  }

  @Test
  fun waveAssetsHaveValidHeaders() {
    val dir = rawDir()
    for (name in GameSoundPlayer.SOUND_FILES.filter { it.endsWith(".wav") }) {
      val bytes = File(dir, name).readBytes()
      assertTrue("$name too small", bytes.size > 44)
      assertEquals("RIFF", String(bytes.copyOfRange(0, 4)))
      assertEquals("WAVE", String(bytes.copyOfRange(8, 12)))
    }
  }

  private fun rawDir(): File {
    var dir = File("").absoluteFile
    while (true) {
      val candidate = File(dir, "src/main/res/raw")
      if (candidate.isDirectory) {
        return candidate
      }
      dir = dir.parentFile ?: return File("src/main/res/raw")
    }
  }
}