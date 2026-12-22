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
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kibitzer.game.calc.CalcDifficulty
import com.kibitzer.game.calc.CalculusGame
import com.kibitzer.game.calc.Chapter
import com.kibitzer.ui.components.BackButton
import com.kibitzer.ui.components.LabelDropdown
@Composable
fun CalculusScreen(
  onBack: () -> Unit,
  initialDifficulty: CalcDifficulty = CalcDifficulty.DEFAULT,
  onExperiment: () -> Unit = {},
) {
  val game = remember { CalculusGame().also { it.newGame(Chapter.LIMITS, initialDifficulty) } }
  var version by remember { mutableIntStateOf(0) }
  var resultMsg by remember { mutableStateOf("") }
  var hintsShown by remember { mutableStateOf(emptyList<String>()) }
  var answered by remember { mutableStateOf(false) }
  var showReference by remember { mutableStateOf(false) }
  val _version = version
  fun bump() {
    version++
  }
  val problem = game.currentProblem
    ?: run {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Text("No problem loaded.")
        Button(onClick = { game.newGame(Chapter.LIMITS); bump() }) {
          Text("Start")
        }
      }
      return
    }
  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(16.dp)
      .verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Status bar
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text("Score: ${game.score}", style = MaterialTheme.typography.titleMedium)
      Text("Streak: ${game.streak}", style = MaterialTheme.typography.titleMedium)
      Text(
        "Progress: ${(game.progress * 100).toInt()}%",
        style = MaterialTheme.typography.titleMedium,
      )
    }
    // Chapter selector
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Chapter.entries.forEach { ch ->
        val selected = ch == game.chapter
        OutlinedButton(
          onClick = {
            game.switchChapter(ch)
            resultMsg = ""
            hintsShown = emptyList()
            answered = false
            showReference = false
            bump()
          },
          modifier = Modifier.weight(1f),
        ) {
          Text(
            text = ch.displayName,
            color = if (selected) {
              MaterialTheme.colorScheme.primary
            } else {
              MaterialTheme.colorScheme.onSurface
            },
          )
        }
      }
    }
    // Chapter description
    Text(
      text = game.chapter.blurb,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.fillMaxWidth(),
    )
    // Difficulty selector
    LabelDropdown(
      label = "Difficulty",
      items = CalcDifficulty.entries.toList(),
      selected = game.level,
      labelOf = { it.displayName },
      onSelect = {
        game.setDifficulty(it)
        resultMsg = ""
        hintsShown = emptyList()
        answered = false
        showReference = false
        bump()
      },
    )
    Text(
      text = game.level.blurb,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.fillMaxWidth(),
    )
    OutlinedButton(
      onClick = onExperiment,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Text("Experiment: watch scoring effects")
    }
    // Reference toggle
    OutlinedButton(
      onClick = { showReference = !showReference },
      modifier = Modifier.fillMaxWidth(),
    ) {
      Text(if (showReference) "Hide Reference" else "Show Reference")
    }
    if (showReference) {
      Card(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = "${game.chapter.displayName} — Key Rules",
            style = MaterialTheme.typography.titleSmall,
          )
          game.chapter.reference.forEach { rule ->
            Text(
              text = "• $rule",
              style = MaterialTheme.typography.bodySmall,
            )
          }
        }
      }
    }
    // Problem prompt
    Card(modifier = Modifier.fillMaxWidth()) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = problem.prompt,
          style = MaterialTheme.typography.bodyLarge,
        )
        problem.plot?.let { plot ->
          PlotCanvas(spec = plot)
        }
        if (hintsShown.isNotEmpty()) {
          hintsShown.forEachIndexed { i, h ->
            Text(
              text = "Hint ${i + 1}: $h",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.secondary,
            )
          }
        }
      }
    }
    // Options
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      problem.options.forEach { option ->
        val isCorrect = answered && option == problem.answer
        Button(
          onClick = {
            val result = game.submit(option)
            resultMsg = result.message
            answered = true
            bump()
          },
          enabled = !answered,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = option,
            color = if (isCorrect) {
              MaterialTheme.colorScheme.primary
            } else {
              MaterialTheme.colorScheme.onSurface
            },
          )
        }
      }
    }
    // Result message
    if (resultMsg.isNotEmpty()) {
      Text(
        text = resultMsg,
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
      )
      if (answered) {
        Text(
          text = problem.explanation,
          style = MaterialTheme.typography.bodySmall,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    }
    // Action bar
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      BackButton(onClick = onBack, modifier = Modifier.weight(1f))
      OutlinedButton(
        onClick = {
          val h = game.useHint()
          hintsShown = hintsShown + h
          bump()
        },
        enabled = game.hintsUsed < game.maxHints && !answered,
        modifier = Modifier.weight(1f),
      ) {
        Text("Hint ${game.hintsUsed + 1}/${game.maxHints}")
      }
      Button(
        onClick = {
          game.next()
          resultMsg = ""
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