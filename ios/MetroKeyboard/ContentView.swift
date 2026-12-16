import SwiftUI
import UIKit

enum AppTab: String, CaseIterable, Identifiable {
    case home
    case themes
    case layouts
    case rewards

    var id: String { rawValue }

    var title: String {
        switch self {
        case .home: return "Главная"
        case .themes: return "Темы"
        case .layouts: return "Раскладки"
        case .rewards: return "Награды"
        }
    }

    var icon: String {
        switch self {
        case .home: return "house.fill"
        case .themes: return "heart.fill"
        case .layouts: return "list.bullet"
        case .rewards: return "star.fill"
        }
    }
}

private func openAppSettings() {
    if let url = URL(string: UIApplication.openSettingsURLString) {
        UIApplication.shared.open(url)
    }
}

struct ContentView: View {
    @EnvironmentObject private var model: AppModel
    @State private var tab: AppTab = .home
    private let refreshTimer = Timer.publish(every: 1.2, on: .main, in: .common).autoconnect()

    var body: some View {
        ZStack {
            ThemeBackgroundView(theme: model.theme)

            VStack(spacing: 0) {
                Group {
                    switch tab {
                    case .home:
                        HomeView(tab: $tab)
                    case .themes:
                        ThemesView()
                    case .layouts:
                        LayoutsView()
                    case .rewards:
                        RewardsView(tab: $tab)
                    }
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)

                BottomBarView(tab: $tab, theme: model.theme)
            }
        }
        .preferredColorScheme(model.theme.isDark ? .dark : .light)
        .onAppear { model.refresh() }
        .onReceive(refreshTimer) { _ in model.refresh() }
        .onReceive(NotificationCenter.default.publisher(for: UIApplication.willEnterForegroundNotification)) { _ in
            model.refresh()
        }
    }
}

struct BottomBarView: View {
    @Binding var tab: AppTab
    let theme: MetroTheme

    var body: some View {
        HStack(spacing: 4) {
            ForEach(AppTab.allCases) { item in
                let active = item == tab
                Button {
                    tab = item
                } label: {
                    VStack(spacing: 3) {
                        Image(systemName: item.icon)
                            .font(.system(size: 18, weight: .semibold))
                        Text(item.title)
                            .font(.system(size: 11, weight: active ? .semibold : .medium))
                            .lineLimit(1)
                            .minimumScaleFactor(0.75)
                    }
                    .foregroundColor(active ? Color(hex: theme.accentText) : mutedColor(theme))
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 8)
                    .background(
                        RoundedRectangle(cornerRadius: 20, style: .continuous)
                            .fill(active ? Color(hex: theme.accent) : Color.clear)
                    )
                }
                .buttonStyle(.plain)
            }
        }
        .padding(6)
        .background(
            RoundedRectangle(cornerRadius: 26, style: .continuous)
                .fill((theme.isDark ? Color(red: 0.067, green: 0.078, blue: 0.165) : Color.white).opacity(0.94))
        )
        .overlay(
            RoundedRectangle(cornerRadius: 26, style: .continuous)
                .stroke(theme.isDark ? Color.white.opacity(0.10) : Color.white, lineWidth: 1)
        )
        .padding(.horizontal, 14)
        .padding(.vertical, 6)
    }
}

// MARK: - Home

struct HomeView: View {
    @EnvironmentObject private var model: AppModel
    @Binding var tab: AppTab

    var body: some View {
        let theme = model.theme
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                ScreenHeaderView(
                    overline: "METRO KEYBOARD",
                    title: "Клавиатура,\nкоторая работает на тебя",
                    subtitle: "80 раскладок, 12 тем и бонусы за каждый набранный символ.",
                    theme: theme
                )
                HeroCardView(tab: $tab)
                IOSSetupCardView()
                AutocorrectToggleView()
                TestFieldView()
                StatsRowView()
            }
            .padding(.horizontal, 18)
            .padding(.top, 10)
            .padding(.bottom, 24)
        }
        .scrollDismissesKeyboard(.interactively)
    }
}

struct HeroCardView: View {
    @EnvironmentObject private var model: AppModel
    @Binding var tab: AppTab

    var body: some View {
        let theme = model.theme
        VStack(alignment: .leading, spacing: 12) {
            HStack(alignment: .center) {
                VStack(alignment: .leading, spacing: 4) {
                    Text("ТЕКУЩАЯ ТЕМА")
                        .font(.system(size: 11, weight: .bold))
                        .tracking(1.6)
                        .foregroundColor(Color(hex: theme.accent))
                    Text(theme.name)
                        .font(.system(size: 24, weight: .heavy))
                        .foregroundColor(contentColor(theme))
                        .lineLimit(1)
                        .minimumScaleFactor(0.7)
                }
                Spacer(minLength: 8)
                PillView(
                    text: theme.isBonus ? "Бонусная" : "Бесплатная",
                    background: Color(hex: theme.accent).opacity(0.18),
                    foreground: Color(hex: theme.accent)
                )
            }

            KeyboardPreviewView(theme: theme, layout: model.layout)
                .frame(height: 122)

            Text("\(model.layout.name)  ·  \(model.layout.language)")
                .font(.system(size: 13, weight: .medium))
                .foregroundColor(mutedColor(theme))
                .lineLimit(1)

            HStack(spacing: 10) {
                AccentButton(title: "Выбрать тему", theme: theme) { tab = .themes }
                GhostButton(title: "Раскладки", theme: theme) { tab = .layouts }
            }
        }
        .padding(16)
        .metroCard(theme, radius: 28)
    }
}

struct IOSSetupCardView: View {
    @EnvironmentObject private var model: AppModel

    var body: some View {
        let theme = model.theme
        VStack(alignment: .leading, spacing: 12) {
            Text("Клавиатура в системе")
                .font(.system(size: 18, weight: .bold))
                .foregroundColor(contentColor(theme))
            Text("Apple не даёт приложению включить клавиатуру за вас. Настройте её один раз вручную.")
                .font(.system(size: 13))
                .foregroundColor(mutedColor(theme))
                .fixedSize(horizontal: false, vertical: true)

            StepNoteView(
                number: "1",
                title: "Добавьте клавиатуру",
                text: "Настройки → Основные → Клавиатура → Клавиатуры → Новые клавиатуры → Metro Keyboard.",
                theme: theme
            )
            StepNoteView(
                number: "2",
                title: "Выберите её в поле ввода",
                text: "Нажмите и удерживайте значок глобуса на клавиатуре и выберите Metro Keyboard. Система запомнит выбор.",
                theme: theme
            )
            StepNoteView(
                number: "3",
                title: "Сделайте основной",
                text: "В списке клавиатур перетащите Metro Keyboard на первое место. Отдельной кнопки «по умолчанию» в iOS нет.",
                theme: theme
            )

            AccentButton(title: "Открыть настройки приложения", theme: theme, minHeight: 44) {
                openAppSettings()
            }

            HStack(alignment: .top, spacing: 8) {
                Image(systemName: "info.circle.fill")
                    .font(.system(size: 15))
                    .foregroundColor(Color(hex: theme.accent))
                Text("Это ограничение iOS. На Android приложение тоже открывает системный список, но выбор подтверждается в системном окне.")
                    .font(.system(size: 12))
                    .foregroundColor(mutedColor(theme))
                    .fixedSize(horizontal: false, vertical: true)
            }
        }
        .padding(16)
        .metroCard(theme, radius: 24)
    }
}

struct StepNoteView: View {
    let number: String
    let title: String
    let text: String
    let theme: MetroTheme

    var body: some View {
        HStack(alignment: .top, spacing: 10) {
            Text(number)
                .font(.system(size: 14, weight: .bold))
                .foregroundColor(Color(hex: theme.accent))
                .frame(width: 30, height: 30)
                .background(Circle().fill(contentColor(theme).opacity(0.10)))
            VStack(alignment: .leading, spacing: 2) {
                Text(title)
                    .font(.system(size: 15, weight: .semibold))
                    .foregroundColor(contentColor(theme))
                Text(text)
                    .font(.system(size: 12))
                    .foregroundColor(mutedColor(theme))
                    .fixedSize(horizontal: false, vertical: true)
            }
        }
    }
}

struct AutocorrectToggleView: View {
    @EnvironmentObject private var model: AppModel

    var body: some View {
        let theme = model.theme
        let isOn = model.autocorrectEnabled
        HStack(alignment: .center, spacing: 10) {
            VStack(alignment: .leading, spacing: 2) {
                Text("Автозамена")
                    .font(.system(size: 15, weight: .semibold))
                    .foregroundColor(contentColor(theme))
                Text("Исправляет опечатки по пробелу или знаку. Каждая замена идёт в награды.")
                    .font(.system(size: 12))
                    .foregroundColor(mutedColor(theme))
                    .fixedSize(horizontal: false, vertical: true)
            }
            Spacer(minLength: 8)
            Button {
                model.autocorrectEnabled.toggle()
            } label: {
                ZStack(alignment: isOn ? .trailing : .leading) {
                    Capsule()
                        .fill(isOn ? Color(hex: theme.accent) : contentColor(theme).opacity(0.16))
                        .frame(width: 52, height: 30)
                    Circle()
                        .fill(isOn ? Color(hex: theme.accentText) : contentColor(theme).opacity(0.72))
                        .frame(width: 24, height: 24)
                        .padding(3)
                }
            }
            .buttonStyle(.plain)
        }
        .padding(14)
        .metroCard(theme, radius: 20)
    }
}

struct TestFieldView: View {
    @EnvironmentObject private var model: AppModel
    @State private var text: String = ""

    var body: some View {
        let theme = model.theme
        VStack(alignment: .leading, spacing: 8) {
            HStack {
                Text("Проверка клавиатуры")
                    .font(.system(size: 15, weight: .semibold))
                    .foregroundColor(contentColor(theme))
                Spacer()
                PillView(
                    text: "Тест",
                    background: Color(hex: theme.accent).opacity(0.16),
                    foreground: Color(hex: theme.accent)
                )
            }
            ZStack(alignment: .topLeading) {
                if text.isEmpty {
                    Text("Нажмите сюда и попробуйте набрать текст…")
                        .font(.system(size: 15))
                        .foregroundColor(mutedColor(theme))
                        .padding(.top, 12)
                        .padding(.leading, 16)
                }
                TextField("", text: $text, axis: .vertical)
                    .textFieldStyle(.plain)
                    .font(.system(size: 16))
                    .foregroundColor(contentColor(theme))
                    .tint(Color(hex: theme.accent))
                    .lineLimit(2...5)
                    .padding(12)
                    .frame(minHeight: 76, alignment: .topLeading)
            }
            .background(
                RoundedRectangle(cornerRadius: 14, style: .continuous)
                    .fill(contentColor(theme).opacity(theme.isDark ? 0.06 : 0.04))
            )
            Text("Символы и замены из этого поля тоже идут в награды.")
                .font(.system(size: 12))
                .foregroundColor(mutedColor(theme))
        }
        .padding(14)
        .metroCard(theme, radius: 22)
    }
}

struct StatsRowView: View {
    @EnvironmentObject private var model: AppModel

    var body: some View {
        let theme = model.theme
        HStack(spacing: 10) {
            StatTileView(title: "Символов", value: formatCount(model.stats.charsTyped), caption: "набрано", theme: theme)
            StatTileView(title: "Замен", value: formatCount(model.stats.wordsReplaced), caption: "автозамен", theme: theme)
            StatTileView(
                title: "Тем",
                value: "\(Rewards.unlockedCount(model.themes, stats: model.stats))/\(model.themes.count)",
                caption: "открыто",
                theme: theme
            )
        }
    }
}

struct StatTileView: View {
    let title: String
    let value: String
    let caption: String
    let theme: MetroTheme

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(title)
                .font(.system(size: 11, weight: .medium))
                .foregroundColor(mutedColor(theme))
                .lineLimit(1)
            Text(value)
                .font(.system(size: 21, weight: .heavy))
                .foregroundColor(contentColor(theme))
                .lineLimit(1)
                .minimumScaleFactor(0.55)
            Text(caption)
                .font(.system(size: 10))
                .foregroundColor(mutedColor(theme).opacity(0.7))
                .lineLimit(1)
                .minimumScaleFactor(0.8)
        }
        .padding(12)
        .frame(maxWidth: .infinity, alignment: .leading)
        .metroCard(theme, radius: 18)
    }
}
