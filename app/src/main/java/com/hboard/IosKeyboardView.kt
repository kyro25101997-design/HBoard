package com.hboard

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View

data class KeyItem(
    val label: String,
    val code: Int,
    val weight: Float = 1f,
    val isSpecial: Boolean = false,
    var rect: RectF = RectF()
)

class IosKeyboardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var currentTheme: KeyboardTheme = KeyboardTheme.IOS_LIGHT
        set(value) {
            field = value
            invalidate()
        }

    var onKeyActionListener: ((Int, String) -> Unit)? = null

    private val density = resources.displayMetrics.density
    private val cornerRadius = 5f * density
    private val shadowOffset = 1f * density
    private val hGap = 5.5f * density
    private val vGap = 10f * density

    private val keyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f * density
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = 20f * density
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    }

    private var pressedKey: KeyItem? = null

    private val rows: List<List<KeyItem>> = listOf(
        listOf("Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P").map { KeyItem(it, it[0].code) },
        listOf("A", "S", "D", "F", "G", "H", "J", "K", "L").map { KeyItem(it, it[0].code) },
        listOf(
            KeyItem("⇧", -1, weight = 1.4f, isSpecial = true),
            KeyItem("Z", 'Z'.code), KeyItem("X", 'X'.code), KeyItem("C", 'C'.code),
            KeyItem("V", 'V'.code), KeyItem("B", 'B'.code), KeyItem("N", 'N'.code),
            KeyItem("M", 'M'.code),
            KeyItem("⌫", -5, weight = 1.4f, isSpecial = true)
        ),
        listOf(
            KeyItem("Theme", -100, weight = 1.5f, isSpecial = true),
            KeyItem("space", 32, weight = 5.0f),
            KeyItem("return", 10, weight = 2.0f, isSpecial = true)
        )
    )

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val rowHeight = (44f * density).toInt()
        val totalHeight = (rows.size * rowHeight) + ((rows.size + 1) * vGap).toInt()
        setMeasuredDimension(width, totalHeight)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        calculateKeyBounds(w.toFloat(), h.toFloat())
    }

    private fun calculateKeyBounds(totalW: Float, totalH: Float) {
        val rowHeight = (totalH - vGap * (rows.size + 1)) / rows.size
        var currentY = vGap
        for (row in rows) {
            val totalWeight = row.sumOf { it.weight.toDouble() }.toFloat()
            val sideMargin = if (row.size == 9) totalW * 0.045f else hGap
            val availableW = totalW - sideMargin * 2 - hGap * (row.size - 1)
            var currentX = sideMargin
            for (key in row) {
                val keyW = (availableW / totalWeight) * key.weight
                key.rect.set(currentX, currentY, currentX + keyW, currentY + rowHeight)
                currentX += keyW + hGap
            }
            currentY += rowHeight + vGap
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(currentTheme.bgColor)
        shadowPaint.color = currentTheme.keyShadowColor
        textPaint.color = currentTheme.textColor
        borderPaint.color = currentTheme.keyBorderColor

        for (row in rows) {
            for (key in row) {
                val isPressed = key == pressedKey
                canvas.drawRoundRect(key.rect, cornerRadius, cornerRadius, shadowPaint)
                keyPaint.color = when {
                    isPressed && key.isSpecial -> currentTheme.keySpecialPressedColor
                    isPressed -> currentTheme.keyPressedColor
                    key.isSpecial -> currentTheme.keySpecialColor
                    else -> currentTheme.keyNormalColor
                }
                val faceRect = RectF(
                    key.rect.left, key.rect.top, key.rect.right, key.rect.bottom - shadowOffset
                )
                canvas.drawRoundRect(faceRect, cornerRadius, cornerRadius, keyPaint)
                if (currentTheme.isGlass) {
                    canvas.drawRoundRect(faceRect, cornerRadius, cornerRadius, borderPaint)
                }
                textPaint.textSize = if (key.label.length > 1) 14f * density else 20f * density
                val textY = faceRect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
                canvas.drawText(key.label, faceRect.centerX(), textY, textPaint)
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                val hit = findKeyAt(event.x, event.y)
                if (hit != pressedKey) {
                    pressedKey = hit
                    invalidate()
                }
            }
            MotionEvent.ACTION_UP -> {
                pressedKey?.let { key ->
                    if (key.code == -100) cycleTheme()
                    else onKeyActionListener?.invoke(key.code, key.label)
                }
                pressedKey = null
                invalidate()
            }
            MotionEvent.ACTION_CANCEL -> {
                pressedKey = null
                invalidate()
            }
        }
        return true
    }

    private fun findKeyAt(x: Float, y: Float): KeyItem? {
        for (row in rows) for (key in row) {
            if (key.rect.contains(x, y)) return key
        }
        return null
    }

    private fun cycleTheme() {
        val themes = KeyboardTheme.values()
        currentTheme = themes[(currentTheme.ordinal + 1) % themes.size]
    }
}
