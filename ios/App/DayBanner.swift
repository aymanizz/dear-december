import SwiftUI
import DearCore

extension Journal {
    var showsBanner: Bool { showLandscape ?? true }
}

extension Store {
    var dailyBanner: DailyBanner {
        let defaults = UserDefaults.standard
        let old = defaults.string(forKey: "dailyBannerSelection")
        let daily = DailyBanner(today: Activity.key(now), previous: old)
        if daily.encoded != old { defaults.set(daily.encoded, forKey: "dailyBannerSelection") }
        return daily
    }

    var selectedScene: Landscape { dailyBanner.landscape(preference: journal.landscape) }
}

struct LandscapeImage: View {
    let scene: Landscape
    let now: Date

    var body: some View {
        let hour = Calendar.local.component(.hour, from: now)
        Image(Landscapes.shared.artwork(key: scene.key, hour: Int32(hour)))
            .resizable()
            .scaledToFit()
            .accessibilityHidden(true)
    }
}

struct DayBanner: View {
    @EnvironmentObject private var store: Store
    @Environment(\.colorScheme) private var scheme
    let date: Date
    @ScaledMetric(relativeTo: .body) private var scale: CGFloat = 1

    var body: some View {
        let hour = Calendar.local.component(.hour, from: store.now)
        let words = store.dailyBanner.greeting(hour: Int32(hour), name: store.journal.name)
        let night = words.period == "night"
        let dark = scheme == .dark
        let ink = (dark || night) ? Color(red: 1, green: 0.961, blue: 0.859) : Color(red: 0.09, green: 0.247, blue: 0.2)
        let start = night ? Color(red: 0.071, green: 0.129, blue: 0.227) : Color(red: 1, green: 0.937, blue: 0.839)
        let middle = night ? Color(red: 0.078, green: 0.149, blue: 0.263) : start

        LandscapeImage(scene: store.selectedScene, now: store.now)
            .overlay {
                let shade = Color(red: 0.045, green: 0.098, blue: 0.12)
                LinearGradient(stops: dark ? [
                    .init(color: shade.opacity(0.94), location: 0),
                    .init(color: shade.opacity(0.80), location: 0.39),
                    .init(color: shade.opacity(0.68), location: 0.53),
                    .init(color: shade.opacity(0.12), location: 0.84)
                ] : [
                    .init(color: start.opacity(night ? 0.90 : 0.933), location: 0),
                    .init(color: middle.opacity(night ? 0.592 : 0.667), location: night ? 0.41 : 0.39),
                    .init(color: middle.opacity(0), location: night ? 0.69 : 0.67)
                ], startPoint: .leading, endPoint: .trailing)
            }
            .overlay {
                GeometryReader { bounds in
                    let w = bounds.size.width
                    let factor = min(1.32, scale)
                    let size = w * 0.074 * factor
                    VStack(alignment: .leading, spacing: 0) {
                        Text(date, format: .dateTime.weekday(.wide).day().month(.wide))
                            .font(.system(size: w * 0.0355 * factor, weight: .medium))
                            .padding(.bottom, w * 0.019)
                        Text(words.lead).font(.custom("Georgia", fixedSize: size))
                        Text(words.accent).font(.custom("Georgia-Italic", fixedSize: size))
                    }
                    .foregroundStyle(ink)
                    .lineLimit(1)
                    .minimumScaleFactor(0.56)
                    .frame(width: w * 0.54, alignment: .leading)
                    .padding(.leading, w * 0.05)
                    .padding(.top, w * 0.046)
                    .accessibilityElement(children: .combine)
                }
            }
            .clipShape(RoundedRectangle(cornerRadius: 20))
    }
}

struct LandscapePreferences: View {
    @EnvironmentObject private var store: Store

    var body: some View {
        Section {
            Toggle("Show Landscape", isOn: Binding(
                get: { store.journal.showsBanner },
                set: { value in store.change { $0.showLandscape = value } }
            ))
            if store.journal.showsBanner {
                Toggle(isOn: Binding(
                    get: { store.journal.landscape == "shuffle" },
                    set: { enabled in
                        let key = enabled ? "shuffle" : store.selectedScene.key
                        store.change { $0.landscape = key }
                    }
                )) {
                    VStack(alignment: .leading) {
                        Text("Shuffle")
                        Text("A different landscape each day").font(.caption).foregroundStyle(.secondary)
                    }
                }
                NavigationLink {
                    LandscapeList()
                } label: {
                    LandscapeRow(scene: store.selectedScene)
                }
            }
        } header: {
            Text("Today Banner").textCase(nil)
        } footer: {
            Text("The scene changes with the time of day. Hiding it also hides the greeting.")
        }
    }
}

private struct LandscapeRow: View {
    @EnvironmentObject private var store: Store
    let scene: Landscape

    var body: some View {
        HStack(spacing: 12) {
            LandscapeImage(scene: scene, now: store.now)
                .frame(width: 88)
                .clipShape(RoundedRectangle(cornerRadius: 8))
            Text(scene.title)
        }
    }
}

private struct LandscapeList: View {
    @EnvironmentObject private var store: Store
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        List(Landscapes.shared.choices, id: \.key) { scene in
            let selected = store.journal.landscape != "shuffle" && store.selectedScene.key == scene.key
            Button {
                if store.change({ $0.landscape = scene.key }) { dismiss() }
            } label: {
                HStack {
                    LandscapeRow(scene: scene).foregroundStyle(.primary)
                    Spacer()
                    if selected { Image(systemName: "checkmark").accessibilityHidden(true) }
                }
            }
            .accessibilityAddTraits(selected ? .isSelected : [])
        }
        .navigationTitle(store.journal.landscape == "shuffle" ? "Choose a Fixed Landscape" : "Choose Landscape")
        .inlineTitle()
    }
}
