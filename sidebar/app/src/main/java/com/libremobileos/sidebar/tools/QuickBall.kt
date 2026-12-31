/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.libremobileos.sidebar.tools

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import com.libremobileos.sidebar.R

class QuickBall(private val context: Context) {
    private val windowManager = context.getSystemService(WindowManager::class.java)!!
    private val cameraManager = context.getSystemService(CameraManager::class.java)!!
    private val handler = Handler(Looper.getMainLooper())
    private val pen = ScreenPen(context)
    private var ball: View? = null
    private var menu: View? = null
    private var torchId: String? = null
    private var torchOn = false

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchId) torchOn = enabled
        }
    }

    fun show() {
        if (ball != null) return
        torchId = runCatching {
            cameraManager.cameraIdList.firstOrNull {
                val info = cameraManager.getCameraCharacteristics(it)
                info.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                    info.get(CameraCharacteristics.LENS_FACING) ==
                    CameraCharacteristics.LENS_FACING_BACK
            }
        }.getOrNull()
        cameraManager.registerTorchCallback(torchCallback, handler)
        val size = (44 * context.resources.displayMetrics.density).toInt()
        val params = overlayParams(size, size).apply {
            x = context.resources.displayMetrics.widthPixels / 2 - size / 2
        }
        val view = View(context).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0x99202124.toInt())
                setStroke(size / 10, 0xCCFFFFFF.toInt())
            }
            contentDescription = context.getString(R.string.tools_quick_ball)
            setOnTouchListener(DragToMove(windowManager, params))
            setOnClickListener { if (menu == null) openMenu() else closeMenu() }
        }
        windowManager.addView(view, params)
        ball = view
    }

    fun hide() {
        closeMenu()
        pen.close()
        ball?.let {
            windowManager.removeView(it)
            cameraManager.unregisterTorchCallback(torchCallback)
        }
        ball = null
    }

    private fun openMenu() {
        val list = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                cornerRadius = 24 * resources.displayMetrics.density
                setColor(0xF2202124.toInt())
            }
        }
        list.addView(item(R.string.tools_screenshot) {
            ball?.visibility = View.INVISIBLE
            handler.postDelayed({ sendKey(context, KeyEvent.KEYCODE_SYSRQ) }, 200)
            handler.postDelayed({ ball?.visibility = View.VISIBLE }, 1200)
        })
        list.addView(item(R.string.tools_screen_pen) { pen.show() })
        list.addView(item(R.string.tools_torch) {
            torchId?.let { runCatching { cameraManager.setTorchMode(it, !torchOn) } }
        })
        list.addView(item(R.string.tools_home) { sendKey(context, KeyEvent.KEYCODE_HOME) })
        list.addView(item(R.string.tools_back) { sendKey(context, KeyEvent.KEYCODE_BACK) })
        list.addView(item(R.string.tools_lock) { sendKey(context, KeyEvent.KEYCODE_SLEEP) })
        windowManager.addView(list, overlayParams(WRAP_CONTENT, WRAP_CONTENT))
        menu = list
    }

    private fun closeMenu() {
        menu?.let { windowManager.removeView(it) }
        menu = null
    }

    private fun item(label: Int, onClick: () -> Unit) = Button(context).apply {
        setText(label)
        setTextColor(Color.WHITE)
        background = null
        setOnClickListener {
            closeMenu()
            onClick()
        }
    }
}
