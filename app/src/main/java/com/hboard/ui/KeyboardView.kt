package com.hboard.ui

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.MotionEvent
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import com.hboard.keymap.KeyLayer
import com.hboard.keymap.KeySpec
import com.hboard.keymap.KeyVisualRole
import com.hboard.keymap.LayoutDefinition

class KeyboardView(
    context: Context,
    private var layout: LayoutDefinition,
    private val onKey: (KeySpec) -> Unit
) : LinearLayout(context) {
    private var activeLayer: KeyLayer = KeyLayer.NORMAL
    private val themeManager = KeyboardThemeManager()
    private val repeatHandler = Handler(Looper.getMainLooper())

    init {
        orientation = VERTICAL
        setPadding(4, 4, 4, 4)
        setBackgroundColor(themeManager.palette(resources.configuration.uiMode).background)
        render()
    }

    fun showLayout(next: LayoutDefinition, layer: KeyLayer = KeyLayer.NORMAL) {
        layout = next
        activeLayer = layer
        render()
    }

    fun showLayer(layer: KeyLayer) {
        activeLayer = layer
        render()
    }

    private fun render() {
        removeAllViews()
        val rows = layout.rowsFor(activeLayer)
        rows.forEach { row ->
            val line = LinearLayout(context).apply {
                orientation = HORIZONTAL
                gravity = Gravity.CENTER
            }
            row.forEach { key ->
                val button = Button(context).apply {
                    text = key.label
                    isAllCaps = false
                    textSize = 14f
                    typeface = Typeface.DEFAULT
                    val palette = themeManager.palette(resources.configuration.uiMode)
                    setTextColor(palette.foreground)
                    isEnabled = key.visualRole != KeyVisualRole.DISABLED
                    setBackgroundColor(themeManager.colorFor(key.visualRole, palette))
                    setOnClickListener { onKey(key) }
                    val repeatTask = object : Runnable {
                        override fun run() {
                            if (key.type == com.hboard.keymap.KeyType.BACKSPACE && key.isRepeatable) {
                                onKey(key)
                                repeatHandler.postDelayed(this, 65L)
                            }
                        }
                    }
                    setOnTouchListener { target, event ->
                        if (event.action == MotionEvent.ACTION_UP || event.action == MotionEvent.ACTION_CANCEL) {
                            repeatHandler.removeCallbacks(repeatTask)
                        }
                        false
                    }
                    setOnLongClickListener {
                        if (key.type == com.hboard.keymap.KeyType.BACKSPACE && key.isRepeatable) {
                            onKey(key)
                            repeatHandler.postDelayed(repeatTask, 350L)
                            true
                        } else if (key.longPressPopup.isNotEmpty()) {
                            AlertDialog.Builder(context)
                                .setItems(key.longPressPopup.map { it.label }.toTypedArray()) { _, which ->
                                    onKey(key.copy(label = key.longPressPopup[which].label,
                                        commitText = key.longPressPopup[which].commitText,
                                        codePoint = key.longPressPopup[which].codePoint,
                                        longPressPopup = emptyList()))
                                }.show()
                            true
                        } else false
                    }
                    layoutParams = LayoutParams(0, LayoutParams.MATCH_PARENT, key.weight).apply {
                        setMargins(2, 2, 2, 2)
                    }
                }
                line.addView(button)
            }
            addView(line, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
        }
    }

}
