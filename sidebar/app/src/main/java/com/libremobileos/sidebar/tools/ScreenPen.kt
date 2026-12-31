/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.libremobileos.sidebar.tools

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import com.libremobileos.sidebar.R

class ScreenPen(private val context: Context) {
    private val windowManager = context.getSystemService(WindowManager::class.java)!!
    private var root: View? = null

    fun show() {
        if (root != null) return
        val canvas = DrawView(context)
        val bar = LinearLayout(context).apply {
            gravity = Gravity.CENTER
            setBackgroundColor(0xE6202124.toInt())
        }
        bar.addView(button(R.string.tools_pen) { canvas.pen(Color.RED, 4f) })
        bar.addView(button(R.string.tools_marker) { canvas.pen(0x66FFEB3B, 20f) })
        bar.addView(button(R.string.tools_undo) { canvas.undo() })
        bar.addView(button(R.string.tools_save) {
            bar.visibility = View.INVISIBLE
            bar.postDelayed({ sendKey(context, KeyEvent.KEYCODE_SYSRQ) }, 200)
            bar.postDelayed({ close() }, 1500)
        })
        bar.addView(button(R.string.tools_close) { close() })
        val frame = FrameLayout(context).apply {
            addView(canvas, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
            addView(bar, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.BOTTOM).apply {
                bottomMargin = (64 * resources.displayMetrics.density).toInt()
            })
        }
        windowManager.addView(frame, overlayParams(MATCH_PARENT, MATCH_PARENT))
        root = frame
    }

    fun close() {
        root?.let { windowManager.removeView(it) }
        root = null
    }

    private fun button(label: Int, onClick: () -> Unit) = Button(context).apply {
        setText(label)
        setTextColor(Color.WHITE)
        background = null
        minWidth = 0
        minimumWidth = 0
        setOnClickListener { onClick() }
    }

    private class DrawView(context: Context) : View(context) {
        private val strokes = ArrayList<Pair<Path, Paint>>()
        private var color = Color.RED
        private var width = 4f

        fun pen(newColor: Int, newWidth: Float) {
            color = newColor
            width = newWidth
        }

        fun undo() {
            if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex)
            invalidate()
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
                    paint.style = Paint.Style.STROKE
                    paint.strokeCap = Paint.Cap.ROUND
                    paint.strokeJoin = Paint.Join.ROUND
                    paint.color = color
                    paint.strokeWidth = width * resources.displayMetrics.density
                    strokes.add(Path().apply { moveTo(event.x, event.y) } to paint)
                }
                MotionEvent.ACTION_MOVE -> strokes.lastOrNull()?.first?.lineTo(event.x, event.y)
            }
            invalidate()
            return true
        }

        override fun onDraw(canvas: Canvas) {
            strokes.forEach { canvas.drawPath(it.first, it.second) }
        }
    }
}
