package app.deardecember

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.deardecember.core.Banner
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun DayBanner(date: LocalDate, hour: Int, name: String? = null) {
    val greeting = Banner(hour, date.dayOfYear, name)
    val night = greeting.period == "night"
    val ink = if (night) Color(0xffFFF5DA) else Color(0xff153C31)
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))) {
        Image(painterResource(R.drawable.landscape), null,
            Modifier.fillMaxWidth().aspectRatio(380f/210f).align(Alignment.BottomCenter))
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val sky = when (greeting.period) {
                "night" -> listOf(Color(0xff13213F), Color(0xee284260), Color(0x9912203C))
                "evening" -> listOf(Color(0xFFCBA3BA), Color(0x99FF9862), Color(0x332F1238))
                "afternoon" -> listOf(Color(0xFFB8DEDF), Color(0x30F6EAC8), Color.Transparent)
                else -> listOf(Color(0x33FFF1C0), Color.Transparent)
            }
            drawRect(Brush.verticalGradient(sky))
            val paper = if (night) Color(0xFF162744) else Color(0xFFFFEFD6)
            drawRect(Brush.horizontalGradient(0f to paper.copy(alpha=.9f), .42f to paper.copy(alpha=.68f), .7f to Color.Transparent))
            if (night) {
                val moon = Offset(.742f*w, h-w*148/380)
                drawCircle(ink, w*.064f, moon)
                drawCircle(Color(0xff233957), w*.056f, moon + Offset(.026f*w,-.02f*w))
                listOf(.58f to .11f, .51f to .25f, .88f to .14f, .95f to .23f, .82f to .07f, .65f to .19f).forEach { (x,y) ->
                    drawCircle(ink, w*.003f, Offset(w*x,h*y))
                }
                for (x in listOf(.727f,.838f)) drawCircle(Color(0xffFFDA8F), w*.009f, Offset(w*x,h-w*.132f))
            }
        }
        Column(Modifier.fillMaxWidth(.68f).padding(start=20.dp, top=18.dp, bottom=16.dp)) {
            Text(date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")), color=ink,
                fontSize=14.sp, fontWeight=FontWeight.Medium)
            Spacer(Modifier.height(8.dp))
            Text(greeting.lead, fontSize=30.sp, lineHeight=32.sp, fontFamily=FontFamily.Serif, color=ink)
            Text(greeting.accent, fontSize=30.sp, lineHeight=32.sp, fontFamily=FontFamily.Serif,
                fontStyle=FontStyle.Italic, color=ink)
        }
    }
}
