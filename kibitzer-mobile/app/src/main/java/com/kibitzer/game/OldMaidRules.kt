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

/**
 * Old Maid rules.
 *
 * The deck holds 49 cards: a standard 52-card pack with three of the four
 * twos removed, leaving exactly one unpairable card — the Old Maid.
 *
 * On a turn a player discards any number of complete same-rank pairs, or
 * draws a single card from an opponent when no pairs remain. The round ends
 * when one player holds every remaining card; that player is stuck with the
 * Old Maid and loses.
 */
class OldMaidRules : Rules() {
  companion object {
    val OLD_MAID = Card.TWO_SPADES
    val DECK_CARDS: List<Card> =
      Card.entries.filter {
        it != Card.TWO_CLUBS && it != Card.TWO_DIAMONDS && it != Card.TWO_HEARTS
      }

    /** Cards in [hand] that belong to a matching-rank pair. */
    fun pairedCards(hand: Hand): List<Card> {
      val byRank = hand.toList().groupBy { rank2A(it) }
      return byRank.filterValues { it.size >= 2 }.values.flatten()
    }

    /** True when every card in [hand] belongs to a complete pair. */
    fun isAllPairs(hand: Hand): Boolean {
      if (hand.size == 0) return false
      return pairedCards(hand).size == hand.size
    }
  }

  override fun canPlay(
    deck: Deck,
    hand: Hand,
  ): Boolean = pairedCards(hand).isNotEmpty()

  override fun canRevoke(): Boolean = false

  override fun clearDiscard(hand: Hand): Boolean = false

  override fun faceDown(): Boolean = true

  override fun findValidCards(
    deck: Deck,
    hand: Hand,
  ): List<Card> = pairedCards(hand)

  override fun getRank(): CardRank = ::rank2A

  override fun handSize(players: Int): Int = 49 / players

  override fun invalidReason(
    deck: Deck,
    hand: Hand,
  ): String =
    if (hand.size == 0) {
      "select cards to discard"
    } else {
      "only complete pairs can be discarded"
    }

  override fun isValidPlay(
    deck: Deck,
    hand: Hand,
  ): Boolean = isAllPairs(hand)

  override fun isWinningPlay(
    deck: Deck,
    hand: Hand,
  ): Boolean = hand.size == 0

  override fun name(): String = "Old Maid"

  override fun noPlayTakesDiscard(): Boolean = false

  override fun pickupExplanation(
    deck: Deck,
    hand: Hand,
  ): String = "no pairs in hand — draw a card"

  override fun setNextTurn(hand: Hand): Boolean = true

  override fun url(): String = "https://en.wikipedia.org/wiki/Old_Maid_(card_game)"
}