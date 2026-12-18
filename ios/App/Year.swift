import SwiftUI
import DearCore

private func activeDayCount(_ count: Int) -> String {
    count == 1 ? "1 active day" : "\(count) active days"
}

struct History:View {
    @EnvironmentObject var m:Store
    var date:Date?
    var body:some View {
        let items=m.logs.filter{date == nil || $0.activity.day==Activity.key(date!)}
        List {
            if items.isEmpty {Text("No activity yet.")}
            ForEach(items){LogRow(item:$0)}
            Section(header: Text("Add an Entry").textCase(nil)) {
                ForEach(m.goals.filter{$0.kind != .project && !$0.upcoming(date ?? m.now)}) { g in Button(g.title){m.open(.log(g,nil,date ?? m.now))} }
            }
        }.navigationTitle(date?.formatted(date:.abbreviated,time:.omitted) ?? "History")
    }
}
extension Store {
    func tile(_ i:Int)->Square {
        if let saved=journal.board?[String(i)] {return saved}
        let j=i<4 ? i:i-1
        return i != 4 && j<goals.count ? Square(goal:goals[j].id):Square()
    }
    func hit(_ i:Int)->Bool {
        let t=tile(i)
        return i==4 || (goal(t.goal).map{status($0).done} ?? t.done)
    }
}
struct Year:View {
    @EnvironmentObject var m:Store
    @State var mode=0
    @State var picked:Date?
    var selected:Date { min(picked ?? m.now,m.now) }
    var body:some View {
        NavigationStack {
            ScrollView {
                VStack(spacing:20) {
                    Picker("View",selection:$mode) {
                        Text("Pixels").tag(0);Text("Bingo").tag(1);Text("Timeline").tag(2)
                    }.pickerStyle(.segmented)
                    if mode==0 {pixels}
                    else if mode==1 {bingo}
                    else {
                        Text("Upcoming Deadlines").font(.title2)
                        let list=m.goals.filter{!$0.paused(on:m.now) && $0.deadline != nil && !m.status($0).done}.sorted{$0.deadline! < $1.deadline!}
                        if list.isEmpty {Text("No upcoming deadlines.")}
                        ForEach(list) { g in
                            Text(g.deadline!,style:.date).font(.headline)
                            GoalRow(g:g)
                        }
                    }
                }.padding().frame(maxWidth:600)
            }.navigationTitle("My Year")
        }
    }
    var pixels:some View {
        let c=Calendar.local
        let year=c.dateInterval(of:.year,for:m.now)!
        let count=c.dateComponents([.day],from:year.start,to:year.end).day!
        let days=Set(m.logs.map{$0.activity.day}.filter{$0.prefix(4)==Activity.key(m.now).prefix(4)})
        return VStack(spacing:15) {
            Text(activeDayCount(days.count)).font(.title2)
            Text("Each square is one day from 1 January. Green marks an activity.").foregroundStyle(.secondary)
            LazyVGrid(columns:Array(repeating:GridItem(.flexible(),spacing:4),count:19),spacing:4) {
                ForEach(0..<count,id:\.self) { i in
                    let d=c.date(byAdding:.day,value:i,to:year.start)!
                    let hit=days.contains(Activity.key(d))
                    Button {m.open(.history(d))} label:{
                        RoundedRectangle(cornerRadius:3).fill(hit ? Color.forest : Color.gray.opacity(d>m.now ? 0.1:0.28)).aspectRatio(1,contentMode:.fit)
                            .overlay{if hit {Circle().fill(.white).frame(width:4,height:4)}}
                    }.buttonStyle(.plain).disabled(d>m.now)
                }
            }.accessibilityHidden(true)
            DatePicker("Choose a date",selection:Binding(get:{selected},set:{picked=$0}),in:...m.now,displayedComponents:.date)
            Button("Review Day"){m.open(.history(selected))}
        }
    }
    var bingo:some View {
        let lines=[[0,1,2],[3,4,5],[6,7,8],[0,3,6],[1,4,7],[2,5,8],[0,4,8],[2,4,6]]
        return VStack {
            Text("Resolution Bingo").font(.title2)
            LazyVGrid(columns:Array(repeating:GridItem(.flexible()),count:3)) {
                ForEach(0..<9,id:\.self) { i in
                    let t=m.tile(i)
                    let hit=m.hit(i)
                    Button {m.open(.square(i))} label:{
                        VStack {
                            if hit {Image(systemName:"checkmark")}
                            Text(i==4 ? "Free":m.goal(t.goal)?.title ?? (t.title.isEmpty ? "Add":t.title))
                        }.padding(6).frame(maxWidth:.infinity,minHeight:98)
                            .background(hit ? Color.forest.opacity(0.22):Color.orange.opacity(0.14),in:RoundedRectangle(cornerRadius:12))
                    }.buttonStyle(.plain).disabled(i==4)
                }
            }
            Text("\(lines.filter{$0.allSatisfy{m.hit($0)}}.count) lines completed")
            Text("Link squares to goals or tap to fill them in.").foregroundStyle(.secondary)
        }
    }
}
struct TileEditor:View {
    @EnvironmentObject var m:Store
    let index:Int
    @State var tile:Square
    var body:some View {
        Form {
            Picker("Linked goal",selection:$tile.goal) {
                Text("Custom").tag(UUID?.none)
                ForEach(m.goals){Text($0.title).tag(Optional($0.id))}
            }
            if tile.goal == nil {
                TextField("Square name",text:$tile.title)
                Toggle("Completed",isOn:$tile.done)
            }
        }.navigationTitle("Your Bingo Square")
        .editorToolbar(canSave: tile.goal != nil || !tile.done || !tile.title.trimmingCharacters(in:.whitespacesAndNewlines).isEmpty) {
            var board=m.journal.board ?? [:]
            board[String(index)]=tile
            if m.change({$0.board=board}) {m.route=nil}
        }
    }
}
struct Insights:View {
    @EnvironmentObject var m:Store
    var body:some View {
        let days=Set(m.logs.map{$0.activity.day})
        let current=Calendar.local.date(byAdding:.day,value:-6,to:m.now)!
        let previous=Calendar.local.date(byAdding:.day,value:-13,to:m.now)!
        let count=days.filter{$0>=Activity.key(current)}.count
        let old=days.filter{$0>=Activity.key(previous) && $0<Activity.key(current)}.count
        NavigationStack {
            List {
                Section(header: Text("Last Seven Days").textCase(nil)) {
                    Text(activeDayCount(count)).font(.title2.bold())
                    if let first=days.min(),first<=Activity.key(previous){Text("Previous seven days · \(activeDayCount(old))")}
                    else {Text("Log activity over two weeks to compare.")}
                    Button("Review Activity"){m.open(.history(nil))}
                }
                ForEach(m.goals.filter{!$0.paused(on:m.now) && !$0.upcoming(m.now) && $0.kind == .target}) { g in
                    Section {
                        GoalRow(g:g,action:false)
                        if !m.status(g).done {
                            Text("Aim for "+(g.displayRate(on:m.now) ?? m.status(g).pace)+" "+g.unit+" per "+(g.period ?? "week"))
                            Button("Adjust My Plan"){m.open(.pace(g))}
                        }
                    }
                }
                Section(header: Text("Days with Activity").textCase(nil)) {
                    ForEach(0..<6,id:\.self){n in
                        let d=Calendar.local.date(byAdding:.month,value:-n,to:m.now)!
                        let active=days.filter{$0.prefix(7)==Activity.key(d).prefix(7)}.count
                        let length=Calendar.local.range(of:.day,in:.month,for:d)!.count
                        LabeledContent(d.formatted(.dateTime.month(.wide).year()),value:String(active))
                        ProgressView(value:Double(active)/Double(length))
                    }
                }
                Button("Write a Monthly Reflection"){m.open(.memory(Memory(title:m.now.formatted(.dateTime.month(.wide).year()),text:"",created:m.now)))}
            }.navigationTitle("Insights")
        }
    }
}
