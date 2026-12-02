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

import androidx.compose.runtime.Composable
import com.kibitzer.model.GameState
import com.kibitzer.model.GameViewModel
import com.kibitzer.ui.bb.BattleBugsGameScreen as BbGameScreen

@Composable
fun BattleBugsGameScreen(
  viewModel: GameViewModel,
  state: GameState,
  onGameOver: () -> Unit,
  onHelp: () -> Unit,
  onChat: () -> Unit,
) {
  BbGameScreen(
    viewModel = viewModel,
    state = state,
    onGameOver = onGameOver,
    onHelp = onHelp,
    onChat = onChat,
  )
}
