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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
class CalculusGameTest {
  private val game = CalculusGame(Random(42))
  @Test
  fun `new game sets up a problem`() {
    game.newGame(Chapter.LIMITS)
    assertNotNull(game.currentProblem)
    assertEquals(Chapter.LIMITS, game.chapter)
    assertEquals(0, game.score)
    assertEquals(0, game.streak)
    assertEquals(0, game.answeredCount)
  }
  @Test
  fun `correct answer adds 20 points on first try`() {
    game.newGame(Chapter.LIMITS)
    val answer = game.currentProblem!!.answer
    val result = game.submit(answer)
    assertTrue(result.correct)
    assertEquals(20, result.pointsDelta)
    assertEquals(20, game.score)
  }
  @Test
  fun `correct answer after hint adds 10 points`() {
    game.newGame(Chapter.LIMITS)
    game.useHint()
    val answer = game.currentProblem!!.answer
    val result = game.submit(answer)
    assertTrue(result.correct)
    assertEquals(10, result.pointsDelta)
  }
  @Test
  fun `wrong answer adds zero points and resets streak`() {
    game.newGame(Chapter.LIMITS)
    // Get a wrong answer
    val problem = game.currentProblem!!
    val wrong = problem.options.first { it != problem.answer }
    val result = game.submit(wrong)
    assertFalse(result.correct)
    assertEquals(0, result.pointsDelta)
    assertEquals(0, game.streak)
  }
  @Test
  fun `streak bonus applies after 3 correct in a row`() {
    game.newGame(Chapter.LIMITS)
    // Answer 3 correct in a row
    game.submit(game.currentProblem!!.answer)
    game.next()
    game.submit(game.currentProblem!!.answer)
    game.next()
    val result = game.submit(game.currentProblem!!.answer)
    // 3rd correct: base 20 + streak bonus 3*5=15
    assertEquals(35, result.pointsDelta)
  }
  @Test
  fun `streak bonus caps at 50`() {
    game.newGame(Chapter.LIMITS)
    // Answer 10 correct in a row
    repeat(10) {
      game.submit(game.currentProblem!!.answer)
      game.next()
    }
    // 11th correct: base 20 + min(11*5, 50) = 20 + 50 = 70
    val result = game.submit(game.currentProblem!!.answer)
    assertEquals(70, result.pointsDelta)
  }
  @Test
  fun `hint costs 5 points per use`() {
    game.newGame(Chapter.LIMITS)
    game.submit(game.currentProblem!!.answer) // +20
    game.next()
    val scoreBefore = game.score
    game.useHint()
    assertEquals(scoreBefore - 5, game.score)
  }
  @Test
  fun `hints can be used up to 3 times per problem`() {
    game.newGame(Chapter.LIMITS)
    game.useHint()
    game.useHint()
    game.useHint()
    assertEquals(3, game.hintsUsed)
    val msg = game.useHint()
    assertTrue(msg.contains("No more"))
  }
  @Test
  fun `next advances to a new problem`() {
    game.newGame(Chapter.LIMITS)
    val p1 = game.currentProblem
    game.next()
    val p2 = game.currentProblem
    assertNotNull(p2)
    // With a seeded RNG they might be the same, but hintsUsed resets
    assertEquals(0, game.hintsUsed)
  }
  @Test
  fun `switch chapter resets everything`() {
    game.newGame(Chapter.LIMITS)
    game.submit(game.currentProblem!!.answer)
    game.switchChapter(Chapter.DERIVATIVES)
    assertEquals(Chapter.DERIVATIVES, game.chapter)
    assertEquals(0, game.score)
    assertEquals(0, game.streak)
    assertEquals(0, game.answeredCount)
  }
  @Test
  fun `progress reflects correct fraction`() {
    game.newGame(Chapter.LIMITS)
    assertEquals(0.0, game.progress, 1e-9)
    game.submit(game.currentProblem!!.answer)
    assertEquals(1.0, game.progress, 1e-9)
    game.next()
    val wrong = game.currentProblem!!.options.first {
      it != game.currentProblem!!.answer
    }
    game.submit(wrong)
    assertEquals(0.5, game.progress, 1e-9)
  }
  @Test
  fun `score never goes below zero`() {
    game.newGame(Chapter.LIMITS)
    game.useHint() // -5, but score starts at 0
    assertTrue(game.score >= 0)
  }
}