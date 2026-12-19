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
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.kibitzer.game.tilt.TiltCell
import com.kibitzer.game.tilt.TiltMaze
import com.kibitzer.game.tilt.TiltSnapshot
import kotlin.math.min
/** Ball radius as a fraction of a tile, matching the physics collision radius. */
private const val BALL_RADIUS = 0.34f
/** Inset applied to the goal and coin marks so the floor shows around them. */
private const val MARK_INSET = 0.14f
/**
 * Draws a [TiltSnapshot]: maze walls, the goal tile, the coins still to collect
 * and the ball.
 *
 * The board is square, so it is centred at the largest tile size that fits the
 * canvas. Colours are resolved in the composable scope and passed into plain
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
  val coinColor = MaterialTheme.colorScheme.primary
  val ballColor = MaterialTheme.colorScheme.error
  Canvas(
    modifier = modifier
      .fillMaxWidth()
      .aspectRatio(1f),
  ) {
    val board = boardOf(snapshot.maze)
    drawRect(color = floorColor, topLeft = Offset(board.left, board.top), size = board.size)
    drawWalls(snapshot.maze, wallColor, board)
    drawMark(snapshot.goal, goalColor, board)
    snapshot.coins.forEach { coin -> drawMark(coin, coinColor, board) }
    drawCircle(
      color = ballColor,
      radius = board.tile * BALL_RADIUS,
      center = board.center(snapshot.ball.x, snapshot.ball.y),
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
/** A filled square mark inset inside one tile, used for the goal and coins. */
private fun DrawScope.drawMark(cell: TiltCell, color: Color, board: Board) {
  val inset = board.tile * MARK_INSET
  val origin = board.topLeft(cell)
  drawRect(
    color = color,
    topLeft = Offset(origin.x + inset, origin.y + inset),
    size = Size(board.tile - inset * 2f, board.tile - inset * 2f),
  )
}