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

package com.kibitzer.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.kibitzer.BuildConfig
import com.kibitzer.R
import com.kibitzer.ui.components.BackButton

@Composable
fun AboutScreen(onBack: () -> Unit) {
  val context = LocalContext.current
  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .padding(32.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Image(
      painter = painterResource(R.mipmap.ic_launcher),
      contentDescription = "Kibitzer app icon",
      modifier = Modifier.size(160.dp),
    )
    Spacer(modifier = Modifier.height(16.dp))
    Text(
      text = "Kibitzer",
      style = MaterialTheme.typography.displayLarge,
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
      text = "Version ${BuildConfig.VERSION_NAME}",
      style = MaterialTheme.typography.bodyLarge,
    )
    Spacer(modifier = Modifier.height(16.dp))
    Text(
      text =
        "Card games over Bluetooth Low Energy. " +
          "No internet required. Just bring your friends.",
      style = MaterialTheme.typography.bodyLarge,
    )
    Spacer(modifier = Modifier.height(24.dp))
    Text(
      text = "Privacy Policy",
      style = MaterialTheme.typography.bodyLarge,
      color = MaterialTheme.colorScheme.primary,
      modifier =
        Modifier
          .padding(vertical = 8.dp)
          .clickable {
            val intent =
              Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://chrisws.github.io/kibitzer_privacy.html"),
              )
            context.startActivity(intent)
          },
    )
    Spacer(modifier = Modifier.height(48.dp))
    BackButton(onClick = onBack)
  }
}
