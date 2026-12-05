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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kibitzer.game.sol.Pile
import com.kibitzer.game.sol.PileType
import com.kibitzer.game.sol.SolitaireController
import com.kibitzer.ui.components.BackButton
import kotlinx.coroutines.delay

@Composable
fun SolitaireScreen(
  onBack: () -> Unit,
) {
  val controller = remember { SolitaireController(drawCount = 1).also { it.newGame() } }
  var tickCount by remember { mutableIntStateOf(0) }
  var selectedPile by remember { mutableStateOf<Pile?>(null) }
  var selectedIndex by remember { mutableIntStateOf(0) }

  // Timer
  LaunchedEffect(Unit) {
    while (true) {
      delay(1000)
      controller.tick()
      tickCount++
    }
  }

  // Win overlay
  if (controller.state.isComplete) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("🎉 You Win!", style = MaterialTheme.typography.headlineLarge)
        Text(
          "Time: ${controller.state.elapsedSeconds}s  Score: ${controller.score.score}",
          style = MaterialTheme.typography.bodyLarge,
        )
        Button(onClick = { controller.newGame(); tickCount = 0 }) {
          Text("Play Again")
        }
      }
    }
    return
  }

  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .padding(8.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    SolitaireStatusBar(
      elapsedSeconds = controller.state.elapsedSeconds,
      score = controller.score.score,
      moves = controller.state.moves,
      onUndo = { controller.undo() },
      canUndo = controller.state.moves > 0,
    )

    // Top row: Stock, Waste, Foundations
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      SolitairePileView(
        pile = controller.state.stock,
        faceDownSet = controller.state.faceDownSet,
        modifier = Modifier.weight(1f),
        onClick = {
          controller.draw()
          selectedPile = null
        },
      )
      SolitairePileView(
        pile = controller.state.waste,
        faceDownSet = controller.state.faceDownSet,
        modifier = Modifier.weight(1f),
        onClick = {
          controller.moveToFoundation(controller.state.waste, controller.state.waste.cards.size - 1)
          selectedPile = null
        },
      )
      controller.state.foundations.forEach { f ->
        SolitairePileView(
          pile = f,
          faceDownSet = controller.state.faceDownSet,
          modifier = Modifier.weight(1f),
          hint = selectedPile?.let { sp ->
            sp.cards.getOrNull(selectedIndex)?.let { card ->
              com.kibitzer.game.sol.SolitaireRules.canPlaceOn(card, f)
            } ?: false
          } ?: false,
        )
      }
    }

    // Tableau
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .weight(1f)
          .verticalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      controller.state.tableau.forEach { col ->
        SolitairePileView(
          pile = col,
          faceDownSet = controller.state.faceDownSet,
          modifier = Modifier.weight(1f),
          showAll = true,
          selected = selectedPile === col,
          onClick = {
            if (selectedPile === col) {
              // Deselect
              selectedPile = null
            } else if (selectedPile == null) {
              // Select top card
              selectedPile = col
              selectedIndex = col.cards.size - 1
            } else {
              // Try to move selected to this column
              val sp = selectedPile!!
              controller.move(sp, selectedIndex, col)
              selectedPile = null
            }
          },
        )
      }
    }

    // Action bar
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      BackButton(onClick = onBack, modifier = Modifier.weight(1f))
      Button(onClick = { controller.newGame(); tickCount = 0; selectedPile = null }, modifier = Modifier.weight(1f)) {
        Text("New")
      }
      Button(onClick = { controller.autoComplete() }, modifier = Modifier.weight(1f)) {
        Text("Finish")
      }
    }
  }
}