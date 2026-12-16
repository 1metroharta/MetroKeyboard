package com.metroharta.metrokeyboard.data

import android.content.Context
import android.content.SharedPreferences

/** Single source of truth for selection, settings and reward counters (shared by IME + UI). */
object AppPrefs {
    const val PREFS_NAME = "metro_keyboard_prefs"
    const val KEY_THEME = "theme_id"
    const val KEY_LAYOUT = "layout_id"
    const val KEY_AUTOCORRECT = "autocorrect_enabled"
    const val KEY_CHARS = "chars_typed"
    const val KEY_REPLACED = "words_replaced"
    const val KEY_ACCEPTED = "autocorrect_accepted"

    const val DEFAULT_THEME_ID = "aurora"
    const val DEFAULT_LAYOUT_ID = "en_qwerty"

    private val lock = Any()

    fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun statsOf(p: SharedPreferences): Stats = Stats(
        charsTyped = p.getLong(KEY_CHARS, 0L),
        wordsReplaced = p.getLong(KEY_REPLACED, 0L),
        autocorrectAccepted = p.getLong(KEY_ACCEPTED, 0L),
    )

    fun stats(context: Context): Stats = statsOf(prefs(context))

    fun getThemeId(context: Context, themes: List<ThemeSpec>): String {
        val stored = prefs(context).getString(KEY_THEME, null)
        return if (themes.any { it.id == stored }) stored!! else DEFAULT_THEME_ID
    }

    fun getLayoutId(context: Context, layouts: List<KeyboardLayout>): String {
        val stored = prefs(context).getString(KEY_LAYOUT, null)
        return if (layouts.any { it.id == stored }) stored!! else DEFAULT_LAYOUT_ID
    }

    fun getLayout(context: Context, layouts: List<KeyboardLayout>): KeyboardLayout =
        layouts.firstOrNull { it.id == getLayoutId(context, layouts) } ?: layouts.first()

    fun getTheme(context: Context, themes: List<ThemeSpec>): ThemeSpec =
        themes.firstOrNull { it.id == getThemeId(context, themes) } ?: themes.first()

    fun isAutocorrectEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_AUTOCORRECT, true)

    fun setAutocorrectEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_AUTOCORRECT, enabled).apply()
    }

    fun setLayoutId(context: Context, layoutId: String) {
        prefs(context).edit().putString(KEY_LAYOUT, layoutId).apply()
    }

    /** Only unlocked themes can be persisted as selected. */
    fun setThemeId(context: Context, themes: List<ThemeSpec>, themeId: String): Boolean {
        val theme = themes.firstOrNull { it.id == themeId } ?: return false
        if (!Rewards.isUnlocked(theme, stats(context))) return false
        prefs(context).edit().putString(KEY_THEME, themeId).apply()
        return true
    }

    /**
     * Adds counters atomically. Returns bonus themes that became unlocked with this update,
     * so the IME can show a congratulation message.
     */
    fun addStats(
        context: Context,
        themes: List<ThemeSpec>,
        chars: Int = 0,
        replaced: Int = 0,
        accepted: Int = 0,
    ): List<ThemeSpec> {
        if (chars == 0 && replaced == 0 && accepted == 0) return emptyList()
        synchronized(lock) {
            val p = prefs(context)
            val old = statsOf(p)
            val new = old.copy(
                charsTyped = old.charsTyped + chars,
                wordsReplaced = old.wordsReplaced + replaced,
                autocorrectAccepted = old.autocorrectAccepted + accepted,
            )
            p.edit()
                .putLong(KEY_CHARS, new.charsTyped)
                .putLong(KEY_REPLACED, new.wordsReplaced)
                .putLong(KEY_ACCEPTED, new.autocorrectAccepted)
                .apply()
            return themes.filter {
                it.isBonus && !Rewards.isUnlocked(it, old) && Rewards.isUnlocked(it, new)
            }
        }
    }
}
