package hu.muzsielod.vilagunk

import android.content.res.Configuration
import android.graphics.BitmapFactory
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.ln
import kotlin.math.roundToInt

private data class Hotspot(val label: String, val x: Float, val y: Float, val description: String = "")
private data class Subject(
    val name: String,
    val emoji: String,
    val tint: Color,
    val intro: String,
    val spots: List<Hotspot>,
    val atlasId: String
)
private data class Stage(val title: String, val scale: String, val text: String)

private val subjects = listOf(
    Subject("Egysejtű élőlény", "🦠", Color(0xFF69A98A), "Egyetlen sejtben is elfér egy teljes élőlény. Fedezd fel a részeit!",
        listOf(
            Hotspot("Egész papucsállatka",.50f,.50f,"A papucsállatka egyetlen sejtből álló, csillókkal mozgó egysejtű élőlény."),
            Hotspot("Csillók",.77f,.18f,"Az apró csillók összehangolt mozgása hajtja előre az állatot, és segít a táplálék felé terelésében."),
            Hotspot("Sejthártya / Pellicula",.78f,.25f,"A pellicula a sejthártyával együtt rugalmas, mégis megtartott alakú külső burkot alkot."),
            Hotspot("Lüktető űröcske",.73f,.34f,"Összegyűjti és kipumpálja a fölösleges vizet; fontos a vízháztartás szabályozásában."),
            Hotspot("Nagy mag (makronukleusz)",.70f,.43f,"A makronukleusz a sejt mindennapi működését irányító örökítőanyag nagy részét tartalmazza."),
            Hotspot("Kis mag (mikronukleusz)",.76f,.50f,"A mikronukleusz a genetikai információ átadásában és az ivaros folyamatokban fontos."),
            Hotspot("Sejtszáj (cytostoma)",.77f,.57f,"A sejtszáj nyílásán keresztül jutnak be a táplálékrészecskék."),
            Hotspot("Sejtgarat",.79f,.63f,"A sejtgarat a sejtszájtól befelé vezető csatorna, amely a táplálékot a sejt belsejébe vezeti."),
            Hotspot("Emésztő űröcske",.76f,.71f,"Az emésztő űröcskében enzimek bontják le a felvett táplálékot."),
            Hotspot("Sejtalap (cytoproct)",.75f,.79f,"A sejtalapon keresztül távozhatnak az emésztetlen maradványok."),
            Hotspot("Endoplazma",.57f,.80f,"A sejt belső állománya, amelyben a sejtszervecskék helyezkednek el.")
        ),"paramecium"),
    Subject("Bogár", "🐞", Color(0xFFE45B52), "Fedezd fel a hétpettyes katicabogár testfelépítését!",
        listOf(
            Hotspot("Egész bogár",.52f,.50f,"A hétpettyes katicabogár (Coccinella septempunctata) teste fejre, torra és potrohra tagolódik; hossza általában 5–8 mm."),
            Hotspot("Fej",.50f,.26f,"A fejen találhatók az érzékszervek és a szájszervek."),
            Hotspot("Csáp",.42f,.20f,"A csápok tapintásra és szagok érzékelésére szolgálnak."),
            Hotspot("Összetett szem",.43f,.34f,"Az összetett szem sok apró látóegységből, ommatídiumból épül fel."),
            Hotspot("Előtor / tor",.50f,.38f,"A torhoz kapcsolódik a három pár ízelt láb; a szárnyak is a torhoz kötődnek."),
            Hotspot("Pajzs / Scutellum",.51f,.43f,"A scutellum a tor hátoldalán, a szárnyfedők tövénél látható kis pajzs alakú lemez."),
            Hotspot("Szárnyfedők",.50f,.61f,"A kemény, színes szárnyfedők védik az alattuk összehajtott hártyás repülőszárnyakat."),
            Hotspot("Pöttyök",.61f,.62f,"A hétpettyes katicán rendszerint hét fekete folt látható a két szárnyfedőn."),
            Hotspot("Lábak",.46f,.77f,"A katicának három pár ízelt lába van, amelyek járásra és kapaszkodásra szolgálnak."),
            Hotspot("Lábíz / karom",.29f,.78f,"A lábfej végén található karmok segítik a kapaszkodást.")
        ),"ladybug"),
    Subject("Kutya", "🐶", Color(0xFFD49A58), "Fedezd fel a kölyökkutya testét, érzékszerveit és mancsát!",
        listOf(
            Hotspot("Egész kutya",.52f,.52f,"A házi kutya (Canis lupus familiaris) testfelépítése a futáshoz, érzékeléshez és sokféle mozgáshoz alkalmazkodott."),
            Hotspot("Fej / arckoponya",.35f,.25f,"A koponya védi az agyat, és tartja az arc, az állkapocs és az érzékszervek szerkezetét."),
            Hotspot("Orrtükör (Rhinarium)",.31f,.36f,"Az orrtükör szőrtelen, nedves felszínű terület az orr végén, fontos szereppel a szaglásban."),
            Hotspot("Tapintószőrök",.28f,.42f,"A bajuszszálak és más tapintószőrök a közeli tárgyakról adnak információt."),
            Hotspot("Fülkagyló",.51f,.25f,"A fülkagyló összegyűjti a hanghullámokat és a hallójárat felé vezeti őket."),
            Hotspot("Nyak",.55f,.34f,"A nyak tartja a fejet; izmok, erek és idegek haladnak benne."),
            Hotspot("Marmagasság / mar",.62f,.37f,"A mar a lapockák fölötti testtájék; a kutya magasságát hagyományosan itt mérik."),
            Hotspot("Hát",.72f,.43f,"A hát a törzs felső része, amelyet a gerinc és az izmok támasztanak."),
            Hotspot("Farok",.87f,.55f,"A farok a gerinc folytatása; a kommunikációban és egyensúlyozásban is szerepet játszik."),
            Hotspot("Mellkas",.47f,.60f,"A mellkas csontos váza védi a szívet és a tüdőt."),
            Hotspot("Has",.65f,.68f,"A hasüregben található többek között az emésztőrendszer számos szerve."),
            Hotspot("Elülső végtag",.46f,.78f,"Az elülső végtagok a test súlyának jelentős részét viselik."),
            Hotspot("Hátsó végtag",.79f,.77f,"A hátsó végtagok izmai adják a futás és ugrás hajtóerejének nagy részét."),
            Hotspot("Mancs / talppárnák",.84f,.84f,"A talppárnák tompítják a lépések ütődését, a karmok segítik a kapaszkodást."),
            Hotspot("Fogazat (tejfogak)",.20f,.61f,"A kölyökkutyának először tejfogai nőnek, amelyeket később maradó fogak váltanak fel.")
        ),"dog"),
    Subject("Kislány", "👧", Color(0xFF62A9C9), "Fedezd fel az emberi test főbb részeit és érzékszerveit!",
        listOf(
            Hotspot("Egész test",.50f,.50f,"Az emberi test szervrendszerek együttműködésével működik. A képen egy gyermek testtájékai láthatók."),
            Hotspot("Fej / haj",.56f,.18f,"A fejben található az agy és több fontos érzékszerv; a haj a fejbőr szőrtüszőiből nő."),
            Hotspot("Arc / érzékszervek",.48f,.26f,"A szem, a fül, az orr és a nyelv különböző érzékszervi információkat gyűjt."),
            Hotspot("Nyak",.52f,.34f,"A nyak tartja a fejet, és összeköti azt a törzzsel."),
            Hotspot("Mellkas",.52f,.43f,"A mellkasban található a szív és a tüdő; a bordák védik ezeket a szerveket."),
            Hotspot("Váll",.68f,.40f,"A vállízület nagy mozgástartományt biztosít a karnak."),
            Hotspot("Kézfej / ujjak",.42f,.53f,"A kéz csontjai, izmai és inai teszik lehetővé a fogást és a finom mozgásokat."),
            Hotspot("Felkar",.63f,.49f,"A felkar egyetlen hosszú csontja a felkarcsont."),
            Hotspot("Alkar",.65f,.56f,"Az alkarban két csont, az orsócsont és a singcsont található."),
            Hotspot("Törzs / has",.55f,.58f,"A törzs tartalmazza a mellkasi, hasi és kismedencei testüregeket."),
            Hotspot("Comb",.55f,.69f,"A comb fő csontja a combcsont, a test leghosszabb csontja."),
            Hotspot("Térd",.57f,.76f,"A térdízület összeköti a combot és a lábszárat; a térdkalács védi az ízületet."),
            Hotspot("Lábszár",.58f,.83f,"A lábszár két csontja a sípcsont és a szárkapocscsont."),
            Hotspot("Boka",.58f,.90f,"A bokaízület teszi lehetővé a láb fel-le mozgatását."),
            Hotspot("Lábfej",.58f,.94f,"A lábfej csontjai és izmai támasztják a testet és segítik a járást."),
            Hotspot("Ujjlenyomat",.12f,.62f,"Az ujjbegyek bőrlécei egyénenként változatos mintázatot alkotnak.")
        ),"girl")
)
private val stages = listOf(
    Stage("A teljes élőlény", "méter – centiméter", "Innen indul a felfedezés. Válassz ki egy érdekes részt, és közelíts rá két ujjal!"),
    Stage("A felszín", "centiméter – milliméter", "A felszíni részletek makrofotókon és közeli felvételeken vizsgálhatók."),
    Stage("Szövetek", "milliméter – mikrométer", "A szövetek valódi mikroszkópos felvételeken láthatók. A pontos szövettípus az élőlénytől és a kiválasztott testrésztől függ."),
    Stage("Sejtek", "kb. 10–100 µm", "A sejtek alakja és felépítése szövetenként és élőlényenként különbözik."),
    Stage("A sejt belseje", "mikrométeres világ", "A sejtszervecskék bemutatása külön, feliratozott tudományos ábra lehet; nem egy hagyományos fénykép."),
    Stage("Molekulák", "nanométeres világ", "A molekulák szerkezetét modellekkel és mérésekkel ismerjük meg."),
    Stage("Atomok", "kb. 0,1 nm", "Az atom nem úgy néz ki, mint egy apró golyó. Az ábra az atom kvantumos modelljét szemlélteti."),
    Stage("Kvarkok", "a proton belseje", "A kvarkok nem fényképezhetők le. A proton belsejét részecskefizikai modellek és kísérletek segítségével írjuk le.")
)

private fun atlasPath(subject: Subject, spot: String, stage: Int): String? {
    if (stage == 0) return "atlas/${subject.atlasId}/full.jpg"
    val region = when {
        spot == "Ruha" -> "fabric"
        spot == "Egész bogár" || spot == "Páncél" || spot == "Szárny" -> "elytra"
        spot == "Egész kutya" || spot == "Szőr" -> "hair"
        spot == "Egész test" || spot == "Bőr" -> "skin"
        spot == "Izom" -> "muscle"
        spot == "Haj" -> "hair"
        spot == "Szem" -> "eye"
        spot == "Orr" -> "nose"
        spot == "Tappancs" || spot == "Láb" -> "limb"
        spot == "Sejtmag" || spot == "Sejtplazma" -> "cell"
        else -> "surface"
    }
    // Only show a layer when we have a source image that actually depicts this
    // subject/region. Never recycle a generic cell or an unrelated organism image.
    if (subject.atlasId == "ladybug" && region == "elytra") {
        return when (stage) {
            1 -> "atlas/ladybug/elytra_macro.jpg"
            2 -> "atlas/ladybug/elytra_sem.jpg"
            else -> null
        }
    }
    if (subject.atlasId == "girl" && region == "skin" && stage == 2) {
        return "atlas/girl/skin_tissue.jpg"
    }
    return null
}

@Composable
private fun rememberAtlasImage(path: String?): ImageBitmap? {
    val context = LocalContext.current
    val state by produceState<ImageBitmap?>(initialValue = null, path) {
        value = if (path == null) null else withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open(path).use { stream ->
                    BitmapFactory.decodeStream(stream)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }
    return state
}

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
    var showCredits by rememberSaveable { mutableStateOf(false) }
    var spotIndex by rememberSaveable { mutableIntStateOf(0) }
    var resetToken by rememberSaveable { mutableIntStateOf(0) }
    val selected = subjects.getOrNull(selectedIndex)
    val spot = selected?.spots?.getOrNull(spotIndex)?.label.orEmpty()
    val stageIndex = (ln(zoom.coerceAtLeast(1f)) / ln(2f)).toInt().coerceIn(stages.indices)
    val stage = when {
        spot == "Ruha" && stageIndex == 1 -> Stage("A ruha szövete", "szálak és fonalak", "A felületi mintázatot a láncfonalak és vetülékfonalak szövedéke adja.")
        spot == "Ruha" && stageIndex == 2 -> Stage("Fonalak", "milliméteres világ", "A fonal sok vékony textilszálból sodródik vagy fonódik össze.")
        spot == "Ruha" && stageIndex == 3 -> Stage("Textilszálak", "mikrométeres világ", "A szálak alakja és felszíne az alapanyagtól függ.")
        spot == "Ruha" && stageIndex == 4 -> Stage("Polimerláncok", "nanométeres világ", "A textilszálak hosszú molekulaláncokból épülnek fel.")
        selected?.atlasId == "ladybug" && spot in listOf("Egész bogár", "Páncél", "Szárny") && stageIndex == 1 ->
            Stage("Katicabogár – makrofotó", "közeli fénykép", "Egy másik katicabogár külön makrofotója. A képváltás új felvételre vált, nem ugyanazon állat digitális nagyítása.")
        selected?.atlasId == "ladybug" && spot in listOf("Egész bogár", "Páncél", "Szárny") && stageIndex == 2 ->
            Stage("Bogár fedőszárnya", "elektronmikroszkóp · 400×", "Elektronmikroszkópos felvétel egy bogár fedőszárnyáról (elytron). Külön mikroszkópos minta, nem a kezdőfotón látható katicáról készült nagyítás.")
        selected?.atlasId == "girl" && spot == "Bőr" && stageIndex == 2 ->
            Stage("Emberi bőr szövettana", "fénymikroszkópos metszet", "Valódi emberi bőrmetszet, szőrtüszőkkel és bőrrétegekkel. Oktatási minta, nem a kezdőfotón szereplő személyből származik.")
        else -> stages[stageIndex]
    }
    val pagerState = rememberPagerState(pageCount = { subjects.size })
    val isLandscape = androidx.compose.ui.platform.LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    LaunchedEffect(isLandscape) { panX = 0f; panY = 0f }

    fun resetExploration() {
        zoom = 1f
        panX = 0f
        panY = 0f
        spotIndex = 0
        info = true
        resetToken++
    }
    fun selectSpot(index: Int) {
        if (selected == null || index !in selected.spots.indices) return
        spotIndex = index
        val selectedLabel = selected.spots[index].label
        zoom = when {
            index == 0 -> 1f
            selected.atlasId == "ladybug" && selectedLabel in listOf("Egész bogár", "Páncél", "Szárny") -> 2f
            selected.atlasId == "girl" && selectedLabel == "Bőr" -> 4f
            else -> 1.5f
        }
        panX = 0f
        panY = 0f
        resetToken++
    }
    fun updateTransform(factor: Float, centroid: Offset, delta: Offset, center: Offset, sceneSize: Size) {
        val nextZoom = (zoom * factor).coerceIn(1f, 128f)
        val applied = nextZoom / zoom
        val rawX = centroid.x - center.x - (centroid.x - center.x - panX) * applied + delta.x
        val rawY = centroid.y - center.y - (centroid.y - center.y - panY) * applied + delta.y
        val maxX = (sceneSize.width * (nextZoom - 1f) / 2f).coerceAtLeast(0f)
        val maxY = (sceneSize.height * (nextZoom - 1f) / 2f).coerceAtLeast(0f)
        panX = rawX.coerceIn(-maxX, maxX)
        panY = rawY.coerceIn(-maxY, maxY)
        zoom = nextZoom
    }

    BackHandler(enabled = selected != null) {
        selectedIndex = -1
        resetExploration()
    }

    MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF276B61), background = Color(0xFFF5F2E9))) {
        Surface(Modifier.fillMaxSize(), color = Color(0xFFF5F2E9)) {
            if (selected == null) {
                Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).background(Color(0xFFF5F2E9)).padding(horizontal = 14.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Világunk", fontSize = 27.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF23443D))
                    Text("Válassz, mit szeretnél felfedezni!", fontSize = 14.sp, color = Color(0xFF64756E), modifier = Modifier.padding(top = 3.dp, bottom = 12.dp))
                    val homeOrder = listOf(1, 3, 2, 0)
                    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        HomeSubjectCard(subjects[homeOrder[0]], "home/ladybug.jpg", Modifier.weight(1f).fillMaxHeight()) { selectedIndex = homeOrder[0]; resetExploration() }
                        HomeSubjectCard(subjects[homeOrder[1]], "home/girl.jpg", Modifier.weight(1f).fillMaxHeight()) { selectedIndex = homeOrder[1]; resetExploration() }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        HomeSubjectCard(subjects[homeOrder[2]], "home/dog.jpg", Modifier.weight(1f).fillMaxHeight()) { selectedIndex = homeOrder[2]; resetExploration() }
                        HomeSubjectCard(subjects[homeOrder[3]], "home/paramecium.jpg", Modifier.weight(1f).fillMaxHeight()) { selectedIndex = homeOrder[3]; resetExploration() }
                    }
                    Text("Érintsd meg a képet a felfedezéshez", Modifier.padding(top = 10.dp), fontSize = 11.sp, color = Color(0xFF718079))
                }
            } else {
                Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = if (isLandscape) 0.dp else 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { selectedIndex = -1; resetExploration() }) { Text("‹ Vissza") }
                        Column(Modifier.weight(1f)) {
                            Text(selected.name, fontSize = if (isLandscape) 17.sp else 20.sp, fontWeight = FontWeight.Bold)
                            Text(spot, fontSize = 12.sp, color = Color.Gray)
                        }
                        TextButton(onClick = { showCredits = true }) { Text("Képek", fontSize = 13.sp) }
                        TextButton(onClick = { resetExploration() }) { Text("Újrakezdés", fontSize = 13.sp) }
                    }
                    Column(Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 4.dp)) {
                        Text("Felfedezhető részek", Modifier.padding(start = 14.dp, bottom = 2.dp), color = Color(0xFF68766F), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            selected.spots.forEachIndexed { index, item ->
                                FilterChip(selected = spotIndex == index, onClick = { selectSpot(index) }, label = { Text(item.label) })
                            }
                        }
                    }
                    if (isLandscape) {
                        Row(Modifier.weight(1f).fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(Modifier.weight(1f).fillMaxHeight()) {
                                PhotoZoomScene(selected, spot, stageIndex, zoom, Offset(panX, panY), resetToken,
                                    onTransform = { f, c, d, center, size -> updateTransform(f, c, d, center, size) },
                                    onHotspotTap = { selectSpot(it) })
                                ZoomReadout(zoom, stage.scale, Modifier.align(Alignment.TopEnd))
                                FilledTonalButton(onClick = { info = !info }, Modifier.align(Alignment.BottomEnd).padding(8.dp)) { Text(if (info) "Leírás elrejtése" else "Mit látok?") }
                            }
                            if (info) DescriptionPanel(stage, selected.spots[spotIndex], Modifier.width(230.dp).fillMaxHeight())
                        }
                    } else {
                        Box(Modifier.weight(1f).fillMaxWidth().padding(10.dp)) {
                            PhotoZoomScene(selected, spot, stageIndex, zoom, Offset(panX, panY), resetToken,
                                onTransform = { f, c, d, center, size -> updateTransform(f, c, d, center, size) },
                                onHotspotTap = { selectSpot(it) })
                            ZoomReadout(zoom, stage.scale, Modifier.align(Alignment.TopEnd))
                            FilledTonalButton(onClick = { info = !info }, Modifier.align(Alignment.BottomEnd).padding(12.dp)) { Text(if (info) "Leírás elrejtése" else "Mit látok?") }
                        }
                        if (info) DescriptionPanel(stage, selected.spots[spotIndex], Modifier.fillMaxWidth())
                    }
                }
            }
            if (showCredits) {
                AlertDialog(
                    onDismissRequest = { showCredits = false },
                    title = { Text("A képek forrásai") },
                    text = {
                        Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                            Text(
                                "Katicabogár – teljes fotó: CECILIJA1122, CC0 1.0.\n\n" +
                                "Katicabogár makrofotó: Mathieu Landretti, CC BY-SA 4.0.\n\n" +
                                "Bogár fedőszárny SEM: Gabriel Ewig, CC BY 4.0. Külön minta, nem a kezdőfotón szereplő állat.\n\n" +
                                "Kutya: Editor abcdef, CC0 1.0.\n\n" +
                                "Kislány: Monica Gozalo, CC0 1.0 (eredeti Unsplash-közzététel 2017. június 5. előtt).\n\n" +
                                "Emberi bőr szövettana: Pathologist without beard, CC BY 4.0. Általános szövettani minta.\n\n" +
                                "Papucsállatka: MTadey, CC BY 4.0.\n\n" +
                                "A forrásoldalak és licencfeltételek: ASSET_CREDITS.md a projektben.",
                                fontSize = 13.sp, lineHeight = 19.sp
                            )
                        }
                    },
                    confirmButton = { TextButton(onClick = { showCredits = false }) { Text("Bezárás") } }
                )
            }
        }
    }
}


@Composable
private fun HomeSubjectCard(subject: Subject, imagePath: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val bitmap = rememberAtlasImage(imagePath)
    Surface(modifier = modifier.clickable(onClick = onClick), color = Color.White, shape = RoundedCornerShape(20.dp), shadowElevation = 4.dp) {
        Column(Modifier.fillMaxSize().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (bitmap != null) {
                Image(bitmap = bitmap, contentDescription = subject.name, modifier = Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(14.dp)), contentScale = ContentScale.Fit)
            } else {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { Text(subject.emoji, fontSize = 56.sp) }
            }
            Text(subject.name, Modifier.padding(top = 7.dp, bottom = 2.dp), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color(0xFF23443D))
            Text("Felfedezem  ›", fontSize = 12.sp, color = subject.tint, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun ZoomReadout(zoom: Float, scale: String, modifier: Modifier = Modifier) {
    Column(modifier.padding(8.dp), horizontalAlignment = Alignment.End) {
        Surface(color = Color(0xCC18332F), shape = RoundedCornerShape(12.dp)) {
            Text("Nagyítás: " + String.format(java.util.Locale("hu", "HU"), "%.1f", zoom) + "×", Modifier.padding(9.dp), color = Color.White, fontSize = 11.sp)
        }
        Spacer(Modifier.height(4.dp))
        Surface(color = Color(0xCC18332F), shape = RoundedCornerShape(12.dp)) {
            Text(scale, Modifier.padding(8.dp), color = Color.White, fontSize = 10.sp)
        }
    }
}

@Composable
private fun DescriptionPanel(stage: Stage, part: Hotspot, modifier: Modifier = Modifier) {
    Surface(modifier, color = Color(0xFFFDFBF4), shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp), shadowElevation = 6.dp) {
        Column(Modifier.padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.Center) {
            Text(part.label, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF23443D))
            Spacer(Modifier.height(6.dp))
            Text(part.description.ifBlank { "Válassz ki egy testrészt a fenti listából, hogy megismerd." }, color = Color(0xFF52645E), fontSize = 13.sp, lineHeight = 18.sp)
            Spacer(Modifier.height(12.dp))
            Divider(color = Color(0xFFDCE4DD))
            Spacer(Modifier.height(10.dp))
            Text(stage.title, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(stage.scale, color = Color(0xFF39766B), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(stage.text, color = Color(0xFF52645E), fontSize = 12.sp, lineHeight = 17.sp)
            Spacer(Modifier.height(8.dp))
            Text("Két ujjal nagyíts • Húzd a képet", color = Color(0xFF718079), fontSize = 10.sp)
        }
    }
}

@Composable
private fun PhotoZoomScene(
    subject: Subject, spot: String, stageIndex: Int, zoom: Float, pan: Offset, resetToken: Int,
    onTransform: (Float, Offset, Offset, Offset, Size) -> Unit, onHotspotTap: (Int) -> Unit
) {
    val path = atlasPath(subject, spot, stageIndex)
    val bitmap = rememberAtlasImage(path)
    BoxWithConstraints(
        Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)).background(Color(0xFF172B27)).clipToBounds()
            .pointerInput(subject.name, resetToken) {
                detectTransformGestures { centroid, delta, factor, _ ->
                    onTransform(factor, centroid, delta, Offset(size.width / 2f, size.height / 2f), Size(size.width.toFloat(), size.height.toFloat()))
                }
            }
    ) {
        if (bitmap != null) {
            val ratio = bitmap.width.toFloat() / bitmap.height.toFloat()
            val imageWidth = if (maxWidth / maxHeight > ratio) maxHeight * ratio else maxWidth
            val imageHeight = imageWidth / ratio
            Box(Modifier.width(imageWidth).height(imageHeight).align(Alignment.Center).graphicsLayer {
                val layerZoom = zoom / (1 shl stageIndex).toFloat()
                scaleX = layerZoom
                scaleY = layerZoom
                translationX = pan.x
                translationY = pan.y
            }) {
                Image(bitmap, contentDescription = "${subject.name} – ${stageIndex + 1}. nagyítási szint", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
                // The provided reference diagrams contain embedded callouts.
                // Until clean artwork is integrated, anatomy parts are selected
                // through the interactive label chips above the image.
            }
        } else {
            Column(Modifier.align(Alignment.Center).padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("📷", fontSize = 46.sp)
                Spacer(Modifier.height(12.dp))
                Text("A valódi képanyag még nincs telepítve", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Spacer(Modifier.height(8.dp))
                Text(
                    path ?: "Ehhez a szinthez tudományos modell szükséges.",
                    color = Color(0xFFB8C9C2), fontSize = 11.sp
                )
                Spacer(Modifier.height(8.dp))
                Text("Nem helyettesítjük a fényképet kitalált geometriai rajzzal.", color = Color(0xFFD9E4DF), fontSize = 12.sp)
            }
        }
    }
}
