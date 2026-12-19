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
import android.content.Context
import android.hardware.SensorManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.kibitzer.game.tilt.TiltDifficulty
import com.kibitzer.game.tilt.TiltGame
import com.kibitzer.game.tilt.TiltInput
import com.kibitzer.game.tilt.TiltPhysics
import com.kibitzer.game.tilt.TiltSnapshot
import com.kibitzer.game.tilt.TiltStatus
import com.kibitzer.ui.components.BackButton
/**
 * Tilt game screen: tip the phone to roll the ball through the maze.
 *
 * A single [LaunchedEffect] owns the loop. It steps [TiltGame] once per frame
 * using the wall-clock gap since the previous frame, so the ball moves at the
 * same speed whatever the display refresh rate. The sensor is polled rather than
 * observed, which keeps hardware events out of the composition.
 *
 * The baseline is calibrated from the first real sensor reading, so whatever
 * angle the player starts at counts as level; the Level Phone button re-captures
 * it on demand.
 */
@Composable
fun TiltScreen(
  onBack: () -> Unit,
  initialDifficulty: TiltDifficulty = TiltDifficulty.DEFAULT,
) {
  val context = LocalContext.current
  val sensor = remember(context) {
    TiltSensor(context.getSystemService(Context.SENSOR_SERVICE) as SensorManager)
  }
  val game = remember(initialDifficulty) {
    TiltGame(difficulty = initialDifficulty, seed = System.currentTimeMillis())
  }
  var neutral by remember { mutableStateOf<TiltInput.Neutral?>(null) }
  var frame by remember { mutableIntStateOf(0) }
  val snapshot = remember(frame) { game.snapshot() }
  LaunchedEffect(sensor, game) {
    sensor.start()
    try {
      var last = withFrameNanos { it }
      while (true) {
        val now = withFrameNanos { it }
        val seconds = ((now - last) / 1_000_000_000.0).coerceIn(0.0, TiltPhysics.MAX_STEP)
        last = now
        val baseline = TiltInput.resolve(neutral, sensor.calibrated())
        if (baseline == null) {
          continue
        }
        if (neutral == null) {
          neutral = baseline
        }
        game.update(sensor.reading(baseline), seconds)
        frame++
      }
    } finally {
      sensor.stop()
    }
  }
  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = "Level ${snapshot.level}/${snapshot.totalLevels}",
        style = MaterialTheme.typography.titleMedium,
      )
      Text(
        text = "Score: ${snapshot.score}",
        style = MaterialTheme.typography.titleMedium,
      )
    }
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
      contentAlignment = Alignment.Center,
    ) {
      TiltCanvas(snapshot = snapshot, modifier = Modifier.fillMaxWidth())
      if (snapshot.status != TiltStatus.PLAYING) {
        TiltOverlay(
          snapshot = snapshot,
          onContinue = {
            game.advance()
            frame++
          },
          onRestart = {
            game.reset()
            frame++
          },
        )
      }
    }
    if (!sensor.isAvailable) {
      Text(
        text = "No accelerometer found, so the ball cannot be steered.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
      )
    }
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      BackButton(onClick = onBack, modifier = Modifier.weight(1f))
      OutlinedButton(
        onClick = { neutral = sensor.current() },
        modifier = Modifier.weight(1f),
      ) {
        Text("Level Phone")
      }
    }
  }
}
/** Shown over the board between levels and at the end of the game. */
@Composable
private fun TiltOverlay(
  snapshot: TiltSnapshot,
  onContinue: () -> Unit,
  onRestart: () -> Unit,
) {
  val won = snapshot.status == TiltStatus.WON
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(24.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Text(
      text = if (won) "You win!" else "Level ${snapshot.level} complete",
      style = MaterialTheme.typography.headlineMedium,
    )
    Text(
      text = "Score: ${snapshot.score}",
      style = MaterialTheme.typography.titleMedium,
    )
    Button(
      onClick = if (won) onRestart else onContinue,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Text(if (won) "Play Again" else "Continue")
    }
  }
}