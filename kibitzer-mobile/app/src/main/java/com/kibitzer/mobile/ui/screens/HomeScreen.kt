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

package com.kibitzer.mobile.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun HomeScreen(
  onPlayWithFriends: () -> Unit,
  onPlayWithAi: () -> Unit,
  onHighScores: () -> Unit,
  onHelp: () -> Unit,
  onSettings: () -> Unit,
) {
  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .padding(32.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Text(
      text = "Kibitzer",
      style = MaterialTheme.typography.displayLarge,
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
      text = "Card games over Bluetooth",
      style = MaterialTheme.typography.bodyLarge,
    )
    Spacer(modifier = Modifier.height(48.dp))
    Button(onClick = onPlayWithFriends, modifier = Modifier.fillMaxWidth()) {
      Text("Play with Friends")
    }
    Spacer(modifier = Modifier.height(16.dp))
    Button(onClick = onPlayWithAi, modifier = Modifier.fillMaxWidth()) {
      Text("Play with AI")
    }
    Spacer(modifier = Modifier.height(16.dp))
    Button(onClick = onHighScores, modifier = Modifier.fillMaxWidth()) {
      Text("High Scores")
    }
    Spacer(modifier = Modifier.height(16.dp))
    Button(onClick = onHelp, modifier = Modifier.fillMaxWidth()) {
      Text("Help")
    }
    Spacer(modifier = Modifier.height(16.dp))
    Button(onClick = onSettings, modifier = Modifier.fillMaxWidth()) {
      Text("Settings")
    }
  }
}
