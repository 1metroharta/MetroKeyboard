import Foundation
import UIKit

private extension UIColor {
    convenience init(metroHex hex: String) {
        let cleaned = hex.trimmingCharacters(in: CharacterSet.alphanumerics.inverted)
        var value: UInt64 = 0
        Scanner(string: cleaned).scanHexInt64(&value)
        let r: CGFloat
        let g: CGFloat
        let b: CGFloat
        let a: CGFloat
        if cleaned.count == 6 {
            r = CGFloat((value >> 16) & 0xFF) / 255.0
            g = CGFloat((value >> 8) & 0xFF) / 255.0
            b = CGFloat(value & 0xFF) / 255.0
            a = 1.0
        } else {
            r = 0.5
            g = 0.5
            b = 0.5
            a = 1.0
        }
        self.init(red: r, green: g, blue: b, alpha: a)
    }
}

/// Metro Keyboard extension: UIKit keys, live theming, autocorrect and shared reward counters.
final class KeyboardViewController: UIInputViewController {

    private enum Layer { case letters, symbols }
    private enum ShiftMode { case off, on, caps }
    private enum KeyStyle { case character, special, space }

    private struct KeySpec {
        let title: String
        let weight: CGFloat
        let style: KeyStyle
        var active: Bool = false
        var fontSize: CGFloat = 21
        let action: () -> Void
    }

    private var layouts: [KeyboardLayout] = []
    private var themes: [MetroTheme] = []
    private var engine = AutocorrectEngine(dictionaries: [:])
    private var currentLayout: KeyboardLayout = SharedStore.fallbackLayout
    private var currentTheme: MetroTheme = SharedStore.fallbackTheme
    private var autocorrectEnabled = true

    private var layer: Layer = .letters
    private var shiftMode: ShiftMode = .off
    private var autoCapitalize = false
    private var currentWord = ""
    private var currentSuggestions: [String] = []
    private var announcement: String?

    private var suggestionButtons: [UIButton] = []
    private var hintLabel: UILabel?
    private var barContainer: UIView?
    private var rowsStack: UIStackView?
    private var rootContainer: UIView?
    private var heightConstraint: NSLayoutConstraint?

    private var keyActions: [() -> Void] = []
    private var keyBaseColors: [Int: UIColor] = [:]
    private var keyPressColor: UIColor = .white

    private let symbolRows: [String] = ["1234567890", "@#$%&*()-_", "[]{};:'\"/?"]
    private let sentenceEnders: Set<String> = [".", "!", "?", "\n"]
    private let wordJoiners: Set<Character> = ["'", "’", "-"]

    // MARK: - Lifecycle

    override func viewDidLoad() {
        super.viewDidLoad()
        layouts = SharedStore.loadLayouts()
        themes = SharedStore.loadThemes()
        engine = AutocorrectEngine(dictionaries: SharedStore.loadDictionaries())
        refreshState()
        buildInterface()
        updateHeight()
        applyTheme()
        updateSuggestionStrip()
    }

    override func viewWillAppear(_ animated: Bool) {
        super.viewWillAppear(animated)
        let previousLayout = currentLayout.id
        refreshState()
        if previousLayout != currentLayout.id {
            layer = .letters
            shiftMode = .off
            currentWord = ""
            currentSuggestions = []
        }
        updateHeight()
        applyTheme()
        updateSuggestionStrip()
    }

    private func refreshState() {
        currentLayout = SharedStore.selectedLayout(in: layouts)
        currentTheme = SharedStore.selectedTheme(in: themes)
        autocorrectEnabled = SharedStore.isAutocorrectEnabled()
    }

    // MARK: - Interface

    private func buildInterface() {
        view.backgroundColor = .clear

        let root = UIView()
        root.translatesAutoresizingMaskIntoConstraints = false
        root.layer.cornerRadius = 22
        root.layer.cornerCurve = .continuous
        root.layer.maskedCorners = [.layerMinXMinYCorner, .layerMaxXMinYCorner]
        root.clipsToBounds = true
        view.addSubview(root)
        NSLayoutConstraint.activate([
            root.leadingAnchor.constraint(equalTo: view.leadingAnchor),
            root.trailingAnchor.constraint(equalTo: view.trailingAnchor),
            root.topAnchor.constraint(equalTo: view.topAnchor),
            root.bottomAnchor.constraint(equalTo: view.bottomAnchor),
        ])
        rootContainer = root

        let bar = UIStackView()
        bar.axis = .horizontal
        bar.distribution = .fillEqually
        bar.alignment = .fill
        bar.spacing = 0
        bar.translatesAutoresizingMaskIntoConstraints = false

        let hint = UILabel()
        hint.textAlignment = .center
        hint.font = .systemFont(ofSize: 12, weight: .medium)
        hint.adjustsFontSizeToFitWidth = true
        hint.minimumScaleFactor = 0.7
        hint.lineBreakMode = .byTruncatingTail
        bar.addArrangedSubview(hint)
        hintLabel = hint

        for index in 0..<3 {
            let button = UIButton(type: .system)
            button.tag = index
            button.titleLabel?.font = .systemFont(ofSize: 19, weight: .medium)
            button.titleLabel?.lineBreakMode = .byTruncatingTail
            button.titleLabel?.adjustsFontSizeToFitWidth = true
            button.titleLabel?.minimumScaleFactor = 0.6
            button.addTarget(self, action: #selector(suggestionTapped(_:)), for: .touchUpInside)
            bar.addArrangedSubview(button)
            suggestionButtons.append(button)
        }

        let barView = UIView()
        barView.translatesAutoresizingMaskIntoConstraints = false
        barView.addSubview(bar)
        root.addSubview(barView)
        barContainer = barView

        let stack = UIStackView()
        stack.axis = .vertical
        stack.spacing = 6
        stack.distribution = .fill
        stack.translatesAutoresizingMaskIntoConstraints = false
        root.addSubview(stack)
        rowsStack = stack

        NSLayoutConstraint.activate([
            barView.leadingAnchor.constraint(equalTo: root.leadingAnchor),
            barView.trailingAnchor.constraint(equalTo: root.trailingAnchor),
            barView.topAnchor.constraint(equalTo: root.topAnchor),
            barView.heightAnchor.constraint(equalToConstant: 42),
            bar.leadingAnchor.constraint(equalTo: barView.leadingAnchor, constant: 6),
            bar.trailingAnchor.constraint(equalTo: barView.trailingAnchor, constant: -6),
            bar.topAnchor.constraint(equalTo: barView.topAnchor),
            bar.bottomAnchor.constraint(equalTo: barView.bottomAnchor),
            stack.leadingAnchor.constraint(equalTo: root.leadingAnchor, constant: 5),
            stack.trailingAnchor.constraint(equalTo: root.trailingAnchor, constant: -5),
            stack.topAnchor.constraint(equalTo: barView.bottomAnchor, constant: 6),
            stack.bottomAnchor.constraint(equalTo: root.bottomAnchor, constant: -8),
        ])

        let hc = view.heightAnchor.constraint(equalToConstant: preferredKeyboardHeight())
        hc.priority = UILayoutPriority(999)
        hc.isActive = true
        heightConstraint = hc
    }

    private func preferredKeyboardHeight() -> CGFloat {
        let keyRows = (layer == .letters ? currentLayout.rows.count : symbolRows.count) + 1
        let rows = CGFloat(keyRows)
        return 42 + 6 + rows * 50 + max(0, rows - 1) * 6 + 8
    }

    private func updateHeight() {
        heightConstraint?.constant = preferredKeyboardHeight()
    }

    private func applyTheme() {
        let theme = currentTheme
        rootContainer?.backgroundColor = UIColor(metroHex: theme.keyboardBackground)
        barContainer?.backgroundColor = UIColor(metroHex: theme.suggestionBackground)
        hintLabel?.textColor = UIColor(metroHex: theme.suggestionText).withAlphaComponent(0.65)
        for button in suggestionButtons {
            button.setTitleColor(UIColor(metroHex: theme.suggestionText), for: .normal)
        }
        renderKeys()
    }

    private func renderKeys() {
        guard let stack = rowsStack else { return }
        keyActions = []
        keyBaseColors = [:]
        keyPressColor = UIColor(metroHex: currentTheme.keyPressed)
        for arranged in stack.arrangedSubviews {
            stack.removeArrangedSubview(arranged)
            arranged.removeFromSuperview()
        }

        let layout = currentLayout
        if layer == .letters {
            let rows = layout.displayRows(uppercase: visualUppercase())
            let lastIndex = rows.count - 1
            for (index, row) in rows.enumerated() {
                var specs: [KeySpec] = []
                if index == lastIndex && layout.hasCase {
                    specs.append(
                        KeySpec(
                            title: shiftMode == .caps ? "⇪" : "⇧",
                            weight: 1.35,
                            style: .special,
                            active: shiftMode != .off || (autoCapitalize && shiftMode == .off),
                            fontSize: 20
                        ) { [weak self] in self?.onShift() }
                    )
                }
                let fontSize: CGFloat
                switch row.count {
                case 12...: fontSize = 15
                case 11: fontSize = 17
                case 10: fontSize = 19
                default: fontSize = 21
                }
                for ch in row {
                    specs.append(
                        KeySpec(title: String(ch), weight: 1, style: .character, fontSize: fontSize) { [weak self] in
                            self?.onCharacter(ch)
                        }
                    )
                }
                if index == lastIndex {
                    specs.append(
                        KeySpec(title: "⌫", weight: 1.45, style: .special, fontSize: 21) { [weak self] in
                            self?.onBackspace()
                        }
                    )
                }
                stack.addArrangedSubview(makeRow(specs))
            }
        } else {
            for row in symbolRows {
                let fontSize: CGFloat = row.count >= 11 ? 18 : 21
                let specs = row.map { ch in
                    KeySpec(title: String(ch), weight: 1, style: .character, fontSize: fontSize) { [weak self] in
                        self?.onSymbol(ch)
                    }
                }
                stack.addArrangedSubview(makeRow(specs))
            }
        }

        var controls: [KeySpec] = []
        if layer == .letters {
            controls.append(
                KeySpec(title: "?123", weight: 1.5, style: .special, fontSize: 14) { [weak self] in
                    self?.switchLayer(to: .symbols)
                }
            )
        } else {
            controls.append(
                KeySpec(title: "ABC", weight: 1.5, style: .special, fontSize: 14) { [weak self] in
                    self?.switchLayer(to: .letters)
                }
            )
        }
        controls.append(
            KeySpec(title: ",", weight: 0.9, style: .special, fontSize: 22) { [weak self] in
                self?.finishWordAndCommit(",")
            }
        )
        controls.append(
            KeySpec(title: "Пробел", weight: 4.0, style: .space, fontSize: 15) { [weak self] in
                self?.finishWordAndCommit(" ")
            }
        )
        controls.append(
            KeySpec(title: ".", weight: 0.9, style: .special, fontSize: 22) { [weak self] in
                self?.finishWordAndCommit(".")
            }
        )
        if needsInputModeSwitchKey {
            controls.append(
                KeySpec(title: "🌐", weight: 1.1, style: .special, fontSize: 18) { [weak self] in
                    self?.advanceToNextInputMode()
                }
            )
        }
        controls.append(
            KeySpec(title: "⏎", weight: 1.45, style: .special, fontSize: 22) { [weak self] in
                self?.onEnter()
            }
        )
        stack.addArrangedSubview(makeRow(controls))
    }

    private func makeRow(_ specs: [KeySpec]) -> UIView {
        let row = UIView()
        row.translatesAutoresizingMaskIntoConstraints = false
        row.heightAnchor.constraint(equalToConstant: 50).isActive = true
        var previous: UIButton?
        let spacing: CGFloat = 6
        for (index, spec) in specs.enumerated() {
            let button = makeKeyButton(spec)
            row.addSubview(button)
            button.translatesAutoresizingMaskIntoConstraints = false
            NSLayoutConstraint.activate([
                button.topAnchor.constraint(equalTo: row.topAnchor),
                button.bottomAnchor.constraint(equalTo: row.bottomAnchor),
            ])
            if let previous = previous {
                button.leadingAnchor.constraint(equalTo: previous.trailingAnchor, constant: spacing).isActive = true
                button.widthAnchor.constraint(
                    equalTo: previous.widthAnchor,
                    multiplier: spec.weight / specs[index - 1].weight
                ).isActive = true
            } else {
                button.leadingAnchor.constraint(equalTo: row.leadingAnchor).isActive = true
            }
            if index == specs.count - 1 {
                button.trailingAnchor.constraint(equalTo: row.trailingAnchor).isActive = true
            }
            previous = button
        }
        return row
    }

    private func makeKeyButton(_ spec: KeySpec) -> UIButton {
        let theme = currentTheme
        let normalColor: UIColor
        let textColor: UIColor
        switch spec.style {
        case .character:
            normalColor = UIColor(metroHex: theme.keyBackground)
            textColor = UIColor(metroHex: theme.keyText)
        case .space:
            normalColor = UIColor(metroHex: theme.keyBackground)
            textColor = UIColor(metroHex: theme.keyText).withAlphaComponent(0.82)
        case .special:
            normalColor = spec.active ? UIColor(metroHex: theme.accent) : UIColor(metroHex: theme.specialKey)
            textColor = spec.active ? UIColor(metroHex: theme.accentText) : UIColor(metroHex: theme.specialKeyText)
        }

        let button = UIButton(type: .custom)
        button.setTitle(spec.title, for: .normal)
        button.setTitleColor(textColor, for: .normal)
        button.titleLabel?.font = .systemFont(ofSize: spec.fontSize, weight: .medium)
        button.titleLabel?.adjustsFontSizeToFitWidth = true
        button.titleLabel?.minimumScaleFactor = 0.5
        button.titleLabel?.lineBreakMode = .byClipping
        button.backgroundColor = normalColor
        button.layer.cornerRadius = 10
        button.layer.cornerCurve = .continuous

        let tag = keyActions.count
        button.tag = tag
        keyActions.append(spec.action)
        keyBaseColors[tag] = normalColor
        button.addTarget(self, action: #selector(keyTouchDown(_:)), for: .touchDown)
        button.addTarget(self, action: #selector(keyTouchUp(_:)), for: [.touchUpInside, .touchUpOutside, .touchCancel, .touchDragExit])
        button.addTarget(self, action: #selector(keyTapped(_:)), for: .touchUpInside)
        return button
    }

    private func updateSuggestionStrip() {
        let showHint = currentSuggestions.isEmpty || layer != .letters
        hintLabel?.isHidden = !showHint
        if showHint {
            if let announcement = announcement {
                hintLabel?.text = announcement
            } else {
                let autocorrectStatus = autocorrectEnabled ? "автозамена" : "автозамена выкл."
                hintLabel?.text = "Metro Keyboard · \(currentLayout.native) · \(autocorrectStatus)"
            }
            for button in suggestionButtons {
                button.isHidden = true
                button.setTitle("", for: .normal)
            }
        } else {
            for (index, button) in suggestionButtons.enumerated() {
                if index < currentSuggestions.count {
                    button.isHidden = false
                    button.setTitle(currentSuggestions[index], for: .normal)
                } else {
                    button.isHidden = true
                    button.setTitle("", for: .normal)
                }
            }
        }
    }

    // MARK: - Key handlers

    @objc private func suggestionTapped(_ sender: UIButton) {
        guard sender.tag >= 0, sender.tag < currentSuggestions.count else { return }
        applySuggestion(currentSuggestions[sender.tag])
    }

    @objc private func keyTapped(_ sender: UIButton) {
        guard sender.tag >= 0, sender.tag < keyActions.count else { return }
        keyActions[sender.tag]()
    }

    @objc private func keyTouchDown(_ sender: UIButton) {
        sender.backgroundColor = keyPressColor
        UIImpactFeedbackGenerator(style: .light).impactOccurred()
    }

    @objc private func keyTouchUp(_ sender: UIButton) {
        sender.backgroundColor = keyBaseColors[sender.tag]
    }

    private func switchLayer(to newLayer: Layer) {
        announcement = nil
        layer = newLayer
        if newLayer == .letters {
            updateSuggestions()
        } else {
            currentSuggestions = []
            updateSuggestionStrip()
        }
        updateHeight()
        renderKeys()
    }

    private func visualUppercase() -> Bool {
        guard currentLayout.hasCase else { return false }
        return shiftMode == .caps || shiftMode == .on || autoCapitalize
    }

    private func onCharacter(_ ch: Character) {
        announcement = nil
        if ch.isLetter {
            onLetter(ch)
        } else {
            onNonLetter(ch)
        }
    }

    private func onLetter(_ ch: Character) {
        let upperBefore = visualUppercase()
        let output = upperBefore ? metroUppercase(ch) : ch
        textDocumentProxy.insertText(String(output))
        recordStats(chars: 1)
        currentWord.append(output)
        if shiftMode == .on { shiftMode = .off }
        autoCapitalize = false
        updateSuggestions()
        if visualUppercase() != upperBefore { renderKeys() }
    }

    private func onNonLetter(_ ch: Character) {
        if wordJoiners.contains(ch) {
            textDocumentProxy.insertText(String(ch))
            recordStats(chars: 1)
            if !currentWord.isEmpty {
                currentWord.append(ch)
                updateSuggestions()
            } else {
                updateSuggestionStrip()
            }
            if shiftMode == .on {
                shiftMode = .off
                renderKeys()
            }
            return
        }
        if ch.isNumber {
            textDocumentProxy.insertText(String(ch))
            recordStats(chars: 1)
            currentWord = ""
            currentSuggestions = []
            updateSuggestionStrip()
            return
        }
        finishWordAndCommit(String(ch))
    }

    private func onSymbol(_ ch: Character) {
        announcement = nil
        if ch.isNumber {
            textDocumentProxy.insertText(String(ch))
            recordStats(chars: 1)
            currentWord = ""
            currentSuggestions = []
            updateSuggestionStrip()
        } else {
            finishWordAndCommit(String(ch))
        }
    }

    private func onBackspace() {
        announcement = nil
        if !currentWord.isEmpty {
            currentWord.removeLast()
            textDocumentProxy.deleteBackward()
            updateSuggestions()
        } else {
            textDocumentProxy.deleteBackward()
        }
    }

    private func onShift() {
        guard currentLayout.hasCase else { return }
        autoCapitalize = false
        switch shiftMode {
        case .off: shiftMode = .on
        case .on: shiftMode = .caps
        case .caps: shiftMode = .off
        }
        renderKeys()
    }

    private func onEnter() {
        announcement = nil
        let upperBefore = visualUppercase()
        replaceCurrentWordIfNeeded()
        textDocumentProxy.insertText("\n")
        recordStats(chars: 1)
        currentSuggestions = []
        autoCapitalize = true
        updateSuggestionStrip()
        if visualUppercase() != upperBefore { renderKeys() }
    }

    /// Runs autocorrect for the half-typed word. Returns true when the word was replaced.
    @discardableResult
    private func replaceCurrentWordIfNeeded() -> Bool {
        guard !currentWord.isEmpty else { return false }
        let typed = currentWord
        currentWord = ""
        guard autocorrectEnabled, let correction = engine.bestCorrection(typed, locale: currentLayout.locale), correction != typed else {
            return false
        }
        for _ in 0..<typed.count {
            textDocumentProxy.deleteBackward()
        }
        textDocumentProxy.insertText(correction)
        recordStats(replaced: 1, accepted: 1)
        return true
    }

    /// Autocorrects the current word, then inserts the delimiter.
    private func finishWordAndCommit(_ delimiter: String) {
        announcement = nil
        let upperBefore = visualUppercase()
        replaceCurrentWordIfNeeded()
        if !delimiter.isEmpty {
            textDocumentProxy.insertText(delimiter)
            recordStats(chars: delimiter.count)
            if sentenceEnders.contains(delimiter) {
                autoCapitalize = true
            } else if delimiter == " " {
                // Keep sentence-start capitalization across leading spaces.
            } else {
                autoCapitalize = false
            }
        }
        currentSuggestions = []
        updateSuggestionStrip()
        if visualUppercase() != upperBefore { renderKeys() }
    }

    private func updateSuggestions() {
        if currentWord.isEmpty || layer != .letters {
            currentSuggestions = []
        } else {
            currentSuggestions = engine.suggestions(currentWord, locale: currentLayout.locale, limit: 3)
        }
        updateSuggestionStrip()
    }

    private func applySuggestion(_ suggestion: String) {
        let typed = currentWord
        guard !typed.isEmpty else { return }
        announcement = nil
        for _ in 0..<typed.count {
            textDocumentProxy.deleteBackward()
        }
        textDocumentProxy.insertText(suggestion)
        if suggestion != typed {
            recordStats(replaced: 1, accepted: 1)
        }
        currentWord = ""
        currentSuggestions = []
        autoCapitalize = false
        if shiftMode == .on { shiftMode = .off }
        updateSuggestionStrip()
        renderKeys()
    }

    private func recordStats(chars: Int = 0, replaced: Int = 0, accepted: Int = 0) {
        let unlocked = SharedStore.addStats(chars: chars, replaced: replaced, accepted: accepted, themes: themes)
        if !unlocked.isEmpty {
            let names = unlocked.map { "«\($0.name)»" }.joined(separator: ", ")
            announcement = "Открыта бонусная тема: \(names)!"
        }
    }
}
