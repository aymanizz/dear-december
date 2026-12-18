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
    @Published var ready = false
    @Published var welcome = false
    @Published var route:Route?
    @Published var tab = 0
    @Published var issue = ""
    @Published var undo:Logged?
    @Published var now = Date.now
    @Published var permissionDenied = false
    var goals:[Goal] { journal.goals }
    var pins:[UUID] { journal.pins ?? [] }
    var logs:[Logged] {
        goals.flatMap { g in g.entries.map { Logged(goal:g,activity:$0) } }.sorted { $0.activity.day > $1.activity.day }
    }
    func goal(_ id:UUID?) -> Goal? { goals.first { $0.id == id } }
    func open(_ destination:Destination) { issue = ""; route = Route(destination:destination) }
    func load() {
        do {
            journal = try repository.load()
            ready = true
            welcome = !journal.started
            now = .now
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
                if p.count<3 { p.append(g.id) }
                next.pins = p
            }
            if g.paused { next.pins?.removeAll{$0==g.id} }
        }) else { return }
        if was == nil { tab = 0; welcome = false }
        undo = deleted.map { Logged(goal:g,activity:$0) }
        route = nil
        if newlyDone && status(g).done && deleted == nil { open(.celebrate(g)) }
        reconcile(prompt:g.reminder != nil && was?.reminder != g.reminder)
    }
    func restore() {
        guard let prior = undo, var g = goal(prior.goal.id), g.upsert(prior.activity) else { issue="Unable to restore this entry.";return }
        save(g)
    }
    func log(_ g:Goal) {
        var copy = g
        if g.kind.binary {
            let prior = g.entries.first { g.kind == .once || $0.day == Activity.key(.now) }
            let ok = g.kind == .once && prior != nil ? copy.remove(prior!.id) : copy.toggle(.now)
            if ok { save(copy,activity:true,deleted:prior) }
        } else if g.kind == .project { open(.detail(g.id)) }
        else { open(.log(g,nil,.now)) }
    }
    private var refreshTask:Task<Void,Never>?
    func reconcile(prompt:Bool=false) {
        #if os(iOS)
        refreshTask?.cancel()
        refreshTask = Task {
            let center = UNUserNotificationCenter.current()
            var state = await center.notificationSettings().authorizationStatus
            if prompt && state == .notDetermined {
                _ = try? await center.requestAuthorization(options:[.alert,.sound])
                state = await center.notificationSettings().authorizationStatus
            }
            guard !Task.isCancelled else {return}
            permissionDenied = state == .denied && goals.contains{$0.reminder != nil}
            center.removeAllPendingNotificationRequests()
            guard state == .authorized || state == .provisional else { return }
            var requests:[(Date,Goal)] = []
            for g in goals where g.archived != true {
                guard let time = g.reminder else { continue }
                let complete = status(g).done
                if complete && ![.daily,.weekly,.monthly].contains(g.kind) {continue}
                let hm = Calendar.local.dateComponents([.hour,.minute],from:time)
                var start = max(Date.now,g.resume ?? Date.distantPast)
                if complete {
                    let unit:Calendar.Component = g.kind == .monthly ? .month : g.kind == .weekly ? .weekOfYear : .day
                    start = max(start, Calendar.local.dateInterval(of:unit,for:.now)!.end.addingTimeInterval(-1))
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
                let match = Calendar.local.dateComponents([.year,.month,.day,.hour,.minute],from:fire)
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
    func status(_ g:Goal) -> PlanProgress {
        let day = Activity.key(now)
        var total = "0"
        if let source = goal(g.source), source.kind == .target {
            total = Planner.shared.progress(plan:source.spec,records:records(source),today:day,sourceTotal:"0").value
        }
        return Planner.shared.progress(plan:g.spec,records:records(g),today:day,sourceTotal:total)
    }
    func rank(_ g:Goal) -> Int32 {
        Planner.shared.priority(pinned:pins.contains(g.id),due:g.deadline.map(Activity.key) ?? "",reminder:g.reminder?.formatted(date:.omitted,time:.shortened) ?? "",today:Activity.key(now))
    }
    func caption(_ g:Goal) -> String {
        let p = status(g)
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
