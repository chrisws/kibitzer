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

package com.kibitzer.ui.sol

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.kibitzer.game.Card

@Composable
fun SolitaireCardView(
  card: Card,
  faceDown: Boolean,
  modifier: Modifier = Modifier,
  selected: Boolean = false,
  hint: Boolean = false,
) {
  val context = LocalContext.current
  val bitmap =
    remember(card, faceDown) {
      val assetName = if (faceDown) "back.png" else "${card.code}.png"
      context.assets.open("cards/$assetName").use { stream ->
        BitmapFactory.decodeStream(stream).asImageBitmap()
      }
    }

  val borderColor = when {
    hint -> Color(0xFFFFAA00)
    selected -> MaterialTheme.colorScheme.primary
    else -> Color.Transparent
  }

  Box(
    modifier =
      modifier
        .border(
          width = if (selected || hint) 2.dp else 0.dp,
          color = borderColor,
        ),
    contentAlignment = Alignment.TopCenter,
  ) {
    Image(
      bitmap = bitmap,
      contentDescription = if (faceDown) "Card back" else card.code,
      contentScale = if (faceDown) ContentScale.FillBounds else ContentScale.Crop,
      modifier = Modifier.matchParentSize(),
    )
  }
}