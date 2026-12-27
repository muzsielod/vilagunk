package hu.muzsielod.vilagunk

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.ln

private data class Subject(val name: String, val emoji: String, val tint: Color, val intro: String, val spots: List<String>)
private data class Stage(val title: String, val scale: String, val text: String)

private val subjects = listOf(
    Subject("Bogár", "🐞", Color(0xFFE45B52), "Fedezd fel a katicabogár pöttyeit, páncélját, szárnyait és apró lábait!", listOf("Egész bogár", "Szem", "Páncél", "Szárny", "Láb")),
    Subject("Kutya", "🐶", Color(0xFFD49A58), "Nézz közelről a kutya orrához, szőréhez, tappancsához és szeméhez!", listOf("Egész kutya", "Orr", "Szőr", "Szem", "Tappancs")),
    Subject("Ember", "🧒", Color(0xFF62A9C9), "Ismerd meg a bőr, a haj, a szem és a test apró építőelemeit!", listOf("Egész ember", "Bőr", "Haj", "Szem", "Izom")),
    Subject("Egysejtű", "🦠", Color(0xFF69A98A), "Vannak olyan élőlények, amelyek egész teste egyetlen sejtből áll!", listOf("Egysejtű", "Sejthártya", "Sejtplazma", "Sejtmag"))
)

private val stages = listOf(
    Stage("A teljes élőlény", "méter – centiméter", "Innen indul a felfedezés. Válassz ki egy érdekes testrészt, és közelíts rá két ujjal!"),
    Stage("A felszín", "centiméter – milliméter", "A felszín sok apró részletből áll. A nagyítás megmutathatja a mintázatokat és a felszíni formákat."),
    Stage("Szövetek", "milliméter – mikrométer", "Sok hasonló sejt együtt szöveteket alkot. Ezek közösen végeznek feladatokat."),
    Stage("Sejtek", "kb. 10–100 µm", "A sejt az élőlények egyik alapvető építőegysége. Sok sejt csak mikroszkóppal látható."),
    Stage("A sejt belseje", "mikrométeres világ", "A sejt belsejében apró sejtszervecskék dolgoznak. A sejtmagban található a DNS nagy része."),
    Stage("Molekulák", "nanométeres világ", "A molekulák atomokból felépülő parányi részecskék. A DNS is egy óriási molekula."),
    Stage("Atomok", "kb. 0,1 nm", "Minden hétköznapi anyag atomokból épül fel. Az atomok mérete elképesztően kicsi."),
    Stage("Kvarkok", "a proton belseje", "A protonok és neutronok kvarkokból állnak. A kvarkokat nem lehet úgy lefényképezni, mint egy sejtet: tudományos modellekkel és kísérletekkel tanulunk róluk.")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { VilagunkApp() }
    }
}

@Composable
private fun VilagunkApp() {
    var subject by remember { mutableStateOf<Subject?>(null) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    var info by remember { mutableStateOf(true) }
    var spot by remember { mutableStateOf("") }
    val stage = stages[(ln(zoom.coerceAtLeast(1f)) / ln(2f)).toInt().coerceIn(stages.indices)]

    MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF276B61), background = Color(0xFFF5F2E9))) {
        Surface(Modifier.fillMaxSize(), color = Color(0xFFF5F2E9)) {
            if (subject == null) {
                Column(Modifier.fillMaxSize().padding(vertical = 30.dp)) {
                    Text("Világunk", Modifier.padding(horizontal = 22.dp), fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF23443D))
                    Text("Utazás a parányok világába", Modifier.padding(horizontal = 22.dp), color = Color(0xFF687A74))
                    Spacer(Modifier.height(24.dp))
                    Text("Mit fedezzünk fel?", Modifier.padding(horizontal = 22.dp), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        subjects.forEach { item ->
                            Card(onClick = { subject = item; spot = item.spots.first(); zoom = 1f; pan = Offset.Zero },
                                Modifier.width(235.dp).height(290.dp), shape = RoundedCornerShape(26.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White)) {
                                Column(Modifier.fillMaxSize()) {
                                    Box(Modifier.fillMaxWidth().weight(1f).background(Brush.verticalGradient(listOf(item.tint.copy(alpha = .24f), item.tint.copy(alpha = .05f)))), contentAlignment = Alignment.Center) {
                                        Text(item.emoji, fontSize = 90.sp)
                                    }
                                    Column(Modifier.padding(16.dp)) {
                                        Text(item.name, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                        Text(item.intro, fontSize = 12.sp, color = Color(0xFF687A74), lineHeight = 17.sp)
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                    Text("Hogyan működik?", Modifier.padding(horizontal = 22.dp), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Válassz egy élőlényt, majd két ujjal közelíts rá a részletekre. A nagyítás során egyre kisebb világokat ismerhetsz meg.", Modifier.padding(horizontal = 22.dp, vertical = 8.dp), color = Color(0xFF60716B), fontSize = 14.sp, lineHeight = 21.sp)
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { subject = null; zoom = 1f; pan = Offset.Zero }) { Text("‹ Vissza") }
                        Column(Modifier.weight(1f)) {
                            Text(subject!!.name, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                            Text(spot, fontSize = 12.sp, color = Color.Gray)
                        }
                        TextButton(onClick = { zoom = 1f; pan = Offset.Zero }) { Text("Újrakezdés") }
                    }
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        subject!!.spots.forEach { label ->
                            FilterChip(selected = spot == label, onClick = { spot = label; zoom = 1f; pan = Offset.Zero }, label = { Text(label) })
                        }
                    }
                    Box(Modifier.weight(1f).fillMaxWidth().padding(10.dp)) {
                        ZoomScene(subject!!, zoom, pan) { factor, delta -> zoom = (zoom * factor).coerceIn(1f, 128f); pan += delta }
                        Column(Modifier.align(Alignment.TopEnd).padding(12.dp), horizontalAlignment = Alignment.End) {
                            Surface(color = Color(0xCC18332F), shape = RoundedCornerShape(12.dp)) {
                                Text("Nagyítás: " + String.format(java.util.Locale("hu", "HU"), "%.1f", zoom) + "×", Modifier.padding(10.dp), color = Color.White, fontSize = 12.sp)
                            }
                            Spacer(Modifier.height(5.dp))
                            Surface(color = Color(0xCC18332F), shape = RoundedCornerShape(12.dp)) {
                                Text(stage.scale, Modifier.padding(9.dp), color = Color.White, fontSize = 11.sp)
                            }
                        }
                        FilledTonalButton(onClick = { info = !info }, Modifier.align(Alignment.BottomEnd).padding(12.dp)) {
                            Text(if (info) "Leírás elrejtése" else "Mit látok?")
                        }
                    }
                    if (info) Surface(Modifier.fillMaxWidth(), color = Color(0xFFFDFBF4), shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp), shadowElevation = 8.dp) {
                        Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(stage.title, Modifier.weight(1f), fontSize = 19.sp, fontWeight = FontWeight.Bold)
                                Text(stage.scale, color = Color(0xFF39766B), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.height(5.dp))
                            Text(stage.text, color = Color(0xFF52645E), fontSize = 14.sp, lineHeight = 20.sp)
                            Spacer(Modifier.height(8.dp))
                            Text("Két ujjal nagyíts • Húzd a képet a felfedezéshez", color = Color(0xFF718079), fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ZoomScene(subject: Subject, zoom: Float, pan: Offset, onTransform: (Float, Offset) -> Unit) {
    Canvas(Modifier.fillMaxSize().background(
        Brush.linearGradient(listOf(subject.tint.copy(alpha = .35f), Color(0xFF526E65))),
        RoundedCornerShape(24.dp)
    ).pointerInput(subject.name) {
        detectTransformGestures { _, delta, factor, _ -> onTransform(factor, delta) }
    }) {
        val c = Offset(size.width / 2f, size.height / 2f)
        withTransform({ translate(pan.x, pan.y); scale(zoom, zoom, c) }) {
            when (subject.name) {
                "Bogár" -> {
                    drawCircle(Color(0xFFCA3E36), 118f, c)
                    drawCircle(Color(0xFF242B29), 39f, c + Offset(0f, -128f))
                    drawLine(Color(0xFF252C2B), c + Offset(0f,-118f), c + Offset(0f,118f), 7f)
                    listOf(Offset(-55f,-55f), Offset(55f,-55f), Offset(-48f,-22f), Offset(48f,-22f), Offset(-58f,45f), Offset(58f,45f)).forEach { drawCircle(Color(0xFF252C2B), 15f, c + it) }
                }
                "Kutya" -> {
                    drawOval(Color(0xFFC58B53), Offset(c.x-120f,c.y-65f), Size(240f,190f))
                    drawCircle(Color(0xFFD9A66F), 90f, c + Offset(0f,-112f))
                    drawOval(Color(0xFF8C5C3B), Offset(c.x-100f,c.y-190f), Size(62f,125f))
                    drawOval(Color(0xFF8C5C3B), Offset(c.x+38f,c.y-190f), Size(62f,125f))
                    drawCircle(Color(0xFF3B302B), 9f, c + Offset(-28f,-120f))
                    drawCircle(Color(0xFF3B302B), 9f, c + Offset(28f,-120f))
                    drawOval(Color(0xFF49352B), Offset(c.x-24f,c.y-84f), Size(48f,32f))
                }
                "Ember" -> {
                    drawCircle(Color(0xFFE6B69D), 86f, c + Offset(0f,-115f))
                    drawRoundRect(Color(0xFF4D91A9), Offset(c.x-112f,c.y-12f), Size(224f,250f), androidx.compose.ui.geometry.CornerRadius(62f))
                    drawCircle(Color(0xFF513D35), 62f, c + Offset(0f,-166f), style=Stroke(18f))
                    drawCircle(Color(0xFF3D332E), 6f, c + Offset(-28f,-120f))
                    drawCircle(Color(0xFF3D332E), 6f, c + Offset(28f,-120f))
                }
                else -> {
                    drawOval(Color(0xFF6AC3A3), Offset(c.x-130f,c.y-75f), Size(260f,150f))
                    drawOval(Color(0xFFB2E7D1), Offset(c.x-100f,c.y-52f), Size(200f,104f), style=Stroke(8f))
                    drawOval(Color(0xFF397C72), Offset(c.x-42f,c.y-30f), Size(84f,60f))
                    drawCircle(Color(0xFF397C72), 15f, c + Offset(48f,22f))
                }
            }
        }
    }
}
