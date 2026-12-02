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

package com.kibitzer.model

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

object HighScoreManager {
  private const val PREFS_NAME = "kibitzer_high_scores"
  private const val KEY_SCORES = "scores"

  private var appContext: Context? = null
  private val gson = Gson()
  private var scores: MutableList<HighScore> = mutableListOf()

  fun init(context: Context) {
    appContext = context.applicationContext
    loadScores()
  }

  fun getScores(): List<HighScore> = scores.toList()

  fun getScores(game: String): List<HighScore> = scores.filter { it.game == game }.toList()

  fun addScore(score: HighScore) {
    scores = manageScores(scores, score).toMutableList()
    saveScores()
  }

  fun manageScores(
    existing: List<HighScore>,
    newScore: HighScore,
  ): List<HighScore> {
    val combined = existing + newScore
    return combined
      .sortedByDescending { it.score }
      .take(HighScore.MAX_SCORES)
  }

  fun clearScores() {
    scores.clear()
    saveScores()
  }

  fun isHighScore(candidate: HighScore): Boolean {
    if (scores.size < HighScore.MAX_SCORES) return true
    val lowest = scores.lastOrNull()?.score ?: 0
    return candidate.score > lowest
  }

  private fun loadScores() {
    val prefs = appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) ?: return
    val json = prefs.getString(KEY_SCORES, null) ?: return
    try {
      val type = object : TypeToken<MutableList<HighScore>>() {}.type
      scores = gson.fromJson(json, type) ?: mutableListOf()
    } catch (e: Exception) {
      scores = mutableListOf()
    }
  }

  private fun saveScores() {
    val prefs = appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) ?: return
    val json = gson.toJson(scores)
    prefs.edit().putString(KEY_SCORES, json).apply()
  }
}
