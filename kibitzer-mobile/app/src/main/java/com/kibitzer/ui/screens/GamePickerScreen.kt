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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.kibitzer.game.Game
import com.kibitzer.ui.components.BackButton
import com.kibitzer.ui.components.icon
import com.kibitzer.ui.components.toDrawable

/**
 * The two ways a game can be reached from the home menu, and the game list
 * each one offers. Pure Kotlin, so the mapping is unit testable.
 */
enum class PlayMode {
  /** Bluetooth peers only. Excludes the single player games. */
  FRIENDS {
    override val games: List<Game> = Game.friendsGames
  },

  /** One device against AI opponents, plus the single player games. */
  AI {
    override val games: List<Game> = Game.selectableGames
  },
  ;

  abstract val games: List<Game>

  companion object {
    fun fromName(name: String?): PlayMode =
      entries.find { it.name.equals(name, ignoreCase = true) } ?: FRIENDS
  }
}

/**
 * Full screen game picker reached from the home menu, before setup.
 *
 * Selecting a row commits the game and hands control back to the caller, which
 * navigates on to the matching setup screen. Changing the game later means
 * backing out to this screen and picking again.
 */
@Composable
fun GamePickerScreen(
  mode: PlayMode,
  currentGame: Game,
  onGameSelected: (Game) -> Unit,
  onBack: () -> Unit,
) {
  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Text(
      text = "Choose a game",
      style = MaterialTheme.typography.headlineLarge,
    )

    LazyColumn(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(mode.games) { game ->
        GamePickerRow(
          game = game,
          selected = game == currentGame,
          onClick = { onGameSelected(game) },
        )
      }
    }

    Spacer(modifier = Modifier.height(8.dp))
    BackButton(onClick = onBack)
  }
}

@Composable
private fun GamePickerRow(
  game: Game,
  selected: Boolean,
  onClick: () -> Unit,
) {
  val background =
    if (selected) {
      MaterialTheme.colorScheme.secondaryContainer
    } else {
      MaterialTheme.colorScheme.surface
    }

  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .background(background)
        .clickable(onClick = onClick)
        .padding(horizontal = 12.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    GameIconBadge(game = game)

    Text(
      text = game.displayName(),
      style = MaterialTheme.typography.bodyLarge,
      modifier = Modifier.weight(1f),
    )

    if (selected) {
      Text(
        text = "✓",
        style = MaterialTheme.typography.titleMedium,
      )
    }
  }
}

@Composable
fun GameIconBadge(game: Game) {
  Box(
    modifier =
      Modifier
        .size(40.dp)
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.primaryContainer),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      painter = painterResource(game.icon().toDrawable()),
      contentDescription = "${game.displayName()} icon",
      tint = MaterialTheme.colorScheme.onPrimaryContainer,
      modifier = Modifier.size(24.dp),
    )
  }
}