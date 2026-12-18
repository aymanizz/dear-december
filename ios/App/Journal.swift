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
    @State var preview=false
    var body:some View {
        let open=m.journal.sealed.map{$0<=m.now} ?? false
        NavigationStack {
            List {
                Section {
                    VStack(spacing:12){
                        Image("envelope").resizable().scaledToFit().frame(width:140).rotationEffect(.degrees(-7)).padding()
                        if let d=m.journal.sealed {
                            Text(open ? "Your Letter Has Arrived":preview ? "Opening Day Preview":"Sealed until "+d.formatted(date:.abbreviated,time:.omitted)).font(.headline)
                        } else {Text("What do you hope you’ll remember?")}
                    }.frame(maxWidth:.infinity)
                }.listRowBackground(Color.orange.opacity(0.12))
                if m.journal.sealed == nil {
                    TextEditor(text:Binding(get:{m.journal.letter ?? ""},set:{s in m.change{$0.letter=s}})).frame(minHeight:180)
                    Button("Seal Letter"){
                        let date=Calendar.local.startOfDay(for:Calendar.endOfYear(m.now))
                        m.change{$0.sealed=date}
                    }.disabled((m.journal.letter ?? "").trimmingCharacters(in:.whitespacesAndNewlines).isEmpty)
                } else {
                    if open || preview {Text(m.journal.letter ?? "").font(.system(.body,design:.serif))}
                    if !open {Button(preview ? "Close Preview":"Preview Opening Day"){preview.toggle()}}
                    Button("Edit Letter"){m.change{$0.sealed=nil};preview=false}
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
        }
    }
}
