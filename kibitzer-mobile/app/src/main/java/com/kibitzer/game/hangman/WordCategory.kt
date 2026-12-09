/*
  Kibitzer Mobile - Android frontend
  Copyright (C) 2026 Chris W. Sulston
  This program is free software: you can redistribute it and/or modify
  it under the terms of the GNU General Public License as published by
  the Free Software Foundation, either version 3 of the License, or
  (at your option) any later version.
  This program is distributed in the hope that it will be useful,
  but WITHOUT ANY WARRANTY; without even the implied warranty of
  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
  GNU General Public License for more details.
  You should have received a copy of the GNU General Public License
  along with this program.  If not, see <https://www.gnu.org/licenses/>.
*/
package com.kibitzer.game.hangman
/**
 * A themed word bank for Hangman.
 *
 * Each category keeps words in the 4..11 letter range so that every difficulty
 * band has usable material. Words are stored upper-case, A-Z only, with no
 * spaces or punctuation so the masking logic stays simple.
 */
enum class WordCategory(val displayName: String, val words: List<String>) {
  MATH("Math", listOf(
    "PRIME", "FACTOR", "VECTOR", "SQUARE", "ANGLE", "DIGIT", "GRAPH", "LOGIC",
    "CUBE", "ZERO", "RADIAN", "MATRIX", "TANGENT", "CALCULUS", "NUMBER",
    "EQUATION", "ALGEBRA", "INTEGER", "VARIABLE", "GEOMETRY", "INFINITY",
    "DERIVATIVE", "INTEGRAL", "FUNCTION", "POLYNOMIAL",
  )),
  SCIENCE("Science", listOf(
    "ATOM", "MOLE", "MASS", "FORCE", "ENERGY", "GRAVITY", "MATTER", "CELL",
    "GENE", "FOSSIL", "MINERAL", "ELECTRIC", "MAGNETIC", "ORGANIC", "NEUTRON",
    "PROTON", "PHOTON", "PLANET", "COMET", "NEBULA", "QUARTZ", "COPPER",
    "CARBON", "OXYGEN", "HYDROGEN", "NITROGEN", "MOLECULE", "ORGANISM",
    "VELOCITY", "MOMENTUM", "FRICTION", "MAGNET",
  )),
  CODE("Code", listOf(
    "BYTE", "CODE", "LOOP", "ARRAY", "STACK", "QUEUE", "CLASS", "METHOD",
    "OBJECT", "STRING", "BINARY", "POINTER", "RECURSION", "VARIABLE",
    "FUNCTION", "COMPILER", "DEBUGGER", "BOOLEAN", "INTEGER", "TOKEN",
    "SYNTAX", "CACHE", "THREAD", "SOCKET", "PIXEL", "VECTOR",
  )),
  NATURE("Nature", listOf(
    "LEAF", "TREE", "MOSS", "BIRD", "FISH", "WOLF", "BEAR", "FROG",
    "EAGLE", "RIVER", "FOREST", "MEADOW", "CANYON", "SUMMIT", "GLACIER",
    "VOLCANO", "ORCHID", "FALCON", "PIGEON", "RABBIT", "SQUIRREL",
    "BUTTERFLY", "DRAGONFLY", "MOUNTAIN", "CRYSTAL", "THUNDER", "RAINBOW",
    "OCEAN", "CORAL", "LAGOON", "PRAIRIE", "TUNDRA", "SAVANNA", "REDWOOD",
  )),
  FOOD("Food", listOf(
    "RICE", "SOUP", "CAKE", "PASTA", "SALAD", "BREAD", "CHEESE", "TOMATO",
    "BANANA", "ORANGE", "POTATO", "CARROT", "GARLIC", "PEPPER", "WALNUT",
    "ALMOND", "COFFEE", "MUFFIN", "BISCUIT", "SPINACH", "BROCCOLI", "AVOCADO",
    "LEMON", "GRAPE", "MELON", "ONION", "CURRY", "NOODLE", "BURGER",
    "PRETZEL", "CHOCOLATE", "STRAWBERRY", "PINEAPPLE", "CUCUMBER", "EGGPLANT",
    "SANDWICH",
  )),
  ;
  /**
   * Pick words whose length is within [minLen, maxLen]. If nothing matches
   * (an unusually narrow band) fall back to the full list so the game never
   * runs out of material.
   */
  fun wordsFor(minLen: Int, maxLen: Int): List<String> {
    val inRange = words.filter { it.length in minLen..maxLen }
    return if (inRange.isEmpty()) words else inRange
  }
}