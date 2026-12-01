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

package com.kibitzer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kibitzer.R
import com.kibitzer.game.BattleshipState
import com.kibitzer.model.GameViewModel
import com.kibitzer.ui.theme.ChatBg

@Composable
fun BattleshipScreen(
  viewModel: GameViewModel,
  onGameOver: () -> Unit,
  onHelp: () -> Unit,
  onChat: () -> Unit,
) {
  val state by viewModel.state.collectAsState()
  val bs = state.battleship

  LaunchedEffect(state.isGameOver) {
    if (state.isGameOver) {
      onGameOver()
    }
  }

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

    // Message
    if (state.message.isNotBlank()) {
      Text(
        text = state.message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.primary,
      )
    }

    // Chat preview
    val recentChat = state.chatLog.takeLast(6)
    if (recentChat.isNotEmpty()) {
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(96.dp)
            .background(ChatBg, RoundedCornerShape(8.dp))
            .padding(8.dp)
            .verticalScroll(rememberScrollState())
            .clickable { onChat() },
      ) {
        recentChat.forEach { msg ->
          Text(
            text = msg,
            style = MaterialTheme.typography.bodySmall,
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(8.dp))

    // Game area
    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.Center,
    ) {
      if (bs == null) {
        Text(
          text = "Waiting for game to start…",
          style = MaterialTheme.typography.bodyLarge,
        )
      } else {
        when (bs.phase) {
          "PLACING" -> PlacementPhase(viewModel, bs)
          "PLAYING" -> PlayPhase(viewModel, bs)
          "OVER" -> Text(
            text = "Game Over!",
            style = MaterialTheme.typography.headlineMedium,
          )
        }
      }
    }
  }
}

@Composable
private fun SectorTabs(
  selected: Int,
  onSelect: (Int) -> Unit,
) {
  Row(
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    for (s in 0 until BattleshipState.SECTOR_MAX) {
      val isSelected = s == selected
      OutlinedButton(
        onClick = { onSelect(s) },
        modifier = Modifier.size(36.dp),
      ) {
        Text(
          text = "${s + 1}",
          style = MaterialTheme.typography.labelMedium,
          color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
      }
    }
  }
}

@Composable
private fun PlacementPhase(
  viewModel: GameViewModel,
  bs: com.kibitzer.model.BattleshipUiState,
) {
  val state by viewModel.state.collectAsState()
  var selectedSector by remember { mutableIntStateOf(0) }
  var selectedRow by remember { mutableIntStateOf(-1) }
  var selectedCol by remember { mutableIntStateOf(-1) }
  var orientation by remember { mutableStateOf("H") }

  val isMyTurn = bs.placingPlayer == state.mySessionId
  val shipDef = BattleshipState.SHIP_DEFS.getOrNull(bs.placingShipIndex)
  val shipName = shipDef?.name ?: ""
  val myGrid = bs.myGrid.getOrNull(selectedSector) ?: emptyList()

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // Ship icon preview
    if (shipDef != null) {
      val resId = shipIconRes(bs.placingShipIndex, orientation)
      androidx.compose.foundation.Image(
        painter = painterResource(resId),
        contentDescription = shipName,
        modifier = Modifier.size(64.dp),
        contentScale = ContentScale.Fit,
      )
    }

    // My grid
    Text("Your Fleet", style = MaterialTheme.typography.labelLarge)
    SectorTabs(selected = selectedSector, onSelect = { s ->
      selectedSector = s
      selectedRow = -1
      selectedCol = -1
    })
    GridDisplay(
      grid = myGrid,
      selectedRow = selectedRow,
      selectedCol = selectedCol,
      onCellClick = { r, c ->
        if (isMyTurn) {
          selectedRow = r
          selectedCol = c
        }
      },
    )

    // Controls
    Row(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      OutlinedButton(
        onClick = { orientation = if (orientation == "H") "V" else "H" },
      ) {
        Text("Rotate")
      }
      Button(
        onClick = {
          if (selectedRow >= 0 && selectedCol >= 0) {
            viewModel.boardPutdown("$selectedSector:$selectedRow:$selectedCol:$orientation")
            selectedRow = -1
            selectedCol = -1
          }
        },
        enabled = isMyTurn && selectedRow >= 0 && selectedCol >= 0,
      ) {
        Text("Next")
      }
    }

    // Instruction label at bottom
    Text(
      text = if (isMyTurn) "Place your $shipName" else "Waiting for opponent…",
      style = MaterialTheme.typography.titleMedium,
    )
  }
}

@Composable
private fun PlayPhase(
  viewModel: GameViewModel,
  bs: com.kibitzer.model.BattleshipUiState,
) {
  val state by viewModel.state.collectAsState()
  var selectedSector by remember { mutableIntStateOf(0) }
  var selectedRow by remember { mutableIntStateOf(-1) }
  var selectedCol by remember { mutableIntStateOf(-1) }
  var mySector by remember { mutableIntStateOf(0) }

  val isMyTurn = bs.currentPlayer == state.mySessionId
  val opponentGrid = bs.opponentGrid.getOrNull(selectedSector) ?: emptyList()
  val myGrid = bs.myGrid.getOrNull(mySector) ?: emptyList()

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Text(
      text = if (isMyTurn) "Your turn — fire at the enemy!" else "Waiting for opponent…",
      style = MaterialTheme.typography.titleMedium,
    )

    // Opponent grid (target)
    Text("Enemy Waters", style = MaterialTheme.typography.labelLarge)
    SectorTabs(selected = selectedSector, onSelect = { s ->
      selectedSector = s
      selectedRow = -1
      selectedCol = -1
    })
    GridDisplay(
      grid = opponentGrid,
      selectedRow = selectedRow,
      selectedCol = selectedCol,
      onCellClick = { r, c ->
        if (isMyTurn) {
          selectedRow = r
          selectedCol = c
        }
      },
    )

    // Fire + Probe buttons
    Row(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Button(
        onClick = {
          if (selectedRow >= 0 && selectedCol >= 0) {
            viewModel.boardPutdown("$selectedSector:$selectedRow:$selectedCol")
            selectedRow = -1
            selectedCol = -1
          }
        },
        enabled = isMyTurn && selectedRow >= 0 && selectedCol >= 0,
      ) {
        Text("Fire!")
      }
      OutlinedButton(
        onClick = {
          if (selectedRow >= 0 && selectedCol >= 0) {
            viewModel.boardPutdown("probe:$selectedSector:$selectedRow:$selectedCol")
            selectedRow = -1
            selectedCol = -1
          }
        },
        enabled = isMyTurn && selectedRow >= 0 && selectedCol >= 0 && bs.probeCount > 0,
      ) {
        Text("Probe ($bs.probeCount)")
      }
    }

    Spacer(modifier = Modifier.height(8.dp))

    // My grid (showing damage)
    Text("Your Fleet", style = MaterialTheme.typography.labelLarge)
    SectorTabs(selected = mySector, onSelect = { mySector = it })
    GridDisplay(
      grid = myGrid,
      selectedRow = -1,
      selectedCol = -1,
      onCellClick = { _, _ -> },
    )
  }
}

@Composable
private fun GridDisplay(
  grid: List<String>,
  selectedRow: Int,
  selectedCol: Int,
  onCellClick: (Int, Int) -> Unit,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // Column headers (1-10)
    Row {
      Box(modifier = Modifier.size(28.dp)) { }
      for (c in 0 until 10) {
        Box(modifier = Modifier.size(28.dp)) {
          Text(
            text = "${c + 1}",
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
          )
        }
      }
    }
    // Rows (A-J)
    for (r in grid.indices) {
      Row {
        Box(modifier = Modifier.size(28.dp)) {
          Text(
            text = "${'A' + r}",
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
          )
        }
        for (c in 0 until 10) {
          val cell = grid[r].getOrNull(c) ?: '.'
          val isSelected = (r == selectedRow && c == selectedCol)
          val bg =
            when {
              isSelected -> Color(0xFF4CAF50)
              cell == 'X' -> Color(0xFFF44336)
              cell == 'O' -> Color(0xFF2196F3)
              cell == 'S' -> Color(0xFF607D8B)
              cell == 'P' -> Color(0xFFFFC107)
              else -> Color(0xFFE0E0E0)
            }
          Box(
            modifier =
              Modifier
                .size(28.dp)
                .padding(1.dp)
                .background(bg, RoundedCornerShape(3.dp))
                .clickable { onCellClick(r, c) },
            contentAlignment = Alignment.Center,
          ) {
            if (cell == 'X' || cell == 'O' || cell == 'S' || cell == 'P') {
              Text(
                text = cell.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
              )
            }
          }
        }
      }
    }
  }
}

private fun shipIconRes(shipIndex: Int, orientation: String): Int {
  val rot = if (orientation == "H") 1 else 2
  return when (shipIndex * 10 + rot) {
    1 -> R.drawable.s1_1
    2 -> R.drawable.s1_2
    11 -> R.drawable.s2_1
    12 -> R.drawable.s2_2
    21 -> R.drawable.s3_1
    22 -> R.drawable.s3_2
    31 -> R.drawable.s4_1
    32 -> R.drawable.s4_2
    else -> R.drawable.s1_1
  }
}