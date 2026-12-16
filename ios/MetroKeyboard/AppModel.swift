import Combine
import Foundation

/// Observable app state backed by the shared App Group defaults.
final class AppModel: ObservableObject {
    let layouts: [KeyboardLayout]
    let themes: [MetroTheme]

    @Published private(set) var themeID: String
    @Published private(set) var layoutID: String
    @Published var autocorrectEnabled: Bool {
        didSet { SharedStore.setAutocorrectEnabled(autocorrectEnabled) }
    }
    @Published private(set) var stats: Stats

    init() {
        let loadedLayouts = SharedStore.loadLayouts()
        let loadedThemes = SharedStore.loadThemes()
        layouts = loadedLayouts
        themes = loadedThemes
        themeID = SharedStore.selectedThemeID(in: loadedThemes)
        layoutID = SharedStore.selectedLayoutID(in: loadedLayouts)
        autocorrectEnabled = SharedStore.isAutocorrectEnabled()
        stats = SharedStore.stats()
    }

    var theme: MetroTheme {
        themes.first { $0.id == themeID } ?? themes.first ?? SharedStore.fallbackTheme
    }

    var layout: KeyboardLayout {
        layouts.first { $0.id == layoutID } ?? layouts.first ?? SharedStore.fallbackLayout
    }

    /// Pulls fresh values written by the keyboard extension.
    func refresh() {
        let storedTheme = SharedStore.selectedThemeID(in: themes)
        if storedTheme != themeID { themeID = storedTheme }

        let storedLayout = SharedStore.selectedLayoutID(in: layouts)
        if storedLayout != layoutID { layoutID = storedLayout }

        let storedAutocorrect = SharedStore.isAutocorrectEnabled()
        if storedAutocorrect != autocorrectEnabled { autocorrectEnabled = storedAutocorrect }

        let storedStats = SharedStore.stats()
        if storedStats != stats { stats = storedStats }
    }

    @discardableResult
    func selectTheme(_ id: String) -> Bool {
        guard SharedStore.setThemeID(id, themes: themes) else { return false }
        themeID = id
        return true
    }

    func selectLayout(_ id: String) {
        guard layouts.contains(where: { $0.id == id }) else { return }
        SharedStore.setLayoutID(id)
        layoutID = id
    }
}
