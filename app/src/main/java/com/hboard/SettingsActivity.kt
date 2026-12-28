package com.hboard

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.Spinner
import android.widget.ArrayAdapter
import android.widget.TextView
import com.hboard.theme.KeyboardTheme

/** Lightweight preferences screen for the HBoard keyboard. */
class SettingsActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("hboard_preferences", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(24))
            setBackgroundColor(0xFF101722.toInt())
        }
        val title = TextView(this).apply {
            text = "HBoard Settings"
            textSize = 25f
            setTextColor(0xFFF8FAFC.toInt())
            setPadding(0, 0, 0, dp(8))
        }
        val subtitle = TextView(this).apply {
            text = "Keyboard appearance and typing behaviour"
            textSize = 14f
            setTextColor(0xFF94A3B8.toInt())
            setPadding(0, 0, 0, dp(22))
        }
        content.addView(title)
        content.addView(subtitle)

        val themeLabel = TextView(this).apply {
            text = "Keyboard theme"
            textSize = 16f
            setTextColor(0xFFF8FAFC.toInt())
            setPadding(dp(2), dp(8), dp(2), dp(8))
        }
        content.addView(themeLabel)
        val themeSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@SettingsActivity,
                android.R.layout.simple_spinner_dropdown_item,
                KeyboardTheme.entries.map { it.name.replace('_', ' ').lowercase().replaceFirstChar(Char::uppercase) }
            )
            val currentId = prefs.getString("keyboard_theme", "ios_light")
            setSelection(KeyboardTheme.entries.indexOfFirst { it.id == currentId }.coerceAtLeast(0))
            onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
                override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                    prefs.edit().putString("keyboard_theme", KeyboardTheme.entries[position].id).apply()
                }
            }
        }
        content.addView(themeSpinner, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(48)
        ))

        content.addView(settingSwitch(
            "Key preview",
            "Show a small preview above a key when it is tapped.",
            "key_preview_enabled",
            true
        ))
        content.addView(settingSwitch(
            "Haptic feedback",
            "Give a short tactile response when a key is tapped.",
            "haptic_feedback_enabled",
            false
        ))
        val languages = TextView(this).apply {
            text = "Languages\nMyanmar and English are enabled. Other language layouts are not included."
            textSize = 14f
            setTextColor(0xFFCBD5E1.toInt())
            setPadding(dp(2), dp(24), dp(2), dp(12))
        }
        content.addView(languages)
        val clipboardTools = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(0xFF1E2937.toInt())
                setStroke(dp(1), 0x22FFFFFF)
            }
        }
        clipboardTools.addView(TextView(this).apply {
            text = "Clipboard history"
            textSize = 16f
            setTextColor(0xFFF8FAFC.toInt())
        })
        clipboardTools.addView(TextView(this).apply {
            text = "Clear the clipboard items saved by HBoard on this device."
            textSize = 13f
            setTextColor(0xFF94A3B8.toInt())
            setPadding(0, dp(5), 0, dp(10))
        })
        clipboardTools.addView(TextView(this).apply {
            text = "Clear history"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = dp(9).toFloat()
                setColor(0xFF334155.toInt())
            }
            setOnClickListener {
                prefs.edit().remove("clipboard_history").apply()
                android.widget.Toast.makeText(
                    this@SettingsActivity, "Clipboard history cleared", android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        })
        val clipboardWrapper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, dp(10))
            addView(clipboardTools)
        }
        content.addView(clipboardWrapper)
        val back = TextView(this).apply {
            text = "Done"
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(dp(16), dp(13), dp(16), dp(13))
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(0xFF2563EB.toInt())
            }
            setOnClickListener { finish() }
        }
        content.addView(back)
        val scroll = ScrollView(this).apply { addView(content) }
        setContentView(scroll)
    }

    private fun settingSwitch(
        title: String,
        summary: String,
        key: String,
        defaultValue: Boolean
    ): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(0xFF1E2937.toInt())
                setStroke(dp(1), 0x22FFFFFF)
            }
        }
        val toggle = Switch(this).apply {
            text = title
            textSize = 16f
            setTextColor(0xFFF8FAFC.toInt())
            isChecked = prefs.getBoolean(key, defaultValue)
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean(key, checked).apply()
            }
        }
        val description = TextView(this).apply {
            text = summary
            textSize = 13f
            setTextColor(0xFF94A3B8.toInt())
            setPadding(0, dp(5), 0, 0)
        }
        row.addView(toggle)
        row.addView(description)
        val wrapper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, dp(10))
            addView(row)
        }
        return wrapper
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
