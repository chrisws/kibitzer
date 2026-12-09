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
import com.kibitzer.game.hangman.HangmanDifficulty
import com.kibitzer.game.hangman.HangmanGame
import com.kibitzer.game.hangman.HangmanStatus
import com.kibitzer.game.hangman.WordCategory
import com.kibitzer.ui.components.BackButton
@Composable
fun HangmanFigure(
  wrongGuesses: Int,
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
    // Body parts
    val cx = w * 0.65f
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
@Composable
fun HangmanScreen(
  onBack: () -> Unit,
) {
  val game = remember {
    HangmanGame().also { it.newGame(WordCategory.MATH, HangmanDifficulty.EASY) }
  }
  var version by remember { mutableIntStateOf(0) }
  var message by remember { mutableStateOf("") }
  var category by remember { mutableStateOf(WordCategory.MATH) }
  var difficulty by remember { mutableStateOf(HangmanDifficulty.EASY) }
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
        Text("Category", style = MaterialTheme.typography.titleMedium)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          WordCategory.entries.forEach { c ->
            OutlinedButton(
              onClick = { category = c },
              modifier = Modifier.weight(1f),
            ) {
              Text(c.displayName, fontSize = 11.sp, maxLines = 1)
            }
          }
        }
        Text("Difficulty", style = MaterialTheme.typography.titleMedium)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          HangmanDifficulty.entries.forEach { d ->
            OutlinedButton(
              onClick = { difficulty = d },
              modifier = Modifier.weight(1f),
            ) {
              Text(d.displayName, fontSize = 12.sp)
            }
          }
        }
        Button(onClick = {
          game.newGame(category, difficulty)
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
          game.newGame(category, difficulty)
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