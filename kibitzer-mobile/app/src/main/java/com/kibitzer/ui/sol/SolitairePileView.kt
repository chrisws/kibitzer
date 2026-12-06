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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kibitzer.game.Card
import com.kibitzer.game.sol.FaceDownSet
import com.kibitzer.game.sol.Pile
import com.kibitzer.game.sol.PileType

@Composable
fun SolitairePileView(
  pile: Pile,
  faceDownSet: FaceDownSet,
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
  onCardClick: ((Int) -> Unit)? = null,
  selected: Boolean = false,
  selectedIndex: Int = -1,
  hint: Boolean = false,
  showAll: Boolean = false,
  scale: Float = 1.0f,
  key: Int = 0,
) {
  // Force re-read of pile state when key changes
  val cardList: List<Card> = remember(key) { pile.cards.toList() }
  val isEmpty = cardList.isEmpty()
  val cardsToShow: List<Card> = if (showAll) cardList else cardList.takeLast(1)
  val cardW = (60 * scale).dp
  val cardH = (82 * scale).dp
  val overlapHeight = (26 * scale).dp

  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.Top,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    if (isEmpty) {
      // Empty pile placeholder
      Box(
        modifier =
          Modifier
            .size(cardW, cardH)
            .background(
              color = Color(0x33333333),
              shape = RoundedCornerShape(4.dp),
            )
            .border(
              width = 1.dp,
              color = if (hint) Color(0xFFFFAA00) else Color(0x666666),
              shape = RoundedCornerShape(4.dp),
            )
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = when (pile.type) {
            PileType.STOCK -> "S"
            PileType.WASTE -> "W"
            PileType.FOUNDATION -> "F${pile.index}"
            PileType.TABLEAU -> "T${pile.index}"
          },
          color = Color(0x888888),
          fontSize = 10.sp,
        )
      }
    } else {
      for (i in cardsToShow.indices) {
        val isLast = i == cardsToShow.lastIndex
        val cardHeight = if (showAll && !isLast) overlapHeight else cardH
        val isSelected = selected && i >= selectedIndex
        SolitaireCardView(
          card = cardsToShow[i],
          faceDown = faceDownSet.isFaceDown(cardsToShow[i]),
          modifier =
            Modifier
              .size(cardW, cardHeight)
              .then(
                if (onCardClick != null) {
                  Modifier.clickable { onCardClick(i) }
                } else if (onClick != null) {
                  Modifier.clickable { onClick() }
                } else {
                  Modifier
                },
              ),
          selected = isSelected,
          hint = hint,
        )
      }
    }
  }
}