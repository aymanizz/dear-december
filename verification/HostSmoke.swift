#if DD_HOST_SMOKE && os(macOS)
import SwiftUI
import DearCore

@MainActor
func verifyHost(_ store: Store) async {
    guard ProcessInfo.processInfo.environment["DD_TEST_ROOT"] != nil else { exit(2) }
    try? await Task.sleep(for: .milliseconds(700))
    precondition(store.ready && NSApp.windows.contains(where: { $0.isVisible }))
    if store.welcome {
        var goal = Goal.suggest("Run 250 miles")
        store.save(goal)
        let entry = Activity(day:Activity.key(.now), amount:4, note:"Smoke")
        precondition(goal.upsert(entry))
        store.save(goal,activity:true)
        precondition(store.status(goal).sessions == 1)
        print("First run • onboarding, goal and activity saved")
    } else {
        precondition(store.logs.count == 1 && store.logs.first?.activity.amount == 4)
        print("Relaunch • entry restored")
    }
    for index in 0..<5 {
        store.tab = index
        try? await Task.sleep(for: .milliseconds(500))
        precondition(store.tab == index && store.issue.isEmpty)
        print("Tab",index,"selected")
    }
    print("Host smoke passed")
    NSApp.terminate(nil)
}
#endif
