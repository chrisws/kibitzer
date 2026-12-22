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

fun Game.rulesSections(): List<Pair<String, String>> =
  when (this) {
    Game.PRESIDENT -> presidentRules()
    Game.FREE -> freeRules()
    Game.CRAZY_EIGHTS -> crazyEightsRules()
    Game.CHEAT -> cheatRules()
    Game.OLD_MAID -> oldMaidRules()
    Game.GO_FISH -> goFishRules()
    Game.BATTLE_BUGS -> battleBugsRules()
    Game.SOLITAIRE -> solitaireRules()
    Game.HANGMAN -> hangmanRules()
    Game.CALCULUS -> calculusRules()
    Game.TILT -> tiltRules()
    Game.LUNAR_LANDER -> lunarLanderRules()
  }

private fun tiltRules(): List<Pair<String, String>> =
  listOf(
    "How to Play" to
      "Tip your phone to roll the ball through a maze. " +
      "Grab the coins on the way and reach the goal tile to drop to the next level.",
    "Objective" to "Clear every level of the chosen difficulty.",
    "Controls" to
      "Tilt the phone to steer. Tap Recalibrate to treat the current angle as level. " +
      "Holding the phone flat leaves the ball still.",
    "Scoring" to "+10 for each coin collected. Coins are not required to clear a level.",
  )

private fun lunarLanderRules(): List<Pair<String, String>> =
  listOf(
    "How to Play" to
      "Land the lunar module on the moon's surface. Use thrusters to control descent " +
      "and rotate to keep the lander upright.",
    "Objective" to "Land safely with low speed and minimal tilt.",
    "Controls" to
      "Use the on-screen buttons: left arrow rotates left, flame icon applies thrust, " +
      "right arrow rotates right. Watch your fuel and speed gauges.",
    "Scoring" to
      "+100 for landing safely, bonus for remaining fuel and slow descent speed. " +
      "Each level adds 50 points. Crash and lose!",
  )

private fun solitaireRules(): List<Pair<String, String>> =
  listOf(
    "How to Play" to
      "Build 4 foundation piles from Ace to King by suit. " +
      "Move cards from the stock to the waste, then to tableau columns " +
      "or foundations. Tableau columns must alternate colors in descending order.",
    "Objective" to "Move all 52 cards to the 4 foundation piles.",
    "Setup" to
      "28 cards are dealt to 7 tableau columns (1-7 cards each). " +
      "Remaining 24 cards form the stock. Only the top card of each column is face-up.",
    "Moves" to
      "Draw from stock to waste. Move cards between tableau columns " +
      "(alternating colors, descending). Move cards to foundations (same suit, ascending). " +
      "Kings can be moved to empty tableau columns.",
    "Scoring" to
      "+10 for waste/tableau to foundation, +5 for flipping a card, " +
      "-15 for foundation to tableau, -1 per undo.",
  )

private fun battleBugsRules(): List<Pair<String, String>> =
  listOf(
    "How to Play" to
      "Take turns firing at your opponent's 3 sectors. " +
      "Use sonar probes to reveal hidden bugs. " +
      "Destroy all 4 enemy bugs to win.",
    "Objective" to "Destroy all 4 enemy bugs before they destroy yours.",
    "Setup" to
      "Each player places 4 bugs on 3 sectors of 10×10 grids. " +
      "Bugs cannot overlap, cannot be in the hot zone, and max 2 per sector.",
    "Turns" to
      "Players alternate firing at opponent sectors. " +
      "You can also use sonar probes to scan a 3×3 area.",
    "Bugs" to
      "4 bugs: 3×3, 2×3/3×2, 1×3/3×1, 2×2. " +
      "Each bug has lives equal to its area (width × height).",
    "Probes" to
      "3 sonar probes per game. Each scans a 3×3 area and reports " +
      "how many bugs are hidden there. Cannot probe on consecutive turns.",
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

private fun hangmanRules(): List<Pair<String, String>> =
  listOf(
    "How to Play" to
      "Guess the hidden word one letter at a time. " +
      "Correct guesses reveal all occurrences of that letter. " +
      "Wrong guesses add a strike — too many strikes and you lose.",
    "Objective" to "Reveal all letters in the word before running out of strikes.",
    "Hints" to
      "Use a hint to reveal one letter for free. " +
      "Hints cost points and are limited per difficulty level.",
    "Scoring" to
      "+10 per correct letter, +5 per extra occurrence, " +
      "+5×streak bonus, −5 per wrong guess, −20 per hint, +100 win bonus.",
  )
private fun calculusRules(): List<Pair<String, String>> =
  listOf(
    "How to Play" to
      "Answer multiple-choice calculus problems across three chapters: " +
      "Limits, Derivatives, and Integrals. " +
      "See a step-by-step explanation after every answer.",
    "Objective" to "Answer as many problems correctly as possible.",
    "Hints" to
      "Use a hint to get a nudge before answering. " +
      "Hints cost 10 points and can only be used once per problem.",
    "Scoring" to
      "+20 for a correct first try, +10 if you used a hint, " +
      "+5×streak bonus (capped at 50) for 3+ correct in a row.",
  )