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
 * Stores Q-values for (state, action) pairs.
 *
 * Actions are indexed 0..14:
 *   0  = pick up from deck
 *   1  = pick up discard
 *   2  = play 3s
 *   3  = play 4s
 *   ...
 *   13 = play Aces
 *   14 = play 2s
 */
class QTable {
  companion object {
    const val ACTION_PICKUP_DECK = 0
    const val ACTION_PICKUP_DISCARD = 1
    const val ACTION_PLAY_3 = 2
    const val ACTION_PLAY_4 = 3
    const val ACTION_PLAY_5 = 4
    const val ACTION_PLAY_6 = 5
    const val ACTION_PLAY_7 = 6
    const val ACTION_PLAY_8 = 7
    const val ACTION_PLAY_9 = 8
    const val ACTION_PLAY_10 = 9
    const val ACTION_PLAY_J = 10
    const val ACTION_PLAY_Q = 11
    const val ACTION_PLAY_K = 12
    const val ACTION_PLAY_A = 13
    const val ACTION_PLAY_2 = 14
    const val NUM_ACTIONS = 15

    fun actionToRank32(action: Int): Int =
      when (action) {
        ACTION_PICKUP_DECK, ACTION_PICKUP_DISCARD -> -1
        ACTION_PLAY_3 -> 0
        ACTION_PLAY_4 -> 1
        ACTION_PLAY_5 -> 2
        ACTION_PLAY_6 -> 3
        ACTION_PLAY_7 -> 4
        ACTION_PLAY_8 -> 5
        ACTION_PLAY_9 -> 6
        ACTION_PLAY_10 -> 7
        ACTION_PLAY_J -> 8
        ACTION_PLAY_Q -> 9
        ACTION_PLAY_K -> 10
        ACTION_PLAY_A -> 11
        ACTION_PLAY_2 -> 12
        else -> -1
      }

    fun rank32ToAction(rank32Value: Int): Int =
      when (rank32Value) {
        0 -> ACTION_PLAY_3
        1 -> ACTION_PLAY_4
        2 -> ACTION_PLAY_5
        3 -> ACTION_PLAY_6
        4 -> ACTION_PLAY_7
        5 -> ACTION_PLAY_8
        6 -> ACTION_PLAY_9
        7 -> ACTION_PLAY_10
        8 -> ACTION_PLAY_J
        9 -> ACTION_PLAY_Q
        10 -> ACTION_PLAY_K
        11 -> ACTION_PLAY_A
        12 -> ACTION_PLAY_2
        else -> -1
      }

    fun fromJson(json: String): QTable {
      val table = QTable()
      for (line in json.lines()) {
        if (line.isBlank()) continue
        val colonIdx = line.indexOf(':')
        if (colonIdx == -1) continue
        val key = line.substring(0, colonIdx)
        val vals = line.substring(colonIdx + 1).split(',')
        val arr = FloatArray(NUM_ACTIONS)
        for (i in 0 until minOf(vals.size, NUM_ACTIONS)) {
          arr[i] = vals[i].toFloat()
        }
        table.values[key] = arr
      }
      return table
    }
  }

  internal val values = HashMap<String, FloatArray>()

  val size: Int get() = values.size

  fun get(
    stateKey: String,
    action: Int,
  ): Float {
    val arr = values[stateKey] ?: return 0f
    return if (action < arr.size) arr[action] else 0f
  }

  fun set(
    stateKey: String,
    action: Int,
    value: Float,
  ) {
    val arr = values.getOrPut(stateKey) { FloatArray(NUM_ACTIONS) }
    if (action < arr.size) {
      arr[action] = value
    }
  }

  fun update(
    stateKey: String,
    action: Int,
    reward: Float,
    nextMaxQ: Float,
    alpha: Float,
    gamma: Float,
  ) {
    val current = get(stateKey, action)
    val target = reward + gamma * nextMaxQ
    val updated = current + alpha * (target - current)
    set(stateKey, action, updated)
  }

  fun maxQ(stateKey: String): Float {
    val arr = values[stateKey] ?: return 0f
    var max = Float.NEGATIVE_INFINITY
    for (v in arr) {
      if (v > max) max = v
    }
    return if (max == Float.NEGATIVE_INFINITY) 0f else max
  }

  fun bestAction(stateKey: String): Int {
    val arr = values[stateKey] ?: return -1
    var bestIdx = 0
    var bestVal = Float.NEGATIVE_INFINITY
    for (i in arr.indices) {
      if (arr[i] > bestVal) {
        bestVal = arr[i]
        bestIdx = i
      }
    }
    return bestIdx
  }

  fun contains(stateKey: String): Boolean = values.containsKey(stateKey)

  fun toJson(): String {
    val sb = StringBuilder()
    for ((key, arr) in values) {
      sb.append(key)
      sb.append(':')
      for (i in arr.indices) {
        if (i > 0) sb.append(',')
        sb.append(arr[i])
      }
      sb.append('\n')
    }
    return sb.toString()
  }
}