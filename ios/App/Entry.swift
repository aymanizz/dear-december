import SwiftUI
struct Entry: View {
    let editor: ActivityEditor
    let now: Date
    let save: (Goal)->Void
    @State private var amount: Decimal?
    @State private var day: Date
    @State private var note: String
    @State private var confirmRemoval = false
    @State private var invalid = false

    init(editor: ActivityEditor, date:Date, now:Date, save: @escaping (Goal)->Void) {
        self.editor = editor
        self.now = now
        self.save = save
        _amount = State(initialValue: editor.existing?.amount)
        _day = State(initialValue: min(editor.existing?.date ?? date, now))
        _note = State(initialValue: editor.existing?.note ?? "")
    }
    private var duplicate: Bool {
        editor.goal.entries.contains {
            $0.id != editor.existing?.id &&
            (editor.goal.kind == .once || (editor.goal.kind == .daily && $0.day == Activity.key(day)))
        }
    }
    private func submit() {
        var copy = editor.goal
        let item = Activity(id: editor.existing?.id ?? UUID(), day: Activity.key(day),
                            amount: copy.kind.numeric ? (amount ?? 0) : 1, note: note)
        if !duplicate && copy.upsert(item, now:now) { save(copy) } else { invalid = true }
    }
    var body: some View {
        Group {
            Form {
                Section(header: Text(editor.goal.title).textCase(nil)) {
                    if editor.goal.kind.numeric {
                        TextField(editor.goal.unit,value:$amount,format:.number).decimalEntry()
                    }
                    DatePicker("Date",selection:$day,in:min(editor.goal.startDate ?? Date.distantPast,now)...now,displayedComponents:.date)
                    TextField("Note (optional)",text:$note)
                }
                if editor.goal.kind == .target {
                    Section(header: Text("One Entry Updates").textCase(nil)) {
                        Label(editor.goal.title,systemImage:"checkmark")
                        Label("Weekly and monthly totals",systemImage:"checkmark")
                        if editor.goal.sessions > 0 { Label("Weekly session count",systemImage:"checkmark") }
                        if editor.goal.parent != nil { Label("Parent goal",systemImage:"checkmark") }
                    }
                }
                if invalid || duplicate {
                    Text(!editor.goal.kind.numeric ? "This day already has a check-in. Choose another date." : "Check the amount and date, then try again.").foregroundStyle(.red)
                }
                if let previous = editor.existing {
                    Button("Remove Activity", role: .destructive) { confirmRemoval = true }
                        .confirmationDialog("Remove this activity from your progress?", isPresented: $confirmRemoval, titleVisibility: .visible) {
                            Button("Remove", role: .destructive) {
                                var copy = editor.goal
                                if copy.remove(previous.id) { save(copy) } else { invalid = true }
                            }
                        }
                }
            }
            .navigationTitle(editor.existing == nil ? "Log Progress" : "Edit Activity")
            .editorToolbar(canSave: !duplicate && (!editor.goal.kind.numeric || (amount ?? 0) > 0), commit: submit)
            .onChange(of:day) { invalid = false }
            .onChange(of:amount) { invalid = false }

        }
    }
}
