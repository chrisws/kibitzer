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

import kotlin.random.Random

class AiPlayer(
  private val seed: Long = 0L,
  private val difficulty: Difficulty = Difficulty.MEDIUM,
  val name: String = NAMES.random(),
  private val qLearner: QLearner? = null,
) {
  enum class Difficulty { EASY, MEDIUM, HARD }

  enum class Personality(
    val description: String,
  ) {
    AGGRESSIVE("plays boldly, takes risks"),
    CAUTIOUS("plays safe, avoids risks"),
    CHATTY("talks a lot, gives hints"),
    QUIET("barely speaks, focused"),
    COMPETITIVE("wants to win at all costs"),
    RELAXED("takes it easy, enjoys the game"),
  }

  val personality: Personality = Personality.entries.random()

  private val rng = Random(seed)
  private val opponentRanksSeen = mutableSetOf<Int>()

  companion object {
    val NAMES =
      listOf(
        "Ace",
        "Blaze",
        "Cleo",
        "Duke",
        "Echo",
        "Finn",
        "Gwen",
        "Hank",
        "Iris",
        "Jax",
        "Kira",
        "Luna",
        "Milo",
        "Nina",
        "Oscar",
        "Pip",
        "Quinn",
        "Rex",
        "Sage",
        "Tess",
        "Umbra",
        "Vex",
        "Wren",
        "Xena",
        "Yuri",
        "Zara",
      )

    /**
     * Creates an AiPlayer with a pre-trained Q-table loaded from assets.
     * Falls back to a fresh (untrained) table if the asset is missing.
     */
    fun create(
      context: android.content.Context,
      seed: Long = 0L,
      difficulty: Difficulty = Difficulty.MEDIUM,
    ): AiPlayer {
      val table = QTableLoader.load(context) ?: QTable()
      val epsilon =
        when (difficulty) {
          Difficulty.EASY -> 1.0f

          // pure random (Q-table unused)
          Difficulty.MEDIUM -> 0.3f

          Difficulty.HARD -> 0.0f // pure greedy
        }
      val learner = QLearner(table, epsilon = epsilon)
      return AiPlayer(
        seed = seed,
        difficulty = difficulty,
        qLearner = learner,
      )
    }
  }

  fun decide(
    controller: Controller,
    sessionId: Int,
  ): String {
    val player =
      controller.findSession(sessionId)
        ?: return "skip:"
    val room = controller.rooms[player.room]
    val rules = room.rules

    return when (rules) {
      is PresidentRules -> presidentMove(controller, player, room)
      is FreeRules -> freeMove(controller, player, room)
      is CrazyEightsRules -> crazyEightsMove(controller, player, room)
      is CheatRules -> cheatMove(controller, player, room)
      is OldMaidRules -> oldMaidMove(controller, player, room)
      is GoFishRules -> goFishMove(controller, player, room)
      else -> "skip:"
    }
  }

  private fun presidentMove(
    controller: Controller,
    player: Player,
    room: Room,
  ): String {
    val hand = player.hand
    val deck = room.deck

    // Reset opponent tracking at the start of a new game
    if (deck.discardSize == 0 && hand.size == 13) {
      opponentRanksSeen.clear()
    }
    // Track what was just played
    deck.lastPlay?.let { opponentRanksSeen.add(rank32(it)) }

    // EASY: simple heuristic
    if (difficulty == Difficulty.EASY) {
      return greedyPresidentMove(hand, deck)
    }

    // MEDIUM/HARD: hybrid heuristic + Q-table tiebreaking
    val hybrid = hybridPresidentMove(controller, player, room, hand, deck, qLearner)
    if (hybrid != null) return hybrid

    // Fallback: greedy heuristic
    return greedyPresidentMove(hand, deck)
  }

  /**
   * Hybrid strategy: score-based heuristic with Q-table tiebreaking.
   *
   * The heuristic does the primary decision-making using strategic scoring:
   * - Card isolation (prefer playing ranks with no neighbors)
   * - Group preservation (don't break pairs/triples)
   * - High-card priority (play Q/K/A early — hard to play later)
   * - Strategic 2-play (save 2s for breaking runs, play in endgame)
   * - Endgame urgency (play aggressively when hand is small)
   *
   * The Q-table provides a small weighting factor to break close calls,
   * leveraging learned hand-size reduction preferences.
   */
  private fun hybridPresidentMove(
    controller: Controller,
    player: Player,
    room: Room,
    hand: Hand,
    deck: Deck,
    ql: QLearner?,
  ): String? {
    val lastRank = deck.lastPlay?.let { rank32(it) } ?: -1
    val lastSize = if (deck.discardSize == 0) 1 else deck.lastSize
    val neededSize = lastSize
    val byRank = hand.toList().groupBy { rank32(it) }

    // Build opponent card counts for state key (max 3 tracked)
    val oppCounts = IntArray(3)
    var oppIdx = 0
    for (sid in room.slots) {
      if (sid == -1 || sid == player.sessionId) continue
      if (oppIdx >= 3) break
      val opp = controller.findSession(sid) ?: continue
      oppCounts[oppIdx++] = opp.hand.size
    }
    while (oppIdx < 3) {
      oppCounts[oppIdx++] = 0
    }

    val state = QState.fromHand(hand, lastRank, lastSize, oppCounts, false)
    val stateKey = state.leanKey()

    data class ScoredAction(
      val action: Int,
      val score: Double,
      val rank: Int,
    )
    val plays = mutableListOf<ScoredAction>()

    // Score each valid play
    for ((rank, cards) in byRank) {
      if (cards.size < neededSize) continue
      val valid =
        if (rank == 12) {
          true
        } else if (lastRank == -1) {
          true
        } else if (lastRank == 12) {
          true
        } else {
          rank > lastRank
        }
      if (!valid) continue

      val action = QTable.rank32ToAction(rank)
      if (action < 0) continue

      val score = scorePlay(rank, cards.size, hand, neededSize, stateKey, ql)
      plays.add(ScoredAction(action, score, rank))
    }

    // Must play if a valid play exists — pickups only when stuck
    if (plays.isNotEmpty()) {
      val bestScore = plays.maxOf { it.score }
      // Difficulty controls the randomization band:
      // MEDIUM: wider band (±1.0) → more variety
      // HARD:   narrow band (±0.3) → mostly optimal, occasional surprise
      val band =
        when (difficulty) {
          Difficulty.MEDIUM -> 1.0
          Difficulty.HARD -> 0.3
          else -> 0.0
        }
      val close = plays.filter { it.score >= bestScore - band }
      val pick = close.random(rng)
      val cards = byRank[pick.rank]?.take(neededSize) ?: return null
      val play = Hand().apply { cards.forEach { add(it) } }
      return "putd:${play.toJson()}"
    }

    // No valid play — pick up (prefer deck over discard)
    if (deck.packSize > 0) return "picu:1"
    if (deck.discardSize > 0) return "picu:1"

    return null
  }

  /**
   * Score a play action using strategic heuristics + personality + Q-table weighting.
   * Higher score = better action.
   *
   * Personality modulates the weights:
   * - AGGRESSIVE/COMPETITIVE: value high cards, break groups sooner, urgent endgame
   * - CAUTIOUS/QUIET: preserve groups, play low, save 2s longer
   * - CHATTY/RELAXED: flatter scores → more random tiebreaks
   */
  private fun scorePlay(
    rank: Int,
    count: Int,
    hand: Hand,
    neededSize: Int,
    stateKey: String,
    ql: QLearner?,
  ): Double {
    var score = 0.0
    val handSize = hand.size
    val byRank = hand.toList().groupBy { rank32(it) }

    // Personality-derived modifiers
    val aggression =
      when (personality) {
        Personality.AGGRESSIVE, Personality.COMPETITIVE -> 1.3
        Personality.CAUTIOUS, Personality.QUIET -> 0.7
        else -> 1.0
      }
    val groupLoyalty =
      when (personality) {
        Personality.CAUTIOUS, Personality.QUIET -> 1.5
        Personality.AGGRESSIVE, Personality.COMPETITIVE -> 0.6
        else -> 1.0
      }
    val endgameThreshold =
      when (personality) {
        Personality.COMPETITIVE -> 5
        Personality.RELAXED -> 2
        else -> 3
      }

    // 1. Isolation: prefer playing ranks with fewer neighbors in hand.
    var neighbors = 0
    if (rank > 0 && byRank.containsKey(rank - 1)) neighbors++
    if (rank < 11 && byRank.containsKey(rank + 1)) neighbors++
    score -= neighbors * 2.0 * aggression

    // 2. Group preservation: don't break up pairs/triples.
    if (count > neededSize) {
      score -= (count - neededSize) * 3.0 * groupLoyalty
    }

    // 3. Card value: prefer playing high cards (Q/K/A are hard to play later).
    score += (rank - 6) * 0.3 * aggression

    // 4. 2s strategy: save for breaking runs, play in endgame.
    if (rank == 12) {
      if (handSize > 5) {
        score -= 4.0 * groupLoyalty
      } else {
        score += 3.0 * aggression
      }
    }

    // 5. Endgame urgency: play aggressively when close to finishing.
    if (handSize <= endgameThreshold) score += 2.0 * aggression

    // 6. Cunning: adjust based on what opponents have played.
    //    If opponents dumped low ranks, play slightly higher (stay ahead).
    //    If opponents dumped high ranks, safe to play lower.
    if (opponentRanksSeen.isNotEmpty()) {
      val avgOppRank = opponentRanksSeen.average().toInt()
      if (avgOppRank <= 3 && rank > 3) score += 0.5
      if (avgOppRank >= 8 && rank < 8) score += 0.5
    }

    // 7. Q-table weighting (small factor for tiebreaking close calls).
    if (ql != null) {
      val action = QTable.rank32ToAction(rank)
      if (action >= 0) {
        val qValue = ql.table.get(stateKey, action)
        score += qValue * 0.15
      }
    }

    return score
  }

  private fun greedyPresidentMove(
    hand: Hand,
    deck: Deck,
  ): String {
    val last = deck.lastPlay
    val lastRank = last?.let { rank32(it) }
    val neededSize = if (deck.discardSize == 0) 1 else deck.lastSize

    val byRank = hand.toList().groupBy { rank32(it) }

    val validPlays =
      byRank
        .filter { (rank, cards) ->
          cards.size >= neededSize && isValidPresidentRank(rank, lastRank)
        }.map { (rank, cards) ->
          Hand().apply { cards.take(neededSize).forEach { add(it) } }
        }

    val nonEmptyPlays = validPlays.filter { it.size > 0 }
    if (nonEmptyPlays.isNotEmpty()) {
      val play = nonEmptyPlays.minBy { rank32(it.toList().first()) }
      return "putd:${play.toJson()}"
    }

    return "picu:1"
  }

  private fun isValidPresidentRank(
    rank: Int,
    lastRank: Int?,
  ): Boolean {
    if (rank == rank32(Card.TWO_CLUBS)) return true
    if (lastRank == null) return true
    if (lastRank == rank32(Card.TWO_CLUBS)) return true
    return rank > lastRank
  }

  private fun freeMove(
    controller: Controller,
    player: Player,
    room: Room,
  ): String {
    val hand = player.hand
    val deck = room.deck

    if (hand.size == 0) return "skip:"

    val last = deck.lastPlay
    if (last == null) {
      val lowest = hand.toList().minBy { rank2A(it) }
      return "putd:[\"${lowest.code}\"]"
    }

    val validCards = hand.toList().filter { rank2A(it) > rank2A(last) }
    if (validCards.isNotEmpty()) {
      val card = validCards.minBy { rank2A(it) }
      return "putd:[\"${card.code}\"]"
    }

    return "picu:1"
  }

  private fun crazyEightsMove(
    controller: Controller,
    player: Player,
    room: Room,
  ): String {
    val hand = player.hand
    val deck = room.deck

    val eights = hand.toList().filter { it.code[0] == '8' }
    val last = deck.lastPlay

    if (last == null) {
      if (eights.isNotEmpty() && difficulty == Difficulty.HARD) {
        return "putd:[\"${eights[0].code}\"]"
      }
      val lowest = hand.toList().minBy { rank2A(it) }
      return "putd:[\"${lowest.code}\"]"
    }

    val matching = hand.toList().filter { rank2A(it) == rank2A(last) || it.suit == last.suit }
    if (matching.isNotEmpty()) {
      val card = matching.minBy { it.ordinal }
      return "putd:[\"${card.code}\"]"
    }

    if (eights.isNotEmpty()) {
      return "putd:[\"${eights[0].code}\"]"
    }

    return "picu:1"
  }

  private fun cheatMove(
    controller: Controller,
    player: Player,
    room: Room,
  ): String {
    val hand = player.hand
    val cheatState = room.cheatState

    when (cheatState.phase) {
      CheatState.Phase.BIDDING -> {
        val matching = hand.toList().count { rank2A(it) == cheatState.currentRank }
        val bid =
          if (difficulty == Difficulty.EASY && rng.nextBoolean()) {
            matching + 1
          } else {
            matching.coerceAtMost(hand.size)
          }
        return "bid:$bid"
      }

      CheatState.Phase.PLAYING -> {
        val toPlay =
          hand
            .toList()
            .filter { rank2A(it) == cheatState.currentRank }
            .take(cheatState.bid)
        val final =
          if (toPlay.size >= cheatState.bid) {
            toPlay
          } else {
            toPlay +
              hand
                .toList()
                .filter { rank2A(it) != cheatState.currentRank }
                .take(cheatState.bid - toPlay.size)
          }
        if (final.isEmpty()) return "skip:"
        val h = Hand().apply { final.forEach { add(it) } }
        return "putd:${h.toJson()}"
      }

      CheatState.Phase.RESOLVING -> { }
    }
    return "skip:"
  }

  /**
   * Discards every complete pair in hand, or sends an empty selection to draw
   * a card when no pairs remain.
   */
  private fun oldMaidMove(
    controller: Controller,
    player: Player,
    room: Room,
  ): String {
    val pairs = OldMaidRules.pairedCards(player.hand)
    if (pairs.isEmpty()) {
      return "putd:[]"
    }
    val hand = Hand().apply { pairs.forEach { add(it) } }
    return "putd:${hand.toJson()}"
  }

  private fun goFishMove(
    controller: Controller,
    player: Player,
    room: Room,
  ): String {
    val hand = player.hand
    val room2 = controller.rooms[player.room]

    val myRanks = hand.toList().map { rank2A(it) }.toSet()
    if (myRanks.isEmpty()) return "picu:1"

    val targetRank = myRanks.toList().randomElement(rng)

    val opponents =
      room2.slots
        .filter { sid -> sid != -1 && sid != player.sessionId }
        .shuffled(rng)

    if (opponents.isEmpty()) return "picu:1"

    val targetId = opponents.first()
    val rankChar = rankToChar(targetRank)
    return "ask:$targetId:$rankChar"
  }
}
