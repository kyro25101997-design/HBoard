package com.hboard.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.hboard.model.KeySpec
import com.hboard.model.KeyboardLayoutSpec
import com.hboard.theme.KeyboardTheme

class IosKeyboardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {
    var theme: KeyboardTheme = KeyboardTheme.IOS_LIGHT
        set(value) { field = value; invalidate(); onThemeChanged?.invoke(value) }

    var layoutSpec: KeyboardLayoutSpec? = null
        set(value) {
            field = value
            pressedKey = null
            isShifted = false
            requestLayout()
            invalidate()
        }

    var isShifted: Boolean = false
        set(value) { field = value; invalidate() }

    var onThemeChanged: ((KeyboardTheme) -> Unit)? = null
    var onKeyTriggered: ((KeySpec, Boolean) -> Unit)? = null

    private val density = resources.displayMetrics.density
    private val cornerRadius = 5f * density
    private val shadowOffset = 1f * density
    private val hGap = 5f * density
    private val vGap = 9f * density
    private val keyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = density
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT
    }
    private var pressedKey: KeySpec? = null
    private val faceRect = RectF()

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val count = layoutSpec?.rows?.size ?: 5
        val rowHeight = if (count >= 5) 40f * density else 45f * density
        val desired = (count * rowHeight + (count + 1) * vGap).toInt()
        val height = resolveSize(desired, heightMeasureSpec)
        setMeasuredDimension(width, height)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        computeBounds(w.toFloat(), h.toFloat())
    }

    private fun computeBounds(totalW: Float, totalH: Float) {
        val rows = layoutSpec?.rows ?: return
        if (rows.isEmpty() || totalW <= 0f || totalH <= 0f) return
        val rowHeight = (totalH - vGap * (rows.size + 1)) / rows.size
        var y = vGap
        rows.forEach { row ->
            val totalWeight = row.sumOf { it.weight.toDouble() }.toFloat()
            val side = if (row.size == 9) totalW * 0.04f else hGap
            val available = (totalW - side * 2f - hGap * (row.size - 1)).coerceAtLeast(0f)
            var x = side
            row.forEach { key ->
                val width = if (totalWeight > 0f) available / totalWeight * key.weight else 0f
                key.rect.set(x, y, x + width, y + rowHeight)
                x += width + hGap
            }
            y += rowHeight + vGap
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(theme.bgColor)
        val rows = layoutSpec?.rows ?: return
        shadowPaint.color = theme.keyShadowColor
        textPaint.color = theme.textColor
        borderPaint.color = theme.keyBorderColor
        rows.forEach { row ->
            row.forEach { key ->
                val pressed = key === pressedKey
                val activeShift = key.code == -1 && isShifted
                canvas.drawRoundRect(key.rect, cornerRadius, cornerRadius, shadowPaint)
                keyPaint.color = when {
                    pressed && key.isSpecial -> theme.keySpecialPressedColor
                    pressed -> theme.keyPressedColor
                    activeShift -> theme.keySpecialPressedColor
                    key.isSpecial -> theme.keySpecialColor
                    else -> theme.keyNormalColor
                }
                faceRect.set(key.rect.left, key.rect.top, key.rect.right, key.rect.bottom - shadowOffset)
                canvas.drawRoundRect(faceRect, cornerRadius, cornerRadius, keyPaint)
                if (theme.isGlass) canvas.drawRoundRect(faceRect, cornerRadius, cornerRadius, borderPaint)
                val label = when {
                    key.isSpecial -> key.label
                    isShifted && !key.shift.isNullOrEmpty() -> key.shift
                    isShifted && key.commit != null && key.commit.all { it.code < 128 } ->
                        key.commit.uppercase(java.util.Locale.ROOT)
                    else -> key.label
                }
                textPaint.textSize = if (label.codePointCount(0, label.length) > 2) 13f * density else 19f * density
                val baseline = faceRect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
                canvas.drawText(label, faceRect.centerX(), baseline, textPaint)
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                val hit = findKey(event.x, event.y)
                if (hit !== pressedKey) { pressedKey = hit; invalidate() }
            }
            MotionEvent.ACTION_UP -> {
                pressedKey?.let { key ->
                    when (key.code) {
                        -100 -> theme = theme.next()
                        -1 -> isShifted = !isShifted
                        else -> {
                            onKeyTriggered?.invoke(key, isShifted)
                            if (isShifted && !key.isSpecial) isShifted = false
                        }
                    }
                }
                pressedKey = null
                invalidate()
                performClick()
            }
            MotionEvent.ACTION_CANCEL -> { pressedKey = null; invalidate() }
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private fun findKey(x: Float, y: Float): KeySpec? =
        layoutSpec?.rows?.asSequence()?.flatten()?.firstOrNull { it.rect.contains(x, y) }
}