/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.libremobileos.sidebar.tools

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.UserHandle
import android.provider.Settings

class LightningTools(private val app: Application) {
    private val handler = Handler(Looper.getMainLooper())
    private val quickBall by lazy { QuickBall(app) }
    private var ballShown = false

    private fun enabled(key: String) =
        Settings.Secure.getInt(app.contentResolver, key, 0) == 1

    private fun update() {
        val ball = enabled("quick_ball_enabled")
        if (ball != ballShown) {
            ballShown = ball
            runCatching { if (ball) quickBall.show() else quickBall.hide() }
        }
        runCatching { SaverHome.apply(app, enabled("battery_saver_home_enabled")) }
    }

    fun start() {
        if (UserHandle.myUserId() != UserHandle.USER_SYSTEM) return
        val observer = object : ContentObserver(handler) {
            override fun onChange(selfChange: Boolean) = update()
        }
        for (key in listOf("quick_ball_enabled", "battery_saver_home_enabled")) {
            app.contentResolver.registerContentObserver(
                Settings.Secure.getUriFor(key), false, observer
            )
        }
        app.registerReceiver(
            object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) = update()
            },
            IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
            Context.RECEIVER_NOT_EXPORTED
        )
        handler.post { update() }
    }
}
