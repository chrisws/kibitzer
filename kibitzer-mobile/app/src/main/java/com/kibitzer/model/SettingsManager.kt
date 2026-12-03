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

package com.kibitzer.model

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object SettingsManager {
  private const val PREFS_NAME = "kibitzer_settings"
  private const val KEY_COMPACT_CARDS = "compact_cards"
  private const val KEY_NICKNAME = "nickname"
  private const val KEY_TEXT_SCALE = "text_scale"
  private const val KEY_SOUND_EFFECTS = "sound_effects"

  private var appContext: Context? = null

  var compactCards: Boolean by mutableStateOf(true)
    private set

  var nickname: String by mutableStateOf("")
    private set

  var textScale: Float by mutableStateOf(1.0f)
    private set

  var soundEffects: Boolean by mutableStateOf(true)
    private set

  fun init(context: Context) {
    appContext = context.applicationContext
    val prefs = appContext!!.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    compactCards = prefs.getBoolean(KEY_COMPACT_CARDS, true)
    nickname = prefs.getString(KEY_NICKNAME, "") ?: ""
    textScale = prefs.getFloat(KEY_TEXT_SCALE, 1.0f)
    soundEffects = prefs.getBoolean(KEY_SOUND_EFFECTS, true)
    android.util.Log.d("SettingsMgr", "init: nickname from prefs='$nickname'")
    if (nickname.isEmpty()) {
      val deviceName =
        android.provider.Settings.Global.getString(
          context.contentResolver,
          "device_name",
        )
      nickname = deviceName ?: android.os.Build.MODEL
      android.util.Log.d(
        "SettingsMgr",
        "init: primed nickname='$nickname' (deviceName=$deviceName, MODEL=${android.os.Build.MODEL})",
      )
    }
  }

  fun updateCompactCards(value: Boolean) {
    compactCards = value
    appContext
      ?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      ?.edit()
      ?.putBoolean(KEY_COMPACT_CARDS, value)
      ?.apply()
  }

  fun updateNickname(value: String) {
    nickname = value
    appContext
      ?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      ?.edit()
      ?.putString(KEY_NICKNAME, value)
      ?.apply()
  }

  fun updateTextScale(value: Float) {
    textScale = value
    appContext
      ?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      ?.edit()
      ?.putFloat(KEY_TEXT_SCALE, value)
      ?.apply()
  }

  fun updateSoundEffects(value: Boolean) {
    soundEffects = value
    appContext
      ?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      ?.edit()
      ?.putBoolean(KEY_SOUND_EFFECTS, value)
      ?.apply()
  }
}
