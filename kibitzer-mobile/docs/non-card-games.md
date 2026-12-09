GPL Header
# Non-Card Games: Hangman and Calculus
Two single-player games that sit alongside Solitaire in **Play with AI** mode.
Neither needs cards, a deck, an opponent, or the BLE controller — each owns a
small, pure-Kotlin game module plus a Compose screen.
## Why these two
| Game | Teaching goal | Why it fits kibitzer |
|---|---|---|
| Hangman | Vocabulary, deduction, probability | The classic word game; needs no graphics beyond a masked word and a gallows counter |
| Calculus | Limits, derivatives, integrals | An interactive lesson rather than a quiz: the player *sees* a secant become a tangent and a Riemann sum converge |
## Shared architecture
Both follow the Solitaire pattern rather than the `Rules`/`Controller` card pattern:
```
game/<pkg>/   pure Kotlin, no Android deps  ──►  unit tested
ui/<pkg>/     Compose screens               ──►  wired by NavGraph
```
* Logic lives in `com.kibitzer.game.<pkg>` and has zero Android imports, so it is
  covered by plain JUnit tests (`app/src/test`).
* Screens live in `com.kibitzer.ui.<pkg>`, mirroring `ui/sol`.
* `Game` enum entries use `minPlayers = 1, maxPlayers = 1`, exactly like
  `Game.SOLITAIRE`.
* `AiLobbyScreen` hides the AI opponent count / difficulty sliders for any
  single-player game and routes Start to a dedicated screen.
---
## 1. Hangman
`com.kibitzer.game.hangman`
| File | Responsibility |
|---|---|
| `WordCategory.kt` | Curated word bank: MATH, SCIENCE, CODE, NATURE, FOOD |
| `HangmanDifficulty.kt` | EASY / MEDIUM / HARD — word length range and allowed misses |
| `HangmanState.kt` | Immutable state: word, guesses, misses, revealed slots, outcome |
| `HangmanScoring.kt` | Pure scoring constants and point deltas |
| `HangmanGame.kt` | RNG-driven controller: newGame, guess, hint, score |
### Rules
* The word is masked as `_ _ _ _`; letters already guessed are revealed.
* The player guesses one letter at a time from an on-screen A–Z keyboard.
* A correct guess reveals **every** occurrence of that letter.
* A wrong guess adds one strike. When strikes reach the limit the round is lost
  and the word is revealed.
* Duplicate guesses are rejected without penalty (no wasted turns).
* A hint reveals one unrevealed letter and costs points.
### Difficulty
| Level | Word length | Misses allowed | Hints |
|---|---|---|---|
| EASY | 4–6 | 8 | 3 |
| MEDIUM | 5–8 | 6 | 2 |
| HARD | 6–11 | 5 | 1 |
MEDIUM is traditional hangman: six strikes.
### Scoring
| Event | Points |
|---|---|
| Correct guess, first occurrence | +10 |
| Correct guess, each extra occurrence | +5 |
| Consecutive correct guess bonus | +5 × streak |
| Wrong guess | −5 |
| Hint used | −20 |
| Win bonus | +100 |
| Loss | no bonus |
Score never goes below 0.
### UI
`ui/hangman/HangmanScreen.kt`
* Gallows drawn with Compose primitives (no bitmaps) plus a strikes counter.
* Masked word rendered with `FlowRow`/`Row` of letter boxes.
* On-screen keyboard: 26 buttons in rows; guessed keys disable and are tinted
  green (correct) or red (wrong).
* Status bar with score, strikes, hints remaining, category.
* Win/loss overlay reveals the word and offers *Play Again*.
---
## 2. Calculus
`com.kibitzer.game.calc`
| File | Responsibility |
|---|---|
| `Chapter.kt` | LIMITS, DERIVATIVES, INTEGRALS |
| `Problem.kt` | Prompt, options/answer, explanation, hint |
| `Polynomial.kt` | Coefficient list, evaluate, derivative, integral, definite integral |
| `Riemann.kt` | Left/midpoint/right sums, trapezoid rule, error estimate |
| `LimitTable.kt` | Table of f(x) values approaching a point (and ±∞) |
| `ProblemBank.kt` | Seeded generators for every chapter |
| `CalculusGame.kt` | Progress, scoring, submit, hint, next |
### Structure
Three chapters, each a set of puzzles. The player picks a chapter (or *All
chapters* for a mixed run), answers puzzles in sequence, and sees a
step-by-step explanation after every answer — right or wrong.
**Chapter 1 — Limits.** Problems ask for `lim x→a f(x)`. Generators cover:
polynomials by substitution, the factored hole `(xⁿ − aⁿ)/(x − a) = n·aⁿ⁻¹`,
and the classics `lim x→0 sin(x)/x = 1` and `lim x→∞ (1 + 1/x)ˣ = e`.
Interactive element: a *Limit Lab* table walks x toward the target in ten steps
so the player watches the values settle.
**Chapter 2 — Derivatives.** Power rule on `c·xⁿ`, sums of two terms, the
chain rule on `(ax + b)ⁿ`, and the product rule on `x·(ax + b)`. Answers are
multiple choice with a distractor per common mistake (sign flip, forgetting the
coefficient, off-by-one exponent).
**Chapter 3 — Integrals.** Antiderivatives of `c·xⁿ` and definite integrals
over `[a, b]`. Interactive element: a *Riemann Lab* slider chooses the number of
rectangles `n`; the app recomputes the midpoint sum live and shows the error
against the exact value, so convergence is visible rather than asserted.
### Scoring
| Event | Points |
|---|---|
| Correct first try | +20 |
| Correct after a hint | +10 |
| Wrong answer | 0 |
| Streak of 3+ correct | +5 × streak |
| Chapter complete bonus | +50 |
### UI
`ui/calc/CalculusScreen.kt`, `ui/calc/ChapterPicker.kt`
* Chapter picker cards with progress dots.
* Problem card with prompt, four option buttons, hint button, and a collapsible
  explanation panel.
* Limit Lab and Riemann Lab panels embedded in the relevant problems, driven by
  the pure-Kotlin helpers above.
* Score bar with chapter progress and streak.
---
## Integration checklist
| File | Change |
|---|---|
| `game/Game.kt` | Add `HANGMAN` and `CALCULUS`, `minPlayers = 1, maxPlayers = 1` |
| `ui/screens/AiLobbyScreen.kt` | Treat single-player games uniformly; route to the new screens |
| `ui/navigation/NavGraph.kt` | `Routes.HANGMAN`, `Routes.CALCULUS` + composables |
| `ui/screens/GameRulesScreen.kt` | Exhaustive `when` needs both new branches |
| `docs/` | This document |
## Testing
| Test class | Covers |
|---|---|
| `HangmanStateTest` | masking, reveal-all, strikes, win/lose, duplicate guesses |
| `HangmanGameTest` | seeded words, scoring, hints, game reset |
| `PolynomialTest` | evaluate, derivative, integral, definite integral |
| `RiemannTest` | sum accuracy, convergence, error signs |
| `LimitTableTest` | monotone approach, table length |
| `ProblemBankTest` | every generator produces a solvable, well-formed problem |
| `CalculusGameTest` | submit, hint, streaks, chapter completion |