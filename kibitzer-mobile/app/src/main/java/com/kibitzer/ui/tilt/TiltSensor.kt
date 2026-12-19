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
package com.kibitzer.ui.tilt
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.kibitzer.game.tilt.TiltInput
import com.kibitzer.game.tilt.TiltVector
/**
 * Wraps the accelerometer so the screen only ever sees mapped [TiltVector]s.
 *
 * The listener stores raw values in volatile fields and [reading] maps them
 * through [TiltInput] against a caller supplied baseline. That keeps hardware
 * callbacks out of the composition: the game loop polls [reading] once per frame
 * instead of recomposing on every sensor event.
 */
class TiltSensor(private val manager: SensorManager) {
  @Volatile
  private var rawX = 0f
  @Volatile
  private var rawY = 0f
  @Volatile
  private var received = false
  private val listener = object : SensorEventListener {
    override fun onSensorChanged(event: SensorEvent) {
      if (event.values.size >= 2) {
        rawX = event.values[0]
        rawY = event.values[1]
        received = true
      }
    }
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) { }
  }
  /** True when the device actually has an accelerometer. */
  val isAvailable: Boolean
    get() = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null
  /** Begin delivering events. Does nothing when no accelerometer exists. */
  fun start() {
    val sensor = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
    manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
  }
  /** Stop delivering events. Safe to call more than once. */
  fun stop() {
    manager.unregisterListener(listener)
  }
  /** The current reading mapped against [neutral]. */
  fun reading(neutral: TiltInput.Neutral): TiltVector = TiltInput.map(rawX, rawY, neutral)
  /** The raw values right now, for use as a fresh baseline. */
  fun current(): TiltInput.Neutral = TiltInput.Neutral(rawX, rawY)
  /**
   * The raw values as a baseline, or null when no event has arrived yet.
   *
   * Callers use this to calibrate on the first real reading rather than on the
   * zero values the fields start with, which would pin an axis at full tilt.
   */
  fun calibrated(): TiltInput.Neutral? =
    if (received) TiltInput.Neutral(rawX, rawY) else null
}
