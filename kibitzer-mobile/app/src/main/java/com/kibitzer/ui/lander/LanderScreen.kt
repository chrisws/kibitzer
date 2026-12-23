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
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.kibitzer.game.lander.ExplosionParticle
import com.kibitzer.game.lander.LanderCrashSound
import com.kibitzer.game.lander.LanderExplosion
import com.kibitzer.game.lander.LanderGame
import com.kibitzer.game.lander.LanderInput
import com.kibitzer.game.lander.LanderPhysics
import com.kibitzer.game.lander.LanderSnapshot
import com.kibitzer.game.lander.LanderState
import com.kibitzer.game.lander.LanderStatus
import com.kibitzer.game.lander.LanderThrusterSound
import com.kibitzer.ui.components.BackButton
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.sqrt

private const val MAX_DRAG_PX = 140f

/** Visual scale applied to the lander airframe. */
private const val LANDER_SCALE = 2f

/** Nixon's prepared statement, shown beneath the message if the landing fails. */
private const val NIXON_SPEECH =
  "\"Fate has ordained that the men who went to the moon to explore in peace " +
    "will stay on the moon to rest in peace.\" — President Richard Nixon, July 1969"

/** Armstrong's words, shown beneath the message on a safe landing. */
private const val MOON_QUOTE =
  "\"That's one small step for man, one giant leap for mankind.\" " +
    "— Neil Armstrong, July 1969"

/**
 * Lunar Lander screen.
 *
 * The camera tracks the lander horizontally so the terrain scrolls past.
 * Thrusters are aimed with the on-screen pad (hold a direction to fire it) or,
 * for fine control, by dragging anywhere on the play area. The airframe swings
 * to face the thrust while the exhaust plume streams out behind. A crash
 * detonates the lander in a burst of fire.
 */
@Composable
fun LanderScreen(
  onBack: () -> Unit,
) {
  val context = LocalContext.current
  val game = remember { LanderGame() }
  val thruster = remember { LanderThrusterSound(context) }
  val crash = remember { LanderCrashSound(context) }
  var frame by remember { mutableIntStateOf(0) }
  var drag by remember { mutableStateOf(Offset.Zero) }
  var cameraX by remember { mutableStateOf(0f) }
  var thrustUp by remember { mutableStateOf(false) }
  var thrustDown by remember { mutableStateOf(false) }
  var thrustLeft by remember { mutableStateOf(false) }
  var thrustRight by remember { mutableStateOf(false) }
  var explosion by remember { mutableStateOf<List<ExplosionParticle>>(emptyList()) }
  var explosionActive by remember { mutableStateOf(false) }
  var explosionSpawned by remember { mutableStateOf(false) }
  var flash by remember { mutableStateOf(0f) }
  var celebration by remember { mutableStateOf(0f) }
  val snapshot = remember(frame) { game.snapshot() }

  DisposableEffect(thruster, crash) {
    onDispose {
      thruster.release()
      crash.release()
    }
  }

  LaunchedEffect(game, thruster) {
    var last = withFrameNanos { it }
    while (true) {
      withFrameNanos { now ->
        val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
        last = now

        // Combine the thruster pad (digital) with the drag vector (analogue).
        val padX = (if (thrustRight) 1f else 0f) - (if (thrustLeft) 1f else 0f)
        val padY = (if (thrustUp) 1f else 0f) - (if (thrustDown) 1f else 0f)
        val dragLength = sqrt(drag.x * drag.x + drag.y * drag.y)
        val dragMagnitude = (dragLength / MAX_DRAG_PX).coerceIn(0f, 1f)
        val dragX = if (dragLength > 0f) drag.x / dragLength * dragMagnitude else 0f
        val dragY = if (dragLength > 0f) -drag.y / dragLength * dragMagnitude else 0f
        val inputX = padX + dragX
        val inputY = padY + dragY

        game.step(LanderInput(inputX, inputY), dt)
        val state = game.snapshot().state
        val flying = game.snapshot().status == LanderStatus.FLYING
        cameraX += (state.x - cameraX) * 0.12f

        val magnitude = sqrt(inputX * inputX + inputY * inputY).coerceIn(0f, 1f)
        thruster.update(flying && magnitude > LanderPhysics.THRUST_DEADZONE, magnitude)

        // Detonate once, at the moment of crash.
        if (game.snapshot().status == LanderStatus.CRASHED && !explosionSpawned) {
          explosionSpawned = true
          explosionActive = true
          explosion = LanderExplosion.spawn(state.x, state.y, System.nanoTime())
          flash = 1f
          crash.play()
        }
        if (explosionActive) {
          explosion = LanderExplosion.step(explosion, dt)
          flash = (flash - dt * 4f).coerceAtLeast(0f)
          if (explosion.isEmpty()) {
            explosionActive = false
          }
        }
        if (game.snapshot().status == LanderStatus.LANDED) {
          celebration += dt
        }
        frame++
      }
    }
  }

  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .background(Color.Black)
        .padding(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = "Score: ${snapshot.score}",
        color = Color.Cyan,
        style = MaterialTheme.typography.bodyMedium,
      )
      Text(
        text = "Level: ${snapshot.level}",
        color = Color.Cyan,
        style = MaterialTheme.typography.bodyMedium,
      )
    }
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = "Fuel: ${snapshot.state.fuel.toInt()}",
        color = if (snapshot.state.fuel > 20) Color.Green else Color.Red,
        style = MaterialTheme.typography.bodyMedium,
      )
      Text(
        text = "Speed: ${snapshot.state.speed.toInt()} m/s",
        color = if (snapshot.state.speed < LanderPhysics.MAX_SAFE_SPEED) {
          Color.Green
        } else {
          Color.Red
        },
        style = MaterialTheme.typography.bodyMedium,
      )
    }

    Box(
      modifier =
        Modifier
          .fillMaxWidth()
          .weight(1f),
    ) {
      Canvas(
        modifier =
          Modifier
            .fillMaxSize()
            .padding(vertical = 8.dp)
            .pointerInput(Unit) {
              detectDragGestures(
                onDragStart = { drag = Offset.Zero },
                onDrag = { change, amount ->
                  change.consume()
                  drag += amount
                },
                onDragEnd = { drag = Offset.Zero },
                onDragCancel = { drag = Offset.Zero },
              )
            },
      ) {
        drawLunarScene(game, snapshot, cameraX, frame, explosion, explosionActive, flash, celebration)
      }

      if (snapshot.message.isNotEmpty()) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.align(Alignment.Center),
        ) {
          Text(
            text = snapshot.message,
            color =
              when (snapshot.status) {
                LanderStatus.LANDED -> Color.Green
                LanderStatus.CRASHED -> Color.Red
                else -> Color.Yellow
              },
            style = MaterialTheme.typography.headlineSmall,
            modifier =
              Modifier
                .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                .padding(horizontal = 16.dp, vertical = 8.dp),
          )
          val quote =
            when (snapshot.status) {
              LanderStatus.CRASHED -> NIXON_SPEECH
              LanderStatus.LANDED -> MOON_QUOTE
              else -> null
            }
          if (quote != null) {
            Text(
              text = quote,
              color = Color.White,
              style = MaterialTheme.typography.bodyMedium,
              modifier =
                Modifier
                  .padding(top = 8.dp)
                  .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                  .padding(horizontal = 16.dp, vertical = 8.dp),
            )
          }
        }
      }
    }

    ThrusterPad(
      up = thrustUp,
      down = thrustDown,
      left = thrustLeft,
      right = thrustRight,
      onUp = { thrustUp = it },
      onDown = { thrustDown = it },
      onLeft = { thrustLeft = it },
      onRight = { thrustRight = it },
    )

    Text(
      text = "Hold the pad to steer, or drag to aim",
      color = Color.Gray,
      style = MaterialTheme.typography.bodySmall,
      modifier = Modifier.padding(vertical = 4.dp),
    )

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
            game.reset()
            explosionActive = false
            explosionSpawned = false
            explosion = emptyList()
            flash = 0f
            celebration = 0f
            frame++
          },
          modifier = Modifier.weight(1f),
          contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
        ) {
          Text(
            text = "Restart",
            maxLines = 1,
            softWrap = false,
            style = MaterialTheme.typography.labelSmall,
          )
        }
        Button(
          onClick = {
            game.nextLevel()
            explosionActive = false
            explosionSpawned = false
            explosion = emptyList()
            flash = 0f
            celebration = 0f
            frame++
          },
          modifier = Modifier.weight(1f),
          contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
        ) {
          Text(
            text = "Next Level",
            maxLines = 1,
            softWrap = false,
            style = MaterialTheme.typography.labelSmall,
          )
        }
      }
    }
  }
}

/**
 * A directional thruster pad. Each button fires while held; [onHoldChange]
 * reports the pressed state so the game loop can apply thrust.
 */
@Composable
private fun ThrusterPad(
  up: Boolean,
  down: Boolean,
  left: Boolean,
  right: Boolean,
  onUp: (Boolean) -> Unit,
  onDown: (Boolean) -> Unit,
  onLeft: (Boolean) -> Unit,
  onRight: (Boolean) -> Unit,
) {
  val buttonSize = 52.dp
  Column(
    modifier = Modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      Spacer(Modifier.size(buttonSize))
      ThrusterButton("▲", up, Modifier.size(buttonSize)) { onUp(it) }
      Spacer(Modifier.size(buttonSize))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      ThrusterButton("◀", left, Modifier.size(buttonSize)) { onLeft(it) }
      Spacer(Modifier.size(buttonSize))
      ThrusterButton("▶", right, Modifier.size(buttonSize)) { onRight(it) }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      Spacer(Modifier.size(buttonSize))
      ThrusterButton("▼", down, Modifier.size(buttonSize)) { onDown(it) }
      Spacer(Modifier.size(buttonSize))
    }
  }
}

/** A single hold-to-fire thruster button. */
@Composable
private fun ThrusterButton(
  label: String,
  active: Boolean,
  modifier: Modifier = Modifier,
  onHoldChange: (Boolean) -> Unit,
) {
  Box(
    contentAlignment = Alignment.Center,
    modifier =
      modifier
        .background(
          color = if (active) Color(0xFF2E7D32) else Color(0xFF1C262B),
          shape = RoundedCornerShape(10.dp),
        )
        .pointerInput(Unit) {
          awaitPointerEventScope {
            while (true) {
              val event = awaitPointerEvent()
              onHoldChange(event.changes.any { it.pressed })
            }
          }
        },
  ) {
    Text(
      text = label,
      color = if (active) Color.White else Color(0xFFB0BEC5),
      style = MaterialTheme.typography.titleMedium,
    )
  }
}

/** Draws stars, terrain, lander (or explosion) for one frame. */
private fun DrawScope.drawLunarScene(
  game: LanderGame,
  snapshot: LanderSnapshot,
  cameraX: Float,
  frame: Int,
  explosion: List<ExplosionParticle>,
  explosionActive: Boolean,
  flash: Float,
  celebration: Float,
) {
  val scale = size.width / 70f
  val baseline = size.height * 0.75f

  drawStars()
  drawTerrain(game, cameraX, scale, baseline)
  if (explosionActive) {
    drawExplosion(explosion, cameraX, scale, baseline)
    if (flash > 0f) {
      drawFlash(snapshot.state, cameraX, scale, baseline, flash)
    }
  } else {
    drawLander(snapshot.state, cameraX, scale, baseline, frame)
    if (snapshot.status == LanderStatus.LANDED && celebration > 0f) {
      drawCelebration(game, snapshot, cameraX, scale, baseline, celebration, frame)
    }
  }
}

private fun DrawScope.drawStars() {
  for (i in 0 until 60) {
    val x = ((i * 137) % size.width.toInt()).toFloat()
    val y = ((i * 71) % (size.height.toInt() * 3 / 4)).toFloat()
    drawCircle(
      color = Color.White.copy(alpha = 0.5f + (i % 5) * 0.1f),
      radius = if (i % 7 == 0) 1.6f else 0.9f,
      center = Offset(x, y),
    )
  }
}

/**
 * Samples the terrain across the visible world range and fills it as a solid
 * vector silhouette with a bright crest line.
 */
private fun DrawScope.drawTerrain(
  game: LanderGame,
  cameraX: Float,
  scale: Float,
  baseline: Float,
) {
  val halfWorld = size.width / 2f / scale
  val startWorld = cameraX - halfWorld - 2f
  val endWorld = cameraX + halfWorld + 2f
  val stepWorld = 2f / scale

  val fill = Path()
  val crest = Path()
  var worldX = startWorld
  var first = true
  while (worldX <= endWorld) {
    val screenX = size.width / 2f + (worldX - cameraX) * scale
    val screenY = baseline - game.terrainHeightAt(worldX) * scale
    if (first) {
      fill.moveTo(screenX, screenY)
      crest.moveTo(screenX, screenY)
      first = false
    } else {
      fill.lineTo(screenX, screenY)
      crest.lineTo(screenX, screenY)
    }
    worldX += stepWorld
  }

  val lastX = size.width / 2f + (endWorld - cameraX) * scale
  val lastY = baseline - game.terrainHeightAt(endWorld) * scale
  fill.lineTo(lastX, lastY)
  fill.lineTo(size.width, size.height)
  fill.lineTo(0f, size.height)
  fill.close()

  drawPath(
    path = fill,
    brush =
      Brush.verticalGradient(
        colors = listOf(Color(0xFF6E6E78), Color(0xFF2A2A30), Color(0xFF141418)),
        startY = baseline - 40f,
        endY = size.height,
      ),
  )
  drawPath(
    path = crest,
    color = Color(0xFFB8B8C4),
    style = Stroke(width = 2f),
  )
}

/**
 * Draws an Apollo-style lander: gold-foil descent stage, ascent stage with
 * window, four legs with footpads, and a descent engine nozzle. The whole
 * airframe is drawn at [LANDER_SCALE] times its base size.
 */
private fun DrawScope.drawLander(
  state: LanderState,
  cameraX: Float,
  scale: Float,
  baseline: Float,
  frame: Int,
) {
  val screenX = size.width / 2f + (state.x - cameraX) * scale
  val screenY = baseline - state.y * scale

  translate(screenX, screenY) {
    scale(LANDER_SCALE, Offset.Zero) {
      rotate(state.angle * 180f / PI.toFloat(), Offset.Zero) {
        if (state.thrusting) {
          drawExhaust(frame)
        }

        // Legs
        val legColor = Color(0xFF9E9E9E)
        drawLine(
          color = legColor,
          start = Offset(-9f, 8f),
          end = Offset(-17f, 20f),
          strokeWidth = 2f,
        )
        drawLine(
          color = legColor,
          start = Offset(9f, 8f),
          end = Offset(17f, 20f),
          strokeWidth = 2f,
        )
        drawLine(
          color = legColor,
          start = Offset(-20f, 20f),
          end = Offset(-14f, 20f),
          strokeWidth = 3f,
        )
        drawLine(
          color = legColor,
          start = Offset(14f, 20f),
          end = Offset(20f, 20f),
          strokeWidth = 3f,
        )

        // Descent engine nozzle
        val nozzle = Path()
        nozzle.moveTo(-5f, 13f)
        nozzle.lineTo(5f, 13f)
        nozzle.lineTo(3.5f, 21f)
        nozzle.lineTo(-3.5f, 21f)
        nozzle.close()
        drawPath(nozzle, Color(0xFF616161))
        drawPath(nozzle, Color(0xFFBDBDBD), style = Stroke(width = 1.5f))

        // Descent stage: gold foil octagon
        val descent = Path()
        for (i in 0 until 8) {
          val a = (i * PI.toFloat() / 4f) + PI.toFloat() / 8f
          val px = 13f * kotlin.math.cos(a)
          val py = 3f + 11f * kotlin.math.sin(a)
          if (i == 0) {
            descent.moveTo(px, py)
          } else {
            descent.lineTo(px, py)
          }
        }
        descent.close()
        drawPath(descent, Color(0xFFD4A017))
        drawPath(descent, Color(0xFF8D6E00), style = Stroke(width = 1.5f))

        // Ascent stage
        val ascent = Path()
        ascent.moveTo(-9f, -13f)
        ascent.lineTo(9f, -13f)
        ascent.lineTo(11f, -1f)
        ascent.lineTo(-11f, -1f)
        ascent.close()
        drawPath(ascent, Color(0xFFB0BEC5))
        drawPath(ascent, Color(0xFF546E7A), style = Stroke(width = 1.5f))

        // Window
        drawCircle(Color(0xFF263238), radius = 3.5f, center = Offset(0f, -7f))
        drawCircle(Color(0xFF80DEEA), radius = 3.5f, center = Offset(0f, -7f), style = Stroke(width = 1f))

        // RCS blocks
        drawRect(Color(0xFF78909C), topLeft = Offset(-14f, -10f), size = Size(5f, 5f))
        drawRect(Color(0xFF78909C), topLeft = Offset(9f, -10f), size = Size(5f, 5f))
      }
    }
  }
}

/**
 * Exhaust plume: a flickering core plus scattered particles, streamed opposite
 * to the thrust direction (which is local "up", so the plume falls downward).
 */
private fun DrawScope.drawExhaust(
  frame: Int,
) {
  val flicker = 0.7f + 0.3f * sin(frame * 0.9f)
  val length = 26f * flicker

  val core = Path()
  core.moveTo(-4f, 21f)
  core.lineTo(4f, 21f)
  core.lineTo(0f, 21f + length)
  core.close()
  drawPath(
    core,
    brush =
      Brush.verticalGradient(
        colors = listOf(Color(0xFFFFF176), Color(0xFFFF9800), Color(0x00E64A19)),
        startY = 21f,
        endY = 21f + length,
      ),
  )

  for (i in 0 until 10) {
    val spread = ((i * 37 + frame * 13) % 21) - 10
    val drop = ((i * 53 + frame * 29) % 34).toFloat()
    val alpha = (1f - drop / 34f).coerceIn(0f, 1f)
    drawCircle(
      color = Color(0xFFFFB74D).copy(alpha = alpha * 0.8f),
      radius = 1.6f,
      center = Offset(spread * 0.4f, 22f + drop),
    )
  }
}

/** Draws the crash fireball: one glowing circle per live particle. */
private fun DrawScope.drawExplosion(
  particles: List<ExplosionParticle>,
  cameraX: Float,
  scale: Float,
  baseline: Float,
) {
  for (p in particles) {
    val screenX = size.width / 2f + (p.x - cameraX) * scale
    val screenY = baseline - p.y * scale
    val t = (p.life / p.maxLife).coerceIn(0f, 1f)
    val heat = (p.heat * t).coerceIn(0f, 1f)
    drawCircle(
      color = fireColor(heat, t),
      radius = p.size * scale,
      center = Offset(screenX, screenY),
    )
  }
}

/** The initial white-hot flash, expanding and fading as it decays. */
private fun DrawScope.drawFlash(
  state: LanderState,
  cameraX: Float,
  scale: Float,
  baseline: Float,
  flash: Float,
) {
  val screenX = size.width / 2f + (state.x - cameraX) * scale
  val screenY = baseline - state.y * scale
  val radius = 20f + (1f - flash) * 70f
  drawCircle(
    color = Color(0xFFFFF59D).copy(alpha = flash),
    radius = radius,
    center = Offset(screenX, screenY),
  )
}

/** Maps fire [heat] (1 = white-hot, 0 = deep red) and [alpha] to a colour. */
private fun fireColor(
  heat: Float,
  alpha: Float,
): Color {
  val r = 1f
  val g = heat * 0.85f
  val b = heat * heat * 0.4f
  return Color(r, g, b, alpha.coerceIn(0f, 1f))
}

/**
 * Celebration on a safe landing: an astronaut walks out from under the lander,
 * plants a flag a little way off, then paces back and forth. [celebration]
 * counts the seconds elapsed since touchdown.
 */
private fun DrawScope.drawCelebration(
  game: LanderGame,
  snapshot: LanderSnapshot,
  cameraX: Float,
  scale: Float,
  baseline: Float,
  celebration: Float,
  frame: Int,
) {
  val groundY = baseline - game.terrainHeightAt(snapshot.state.x) * scale
  val landerX = size.width / 2f + (snapshot.state.x - cameraX) * scale

  // The flag is planted a little way out from the craft.
  val flagDistance = 58f
  val standX = flagDistance - 8f

  // Raise the flag over the 0.8 s after the walk-out.
  val raise = ((celebration - 1.2f) / 0.8f).coerceIn(0f, 1f)

  val astronautX: Float
  val walking: Boolean
  val facing: Float
  when {
    celebration < 1.2f -> {
      // Walk out from under the lander toward the flag.
      val walk = (celebration / 1.2f).coerceIn(0f, 1f)
      astronautX = landerX + walk * standX
      walking = true
      facing = 1f
    }
    celebration < 2.0f -> {
      // Stand at the flag and raise it.
      astronautX = landerX + standX
      walking = false
      facing = 1f
    }
    else -> {
      // Pace back and forth in front of the lander.
      val cycle = ((celebration - 2.0f) / 3.0f) % 1f
      val tri = if (cycle < 0.5f) cycle * 2f else (1f - cycle) * 2f
      astronautX = landerX + 16f + tri * (standX - 16f)
      walking = true
      facing = if (cycle < 0.5f) 1f else -1f
    }
  }

  drawAstronaut(astronautX, groundY, walking, frame, raise, facing)
  drawFlag(landerX + flagDistance, groundY, raise, frame)
}

/**
 * A small suited astronaut standing on [groundY]. [armRaise] lifts one arm and
 * [facing] (+1 right, -1 left) turns the visor, backpack and arm.
 */
private fun DrawScope.drawAstronaut(
  x: Float,
  groundY: Float,
  walking: Boolean,
  frame: Int,
  armRaise: Float,
  facing: Float,
) {
  val suit = Color(0xFFECEFF1)
  val trim = Color(0xFF90A4AE)
  val visor = Color(0xFF263238)

  val hipY = groundY - 10f
  val shoulderY = groundY - 18f
  val helmetY = groundY - 23f

  // Backpack, on the side away from the facing direction.
  drawRect(trim, topLeft = Offset(x - facing * 6f - 2f, shoulderY + 1f), size = Size(4f, 8f))

  // Legs swing while walking.
  val swing = if (walking) sin(frame * 0.4f) * 4f else 0f
  drawLine(suit, Offset(x - 2f, hipY), Offset(x - 3f + swing, groundY), strokeWidth = 2.5f)
  drawLine(suit, Offset(x + 2f, hipY), Offset(x + 3f - swing, groundY), strokeWidth = 2.5f)

  // Torso with a chest band.
  drawRect(suit, topLeft = Offset(x - 4f, shoulderY), size = Size(8f, 9f))
  drawRect(trim, topLeft = Offset(x - 4f, shoulderY), size = Size(8f, 2f))

  // Helmet and dark visor, visor toward the facing side.
  drawCircle(suit, radius = 4.5f, center = Offset(x, helmetY))
  drawCircle(visor, radius = 2.6f, center = Offset(x + facing * 1.5f, helmetY))

  // Arm rises from the shoulder as the flag goes up.
  val handX = x + facing * 6f
  val handDownY = shoulderY + 8f
  val handUpY = shoulderY - 9f
  val handY = handDownY + (handUpY - handDownY) * armRaise
  drawLine(suit, Offset(x + facing * 4f, shoulderY + 1f), Offset(handX, handY), strokeWidth = 2.5f)
}

/** A flag planted at [x]; the pole rises with [raise] and the cloth waves. */
private fun DrawScope.drawFlag(
  x: Float,
  groundY: Float,
  raise: Float,
  frame: Int,
) {
  val poleHeight = 46f * raise
  val topY = groundY - poleHeight
  drawLine(Color(0xFFCFD8DC), Offset(x, groundY), Offset(x, topY), strokeWidth = 2.5f)
  if (raise > 0.5f) {
    val wave = sin(frame * 0.2f) * 2.5f
    val cloth = Path()
    cloth.moveTo(x, topY)
    cloth.lineTo(x + 22f, topY + 4f + wave)
    cloth.lineTo(x + 22f, topY + 15f + wave)
    cloth.lineTo(x, topY + 11f)
    cloth.close()
    drawPath(cloth, Color(0xFFE53935))
  }
}