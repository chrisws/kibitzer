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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun SolitaireStatusBar(
  elapsedSeconds: Long,
  score: Int,
  moves: Int,
  onUndo: () -> Unit,
  canUndo: Boolean,
  modifier: Modifier = Modifier,
) {
  val minutes = elapsedSeconds / 60
  val seconds = elapsedSeconds % 60
  Row(
    modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = String.format("⏱ %02d:%02d", minutes, seconds),
      style = MaterialTheme.typography.bodyLarge,
    )
    Text(
      text = "Score: $score  Moves: $moves",
      style = MaterialTheme.typography.bodyLarge,
    )
    Button(
      onClick = onUndo,
      enabled = canUndo,
    ) {
      Text("Undo")
    }
  }
}