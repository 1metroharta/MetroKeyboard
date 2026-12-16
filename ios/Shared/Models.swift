import Foundation

/// Single-character uppercase that never expands one key into two characters (e.g. ß stays ß).
func metroUppercase(_ character: Character) -> Character {
    let upper = String(character).uppercased()
    return upper.count == 1 ? (upper.first ?? character) : character
}

struct KeyboardLayout: Codable, Identifiable, Hashable {
    let id: String
    let name: String
    let native: String
    let language: String
    let group: String
    let locale: String
    let autocorrect: Bool
    let rows: [String]

    var hasCase: Bool {
        rows.contains { row in
            row.contains { ch in ch.isLetter && metroUppercase(ch) != ch }
        }
    }

    var sample: String { rows.count > 1 ? rows[1] : (rows.first ?? "") }

    func displayRows(uppercase: Bool) -> [[Character]] {
        rows.map { row in
            row.map { uppercase ? metroUppercase($0) : $0 }
        }
    }
}

struct MetroTheme: Codable, Identifiable, Hashable {
    let id: String
    let name: String
    let description: String
    let isBonus: Bool
    let requiredChars: Int
    let requiredReplacements: Int
    let isDark: Bool
    let ornament: String
    let backgroundStart: String
    let backgroundEnd: String
    let backgroundAccent: String
    let keyboardBackground: String
    let keyBackground: String
    let keyPressed: String
    let keyText: String
    let accent: String
    let accentText: String
    let specialKey: String
    let specialKeyText: String
    let suggestionBackground: String
    let suggestionText: String
}

struct Stats: Codable, Equatable {
    var charsTyped: Int = 0
    var wordsReplaced: Int = 0
    var autocorrectAccepted: Int = 0
}

struct DictionaryData: Codable {
    let words: [String]
    let corrections: [String: String]
}
