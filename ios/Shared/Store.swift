import Foundation

enum SharedStore {
    static let appGroupID = "group.com.metroharta.metrokeyboard"

    /// App Group defaults are shared by the app and the keyboard extension.
    /// The standard fallback keeps SwiftUI previews and unsigned simulator builds working.
    static let defaults: UserDefaults = UserDefaults(suiteName: appGroupID) ?? .standard

    enum Key {
        static let theme = "theme_id"
        static let layout = "layout_id"
        static let autocorrect = "autocorrect_enabled"
        static let chars = "chars_typed"
        static let replaced = "words_replaced"
        static let accepted = "autocorrect_accepted"
    }

    static let defaultThemeID = "aurora"
    static let defaultLayoutID = "en_qwerty"
    static let defaultAutocorrect = true

    // MARK: - Bundled data

    private static func load<T: Decodable>(_ type: T.Type, from file: String) -> T? {
        guard let url = Bundle.main.url(forResource: file, withExtension: "json"),
              let data = try? Data(contentsOf: url) else { return nil }
        return try? JSONDecoder().decode(T.self, from: data)
    }

    static let fallbackTheme = MetroTheme(
        id: "aurora", name: "Aurora", description: "Полярное сияние: глубокий синий и бирюза",
        isBonus: false, requiredChars: 0, requiredReplacements: 0, isDark: true, ornament: "aurora",
        backgroundStart: "#0B1026", backgroundEnd: "#12304A", backgroundAccent: "#6D5DFB",
        keyboardBackground: "#0E1730", keyBackground: "#1E2B4D", keyPressed: "#5BE7E0", keyText: "#F4F7FF",
        accent: "#5BE7E0", accentText: "#04222A", specialKey: "#16213D", specialKeyText: "#A9BCEB",
        suggestionBackground: "#152342", suggestionText: "#D7E4FF"
    )

    static let fallbackLayout = KeyboardLayout(
        id: "en_qwerty", name: "English QWERTY", native: "English", language: "Английский",
        group: "Латиница", locale: "en", autocorrect: true,
        rows: ["qwertyuiop", "asdfghjkl", "zxcvbnm"]
    )

    static func loadLayouts() -> [KeyboardLayout] {
        let value = load([KeyboardLayout].self, from: "layouts")
        return (value?.isEmpty == false) ? value! : [fallbackLayout]
    }

    static func loadThemes() -> [MetroTheme] {
        let value = load([MetroTheme].self, from: "themes")
        return (value?.isEmpty == false) ? value! : [fallbackTheme]
    }

    static func loadDictionaries() -> [String: DictionaryData] {
        let value = load([String: DictionaryData].self, from: "dictionaries")
        return value ?? [:]
    }

    // MARK: - Selection

    static func selectedThemeID(in themes: [MetroTheme]) -> String {
        let stored = defaults.string(forKey: Key.theme)
        if let stored, themes.contains(where: { $0.id == stored }) { return stored }
        return defaultThemeID
    }

    static func selectedLayoutID(in layouts: [KeyboardLayout]) -> String {
        let stored = defaults.string(forKey: Key.layout)
        if let stored, layouts.contains(where: { $0.id == stored }) { return stored }
        return defaultLayoutID
    }

    static func selectedLayout(in layouts: [KeyboardLayout]) -> KeyboardLayout {
        let id = selectedLayoutID(in: layouts)
        return layouts.first { $0.id == id } ?? layouts.first ?? fallbackLayout
    }

    static func selectedTheme(in themes: [MetroTheme]) -> MetroTheme {
        let id = selectedThemeID(in: themes)
        return themes.first { $0.id == id } ?? themes.first ?? fallbackTheme
    }

    static func isAutocorrectEnabled() -> Bool {
        if defaults.object(forKey: Key.autocorrect) == nil { return defaultAutocorrect }
        return defaults.bool(forKey: Key.autocorrect)
    }

    static func setAutocorrectEnabled(_ enabled: Bool) {
        defaults.set(enabled, forKey: Key.autocorrect)
        defaults.synchronize()
    }

    static func setLayoutID(_ id: String) {
        defaults.set(id, forKey: Key.layout)
        defaults.synchronize()
    }

    /// Only unlocked themes can be persisted as selected.
    @discardableResult
    static func setThemeID(_ id: String, themes: [MetroTheme]) -> Bool {
        guard let theme = themes.first(where: { $0.id == id }) else { return false }
        guard Rewards.isUnlocked(theme, stats: stats()) else { return false }
        defaults.set(id, forKey: Key.theme)
        defaults.synchronize()
        return true
    }

    // MARK: - Counters

    static func stats() -> Stats {
        defaults.synchronize()
        return Stats(
            charsTyped: defaults.integer(forKey: Key.chars),
            wordsReplaced: defaults.integer(forKey: Key.replaced),
            autocorrectAccepted: defaults.integer(forKey: Key.accepted)
        )
    }

    /// Adds counters and returns bonus themes that became unlocked with this update.
    @discardableResult
    static func addStats(chars: Int = 0, replaced: Int = 0, accepted: Int = 0, themes: [MetroTheme]) -> [MetroTheme] {
        if chars == 0 && replaced == 0 && accepted == 0 { return [] }
        objc_sync_enter(self)
        defer { objc_sync_exit(self) }
        let old = stats()
        let new = Stats(
            charsTyped: old.charsTyped + chars,
            wordsReplaced: old.wordsReplaced + replaced,
            autocorrectAccepted: old.autocorrectAccepted + accepted
        )
        defaults.set(new.charsTyped, forKey: Key.chars)
        defaults.set(new.wordsReplaced, forKey: Key.replaced)
        defaults.set(new.autocorrectAccepted, forKey: Key.accepted)
        defaults.synchronize()
        return themes.filter { theme in
            theme.isBonus && !Rewards.isUnlocked(theme, stats: old) && Rewards.isUnlocked(theme, stats: new)
        }
    }
}
