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

import android.graphics.BitmapFactory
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kibitzer.KibitzerApp
import com.kibitzer.R
import com.kibitzer.game.bb.StateGrid
import com.kibitzer.model.GameState
import com.kibitzer.model.GameViewModel
import com.kibitzer.ui.theme.ChatBg
import kotlinx.coroutines.delay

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
  val context = LocalContext.current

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
    // Firing sound
    KibitzerApp.sounds.playLaser()
    // Animate both beams simultaneously: advance one cell on each per step
    val maxSteps = maxOf(tx, ty) + 1
    for (i in 0 until maxSteps) {
      if (i <= tx) firingCells = firingCells + (i to ty)
      if (i <= ty) firingCells = firingCells + (tx to i)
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

  // Pre-compute bug cell images for defense view
  val cellImages =
    remember {
      val map = mutableMapOf<Triple<Int, Int, Int>, android.graphics.Bitmap>()
      for (ship in bbCtrl.player1.localFleet.ships) {
        val full =
          BitmapFactory.decodeResource(
            context.resources,
            shipSpriteRes(context, ship.index, ship.setup / 4),
          ) ?: continue
        val cw = full.width / ship.width
        val ch = full.height / ship.height
        for (x in ship.left until ship.left + ship.width) {
          for (y in ship.top until ship.top + ship.height) {
            val cx = (x - ship.left) * cw
            val cy = (y - ship.top) * ch
            map[Triple(ship.sector, x, y)] =
              android.graphics.Bitmap.createBitmap(full, cx, cy, cw, ch)
          }
        }
      }
      map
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
        text = stringResource(R.string.bb_title),
        style = MaterialTheme.typography.titleLarge,
      )
      OutlinedButton(onClick = onHelp) {
        Text(stringResource(R.string.bb_help))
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
            .verticalScroll(chatScrollState)
            .clickable { onChat() },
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
              StateGrid.State.HIT -> {
                CellHit
              }

              StateGrid.State.DESTROYED -> {
                CellDestroyed
              }

              StateGrid.State.MISS -> {
                CellMiss
              }

              else -> {
                val hasBug =
                  bbCtrl.player1.localFleet.ships.any {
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
        cellImage = { x, y ->
          if (!isAttackView) {
            val oppState = bbCtrl.player2.remoteGrid.getState(selectedSector, x, y)
            if (oppState != StateGrid.State.HIT &&
              oppState != StateGrid.State.MISS
            ) {
              cellImages[Triple(selectedSector, x, y)]
            } else {
              null
            }
          } else {
            null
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
      if (isAttackView) {
        Button(
          onClick = { isAttackView = true },
          modifier = Modifier.weight(1f),
        ) {
          Text(stringResource(R.string.bb_attack))
        }
      } else {
        OutlinedButton(
          onClick = { isAttackView = true },
          modifier = Modifier.weight(1f),
        ) {
          Text(stringResource(R.string.bb_attack))
        }
      }
      if (!isAttackView) {
        Button(
          onClick = { isAttackView = false },
          modifier = Modifier.weight(1f),
        ) {
          Text(stringResource(R.string.bb_defense))
        }
      } else {
        OutlinedButton(
          onClick = { isAttackView = false },
          modifier = Modifier.weight(1f),
        ) {
          Text(stringResource(R.string.bb_defense))
        }
      }
    }

    // Fire/Probe (always reserves space to keep grid stable)
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (isAttackView) {
        if (fireMode) {
          Button(
            onClick = { fireMode = true },
            modifier = Modifier.weight(1f),
          ) {
            Text(stringResource(R.string.bb_fire))
          }
        } else {
          OutlinedButton(
            onClick = { fireMode = true },
            modifier = Modifier.weight(1f),
          ) {
            Text(stringResource(R.string.bb_fire))
          }
        }
        if (!fireMode) {
          Button(
            onClick = { fireMode = false },
            modifier = Modifier.weight(1f),
          ) {
            Text(stringResource(R.string.bb_probe, probesLeft))
          }
        } else {
          OutlinedButton(
            onClick = { fireMode = false },
            modifier = Modifier.weight(1f),
          ) {
            Text(stringResource(R.string.bb_probe, probesLeft))
          }
        }
      } else {
        Spacer(modifier = Modifier.weight(1f).height(48.dp))
      }
    }

    // Status bar
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
      Text(
        text = if (myTurn) stringResource(R.string.bb_your_turn) else stringResource(R.string.bb_ai_thinking),
        style = MaterialTheme.typography.titleMedium,
        color =
          if (myTurn) {
            MaterialTheme.colorScheme.primary
          } else {
            MaterialTheme.colorScheme.onSurfaceVariant
          },
      )
      Text(
        text = stringResource(R.string.bb_score, score1, score2),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
