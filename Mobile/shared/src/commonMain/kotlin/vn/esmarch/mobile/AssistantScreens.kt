package vn.esmarch.mobile

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import vn.esmarch.core.FirstAid
import vn.esmarch.core.Scenario
import kotlin.math.hypot
import kotlin.math.max

// ---- Colors of the dark assistant stage (assistant.tsx, chat-history.tsx, voice-visualizer.tsx) ----
private val StageBg = Color(0xFF0D1015)
private val StageText = Color(0xFFF4F4F5)
private val StageDim = Color(0xFFA1A1AA)
private val StageFaint = Color(0xFF71717A)
private val StageLine = Color(0xFFE4E4E7)
private val Rose = Color(0xFFE11D48)
private val RoseDark = Color(0xFFBE123C)
private val UserText = Color(0xFFA5F3FC)
private val UserBar = Color(0xFF67E8F9)
private val AssistantBar = Color(0xFFFB7185)

/** Call modes of the web (useVoiceCall Mode); "thinking" is not used since local matching is instant. */
private enum class OrbMode(val color: Color, val label: String) {
    IDLE(Color(0xFFC3CAD6), "Đang chờ"),
    LISTENING(Color(0xFF5EE7FF), "Đang nghe"),
    SPEAKING(Color(0xFFFF8A9B), "Đang nói"),
}

/** One line of the conversation; assistant lines carry the guides they offer. */
private data class ChatLine(
    val user: Boolean, val text: String, val scenarioIds: List<String> = emptyList(),
    val urgent: Boolean = false, val guides: Boolean = false,
)

private const val SEP = '\u001F'
private val chatSaver = listSaver<SnapshotStateList<ChatLine>, String>(
    save = { lines -> lines.map { listOf(if (it.user) "u" else "a", it.urgent.toString(), it.guides.toString(), it.scenarioIds.joinToString(","), it.text).joinToString(SEP.toString()) } },
    restore = { saved ->
        saved.mapNotNull { raw ->
            val parts = raw.split(SEP)
            if (parts.size != 5) null
            else ChatLine(parts[0] == "u", parts[4], parts[3].split(',').filter { it.isNotEmpty() }, parts[1].toBoolean(), parts[2].toBoolean())
        }.toMutableStateList()
    },
)

/** True when system animations are off (Android animator scale 0 in developer options or accessibility, iOS Reduce Motion). */
@Composable internal fun rememberAnimationsOff(): Boolean {
    val platform = vn.esmarch.shared.LocalAppPlatform.current
    return remember(platform) { platform.animationsDisabled }
}

/**
 * The first-aid voice assistant (FrontEnd/src/components/assistant/assistant.tsx): the dark stage with the voice orb,
 * the caption of the last answer, the controls and the conversation drawer. The conversation runs on the phone:
 * [onListen] opens the Android speech recogniser, whose result arrives as [transcript] with [heard] incremented;
 * [handled] is the last [heard] value already answered, reported back through [onHandled] (hoisted so words recognised
 * just before this page opens are still answered). The user may also type. Answers come from [LocalAssistant] keyword matching and are read aloud with [speak].
 */
@Composable fun AssistantScreen(
    transcript: String,
    heard: Int,
    handled: Int,
    onHandled: (Int) -> Unit,
    listening: Boolean,
    calm: Boolean,
    onListen: () -> Unit,
    onStartScenario: (Scenario) -> Unit,
    onOpenGuides: () -> Unit,
    onCall: () -> Unit,
    onExit: () -> Unit,
    speak: (String) -> Boolean,
    stopSpeaking: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val lines = rememberSaveable(saver = chatSaver) { mutableStateListOf<ChatLine>() }
    var live by rememberSaveable { mutableStateOf(false) }
    var ended by rememberSaveable { mutableStateOf(false) }
    var historyOpen by rememberSaveable { mutableStateOf(false) }
    var typing by rememberSaveable { mutableStateOf(false) }
    var draft by rememberSaveable { mutableStateOf("") }
    var speaking by remember { mutableStateOf(false) }
    var speechJob by remember { mutableStateOf<Job?>(null) }
    val still = calm || rememberAnimationsOff()

    fun say(text: String, after: (() -> Unit)? = null) {
        speechJob?.cancel()
        speechJob = scope.launch {
            if (speak(text)) {
                speaking = true
                delay(LocalAssistant.speakingMillis(text))
                speaking = false
            }
            after?.invoke()
        }
    }
    fun answer(text: String) {
        val said = text.trim()
        if (said.length < 2) return
        live = true; ended = false
        lines.add(ChatLine(true, said))
        val reply = LocalAssistant.reply(said)
        lines.add(ChatLine(false, reply.text, reply.scenarios.map { it.id },
            urgent = reply.kind == AssistantReply.Kind.URGENT, guides = reply.kind == AssistantReply.Kind.NOT_FOUND))
        say(reply.text)
    }
    fun start() {
        live = true; ended = false
        lines.add(ChatLine(false, LocalAssistant.GREETING))
        // Open the recogniser once the greeting is read, so it does not hear the phone itself
        say(LocalAssistant.GREETING) { onListen() }
    }
    fun end() {
        speechJob?.cancel(); speaking = false; stopSpeaking()
        live = false; ended = true; typing = false
    }
    fun listenNow() {
        speechJob?.cancel(); speaking = false; stopSpeaking()
        onListen()
    }
    fun send() { val text = draft; draft = ""; answer(text) }

    LaunchedEffect(heard) {
        if (heard != handled) { onHandled(heard); answer(transcript) }
    }

    val mode = when { listening -> OrbMode.LISTENING; speaking -> OrbMode.SPEAKING; else -> OrbMode.IDLE }
    val lastAssistant = lines.lastOrNull { !it.user }
    val lastUser = lines.lastOrNull { it.user }?.text
    val urgent = live && lastAssistant?.urgent == true
    val caption = if (live) lastAssistant?.text else if (ended) "Cuộc gọi đã kết thúc. Nếu vẫn nguy hiểm, hãy gọi 115." else null

    BoxWithConstraints(Modifier.fillMaxSize().background(StageBg)) {
        val wide = maxWidth >= 600.dp
        // Hero light: radial-gradient(ellipse at center, rgba(200,16,46,.16), transparent 60%)
        Box(Modifier.matchParentSize().drawBehind {
            val radius = hypot(size.width, size.height) / 2f * .6f
            drawRect(Brush.radialGradient(listOf(Color(200, 16, 46).copy(alpha = .16f), Color(200, 16, 46).copy(alpha = 0f)), center, radius))
        })
        Column(Modifier.fillMaxSize()) {
            StageHeader(urgent, still, onExit, onCall)
            // Centered like the web hero, scrollable when the screen is short
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight)
                    .padding(start = 16.dp, end = 16.dp, bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.weight(1f))
                Column(Modifier.widthIn(max = 680.dp).semantics { liveRegion = LiveRegionMode.Polite },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (caption != null) {
                        Text(caption, color = StageText, fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = scaledSp(22f),
                            lineHeight = scaledSp(29.7f), textAlign = TextAlign.Center, maxLines = 4, overflow = TextOverflow.Ellipsis)
                    } else if (!live) {
                        Text("Trợ lý sơ cứu", Modifier.semantics { heading() }, color = StageText, fontFamily = Inter, fontWeight = FontWeight.SemiBold,
                            fontSize = scaledSp(30f), lineHeight = scaledSp(34.5f), letterSpacing = (-0.01).em, textAlign = TextAlign.Center)
                        Text("Bấm gọi và kể chuyện gì đang xảy ra. Trợ lý sẽ tìm hướng dẫn phù hợp để bạn làm theo từng bước.",
                            Modifier.widthIn(max = 440.dp), color = StageDim, fontFamily = Inter, fontSize = scaledSp(22f), lineHeight = scaledSp(33f),
                            textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                    if (live && lastUser != null) Text("Bạn: $lastUser", color = UserText.copy(alpha = .8f), fontFamily = Inter,
                        fontSize = scaledSp(22f), lineHeight = scaledSp(30.8f), textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (live && lastAssistant != null) ReplyActions(lastAssistant, onStartScenario, onOpenGuides, onCall)

                Spacer(Modifier.height(24.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (wide) 20.dp else 28.dp)) {
                    StageIconButton(Lucide.History, "Lịch sử trò chuyện", historyOpen, Modifier.alpha(if (!live && lines.isEmpty()) 0f else 1f),
                        enabled = live || lines.isNotEmpty()) { historyOpen = !historyOpen }
                    if (wide) VoiceBars(mode, still, mirror = true)
                    Box(Modifier.size(160.dp).clip(CircleShape).clickable(role = Role.Button, onClickLabel = null) {
                        if (!live) start() else if (!listening) listenNow()
                    }.semantics { contentDescription = if (live) "Bật micro" else "Gọi trợ lý sơ cứu" }, contentAlignment = Alignment.Center) {
                        VoiceOrb(mode, still)
                    }
                    if (wide) VoiceBars(mode, still)
                    StageIconButton(Lucide.Keyboard, "Nhập bằng bàn phím", typing) { typing = !typing }
                }
                if (!wide) { Spacer(Modifier.height(8.dp)); VoiceBars(mode, still, height = 28.dp) }

                Spacer(Modifier.height(24.dp))
                if (live) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(if (mode == OrbMode.IDLE) "Chạm quả cầu để nói" else mode.label, color = StageFaint, fontFamily = Inter, fontSize = scaledSp(14f))
                        Row(Modifier.heightIn(min = 36.dp).clip(PillShape).background(RoseDark).clickable(role = Role.Button, onClick = ::end)
                            .semantics { contentDescription = "Kết thúc cuộc gọi" }.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Icon(Lucide.PhoneOff, null, Modifier.size(16.dp), tint = Color.White)
                            Spacer(Modifier.width(6.dp))
                            Text("Kết thúc", color = Color.White, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = scaledSp(13f))
                        }
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(Modifier.heightIn(min = 48.dp).clip(PillShape).background(Rose).clickable(role = Role.Button, onClick = ::start)
                            .padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Lucide.Phone, null, Modifier.size(19.dp), tint = Color.White)
                            Spacer(Modifier.width(8.dp))
                            Text(if (ended) "Gọi lại" else "Đồng ý và gọi trợ lý", color = Color.White, fontFamily = Inter,
                                fontWeight = FontWeight.SemiBold, fontSize = scaledSp(16f))
                        }
                        val recogniser = if (vn.esmarch.shared.LocalAppPlatform.current.isIos) "dịch vụ nhận dạng giọng nói của Apple"
                            else "dịch vụ giọng nói của Android"
                        Text("Lời nói được nhận dạng bằng $recogniser. Trợ lý trên ứng dụng không dùng AI: " +
                            "nó tìm hướng dẫn phù hợp theo từ khóa ngay trên điện thoại và không lưu âm thanh. " +
                            "Trợ lý không thay thế cấp cứu: trong nguy hiểm tính mạng hãy gọi 115.",
                            Modifier.widthIn(max = 460.dp), color = StageFaint, fontFamily = Inter, fontSize = scaledSp(12f),
                            lineHeight = scaledSp(18f), textAlign = TextAlign.Center)
                    }
                }
                if (typing) {
                    Spacer(Modifier.height(16.dp))
                    TypeField(draft, { draft = it.take(500) }, ::send)
                }
                Spacer(Modifier.weight(1f))
            }
            }
        }
        ChatHistory(lines, historyOpen) { historyOpen = false }
    }
}

// ---- Stage parts ----

@Composable private fun StageHeader(urgent: Boolean, still: Boolean, onExit: () -> Unit, onCall: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween) {
        Row(Modifier.heightIn(min = 40.dp).clip(PillShape).clickable(role = Role.Button, onClick = onExit).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(Lucide.ArrowLeft, null, Modifier.size(17.dp), tint = StageDim)
            Spacer(Modifier.width(7.dp))
            Text("Thoát", color = StageDim, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = scaledSp(14f))
        }
        // pulse-115: scale 1.08 at 50%, 1s, while an urgent answer is shown
        val pulse = if (urgent && !still) {
            val transition = rememberInfiniteTransition(label = "pulse115")
            transition.animateFloat(1f, 1.08f, infiniteRepeatable(tween(500, easing = CssEaseInOut), RepeatMode.Reverse), label = "pulse").value
        } else 1f
        Row(Modifier.graphicsLayer { scaleX = pulse; scaleY = pulse }
            .then(if (urgent) Modifier.background(Color.White.copy(alpha = .85f), PillShape).padding(3.dp) else Modifier)
            .heightIn(min = 40.dp).clip(PillShape).background(Rose).clickable(role = Role.Button, onClick = onCall).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(Lucide.Phone, null, Modifier.size(17.dp), tint = Color.White)
            Spacer(Modifier.width(7.dp))
            Text("Gọi 115", color = Color.White, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = scaledSp(14f))
        }
    }
}

@Composable private fun StageIconButton(icon: ImageVector, label: String, pressed: Boolean, modifier: Modifier = Modifier,
                                        enabled: Boolean = true, onClick: () -> Unit) {
    Box(modifier.size(44.dp).clip(CircleShape).clickable(enabled = enabled, role = Role.Button, onClick = onClick)
        .semantics { contentDescription = label; stateDescription = if (pressed) "Đang mở" else "Đang đóng" },
        contentAlignment = Alignment.Center) {
        Icon(icon, null, Modifier.size(20.dp), tint = if (pressed) StageText else StageDim)
    }
}

/** Buttons under the caption: open the matched guide(s), the guide list, or call 115. */
@Composable private fun ReplyActions(line: ChatLine, onStartScenario: (Scenario) -> Unit, onOpenGuides: () -> Unit, onCall: () -> Unit) {
    val scenarios = line.scenarioIds.mapNotNull { FirstAid.find(it) }
    if (scenarios.isEmpty() && !line.guides && !line.urgent) return
    Column(Modifier.padding(top = 16.dp).widthIn(max = 460.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (line.urgent) StagePill("Gọi 115", Lucide.Phone, Rose, Color.White, onCall)
        scenarios.forEach { scenario ->
            StagePill(if (scenarios.size == 1) "Bắt đầu hướng dẫn" else "Bắt đầu hướng dẫn: ${scenario.title}", Lucide.Play,
                Color.White, Ink) { onStartScenario(scenario) }
        }
        if (line.guides) StagePill("Xem các hướng dẫn", Lucide.BriefcaseMedical, Color.White.copy(alpha = .08f), StageText, onOpenGuides)
    }
}

@Composable private fun StagePill(text: String, icon: ImageVector, background: Color, content: Color, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(PillShape).background(background).clickable(role = Role.Button, onClick = onClick)
        .padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        Icon(icon, null, Modifier.size(18.dp), tint = content)
        Spacer(Modifier.width(8.dp))
        Text(text, color = content, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = scaledSp(15f), textAlign = TextAlign.Center)
    }
}

@Composable private fun TypeField(value: String, change: (String) -> Unit, send: () -> Unit) {
    val ready = value.trim().length >= 2
    Row(Modifier.widthIn(max = 640.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White.copy(alpha = .08f))
        .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        val style = TextStyle(color = StageText, fontFamily = Inter, fontSize = scaledSp(15f), lineHeight = scaledSp(22.5f))
        BasicTextField(value, change, Modifier.weight(1f).semantics { contentDescription = "Mô tả điều bạn đang thấy" }, textStyle = style,
            cursorBrush = SolidColor(StageText), maxLines = 4,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { if (ready) send() }),
            decorationBox = { inner ->
                Box { if (value.isEmpty()) Text("Mô tả điều bạn đang thấy…", style = style.copy(color = StageFaint)); inner() }
            })
        Spacer(Modifier.width(8.dp))
        Box(Modifier.size(40.dp).alpha(if (ready) 1f else .6f).clip(CircleShape).background(Brand)
            .clickable(enabled = ready, role = Role.Button, onClick = send).semantics { contentDescription = "Gửi" },
            contentAlignment = Alignment.Center) {
            Icon(Lucide.ArrowUp, null, Modifier.size(18.dp), tint = Color.White)
        }
    }
}

/** chat-history.tsx: the drawer on the right with what was said, "Bạn" and "Trợ lý" lines. */
@Composable private fun BoxScope.ChatHistory(lines: List<ChatLine>, open: Boolean, onClose: () -> Unit) {
    AnimatedVisibility(open, Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
        enter = slideInHorizontally(tween(300)) { it }, exit = slideOutHorizontally(tween(300)) { it }) {
        val list = rememberLazyListState()
        LaunchedEffect(lines.size) { if (lines.isNotEmpty()) list.scrollToItem(lines.lastIndex) }
        Column(Modifier.widthIn(max = 384.dp).fillMaxWidth().fillMaxHeight().background(StageBg.copy(alpha = .92f))
            .clickable(remember { MutableInteractionSource() }, indication = null) {}) {
            Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 16.dp, top = 14.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Lịch sử trò chuyện", Modifier.semantics { heading() }, color = StageDim, fontFamily = Inter,
                    fontWeight = FontWeight.Medium, fontSize = scaledSp(14f))
                Box(Modifier.size(44.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClose)
                    .semantics { contentDescription = "Đóng lịch sử" }, contentAlignment = Alignment.Center) {
                    Icon(Lucide.X, null, Modifier.size(20.dp), tint = StageDim)
                }
            }
            if (lines.isEmpty()) Text("Chưa có nội dung nào.", Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp),
                color = StageFaint, fontFamily = Inter, fontSize = scaledSp(14f))
            else LazyColumn(Modifier.weight(1f), list, PaddingValues(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                items(lines) { line ->
                    Column {
                        Text(if (line.user) "BẠN" else "TRỢ LÝ", Modifier.padding(bottom = 2.dp), color = StageFaint, fontFamily = Inter,
                            fontWeight = FontWeight.SemiBold, fontSize = scaledSp(11f), letterSpacing = .08.em)
                        Text(line.text, color = if (line.user) UserText else StageLine, fontFamily = Inter, fontSize = scaledSp(15f), lineHeight = scaledSp(22.5f))
                    }
                }
            }
        }
    }
}

// ---- Orb and bars ----

/** CSS `ease-in-out`. */
internal val CssEaseInOut = CubicBezierEasing(.42f, 0f, .58f, 1f)

/** Border radii of the orb blob (situation-screen.tsx) and the orb-morph 50% keyframe, as % of width / height. */
private val BlobFrom = floatArrayOf(44f, 56f, 58f, 42f, 46f, 44f, 56f, 54f)
private val BlobTo = floatArrayOf(58f, 42f, 40f, 60f, 56f, 58f, 42f, 44f)

/** CSS elliptical `border-radius: h0 h1 h2 h3 / v0 v1 v2 v3` (percent), interpolated between [BlobFrom] and [BlobTo] by [t]. */
private class BlobShape(private val t: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Generic(blobPath(size, t))
}

private fun blobPath(size: Size, t: Float): Path {
    val r = FloatArray(8) { BlobFrom[it] + (BlobTo[it] - BlobFrom[it]) * t }
    val w = size.width; val h = size.height
    val hx = FloatArray(4) { r[it] / 100f * w }
    val vy = FloatArray(4) { r[it + 4] / 100f * h }
    return Path().apply {
        moveTo(hx[0], 0f)
        lineTo(w - hx[1], 0f)
        arcTo(Rect(w - 2 * hx[1], 0f, w, 2 * vy[1]), -90f, 90f, false)
        lineTo(w, h - vy[2])
        arcTo(Rect(w - 2 * hx[2], h - 2 * vy[2], w, h), 0f, 90f, false)
        lineTo(hx[3], h)
        arcTo(Rect(0f, h - 2 * vy[3], 2 * hx[3], h), 90f, 90f, false)
        lineTo(0f, vy[0])
        arcTo(Rect(0f, 0f, 2 * hx[0], 2 * vy[0]), 180f, 90f, false)
        close()
    }
}

/** One `radial-gradient(circle at x y, color 0, transparent stop)` layer, sized to the farthest corner like CSS. */
private fun spot(size: Size, x: Float, y: Float, color: Color, stop: Float, end: Color = color.copy(alpha = 0f)): Brush {
    val center = Offset(size.width * x, size.height * y)
    val radius = hypot(max(center.x, size.width - center.x), max(center.y, size.height - center.y))
    return Brush.radialGradient(0f to color, stop to end, center = center, radius = radius)
}

/** A looping 0 -> [to] value (CSS `infinite` keyframe); a constant 0 when [enabled] is false. */
@Composable private fun looping(enabled: Boolean, label: String, millis: Int, reverse: Boolean, to: Float = 1f,
                                easing: Easing = CssEaseInOut): State<Float> {
    if (!enabled) return remember { mutableFloatStateOf(0f) }
    val transition = rememberInfiniteTransition(label)
    return transition.animateFloat(0f, to, infiniteRepeatable(tween(millis, easing = easing),
        if (reverse) RepeatMode.Reverse else RepeatMode.Restart), label)
}

/**
 * The voice orb: the layered gradient blob of the web (situation-screen.tsx ORB / GLOW) with the globals.css keyframes
 * orb-morph 6s (faster while listening or talking), orb-spin 14s and orb-glow 3s, and a halo in the color of the call
 * mode (voice-orb.tsx COLOR). Static when [still].
 */
@Composable private fun VoiceOrb(mode: OrbMode, still: Boolean) {
    val halo by animateColorAsState(mode.color, tween(400), label = "orbColor")
    val half = when (mode) { OrbMode.LISTENING -> 1000; OrbMode.SPEAKING -> 1500; OrbMode.IDLE -> 3000 }
    val morph = looping(!still, "orbMorph", half, reverse = true)
    val spin = looping(!still, "orbSpin", 14_000, reverse = false, to = 360f, easing = LinearEasing)
    val glow = looping(!still, "orbGlow", 1500, reverse = true)
    Box(Modifier.size(160.dp), contentAlignment = Alignment.Center) {
        // Mode halo (voice-orb.tsx drop-shadow in currentColor)
        Box(Modifier.size(150.dp).drawBehind {
            val alpha = if (mode == OrbMode.IDLE) .2f else .34f
            drawCircle(Brush.radialGradient(listOf(halo.copy(alpha = alpha), halo.copy(alpha = 0f)), center, size.minDimension / 2f))
        })
        // orb-glow: opacity 1 -> .6 and scale 1 -> 1.35, on top of the 1.5 scale of the glow layer
        Box(Modifier.size(144.dp).graphicsLayer {
            val scale = 1.5f * (1f + .35f * glow.value); scaleX = scale; scaleY = scale; alpha = 1f - .4f * glow.value
        }.blur(28.dp).drawWithCache {
            val path = blobPath(size, 0f)
            val brush = Brush.radialGradient(0f to Color(255, 90, 60).copy(alpha = .45f), .55f to Color(255, 158, 192).copy(alpha = .25f),
                .72f to Color(255, 158, 192).copy(alpha = 0f), center = size.center, radius = hypot(size.width, size.height) / 2f)
            onDrawBehind { clipPath(path) { drawRect(brush) } }
        })
        // The orb itself: orb-morph + orb-spin, blur 7px
        Box(Modifier.size(144.dp).graphicsLayer { rotationZ = spin.value }.blur(7.dp).drawWithCache {
            val path = blobPath(size, morph.value)
            val layers = listOf(
                spot(size, .55f, .5f, Color(0xFFFF7A55), .72f, Color(0xFFF2552F)),
                spot(size, .30f, .76f, Color(0xFFFF3A2D), .55f),
                spot(size, .70f, .78f, Color(0xFFC2185B), .50f),
                spot(size, .76f, .30f, Color(0xFFFF8FC0), .46f),
                spot(size, .28f, .26f, Color(0xFFFFD27A), .45f),
            )
            onDrawBehind { clipPath(path) { layers.forEach { drawRect(it) } } }
        })
    }
}

/**
 * voice-visualizer.tsx bars (7 x 6dp, gap 4dp) with the voice-wave keyframe (scaleY .35 -> 1 -> .35, 1s): cyan while
 * listening, rose while talking, faint and low when idle.
 */
@Composable private fun VoiceBars(mode: OrbMode, still: Boolean, mirror: Boolean = false, height: Dp = 48.dp) {
    val color = when (mode) { OrbMode.LISTENING -> UserBar; OrbMode.SPEAKING -> AssistantBar; OrbMode.IDLE -> Color.White.copy(alpha = .15f) }
    val active = mode != OrbMode.IDLE
    val phase = looping(active && !still, "voiceWave", 1000, reverse = false, easing = LinearEasing)
    Box(Modifier.size(66.dp, height).drawBehind {
        val bar = 6.dp.toPx(); val gap = 4.dp.toPx()
        repeat(7) { index ->
            val i = if (mirror) 6 - index else index
            val level = when {
                !active -> .12f
                still -> .6f
                else -> {
                    val p = (phase.value + i * .14f) % 1f
                    .35f + .65f * CssEaseInOut.transform(if (p < .5f) p * 2f else (1f - p) * 2f)
                }
            }
            val h = size.height * level
            drawRoundRect(color, Offset(index * (bar + gap), (size.height - h) / 2f), Size(bar, h), CornerRadius(bar / 2f))
        }
    })
}
