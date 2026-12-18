import SwiftUI
import DearCore

extension Journal {
    var showsBanner: Bool { showLandscape ?? true }
    var selectedScene: Landscape { Landscapes.shared.resolve(key: landscape) }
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
    let date: Date
    @ScaledMetric(relativeTo: .body) private var scale: CGFloat = 1

    var body: some View {
        let hour = Calendar.local.component(.hour, from: store.now)
        let ordinal = Calendar.local.ordinality(of: .day, in: .year, for: date) ?? 1
        let words = DearCore.Banner(hour: Int32(hour), dayOfYear: Int32(ordinal), name: store.journal.name)
        let night = words.period == "night"
        let ink = night ? Color(red: 1, green: 0.961, blue: 0.859) : Color(red: 0.09, green: 0.247, blue: 0.2)
        let start = night ? Color(red: 0.071, green: 0.129, blue: 0.227) : Color(red: 1, green: 0.937, blue: 0.839)
        let middle = night ? Color(red: 0.078, green: 0.149, blue: 0.263) : start

        LandscapeImage(scene: store.journal.selectedScene, now: store.now)
            .overlay {
                LinearGradient(stops: [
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
                NavigationLink {
                    LandscapeList()
                } label: {
                    LandscapeRow(scene: store.journal.selectedScene)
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
            let selected = store.journal.selectedScene.key == scene.key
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
        .navigationTitle("Choose Landscape")
        .inlineTitle()
    }
}
