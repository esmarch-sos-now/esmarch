package vn.esmarch.mobile

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import vn.esmarch.core.CprTiming
import vn.esmarch.core.FirstAid
import vn.esmarch.core.Scenario
import vn.esmarch.platform.CprMetronome
import vn.esmarch.platform.EmergencyActions
import java.text.Normalizer
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

// ======================================================================================================================
// Content and matching (FrontEnd/src/content/guides3d.ts, situation-screen.tsx, lib/voice/speech.ts)
// ======================================================================================================================

/** One interactive 3D guide; [file] is a self-contained page in assets/guides/. */
data class Guide3DInfo(
    val id: String,
    /** First-aid scenario the guide replaces the text steps for, if any. */
    val scenarioId: String?,
    val file: String,
    val title: String,
    /** Chip label on the situation screen. */
    val label: String,
    val hint: String,
    val keywords: List<String>,
)

/** Port of guides3d.ts. */
object Guides3D {
    val all = listOf(
        Guide3DInfo("ep-bung", "choking", "ep-bung-3d.html", "Sơ cứu hóc dị vật: ép bụng", "Bị hóc dị vật",
            "Nạn nhân không ho, không nói, không thở được",
            listOf("ép bụng", "ep bung", "heimlich", "hóc", "nghẹn", "dị vật", "hoc", "nghen", "di vat")),
        // The backend has no fracture scenario, so it opens by keyword only
        Guide3DInfo("gay-xuong-dui", null, "gay-xuong-dui-3d.html", "Cố định gãy xương đùi: nẹp hai bên", "Gãy xương đùi",
            "Đùi đau, sưng, biến dạng, không cử động được",
            listOf("gãy xương đùi", "gãy đùi", "xương đùi", "gãy chân", "gay xuong dui", "gay dui", "gay chan")),
        // A technique to move the victim; no scenario of its own
        Guide3DInfo("xuc-thia", null, "xuc-thia-3d.html", "Đưa nạn nhân lên cáng: xúc thìa", "Đưa nạn nhân lên cáng",
            "Cần di chuyển nạn nhân an toàn",
            listOf("xúc thìa", "lên cáng", "cáng", "khiêng", "xuc thia", "len cang", "khieng")),
    )

    fun find(id: String?): Guide3DInfo? = all.find { it.id == id }

    /** Web `guideForText`: the guide whose technique the text names (case-insensitive, NFC). */
    fun forText(text: String): Guide3DInfo? {
        val input = webNormalize(text)
        return all.find { guide -> guide.keywords.any { input.contains(it) } }
    }

    /** Web `guideForScenario`: a confirmed scenario with a 3D guide opens that guide instead of the text steps. */
    fun forScenario(scenarioId: String?): Guide3DInfo? = scenarioId?.let { id -> all.find { it.scenarioId == id } }
}

/** JavaScript `text.toLowerCase().normalize("NFC")`. */
internal fun webNormalize(text: String): String = Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFC)

/** What the situation screen does with a description. */
sealed interface SituationMatch {
    data class Guide(val guide: Guide3DInfo) : SituationMatch
    data class Steps(val scenario: Scenario) : SituationMatch
    /** Unconscious or not breathing: prompt to call 115. */
    data object Urgent : SituationMatch
    data object NotFound : SituationMatch
}

object Situations {
    // An unconscious or non-breathing victim has no reviewed 3D guide: the web prompts to call 115 instead
    private val URGENT_WORDS = listOf("bất tỉnh", "ngất", "ngừng thở", "không thở", "bat tinh", "ngung tho", "khong tho")

    fun isUrgent(text: String): Boolean = webNormalize(text).let { input -> URGENT_WORDS.any { input.contains(it) } }

    /**
     * Web order first (a named 3D technique, then the 115 prompt for an unconscious victim); the phone app then also
     * matches its offline text scenarios, opening the 3D guide when the scenario has one.
     */
    fun match(text: String): SituationMatch {
        Guides3D.forText(text)?.let { return SituationMatch.Guide(it) }
        if (isUrgent(text)) return SituationMatch.Urgent
        val scenario = FirstAid.classify(text).firstOrNull() ?: return SituationMatch.NotFound
        return Guides3D.forScenario(scenario.id)?.let { SituationMatch.Guide(it) } ?: SituationMatch.Steps(scenario)
    }

    /** Greeting by hour; midnight to 4 am is still "evening". */
    fun greeting(hour: Int): String = when (hour) {
        in 5..11 -> SituationCopy.MORNING
        in 12..17 -> SituationCopy.AFTERNOON
        else -> SituationCopy.EVENING
    }
}

/** Voice commands of the step-by-step guide. */
enum class StepCommand { NEXT, REPEAT, PREVIOUS, CALL115 }

object StepCommands {
    // Order matters: "quay lại" and "nhắc lại" both contain "lại", so the specific commands come before "tiếp"
    private val COMMANDS = listOf(
        StepCommand.CALL115 to listOf("gọi 115", "gọi một một năm", "cấp cứu", "goi 115", "cap cuu"),
        StepCommand.REPEAT to listOf("nhắc lại", "đọc lại", "lặp lại", "nói lại", "nghe lại", "nhac lai", "doc lai", "lap lai", "noi lai"),
        StepCommand.PREVIOUS to listOf("quay lại", "bước trước", "trở lại", "lùi lại", "quay lai", "buoc truoc", "tro lai"),
        StepCommand.NEXT to listOf("xong", "tiếp", "bước sau", "kế tiếp", "tiep", "buoc sau", "next"),
    )

    /** The command in what the caller said, if any ("xong rồi" is next, "đọc lại đi" is repeat). */
    fun parse(said: String): StepCommand? {
        val text = webNormalize(said)
        return COMMANDS.firstOrNull { (_, words) -> words.any { text.contains(it) } }?.first
    }
}

/** situationScreen and stepVoice in FrontEnd/src/content/app.ts. */
private object SituationCopy {
    const val TITLE = "Hướng dẫn sơ cứu"
    const val QUESTION = "Bạn đang gặp tình huống gì?"
    const val MORNING = "Chào buổi sáng !"
    const val AFTERNOON = "Chào buổi chiều !"
    const val EVENING = "Chào buổi tối !"
    const val INPUT_PLACEHOLDER = "Mô tả điều bạn đang thấy, hoặc nhấn micro để nói..."
    const val LANGUAGE = "Tiếng Việt"
    const val MIC_LABEL = "Nói tình huống"
    const val STOP_LABEL = "Dừng nghe"
    const val SEND_LABEL = "Gửi"
    const val LISTENING = "Mình đang nghe…"
    const val EMERGENCY = "Nguy hiểm tính mạng? Gọi ngay 115"
    const val UNCONSCIOUS = "Có người bất tỉnh"
    const val URGENT = "Người bất tỉnh hoặc ngừng thở: gọi 115 ngay, nhân viên 115 sẽ hướng dẫn bạn qua điện thoại."
    const val NOT_FOUND = "Mình chưa nhận ra tình huống. Chọn một gợi ý ở trên, nói với trợ lý sơ cứu, hoặc gọi 115."
    const val MIC_FAILED = "Chưa nghe rõ. Hãy thử lại hoặc chọn một gợi ý ở trên."
    const val CALL_115 = "Gọi 115"
    const val ASK_ASSISTANT = "Nói với trợ lý sơ cứu"
}

private object StepVoiceCopy {
    const val LISTENING = "Đang nghe: nói “xong”, “nhắc lại” hoặc “quay lại”"
    const val READING = "Đang đọc hướng dẫn…"
    const val OFF = "Lệnh giọng nói đang tắt"
    const val DENIED = "Chưa có quyền micro: dùng nút trên hình"
    const val TURN_ON = "Bật lệnh giọng nói"
    const val TURN_OFF = "Tắt lệnh giọng nói"
    fun heard(command: StepCommand) = when (command) {
        StepCommand.NEXT -> "Đã nghe: sang bước tiếp"
        StepCommand.REPEAT -> "Đã nghe: đọc lại bước này"
        StepCommand.PREVIOUS -> "Đã nghe: về bước trước"
        StepCommand.CALL115 -> "Đã nghe: gọi 115"
    }
}

// ======================================================================================================================
// Shared helpers
// ======================================================================================================================

private val LabelGray = Color(0xFF555555)
/** Tabular figures for counters. */
private val Tabular = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum")
private val Placeholder = Color(0xFF9A9A9A)
private val QuestionGray = Color(0xFF4A4A4A)
private val ChipGray = Color(0xFFF1F1F1)
/** Stage color of the 3D guides (--bg in the guide pages). */
private val GuideStage = Color(0xFFE6EBF0)

/** Keeps the display on while the calling screen is shown (hands are busy during first aid). */
@Composable private fun KeepScreenOn() {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
}

/** True while the screen's lifecycle is at least STARTED. */
@Composable private fun rememberForeground(): Boolean {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var foreground by remember { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) foreground = true
            if (event == Lifecycle.Event.ON_STOP) foreground = false
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    return foreground
}

/** Small rounded-full action (px-4 py-2 text-sm font-bold) used inside notices and guide controls. */
@Composable private fun SmallPill(
    text: String,
    icon: ImageVector?,
    onClick: () -> Unit,
    filled: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 40.dp,
) {
    Row(
        modifier.heightIn(min = height).alpha(if (enabled) 1f else .45f).clip(PillShape)
            .background(if (filled) Brand else Paper)
            .then(if (filled) Modifier else Modifier.border(1.dp, Line, PillShape))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        val color = if (filled) Paper else Ink
        if (icon != null) { Icon(icon, null, Modifier.size(16.dp), tint = color); Spacer(Modifier.width(6.dp)) }
        Text(text, color = color, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = scaledSp(14f),
            lineHeight = scaledSp(20f), textAlign = TextAlign.Center)
    }
}

// ======================================================================================================================
// Routes.GUIDE: situation-screen.tsx
// ======================================================================================================================

private enum class Notice { URGENT, NOT_FOUND, MIC_FAILED }

private class Chip(val label: String, val icon: ImageVector, val guide: Guide3DInfo?)

/**
 * "Hướng dẫn sơ cứu": the animated orb with the suggested situations, the greeting and question, the description box
 * with the microphone, the notice for unmatched or urgent descriptions and the 115 link.
 *
 * @param onGuide opens the 3D guide with this id.
 * @param onScenario opens the offline text steps of a scenario.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable fun SituationScreen(
    onGuide: (String) -> Unit,
    onScenario: (Scenario) -> Unit,
    onAssistant: () -> Unit,
    onCall: () -> Unit,
) {
    var text by rememberSaveable { mutableStateOf("") }
    var notice by rememberSaveable { mutableStateOf<Notice?>(null) }
    var listening by remember { mutableStateOf(false) }
    val greeting = remember { Situations.greeting(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }
    val chips = remember {
        val icons = mapOf("ep-bung" to Lucide.Wind, "gay-xuong-dui" to Lucide.Bone, "xuc-thia" to Lucide.Users)
        listOf(Chip(SituationCopy.UNCONSCIOUS, Lucide.UserRound, null)) +
            Guides3D.all.map { Chip(it.label, icons[it.id] ?: Lucide.Users, it) }
    }

    // A matching guide opens at once; an unconscious victim gets the 115 prompt; otherwise suggest or ask the assistant
    fun ask(value: String) {
        when (val match = Situations.match(value)) {
            is SituationMatch.Guide -> { notice = null; onGuide(match.guide.id) }
            is SituationMatch.Steps -> { notice = null; onScenario(match.scenario) }
            SituationMatch.Urgent -> notice = Notice.URGENT
            SituationMatch.NotFound -> notice = Notice.NOT_FOUND
        }
    }
    fun submit() { if (text.trim().length >= 2) ask(text) }

    // Speech is recognised by the Android recogniser (vi-VN), then matched like typed text
    val speech = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        listening = false
        val heard = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
        when {
            heard.isNotBlank() -> { text = heard.take(500); ask(heard) }
            result.resultCode != Activity.RESULT_CANCELED -> notice = Notice.MIC_FAILED
        }
    }
    fun toggleMic() {
        if (listening) return
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN")
            putExtra(RecognizerIntent.EXTRA_PROMPT, SituationCopy.MIC_LABEL)
        }
        // No recogniser on the device: the voice assistant screen takes over, as on the web
        runCatching { speech.launch(intent) }
            .onSuccess { notice = null; listening = true }
            .onFailure { onAssistant() }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // sr-only h1
        Box(Modifier.size(1.dp).semantics { heading(); contentDescription = SituationCopy.TITLE })

        // Orb on top, the suggestions wrap in rows under it (narrow-screen layout of the web)
        Column(Modifier.widthIn(max = 640.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth().height(176.dp), contentAlignment = Alignment.TopCenter) {
                SituationOrb(listening, Modifier.padding(top = 16.dp).size(144.dp))
            }
            FlowRow(
                Modifier.fillMaxWidth().semantics { contentDescription = "Tình huống gợi ý" },
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                chips.forEach { chip ->
                    SituationChip(chip) {
                        if (chip.guide != null) { notice = null; onGuide(chip.guide.id) } else notice = Notice.URGENT
                    }
                }
            }
        }

        Column(Modifier.padding(top = 24.dp).semantics { liveRegion = LiveRegionMode.Polite },
            horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (listening) SituationCopy.LISTENING else greeting, Modifier.heightIn(min = 24.dp), color = Brand,
                fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = scaledSp(18f), lineHeight = scaledSp(28f),
                textAlign = TextAlign.Center)
            Text(SituationCopy.QUESTION, Modifier.padding(top = 4.dp), color = QuestionGray, fontFamily = Inter,
                fontWeight = FontWeight.Black, fontSize = scaledSp(26f), lineHeight = scaledSp(31.2f),
                letterSpacing = (-0.01).em, textAlign = TextAlign.Center)
        }

        DescriptionBox(text, { text = it.take(500) }, listening, ::toggleMic, ::submit,
            Modifier.padding(top = 24.dp).widthIn(max = 640.dp).fillMaxWidth())

        notice?.let { current ->
            SituationNotice(current, onCall, onAssistant, { FirstAid.find("cardiac")?.let(onScenario) },
                Modifier.padding(top = 16.dp).widthIn(max = 640.dp).fillMaxWidth())
        }

        Row(
            Modifier.padding(top = 20.dp).clip(RoundedCornerShape(8.dp))
                .clickable(role = Role.Button, onClick = onCall).padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Lucide.Phone, null, Modifier.size(18.dp), tint = Brand)
            Spacer(Modifier.width(8.dp))
            Text(SituationCopy.EMERGENCY, color = Brand, fontFamily = Inter, fontWeight = FontWeight.Bold,
                fontSize = scaledSp(16f), lineHeight = scaledSp(24f))
        }
    }
}

/** Suggestion chip: white 90%, line border, rounded-full, brand icon, 15sp semibold. */
@Composable private fun SituationChip(chip: Chip, onClick: () -> Unit) {
    Row(
        Modifier.webShadow(PillShape, 6.dp, 16.dp, Color.Black.copy(alpha = .06f)).clip(PillShape)
            .background(Paper.copy(alpha = .9f)).border(1.dp, Line, PillShape)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(chip.icon, null, Modifier.size(16.dp), tint = Brand)
        Spacer(Modifier.width(8.dp))
        Text(chip.label, color = Ink, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = scaledSp(15f),
            lineHeight = scaledSp(22.5f))
    }
}

/** Corner radii (fractions of width / height) of the orb blob: TL, TR, BR, BL (animate-orb-morph). */
private val OrbFrom = floatArrayOf(.44f, .56f, .58f, .42f) to floatArrayOf(.46f, .44f, .56f, .54f)
private val OrbTo = floatArrayOf(.58f, .42f, .40f, .60f) to floatArrayOf(.56f, .58f, .42f, .44f)

/** Gradient layers of the orb, bottom first: center x/y (fraction), color, stop where it turns transparent. */
private class OrbLayer(val x: Float, val y: Float, val color: Color, val stop: Float)
private val OrbLayers = listOf(
    OrbLayer(.30f, .76f, Color(0xFFFF3A2D), .55f),
    OrbLayer(.70f, .78f, Color(0xFFC2185B), .50f),
    OrbLayer(.76f, .30f, Color(0xFFFF8FC0), .46f),
    OrbLayer(.28f, .26f, Color(0xFFFFD27A), .45f),
)

/** The web's morphing color orb with its pulsing glow; it morphs faster while listening. */
@Composable private fun SituationOrb(listening: Boolean, modifier: Modifier) {
    val transition = rememberInfiniteTransition(label = "orb")
    val morph by transition.animateFloat(0f, 1f,
        infiniteRepeatable(tween(if (listening) 1000 else 3000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "morph")
    val glow by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "glow")
    Box(modifier, contentAlignment = Alignment.Center) {
        // Glow: scale-150, blurred, breathing to 1.35x and 60% opacity (animate-orb-glow)
        Canvas(Modifier.fillMaxSize().graphicsLayer {
            val scale = 1.5f * (1f + .35f * glow)
            scaleX = scale; scaleY = scale; alpha = 1f - .4f * glow
        }) {
            val radius = size.minDimension * .707f
            drawCircle(Brush.radialGradient(0f to Color(0x73FF5A3C), .55f to Color(0x40FF9EC0), .72f to Color(0x00FF9EC0),
                center = center, radius = radius), radius = size.minDimension / 2f)
        }
        Canvas(Modifier.fillMaxSize().blur(7.dp, BlurredEdgeTreatment.Unbounded)) {
            val w = size.width; val h = size.height
            fun lerp(a: Float, b: Float) = a + (b - a) * morph
            val hr = FloatArray(4) { lerp(OrbFrom.first[it], OrbTo.first[it]) * w }
            val vr = FloatArray(4) { lerp(OrbFrom.second[it], OrbTo.second[it]) * h }
            val blob = Path().apply {
                addRoundRect(RoundRect(0f, 0f, w, h, CornerRadius(hr[0], vr[0]), CornerRadius(hr[1], vr[1]),
                    CornerRadius(hr[2], vr[2]), CornerRadius(hr[3], vr[3])))
            }
            // CSS "circle at x y" sizes the gradient ray to the farthest corner
            fun farthest(x: Float, y: Float) = maxOf(Offset(x, y).getDistance(), Offset(w - x, y).getDistance(),
                Offset(x, h - y).getDistance(), Offset(w - x, h - y).getDistance())
            clipPath(blob) {
                val bx = .55f * w; val by = .5f * h
                drawRect(Brush.radialGradient(0f to Color(0xFFFF7A55), .72f to Color(0xFFF2552F), center = Offset(bx, by),
                    radius = farthest(bx, by)))
                OrbLayers.forEach { layer ->
                    val c = Offset(layer.x * w, layer.y * h)
                    drawRect(Brush.radialGradient(0f to layer.color, layer.stop to layer.color.copy(alpha = 0f), center = c,
                        radius = farthest(c.x, c.y)))
                }
            }
        }
    }
}

/** The description form: textarea, language label, microphone and send buttons. */
@Composable private fun DescriptionBox(
    text: String,
    onText: (String) -> Unit,
    listening: Boolean,
    onMic: () -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier,
) {
    val shape = RoundedCornerShape(20.dp)
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val border by animateColorAsState(if (focused) Brand.copy(alpha = .6f) else Line, label = "formBorder")
    val canSend = text.trim().length >= 2
    Column(
        modifier.webShadow(shape, 8.dp, 24.dp, Color.Black.copy(alpha = .04f)).clip(shape).background(Paper)
            .border(1.dp, border, shape).padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 10.dp),
    ) {
        val style = androidx.compose.ui.text.TextStyle(color = Ink, fontFamily = Inter, fontSize = scaledSp(15f), lineHeight = scaledSp(22.5f))
        BasicTextField(
            text, onText, Modifier.fillMaxWidth().semantics { contentDescription = SituationCopy.INPUT_PLACEHOLDER },
            textStyle = style, minLines = 2, maxLines = 4, interactionSource = source, cursorBrush = SolidColor(Brand),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { onSubmit() }),
            decorationBox = { field ->
                Box {
                    if (text.isEmpty()) Text(SituationCopy.INPUT_PLACEHOLDER, style = style.copy(color = Placeholder))
                    field()
                }
            },
        )
        Row(Modifier.padding(top = 4.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(Lucide.Languages, null, Modifier.size(16.dp), tint = LabelGray)
            Spacer(Modifier.width(6.dp))
            Text(SituationCopy.LANGUAGE, color = LabelGray, fontFamily = Inter, fontSize = scaledSp(14f), lineHeight = scaledSp(20f))
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(if (listening) Brand else BrandSoft)
                    .clickable(role = Role.Button, onClick = onMic)
                    .semantics {
                        contentDescription = if (listening) SituationCopy.STOP_LABEL else SituationCopy.MIC_LABEL
                        stateDescription = if (listening) SituationCopy.LISTENING else ""
                    },
                contentAlignment = Alignment.Center,
            ) { Icon(if (listening) Lucide.Square else Lucide.Mic, null, Modifier.size(18.dp), tint = if (listening) Paper else Brand) }
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier.size(40.dp).alpha(if (canSend) 1f else .6f).clip(CircleShape).background(Brand)
                    .clickable(enabled = canSend, role = Role.Button, onClick = onSubmit)
                    .semantics { contentDescription = SituationCopy.SEND_LABEL },
                contentAlignment = Alignment.Center,
            ) { Icon(Lucide.ArrowUp, null, Modifier.size(18.dp), tint = Paper) }
        }
    }
}

/** role="status" box under the form: brand-soft for the 115 prompt, white otherwise. */
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun SituationNotice(notice: Notice, onCall: () -> Unit, onAssistant: () -> Unit, onCpr: () -> Unit, modifier: Modifier) {
    val urgent = notice == Notice.URGENT
    Column(
        modifier.clip(CardShape).background(if (urgent) BrandSoft else Paper).border(1.dp, if (urgent) Brand else Line, CardShape)
            .padding(horizontal = 16.dp, vertical = 12.dp).semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        val message = when (notice) {
            Notice.URGENT -> SituationCopy.URGENT
            Notice.NOT_FOUND -> SituationCopy.NOT_FOUND
            Notice.MIC_FAILED -> SituationCopy.MIC_FAILED
        }
        Text(message, color = Ink, fontFamily = Inter, fontSize = scaledSp(15f), lineHeight = scaledSp(22.5f))
        FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallPill(SituationCopy.CALL_115, Lucide.Phone, onCall, filled = true)
            if (!urgent) SmallPill(SituationCopy.ASK_ASSISTANT, Lucide.Mic, onAssistant, filled = false)
            // Phone app only: the offline CPR steps, while 115 is the first action
            else FirstAid.find("cardiac")?.let { SmallPill(it.title, Lucide.HeartPulse, onCpr, filled = false) }
        }
    }
}

// ======================================================================================================================
// Routes.GUIDE_3D: guide-3d.tsx + useStepCommands.ts
// ======================================================================================================================

/**
 * Host page that embeds the guide like the web does: a sandboxed iframe (scripts only) with `?voice=1`, so the guide
 * narrates every step with its recorded voice. The guide reports `sosnow-guide-step-shown` and
 * `sosnow-live-guide-narration` to its parent; the host forwards them to [GuideBridge] and `sendStep` sends
 * `sosnow-live-guide-step` back, the message the guide already obeys.
 */
private fun guideHostPage(guide: Guide3DInfo): String = """
<!doctype html><html lang="vi"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<style>html,body{margin:0;height:100%;overflow:hidden;background:#e6ebf0}iframe{display:block;width:100%;height:100%;border:0;background:#e6ebf0}</style>
</head><body>
<iframe id="guide" src="${guide.file}?voice=1" title="${guide.title}" sandbox="allow-scripts" allow="autoplay; fullscreen"></iframe>
<script>
const frame = document.getElementById('guide');
window.addEventListener('message', (event) => {
  if (event.source !== frame.contentWindow) return;
  const data = event.data || {};
  if (typeof data.type !== 'string') return;
  EsmarchGuide.post(JSON.stringify({ type: data.type, stepIndex: data.stepIndex, active: data.active }));
});
function sendStep(index) { frame.contentWindow.postMessage({ type: 'sosnow-live-guide-step', stepIndex: index }, '*'); }
</script></body></html>
""".trimIndent()

/** Receives the guide's messages on a WebView thread and hands them to the UI thread. */
private class GuideBridge(private val onStep: (Int) -> Unit, private val onNarration: (Boolean) -> Unit) {
    private val main = Handler(Looper.getMainLooper())

    @JavascriptInterface fun post(json: String) {
        val data = runCatching { JSONObject(json) }.getOrNull() ?: return
        when (data.optString("type")) {
            "sosnow-guide-step-shown" -> data.optInt("stepIndex", -1).takeIf { it >= 0 }?.let { step -> main.post { onStep(step) } }
            "sosnow-live-guide-narration" -> data.optBoolean("active").let { active -> main.post { onNarration(active) } }
        }
    }
}

/** Shared state between the guide messages and the speech listener (all on the main thread). */
private class CommandGate {
    var step = 0
    /** Speech heard before this time may be the narration coming out of the speaker: ignored. */
    var ignoreUntil = 0L
    fun ignoring() = SystemClock.elapsedRealtime() < ignoreUntil
    fun narration(active: Boolean) { ignoreUntil = if (active) Long.MAX_VALUE else SystemClock.elapsedRealtime() + 400 }
}

/**
 * Keeps an Android [SpeechRecognizer] listening (vi-VN, partial results) and reports the first step command of each
 * phrase. The recogniser ends after every phrase or silence; it is started again after a short pause, longer after an
 * immediate failure so an error cannot loop tightly.
 */
private class VoiceCommandListener(
    context: Context,
    private val gate: CommandGate,
    private val onCommand: (StepCommand) -> Unit,
    private val onDenied: () -> Unit,
) : RecognitionListener {
    private val handler = Handler(Looper.getMainLooper())
    private val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
    private val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN")
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
    }
    private var live = true
    private var startedAt = 0L
    /** One command per phrase: the final result repeats what a partial result already fired. */
    private var fired = false
    private val restartTask = Runnable { start() }

    init { recognizer.setRecognitionListener(this) }

    fun start() {
        if (!live) return
        startedAt = SystemClock.elapsedRealtime(); fired = false
        runCatching { recognizer.startListening(intent) }.onFailure { restart() }
    }

    fun destroy() {
        live = false
        handler.removeCallbacks(restartTask)
        runCatching { recognizer.cancel() }
        runCatching { recognizer.destroy() }
    }

    private fun restart() {
        if (!live) return
        handler.removeCallbacks(restartTask)
        val quick = SystemClock.elapsedRealtime() - startedAt < 1000
        handler.postDelayed(restartTask, if (quick) 1000 else 250)
    }

    private fun handle(results: Bundle?) {
        if (fired || gate.ignoring()) return
        val heard = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION) ?: return
        val command = heard.firstNotNullOfOrNull { StepCommands.parse(it) } ?: return
        fired = true
        onCommand(command)
    }

    override fun onPartialResults(partialResults: Bundle?) = handle(partialResults)
    override fun onResults(results: Bundle?) { handle(results); restart() }
    override fun onError(error: Int) {
        if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) { live = false; onDenied() } else restart()
    }
    override fun onReadyForSpeech(params: Bundle?) {}
    override fun onBeginningOfSpeech() {}
    override fun onRmsChanged(rmsdB: Float) {}
    override fun onBufferReceived(buffer: ByteArray?) {}
    override fun onEndOfSpeech() {}
    override fun onEvent(eventType: Int, params: Bundle?) {}
}

private enum class CommandStatus { UNSUPPORTED, OFF, DENIED, READING, LISTENING }

/**
 * Full-height 3D guide (web /app/huong-dan/[id]): its own bar with "Quay lại", the title and "Gọi 115" (no app header
 * or bottom bar), the voice command bar, and the guide page in a WebView. Draws the status and navigation bar insets.
 */
@SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
@Composable fun Guide3DScreen(guideId: String, onBack: () -> Unit, onCall: () -> Unit) {
    val guide = Guides3D.find(guideId) ?: Guides3D.all.first()
    val context = LocalContext.current
    val call by rememberUpdatedState(onCall)
    KeepScreenOn()
    val foreground = rememberForeground()
    val gate = remember(guide.id) { CommandGate() }
    var webView by remember { mutableStateOf<WebView?>(null) }

    // Voice commands ("xong", "nhắc lại", "quay lại", "gọi 115") recognised on the device, no AI
    val supported = remember { SpeechRecognizer.isRecognitionAvailable(context) }
    var enabled by rememberSaveable { mutableStateOf(true) }
    var denied by remember { mutableStateOf(false) }
    var permitted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
    }
    var narrating by remember { mutableStateOf(false) }
    var heard by remember { mutableStateOf<StepCommand?>(null) }
    var heardAt by remember { mutableLongStateOf(0L) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permitted = granted; if (!granted) denied = true
    }
    LaunchedEffect(enabled) {
        if (supported && enabled && !permitted && !denied) permission.launch(Manifest.permission.RECORD_AUDIO)
    }
    LaunchedEffect(heardAt) { if (heard != null) { delay(2000); heard = null } }

    val listening = supported && enabled && permitted && !denied && foreground
    DisposableEffect(listening, guide.id) {
        if (!listening) return@DisposableEffect onDispose {}
        val listener = VoiceCommandListener(context, gate, { command ->
            when (command) {
                StepCommand.CALL115 -> call()
                // The page ignores an index past its last step
                else -> {
                    val delta = when (command) { StepCommand.NEXT -> 1; StepCommand.PREVIOUS -> -1; else -> 0 }
                    webView?.evaluateJavascript("sendStep(${maxOf(0, gate.step + delta)})", null)
                }
            }
            heard = command; heardAt = SystemClock.elapsedRealtime()
        }, { denied = true })
        listener.start()
        onDispose { listener.destroy() }
    }

    val status = when {
        !supported -> CommandStatus.UNSUPPORTED
        !enabled -> CommandStatus.OFF
        denied -> CommandStatus.DENIED
        narrating -> CommandStatus.READING
        else -> CommandStatus.LISTENING
    }

    Column(Modifier.fillMaxSize().background(GuideStage)) {
        GuideTitleBar(guide.title, onBack, onCall)
        if (status != CommandStatus.UNSUPPORTED) CommandBar(status, heard) {
            denied = false // turning it on again asks for the microphone again
            enabled = !enabled
        }
        val lifecycle = LocalLifecycleOwner.current.lifecycle
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    setBackgroundColor(GuideStage.toArgb())
                    with(settings) {
                        // The guides are interactive three.js pages: JavaScript is required. Only bundled assets load:
                        // network loads are blocked and file/content access is off (android_asset stays readable).
                        javaScriptEnabled = true
                        mediaPlaybackRequiresUserGesture = false // step 1 is narrated as soon as the guide opens
                        blockNetworkLoads = true
                        allowFileAccess = false
                        allowContentAccess = false
                        denyFileUrlAccess()
                    }
                    // The guide never navigates; nothing may replace the page
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = true
                    }
                    // Only our bundled host page and guide run in this WebView (no remote content), so exposing the
                    // bridge to them is safe; it accepts two message types and parses them defensively.
                    addJavascriptInterface(GuideBridge({ gate.step = it }, { active -> gate.narration(active); narrating = active }), "EsmarchGuide")
                    loadDataWithBaseURL("file:///android_asset/guides/", guideHostPage(guide), "text/html", "utf-8", null)
                    webView = this
                }
            },
            modifier = Modifier.weight(1f).fillMaxWidth(),
            onRelease = { view -> webView = null; view.stopLoading(); view.destroy() },
        )
        Spacer(Modifier.fillMaxWidth().windowInsetsBottomHeight(WindowInsets.navigationBars))
        // Pause the page (narration, animation) while the app is in the background
        DisposableEffect(lifecycle, webView) {
            val view = webView ?: return@DisposableEffect onDispose {}
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_PAUSE) view.onPause()
                if (event == Lifecycle.Event.ON_RESUME) view.onResume()
            }
            lifecycle.addObserver(observer)
            onDispose { lifecycle.removeObserver(observer) }
        }
    }
}

/** No cross-file access for scripts of file:// pages (already the default since API 30). */
@Suppress("DEPRECATION")
private fun android.webkit.WebSettings.denyFileUrlAccess() {
    allowFileAccessFromFileURLs = false
    allowUniversalAccessFromFileURLs = false
}

/** Bar of the guide page: "Quay lại", the title (truncated, centered) and the brand "Gọi 115" pill. */
@Composable private fun GuideTitleBar(title: String, onBack: () -> Unit, onCall: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().background(Paper).statusBarsPadding()) {
        val narrow = maxWidth < 480.dp // max-xs
        Column {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClick = onBack).padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Lucide.ArrowLeft, null, Modifier.size(16.dp), tint = Gray)
                    Spacer(Modifier.width(6.dp))
                    Text("Quay lại", color = Gray, fontFamily = Inter, fontWeight = FontWeight.SemiBold,
                        fontSize = scaledSp(if (narrow) 13f else 14f), lineHeight = scaledSp(20f))
                }
                Text(title, Modifier.weight(1f).padding(horizontal = 12.dp).semantics { heading() }, color = Ink, fontFamily = Inter,
                    fontWeight = FontWeight.Black, fontSize = scaledSp(if (narrow) 15f else 17f), lineHeight = scaledSp(if (narrow) 19.5f else 22f),
                    textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(
                    Modifier.clip(PillShape).background(Brand).clickable(role = Role.Button, onClick = onCall)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Lucide.Phone, null, Modifier.size(16.dp), tint = Paper)
                    Spacer(Modifier.width(6.dp))
                    Text("Gọi 115", color = Paper, fontFamily = Inter, fontWeight = FontWeight.SemiBold,
                        fontSize = scaledSp(if (narrow) 13f else 14f), lineHeight = scaledSp(20f))
                }
            }
            androidx.compose.material3.HorizontalDivider(thickness = 1.dp, color = Line)
        }
    }
}

/** Thin bar under the title: whether the microphone listens or waits for the narration, and the command just heard. */
@Composable private fun CommandBar(status: CommandStatus, heard: StepCommand?, onToggle: () -> Unit) {
    val on = status != CommandStatus.OFF
    val icon = when {
        status == CommandStatus.READING -> Lucide.Volume2
        on && status != CommandStatus.DENIED -> Lucide.Mic
        else -> Lucide.MicOff
    }
    val text = heard?.let(StepVoiceCopy::heard) ?: when (status) {
        CommandStatus.OFF -> StepVoiceCopy.OFF
        CommandStatus.DENIED -> StepVoiceCopy.DENIED
        CommandStatus.READING -> StepVoiceCopy.READING
        else -> StepVoiceCopy.LISTENING
    }
    val active = status == CommandStatus.LISTENING
    val ring = rememberInfiniteTransition(label = "sosRing")
    val ringProgress by ring.animateFloat(0f, 1f, infiniteRepeatable(tween(1400, easing = LinearEasing)), label = "ring")
    Column(Modifier.fillMaxWidth().background(Paper)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(28.dp)
                    // animate-sos-ring: a brand ring spreading 18px and fading
                    .then(if (active) Modifier.drawBehind {
                        val spread = 18.dp.toPx() * ringProgress
                        drawCircle(Brand.copy(alpha = .45f * (1f - ringProgress)), radius = size.minDimension / 2f + spread)
                    } else Modifier)
                    .clip(CircleShape).background(if (active) Brand else ChipGray),
                contentAlignment = Alignment.Center,
            ) { Icon(icon, null, Modifier.size(16.dp), tint = if (active) Paper else Gray) }
            Spacer(Modifier.width(8.dp))
            Text(text, Modifier.weight(1f), color = if (heard != null) Brand else Ink, fontFamily = Inter,
                fontWeight = if (heard != null) FontWeight.Bold else FontWeight.Normal, fontSize = scaledSp(14f),
                lineHeight = scaledSp(20f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.width(8.dp))
            Text(if (on) StepVoiceCopy.TURN_OFF else StepVoiceCopy.TURN_ON,
                Modifier.clip(PillShape).border(1.dp, Line, PillShape).clickable(role = Role.Switch, onClick = onToggle)
                    .semantics { stateDescription = if (on) "Đang bật" else "Đang tắt" }
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                color = Ink, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = scaledSp(13f), lineHeight = scaledSp(19.5f))
        }
        androidx.compose.material3.HorizontalDivider(thickness = 1.dp, color = Line)
    }
}

// ======================================================================================================================
// Routes.GUIDE_STEPS: offline text steps, styled like the 3D guide panel and step-overlay.tsx
// ======================================================================================================================

/**
 * Step-by-step text guide of a [scenario]. Each step is read aloud when it opens (once the Vietnamese voice is ready).
 *
 * @param onReadAloud speaks the text; `userAsked` is true for the "Đọc lại" button (show a notice if no voice).
 * @param onStep persists and syncs the new step index (session + watch).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable fun GuideStepsScreen(
    scenario: Scenario,
    stepIndex: Int,
    voiceReady: Boolean,
    onReadAloud: (text: String, userAsked: Boolean) -> Unit,
    onStep: (Int) -> Unit,
    onCpr: () -> Unit,
    onCall: () -> Unit,
    onFinish: () -> Unit,
) {
    val context = LocalContext.current
    KeepScreenOn()
    val index = stepIndex.coerceIn(scenario.steps.indices)
    val step = scenario.steps[index]
    val total = scenario.steps.size
    val last = index == scenario.steps.lastIndex
    val spoken = "Bước ${index + 1}. ${step.title}. ${step.instruction}"
    val scroll = rememberScrollState()
    LaunchedEffect(scenario.id, index) { scroll.animateScrollTo(0) }
    // Narrate each step as it opens, like the 3D guides opened from the situation screen
    LaunchedEffect(scenario.id, index, voiceReady) {
        if (voiceReady) { delay(300); onReadAloud(spoken, false) }
    }

    Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 40.dp)) {
        // Method and step counter (step-overlay.tsx)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(scenario.subtitle.uppercase(), Modifier.weight(1f), color = Brand, fontFamily = Inter, fontWeight = FontWeight.Bold,
                fontSize = scaledSp(12f), lineHeight = scaledSp(16f), letterSpacing = .08.em)
            Text("Bước ${index + 1} / $total", color = Gray, fontFamily = Inter, fontSize = scaledSp(13f), lineHeight = scaledSp(18f),
                style = Tabular)
        }
        Row(Modifier.padding(top = 6.dp).fillMaxWidth().semantics { contentDescription = "Các bước" }, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(total) { i ->
                val color = when {
                    i == index -> Brand
                    i < index -> Brand.copy(alpha = .4f)
                    else -> Line
                }
                Box(
                    Modifier.weight(1f).height(24.dp).clickable(role = Role.Tab, onClickLabel = "Bước ${i + 1}") { onStep(i) }
                        .semantics { contentDescription = "Bước ${i + 1}"; if (i == index) stateDescription = "Bước hiện tại" },
                    contentAlignment = Alignment.Center,
                ) { Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(color)) }
            }
        }

        // Step panel (guide .panel: head h2, text, controls)
        SurfaceCard(Modifier.padding(top = 12.dp).fillMaxWidth(), contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 16.dp),
            spacing = 10.dp, shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
                Text("Bước ${index + 1}. ${step.title}", Modifier.semantics { heading() }, color = Ink, fontFamily = Inter,
                    fontWeight = FontWeight.ExtraBold, fontSize = scaledSp(22f), lineHeight = scaledSp(27.5f), letterSpacing = (-0.01).em)
                Text(step.instruction, Modifier.padding(top = 8.dp), color = Ink, fontFamily = Inter, fontSize = scaledSp(19f),
                    lineHeight = scaledSp(29.5f))
            }
            SmallPill("Đọc lại", Lucide.Volume2, { onReadAloud(spoken, true) }, filled = false, height = 44.dp)
        }

        Row(Modifier.padding(top = 12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallPill("Bước trước", Lucide.ChevronLeft, { onStep(index - 1) }, filled = false, Modifier.weight(1f), enabled = index > 0, height = 48.dp)
            SmallPill(if (last) "Đóng hướng dẫn" else "Bước tiếp", if (last) Lucide.Check else Lucide.ChevronRight,
                { if (last) onFinish() else onStep(index + 1) }, filled = true, Modifier.weight(1f), height = 48.dp)
        }

        // Warning of the scenario
        Row(Modifier.padding(top = 16.dp).fillMaxWidth().clip(CardShape).background(BrandSoft).border(1.dp, Brand.copy(alpha = .25f), CardShape)
            .padding(16.dp)) {
            Icon(Lucide.TriangleAlert, null, Modifier.padding(top = 2.dp).size(18.dp), tint = Brand)
            Spacer(Modifier.width(10.dp))
            Column {
                Text("Lưu ý", color = Brand, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = scaledSp(14f), lineHeight = scaledSp(20f))
                Text(scenario.warning, Modifier.padding(top = 2.dp), color = Ink, fontFamily = Inter, fontSize = scaledSp(15f), lineHeight = scaledSp(22.5f))
            }
        }

        if (scenario.id == "cardiac") OutlinePillButton("Mở nhịp CPR", onCpr, Modifier.padding(top = 16.dp).fillMaxWidth(), icon = Lucide.HeartPulse)
        BrandButton("Gọi 115", onCall, Modifier.padding(top = 12.dp), icon = Lucide.Phone)

        FlowRow(Modifier.padding(top = 12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically) {
            TextAction("Kết thúc hướng dẫn", Lucide.X, onFinish)
            TextAction("Nguồn: St John Ambulance", Lucide.ExternalLink, {
                EmergencyActions.launch(context, Intent(Intent.ACTION_VIEW, scenario.source.toUri()))
            })
        }
    }
}

@Composable private fun TextAction(text: String, icon: ImageVector, onClick: () -> Unit) {
    Row(Modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(16.dp), tint = Gray)
        Spacer(Modifier.width(6.dp))
        Text(text, color = Gray, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = scaledSp(13f), lineHeight = scaledSp(18f))
    }
}

// ======================================================================================================================
// Routes.CPR: rhythm in the SOS button style
// ======================================================================================================================

/**
 * CPR rhythm at [CprTiming.BPM] (inside the 100–120 / min target): the SOS-style button pulses on every beat and
 * starts or pauses the rhythm, with sound and vibration options. The screen stays on; [calm] removes the pulse motion.
 */
@Composable fun CprRhythmScreen(calm: Boolean, onCall: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    KeepScreenOn()
    val metronome = remember { CprMetronome(context) }
    var running by remember { mutableStateOf(false) }
    var sound by rememberSaveable { mutableStateOf(true) }
    var haptics by rememberSaveable { mutableStateOf(true) }
    var beat by remember { mutableLongStateOf(0L) }
    val press = remember { Animatable(1f) }
    val wave = remember { Animatable(1f) }
    DisposableEffect(running) {
        if (running) metronome.start(scope, sound, haptics) { beat = it + 1 } else metronome.stop()
        onDispose { metronome.stop() }
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) { running = false; metronome.stop() } }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); metronome.stop() }
    }
    // One compression pulse and one spreading ring per beat (sos-wave), unless calm mode is on
    LaunchedEffect(beat) {
        if (!running || calm || beat == 0L) return@LaunchedEffect
        launch { press.snapTo(.94f); press.animateTo(1f, tween((CprTiming.INTERVAL_MS * .8).toInt())) }
        wave.snapTo(0f); wave.animateTo(1f, tween((CprTiming.INTERVAL_MS * 2).toInt(), easing = FastOutSlowInEasing))
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PageHint("Chỉ dùng CPR khi không phản ứng và không thở bình thường. Gọi 115, bật loa ngoài.", Modifier.widthIn(max = 460.dp),
            textAlign = TextAlign.Center)

        BoxWithConstraints(Modifier.padding(vertical = 20.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val side = minOf(320.dp, maxWidth * .86f)
            Box(Modifier.size(side), contentAlignment = Alignment.Center) {
                if (running && !calm) Box(Modifier.fillMaxSize(.76f).graphicsLayer {
                    val scale = .8f + .55f * wave.value
                    scaleX = scale; scaleY = scale; alpha = 1f - wave.value
                }.clip(CircleShape).background(Color(0x24EA5455)))
                Column(
                    Modifier.fillMaxSize(.62f).graphicsLayer { scaleX = press.value; scaleY = press.value }
                        .webShadow(CircleShape, 18.dp, 40.dp, SosRed.copy(alpha = .45f)).clip(CircleShape).background(SosGradient)
                        .clickable(role = Role.Button, onClickLabel = if (running) "Tạm dừng" else "Bắt đầu nhịp CPR") { running = !running }
                        .semantics { stateDescription = if (running) "Đang chạy nhịp CPR" else "Đã dừng" },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    Text("${CprTiming.BPM}", color = Paper, fontFamily = Inter, fontWeight = FontWeight.Black, fontSize = scaledSp(56f),
                        lineHeight = scaledSp(56f), letterSpacing = .02.em)
                    Text("LẦN / PHÚT", Modifier.padding(top = 6.dp), color = Paper.copy(alpha = .9f), fontFamily = Inter,
                        fontWeight = FontWeight.Bold, fontSize = scaledSp(12f), letterSpacing = .08.em)
                }
            }
        }

        Text("$beat", color = Ink, fontFamily = Inter, fontWeight = FontWeight.Black, fontSize = scaledSp(34f), lineHeight = scaledSp(40f),
            style = Tabular)
        Text("nhịp hướng dẫn trong lượt", color = Gray, fontFamily = Inter, fontSize = scaledSp(13f), lineHeight = scaledSp(19f))

        Row(Modifier.padding(top = 20.dp).widthIn(max = 460.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("5–6 cm" to "ĐỘ SÂU", "100–120" to "LẦN / PHÚT", "30 : 2" to "NẾU ĐÃ TẬP").forEach { (value, label) ->
                SurfaceCard(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp), spacing = 2.dp,
                    shape = RoundedCornerShape(16.dp)) {
                    Text(value, Modifier.fillMaxWidth(), color = Brand, fontFamily = Inter, fontWeight = FontWeight.Black,
                        fontSize = scaledSp(17f), lineHeight = scaledSp(22f), textAlign = TextAlign.Center)
                    Text(label, Modifier.fillMaxWidth(), color = Gray, fontFamily = Inter, fontWeight = FontWeight.Bold,
                        fontSize = scaledSp(10f), lineHeight = scaledSp(14f), letterSpacing = .06.em, textAlign = TextAlign.Center)
                }
            }
        }

        BrandButton(if (running) "Tạm dừng" else "Bắt đầu nhịp CPR", { running = !running },
            Modifier.padding(top = 20.dp).widthIn(max = 460.dp), icon = if (running) Lucide.Pause else Lucide.Play)

        SurfaceCard(Modifier.padding(top = 16.dp).widthIn(max = 460.dp).fillMaxWidth(), spacing = 4.dp, shape = RoundedCornerShape(22.dp)) {
            RhythmToggle("Âm thanh", "Nhịp ngắn theo âm lượng media", sound, !running) { sound = it }
            androidx.compose.material3.HorizontalDivider(thickness = 1.dp, color = Line)
            RhythmToggle("Rung theo nhịp", "Phụ thuộc phần cứng thiết bị", haptics, !running) { haptics = it }
        }

        Text("${CprTiming.BPM} là nhịp hướng dẫn, không phải số đo nhịp tim hay số lần ép thực tế. Nhịp dừng khi ứng dụng chuyển nền; chạm Bắt đầu để chạy lại.",
            Modifier.padding(top = 16.dp).widthIn(max = 460.dp), color = Gray, fontFamily = Inter, fontSize = scaledSp(13f),
            lineHeight = scaledSp(19.5f), textAlign = TextAlign.Center)

        DarkPillButton("Gọi 115", onCall, Modifier.padding(top = 20.dp).widthIn(max = 460.dp).fillMaxWidth(), icon = Lucide.Phone)
    }
}

/** CSS linear-gradient(160deg, #e5484d, #f07b7b) of the SOS button. */
private val SosGradient = object : ShaderBrush() {
    override fun createShader(size: Size): Shader {
        val angle = Math.toRadians(160.0)
        val dx = sin(angle).toFloat(); val dy = -cos(angle).toFloat()
        val half = (abs(dx) * size.width + abs(dy) * size.height) / 2f
        val c = Offset(size.width / 2f, size.height / 2f)
        return LinearGradientShader(c - Offset(dx, dy) * half, c + Offset(dx, dy) * half, listOf(SosRed, SosPink))
    }
}

@Composable private fun RhythmToggle(title: String, caption: String, checked: Boolean, enabled: Boolean, change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).alpha(if (enabled) 1f else .6f), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Ink, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = scaledSp(15f), lineHeight = scaledSp(21f))
            Text(caption, color = Gray, fontFamily = Inter, fontSize = scaledSp(13f), lineHeight = scaledSp(18f))
        }
        Switch(checked, change, enabled = enabled, colors = SwitchDefaults.colors(
            checkedThumbColor = Paper, checkedTrackColor = Brand, checkedBorderColor = Brand,
            uncheckedThumbColor = Gray, uncheckedTrackColor = GraySoft, uncheckedBorderColor = Line))
    }
}
