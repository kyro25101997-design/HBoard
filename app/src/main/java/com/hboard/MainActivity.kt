package com.hboard

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.hboard.ime.HBoardInputMethodService

/**
 * Setup screen for enabling HBoard and selecting it as the active keyboard.
 * Android requires the user to grant both steps through system UI.
 */
class MainActivity : Activity() {

    private lateinit var statusText: TextView
    private lateinit var enableButton: Button
    private lateinit var selectButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildSetupScreen()
    }

    override fun onResume() {
        super.onResume()
        if (::statusText.isInitialized) refreshStatus()
    }

    private fun buildSetupScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(28), dp(24), dp(28))
            setBackgroundColor(0xFF101722.toInt())
        }

        val title = TextView(this).apply {
            text = getString(R.string.app_name)
            textSize = 30f
            setTextColor(0xFFF8FAFC.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(10))
        }
        val description = TextView(this).apply {
            text = "မြန်မာနှင့် English စာရိုက်ရန် HBoard ကို ဖွင့်ပြီး မူလကီးဘုတ်အဖြစ် ရွေးပါ။"
            textSize = 16f
            setTextColor(0xFFCBD5E1.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(24))
        }
        statusText = TextView(this).apply {
            textSize = 15f
            setTextColor(0xFFE2E8F0.toInt())
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(12), dp(12), dp(20))
        }

        enableButton = setupButton("၁။ HBoard ကို ဖွင့်ရန်") {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }
        selectButton = setupButton("၂။ HBoard ကို ကီးဘုတ်အဖြစ် ရွေးရန်") {
            if (isHBoardEnabled()) {
                val manager = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                manager.showInputMethodPicker()
            } else {
                startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
            }
        }

        val hint = TextView(this).apply {
            text = "အဆင့် ၁ ပြီးမှ အဆင့် ၂ ကိုနှိပ်ပါ။ ရွေးပြီးသွားရင် မည်သည့်စာရိုက်ကွက်မှာမဆို HBoard ပေါ်လာပါမယ်။"
            textSize = 13f
            setTextColor(0xFF94A3B8.toInt())
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(18), dp(8), 0)
        }

        root.addView(title, matchWrap())
        root.addView(description, matchWrap())
        root.addView(statusText, matchWrap())
        root.addView(enableButton, matchWrap())
        root.addView(selectButton, matchWrap())
        root.addView(hint, matchWrap())
        setContentView(root)
        refreshStatus()
    }

    private fun setupButton(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            textSize = 15f
            isAllCaps = false
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF2563EB.toInt()))
            setOnClickListener { action() }
        }

    private fun refreshStatus() {
        val enabled = isHBoardEnabled()
        val selected = isHBoardSelected()
        statusText.text = when {
            selected -> "● HBoard ကို ရွေးထားပြီးပါပြီ။ စာရိုက်လို့ရပါပြီ။"
            enabled -> "● HBoard ဖွင့်ပြီးပါပြီ။ အခု မူလကီးဘုတ်အဖြစ် ရွေးပါ။"
            else -> "○ HBoard ကို မဖွင့်ရသေးပါ။"
        }
        enableButton.isEnabled = !enabled
        selectButton.isEnabled = true
        enableButton.alpha = if (enabled) 0.55f else 1f
    }

    private fun isHBoardEnabled(): Boolean {
        val expected = ComponentName(this, HBoardInputMethodService::class.java)
        val manager = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        return manager.enabledInputMethodList.any { it.id == expected.flattenToString() }
    }

    private fun isHBoardSelected(): Boolean {
        val expected = ComponentName(this, HBoardInputMethodService::class.java).flattenToString()
        return Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD) == expected
    }

    private fun matchWrap() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    )

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
