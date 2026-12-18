/*
 * kibitzer-mobile — a mobile client for the Kibitzer game server.
 * Copyright (C) 2025  Christopher Wright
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
package com.kibitzer.game.calc
import kotlin.random.Random
/** Result of submitting an answer. */
data class CalcSubmitResult(
  val correct: Boolean,
  val pointsDelta: Int,
  val message: String,
)
/**
 * Controller for the calculus game. Manages the current problem, running
 * score, streak, and chapter progress. Pure logic — no Android dependencies.
 */
class CalculusGame(
  private val rng: Random = Random.Default,
  difficulty: CalcDifficulty = CalcDifficulty.DEFAULT,
) {
  private var bank = ProblemBank(rng, difficulty)
  /** The difficulty level problems are generated for. */
  val level: CalcDifficulty
    get() = bank.level
  var currentProblem: Problem? = null
    private set
  var score: Int = 0
    private set
  var streak: Int = 0
    private set
  var answeredCount: Int = 0
    private set
  var correctCount: Int = 0
    private set
  var hintsUsed: Int = 0
    private set
  var chapter: Chapter = Chapter.LIMITS
    private set
  /** Start a new game in the given chapter at the current difficulty. */
  fun newGame(chapter: Chapter, difficulty: CalcDifficulty = level) {
    this.chapter = chapter
    bank = ProblemBank(rng, difficulty)
    score = 0
    streak = 0
    answeredCount = 0
    correctCount = 0
    hintsUsed = 0
    currentProblem = bank.nextProblem(chapter)
  }
  /**
   * Submit an answer for the current problem.
   * @return the result with points delta and a message.
   */
  fun submit(answer: String): CalcSubmitResult {
    val problem = currentProblem
      ?: return CalcSubmitResult(false, 0, "No active problem.")
    if (problem.isCorrect(answer)) {
      streak += 1
      correctCount += 1
      val base = if (hintsUsed > 0) 10 else 20
      val bonus = if (streak >= 3) (streak * 5).coerceAtMost(50) else 0
      val delta = (base + bonus) * level.pointMultiplier
      score += delta
      answeredCount += 1
      val msg = buildString {
        append("Correct! +$delta")
        if (bonus > 0) {
          append(" (streak ×$streak)")
        }
      }
      return CalcSubmitResult(true, delta, msg)
    }
    streak = 0
    answeredCount += 1
    return CalcSubmitResult(false, 0, "Not quite. The answer was ${problem.answer}.")
  }
  /** Reveal the next hint for the current problem. Costs 5 points per hint. */
  fun useHint(): String {
    val problem = currentProblem
      ?: return "No active problem."
    if (hintsUsed >= problem.hints.size) {
      return "No more hints for this problem."
    }
    hintsUsed++
    score = (score - 5).coerceAtLeast(0)
    return problem.hints[hintsUsed - 1]
  }
  /** Total hints available for the current problem. */
  val maxHints: Int
    get() = currentProblem?.hints?.size ?: 0
  /** Advance to the next problem in the current chapter. */
  fun next() {
    currentProblem = bank.nextProblem(chapter)
    hintsUsed = 0
  }
  /** Switch to a different chapter and start fresh. */
  fun switchChapter(chapter: Chapter) {
    newGame(chapter)
  }
  /** Change difficulty and start fresh in the current chapter. */
  fun setDifficulty(difficulty: CalcDifficulty) {
    newGame(chapter, difficulty)
  }
  /** Overall progress: fraction of problems answered correctly. */
  val progress: Double
    get() = if (answeredCount == 0) 0.0 else correctCount.toDouble() / answeredCount
}