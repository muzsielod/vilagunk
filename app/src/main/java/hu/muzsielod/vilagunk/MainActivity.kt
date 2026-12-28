package hu.muzsielod.vilagunk

import android.content.res.Configuration
import android.graphics.BitmapFactory
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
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
import androidx.compose.ui.unit.IntSize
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

// Keep image-layer changes stable when a pinch gesture jitters around a 2x boundary.
internal fun stageIndexAfterZoom(currentStageIndex: Int, nextZoom: Float, maxStageIndex: Int): Int {
    var result = currentStageIndex.coerceIn(0, maxStageIndex.coerceAtLeast(0))
    val last = maxStageIndex.coerceAtLeast(0)
    while (result < last && nextZoom >= (1 shl (result + 1)).toFloat() * 1.02f) result++
    while (result > 0 && nextZoom < (1 shl result).toFloat() * 0.98f) result--
    return result
}

private val subjects = listOf(
    Subject("Egysejtű élőlény", "🦠", Color(0xFF69A98A), "Egyetlen sejtben is elfér egy teljes élőlény. Fedezd fel a részeit!",
        listOf(
            Hotspot("Egész papucsállatka",.51f,.53f,"A papucsállatka egyetlen sejtből álló, csillókkal mozgó egysejtű élőlény."),
            Hotspot("Csillók",.65f,.22f,"Az apró csillók összehangolt mozgása hajtja előre az állatot, és segít a táplálék felé terelésében."),
            Hotspot("Sejthártya / Pellicula",.64f,.30f,"A pellicula a sejthártyával együtt rugalmas, mégis megtartott alakú külső burkot alkot."),
            Hotspot("Lüktető űröcske",.57f,.36f,"Összegyűjti és kipumpálja a fölösleges vizet; fontos a vízháztartás szabályozásában."),
            Hotspot("Nagy mag (makronukleusz)",.50f,.50f,"A makronukleusz a sejt mindennapi működését irányító örökítőanyag nagy részét tartalmazza."),
            Hotspot("Kis mag (mikronukleusz)",.53f,.55f,"A mikronukleusz a genetikai információ átadásában és az ivaros folyamatokban fontos."),
            Hotspot("Sejtszáj (cytostoma)",.55f,.61f,"A sejtszáj nyílásán keresztül jutnak be a táplálékrészecskék."),
            Hotspot("Sejtgarat",.54f,.66f,"A sejtgarat a sejtszájtól befelé vezető csatorna, amely a táplálékot a sejt belsejébe vezeti."),
            Hotspot("Emésztő űröcske",.52f,.72f,"Az emésztő űröcskében enzimek bontják le a felvett táplálékot."),
            Hotspot("Sejtalap (cytoproct)",.51f,.79f,"A sejtalapon keresztül távozhatnak az emésztetlen maradványok."),
            Hotspot("Endoplazma",.47f,.74f,"A sejt belső állománya, amelyben a sejtszervecskék helyezkednek el.")
        ),"paramecium"),
    Subject("Bogár", "🐞", Color(0xFFE45B52), "Fedezd fel a hétpettyes katicabogár testfelépítését!",
        listOf(
            Hotspot("Egész bogár",.52f,.50f,"A hétpettyes katicabogár (Coccinella septempunctata) teste fejre, torra és potrohra tagolódik; hossza általában 5–8 mm."),
            Hotspot("Fej",.50f,.26f,"A fejen találhatók az érzékszervek és a szájszervek."),
            Hotspot("Csáp",.42f,.20f,"A csápok tapintásra és szagok érzékelésére szolgálnak."),
            Hotspot("Összetett szem",.48f,.28f,"Az összetett szem sok apró látóegységből, ommatídiumból épül fel."),
            Hotspot("Előtor / tor",.50f,.38f,"A torhoz kapcsolódik a három pár ízelt láb; a szárnyak is a torhoz kötődnek."),
            Hotspot("Pajzs / Scutellum",.51f,.43f,"A scutellum a tor hátoldalán, a szárnyfedők tövénél látható kis pajzs alakú lemez."),
            Hotspot("Szárnyfedők",.50f,.61f,"A kemény, színes szárnyfedők védik az alattuk összehajtott hártyás repülőszárnyakat."),
            Hotspot("Pöttyök",.61f,.62f,"A hétpettyes katicán rendszerint hét fekete folt látható a két szárnyfedőn."),
            Hotspot("Lábak",.46f,.77f,"A katicának három pár ízelt lába van, amelyek járásra és kapaszkodásra szolgálnak."),
            Hotspot("Lábíz / karom",.29f,.78f,"A lábfej végén található karmok segítik a kapaszkodást.")
        ),"ladybug"),
    Subject("Kutya", "🐶", Color(0xFFD49A58), "Fedezd fel a kölyökkutya testét, érzékszerveit és mancsát!",
        listOf(
            Hotspot("Egész kutya",.57f,.55f,"A házi kutya (Canis lupus familiaris) testfelépítése a futáshoz, érzékeléshez és sokféle mozgáshoz alkalmazkodott."),
            Hotspot("Fej / arckoponya",.31f,.39f,"A koponya védi az agyat, és tartja az arc, az állkapocs és az érzékszervek szerkezetét."),
            Hotspot("Orrtükör (Rhinarium)",.27f,.47f,"Az orrtükör szőrtelen, nedves felszínű terület az orr végén, fontos szereppel a szaglásban."),
            Hotspot("Tapintószőrök",.30f,.50f,"A bajuszszálak és más tapintószőrök a közeli tárgyakról adnak információt."),
            Hotspot("Fülkagyló",.40f,.38f,"A fülkagyló összegyűjti a hanghullámokat és a hallójárat felé vezeti őket."),
            Hotspot("Nyak",.42f,.48f,"A nyak tartja a fejet; izmok, erek és idegek haladnak benne."),
            Hotspot("Marmagasság / mar",.57f,.43f,"A mar a lapockák fölötti testtájék; a kutya magasságát hagyományosan itt mérik."),
            Hotspot("Hát",.64f,.47f,"A hát a törzs felső része, amelyet a gerinc és az izmok támasztanak."),
            Hotspot("Farok",.87f,.57f,"A farok a gerinc folytatása; a kommunikációban és egyensúlyozásban is szerepet játszik."),
            Hotspot("Mellkas",.43f,.60f,"A mellkas csontos váza védi a szívet és a tüdőt."),
            Hotspot("Has",.60f,.66f,"A hasüregben található többek között az emésztőrendszer számos szerve."),
            Hotspot("Elülső végtag",.43f,.75f,"Az elülső végtagok a test súlyának jelentős részét viselik."),
            Hotspot("Hátsó végtag",.75f,.73f,"A hátsó végtagok izmai adják a futás és ugrás hajtóerejének nagy részét."),
            Hotspot("Mancs / talppárnák",.75f,.81f,"A talppárnák tompítják a lépések ütődését, a karmok segítik a kapaszkodást."),
            Hotspot("Fogazat (tejfogak)",.27f,.44f,"A kölyökkutyának először tejfogai nőnek, amelyeket később maradó fogak váltanak fel.")
        ),"dog"),
    Subject("Kislány", "👧", Color(0xFF62A9C9), "Fedezd fel az emberi test főbb részeit és érzékszerveit!",
        listOf(
            Hotspot("Egész test",.50f,.50f,"Az emberi test szervrendszerek együttműködésével működik. A képen egy gyermek testtájékai láthatók."),
            Hotspot("Fej / haj",.53f,.25f,"A fejben található az agy és több fontos érzékszerv; a haj a fejbőr szőrtüszőiből nő."),
            Hotspot("Arc / érzékszervek",.48f,.26f,"A szem, a fül, az orr és a nyelv különböző érzékszervi információkat gyűjt."),
            Hotspot("Nyak",.52f,.34f,"A nyak tartja a fejet, és összeköti azt a törzzsel."),
            Hotspot("Mellkas",.52f,.43f,"A mellkasban található a szív és a tüdő; a bordák védik ezeket a szerveket."),
            Hotspot("Váll",.56f,.40f,"A vállízület nagy mozgástartományt biztosít a karnak."),
            Hotspot("Kézfej / ujjak",.43f,.59f,"A kéz csontjai, izmai és inai teszik lehetővé a fogást és a finom mozgásokat."),
            Hotspot("Felkar",.57f,.50f,"A felkar egyetlen hosszú csontja a felkarcsont."),
            Hotspot("Alkar",.57f,.57f,"Az alkarban két csont, az orsócsont és a singcsont található."),
            Hotspot("Törzs / has",.52f,.57f,"A törzs tartalmazza a mellkasi, hasi és kismedencei testüregeket."),
            Hotspot("Comb",.53f,.68f,"A comb fő csontja a combcsont, a test leghosszabb csontja."),
            Hotspot("Térd",.53f,.75f,"A térdízület összeköti a combot és a lábszárat; a térdkalács védi az ízületet."),
            Hotspot("Lábszár",.54f,.82f,"A lábszár két csontja a sípcsont és a szárkapocscsont."),
            Hotspot("Boka",.54f,.87f,"A bokaízület teszi lehetővé a láb fel-le mozgatását."),
            Hotspot("Lábfej",.55f,.90f,"A lábfej csontjai és izmai támasztják a testet és segítik a járást."),
            Hotspot("Bőr",.62f,.55f,"A bőr külső rétegét a felhám alkotja. Véd a környezet hatásaitól, és érzékelő idegvégződéseket is tartalmaz."),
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
private val parameciumStages = listOf(
    Stage("A teljes papucsállatka", "mikroszkopikus élőlény", "A papucsállatka egyetlen sejtből álló élőlény. Nincsenek szövetei vagy különálló sejtjei."),
    Stage("A sejtfelszín és a csillók", "mikrométeres felszín", "A csillók a sejt felszínét borítják. Összehangolt mozgásukkal hajtják előre a papucsállatkát."),
    Stage("A sejt belseje", "egyetlen sejt", "Most ugyanannak az egyetlen sejtnek a belsejét vizsgáljuk: itt találhatók a sejtmagok, az űröcskék és más sejtszervecskék."),
    Stage("A sejt molekulái", "nanométeres világ", "A sejt alkotóelemei fehérjékből, lipidekből, nukleinsavakból és más molekulákból állnak."),
    Stage("Atomok", "kb. 0,1 nm", "A sejt molekuláit atomok építik fel. Az ábra az atom kvantumos modelljét szemlélteti."),
    Stage("Az atommag részecskéi", "protonok, neutronok és kvarkok", "Az atommag protonokból és neutronokból áll. Ezeket kvarkok építik fel.")
)

private val dogStages = listOf(
    Stage("A kölyökkutya", "teljes állat", "A teljes kutyát látod. Közelíts a bundájára, hogy megvizsgáld a szőrszálakat!"),
    Stage("A kutya szőre", "szőrszálak és szőrszálkötegek", "A szőr keratinból felépülő, elhalt, elszarusodott képlet. A szőrszálak a bőr szőrtüszőiből nőnek."),
    Stage("A bőrfelszín és a szőrtüszők", "a bőr felszíne", "A szőrszálak a bőr apró nyílásaiból lépnek ki. A szőrtüsző a bőrben helyezkedik el; a szőrszál nem maga a bőr."),
    Stage("A bőrszövet", "sok egymáshoz kapcsolódó sejt", "A bőr több rétegből és különböző szövetekből áll. A képen a szőrtüszők körüli hámszövet és a szomszédos sejtek láthatók."),
    Stage("Egyetlen hámsejt", "egy keratinocita", "Most már egyetlen bőrsejtet, egy keratinocitát látunk. A hámsejtek többek között keratint termelnek, és védőréteget alkotnak."),
    Stage("A sejtmag belső szerkezete", "kromatin és DNS", "A DNS fehérjékkel együtt kromatint alkot. A kromatin a sejtmagban található, és a genetikai információt hordozza."),
    Stage("A DNS kibontott szerkezete", "kettős spirál", "A DNS hosszú molekula, amely két egymás köré csavarodó szálból áll. A képen a kromatin és a DNS közötti kapcsolat is látható."),
    Stage("A DNS kettős spirálja", "molekuláris lépték", "A DNS két szálát egymással párosodó bázisok kapcsolják össze. A sorrendjük tárolja az örökítő információt."),
    Stage("A DNS bázisainak molekulái", "atomokból felépülő molekulák", "A bázisok atomokból felépülő molekulák. A modell az atomok kapcsolódását szemlélteti."),
    Stage("Atommodell", "atommag és elektronfelhő", "Az atom központi atommagból és az azt körülvevő elektronfelhőből áll. Az ábra szemléltető modell, nem méretarányos fénykép."),
    Stage("Az atommag részecskéi", "protonok, neutronok és kvarkok", "Az atommag protonokból és neutronokból áll. Ezeket kvarkok építik fel; a kvarkokat a magerő tartja össze.")
)

private fun atlasPath(subject: Subject, spot: String, stage: Int): String? {
    if (stage == 0) return "atlas/${subject.atlasId}/full.jpg"
    val region = when {
        spot == "Ruha" -> "fabric"
        spot == "Egész bogár" || spot == "Szárnyfedők" -> "elytra"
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
        // Never retain the previous bitmap when the requested layer changes.
        // A missing atlas file must fall back to the schematic renderer, not
        // keep showing the last successful photo.
        value = null
        if (path != null) {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    context.assets.open(path).use { stream ->
                        BitmapFactory.decodeStream(stream)?.asImageBitmap()
                    }
                }.getOrNull()
            }
            value = loaded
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
    var activeStageIndex by rememberSaveable { mutableIntStateOf(0) }
    val selected = subjects.getOrNull(selectedIndex)
    val spot = selected?.spots?.getOrNull(spotIndex)?.label.orEmpty()
    val maxStageIndex = when (selected?.atlasId) { "dog" -> dogStages.lastIndex; "paramecium" -> parameciumStages.lastIndex; else -> stages.lastIndex }
    val maxZoom = when (selected?.atlasId) { "dog" -> 2048f; "paramecium" -> 32f; else -> 128f }
    val stageIndex = activeStageIndex.coerceIn(0, maxStageIndex)
    val stage = when {
        selected?.atlasId == "dog" -> dogStages[stageIndex]
        selected?.atlasId == "paramecium" -> parameciumStages[stageIndex]
        spot == "Ruha" && stageIndex == 1 -> Stage("A ruha szövete", "szálak és fonalak", "A felületi mintázatot a láncfonalak és vetülékfonalak szövedéke adja.")
        spot == "Ruha" && stageIndex == 2 -> Stage("Fonalak", "milliméteres világ", "A fonal sok vékony textilszálból sodródik vagy fonódik össze.")
        spot == "Ruha" && stageIndex == 3 -> Stage("Textilszálak", "mikrométeres világ", "A szálak alakja és felszíne az alapanyagtól függ.")
        spot == "Ruha" && stageIndex == 4 -> Stage("Polimerláncok", "nanométeres világ", "A textilszálak hosszú molekulaláncokból épülnek fel.")
        selected?.atlasId == "ladybug" && spot in listOf("Egész bogár", "Szárnyfedők") && stageIndex == 1 ->
            Stage("A szárnyfedő felszíne", "makroszkopikus szemléltető modell", "A piros, kemény szárnyfedő védi az alatta összehajtott repülőszárnyakat. Ez a rajz a felszínt szemlélteti, nem fénykép.")
        selected?.atlasId == "ladybug" && spot in listOf("Egész bogár", "Szárnyfedők") && stageIndex == 2 ->
            Stage("A kitines kutikula mikroszerkezete", "mikroszkopikus szemléltető modell", "A rovar külső váza kitint tartalmazó kutikulából áll. A rajz a felszín apró szerkezeti részleteit mutatja; nem valódi elektronmikroszkópos felvétel.")
        selected?.atlasId == "girl" && spot == "Bőr" && stageIndex == 1 ->
            Stage("A bőr felszíne", "bőrlécek és szőrtüszők", "Szemléltető ábra a felhám felszínéről. A pórusok és bőrlécek elrendezése testtájanként változik; ez nem a kezdőképen szereplő gyermek bőrének nagyítása.")
        selected?.atlasId == "girl" && spot == "Bőr" && stageIndex == 2 ->
            Stage("A bőr rétegei", "szövettani szemléltető modell", "A felhám (epidermis) és az irha (dermis) eltérő szerkezetű rétegek. Ez oktatási modell, nem valódi mikroszkópos felvét.")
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
        activeStageIndex = 0
        info = true
        resetToken++
    }
    fun selectSpot(index: Int, focusPoint: Offset? = null, sceneSize: Size? = null) {
        if (selected == null || index !in selected.spots.indices) return
        spotIndex = index
        val selectedLabel = selected.spots[index].label
        zoom = when {
            index == 0 -> 1f
            selected.atlasId == "ladybug" && selectedLabel in listOf("Egész bogár", "Szárnyfedők") -> 2f
            selected.atlasId == "girl" && selectedLabel == "Bőr" -> 2f
            else -> 1.5f
        }
        activeStageIndex = (ln(zoom.coerceAtLeast(1f)) / ln(2f)).toInt()
            .coerceIn(0, if (selected.atlasId == "dog") dogStages.lastIndex else if (selected.atlasId == "paramecium") parameciumStages.lastIndex else stages.lastIndex)
        if (focusPoint != null && sceneSize != null && zoom > 1f) {
            panX = (sceneSize.width / 2f - focusPoint.x) * zoom
            panY = (sceneSize.height / 2f - focusPoint.y) * zoom
        } else {
            panX = 0f
            panY = 0f
        }
        resetToken++
    }
    fun updateTransform(factor: Float, centroid: Offset, delta: Offset, center: Offset, sceneSize: Size) {
        val nextZoom = (zoom * factor).coerceIn(1f, maxZoom)
        val applied = nextZoom / zoom
        activeStageIndex = stageIndexAfterZoom(activeStageIndex, nextZoom, maxStageIndex)

        // Keep the exact point under the fingers stationary while scaling.
        // Pan is stored in screen pixels, so the centroid-relative translation
        // must be applied before the incremental drag delta.
        val focal = centroid - center
        val nextPan = focal - (focal - Offset(panX, panY)) * applied + delta

        // Do not clamp against the whole viewport here: the source illustrations
        // have different aspect ratios and such a clamp moves the focal point
        // away from the fingers, especially near the edges.
        panX = nextPan.x
        panY = nextPan.y
        zoom = nextZoom
    }
    fun changeZoomBy(factor: Float) {
        val nextZoom = (zoom * factor).coerceIn(1f, maxZoom)
        val applied = nextZoom / zoom
        activeStageIndex = stageIndexAfterZoom(activeStageIndex, nextZoom, maxStageIndex)
        // Button zoom is centred on the viewport, unlike pinch zoom which follows the fingers.
        panX *= applied
        panY *= applied
        zoom = nextZoom
    }

    BackHandler(enabled = selected != null) {
        selectedIndex = -1
        resetExploration()
    }

    MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF276B61), background = Color(0xFFF5F2E9))) {
        Surface(Modifier.fillMaxSize(), color = Color(0xFFF5F2E9)) {
            if (selected == null) {
                Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                    HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize(), key = { subjects[it].name }) { page ->
                        val item = subjects[page]
                        Column(
                            Modifier.fillMaxSize().background(item.tint.copy(alpha = .10f)).clickable {
                                selectedIndex = page
                                resetExploration()
                            }.padding(horizontal = 28.dp, vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(item.emoji, fontSize = 92.sp)
                            Spacer(Modifier.height(18.dp))
                            Text(item.name, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF23443D))
                            Spacer(Modifier.height(10.dp))
                            Text(item.intro, fontSize = 17.sp, lineHeight = 25.sp, color = Color(0xFF52645E))
                            Spacer(Modifier.height(28.dp))
                            FilledTonalButton(onClick = {
                                selectedIndex = page
                                resetExploration()
                            }, modifier = Modifier.fillMaxWidth().height(54.dp)) {
                                Text("Felfedezem", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.height(14.dp))
                            Text("Húzd oldalra a következő élőlényhez  •  ${page + 1}/${subjects.size}", color = Color(0xFF60716B), fontSize = 12.sp)
                        }
                    }
                    Text("Világunk", Modifier.align(Alignment.TopCenter).padding(top = 18.dp), fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Color(0xFF23443D))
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
                        Text("Érintsd meg a képen a jelölőt, vagy válassz a listából", Modifier.padding(start = 14.dp, bottom = 2.dp), color = Color(0xFF68766F), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            selected.spots.forEachIndexed { index, item ->
                                FilterChip(selected = spotIndex == index, onClick = { selectSpot(index) }, label = { Text(item.label) })
                            }
                        }
                    }
                    if (isLandscape) {
                        Row(Modifier.weight(1f).fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(Modifier.weight(1f).fillMaxHeight()) {
                                ZoomScene(selected, stageIndex, spot, zoom, Offset(panX, panY), resetToken, spotIndex,
                                    onSpotSelected = { index, point, size -> selectSpot(index, point, size) },
                                    onTransform = { f, c, d, center, size -> updateTransform(f, c, d, center, size) },
                                    )
                                ZoomReadout(zoom, stage.scale, Modifier.align(Alignment.TopEnd))
                                ZoomControls(zoom, maxZoom, { changeZoomBy(0.78f) }, { changeZoomBy(1.28f) }, Modifier.align(Alignment.BottomStart).padding(8.dp))
                                FilledTonalButton(onClick = { info = !info }, Modifier.align(Alignment.BottomEnd).padding(8.dp)) { Text(if (info) "Leírás elrejtése" else "Mit látok?") }
                            }
                            if (info) DescriptionPanel(stage, selected.spots[spotIndex], Modifier.width(230.dp).fillMaxHeight())
                        }
                    } else {
                        Box(Modifier.weight(1f).fillMaxWidth().padding(10.dp)) {
                            ZoomScene(selected, stageIndex, spot, zoom, Offset(panX, panY), resetToken, spotIndex,
                                onSpotSelected = { index, point, size -> selectSpot(index, point, size) },
                                onTransform = { f, c, d, center, size -> updateTransform(f, c, d, center, size) },
                                )
                            ZoomReadout(zoom, stage.scale, Modifier.align(Alignment.TopEnd))
                            ZoomControls(zoom, maxZoom, { changeZoomBy(0.78f) }, { changeZoomBy(1.28f) }, Modifier.align(Alignment.BottomStart).padding(12.dp))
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
private fun ZoomControls(zoom: Float, maxZoom: Float, onZoomOut: () -> Unit, onZoomIn: () -> Unit, modifier: Modifier = Modifier) {
    Surface(modifier, color = Color(0xEFFFFFFF), shape = RoundedCornerShape(14.dp), shadowElevation = 3.dp) {
        Row(Modifier.padding(horizontal = 4.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onZoomOut, enabled = zoom > 1.001f, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) {
                Text("−", fontSize = 23.sp, fontWeight = FontWeight.Bold)
            }
            Text("Nagyítás", fontSize = 10.sp, color = Color(0xFF52645E))
            TextButton(onClick = onZoomIn, enabled = zoom < maxZoom * 0.999f, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) {
                Text("+", fontSize = 21.sp, fontWeight = FontWeight.Bold)
            }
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
private fun ZoomScene(subject: Subject, stageIndex: Int, spot: String, zoom: Float, pan: Offset, resetToken: Int, selectedSpotIndex: Int, onSpotSelected: (Int, Offset, Size) -> Unit, onTransform: (Float, Offset, Offset, Offset, Size) -> Unit) {
    val drawingStageIndex = if (subject.atlasId == "paramecium") listOf(0, 1, 4, 5, 6, 7)[stageIndex.coerceIn(0, 5)] else stageIndex
    // The supplied starting illustration is shown only at level zero.
    // At deeper levels, use a real subject-specific atlas layer when one exists;
    // otherwise let the subject-specific schematic renderer draw the next level.
    val imageName: String? = when (subject.atlasId) {
        "dog" -> when (stageIndex) {
            0 -> "img/1798375741289.jpg"
            1 -> "img/1798375783621.jpg"
            2 -> "img/1798375911811.jpg"
            3 -> "img/1798376178335.jpg"
            4 -> "img/1798376227524.jpg"
            5 -> "img/1798376353817.jpg"
            6 -> "img/1798376466954.jpg"
            7 -> "img/1798376495098.jpg"
            8 -> "img/1798376560989.jpg"
            9 -> "img/1798376588525.jpg"
            else -> "img/1798376747915.jpg"
        }
        "ladybug", "girl", "paramecium" -> if (stageIndex == 0) {
            when (subject.atlasId) {
                "ladybug" -> "img/ladybug.jpg"
                // The legacy filenames contain the opposite illustrations.
                "girl" -> "img/paramecium.jpg"
                else -> "img/girl.jpg"
            }
        } else if (subject.atlasId == "paramecium") {
            // No deeper paramecium atlas photographs are installed yet.
            // Always use its single-cell schematic progression after the cover.
            null
        } else {
            atlasPath(subject, spot, stageIndex)
        }
        else -> null
    }
    val bitmap = rememberAtlasImage(imageName)
    val layerBitmap = bitmap
    Box(
        Modifier.fillMaxSize().clipToBounds().background(Color.White).pointerInput(subject.name, resetToken) {
            detectTransformGestures { centroid, delta, factor, _ ->
                onTransform(factor, centroid, delta, Offset(size.width / 2f, size.height / 2f), Size(size.width.toFloat(), size.height.toFloat()))
            }
        }
    ) {
    val layerZoom = zoom / (1 shl stageIndex).toFloat()
    Canvas(
        Modifier.fillMaxSize().graphicsLayer {
            scaleX = layerZoom
            scaleY = layerZoom
            translationX = pan.x
            translationY = pan.y
            transformOrigin = androidx.compose.ui.graphics.TransformOrigin.Center
        }
    ) {
        val c = Offset(size.width / 2f, size.height / 2f)
        // Keep the original photo at its decoded pixel dimensions. The previous
        // 420x520 intermediate frame downsampled detailed source illustrations
        // before enlarging them to the phone viewport, which made them look soft.
        // Fit every atlas image independently into the full available viewport.
        // This preserves its original aspect ratio instead of forcing a square or
        // a fixed 420x520 frame. The same fit rule is used at every zoom level.
        val photoScale = if (layerBitmap != null) {
            minOf(size.width / layerBitmap.width.toFloat(), size.height / layerBitmap.height.toFloat()).coerceAtLeast(0.0001f)
        } else {
            minOf(size.width / 420f, size.height / 520f).coerceAtLeast(0.1f)
        }
        // Apply only the base image/design fit in Canvas. Pinch scale and pan
        // are applied once by the parent graphics layer above, in viewport pixels.
        withTransform({ scale(photoScale, photoScale, c) }) {
            if (layerBitmap != null) {
                val image = layerBitmap
                drawImage(
                    image = image,
                    dstOffset = IntOffset(
                        ((size.width / photoScale - image.width) / 2f).roundToInt(),
                        ((size.height / photoScale - image.height) / 2f).roundToInt()
                    ),
                    dstSize = IntSize(image.width, image.height)
                )
            } else when (drawingStageIndex) {
                1 -> {
                    if (subject.atlasId == "ladybug" && spot in listOf("Egész bogár", "Szárnyfedők")) {
                        // Educational macro illustration of a ladybird elytron; not a photograph.
                        drawRect(Color(0xFF8F302C), Offset(c.x-210f,c.y-260f), Size(420f,520f))
                        drawOval(Color(0xFFCF493E), Offset(c.x-190f,c.y-225f), Size(380f,450f))
                        drawOval(Color(0xFFE56B55), Offset(c.x-165f,c.y-205f), Size(330f,405f))
                        drawLine(Color(0xFF762B2A), Offset(c.x,c.y-210f), Offset(c.x,c.y+205f), 7f)
                        listOf(Offset(-82f,-105f),Offset(78f,-92f),Offset(-95f,25f),Offset(88f,35f),Offset(-55f,135f),Offset(72f,145f),Offset(0f,-165f)).forEach {
                            drawCircle(Color(0xFF352C2B), 25f, c+it)
                            drawCircle(Color(0xFF171E20).copy(alpha=.35f), 25f, c+it, style=Stroke(3f))
                        }
                    } else if (subject.atlasId == "girl" && spot == "Bőr") {
                        // Surface relief model: shallow ridges and follicle openings.
                        drawRect(Color(0xFFE9B99E), Offset(c.x-210f,c.y-260f), Size(420f,520f))
                        for (row in -5..5) {
                            val y=c.y+row*43f
                            drawLine(Color(0xFFD59A82),Offset(c.x-205f,y),Offset(c.x+205f,y+12f),5f)
                            for (col in -4..4) {
                                val x=c.x+col*48f+if(row%2==0) 0f else 23f
                                drawCircle(Color(0xFFB87968),7f,Offset(x,y+9f))
                                drawCircle(Color(0xFFF4D1B9),3f,Offset(x-2f,y+6f))
                            }
                        }
                    } else if (spot == "Ruha") {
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
                    if (subject.atlasId == "ladybug" && spot in listOf("Egész bogár", "Szárnyfedők")) {
                        // SEM-inspired cuticle microtexture: a labelled-as-model illustration, not data.
                        drawRect(Color(0xFF4A3430), Offset(c.x-210f,c.y-260f), Size(420f,520f))
                        for (row in -5..5) for (col in -4..4) {
                            val p=Offset(c.x+col*48f+if(row%2==0) 0f else 24f,c.y+row*45f)
                            drawCircle(Color(0xFFB77C58),22f,p)
                            drawCircle(Color(0xFFE2B18A),15f,p+Offset(-4f,-4f))
                            drawCircle(Color(0xFF392B2A),5f,p+Offset(8f,7f))
                        }
                        for (i in -4..4) drawLine(Color(0xFFDAA17A).copy(alpha=.55f),Offset(c.x-205f,c.y+i*51f),Offset(c.x+205f,c.y+i*51f+18f),2f)
                    } else if (subject.atlasId == "girl" && spot == "Bőr") {
                        // Histology teaching model: epidermis above a collagen-rich dermis.
                        drawRect(Color(0xFFF3D5C2),Offset(c.x-210f,c.y-260f),Size(420f,520f))
                        drawRect(Color(0xFFE9A7A0),Offset(c.x-210f,c.y-250f),Size(420f,145f))
                        for (row in 0..3) for (col in -5..5) {
                            val x=c.x+col*39f+if(row%2==0) 0f else 18f
                            val y=c.y-215f+row*34f
                            drawRoundRect(Color(0xFFB95F69),Offset(x-17f,y-12f),Size(34f,25f),androidx.compose.ui.geometry.CornerRadius(10f))
                        }
                        drawLine(Color(0xFF9A5862),Offset(c.x-210f,c.y-102f),Offset(c.x+210f,c.y-102f),7f)
                        for (i in 0..22) {
                            val x=c.x-195f+i*17f
                            drawLine(Color(0xFFD49A91),Offset(x,c.y-75f),Offset(x+if(i%2==0) 24f else -18f,c.y+245f),3f)
                        }
                        drawOval(Color(0xFFC47B74),Offset(c.x-55f,c.y-80f),Size(110f,285f))
                        drawOval(Color(0xFF8C5357),Offset(c.x-27f,c.y-55f),Size(54f,230f))
                        drawCircle(Color(0xFFE6B7A1),28f,Offset(c.x,c.y+190f))
                    } else if (spot == "Ruha") {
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
                        subject.atlasId == "girl" && spot == "Bőr" -> {
                            // Layered keratinocytes in the epidermis (schematic cross-section).
                            for (row in 0..5) for (col in -3..3) {
                                val p=Offset(c.x+col*55f+if(row%2==0) 0f else 27f,c.y-175f+row*65f)
                                drawRoundRect(Color(if(row<2) 0xFFE7B3A0 else 0xFFD99483),Offset(p.x-25f,p.y-27f),Size(50f,54f),androidx.compose.ui.geometry.CornerRadius(13f))
                                drawCircle(Color(0xFF815B77),9f,p)
                                drawCircle(Color(0xFFB7D1E4).copy(alpha=.6f),3f,p+Offset(-3f,-3f))
                            }
                            drawLine(Color(0xFF9C665D),Offset(c.x-205f,c.y-218f),Offset(c.x+205f,c.y-218f),8f)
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
        }
    }

    // Markers share the exact same transform as the illustration. Their positions
    // are measured in the source image's fitted rectangle, so they remain attached
    // to the correct anatomical feature while the image is panned or zoomed.
    if (stageIndex == 0 && layerBitmap != null) {
        Canvas(
            Modifier.fillMaxSize().graphicsLayer {
                scaleX = layerZoom
                scaleY = layerZoom
                translationX = pan.x
                translationY = pan.y
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin.Center
            }.pointerInput(subject.atlasId, resetToken, selectedSpotIndex, layerBitmap) {
                detectTapGestures { tap ->
                    val fit = minOf(size.width / layerBitmap.width.toFloat(), size.height / layerBitmap.height.toFloat())
                    val imageWidth = layerBitmap.width * fit
                    val imageHeight = layerBitmap.height * fit
                    val left = (size.width - imageWidth) / 2f
                    val top = (size.height - imageHeight) / 2f
                    val hitRadius = 38.dp.toPx()
                    val nearest = subject.spots.mapIndexed { index, item ->
                        val point = Offset(left + item.x * imageWidth, top + item.y * imageHeight)
                        Triple(index, point, (tap - point).getDistance())
                    }.filter { it.third <= hitRadius }.minByOrNull { it.third }
                    if (nearest != null) onSpotSelected(nearest.first, nearest.second, Size(size.width.toFloat(), size.height.toFloat()))
                }
            }
        ) {
            val fit = minOf(size.width / layerBitmap.width.toFloat(), size.height / layerBitmap.height.toFloat())
            val imageWidth = layerBitmap.width * fit
            val imageHeight = layerBitmap.height * fit
            val left = (size.width - imageWidth) / 2f
            val top = (size.height - imageHeight) / 2f
            subject.spots.forEachIndexed { index, item ->
                val point = Offset(left + item.x * imageWidth, top + item.y * imageHeight)
                val isSelected = index == selectedSpotIndex
                drawCircle(Color(0x4430443D), if (isSelected) 23.dp.toPx() else 19.dp.toPx(), point)
                drawCircle(if (isSelected) Color(0xFFFFC857) else Color(0xFF2D7E70), if (isSelected) 17.dp.toPx() else 14.dp.toPx(), point)
                drawCircle(Color.White, if (isSelected) 11.dp.toPx() else 9.dp.toPx(), point)
                drawCircle(if (isSelected) Color(0xFFB66B17) else Color(0xFF245E54), 4.dp.toPx(), point)
            }
        }
    }
}
}
