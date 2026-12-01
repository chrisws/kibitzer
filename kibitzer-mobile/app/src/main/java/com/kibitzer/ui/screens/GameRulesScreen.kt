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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kibitzer.game.Game
import com.kibitzer.ui.components.BackButton

@Composable
fun GameRulesScreen(
  game: Game,
  onBack: () -> Unit,
) {
  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .padding(16.dp)
        .verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Text(
      text = game.displayName(),
      style = MaterialTheme.typography.headlineLarge,
    )

    game.rulesSections().forEach { (title, body) ->
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
      )
      Text(
        text = body,
        style = MaterialTheme.typography.bodyLarge,
      )
    }

    Spacer(modifier = Modifier.height(16.dp))
    BackButton(onClick = onBack)
  }
}

fun Game.displayName(): String = name.replace("_", " ")

fun Game.rulesSections(): List<Pair<String, String>> {
  return when (this) {
    Game.PRESIDENT -> presidentRules()
    Game.FREE -> freeRules()
    Game.CRAZY_EIGHTS -> crazyEightsRules()
    Game.CHEAT -> cheatRules()
    Game.OLD_MAID -> oldMaidRules()
    Game.GO_FISH -> goFishRules()
    Game.BATTLESHIP -> battleshipRules()
    Game.RUMMIKUB -> rummikubRules()
  }
}

private fun battleshipRules(): List<Pair<String, String>> =
  listOf(
    "Objective" to "Sink all of your opponent's ships before they sink yours.",
    "Setup" to
      "Each player places 5 ships (sizes 5, 4, 3, 3, 2) on a 10x10 grid. " +
        "Ships cannot overlap and must stay within the grid.",
    "How to Play" to
      "Take turns firing at a grid cell. If you hit a ship, you fire again. " +
        "If you miss, turn passes to the other player.",
    "Winning" to "The first player to sink all enemy ships wins.",
  )

private fun rummikubRules(): List<Pair<String, String>> =
  listOf(
    "Objective" to "Be the first to play all tiles from your rack.",
    "Setup" to
      "Each player draws 14 tiles from a pool of 106 (1-13 in 4 colors + 2 jokers). " +
        "The first player must make an initial meld with a total value of at least 30.",
    "How to Play" to
      "Place tiles on the table in valid runs (same color, sequential) " +
        "or sets (same number, different colors). Jokers can substitute any tile.",
    "Drawing" to
      "If you cannot play, draw one tile from the pool.",
    "Winning" to "The first player to empty their rack wins.",
  )

private fun presidentRules(): List<Pair<String, String>> =
  listOf(
    "Objective" to "Be the first to get rid of all your cards.",
    "Setup" to
      "The deck is dealt evenly among all players. " +
        "The player with the 3 of Clubs starts.",
    "How to Play" to
      "Play the same number of cards as the last play, all of the same rank, " +
        "one rank higher than the last play (3 through A). " +
        "If the discard pile is empty, play any cards of the same rank.",
    "Wild Cards" to
      "2s are wild — you can play them at any time, any number, " +
        "regardless of the last play.",
    "Clearing the Pile" to
      "Playing the 3 of Clubs, the 10 of Clubs, or four of a kind " +
        "clears the discard pile. The next player can play anything.",
    "Picking Up" to
      "If you can't make a valid play, you must pick up the entire discard pile. " +
        "Your turn is then over.",
  )

private fun freeRules(): List<Pair<String, String>> =
  listOf(
    "Objective" to "Be the first to get rid of all your cards.",
    "Setup" to "The deck is dealt evenly among all players.",
    "How to Play" to
      "Play any card higher in rank than the last card played. " +
        "If the discard pile is empty, play any card.",
    "Picking Up" to
      "If you can't play a higher card, pick up the entire discard pile. " +
        "Your turn is then over.",
  )

private fun crazyEightsRules(): List<Pair<String, String>> =
  listOf(
    "Objective" to "Be the first to get rid of all your cards.",
    "Setup" to
      "The deck is dealt evenly among all players. " +
        "One card is flipped to start the discard pile.",
    "How to Play" to
      "Match the rank or suit of the top card on the discard pile. " +
        "You may play multiple cards of the same rank or suit.",
    "Eights" to
      "8s are wild. When you play an 8, you declare the new suit " +
        "that the next player must match.",
    "Picking Up" to
      "If you can't match the rank or suit, pick up the entire discard pile. " +
        "Your turn is then over.",
  )

private fun cheatRules(): List<Pair<String, String>> =
  listOf(
    "Objective" to "Be the first to get rid of all your cards.",
    "Setup" to
      "The deck is dealt evenly among all players. " +
        "One card is flipped to set the starting rank.",
    "How to Play" to
      "Bid how many cards of the current rank you hold. " +
        "Play that many cards of the matching rank face down.",
    "Bluffing" to
      "You may lie about your bid. Other players can call your bluff. " +
        "If you're caught, you must pick up the entire discard pile.",
    "Rank Progression" to
      "After all players have played, the rank advances (3→4→5…→A). " +
        "The round repeats until someone runs out of cards.",
  )

private fun oldMaidRules(): List<Pair<String, String>> =
  listOf(
    "Objective" to
      "Get rid of all your cards. The last player holding a card loses.",
    "Setup" to
      "All cards are dealt out except one (the Old Maid). " +
        "Each player discards any pairs of matching rank they hold.",
    "How to Play" to
      "On your turn, ask another player for a specific card rank. " +
        "If they have it, they give it to you and you discard any new pairs. " +
        "If they don't, you draw from the top of the deck.",
    "Losing" to
      "The player left holding the single unmatched card (the Old Maid) loses.",
  )

private fun goFishRules(): List<Pair<String, String>> =
  listOf(
    "Objective" to
      "Be the first to complete all sets of four matching cards.",
    "Setup" to "The deck is dealt evenly among all players.",
    "How to Play" to
      "Ask another player for a specific card you need to complete a set of four. " +
        "If they have it, they give it to you and you take another turn. " +
        "If they don't, you draw from the top of the deck (\"Go fish!\").",
    "Sets" to
      "A set is four cards of the same rank. Discard completed sets. " +
        "First to complete all sets wins.",
  )
