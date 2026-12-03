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

package com.kibitzer.ui.bb

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import android.media.ToneGenerator
import androidx.compose.foundation.Canvas
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kibitzer.game.bb.StateGrid

val CellEmpty = Color(0xFF263238)
val CellHit = Color(0xFFFF7043)
val CellMiss = Color(0xFF546E7A)
val CellProbe = Color(0xFFFFCA28)
val CellDestroyed = Color(0xFFD32F2F)
val CellBug = Color(0xFF66BB6A)
val CellPreviewValid = Color(0x804CAF50)
val CellPreviewInvalid = Color(0x80F44336)
val CellBorder = Color(0xFF37474F)

fun stateColor(state: StateGrid.State): Color =
  when (state) {
    StateGrid.State.EMPTY -> CellEmpty
    StateGrid.State.HIT -> CellHit
    StateGrid.State.MISS -> CellMiss
    StateGrid.State.PROBE -> CellProbe
    StateGrid.State.DESTROYED -> CellDestroyed
    StateGrid.State.INVALID -> Color(0xFF424242)
  }

@Composable
fun SectorGrid(
  cellColor: (x: Int, y: Int) -> Color,
  onCellClick: (x: Int, y: Int) -> Unit,
  modifier: Modifier = Modifier,
  previewCells: Set<Pair<Int, Int>> = emptySet(),
  previewValid: Boolean = true,
  cellImage: (x: Int, y: Int) -> android.graphics.Bitmap? = { _, _ -> null },
) {
  val previewColor = if (previewValid) CellPreviewValid else CellPreviewInvalid
  Column(
    modifier = modifier,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Row {
      Box(modifier = Modifier.size(32.dp))
      for (x in 0..9) {
        Text(
          text = "${x + 1}",
          modifier = Modifier.size(32.dp),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
      }
    }
    for (y in 0..9) {
      Row {
        Text(
          text = "${('A' + y)}",
          modifier = Modifier.size(32.dp),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
        for (x in 0..9) {
          val isPreview = (x to y) in previewCells
          val targetColor = if (isPreview) previewColor else cellColor(x, y)
          val img = cellImage(x, y)
          AnimatedCell(
            color = targetColor,
            onClick = { onCellClick(x, y) },
            image = img,
          )
        }
      }
    }
  }
}

@Composable
private fun AnimatedCell(
  color: Color,
  onClick: () -> Unit,
  image: android.graphics.Bitmap? = null,
) {
  val haptics = LocalHapticFeedback.current
  val animatedColor by animateColorAsState(
    targetValue = color,
    animationSpec = tween(durationMillis = 300),
    label = "cellColor",
  )
  val animatableScale = remember { Animatable(1f) }

  // Detect state change to trigger animations, haptics, and sound
  LaunchedEffect(color) {
    when (color) {
      CellDestroyed -> {
        // Explosion: big pulse, dip, settle
        animatableScale.animateTo(1.5f, tween(120))
        animatableScale.animateTo(0.8f, tween(100))
        animatableScale.animateTo(1f, tween(200))
        // Haptic: double tap
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        // Sound: low beep
        playTone(ToneGenerator.TONE_PROP_BEEP2)
      }

      CellHit -> {
        // Flash: quick strong pulse
        animatableScale.animateTo(1.4f, tween(80))
        animatableScale.animateTo(1f, tween(150))
        // Haptic: long press
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        // Sound: high beep
        playTone(ToneGenerator.TONE_PROP_BEEP)
      }

      CellProbe -> {
        // Sonar ripple: gentle pulse
        animatableScale.animateTo(1.1f, tween(200))
        animatableScale.animateTo(1f, tween(300))
      }

      else -> {
        // Smooth reset
        animatableScale.animateTo(1f, tween(200))
      }
    }
  }

  Box(
    modifier =
      Modifier
        .size(32.dp)
        .scale(animatableScale.value)
        .border(1.dp, CellBorder, RoundedCornerShape(2.dp))
        .background(animatedColor)
        .clickable { onClick() },
    contentAlignment = Alignment.Center,
  ) {
    if (image != null) {
      Image(
        bitmap = image.asImageBitmap(),
        contentDescription = null,
        modifier = Modifier.size(28.dp),
        contentScale = ContentScale.Crop,
      )
    }
    if (color == CellDestroyed) {
      // X overlay for destroyed cells
      Canvas(modifier = Modifier.size(24.dp)) {
        drawLine(
          color = Color(0xFFFFEB3B),
          start = Offset(size.minDimension * 0.15f, size.minDimension * 0.15f),
          end = Offset(size.minDimension * 0.85f, size.minDimension * 0.85f),
          strokeWidth = 4f,
        )
        drawLine(
          color = Color(0xFFFFEB3B),
          start = Offset(size.minDimension * 0.85f, size.minDimension * 0.15f),
          end = Offset(size.minDimension * 0.15f, size.minDimension * 0.85f),
          strokeWidth = 4f,
        )
      }
    }
  }
}

internal fun playTone(tone: Int) {
  if (!com.kibitzer.model.SettingsManager.soundEffects) return
  try {
    val tg = ToneGenerator(android.media.AudioManager.STREAM_NOTIFICATION, 80)
    tg.startTone(tone, 200)
    // Release after tone completes
    tg.release()
  } catch (_: Exception) {
  }
}
