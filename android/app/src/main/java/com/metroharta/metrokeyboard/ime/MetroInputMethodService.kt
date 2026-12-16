package com.metroharta.metrokeyboard.ime

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.inputmethodservice.InputMethodService
import android.text.InputType
import android.text.TextUtils
import android.util.StateSet
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.metroharta.metrokeyboard.core.AutocorrectEngine
import com.metroharta.metrokeyboard.data.AppPrefs
import com.metroharta.metrokeyboard.data.KeyboardLayout
import com.metroharta.metrokeyboard.data.Repository
import com.metroharta.metrokeyboard.data.ThemeSpec
import kotlin.math.abs

/**
 * Metro Keyboard IME.
 * All keys, the suggestion strip and autocorrect are drawn/handled here without XML layouts,
 * so the whole keyboard can be re-themed and re-laid-out at runtime.
 */
class MetroInputMethodService : InputMethodService() {

    private enum class Layer { LETTERS, SYMBOLS }
    private enum class ShiftMode { OFF, ON, CAPS }
    private enum class KeyStyle { CHARACTER, SPECIAL, SPACE }

    private lateinit var autocorrect: AutocorrectEngine
    private var layouts: List<KeyboardLayout> = emptyList()
    private var themes: List<ThemeSpec> = emptyList()
    private var currentLayout: KeyboardLayout? = null
    private var currentTheme: ThemeSpec? = null
    private var autocorrectEnabled = true

    private var layer = Layer.LETTERS
    private var shiftMode = ShiftMode.OFF
    private var autoCapitalize = false
    private val currentWord = StringBuilder()
    private var currentSuggestions: List<String> = emptyList()

    private var rootView: LinearLayout? = null
    private var keysContainer: LinearLayout? = null
    private var hintView: TextView? = null
    private var suggestionViews: List<TextView> = emptyList()

    override fun onCreate() {
        super.onCreate()
        layouts = Repository.layouts(this)
        themes = Repository.themes(this)
        autocorrect = AutocorrectEngine(Repository.dictionaries(this))
        refreshState()
    }

    private fun refreshState() {
        currentLayout = AppPrefs.getLayout(this, layouts)
        currentTheme = AppPrefs.getTheme(this, themes)
        autocorrectEnabled = AppPrefs.isAutocorrectEnabled(this)
    }

    override fun onCreateInputView(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4), 0, dp(4), dp(8))
            clipToOutline = true
        }
        rootView = root

        val suggestions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), 0, dp(10), 0)
        }
        hintView = TextView(this).apply {
            gravity = Gravity.CENTER
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
        }
        suggestions.addView(hintView)
        suggestionViews = List(3) { index ->
            TextView(this).apply {
                gravity = Gravity.CENTER
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f)
                setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
                visibility = View.GONE
                setOnClickListener {
                    it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    if (index < currentSuggestions.size) applySuggestion(currentSuggestions[index])
                }
            }.also { suggestions.addView(it) }
        }
        suggestions.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(42))
        root.addView(suggestions)

        keysContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(2), 0, 0)
        }
        root.addView(keysContainer, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        window?.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        renderKeyboard()
        updateSuggestionStrip()
        return root
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        refreshState()
        layer = Layer.LETTERS
        shiftMode = ShiftMode.OFF
        autoCapitalize = shouldAutoCapitalize(info)
        currentWord.setLength(0)
        currentSuggestions = emptyList()
        renderKeyboard()
        updateSuggestionStrip()
    }

    override fun onFinishInput() {
        super.onFinishInput()
        currentWord.setLength(0)
        currentSuggestions = emptyList()
        updateSuggestionStrip()
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int,
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        // If the user moves the cursor by tapping, a half-typed word is no longer at the cursor.
        if (currentWord.isNotEmpty() &&
            (newSelStart != newSelEnd || abs(newSelStart - oldSelStart) > currentWord.length + 1)
        ) {
            currentWord.setLength(0)
            currentSuggestions = emptyList()
            updateSuggestionStrip()
        }
    }

    private fun shouldAutoCapitalize(info: EditorInfo?): Boolean {
        val inputType = info?.inputType ?: return false
        if (inputType and InputType.TYPE_MASK_CLASS != InputType.TYPE_CLASS_TEXT) return false
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        if (variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS ||
            variation == InputType.TYPE_TEXT_VARIATION_URI
        ) return false
        return inputType and InputType.TYPE_TEXT_FLAG_CAP_SENTENCES != 0 ||
            inputType and InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS != 0 ||
            inputType and InputType.TYPE_TEXT_FLAG_CAP_WORDS != 0
    }

    // ---------------------------------------------------------------------------------------------
    // Rendering
    // ---------------------------------------------------------------------------------------------

    private fun renderKeyboard() {
        val theme = currentTheme ?: return
        val root = rootView ?: return
        val keys = keysContainer ?: return

        val radius = dp(22).toFloat()
        root.background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(color(theme.keyboardBackground), blend(color(theme.keyboardBackground), color(theme.backgroundEnd), 0.35f)),
        ).apply {
            cornerRadii = floatArrayOf(radius, radius, radius, radius, 0f, 0f, 0f, 0f)
        }

        keys.removeAllViews()
        val layout = currentLayout ?: return

        if (layer == Layer.LETTERS) {
            val rows = layout.displayRows(visualUppercase())
            val lastRowIndex = rows.lastIndex
            rows.forEachIndexed { index, row ->
                val rowView = newRow()
                if (index == lastRowIndex && layout.hasCase) {
                    rowView.addView(
                        makeKey(
                            theme = theme,
                            label = if (shiftMode == ShiftMode.CAPS) "⇪" else "⇧",
                            weight = 1.35f,
                            style = KeyStyle.SPECIAL,
                            active = shiftMode != ShiftMode.OFF || (autoCapitalize && shiftMode == ShiftMode.OFF),
                            fontSizeSp = 20f,
                        ) { onShift() }
                    )
                }
                val fontSize = when {
                    row.length >= 12 -> 15f
                    row.length == 11 -> 17f
                    row.length == 10 -> 19f
                    else -> 21f
                }
                row.forEach { ch ->
                    rowView.addView(
                        makeKey(theme, ch.toString(), 1f, KeyStyle.CHARACTER, fontSizeSp = fontSize) { onCharacter(ch) }
                    )
                }
                if (index == lastRowIndex) {
                    rowView.addView(
                        makeKey(theme, "⌫", 1.45f, KeyStyle.SPECIAL, fontSizeSp = 21f) { onBackspace() }
                    )
                }
                keys.addView(rowView)
            }
        } else {
            SYMBOL_ROWS.forEach { row ->
                val rowView = newRow()
                val fontSize = if (row.length >= 11) 18f else 21f
                row.forEach { ch ->
                    rowView.addView(
                        makeKey(theme, ch.toString(), 1f, KeyStyle.CHARACTER, fontSizeSp = fontSize) { onSymbol(ch) }
                    )
                }
                keys.addView(rowView)
            }
        }

        val controls = newRow()
        if (layer == Layer.LETTERS) {
            controls.addView(
                makeKey(theme, "?123", 1.5f, KeyStyle.SPECIAL, fontSizeSp = 14f) {
                    layer = Layer.SYMBOLS
                    currentSuggestions = emptyList()
                    renderKeyboard()
                    updateSuggestionStrip()
                }
            )
        } else {
            controls.addView(
                makeKey(theme, "ABC", 1.5f, KeyStyle.SPECIAL, fontSizeSp = 14f) {
                    layer = Layer.LETTERS
                    renderKeyboard()
                    updateSuggestions()
                }
            )
        }
        controls.addView(makeKey(theme, ",", 0.9f, KeyStyle.SPECIAL, fontSizeSp = 22f) { onDelimiterKey(',') })
        controls.addView(makeKey(theme, "Пробел", 4.4f, KeyStyle.SPACE, fontSizeSp = 15f) { onSpace() })
        controls.addView(makeKey(theme, ".", 0.9f, KeyStyle.SPECIAL, fontSizeSp = 22f) { onDelimiterKey('.') })
        controls.addView(makeKey(theme, "⏎", 1.55f, KeyStyle.SPECIAL, fontSizeSp = 22f) { onEnter() })
        keys.addView(controls)
    }

    private fun newRow(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(50)).apply {
            bottomMargin = dp(6)
        }
    }

    private fun makeKey(
        theme: ThemeSpec,
        label: String,
        weight: Float,
        style: KeyStyle,
        active: Boolean = false,
        fontSizeSp: Float = 21f,
        onClick: () -> Unit,
    ): TextView {
        val normalColor = when {
            active -> color(theme.accent)
            style == KeyStyle.CHARACTER || style == KeyStyle.SPACE -> color(theme.keyBackground)
            else -> color(theme.specialKey)
        }
        val textColor = when {
            active -> color(theme.accentText)
            style == KeyStyle.SPACE -> withAlpha(color(theme.keyText), 0.82f)
            style == KeyStyle.CHARACTER -> color(theme.keyText)
            else -> color(theme.specialKeyText)
        }
        val background = StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), rounded(color(theme.keyPressed), dp(10).toFloat()))
            addState(StateSet.WILD_CARD, rounded(normalColor, dp(10).toFloat()))
        }
        return TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            maxLines = 1
            includeFontPadding = false
            setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSizeSp)
            setTextColor(textColor)
            setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL))
            setBackgroundDrawable(background)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, weight).apply {
                setMargins(dp(3), 0, dp(3), 0)
            }
            setOnClickListener { view ->
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                onClick()
            }
        }
    }

    private fun updateSuggestionStrip() {
        val theme = currentTheme ?: return
        val showHint = currentSuggestions.isEmpty() || layer != Layer.LETTERS
        hintView?.let { hint ->
            hint.visibility = if (showHint) View.VISIBLE else View.GONE
            hint.text = buildString {
                append("Metro Keyboard · ")
                append(currentLayout?.native ?: "")
                append(if (autocorrectEnabled) " · автозамена" else " · автозамена выкл.")
            }
            hint.setTextColor(withAlpha(color(theme.suggestionText), 0.65f))
        }
        suggestionViews.forEachIndexed { index, view ->
            if (!showHint && index < currentSuggestions.size) {
                view.visibility = View.VISIBLE
                view.text = currentSuggestions[index]
                view.setTextColor(color(theme.suggestionText))
            } else {
                view.visibility = View.GONE
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Input handling
    // ---------------------------------------------------------------------------------------------

    private fun visualUppercase(): Boolean {
        val layout = currentLayout ?: return false
        if (!layout.hasCase) return false
        return shiftMode == ShiftMode.CAPS || shiftMode == ShiftMode.ON || autoCapitalize
    }

    private fun onCharacter(raw: Char) {
        if (raw.isLetter()) onLetter(raw) else onNonLetter(raw)
    }

    private fun onLetter(ch: Char) {
        val ic = currentInputConnection ?: return
        val upperBefore = visualUppercase()
        val output = if (upperBefore) ch.uppercaseChar() else ch
        ic.commitText(output.toString(), 1)
        recordStats(chars = 1)
        currentWord.append(output)
        if (shiftMode == ShiftMode.ON) shiftMode = ShiftMode.OFF
        autoCapitalize = false
        updateSuggestions()
        if (visualUppercase() != upperBefore) renderKeyboard()
    }

    private fun onNonLetter(raw: Char) {
        val ic = currentInputConnection ?: return
        if (raw == '\'' || raw == '’' || raw == '-') {
            ic.commitText(raw.toString(), 1)
            recordStats(chars = 1)
            if (currentWord.isNotEmpty()) {
                currentWord.append(raw)
                updateSuggestions()
            } else {
                updateSuggestionStrip()
            }
            if (shiftMode == ShiftMode.ON) {
                shiftMode = ShiftMode.OFF
                renderKeyboard()
            }
            return
        }
        if (raw.isDigit()) {
            ic.commitText(raw.toString(), 1)
            recordStats(chars = 1)
            currentWord.setLength(0)
            currentSuggestions = emptyList()
            updateSuggestionStrip()
            return
        }
        finishWordAndCommit(raw.toString())
    }

    private fun onSymbol(raw: Char) {
        if (raw.isDigit()) {
            currentInputConnection?.commitText(raw.toString(), 1)
            recordStats(chars = 1)
            currentWord.setLength(0)
            currentSuggestions = emptyList()
            updateSuggestionStrip()
        } else {
            finishWordAndCommit(raw.toString())
        }
    }

    private fun onDelimiterKey(raw: Char) = finishWordAndCommit(raw.toString())

    private fun onSpace() = finishWordAndCommit(" ")

    /** Runs autocorrect for the current word, replaces it if needed, then commits the delimiter. */
    private fun finishWordAndCommit(delimiter: String) {
        val ic = currentInputConnection ?: return
        val upperBefore = visualUppercase()

        if (currentWord.isNotEmpty()) {
            val typed = currentWord.toString()
            if (autocorrectEnabled) {
                val correction = autocorrect.bestCorrection(typed, currentLayout?.locale ?: "en")
                if (correction != null && correction != typed) {
                    ic.deleteSurroundingText(typed.length, 0)
                    ic.commitText(correction, 1)
                    recordStats(replaced = 1, accepted = 1)
                }
            }
            currentWord.setLength(0)
        }

        if (delimiter.isNotEmpty()) {
            ic.commitText(delimiter, 1)
            recordStats(chars = delimiter.length)
            autoCapitalize = when {
                delimiter == "." || delimiter == "!" || delimiter == "?" || delimiter == "\n" -> true
                delimiter == " " -> autoCapitalize
                else -> false
            }
        }

        currentSuggestions = emptyList()
        updateSuggestionStrip()
        if (visualUppercase() != upperBefore) renderKeyboard()
    }

    private fun onBackspace() {
        val ic = currentInputConnection ?: return
        if (currentWord.isNotEmpty()) {
            currentWord.deleteCharAt(currentWord.length - 1)
            ic.deleteSurroundingText(1, 0)
            updateSuggestions()
        } else {
            ic.deleteSurroundingText(1, 0)
        }
    }

    private fun onShift() {
        if (currentLayout?.hasCase != true) return
        autoCapitalize = false
        shiftMode = when (shiftMode) {
            ShiftMode.OFF -> ShiftMode.ON
            ShiftMode.ON -> ShiftMode.CAPS
            ShiftMode.CAPS -> ShiftMode.OFF
        }
        renderKeyboard()
    }

    private fun onEnter() {
        val ic = currentInputConnection ?: return
        val upperBefore = visualUppercase()

        if (currentWord.isNotEmpty()) {
            val typed = currentWord.toString()
            if (autocorrectEnabled) {
                val correction = autocorrect.bestCorrection(typed, currentLayout?.locale ?: "en")
                if (correction != null && correction != typed) {
                    ic.deleteSurroundingText(typed.length, 0)
                    ic.commitText(correction, 1)
                    recordStats(replaced = 1, accepted = 1)
                }
            }
            currentWord.setLength(0)
        }

        val info = currentInputEditorInfo
        val action = info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
        if (action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
            ic.performEditorAction(action)
        } else {
            ic.commitText("\n", 1)
            recordStats(chars = 1)
        }

        currentSuggestions = emptyList()
        autoCapitalize = true
        updateSuggestionStrip()
        if (visualUppercase() != upperBefore) renderKeyboard()
    }

    private fun updateSuggestions() {
        val text = currentWord.toString()
        currentSuggestions = if (text.isEmpty() || layer != Layer.LETTERS) {
            emptyList()
        } else {
            autocorrect.suggestions(text, currentLayout?.locale ?: "en", 3)
        }
        updateSuggestionStrip()
    }

    private fun applySuggestion(suggestion: String) {
        val typed = currentWord.toString()
        if (typed.isEmpty()) return
        val ic = currentInputConnection ?: return
        ic.deleteSurroundingText(typed.length, 0)
        ic.commitText(suggestion, 1)
        if (suggestion != typed) recordStats(replaced = 1, accepted = 1)
        currentWord.setLength(0)
        currentSuggestions = emptyList()
        autoCapitalize = false
        if (shiftMode == ShiftMode.ON) shiftMode = ShiftMode.OFF
        updateSuggestionStrip()
        renderKeyboard()
    }

    private fun recordStats(chars: Int = 0, replaced: Int = 0, accepted: Int = 0) {
        val unlocked = AppPrefs.addStats(this, themes, chars, replaced, accepted)
        if (unlocked.isNotEmpty()) {
            val names = unlocked.joinToString(", ") { "«${it.name}»" }
            Toast.makeText(this, "Открыта бонусная тема $names!", Toast.LENGTH_LONG).show()
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Colors / helpers
    // ---------------------------------------------------------------------------------------------

    private fun color(hex: String): Int = try {
        Color.parseColor(hex)
    } catch (_: IllegalArgumentException) {
        Color.DKGRAY
    }

    private fun rounded(fillColor: Int, radius: Float): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        setColor(fillColor)
        cornerRadius = radius
    }

    private fun withAlpha(fillColor: Int, alpha: Float): Int = Color.argb(
        (alpha.coerceIn(0f, 1f) * 255f).toInt(),
        Color.red(fillColor),
        Color.green(fillColor),
        Color.blue(fillColor),
    )

    private fun blend(from: Int, to: Int, ratio: Float): Int {
        val r = ratio.coerceIn(0f, 1f)
        return Color.rgb(
            (Color.red(from) + (Color.red(to) - Color.red(from)) * r).toInt(),
            (Color.green(from) + (Color.green(to) - Color.green(from)) * r).toInt(),
            (Color.blue(from) + (Color.blue(to) - Color.blue(from)) * r).toInt(),
        )
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    companion object {
        private val SYMBOL_ROWS = listOf(
            "1234567890",
            "@#$%&*()-_",
            "[]{};:'\"/?",
        )
    }
}
