# Game Logic — Battle Bugs (Battleship)

> Part of the Kibitzer Mobile game-logic documentation.
> See `game-logic.md` for core types, `game-logic-ai.md` for the AI
> framework, and `architecture.md` for system overview.
>
> **Source reference:** The C++ implementation in `tmp/` (`game.h`,
> `game.cpp`, `bc.cpp`, `hiscore.cpp`) is the authoritative reference
> for game rules, ship placement, and AI targeting.

## Overview

Battle Bugs is a two-player (or AI vs player) Battleship variant played
on **3 sectors** of **10×10 grids**. Each player places **4 ships** of
varying sizes. Players take turns firing at the opponent's sectors. A
limited number of **probes** (sonar pings) reveal all ships in a 5×5
area. The first player to destroy all 4 enemy ships wins.

### Architecture

Battle Bugs does **not** use the card system. It has its own
controller (`BattleBugsController`), its own AI (`BattleBugsAi`), and
its own UI screens. It does not use `Deck`, `Hand`, `Card`, `Rules`,
`GameHandler`, `Command`, or `Room.turn`.

The existing `Controller`, `AiPlayer`, `GameScreen`, and lobby
infrastructure are unchanged. The `Game` enum gains a `BATTLE_BUGS`
entry so the lobby can offer it, but game play is routed to
`BattleBugsController` instead of `Controller`.

### Key Differences from Classic Battleship

| Aspect | Classic | Battle Bugs |
|---|---|---|
| Grid | 1×10×10 | **3 sectors** × 10×10 |
| Ships | 5 (carrier, battleship, cruiser, submarine, destroyer) | **4** (3×3, 2×3, 1×3, 2×2) |
| Probes | None | **4 sonar probes** (5×5 reveal) |
| Ship rotation | 2 (horizontal/vertical) | **4** (4 rotations per ship class) |
| Placement constraint | No overlap | No overlap + **max 2 ships per sector** + **hot-zone avoidance** |
| Win condition | All ships sunk | All 4 ships sunk |

## Game Enum Addition

```kotlin
// game/Game.kt — add to existing enum
BATTLE_BUGS(
  "Battleship on 3 sectors. Place 4 ships, fire and probe. First to sink all 4 wins.",
  2,
  2,
),
```

`maxPlayers = 2` constrains the lobby to one opponent slot. The
existing `LobbyScreen` handles this naturally — a third player simply
can't find an open slot.

## Core Types

### `Cell`

```kotlin
// game/bb/Cell.kt
package com.kibitzer.game.bb

data class Cell(
    val sector: Int,  // 0..2
    val x: Int,       // 0..9
    val y: Int        // 0..9
) {
    companion object {
        val EMPTY = Cell(-1, -1, -1)
    }
    fun isEmpty() = sector == -1 || x == -1 || y == -1
}
```

### `Ship`

```kotlin
// game/bb/Ship.kt
package com.kibitzer.game.bb

data class Ship(
    val index: Int,        // 0..3
    val sector: Int,       // 0..2
    val left: Int,         // top-left x
    val top: Int,          // top-left y
    val setup: Int,        // 0..15 (determines width/height)
    var lives: Int,        // remaining hits before destroyed
) {
    val width: Int get() = ShipSpec.width(setup)
    val height: Int get() = ShipSpec.height(setup)

    fun contains(cell: Cell): Boolean =
        cell.sector == sector &&
        cell.x in left until left + width &&
        cell.y in top until top + height

    fun isDestroyed(): Boolean = lives == 0
}
```

### `ShipSpec` (Static Ship Dimensions)

Maps the 16 setup indices (4 ship classes × 4 rotations) to width/height.
Direct port of `CFleet::ShipWidth()` and `CFleet::ShipHeight()`.

```kotlin
// game/bb/ShipSpec.kt
package com.kibitzer.game.bb

object ShipSpec {
    // Ship class 1: 3×3 (all rotations same)
    // Ship class 2: 2×3 or 3×2
    // Ship class 3: 1×3 or 3×1
    // Ship class 4: 2×2 (all rotations same)

    private val widths = intArrayOf(
        3, 2, 1, 2,   // class 1-4, rotation 0
        3, 3, 3, 2,   // class 1-4, rotation 1
        3, 2, 1, 2,   // class 1-4, rotation 2
        3, 3, 3, 2    // class 1-4, rotation 3
    )

    private val heights = intArrayOf(
        3, 3, 3, 2,   // class 1-4, rotation 0
        3, 2, 1, 2,   // class 1-4, rotation 1
        3, 3, 3, 2,   // class 1-4, rotation 2
        3, 2, 1, 2    // class 1-4, rotation 3
    )

    fun width(setup: Int): Int = widths[setup]
    fun height(setup: Int): Int = heights[setup]

    fun lives(setup: Int): Int = width(setup) * height(setup)
}
```

### `Rect`

```kotlin
// game/bb/Rect.kt
package com.kibitzer.game.bb

data class Rect(
    var left: Int = 0,
    var top: Int = 0,
    var right: Int = 0,
    var bottom: Int = 0,
) {
    fun intersects(other: Rect): Boolean =
        left <= other.right && right >= other.left &&
        top <= other.bottom && bottom >= other.top
}
```

### `StateGrid` (Remote Targeting Grid)

Tracks what the AI knows about the opponent's grid. Direct port of
`CStateGrid`.

```kotlin
// game/bb/StateGrid.kt
package com.kibitzer.game.bb

class StateGrid {
    enum class State { EMPTY, HIT, MISS, PROBE, DESTROYED, INVALID }

    private val grid = Array(3) { Array(10) { Array(10) { State.EMPTY } } }

    fun getState(sector: Int, x: Int, y: Int): State =
        if (sector in 0..2 && x in 0..9 && y in 0..9)
            grid[sector][x][y]
        else
            State.INVALID

    fun getState(cell: Cell): State = getState(cell.sector, cell.x, cell.y)

    fun setState(sector: Int, x: Int, y: Int, st: State) {
        val current = getState(sector, x, y)
        // State transition table (from C++ SetState):
        //   empty → hit, miss, probe, destroyed
        //   hit   → destroyed
        //   probe → hit, destroyed
        //   miss, destroyed → (no transition)
        when (current) {
            State.MISS, State.DESTROYED -> { /* no-op */ }
            State.EMPTY -> if (st in listOf(State.HIT, State.MISS, State.PROBE, State.DESTROYED))
                grid[sector][x][y] = st
            State.HIT -> if (st == State.DESTROYED)
                grid[sector][x][y] = st
            State.PROBE -> if (st in listOf(State.HIT, State.DESTROYED))
                grid[sector][x][y] = st
            else -> { /* no-op */ }
        }
    }

    // --- AI scanning methods (see AI section below) ---
    // vScan, hScan, rectScan, sweepScan, emptyTarget,
    // activeMission, invalidTarget, nextTarget
}
```

### `ProbeCache`

```kotlin
// game/bb/ProbeCache.kt
package com.kibitzer.game.bb

class ProbeCache(private val maxProbes: Int = 4) {
    var count: Int = maxProbes
        private set
    private var nextSector: Int = 3

    fun loadProbe(): Boolean {
        if (count > 0) {
            count--
            return true
        }
        return false
    }

    fun incr() {
        if (count < maxProbes) count++
    }

    fun nextSector(): Int {
        nextSector = if (nextSector == 3) 0 else nextSector + 1
        return nextSector
    }
}
```

### `Fleet`

```kotlin
// game/bb/Fleet.kt
package com.kibitzer.game.bb

class Fleet {
    val ships = mutableListOf<Ship>()

    val isComplete: Boolean get() = ships.size == 4
    val unplacedIndices: List<Int>
        get() = (0..3).filter { idx -> ships.none { it.index == idx } }

    /**
     * Validate a manual (human) placement without committing.
     * Checks bounds and overlap only.
     * (Hot-zone and max-2-per-sector are AI-only rules — see canPlaceAi.)
     */
    fun canPlace(index: Int, sector: Int, left: Int, top: Int, setup: Int): Boolean {
        val w = ShipSpec.width(setup)
        val h = ShipSpec.height(setup)
        if (left + w > 10 || top + h > 10) return false

        val rc = Rect(left, top, left + w - 1, top + h - 1)
        for (s in ships) {
            if (s.sector != sector) continue
            val rcNext = Rect(s.left, s.top, s.left + s.width - 1, s.top + s.height - 1)
            if (rc.intersects(rcNext)) return false
        }
        return true
    }

    /**
     * Validate an AI placement without committing.
     * Checks bounds, overlap, hot-zone, and max-2-per-sector.
     * (Ported from C++ CFleet::OverlappedShip — AI-only constraints.)
     */
    fun canPlaceAi(index: Int, sector: Int, left: Int, top: Int, setup: Int): Boolean {
        if (!canPlace(index, sector, left, top, setup)) return false

        val w = ShipSpec.width(setup)
        val h = ShipSpec.height(setup)
        val rc = Rect(left, top, left + w - 1, top + h - 1)

        // Hot-zone avoidance (centre 2×2 for odd, 4×4 for even)
        val hotZone = if (index % 2 == 1) Rect(4, 4, 5, 5) else Rect(3, 3, 6, 6)
        if (rc.intersects(hotZone)) return false

        // Max 2 ships per sector
        if (ships.count { it.sector == sector } >= 2) return false
        return true
    }

    /**
     * Place a ship at the given position. Returns false if invalid.
     */
    fun placeShip(index: Int, sector: Int, left: Int, top: Int, setup: Int): Boolean {
        if (index !in 0..3 || ships.any { it.index == index }) return false
        if (!canPlace(index, sector, left, top, setup)) return false
        ships.add(Ship(index, sector, left, top, setup, ShipSpec.lives(setup)))
        return true
    }

    /**
     * Remove a previously placed ship (re-drag during setup).
     */
    fun removeShip(index: Int) {
        ships.removeAll { it.index == index }
    }

    fun ptOverShip(sector: Int, x: Int, y: Int): Int {
        for (i in ships.indices) {
            val s = ships[i]
            if (s.sector == sector &&
                x in s.left until s.left + s.width &&
                y in s.top until s.top + s.height &&
                s.lives != 0) {
                return i
            }
        }
        return -1
    }

    fun incomingFire(sector: Int, x: Int, y: Int): FireResult {
        val hitShip = ptOverShip(sector, x, y)
        if (hitShip == -1) return FireResult.Miss(sector, x, y)

        ships[hitShip].lives--
        if (ships[hitShip].lives == 0) {
            val remaining = ships.count { it.lives > 0 }
            return FireResult.Destroyed(
                sector, x, y, hitShip,
                ships[hitShip].setup,
                ships[hitShip].left, ships[hitShip].top,
                remaining
            )
        }
        return FireResult.Hit(sector, x, y)
    }

    companion object {
        /**
         * Generate a fleet with all 4 ships randomly placed (for AI).
         */
        fun random(rng: Random): Fleet {
            val fleet = Fleet()
            for (i in 0..3) {
                val rotation = rng.nextInt(4)
                val setup = rotation * 4 + i
                var placed = false
                while (!placed) {
                    val sector = rng.nextInt(3)
                    val left = rng.nextInt(10 - ShipSpec.width(setup))
                    val top = rng.nextInt(10 - ShipSpec.height(setup))
                    if (fleet.canPlaceAi(i, sector, left, top, setup)) {
                        fleet.ships.add(Ship(i, sector, left, top, setup, ShipSpec.lives(setup)))
                        placed = true
                    }
                }
            }
            return fleet
        }
        // Note: The C++ CFleet constructor uses ShipWidth() for both
        // left and top bounds (a bug). This port correctly uses
        // ShipSpec.height(setup) for the top coordinate.
    }
}

sealed class FireResult {
    data class Miss(val sector: Int, val x: Int, val y: Int) : FireResult()
    data class Hit(val sector: Int, val x: Int, val y: Int) : FireResult()
    data class Destroyed(
        val sector: Int, val x: Int, val y: Int,
        val shipIndex: Int, val setup: Int,
        val left: Int, val top: Int,
        val shipsRemaining: Int
    ) : FireResult()
}
```

### `Target`

```kotlin
// game/bb/Target.kt
package com.kibitzer.game.bb

data class Target(
    var sector: Int = -1,
    var x: Int = -1,
    var y: Int = -1,
    var isProbe: Boolean = false
) {
    fun toCommand(): String =
        (if (isProbe) "P" else "F") + "$sector$x$y"
}
```

## BattleBugsState

The per-player game state. Each player has their own `BattleBugsState`
instance.

```kotlin
// game/bb/BattleBugsState.kt
package com.kibitzer.game.bb

class BattleBugsState(val localFleet: Fleet) {
    val remoteGrid = StateGrid()
    val probeCache = ProbeCache()
    var mission: Cell = Cell.EMPTY
    var active: Boolean = true

    enum class Mode { REMOTE, REVIEW, ATTACK, LOCAL }
    var mode: Mode = Mode.REMOTE
        private set

    fun beginAttack() { mode = Mode.ATTACK }
    fun beginReview() { mode = Mode.REVIEW }
    fun beginRemote() { mode = Mode.REMOTE }
    fun beginLocal() { mode = Mode.LOCAL }

    /**
     * Process an incoming fire/probe from the opponent.
     * Returns the response packet.
     */
    fun onIncomingFire(sector: Int, x: Int, y: Int): String {
        val result = localFleet.incomingFire(sector, x, y)
        mode = Mode.REVIEW
        return when (result) {
            is FireResult.Miss -> "M${result.sector}${result.x}${result.y}"
            is FireResult.Hit -> "H${result.sector}${result.x}${result.y}"
            is FireResult.Destroyed -> {
                val r = result
                "D${r.sector}${r.x}${r.y}${r.shipIndex}" +
                String.format("%02d", r.setup) +
                "${r.left}${r.top}${r.shipsRemaining}"
            }
        }
    }

    /**
     * Process an incoming probe from the opponent.
     */
    fun onIncomingProbe(sector: Int, x: Int, y: Int): String {
        val xBegin = maxOf(0, x - 2)
        val yBegin = maxOf(0, y - 2)
        val xEnd = minOf(9, xBegin + 4)
        val yEnd = minOf(9, yBegin + 4)

        val hits = mutableListOf<Pair<Int, Int>>()
        for (i in xBegin..xEnd) {
            for (j in yBegin..yEnd) {
                if (localFleet.ptOverShip(sector, i, j) != -1) {
                    hits.add(i to j)
                }
            }
        }

        mode = Mode.REVIEW
        val coords = hits.joinToString("") { "${it.first}${it.second}" }
        return "P${sector}00${String.format("%02d", hits.size)}$coords"
    }

    /**
     * Process the result of our outgoing fire/probe.
     */
    fun onFireResult(packet: String) {
        when (packet[0]) {
            'M' -> remoteGrid.setState(
                packet[1].digitToInt(), packet[2].digitToInt(),
                packet[3].digitToInt(), StateGrid.State.MISS)
            'H' -> {
                val s = packet[1].digitToInt()
                val x = packet[2].digitToInt()
                val y = packet[3].digitToInt()
                remoteGrid.setState(s, x, y, StateGrid.State.HIT)
                if (mission.isEmpty()) mission = Cell(s, x, y)
            }
            'D' -> onShipDestroyed(packet)
            'P' -> onProbeResult(packet)
            'S' -> mode = Mode.REMOTE
        }
    }

    private fun onShipDestroyed(packet: String) {
        probeCache.incr()
        val sector = packet[1].digitToInt()
        val setup = packet.substring(5, 7).toInt()
        val left = packet[7].digitToInt()
        val top = packet[8].digitToInt()
        val right = left + ShipSpec.width(setup) - 1
        val bottom = top + ShipSpec.height(setup) - 1

        for (i in left..right) {
            for (j in top..bottom) {
                remoteGrid.setState(sector, i, j, StateGrid.State.DESTROYED)
            }
        }

        mission = Cell.EMPTY

        // Find next active mission (any remaining HIT cell)
        for (s in 0..2) for (x in 0..9) for (y in 0..9) {
            if (remoteGrid.getState(s, x, y) == StateGrid.State.HIT) {
                mission = Cell(s, x, y)
                return
            }
        }

        // Check if last ship destroyed
        if (packet[9].digitToInt() == 0) {
            active = false
        }
    }

    private fun onProbeResult(packet: String) {
        val sector = packet[1].digitToInt()
        val x = packet[2].digitToInt()
        val y = packet[3].digitToInt()
        val nHits = packet.substring(4, 6).toInt()
        var offset = 6

        for (i in 0 until nHits) {
            val hx = packet[offset].digitToInt()
            val hy = packet[offset + 1].digitToInt()
            remoteGrid.setState(sector, hx, hy, StateGrid.State.PROBE)
            offset += 2
        }

        // Mark rest of 5×5 area as misses
        val xBegin = maxOf(0, x - 2)
        val yBegin = maxOf(0, y - 2)
        val xEnd = minOf(9, x + 2)
        val yEnd = minOf(9, y + 2)
        for (i in xBegin..xEnd) for (j in yBegin..yEnd) {
            remoteGrid.setState(sector, i, j, StateGrid.State.MISS)
        }
    }

    /**
     * Generate the next attack command (called in ATTACK mode).
     * Returns "P{sector}{x}{y}" or "F{sector}{x}{y}".
     */
    fun nextAttack(): String {
        val target = remoteGrid.nextTarget(mission, probeCache)
        mode = Mode.LOCAL
        val prefix = if (target.isProbe) "P" else "F"
        return prefix + "${target.sector}${target.x}${target.y}"
    }
}
```

## BattleBugsController

The game controller for Battle Bugs. Replaces the card-based
`Controller` for this game type. Owns all game state, turn management,
and win detection.

```kotlin
// game/bb/BattleBugsController.kt
package com.kibitzer.game.bb

class BattleBugsController(
    val player1: BattleBugsState,
    val player2: BattleBugsState,
) {

    var currentPlayer: Int = 1  // 1 or 2
        private set
    var gameOver: Boolean = false
        private set
    var winner: Int = 0  // 1 or 2
        private set

    // Score tracking
    var score1: Int = 0
        private set
    var score2: Int = 0
        private set

    fun startGame() {
        player1.active = true
        player2.active = true
        currentPlayer = 1
        gameOver = false
        winner = 0
        score1 = 0
        score2 = 0
    }

    /**
     * Handle a fire command from the current player.
     * The payload is "{sector}{x}{y}" (3 digits).
     * Returns the response packet to send to the opponent.
     */
    fun handleFire(payload: String): String {
        val sector = payload[0].digitToInt()
        val x = payload[1].digitToInt()
        val y = payload[2].digitToInt()

        val attacker = if (currentPlayer == 1) player1 else player2
        val defender = if (currentPlayer == 1) player2 else player1

        attacker.beginAttack()
        val response = defender.onIncomingFire(sector, x, y)

        // Update scores
        if (response[0] == 'H') {
            if (currentPlayer == 1) score1 += 10 else score2 += 10
        }
        if (response[0] == 'D') {
            if (currentPlayer == 1) score1 += 100 else score2 += 100
        }

        // Check for game over
        if (!defender.active) {
            gameOver = true
            winner = currentPlayer
        }

        return response
    }

    /**
     * Handle a probe command from the current player.
     * The payload is "{sector}{x}{y}" (3 digits).
     * Returns the response packet to send to the opponent.
     */
    fun handleProbe(payload: String): String {
        val sector = payload[0].digitToInt()
        val x = payload[1].digitToInt()
        val y = payload[2].digitToInt()

        val attacker = if (currentPlayer == 1) player1 else player2
        val defender = if (currentPlayer == 1) player2 else player1

        if (!attacker.probeCache.loadProbe()) {
            return "E000"  // error: no probes left
        }

        attacker.beginAttack()
        val response = defender.onIncomingProbe(sector, x, y)
        return response
    }

    /**
     * Handle the result of an outgoing fire/probe.
     * Called by the attacker when they receive the defender's response.
     * The packet is the response from handleFire/handleProbe.
     * Advances the turn after processing.
     */
    fun handleResult(packet: String) {
        val attacker = if (currentPlayer == 1) player1 else player2
        attacker.onFireResult(packet)
        // Advance turn after result is processed
        if (!gameOver) {
            currentPlayer = if (currentPlayer == 1) 2 else 1
        }
    }

    /**
     * Handle a review-complete signal.
     */
    fun handleReviewDone() {
        val player = if (currentPlayer == 1) player1 else player2
        player.beginRemote()
    }

    /**
     * Handle a quit signal.
     */
    fun handleQuit() {
        player1.active = false
        player2.active = false
        gameOver = true
    }

    fun isGameOver(): Boolean = gameOver

    fun getWinner(): Int = winner

    fun getCurrentPlayer(): Int = currentPlayer
}
```

### BLE Integration

#### Current State

The BLE layer is **mostly transport-agnostic**, but `BleHost.kt` is
hardcoded to the card game's `Controller`:

| File | Game-agnostic? | Notes |
|---|---|---|
| `BleService.kt` | ✅ | Android adapter utilities only |
| `BleClient.kt` | ✅ | Sends/receives strings via callbacks |
| `GattConstants.kt` | ✅ | Generic GATT channels (COMMAND, STATE, CHAT, HANDSHAKE, PLAYERS) |
| `Chunker.kt` | ✅ | Byte chunking/reassembly |
| `BleServerHelper.kt` | ✅ | Reflection helper for GATT server |
| `ConnectionMonitor.kt` | ✅ | Heartbeat/health monitoring |
| `BleHost.kt` | ❌ | Takes `Controller` in constructor; calls `controller.handle()`, `createSession()`, `destroySession()`; JSON helpers access `room.deck`, `player.hand`, `room.rules.name()`, `room.slots` |

#### Required Refactoring

Extract a `GameBackend` interface so `BleHost` is decoupled from the
concrete `Controller`:

```kotlin
// game/GameBackend.kt
interface GameBackend {
  fun handle(command: String, sessionId: Int): Message
  fun createSession(): Int
  fun destroySession(sessionId: Int)
  fun findSession(sessionId: Int): Boolean
  fun getCurrentGame(): Game
  fun getStateJson(sessionId: Int): String
  fun getPlayersJson(): String
  fun getHandshakeJson(sessionId: Int): String
}
```

- `Controller` implements `GameBackend` (card game — existing behaviour)
- `BattleBugsController` implements `GameBackend` (Battle Bugs)
- `BleHost` constructor changes from `Controller` → `GameBackend`
- `BleClient` needs **no changes** — it already sends/receives strings
- GATT characteristics need **no changes** — COMMAND/STATE/CHAT/HANDSHAKE/PLAYERS are generic

The host app selects which `GameBackend` to inject based on the active
game type. In `model/BleConnection.kt`, the `BleHost` is constructed
with the appropriate backend:

```kotlin
// model/BleConnection.kt
val backend: GameBackend = when (activeGameType) {
    GameType.BATTLE_BUGS -> BattleBugsController()
    else -> Controller()
}
val bleHost = BleHost(context, backend)
```

This keeps `BleHost` and all BLE plumbing game-agnostic — it only
speaks the `GameBackend` interface.

#### Wire Protocol

Battle Bugs uses single-letter command prefixes over the COMMAND
characteristic:

| Prefix | Direction | Format | Description |
|---|---|---|---|
| `F` | either | `F{sector}{x}{y}` | Fire at cell |
| `P` | either | `P{sector}{x}{y}` | Probe (sonar) at cell |
| `H` | defender→attacker | `H{sector}{x}{y}` | Hit confirmed |
| `M` | defender→attacker | `M{sector}{x}{y}` | Miss confirmed |
| `D` | defender→attacker | `D{sector}{x}{y}{ship}{setup:2}{left}{top}{remaining}` | Ship destroyed |
| `P` (result) | defender→attacker | `P{sector}00{hits:2}{coords...}` | Probe result |
| `S` | either | `S000` | Done reviewing sectors |
| `Q` | either | `Q` | Quit game |

State updates (grid, ships, turn) are broadcast via the STATE
characteristic as JSON, chunked by `Chunker`.

## Ship Placement

Placement logic lives in the `Fleet` class (see above):

- **`Fleet.canPlace(index, sector, left, top, setup)`** — validates
  bounds and overlap without committing. Used by the setup screen to
  highlight valid/invalid cells in real time. This is the **manual
  (human) placement** rule set — matches the original C++ `placeShip()`
  / `formDragOver()` which only checked overlap and bounds.
- **`Fleet.canPlaceAi(index, sector, left, top, setup)`** — extends
  `canPlace` with hot-zone avoidance and max-2-per-sector. Used only
  by `Fleet.random()` for AI fleet generation. Direct port of C++
  `CFleet::OverlappedShip()`.
- **`Fleet.placeShip(index, sector, left, top, setup)`** — commits a
  manual placement. Returns `false` if invalid (uses `canPlace`).
- **`Fleet.removeShip(index)`** — removes a ship (re-drag during setup).
- **`Fleet.random(rng)`** — companion factory that generates all 4
  ships at random valid positions using `canPlaceAi` (AI opponents).

### Placement Rules Summary

| Rule | Manual (human) | AI (random) |
|------|:--------------:|:-----------:|
| Grid bounds (10×10) | ✅ | ✅ |
| No overlap with existing ships | ✅ | ✅ |
| Hot-zone avoidance (2×2 / 4×4 centre) | ❌ | ✅ |
| Max 2 ships per sector | ❌ | ✅ |

The hot-zone and max-2-per-sector rules exist only in the AI placement
path (`CFleet::OverlappedShip` in the original C++). The human player
(`formDragOver` in `bc.cpp`, `placeShip` in `cruiser.cpp`) was never
subject to these constraints.

## AI Targeting (The Core Intelligence)

This is the most critical section. The AI uses a **layered targeting
strategy** ported directly from `CStateGrid::NextTarget()`.

### Strategy Overview

```
┌─────────────────────────────────────────────────────────┐
│              NextTarget(mission, probeCache)             │
│                                                         │
│  1. Any unspent PROBE cells?  → fire at them            │
│  2. Active mission (HIT cell)?                              │
│     a. rectScan: fill gaps in bounding box of hits?      │
│     b. sweepScan: extend along hit line (v/h)?           │
│  3. No mission: random target with constraints:          │
│     a. If probe available: aim at 5×5 center of sector   │
│     b. Must be on EMPTY cell                             │
│     c. Must have ≥ N empty neighbours (N decreases       │
│        with retry count: 8 → 4 → 1)                      │
└─────────────────────────────────────────────────────────┘
```

### `StateGrid` AI Methods (Full Port)

```kotlin
// game/bb/StateGrid.kt (AI methods)

class StateGrid {
    // ... (getState, setState as above) ...

    /**
     * Vertical scan: extend a hit line upward and downward.
     * Returns true if the cell should be treated as a "free" target
     * (i.e., no adjacent hits found in this direction).
     */
    private fun vScan(cell: Cell, rc: Rect): Boolean {
        var numScan = 0
        val y = cell.y
        cell.y--
        when (getState(cell)) {
            State.EMPTY -> return true
            State.HIT -> {
                numScan++
                cell.y--
                when (getState(cell)) {
                    State.EMPTY -> return true
                    State.HIT -> numScan++
                    else -> cell.y++
                }
            }
            else -> cell.y++
        }
        rc.top = cell.y
        cell.y = y

        if (numScan < 2) {
            cell.y++
            when (getState(cell)) {
                State.EMPTY -> return true
                State.HIT -> {
                    if (numScan == 0) {
                        cell.y++
                        when (getState(cell)) {
                            State.EMPTY -> return true
                            State.HIT -> { /* continue */ }
                            else -> cell.y--
                        }
                    }
                }
                else -> cell.y--
            }
        }
        rc.bottom = cell.y
        return false
    }

    /**
     * Horizontal scan: extend a hit line left and right.
     * (Mirror of vScan)
     */
    private fun hScan(cell: Cell, rc: Rect): Boolean {
        // ... (identical logic, x-axis) ...
    }

    /**
     * Find the first EMPTY cell within the target rectangle.
     */
    private fun emptyTarget(rc: Rect, cell: Cell): Boolean {
        for (x in rc.left..rc.right) {
            for (y in rc.top..rc.bottom) {
                if (getState(cell.sector, x, y) == State.EMPTY) {
                    cell.x = x
                    cell.y = y
                    return true
                }
            }
        }
        return false
    }

    /**
     * 3×3 area sweep: try vScan then hScan (random order),
     * then fill the bounding rect.
     */
    private fun sweepScan(cell: Cell): Boolean {
        val rc = Rect()
        if (rng.nextBoolean()) {
            if (vScan(cell, rc)) return true
            if (hScan(cell, rc)) return true
        } else {
            if (hScan(cell, rc)) return true
            if (vScan(cell, rc)) return true
        }
        return emptyTarget(rc, cell)
    }

    /**
     * Bounding-box scan: find the full extent of consecutive hits
     * around the cell, then look for empty cells inside.
     */
    private fun rectScan(cell: Cell): Boolean {
        val rc = Rect(cell.x, cell.y, cell.x, cell.y)

        var y = cell.y
        while (getState(cell.sector, cell.x, y - 1) == State.HIT) { rc.top--; y-- }
        y = cell.y
        while (getState(cell.sector, cell.x, y + 1) == State.HIT) { rc.bottom++; y++ }
        var x = cell.x
        while (getState(cell.sector, x - 1, cell.y) == State.HIT) { rc.left--; x-- }
        x = cell.x
        while (getState(cell.sector, x + 1, cell.y) == State.HIT) { rc.right++; x++ }

        return emptyTarget(rc, cell)
    }

    /**
     * Check if there is an active mission (a HIT cell we should
     * continue attacking).
     */
    private fun activeMission(mission: Cell, target: Cell): Boolean {
        if (mission.isEmpty()) return false
        if (getState(mission) != State.HIT) return false

        val cell = mission.copy()
        if (rectScan(cell)) {
            target.sector = cell.sector
            target.x = cell.x
            target.y = cell.y
            return true
        }
        if (sweepScan(cell)) {
            target.sector = cell.sector
            target.x = cell.x
            target.y = cell.y
            return true
        }
        return false
    }

    /**
     * Validate a random target: must be on an EMPTY cell with
     * at least N empty neighbours. N decreases with retries:
     *   retries < 80  → need 8 empty neighbours
     *   retries < 110 → need 4 empty neighbours
     *   retries ≥ 110 → need 1 empty neighbour
     */
    private fun invalidTarget(target: Cell, loopMax: Int): Boolean {
        if (getState(target) != State.EMPTY) return true

        var emptyNeighbours = 0
        val rc = Rect(
            maxOf(0, target.x - 1),
            maxOf(0, target.y - 1),
            minOf(9, target.x + 1),
            minOf(9, target.y + 1)
        )
        for (x in rc.left..rc.right) {
            for (y in rc.top..rc.bottom) {
                if (getState(target.sector, x, y) == State.EMPTY &&
                    !(target.x == x && target.y == y)) {
                    emptyNeighbours++
                }
            }
        }

        val minNeighbours = when {
            loopMax < 80 -> 8
            loopMax < 110 -> 4
            else -> 1
        }
        return emptyNeighbours < minNeighbours
    }

    /**
     * Main entry point: determine the next target cell.
     * Priority: probes > active mission > random.
     */
    fun nextTarget(mission: Cell, probeCache: ProbeCache): Target {
        // 1. Unspent probe markers
        for (s in 0..2) for (x in 0..9) for (y in 0..9) {
            if (getState(s, x, y) == State.PROBE) {
                return Target(s, x, y, isProbe = false)
            }
        }

        // 2. Active mission
        val target = Target()
        if (activeMission(mission, target)) return target

        // 3. Random target
        target.isProbe = probeCache.loadProbe()
        randomise(target)
        if (target.isProbe) {
            target.sector = probeCache.nextSector()
        }

        var loopMax = 0
        while (invalidTarget(target, ++loopMax)) {
            randomise(target)
        }

        return target
    }

    private fun randomise(target: Target) {
        target.sector = rng.nextInt(3)
        if (target.isProbe) {
            // Aim for 5×5 center: x,y in 2..7
            target.x = 2 + rng.nextInt(6)
            target.y = 2 + rng.nextInt(6)
        } else {
            target.x = rng.nextInt(10)
            target.y = rng.nextInt(10)
        }
    }
}
```

## BattleBugsAi

The AI player for Battle Bugs. Works with `BattleBugsController`
instead of the card-based `Controller`/`AiPlayer`.

```kotlin
// game/bb/BattleBugsAi.kt
package com.kibitzer.game.bb

class BattleBugsAi(
    private val seed: Long = 0L,
    private val difficulty: Difficulty = Difficulty.MEDIUM,
) {
    enum class Difficulty { EASY, MEDIUM, HARD }

    private val rng = Random(seed)

    /**
     * Decide the next move for the given player.
     * Returns a command string: "F{sector}{x}{y}" or "P{sector}{x}{y}".
     * Returns "S000" if done reviewing.
     * Returns "skip:" if not this player's turn.
     */
    fun decide(controller: BattleBugsController, playerNum: Int): String {
        if (controller.getCurrentPlayer() != playerNum) return "skip:"

        val state = if (playerNum == 1) controller.player1 else controller.player2

        return when (state.mode) {
            BattleBugsState.Mode.REVIEW -> "S000"  // done reviewing
            BattleBugsState.Mode.ATTACK -> state.nextAttack()
            else -> "skip:"  // waiting for opponent
        }
    }
}
```

### AI Difficulty for Battle Bugs

| Level | Behaviour |
|---|---|
| `EASY` | Random targets only (no scan logic), uses probes randomly |
| `MEDIUM` | Full scan logic (rectScan + sweepScan), smart probe placement |
| `HARD` | MEDIUM + remembers ship sizes from destroyed ships to prune search space |

For v1, implement `MEDIUM` (the full C++ logic). `EASY` and `HARD` are
future enhancements.

## UI Design

### Screens

| Screen | Purpose |
|---|---|
| `BattleBugsSetupScreen` | Place 4 ships on 3 sector grids (drag + rotate) |
| `BattleBugsGameScreen` | Main gameplay: sector tabs, fire/probe, hit/miss display |
| `BattleBugsGameOverScreen` | Results, high scores, play again |

These screens are **entirely separate** from the card-based `GameScreen`.
They use a `BattleBugsViewModel` that wraps `BattleBugsController`.

### `BattleBugsGameScreen` Layout

```
┌──────────────────────────────────────────┐
│  [Sector 1] [Sector 2] [Sector 3]       │  ← sector tabs
├──────────────────────────────────────────┤
│                                          │
│   1  2  3  4  5  6  7  8  9  10         │
│   A ·  ·  ·  ·  ·  ·  ·  ·  ·  ·        │
│   B ·  ·  ·  ·  ·  ·  ·  ·  ·  ·        │  ← 10×10 grid
│   C ·  ·  ·  ·  ·  ·  ·  ·  ·  ·        │     tap to fire
│   D ·  ·  ·  ·  ·  ·  ·  ·  ·  ·        │
│   E ·  ·  ·  ·  ·  ·  ·  ·  ·  ·        │
│   F ·  ·  ·  ·  ·  ·  ·  ·  ·  ·        │
│   G ·  ·  ·  ·  ·  ·  ·  ·  ·  ·        │
│   H ·  ·  ·  ·  ·  ·  ·  ·  ·  ·        │
│   I ·  ·  ·  ·  ·  ·  ·  ·  ·  ·        │
│   J ·  ·  ·  ·  ·  ·  ·  ·  ·  ·        │
│                                          │
├──────────────────────────────────────────┤
│  [🔥 Fire]  [📡 Probe (2 left)]         │  ← action buttons
│  Status: "Attacking 'Player2'"           │
└──────────────────────────────────────────┘
```

### Cell Rendering

All cell states are drawn with Compose primitives — no bitmap assets.

| State | Visual | Compose approach |
|---|---|---|
| EMPTY | Dark blue (ocean) | `Modifier.background(oceanBlue)` |
| HIT | Red/orange (explosion) | `Modifier.background(hitOrange)` + short scale pulse |
| MISS | White dot | Centred `Circle` (4 dp) |
| PROBE | Yellow glow (sonar) | `Box` with `alpha` fade + `blur` |
| DESTROYED | Dark red (sunk ship) | `Modifier.background(sunkRed)` |

Ships are rendered as rounded `Box`es sized to `ShipSpec.width` ×
`ShipSpec.height` grid cells — no sprite images needed.

### Ship Placement (Setup Screen)

- 3 sector tabs, each showing a 10×10 grid (rows A–J, cols 1–10)
- Ship palette at bottom: 4 unplaced ships, each with a rotate button
  (cycles through 4 rotations: setup indices `i`, `4+i`, `8+i`, `12+i`)
- **Tap a ship** in the palette to pick it up (it follows the finger)
- **Drag** onto the active sector grid; snaps to the nearest cell
- Valid positions highlighted in green; invalid (overlap, bounds)
  shown in red via `Fleet.canPlace()`
- **Drop** to commit (`Fleet.placeShip()`); drop outside grid to cancel
- **Tap a placed ship** on the grid to pick it up again
  (`Fleet.removeShip()` + re-drag)
- "Done" button enables when `Fleet.isComplete` is true

### Animations

All animations use Compose `Animatable` / `animate*AsState` — no
sprite sheets or bitmap frames. The original BMPs in `tmp/bmp/`
serve as visual reference only.

| Effect | Compose approach |
|---|---|
| **Fire** | `translateY` animation on a triangle/line shape (missile trail) |
| **Hit / Explosion** | `Animatable` scaling a radial gradient 0→1 with fade-out |
| **Probe / Sonar** | Expanding `Circle` with decreasing `alpha` (ripple) |
| **Destroy** | Ship `Box` fades to `sunkRed` + explosion overlay |

### Asset Strategy

**No bitmap assets ship in the APK.** The 28 BMPs in `tmp/bmp/`
(16 ship sprites, 5 explosion frames, fire/probe/hit/miss icons)
are 1996-era pixel art from the original Windows app. For the
Compose port:

- **Ships**: drawn as rounded `Box`es via `ShipSpec` dimensions —
  no images needed
- **Cell states**: colour-coded `Box` / `Circle` primitives
- **Effects**: `Animatable`-driven Compose animations
- **Optional vector icons**: if a decorative sonar or ship-silhouette
  icon is wanted, trace the BMP in Inkscape (*Path → Trace Bitmap*)
  and import as `ImageVector` via Android Studio's vector asset
  import. Limit to 2–3 icons max.

This keeps the APK lean, avoids density-bucket bloat, and plays
natively with Compose's rendering pipeline.

### `BattleBugsViewModel`

Wraps `BattleBugsController` and exposes observable state to the
Compose screens. Lives in `ui/bb/`.

```kotlin
// ui/bb/BattleBugsViewModel.kt
package com.kibitzer.ui.bb

class BattleBugsViewModel(
    private val controller: BattleBugsController,
    private val ai: BattleBugsAi?,
    private val connection: GameConnection?,
) : ViewModel() {

    // --- Observable state (backed by StateFlow) ---
    val gameState: StateFlow<BattleBugsUiState>

    data class BattleBugsUiState(
        val mode: BattleBugsState.Mode,
        val currentPlayer: Int,
        val activeSector: Int,
        val remoteGrid: Array<Array<Array<StateGrid.State>>>,
        val localFleet: List<Ship>,
        val probesRemaining: Int,
        val score1: Int,
        val score2: Int,
        val gameOver: Boolean,
        val winner: Int,
        val statusMessage: String,
    )

    // --- Player actions ---
    fun fire(sector: Int, x: Int, y: Int)
    fun probe(sector: Int, x: Int, y: Int)
    fun selectSector(sector: Int)
    fun reviewDone()
    fun quit()

    // --- AI turn driver (called on a background dispatcher) ---
    private fun runAiTurn() {
        // ai.decide() → controller.handleFire/handleProbe
        // update gameState on main thread
    }

    // --- BLE connection callbacks ---
    fun onRemoteCommand(cmd: String)
    fun onRemoteState(json: String)
}
```

Key design points:
- **Single source of truth**: `gameState` is the only state the UI reads.
  The controller is the engine; the ViewModel is the bridge.
- **AI turns** run on `Dispatchers.Default` and post results back to
  `Dispatchers.Main`.
- **BLE mode**: `onRemoteCommand()` feeds incoming packets to
  `controller.handleResult()`. `onRemoteState()` updates the
  opponent's grid display.
- **Local (no BLE)**: AI turn is driven automatically after each
  player action.

### Navigation

The `NavGraph` gains three new routes:

```kotlin
composable("battle_bugs_setup") { BattleBugsSetupScreen(...) }
composable("battle_bugs_game") { BattleBugsGameScreen(...) }
composable("battle_bugs_game_over") { BattleBugsGameOverScreen(...) }
```

The lobby routes to `battle_bugs_setup` when the selected game is
`BATTLE_BUGS`, instead of the card-based game flow. Concretely, in
`LobbyScreen` (and `AiLobbyScreen`), the "Play" button handler
branches on the selected game type:

```kotlin
// LobbyScreen.kt — onPlayClick
fun onPlayClick() {
    when (selectedGame) {
        GameType.BATTLE_BUGS -> navController.navigate("battle_bugs_setup")
        else -> navController.navigate("game_setup")  // existing card flow
    }
}
```

`AiLobbyScreen` follows the same pattern — when the AI opponent is
selected and the game type is `BATTLE_BUGS`, it navigates to
`battle_bugs_setup` with the AI flag set so the setup screen can
pre-select "vs AI" mode.

## High Scores

Battle Bugs reuses the existing `model/HighScoreManager` — no new
`HiScoreManager` is needed. The `HighScore` data class already has a
`game: String` field, so Battle Bugs scores are tagged with
`game = "BATTLE_BUGS"`. A `getScores(game: String)` filter method
needs to be added to `HighScoreManager` (currently `getScores()`
returns all scores unfiltered).

Score = number of opponent ships destroyed × 100 + number of hits × 10.

## Testing Plan

### Unit Tests

```kotlin
// test/game/bb/BattleBugsTest.kt

class BattleBugsTest {

    @Test fun `fleet placement has no overlaps`() {
        val fleet = Fleet.random(Random(42))
        for (i in fleet.ships.indices) {
            for (j in fleet.ships.indices) {
                if (i == j) continue
                val a = fleet.ships[i]
                val b = fleet.ships[j]
                if (a.sector == b.sector) {
                    val ra = Rect(a.left, a.top, a.left + a.width - 1, a.top + a.height - 1)
                    val rb = Rect(b.left, b.top, b.left + b.width - 1, b.top + b.height - 1)
                    assertFalse(ra.intersects(rb))
                }
            }
        }
    }

    @Test fun `ai fleet placement max 2 per sector`() {
        val fleet = Fleet.random(Random(42))
        for (s in 0..2) {
            assertTrue(fleet.ships.count { it.sector == s } <= 2)
        }
    }

    @Test fun `ai fleet placement avoids hot zone`() {
        val fleet = Fleet.random(Random(42))
        for (s in fleet.ships) {
            val rc = Rect(s.left, s.top, s.left + s.width - 1, s.top + s.height - 1)
            val hotZone = if (s.index % 2 == 1) Rect(4, 4, 5, 5) else Rect(3, 3, 6, 6)
            assertFalse(rc.intersects(hotZone))
        }
    }

    @Test fun `fleet placement is complete`() {
        val fleet = Fleet.random(Random(42))
        assertTrue(fleet.isComplete)
        assertEquals(4, fleet.ships.size)
    }

    @Test fun `placeShip rejects overlap`() {
        val fleet = Fleet()
        assertTrue(fleet.placeShip(0, 0, 0, 0, 0))  // 3×3 at A1
        assertFalse(fleet.placeShip(1, 0, 0, 1, 5))  // overlaps ship 0
    }

    @Test fun `manual placement allows hot zone`() {
        val fleet = Fleet()
        // Ship index 1 (odd) → hot zone is 2×2 at (4,4)-(5,5)
        // Manual placement has no hot-zone restriction
        assertTrue(fleet.placeShip(1, 0, 4, 4, 5))  // 3×2 at (4,4) is fine
    }

    @Test fun `manual placement allows 3 ships in one sector`() {
        val fleet = Fleet()
        assertTrue(fleet.placeShip(0, 0, 0, 0, 0))   // 3×3 at (0,0)
        assertTrue(fleet.placeShip(1, 0, 3, 0, 5))   // 3×2 at (3,0)
        assertTrue(fleet.placeShip(2, 0, 6, 0, 10))  // 1×3 at (6,0)
        assertEquals(3, fleet.ships.count { it.sector == 0 })
    }

    @Test fun `removeShip allows re-placement`() {
        val fleet = Fleet()
        assertTrue(fleet.placeShip(0, 0, 0, 0, 0))
        fleet.removeShip(0)
        assertEquals(0, fleet.ships.size)
        assertTrue(fleet.placeShip(0, 0, 5, 5, 0))  // same ship, new position
    }

    @Test fun `incoming fire hit reduces lives`() {
        val fleet = Fleet.random(Random(42))
        val ship = fleet.ships[0]
        val result = fleet.incomingFire(ship.sector, ship.left, ship.top)
        assertTrue(result is FireResult.Hit || result is FireResult.Destroyed)
        assertEquals(ship.lives, ShipSpec.lives(ship.setup) - 1)
    }

    @Test fun `incoming fire miss returns miss`() {
        val fleet = Fleet.random(Random(42))
        // Find an empty cell
        val empty = findEmptyCell(fleet)
        val result = fleet.incomingFire(empty.sector, empty.x, empty.y)
        assertTrue(result is FireResult.Miss)
    }

    @Test fun `probe reveals ships in 5x5 area`() {
        val state = BattleBugsState(Fleet.random(Random(42)))
        val result = state.onIncomingProbe(0, 5, 5)
        assertTrue(result.startsWith("P0"))
        // Parse hit count and verify
    }

    @Test fun `state grid transitions are valid`() {
        val grid = StateGrid()
        grid.setState(0, 0, 0, StateGrid.State.HIT)
        assertEquals(StateGrid.State.HIT, grid.getState(0, 0, 0))
        grid.setState(0, 0, 0, StateGrid.State.MISS)  // invalid transition
        assertEquals(StateGrid.State.HIT, grid.getState(0, 0, 0))
        grid.setState(0, 0, 0, StateGrid.State.DESTROYED)
        assertEquals(StateGrid.State.DESTROYED, grid.getState(0, 0, 0))
    }

    @Test fun `ai targeting prefers probe cells`() {
        val grid = StateGrid()
        grid.setState(0, 3, 3, StateGrid.State.PROBE)
        val target = grid.nextTarget(Cell.EMPTY, ProbeCache())
        assertEquals(0, target.sector)
        assertEquals(3, target.x)
        assertEquals(3, target.y)
    }

    @Test fun `ai targeting extends hit line`() {
        val grid = StateGrid()
        grid.setState(0, 4, 4, StateGrid.State.HIT)
        grid.setState(0, 4, 5, StateGrid.State.HIT)
        val mission = Cell(0, 4, 4)
        val target = grid.nextTarget(mission, ProbeCache())
        // Should target a cell adjacent to the hit line
        assertTrue(target.sector == 0)
    }

    @Test fun `controller fire advances turn on result`() {
        val p1 = BattleBugsState(Fleet.random(Random(42)))
        val p2 = BattleBugsState(Fleet.random(Random(43)))
        val controller = BattleBugsController(p1, p2)
        controller.startGame()
        assertEquals(1, controller.getCurrentPlayer())
        val response = controller.handleFire("000")
        // Turn hasn't advanced yet — still player 1
        assertEquals(1, controller.getCurrentPlayer())
        controller.handleResult(response)
        // Now turn advances to player 2
        assertEquals(2, controller.getCurrentPlayer())
    }

    @Test fun `controller detects game over`() {
        val p1 = BattleBugsState(Fleet.random(Random(42)))
        val p2 = BattleBugsState(Fleet.random(Random(43)))
        val controller = BattleBugsController(p1, p2)
        controller.startGame()
        // Simulate destroying all 4 ships
        // (implementation detail: use a seeded RNG that produces
        //  a fleet where all ships are at known positions)
        // ... fire at each ship until all destroyed ...
        assertTrue(controller.isGameOver())
        assertTrue(controller.getWinner() in listOf(1, 2))
    }

    @Test fun `ai vs ai battle bugs completes`() {
        val p1 = BattleBugsState(Fleet.random(Random(42)))
        val p2 = BattleBugsState(Fleet.random(Random(43)))
        val controller = BattleBugsController(p1, p2)
        controller.startGame()
        val ai1 = BattleBugsAi(seed = 42L)
        val ai2 = BattleBugsAi(seed = 99L)

        var turns = 0
        while (!controller.isGameOver() && turns < 500) {
            val current = controller.getCurrentPlayer()
            val ai = if (current == 1) ai1 else ai2
            val cmd = ai.decide(controller, current)
            when {
                cmd.startsWith("F") -> {
                    val response = controller.handleFire(cmd.substring(1))
                    controller.handleResult(response)
                }
                cmd.startsWith("P") -> {
                    val response = controller.handleProbe(cmd.substring(1))
                    controller.handleResult(response)
                }
                cmd.startsWith("S") -> controller.handleReviewDone()
            }
            turns++
        }

        assertTrue(controller.isGameOver())
        assertTrue(turns < 500)
    }
}
```

### AI vs AI Test Matrix

| Test | Description |
|---|---|
| `ai vs ai completes` | Game ends within 500 turns |
| `ai uses probes` | At least 1 probe used per game |
| `ai targets hits` | After a hit, next shot is adjacent |
| `ai destroys all ships` | All 4 ships destroyed by winner |
| `deterministic with seed` | Same seed → same game sequence |

## Implementation Order

| Phase | Task | Files |
|---|---|---|
| 1 | Core types: `Cell`, `Ship`, `ShipSpec`, `Rect` | `game/bb/` |
| 2 | `StateGrid` with all scan methods | `game/bb/StateGrid.kt` |
| 3 | `ProbeCache`, `Fleet` (placement + fire) | `game/bb/Fleet.kt` |
| 4 | `BattleBugsState` (game state machine) | `game/bb/BattleBugsState.kt` |
| 5 | `BattleBugsController` (turn mgmt, win detection) | `game/bb/BattleBugsController.kt` |
| 6 | `BattleBugsAi` (AI targeting) | `game/bb/BattleBugsAi.kt` |
| 7 | `Game` enum addition | `game/Game.kt` |
| 8 | Unit tests (all above) | `test/game/bb/` |
| 9 | UI: setup screen (ship placement) | `ui/bb/` |
| 10 | UI: cell & ship rendering (Compose Canvas, no bitmaps) | `ui/bb/` |
| 11 | UI: game screen (grid, fire, probe) | `ui/bb/` |
| 12 | UI: game over + high scores | `ui/bb/` |
| 13 | Animations (Compose `Animatable`: fire, explosion, sonar) | `ui/bb/` |
| 14 | BLE protocol integration | `ble/` |
| 15 | AI vs AI integration test | `test/game/bb/` |

## File Structure

```
app/src/main/kotlin/com/kibitzer/
├── game/
│   ├── Card.kt
│   ├── Game.kt              ← add BATTLE_BUGS
│   ├── Hand.kt
│   ├── Deck.kt
│   ├── Rules.kt
│   ├── Controller.kt        ← unchanged
│   ├── AiPlayer.kt          ← unchanged
│   ├── Command.kt           ← unchanged
│   ├── Room.kt              ← unchanged
│   ├── Player.kt
│   ├── bb/
│   │   ├── Cell.kt
│   │   ├── Ship.kt
│   │   ├── ShipSpec.kt
│   │   ├── Rect.kt
│   │   ├── StateGrid.kt     ← AI targeting (core)
│   │   ├── ProbeCache.kt
│   │   ├── Fleet.kt
│   │   ├── FireResult.kt
│   │   ├── BattleBugsState.kt
│   │   ├── BattleBugsController.kt  ← game controller
│   │   ├── BattleBugsAi.kt          ← AI player
│   │   └── Target.kt
│   └── ...
├── ui/
│   └── bb/
│       ├── BattleBugsSetupScreen.kt
│       ├── BattleBugsGameScreen.kt
│       ├── BattleBugsGameOverScreen.kt
│       ├── SectorGrid.kt
│       ├── ShipPalette.kt
│       └── BattleBugsViewModel.kt
└── ...

app/src/test/kotlin/com/kibitzer/
└── game/
    └── bb/
        ├── BattleBugsTest.kt
        ├── StateGridTest.kt
        ├── FleetTest.kt
        └── AiVsAiBattleBugsTest.kt
```

## C++ → Kotlin Mapping Reference

| C++ (tmp/) | Kotlin (mobile) | Notes |
|---|---|---|
| `Cell` (game.h) | `Cell` (bb/Cell.kt) | data class |
| `XRect` (game.h) | `Rect` (bb/Rect.kt) | data class + intersects() |
| `CStateGrid` (game.cpp) | `StateGrid` (bb/StateGrid.kt) | AI targeting core |
| `CProbeCache` (game.h) | `ProbeCache` (bb/ProbeCache.kt) | |
| `CTarget` (game.h) | `Target` (bb/Target.kt) | data class |
| `CFleet` (game.cpp) | `Fleet` (bb/Fleet.kt) | ships list + placement |
| `CGame` (game.cpp) | `BattleBugsState` (bb/BattleBugsState.kt) | per-player state |
| `SHIPMANIFEST` (bc.cpp) | `Ship` (bb/Ship.kt) | |
| `doHiScores()` (hiscore.cpp) | `HighScoreManager` (model/) | existing — reuse |
| `txtXfer.LinkExecute` (bc.cpp) | `GameConnection.send()` | transport-agnostic |
| `playMode` (bc.cpp) | `BattleBugsState.Mode` | enum |
| `IncommingStrikes[]` (bc.cpp) | `StateGrid` states | unified |
| `outgoingStrikes[]` (bc.cpp) | `StateGrid` states | unified |
| `fireWeapon()` (bc.cpp) | Compose animation | UI layer |
| `doExplosion()` (bc.cpp) | Compose animation | UI layer |
| `formDragOver()` (bc.cpp) | Compose drag gesture | UI layer |

## Open Questions

1. **Spectators**: Can a third BLE client join as a spectator (see grid
   state but cannot fire)? Deferred to post-v1.
2. **Ship placement in multiplayer**: Both players place ships
   simultaneously (hidden), then reveal? Or sequential?
3. **Probe limit**: C++ uses 4 probes. Should this be configurable?
   Fixed at 4 for v1.
4. **Score formula**: 100 per ship destroyed + 10 per hit. Confirm.
5. **Hot zone**: The C++ avoids placing ships in the center 2×2/4×4.
   Keep this constraint (confirmed for v1).
6. **AI thinking delay**: 500ms per move (matching card games) or
   shorter? Use 500ms for v1 consistency.