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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kibitzer.model.HighScore
import com.kibitzer.model.HighScoreManager
import com.kibitzer.ui.components.BackButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HighScoresScreen(onBack: () -> Unit) {
  val allScores = HighScoreManager.getScores()
  val games = remember { allScores.map { it.game }.distinct().sorted() }
  var selectedGame by remember { mutableStateOf<String?>(null) }
  val selectedGameVal = selectedGame
  val scores =
    remember(selectedGameVal, allScores) {
      if (selectedGameVal == null) allScores else HighScoreManager.getScores(selectedGameVal)
    }

  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .padding(24.dp),
  ) {
    Text(
      text = "High Scores",
      style = MaterialTheme.typography.displayLarge,
      modifier = Modifier.fillMaxWidth(),
    )
    Spacer(modifier = Modifier.height(16.dp))

    // Game filter chips
    if (games.size > 1) {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
          selected = selectedGame == null,
          onClick = { selectedGame = null },
          label = { Text("All") },
        )
        games.forEach { game ->
          FilterChip(
            selected = selectedGame == game,
            onClick = { selectedGame = game },
            label = { Text(game.replace("_", " ")) },
          )
        }
      }
      Spacer(modifier = Modifier.height(16.dp))
    }

    if (scores.isEmpty()) {
      Column(
        modifier = Modifier.weight(1f).fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Text(
          text = "No scores yet!",
          style = MaterialTheme.typography.headlineMedium,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = "Play a game to set a score.",
          style = MaterialTheme.typography.bodyLarge,
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        items(scores) { score ->
          ScoreCard(score = score, rank = scores.indexOf(score) + 1)
        }
      }
    }

    Spacer(modifier = Modifier.height(16.dp))
    BackButton(onClick = onBack)
  }
}

@Composable
fun ScoreCard(
  score: HighScore,
  rank: Int,
) {
  val medal =
    when (rank) {
      1 -> "🥇"
      2 -> "🥈"
      3 -> "🥉"
      else -> "$rank."
    }
  val dateStr =
    SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(score.timestamp))
  val gameDisplay = score.game.replace("_", " ")

  Card(
    modifier = Modifier.fillMaxWidth(),
    colors =
      CardDefaults.cardColors(
        containerColor =
          if (rank <= 3) {
            Color(0xFFFFF8E1)
          } else {
            MaterialTheme.colorScheme.surface
          },
      ),
  ) {
    Row(
      modifier = Modifier.padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = medal,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.width(40.dp),
      )
      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = score.player,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = score.won.let { if (it) "🏆" else "" },
            style = MaterialTheme.typography.bodyMedium,
          )
        }
        Text(
          text = "$gameDisplay · ${score.numPlayers} players",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = dateStr,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Text(
        text = "${score.score}",
        style = MaterialTheme.typography.headlineMedium,
        color = Color(0xFFFFC107),
        fontWeight = FontWeight.Bold,
      )
    }
  }
}
