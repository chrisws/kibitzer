# President AI — Hybrid Scorer with Q-Table Tiebreaking

## Status: ✅ Active — Strategic Heuristic + Q-Table + Personality + Opponent Tracking

---

## Architecture Overview

```
┌─────────────────────────────────────────────────────────────────┐
│  TRAINING (offline, via ./gradlew train)                       │
│                                                                 │
│  TrainMain.kt → QTrainer.train(100K)                           │
│       │                                                         │
│       ├── PresidentSim (headless 4-player game)                 │
│       ├── QState.leanKey() (state encoding)                     │
│       ├── QTable (HashMap<String, FloatArray>)                  │
│       └── TD(0) update with shaped rewards                     │
│                                                                 │
│  Output: app/src/main/assets/qtable_president.txt (~2 MB)      │
└─────────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────────┐
│  GAMEPLAY (on-device)                                           │
│                                                                 │
│  AiPlayer.create(context, difficulty)                          │
│       │                                                         │
│       ├── QTableLoader.load(context) → QTable                   │
│       ├── QLearner(table, epsilon)                              │
│       └── presidentMove()                                       │
│              │                                                   │
│              ├── EASY → greedyPresidentMove()                    │
│              │                                                   │
│              ├── MEDIUM/HARD → hybridPresidentMove()            │
│              │     ├── Score each valid play via scorePlay()     │
│              │     │     ├── Strategic heuristics (primary)      │
│              │     │     ├── Personality modulation              │
│              │     │     ├── Opponent rank tracking              │
│              │     │     └── Q-table weighting (tiebreaker)      │
│              │     ├── Filter to close calls (difficulty band)   │
│              │     └── Random pick from close set                │
│              │                                                   │
│              └── Fallback → greedyPresidentMove()                │
└─────────────────────────────────────────────────────────────────┘
```

The AI is **not** a pure Q-learning agent. It uses a **hybrid approach**:
- **Primary**: Hand-crafted strategic scoring (isolation, group preservation, card value, 2s strategy, endgame urgency)
- **Secondary**: Q-table values as a small weighting factor (×0.15) to break close calls
- **Personality**: Randomly assigned per-player personality modulates scoring weights
- **Randomization**: Difficulty-controlled band around the best score introduces variety
- **Opponent tracking**: Tracks ranks opponents have played to adjust strategy

---

## State Representation

`QState.kt` provides a single key method:

| Method | Features | State Space | Use |
|--------|----------|-------------|-----|
| **`leanKey()`** | **handSize + twos + highest + lowest + lastRank + lastSize** | **~878K max, ~23K actual** | **Training + Evaluation** |

### `leanKey()` Format

```
{handSize}|{twosCount}|{highestRank}|{lowestRank}|{lastRank}|{lastSize}
```

- `handSize`: 1–16 (total cards in hand)
- `twosCount`: 0–4 (how many 2s held)
- `highestRank`: 0–12 (highest non-2 rank held, -1 if none)
- `lowestRank`: 0–12 (lowest non-2 rank held, -1 if none)
- `lastRank`: -1 to 12 (rank of last play, -1 = new discard)
- `lastSize`: 1–4 (number of cards in last play)

**Example:** `13|1|11|0|-1|1` = 13 cards, 1 two, highest=Aces, lowest=3s, no play yet, size 1

### Why `leanKey()`

- **Decision-relevant**: captures what you can play (highest/lowest), special cards (2s), urgency (handSize), and what to beat (lastRank/lastSize)
- **Bounded**: max theoretical space = 16×5×14×14×14×4 = 878,080, actual ≈ 23K
- **No opponent info**: avoids 16× blowup from opponent hand sizes

---

## Training Pipeline

### Algorithm: TD(0) with Shaped Rewards

```
Q(s,a) ← Q(s,a) + α × [r + γ × max_a' Q(s',a') − Q(s,a)]
```

### Reward Shaping

| Action | Reward | Rationale |
|--------|--------|-----------|
| Play 2s (action 14) | +0.05 | Strategic — clears discard |
| Play any card (actions 2–13) | +0.02 | Reduces hand size |
| Pickup from deck (action 0) | −0.10 | Grows hand |
| Pickup discard (action 1) | −0.15 | Grows hand more |
| Hand-size reduction bonus | +0.10 × Δcards | Directly rewards progress |
| Terminal: 1st place | +5.0 | Win bonus |
| Terminal: 2nd place | +2.0 | Good finish |
| Terminal: 3rd place | −2.0 | Bad finish |
| Terminal: 4th place | −5.0 | Lose penalty |
| Cap-hit reward | ((13−hand)/13)×10 | Hand-size proxy when game doesn't finish |

### Hyperparameters

| Parameter | Value | Notes |
|-----------|-------|-------|
| Episodes | 300,000–500,000 | ~150s training time |
| Alpha (learning rate) | 0.3 | Fast convergence for sparse states |
| Gamma (discount) | 0.99 | Long-horizon value propagation |
| Epsilon (exploration) | 1.0 → 0.05 | Decays by 0.99995/episode |
| Epsilon min | 0.05 | Always 5% random |
| Seed | 42 | Deterministic training |
| Max turns/game | 200 | Cap-hit gives hand-size reward |
| Opponents (players 1–3) | Heuristic | Play lowest, 2s when hand>3 |
| Q-table updates | Player 0 only | AI learns, opponents don't |

### Why TD + Shaped Rewards (not Monte Carlo)

| Approach | Problem |
|----------|---------|
| Monte Carlo (terminal only) | Same state→action leads to win AND loss (other players' hands are hidden). Values average to 0. |
| TD (terminal only) | Reward signal too far from terminal state. Takes 50+ steps to propagate. Q≈0. |
| **TD + shaped rewards** | Dense signal at every step. Value propagates locally. Converges in 100K episodes. |

### Learned Strategy (from Q-values)

| Action | Typical Q | Interpretation |
|--------|-----------|----------------|
| Play 2s | ~1.02 | Always play 2s first opportunity |
| Play 3s (low) | ~0.84 | Dump low cards early |
| Play Q/K/A (high) | ~0.72–0.74 | Save for later / strategic |
| Pickup discard | ~0.65 | Avoid — grows hand too much |
| Pickup deck | ~0.64 | Last resort |

---

## In-Game Decision Making

### Difficulty Levels

| Level | Strategy | Randomization Band | Behavior |
|-------|----------|-------------------|----------|
| **EASY** | Greedy heuristic only | — | Plays lowest valid card |
| **MEDIUM** | Hybrid scorer + Q-table | ±1.0 (wide) | Strategic with variety — multiple close calls possible |
| **HARD** | Hybrid scorer + Q-table | ±0.3 (narrow) | Mostly optimal, occasional surprise |

### Decision Flow (President)

```
presidentMove()
  │
  ├── Track opponent ranks (opponentRanksSeen)
  │
  ├── EASY? → greedyPresidentMove() (lowest valid card)
  │
  ├── MEDIUM/HARD:
  │     ├── hybridPresidentMove()
  │     │     ├── Build QState → leanKey()
  │     │     ├── For each valid play rank:
  │     │     │     └── scorePlay(rank, count, hand, neededSize, stateKey, ql)
  │     │     │           ├── Isolation score (prefer isolated ranks)
  │     │     │           ├── Group preservation (don't break pairs/triples)
  │     │     │           ├── Card value (prefer high cards)
  │     │     │           ├── 2s strategy (save for endgame)
  │     │     │           ├── Endgame urgency
  │     │     │           ├── Opponent rank adjustment
  │     │     │           └── Q-table weighting (×0.15)
  │     │     ├── Filter: score >= bestScore - band
  │     │     └── Random pick from close set
  │     │
  │     └── Fallback: greedyPresidentMove()
```

### Scoring Function (`scorePlay`)

Each valid play is scored using 7 factors:

| # | Factor | Formula | Effect |
|---|--------|---------|--------|
| 1 | Isolation | `−neighbors × 2.0 × aggression` | Prefer ranks with no adjacent ranks in hand |
| 2 | Group preservation | `−(count−needed) × 3.0 × groupLoyalty` | Don't break pairs/triples |
| 3 | Card value | `+(rank−6) × 0.3 × aggression` | Prefer playing high cards (Q/K/A) |
| 4 | 2s strategy | `−4.0 × groupLoyalty` (hand>5) or `+3.0 × aggression` (hand≤5) | Save 2s for endgame |
| 5 | Endgame urgency | `+2.0 × aggression` (hand ≤ threshold) | Play aggressively when close to finishing |
| 6 | Opponent cunning | `+0.5` if opponents' avg rank suggests adjustment | Adapt to what opponents are dumping |
| 7 | Q-table weighting | `+qValue × 0.15` | Small tiebreaker from learned values |

### Personality System

Each `AiPlayer` is assigned a random personality at construction. Personality modulates three scoring parameters:

| Personality | Aggression | Group Loyalty | Endgame Threshold |
|-------------|-----------|---------------|-------------------|
| AGGRESSIVE | 1.3 | 0.6 | 3 |
| COMPETITIVE | 1.3 | 0.6 | 5 |
| CAUTIOUS | 0.7 | 1.5 | 3 |
| QUIET | 0.7 | 1.5 | 3 |
| CHATTY | 1.0 | 1.0 | 3 |
| RELAXED | 1.0 | 1.0 | 2 |

- **Aggression**: scales isolation penalty, card value bonus, endgame urgency, 2s endgame bonus
- **Group Loyalty**: scales group preservation penalty, 2s save penalty
- **Endgame Threshold**: hand size at which urgency kicks in

### Opponent Rank Tracking

- `opponentRanksSeen: MutableSet<Int>` tracks ranks opponents have played
- Reset at game start (empty discard + 13-card hand)
- Updated after each opponent play
- Used in scoring: if opponents average low ranks, nudge toward higher plays; if high, nudge lower

### Q-Table Loading

```kotlin
// AiPlayer.create()
val table = QTableLoader.load(context) ?: QTable()
val learner = QLearner(table, epsilon = epsilon)
```

- `QTableLoader.load()` reads `qtable_president.txt` from assets
- Format: one line per state: `{stateKey}:{q0},q1,q2,...,q14`
- Falls back to empty `QTable()` if asset missing (AI uses pure heuristic)
- Q-table values are used as a **small weighting factor** (×0.15), not as the primary decision

---

## File Map

| File | Purpose |
|------|---------|
| `app/src/main/assets/qtable_president.txt` | Trained Q-table (~2 MB, ~24K states) |
| `app/src/main/java/com/kibitzer/game/QState.kt` | State encoding (`leanKey()`) |
| `app/src/main/java/com/kibitzer/game/QTable.kt` | Q-value storage (HashMap + JSON serialization) |
| `app/src/main/java/com/kibitzer/game/QTrainer.kt` | Training loop (TD + shaped rewards) |
| `app/src/main/java/com/kibitzer/game/QLearner.kt` | In-game Q-value access (ε-greedy) |
| `app/src/main/java/com/kibitzer/game/QTableLoader.kt` | Asset file loading |
| `app/src/main/java/com/kibitzer/game/AiPlayer.kt` | Game AI: hybrid scorer, personality, opponent tracking |
| `app/src/main/java/com/kibitzer/game/PresidentSim.kt` | Headless 4-player simulation |
| `app/src/test/java/com/kibitzer/game/TrainMain.kt` | Offline training entry point |
| `app/build.gradle.kts` | `train` Gradle task (JavaExec) |

---

## Q-Table File Format

```
{leanKey}:{q0},{q1},{q2},...,{q14}
```

- 15 Q-values per state (one per action: 0=pickup_deck, 1=pickup_discard, 2=play_3s, ..., 14=play_2s)
- One state per line
- Example: `13|1|11|0|-1|1:0.64,0.65,0.84,0.80,0.78,0.77,0.76,0.75,0.74,0.73,0.72,0.72,0.71,0.70,1.02`

---

## Retaining / Re-training

```bash
# Train with defaults (100K episodes, seed 42)
./gradlew train

# Custom episodes and seed
./gradlew train --args="50000 123"

# Custom output path
./gradlew train --args="100000 42 /tmp/my_table.txt"
```

Training output:
- Prints stats every 1000 episodes
- Runs 1000-episode evaluation (greedy vs random)
- Runs 5-game diagnostic with Q-value display
- Saves to `app/src/main/assets/qtable_president.txt`

---

## Known Limitations

1. **Q-table is a tiebreaker, not the brain**: The strategic heuristic does the heavy lifting. Q-table values (×0.15) only differentiate close calls. This is intentional — pure Q-learning on 4-player President converges poorly due to long horizons and sparse terminal rewards.
2. **No opponent hand modeling**: State doesn't include opponent hand sizes. Opponent tracking is limited to ranks seen in play.
3. **Personality is random, not learned**: Personalities are assigned randomly at construction. They add variety but aren't optimized.
4. **Heuristic opponents in training**: Training uses simple heuristic opponents (play lowest, 2s when hand>3). AI may not generalize to random or stronger opponents.
5. **Single Q-table for all difficulties**: MEDIUM and HARD share the same Q-table; only the randomization band differs.

## Test Coverage

- 583/583 unit tests passing
- QTable: get/set/update/toJson/fromJson
- QState: leanKey encoding, equality
- QLearner: chooseAction (greedy, random, unseen state)
- AiPlayer: presidentMove, difficulty routing, personality scoring
- AiPlayerPersonality: personality-specific scoring behavior
- PresidentSim: game flow, valid actions, determinism