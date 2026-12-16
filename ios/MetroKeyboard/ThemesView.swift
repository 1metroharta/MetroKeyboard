import SwiftUI

struct ThemesView: View {
    @EnvironmentObject private var model: AppModel

    var body: some View {
        let theme = model.theme
        VStack(spacing: 0) {
            ScreenHeaderView(
                overline: "ГАРДЕРОБ КЛАВИАТУРЫ",
                title: "Темы",
                subtitle: "6 бесплатных и 6 бонусных. Бонусные открываются за набранные символы и замены слов.",
                theme: theme
            )
            .padding(.horizontal, 18)
            .padding(.top, 10)

            ScrollView {
                LazyVStack(spacing: 12) {
                    ForEach(model.themes) { item in
                        ThemeCardView(item: item)
                    }
                }
                .padding(.horizontal, 18)
                .padding(.top, 14)
                .padding(.bottom, 24)
            }
        }
    }
}

struct ThemeCardView: View {
    let item: MetroTheme
    @EnvironmentObject private var model: AppModel

    var body: some View {
        let ui = model.theme
        let unlocked = Rewards.isUnlocked(item, stats: model.stats)
        let selected = item.id == model.themeID

        VStack(alignment: .leading, spacing: 10) {
            ZStack(alignment: .topTrailing) {
                KeyboardPreviewView(theme: item, layout: model.layout)
                    .frame(height: 108)
                HStack(spacing: 6) {
                    if selected {
                        PillView(text: "Выбрано", background: Color(hex: item.accent), foreground: Color(hex: item.accentText))
                    }
                    if item.isBonus {
                        if unlocked {
                            PillView(text: "Открыта", background: Color(hex: item.accent), foreground: Color(hex: item.accentText))
                        } else {
                            PillView(text: "Бонус", background: Color.black.opacity(0.5), foreground: .white)
                        }
                    } else {
                        PillView(text: "Бесплатно", background: Color.black.opacity(0.42), foreground: .white)
                    }
                }
                .padding(8)
            }

            HStack(alignment: .center, spacing: 10) {
                VStack(alignment: .leading, spacing: 2) {
                    Text(item.name)
                        .font(.system(size: 18, weight: .bold))
                        .foregroundColor(contentColor(ui))
                        .lineLimit(1)
                    Text(item.description)
                        .font(.system(size: 13))
                        .foregroundColor(mutedColor(ui))
                        .fixedSize(horizontal: false, vertical: true)
                }
                Spacer(minLength: 0)
                if selected {
                    Image(systemName: "checkmark.circle.fill")
                        .font(.system(size: 24))
                        .foregroundColor(Color(hex: ui.accent))
                } else if !unlocked {
                    Image(systemName: "lock.fill")
                        .font(.system(size: 17))
                        .foregroundColor(mutedColor(ui))
                }
            }

            if item.isBonus && !unlocked {
                RequirementProgressView(item: item, stats: model.stats, theme: ui)
            }
        }
        .padding(14)
        .metroCard(ui, radius: 24, selected: selected)
        .contentShape(RoundedRectangle(cornerRadius: 24, style: .continuous))
        .onTapGesture {
            if unlocked {
                _ = model.selectTheme(item.id)
            }
        }
    }
}
