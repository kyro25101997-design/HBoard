package com.hboard.ime

import android.graphics.Rect
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import com.hboard.layout.KeyAction
import com.hboard.layout.KeyboardKey
import com.hboard.layout.KeyboardLayout
import com.hboard.layout.KeyboardLayoutParser
import com.hboard.layout.PopupPositionCalculator
import com.hboard.layout.PopupRect
import com.hboard.model.KeySpec
import com.hboard.model.KeyboardLayoutSpec
import com.hboard.model.LayoutJsonLoader
import com.hboard.theme.KeyboardTheme
import com.hboard.ui.IosKeyboardView
import com.hboard.unicode.MyanmarSyllableComposer
import java.util.Locale

/** JSON-driven IME: each language can provide an optional dedicated Shift layer. */
class HBoardInputMethodService : InputMethodService() {
    private val parser = KeyboardLayoutParser()
    private val composer = MyanmarSyllableComposer()
    private var layout: KeyboardLayout? = null
    private var layoutId = "myanmar_basic"
    private var shifted = false
    private var symbolsMode = false
    private var popupWindow: PopupWindow? = null
    private lateinit var iosKeyboardView: IosKeyboardView

    override fun onCreateInputView(): View = buildIosKeyboard()

    private fun loadIosLayout(): KeyboardLayoutSpec {
        val asset = if (layoutId == "myanmar_basic") "layouts/my_mm_ios.json" else "layouts/en_us_ios.json"
        return LayoutJsonLoader.loadFromAssets(this, asset)
    }

    private fun buildIosKeyboard(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(5), dp(5), dp(5), dp(7))
            minimumHeight = dp(290)
            setBackgroundColor(0xFF151D27.toInt())
        }
        root.addView(buildToolbar(), LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(38)
        ))
        iosKeyboardView = IosKeyboardView(this).apply {
            theme = KeyboardTheme.fromId(
                getSharedPreferences("hboard_preferences", MODE_PRIVATE).getString("keyboard_theme", "ios_light")
            )
            layoutSpec = loadIosLayout()
            onThemeChanged = { selected ->
                getSharedPreferences("hboard_preferences", MODE_PRIVATE).edit()
                    .putString("keyboard_theme", selected.id).apply()
            }
            onKeyTriggered = { key, shifted -> handleIosKey(key, shifted) }
        }
        root.addView(iosKeyboardView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        return root
    }

    private fun handleIosKey(key: KeySpec, wasShifted: Boolean) {
        val connection = currentInputConnection ?: return
        when (key.code) {
            -101 -> dispatchKey(KeyboardKey("toolbar_language", "🌐", action = KeyAction.MODE_SWITCH))
            -5 -> backspace()
            10 -> performEnter()
            32 -> {
                finishComposition()
                connection.commitText(" ", 1)
            }
            else -> {
                val output = when {
                    wasShifted && !key.shift.isNullOrEmpty() -> key.shift
                    wasShifted && key.commit != null && layoutId == "english_qwerty" ->
                        key.commit.uppercase(Locale.ROOT)
                    else -> key.commit
                }
                if (!output.isNullOrEmpty()) {
                    // Preserve the exact supplied Myanmar Unicode sequence, including ZWNJ/ZWSP.
                    finishComposition()
                    connection.commitText(output, 1)
                }
            }
        }
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        composer.reset()
        shifted = false
        symbolsMode = false
        if (::iosKeyboardView.isInitialized) iosKeyboardView.isShifted = false
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        if (symbolsMode) {
            symbolsMode = false
            refreshKeyboard()
        }
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        dismissKeyPopup()
        finishComposition()
        shifted = false
        super.onFinishInputView(finishingInput)
    }

    override fun onFinishInput() {
        dismissKeyPopup()
        finishComposition()
        shifted = false
        super.onFinishInput()
    }

    private fun loadLayout(id: String): KeyboardLayout {
        val json = assets.open("layouts/$id.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        return parser.parse(json)
    }

    private fun buildKeyboard(data: KeyboardLayout): View {
        val visibleRows = if (shifted && data.shiftRows.isNotEmpty()) data.shiftRows else data.rows
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(5), dp(5), dp(5), dp(7))
            minimumHeight = dp(290)
            setBackgroundColor(0xFF151D27.toInt())
        }
        root.addView(buildToolbar(), LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(38)
        ))
        visibleRows.forEach { rowSpec ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            rowSpec.keys.forEach { key ->
                val shownLabel = if (shifted && data.shiftRows.isEmpty() && key.action == KeyAction.INPUT) {
                    key.label.uppercase(Locale.ROOT)
                } else key.label
                val isShiftKeyActive = key.action == KeyAction.SHIFT && shifted
                val keyView = TextView(this).apply {
                    text = if (isShiftKeyActive) "⇧" else shownLabel
                    // Scale longer Myanmar labels so every key remains legible.
                    val labelCodePoints = shownLabel.codePointCount(0, shownLabel.length)
                    textSize = when {
                        isShiftKeyActive -> 15f
                        labelCodePoints >= 4 -> 13f
                        labelCodePoints == 3 -> 15f
                        labelCodePoints == 2 -> 18f
                        else -> 21f
                    }
                    maxLines = 1
                    includeFontPadding = true
                    typeface = if (isShiftKeyActive) android.graphics.Typeface.DEFAULT_BOLD
                        else android.graphics.Typeface.DEFAULT
                    gravity = Gravity.CENTER
                    setTextColor(0xFFF8FAFC.toInt())
                    if (key.action == KeyAction.SHIFT || key.action == KeyAction.ENTER || key.action == KeyAction.MODE_SWITCH) {
                        setShadowLayer(dp(2).toFloat(), 0f, dp(2).toFloat(), 0xAA000000.toInt())
                    }
                    background = keyBackground(key, shifted)
                    isSelected = isShiftKeyActive
                    isActivated = isShiftKeyActive
                    contentDescription = if (key.action == KeyAction.SHIFT) {
                        if (shifted) "Shift on" else "Shift off"
                    } else key.label
                    elevation = if (isShiftKeyActive) dp(5).toFloat() else dp(1).toFloat()
                    isFocusable = false
                    setOnTouchListener { view, event ->
                        when (event.actionMasked) {
                            android.view.MotionEvent.ACTION_DOWN -> {
                                view.animate().scaleX(0.94f).scaleY(0.94f).alpha(0.82f).setDuration(65).start()
                            }
                            android.view.MotionEvent.ACTION_UP,
                            android.view.MotionEvent.ACTION_CANCEL -> {
                                view.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(90).start()
                            }
                        }
                        false
                    }
                    setOnClickListener {
                        val preferences = getSharedPreferences("hboard_preferences", MODE_PRIVATE)
                        if (preferences.getBoolean("haptic_feedback_enabled", false)) {
                            performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                        }
                        if (preferences.getBoolean("key_preview_enabled", true)) {
                            showTapPreview(key, this)
                        }
                        dispatchKey(key)
                    }
                    setOnLongClickListener {
                        if (key.popup.isEmpty()) false else {
                            showKeyPopup(key, this)
                            true
                        }
                    }
                }
                val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, key.weight)
                params.setMargins(dp(2), dp(2), dp(2), dp(2))
                row.addView(keyView, params)
            }
            root.addView(row, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, rowSpec.weight
            ))
        }
        return root
    }

    /**
     * Compact HeliBoard-inspired toolbar. Language-specific keys remain in HBoard assets;
     * these actions are shared by both supported languages.
     */
    private fun buildToolbar(): View {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), 0, dp(2), dp(3))
        }
        fun addTool(label: String, weight: Float = 1f, action: () -> Unit) {
            val item = TextView(this).apply {
                text = label
                textSize = 14f
                gravity = Gravity.CENTER
                setTextColor(0xFFE2E8F0.toInt())
                isSingleLine = true
                background = GradientDrawable().apply {
                    cornerRadius = dp(9).toFloat()
                    setColor(0xFF202B38.toInt())
                    setStroke(dp(1), 0x22FFFFFF)
                }
                setOnClickListener { action() }
            }
            val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, weight)
            params.setMargins(dp(2), 0, dp(2), 0)
            bar.addView(item, params)
        }
        addTool(if (layoutId == "myanmar_basic") "MM" else "EN", 0.9f) {
            dispatchKey(KeyboardKey("toolbar_language", "🌐", action = KeyAction.MODE_SWITCH))
        }
        addTool("📋", 0.8f) { showClipboardPanel() }
        addTool("☺", 0.8f) { showEmojiPanel() }
        addTool(if (symbolsMode) "ABC" else "?123", 1f) {
            dispatchKey(KeyboardKey("toolbar_symbols", "?123", action =
                if (symbolsMode) KeyAction.ALPHA_SWITCH else KeyAction.SYMBOL_SWITCH))
        }
        addTool("⚙", 0.8f) {
            dismissKeyPopup()
            finishComposition()
            startActivity(Intent(this, com.hboard.SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        addTool("⌄", 0.65f) { requestHideSelf(0) }
        return bar
    }

    /** Shows the current system clipboard item in a small paste panel. */
    /** Keeps a bounded history of clipboard items HBoard can actually read while open. */
    private fun showClipboardPanel() {
        dismissKeyPopup()
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        val prefs = getSharedPreferences("hboard_preferences", MODE_PRIVATE)
        val history = try {
            val json = org.json.JSONArray(prefs.getString("clipboard_history", "[]"))
            (0 until json.length()).mapNotNull { json.optString(it).takeIf(String::isNotBlank) }.toMutableList()
        } catch (_: Exception) { mutableListOf() }

        val current = if (clipboard.hasPrimaryClip()) {
            clipboard.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString().orEmpty()
        } else ""
        if (current.isNotBlank()) {
            history.remove(current)
            history.add(0, current)
            val saved = org.json.JSONArray()
            history.take(20).forEach(saved::put)
            prefs.edit().putString("clipboard_history", saved.toString()).apply()
        }

        val decor = window?.window?.decorView ?: return
        val frame = Rect()
        decor.getWindowVisibleDisplayFrame(frame)
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(9), dp(10), dp(9))
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0xFF334155.toInt(), 0xFF111827.toInt())
            ).apply {
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1), 0x44FFFFFF)
            }
            elevation = dp(12).toFloat()
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), dp(2), dp(2), dp(8))
        }
        header.addView(TextView(this).apply {
            text = "Clipboard history"
            textSize = 14f
            setTextColor(0xFF94A3B8.toInt())
        }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val scroll = android.widget.ScrollView(this)
        val items = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        fun showEmptyClipboardState() {
            items.removeAllViews()
            items.addView(TextView(this).apply {
                text = "No clipboard items available"
                textSize = 14f
                setTextColor(0xFFF8FAFC.toInt())
                setPadding(dp(4), dp(12), dp(4), dp(12))
            })
        }
        header.addView(TextView(this).apply {
            text = "Clear"
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(0xFFF8FAFC.toInt())
            setPadding(dp(10), dp(5), dp(10), dp(5))
            background = GradientDrawable().apply {
                cornerRadius = dp(8).toFloat()
                setColor(0xFF334155.toInt())
            }
            setOnClickListener {
                prefs.edit().remove("clipboard_history").apply()
                history.clear()
                showEmptyClipboardState()
            }
        })
        panel.addView(header)
        if (history.isEmpty()) {
            showEmptyClipboardState()
        } else {
            history.take(20).forEach { clipText ->
                val item = TextView(this).apply {
                    text = clipText
                    textSize = 14f
                    maxLines = 3
                    setTextColor(0xFFF8FAFC.toInt())
                    setPadding(dp(8), dp(9), dp(8), dp(9))
                    background = GradientDrawable().apply {
                        cornerRadius = dp(8).toFloat()
                        setColor(0xFF202B38.toInt())
                    }
                    setOnClickListener {
                        finishComposition()
                        currentInputConnection?.commitText(clipText, 1)
                        dismissKeyPopup()
                    }
                }
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                )
                params.setMargins(0, 0, 0, dp(5))
                items.addView(item, params)
            }
        }
        scroll.addView(items)
        panel.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        val popup = PopupWindow(
            panel,
            (frame.width() - dp(24)).coerceAtMost(dp(360)).coerceAtLeast(dp(220)),
            (frame.height() - dp(24)).coerceAtMost(dp(300)).coerceAtLeast(dp(150)),
            true
        ).apply {
            isTouchable = true
            isOutsideTouchable = true
            elevation = dp(12).toFloat()
            setBackgroundDrawable(GradientDrawable().apply {
                setColor(0xFF1E293B.toInt())
                cornerRadius = dp(14).toFloat()
            })
        }
        popupWindow = popup
        popup.setOnDismissListener { if (popupWindow === popup) popupWindow = null }
        popup.showAtLocation(decor, Gravity.TOP or Gravity.CENTER_HORIZONTAL, 0, frame.top + dp(12))
    }

    private fun keyBackground(key: KeyboardKey, isShifted: Boolean): GradientDrawable =
        GradientDrawable().apply {
            cornerRadius = dp(8).toFloat()
            val color = when (key.action) {
                KeyAction.ENTER -> 0xFF2563EB.toInt()
                KeyAction.SHIFT -> if (isShifted) 0xFF0877E8.toInt() else 0xFF3A4859.toInt()
                KeyAction.BACKSPACE, KeyAction.MODE_SWITCH, KeyAction.LANGUAGE_SWITCH ->
                    0xFF303B49.toInt()
                else -> 0xFF263241.toInt()
            }
            val top = when (key.action) {
                KeyAction.ENTER -> 0xFF60A5FA.toInt()
                KeyAction.SHIFT -> if (isShifted) 0xFF38BDF8.toInt() else 0xFF64748B.toInt()
                else -> 0xFF465568.toInt()
            }
            val bottom = when (key.action) {
                KeyAction.ENTER -> 0xFF1D4ED8.toInt()
                KeyAction.SHIFT -> if (isShifted) 0xFF075985.toInt() else 0xFF263241.toInt()
                else -> color
            }
            setOrientation(GradientDrawable.Orientation.TOP_BOTTOM)
            setColors(intArrayOf(top, bottom))
            if (key.action == KeyAction.SHIFT && isShifted) {
                setStroke(dp(2), 0xFFFFFFFF.toInt())
            } else {
                setStroke(dp(1), 0x28FFFFFF)
            }
        }

    private fun dispatchKey(key: KeyboardKey) {
        when (key.action) {
            KeyAction.INPUT -> {
                val activeLayout = layout
                val output = if (shifted && activeLayout?.shiftRows.isNullOrEmpty()) {
                    key.output.uppercase(Locale.ROOT)
                } else key.output
                typeText(output)
                if (shifted) {
                    shifted = false
                    refreshKeyboard()
                }
            }
            KeyAction.SHIFT -> {
                shifted = !shifted
                refreshKeyboard()
            }
            KeyAction.BACKSPACE -> backspace()
            KeyAction.SPACE -> {
                typeText(" ")
                if (shifted) {
                    shifted = false
                    refreshKeyboard()
                }
            }
            KeyAction.ENTER -> {
                performEnter()
                if (shifted) {
                    shifted = false
                    refreshKeyboard()
                }
            }
            KeyAction.MODE_SWITCH, KeyAction.LANGUAGE_SWITCH -> {
                dismissKeyPopup()
                finishComposition()
                layoutId = if (layoutId == "myanmar_basic") "english_qwerty" else "myanmar_basic"
                symbolsMode = false
                shifted = false
                refreshKeyboard()
            }
            KeyAction.SYMBOL_SWITCH -> {
                finishComposition()
                symbolsMode = true
                shifted = false
                refreshKeyboard()
            }
            KeyAction.ALPHA_SWITCH -> {
                finishComposition()
                symbolsMode = false
                shifted = false
                refreshKeyboard()
            }
            KeyAction.EMOJI -> showEmojiPanel()
        }
    }


    /** Brief centered key preview on ordinary tap, separate from long-press choices. */
    private fun showTapPreview(key: KeyboardKey, anchor: View) {
        dismissKeyPopup()
        val decor = window?.window?.decorView ?: return
        val frame = Rect()
        decor.getWindowVisibleDisplayFrame(frame)
        val location = IntArray(2)
        val decorLocation = IntArray(2)
        anchor.getLocationOnScreen(location)
        decor.getLocationOnScreen(decorLocation)
        val width = dp(52)
        val height = dp(48)
        val x = (location[0] + anchor.width / 2 - width / 2)
            .coerceIn(frame.left, (frame.right - width).coerceAtLeast(frame.left))
        val y = (location[1] - height - dp(8))
            .coerceIn(frame.top, (frame.bottom - height).coerceAtLeast(frame.top))
        val previewText = TextView(this).apply {
            text = if (key.output.isNotEmpty()) key.output else key.label
            textSize = 23f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            elevation = dp(9).toFloat()
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0xFF64748B.toInt(), 0xFF1E293B.toInt())
            ).apply {
                cornerRadius = dp(12).toFloat()
                setStroke(dp(1), 0x66FFFFFF)
            }
        }
        val popup = PopupWindow(previewText, width, height, false).apply {
            isTouchable = false
            isOutsideTouchable = false
            elevation = dp(9).toFloat()
        }
        popupWindow = popup
        popup.setOnDismissListener { if (popupWindow === popup) popupWindow = null }
        popup.showAtLocation(
            decor, Gravity.TOP or Gravity.START,
            x - decorLocation[0], y - decorLocation[1]
        )
        anchor.postDelayed({
            if (popupWindow === popup) dismissKeyPopup()
        }, 180L)
    }

    private fun showKeyPopup(key: KeyboardKey, anchor: View) {
        dismissKeyPopup()
        val visibleFrame = Rect()
        window?.window?.decorView?.getWindowVisibleDisplayFrame(visibleFrame)
        val decor = window?.window?.decorView ?: return
        val anchorLocation = IntArray(2)
        val decorLocation = IntArray(2)
        anchor.getLocationOnScreen(anchorLocation)
        decor.getLocationOnScreen(decorLocation)

        val itemWidth = dp(44)
        val popupHeight = dp(48)
        val contentWidth = itemWidth * key.popup.size
        val availableWidth = (visibleFrame.width() - dp(12)).coerceAtLeast(itemWidth)
        val popupWidth = contentWidth.coerceAtMost(availableWidth)

        val scroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            isFillViewport = false
            setBackground(
                GradientDrawable().apply {
                    setColor(0xFF202B38.toInt())
                    cornerRadius = dp(13).toFloat()
                    setStroke(dp(1), 0x44FFFFFF)
                }
            )
        }
        val choices = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val popupItems = key.popup.map { choice ->
            TextView(this).apply {
                text = choice
                textSize = 20f
                gravity = Gravity.CENTER
                setTextColor(0xFFF8FAFC.toInt())
                isClickable = false
                isFocusable = false
                background = popupItemBackground(false)
            }.also { item ->
                choices.addView(item, LinearLayout.LayoutParams(itemWidth, popupHeight))
            }
        }
        scroll.addView(choices, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, popupHeight
        ))

        var selectedIndex = -1
        fun selectAt(rawX: Float) {
            val location = IntArray(2)
            scroll.getLocationOnScreen(location)
            val index = PopupSelectionCalculator.indexAt(
                rawX = rawX,
                scrollLeftOnScreen = location[0],
                scrollX = scroll.scrollX,
                itemWidth = itemWidth,
                itemCount = popupItems.size
            )
            if (index == selectedIndex) return
            selectedIndex = index
            popupItems.forEachIndexed { itemIndex, item ->
                item.background = popupItemBackground(itemIndex == selectedIndex)
            }
            if (index >= 0) {
                val itemLeft = index * itemWidth
                val visibleLeft = scroll.scrollX
                val visibleRight = visibleLeft + popupWidth
                if (itemLeft < visibleLeft) scroll.scrollTo(itemLeft, 0)
                else if (itemLeft + itemWidth > visibleRight) {
                    scroll.scrollTo((itemLeft + itemWidth - popupWidth).coerceAtLeast(0), 0)
                }
            }
        }
        scroll.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                android.view.MotionEvent.ACTION_DOWN,
                android.view.MotionEvent.ACTION_MOVE -> {
                    selectAt(event.rawX)
                    true
                }
                android.view.MotionEvent.ACTION_UP -> {
                    selectAt(event.rawX)
                    val choice = key.popup.getOrNull(selectedIndex)
                    dismissKeyPopup()
                    if (choice != null) {
                        typeText(choice)
                        if (shifted) {
                            shifted = false
                            refreshKeyboard()
                        }
                    }
                    true
                }
                android.view.MotionEvent.ACTION_CANCEL -> {
                    dismissKeyPopup()
                    true
                }
                else -> true
            }
        }

        val popup = PopupWindow(scroll, popupWidth, popupHeight, true).apply {
            isOutsideTouchable = true
            isTouchable = true
            elevation = dp(10).toFloat()
            setBackgroundDrawable(
                GradientDrawable().apply {
                    setColor(0xFF202B38.toInt())
                    cornerRadius = dp(13).toFloat()
                }
            )
        }
        val position = PopupPositionCalculator.calculate(
            keyX = anchorLocation[0],
            keyY = anchorLocation[1],
            keyWidth = anchor.width,
            keyHeight = anchor.height,
            popupWidth = popupWidth,
            popupHeight = popupHeight,
            visibleFrame = PopupRect(
                visibleFrame.left, visibleFrame.top, visibleFrame.right, visibleFrame.bottom
            ),
            margin = dp(7)
        )
        popup.setOnDismissListener {
            if (popupWindow === popup) popupWindow = null
        }
        popupWindow = popup
        popup.showAtLocation(
            decor,
            Gravity.TOP or Gravity.START,
            position.x - decorLocation[0],
            position.y - decorLocation[1]
        )
    }

    private fun popupItemBackground(selected: Boolean): GradientDrawable =
        GradientDrawable().apply {
            cornerRadius = dp(9).toFloat()
            setColor(if (selected) 0xFF3B82F6.toInt() else 0x00202B38)
        }

    private fun dismissKeyPopup() {
        val popup = popupWindow
        popupWindow = null
        popup?.dismiss()
    }

    private fun typeText(value: String) {
        if (value.isEmpty()) return
        val connection = currentInputConnection ?: return

        // The Myanmar composer is only for Myanmar Unicode. Feeding English
        // letters through it makes Latin input an unnecessary composing session
        // and couples English backspace/commit behavior to Myanmar normalization.
        if (layoutId != "myanmar_basic") {
            finishComposition()
            connection.commitText(value, 1)
            return
        }

        composer.type(value).forEach { event ->
            when (event) {
                is MyanmarSyllableComposer.Event.SetComposing ->
                    connection.setComposingText(event.text, 1)
                is MyanmarSyllableComposer.Event.Commit ->
                    connection.commitText(event.text, 1)
            }
        }
    }

    private fun finishComposition() {
        val connection = currentInputConnection ?: run {
            composer.reset()
            return
        }
        composer.finish().forEach { event ->
            if (event is MyanmarSyllableComposer.Event.Commit) connection.commitText(event.text, 1)
        }
    }

    private fun backspace() {
        val connection = currentInputConnection ?: return
        val updated = composer.backspace()
        if (updated != null) connection.setComposingText(updated, 1)
        else connection.deleteSurroundingTextInCodePoints(1, 0)
    }

    private fun performEnter() {
        finishComposition()
        val action = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)
            ?: EditorInfo.IME_ACTION_UNSPECIFIED
        if (action == EditorInfo.IME_ACTION_UNSPECIFIED || action == EditorInfo.IME_ACTION_NONE ||
            !sendDefaultEditorAction(true)
        ) {
            currentInputConnection?.commitText("\n", 1)
        }
    }

    private fun activeLayoutAsset(): String = when {
        symbolsMode && layoutId == "myanmar_basic" -> "myanmar_symbols"
        symbolsMode -> "english_symbols"
        else -> layoutId
    }

    private fun refreshKeyboard() {
        if (::iosKeyboardView.isInitialized) {
            iosKeyboardView.layoutSpec = loadIosLayout()
            iosKeyboardView.isShifted = shifted
        } else {
            setInputView(buildIosKeyboard())
        }
    }

    private fun showEmojiPanel() {
        dismissKeyPopup()
        finishComposition()
        val decor = window?.window?.decorView ?: return
        val frame = Rect()
        decor.getWindowVisibleDisplayFrame(frame)

        val categories = linkedMapOf(
            "All" to listOf("😀","😁","😂","🤣","😊","😍","🥰","😘","😎","😭","😡","🤔","👍","👎","👏","🙏","❤️","💔","🔥","🎉","🌹","✨","💯","🐱","🐶","🐼","🌈","☀️","🍎","🍕","☕","⚽","🎵","🚗","✈️","🏠"),
            "Smileys" to listOf("😀","😁","😂","🤣","😊","😍","🥰","😘","😎","😭","😡","🤔","😴","🥳","😇","🙄","😅","😆"),
            "Gestures" to listOf("👍","👎","👏","🙏","👌","✌️","🤝","💪","👋","🤞","🫶","🙌"),
            "Hearts" to listOf("❤️","🧡","💛","💚","💙","💜","🖤","🤍","💔","💕","💞","💘"),
            "Nature" to listOf("🌹","🌻","🌈","☀️","🌙","⭐","🔥","🌸","🍀","🌳","🐱","🐶","🐼","🦋"),
            "Food" to listOf("🍎","🍉","🍕","🍔","🍟","🍰","🍩","☕","🍵","🍜","🍓","🥭"),
            "Activities" to listOf("⚽","🏀","🎮","🎵","🎉","🎁","🎨","📚","🚗","✈️","🏠","💯")
        )
        var selectedCategory = "All"
        var query = ""
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(8), dp(8), dp(8))
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0xFF334155.toInt(), 0xFF111827.toInt())
            ).apply {
                cornerRadius = dp(16).toFloat()
                setStroke(dp(1), 0x55FFFFFF)
            }
            elevation = dp(12).toFloat()
        }
        val search = android.widget.EditText(this).apply {
            hint = "Search emoji"
            setSingleLine(true)
            textSize = 14f
            setTextColor(0xFFF8FAFC.toInt())
            setHintTextColor(0xFF94A3B8.toInt())
            setPadding(dp(10), 0, dp(10), 0)
            background = GradientDrawable().apply {
                cornerRadius = dp(9).toFloat()
                setColor(0xFF1E293B.toInt())
                setStroke(dp(1), 0x3348FFFFFF.toInt())
            }
        }
        panel.addView(search, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(38)
        ))
        val categoryScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            setPadding(0, dp(6), 0, dp(5))
        }
        val categoryRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        categoryScroll.addView(categoryRow)
        panel.addView(categoryScroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(42)
        ))
        val grid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val contentScroll = android.widget.ScrollView(this).apply {
            isFillViewport = false
            addView(grid)
        }
        panel.addView(contentScroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        fun renderGrid() {
            grid.removeAllViews()
            val sourceList = if (selectedCategory == "All") categories["All"].orEmpty()
                else categories[selectedCategory].orEmpty()
            val filtered = if (query.isBlank()) sourceList else {
                val searchIndex = mapOf(
                    "smile" to listOf("😀","😁","😊","😍","🥰","😎","😇","🥳"),
                    "laugh" to listOf("😂","🤣","😅","😆"),
                    "sad" to listOf("😭","💔"),
                    "angry" to listOf("😡"),
                    "think" to listOf("🤔","🙄"),
                    "heart" to listOf("❤️","🧡","💛","💚","💙","💜","🖤","🤍","💕","💞","💘"),
                    "love" to listOf("❤️","😍","🥰","😘","💕","💞","💘","🌹"),
                    "hand" to listOf("👍","👎","👏","🙏","👌","✌️","🤝","💪","👋","🤞","🫶","🙌"),
                    "animal" to listOf("🐱","🐶","🐼","🦋"),
                    "nature" to listOf("🌹","🌻","🌈","☀️","🌙","⭐","🌸","🍀","🌳"),
                    "food" to listOf("🍎","🍉","🍕","🍔","🍟","🍰","🍩","☕","🍵","🍜","🍓","🥭"),
                    "sport" to listOf("⚽","🏀"),
                    "music" to listOf("🎵"),
                    "fire" to listOf("🔥"),
                    "party" to listOf("🎉","🎁")
                )
                val matches = searchIndex.filterKeys {
                    it.contains(query, ignoreCase = true) || query.contains(it, ignoreCase = true)
                }.values.flatten().distinct()
                if (matches.isNotEmpty()) matches else sourceList.filter {
                    it.contains(query, ignoreCase = true)
                }
            }
            filtered.distinct().chunked(6).forEach { group ->
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                group.forEach { emoji ->
                    val item = TextView(this).apply {
                        text = emoji
                        textSize = 26f
                        gravity = Gravity.CENTER
                        setOnClickListener {
                            currentInputConnection?.commitText(emoji, 1)
                            dismissKeyPopup()
                        }
                    }
                    row.addView(item, LinearLayout.LayoutParams(0, dp(44), 1f))
                }
                grid.addView(row, LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(44)
                ))
            }
            if (filtered.isEmpty()) {
                grid.addView(TextView(this).apply {
                    text = "No emoji found"
                    gravity = Gravity.CENTER
                    setTextColor(0xFF94A3B8.toInt())
                    textSize = 13f
                }, LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(60)
                ))
            }
        }
        fun renderCategories() {
            categoryRow.removeAllViews()
            categories.keys.forEach { category ->
                val chip = TextView(this).apply {
                    text = category
                    textSize = 12f
                    gravity = Gravity.CENTER
                    setPadding(dp(10), 0, dp(10), 0)
                    setTextColor(0xFFF8FAFC.toInt())
                    background = GradientDrawable().apply {
                        cornerRadius = dp(14).toFloat()
                        setColor(if (category == selectedCategory) 0xFF2563EB.toInt() else 0xFF202B38.toInt())
                    }
                    setOnClickListener {
                        selectedCategory = category
                        renderCategories()
                        renderGrid()
                    }
                }
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, dp(30)
                )
                params.setMargins(0, 0, dp(5), 0)
                categoryRow.addView(chip, params)
            }
        }
        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                query = s?.toString().orEmpty()
                renderGrid()
            }
            override fun afterTextChanged(s: android.text.Editable?) = Unit
        })
        renderCategories()
        renderGrid()

        val popupWidth = (frame.width() - dp(20)).coerceAtMost(dp(370)).coerceAtLeast(dp(240))
        val popupHeight = (frame.height() - dp(24)).coerceAtMost(dp(330)).coerceAtLeast(dp(210))
        val popup = PopupWindow(panel, popupWidth, popupHeight, true).apply {
            isOutsideTouchable = true
            isTouchable = true
            elevation = dp(12).toFloat()
            setBackgroundDrawable(GradientDrawable().apply {
                setColor(0xFF1E293B.toInt())
                cornerRadius = dp(16).toFloat()
            })
        }
        popupWindow = popup
        popup.setOnDismissListener { if (popupWindow === popup) popupWindow = null }
        popup.showAtLocation(decor, Gravity.TOP or Gravity.CENTER_HORIZONTAL, 0, frame.top + dp(10))
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
