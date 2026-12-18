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
package com.kibitzer.ui.hangman
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kibitzer.game.hangman.HangmanDifficulty
import com.kibitzer.game.hangman.HangmanSettings
import com.kibitzer.game.hangman.WordCategory
import com.kibitzer.ui.components.LabelDropdown
/**
 * Category and difficulty pickers for a new Hangman game. Shared by the AI
 * lobby setup screen and the in-game "New Game" overlay so both offer the
 * same options in the same layout.
 */
@Composable
fun HangmanSetupControls(
  settings: HangmanSettings,
  onSettingsChange: (HangmanSettings) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    LabelDropdown(
      label = "Category",
      items = WordCategory.entries.toList(),
      selected = settings.category,
      labelOf = { it.displayName },
      onSelect = { onSettingsChange(settings.copy(category = it)) },
    )
    LabelDropdown(
      label = "Difficulty",
      items = HangmanDifficulty.entries.toList(),
      selected = settings.difficulty,
      labelOf = { it.displayName },
      onSelect = { onSettingsChange(settings.copy(difficulty = it)) },
    )
  }
}