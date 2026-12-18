/*
 * kibitzer-mobile — a mobile client for the Kibitzer game server.
 * Copyright (C) 2026  Christopher Wright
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
import org.junit.Assert.assertTrue
import org.junit.Test
class ProblemBankDifficultyTest {
  @Test
  fun `easy uses the smaller original generator pool`() {
    val easy = ProblemBank(Random(7), CalcDifficulty.EASY)
    val medium = ProblemBank(Random(7), CalcDifficulty.MEDIUM)
    for (chapter in Chapter.entries) {
      assertTrue(easy.generators(chapter).size < medium.generators(chapter).size)
    }
  }
  @Test
  fun `medium and hard unlock the same extra generators`() {
    val medium = ProblemBank(Random(7), CalcDifficulty.MEDIUM)
    val hard = ProblemBank(Random(7), CalcDifficulty.HARD)
    for (chapter in Chapter.entries) {
      assertEquals(medium.generators(chapter).size, hard.generators(chapter).size)
    }
  }
  @Test
  fun `bank exposes its difficulty level`() {
    assertEquals(CalcDifficulty.HARD, ProblemBank(Random(1), CalcDifficulty.HARD).level)
    assertEquals(CalcDifficulty.DEFAULT, ProblemBank(Random(1)).level)
  }
  @Test
  fun `same seed and difficulty are deterministic`() {
    val a = ProblemBank(Random(99), CalcDifficulty.HARD)
    val b = ProblemBank(Random(99), CalcDifficulty.HARD)
    assertEquals(a.nextProblem(Chapter.INTEGRALS), b.nextProblem(Chapter.INTEGRALS))
  }
  @Test
  fun `hard difficulty triples the points for a correct answer`() {
    val game = CalculusGame(Random(42), CalcDifficulty.HARD)
    game.newGame(Chapter.LIMITS)
    val result = game.submit(game.currentProblem!!.answer)
    assertTrue(result.correct)
    assertEquals(20 * CalcDifficulty.HARD.pointMultiplier, result.pointsDelta)
  }
  @Test
  fun `setDifficulty changes the level and resets the game`() {
    val game = CalculusGame(Random(42))
    game.newGame(Chapter.LIMITS)
    game.submit(game.currentProblem!!.answer)
    game.setDifficulty(CalcDifficulty.MEDIUM)
    assertEquals(CalcDifficulty.MEDIUM, game.level)
    assertEquals(0, game.score)
    assertEquals(Chapter.LIMITS, game.chapter)
  }
  @Test
  fun `every generated problem stays valid at hard difficulty`() {
    val bank = ProblemBank(Random(5), CalcDifficulty.HARD)
    repeat(30) {
      val p = bank.nextProblem(Chapter.entries[it % Chapter.entries.size])
      assertTrue(p.options.contains(p.answer))
      assertTrue(p.hints.size == 3)
      assertTrue(p.prompt.isNotEmpty())
    }
  }
}