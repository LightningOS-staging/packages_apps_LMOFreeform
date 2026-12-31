/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.libremobileos.sidebar.tools

import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.PowerManager
import android.os.Process
import com.libremobileos.sidebar.app.SidebarApplication

object SaverHome {
    private const val KEY_PREVIOUS = "saver_home_previous"

    fun apply(context: Context, enabled: Boolean) {
        val power = context.getSystemService(PowerManager::class.java)!!
        val roles = context.getSystemService(RoleManager::class.java)!!
        val prefs = context.getSharedPreferences(SidebarApplication.CONFIG, Context.MODE_PRIVATE)
        val user = Process.myUserHandle()
        val holder = roles.getRoleHoldersAsUser(RoleManager.ROLE_HOME, user).firstOrNull()
        if (enabled && power.isPowerSaveMode) {
            if (holder == context.packageName || holder == null) return
            prefs.edit().putString(KEY_PREVIOUS, holder).apply()
            setComponent(context, true)
            roles.addRoleHolderAsUser(
                RoleManager.ROLE_HOME, context.packageName, 0, user, context.mainExecutor
            ) { ok -> if (ok) goHome(context) else setComponent(context, false) }
        } else {
            val previous = prefs.getString(KEY_PREVIOUS, null)
            if (holder == context.packageName && previous != null) {
                roles.addRoleHolderAsUser(
                    RoleManager.ROLE_HOME, previous, 0, user, context.mainExecutor
                ) { _ ->
                    setComponent(context, false)
                    goHome(context)
                }
            } else {
                setComponent(context, false)
            }
        }
    }

    private fun setComponent(context: Context, enabled: Boolean) {
        context.packageManager.setComponentEnabledSetting(
            ComponentName(context, SaverHomeActivity::class.java),
            if (enabled) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
            },
            PackageManager.DONT_KILL_APP
        )
    }

    private fun goHome(context: Context) {
        context.startActivity(
            Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
