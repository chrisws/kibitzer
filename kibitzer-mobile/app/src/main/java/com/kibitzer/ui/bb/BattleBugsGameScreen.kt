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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import com.kibitzer.game.bb.StateGrid
import com.kibitzer.model.GameState
import com.kibitzer.model.GameViewModel
import com.kibitzer.ui.theme.ChatBg

@Composable
fun BattleBugsGameScreen(
  viewModel: GameViewModel,
  state: GameState,
  onGameOver: () -> Unit,
  onHelp: () -> Unit,
  onChat: () -> Unit,
) {
  val bbCtrl = viewModel.bbController ?: return
  val remoteGrid = bbCtrl.player1.remoteGrid

  var selectedSector by remember { mutableStateOf(0) }
  var fireMode by remember { mutableStateOf(true) }
  var isAttackView by remember { mutableStateOf(true) }
  var gridVersion by remember { mutableIntStateOf(0) }
  var firingCells by remember { mutableStateOf<Set<Pair<Int, Int>>>(emptySet()) }
  var firingTarget by remember { mutableStateOf<Pair<Int, Int>?>(null) }

  // Bump grid version when turn changes to force recomposition
  LaunchedEffect(state.currentTurn) {
    gridVersion++
  }

  // Force recomposition on game over
  LaunchedEffect(state.isGameOver) {
    if (state.isGameOver) {
      onGameOver()
    }
  }

  // Firing animation: light up cells along row + column to target
  LaunchedEffect(firingTarget) {
    val target = firingTarget ?: return@LaunchedEffect
    val (tx, ty) = target
    // Build the sequence: row cells (0..tx) then column cells (1..ty)
    val sequence = buildList {
      for (x in 0..tx) add(x to ty)
      for (y in 1..ty) add(tx to y)
    }
    // Animate: light up each cell in sequence
    for (cell in sequence) {
      firingCells = firingCells + cell
      delay(40)
    }
    // Brief hold at full brightness
    delay(100)
    // Clear and fire
    firingCells = emptySet()
    firingTarget = null
    viewModel.bbFire(selectedSector, tx, ty)
    gridVersion++
  }

  val myTurn = state.currentTurn == 1
  val probesLeft = remember(gridVersion) { bbCtrl.player1.probeCache.count }
  val score1 = remember(gridVersion) { bbCtrl.score1 }
  val score2 = remember(gridVersion) { bbCtrl.score2 }

  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // Top bar
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Battle Bugs",
        style = MaterialTheme.typography.titleLarge,
      )
      OutlinedButton(onClick = onHelp) {
        Text("Help")
      }
    }

    // Chat log
    val recentChat = state.chatLog.takeLast(12)
    val chatScrollState = rememberScrollState()
    LaunchedEffect(state.chatLog.size) {
      if (recentChat.isNotEmpty()) {
        chatScrollState.scrollTo(chatScrollState.maxValue)
      }
    }
    if (recentChat.isNotEmpty()) {
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(120.dp)
            .background(ChatBg, RoundedCornerShape(8.dp))
            .padding(8.dp)
            .verticalScroll(chatScrollState),
      ) {
        recentChat.forEach { msg ->
          Text(
            text = msg,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }

    // Sector tabs
    SectorTabs(
      selectedSector = selectedSector,
      onSectorSelect = { selectedSector = it },
    )

    // Grid — centered in remaining space
    Box(
      modifier = Modifier.weight(1f),
      contentAlignment = Alignment.Center,
    ) {
      SectorGrid(
        cellColor = { x, y ->
          if (isAttackView) {
            if (firingCells.contains(x to y)) {
              Color(0xFFFFEB3B)
            } else {
              stateColor(remoteGrid.getState(selectedSector, x, y))
            }
          } else {
            val oppState = bbCtrl.player2.remoteGrid.getState(selectedSector, x, y)
            when (oppState) {
              StateGrid.State.HIT -> CellHit
              StateGrid.State.DESTROYED -> CellDestroyed
              StateGrid.State.MISS -> CellMiss
              else -> {
                val hasBug = bbCtrl.player1.localFleet.ships.any {
                  it.sector == selectedSector &&
                    x in it.left until it.left + it.width &&
                    y in it.top until it.top + it.height
                }
                if (hasBug) CellBug else CellEmpty
              }
            }
          }
        },
        onCellClick = { x, y ->
          if (!isAttackView || !myTurn || state.isGameOver) return@SectorGrid
          if (fireMode) {
            firingTarget = x to y
          } else {
            viewModel.bbProbe(selectedSector, x, y)
            gridVersion++
          }
        },
      )
    }

    // View toggle
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Button(
        onClick = { isAttackView = true },
        modifier = Modifier.weight(1f),
      ) {
        Text(
          text = "🎯 Attack",
          color =
            if (isAttackView) {
              MaterialTheme.colorScheme.onPrimary
            } else {
              MaterialTheme.colorScheme.onSurface
            },
        )
      }
      Button(
        onClick = { isAttackView = false },
        modifier = Modifier.weight(1f),
      ) {
        Text(
          text = "🛡️ Defense",
          color =
            if (!isAttackView) {
              MaterialTheme.colorScheme.onPrimary
            } else {
              MaterialTheme.colorScheme.onSurface
            },
        )
      }
    }

    // Fire/Probe (attack view only)
    if (isAttackView) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Button(
          onClick = { fireMode = true },
          modifier = Modifier.weight(1f),
        ) {
          Text(
            text = "🔥 Fire",
            color =
              if (fireMode) {
                MaterialTheme.colorScheme.onPrimary
              } else {
                MaterialTheme.colorScheme.onSurface
              },
          )
        }
        Button(
          onClick = { fireMode = false },
          modifier = Modifier.weight(1f),
        ) {
          Text(
            text = "🔍 Probe ($probesLeft)",
            color =
              if (!fireMode) {
                MaterialTheme.colorScheme.onPrimary
              } else {
                MaterialTheme.colorScheme.onSurface
              },
          )
        }
      }
    }

    // Status bar
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
      Text(
        text = if (myTurn) "Your turn" else "AI thinking...",
        style = MaterialTheme.typography.titleMedium,
        color =
          if (myTurn) {
            MaterialTheme.colorScheme.primary
          } else {
            MaterialTheme.colorScheme.onSurfaceVariant
          },
      )
      Text(
        text = "You: $score1  AI: $score2",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
