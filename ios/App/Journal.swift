import SwiftUI

struct SettingsPanel:View {
    @EnvironmentObject var m:Store
    var body:some View {
        Form {
            TextField("First name",text:Binding(get:{m.journal.name ?? ""},set:{s in m.change{$0.name=s}}))
            Picker("Appearance",selection:Binding(get:{m.journal.theme ?? "System"},set:{s in m.change{$0.theme=s}})){
                ForEach(["System","Light","Dark"],id:\.self){Text($0)}
            }
            LandscapePreferences()
            Section {
                Toggle("December Planning Reminder",isOn:Binding(
                    get:{m.journal.planningReminder == true},
                    set:{enabled in
                        if m.change({$0.planningReminder=enabled}) { m.reconcile(prompt:enabled) }
                    }
                ))
            } footer: {
                Text("On December 1 at 9 AM, remind me if I haven’t planned a goal for next year.")
            }
            Section {
                NavigationLink("Backup & Restore") { BackupPanel() }
                NavigationLink("About") { AboutPanel() }
            }
            DebugClockPanel(store:m)
            Button("Replay Onboarding"){m.route=nil;m.welcome=true}
            if m.permissionDenied { Text("Notifications are off. Allow them in system settings to receive reminders.") }
            Text("Saved on this device. Replaying keeps your goals. Set daily reminders in each goal’s options.")
        }.navigationTitle("Preferences")
    }
}
struct Celebrate:View {
    @EnvironmentObject var m:Store
    let g:Goal
    var body:some View {
        VStack(spacing:18){
            Art(name:"star")
            Text("You Did It!").font(.largeTitle.bold())
            Text(g.title)
            if let r=g.reward,!r.isEmpty {Text(r).font(.title2).padding().background(Color.orange.opacity(0.15),in:RoundedRectangle(cornerRadius:16))}
            Button("Save a December Memory"){m.open(.memory(Memory(title:g.title,text:"")))}.buttonStyle(.borderedProminent)
        }.padding()
    }
}
struct Reflect:View {
    @EnvironmentObject var m:Store
    @State var item:Memory
    var body:some View {
        Form {
            TextField("Title",text:$item.title)
            Section(header: Text("What Will You Remember?").textCase(nil)){TextEditor(text:$item.text).frame(minHeight:180)}
        }.navigationTitle("A Moment to Keep")
        .editorToolbar(canSave: !item.title.trimmingCharacters(in:.whitespacesAndNewlines).isEmpty &&
                               !item.text.trimmingCharacters(in:.whitespacesAndNewlines).isEmpty) {
            var list=m.journal.memories ?? []
            if let i=list.firstIndex(where:{$0.id==item.id}) {list[i]=item} else {list.append(item)}
            if m.change({$0.memories=list}) {m.route=nil;m.tab=4}
        }
    }
}
struct Letters:View {
    @EnvironmentObject var m:Store
    @State private var confirming = false
    @State private var justOpened: UUID?
    @State private var celebration: Date?
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    var body:some View {
        let delivery = Journal.december(Journal.planningYear(on:m.now))
        let open = m.journal.opening.map{$0<=m.now} ?? false
        NavigationStack {
            List {
                Section {
                    VStack(spacing:12){
                        Image("envelope").resizable().scaledToFit().frame(width:140).rotationEffect(.degrees(-7)).padding()
                        if let d=m.journal.opening {
                            Text(open ? "Your Letter Has Arrived" : "Sealed until "+d.formatted(date:.long,time:.omitted)).font(.headline)
                        } else if justOpened != nil {
                            Text("A Letter From Your Past Self").font(.headline)
                        } else {Text("What do you hope you’ll remember?")}
                    }.frame(maxWidth:.infinity)
                }.listRowBackground(Color.orange.opacity(0.12))
                if let letter = m.journal.archive?.first, justOpened == letter.id {
                    Text(letter.body).font(.system(.body,design:.serif)).textSelection(.enabled)
                    Button("Write a New Letter") { justOpened=nil }
                } else if m.journal.sealed == nil {
                    TextEditor(text:Binding(get:{m.journal.letter ?? ""},set:{s in
                        if m.journal.sealed == nil { m.change{$0.letter=s} }
                    })).frame(minHeight:180)
                    Button("Seal Letter"){ confirming=true }
                        .disabled((m.journal.letter ?? "").trimmingCharacters(in:.whitespacesAndNewlines).isEmpty)
                        .confirmationDialog("Seal your letter?", isPresented:$confirming,titleVisibility:.visible) {
                            Button("Seal Letter"){ m.change{$0.seal(on:m.now)} }
                        } message: {
                            Text("You won’t be able to read or change this letter until "+delivery.formatted(date:.long,time:.omitted)+".")
                        }
                } else if open {
                    Button("Unseal Letter") {
                        if m.change({$0.unseal(on:m.now)}), m.journal.sealed == nil {
                            justOpened=m.journal.archive?.first?.id
                            if !reduceMotion { celebration = .now }
                        }
                    }
                }
                if let archive=m.journal.archive, !archive.isEmpty {
                    Section(header: Text("Letter Archive").textCase(nil)) {
                        ForEach(archive) { letter in
                            DisclosureGroup("December "+String(letter.year)) {
                                Text("Opened "+letter.opened.formatted(date:.long,time:.omitted)).font(.caption)
                                Text(letter.body).font(.system(.body,design:.serif)).textSelection(.enabled)
                            }
                        }
                    }
                }
                Section(header: Text("December Memories").textCase(nil)) {
                    ForEach(m.journal.memories ?? []) {item in
                        Button {m.open(.memory(item))} label:{
                            VStack(alignment:.leading) { Text(item.title).bold();Text(item.text).foregroundStyle(.secondary) }
                        }
                    }
                    Button("Add a Memory"){m.open(.memory(Memory(title:"Memory",text:"")))}
                }
            }.navigationTitle("Dear December")
            .overlay {
                if let celebration {
                    LetterConfetti(start:celebration)
                        .allowsHitTesting(false).accessibilityHidden(true)
                        .task(id:celebration) {
                            try? await Task.sleep(for:.seconds(3))
                            if self.celebration == celebration { self.celebration=nil }
                        }
                }
            }
        }
    }
}

private struct LetterConfetti: View {
    let start: Date
    var body: some View {
        TimelineView(.animation) { tick in
            Canvas { context, size in
                let t = tick.date.timeIntervalSince(start)
                let colors: [Color] = [.orange,.forest,.pink,.yellow,.teal]
                for i in 0..<72 {
                    let age = t - Double(i % 9) * 0.065
                    guard age > 0 else { continue }
                    let x = size.width * Double(i * 37 % 73) / 73 + 16 * sin(age * 5 + Double(i))
                    let y = (size.height+30) * age * age / 5 - 15
                    var piece = context
                    piece.translateBy(x:x,y:y)
                    piece.rotate(by:.radians(age * 6 + Double(i)))
                    piece.fill(Path(CGRect(x:-3,y:-6,width:6,height:12)),with:.color(colors[i % colors.count]))
                }
            }
        }
    }
}
