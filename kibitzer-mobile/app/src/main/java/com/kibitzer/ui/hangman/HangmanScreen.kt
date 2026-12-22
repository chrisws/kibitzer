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
package com.kibitzer.ui.hangman
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kibitzer.KibitzerApp
import com.kibitzer.game.hangman.GuessOutcome
import com.kibitzer.game.hangman.HangmanAction
import com.kibitzer.game.hangman.HangmanGame
import com.kibitzer.game.hangman.HangmanSettings
import com.kibitzer.game.hangman.HangmanStatus
import com.kibitzer.ui.components.BackButton
@Composable
fun HangmanFigure(
  wrongGuesses: Int,
  collapse: Float = 0f,
  modifier: Modifier = Modifier,
) {
  val sw = 3f
  val color = MaterialTheme.colorScheme.onSurface
  val circleStyle = Stroke(width = sw)
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    // Gallows (always visible)
    drawLine(color, Offset(w * 0.1f, h), Offset(w * 0.5f, h), strokeWidth = sw)
    drawLine(color, Offset(w * 0.15f, h), Offset(w * 0.15f, h * 0.1f), strokeWidth = sw)
    drawLine(color, Offset(w * 0.15f, h * 0.1f), Offset(w * 0.65f, h * 0.1f), strokeWidth = sw)
    drawLine(color, Offset(w * 0.65f, h * 0.1f), Offset(w * 0.65f, h * 0.2f), strokeWidth = sw)
    val cx = w * 0.65f
    if (collapse > 0f) {
      drawCollapsedBody(cx, w, h, collapse, color, sw, circleStyle)
      return@Canvas
    }
    // Body parts
    val headCenter = Offset(cx, h * 0.28f)
    val headRadius = h * 0.08f
    when (wrongGuesses) {
      0 -> {
        // Just the gallows, no body yet
      }
      1 -> {
        drawCircle(color, radius = headRadius, center = headCenter, style = circleStyle)
      }
      2 -> {
        drawCircle(color, radius = headRadius, center = headCenter, style = circleStyle)
        drawLine(color, Offset(cx, h * 0.36f), Offset(cx, h * 0.65f), strokeWidth = sw)
      }
      3 -> {
        drawCircle(color, radius = headRadius, center = headCenter, style = circleStyle)
        drawLine(color, Offset(cx, h * 0.36f), Offset(cx, h * 0.65f), strokeWidth = sw)
        drawLine(color, Offset(cx, h * 0.42f), Offset(w * 0.5f, h * 0.55f), strokeWidth = sw)
      }
      4 -> {
        drawCircle(color, radius = headRadius, center = headCenter, style = circleStyle)
        drawLine(color, Offset(cx, h * 0.36f), Offset(cx, h * 0.65f), strokeWidth = sw)
        drawLine(color, Offset(cx, h * 0.42f), Offset(w * 0.5f, h * 0.55f), strokeWidth = sw)
        drawLine(color, Offset(cx, h * 0.42f), Offset(w * 0.8f, h * 0.55f), strokeWidth = sw)
      }
      5 -> {
        drawCircle(color, radius = headRadius, center = headCenter, style = circleStyle)
        drawLine(color, Offset(cx, h * 0.36f), Offset(cx, h * 0.65f), strokeWidth = sw)
        drawLine(color, Offset(cx, h * 0.42f), Offset(w * 0.5f, h * 0.55f), strokeWidth = sw)
        drawLine(color, Offset(cx, h * 0.42f), Offset(w * 0.8f, h * 0.55f), strokeWidth = sw)
        drawLine(color, Offset(cx, h * 0.65f), Offset(w * 0.5f, h * 0.85f), strokeWidth = sw)
      }
      6 -> {
        drawCircle(color, radius = headRadius, center = headCenter, style = circleStyle)
        drawLine(color, Offset(cx, h * 0.36f), Offset(cx, h * 0.65f), strokeWidth = sw)
        drawLine(color, Offset(cx, h * 0.42f), Offset(w * 0.5f, h * 0.55f), strokeWidth = sw)
        drawLine(color, Offset(cx, h * 0.42f), Offset(w * 0.8f, h * 0.55f), strokeWidth = sw)
        drawLine(color, Offset(cx, h * 0.65f), Offset(w * 0.5f, h * 0.85f), strokeWidth = sw)
        drawLine(color, Offset(cx, h * 0.65f), Offset(w * 0.8f, h * 0.85f), strokeWidth = sw)
      }
      7 -> {
        drawCircle(color, radius = headRadius, center = headCenter, style = circleStyle)
        drawLine(color, Offset(cx, h * 0.36f), Offset(cx, h * 0.65f), strokeWidth = sw)
        drawLine(color, Offset(cx, h * 0.42f), Offset(w * 0.5f, h * 0.55f), strokeWidth = sw)
        drawLine(color, Offset(cx, h * 0.42f), Offset(w * 0.8f, h * 0.55f), strokeWidth = sw)
        drawLine(color, Offset(cx, h * 0.65f), Offset(w * 0.5f, h * 0.85f), strokeWidth = sw)
        drawLine(color, Offset(cx, h * 0.65f), Offset(w * 0.8f, h * 0.85f), strokeWidth = sw)
        // X eyes
        drawLine(color, Offset(w * 0.60f, h * 0.24f), Offset(w * 0.64f, h * 0.28f), strokeWidth = sw)
        drawLine(color, Offset(w * 0.64f, h * 0.24f), Offset(w * 0.60f, h * 0.28f), strokeWidth = sw)
        drawLine(color, Offset(w * 0.66f, h * 0.24f), Offset(w * 0.70f, h * 0.28f), strokeWidth = sw)
        drawLine(color, Offset(w * 0.70f, h * 0.24f), Offset(w * 0.66f, h * 0.28f), strokeWidth = sw)
      }
      else -> {
        drawCircle(color, radius = headRadius, center = headCenter, style = circleStyle)
        drawLine(color, Offset(cx, h * 0.36f), Offset(cx, h * 0.65f), strokeWidth = sw)
        drawLine(color, Offset(cx, h * 0.42f), Offset(w * 0.5f, h * 0.55f), strokeWidth = sw)
        drawLine(color, Offset(cx, h * 0.42f), Offset(w * 0.8f, h * 0.55f), strokeWidth = sw)
        drawLine(color, Offset(cx, h * 0.65f), Offset(w * 0.5f, h * 0.85f), strokeWidth = sw)
        drawLine(color, Offset(cx, h * 0.65f), Offset(w * 0.8f, h * 0.85f), strokeWidth = sw)
        // X eyes
        drawLine(color, Offset(w * 0.60f, h * 0.24f), Offset(w * 0.64f, h * 0.28f), strokeWidth = sw)
        drawLine(color, Offset(w * 0.64f, h * 0.24f), Offset(w * 0.60f, h * 0.28f), strokeWidth = sw)
        drawLine(color, Offset(w * 0.66f, h * 0.24f), Offset(w * 0.70f, h * 0.28f), strokeWidth = sw)
        drawLine(color, Offset(w * 0.70f, h * 0.24f), Offset(w * 0.66f, h * 0.28f), strokeWidth = sw)
        // Tongue
        drawLine(color, Offset(cx, h * 0.34f), Offset(cx, h * 0.39f), strokeWidth = sw)
      }
    }
  }
}
/**
 * Draws the full body collapsing: every part drops toward the floor and scatters
 * outward so the figure ends up in a crumpled heap. [collapse] runs 0..1.
 */
private fun DrawScope.drawCollapsedBody(
  cx: Float,
  w: Float,
  h: Float,
  collapse: Float,
  color: Color,
  sw: Float,
  circleStyle: Stroke,
) {
  val floorY = h * 0.92f
  val headRadius = h * 0.08f
  fun fall(x1: Float, y1: Float, x2: Float, y2: Float, drop: Float, scatter: Float) {
    drawLine(
      color,
      Offset(x1 + scatter, y1 + drop),
      Offset(x2 + scatter, y2 + drop),
      strokeWidth = sw,
    )
  }
  // Head drops until its base reaches the floor, drifting slightly left.
  val headDrop = collapse * (floorY - h * 0.36f)
  val headScatter = collapse * (-w * 0.03f)
  drawCircle(
    color,
    radius = headRadius,
    center = Offset(cx + headScatter, h * 0.28f + headDrop),
    style = circleStyle,
  )
  // X eyes and tongue travel with the head.
  fall(w * 0.60f, h * 0.24f, w * 0.64f, h * 0.28f, headDrop, headScatter)
  fall(w * 0.64f, h * 0.24f, w * 0.60f, h * 0.28f, headDrop, headScatter)
  fall(w * 0.66f, h * 0.24f, w * 0.70f, h * 0.28f, headDrop, headScatter)
  fall(w * 0.70f, h * 0.24f, w * 0.66f, h * 0.28f, headDrop, headScatter)
  fall(cx, h * 0.34f, cx, h * 0.39f, headDrop, headScatter)
  // Torso drops and drifts right.
  fall(cx, h * 0.36f, cx, h * 0.65f, collapse * (floorY - h * 0.65f), collapse * (w * 0.02f))
  // Arms splay outward as they fall.
  val armDrop = collapse * (floorY - h * 0.55f)
  fall(cx, h * 0.42f, w * 0.5f, h * 0.55f, armDrop, collapse * (-w * 0.07f))
  fall(cx, h * 0.42f, w * 0.8f, h * 0.55f, armDrop, collapse * (w * 0.07f))
  // Legs drop and splay.
  val legDrop = collapse * (floorY - h * 0.85f)
  fall(cx, h * 0.65f, w * 0.5f, h * 0.85f, legDrop, collapse * (-w * 0.04f))
  fall(cx, h * 0.65f, w * 0.8f, h * 0.85f, legDrop, collapse * (w * 0.04f))
}

/**
 * Plays the sound effect for a guess. A win or loss overrides the per-letter
 * blip, so the collapse thud lands exactly as the figure starts to fall.
 */
private fun playGuessSound(
  action: HangmanAction,
  status: HangmanStatus,
) {
  val sounds = KibitzerApp.sounds
  when {
    status == HangmanStatus.WON -> sounds.playHangmanWin()
    status == HangmanStatus.LOST -> sounds.playHangmanCollapse()
    action.outcome == GuessOutcome.CORRECT -> sounds.playHangmanCorrect()
    action.outcome == GuessOutcome.WRONG -> sounds.playHangmanWrong()
    else -> {}
  }
}

@Composable
fun HangmanScreen(
  onBack: () -> Unit,
  initialSettings: HangmanSettings = HangmanSettings.DEFAULT,
) {
  val game = remember {
    HangmanGame().also { it.newGame(initialSettings.category, initialSettings.difficulty) }
  }
  var version by remember { mutableIntStateOf(0) }
  var message by remember { mutableStateOf("") }
  var settings by remember { mutableStateOf(initialSettings) }
  var showSetup by remember { mutableStateOf(false) }
  val _version = version
  fun bump() {
    version++
  }

  // Setup overlay
  if (showSetup) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(24.dp)
          .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text("New Game", style = MaterialTheme.typography.headlineMedium)
        HangmanSetupControls(
          settings = settings,
          onSettingsChange = { settings = it },
        )
        Button(onClick = {
          game.newGame(settings.category, settings.difficulty)
          message = ""
          showSetup = false
          bump()
        }) {
          Text("Start")
        }
        OutlinedButton(onClick = { showSetup = false }) {
          Text("Cancel")
        }
      }
    }
    return
  }
  val state = game.state
  val lost = game.isOver && state.status == HangmanStatus.LOST
  val collapse by animateFloatAsState(
    targetValue = if (lost) 1f else 0f,
    animationSpec = if (lost) {
      tween(durationMillis = 1400, easing = FastOutSlowInEasing)
    } else {
      snap()
    },
    label = "hangmanCollapse",
  )
  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Status bar
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text("Score: ${game.score}", style = MaterialTheme.typography.titleMedium)
      Text(
        "Wrong: ${state.wrongGuesses}/${state.maxWrongGuesses}",
        style = MaterialTheme.typography.titleMedium,
      )
      Text(
        "Hints: ${state.maxHints - state.hintsUsed}",
        style = MaterialTheme.typography.titleMedium,
      )
    }
    // Hangman figure
    Box(
      modifier = Modifier.fillMaxWidth(),
      contentAlignment = Alignment.Center,
    ) {
      HangmanFigure(
        wrongGuesses = state.wrongGuesses,
        collapse = collapse,
        modifier = Modifier.size(160.dp, 220.dp),
      )
    }
    // Masked word
    Box(
      modifier = Modifier.fillMaxWidth(),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = state.maskedWord(),
        style = MaterialTheme.typography.displaySmall,
        textAlign = TextAlign.Center,
        letterSpacing = 4.sp,
      )
    }
    // Message (always reserves space to prevent layout shift)
    val displayMsg = if (game.isOver) {
      val s = game.state.status
      if (s == HangmanStatus.WON) "You Win! Score: ${game.score}"
      else "Game Over! Word was: ${game.state.word}"
    } else {
      message
    }
    Text(
      text = displayMsg,
      style = MaterialTheme.typography.bodyMedium,
      textAlign = TextAlign.Center,
      modifier = Modifier
        .fillMaxWidth()
        .height(24.dp)
        .alpha(if (displayMsg.isNotEmpty()) 1f else 0f),
    )
    // Letter grid (pinned to bottom)
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f)
        .verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Spacer(modifier = Modifier.weight(1f))
      val letters = 'A'..'Z'
      for (rowStart in 0..25 step 7) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          letters.drop(rowStart).take(7).forEach { letter ->
            val guessed = letter in state.guessed
            val isCorrect = letter in state.correctLetters
            Button(
              onClick = {
                val action = game.guess(letter)
                message = action.message
                playGuessSound(action, game.state.status)
                bump()
              },
              enabled = !guessed && !game.isOver,
              modifier = Modifier
                .weight(1f)
                .size(40.dp),
              contentPadding = PaddingValues(0.dp),
            ) {
              Text(
                text = letter.toString(),
                fontSize = 14.sp,
                color = when {
                  isCorrect -> MaterialTheme.colorScheme.primary
                  guessed -> MaterialTheme.colorScheme.error
                  else -> MaterialTheme.colorScheme.onSurface
                },
              )
            }
          }
        }
      }
    }
    // Action bar
    if (game.isOver) {
      Button(
        onClick = {
          game.newGame(settings.category, settings.difficulty)
          message = ""
          bump()
        },
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text("Play Again")
      }
    } else {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        BackButton(onClick = onBack, modifier = Modifier.weight(1f))
        OutlinedButton(
          onClick = {
            val action = game.useHint()
            message = action.message
            bump()
          },
          enabled = state.hintsUsed < state.maxHints,
          modifier = Modifier.weight(1f),
        ) {
          Text("Hint")
        }
        OutlinedButton(
          onClick = { showSetup = true },
          modifier = Modifier.weight(1f),
        ) {
          Text("New")
        }
      }
    }
  }
}