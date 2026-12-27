package hu.muzsielod.vilagunk

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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

private data class Subject(
    val name: String,
    val emoji: String,
    val tint: Color,
    val intro: String,
    val spots: List<String>
)

private data class Stage(val title: String, val scale: String, val text: String)

// The launch carousel order is intentional: single-celled life, insect, dog, little girl.
private val subjects = listOf(
    Subject("Egysejtű élőlény", "🦠", Color(0xFF69A98A), "Egyetlen sejtben is elfér egy teljes élőlény. Fedezd fel, mi található benne!", listOf("Egysejtű", "Sejthártya", "Sejtplazma", "Sejtmag")),
    Subject("Bogár", "🐞", Color(0xFFE45B52), "Fedezd fel a bogár pöttyeit, páncélját, szárnyait és apró lábait!", listOf("Egész bogár", "Szem", "Páncél", "Szárny", "Láb")),
    Subject("Kutya", "🐶", Color(0xFFD49A58), "Nézz közelről a kutya orrához, szőréhez, tappancsához és szeméhez!", listOf("Egész kutya", "Orr", "Szőr", "Szem", "Tappancs")),
    Subject("Kislány", "👧", Color(0xFF62A9C9), "Ismerd meg a bőr, a haj, a szem és az izmok apró építőelemeit!", listOf("Egész test", "Bőr", "Haj", "Szem", "Izom"))
)

private val stages = listOf(
    Stage("A teljes élőlény", "méter – centiméter", "Innen indul a felfedezés. Válassz ki egy érdekes részt, és közelíts rá két ujjal!"),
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
    var selectedIndex by rememberSaveable { mutableIntStateOf(-1) }
    var zoom by rememberSaveable { mutableFloatStateOf(1f) }
    var panX by rememberSaveable { mutableFloatStateOf(0f) }
    var panY by rememberSaveable { mutableFloatStateOf(0f) }
    var info by rememberSaveable { mutableStateOf(true) }
    var spotIndex by rememberSaveable { mutableIntStateOf(0) }
    var resetToken by rememberSaveable { mutableIntStateOf(0) }
    val selected = subjects.getOrNull(selectedIndex)
    val spot = selected?.spots?.getOrNull(spotIndex) ?: selected?.spots?.firstOrNull().orEmpty()
    val stage = stages[(ln(zoom.coerceAtLeast(1f)) / ln(2f)).toInt().coerceIn(stages.indices)]
    val pagerState = rememberPagerState(pageCount = { subjects.size })
    val isLandscape = androidx.compose.ui.platform.LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    fun resetExploration() {
        zoom = 1f
        panX = 0f
        panY = 0f
        spotIndex = 0
        info = true
        // Changing this token cancels any in-flight transform gesture.
        resetToken++
    }

    BackHandler(enabled = selected != null) {
        selectedIndex = -1
        resetExploration()
    }

    MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF276B61), background = Color(0xFFF5F2E9))) {
        Surface(Modifier.fillMaxSize(), color = Color(0xFFF5F2E9)) {
            if (selected == null) {
                Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                        key = { page -> subjects[page].name }
                    ) { page ->
                        val item = subjects[page]
                        Box(
                            Modifier.fillMaxSize().background(
                                Brush.verticalGradient(listOf(item.tint.copy(alpha = .30f), Color(0xFFF5F2E9), item.tint.copy(alpha = .12f)))
                            ).clickable {
                                selectedIndex = page
                                resetExploration()
                            }
                        ) {
                            Column(
                                Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(item.emoji, fontSize = 150.sp)
                                Spacer(Modifier.height(20.dp))
                                Text(item.name, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF23443D))
                                Spacer(Modifier.height(10.dp))
                                Text(item.intro, fontSize = 17.sp, lineHeight = 25.sp, color = Color(0xFF52645E))
                            }
                            Column(
                                Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 24.dp, vertical = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                FilledTonalButton(onClick = {
                                    selectedIndex = page
                                    resetExploration()
                                }, modifier = Modifier.fillMaxWidth().height(54.dp)) {
                                    Text("Felfedezem", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                }
                                Spacer(Modifier.height(14.dp))
                                Text("Húzd oldalra a következő élőlényhez  •  ${page + 1}/${subjects.size}", color = Color(0xFF60716B), fontSize = 12.sp)
                            }
                            Text(
                                "Világunk",
                                Modifier.align(Alignment.TopCenter).padding(top = 28.dp),
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF23443D)
                            )
                        }
                    }
                }
            } else {
                Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = if (isLandscape) 0.dp else 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = {
                            selectedIndex = -1
                            resetExploration()
                        }) { Text("‹ Vissza", fontSize = 15.sp) }
                        Column(Modifier.weight(1f)) {
                            Text(selected.name, fontSize = if (isLandscape) 17.sp else 20.sp, fontWeight = FontWeight.Bold)
                            Text(spot, fontSize = 12.sp, color = Color.Gray)
                        }
                        TextButton(onClick = { resetExploration() }) { Text("Újrakezdés", fontSize = 13.sp) }
                    }
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        selected.spots.forEachIndexed { index, label ->
                            key(selected.name, index) {
                                FilterChip(
                                    selected = spotIndex == index,
                                    onClick = {
                                        spotIndex = index
                                        zoom = 1f
                                        panX = 0f
                                        panY = 0f
                                        resetToken++
                                    },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                    if (isLandscape) {
                        Row(Modifier.weight(1f).fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(Modifier.weight(1f).fillMaxHeight()) {
                                ZoomScene(
                                    subject = selected,
                                    zoom = zoom,
                                    pan = Offset(panX, panY),
                                    resetToken = resetToken,
                                    onTransform = { factor, centroid, delta, center ->
                                        val nextZoom = (zoom * factor).coerceIn(1f, 128f)
                                        val appliedFactor = nextZoom / zoom
                                        panX = centroid.x - center.x - (centroid.x - center.x - panX) * appliedFactor + delta.x
                                        panY = centroid.y - center.y - (centroid.y - center.y - panY) * appliedFactor + delta.y
                                        zoom = nextZoom
                                    }
                                )
                                Column(Modifier.align(Alignment.TopEnd).padding(8.dp), horizontalAlignment = Alignment.End) {
                                    Surface(color = Color(0xCC18332F), shape = RoundedCornerShape(12.dp)) {
                                        Text("Nagyítás: " + String.format(java.util.Locale("hu", "HU"), "%.1f", zoom) + "×", Modifier.padding(8.dp), color = Color.White, fontSize = 11.sp)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Surface(color = Color(0xCC18332F), shape = RoundedCornerShape(12.dp)) {
                                        Text(stage.scale, Modifier.padding(8.dp), color = Color.White, fontSize = 10.sp)
                                    }
                                }
                                FilledTonalButton(onClick = { info = !info }, Modifier.align(Alignment.BottomEnd).padding(8.dp)) {
                                    Text(if (info) "Leírás elrejtése" else "Mit látok?")
                                }
                            }
                            if (info) {
                                Surface(
                                    Modifier.width(230.dp).fillMaxHeight(),
                                    color = Color(0xFFFDFBF4),
                                    shape = RoundedCornerShape(20.dp),
                                    shadowElevation = 6.dp
                                ) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.Center) {
                                        Text(stage.title, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                        Spacer(Modifier.height(6.dp))
                                        Text(stage.scale, color = Color(0xFF39766B), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        Spacer(Modifier.height(10.dp))
                                        Text(stage.text, color = Color(0xFF52645E), fontSize = 13.sp, lineHeight = 18.sp)
                                        Spacer(Modifier.height(12.dp))
                                        Text("Két ujjal nagyíts • Húzd a képet", color = Color(0xFF718079), fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    } else {
                        Box(Modifier.weight(1f).fillMaxWidth().padding(10.dp)) {
                            ZoomScene(
                                subject = selected,
                                zoom = zoom,
                                pan = Offset(panX, panY),
                                resetToken = resetToken,
                                onTransform = { factor, centroid, delta, center ->
                                    val nextZoom = (zoom * factor).coerceIn(1f, 128f)
                                    val appliedFactor = nextZoom / zoom
                                    panX = centroid.x - center.x - (centroid.x - center.x - panX) * appliedFactor + delta.x
                                    panY = centroid.y - center.y - (centroid.y - center.y - panY) * appliedFactor + delta.y
                                    zoom = nextZoom
                                }
                            )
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
}

@Composable
private fun ZoomScene(subject: Subject, zoom: Float, pan: Offset, resetToken: Int, onTransform: (Float, Offset, Offset, Offset) -> Unit) {
    Canvas(
        Modifier.fillMaxSize().background(
            Brush.linearGradient(listOf(subject.tint.copy(alpha = .35f), Color(0xFF526E65))),
            RoundedCornerShape(24.dp)
        ).pointerInput(subject.name, resetToken) {
            detectTransformGestures { centroid, delta, factor, _ ->
                onTransform(factor, centroid, delta, Offset(size.width / 2f, size.height / 2f))
            }
        }
    ) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val baseScale = minOf(size.width / 420f, size.height / 520f).coerceAtLeast(0.1f)
        withTransform({ translate(pan.x, pan.y); scale(zoom * baseScale, zoom * baseScale, c) }) {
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
                "Kislány" -> {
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
