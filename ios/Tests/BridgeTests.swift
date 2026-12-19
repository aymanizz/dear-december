import XCTest
#if os(iOS)
import UIKit
#endif
import DearCore
@testable import DearDecember

final class BridgeTests: XCTestCase {
    func testDecemberDefaultsAreReversible() throws {
        let november = try XCTUnwrap(Activity(day:"2026-11-30",amount:1).date)
        let december = try XCTUnwrap(Activity(day:"2026-12-01",amount:1).date)
        for wish in ["Drink water","Exercise three times a week","Read 12 books","Build a portfolio"] {
            let existing = Goal.suggest(wish,now:november)
            var future = Goal.suggest(wish,now:december)
            XCTAssertNil(existing.startDate)
            XCTAssertEqual(Activity.key(try XCTUnwrap(future.startDate)), "2027-01-01")
            XCTAssertEqual(future.spec(on:december).end,"2027-12-31")
            future.planFor(2026,now:december)
            XCTAssertNil(future.startDate)
            XCTAssertEqual(future.spec(on:december).end,existing.spec(on:december).end)
        }
    }

    func testFocusPreservesPriorityAndReordersOnUndo() {
        var pinned = Goal.suggest("Run 250 miles",now:now)
        let pending = Goal.suggest("Walk daily",now:now)
        let completed = Goal.suggest("Read 12 books",now:now)
        let event = Activity(day:Activity.key(now),amount:4)
        func order(_ day:String) -> [UUID] {
            Goal.pendingFirst([pinned,pending,completed]) { goal in
                goal.id == completed.id || goal.entries.contains { $0.day == day }
            }.map { $0.id }
        }
        XCTAssertTrue(pinned.upsert(event,now:now))
        XCTAssertEqual(order(event.day),[pending.id,pinned.id,completed.id])
        XCTAssertEqual(order("2027-04-14"),[pinned.id,pending.id,completed.id])
        XCTAssertTrue(pinned.remove(event.id))
        XCTAssertEqual(order(event.day),[pinned.id,pending.id,completed.id])
    }

    func testLandscapeChoiceAndVisibilitySurviveReload() throws {
        let legacy = try JSONDecoder().decode(Journal.self, from: Data(#"{"version":1,"started":true,"goals":[]}"#.utf8))
        XCTAssertEqual(Landscapes.shared.resolve(key: legacy.landscape).key, "coastal_escape")
        XCTAssertTrue(legacy.showLandscape ?? true)
        var journal = legacy
        journal.landscape = "japanese_garden"
        journal.showLandscape = false
        let saved = try JSONDecoder().decode(Journal.self, from: JSONEncoder().encode(journal))
        XCTAssertEqual(saved.showLandscape, false)
        XCTAssertEqual(saved.landscape, "japanese_garden")
        #if os(iOS)
        for scene in Landscapes.shared.choices {
            for hour: Int32 in [5, 12, 17, 21] {
                let asset = Landscapes.shared.artwork(key: scene.key, hour: hour)
                XCTAssertNotNil(UIImage(named: asset), asset)
            }
        }
        #endif
    }

    private var now: Date { Activity(day: "2027-04-15", amount: 1).date! }

    func testIconSurvivesRenameAndJournalReload() throws {
        var goal = Goal.suggest("Read 12 books")
        goal.art = "camera"
        goal.title = "Run 250 miles"
        let data = try JSONEncoder().encode(Journal(started:true,goals:[goal]))
        let restored = try JSONDecoder().decode(Journal.self,from:data)
        XCTAssertEqual(restored.goals.first?.displayIcon.key, "camera")
    }

    func testWeeklyCorrectionsAndRelaunch() throws {
        let folder = FileManager.default.temporaryDirectory.appending(path: UUID().uuidString)
        defer { try? FileManager.default.removeItem(at: folder) }
        let repo = Repository(file: folder.appending(path: "local.json"))
        var run = Goal.suggest("Run 250 miles",now:now)
        XCTAssertEqual(run.target, 250)
        var event = Activity(day: "2027-04-15", amount: 4)
        XCTAssertTrue(run.upsert(event, now: now))
        XCTAssertTrue(run.upsert(event, now: now))
        XCTAssertEqual(run.progress(now).sessions, 1)
        XCTAssertEqual(run.progress(now).fraction, 0.016, accuracy: 0.0001)
        event.amount = 6
        event.day = "2027-04-11"
        event.note = "Park loop"
        XCTAssertTrue(run.upsert(event, now: now))
        try repo.save(Journal(started: true, goals: [run]))
        let stored = try repo.load()
        var loaded = try XCTUnwrap(stored.goals.first)
        XCTAssertEqual(loaded.entries.first?.note, event.note)
        XCTAssertEqual(loaded.progress(now).total, "6")
        XCTAssertEqual(loaded.progress(now).sessions, 0)
        XCTAssertTrue(loaded.remove(event.id))
        XCTAssertTrue(loaded.entries.isEmpty)
    }

    func testExistingJournal() throws {
        let legacy = """
        {"version":1,"started":true,"letter":"Hello","goals":[{"title":"Read 12 books","id":"b123b08c-37de-446e-9216-2b734b3d51a1","art":"book","target":12,"unit":"books","sessions":0,"entries":[{"id":"1ff19835-55ca-4823-9ef1-828bc690c1df","day":"2027-04-10","amount":2,"note":"Mysteries"}]}]}
        """
        let journal = try JSONDecoder().decode(Journal.self, from: Data(legacy.utf8))
        XCTAssertEqual(journal.letter, "Hello")
        XCTAssertEqual(journal.goals.first?.progress(now).total, "2")
    }

    func testDailyAndSavings() {
        var water = Goal.suggest("Drink more water")
        XCTAssertNil(water.target)
        XCTAssertTrue(water.toggle(now))
        XCTAssertTrue(water.progress(now).checked)
        XCTAssertFalse(water.upsert(Activity(day: "2027-04-15", amount: 1), now: now))
        XCTAssertFalse(water.upsert(Activity(day: "2027-04-16", amount: 1), now: now))
        XCTAssertTrue(water.toggle(now))
        XCTAssertTrue(water.entries.isEmpty)
        XCTAssertEqual(Goal.suggest("Save £3,000").target, 3000)
    }

    func testV4PlannerAndRoundTrip() throws {
        let weekly = Goal.suggest("Exercise three times a week")
        XCTAssertEqual(weekly.kind, .weekly)
        XCTAssertEqual(weekly.target, 3)
        let source = Goal.suggest("Save £3,000")
        var linked = Goal.suggest("Relax 20 minutes per hour worked")
        linked.source = source.id
        let result = Planner.shared.progress(plan:linked.spec(on:now), records:[], today:"2027-04-15", sourceTotal:"2")
        XCTAssertEqual(result.target,"40")
        let memory = Memory(title:"April",text:"Tried pottery")
        var journal = Journal(started:true,goals:[weekly,source,linked])
        journal.memories = [memory]
        journal.pins = [weekly.id]
        journal.board = ["0":Square(goal:source.id)]
        let saved = try JSONDecoder().decode(Journal.self,from:JSONEncoder().encode(journal))
        XCTAssertEqual(saved.goals.last?.source,source.id)
        XCTAssertEqual(saved.pins?.first,weekly.id)
        XCTAssertEqual(saved.memories?.first?.text,"Tried pottery")
        XCTAssertEqual(saved.board?["0"]?.goal,source.id)
    }

    func testPlanAtYearBoundary() throws {
        let december = try XCTUnwrap(Activity(day:"2026-12-31", amount:1).date)
        let january = try XCTUnwrap(Activity(day:"2027-01-01", amount:1).date)
        var goal = Goal.suggest("Run 250 miles",now:december)
        XCTAssertTrue(goal.upcoming(december))
        XCTAssertEqual(goal.spec(on:december).end,"2027-12-31")
        XCTAssertFalse(goal.upcoming(january))
        XCTAssertFalse(goal.upsert(Activity(day:"2026-12-31",amount:2),now:january))
        XCTAssertTrue(goal.upsert(Activity(day:"2027-01-01",amount:2),now:january))
        let saved = try JSONDecoder().decode(Goal.self,from:JSONEncoder().encode(goal))
        XCTAssertTrue(saved.upcoming(december))
        XCTAssertEqual(saved.progress(january).total,"2")
    }
}

extension BridgeTests {
    func testLetterEmbargoAndArchive() throws {
        let december = Journal.december(2027)
        var journal = Journal()
        journal.letter = "A wish"
        journal.seal(on:december.addingTimeInterval(-1))
        XCTAssertEqual(journal.opening,december)
        journal.unseal(on:december.addingTimeInterval(-1))
        XCTAssertNil(journal.archive)
        journal.unseal(on:december)
        journal.unseal(on:december)
        XCTAssertNil(journal.letter)
        journal.letter = "Another wish"
        journal.seal(on:december)
        let saved = try JSONDecoder().decode(Journal.self,from:JSONEncoder().encode(journal))
        XCTAssertEqual(saved.opening,Journal.december(2028))
        XCTAssertEqual(saved.archive?.map(\.body),["A wish"])
    }

    func testLegacyLetterCanBeOpenedLate() throws {
        var journal = Journal()
        journal.sealed = Calendar.endOfYear(Journal.december(2026))
        journal.letter = "Saved in version one"
        XCTAssertEqual(journal.opening,Journal.december(2026))
        journal.unseal(on:Journal.december(2028))
        XCTAssertEqual(journal.archive?.first?.year,2026)
        XCTAssertEqual(journal.archive?.first?.body,"Saved in version one")
    }
}

extension BridgeTests {
    func testPlanningNudgeAndOptInNotification() {
        let december = Journal.december(2027)
        let november = december.addingTimeInterval(-1)
        let morning = Calendar.local.date(bySettingHour:9,minute:0,second:0,of:december)!
        var journal = Journal()
        XCTAssertFalse(journal.needsPlan(on:november))
        XCTAssertTrue(journal.needsPlan(on:december))
        XCTAssertNil(journal.nextPlanningReminder(after:november,shiftedClock:false))
        journal.planningReminder = true
        XCTAssertEqual(journal.nextPlanningReminder(after:november,shiftedClock:false),morning)
        XCTAssertNil(journal.nextPlanningReminder(after:november,shiftedClock:true))
        journal.goals = [Goal.suggest("Read 12 books",now:december)]
        XCTAssertFalse(journal.needsPlan(on:december))
        XCTAssertNil(journal.nextPlanningReminder(after:november,shiftedClock:false))
        journal.goals[0].archived = true
        XCTAssertTrue(journal.needsPlan(on:december))
        let next = journal.nextPlanningReminder(after:morning,shiftedClock:false)
        XCTAssertEqual(next.map(Activity.key),"2028-12-01")
    }
}

final class BackupTests: XCTestCase {
    private func example() -> Journal {
        var goal = Goal(title: "Running", art: "shoe", target: 100, unit: "miles")
        goal.entries = [Activity(day: "2026-03-02", amount: 3.5, note: "By the river")]
        var j = Journal(started: true, letter: "For December", goals: [goal], pins: [goal.id])
        j.seal(on: Date.now)
        j.board = ["2": Square(goal: goal.id)]
        j.memories = [Memory(title: "Training", text: "First race")]
        j.theme = "Dark"
        return j
    }

    func testRoundTripIncludesSealedLetterAndPreferences() throws {
        let original = example()
        let folder = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString)
        try FileManager.default.createDirectory(at: folder, withIntermediateDirectories: true)
        defer { try? FileManager.default.removeItem(at: folder) }
        let url = folder.appendingPathComponent("copy.json")
        try JournalBackup.export(original).write(to: url)
        let copy = try JournalBackup.read(url)
        let encoder = JSONEncoder()
        encoder.outputFormatting = .sortedKeys
        XCTAssertEqual(try encoder.encode(original), try encoder.encode(copy))
    }

    func testRejectsUnsupportedAndOversizeBackups() throws {
        let data = try JournalBackup.export(example())
        let original = try XCTUnwrap(JSONSerialization.jsonObject(with: data) as? [String: Any])
        for (key, value) in ["platform": "android", "format": "other", "version": 2] as [String: Any] {
            var modified = original
            modified[key] = value
            let invalid = try JSONSerialization.data(withJSONObject: modified)
            XCTAssertThrowsError(try JournalBackup.decode(invalid))
        }
        XCTAssertThrowsError(try JournalBackup.decode(Data(data.dropLast())))
        XCTAssertThrowsError(try JournalBackup.decode(Data(count: JournalBackup.limit + 1)))
    }

    func testRejectsInvalidReferencesAndActivity() throws {
        var bad = example()
        bad.goals.append(bad.goals[0])
        XCTAssertThrowsError(try JournalBackup.export(bad))
        bad = example()
        bad.goals[0].entries[0].day = "2026-02-30"
        XCTAssertThrowsError(try JournalBackup.export(bad))
        bad = example()
        bad.pins = [UUID()]
        XCTAssertThrowsError(try JournalBackup.export(bad))
    }
}
