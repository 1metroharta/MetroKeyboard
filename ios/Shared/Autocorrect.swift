import Foundation

/// Offline autocorrect and word-completion engine. Mirrors the Android implementation.
final class AutocorrectEngine {
    private let dictionaries: [String: DictionaryData]
    private var wordSets: [String: Set<String>] = [:]

    init(dictionaries: [String: DictionaryData]) {
        self.dictionaries = dictionaries
        for (locale, data) in dictionaries {
            wordSets[locale] = Set(data.words.map { $0.lowercased() })
        }
    }

    private func dictionary(for locale: String) -> DictionaryData? {
        let key = String(locale.prefix(2)).lowercased()
        return dictionaries[key] ?? dictionaries["en"]
    }

    /// Best correction used when the user presses space or punctuation. Nil means "leave as typed".
    func bestCorrection(_ input: String, locale: String) -> String? {
        guard !input.isEmpty, let dict = dictionary(for: locale) else { return nil }
        let lower = input.lowercased()

        if let direct = dict.corrections[lower] {
            return matchCase(original: input, replacement: direct)
        }
        if let set = wordSets[String(locale.prefix(2)).lowercased()] ?? wordSets["en"], set.contains(lower) {
            return nil
        }
        guard lower.count >= 3, lower.allSatisfy({ $0.isLetter }) else { return nil }

        for word in dict.words {
            if abs(word.count - lower.count) > 1 { continue }
            if distance(lower, word, max: 1) <= 1 {
                return matchCase(original: input, replacement: word)
            }
        }
        return nil
    }

    /// Up to `limit` suggestions for the strip: fixes for typos or completions for prefixes.
    func suggestions(_ input: String, locale: String, limit: Int = 3) -> [String] {
        guard !input.isEmpty, let dict = dictionary(for: locale) else { return [] }
        let lower = input.lowercased()
        var result: [String] = []

        func appendUnique(_ value: String) {
            if !result.contains(value) && result.count < limit {
                result.append(value)
            }
        }

        if let direct = dict.corrections[lower] {
            appendUnique(matchCase(original: input, replacement: direct))
        }

        let set = wordSets[String(locale.prefix(2)).lowercased()] ?? wordSets["en"] ?? []
        if set.contains(lower) {
            for word in dict.words where word != lower && word.hasPrefix(lower) {
                appendUnique(matchCase(original: input, replacement: word))
                if result.count >= limit { break }
            }
            return result
        }

        struct Candidate {
            let distance: Int
            let index: Int
        }
        var candidates: [Candidate] = []
        for (index, word) in dict.words.enumerated() {
            if abs(word.count - lower.count) > 2 { continue }
            let d = distance(lower, word, max: 2)
            // Distance-2 suggestions are useful only when the first letter is already right.
            if d <= 1 || (d == 2 && word.first == lower.first) {
                candidates.append(Candidate(distance: d, index: index))
            }
        }
        candidates.sort { a, b in
            a.distance != b.distance ? a.distance < b.distance : a.index < b.index
        }
        for candidate in candidates {
            appendUnique(matchCase(original: input, replacement: dict.words[candidate.index]))
            if result.count >= limit { break }
        }
        return result
    }

    private func matchCase(original: String, replacement: String) -> String {
        if original.count > 1 && original == original.uppercased() && original != original.lowercased() {
            return replacement.uppercased()
        }
        if let first = original.first, first.isUppercase {
            return replacement.prefix(1).uppercased() + replacement.dropFirst()
        }
        return replacement
    }

    /// Optimal string alignment distance, capped at `max`.
    private func distance(_ a: String, _ b: String, max maxDistance: Int) -> Int {
        let aChars = Array(a)
        let bChars = Array(b)
        let m = aChars.count
        let n = bChars.count
        if abs(m - n) > maxDistance { return maxDistance + 1 }
        var d = Array(repeating: Array(repeating: 0, count: n + 1), count: m + 1)
        for i in 0...m { d[i][0] = i }
        for j in 0...n { d[0][j] = j }
        if m == 0 { return n }
        if n == 0 { return m }
        for i in 1...m {
            for j in 1...n {
                let cost = aChars[i - 1] == bChars[j - 1] ? 0 : 1
                var value = min(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + cost)
                if i > 1 && j > 1 && aChars[i - 1] == bChars[j - 2] && aChars[i - 2] == bChars[j - 1] {
                    value = min(value, d[i - 2][j - 2] + 1)
                }
                d[i][j] = value
            }
        }
        return d[m][n]
    }
}
