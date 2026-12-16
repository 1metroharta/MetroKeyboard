import SwiftUI

struct RewardsView: View {
    @EnvironmentObject private var model: AppModel
    @Binding var tab: AppTab

    var body: some View {
        let theme = model.theme
        let bonus = model.themes.filter { $0.isBonus }
        VStack(spacing: 0) {
            ScreenHeaderView(
                overline: "НАГРАДЫ ЗА НАБОР",
                title: "Твои бонусы",
                subtitle: "Каждый символ и каждое слово, исправленное автозаменой, приближают новую тему.",
                theme: theme
            )
            .padding(.horizontal, 18)
            .padding(.top, 10)

            ScrollView {
                LazyVStack(alignment: .leading, spacing: 11) {
                    RewardsHeroCardView()
                    Text("БОНУСНЫЕ ТЕМЫ")
                        .font(.system(size: 11, weight: .bold))
                        .tracking(1.6)
                        .foregroundColor(Color(hex: theme.accent))
                        .padding(.top, 6)
                    ForEach(bonus) { item in
                        BonusThemeCardView(item: item) {
                            tab = .themes
                        }
                    }
                    RewardsInfoNoteView()
                }
                .padding(.horizontal, 18)
                .padding(.top, 14)
                .padding(.bottom, 24)
            }
        }
    }
}

struct RewardsHeroCardView: View {
    @EnvironmentObject private var model: AppModel

    var body: some View {
        let theme = model.theme
        let stats = model.stats
        let unlocked = Rewards.unlockedCount(model.themes, stats: stats)
        let next = Rewards.nextLockedBonus(model.themes, stats: stats)

        VStack(alignment: .leading, spacing: 12) {
            HStack(alignment: .center) {
                VStack(alignment: .leading, spacing: 4) {
                    Text("КОЛЛЕКЦИЯ")
                        .font(.system(size: 11, weight: .bold))
                        .tracking(1.6)
                        .foregroundColor(Color(hex: theme.accent))
                    Text("Открыто \(unlocked) из \(model.themes.count) тем")
                        .font(.system(size: 19, weight: .heavy))
                        .foregroundColor(contentColor(theme))
                        .lineLimit(1)
                        .minimumScaleFactor(0.7)
                }
                Spacer(minLength: 8)
                Image(systemName: "star.fill")
                    .font(.system(size: 19, weight: .bold))
                    .foregroundColor(Color(hex: theme.accentText))
                    .frame(width: 42, height: 42)
                    .background(Circle().fill(Color(hex: theme.accent)))
            }

            HStack(spacing: 10) {
                BigCounterView(value: formatCount(stats.charsTyped), label: "символов набрано", theme: theme)
                BigCounterView(value: formatCount(stats.wordsReplaced), label: "слов заменено", theme: theme)
            }

            Text("Автозамена исправила \(formatCount(stats.autocorrectAccepted)) слов")
                .font(.system(size: 12))
                .foregroundColor(mutedColor(theme))

            ProgressBarView(
                progress: Double(unlocked) / Double(max(model.themes.count, 1)),
                theme: theme
            )

            if let next = next {
                Text("Следующая цель — «\(next.name)»")
                    .font(.system(size: 14, weight: .semibold))
                    .foregroundColor(contentColor(theme))
                RequirementProgressView(item: next, stats: stats, theme: theme)
            } else {
                Text("Все бонусные темы открыты. Отличная работа!")
                    .font(.system(size: 14, weight: .semibold))
                    .foregroundColor(contentColor(theme))
            }
        }
        .padding(16)
        .metroCard(theme, radius: 26)
    }
}

struct BigCounterView: View {
    let value: String
    let label: String
    let theme: MetroTheme

    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(value)
                .font(.system(size: 22, weight: .heavy))
                .foregroundColor(contentColor(theme))
                .lineLimit(1)
                .minimumScaleFactor(0.55)
            Text(label)
                .font(.system(size: 11))
                .foregroundColor(mutedColor(theme))
                .lineLimit(1)
                .minimumScaleFactor(0.75)
        }
        .padding(12)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .fill(contentColor(theme).opacity(0.06))
        )
    }
}

struct BonusThemeCardView: View {
    let item: MetroTheme
    let onSelect: () -> Void
    @EnvironmentObject private var model: AppModel

    var body: some View {
        let theme = model.theme
        let unlocked = Rewards.isUnlocked(item, stats: model.stats)
        let selected = model.themeID == item.id

        VStack(alignment: .leading, spacing: 10) {
            HStack(alignment: .center, spacing: 10) {
                VStack(alignment: .leading, spacing: 2) {
                    Text(item.name)
                        .font(.system(size: 17, weight: .bold))
                        .foregroundColor(contentColor(theme))
                    Text(item.description)
                        .font(.system(size: 12))
                        .foregroundColor(mutedColor(theme))
                        .fixedSize(horizontal: false, vertical: true)
                }
                Spacer(minLength: 0)
                if unlocked {
                    if selected {
                        PillView(text: "Выбрана", background: Color(hex: theme.accent), foreground: Color(hex: theme.accentText))
                    } else {
                        AccentButton(title: "Выбрать", theme: theme, fillsWidth: false, minHeight: 38) {
                            if model.selectTheme(item.id) {
                                onSelect()
                            }
                        }
                    }
                } else {
                    PillView(text: "Закрыто", background: contentColor(theme).opacity(0.08), foreground: mutedColor(theme))
                }
            }

            if !unlocked {
                RequirementProgressView(item: item, stats: model.stats, theme: theme)
            } else if !selected {
                Text("Тема открыта и доступна во вкладке «Темы».")
                    .font(.system(size: 12))
                    .foregroundColor(mutedColor(theme))
            }
        }
        .padding(14)
        .metroCard(theme, radius: 22, selected: selected)
    }
}

struct RewardsInfoNoteView: View {
    @EnvironmentObject private var model: AppModel

    var body: some View {
        let theme = model.theme
        HStack(alignment: .top, spacing: 8) {
            Image(systemName: "info.circle.fill")
                .font(.system(size: 16))
                .foregroundColor(Color(hex: theme.accent))
            Text("Символы считаются при каждом нажатии буквы, цифры, знака или пробела в Metro Keyboard. Замены — когда автозамена или подсказка исправила слово. Прогресс хранится только на этом устройстве.")
                .font(.system(size: 12))
                .foregroundColor(mutedColor(theme))
                .fixedSize(horizontal: false, vertical: true)
        }
        .padding(12)
        .metroCard(theme, radius: 18)
    }
}
