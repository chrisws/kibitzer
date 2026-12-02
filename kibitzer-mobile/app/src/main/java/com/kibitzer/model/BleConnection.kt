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
import android.util.Log
import com.kibitzer.ble.BleClient
import com.kibitzer.ble.BleHost
import com.kibitzer.game.Controller

class BleConnection(
  context: Context,
) : GameConnection {
  companion object {
    private const val TAG = "BleConnection"
  }

  private val bleClient: BleClient
  private val bleHost: BleHost
  private val controller: Controller

  init {
    controller = Controller()
    bleClient = BleClient(context)
    bleHost = BleHost(context, controller)
    Log.d(TAG, "BleConnection created")
  }

  override fun connect() {
    bleClient.startScan()
  }

  override fun disconnect() {
    bleClient.disconnect()
  }

  override fun sendCommand(command: String) {
    bleClient.sendCommand(command)
  }

  override fun setOnStateUpdate(listener: (String) -> Unit) {
    bleClient.onStateUpdate = listener
  }

  override fun setOnChatUpdate(listener: (String) -> Unit) {
    bleClient.onChatUpdate = listener
  }

  override fun setOnHandshake(listener: (String) -> Unit) {
    bleClient.onHandshake = listener
  }

  override fun setOnConnectionState(listener: (Boolean) -> Unit) {
    bleClient.onConnectionState = listener
  }

  override fun isConnected(): Boolean = bleClient.isConnected()

  override fun startScan() {
    bleClient.startScan()
  }

  override fun stopScan() {
    bleClient.stopScan()
  }

  override fun setOnScanResult(listener: (String) -> Unit) {
    bleClient.onScanResult = { device ->
      listener(device.address)
      bleClient.connect(device)
    }
  }

  fun startHost() {
    bleHost.start()
    bleHost.startAdvertising()
    Log.d(TAG, "Host mode started")
  }

  fun stop() {
    bleClient.stop()
    bleHost.stop()
    Log.d(TAG, "BleConnection stopped")
  }
}
