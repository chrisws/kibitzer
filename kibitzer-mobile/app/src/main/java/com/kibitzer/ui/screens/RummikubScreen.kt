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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.kibitzer.model.GameViewModel
import com.kibitzer.ui.theme.ChatBg

data class RummikubTile(
  val id: String,
  val number: Int,
  val color: Char,
)

@Composable
fun RummikubScreen(
  viewModel: GameViewModel,
  onGameOver: () -> Unit,
  onHelp: () -> Unit,
  onChat: () -> Unit,
) {
  val state by viewModel.state.collectAsState()
  val rk = state.rummikub
  val gson = remember { Gson() }

  LaunchedEffect(state.isGameOver) {
    if (state.isGameOver) {
      onGameOver()
    }
  }

  var selectedTiles by remember { mutableStateOf(setOf<String>()) }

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
        text = "Rummikub",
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
    val recentChat = state.chatLog.takeLast(4)
    if (recentChat.isNotEmpty()) {
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(72.dp)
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

    if (rk == null) {
      Text(
        text = "Waiting for game to start…",
        style = MaterialTheme.typography.bodyLarge,
      )
    } else {
      // Pool info
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "Pool: ${rk.pool} tiles",
          style = MaterialTheme.typography.bodySmall,
        )
        Text(
          text = if (rk.firstMoveDone) "Game in progress" else "First move: score 30+",
          style = MaterialTheme.typography.bodySmall,
        )
      }

      // Table
      Text("Table", style = MaterialTheme.typography.labelLarge)
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        val tableRows = parseTableRows(rk.table, gson)
        if (tableRows.isEmpty()) {
          Text(
            text = "No tiles on table yet",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        tableRows.forEach { row ->
          Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            row.forEach { tile ->
              TileView(tile = tile, selected = false, onClick = { })
            }
          }
        }
      }

      // My rack
      Text("Your Rack (${rk.rack.length} chars)", style = MaterialTheme.typography.labelLarge)
      val rackTiles = parseTileList(rk.rack, gson)
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        rackTiles.forEach { tile ->
          TileView(
            tile = tile,
            selected = tile.id in selectedTiles,
            onClick = {
              selectedTiles =
                if (tile.id in selectedTiles) {
                  selectedTiles - tile.id
                } else {
                  selectedTiles + tile.id
                }
            },
          )
        }
      }

      // Action buttons
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Button(
          onClick = { viewModel.boardPickup() },
          enabled = state.myTurn && !rk.gameOver,
          modifier = Modifier.weight(1f),
        ) {
          Text("Draw")
        }
        Button(
          onClick = {
            if (selectedTiles.isNotEmpty()) {
              val ids = selectedTiles.joinToString(",")
              viewModel.boardPutdown(ids)
              selectedTiles = emptySet()
            }
          },
          enabled = state.myTurn && selectedTiles.isNotEmpty() && !rk.gameOver,
          modifier = Modifier.weight(1f),
        ) {
          Text("Place (${selectedTiles.size})")
        }
      }
    }
  }
}

@Composable
private fun TileView(
  tile: RummikubTile,
  selected: Boolean,
  onClick: () -> Unit,
) {
  val bgColor =
    when (tile.color) {
      'R' -> Color(0xFFE53935)
      'O' -> Color(0xFFFB8C00)
      'G' -> Color(0xFF43A047)
      'B' -> Color(0xFF1E88E5)
      else -> Color.Gray
    }
  Box(
    modifier =
      Modifier
        .size(36.dp)
        .background(
          if (selected) Color(0xFFFFEB3C) else bgColor,
          RoundedCornerShape(4.dp),
        )
        .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = "${tile.number}",
      style = MaterialTheme.typography.titleSmall,
      color = Color.White,
      textAlign = TextAlign.Center,
    )
  }
}

private fun parseTileList(
  json: String,
  gson: Gson,
): List<RummikubTile> {
  return try {
    val arr = gson.fromJson(json, JsonArray::class.java) ?: return emptyList()
    arr.mapNotNull { elem ->
      val obj = elem.asJsonObject
      RummikubTile(
        id = obj.get("id")?.asString ?: "",
        number = obj.get("number")?.asInt ?: 0,
        color = obj.get("color")?.asString?.firstOrNull() ?: '?',
      )
    }
  } catch (e: Exception) {
    emptyList()
  }
}

private fun parseTableRows(
  json: String,
  gson: Gson,
): List<List<RummikubTile>> {
  return try {
    val arr = gson.fromJson(json, JsonArray::class.java) ?: return emptyList()
    arr.map { elem ->
      val rowArr = elem.asJsonArray
      rowArr.mapNotNull { tileElem ->
        val obj = tileElem.asJsonObject
        RummikubTile(
          id = obj.get("id")?.asString ?: "",
          number = obj.get("number")?.asInt ?: 0,
          color = obj.get("color")?.asString?.firstOrNull() ?: '?',
        )
      }
    }
  } catch (e: Exception) {
    emptyList()
  }
}