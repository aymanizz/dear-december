import SwiftUI
import DearCore

let categories = ["Personal","Health","Home","Creative","Work","Social"]
struct Plan:View {
    @EnvironmentObject var m:Store
    @State var g:Goal
    var earliest: Date { max(g.startDate ?? m.now,m.now) }
    var finish: Date { Calendar.endOfYear(earliest) }
    var creating:Bool { m.goal(g.id)==nil }
    var sources:[Goal] { m.goals.filter{$0.id != g.id && $0.kind == .target && $0.parent == nil} }
    var body:some View {
        Form {
            Section {
                TextField("Your goal",text:$g.title,axis:.vertical).font(.headline)
                NavigationLink {
                    GoalIconPicker(goal:$g)
                } label: {
                    LabeledContent("Goal Icon") {
                        let icon = g.displayIcon
                        HStack { Art(name:icon.key); Text(icon.label) }
                    }
                }
                Picker("Track as",selection:Binding(get:{g.kind},set:change)) {
                    ForEach(Kind.allCases,id:\.self){ Text($0.rawValue).tag($0) }
                }.disabled(!g.entries.isEmpty || m.goals.contains{$0.parent == g.id || $0.source == g.id})
                PlanningYear(goal:$g,now:m.now)
                fields
            }
            if g.kind == .target { Text("Suggested pace · "+m.status(g).pace+" "+g.unit+" per "+(g.period ?? "week")).font(.subheadline) }
            DisclosureGroup("More Options") { options }
            if let validation { Text(validation).foregroundStyle(.red) }
        }.navigationTitle(creating ? "Your Suggested Plan":"Edit Goal")
        .editorToolbar(canSave:validation == nil,commit:submit)
    }
    @ViewBuilder var fields:some View {
        if g.kind.numeric || [.weekly,.monthly].contains(g.kind) {
            LabeledContent(g.kind == .linked ? "Per unit" : g.kind == .limit ? "Monthly cap":"Target") {
                TextField("Amount",value:$g.target,format:.number).decimalEntry().multilineTextAlignment(.trailing)
            }
        }
        if g.kind.numeric {
            LabeledContent("Unit") { TextField("e.g. miles",text:$g.unit).multilineTextAlignment(.trailing) }.disabled(!g.entries.isEmpty)
        }
        if g.kind == .measure {
            LabeledContent("Starting value") { TextField("Start",value:$g.initial,format:.number).decimalEntry().multilineTextAlignment(.trailing) }
        }
        if g.kind == .linked {
            Picker("Source",selection:$g.source) {
                Text("Choose an amount goal").tag(UUID?.none)
                ForEach(sources) { Text($0.title).tag(Optional($0.id)) }
            }
        }
        if g.kind == .target {
            Picker("Break down by",selection:Binding(get:{g.period ?? "week"},set:{g.period=$0})) {
                Text("Week").tag("week"); Text("Month").tag("month")
            }
            Stepper(g.sessions>0 ? "\(g.sessions) sessions per week":"Add weekly sessions",value:$g.sessions,in:0...99)
        }
        if g.kind == .project {
            ForEach(g.steps ?? []) { step in
                HStack {
                    TextField("Step",text:Binding(get:{step.title},set:{v in
                        if let i=g.steps?.firstIndex(where:{$0.id==step.id}) {g.steps?[i].title=v}
                    }))
                    if !g.entries.contains(where:{$0.id==step.id}) { Button("Remove"){g.steps?.removeAll{$0.id==step.id}}.buttonStyle(.borderless) }
                }
            }
            Button("Add a Step"){g.steps=(g.steps ?? [])+[Milestone(title:"")]}
        }
    }
    @ViewBuilder var options:some View {
        Picker("Category",selection:Binding(get:{g.cat ?? "Personal"},set:{g.cat=$0})){ForEach(categories,id:\.self){Text($0)}}
        if [.target,.project,.measure,.linked,.once].contains(g.kind) {
            DatePicker("Finish by",selection:Binding(get:{min(max(g.deadline ?? finish, earliest), finish)},set:{g.deadline=$0}),in:earliest...finish,displayedComponents:.date)
        }
        if [.daily,.target].contains(g.kind) && !sources.isEmpty {
            Picker(g.kind == .daily ? "Supports":"Contributes to",selection:$g.parent) {
                Text("Standalone").tag(UUID?.none)
                ForEach(sources){Text($0.title).tag(Optional($0.id))}
            }
        }
        Toggle("Daily reminder",isOn:Binding(get:{g.reminder != nil},set:{g.reminder=$0 ? m.now:nil}))
        if g.reminder != nil { DatePicker("Time",selection:Binding(get:{g.reminder ?? m.now},set:{g.reminder=$0}),displayedComponents:.hourAndMinute) }
        TextField("Reward",text:Binding(get:{g.reward ?? ""},set:{g.reward=$0}))
    }
    func change(_ kind:Kind) {
        g.type=kind;g.source=nil;g.parent=nil;g.sessions=0;g.target=kind == .daily ? nil:1;g.deadline=nil
        if !kind.numeric {g.unit=kind == .project ? "steps":"times"}
        if kind == .project && g.steps == nil {g.steps=[Milestone(title:"")]}
    }
    var validation: String? {
        var g = self.g
        g.title=g.title.trimmingCharacters(in:.whitespacesAndNewlines)
        g.unit=g.unit.trimmingCharacters(in:.whitespacesAndNewlines)
        if g.title.isEmpty || g.unit.isEmpty {return "Enter a name and unit."}
        if g.kind.numeric || [.weekly,.monthly].contains(g.kind) {
            guard let n=g.target,n>0 || (g.kind == .limit && n==0) else {return "Check your target amount."}
            if [.weekly,.monthly].contains(g.kind) && n.canonical.contains(".") {return "Use a whole number for frequency."}
        }
        if g.kind == .linked && g.source == nil {return "Select a source amount goal."}
        if g.kind == .measure && (g.initial==nil || g.initial==g.target) {return "Enter a distinct starting value."}
        if g.kind == .project && (g.steps ?? []).filter({!$0.title.trimmingCharacters(in:.whitespaces).isEmpty}).isEmpty {return "Add a step."}
        if g.kind == .project && (g.steps ?? []).contains(where:{$0.title.trimmingCharacters(in:.whitespaces).isEmpty}) {return "Name each step."}
        if g.kind == .target {
            if let parent=m.goal(g.parent),parent.unit != g.unit || m.goals.contains(where:{$0.parent==g.id}) {return "Use the same unit and only one level of links."}
            if m.goals.contains(where:{$0.parent==g.id && $0.kind == .target && $0.unit != g.unit}) {return "Keep the same unit as linked goals."}
        }
        return nil
    }
    func submit() {
        guard validation == nil else { return }
        g.title=g.title.trimmingCharacters(in:.whitespacesAndNewlines)
        g.unit=g.unit.trimmingCharacters(in:.whitespacesAndNewlines)
        if [.once,.target,.measure,.linked,.project].contains(g.kind) {
            let day=min(max(g.deadline ?? finish, earliest), finish)
            g.deadline=Calendar.local.dateInterval(of:.day,for:day)!.end.addingTimeInterval(-1)
        }
        g.rate=nil
        m.save(g)
    }
}
struct Goals:View {
    func goals(in category:String) -> [Goal] {
        m.goals.filter { goal in
            if goal.archived == true {return category == "Archived"}
            if goal.paused(on:m.now) {return category == "Paused"}
            return (goal.cat ?? "Personal") == category
        }
    }
    @EnvironmentObject var m:Store
    var body:some View {
        NavigationStack {
            List {
                Section {
                    ForEach(m.pins.compactMap{m.goal($0)}) { GoalRow(g:$0) }
                    Button("Manage Priorities"){m.open(.pins)}
                } header:{Text("In Focus").textCase(nil)}
                Section(header: Text("All Goals").textCase(nil)) {
                    ForEach(categories+["Paused","Archived"],id:\.self) { c in
                        let group=goals(in:c)
                        if !group.isEmpty {
                            DisclosureGroup(c+" · "+String(group.count)) { ForEach(group){GoalRow(g:$0,action:false)} }
                        }
                    }
                    Button("Activity History"){m.open(.history(nil))}
                }
            }.navigationTitle("My Goals").toolbar {Button("New Goal"){m.welcome=true}}
        }
    }
}
struct Pins:View {
    @EnvironmentObject var m:Store
    @State var selected:[UUID]
    var body:some View {
        List {
            ForEach(m.goals.filter{!$0.paused(on:m.now)}) { g in
                Toggle(g.title,isOn:Binding(get:{selected.contains(g.id)},set:{on in
                    if on {selected.append(g.id)} else {selected.removeAll{$0==g.id}}
                })).disabled(selected.count>=3 && !selected.contains(g.id))
            }
        }.navigationTitle("Choose Up to Three")
        .editorToolbar(canSave: selected.count <= 3) {
            if m.change({$0.pins=selected}) {m.route=nil}
        }
    }
}
struct Detail:View {
    @EnvironmentObject var m:Store
    let g:Goal
    @State var selectedResume: Date?
    var until:Date { selectedResume ?? Calendar.local.date(byAdding:.day,value:7,to:m.now)! }
    var body:some View {
        let p=m.status(g)
        Form {
            Section {
                Text(m.caption(g)).font(.title2)
                ProgressView(value:min(1,max(0,p.fraction)))
                if let d=g.deadline { LabeledContent("Finish by",value:d.formatted(date:.abbreviated,time:.omitted)) }
                if let source=m.goal(g.source){Text("For every \(source.unit) in \(source.title), log \(g.target?.formatted() ?? "") \(g.unit).")}
                if let parent=m.goal(g.parent){Text((g.kind == .daily ? "Supports ":"Counts towards ")+parent.title)}
                if let r=g.reward,!r.isEmpty {Text("Reward · "+r)}
                if g.kind == .target {
                    LabeledContent("This week",value:p.week+" "+g.unit)
                    LabeledContent("This month",value:p.month+" "+g.unit)
                    if g.sessions>0 {Text("\(p.sessions) of \(g.sessions) weekly sessions")}
                    if !p.done {
                        Text("Aim for "+(g.displayRate(on:m.now) ?? p.pace)+" "+g.unit+" per "+(g.period ?? "week"))
                        Button("Adjust My Plan"){m.open(.pace(g))}
                    }
                }
                ForEach(m.goals.filter{$0.parent==g.id}) { GoalRow(g:$0) }
            }
            if g.upcoming(m.now) {
                Text("Check-ins open on the start date.").foregroundStyle(.secondary)
            } else if g.kind == .project {
                ForEach(g.steps ?? []) { s in
                    let done=g.entries.contains{$0.id==s.id}
                    Button { step(s,done) } label:{Label(s.title,systemImage:done ? "checkmark.circle.fill":"circle")}
                }
            } else {
                Button(g.kind.binary ? (p.done ? "Undo Check-In":"Check In"):"Log Activity") {m.log(g)}
                if g.kind == .daily {Button("Add a Past Activity"){m.open(.log(g,nil,m.now))}}
            }
            Section(header: Text("Activity").textCase(nil)) {
                ForEach(m.logs.filter{$0.goal.id==g.id || $0.goal.parent==g.id}){LogRow(item:$0)}
            }
            Section {
                if g.paused(on:m.now) {Button("Resume"){var changed=g; changed.archived=false;changed.resume=nil;m.save(changed)}}
                else {
                    DisclosureGroup("Pause") {
                        DatePicker("Until",selection:Binding(get:{until},set:{selectedResume=$0}),in:m.now...,displayedComponents:.date)
                        Button("Pause Until Selected Date") {var changed=g;changed.resume=Calendar.local.startOfDay(for:until);m.save(changed)}
                        Button("Until I’m ready") {var changed=g;changed.resume = .distantFuture;m.save(changed)}
                    }
                    Button("Archive"){var changed=g;changed.archived=true;m.save(changed)}
                }
            }
        }.navigationTitle(g.title).toolbar{Button("Edit"){m.open(.plan(g))}}
    }
    func step(_ s:Milestone,_ done:Bool) {
        var updated=g
        let event=Activity(id:s.id,day:Activity.key(m.now),amount:1,note:s.title)
        if done ? updated.remove(s.id) : updated.upsert(event,now:m.now) {
            m.save(updated,activity:true,deleted:g.entries.first{$0.id==s.id})
        }
    }
}
struct Pace:View {
    @EnvironmentObject var m:Store
    @State var g:Goal
    private enum Strategy: Hashable {case even, recovery, custom}
    @State private var choice:Strategy?
    var body:some View {
        let p=m.status(g)
        let recoveryActive = g.rateUntil != nil && g.displayRate(on:m.now) != nil && !p.catchUp.isEmpty
        let selected = choice ?? (recoveryActive ? .recovery : g.displayRate(on:m.now) == nil ? .even : .custom)
        Form {
            Text(m.caption(g))
            Picker("Pace",selection:Binding(get:{selected},set:{choice=$0})) {
                Text("Spread Evenly · "+p.pace).tag(Strategy.even)
                if !p.catchUp.isEmpty {Text("Four-Week Catch-Up · "+p.catchUp).tag(Strategy.recovery)}
                Text("Custom Pace").tag(Strategy.custom)
            }.pickerStyle(.inline)
            if selected == .custom {
                TextField("Amount per "+(g.period ?? "week"),value:$g.rate,format:.number).decimalEntry()
            }
            Button("Change Target or Deadline"){m.open(.plan(g))}
        }.navigationTitle("Adjust My Plan")
        .editorToolbar(canSave: selected != .custom || (g.rate ?? 0)>0) {
            if choice == nil, let original=m.goal(g.id), original.rate == g.rate {
                m.route=nil
                return
            }
            switch selected {
            case .even:
                g.rate=nil
                g.rateUntil=nil
            case .recovery:
                g.rate=Decimal(string:p.catchUp,locale:Locale(identifier:"en_US_POSIX"))
                g.rateUntil=Calendar.local.date(byAdding:.day,value:28,to:m.now)
            case .custom:
                g.rateUntil=nil
            }
            m.save(g)
        }
    }
}

private struct GoalIconPicker: View {
    @Binding var goal: Goal
    @Environment(\.dismiss) private var dismiss
    @ScaledMetric(relativeTo:.caption) private var cellWidth: CGFloat = 74

    private func choose(_ icon: GoalIcon) {
        goal.art = icon.key
        dismiss()
    }

    var body: some View {
        let suggested = GoalIcons.shared.resolve(key:nil, title:goal.title)
        let current = goal.displayIcon.key
        ScrollView {
            VStack(alignment:.leading, spacing:20) {
                Button { choose(suggested) } label: {
                    HStack {
                        Art(name:suggested.key)
                        Text("Use Suggested Icon")
                        Spacer()
                        Image(systemName:"arrow.counterclockwise")
                    }.padding(.horizontal,12).frame(minHeight:52)
                }
                .accessibilityValue(suggested.label)
                LazyVGrid(columns:[GridItem(.adaptive(minimum:cellWidth), spacing:8)], spacing:12) {
                    ForEach(GoalIcons.shared.choices, id:\.key) { icon in
                        let selected = icon.key == current
                        Button { choose(icon) } label: {
                            VStack(spacing:8) {
                                Image(icon.key).resizable().scaledToFit().frame(width:40,height:40)
                                Text(icon.label).font(.caption).foregroundStyle(.primary)
                            }
                            .frame(maxWidth:.infinity, minHeight:84)
                            .background(.tint.opacity(selected ? 0.12 : 0), in:RoundedRectangle(cornerRadius:14))
                            .overlay {
                                RoundedRectangle(cornerRadius:14).stroke(.tint, lineWidth:selected ? 2 : 0)
                            }
                            .overlay(alignment:.topTrailing) {
                                if selected { Image(systemName:"checkmark.circle.fill").foregroundStyle(.tint).padding(3) }
                            }
                            .contentShape(Rectangle())
                        }
                        .buttonStyle(.plain)
                        .accessibilityLabel(icon.label)
                        .accessibilityAddTraits(selected ? .isSelected : [])
                    }
                }
            }.padding()
        }
        .navigationTitle("Goal Icon")
        .inlineTitle()
    }
}
