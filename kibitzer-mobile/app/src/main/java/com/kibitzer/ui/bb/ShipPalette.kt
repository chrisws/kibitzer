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

package com.kibitzer.ui.bb

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.kibitzer.game.bb.Ship
import com.kibitzer.game.bb.ShipSpec

internal fun shipSpriteRes(
  context: android.content.Context,
  shipIdx: Int,
  rot: Int,
): Int {
  val name = "s${shipIdx + 1}_${rot + 1}"
  return context.resources.getIdentifier(name, "drawable", context.packageName)
}

@Composable
fun ShipPalette(
  placedShips: List<Ship>,
  selectedShip: Int?,
  rotation: Int,
  onShipSelect: (Int) -> Unit,
  onShipRemove: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    for (i in 0..3) {
      val isPlaced = placedShips.any { it.index == i }
      val isSelected = selectedShip == i
      val setup = rotation * 4 + i
      val w = ShipSpec.width(setup)
      val h = ShipSpec.height(setup)
      val spriteRes = shipSpriteRes(context, i, rotation)
      val spritePainter: Painter = painterResource(id = spriteRes)

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.weight(1f),
      ) {
        Box(
          modifier =
            Modifier
              .size(84.dp)
              .background(
                if (isPlaced) {
                  Color(0x5066BB6A)
                } else if (isSelected) {
                  CellShip
                } else {
                  Color(0xFF37474F)
                },
                RoundedCornerShape(3.dp),
              ).then(
                if (isPlaced) {
                  Modifier.clickable { onShipRemove(i) }
                } else {
                  Modifier.clickable { onShipSelect(i) }
                },
              ),
          contentAlignment = Alignment.Center,
        ) {
          Image(
            painter = spritePainter,
            contentDescription = "Ship ${i + 1}",
            modifier = Modifier.size(70.dp),
            contentScale = ContentScale.Fit,
          )
        }
        Text(
          text = "S${i + 1}",
          style = MaterialTheme.typography.labelSmall,
          color =
            if (isPlaced) {
              MaterialTheme.colorScheme.onSurfaceVariant
            } else {
              MaterialTheme.colorScheme.onSurface
            },
        )
        if (!isPlaced) {
          Text(
            text = "$w×$h",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}
