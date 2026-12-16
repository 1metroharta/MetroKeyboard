import Foundation
import SwiftUI

// MARK: - Colors and formatting

extension Color {
    init(hex: String) {
        let cleaned = hex.trimmingCharacters(in: CharacterSet.alphanumerics.inverted)
        var value: UInt64 = 0
        Scanner(string: cleaned).scanHexInt64(&value)
        let r: UInt64
        let g: UInt64
        let b: UInt64
        let a: UInt64
        switch cleaned.count {
        case 6:
            (r, g, b, a) = ((value >> 16) & 0xFF, (value >> 8) & 0xFF, value & 0xFF, 255)
        case 8:
            (r, g, b, a) = ((value >> 24) & 0xFF, (value >> 16) & 0xFF, (value >> 8) & 0xFF, value & 0xFF)
        default:
            (r, g, b, a) = (128, 128, 128, 255)
        }
        self.init(
            .sRGB,
            red: Double(r) / 255.0,
            green: Double(g) / 255.0,
            blue: Double(b) / 255.0,
            opacity: Double(a) / 255.0
        )
    }
}

func contentColor(_ theme: MetroTheme) -> Color {
    theme.isDark ? Color(red: 0.957, green: 0.965, blue: 1.0) : Color(red: 0.078, green: 0.086, blue: 0.169)
}

func mutedColor(_ theme: MetroTheme) -> Color {
    contentColor(theme).opacity(0.62)
}

func cardColor(_ theme: MetroTheme) -> Color {
    theme.isDark ? Color.white.opacity(0.07) : Color.white.opacity(0.74)
}

func borderColor(_ theme: MetroTheme) -> Color {
    theme.isDark ? Color.white.opacity(0.10) : Color.white.opacity(0.95)
}

func formatCount(_ value: Int) -> String {
    let formatter = NumberFormatter()
    formatter.locale = Locale(identifier: "ru_RU")
    formatter.numberStyle = .decimal
    formatter.groupingSeparator = " "
    formatter.usesGroupingSeparator = true
    return formatter.string(from: NSNumber(value: value)) ?? "\(value)"
}

extension View {
    func metroCard(_ theme: MetroTheme, radius: CGFloat = 24, selected: Bool = false) -> some View {
        self
            .background(
                RoundedRectangle(cornerRadius: radius, style: .continuous)
                    .fill(cardColor(theme))
            )
            .overlay(
                RoundedRectangle(cornerRadius: radius, style: .continuous)
                    .stroke(selected ? Color(hex: theme.accent) : borderColor(theme), lineWidth: selected ? 2 : 1)
            )
    }
}

// MARK: - Background

struct StarsView: View {
    private let stars: [(CGFloat, CGFloat)] = [
        (0.10, 0.12), (0.26, 0.07), (0.44, 0.16), (0.63, 0.05), (0.81, 0.14),
        (0.92, 0.24), (0.07, 0.32), (0.34, 0.28), (0.55, 0.36), (0.73, 0.31),
        (0.18, 0.47), (0.88, 0.45), (0.05, 0.62), (0.42, 0.58), (0.67, 0.53),
        (0.95, 0.61), (0.23, 0.74), (0.51, 0.78), (0.79, 0.72), (0.12, 0.91),
        (0.38, 0.90), (0.64, 0.93), (0.90, 0.88),
    ]

    var body: some View {
        Canvas { context, size in
            for (index, point) in stars.enumerated() {
                let radius: CGFloat = index % 4 == 0 ? 2.2 : 1.3
                let rect = CGRect(
                    x: size.width * point.0 - radius,
                    y: size.height * point.1 - radius,
                    width: radius * 2,
                    height: radius * 2
                )
                context.fill(
                    Path(ellipseIn: rect),
                    with: .color(Color.white.opacity(index % 3 == 0 ? 0.55 : 0.28))
                )
            }
        }
        .allowsHitTesting(false)
    }
}

struct ThemeBackgroundView: View {
    let theme: MetroTheme

    var body: some View {
        GeometryReader { geo in
            let w = geo.size.width
            let h = geo.size.height
            ZStack {
                LinearGradient(
                    gradient: Gradient(colors: [Color(hex: theme.backgroundStart), Color(hex: theme.backgroundEnd)]),
                    startPoint: .topLeading,
                    endPoint: .bottomTrailing
                )

                Circle()
                    .fill(
                        RadialGradient(
                            gradient: Gradient(colors: [
                                Color(hex: theme.backgroundAccent).opacity(theme.isDark ? 0.38 : 0.24),
                                Color(hex: theme.backgroundAccent).opacity(0),
                            ]),
                            center: .center,
                            startRadius: 0,
                            endRadius: w * 0.46
                        )
                    )
                    .frame(width: w * 0.92, height: w * 0.92)
                    .position(x: w * 0.08, y: h * 0.08)

                Circle()
                    .fill(
                        RadialGradient(
                            gradient: Gradient(colors: [
                                Color(hex: theme.accent).opacity(theme.isDark ? 0.20 : 0.16),
                                Color(hex: theme.accent).opacity(0),
                            ]),
                            center: .center,
                            startRadius: 0,
                            endRadius: w * 0.36
                        )
                    )
                    .frame(width: w * 0.72, height: w * 0.72)
                    .position(x: w * 0.98, y: h * 0.30)

                Circle()
                    .fill(
                        RadialGradient(
                            gradient: Gradient(colors: [
                                Color(hex: theme.backgroundAccent).opacity(theme.isDark ? 0.18 : 0.10),
                                Color(hex: theme.backgroundAccent).opacity(0),
                            ]),
                            center: .center,
                            startRadius: 0,
                            endRadius: w * 0.40
                        )
                    )
                    .frame(width: w * 0.80, height: w * 0.80)
                    .position(x: w * 0.10, y: h * 0.86)

                Circle()
                    .stroke(Color(hex: theme.backgroundAccent).opacity(theme.isDark ? 0.20 : 0.24), lineWidth: 1.5)
                    .frame(width: w * 0.66, height: w * 0.66)
                    .position(x: w * 0.94, y: h * 0.10)

                Circle()
                    .stroke(Color(hex: theme.accent).opacity(theme.isDark ? 0.14 : 0.20), lineWidth: 1)
                    .frame(width: w * 0.44, height: w * 0.44)
                    .position(x: w * 0.94, y: h * 0.10)

                if theme.ornament == "stars" || theme.ornament == "galaxy" {
                    StarsView()
                }
            }
            .frame(width: w, height: h)
        }
        .ignoresSafeArea()
    }
}

// MARK: - Basic components

struct ScreenHeaderView: View {
    let overline: String
    let title: String
    let subtitle: String
    let theme: MetroTheme

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(overline)
                .font(.system(size: 11, weight: .bold))
                .tracking(2)
                .foregroundColor(Color(hex: theme.accent))
            Text(title)
                .font(.system(size: 28, weight: .heavy))
                .foregroundColor(contentColor(theme))
                .fixedSize(horizontal: false, vertical: true)
            Text(subtitle)
                .font(.system(size: 14))
                .foregroundColor(mutedColor(theme))
                .fixedSize(horizontal: false, vertical: true)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

struct PillView: View {
    let text: String
    let background: Color
    let foreground: Color

    var body: some View {
        Text(text)
            .font(.system(size: 11, weight: .semibold))
            .foregroundColor(foreground)
            .lineLimit(1)
            .padding(.horizontal, 10)
            .padding(.vertical, 5)
            .background(Capsule().fill(background))
    }
}

struct AccentButton: View {
    let title: String
    let theme: MetroTheme
    var fillsWidth: Bool = true
    var minHeight: CGFloat = 46
    var isEnabled: Bool = true
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Text(title)
                .font(.system(size: 14, weight: .semibold))
                .lineLimit(1)
                .minimumScaleFactor(0.75)
                .foregroundColor(isEnabled ? Color(hex: theme.accentText) : mutedColor(theme))
                .padding(.horizontal, 14)
                .frame(maxWidth: fillsWidth ? .infinity : nil, minHeight: minHeight)
                .background(
                    RoundedRectangle(cornerRadius: min(minHeight / 2, 15), style: .continuous)
                        .fill(isEnabled ? Color(hex: theme.accent) : mutedColor(theme).opacity(0.16))
                )
        }
        .buttonStyle(.plain)
        .disabled(!isEnabled)
    }
}

struct GhostButton: View {
    let title: String
    let theme: MetroTheme
    var fillsWidth: Bool = true
    var minHeight: CGFloat = 46
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Text(title)
                .font(.system(size: 14, weight: .semibold))
                .lineLimit(1)
                .minimumScaleFactor(0.75)
                .foregroundColor(contentColor(theme))
                .padding(.horizontal, 14)
                .frame(maxWidth: fillsWidth ? .infinity : nil, minHeight: minHeight)
                .background(
                    RoundedRectangle(cornerRadius: 15, style: .continuous)
                        .fill(cardColor(theme))
                )
                .overlay(
                    RoundedRectangle(cornerRadius: 15, style: .continuous)
                        .stroke(borderColor(theme), lineWidth: 1)
                )
        }
        .buttonStyle(.plain)
    }
}

struct ProgressBarView: View {
    let progress: Double
    let theme: MetroTheme
    var height: CGFloat = 6

    var body: some View {
        GeometryReader { geo in
            ZStack(alignment: .leading) {
                Capsule().fill(contentColor(theme).opacity(0.12))
                Capsule()
                    .fill(Color(hex: theme.accent))
                    .frame(width: geo.size.width * CGFloat(min(max(progress, 0), 1)))
            }
        }
        .frame(height: height)
    }
}

// MARK: - Keyboard preview

struct KeyboardPreviewView: View {
    let theme: MetroTheme
    let layout: KeyboardLayout?
    var maxRows: Int = 4

    var body: some View {
        let rows = previewRows
        GeometryReader { geo in
            let spacing: CGFloat = 4
            let padding: CGFloat = 7
            let count = max(rows.count, 1)
            let rowHeight = max(6, (geo.size.height - padding * 2 - spacing * CGFloat(count - 1)) / CGFloat(count))
            VStack(spacing: spacing) {
                ForEach(Array(rows.enumerated()), id: \.offset) { rowEntry in
                    HStack(spacing: 3) {
                        ForEach(Array(rowEntry.element.enumerated()), id: \.offset) { charEntry in
                            Text(String(metroUppercase(charEntry.element)))
                                .font(.system(size: rows.count >= 4 ? 9 : 10, weight: .semibold))
                                .foregroundColor(Color(hex: theme.keyText))
                                .lineLimit(1)
                                .minimumScaleFactor(0.5)
                                .frame(maxWidth: .infinity, maxHeight: .infinity)
                                .background(
                                    RoundedRectangle(cornerRadius: 6, style: .continuous)
                                        .fill(Color(hex: theme.keyBackground))
                                )
                        }
                        if rowEntry.element.count < 10 {
                            ForEach(0..<(10 - rowEntry.element.count), id: \.self) { _ in
                                Color.clear.frame(maxWidth: .infinity, maxHeight: .infinity)
                            }
                        }
                    }
                    .frame(height: rowHeight)
                }
            }
            .padding(padding)
        }
        .background(
            RoundedRectangle(cornerRadius: 18, style: .continuous)
                .fill(Color(hex: theme.keyboardBackground))
        )
    }

    private var previewRows: [[Character]] {
        let source = layout?.rows ?? ["qwertyuiop", "asdfghjkl", "zxcvbnm"]
        return source.prefix(maxRows).map { Array($0.prefix(10)) }
    }
}

struct KeycapStripView: View {
    let sample: String
    let theme: MetroTheme
    var maxKeys: Int = 7

    var body: some View {
        let characters = Array(Array(sample).prefix(maxKeys))
        HStack(spacing: 3) {
            ForEach(Array(characters.enumerated()), id: \.offset) { entry in
                Text(String(metroUppercase(entry.element)))
                    .font(.system(size: 11, weight: .semibold))
                    .foregroundColor(Color(hex: theme.keyText))
                    .lineLimit(1)
                    .minimumScaleFactor(0.5)
                    .frame(width: 22, height: 26)
                    .background(
                        RoundedRectangle(cornerRadius: 7, style: .continuous)
                            .fill(Color(hex: theme.keyBackground))
                    )
            }
        }
    }
}

// MARK: - Reward progress

struct RequirementProgressView: View {
    let item: MetroTheme
    let stats: Stats
    let theme: MetroTheme

    var body: some View {
        VStack(spacing: 8) {
            RequirementLineView(
                label: "Символы",
                value: "\(formatCount(min(stats.charsTyped, item.requiredChars))) / \(formatCount(item.requiredChars))",
                progress: Rewards.charsProgress(item, stats: stats),
                theme: theme
            )
            RequirementLineView(
                label: "Замены слов",
                value: "\(formatCount(min(stats.wordsReplaced, item.requiredReplacements))) / \(formatCount(item.requiredReplacements))",
                progress: Rewards.replacementsProgress(item, stats: stats),
                theme: theme
            )
        }
    }
}

struct RequirementLineView: View {
    let label: String
    let value: String
    let progress: Double
    let theme: MetroTheme

    var body: some View {
        VStack(spacing: 5) {
            HStack {
                Text(label)
                    .font(.system(size: 12, weight: .medium))
                    .foregroundColor(mutedColor(theme))
                Spacer()
                Text(value)
                    .font(.system(size: 12, weight: .semibold))
                    .foregroundColor(contentColor(theme))
            }
            ProgressBarView(progress: progress, theme: theme)
        }
    }
}
