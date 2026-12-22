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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kibitzer.game.AiPlayer
import com.kibitzer.game.Game
import com.kibitzer.game.GameKind
import com.kibitzer.game.PresidentVariant
import com.kibitzer.game.calc.CalcDifficulty
import com.kibitzer.game.hangman.HangmanSettings
import com.kibitzer.game.tilt.TiltDifficulty
import com.kibitzer.model.GameViewModel
import com.kibitzer.model.SettingsManager
import com.kibitzer.ui.components.BackButton
import com.kibitzer.ui.components.GameDetailsCard
import com.kibitzer.ui.components.LabelDropdown
import com.kibitzer.ui.hangman.HangmanSetupControls
@Composable
fun AiLobbyScreen(
  viewModel: GameViewModel,
  onBack: () -> Unit,
  onGameStart: () -> Unit,
  onBbSetup: () -> Unit,
  onSolitaireStart: () -> Unit,
  onHangmanStart: (HangmanSettings) -> Unit,
  onCalculusStart: (CalcDifficulty) -> Unit,
  onTiltStart: (TiltDifficulty) -> Unit,
  onLanderStart: () -> Unit,
) {
  val state by viewModel.state.collectAsState()
  var numAiPlayers by remember { mutableStateOf(1) }
  var difficulty by remember { mutableStateOf(AiPlayer.Difficulty.MEDIUM) }
  var presidentVariant by remember { mutableStateOf(PresidentVariant.PICKUP) }
  var hangmanSettings by remember { mutableStateOf(HangmanSettings.DEFAULT) }
  var calcDifficulty by remember { mutableStateOf(CalcDifficulty.DEFAULT) }
  var tiltDifficulty by remember { mutableStateOf(TiltDifficulty.DEFAULT) }
  val kind = state.game.kind
  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Text(
      text = "Play with AI",
      style = MaterialTheme.typography.headlineLarge,
    )
    // --- Game selection ---
    Text(
      text = "Choose a game",
      style = MaterialTheme.typography.titleMedium,
    )
    var gameDropdownExpanded by remember { mutableStateOf(false) }
    Box {
      OutlinedButton(
        onClick = { gameDropdownExpanded = true },
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(state.game.name.replace("_", " "))
        Spacer(modifier = Modifier.width(8.dp))
        Text("▼")
      }
      DropdownMenu(
        expanded = gameDropdownExpanded,
        onDismissRequest = { gameDropdownExpanded = false },
      ) {
        Game.selectableGames.forEach { game ->
          DropdownMenuItem(
            text = { Text(game.name.replace("_", " ")) },
            onClick = {
              viewModel.setGame(game)
              gameDropdownExpanded = false
            },
          )
        }
      }
    }
    // --- Game details ---
    GameDetailsCard(game = state.game)
    Spacer(modifier = Modifier.height(8.dp))
    if (kind == GameKind.HANGMAN) {
      HangmanSetupControls(
        settings = hangmanSettings,
        onSettingsChange = { hangmanSettings = it },
      )
    }
    if (kind == GameKind.CALCULUS) {
      LabelDropdown(
        label = "Difficulty",
        items = CalcDifficulty.entries.toList(),
        selected = calcDifficulty,
        labelOf = { it.displayName },
        onSelect = { calcDifficulty = it },
      )
      Text(
        text = calcDifficulty.blurb,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    if (kind == GameKind.TILT) {
      LabelDropdown(
        label = "Difficulty",
        items = TiltDifficulty.entries.toList(),
        selected = tiltDifficulty,
        labelOf = { it.displayName },
        onSelect = { tiltDifficulty = it },
      )
      Text(
        text = tiltDifficulty.blurb,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    if (state.game == Game.PRESIDENT) {
      Text(
        text = "President Variant",
        style = MaterialTheme.typography.titleMedium,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        PresidentVariant.entries.forEach { variant ->
          val selected = variant == presidentVariant
          OutlinedButton(
            onClick = { presidentVariant = variant },
            modifier = Modifier.weight(1f),
          ) {
            Text(
              text = when (variant) {
                PresidentVariant.PICKUP -> "Pickup"
                PresidentVariant.SKIP -> "Skip"
              },
              color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
              fontSize = 12.sp,
              maxLines = 1,
              overflow = TextOverflow.Clip,
            )
          }
        }
      }
    }
    if (!kind.isSinglePlayer) {
      // --- AI player count ---
      val isBb = state.game == Game.BATTLE_BUGS
      Text(
        text = "AI Opponents: ${if (isBb) 1 else numAiPlayers}",
        style = MaterialTheme.typography.titleMedium,
      )
      @Suppress("DEPRECATION")
      Slider(
        value = (if (isBb) 1 else numAiPlayers).toFloat(),
        onValueChange = { if (!isBb) numAiPlayers = it.toInt().coerceIn(1, 5) },
        valueRange = 1f..5f,
        steps = 3,
        enabled = !isBb,
        modifier = Modifier.fillMaxWidth(),
      )
      // --- Difficulty ---
      Text(
        text = "Difficulty",
        style = MaterialTheme.typography.titleMedium,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        AiPlayer.Difficulty.entries.forEach { d ->
          val selected = d == difficulty
          OutlinedButton(
            onClick = { difficulty = d },
            modifier = Modifier.weight(1f),
          ) {
            Text(
              text = d.name,
              color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
              fontSize = 12.sp,
              maxLines = 1,
              overflow = TextOverflow.Clip,
            )
          }
        }
      }
      // --- Player list preview ---
      val previewNames = remember(numAiPlayers) { AiPlayer.NAMES.shuffled().take(numAiPlayers) }
      Text(
        text = "Players",
        style = MaterialTheme.typography.titleMedium,
      )
      Card(
        modifier =
          Modifier
            .fillMaxWidth()
            .weight(1f),
      ) {
        Column(
          modifier =
            Modifier
              .fillMaxSize()
              .verticalScroll(rememberScrollState())
              .padding(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "●",
              color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = SettingsManager.nickname.ifBlank { "You" },
              style = MaterialTheme.typography.bodyLarge,
            )
          }
          previewNames.forEach { name ->
            Row(
              modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "●",
                color = MaterialTheme.colorScheme.secondary,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = name,
                style = MaterialTheme.typography.bodyLarge,
              )
            }
          }
        }
      }
    }
    // --- Bottom buttons ---
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      BackButton(onClick = onBack, modifier = Modifier.weight(1f))
      Button(
        onClick = {
          when {
            kind == GameKind.SOLITAIRE -> onSolitaireStart()
            kind == GameKind.HANGMAN -> onHangmanStart(hangmanSettings)
            kind == GameKind.CALCULUS -> onCalculusStart(calcDifficulty)
            kind == GameKind.TILT -> onTiltStart(tiltDifficulty)
            kind == GameKind.LUNAR_LANDER -> onLanderStart()
            else -> {
              viewModel.startAiGame(
                state.game,
                if (state.game == Game.BATTLE_BUGS) 1 else numAiPlayers,
                difficulty,
                presidentVariant,
                SettingsManager.nickname.ifBlank { "You" },
              )
              if (state.game == Game.BATTLE_BUGS) {
                onBbSetup()
              } else {
                onGameStart()
              }
            }
          }
        },
        modifier = Modifier.weight(2f),
      ) {
        Text("Start Game")
      }
    }
  }
}
