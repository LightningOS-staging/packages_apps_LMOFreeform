/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.libremobileos.sidebar.tools

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.PowerManager
import android.os.UserHandle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextClock
import com.libremobileos.sidebar.R
import com.libremobileos.sidebar.room.DatabaseRepository

class SaverHomeActivity : Activity() {
    override fun onResume() {
        super.onResume()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.BLACK)
        }
        root.addView(TextClock(this).apply {
            textSize = 56f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
        })
        val favourites = DatabaseRepository(this).getAllSidebarWithoutLiveData().orEmpty()
            .take(6)
            .map {
                Intent(Intent.ACTION_MAIN)
                    .setComponent(ComponentName(it.packageName, it.activityName)) to it.userId
            }
        val apps = favourites.ifEmpty {
            listOf(
                Intent(Intent.ACTION_DIAL) to UserHandle.myUserId(),
                Intent.makeMainSelectorActivity(
                    Intent.ACTION_MAIN, Intent.CATEGORY_APP_MESSAGING
                ) to UserHandle.myUserId()
            )
        }
        for ((intent, userId) in apps) {
            val info = packageManager.resolveActivity(intent, 0) ?: continue
            root.addView(button(info.loadLabel(packageManager)) {
                runCatching {
                    startActivityAsUser(
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), UserHandle.of(userId)
                    )
                }
            })
        }
        root.addView(button(getString(R.string.tools_saver_off)) {
            getSystemService(PowerManager::class.java)!!.setPowerSaveModeEnabled(false)
        })
        setContentView(root)
    }

    private fun button(label: CharSequence, onClick: () -> Unit) = Button(this).apply {
        text = label
        textSize = 20f
        setTextColor(Color.WHITE)
        background = null
        setOnClickListener { onClick() }
    }
}
