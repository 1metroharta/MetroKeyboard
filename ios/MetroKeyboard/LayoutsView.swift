import SwiftUI

struct LayoutsView: View {
    @EnvironmentObject private var model: AppModel
    @State private var query: String = ""
    @State private var group: String = "Все"

    private let groups = ["Все", "Латиница", "Кириллица", "Другие"]

    var body: some View {
        let theme = model.theme
        VStack(spacing: 0) {
            ScreenHeaderView(
                overline: "80 РАСКЛАДОК",
                title: "Раскладки",
                subtitle: "Латиница, кириллица и другие письменности. Найдите свою по названию, языку или букве.",
                theme: theme
            )
            .padding(.horizontal, 18)
            .padding(.top, 10)

            searchBar(theme: theme)
                .padding(.horizontal, 18)
                .padding(.top, 12)

            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    ForEach(groups, id: \.self) { name in
                        FilterChipView(title: "\(name) · \(count(for: name))", selected: group == name, theme: theme) {
                            group = name
                        }
                    }
                }
                .padding(.horizontal, 18)
                .padding(.vertical, 10)
            }

            ScrollView {
                if filteredLayouts.isEmpty {
                    VStack(spacing: 8) {
                        Image(systemName: "magnifyingglass")
                            .font(.system(size: 26, weight: .semibold))
                            .foregroundColor(mutedColor(theme))
                        Text("Ничего не найдено. Попробуйте другой запрос.")
                            .font(.system(size: 14))
                            .foregroundColor(mutedColor(theme))
                            .multilineTextAlignment(.center)
                    }
                    .padding(.horizontal, 24)
                    .padding(.top, 60)
                } else {
                    LazyVStack(spacing: 9) {
                        ForEach(filteredLayouts) { layout in
                            LayoutCardView(layout: layout)
                        }
                    }
                    .padding(.horizontal, 18)
                    .padding(.bottom, 24)
                }
            }
        }
    }

    private func searchBar(theme: MetroTheme) -> some View {
        HStack(spacing: 8) {
            Image(systemName: "magnifyingglass")
                .font(.system(size: 15, weight: .medium))
                .foregroundColor(mutedColor(theme))
            TextField("Поиск: язык, название, буква…", text: $query)
                .font(.system(size: 15))
                .foregroundColor(contentColor(theme))
                .tint(Color(hex: theme.accent))
                .autocorrectionDisabled()
                .textInputAutocapitalization(.never)
        }
        .padding(.horizontal, 12)
        .padding(.vertical, 12)
        .metroCard(theme, radius: 16)
    }

    private func count(for groupName: String) -> Int {
        groupName == "Все" ? model.layouts.count : model.layouts.filter { $0.group == groupName }.count
    }

    private var filteredLayouts: [KeyboardLayout] {
        let q = query.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        let selectedGroup = group
        return model.layouts.filter { layout in
            let matchesGroup = selectedGroup == "Все" || layout.group == selectedGroup
            let matchesQuery = q.isEmpty
                || layout.name.lowercased().contains(q)
                || layout.native.lowercased().contains(q)
                || layout.language.lowercased().contains(q)
                || layout.locale.lowercased().contains(q)
                || layout.id.lowercased().contains(q)
                || layout.rows.contains(where: { $0.lowercased().contains(q) })
            return matchesGroup && matchesQuery
        }
    }
}

struct FilterChipView: View {
    let title: String
    let selected: Bool
    let theme: MetroTheme
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Text(title)
                .font(.system(size: 12, weight: .semibold))
                .foregroundColor(selected ? Color(hex: theme.accentText) : contentColor(theme))
                .lineLimit(1)
                .padding(.horizontal, 14)
                .padding(.vertical, 9)
                .background(Capsule().fill(selected ? Color(hex: theme.accent) : cardColor(theme)))
                .overlay(Capsule().stroke(selected ? Color.clear : borderColor(theme), lineWidth: 1))
        }
        .buttonStyle(.plain)
    }
}

struct LayoutCardView: View {
    let layout: KeyboardLayout
    @EnvironmentObject private var model: AppModel

    var body: some View {
        let theme = model.theme
        let selected = layout.id == model.layoutID
        HStack(alignment: .center, spacing: 10) {
            Text(String(layout.locale.prefix(2)).uppercased())
                .font(.system(size: 13, weight: .heavy))
                .foregroundColor(Color(hex: theme.accent))
                .frame(width: 44, height: 44)
                .background(
                    RoundedRectangle(cornerRadius: 14, style: .continuous)
                        .fill(Color(hex: theme.accent).opacity(theme.isDark ? 0.18 : 0.14))
                )

            VStack(alignment: .leading, spacing: 3) {
                HStack(spacing: 6) {
                    Text(layout.name)
                        .font(.system(size: 15, weight: .semibold))
                        .foregroundColor(contentColor(theme))
                        .lineLimit(1)
                        .minimumScaleFactor(0.8)
                        .layoutPriority(1)
                    Spacer(minLength: 0)
                    PillView(
                        text: layout.group,
                        background: contentColor(theme).opacity(0.08),
                        foreground: mutedColor(theme)
                    )
                }
                Text("\(layout.native) · \(layout.language) · \(layout.rows.count) ряда")
                    .font(.system(size: 12))
                    .foregroundColor(mutedColor(theme))
                    .lineLimit(1)
                    .minimumScaleFactor(0.8)
                KeycapStripView(sample: layout.sample, theme: theme, maxKeys: 7)
                    .padding(.top, 3)
            }

            Image(systemName: selected ? "checkmark.circle.fill" : "circle")
                .font(.system(size: 22, weight: .medium))
                .foregroundColor(selected ? Color(hex: theme.accent) : mutedColor(theme).opacity(0.5))
        }
        .padding(12)
        .metroCard(theme, radius: 20, selected: selected)
        .contentShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
        .onTapGesture {
            model.selectLayout(layout.id)
        }
    }
}
