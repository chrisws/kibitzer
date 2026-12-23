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

package com.kibitzer.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.kibitzer.game.Game
import com.kibitzer.game.calc.CalcDifficulty
import com.kibitzer.game.hangman.HangmanSettings
import com.kibitzer.game.tilt.TiltDifficulty
import com.kibitzer.model.GameViewModel
import com.kibitzer.ui.bb.BattleBugsSetupScreen
import com.kibitzer.ui.screens.AboutScreen
import com.kibitzer.ui.screens.AiLobbyScreen
import com.kibitzer.ui.screens.ChatScreen
import com.kibitzer.ui.screens.ConnectionHelpScreen
import com.kibitzer.ui.screens.GameOverScreen
import com.kibitzer.ui.screens.GamePickerScreen
import com.kibitzer.ui.screens.GameRulesMenuScreen
import com.kibitzer.ui.screens.GameRulesScreen
import com.kibitzer.ui.screens.GameScreen
import com.kibitzer.ui.screens.HelpScreen
import com.kibitzer.ui.screens.HighScoresScreen
import com.kibitzer.ui.screens.HomeScreen
import com.kibitzer.ui.screens.LobbyScreen
import com.kibitzer.ui.screens.PlayMode
import com.kibitzer.ui.calc.CalcExperimentScreen
import com.kibitzer.ui.calc.CalculusScreen
import com.kibitzer.ui.screens.SettingsScreen
import com.kibitzer.ui.hangman.HangmanScreen
import com.kibitzer.ui.sol.SolitaireScreen
import com.kibitzer.ui.tilt.TiltScreen
import com.kibitzer.ui.lander.LanderScreen

object Routes {
  const val HOME = "home"
  const val GAME_PICKER = "game_picker/{mode}"
  const val LOBBY = "lobby"
  const val AI_LOBBY = "ai_lobby"
  const val GAME = "game"
  const val GAME_OVER = "game_over"
  const val HELP = "help"
  const val CONNECTION_HELP = "connection_help"
  const val GAME_RULES_MENU = "game_rules_menu"
  const val GAME_RULES = "game_rules/{game}"
  const val ABOUT = "about"
  const val CHAT = "chat"
  const val SETTINGS = "settings"
  const val HIGH_SCORES = "high_scores"
  const val BB_SETUP = "bb_setup"
  const val SOLITAIRE = "solitaire"
  const val HANGMAN = "hangman/{category}/{difficulty}"
  const val CALCULUS = "calculus/{difficulty}"
  const val CALC_EXPERIMENT = "calc_experiment/{difficulty}"
  const val TILT = "tilt/{difficulty}"
  const val LUNAR_LANDER = "lunar_lander"

  fun gameRules(game: String) = "game_rules/$game"
  fun gamePicker(mode: PlayMode) = "game_picker/${mode.name}"

  fun hangman(settings: HangmanSettings) =
    "hangman/${settings.category.name}/${settings.difficulty.name}"
  fun calculus(difficulty: CalcDifficulty) = "calculus/${difficulty.name}"
  fun calculusExperiment(difficulty: CalcDifficulty) = "calc_experiment/${difficulty.name}"
  fun tilt(difficulty: TiltDifficulty) = "tilt/${difficulty.name}"
}

@Composable
fun NavGraph(viewModel: GameViewModel) {
  val navController = rememberNavController()
  val state by viewModel.state.collectAsState()

  NavHost(
    navController = navController,
    startDestination = Routes.HOME,
  ) {
    composable(Routes.HOME) {
      HomeScreen(
        onPlayWithFriends = { navController.navigate(Routes.gamePicker(PlayMode.FRIENDS)) },
        onPlayWithAi = { navController.navigate(Routes.gamePicker(PlayMode.AI)) },
        onHighScores = { navController.navigate(Routes.HIGH_SCORES) },
        onHelp = { navController.navigate(Routes.HELP) },
        onSettings = { navController.navigate(Routes.SETTINGS) },
      )
    }
    composable(Routes.GAME_PICKER) { entry ->
      val mode = PlayMode.fromName(entry.arguments?.getString("mode"))
      GamePickerScreen(
        mode = mode,
        currentGame = state.game,
        onGameSelected = { game ->
          viewModel.setGame(game)
          navController.navigate(if (mode == PlayMode.FRIENDS) Routes.LOBBY else Routes.AI_LOBBY)
        },
        onBack = { navController.popBackStack() },
      )
    }
    composable(Routes.AI_LOBBY) {
      AiLobbyScreen(
        viewModel = viewModel,
        onBack = { navController.popBackStack() },
        onGameStart = { navController.navigate(Routes.GAME) },
        onBbSetup = { navController.navigate(Routes.BB_SETUP) },
        onSolitaireStart = { navController.navigate(Routes.SOLITAIRE) },
        onHangmanStart = { settings -> navController.navigate(Routes.hangman(settings)) },
        onCalculusStart = { difficulty -> navController.navigate(Routes.calculus(difficulty)) },
        onTiltStart = { difficulty -> navController.navigate(Routes.tilt(difficulty)) },
        onLanderStart = { navController.navigate(Routes.LUNAR_LANDER) },
      )
    }
    composable(Routes.BB_SETUP) {
      BattleBugsSetupScreen(
        viewModel = viewModel,
        onBack = { navController.popBackStack() },
        onStart = {
          viewModel.bbStartGame()
          navController.navigate(Routes.GAME)
        },
      )
    }
    composable(Routes.SOLITAIRE) {
      SolitaireScreen(
        onBack = { navController.popBackStack() },
      )
    }
    composable(Routes.HANGMAN) { entry ->
      val settings = HangmanSettings.fromNames(
        categoryName = entry.arguments?.getString("category"),
        difficultyName = entry.arguments?.getString("difficulty"),
      )
      HangmanScreen(
        onBack = { navController.popBackStack() },
        initialSettings = settings,
      )
    }
    composable(Routes.CALCULUS) { entry ->
      val difficulty = CalcDifficulty.fromName(entry.arguments?.getString("difficulty"))
      CalculusScreen(
        onBack = { navController.popBackStack() },
        initialDifficulty = difficulty,
        onExperiment = { navController.navigate(Routes.calculusExperiment(difficulty)) },
      )
    }
    composable(Routes.CALC_EXPERIMENT) { entry ->
      val difficulty = CalcDifficulty.fromName(entry.arguments?.getString("difficulty"))
      CalcExperimentScreen(
        onBack = { navController.popBackStack() },
        initialDifficulty = difficulty,
      )
    }
    composable(Routes.TILT) { entry ->
      val difficulty = TiltDifficulty.fromName(entry.arguments?.getString("difficulty"))
      TiltScreen(
        onBack = { navController.popBackStack() },
        initialDifficulty = difficulty,
      )
    }
    composable(Routes.LUNAR_LANDER) {
      LanderScreen(
        onBack = { navController.popBackStack() },
      )
    }
    composable(Routes.LOBBY) {
      LobbyScreen(
        viewModel = viewModel,
        onBack = { navController.popBackStack() },
        onGameStart = { navController.navigate(Routes.GAME) },
      )
    }
    composable(Routes.GAME) {
      GameScreen(
        viewModel = viewModel,
        onGameOver = { navController.navigate(Routes.GAME_OVER) },
        onHelp = { navController.navigate(Routes.gameRules(state.game.name)) },
        onChat = { navController.navigate(Routes.CHAT) },
      )
    }
    composable(Routes.GAME_OVER) {
      GameOverScreen(
        viewModel = viewModel,
        onPlayAgain = { navController.popBackStack(Routes.GAME, inclusive = true) },
        onHome = { navController.popBackStack(Routes.HOME, inclusive = true) },
      )
    }
    composable(Routes.HELP) {
      HelpScreen(
        onBack = { navController.popBackStack() },
        onConnectionHelp = { navController.navigate(Routes.CONNECTION_HELP) },
        onGameRules = { navController.navigate(Routes.GAME_RULES_MENU) },
        onAbout = { navController.navigate(Routes.ABOUT) },
      )
    }
    composable(Routes.GAME_RULES_MENU) {
      GameRulesMenuScreen(
        onBack = { navController.popBackStack() },
        onGameSelect = { game -> navController.navigate(Routes.gameRules(game.name)) },
      )
    }
    composable(Routes.CONNECTION_HELP) {
      ConnectionHelpScreen(
        onBack = { navController.popBackStack() },
      )
    }
    composable(Routes.GAME_RULES) {
      val gameName = it.arguments?.getString("game") ?: "PRESIDENT"
      val game = Game.fromName(gameName) ?: Game.PRESIDENT
      GameRulesScreen(
        game = game,
        onBack = { navController.popBackStack() },
      )
    }
    composable(Routes.ABOUT) {
      AboutScreen(
        onBack = { navController.popBackStack() },
      )
    }
    composable(Routes.CHAT) {
      ChatScreen(
        viewModel = viewModel,
        onBack = { navController.popBackStack() },
      )
    }
    composable(Routes.SETTINGS) {
      SettingsScreen(
        onBack = { navController.popBackStack() },
      )
    }
    composable(Routes.HIGH_SCORES) {
      HighScoresScreen(
        onBack = { navController.popBackStack() },
      )
    }
  }
}
