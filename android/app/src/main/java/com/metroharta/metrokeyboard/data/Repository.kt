package com.metroharta.metrokeyboard.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Loads bundled JSON once per process. */
object Repository {
    @Volatile private var layoutsCache: List<KeyboardLayout>? = null
    @Volatile private var themesCache: List<ThemeSpec>? = null
    @Volatile private var dictionariesCache: Map<String, DictionaryData>? = null

    fun layouts(context: Context): List<KeyboardLayout> {
        layoutsCache?.let { return it }
        return synchronized(this) {
            layoutsCache ?: parseLayouts(readAsset(context, "layouts.json")).also { layoutsCache = it }
        }
    }

    fun themes(context: Context): List<ThemeSpec> {
        themesCache?.let { return it }
        return synchronized(this) {
            themesCache ?: parseThemes(readAsset(context, "themes.json")).also { themesCache = it }
        }
    }

    fun dictionaries(context: Context): Map<String, DictionaryData> {
        dictionariesCache?.let { return it }
        return synchronized(this) {
            dictionariesCache ?: parseDictionaries(readAsset(context, "dictionaries.json")).also { dictionariesCache = it }
        }
    }

    private fun readAsset(context: Context, name: String): String =
        context.applicationContext.assets.open(name).bufferedReader(Charsets.UTF_8).use { it.readText() }

    private fun parseLayouts(raw: String): List<KeyboardLayout> {
        val array = JSONArray(raw)
        val result = ArrayList<KeyboardLayout>(array.length())
        for (i in 0 until array.length()) {
            val o = array.getJSONObject(i)
            val rowsArray = o.getJSONArray("rows")
            val rows = ArrayList<String>(rowsArray.length())
            for (r in 0 until rowsArray.length()) rows.add(rowsArray.getString(r))
            result.add(
                KeyboardLayout(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    native = o.getString("native"),
                    language = o.getString("language"),
                    group = o.getString("group"),
                    locale = o.getString("locale"),
                    autocorrect = o.optBoolean("autocorrect", false),
                    rows = rows,
                )
            )
        }
        return result
    }

    private fun parseThemes(raw: String): List<ThemeSpec> {
        val array = JSONArray(raw)
        val result = ArrayList<ThemeSpec>(array.length())
        for (i in 0 until array.length()) {
            val o = array.getJSONObject(i)
            result.add(
                ThemeSpec(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    description = o.getString("description"),
                    isBonus = o.getBoolean("isBonus"),
                    requiredChars = o.optInt("requiredChars", 0),
                    requiredReplacements = o.optInt("requiredReplacements", 0),
                    isDark = o.getBoolean("isDark"),
                    ornament = o.optString("ornament", "none"),
                    backgroundStart = o.getString("backgroundStart"),
                    backgroundEnd = o.getString("backgroundEnd"),
                    backgroundAccent = o.getString("backgroundAccent"),
                    keyboardBackground = o.getString("keyboardBackground"),
                    keyBackground = o.getString("keyBackground"),
                    keyPressed = o.getString("keyPressed"),
                    keyText = o.getString("keyText"),
                    accent = o.getString("accent"),
                    accentText = o.getString("accentText"),
                    specialKey = o.getString("specialKey"),
                    specialKeyText = o.getString("specialKeyText"),
                    suggestionBackground = o.getString("suggestionBackground"),
                    suggestionText = o.getString("suggestionText"),
                )
            )
        }
        return result
    }

    private fun parseDictionaries(raw: String): Map<String, DictionaryData> {
        val root = JSONObject(raw)
        val result = HashMap<String, DictionaryData>()
        val keys = root.keys()
        while (keys.hasNext()) {
            val locale = keys.next()
            val o = root.getJSONObject(locale)
            val wordsArray = o.getJSONArray("words")
            val words = ArrayList<String>(wordsArray.length())
            for (i in 0 until wordsArray.length()) words.add(wordsArray.getString(i).lowercase())
            val correctionsObj = o.optJSONObject("corrections") ?: JSONObject()
            val corrections = HashMap<String, String>()
            val correctionKeys = correctionsObj.keys()
            while (correctionKeys.hasNext()) {
                val key = correctionKeys.next()
                corrections[key.lowercase()] = correctionsObj.getString(key)
            }
            result[locale] = DictionaryData(words = words, corrections = corrections)
        }
        return result
    }
}
