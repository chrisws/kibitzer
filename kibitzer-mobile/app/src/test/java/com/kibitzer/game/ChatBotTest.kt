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

package com.kibitzer.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ChatBotTest {
  private val bot = ChatBot(Random(42))

  @Test
  fun `greet returns non-empty string`() {
    val greeting = bot.greet()
    assertTrue(greeting.isNotEmpty())
    assertTrue(greeting.contains("companion"))
  }

  @Test
  fun `respond to empty input`() {
    val response = bot.respond("")
    assertTrue(response.contains("Say something"))
  }

  @Test
  fun `respond to whitespace only input`() {
    val response = bot.respond("   ")
    assertTrue(response.contains("Say something"))
  }

  @Test
  fun `respond to bye`() {
    val response = bot.respond("bye")
    assertTrue(response.contains("Good game"))
  }

  @Test
  fun `respond to goodbye`() {
    val response = bot.respond("goodbye")
    assertTrue(response.contains("Good game"))
  }

  @Test
  fun `respond to exit`() {
    val response = bot.respond("exit")
    assertTrue(response.contains("Good game"))
  }

  @Test
  fun `respond to help`() {
    val response = bot.respond("help")
    assertTrue(response.contains("strategy"))
  }

  @Test
  fun `respond to restart clears state`() {
    bot.respond("hello there")
    val response = bot.respond("restart")
    assertTrue(response.contains("Fresh start"))
  }

  @Test
  fun `respond to i feel pattern`() {
    val response = bot.respond("i feel happy")
    assertTrue(response.contains("Why do you feel"))
    assertTrue(response.contains("you"))
  }

  @Test
  fun `respond to i am pattern`() {
    val response = bot.respond("i am confused")
    assertTrue(response.contains("Being"))
  }

  @Test
  fun `respond to i think pattern`() {
    val response = bot.respond("i think i should play the ace")
    assertTrue(response.contains("What leads you to think"))
  }

  @Test
  fun `respond to i want pattern`() {
    val response = bot.respond("i want to win")
    assertTrue(response.contains("What would having"))
  }

  @Test
  fun `respond to i need pattern`() {
    val response = bot.respond("i need a better hand")
    assertTrue(response.contains("How important is it"))
  }

  @Test
  fun `respond to because pattern`() {
    val response = bot.respond("i did that because i was bored")
    assertTrue(response.contains("reason") || response.contains("sure"))
  }

  @Test
  fun `respond to always pattern`() {
    val response = bot.respond("i always play the ace first")
    assertTrue(response.contains("exceptions"))
  }

  @Test
  fun `respond to never pattern`() {
    val response = bot.respond("i never lose")
    assertTrue(response.contains("exceptions"))
  }

  @Test
  fun `respond to should pattern`() {
    val response = bot.respond("i should play safer")
    assertTrue(response.contains("expectation"))
  }

  @Test
  fun `respond to everyone pattern`() {
    val response = bot.respond("everyone plays like that")
    assertTrue(response.contains("sure that applies"))
  }

  @Test
  fun `respond to nobody pattern`() {
    val response = bot.respond("nobody can beat me")
    assertTrue(response.contains("sure that applies"))
  }

  @Test
  fun `respond to hate pattern`() {
    val response = bot.respond("i hate losing")
    assertTrue(response.contains("Strong feelings"))
  }

  @Test
  fun `respond to love pattern`() {
    val response = bot.respond("i love this game")
    assertTrue(response.contains("appealing"))
  }

  @Test
  fun `respond to confused pattern`() {
    val response = bot.respond("feeling confused about the strategy")
    assertTrue(response.contains("Confusion is where good strategy begins"))
  }

  @Test
  fun `respond to sorry pattern`() {
    val response = bot.respond("sorry about that")
    assertTrue(response.contains("No apologies needed"))
  }

  @Test
  fun `respond to thank pattern`() {
    val response = bot.respond("thank you for the help")
    assertTrue(response.contains("Anytime"))
  }

  @Test
  fun `respond to who are you`() {
    val response = bot.respond("who are you")
    assertTrue(response.contains("AI game companion"))
  }

  @Test
  fun `respond to short input asks for more`() {
    val response = bot.respond("hi")
    assertTrue(response.contains("Give me a bit more"))
  }

  @Test
  fun `respond to repetition detects repeat`() {
    bot.respond("same message here")
    bot.respond("same message here")
    val response = bot.respond("same message here")
    assertTrue(response.contains("mentioned that a few times"))
  }

  @Test
  fun `respond returns non-empty for any input`() {
    val response = bot.respond("what is the meaning of life in card games")
    assertTrue(response.isNotEmpty())
  }

  @Test
  fun `respond is case insensitive`() {
    val r1 = bot.respond("BYE")
    assertTrue(r1.contains("Good game"))
  }

  @Test
  fun `respond to i dont know short input`() {
    val response = bot.respond("i don't know")
    assertTrue(response.contains("That's okay"))
  }

  @Test
  fun `multiple exchanges do not crash`() {
    val inputs =
      listOf(
        "hello",
        "how are you",
        "i feel great about my hand",
        "what should i play",
        "the cards are not in my favor",
        "i think i should bluff",
        "that was a good move",
        "thanks for the advice",
        "bye",
      )
    for (input in inputs) {
      val response = bot.respond(input)
      assertNotNull(response)
      assertTrue(response.isNotEmpty())
    }
  }

  @Test
  fun `greet is consistent`() {
    val b1 = ChatBot(Random(1))
    val b2 = ChatBot(Random(1))
    assertEquals(b1.greet(), b2.greet())
  }

  // --- mistakeLip ---

  @Test
  fun `mistakeLip returns non-empty string`() {
    val lip = bot.mistakeLip()
    assertTrue(lip.isNotEmpty())
  }

  @Test
  fun `mistakeLip is deterministic with seeded random`() {
    val b1 = ChatBot(Random(99))
    val b2 = ChatBot(Random(99))
    assertEquals(b1.mistakeLip(), b2.mistakeLip())
  }

  @Test
  fun `mistakeLip produces varied results over calls`() {
    val b = ChatBot(Random(7))
    val results = (1..20).map { b.mistakeLip() }.toSet()
    assertTrue(results.size > 1)
  }

  @Test
  fun `mistakeLip returns a sentence with punctuation`() {
    val lip = bot.mistakeLip()
    assertTrue(lip.contains(".") || lip.contains("!") || lip.contains("?"))
  }

  // --- personalityLine ---

  @Test
  fun `personalityLine returns non-empty string`() {
    val line = bot.personalityLine()
    assertTrue(line.isNotEmpty())
  }

  @Test
  fun `personalityLine is deterministic with seeded random`() {
    val b1 = ChatBot(Random(55))
    val b2 = ChatBot(Random(55))
    assertEquals(b1.personalityLine(), b2.personalityLine())
  }

  @Test
  fun `personalityLine produces varied results over calls`() {
    val b = ChatBot(Random(3))
    val results = (1..30).map { b.personalityLine() }.toSet()
    assertTrue(results.size > 1)
  }
}
