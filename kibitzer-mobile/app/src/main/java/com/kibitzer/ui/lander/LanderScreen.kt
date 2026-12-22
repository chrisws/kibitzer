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
package com.kibitzer.ui.lander

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.kibitzer.game.lander.LanderGame
import com.kibitzer.game.lander.LanderInput
import com.kibitzer.game.lander.LanderPhysics
import com.kibitzer.game.lander.LanderSnapshot
import com.kibitzer.game.lander.LanderState
import com.kibitzer.game.lander.LanderStatus
import com.kibitzer.ui.components.BackButton
import kotlin.math.cos
import kotlin.math.sin

/**
 * Lunar Lander game screen with 3D wireframe rendering.
 *
 * The lander is rendered as a wireframe model with thrusters and legs.
 * The moon surface is rendered as a wireframe terrain.
 * Touch controls: left side rotates, right side thrusts.
 */
@Composable
fun LanderScreen(
  onBack: () -> Unit,
) {
  val game = remember { LanderGame() }
  var frame by remember { mutableIntStateOf(0) }
  val snapshot = remember(frame) { game.snapshot() }
  var thrusting by remember { mutableStateOf(false) }
  var rotatingLeft by remember { mutableStateOf(false) }
  var rotatingRight by remember { mutableStateOf(false) }

  LaunchedEffect(game) {
    while (true) {
      val now = withFrameNanos { it }
      val dt = 0.016f // ~60fps
      val input =
        LanderInput(
          thrust = thrusting,
          rotateLeft = rotatingLeft,
          rotateRight = rotatingRight,
        )
      game.step(input, dt)
      frame++
      kotlinx.coroutines.delay(16) // Wait for next frame
    }
  }

  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .background(Color.Black)
        .pointerInput(Unit) {
          detectTransformGestures { _, _, _, _ ->
            // Handle touch controls
          }
        },
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .padding(16.dp),
    ) {
      // HUD
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "Score: ${snapshot.score}",
          color = Color.Cyan,
          style = MaterialTheme.typography.bodyLarge,
        )
        Text(
          text = "Level: ${snapshot.level}",
          color = Color.Cyan,
          style = MaterialTheme.typography.bodyLarge,
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "Fuel: ${snapshot.state.fuel.toInt()}",
          color = if (snapshot.state.fuel > 20) Color.Green else Color.Red,
          style = MaterialTheme.typography.bodyLarge,
        )
        Text(
          text = "Speed: ${snapshot.state.speed.toInt()} m/s",
          color = if (snapshot.state.speed < LanderPhysics.MAX_SAFE_SPEED) Color.Green else Color.Red,
          style = MaterialTheme.typography.bodyLarge,
        )
      }

      // Game canvas
      Canvas(
        modifier =
          Modifier
            .fillMaxWidth()
            .weight(1f)
            .padding(vertical = 8.dp),
      ) {
        drawLunarLander(snapshot)
      }

      // Status message
      if (snapshot.message.isNotEmpty()) {
        Text(
          text = snapshot.message,
          color =
            when (snapshot.status) {
              LanderStatus.LANDED -> Color.Green
              LanderStatus.CRASHED -> Color.Red
              else -> Color.Yellow
            },
          style = MaterialTheme.typography.bodyLarge,
          modifier = Modifier.padding(vertical = 8.dp),
        )
      }

      // Controls
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Button(
          onClick = { rotatingLeft = true },
          modifier = Modifier.weight(1f),
        ) {
          Text("↶")
        }
        Button(
          onClick = { thrusting = true },
          modifier = Modifier.weight(1f),
        ) {
          Text("🔥")
        }
        Button(
          onClick = { rotatingRight = true },
          modifier = Modifier.weight(1f),
        ) {
          Text("↷")
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        BackButton(
          onClick = onBack,
          modifier = Modifier.weight(1f),
        )
        if (snapshot.status != LanderStatus.FLYING) {
          Button(
            onClick = {
              game.nextLevel()
              frame++
            },
            modifier = Modifier.weight(1f),
          ) {
            Text("Next Level")
          }
        }
      }
    }
  }
}

/**
 * Draws the lunar lander scene with 3D wireframe style.
 */
private fun DrawScope.drawLunarLander(snapshot: LanderSnapshot) {
  val state = snapshot.state
  val centerX = size.width / 2
  val centerY = size.height / 2

  // Scale: 1 meter = 10 pixels
  val scale = 10f

  // Draw moon surface (wireframe terrain)
  drawMoonSurface(centerX, centerY, scale)

  // Draw lander
  drawLander(state, centerX, centerY, scale)

  // Draw thrust flame if thrusting
  if (state.thrusting) {
    drawThrustFlame(state, centerX, centerY, scale)
  }
}

/**
 * Draws the moon surface as wireframe terrain.
 */
private fun DrawScope.drawMoonSurface(
  centerX: Float,
  centerY: Float,
  scale: Float,
) {
  val groundY = centerY + (LanderPhysics.GROUND_Y * scale)
  val wireColor = Color(0xFF808080) // Gray wireframe

  // Draw ground line
  drawLine(
    color = wireColor,
    start = Offset(0f, groundY),
    end = Offset(size.width, groundY),
    strokeWidth = 2f,
  )

  // Draw some terrain features (craters, hills)
  val path = Path()
  path.moveTo(0f, groundY)
  for (x in 0 until size.width.toInt() step 20) {
    val y = groundY + sin(x * 0.05f) * 5f
    path.lineTo(x.toFloat(), y)
  }
  drawPath(
    path = path,
    color = wireColor,
    style = Stroke(width = 1f),
  )
}

/**
 * Draws the lunar lander as a 3D wireframe model.
 */
private fun DrawScope.drawLander(
  state: LanderState,
  centerX: Float,
  centerY: Float,
  scale: Float,
) {
  val landerX = centerX + (state.x * scale)
  val landerY = centerY - (state.y * scale)
  val wireColor = Color.Cyan
  val angle = state.angle

  // Lander body (octagonal shape)
  val bodyPath = Path()
  val bodySize = LanderPhysics.LANDER_WIDTH * scale / 2

  // Draw octagon vertices
  for (i in 0 until 8) {
    val vertexAngle = (i * 2 * 3.14159f / 8) + angle
    val vx = landerX + bodySize * cos(vertexAngle)
    val vy = landerY + bodySize * sin(vertexAngle)
    if (i == 0) {
      bodyPath.moveTo(vx, vy)
    } else {
      bodyPath.lineTo(vx, vy)
    }
  }
  bodyPath.close()

  drawPath(
    path = bodyPath,
    color = wireColor,
    style = Stroke(width = 2f),
  )

  // Draw legs
  val legLength = LanderPhysics.LANDER_HEIGHT * scale / 2
  val leftLegX = landerX - bodySize * 0.7f
  val rightLegX = landerX + bodySize * 0.7f
  val legY = landerY + bodySize

  drawLine(
    color = wireColor,
    start = Offset(leftLegX, legY),
    end = Offset(leftLegX - legLength * 0.3f, legY + legLength),
    strokeWidth = 2f,
  )
  drawLine(
    color = wireColor,
    start = Offset(rightLegX, legY),
    end = Offset(rightLegX + legLength * 0.3f, legY + legLength),
    strokeWidth = 2f,
  )

  // Draw thruster nozzle
  val nozzleY = landerY - bodySize
  drawLine(
    color = wireColor,
    start = Offset(landerX - bodySize * 0.3f, nozzleY),
    end = Offset(landerX + bodySize * 0.3f, nozzleY),
    strokeWidth = 2f,
  )
}

/**
 * Draws the thrust flame effect.
 */
private fun DrawScope.drawThrustFlame(
  state: LanderState,
  centerX: Float,
  centerY: Float,
  scale: Float,
) {
  val landerX = centerX + (state.x * scale)
  val landerY = centerY - (state.y * scale)
  val flameColor = Color(0xFFFF6600) // Orange
  val bodySize = LanderPhysics.LANDER_WIDTH * scale / 2

  // Draw flame as a triangle pointing down
  val flamePath = Path()
  flamePath.moveTo(landerX - bodySize * 0.3f, landerY - bodySize)
  flamePath.lineTo(landerX + bodySize * 0.3f, landerY - bodySize)
  flamePath.lineTo(landerX, landerY - bodySize - 15f)
  flamePath.close()

  drawPath(
    path = flamePath,
    color = flameColor,
    style = Stroke(width = 2f),
  )
}