/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.libremobileos.sidebar.tools

import android.content.Context
import android.graphics.Bitmap
import android.view.WindowManager
import android.view.WindowManager.LayoutParams
import android.widget.ImageView
import com.libremobileos.sidebar.R

fun pinImage(context: Context, bitmap: Bitmap) {
    val app = context.applicationContext
    val windowManager = app.getSystemService(WindowManager::class.java) ?: return
    val metrics = app.resources.displayMetrics
    val width = minOf(metrics.widthPixels, metrics.heightPixels) * 2 / 5
    val height = minOf(width * bitmap.height / bitmap.width, metrics.heightPixels / 2)
    val params = overlayParams(width, height.coerceAtLeast(1))
    val view = ImageView(app).apply {
        setImageBitmap(bitmap)
        scaleType = ImageView.ScaleType.FIT_CENTER
        elevation = 12f
        contentDescription = app.getString(R.string.tools_close_pin)
        setOnTouchListener(DragToMove(windowManager, params))
        setOnClickListener { windowManager.removeView(this) }
    }
    windowManager.addView(view, params)
}
