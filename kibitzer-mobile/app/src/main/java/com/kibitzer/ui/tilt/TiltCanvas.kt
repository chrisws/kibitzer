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
package com.kibitzer.ui.tilt
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import android.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import com.kibitzer.game.tilt.TiltCell
import com.kibitzer.game.tilt.TiltGhost
import com.kibitzer.game.tilt.TiltMaze
import com.kibitzer.game.tilt.TiltSnapshot
import kotlin.math.min
/** Glyphs drawn for the player, the goal and the pickups. */
object TiltGlyphs {
  /** The player: a crystal ball, since it is the thing that rolls. */
  const val PLAYER = "\uD83D\uDD2E"
  /** The exit door to the next level. */
  const val GOAL = "\uD83D\uDEAA"
  /** A coin. */
  const val COIN = "\uD83E\uDE99"
  /** A health potion. */
  const val POTION = "\u2764\uFE0F"
  /** A gem: a temporary speed boost. */
  const val GEM = "\uD83D\uDC8E"
  /** Food: temporary sluggishness. */
  const val FOOD = "\uD83C\uDF56"
}
/** Glyph size as a fraction of a tile. */
private const val GLYPH_SCALE = 0.78f
/**
 * Draws a [TiltSnapshot]: maze walls, the goal, the coins, potions, gems and
 * food still to collect, the ghosts, and the player. A halo around the player
 * shows which power-up is active.
 *
 * Everything movable is drawn as an emoji glyph centred on its tile, so the
 * board reads as a dungeon rather than a set of coloured squares. The board is
 * square, so it is centred at the largest tile size that fits the canvas.
 * Colours are resolved in the composable scope and passed into plain
 * [DrawScope] helpers, which stay free of @Composable calls.
 */
@Composable
fun TiltCanvas(
  snapshot: TiltSnapshot,
  modifier: Modifier = Modifier,
) {
  val wallColor = MaterialTheme.colorScheme.onSurfaceVariant
  val floorColor = MaterialTheme.colorScheme.surfaceVariant
  val goalColor = MaterialTheme.colorScheme.tertiary
  val pickupColor = MaterialTheme.colorScheme.primary
  val actorColor = MaterialTheme.colorScheme.error
  val boostColor = MaterialTheme.colorScheme.tertiary
  val slowColor = MaterialTheme.colorScheme.secondary
  Canvas(
    modifier = modifier
      .fillMaxWidth()
      .aspectRatio(1f),
  ) {
    val board = boardOf(snapshot.maze)
    drawRect(color = floorColor, topLeft = Offset(board.left, board.top), size = board.size)
    drawWalls(snapshot.maze, wallColor, board)
    drawGlyph(TiltGlyphs.GOAL, board.center(snapshot.goal), board.tile, goalColor)
    snapshot.coins.forEach { drawPickup(TiltGlyphs.COIN, it, board, pickupColor) }
    snapshot.items.forEach { drawPickup(TiltGlyphs.POTION, it, board, pickupColor) }
    snapshot.gems.forEach { drawPickup(TiltGlyphs.GEM, it, board, pickupColor) }
    snapshot.food.forEach { drawPickup(TiltGlyphs.FOOD, it, board, pickupColor) }
    snapshot.ghosts.forEach { drawGhost(it, board, actorColor) }
    val playerCenter = board.center(snapshot.ball.x, snapshot.ball.y)
    drawEffectRing(snapshot, playerCenter, board.tile, boostColor, slowColor)
    drawGlyph(
      text = TiltGlyphs.PLAYER,
      center = playerCenter,
      tile = board.tile,
      color = actorColor,
    )
  }
}
/** Tile geometry for a maze, centred inside the canvas. */
private class Board(
  val columns: Int,
  val rows: Int,
  val tile: Float,
  val left: Float,
  val top: Float,
) {
  val size: Size = Size(tile * columns, tile * rows)
  fun topLeft(cell: TiltCell): Offset = Offset(left + cell.column * tile, top + cell.row * tile)
  /** Centre of a whole tile. */
  fun center(cell: TiltCell): Offset =
    Offset(left + (cell.column + 0.5f) * tile, top + (cell.row + 0.5f) * tile)
  /** Centre of a point given in tile units. */
  fun center(x: Double, y: Double): Offset =
    Offset(left + (x * tile).toFloat(), top + (y * tile).toFloat())
}
/** Largest square board that fits, centred in the current canvas. */
private fun DrawScope.boardOf(maze: TiltMaze): Board {
  val tile = min(size.width, size.height) / maze.columns
  return Board(
    columns = maze.columns,
    rows = maze.rows,
    tile = tile,
    left = (size.width - tile * maze.columns) / 2f,
    top = (size.height - tile * maze.rows) / 2f,
  )
}
private fun DrawScope.drawWalls(maze: TiltMaze, color: Color, board: Board) {
  for (row in 0 until maze.rows) {
    for (column in 0 until maze.columns) {
      if (maze.isWall(column, row)) {
        drawRect(
          color = color,
          topLeft = board.topLeft(TiltCell(column, row)),
          size = Size(board.tile, board.tile),
        )
      }
    }
  }
}
private fun DrawScope.drawPickup(
  glyph: String,
  cell: TiltCell,
  board: Board,
  color: Color,
) {
  drawGlyph(glyph, board.center(cell), board.tile, color)
}
/** Halo around the player while a power-up is active, tinted by its kind. */
private fun DrawScope.drawEffectRing(
  snapshot: TiltSnapshot,
  center: Offset,
  tile: Float,
  boostColor: Color,
  slowColor: Color,
) {
  val color = when {
    snapshot.boostSeconds > 0.0 -> boostColor
    snapshot.slowSeconds > 0.0 -> slowColor
    else -> return
  }
  drawCircle(
    color = color,
    radius = tile * 0.46f,
    center = center,
    style = Stroke(width = tile * 0.08f),
  )
}
private fun DrawScope.drawGhost(
  ghost: TiltGhost,
  board: Board,
  color: Color,
) {
  drawGlyph(ghost.kind.emoji, board.center(ghost.x, ghost.y), board.tile, color)
}
/**
 * One emoji glyph centred on [center], sized to the tile.
 *
 * Drawn through the platform canvas so the system font renders the colour
 * emoji; the baseline is lifted by half the glyph height to centre it.
 */
private fun DrawScope.drawGlyph(
  text: String,
  center: Offset,
  tile: Float,
  color: Color,
) {
  val paint = Paint().apply {
    textSize = tile * GLYPH_SCALE
    textAlign = Paint.Align.CENTER
    setColor(androidColor(color))
  }
  val metrics = paint.fontMetrics
  val baseline = center.y - (metrics.descent + metrics.ascent) / 2f
  drawContext.canvas.nativeCanvas.drawText(text, center.x, baseline, paint)
}
/** The platform integer form of a compose [Color]. */
private fun androidColor(color: Color): Int = android.graphics.Color.argb(
  (color.alpha * 255f).toInt(),
  (color.red * 255f).toInt(),
  (color.green * 255f).toInt(),
  (color.blue * 255f).toInt(),
)