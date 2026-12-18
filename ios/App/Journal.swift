import SwiftUI

struct SettingsPanel:View {
    @EnvironmentObject var m:Store
    var body:some View {
        Form {
            TextField("First name",text:Binding(get:{m.journal.name ?? ""},set:{s in m.change{$0.name=s}}))
            Picker("Appearance",selection:Binding(get:{m.journal.theme ?? "System"},set:{s in m.change{$0.theme=s}})){
                ForEach(["System","Light","Dark"],id:\.self){Text($0)}
            }
            DebugClockPanel(store:m)
            Button("Replay onboarding"){m.route=nil;m.welcome=true}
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
            Text("You did it!").font(.largeTitle.bold())
            Text(g.title)
            if let r=g.reward,!r.isEmpty {Text(r).font(.title2).padding().background(Color.orange.opacity(0.15),in:RoundedRectangle(cornerRadius:16))}
            Button("Save a December memory"){m.open(.memory(Memory(title:g.title,text:"")))}.buttonStyle(.borderedProminent)
            Button("Done"){m.route=nil}
        }.padding()
    }
}
struct Reflect:View {
    @EnvironmentObject var m:Store
    @State var item:Memory
    var body:some View {
        Form {
            TextField("Title",text:$item.title)
            Section("What will you remember?"){TextEditor(text:$item.text).frame(minHeight:180)}
            Button("Save to December"){
                var list=m.journal.memories ?? []
                if let i=list.firstIndex(where:{$0.id==item.id}) {list[i]=item} else {list.append(item)}
                if m.change({$0.memories=list}) {m.route=nil;m.tab=4}
            }.disabled(item.text.trimmingCharacters(in:.whitespacesAndNewlines).isEmpty)
        }.navigationTitle("A moment to keep")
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
                            Text(open ? "Your letter has arrived":preview ? "Opening day preview":"Sealed until "+d.formatted(date:.abbreviated,time:.omitted)).font(.headline)
                        } else {Text("What do you hope you’ll remember?")}
                    }.frame(maxWidth:.infinity)
                }.listRowBackground(Color.orange.opacity(0.12))
                if m.journal.sealed == nil {
                    TextEditor(text:Binding(get:{m.journal.letter ?? ""},set:{s in m.change{$0.letter=s}})).frame(minHeight:180)
                    Button("Seal letter"){
                        let date=Calendar.local.startOfDay(for:Calendar.endOfYear(m.now))
                        m.change{$0.sealed=date}
                    }.disabled((m.journal.letter ?? "").trimmingCharacters(in:.whitespacesAndNewlines).isEmpty)
                } else {
                    if open || preview {Text(m.journal.letter ?? "").font(.system(.body,design:.serif))}
                    if !open {Button(preview ? "Close preview":"Preview opening day"){preview.toggle()}}
                    Button("Edit letter"){m.change{$0.sealed=nil};preview=false}
                }
                Section("December memories") {
                    ForEach(m.journal.memories ?? []) {item in
                        Button {m.open(.memory(item))} label:{
                            VStack(alignment:.leading) { Text(item.title).bold();Text(item.text).foregroundStyle(.secondary) }
                        }
                    }
                    Button("Add a memory"){m.open(.memory(Memory(title:"Memory",text:"")))}
                }
            }.navigationTitle("Dear December")
        }
    }
}
