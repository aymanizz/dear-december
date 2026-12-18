import SwiftUI
import DearCore

struct DayBanner: View {
    let date: Date
    let hour: Int
    var name: String? = nil

    private var greeting: DearCore.Banner {
        let ordinal = Calendar.local.ordinality(of: .day, in: .year, for: date) ?? 1
        return DearCore.Banner(hour: Int32(hour), dayOfYear: Int32(ordinal), name: name)
    }

    private func sky(_ period: String) -> [Color] {
        switch period {
        case "night": return [Color(red:0.07,green:0.13,blue:0.25), Color(red:0.15,green:0.26,blue:0.38).opacity(0.94), Color(red:0.07,green:0.13,blue:0.23).opacity(0.6)]
        case "evening": return [Color(red:0.8,green:0.64,blue:0.73), Color(red:1,green:0.6,blue:0.38).opacity(0.6), Color.purple.opacity(0.12)]
        case "afternoon": return [Color(red:0.72,green:0.87,blue:0.87), Color.yellow.opacity(0.08), .clear]
        default: return [Color(red:1,green:0.94,blue:0.75).opacity(0.2), .clear]
        }
    }

    var body: some View {
        let words = greeting
        let night = words.period == "night"
        let ink = night ? Color(red:1, green:0.96, blue:0.85) : Color(red:0.08,green:0.24,blue:0.19)
        let paper = night ? Color(red:0.09,green:0.15,blue:0.27) : Color(red:1,green:0.94,blue:0.84)
        ZStack(alignment:.topLeading) {
            Image("landscape").resizable().scaledToFit()
                .overlay { LinearGradient(colors:sky(words.period), startPoint:.top, endPoint:.bottom) }
                .overlay {
                    LinearGradient(stops:[
                        .init(color:paper.opacity(0.90),location:0),
                        .init(color:paper.opacity(0.68),location:0.42),
                        .init(color:.clear,location:0.70)
                    ], startPoint:.leading, endPoint:.trailing)
                }
                .overlay { if night { Moonlight(ink:ink) } }
                .accessibilityHidden(true)
            VStack(alignment:.leading,spacing:0) {
                Text(date, format:.dateTime.weekday(.wide).day().month(.wide))
                    .font(.subheadline.weight(.medium)).padding(.bottom,7)
                Text(words.lead).font(.system(.title, design:.serif))
                Text(words.accent).font(.system(.title, design:.serif).italic())
            }
            .foregroundStyle(ink).padding(18)
            .frame(maxWidth:.infinity,alignment:.leading)
        }
        .background(alignment:.bottom) { paper }

        .clipShape(RoundedRectangle(cornerRadius:20))
    }
}

private struct Moonlight: View {
    let ink: Color
    var body: some View {
        Canvas { context, size in
            // Map the moon and the cabin lights to the lake illustration's viewBox.
            context.scaleBy(x:size.width / 380, y:size.height / 210)
            func disk(_ x:CGFloat, _ y:CGFloat, _ r:CGFloat, _ color:Color) {
                context.fill(Path(ellipseIn:CGRect(x:x-r,y:y-r,width:r*2,height:r*2)), with:.color(color))
            }
            disk(282,62,24,ink)
            disk(292,54,21,Color(red:0.14,green:0.22,blue:0.34))
            for (x,y) in [(220,23),(194,52),(334,29),(361,48),(312,15),(247,40)] {
                disk(CGFloat(x),CGFloat(y),1.2,ink)
            }
            for x in [276,318] { disk(CGFloat(x),160,3.5,Color(red:1,green:0.86,blue:0.56)) }
        }
    }
}
