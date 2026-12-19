import Foundation
import DearCore

struct Activity: Codable, Identifiable {
    var id = UUID()
    var day: String
    var amount: Decimal
    var note = ""
    var record: ActivityRecord {
        ActivityRecord(id: id.uuidString, day: day, amount: NSDecimalNumber(decimal: amount).stringValue, note: note)
    }
    var date: Date? {
        let parts = day.split(separator: "-").compactMap { Int($0) }
        guard parts.count == 3 else { return nil }
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = .autoupdatingCurrent
        return calendar.date(from: DateComponents(year: parts[0], month: parts[1], day: parts[2], hour: 12))
    }
    static func key(_ date: Date) -> String {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = .autoupdatingCurrent
        let parts = calendar.dateComponents([.year,.month,.day], from: date)
        return String(format: "%04d-%02d-%02d", parts.year!, parts.month!, parts.day!)
    }
}
struct Goal: Codable, Identifiable {
    var id = UUID()
    var title: String
    var art: String
    var displayIcon: GoalIcon { GoalIcons.shared.resolve(key:art,title:title) }
    var target: Decimal?
    var unit: String
    var sessions = 0
    var entries = [Activity]()
    var type:Kind?
    var kind:Kind { type ?? (target == nil ? .daily : .target) }
    var cat:String?
    var parent, source: UUID?
    var initial, rate:Decimal?
    var period:String?
    var reminder, deadline, resume: Date?
    var startDate: Date?
    func upcoming(_ day:Date) -> Bool {
        guard let startDate else {return false}
        return Activity.key(day) < Activity.key(startDate)
    }
    mutating func planFor(_ year:Int,now:Date) {
        let c = Calendar.local
        let current = c.component(.year,from:now)
        guard entries.isEmpty, year == current || year == current + 1,
              let start = c.date(from:DateComponents(year:year,month:1,day:1)) else {return}
        startDate = year == current ? nil : start
        deadline = Calendar.endOfYear(start)
        rate = nil
        rateUntil = nil
    }
    var rateUntil:Date?
    func displayRate(on date:Date) -> String? { (rateUntil ?? Date.distantFuture) > date ? rate?.formatted():nil }
    var archived:Bool?
    func paused(on date:Date) -> Bool { archived == true || (resume ?? Date.distantPast) > date }
    var steps:[Milestone]?
    var reward:String?
    func spec(on date:Date) -> PlanSpec {
        let val = kind == .project ? String(steps?.count ?? 0) : (target ?? 1).canonical
        return PlanSpec(kind:kind.code,unit:unit,target:val,initial:(initial ?? 0).canonical,
                        end:Activity.key(deadline ?? Calendar.endOfYear(date)),period:period ?? "week",
                        sessions:Int32(clamping:sessions),factor:(target ?? 1).canonical)
    }
    private var records: [ActivityRecord] { entries.map { $0.record } }
    func progress(_ now: Date) -> ProgressSummary {
        GoalEngine.shared.summary(records: records, today: Activity.key(now), target: NSDecimalNumber(decimal: target ?? 1).stringValue)
    }
    // Retain the existing UUIDs and decimal storage. Fail closed if bridging fails.
    private mutating func apply(_ updated: [ActivityRecord]) -> Bool {
        let mapped = updated.compactMap { item -> Activity? in
            guard let id = UUID(uuidString: item.id),
                  let value = Decimal(string: item.amount, locale: Locale(identifier:"en_US_POSIX")) else { return nil }
            return Activity(id: id, day: item.day, amount: value, note: item.note)
        }
        guard mapped.count == updated.count else { return false }
        entries = mapped
        return true
    }
    @discardableResult mutating func toggle(_ now: Date) -> Bool {
        let updated = GoalEngine.shared.toggle(records: records, today: Activity.key(now), id: UUID().uuidString)
        return updated.count != entries.count && apply(updated)
    }
    mutating func upsert(_ entry: Activity, now: Date = .now) -> Bool {
        if let startDate, entry.day < Activity.key(startDate) { return false }
        let updated = GoalEngine.shared.upsert(records: records, entry: entry.record, today: Activity.key(now), habit: kind == .daily)
        guard let accepted = updated.first(where: { $0.id == entry.id.uuidString }),
              accepted.day == entry.day, accepted.note == entry.note,
              Decimal(string: accepted.amount, locale: Locale(identifier:"en_US_POSIX")) == entry.amount else { return false }
        return apply(updated)
    }
    mutating func remove(_ id: UUID) -> Bool {
        let updated = GoalEngine.shared.remove(records: records, id: id.uuidString)
        return updated.count < entries.count && apply(updated)
    }
    static func pendingFirst(_ ranked:[Goal], finished:(Goal) -> Bool) -> [Goal] {
        var pending:[Goal] = []
        var done:[Goal] = []
        for goal in ranked {
            if finished(goal) {done.append(goal)} else {pending.append(goal)}
        }
        return pending + done
    }
    static func suggest(_ title: String, now:Date = .now) -> Goal {
        let plan = Planner.shared.suggest(text:title,today: Activity.key(now))
        let art = GoalEngine.shared.suggest(text:title).art
        let k = Kind.allCases.first { $0.code == plan.kind } ?? .daily
        let value = Decimal(string: plan.target,locale:Locale(identifier:"en_US_POSIX"))
        var g = Goal(title:title,art:art,target:k == .daily ? nil : value,unit:plan.unit,sessions:Int(plan.sessions))
        let components = Calendar.local.dateComponents([.year,.month],from:now)
        if let year=components.year, let month=components.month {
            let planned=Season.shared.planningYear(year:Int32(year),month:Int32(month))
            if Int(planned) != year { g.planFor(Int(planned),now:now) }
        }
        g.type = k
        g.period = plan.period
        g.cat = art == "shoe" || art == "water" ? "Health" : "Personal"
        if k == .project {
            let labels = title.lowercased().contains("portfolio") ? ["Choose my best work","Write case studies","Publish my portfolio"] : ["Research options","Make a plan","Complete the final step"]
            g.steps = labels.map { Milestone(title:$0) }
        }
        return g
    }
}
extension Kind {
    var code:String { String(describing:self) }
}
struct ArchivedLetter: Codable, Identifiable {
    let id: UUID
    let year: Int
    let opened: Date
    let body: String
}

struct Journal: Codable {
    var version = 1
    var started = false
    var letter: String?
    var goals = [Goal]()
    var pins:[UUID]?
    var board:[String:Square]?
    var memories:[Memory]?
    var sealed:Date?
    var sealedYear:Int?
    var archive:[ArchivedLetter]?
    var planningReminder:Bool?

    func needsPlan(on date:Date) -> Bool {
        let c = Calendar.local
        guard c.component(.month,from:date) == 12 else { return false }
        let year = Self.planningYear(on:date)
        return !goals.contains { goal in
            guard goal.archived != true, let start = goal.startDate else { return false }
            return c.component(.year,from:start) == year
        }
    }
    func nextPlanningReminder(after date:Date, shiftedClock:Bool) -> Date? {
        guard planningReminder == true, !shiftedClock else { return nil }
        let match = DateComponents(month:12,day:1,hour:9,minute:0)
        guard let fire = Calendar.local.nextDate(after:date,matching:match,matchingPolicy:.nextTime),
              needsPlan(on:fire) else { return nil }
        return fire
    }

    static func planningYear(on date:Date) -> Int {
        let c = Calendar.local
        return Int(Season.shared.planningYear(year:Int32(c.component(.year,from:date)),month:Int32(c.component(.month,from:date))))
    }
    static func december(_ year:Int) -> Date {
        Calendar.local.date(from:DateComponents(year:year,month:12,day:1))!
    }
    // Old journals saved a December 31 deadline. Keep the intended year and
    // calculate local midnight afresh so travelling never reveals a letter early.
    var opening: Date? {
        guard let sealed else { return nil }
        return Self.december(sealedYear ?? Calendar.local.component(.year,from:sealed))
    }
    mutating func seal(on date:Date) {
        guard sealed == nil, let letter, !letter.trimmingCharacters(in:.whitespacesAndNewlines).isEmpty else { return }
        let year = Self.planningYear(on:date)
        sealedYear = year
        sealed = Self.december(year)
    }
    mutating func unseal(on date:Date) {
        guard let opening, date >= opening, let letter else { return }
        let year = Calendar.local.component(.year,from:opening)
        let item = ArchivedLetter(id:UUID(),year:year,opened:date,body:letter)
        archive = [item] + (archive ?? [])
        self.letter = nil
        sealed = nil
        sealedYear = nil
    }
    var name, theme:String?
    var landscape: String?
    var showLandscape: Bool?
}
struct Repository {
    let file: URL
    func load() throws -> Journal {
        guard FileManager.default.fileExists(atPath:file.path) else { return Journal() }
        let data = try JSONDecoder().decode(Journal.self, from: Data(contentsOf:file))
        guard data.version == 1 else { throw CocoaError(.fileReadCorruptFile) }
        return data
    }
    func save(_ data: Journal) throws {
        var folder = file.deletingLastPathComponent()
        try FileManager.default.createDirectory(at:folder,withIntermediateDirectories:true)
        var options = URLResourceValues()
        options.isExcludedFromBackup = true
        try folder.setResourceValues(options)
        let json = try JSONEncoder().encode(data)
        #if os(iOS)
        try json.write(to:file,options:[.atomic,.completeFileProtection])
        #else
        try json.write(to:file,options:.atomic)
        #endif
    }
}

enum Kind:String,CaseIterable,Codable {
    case daily="Daily habit", weekly="Weekly routine", monthly="Monthly routine", target="Amount by date", limit="Monthly limit", once="One-off", project="Project", measure="Measurement", linked="Linked amount"
    var numeric:Bool { [.target,.limit,.measure,.linked].contains(self) }
    var binary:Bool { [.daily,.once].contains(self) }
}
struct Milestone:Codable,Identifiable { var id = UUID(); var title:String }
struct Memory:Codable,Identifiable { var id = UUID(); var title:String; var text:String; var created = Date.now }
struct Square:Codable { var title = ""; var goal:UUID?; var done = false }
extension Calendar {
    static var local:Calendar {
        var c = Calendar(identifier:.gregorian)
        c.timeZone = .autoupdatingCurrent
        c.firstWeekday = 2
        return c
    }
    static func endOfYear(_ now:Date) -> Date {
        local.dateInterval(of:.year,for:now)!.end.addingTimeInterval(-1)
    }
}
extension Decimal {
    var canonical:String { NSDecimalNumber(decimal:self).stringValue }
}

/// The envelope identifies the native schema before any journal is replaced.
struct JournalBackup: Codable {
    let format: String
    let version: Int
    let platform: String
    let journal: Journal
    static let limit = 16 * 1024 * 1024

    enum Failure: LocalizedError {
        case tooLarge, incompatible, invalid
        var errorDescription: String? {
            switch self {
            case .tooLarge: return "Backups can be up to 16 MiB."
            case .incompatible: return "Choose a version 1 Dear December backup from an iPhone or iPad."
            case .invalid: return "The journal contains missing or invalid information."
            }
        }
    }

    static func export(_ journal: Journal) throws -> Data {
        try validate(journal)
        let file = Self(format: "dear-december", version: 1, platform: "ios", journal: journal)
        let data = try JSONEncoder().encode(file)
        guard data.count <= limit else { throw Failure.tooLarge }
        return data
    }

    static func read(_ url: URL) throws -> Journal {
        let scoped = url.startAccessingSecurityScopedResource()
        defer { if scoped { url.stopAccessingSecurityScopedResource() } }
        let file = try FileHandle(forReadingFrom: url)
        defer { try? file.close() }
        var data = Data()
        while let chunk = try file.read(upToCount: 65536), !chunk.isEmpty {
            guard chunk.count <= limit - data.count else { throw Failure.tooLarge }
            data.append(chunk)
        }
        return try decode(data)
    }

    static func decode(_ data: Data) throws -> Journal {
        guard data.count <= limit else { throw Failure.tooLarge }
        guard let file = try? JSONDecoder().decode(Self.self, from: data),
              file.format == "dear-december", file.version == 1, file.platform == "ios"
        else { throw Failure.incompatible }
        try validate(file.journal)
        return file.journal
    }

    private static func validate(_ journal: Journal) throws {
        func check(_ condition: Bool) throws {
            if !condition { throw Failure.invalid }
        }
        func valid(_ date: Date) -> Bool {
            date >= Date.distantPast && date <= Date.distantFuture
        }
        try check(journal.version == 1 && journal.started)
        let ids = Set(journal.goals.map(\.id))
        try check(ids.count == journal.goals.count)
        let pins = journal.pins ?? []
        try check(Set(pins).count == pins.count && Set(pins).isSubset(of: ids))
        let targets = Set(journal.goals.filter { $0.kind == .target }.map(\.id))
        var entries = Set<UUID>()
        for g in journal.goals {
            try check(!g.title.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
            try check((0...99).contains(g.sessions))
            try check([g.startDate,g.deadline,g.reminder,g.resume,g.rateUntil].compactMap { $0 }.allSatisfy(valid))
            for link in [g.parent,g.source].compactMap({ $0 }) {
                try check(link != g.id && targets.contains(link))
            }
            if g.kind == .linked { try check(g.source != nil) }
            if g.kind.numeric || g.kind == .weekly || g.kind == .monthly {
                guard let target = g.target else { throw Failure.invalid }
                try check(target > 0 || (target == 0 && g.kind == .limit))
            }
            let steps = g.steps ?? []
            try check(Set(steps.map(\.id)).count == steps.count)
            if g.kind == .project { try check(!steps.isEmpty) }
            for entry in g.entries {
                try check(entries.insert(entry.id).inserted && entry.amount > 0)
                guard entry.day.utf8.count == 10, let date = entry.date,
                      Activity.key(date) == entry.day else { throw Failure.invalid }
            }
        }
        for (key, tile) in journal.board ?? [:] {
            try check((0..<9).contains(Int(key) ?? -1))
            if let goal = tile.goal { try check(ids.contains(goal)) }
        }
        if let date = journal.sealed {
            try check(valid(date) && journal.letter != nil)
        }
        if let year = journal.sealedYear {
            try check(journal.sealed != nil && (1...9999).contains(year))
        }
        let archive = journal.archive ?? []
        try check(Set(archive.map(\.id)).count == archive.count)
        try check(archive.allSatisfy { valid($0.opened) && (1...9999).contains($0.year) })
        let memories = journal.memories ?? []
        try check(Set(memories.map(\.id)).count == memories.count && memories.allSatisfy { valid($0.created) })
    }
}
