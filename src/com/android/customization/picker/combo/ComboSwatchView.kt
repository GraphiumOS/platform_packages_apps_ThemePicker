/*
 * Copyright (C) 2026 GraphiumOS
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.customization.picker.combo

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import com.android.customization.model.color.ColorProviderUtil

/** A circle in the three colors of a saved combo, like the swatches of the color list. */
class ComboSwatchView(context: Context, private val combo: ColorCombo) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private val colors = combo.hues.map { ColorProviderUtil.hueToColorInt(it.toDouble()) }

    var isCurrent: Boolean = false
        set(value) {
            field = value
            invalidate()
        }

    init {
        contentDescription = "Saved color combo"
        isClickable = true
        isFocusable = true
    }

    override fun onDraw(canvas: Canvas) {
        val ring = resources.displayMetrics.density * 3f
        val inset = if (isCurrent) ring * 1.6f else 0f
        rect.set(inset, inset, width - inset, height - inset)
        paint.style = Paint.Style.FILL
        // Top half, then the bottom left and the bottom right quarters
        paint.color = colors[0]
        canvas.drawArc(rect, 180f, 180f, true, paint)
        paint.color = colors[1]
        canvas.drawArc(rect, 90f, 90f, true, paint)
        paint.color = colors[2]
        canvas.drawArc(rect, 0f, 90f, true, paint)
        if (isCurrent) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = ring
            paint.color = context.getColor(com.android.internal.R.color.materialColorPrimary)
            rect.set(ring / 2, ring / 2, width - ring / 2, height - ring / 2)
            canvas.drawOval(rect, paint)
        }
    }

    val value: ColorCombo
        get() = combo
}
