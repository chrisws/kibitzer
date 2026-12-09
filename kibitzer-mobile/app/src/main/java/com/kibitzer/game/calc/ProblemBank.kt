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
import kotlin.math.abs
import kotlin.random.Random
/**
 * Generates multiple-choice calculus problems for each [Chapter]. A seeded
 * [Random] makes generation deterministic for unit tests.
 */
class ProblemBank(private val rng: Random = Random.Default) {
  /** Return a fresh random problem from the given chapter. */
  fun nextProblem(chapter: Chapter): Problem = when (chapter) {
    Chapter.LIMITS -> pick(listOf(
      { limitDirectSubstitution() },
      { limitFactorCancel() },
      { limitSinOverX() },
      { limitExponentialE() },
    ))
    Chapter.DERIVATIVES -> pick(listOf(
      { derivativeAtPoint() },
      { derivativeMonomial() },
      { derivativeProductRule() },
    ))
    Chapter.INTEGRALS -> pick(listOf(
      { antiderivativeMonomial() },
      { definiteIntegralPolynomial() },
      { definiteIntegralLinear() },
    ))
  }
  private fun pick(gens: List<() -> Problem>): Problem = gens[rng.nextInt(gens.size)]()
  // ---------------------------------------------------------------- LIMITS
  private fun limitDirectSubstitution(): Problem {
    val a = rng.nextInt(1, 5).toDouble()
    val c0 = rng.nextInt(-5, 6).toDouble()
    val c1 = rng.nextInt(-5, 6).toDouble()
    val poly = Polynomial(listOf(c0, c1))
    val value = poly.evaluate(a)
    val prompt = "lim x→${fmt(a)} of (${poly})"
    return Problem(
      chapter = Chapter.LIMITS,
      prompt = prompt,
      options = numericOptions(value, rng),
      answer = fmt(value),
      hint = "Polynomials are continuous — just plug the value in.",
      explanation = "Substitute x = ${fmt(a)}: ${poly} = ${fmt(value)}.",
    )
  }
  private fun limitFactorCancel(): Problem {
    val n = rng.nextInt(2, 6)
    val a = rng.nextInt(2, 5).toDouble()
    val an = Math.pow(a, n.toDouble())
    val value = n * Math.pow(a, (n - 1).toDouble())
    val prompt = "lim x→${fmt(a)} of (x^$n − ${fmt(an)}) / (x − ${fmt(a)})"
    return Problem(
      chapter = Chapter.LIMITS,
      prompt = prompt,
      options = numericOptions(value, rng),
      answer = fmt(value),
      hint = "Factor x^n − a^n as (x − a)(x^(n−1) + … ) and cancel.",
      explanation =
        "(x^$n − ${fmt(an)})/(x − ${fmt(a)}) factors to x^(n−1) + a·x^(n−2) + … ; " +
        "at x = ${fmt(a)} that is $n·${fmt(a)}^(n−1) = ${fmt(value)}.",
    )
  }
  private fun limitSinOverX(): Problem = Problem(
    chapter = Chapter.LIMITS,
    prompt = "lim x→0 of sin(x) / x",
    options = listOf("1", "0", "∞", "undefined"),
    answer = "1",
    hint = "A famous special limit — squeeze it between x and x·cos(x)... or just recall it.",
    explanation = "This is a fundamental special limit: sin(x)/x → 1 as x → 0 (in radians).",
  )
  private fun limitExponentialE(): Problem {
    val e = Math.E
    return Problem(
      chapter = Chapter.LIMITS,
      prompt = "lim x→∞ of (1 + 1/x)^x",
      options = numericOptions(e, rng),
      answer = fmt(e),
      hint = "This limit defines the base of the natural logarithm.",
      explanation = "This is the definition of e ≈ ${fmt(e)}.",
    )
  }
  // ----------------------------------------------------------- DERIVATIVES
  private fun derivativeAtPoint(): Problem {
    val n = rng.nextInt(2, 6)
    val c = rng.nextInt(-5, 6).toDouble()
    val a = rng.nextInt(1, 4).toDouble()
    val poly = Polynomial.monomial(n, c)
    val value = poly.derivative().evaluate(a)
    val prompt = "d/dx of ${poly}, evaluated at x = ${fmt(a)}"
    return Problem(
      chapter = Chapter.DERIVATIVES,
      prompt = prompt,
      options = numericOptions(value, rng),
      answer = fmt(value),
      hint = "Power rule: d/dx c·x^n = c·n·x^(n−1).",
      explanation =
        "d/dx ${poly} = ${poly.derivative()}; at x = ${fmt(a)} that is ${fmt(value)}.",
    )
  }
  private fun derivativeMonomial(): Problem {
    val n = rng.nextInt(2, 6)
    val c = rng.nextInt(2, 9).toDouble()
    val poly = Polynomial.monomial(n, c)
    val correct = poly.derivative()
    return Problem(
      chapter = Chapter.DERIVATIVES,
      prompt = "d/dx of ${poly}",
      options = optionsWith(correct, rng),
      answer = correct.toString(),
      hint = "Bring the exponent down and multiply, then reduce the power by one.",
      explanation = "Power rule: d/dx ${poly} = ${correct}.",
    )
  }
  private fun derivativeProductRule(): Problem {
    val a = rng.nextInt(1, 5).toDouble()
    val b = rng.nextInt(-5, 6).toDouble()
    // x(ax + b) = a·x² + b·x
    val poly = Polynomial(listOf(0.0, b, a))
    val correct = poly.derivative()
    val sign = if (b < 0) "−" else "+"
    val prompt = "d/dx of x(${fmt(a)}x $sign ${fmt(abs(b))})"
    return Problem(
      chapter = Chapter.DERIVATIVES,
      prompt = prompt,
      options = optionsWith(correct, rng),
      answer = correct.toString(),
      hint = "Expand first: x(ax + b) = ax² + bx, then differentiate term by term.",
      explanation = "x(${fmt(a)}x $sign ${fmt(abs(b))}) = ${poly}; d/dx = ${correct}.",
    )
  }
  // ------------------------------------------------------------- INTEGRALS
  private fun antiderivativeMonomial(): Problem {
    val n = rng.nextInt(1, 5)
    val c = rng.nextInt(2, 9).toDouble()
    val poly = Polynomial.monomial(n, c)
    val correct = poly.antiderivative()
    return Problem(
      chapter = Chapter.INTEGRALS,
      prompt = "∫ ${poly} dx",
      options = optionsWithC(correct, rng),
      answer = "${correct.toString()} + C",
      hint = "Raise the power by one, then divide by the new power.",
      explanation = "∫ ${poly} dx = ${correct.toString()} + C.",
    )
  }
  private fun definiteIntegralPolynomial(): Problem {
    val c1 = rng.nextInt(-4, 5).toDouble()
    val c2 = rng.nextInt(-4, 5).toDouble()
    val a = rng.nextInt(0, 3).toDouble()
    val b = a + rng.nextInt(1, 4)
    val poly = Polynomial(listOf(c1, c2))
    val value = poly.definiteIntegral(a, b)
    val prompt = "∫ from ${fmt(a)} to ${fmt(b)} of (${poly}) dx"
    return Problem(
      chapter = Chapter.INTEGRALS,
      prompt = prompt,
      options = numericOptions(value, rng),
      answer = fmt(value),
      hint = "Antiderivative F, then F(b) − F(a).",
      explanation = "F(x) = ${poly.antiderivative()}; F(${fmt(b)}) − F(${fmt(a)}) = ${fmt(value)}.",
    )
  }
  private fun definiteIntegralLinear(): Problem {
    val m = rng.nextInt(-4, 5).toDouble()
    val k = rng.nextInt(-4, 5).toDouble()
    val a = rng.nextInt(0, 3).toDouble()
    val b = a + rng.nextInt(1, 4)
    val poly = Polynomial(listOf(k, m))
    val value = poly.definiteIntegral(a, b)
    val prompt = "∫ from ${fmt(a)} to ${fmt(b)} of (${fmt(m)}x ${if (k < 0) "−" else "+"} " +
      "${fmt(abs(k))}) dx"
    return Problem(
      chapter = Chapter.INTEGRALS,
      prompt = prompt,
      options = numericOptions(value, rng),
      answer = fmt(value),
      hint = "Antiderivative of mx + k is (m/2)x² + kx.",
      explanation = "Antiderivative = ${poly.antiderivative()}; value = ${fmt(value)}.",
    )
  }
  // --------------------------------------------------------------- helpers
  private fun optionsWith(correct: Polynomial, rng: Random): List<String> {
    val answer = correct.toString()
    val distractors = symbolicDistractors(correct, rng)
    return shuffle(listOf(answer) + distractors, rng)
  }
  private fun optionsWithC(correct: Polynomial, rng: Random): List<String> {
    val answer = "${correct.toString()} + C"
    val distractors = symbolicDistractors(correct, rng).map { "$it + C" }
    return shuffle(listOf(answer) + distractors, rng)
  }
  /** Build up to 3 plausible wrong renderings of a polynomial answer. */
  private fun symbolicDistractors(correct: Polynomial, rng: Random): List<String> {
    val correctStr = correct.toString()
    val pool = mutableListOf<String>()
    for (i in correct.coefficients.indices) {
      if (abs(correct.coefficients[i]) < 1e-9) {
        continue
      }
      pool += variant(correct, i) { it }
      pool += variant(correct, i) { c -> -c }
      pool += variant(correct, i) { c -> c + 1 }
      pool += variant(correct, i) { c -> c - 1 }
    }
    val distinct = pool.filter { it != correctStr }.distinct()
    return shuffle(distinct, rng).take(3)
  }
  private fun variant(
    base: Polynomial,
    index: Int,
    transform: (Double) -> Double,
  ): String {
    val coeffs = base.coefficients.toMutableList()
    coeffs[index] = transform(coeffs[index])
    return Polynomial(coeffs).toString()
  }
  /** [correct] plus 3 numeric distractors, shuffled. */
  private fun numericOptions(correct: Double, rng: Random): List<String> {
    val correctStr = fmt(correct)
    val offsets = listOf(1.0, -1.0, 2.0, -2.0, 0.5, -0.5, 3.0, -3.0)
    val seen = mutableSetOf(correctStr)
    val candidates = mutableListOf<Double>()
    for (o in offsets) {
      val v = correct + o
      if (seen.add(fmt(v))) {
        candidates.add(v)
      }
    }
    val chosen = shuffle(candidates, rng).take(3)
    val options = (listOf(correct) + chosen).map { fmt(it) }
    return shuffle(options, rng)
  }
  companion object {
    /** Format a number: integral values without decimals, others trimmed. */
    fun fmt(value: Double): String {
      if (abs(value - value.toLong()) < 1e-9) {
        return value.toLong().toString()
      }
      return String.format("%.3f", value).trimEnd('0').trimEnd('.')
    }
    private fun <T> shuffle(list: List<T>, rng: Random): List<T> {
      val result = list.toMutableList()
      for (i in result.indices.reversed()) {
        val j = rng.nextInt(i + 1)
        val tmp = result[i]
        result[i] = result[j]
        result[j] = tmp
      }
      return result
    }
  }
}