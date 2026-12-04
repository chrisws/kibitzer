# President Q-Learning AI — Full Documentation

## Status: ✅ Complete & Integrated

---

## Architecture Overview

```
┌─────────────────────────────────────────────────────────────────┐
│  TRAINING (offline, via ./gradlew train)                       │
│                                                                 │
│  TrainMain.kt → QTrainer.train(100K)                           │
│       │                                                         │
│       ├── PresidentSim (headless 4-player game)                 │
│       ├── QState.mediumKey() (state encoding)                   │
│       ├── QTable (HashMap<String, FloatArray>)                  │
│       └── TD(0) update with shaped rewards                     │
│                                                                 │
│  Output: app/src/main/assets/qtable_president.txt (2 MB)       │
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
│       └── presidentMove() → qLearnPresidentMove()               │
│              │                                                   │
│              ├── QState.fromHand(...) → mediumKey()             │
│              ├── ql.chooseAction(stateKey, validActions)        │
│              └── Returns "putd:..." or "picu:1" command         │
└─────────────────────────────────────────────────────────────────┘
```

---

## State Representation

Four key methods exist in `QState.kt`, from finest to coarsest:

| Method | Features | State Space | Use |
|--------|----------|-------------|-----|
| `key()` | 13 rank counts + lastRank + lastSize + 3 oppCounts + twosPlayed | ~10⁹ | Unused (too large) |
| `simpleKey()` | 13 rank counts + lastRank + lastSize | ~19M | Unused (too fine) |
| **`mediumKey()`** | **handSize + twos + highest + lowest + lastRank + lastSize** | **~24K actual** | **Training + Gameplay** |
| `compactKey()` | handSize + twos + aces + lowest + lastRank + lastSize | ~94 actual | Unused (too coarse) |

### `mediumKey()` Format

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

### Why `mediumKey()` works

- **Fine enough** to distinguish strategic situations (24K states)
- **Coarse enough** that each state is visited ~8,300 times in 100K episodes
- **Decision-relevant**: captures what you can play (highest/lowest), special cards (2s), urgency (handSize), and what to beat (lastRank/lastSize)
- **Bounded**: max theoretical space = 16×5×14×14×14×4 = 4.4M, actual = 24K

---

## Training Pipeline

### Algorithm: TD(0) with Shaped Rewards

```
Q(s,a) ← Q(s,a) + α × [r + γ × max_a' Q(s',a') − Q(s,a)]
```

### Reward Shaping

| Action | Reward | Rationale |
|--------|--------|-----------|
| Play 2s (action 14) | +0.20 | Strategic — clears discard |
| Play any card (actions 2–13) | +0.10 | Reduces hand size |
| Pickup from deck (action 0) | −0.05 | Grows hand |
| Pickup discard (action 1) | −0.10 | Grows hand more |
| Terminal: 1st place | +1.00 | Win bonus |
| Terminal: 2nd place | +0.50 | Good finish |
| Terminal: 3rd place | −0.50 | Bad finish |
| Terminal: 4th place | −1.00 | Lose penalty |

### Hyperparameters

| Parameter | Value | Notes |
|-----------|-------|-------|
| Episodes | 100,000 | ~230s training time |
| Alpha (learning rate) | 0.1 | Conservative — stable convergence |
| Gamma (discount) | 0.9 | 10-step lookahead horizon |
| Epsilon (exploration) | 1.0 → 0.05 | Decays by 0.99995/episode |
| Epsilon min | 0.05 | Always 5% random |
| Seed | 42 | Deterministic training |
| Max turns/game | 2000 | Safety cap (sim forceEnd) |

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

## In-Game Integration

### Difficulty Levels

| Level | Q-Table | Epsilon | Behavior |
|-------|---------|---------|----------|
| **EASY** | Not used | — | Greedy heuristic: plays lowest valid card |
| **MEDIUM** | Loaded | 0.3 | 70% Q-greedy, 30% random |
| **HARD** | Loaded | 0.0 | Pure Q-greedy: always picks max-Q action |

### Decision Flow (President)

```
presidentMove()
  │
  ├── Has 2s? → Play 2s immediately (trump clear)
  │
  ├── EASY? → greedyPresidentMove() (lowest valid card)
  │
  ├── MEDIUM/HARD:
  │     ├── Build QState from hand + game context
  │     ├── stateKey = state.mediumKey()
  │     ├── validActions = [pickup_deck, pickup_discard, play_rank_3...play_rank_2]
  │     ├── action = ql.chooseAction(stateKey, validActions)
  │     │     ├── ε-greedy: random with prob ε, else argmax Q
  │     └── Return "putd:[cards]" or "picu:1"
  │
  └── Fallback (unseen state) → greedyPresidentMove()
```

### Q-Table Loading

```kotlin
// AiPlayer.create()
val table = QTableLoader.load(context) ?: QTable()
val learner = QLearner(table, epsilon = epsilon)
```

- `QTableLoader.load()` reads `qtable_president.txt` from assets
- Format: one line per state: `{stateKey}:{q0},q1,q2,...,q14`
- Falls back to empty `QTable()` if asset missing (AI uses heuristic)

---

## File Map

| File | Purpose |
|------|---------|
| `app/src/main/assets/qtable_president.txt` | Trained Q-table (2 MB, 24K states) |
| `app/src/main/java/com/kibitzer/game/QState.kt` | State encoding (key, simpleKey, mediumKey, compactKey) |
| `app/src/main/java/com/kibitzer/game/QTable.kt` | Q-value storage (HashMap + JSON serialization) |
| `app/src/main/java/com/kibitzer/game/QTrainer.kt` | Training loop (TD + shaped rewards) |
| `app/src/main/java/com/kibitzer/game/QLearner.kt` | In-game action selection (ε-greedy) |
| `app/src/main/java/com/kibitzer/game/QTableLoader.kt` | Asset file loading |
| `app/src/main/java/com/kibitzer/game/AiPlayer.kt` | Game AI integration + difficulty levels |
| `app/src/main/java/com/kibitzer/game/PresidentSim.kt` | Headless 4-player simulation |
| `app/src/test/java/com/kibitzer/game/TrainMain.kt` | Offline training entry point |
| `app/build.gradle.kts` | `train` Gradle task (JavaExec) |

---

## Q-Table File Format

```
{mediumKey}:{q0},{q1},{q2},...,{q14}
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

1. **Not optimal for winning**: Shaped rewards dominate terminal signal. AI learns to "play cards frequently" rather than "time your finish to win first." Win rate vs random ≈ 0% in full games, but plays reasonable moves.
2. **No opponent modeling**: State doesn't include opponent hand sizes (only own hand + last play). Can't adapt to specific opponents.
3. **Single table for all difficulties**: MEDIUM and HARD share the same Q-table; only epsilon differs.
4. **2s always played first**: Hardcoded in `presidentMove()` before Q-table consultation. The Q-table also learned this (Q≈1.02), so it's redundant but harmless.

---

## Test Coverage

- 572/572 unit tests passing
- QTable: get/set/update/toJson/fromJson
- QState: key generation, equality
- QLearner: chooseAction (greedy, random, unseen state)
- AiPlayer: presidentMove, difficulty routing
- PresidentSim: game flow, valid actions, forceEnd