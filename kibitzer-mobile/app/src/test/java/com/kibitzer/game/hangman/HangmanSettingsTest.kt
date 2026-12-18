/*
 * kibitzer-mobile — a mobile client for the Kibitzer game server.
 * Copyright (C) 2026  Chris Warren-Smith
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
package com.kibitzer.game.hangman
import org.junit.Assert.assertEquals
import org.junit.Test
class HangmanSettingsTest {
  @Test
  fun `default settings are math and easy`() {
    val s = HangmanSettings.DEFAULT
    assertEquals(WordCategory.MATH, s.category)
    assertEquals(HangmanDifficulty.EASY, s.difficulty)
  }
  @Test
  fun `fromNames rebuilds a round trip`() {
    val original = HangmanSettings(WordCategory.FOOD, HangmanDifficulty.HARD)
    val restored = HangmanSettings.fromNames(
      categoryName = original.category.name,
      difficultyName = original.difficulty.name,
    )
    assertEquals(original, restored)
  }
  @Test
  fun `fromNames falls back to default on unknown names`() {
    val s = HangmanSettings.fromNames("NOPE", "ALSO_NOPE")
    assertEquals(HangmanSettings.DEFAULT, s)
  }
  @Test
  fun `fromNames falls back to default on null names`() {
    val s = HangmanSettings.fromNames(null, null)
    assertEquals(HangmanSettings.DEFAULT, s)
  }
  @Test
  fun `fromNames keeps a valid category when difficulty is unknown`() {
    val s = HangmanSettings.fromNames("SCIENCE", "EXTREME")
    assertEquals(WordCategory.SCIENCE, s.category)
    assertEquals(HangmanDifficulty.EASY, s.difficulty)
  }
  @Test
  fun `fromNames keeps a valid difficulty when category is unknown`() {
    val s = HangmanSettings.fromNames("COOKING", "MEDIUM")
    assertEquals(WordCategory.MATH, s.category)
    assertEquals(HangmanDifficulty.MEDIUM, s.difficulty)
  }
  @Test
  fun `copy changes only the requested field`() {
    val s = HangmanSettings(WordCategory.NATURE, HangmanDifficulty.MEDIUM)
    val byCategory = s.copy(category = WordCategory.CODE)
    val byDifficulty = s.copy(difficulty = HangmanDifficulty.HARD)
    assertEquals(WordCategory.CODE, byCategory.category)
    assertEquals(HangmanDifficulty.MEDIUM, byCategory.difficulty)
    assertEquals(WordCategory.NATURE, byDifficulty.category)
    assertEquals(HangmanDifficulty.HARD, byDifficulty.difficulty)
  }
}