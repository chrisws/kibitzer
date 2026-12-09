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

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.kibitzer.game.sol.SolitaireRules
import com.kibitzer.model.SettingsManager
import com.kibitzer.ui.components.BackButton
import kotlinx.coroutines.delay

@Composable
fun SolitaireScreen(
  onBack: () -> Unit,
) {
  val controller = remember { SolitaireController(drawCount = 1).also { it.newGame() } }
  var tickCount by remember { mutableIntStateOf(0) }
  var gameVersion by remember { mutableIntStateOf(0) }
  var selectedPile by remember { mutableStateOf<Pile?>(null) }
  var selectedIndex by remember { mutableIntStateOf(-1) }

  // Force recomposition on every game action and every tick
  val version = gameVersion
  val tick = tickCount

  fun bumpVersion() {
    gameVersion++
  }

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
        Button(onClick = { controller.newGame(); tickCount = 0; selectedPile = null; selectedIndex = -1 }) {
          Text("Play Again")
        }
      }
    }
    return
  }

  val textScale = SettingsManager.textScale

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
      onUndo = {
        controller.undo()
        selectedPile = null
        selectedIndex = -1
        bumpVersion()
      },
      canUndo = controller.state.moves > 0,
    )

    // Top row: Stock, Waste, Foundations
    Row(
      modifier =
        Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      // Stock
      SolitairePileView(
        pile = controller.state.stock,
        faceDownSet = controller.state.faceDownSet,
        scale = textScale,
        key = version,
        onClick = {
          controller.draw()
          selectedPile = null
          selectedIndex = -1
          bumpVersion()
        },
      )
      // Waste
      SolitairePileView(
        pile = controller.state.waste,
        faceDownSet = controller.state.faceDownSet,
        scale = textScale,
        key = version,
        selected = selectedPile === controller.state.waste,
        selectedIndex = if (selectedPile === controller.state.waste) selectedIndex else -1,
        onClick = {
          if (selectedPile === controller.state.waste) {
            // Deselect
            selectedPile = null
            selectedIndex = -1
          } else if (controller.state.waste.isNotEmpty) {
            // Select top waste card
            selectedPile = controller.state.waste
            selectedIndex = controller.state.waste.cards.size - 1
          }
          bumpVersion()
        },
      )
      // Foundations
      controller.state.foundations.forEach { f ->
        SolitairePileView(
          pile = f,
          faceDownSet = controller.state.faceDownSet,
          scale = textScale,
          key = version,
          hint = selectedPile?.let { sp ->
            sp.cards.getOrNull(selectedIndex)?.let { card ->
              SolitaireRules.canPlaceOn(card, f)
            } ?: false
          } ?: false,
          onClick = {
            if (selectedPile != null && selectedPile !== f) {
              val sp = selectedPile!!
              if (selectedIndex == sp.cards.size - 1) {
                controller.moveToFoundation(sp, selectedIndex)
              }
              selectedPile = null
              selectedIndex = -1
            }
            bumpVersion()
          },
        )
      }
    }

    // Tableau
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
    // Row 1: columns 0-3
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      controller.state.tableau.take(4).forEach { col ->
        SolitairePileView(
          pile = col,
          faceDownSet = controller.state.faceDownSet,
          scale = textScale,
          key = version,
          showAll = true,
          selected = selectedPile === col,
          selectedIndex = if (selectedPile === col) selectedIndex else -1,
          hint = selectedPile?.let { sp ->
            if (sp !== col) {
              sp.cards.getOrNull(selectedIndex)?.let { card ->
                SolitaireRules.canPlaceOn(card, col)
              } ?: false
            } else {
              false
            }
          } ?: false,
          onClick = {
            if (selectedPile != null && selectedPile !== col && col.isEmpty) {
              val sp = selectedPile!!
              val moved = controller.move(sp, selectedIndex, col)
              if (moved) {
                selectedPile = null
                selectedIndex = -1
              }
            }
            bumpVersion()
          },
          onCardClick = { cardIndex ->
            if (controller.state.faceDownSet.isFaceDown(col.cards[cardIndex])) return@SolitairePileView
            if (selectedPile === col) {
              selectedPile = null
              selectedIndex = -1
            } else if (selectedPile == null) {
              if (SolitaireRules.isValidRun(col, cardIndex)) {
                selectedPile = col
                selectedIndex = cardIndex
              }
            } else {
              val sp = selectedPile!!
              if (sp !== col) {
                val moved = controller.move(sp, selectedIndex, col)
                if (moved) {
                  selectedPile = null
                  selectedIndex = -1
                }
              } else {
                selectedPile = null
                selectedIndex = -1
              }
            }
            bumpVersion()
          },
        )
      }
    }

    // Row 2: columns 4-6
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      controller.state.tableau.drop(4).forEach { col ->
        SolitairePileView(
          pile = col,
          faceDownSet = controller.state.faceDownSet,
          scale = textScale,
          key = version,
          showAll = true,
          selected = selectedPile === col,
          selectedIndex = if (selectedPile === col) selectedIndex else -1,
          hint = selectedPile?.let { sp ->
            if (sp !== col) {
              sp.cards.getOrNull(selectedIndex)?.let { card ->
                SolitaireRules.canPlaceOn(card, col)
              } ?: false
            } else {
              false
            }
          } ?: false,
          onClick = {
            if (selectedPile != null && selectedPile !== col && col.isEmpty) {
              val sp = selectedPile!!
              val moved = controller.move(sp, selectedIndex, col)
              if (moved) {
                selectedPile = null
                selectedIndex = -1
              }
            }
            bumpVersion()
          },
          onCardClick = { cardIndex ->
            if (controller.state.faceDownSet.isFaceDown(col.cards[cardIndex])) return@SolitairePileView
            if (selectedPile === col) {
              selectedPile = null
              selectedIndex = -1
            } else if (selectedPile == null) {
              if (SolitaireRules.isValidRun(col, cardIndex)) {
                selectedPile = col
                selectedIndex = cardIndex
              }
            } else {
              val sp = selectedPile!!
              if (sp !== col) {
                val moved = controller.move(sp, selectedIndex, col)
                if (moved) {
                  selectedPile = null
                  selectedIndex = -1
                }
              } else {
                selectedPile = null
                selectedIndex = -1
              }
            }
            bumpVersion()
          },
        )
      }
    }
    }

    // Action bar
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      BackButton(onClick = onBack, modifier = Modifier.weight(1f))
      Button(
        onClick = {
          controller.newGame()
          tickCount = 0
          selectedPile = null
          selectedIndex = -1
          bumpVersion()
        },
        modifier = Modifier.weight(1f),
      ) {
        Text("New")
      }
      Button(
        onClick = {
          controller.autoComplete()
          selectedPile = null
          selectedIndex = -1
          bumpVersion()
        },
        modifier = Modifier.weight(1f),
      ) {
        Text("Finish")
      }
    }
  }
}