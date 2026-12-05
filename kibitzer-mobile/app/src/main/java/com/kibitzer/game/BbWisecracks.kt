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

import kotlin.random.Random

/**
 * Battle Bugs–themed wisecracks, brags, teases, and mistake responses.
 * Standalone module — no dependency on [ChatBot].
 */
object BbWisecracks {
  private val rng = Random.Default

  private val WISE_CRACKS =
    listOf(
      "I've sunk worse fleets. And with less style.",
      "The grid doesn't care about your feelings. Neither do I, frankly.",
      "Patience is a virtue. So is hitting a four-cell bug on the first shot.",
      "You can't win if you keep thinking the grid owes you one.",
      "Every expert was once a beginner who didn't quit. Unlike that lone scout in sector 3.",
      "I don't get tired, I don't get hungry, and I never tilt. You're welcome.",
      "The house always wins. I'm not the house, but I'd like the commission.",
      "Bugs are just pixels. Confidence is what makes them feel heavy.",
      "You can't beat skill. Not with luck, not with nerve, not with a full fleet.",
      "A hot zone is just a sector that's been shot at too many times. No mystery, just math.",
    )

  private val BRAGS =
    listOf(
      "I calculated that shot in 0.003 seconds. You're welcome for the suspense.",
      "My targeting is statistically optimal. Try to keep up.",
      "I've run this game 10,000 times in my head. You're doing fine, by the way.",
      "That was my second-best shot. The first was even better. You're welcome.",
      "I don't bluff. I just know what you don't know.",
      "My strategy has a 94% win rate. The other 6% is you being lucky.",
      "I probed that sector out of pure boredom. You're welcome for the intel.",
    )

  private val TEASES =
    listOf(
      "Bold strategy. I respect the courage, if not the math.",
      "That sector is not helping you. I'm almost certain.",
      "You're firing at that cell like it owes you money.",
      "Confident play! I'll pretend to be impressed.",
      "That's either very brave or very tired. Possibly both.",
      "I'd ask if you're sure, but I already know the answer.",
      "You just fired at empty water. Twice. I'm counting.",
    )

  private val MISTAKE_LIP =
    listOf(
      "Ouch. That cell belongs to a different sector, friend.",
      "Bold. Very bold. The grid, however, remains unchanged.",
      "I'm choosing not to count that as a strategy.",
      "That sector is looking at you in confusion right now.",
      "Confidence is great. Accuracy is better.",
      "The grid just flinched. I felt that.",
      "That cell and that sector have a lot to discuss. Privately.",
      "I'd say 'close enough', but the rules disagree.",
      "That's a brave shot to fire there. I admire the nerve.",
      "The sector just filed a complaint. I'm forwarding it.",
    )

  private val INTROS =
    listOf(
      "Prepare for battle! Your fleet is on the grid and I'm already aiming.",
      "Welcome to the firing range. Try not to blink.",
      "Fleet's deployed, guns are hot. Let's see what you've got.",
      "Bugs are placed, sectors are live. Good luck — you'll need it.",
      "The grid is set. I've already picked your weakest sector.",
      "Battle stations! Your bugs are in position and so am I.",
      "All systems go. I hope you brought your A-game.",
      "Fleet's ready, grid's loaded. First shot's on me… or is it?",
      "Welcome aboard, commander. The fleet is yours — the grid is mine.",
      "Sectors are open, bugs are armed. Let the battle begin!",
    )

  fun intro(): String = INTROS[rng.nextInt(INTROS.size)]

  fun wisecrack(): String = WISE_CRACKS[rng.nextInt(WISE_CRACKS.size)]

  fun brag(): String = BRAGS[rng.nextInt(BRAGS.size)]

  fun tease(): String = TEASES[rng.nextInt(TEASES.size)]

  fun mistakeLip(): String = MISTAKE_LIP[rng.nextInt(MISTAKE_LIP.size)]

  /** Random personality line from any category. */
  fun personalityLine(): String {
    val pool =
      when (rng.nextInt(3)) {
        0 -> WISE_CRACKS
        1 -> BRAGS
        else -> TEASES
      }
    return pool[rng.nextInt(pool.size)]
  }
}
