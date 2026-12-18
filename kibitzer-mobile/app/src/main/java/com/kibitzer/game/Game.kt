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

package com.kibitzer.game

enum class Game(
  val description: String,
  val minPlayers: Int = 2,
  val maxPlayers: Int = 6,
  val selectable: Boolean = true,
) {
  PRESIDENT(
    "Play the same number of cards as the last play, one rank higher (3 through A). 2s are wild. Four of a kind clears the pile.",
    2,
    6,
  ),
  FREE("Free-for-all. Play any card higher than the last one played. Pick up if you can't.", 2, 6),
  CRAZY_EIGHTS("Match the rank or suit of the last card. 8s let you change suit. First to empty wins.", 2, 6),
  CHEAT(
    "Bid how many of the current rank you hold. Play them truthfully or get caught and pick up.",
    2,
    6,
    selectable = false,
  ),
  OLD_MAID("Find and discard pairs of matching rank. Last player holding a card loses.", 2, 6),
  GO_FISH(
    "Ask opponents for cards to complete sets of four. First to empty their hand wins.",
    2,
    6,
    selectable = false,
  ),
  BATTLE_BUGS(
    "Battleship on 3 sectors. Place 4 ships, fire and probe. First to sink all 4 wins.",
    2,
    2,
  ),
  SOLITAIRE(
    "Klondike Solitaire. Build 4 foundations from Ace to King. Single player.",
    1,
    1,
  ),
  HANGMAN(
    "Guess the hidden word one letter at a time. Six wrong guesses and the man hangs. " +
      "Single player.",
    1,
    1,
  ),
  CALCULUS(
    "Learn calculus the fun way. Three chapters of puzzles on limits, derivatives " +
      "and integrals. Single player.",
    1,
    1,
  ),
  ;

  companion object {
    fun fromName(name: String): Game? = entries.find { it.name.equals(name, ignoreCase = true) }
    /** Games offered for play. Rules pages remain reachable for all games. */
    val selectableGames: List<Game> = entries.filter { it.selectable }
  }
}
