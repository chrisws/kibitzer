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
package com.kibitzer.ui.calc

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kibitzer.game.calc.CalcDifficulty
import com.kibitzer.game.calc.CalculusGame
import com.kibitzer.game.calc.Chapter
import com.kibitzer.ui.components.BackButton
import com.kibitzer.ui.components.LabelDropdown

/** One recorded action in the experiment ledger. */
private data class EffectEntry(
  val label: String,
  val delta: Int,
  val scoreBefore: Int,
  val scoreAfter: Int,
  val streakAfter: Int,
  val breakdown: String,
  val message: String,
)

/**
 * Interactive experiment harness for the calculus game. Drive answers and hints
 * and watch the simulated scoring effect: score before/after, the points
 * breakdown, streak change, and a running ledger of every action. Difficulty can
 * be switched live to compare how the multiplier scales the same answers.
 */
@Composable
fun CalcExperimentScreen(
  onBack: () -> Unit,
  initialDifficulty: CalcDifficulty = CalcDifficulty.DEFAULT,
) {
  val game = remember { CalculusGame().also { it.newGame(Chapter.LIMITS, initialDifficulty) } }
  var version by remember { mutableIntStateOf(0) }
  var ledger by remember { mutableStateOf<List<EffectEntry>>(emptyList()) }
  var lastEffect by remember { mutableStateOf<EffectEntry?>(null) }
  var hintsShown by remember { mutableStateOf(emptyList<String>()) }
  var answered by remember { mutableStateOf(false) }
  fun bump() {
    version++
  }
  val problem = game.currentProblem
    ?: run {
      Column(modifier = Modifier.padding(16.dp)) {
        Text("No problem loaded.")
        Button(onClick = { game.newGame(Chapter.LIMITS); bump() }) {
          Text("Start")
        }
      }
      return
    }
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(16.dp)
      .verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text("Score: ${game.score}", style = MaterialTheme.typography.titleMedium)
      Text("Streak: ${game.streak}", style = MaterialTheme.typography.titleMedium)
      Text(
        "Hints: ${game.hintsUsed}/${game.maxHints}",
        style = MaterialTheme.typography.titleMedium,
      )
    }
    LabelDropdown(
      label = "Difficulty",
      items = CalcDifficulty.entries.toList(),
      selected = game.level,
      labelOf = { it.displayName },
      onSelect = {
        game.setDifficulty(it)
        ledger = emptyList()
        lastEffect = null
        hintsShown = emptyList()
        answered = false
        bump()
      },
    )
    Text(
      text = "${game.level.displayName}: ${game.level.blurb} " +
        "(×${game.level.pointMultiplier} points)",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.fillMaxWidth(),
    )
    Card(modifier = Modifier.fillMaxWidth()) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(text = problem.prompt, style = MaterialTheme.typography.bodyLarge)
        problem.plot?.let { PlotCanvas(spec = it) }
        hintsShown.forEachIndexed { i, h ->
          Text(
            text = "Hint ${i + 1}: $h",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.secondary,
          )
        }
      }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      problem.options.forEach { option ->
        Button(
          onClick = {
            val scoreBefore = game.score
            val streakBefore = game.streak
            val hintsForProblem = game.hintsUsed
            val result = game.submit(option)
            val entry = EffectEntry(
              label = option,
              delta = result.pointsDelta,
              scoreBefore = scoreBefore,
              scoreAfter = game.score,
              streakAfter = game.streak,
              breakdown = breakdownFor(
                result.correct,
                hintsForProblem,
                streakBefore,
                game.level,
              ),
              message = result.message,
            )
            ledger = ledger + entry
            lastEffect = entry
            answered = true
            bump()
          },
          enabled = !answered,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(text = option)
        }
      }
    }
    lastEffect?.let { effect ->
      Card(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = "Effect of \"$effect.label\"",
            style = MaterialTheme.typography.titleSmall,
          )
          Text(
            text = "Score ${effect.scoreBefore} → ${effect.scoreAfter} " +
              "(${signed(effect.delta)})",
            style = MaterialTheme.typography.bodyMedium,
          )
          Text(text = effect.breakdown, style = MaterialTheme.typography.bodySmall)
          Text(
            text = effect.message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
    if (ledger.isNotEmpty()) {
      Card(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = "Ledger (${ledger.size} actions)",
            style = MaterialTheme.typography.titleSmall,
          )
          ledger.forEachIndexed { i, e ->
            Text(
              text = "${i + 1}. ${e.label} → ${signed(e.delta)} " +
                "(score ${e.scoreAfter}, streak ${e.streakAfter})",
              style = MaterialTheme.typography.bodySmall,
            )
          }
        }
      }
    }
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      BackButton(onClick = onBack, modifier = Modifier.weight(1f))
      OutlinedButton(
        onClick = {
          val scoreBefore = game.score
          val h = game.useHint()
          val entry = EffectEntry(
            label = "Hint",
            delta = game.score - scoreBefore,
            scoreBefore = scoreBefore,
            scoreAfter = game.score,
            streakAfter = game.streak,
            breakdown = "hint cost",
            message = h,
          )
          hintsShown = hintsShown + h
          ledger = ledger + entry
          lastEffect = entry
          bump()
        },
        enabled = game.hintsUsed < game.maxHints && !answered,
        modifier = Modifier.weight(1f),
      ) {
        Text("Hint (${game.hintsUsed + 1}/${game.maxHints})")
      }
      Button(
        onClick = {
          game.next()
          hintsShown = emptyList()
          answered = false
          bump()
        },
        enabled = answered,
        modifier = Modifier.weight(1f),
      ) {
        Text("Next")
      }
    }
  }
}

private fun breakdownFor(
  correct: Boolean,
  hints: Int,
  streakBefore: Int,
  level: CalcDifficulty,
): String {
  if (!correct) {
    return "wrong: streak reset, 0 points"
  }
  val base = if (hints > 0) 10 else 20
  val streakAfter = streakBefore + 1
  val bonus = if (streakAfter >= 3) (streakAfter * 5).coerceAtMost(50) else 0
  return "base $base + bonus $bonus = ${base + bonus}, ×${level.pointMultiplier} multiplier"
}

private fun signed(delta: Int): String =
  if (delta >= 0) "+$delta" else "$delta"