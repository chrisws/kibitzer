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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import android.graphics.BitmapFactory
import com.kibitzer.model.GameViewModel
import com.kibitzer.ui.components.BackButton

@Composable
fun BattleBugsSetupScreen(
  viewModel: GameViewModel,
  onBack: () -> Unit,
  onStart: () -> Unit,
) {
  val context = LocalContext.current
  val state by viewModel.state.collectAsState()
  val bbCtrl = viewModel.bbController ?: return

  var selectedSector by remember { mutableStateOf(0) }
  var selectedBug by remember { mutableStateOf<Int?>(null) }
  var rotation by remember { mutableStateOf(0) }
  var fleetVersion by remember { mutableStateOf(0) }

  val fleet = bbCtrl.player1.localFleet
  val ships = remember(fleetVersion) { fleet.ships.toList() }
  val allPlaced = ships.size == 4

  // Cache full sprite bitmaps to avoid re-decoding on every composition
  val spriteCache = remember(fleetVersion) {
    ships.associate { ship ->
      ship.index to BitmapFactory.decodeResource(
        context.resources,
        shipSpriteRes(context, ship.index, ship.setup / 4),
      )
    }
  }

  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Text(
      text = "Place Your Bugs",
      style = MaterialTheme.typography.headlineMedium,
    )

    // Sector tabs
    Text(
      text = "Sector",
      style = MaterialTheme.typography.titleSmall,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      for (s in 0..2) {
        val selected = s == selectedSector
        OutlinedButton(
          onClick = { selectedSector = s },
          modifier = Modifier.weight(1f),
        ) {
          Text(
            text = "${s + 1}",
            color =
              if (selected) {
                MaterialTheme.colorScheme.primary
              } else {
                MaterialTheme.colorScheme.onSurface
              },
          )
        }
      }
    }

    // Grid (centered in remaining space)
    Box(
      modifier = Modifier.weight(1f),
      contentAlignment = Alignment.Center,
    ) {
      SectorGrid(
        cellColor = { x, y ->
          if (ships.any {
              it.sector == selectedSector &&
                x in it.left until it.left + it.width &&
                y in it.top until it.top + it.height
            }
          ) {
            CellBug
          } else {
            CellEmpty
          }
        },
        cellImage = { x, y ->
          val ship = ships.find {
            it.sector == selectedSector &&
              x in it.left until it.left + it.width &&
              y in it.top until it.top + it.height
          }
          if (ship != null) {
            val full = spriteCache[ship.index]
            if (full != null) {
              val cw = full.width / ship.width
              val ch = full.height / ship.height
              val cx = (x - ship.left) * cw
              val cy = (y - ship.top) * ch
              android.graphics.Bitmap.createBitmap(full, cx, cy, cw, ch)
            } else {
              null
            }
          } else {
            null
          }
        },
        onCellClick = { x, y ->
          val shipIdx = selectedBug
          if (shipIdx != null) {
            val setup = rotation * 4 + shipIdx
            if (viewModel.bbPlaceBug(shipIdx, selectedSector, x, y, setup)) {
              selectedBug = null
              fleetVersion++
            }
          } else {
            val tapped =
              ships.find {
                it.sector == selectedSector &&
                  x in it.left until it.left + it.width &&
                  y in it.top until it.top + it.height
              }
            if (tapped != null) {
              viewModel.bbRemoveBug(tapped.index)
              selectedBug = tapped.index
              rotation = 0
              fleetVersion++
            }
          }
        },
      )
    }

    // Bug palette
    BugPalette(
      placedBugs = ships,
      selectedBug = selectedBug,
      rotation = rotation,
      onBugSelect = { i ->
        selectedBug = i
        rotation = 0
      },
      onBugRemove = { i ->
        viewModel.bbRemoveBug(i)
        selectedBug = i
        rotation = 0
        fleetVersion++
      },
    )

    // Buttons
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      BackButton(onClick = onBack)
      OutlinedButton(
        onClick = {
          viewModel.bbRandomizeFleet()
          selectedBug = null
          fleetVersion++
        },
        modifier = Modifier.weight(1f),
      ) {
        Text("Auto")
      }
      Button(
        onClick = onStart,
        enabled = allPlaced,
        modifier = Modifier.weight(1f),
      ) {
        Text("Start")
      }
      OutlinedButton(
        onClick = { rotation = (rotation + 1) % 4 },
        enabled = selectedBug != null,
      ) {
        Text("↻")
      }
    }
  }
}
