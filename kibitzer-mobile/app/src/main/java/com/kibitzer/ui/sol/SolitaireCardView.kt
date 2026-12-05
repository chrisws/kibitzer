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

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kibitzer.game.Card

private val CardRed = Color(0xCC2222)
private val CardBlack = Color(0x222222)
private val CardBack = Color(0x3355AA)
private val CardFace = Color(0xFFFFF8)

@Composable
fun SolitaireCardView(
  card: Card,
  faceDown: Boolean,
  modifier: Modifier = Modifier,
  selected: Boolean = false,
  hint: Boolean = false,
) {
  val borderColor = when {
    hint -> Color(0xFFFFAA00)
    selected -> MaterialTheme.colorScheme.primary
    else -> Color(0x888888)
  }

  Box(
    modifier =
      modifier
        .background(
          color = if (faceDown) CardBack else CardFace,
          shape = RoundedCornerShape(4.dp),
        )
        .border(
          width = if (selected || hint) 2.dp else 1.dp,
          color = borderColor,
          shape = RoundedCornerShape(4.dp),
        ),
    contentAlignment = Alignment.Center,
  ) {
    if (faceDown) {
      Text(
        text = "▦",
        color = Color.White,
        fontSize = 16.sp,
      )
    } else {
      val color = if (card.suit == 'H' || card.suit == 'D') CardRed else CardBlack
      val rankStr = when (card.rank) {
        14 -> "A"
        11 -> "J"
        12 -> "Q"
        13 -> "K"
        else -> card.rank.toString()
      }
      val suitStr = when (card.suit) {
        'H' -> "♥"
        'D' -> "♦"
        'C' -> "♣"
        'S' -> "♠"
        else -> "?"
      }
      Text(
        text = "$rankStr$suitStr",
        color = color,
        fontSize = 11.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(2.dp),
      )
    }
  }
}