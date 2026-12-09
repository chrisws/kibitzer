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
import org.junit.Assert.assertTrue
import org.junit.Test
class ProblemBankTest {
  private val bank = ProblemBank(Random(123))
  @Test
  fun `every chapter produces a valid problem`() {
    for (chapter in Chapter.entries) {
      val p = bank.nextProblem(chapter)
      assertEquals(chapter, p.chapter)
      assertTrue(p.options.size >= 2)
      assertTrue(p.options.contains(p.answer))
      assertTrue(p.prompt.isNotEmpty())
      assertTrue(p.hints.size == 3)
      p.hints.forEach { assertTrue(it.isNotEmpty()) }
      assertTrue(p.explanation.isNotEmpty())
    }
  }
  @Test
  fun `limits problems have 4 options`() {
    repeat(20) {
      val p = bank.nextProblem(Chapter.LIMITS)
      assertEquals(4, p.options.size)
    }
  }
  @Test
  fun `derivatives problems have 4 options`() {
    repeat(20) {
      val p = bank.nextProblem(Chapter.DERIVATIVES)
      assertEquals(4, p.options.size)
    }
  }
  @Test
  fun `integrals problems have 4 options`() {
    repeat(20) {
      val p = bank.nextProblem(Chapter.INTEGRALS)
      assertEquals(4, p.options.size)
    }
  }
  @Test
  fun `sin over x problem always has answer 1`() {
    // Force the sin/x generator by checking all limits problems
    var found = false
    repeat(100) {
      val p = bank.nextProblem(Chapter.LIMITS)
      if (p.prompt.contains("sin(x)")) {
        found = true
        assertEquals("1", p.answer)
      }
    }
    assertTrue(found)
  }
  @Test
  fun `exponential e problem has answer near e`() {
    var found = false
    repeat(100) {
      val p = bank.nextProblem(Chapter.LIMITS)
      if (p.prompt.contains("(1 + 1/x)^x")) {
        found = true
        val v = p.answer.toDouble()
        assertTrue(Math.abs(v - Math.E) < 0.01)
      }
    }
    assertTrue(found)
  }
  @Test
  fun `antiderivative answers include + C`() {
    var found = false
    repeat(100) {
      val p = bank.nextProblem(Chapter.INTEGRALS)
      if (p.prompt.startsWith("∫") && !p.prompt.contains("from")) {
        found = true
        assertTrue(p.answer.endsWith("+ C"))
      }
    }
    assertTrue(found)
  }
  @Test
  fun `fmt formats integers without decimals`() {
    assertEquals("3", ProblemBank.fmt(3.0))
    assertEquals("-2", ProblemBank.fmt(-2.0))
    assertEquals("0", ProblemBank.fmt(0.0))
  }
  @Test
  fun `fmt formats non-integers with trimmed decimals`() {
    assertEquals("2.5", ProblemBank.fmt(2.5))
    assertEquals("1.25", ProblemBank.fmt(1.25))
  }
  @Test
  fun `seeded bank is deterministic`() {
    val b1 = ProblemBank(Random(99))
    val b2 = ProblemBank(Random(99))
    val p1 = b1.nextProblem(Chapter.LIMITS)
    val p2 = b2.nextProblem(Chapter.LIMITS)
    assertEquals(p1, p2)
  }
}