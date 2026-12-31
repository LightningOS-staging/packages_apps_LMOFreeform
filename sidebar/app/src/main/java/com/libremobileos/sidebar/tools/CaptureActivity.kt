/*
 * SPDX-FileCopyrightText: 2026 LightningOS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.libremobileos.sidebar.tools

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Toast
import com.libremobileos.sidebar.R
import kotlin.math.roundToInt

class CaptureActivity : Activity() {
    companion object {
        const val ACTION_PIN = "com.libremobileos.sidebar.action.PIN"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bitmap = runCatching {
            ImageDecoder.decodeBitmap(
                ImageDecoder.createSource(contentResolver, intent.data!!)
            ) { decoder, _, _ -> decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE }
        }.getOrNull()
        if (bitmap == null) {
            finish()
            return
        }
        if (intent.action == ACTION_PIN) {
            pinImage(this, bitmap)
            finish()
            return
        }
        val crop = LassoView(this, bitmap)
        val buttons = LinearLayout(this).apply {
            gravity = android.view.Gravity.CENTER
            addView(button(R.string.tools_save) {
                val saved = saveScreenshot(context, crop.cropped())
                val message = if (saved) R.string.tools_saved else R.string.tools_save_failed
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                finish()
            })
            addView(button(R.string.tools_pin) {
                pinImage(context, crop.cropped())
                finish()
            })
            addView(button(android.R.string.cancel) { finish() })
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            fitsSystemWindows = true
            setBackgroundColor(Color.BLACK)
            addView(crop, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
            addView(buttons, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        })
    }

    private fun button(label: Int, onClick: () -> Unit) = Button(this).apply {
        setText(label)
        setOnClickListener { onClick() }
    }

    private class LassoView(context: Context, private val bitmap: Bitmap) : View(context) {
        private val path = Path()
        private val matrix = Matrix()
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3 * resources.displayMetrics.density
            color = Color.WHITE
        }

        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
            matrix.setRectToRect(
                RectF(0f, 0f, bitmap.width.toFloat(), bitmap.height.toFloat()),
                RectF(0f, 0f, w.toFloat(), h.toFloat()),
                Matrix.ScaleToFit.CENTER
            )
            path.reset()
        }

        override fun onDraw(canvas: Canvas) {
            canvas.drawBitmap(bitmap, matrix, null)
            canvas.drawPath(path, paint)
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    path.reset()
                    path.moveTo(event.x, event.y)
                }
                MotionEvent.ACTION_MOVE -> path.lineTo(event.x, event.y)
                MotionEvent.ACTION_UP -> path.close()
            }
            invalidate()
            return true
        }

        fun cropped(): Bitmap {
            val inverse = Matrix()
            if (path.isEmpty || !matrix.invert(inverse)) return bitmap
            val shape = Path()
            path.transform(inverse, shape)
            val bounds = RectF()
            shape.computeBounds(bounds)
            if (!bounds.intersect(0f, 0f, bitmap.width.toFloat(), bitmap.height.toFloat()) ||
                bounds.width() < 8f || bounds.height() < 8f
            ) {
                return bitmap
            }
            val out = Bitmap.createBitmap(
                bounds.width().roundToInt(), bounds.height().roundToInt(), Bitmap.Config.ARGB_8888
            )
            Canvas(out).apply {
                translate(-bounds.left, -bounds.top)
                clipPath(shape)
                drawBitmap(bitmap, 0f, 0f, null)
            }
            return out
        }
    }
}
