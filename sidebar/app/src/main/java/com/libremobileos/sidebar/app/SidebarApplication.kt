/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.libremobileos.sidebar.app

import android.app.Application
import android.os.Build
import com.libremobileos.sidebar.tools.LightningTools

/**
 * @author KindBrave
 * @since 2023/9/25
 */
class SidebarApplication : Application() {
    companion object {
        const val CONFIG = "config"
    }

    override fun onCreate() {
        super.onCreate()
        LightningTools(this).start()
    }
}
