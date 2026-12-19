import SwiftUI
import DearCore

struct ActivityEditor: Identifiable {
    let goal: Goal
    var existing: Activity? = nil
    let id = UUID()
}

#if os(macOS)
extension Color {
    static let forest = Color(nsColor:NSColor(name:nil) { appearance in
        appearance.bestMatch(from:[.darkAqua,.aqua]) == .darkAqua ? NSColor(red:0.62,green:0.86,blue:0.72,alpha:1):NSColor(red:0.09,green:0.39,blue:0.29,alpha:1)
    })
    static let canvas = Color(nsColor:.windowBackgroundColor)
}
extension View {
    func decimalEntry() -> some View { self }
    func inlineTitle() -> some View { self }
}
#else
extension View {
    func decimalEntry() -> some View {keyboardType(.decimalPad)}
    func inlineTitle() -> some View {navigationBarTitleDisplayMode(.inline)}
}
extension Color {
    static let forest = Color(uiColor: UIColor { traits in
        traits.userInterfaceStyle == .dark ? UIColor(red:0.62,green:0.86,blue:0.72,alpha:1) : UIColor(red:0.09,green:0.39,blue:0.29,alpha:1)
    })
    static let canvas = Color(uiColor: UIColor { traits in
        traits.userInterfaceStyle == .dark ? UIColor(red:0.063,green:0.098,blue:0.075,alpha:1) : UIColor(red:0.965,green:0.969,blue:0.957,alpha:1)
    })
}
#endif
@main struct DecemberApp: App {
    var body: some Scene { WindowGroup { Home().tint(.forest) } }
}
struct Art: View {
    let name: String
    var body: some View { Image(name).resizable().scaledToFit().frame(width:34,height:34).accessibilityHidden(true) }
}
struct Home: View {
    @StateObject var model = Store()
    @Environment(\.scenePhase) var phase
    var body: some View {
        Group {
            if !model.ready {
                VStack {
                    Button("Retry Opening Local Journal") { model.load() }
                    RestoreButton()
                }
            }
            else if model.welcome { Start() }
            else {
                TabView(selection:$model.tab) {
                    Today().tabItem { Label("Today",systemImage:"house") }.tag(0)
                    Goals().tabItem { Label("Goals",systemImage:"scope") }.tag(1)
                    Year().tabItem { Label("My Year",systemImage:"square.grid.2x2") }.tag(2)
                    Insights().tabItem { Label("Insights",systemImage:"chart.bar") }.tag(3)
                    Letters().tabItem { Label("Letter",systemImage:"envelope") }.tag(4)
                }
            }
        }
        .id(model.journalIdentity)
        .safeAreaInset(edge:.top) {
            if model.undo != nil {
                HStack { Text("Entry removed"); Spacer(); Button("Undo"){model.restore()}; Button("Dismiss"){model.undo=nil} }.padding().background(.bar)
            }
            if !model.issue.isEmpty { Text(model.issue).foregroundStyle(.red) }
        }
        .sheet(item:$model.route) { item in
            NavigationStack {
                screen(item.destination)
                    .safeAreaInset(edge:.bottom) { if !model.issue.isEmpty { Text(model.issue).foregroundStyle(.red) } }
                    .inlineTitle()
            }.id(item.id)
        }
        .environmentObject(model)
        .preferredColorScheme(model.journal.theme == "Dark" ? .dark : model.journal.theme == "Light" ? .light : nil)
        .task {
            model.load()
            #if DD_HOST_SMOKE && os(macOS)
            await verifyHost(model)
            #endif
        }
        .onChange(of:phase) {
            if phase == .active {
                if model.ready { model.refreshClock(); model.reconcile() } else { model.load() }
            }
        }
        .onReceive(NotificationCenter.default.publisher(for:.NSCalendarDayChanged)) { _ in model.refreshClock(); model.reconcile() }
    }
    @ViewBuilder func screen(_ d:Destination) -> some View {
        switch d {
        case .settings: SettingsPanel().closeToolbar()
        case .pins: Pins(selected:model.pins)
        case .plan(let g): Plan(g:g)
        case .detail(let id): if let g=model.goal(id){Detail(g:g).closeToolbar()}
        case .pace(let g): Pace(g:g)
        case .log(let g,let existing,let date):
            Entry(editor:ActivityEditor(goal:g,existing:existing),date:date,now:model.now) { goal in
                let deleted = existing.flatMap { old in goal.entries.contains(where:{$0.id == old.id}) ? nil : old }
                model.save(goal,activity:true,deleted:deleted)
            }
        case .history(let date): History(date:date).closeToolbar()
        case .celebrate(let g): Celebrate(g:g).closeToolbar()
        case .memory(let item): Reflect(item:item)
        case .square(let i): TileEditor(index:i,tile:model.tile(i))
        }
    }
}
struct Brand:View {
    var body:some View { HStack { Art(name:"envelope"); Text("Dear December").font(.system(.title2,design:.serif).bold().italic()).foregroundStyle(Color.forest) } }
}
struct Start:View {
    @EnvironmentObject var m:Store
    @State var wish=""
    @State var clarify=false
    var body:some View {
        AdaptivePage {
            VStack(spacing:15) {
                Brand()
                if m.journal.showsBanner {
                    LandscapeImage(scene: m.selectedScene, now: m.now)
                        .clipShape(RoundedRectangle(cornerRadius: 20))
                }
            }
        } trailing: {
            VStack(spacing:15) {
                Text("What Would You Love to Do This Year?").font(.largeTitle.bold()).multilineTextAlignment(.center)
                Text("Start with one wish. We’ll help you turn it into a plan you can change along the way.").foregroundStyle(.secondary).multilineTextAlignment(.center)
                TextField("This year, I want to…",text:$wish).padding().background(.background,in:RoundedRectangle(cornerRadius:14))
                LazyVGrid(columns:[GridItem(.adaptive(minimum:145))]) {
                    ForEach(["Read 12 books","Run 250 miles","Drink more water","Save £3,000"],id:\.self) { s in
                        Button { m.open(.plan(Goal.suggest(s,now:m.now))) } label: {
                            HStack { Art(name:Goal.suggest(s,now:m.now).art); Text(s).font(.subheadline); Spacer() }.padding(8).background(.background,in:RoundedRectangle(cornerRadius:12))
                        }.buttonStyle(.plain)
                    }
                }
                Button {
                    let name=wish.trimmingCharacters(in:.whitespacesAndNewlines)
                    if name.lowercased().contains("read") && !name.contains(where:{$0.isNumber}) && !name.lowercased().contains("day") { clarify=true }
                    else { m.open(.plan(Goal.suggest(name,now:m.now))) }
                } label: { Text("Continue").frame(maxWidth:.infinity) }
                    .buttonStyle(.borderedProminent).controlSize(.large).disabled(wish.trimmingCharacters(in:.whitespacesAndNewlines).isEmpty)
                    .confirmationDialog("What Should We Track?",isPresented:$clarify,titleVisibility:.visible) {
                        Button("Books Finished") { var g=Goal.suggest("Read 12 books",now:m.now);g.title=wish;m.open(.plan(g)) }
                        Button("Daily Reading") { var g=Goal.suggest("Read daily",now:m.now);g.title=wish;g.type = .daily;g.target=nil;m.open(.plan(g)) }
                    }
                Button(m.journal.started ? "Back to Today" : "Explore First") {
                    if m.change({$0.started=true}) { m.welcome=false;m.tab=0 }
                }
                if !m.journal.started { RestoreButton() }
                Text("Saved on this device").font(.footnote).foregroundStyle(.secondary)
            }
        }.background(Color.canvas).scrollDismissesKeyboard(.interactively)
    }
}
struct GoalRow:View {
    @EnvironmentObject var m:Store
    let g:Goal
    var action=true
    var date:Date?
    var body:some View {
        let p=m.status(g,on:date ?? m.now)
        HStack {
            Button { m.open(.detail(g.id)) } label: {
                HStack {
                    Art(name:g.displayIcon.key)
                    VStack(alignment:.leading,spacing:5) {
                        Text(g.title).bold()
                        Text(m.caption(g,on:date ?? m.now)).font(.footnote)
                        if !g.kind.binary { ProgressView(value:min(1,max(0,p.fraction))) }
                        if g.sessions>0 { Text("\(p.sessions) of \(g.sessions) sessions this week").font(.caption) }
                        if let t=g.reminder { Label(t.formatted(date:.omitted,time:.shortened),systemImage:"bell").font(.caption) }
                    }
                    Spacer()
                }.contentShape(Rectangle())
            }.buttonStyle(.plain)
            if action && !g.paused(on:m.now) && !g.upcoming(date ?? m.now) {
                Button { m.log(g,on:date ?? m.now) } label: {
                    Image(systemName:g.kind.binary ? (p.done ? "checkmark.circle.fill":"circle") : g.kind == .project ? "checklist":"plus.circle.fill").font(.title2).frame(width:44,height:44)
                }.buttonStyle(.borderless).accessibilityLabel((g.kind.binary && p.done ? "Undo ":"Log ")+g.title)
            }
        }
    }
}
struct LogRow:View {
    @EnvironmentObject var m:Store
    let item:Logged
    var body:some View {
        Button { m.open(.log(item.goal,item.activity,m.now)) } label: {
            HStack {
                VStack(alignment:.leading) {
                    Text(item.activity.note.isEmpty ? item.goal.title:item.activity.note)
                    Text(item.activity.day+" · "+item.activity.amount.formatted()+" "+item.goal.unit).font(.footnote).foregroundStyle(.secondary)
                }
                Spacer()
                Image(systemName:"chevron.right").font(.caption)
            }.padding(.vertical,6)
        }.buttonStyle(.plain).accessibilityHint("Edit activity")
    }
}
struct Today:View {
    @EnvironmentObject var m:Store
    @State private var expanded=false
    @State private var picked: Date?
    private var date:Date { min(picked ?? m.now, m.now) }
    private var isToday:Bool { Calendar.local.isDate(date, inSameDayAs:m.now) }
    private var logs:[Logged] { m.logs.filter { $0.activity.day == Activity.key(date) } }
    private var goals:[Goal] {
        let selected = Activity.key(date)
        let ranked = m.goals.filter { !$0.paused(on:m.now) && !$0.upcoming(date) }
            .sorted { m.rank($0) > m.rank($1) }
        return Goal.pendingFirst(ranked) { goal in
            m.records(goal).contains { $0.day == selected } || m.status(goal,on:date).done
        }
    }
    private var day:Binding<Date> {
        Binding(get:{date}, set:{newDate in
            picked = Calendar.local.isDate(newDate,inSameDayAs:m.now) ? nil : Calendar.local.startOfDay(for:newDate)
            expanded = false
        })
    }
    var letterHint: String {
        if let date = m.journal.opening {
            return date <= m.now ? "Your letter has arrived." : "Sealed until "+date.formatted(date:.long,time:.omitted)
        }
        return "What do you hope to remember?"
    }
    var body:some View {
        AdaptivePage {
            VStack(spacing:15) {
                HStack {
                    Brand()
                    Spacer()
                    Button { m.open(.settings) } label:{Image(systemName:"person.crop.circle").font(.title2).frame(width:44,height:44)}.accessibilityLabel("Preferences")
                }
                if m.journal.showsBanner { DayBanner(date: date) }
                Week(date:day)
            }
        } trailing: {
            VStack(spacing:15) {
                HStack {
                    Text(isToday ? "Today’s Focus":date.formatted(.dateTime.weekday(.wide))+"’s Focus").font(.title2.bold())
                    Spacer()
                    if isToday { Button("+ New Goal"){ m.welcome = true } }
                }
                if goals.isEmpty { Text(isToday ? "Start a goal or restore one from My Goals." : "No active goals on this date.") }
                ForEach(Array(goals.prefix(expanded ? goals.count:4))) { g in GoalRow(g:g,date:date).padding().background(.background,in:RoundedRectangle(cornerRadius:16)) }
                if goals.count>4 { Button(expanded ? "Show Less":"Show All \(goals.count)"){expanded.toggle()} }
                if let first = goals.first, goals.count == 1, logs.isEmpty {
                    Text(first.kind.binary ? "Tap the circle to check in. Tap the goal name for details." : first.kind == .project ? "Tap the checklist to complete a step. Tap the goal name for details." : "Tap + to record progress. Tap the goal name for details.")
                        .font(.subheadline).foregroundStyle(.secondary).frame(maxWidth:.infinity,alignment:.leading)
                }
                HStack {
                    Text(isToday ? "Logged Today" : "Logged on "+date.formatted(.dateTime.day().month())).font(.headline)
                    Spacer()
                    Button("History"){m.open(.history(nil))}
                }
                if logs.isEmpty {
                    Text("No activity yet.").font(.subheadline).foregroundStyle(.secondary).frame(maxWidth:.infinity,alignment:.leading)
                } else {
                    ForEach(logs) { LogRow(item:$0) }
                }
                if isToday && m.journal.needsPlan(on:m.now) {
                    Button { m.welcome=true } label: {
                        Label("Plan a Goal for "+String(Journal.planningYear(on:m.now)),systemImage:"calendar.badge.plus")
                            .frame(maxWidth:.infinity,alignment:.leading).padding()
                            .background(Color.forest.opacity(0.1),in:RoundedRectangle(cornerRadius:16))
                    }
                }
                Button { m.tab=4 } label: {
                    HStack {
                        VStack(alignment:.leading,spacing:5) {
                            Text("Your December Letter").font(.headline)
                            Text(letterHint).font(.subheadline).foregroundStyle(.secondary)
                        }
                        Spacer()
                        Art(name:"envelope")
                    }.padding().background(Color.orange.opacity(0.13),in:RoundedRectangle(cornerRadius:16))
                }.buttonStyle(.plain)
            }
        }.background(Color.canvas)
    }
}
struct Week:View {
    @EnvironmentObject var m:Store
    @Binding var date:Date
    private var weekStart:Date { Calendar.local.dateInterval(of:.weekOfYear,for:date)!.start }
    private var currentWeek:Bool { Calendar.local.isDate(date,equalTo:m.now,toGranularity:.weekOfYear) }
    private func shift(_ weeks:Int) {
        guard let d=Calendar.local.date(byAdding:.weekOfYear,value:weeks,to:date) else { return }
        date=min(d,m.now)
    }
    var body:some View {
        let logged=Set(m.logs.map{$0.activity.day})
        VStack(spacing:6) {
            HStack(spacing:4) {
                DatePicker("View date",selection:$date,in:...m.now,displayedComponents:.date)
                    .labelsHidden().datePickerStyle(.compact)
                Spacer()
                if !Calendar.local.isDate(date,inSameDayAs:m.now) { Button("Today"){date=m.now} }
                Button { shift(-1) } label:{Image(systemName:"chevron.left").frame(width:44,height:44)}
                    .accessibilityLabel("Previous week")
                Button { shift(1) } label:{Image(systemName:"chevron.right").frame(width:44,height:44)}
                    .accessibilityLabel("Next week").disabled(currentWeek)
            }
            HStack(spacing:0) {
                ForEach(0..<7,id:\.self) { n in
                    let d=Calendar.local.date(byAdding:.day,value:n,to:weekStart)!
                    let hit=logged.contains(Activity.key(d))
                    DayButton(day:d,selected:Calendar.local.isDate(date,inSameDayAs:d),hit:hit) {
                        date=d
                    }.disabled(d>m.now)
                }
            }
        }
    }
}
private struct DayButton:View {
    let day:Date
    let selected:Bool
    let hit:Bool
    let select:()->Void
    var body:some View {
        Button(action:select) {
            VStack(spacing:3) {
                Text(day.formatted(.dateTime.weekday(.narrow))).font(.caption)
                Text(day.formatted(.dateTime.day())).bold()
                    .frame(minWidth:32,minHeight:32)
                    .foregroundStyle(selected ? Color.canvas:Color.primary)
                    .background(selected ? Color.forest:.clear,in:Circle())
                Circle().fill(hit ? Color.forest:.clear).frame(width:5,height:5)
            }.frame(maxWidth:.infinity).contentShape(Rectangle())
        }
        .accessibilityLabel(day.formatted(date:.complete,time:.omitted))
        .accessibilityValue(hit ? "Activity recorded":"")
        .accessibilityAddTraits(selected ? .isSelected:[])
    }
}

// Respond to the actual window so iPad split views can collapse to one column.
private struct AdaptivePage<Leading: View, Trailing: View>: View {
    @Environment(\.dynamicTypeSize) private var typeSize
    @ViewBuilder var leading: () -> Leading
    @ViewBuilder var trailing: () -> Trailing

    var body: some View {
        GeometryReader { geometry in
            let wide = geometry.size.width >= 740 && !typeSize.isAccessibilitySize
            let layout = wide ? AnyLayout(HStackLayout(alignment:.top, spacing:32)) : AnyLayout(VStackLayout(spacing:15))
            ScrollView {
                layout {
                    leading().frame(maxWidth:.infinity)
                    trailing().frame(maxWidth:.infinity)
                }
                .padding(wide ? 28 : 16)
                .frame(maxWidth:wide ? 1120:600)
                .frame(maxWidth:.infinity)
            }
        }
    }
}

// Draft editors commit only from the confirmation item. Other sheets close
// without a second action because they are read-only or persist immediately.
private struct SheetActions: ViewModifier {
    @EnvironmentObject private var model: Store
    var canSave: Bool
    var commit: (() -> Void)?

    func body(content: Content) -> some View {
        content.toolbar {
            ToolbarItem(placement: .cancellationAction) {
                Button(commit == nil ? "Close" : "Cancel") { model.route = nil }
            }
            if let commit {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Done", action: commit).disabled(!canSave)
                }
            }
        }
    }
}

extension View {
    func closeToolbar() -> some View {
        modifier(SheetActions(canSave: false, commit: nil))
    }

    func editorToolbar(canSave: Bool, commit: @escaping () -> Void) -> some View {
        modifier(SheetActions(canSave: canSave, commit: commit))
    }
}
