import SwiftUI
import UserNotifications
import DearCore

enum Destination {
    case settings, pins, plan(Goal), detail(UUID), log(Goal,Activity?,Date), history(Date?), celebrate(Goal), memory(Memory), square(Int), pace(Goal)
}
struct Route:Identifiable { let id=UUID(); var destination:Destination }
struct Logged:Identifiable {
    let goal:Goal
    let activity:Activity
    var id:UUID { activity.id }
}
@MainActor final class Store:ObservableObject {
    #if os(macOS)
    let repository = Repository(file:URL(fileURLWithPath:ProcessInfo.processInfo.environment["DD_TEST_ROOT"] ?? URL.applicationSupportDirectory.appending(path:"DearDecemberHost").path).appending(path:"Journal/local.json"))
    #else
    let repository = Repository(file:.applicationSupportDirectory.appending(path:"Journal/local.json"))
    #endif
    @Published var journal = Journal()
    @Published var journalIdentity = UUID()

    /// Use the same protected atomic write for both restore and erasure.
    func replaceJournal(with replacement: Journal?) {
        guard change({ $0 = replacement ?? Journal() }) else { return }
        undo = nil
        route = nil
        tab = 0
        ready = true
        welcome = !journal.started
        journalIdentity = UUID()
        let defaults = UserDefaults.standard
        defaults.removeObject(forKey: "dailyBannerSelection")
        defaults.removeObject(forKey: "debugClockOffset")
        refreshClock()
        #if os(iOS)
        UNUserNotificationCenter.current().removeAllDeliveredNotifications()
        #endif
        reconcile(prompt: journal.planningReminder == true || goals.contains { $0.reminder != nil })
    }
    @Published var ready = false
    @Published var welcome = false
    @Published var route:Route?
    @Published var tab = 0
    @Published var issue = ""
    @Published var undo:Logged?
    @Published private(set) var now = Date.now
    private var offset:TimeInterval {
        #if DEBUG
        UserDefaults.standard.double(forKey:"debugClockOffset")
        #else
        0
        #endif
    }
    private var boundary:Task<Void,Never>?
    func refreshClock() {
        now = Date.now.addingTimeInterval(offset)
        boundary?.cancel()
        // Refresh a visible greeting even when the app stays open across a time boundary.
        guard let next = Calendar.local.dateInterval(of:.hour,for:now)?.end else {return}
        let previous = now
        let delay = max(1,next.timeIntervalSince(now)+0.1)
        boundary = Task { [weak self] in
            do { try await Task.sleep(nanoseconds:UInt64(delay * 1_000_000_000)) }
            catch { return }
            self?.boundary = nil
            self?.refreshClock()
            if let self, !Calendar.local.isDate(previous, inSameDayAs:self.now) { self.reconcile() }
        }
    }
    #if DEBUG
    func setClock(_ date:Date?) {
        UserDefaults.standard.set(date?.timeIntervalSinceNow ?? 0,forKey:"debugClockOffset")
        refreshClock()
        reconcile()
    }
    #endif
    @Published var permissionDenied = false
    var goals:[Goal] { journal.goals }
    var pins:[UUID] { journal.pins ?? [] }
    var logs:[Logged] {
        goals.flatMap { g in g.entries.map { Logged(goal:g,activity:$0) } }.sorted { $0.activity.day > $1.activity.day }
    }
    func goal(_ id:UUID?) -> Goal? { goals.first { $0.id == id } }
    func open(_ destination:Destination) {
        if case .log(let goal,_,let date) = destination, goal.upcoming(date) || goal.upcoming(now) {
            issue = "This goal starts next year."
            return
        }
        issue = ""
        route = Route(destination:destination)
    }
    func load() {
        do {
            journal = try repository.load()
            ready = true
            welcome = !journal.started
            refreshClock()
            reconcile()
        } catch { ready = false }
    }
    @discardableResult func change(_ action:(inout Journal)->Void) -> Bool {
        var next = journal
        action(&next)
        do {
            try repository.save(next)
            journal = next
            issue = ""
            return true
        } catch { issue = "Save failed. Check storage and try again."; return false }
    }
    func save(_ g:Goal,activity:Bool=false,deleted:Activity?=nil) {
        let was = goal(g.id)
        let newlyDone = activity && g.kind != .daily && !(was.map { status($0).done } ?? false)
        guard change({ next in
            next.started = true
            if let i = next.goals.firstIndex(where:{$0.id==g.id}) { next.goals[i] = g }
            else {
                next.goals.append(g)
                var p = next.pins ?? []
                if p.count<3 && !g.upcoming(now) { p.append(g.id) }
                next.pins = p
            }
            if g.paused(on:now) || g.upcoming(now) { next.pins?.removeAll{$0==g.id} }
        }) else { return }
        if was == nil { tab = g.upcoming(now) ? 1 : 0; welcome = false }
        undo = deleted.map { Logged(goal:g,activity:$0) }
        route = nil
        if newlyDone && status(g).done && deleted == nil { open(.celebrate(g)) }
        reconcile(prompt:g.reminder != nil && was?.reminder != g.reminder)
    }
    func restore() {
        guard let prior = undo, var g = goal(prior.goal.id), g.upsert(prior.activity,now:now) else { issue="Unable to restore this entry.";return }
        save(g)
    }
    func log(_ g:Goal,on date:Date? = nil) {
        let selected = date ?? now
        guard !g.upcoming(selected), Activity.key(selected) <= Activity.key(now) else { return }
        var copy = g
        if g.kind.binary {
            let prior = g.entries.first { g.kind == .once || $0.day == Activity.key(selected) }
            if g.kind == .once, let prior, prior.day > Activity.key(selected) {
                open(.log(g,prior,prior.date ?? now))
                return
            }
            let ok = g.kind == .once && prior != nil ? copy.remove(prior!.id) : copy.toggle(selected)
            if ok { save(copy,activity:true,deleted:prior) }
        } else if g.kind == .project { open(.detail(g.id)) }
        else { open(.log(g,nil,selected)) }
    }
    private var refreshTask:Task<Void,Never>?
    func reconcile(prompt:Bool=false) {
        #if os(iOS)
        let previous = refreshTask
        previous?.cancel()
        refreshTask = Task {
            // Let in-flight additions finish before clearing stale requests.
            await previous?.value
            guard !Task.isCancelled else { return }
            let center = UNUserNotificationCenter.current()
            var state = await center.notificationSettings().authorizationStatus
            if prompt && state == .notDetermined {
                _ = try? await center.requestAuthorization(options:[.alert,.sound])
                state = await center.notificationSettings().authorizationStatus
            }
            guard !Task.isCancelled else {return}
            permissionDenied = state == .denied && (journal.planningReminder == true || goals.contains{$0.reminder != nil})
            center.removeAllPendingNotificationRequests()
            guard state == .authorized || state == .provisional else { return }
            if let fire = journal.nextPlanningReminder(after:now,shiftedClock:offset != 0) {
                let content = UNMutableNotificationContent()
                content.title = "Dear December"
                content.body = "What would you like to work toward next year? Start with one goal."
                content.sound = .default
                let match = Calendar.local.dateComponents([.year,.month,.day,.hour,.minute],from:fire)
                let trigger = UNCalendarNotificationTrigger(dateMatching:match,repeats:false)
                let request = UNNotificationRequest(identifier:"december-planning",content:content,trigger:trigger)
                do { try await center.add(request) }
                catch { if !Task.isCancelled { issue="Couldn’t schedule the December reminder. Try again in Preferences." } }
            }
            var requests:[(Date,Goal)] = []
            for g in goals where g.archived != true {
                guard let time = g.reminder else { continue }
                let complete = status(g).done
                if complete && ![.daily,.weekly,.monthly].contains(g.kind) {continue}
                let hm = Calendar.local.dateComponents([.hour,.minute],from:time)
                var start = max(now,g.resume ?? Date.distantPast,(g.startDate ?? Date.distantPast).addingTimeInterval(-1))
                if complete {
                    let unit:Calendar.Component = g.kind == .monthly ? .month : g.kind == .weekly ? .weekOfYear : .day
                    start = max(start, Calendar.local.dateInterval(of:unit,for:now)!.end.addingTimeInterval(-1))
                }
                for _ in 0..<32 {
                    guard let fire = Calendar.local.nextDate(after:start,matching:hm,matchingPolicy:.nextTime),fire <= (g.deadline ?? .distantFuture) else { break }
                    requests.append((fire,g))
                    start=fire
                }
            }
            for (fire,g) in requests.sorted(by:{$0.0<$1.0}).prefix(60) {
                guard !Task.isCancelled else {return}
                let content = UNMutableNotificationContent()
                content.title = "Dear December"
                content.body = "Take a moment to check in."
                content.sound = .default
                let match = Calendar.local.dateComponents([.year,.month,.day,.hour,.minute],from:fire.addingTimeInterval(-offset))
                let trigger = UNCalendarNotificationTrigger(dateMatching:match,repeats:false)
                try? await center.add(UNNotificationRequest(identifier:g.id.uuidString+Activity.key(fire),content:content,trigger:trigger))
            }
        }
        #endif
    }
}
extension Store {
    func records(_ g: Goal) -> [ActivityRecord] {
        var entries = g.entries
        for child in goals where child.parent == g.id && child.kind == .target {
            entries += child.entries
        }
        return entries.map(\.record)
    }
    func status(_ g:Goal,on date:Date? = nil) -> PlanProgress {
        let selected = date ?? now
        let projection = max(g.startDate ?? Date.distantPast,selected)
        let day = Activity.key(projection)
        let beforeStart = g.upcoming(selected)
        var total = "0"
        if !beforeStart, let source = goal(g.source), source.kind == .target {
            total = Planner.shared.progress(plan:source.spec(on:selected),records:records(source),today:day,sourceTotal:"0").value
        }
        return Planner.shared.progress(plan:g.spec(on:projection),records:beforeStart ? [] : records(g),today:day,sourceTotal:total)
    }
    func rank(_ g:Goal) -> Int32 {
        Planner.shared.priority(pinned:pins.contains(g.id),due:g.deadline.map(Activity.key) ?? "",reminder:g.reminder?.formatted(date:.omitted,time:.shortened) ?? "",today:Activity.key(now))
    }
    func caption(_ g:Goal,on date:Date? = nil) -> String {
        if g.upcoming(date ?? now), let start=g.startDate {return "Starts " + start.formatted(date:.abbreviated,time:.omitted)}
        let p = status(g,on:date)
        switch g.kind {
        case .daily,.once: return p.done ? "Completed" : g.kind.rawValue
        case .project: return "\(p.value) of \(p.target) steps"
        case .limit:
            let remaining = (g.target ?? 0) - (Decimal(string:p.value) ?? 0)
            return "\(p.value) \(g.unit) spent · \(abs(remaining).formatted()) \(remaining < 0 ? "over" : "left")"
        case .linked where p.target == "0": return "Waiting for linked activity"
        default: return "\(p.value) of \(p.target) \(g.unit)"
        }
    }
}

struct DebugClockPanel:View {
    @ObservedObject var store:Store
    var body:some View {
        #if DEBUG
        Section(header: Text("Debug Clock").textCase(nil)) {
            DatePicker("App date and time",selection:Binding(
                get:{store.now},set:{store.setClock($0)}
            ))
            Button("Reset to Device Time") {store.setClock(nil)}
            Text("Only the app clock changes. Entries saved during testing stay in your journal.")
                .font(.footnote)
        }
        #else
        EmptyView()
        #endif
    }
}

struct PlanningYear:View {
    @Binding var goal:Goal
    let now:Date
    var body:some View {
        if goal.entries.isEmpty {
            let current = Calendar.local.component(.year,from:now)
            Picker("Plan for", selection:Binding(
                get:{Calendar.local.component(.year,from:goal.startDate ?? now)},
                set:{goal.planFor($0,now:now)}
            )) {
                Text(String(current)).tag(current)
                Text(String(current+1)).tag(current+1)
            }
            if goal.upcoming(now), let start=goal.startDate {
                Text("Starts " + start.formatted(date:.long,time:.omitted) + ". Find it in Goals until then.")
                    .font(.footnote)
            }
        }
    }
}
