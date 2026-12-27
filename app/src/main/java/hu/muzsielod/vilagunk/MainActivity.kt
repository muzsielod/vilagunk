package hu.muzsielod.vilagunk

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectTapGestures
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

private fun hotspotPositions(subject: Subject): List<Offset> {
    // Coordinates are in the illustration's 420 × 520 design space, relative to center.
    val points = when (subject.name) {
        "Bogár" -> listOf(Offset(0f, 0f), Offset(0f, -128f), Offset(0f, 18f), Offset(-58f, 20f), Offset(112f, 105f))
        "Kutya" -> listOf(Offset(0f, 0f), Offset(0f, -84f), Offset(92f, 10f), Offset(-28f, -120f), Offset(0f, 100f))
        "Kislány" -> listOf(Offset(0f, 0f), Offset(78f, -92f), Offset(0f, -166f), Offset(-28f, -120f), Offset(0f, 90f), Offset(0f, 100f))
        else -> listOf(Offset(0f, 0f), Offset(0f, -72f), Offset(65f, 8f), Offset(-15f, -10f))
    }
    return points.take(subject.spots.size)
}

// The launch carousel order is intentional: single-celled life, insect, dog, little girl.
private val subjects = listOf(
    Subject("Egysejtű élőlény", "🦠", Color(0xFF69A98A), "Egyetlen sejtben is elfér egy teljes élőlény. Fedezd fel, mi található benne!", listOf("Egysejtű", "Sejthártya", "Sejtplazma", "Sejtmag")),
    Subject("Bogár", "🐞", Color(0xFFE45B52), "Fedezd fel a bogár pöttyeit, páncélját, szárnyait és apró lábait!", listOf("Egész bogár", "Szem", "Páncél", "Szárny", "Láb")),
    Subject("Kutya", "🐶", Color(0xFFD49A58), "Nézz közelről a kutya orrához, szőréhez, tappancsához és szeméhez!", listOf("Egész kutya", "Orr", "Szőr", "Szem", "Tappancs")),
    Subject("Kislány", "👧", Color(0xFF62A9C9), "Ismerd meg a bőr, a haj, a szem és az izmok apró építőelemeit!", listOf("Egész test", "Bőr", "Haj", "Szem", "Izom", "Ruha"))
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
    val stageIndex = (ln(zoom.coerceAtLeast(1f)) / ln(2f)).toInt().coerceIn(stages.indices)
    val stage = when {
        spot == "Ruha" && stageIndex == 1 -> Stage("A ruha szövete", "szálak és fonalak", "A felületi mintázatot a hosszanti láncfonalak és keresztirányú vetülékfonalak szövedéke adja.")
        spot == "Ruha" && stageIndex == 2 -> Stage("Fonalak", "milliméteres világ", "A fonal sok vékony textilszálból sodródik vagy fonódik össze. Az alapanyag lehet például pamut vagy műszál.")
        spot == "Ruha" && stageIndex == 3 -> Stage("Textilszálak", "mikrométeres világ", "A szálak alakja és felszíne az alapanyagtól függ. A pamut cellulózrost, a poliészter mesterséges polimer.")
        spot == "Ruha" && stageIndex == 4 -> Stage("Polimerláncok", "nanométeres világ", "A textilszálak hosszú molekulaláncokból épülnek fel. A pontos szerkezet a ruha anyagától függ.")
        stageIndex == 3 && selected?.name == "Egysejtű élőlény" -> Stage("Csillós egysejtű", "kb. 10–300 µm", "Egy egysejtű szervezet teljes teste egyetlen sejt. A rajz egy papucsállatkához hasonló csillós egysejtű sematikus modellje.")
        stageIndex == 3 && selected?.name == "Bogár" -> Stage("Rovarhámszövet sejtje", "kb. 10–50 µm", "A rovar kültakaróját hámsejtek alkotják, amelyek külső kutikulát választanak ki.")
        stageIndex == 3 && selected?.name == "Kutya" -> Stage("Bőrhámsejt", "kb. 20–40 µm", "A kutya bőrének hámjában keratinociták találhatók. Ezek rétegekbe rendeződnek és védőréteget alkotnak.")
        stageIndex == 3 && selected?.name == "Kislány" && spot == "Izom" -> Stage("Vázizomrost", "10–100 µm vastag", "A vázizom hosszú, sok sejtmagot tartalmazó izomrostokból áll.")
        stageIndex == 3 && selected?.name == "Kislány" -> Stage("Bőrhámsejt", "kb. 20–40 µm", "A bőr felszíni rétegében lapos, sokszögletű keratinociták találhatók.")
        else -> stages[stageIndex]
    }
    val pagerState = rememberPagerState(pageCount = { subjects.size })
    val isLandscape = androidx.compose.ui.platform.LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    LaunchedEffect(isLandscape) {
        // Keep the zoom level, but recenter the scene after its viewport changes.
        panX = 0f
        panY = 0f
    }

    fun updateTransform(factor: Float, centroid: Offset, delta: Offset, center: Offset, sceneSize: Size) {
        val nextZoom = (zoom * factor).coerceIn(1f, 128f)
        val nextStage = (ln(nextZoom) / ln(2f)).toInt().coerceIn(stages.indices)
        val baseScale = maxOf(sceneSize.width / 420f, sceneSize.height / 520f).coerceAtLeast(0.1f)
        val layerScale = baseScale * (nextZoom / (1 shl nextStage).toFloat())
        val appliedFactor = nextZoom / zoom
        val rawX = centroid.x - center.x - (centroid.x - center.x - panX) * appliedFactor + delta.x
        val rawY = centroid.y - center.y - (centroid.y - center.y - panY) * appliedFactor + delta.y
        panX = rawX.coerceIn(-((420f * layerScale - sceneSize.width) / 2f).coerceAtLeast(0f), ((420f * layerScale - sceneSize.width) / 2f).coerceAtLeast(0f))
        panY = rawY.coerceIn(-((520f * layerScale - sceneSize.height) / 2f).coerceAtLeast(0f), ((520f * layerScale - sceneSize.height) / 2f).coerceAtLeast(0f))
        zoom = nextZoom
    }

    fun selectSpot(index: Int) {
        if (selected == null || index !in selected.spots.indices) return
        spotIndex = index
        zoom = if (index == 0) 1f else 2f
        panX = 0f
        panY = 0f
        resetToken++
    }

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
                                    onClick = { selectSpot(index) },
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
                                    stageIndex = stageIndex,
                                    spot = spot,
                                    zoom = zoom,
                                    pan = Offset(panX, panY),
                                    resetToken = resetToken,
                                    onTransform = { factor, centroid, delta, center, sceneSize -> updateTransform(factor, centroid, delta, center, sceneSize) },
                                    onHotspotTap = { index -> selectSpot(index) }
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
                                stageIndex = stageIndex,
                                spot = spot,
                                zoom = zoom,
                                pan = Offset(panX, panY),
                                resetToken = resetToken,
                                onTransform = { factor, centroid, delta, center, sceneSize -> updateTransform(factor, centroid, delta, center, sceneSize) },
                                    onHotspotTap = { index -> selectSpot(index) }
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
private fun ZoomScene(subject: Subject, stageIndex: Int, spot: String, zoom: Float, pan: Offset, resetToken: Int, onTransform: (Float, Offset, Offset, Offset, Size) -> Unit, onHotspotTap: (Int) -> Unit) {
    Canvas(
        Modifier.fillMaxSize().clipToBounds().background(
            Brush.linearGradient(listOf(subject.tint.copy(alpha = .35f), Color(0xFF526E65))),
            RoundedCornerShape(24.dp)
        ).pointerInput(subject.name, resetToken) {
            detectTransformGestures { centroid, delta, factor, _ ->
                onTransform(factor, centroid, delta, Offset(size.width / 2f, size.height / 2f), Size(size.width.toFloat(), size.height.toFloat()))
            }
        }.pointerInput(subject.name, resetToken, stageIndex, zoom, pan) {
            detectTapGestures { tap ->
                if (stageIndex == 0) {
                    val baseScale = maxOf(size.width / 420f, size.height / 520f).coerceAtLeast(0.1f)
                    val scale = zoom * baseScale
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val modelPoint = Offset(
                        (tap.x - center.x - pan.x) / scale,
                        (tap.y - center.y - pan.y) / scale
                    )
                    val hit = hotspotPositions(subject).mapIndexed { index, point ->
                        index to kotlin.math.hypot((modelPoint.x - point.x).toDouble(), (modelPoint.y - point.y).toDouble())
                    }.filter { it.first > 0 && it.second <= 52.0 }.minByOrNull { it.second }?.first
                    if (hit != null) onHotspotTap(hit)
                }
            }
        }
    ) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val baseScale = maxOf(size.width / 420f, size.height / 520f).coerceAtLeast(0.1f)
        // Each scientific layer occupies the same visual frame. Zoom grows within a layer,
        // then the next explanatory illustration takes over at the next power-of-two step.
        val layerZoom = zoom / (1 shl stageIndex).toFloat()
        withTransform({ translate(pan.x, pan.y); scale(layerZoom * baseScale, layerZoom * baseScale, c) }) {
            if (stageIndex == 0) {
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
            } else when (stageIndex) {
                1 -> {
                    if (spot == "Ruha") {
                        // Textile surface: alternating warp and weft threads, not skin or cells.
                        drawRect(Color(0xFFB7A58C), Offset(c.x-210f,c.y-260f), Size(420f,520f))
                        for (i in -10..10) {
                            val x=c.x+i*20f
                            drawLine(Color(0xFFE7D8BE),Offset(x-6f,c.y-260f),Offset(x-6f,c.y+260f),12f)
                            drawLine(Color(0xFF8C7761),Offset(x+5f,c.y-260f),Offset(x+5f,c.y+260f),3f)
                        }
                        for (j in -13..13) {
                            val y=c.y+j*20f
                            drawLine(Color(0xFFF0E2C8),Offset(c.x-210f,y-5f),Offset(c.x+210f,y-5f),11f)
                            drawLine(Color(0xFF907B64),Offset(c.x-210f,y+6f),Offset(c.x+210f,y+6f),2f)
                        }
                    } else {
                    // A close-up of biological surfaces: pores, scales and fine fibres.
                    val surface = when (subject.name) {
                        "Bogár" -> Color(0xFFB9473D)
                        "Kutya" -> Color(0xFFC99A68)
                        "Kislány" -> Color(0xFFE7B69E)
                        else -> Color(0xFF75C8A7)
                    }
                    drawRect(surface, Offset(c.x-210f,c.y-260f), Size(420f,520f))
                    for (row in -5..5) for (col in -4..4) {
                        val x = c.x + col * 44f + if (row % 2 == 0) 0f else 20f
                        val y = c.y + row * 46f
                        if (subject.name == "Kutya" || subject.name == "Kislány") {
                            drawLine(surface.copy(red=(surface.red*.78f).coerceIn(0f,1f)), Offset(x,y+15f), Offset(x+if(col%2==0) 12f else -9f,y-24f), 3f)
                            drawCircle(Color(0xFF8F6650).copy(alpha=.35f), 3f, Offset(x,y))
                        } else {
                            drawCircle(Color.White.copy(alpha=.20f), 12f, Offset(x,y), style=Stroke(2f))
                            drawCircle(Color(0xFF663E35).copy(alpha=.28f), 3f, Offset(x,y))
                        }
                    }
                    if (subject.name == "Bogár") {
                        drawLine(Color(0xFF5C2727), Offset(c.x-205f,c.y), Offset(c.x+205f,c.y), 5f)
                    }
                    }
                }
                2 -> {
                    if (spot == "Ruha") {
                        // Close-up of yarn: a bundle of twisted textile fibres.
                        drawCircle(Color(0xFFD8C5A5),185f,c)
                        drawCircle(Color(0xFF8D7960),185f,c,style=Stroke(7f))
                        for(i in 0..15) {
                            val a=i*(Math.PI*2/16)
                            val p=Offset(c.x+kotlin.math.cos(a).toFloat()*105f,c.y+kotlin.math.sin(a).toFloat()*105f)
                            drawCircle(Color(0xFFF0E2C8),42f,p)
                            drawCircle(Color(0xFF9E896E),42f,p,style=Stroke(3f))
                        }
                    } else {
                    // A tissue-like arrangement: many neighbouring cells working together.
                    for (row in -3..3) for (col in -3..3) {
                        val p = Offset(c.x + col*62f + if(row%2==0) 0f else 31f, c.y + row*62f)
                        drawCircle(Color(0xFFB9E0C9), 29f, p)
                        drawCircle(Color(0xFF4F9B83), 29f, p, style=Stroke(3f))
                        drawCircle(Color(0xFF587EAA), 8f, p + Offset(2f,1f))
                    }
                    }
                }
                3 -> {
                    when {
                        spot == "Ruha" -> {
                            // Individual textile filaments; deliberately no biological cell imagery.
                            for(i in -8..8) {
                                val x=c.x+i*22f
                                drawLine(Color(0xFFE9D9BB),Offset(x-18f,c.y-250f),Offset(x+18f,c.y+250f),13f)
                                drawLine(Color(0xFF9E896E),Offset(x-12f,c.y-250f),Offset(x+24f,c.y+250f),2f)
                            }
                        }
                        subject.name == "Egysejtű élőlény" -> {
                            // Paramecium-like ciliated unicellular organism schematic.
                            drawOval(Color(0xFFB9E6D0),Offset(c.x-190f,c.y-105f),Size(380f,210f))
                            drawOval(Color(0xFF4D9C83),Offset(c.x-190f,c.y-105f),Size(380f,210f),style=Stroke(8f))
                            for(i in 0..38) {
                                val a=i*(Math.PI*2/39)
                                val p=Offset(c.x+kotlin.math.cos(a).toFloat()*190f,c.y+kotlin.math.sin(a).toFloat()*105f)
                                val q=p+Offset(kotlin.math.cos(a).toFloat()*22f,kotlin.math.sin(a).toFloat()*22f)
                                drawLine(Color(0xFF4D9C83),p,q,3f)
                            }
                            drawOval(Color(0xFF647FB4),Offset(c.x-65f,c.y-38f),Size(130f,76f))
                            drawCircle(Color(0xFF4A669B),18f,c+Offset(80f,20f))
                            drawCircle(Color(0xFF78B7A1),22f,c+Offset(-112f,42f),style=Stroke(5f))
                        }
                        subject.name == "Bogár" -> {
                            // Insect epidermal cell under the cuticle.
                            drawRoundRect(Color(0xFFE9C78E),Offset(c.x-150f,c.y-115f),Size(300f,230f),androidx.compose.ui.geometry.CornerRadius(34f))
                            drawLine(Color(0xFF9C7047),Offset(c.x-170f,c.y-125f),Offset(c.x+170f,c.y-125f),12f)
                            drawOval(Color(0xFF6D8FC0),Offset(c.x-48f,c.y-35f),Size(96f,70f))
                            for(i in 0..8) drawCircle(Color(0xFFB88754),5f,Offset(c.x-110f+i*27f,c.y+75f))
                        }
                        spot == "Izom" -> {
                            // Skeletal muscle fibre: elongated, striated and multinucleated.
                            drawRoundRect(Color(0xFFE7A0A0),Offset(c.x-190f,c.y-100f),Size(380f,200f),androidx.compose.ui.geometry.CornerRadius(90f))
                            for(i in -8..8) drawLine(Color(0xFFB85F70),Offset(c.x+i*22f,c.y-88f),Offset(c.x+i*22f,c.y+88f),5f)
                            listOf(-135f,-65f,65f,135f).forEach { x -> drawOval(Color(0xFF596F9D),Offset(c.x+x-13f,c.y-12f),Size(26f,24f)) }
                        }
                        else -> {
                            // Flattened epithelial keratinocyte with a central nucleus.
                            drawOval(Color(0xFFF0C8A8),Offset(c.x-190f,c.y-105f),Size(380f,210f))
                            drawOval(Color(0xFFB77E65),Offset(c.x-190f,c.y-105f),Size(380f,210f),style=Stroke(8f))
                            drawOval(Color(0xFF718DB9),Offset(c.x-48f,c.y-42f),Size(96f,84f))
                        }
                    }
                }
                4 -> {
                    if (spot == "Ruha") {
                        // Polymer chains in a textile fibre; not a biological cell.
                        for (row in -3..3) {
                            val y=c.y+row*58f
                            for (i in 0..7) {
                                val x=c.x-175f+i*50f
                                drawLine(Color(0xFF6D8FB8),Offset(x,y),Offset(x+25f,y+if(i%2==0) 16f else -16f),5f)
                                drawCircle(Color(0xFF4F9B83),12f,Offset(x,y))
                            }
                        }
                    } else {
                    // Cell interior: nucleus, mitochondria, endoplasmic reticulum and ribosomes.
                    drawCircle(Color(0xFFB9E6D0), 196f, c)
                    drawCircle(Color(0xFF4D9C83), 196f, c, style=Stroke(8f))
                    drawCircle(Color(0xFF789BCB), 78f, c + Offset(-38f,-12f))
                    drawCircle(Color(0xFF354E7A), 28f, c + Offset(-38f,-12f))
                    for (i in 0..5) {
                        val y = c.y - 105f + i*30f
                        drawLine(Color(0xFF477E9B), Offset(c.x+45f,y), Offset(c.x+145f,y+if(i%2==0) 12f else -12f), 5f)
                    }
                    listOf(Offset(110f,-95f),Offset(112f,70f),Offset(-125f,92f),Offset(-125f,-110f)).forEach {
                        drawOval(Color(0xFFE9A66F), Offset(c.x+it.x-32f,c.y+it.y-18f), Size(64f,36f))
                        drawLine(Color(0xFFB66D45), Offset(c.x+it.x-20f,c.y+it.y), Offset(c.x+it.x+20f,c.y+it.y), 3f)
                    }
                    for (i in 0..35) {
                        val x = c.x - 150f + (i%9)*36f
                        val y = c.y - 150f + (i/9)*78f
                        drawCircle(Color(0xFF416E64), 3f, Offset(x,y))
                    }
                    }
                }
                5 -> {
                    if (spot == "Ruha") {
                        // Repeating molecular units in a polymer chain; chemistry depends on fibre type.
                        for (i in 0..9) {
                            val x=c.x-210f+i*46f
                            drawLine(Color(0xFF6D8FB8),Offset(x,c.y-24f),Offset(x+46f,c.y+24f),7f)
                            drawCircle(Color(0xFF4F9B83),17f,Offset(x,c.y-24f))
                            drawCircle(Color(0xFFE5B45F),17f,Offset(x+46f,c.y+24f))
                        }
                    } else {
                    // Schematic DNA double helix: two backbones joined by base-pair rungs.
                    for (i in 0..18) {
                        val y = c.y - 210f + i*23f
                        val phase = i * 0.62f
                        val x1 = c.x + kotlin.math.sin(phase)*82f
                        val x2 = c.x - kotlin.math.sin(phase)*82f
                        if (i > 0) {
                            val py = y - 23f
                            val p1 = c.x + kotlin.math.sin((i-1)*0.62f)*82f
                            val p2 = c.x - kotlin.math.sin((i-1)*0.62f)*82f
                            drawLine(Color(0xFF398B83), Offset(p1,py), Offset(x1,y), 9f)
                            drawLine(Color(0xFF4E77B5), Offset(p2,py), Offset(x2,y), 9f)
                        }
                        drawLine(Color(0xFFE5B45F), Offset(x1,y), Offset(x2,y), 6f)
                        drawCircle(Color(0xFF398B83), 8f, Offset(x1,y))
                        drawCircle(Color(0xFF4E77B5), 8f, Offset(x2,y))
                    }
                    }
                }
                6 -> {
                    // Modern schematic atom model: a compact nucleus and diffuse orbitals,
                    // not electrons travelling on literal planetary tracks.
                    drawOval(Color(0xFF7FA6D8).copy(alpha=.12f), Offset(c.x-170f,c.y-95f), Size(340f,190f))
                    drawOval(Color(0xFF7FA6D8).copy(alpha=.18f), Offset(c.x-95f,c.y-170f), Size(190f,340f))
                    drawOval(Color(0xFF527DB2), Offset(c.x-38f,c.y-38f), Size(76f,76f))
                    for (i in 0..7) {
                        val angle = i * (Math.PI/4.0)
                        val p = Offset(c.x + kotlin.math.cos(angle).toFloat()*27f, c.y + kotlin.math.sin(angle).toFloat()*27f)
                        drawCircle(if(i%2==0) Color(0xFFD66F62) else Color(0xFFE6C16D), 13f, p)
                    }
                    drawCircle(Color(0xFF397FBA), 12f, Offset(c.x+130f,c.y-45f))
                    drawCircle(Color(0xFF397FBA), 12f, Offset(c.x-80f,c.y+135f))
                }
                else -> {
                    // Conceptual proton model: three valence quarks bound by gluon fields.
                    drawCircle(Color(0xFFB9D7E8), 178f, c)
                    drawCircle(Color(0xFF477DA3), 178f, c, style=Stroke(8f))
                    val q1 = c + Offset(-72f,-48f)
                    val q2 = c + Offset(76f,-54f)
                    val q3 = c + Offset(0f,82f)
                    drawLine(Color(0xFFB45F56), q1, q2, 13f)
                    drawLine(Color(0xFFB45F56), q2, q3, 13f)
                    drawLine(Color(0xFFB45F56), q3, q1, 13f)
                    drawCircle(Color(0xFFE47767), 48f, q1)
                    drawCircle(Color(0xFFE7BE63), 48f, q2)
                    drawCircle(Color(0xFF6A9EC9), 48f, q3)
                    for (i in 0..11) {
                        val a = i * (Math.PI/6.0)
                        drawCircle(Color.White.copy(alpha=.65f), 5f, Offset(c.x+kotlin.math.cos(a).toFloat()*135f,c.y+kotlin.math.sin(a).toFloat()*135f))
                    }
                }
            }
            if (stageIndex == 0) {
                hotspotPositions(subject).forEachIndexed { index, point ->
                    if (index > 0) {
                        val p = c + point
                        drawCircle(Color.White.copy(alpha = .95f), 25f, p, style = Stroke(5f))
                        drawCircle(Color(0xFF174E46), 5f, p)
                    }
                }
            }
        }
    }
}
