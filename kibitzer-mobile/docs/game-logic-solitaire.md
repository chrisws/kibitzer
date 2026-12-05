# Game Logic — Solitaire (Klondike)

> Part of the Kibitzer Mobile game-logic documentation.
> See `game-logic.md` for core types, `architecture.md` for system overview.

## Overview

Solitaire (Klondike) is a **single-player** card game played with a
standard 52-card deck. The objective is to move all cards from the
**stock** (draw pile) to four **foundation** piles, building each
foundation up from Ace to King by suit.

### Architecture

Solitaire does **not** use the multiplayer card system. It has its own
controller (`SolitaireController`), its own state (`SolitaireState`),
and its own UI screens. It does not use `Room`, `Player`, `GameHandler`,
`Command`, or BLE transport.

The existing `Game` enum gains a `SOLITAIRE` entry so the lobby can
offer it. Game play is routed to `SolitaireController` instead of
`Controller`. No BLE session is created — the game is entirely local.

### Key Differences from Multiplayer Games

| Aspect | Multiplayer | Solitaire |
|---|---|---|
| Players | 2–6 | **1** |
| Transport | BLE GATT | **None (local)** |
| Turn system | Round-robin | **Free (any valid move)** |
| Win condition | Score-based | **All 52 cards to foundations** |
| AI | Opponent | **Hint / auto-complete** |
| Timer | None | **Yes (elapsed time)** |
| Scoring | Points per trick | **Time + moves + undo penalty** |

## Game Enum Addition

```kotlin
// game/Game.kt — add to existing enum
SOLITAIRE(
  "Klondike Solitaire. Build 4 foundations from Ace to King. Single player.",
  1,
  1,
),
```

`maxPlayers = 1` means no opponent slots are offered in the lobby.

## Core Types

### `SolitaireCard`

Reuses the existing `Card` enum (52 cards). No new card type needed.

### `Pile`

A single pile in the solitaire layout.

```kotlin
// game/sol/Pile.kt
package com.kibitzer.game.sol

enum class PileType {
  STOCK, WASTE, FOUNDATION, TABLEAU
}

class Pile(
  val type: PileType,
  val index: Int,  // 0..3 for foundations, 0..6 for tableau
) {
  val cards = mutableListOf<Card>()

  val top: Card? get() = cards.lastOrNull()
  val isEmpty: Boolean get() = cards.isEmpty()

  fun add(card: Card) { cards.add(card) }
  fun removeTop(): Card? = cards.removeLastOrNull()
  fun removeRange(from: Int): List<Card> {
    val result = cards.subList(from, cards.size).toList()
    cards.subList(from, cards.size).clear()
    return result
  }
}
```

### `SolitaireState`

Holds the complete game state.

```kotlin
// game/sol/SolitaireState.kt
package com.kibitzer.game.sol

class SolitaireState {
  val stock = Pile(PileType.STOCK, -1)
  val waste = Pile(PileType.WASTE, -1)
  val foundations = List(4) { Pile(PileType.FOUNDATION, it) }
  val tableau = List(7) { Pile(PileType.TABLEAU, it) }

  var moves: Int = 0
    private set
  var undos: Int = 0
    private set
  var elapsedSeconds: Long = 0
    private set
  var isComplete: Boolean = false
    private set

  private val undoStack = mutableListOf<List<CardMove>>()

  fun recordMove(moves: List<CardMove>) {
    this.moves++
    undoStack.add(moves)
  }

  fun undo(): Boolean {
    if (undoStack.isEmpty()) return false
    val lastMoves = undoStack.removeLast()
    lastMoves.forEach { it.reverse() }
    undos++
    return true
  }

  fun checkComplete() {
    isComplete = foundations.all { it.cards.size == 13 }
  }
}
```

### `CardMove`

Records a single card movement for undo support.

```kotlin
// game/sol/CardMove.kt
package com.kibitzer.game.sol

data class CardMove(
  val from: Pile,
  val to: Pile,
  val cards: List<Card>,  // one or more cards moved together
) {
  fun reverse(): CardMove = CardMove(to, from, cards)
}
```

### `SolitaireRules`

Validates moves and determines legal actions.

```kotlin
// game/sol/SolitaireRules.kt
package com.kibitzer.game.sol

object SolitaireRules {
  /**
   * Can [card] be placed on [pile]?
   * - Foundation: same suit, rank = top.rank + 1 (or Ace on empty)
   * - Tableau: opposite color, rank = top.rank + 1 (or any on empty)
   */
  fun canPlaceOn(
    card: Card,
    pile: Pile,
  ): Boolean {
    if (pile.isEmpty) {
      return when (pile.type) {
        PileType.FOUNDATION -> card.rank == 1  // Ace
        PileType.TABLEAU -> card.rank == 13    // King
        else -> false
      }
    }
    val top = pile.top!!
    return when (pile.type) {
      PileType.FOUNDATION ->
        card.suit == top.suit && card.rank == top.rank + 1
      PileType.TABLEAU ->
        card.suit.color != top.suit.color && card.rank == top.rank + 1
      else -> false
    }
  }

  /**
   * Can a run of cards starting at [fromPile][index] be moved?
   * Cards must be in descending order, alternating colors.
   */
  fun isValidRun(
    pile: Pile,
    index: Int,
  ): Boolean {
    if (index < 0 || index >= pile.cards.size) return false
    for (i in index until pile.cards.size - 1) {
      val a = pile.cards[i]
      val b = pile.cards[i + 1]
      if (a.suit.color == b.suit.color || a.rank != b.rank + 1) {
        return false
      }
    }
    return true
  }

  /**
   * Can face-down cards be flipped? (top of tableau is face-down
   * and the card below it forms a valid run start)
   */
  fun canFlip(pile: Pile): Boolean {
    if (pile.isEmpty) return false
    val top = pile.top!!
    return top.isFaceDown &&
      (pile.cards.size == 1 || SolitaireRules.isValidRun(pile, pile.cards.size - 2))
  }
}
```

### `SolitaireController`

Orchestrates the game. No BLE, no sessions.

```kotlin
// game/sol/SolitaireController.kt
package com.kibitzer.game.sol

class SolitaireController(
  private val drawCount: Int = 1,  // 1 = easy, 3 = hard
) {
  val state = SolitaireState()
  private val rng = Random.Default

  fun newGame() {
    state.stock.cards.clear()
    state.waste.cards.clear()
    state.foundations.forEach { it.cards.clear() }
    state.tableau.forEach { it.cards.clear() }
    state.moves = 0
    state.undos = 0
    state.elapsedSeconds = 0
    state.isComplete = false
    state.undoStack.clear()
    deal()
  }

  private fun deal() {
    val deck = (1..13).flatMap { rank ->
      (0..3).map { suit -> Card(rank, suit) }
    }.shuffled(rng)

    var i = 0
    for (col in 0..6) {
      for (row in 0 until col + 1) {
        val card = deck[i++]
        card.isFaceDown = row < col  // only top card is face-up
        state.tableau[col].add(card)
      }
    }
    state.stock.cards.addAll(deck.drop(i))
    state.stock.cards.forEach { it.isFaceDown = true }
  }

  fun draw(): List<Card> {
    if (state.stock.isEmpty) {
      // Recycle waste to stock
      if (state.waste.isEmpty) return emptyList()
      val recycled = state.waste.cards.reversed().toList()
      state.waste.cards.clear()
      recycled.forEach { it.isFaceDown = true }
      state.stock.cards.addAll(recycled)
    }
    val count = minOf(drawCount, state.stock.cards.size)
    val drawn = (0 until count).map { state.stock.removeTop()!! }
    drawn.forEach { it.isFaceDown = false }
    state.waste.cards.addAll(drawn)
    state.recordMove(drawn.map { CardMove(state.stock, state.waste, listOf(it)) })
    return drawn
  }

  fun move(
    from: Pile,
    index: Int,
    to: Pile,
  ): Boolean {
    if (!SolitaireRules.isValidRun(from, index)) return false
    val cards = from.removeRange(index)
    if (cards.isEmpty()) return false
    if (!SolitaireRules.canPlaceOn(cards.first(), to)) return false
    to.cards.addAll(cards)
    state.recordMove(listOf(CardMove(from, to, cards)))
    flipTop(from)
    state.checkComplete()
    return true
  }

  fun moveToFoundation(from: Pile, index: Int): Boolean {
    if (index != from.cards.size - 1) return false
    val card = from.top!!
    val foundation = state.foundations.firstOrNull {
      SolitaireRules.canPlaceOn(card, it)
    } ?: return false
    from.removeTop()
    foundation.add(card)
    state.recordMove(listOf(CardMove(from, foundation, listOf(card))))
    flipTop(from)
    state.checkComplete()
    return true
  }

  fun undo(): Boolean {
    return state.undo()
  }

  fun getHints(): List<Hint> {
    return findHints()
  }

  fun autoComplete() {
    while (!state.isComplete) {
      val hints = findHints()
      val foundationHints = hints.filter { it.to.type == PileType.FOUNDATION }
      val move = foundationHints.firstOrNull() ?: hints.firstOrNull()
      if (move == null) break
      executeHint(move)
    }
  }

  private fun flipTop(pile: Pile) {
    if (!pile.isEmpty && pile.top!!.isFaceDown) {
      pile.top!!.isFaceDown = false
    }
  }

  private fun findHints(): List<Hint> {
    val hints = mutableListOf<Hint>()
    // 1. Waste → Foundation
    state.waste.top?.let { card ->
      state.foundations.firstOrNull { SolitaireRules.canPlaceOn(card, it) }
        ?.let { hints.add(Hint(state.waste, state.waste.cards.size - 1, it)) }
    }
    // 2. Tableau → Foundation
    for (col in state.tableau) {
      col.top?.let { card ->
        if (!card.isFaceDown) {
          state.foundations.firstOrNull { SolitaireRules.canPlaceOn(card, it) }
            ?.let { hints.add(Hint(col, col.cards.size - 1, it)) }
        }
      }
    }
    // 3. Tableau → Tableau
    for (from in state.tableau) {
      for (i in 0 until from.cards.size) {
        if (from.cards[i].isFaceDown) break
        if (!SolitaireRules.isValidRun(from, i)) continue
        for (to in state.tableau) {
          if (to === from) continue
          if (SolitaireRules.canPlaceOn(from.cards[i], to)) {
            hints.add(Hint(from, i, to))
          }
        }
      }
    }
    return hints
  }

  private fun executeHint(hint: Hint) {
    if (hint.to.type == PileType.FOUNDATION) {
      moveToFoundation(hint.from, hint.index)
    } else {
      move(hint.from, hint.index, hint.to)
    }
  }
}
```

### `Hint`

```kotlin
// game/sol/Hint.kt
package com.kibitzer.game.sol

data class Hint(
  val from: Pile,
  val index: Int,
  val to: Pile,
)
```

### `Card` Extension

The existing `Card` enum needs a mutable `isFaceDown` property. Since
`Card` is an enum (immutable), we use a parallel set:

```kotlin
// game/sol/FaceDownSet.kt
package com.kibitzer.game.sol

/**
 * Tracks which cards are face-down. Since Card is an enum,
 * we maintain a set of face-down card identities.
 */
class FaceDownSet {
  private val faceDown = mutableSetOf<Card>()

  fun setFaceDown(card: Card, down: Boolean) {
    if (down) faceDown.add(card) else faceDown.remove(card)
  }

  fun isFaceDown(card: Card): Boolean = card in faceDown

  fun clear() { faceDown.clear() }
}
```

> **Note:** In the implementation, `Pile` stores `Card` values and the
> controller maintains a `FaceDownSet` to track orientation. The UI
> queries `faceDownSet.isFaceDown(card)` to render face-down cards.

## Scoring

Standard Klondike scoring:

| Action | Points |
|---|---|
| Waste → Foundation | +10 |
| Tableau → Foundation | +10 |
| Foundation → Tableau (undo) | −15 |
| Flip face-down card | +5 |
| Undo | −1 (penalty) |

```kotlin
// game/sol/SolitaireScore.kt
package com.kibitzer.game.sol

class SolitaireScore {
  var score: Int = 0
    private set

  fun addWasteToFoundation() { score += 10 }
  fun addTableauToFoundation() { score += 10 }
  fun addFoundationToTableau() { score -= 15 }
  fun addFlip() { score += 5 }
  fun addUndo() { score -= 1 }
}
```

## Timer

The controller tracks elapsed time. The UI updates a display via a
`LaunchedEffect` that ticks every second.

```kotlin
// In SolitaireController
fun tick() {
  if (!state.isComplete) {
    state.elapsedSeconds++
  }
}
```

## AI / Hints

Solitaire does not have an AI opponent. Instead it provides:

1. **Hint** — highlights the next suggested move (cycled through all
   available hints on repeated taps).
2. **Auto-complete** — when the player is stuck or taps "Finish", the
   controller automatically plays all remaining valid moves to
   foundations.

The hint system prioritises:
1. Moves to foundations (always safe)
2. Flips of face-down cards (reveals new cards)
3. Tableau-to-tableau moves (strategic)

## UI Design

### Layout

```
┌─────────────────────────────────┐
│  ⏱ 02:34   Score: 120   ☐ Undo │  ← Status bar
├─────────────────────────────────┤
│  [Stock] [Waste]  [F0][F1][F2][F3] │  ← Top row
├─────────────────────────────────┤
│                                 │
│  T0   T1   T2   T3   T4   T5   T6  │  ← Tableau (7 columns)
│  🂠   🂠   🂠   🂠   🂠   🂠   🂠   │
│  🂠   🂡   🂠   🂡   🂠   🂡   🂠   │
│  🂡   🂢   🂡   🂢   🂡   🂢   🂡   │
│  🂢   🂣   🂢   🂣   🂢   🂣   🂢   │
│  🂣   🂤   🂣   🂤   🂣   🂤   🂣   │
│  🂤   🂥   🂥   🂥   🂥   🂥   🂥   │
│                                 │
├─────────────────────────────────┤
│  [New Game] [Hint] [Auto-Finish]│  ← Action bar
└─────────────────────────────────┘
```

### Interaction

- **Tap stock** → draw 1 (or 3) cards to waste
- **Tap waste top** → auto-move to foundation if valid
- **Drag tableau run** → move to another tableau column or foundation
- **Tap tableau top** → auto-move to foundation if valid
- **Long-press** → hint (highlights source and destination)
- **Undo button** → reverse last move

### Compose Components

```
SolitaireScreen
├── StatusBar (timer, score, undo button)
├── TopRow
│   ├── StockPile
│   ├── WastePile
│   └── FoundationRow (4 × FoundationPile)
├── TableauRow (7 × TableauColumn)
│   └── CardView (face-up or face-down)
└── ActionBar (New Game, Hint, Auto-Finish)
```

### Card Rendering

- Face-up: standard card face (rank + suit symbol)
- Face-down: blue patterned back
- Selected: elevated with shadow + border highlight
- Hint: pulsing glow on source and destination

## Game Flow

```
┌──────────────┐
│   New Game   │
└──────┬───────┘
       ▼
┌──────────────┐     ┌──────────────┐
│   Deal Cards │────►│  Playing     │
└──────────────┘     └──────┬───────┘
                            │
              ┌─────────────┼─────────────┐
              ▼             ▼             ▼
        ┌──────────┐  ┌──────────┐  ┌──────────┐
        │  Draw    │  │  Move    │  │  Undo    │
        └──────────┘  └──────────┘  └──────────┘
              │             │             │
              └─────────────┼─────────────┘
                            ▼
                     ┌──────────────┐
                     │  Complete?   │
                     └──────┬───────┘
                            │ Yes
                            ▼
                     ┌──────────────┐
                     │  Win Screen  │
                     │ (time, score)│
                     └──────────────┘
```

## File Structure

```
app/src/main/java/com/kibitzer/game/sol/
├── SolitaireController.kt
├── SolitaireState.kt
├── SolitaireRules.kt
├── SolitaireScore.kt
├── Pile.kt
├── CardMove.kt
├── Hint.kt
└── FaceDownSet.kt

app/src/main/java/com/kibitzer/ui/sol/
├── SolitaireScreen.kt
├── SolitaireCardView.kt
├── SolitairePileView.kt
└── SolitaireStatusBar.kt

app/src/test/java/com/kibitzer/game/sol/
├── SolitaireRulesTest.kt
├── SolitaireControllerTest.kt
├── SolitaireScoreTest.kt
└── SolitaireStateTest.kt
```

## Testing Strategy

| Test | Coverage |
|---|---|
| `SolitaireRulesTest` | canPlaceOn, isValidRun, canFlip for all edge cases |
| `SolitaireControllerTest` | deal, draw (1/3), move, moveToFoundation, undo, recycle |
| `SolitaireScoreTest` | all scoring actions, negative scores |
| `SolitaireStateTest` | undo stack, completion detection |
| `SolitaireControllerTest` | autoComplete finishes a solvable game |
| `SolitaireControllerTest` | hint returns valid moves only |

## Open Questions

1. **Draw 1 vs Draw 3** — Should the player choose at game start, or
   should we offer both as difficulty levels?
2. **Joker support** — No. Standard 52-card deck only.
3. **Multiple decks** — No. Single 52-card deck.
4. **High scores** — Track best time and highest score in
   `HighScoreManager` under a `SOLITAIRE` key.
5. **Card animations** — Use Compose `animateItemPlacement` for
   smooth card transitions between piles.

</|think|>
- Now I have a good understanding of the documentation style. Let me write a comprehensive Solitaire game design document following the same patterns as the Battle Bugs doc.
- Solitaire (Klondike) is a single-player card game, which is different from the existing multiplayer games.
- Key design decisions:
  - Single player, no BLE needed
  - Uses standard 52-card deck
  - Has its own controller, state, and UI
  - Needs: stock, waste, 4 foundations, 7 tableau columns
  - Scoring based on time and moves
  - Optional: hint system, auto-complete
  - Timer
  - Undo support
</|think|>

052fb904TOOL:WRITE docs/game-logic-solitaire.md # Game Logic — Solitaire (Klondike)

> Part of the Kibitzer Mobile game-logic documentation.
> See `game-logic.md` for core types, `architecture.md` for system overview.

## Overview

Solitaire (Klondike) is a **single-player** card game played with a
standard 52-card deck. The objective is to move all cards from the
**stock** (draw pile) to four **foundation** piles, building each
foundation up from Ace to King by suit.

### Architecture

Solitaire does **not** use the multiplayer card system. It has its own
controller (`SolitaireController`), its own state (`SolitaireState`),
and its own UI screens. It does not use `Room`, `Player`, `GameHandler`,
`Command`, or BLE transport.

The existing `Game` enum gains a `SOLITAIRE` entry so the lobby can
offer it. Game play is routed to `SolitaireController` instead of
`Controller`. No BLE session is created — the game is entirely local.

### Key Differences from Multiplayer Games

| Aspect | Multiplayer | Solitaire |
|---|---|---|
| Players | 2–6 | **1** |
| Transport | BLE GATT | **None (local)** |
| Turn system | Round-robin | **Free (any valid move)** |
| Win condition | Score-based | **All 52 cards to foundations** |
| AI | Opponent | **Hint / auto-complete** |
| Timer | None | **Yes (elapsed time)** |
| Scoring | Points per trick | **Time + moves + undo penalty** |

## Game Enum Addition

```kotlin
// game/Game.kt — add to existing enum
SOLITAIRE(
  "Klondike Solitaire. Build 4 foundations from Ace to King. Single player.",
  1,
  1,
),
```

`maxPlayers = 1` means no opponent slots are offered in the lobby.

## Core Types

### `SolitaireCard`

Reuses the existing `Card` enum (52 cards). No new card type needed.

### `Pile`

A single pile in the solitaire layout.

```kotlin
// game/sol/Pile.kt
package com.kibitzer.game.sol

enum class PileType {
  STOCK, WASTE, FOUNDATION, TABLEAU
}

class Pile(
  val type: PileType,
  val index: Int,  // 0..3 for foundations, 0..6 for tableau
) {
  val cards = mutableListOf<Card>()

  val top: Card? get() = cards.lastOrNull()
  val isEmpty: Boolean get() = cards.isEmpty()

  fun add(card: Card) { cards.add(card) }
  fun removeTop(): Card? = cards.removeLastOrNull()
  fun removeRange(from: Int): List<Card> {
    val result = cards.subList(from, cards.size).toList()
    cards.subList(from, cards.size).clear()
    return result
  }
}
```

### `SolitaireState`

Holds the complete game state.

```kotlin
// game/sol/SolitaireState.kt
package com.kibitzer.game.sol

class SolitaireState {
  val stock = Pile(PileType.STOCK, -1)
  val waste = Pile(PileType.WASTE, -1)
  val foundations = List(4) { Pile(PileType.FOUNDATION, it) }
  val tableau = List(7) { Pile(PileType.TABLEAU, it) }

  var moves: Int = 0
    private set
  var undos: Int = 0
    private set
  var elapsedSeconds: Long = 0
    private set
  var isComplete: Boolean = false
    private set

  private val undoStack = mutableListOf<List<CardMove>>()

  fun recordMove(moves: List<CardMove>) {
    this.moves++
    undoStack.add(moves)
  }

  fun undo(): Boolean {
    if (undoStack.isEmpty()) return false
    val lastMoves = undoStack.removeLast()
    lastMoves.forEach { it.reverse() }
    undos++
    return true
  }

  fun checkComplete() {
    isComplete = foundations.all { it.cards.size == 13 }
  }
}
```

### `CardMove`

Records a single card movement for undo support.

```kotlin
// game/sol/CardMove.kt
package com.kibitzer.game.sol

data class CardMove(
  val from: Pile,
  val to: Pile,
  val cards: List<Card>,  // one or more cards moved together
) {
  fun reverse(): CardMove = CardMove(to, from, cards)
}
```

### `SolitaireRules`

Validates moves and determines legal actions.

```kotlin
// game/sol/SolitaireRules.kt
package com.kibitzer.game.sol

object SolitaireRules {
  /**
   * Can [card] be placed on [pile]?
   * - Foundation: same suit, rank = top.rank + 1 (or Ace on empty)
   * - Tableau: opposite color, rank = top.rank + 1 (or any on empty)
   */
  fun canPlaceOn(
    card: Card,
    pile: Pile,
  ): Boolean {
    if (pile.isEmpty) {
      return when (pile.type) {
        PileType.FOUNDATION -> card.rank == 1  // Ace
        PileType.TABLEAU -> card.rank == 13    // King
        else -> false
      }
    }
    val top = pile.top!!
    return when (pile.type) {
      PileType.FOUNDATION ->
        card.suit == top.suit && card.rank == top.rank + 1
      PileType.TABLEAU ->
        card.suit.color != top.suit.color && card.rank == top.rank + 1
      else -> false
    }
  }

  /**
   * Can a run of cards starting at [fromPile][index] be moved?
   * Cards must be in descending order, alternating colors.
   */
  fun isValidRun(
    pile: Pile,
    index: Int,
  ): Boolean {
    if (index < 0 || index >= pile.cards.size) return false
    for (i in index until pile.cards.size - 1) {
      val a = pile.cards[i]
      val b = pile.cards[i + 1]
      if (a.suit.color == b.suit.color || a.rank != b.rank + 1) {
        return false
      }
    }
    return true
  }

  /**
   * Can face-down cards be flipped? (top of tableau is face-down
   * and the card below it forms a valid run start)
   */
  fun canFlip(pile: Pile): Boolean {
    if (pile.isEmpty) return false
    val top = pile.top!!
    return top.isFaceDown &&
      (pile.cards.size == 1 || SolitaireRules.isValidRun(pile, pile.cards.size - 2))
  }
}
```

### `SolitaireController`

Orchestrates the game. No BLE, no sessions.

```kotlin
// game/sol/SolitaireController.kt
package com.kibitzer.game.sol

class SolitaireController(
  private val drawCount: Int = 1,  // 1 = easy, 3 = hard
) {
  val state = SolitaireState()
  private val rng = Random.Default

  fun newGame() {
    state.stock.cards.clear()
    state.waste.cards.clear()
    state.foundations.forEach { it.cards.clear() }
    state.tableau.forEach { it.cards.clear() }
    state.moves = 0
    state.undos = 0
    state.elapsedSeconds = 0
    state.isComplete = false
    state.undoStack.clear()
    deal()
  }

  private fun deal() {
    val deck = (1..13).flatMap { rank ->
      (0..3).map { suit -> Card(rank, suit) }
    }.shuffled(rng)

    var i = 0
    for (col in 0..6) {
      for (row in 0 until col + 1) {
        val card = deck[i++]
        card.isFaceDown = row < col  // only top card is face-up
        state.tableau[col].add(card)
      }
    }
    state.stock.cards.addAll(deck.drop(i))
    state.stock.cards.forEach { it.isFaceDown = true }
  }

  fun draw(): List<Card> {
    if (state.stock.isEmpty) {
      // Recycle waste to stock
      if (state.waste.isEmpty) return emptyList()
      val recycled = state.waste.cards.reversed().toList()
      state.waste.cards.clear()
      recycled.forEach { it.isFaceDown = true }
      state.stock.cards.addAll(recycled)
    }
    val count = minOf(drawCount, state.stock.cards.size)
    val drawn = (0 until count).map { state.stock.removeTop()!! }
    drawn.forEach { it.isFaceDown = false }
    state.waste.cards.addAll(drawn)
    state.recordMove(drawn.map { CardMove(state.stock, state.waste, listOf(it)) })
    return drawn
  }

  fun move(
    from: Pile,
    index: Int,
    to: Pile,
  ): Boolean {
    if (!SolitaireRules.isValidRun(from, index)) return false
    val cards = from.removeRange(index)
    if (cards.isEmpty()) return false
    if (!SolitaireRules.canPlaceOn(cards.first(), to)) return false
    to.cards.addAll(cards)
    state.recordMove(listOf(CardMove(from, to, cards)))
    flipTop(from)
    state.checkComplete()
    return true
  }

  fun moveToFoundation(from: Pile, index: Int): Boolean {
    if (index != from.cards.size - 1) return false
    val card = from.top!!
    val foundation = state.foundations.firstOrNull {
      SolitaireRules.canPlaceOn(card, it)
    } ?: return false
    from.removeTop()
    foundation.add(card)
    state.recordMove(listOf(CardMove(from, foundation, listOf(card))))
    flipTop(from)
    state.checkComplete()
    return true
  }

  fun undo(): Boolean {
    return state.undo()
  }

  fun getHints(): List<Hint> {
    return findHints()
  }

  fun autoComplete() {
    while (!state.isComplete) {
      val hints = findHints()
      val foundationHints = hints.filter { it.to.type == PileType.FOUNDATION }
      val move = foundationHints.firstOrNull() ?: hints.firstOrNull()
      if (move == null) break
      executeHint(move)
    }
  }

  private fun flipTop(pile: Pile) {
    if (!pile.isEmpty && pile.top!!.isFaceDown) {
      pile.top!!.isFaceDown = false
    }
  }

  private fun findHints(): List<Hint> {
    val hints = mutableListOf<Hint>()
    // 1. Waste → Foundation
    state.waste.top?.let { card ->
      state.foundations.firstOrNull { SolitaireRules.canPlaceOn(card, it) }
        ?.let { hints.add(Hint(state.waste, state.waste.cards.size - 1, it)) }
    }
    // 2. Tableau → Foundation
    for (col in state.tableau) {
      col.top?.let { card ->
        if (!card.isFaceDown) {
          state.foundations.firstOrNull { SolitaireRules.canPlaceOn(card, it) }
            ?.let { hints.add(Hint(col, col.cards.size - 1, it)) }
        }
      }
    }
    // 3. Tableau → Tableau
    for (from in state.tableau) {
      for (i in 0 until from.cards.size) {
        if (from.cards[i].isFaceDown) break
        if (!SolitaireRules.isValidRun(from, i)) continue
        for (to in state.tableau) {
          if (to === from) continue
          if (SolitaireRules.canPlaceOn(from.cards[i], to)) {
            hints.add(Hint(from, i, to))
          }
        }
      }
    }
    return hints
  }

  private fun executeHint(hint: Hint) {
    if (hint.to.type == PileType.FOUNDATION) {
      moveToFoundation(hint.from, hint.index)
    } else {
      move(hint.from, hint.index, hint.to)
    }
  }
}
```

### `Hint`

```kotlin
// game/sol/Hint.kt
package com.kibitzer.game.sol

data class Hint(
  val from: Pile,
  val index: Int,
  val to: Pile,
)
```

### `Card` Extension

The existing `Card` enum needs a mutable `isFaceDown` property. Since
`Card` is an enum (immutable), we use a parallel set:

```kotlin
// game/sol/FaceDownSet.kt
package com.kibitzer.game.sol

/**
 * Tracks which cards are face-down. Since Card is an enum,
 * we maintain a set of face-down card identities.
 */
class FaceDownSet {
  private val faceDown = mutableSetOf<Card>()

  fun setFaceDown(card: Card, down: Boolean) {
    if (down) faceDown.add(card) else faceDown.remove(card)
  }

  fun isFaceDown(card: Card): Boolean = card in faceDown

  fun clear() { faceDown.clear() }
}
```

> **Note:** In the implementation, `Pile` stores `Card` values and the
> controller maintains a `FaceDownSet` to track orientation. The UI
> queries `faceDownSet.isFaceDown(card)` to render face-down cards.

## Scoring

Standard Klondike scoring:

| Action | Points |
|---|---|
| Waste → Foundation | +10 |
| Tableau → Foundation | +10 |
| Foundation → Tableau (undo) | −15 |
| Flip face-down card | +5 |
| Undo | −1 (penalty) |

```kotlin
// game/sol/SolitaireScore.kt
package com.kibitzer.game.sol

class SolitaireScore {
  var score: Int = 0
    private set

  fun addWasteToFoundation() { score += 10 }
  fun addTableauToFoundation() { score += 10 }
  fun addFoundationToTableau() { score -= 15 }
  fun addFlip() { score += 5 }
  fun addUndo() { score -= 1 }
}
```

## Timer

The controller tracks elapsed time. The UI updates a display via a
`LaunchedEffect` that ticks every second.

```kotlin
// In SolitaireController
fun tick() {
  if (!state.isComplete) {
    state.elapsedSeconds++
  }
}
```

## AI / Hints

Solitaire does not have an AI opponent. Instead it provides:

1. **Hint** — highlights the next suggested move (cycled through all
   available hints on repeated taps).
2. **Auto-complete** — when the player is stuck or taps "Finish", the
   controller automatically plays all remaining valid moves to
   foundations.

The hint system prioritises:
1. Moves to foundations (always safe)
2. Flips of face-down cards (reveals new cards)
3. Tableau-to-tableau moves (strategic)

## UI Design

### Layout

```
┌─────────────────────────────────┐
│  ⏱ 02:34   Score: 120   ☐ Undo │  ← Status bar
├─────────────────────────────────┤
│  [Stock] [Waste]  [F0][F1][F2][F3] │  ← Top row
├─────────────────────────────────┤
│                                 │
│  T0   T1   T2   T3   T4   T5   T6  │  ← Tableau (7 columns)
│  🂠   🂠   🂠   🂠   🂠   🂠   🂠   │
│  🂠   🂡   🂠   🂡   🂠   🂡   🂠   │
│  🂡   🂢   🂡   🂢   🂡   🂢   🂡   │
│  🂢   🂣   🂢   🂣   🂢   🂣   🂢   │
│  🂣   🂤   🂣   🂤   🂣   🂤   🂣   │
│  🂤   🂥   🂥   🂥   🂥   🂥   🂥   │
│                                 │
├─────────────────────────────────┤
│  [New Game] [Hint] [Auto-Finish]│  ← Action bar
└─────────────────────────────────┘
```

### Interaction

- **Tap stock** → draw 1 (or 3) cards to waste
- **Tap waste top** → auto-move to foundation if valid
- **Drag tableau run** → move to another tableau column or foundation
- **Tap tableau top** → auto-move to foundation if valid
- **Long-press** → hint (highlights source and destination)
- **Undo button** → reverse last move

### Compose Components

```
SolitaireScreen
├── StatusBar (timer, score, undo button)
├── TopRow
│   ├── StockPile
│   ├── WastePile
│   └── FoundationRow (4 × FoundationPile)
├── TableauRow (7 × TableauColumn)
│   └── CardView (face-up or face-down)
└── ActionBar (New Game, Hint, Auto-Finish)
```

### Card Rendering

- Face-up: standard card face (rank + suit symbol)
- Face-down: blue patterned back
- Selected: elevated with shadow + border highlight
- Hint: pulsing glow on source and destination

## Game Flow

```
┌──────────────┐
│   New Game   │
└──────┬───────┘
       ▼
┌──────────────┐     ┌──────────────┐
│   Deal Cards │────►│  Playing     │
└──────────────┘     └──────┬───────┘
                            │
              ┌─────────────┼─────────────┐
              ▼             ▼             ▼
        ┌──────────┐  ┌──────────┐  ┌──────────┐
        │  Draw    │  │  Move    │  │  Undo    │
        └──────────┘  └──────────┘  └──────────┘
              │             │             │
              └─────────────┼─────────────┘
                            ▼
                     ┌──────────────┐
                     │  Complete?   │
                     └──────┬───────┘
                            │ Yes
                            ▼
                     ┌──────────────┐
                     │  Win Screen  │
                     │ (time, score)│
                     └──────────────┘
```

## File Structure

```
app/src/main/java/com/kibitzer/game/sol/
├── SolitaireController.kt
├── SolitaireState.kt
├── SolitaireRules.kt
├── SolitaireScore.kt
├── Pile.kt
├── CardMove.kt
├── Hint.kt
└── FaceDownSet.kt

app/src/main/java/com/kibitzer/ui/sol/
├── SolitaireScreen.kt
├── SolitaireCardView.kt
├── SolitairePileView.kt
└── SolitaireStatusBar.kt

app/src/test/java/com/kibitzer/game/sol/
├── SolitaireRulesTest.kt
├── SolitaireControllerTest.kt
├── SolitaireScoreTest.kt
└── SolitaireStateTest.kt
```

## Testing Strategy

| Test | Coverage |
|---|---|
| `SolitaireRulesTest` | canPlaceOn, isValidRun, canFlip for all edge cases |
| `SolitaireControllerTest` | deal, draw (1/3), move, moveToFoundation, undo, recycle |
| `SolitaireScoreTest` | all scoring actions, negative scores |
| `SolitaireStateTest` | undo stack, completion detection |
| `SolitaireControllerTest` | autoComplete finishes a solvable game |
| `SolitaireControllerTest` | hint returns valid moves only |

## Open Questions

1. **Draw 1 vs Draw 3** — Should the player choose at game start, or
   should we offer both as difficulty levels?
2. **Joker support** — No. Standard 52-card deck only.
3. **Multiple decks** — No. Single 52-card deck.
4. **High scores** — Track best time and highest score in
   `HighScoreManager` under a `SOLITAIRE` key.
5. **Card animations** — Use Compose `animateItemPlacement` for
   smooth card transitions between piles.