package vn.esmarch.wear

import android.content.SharedPreferences
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.ScalingLazyListState
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.*
import kotlinx.coroutines.*
import vn.esmarch.core.*
import vn.esmarch.platform.*

// Web brand tokens (FrontEnd/src/app/globals.css), adapted to a black OLED background.
private val Brand = Color(0xFFDA361A)
private val BrandDark = Color(0xFFB92D14)
private val BrandSoft = Color(0xFFFDF0ED)
private val BrandYellow = Color(0xFFF1BB2E)
private val Ink = Color(0xFF2A2929)
private val SosStart = Color(0xFFE5484D)
private val SosEnd = Color(0xFFF07B7B)
private val SosWave = Color(0xFFEA5455)
private val Muted = Color(0xFFBDBDBD)
private val ChipFill = Color.White.copy(alpha = .1f)

private val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_black, FontWeight.Black),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colors = Colors(primary = Brand, primaryVariant = BrandDark, secondary = BrandYellow, background = Color.Black,
                    surface = Ink, error = SosStart, onPrimary = Color.White, onSecondary = Ink, onBackground = Color.White,
                    onSurface = Color.White, onSurfaceVariant = Muted, onError = Color.White),
                typography = Typography(defaultFontFamily = Inter),
            ) { WatchApp() }
        }
    }
}

@Composable private fun WatchApp() {
    val context = LocalContext.current
    val store = remember { SessionStore(context) }
    val prefs = store.preferences
    val bridge = remember { WearBridge(context) }
    val scope = rememberCoroutineScope()
    var page by rememberSaveable { mutableStateOf("home") }
    var session by remember { mutableStateOf(store.session()) }
    var requestId by rememberSaveable { mutableStateOf<String?>(null) }
    var sosStatus by rememberSaveable { mutableIntStateOf(0) }
    var sosError by rememberSaveable { mutableStateOf("") }
    var peers by remember { mutableStateOf<List<String>>(emptyList()) }
    fun save(next: Session) { store.save(next); session = next; scope.launch { runCatching { bridge.publish(next) } } }
    fun select(scenario: Scenario) { save(Session(scenario.id, 0, System.currentTimeMillis())); page = "guide" }
    fun sendSos() {
        scope.launch {
            sosStatus = 1
            runCatching {
                requestId = bridge.requestSos()
                val ack = withTimeoutOrNull(10_000) {
                    while (prefs.getString("sos_ack", null) != requestId) delay(100)
                    true
                }
                if (ack == true) sosStatus = 2 else { sosStatus = 3; sosError = "Chưa có xác nhận. Kiểm tra điện thoại; nếu nguy kịch hãy gọi 115 bằng điện thoại gần nhất." }
            }.onFailure { sosStatus = 3; sosError = it.message ?: "Gửi không thành công. Kiểm tra điện thoại." }
        }
    }
    DisposableEffect(Unit) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            session = store.session()
            if (requestId != null && prefs.getString("sos_ack", null) == requestId) sosStatus = 2
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    LaunchedEffect(page) { if (page == "home" || page == "sos") runCatching { bridge.connectedDevices() }.onSuccess { peers = it } }
    BackHandler(page != "home") { page = "home" }
    val listState = rememberScalingLazyListState()
    // The CPR page has its own list, so the position indicator must follow that list while it is shown
    val cprListState = rememberScalingLazyListState()
    LaunchedEffect(page, session?.step) { listState.scrollToItem(0) }
    Scaffold(Modifier.background(Color.Black), timeText = { TimeText() }, positionIndicator = { PositionIndicator(if (page == "cpr") cprListState else listState) },
        vignette = { Vignette(vignettePosition = VignettePosition.TopAndBottom) }) {
        if (page == "cpr") WearCpr(cprListState) { page = "home" }
        else ScalingLazyColumn(Modifier.fillMaxSize().background(Color.Black), state = listState,
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 32.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            when (page) {
                "home" -> {
                    item { Text("Esmarch", fontSize = 20.sp, fontWeight = FontWeight.Black, letterSpacing = (-.01).em) }
                    item { Text("Bình tĩnh. Bạn có thể.", color = Muted, fontSize = 11.sp, textAlign = TextAlign.Center) }
                    item { SosButton(size = 116.dp, description = "SOS: mở luồng gọi 115 trên điện thoại") { page = "sos" } }
                    item { CallLabel() }
                    if (session != null) item { WatchChip("Tiếp tục hướng dẫn", "Bước ${session!!.step + 1} · ${FirstAid.find(session!!.scenarioId)?.title}", WearIcons.ArrowRight, primary = true) { page = "guide" } }
                    item { WatchChip("Chọn tình huống", "Hướng dẫn sơ cứu ngay · offline", WearIcons.BookOpen) { page = "scenarios" } }
                    item { WatchChip("Nhịp CPR", "110 lần/phút · rung", WearIcons.HeartPulse) { page = "cpr" } }
                    item { PeerStatus(connected = peers.isNotEmpty()) }
                    item { WatchChip("Thông tin", "Dành cho người lớn", WearIcons.Info) { page = "about" } }
                }
                "scenarios" -> {
                    item { Text("Bạn đang gặp tình huống gì?", fontSize = 15.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center) }
                    FirstAid.scenarios.forEach { scenario -> item { WatchChip(scenario.title, "${scenario.steps.size} bước · offline", WearIcons.BookOpen) { select(scenario) } } }
                    item { WatchChip("Về trang chính", icon = WearIcons.House) { page = "home" } }
                }
                "guide" -> {
                    val currentSession = session
                    val scenario = FirstAid.find(currentSession?.scenarioId)
                    if (scenario == null || currentSession == null) {
                        item { Text("Chưa có hướng dẫn đang mở.", textAlign = TextAlign.Center) }
                        item { WatchChip("Chọn tình huống", icon = WearIcons.BookOpen, primary = true) { page = "scenarios" } }
                    } else {
                        val index = currentSession.step.coerceIn(scenario.steps.indices)
                        val step = scenario.steps[index]
                        val last = index == scenario.steps.lastIndex
                        item { Text(scenario.title, color = Muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center) }
                        item { Text("%02d / %02d".format(index + 1, scenario.steps.size), color = BrandYellow, fontSize = 26.sp, fontWeight = FontWeight.Black) }
                        item { Text(step.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) }
                        item { Text(step.instruction, textAlign = TextAlign.Center, fontSize = 14.sp, lineHeight = 21.sp) }
                        item { WarningCard(scenario.warning) }
                        item { WatchChip(if (last) "Đóng hướng dẫn" else "Bước tiếp theo", icon = if (last) WearIcons.X else WearIcons.ArrowRight, primary = true) {
                            if (index < scenario.steps.lastIndex) save(Session(scenario.id, index + 1, System.currentTimeMillis()))
                            else {
                                store.clear(); session = null
                                scope.launch { runCatching { bridge.publish(currentSession.copy(updatedAt = System.currentTimeMillis(), active = false)) } }
                                page = "home"
                            }
                        } }
                        if (index > 0) item { WatchChip("Bước trước", icon = WearIcons.ArrowLeft) { save(Session(scenario.id, index - 1, System.currentTimeMillis())) } }
                        if (scenario.id == "cardiac") item { WatchChip("Nhịp CPR", icon = WearIcons.HeartPulse) { page = "cpr" } }
                        item { WatchChip("SOS qua điện thoại", "Gọi 115 ngay", WearIcons.Phone, accent = SosEnd) { page = "sos" } }
                        item { Text("Nguồn: St John Ambulance\nXem liên kết trên điện thoại", color = Muted, fontSize = 10.sp, textAlign = TextAlign.Center) }
                    }
                }
                "sos" -> {
                    item { Text("Bạn đang gặp nguy hiểm?", fontSize = 14.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center) }
                    item { SosButton(size = 132.dp, enabled = sosStatus != 1, description = if (sosStatus == 1) "Đang gửi SOS…" else "Gửi SOS tới điện thoại") { sendSos() } }
                    item { CallLabel() }
                    item { Text(when (sosStatus) {
                        1 -> "Đang chờ điện thoại xác nhận…"
                        2 -> "Điện thoại đã nhận. Hãy mở thông báo hoặc Esmarch trên điện thoại để gọi 115."
                        3 -> sosError
                        else -> "Nhấn SOS để điện thoại mở luồng gọi 115."
                    }, color = when (sosStatus) { 2 -> BrandYellow; 3 -> SosEnd; else -> Muted }, textAlign = TextAlign.Center, fontSize = 12.sp,
                        fontWeight = if (sosStatus == 2) FontWeight.SemiBold else FontWeight.Normal) }
                    item { Text("Chưa gọi tổng đài hoặc điều phối cấp cứu. Thông báo cần được cho phép trên điện thoại.", color = Muted, fontSize = 11.sp, textAlign = TextAlign.Center) }
                    item { WatchChip("Về trang chính", icon = WearIcons.House) { page = "home" } }
                }
                else -> {
                    item { Text("Esmarch · MVP", fontSize = 16.sp, fontWeight = FontWeight.Black) }
                    item { Text("Hướng dẫn tham khảo cho người lớn, không thay thế đào tạo sơ cứu. Ưu tiên hướng dẫn từ tổng đài 115.", textAlign = TextAlign.Center, fontSize = 13.sp) }
                    item { Text("Nhịp CPR là tín hiệu hướng dẫn, không đo nhịp tim. Rung cần phần cứng hỗ trợ. Đồng bộ cần cài hai ứng dụng có cùng chữ ký và ghép đôi Wear OS.", color = Muted, textAlign = TextAlign.Center, fontSize = 12.sp) }
                    item { WatchChip("Về trang chính", icon = WearIcons.House) { page = "home" } }
                }
            }
        }
    }
}

/** Pill chip like the web buttons: brand red for the primary action, white 10% otherwise; [accent] tints a secondary chip. */
@Composable private fun WatchChip(
    title: String, caption: String? = null, icon: ImageVector? = null, primary: Boolean = false,
    accent: Color? = null, enabled: Boolean = true, click: () -> Unit,
) {
    Chip(onClick = click, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        colors = ChipDefaults.chipColors(
            backgroundColor = if (primary) Brand else ChipFill,
            contentColor = if (primary) Color.White else accent ?: Color.White,
            secondaryContentColor = if (primary) Color.White.copy(alpha = .85f) else Muted,
            iconColor = if (primary) Color.White else accent ?: BrandYellow),
        label = { Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold) },
        secondaryLabel = if (caption != null) ({ Text(caption, fontSize = 10.sp) }) else null,
        icon = if (icon != null) ({ Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp)) }) else null)
}

/** The web SOS button: red gradient circle with a glow, white "SOS" and expanding wave rings. */
@Composable private fun SosButton(size: Dp, description: String, enabled: Boolean = true, onClick: () -> Unit) {
    val context = LocalContext.current
    // Respect "remove animations" (animator scale 0) like the web's prefers-reduced-motion.
    val animate = remember { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f }
    val phase: State<Float> = if (animate && enabled) {
        rememberInfiniteTransition(label = "sos").animateFloat(0f, 1f, infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "wave")
    } else remember { mutableFloatStateOf(-1f) }
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val ringBase = this.size.minDimension * .36f
            val p = phase.value
            if (p >= 0f) repeat(3) { i ->
                // Three rings offset by a third of the cycle, scale .8 -> 1.35 while fading out (sos-wave keyframes).
                val t = WaveEasing.transform((p + i / 3f) % 1f)
                drawCircle(SosWave.copy(alpha = .32f * (1f - t)), ringBase * (.8f + .55f * t))
            } else if (enabled) drawCircle(SosWave.copy(alpha = .16f), ringBase * 1.1f)
            drawCircle(Brush.radialGradient(listOf(SosStart.copy(alpha = .45f), Color.Transparent), radius = this.size.minDimension * .46f))
        }
        Box(Modifier.fillMaxSize(.62f).alpha(if (enabled) 1f else .6f).clip(CircleShape)
            .drawBehind {
                // CSS linear-gradient(160deg, #e5484d, #f07b7b): 160deg points down and slightly right.
                val half = Offset(this.size.width * .171f, this.size.height * .47f)
                val center = Offset(this.size.width / 2, this.size.height / 2)
                drawRect(Brush.linearGradient(listOf(SosStart, SosEnd), start = center - half, end = center + half))
            }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
            contentAlignment = Alignment.Center) {
            Text("SOS", color = Color.White, fontSize = (size.value * .2f).sp, fontWeight = FontWeight.Black, letterSpacing = .04.em)
        }
    }
}

private val WaveEasing = CubicBezierEasing(0f, 0f, .58f, 1f)

@Composable private fun CallLabel() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(WearIcons.Phone, contentDescription = null, tint = SosEnd, modifier = Modifier.size(14.dp))
        Text("Gọi 115 ngay", color = SosEnd, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable private fun PeerStatus(connected: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Icon(WearIcons.Smartphone, contentDescription = null, tint = if (connected) BrandYellow else Muted, modifier = Modifier.size(12.dp))
        Text(if (connected) "Đã thấy Esmarch điện thoại" else "Chưa kết nối app điện thoại", color = Muted, fontSize = 10.sp, textAlign = TextAlign.Center)
    }
}

@Composable private fun WarningCard(text: String) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brand.copy(alpha = .18f)).padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(WearIcons.TriangleAlert, contentDescription = null, tint = SosEnd, modifier = Modifier.padding(top = 2.dp).size(14.dp))
        Text(text, color = BrandSoft, fontSize = 12.sp, lineHeight = 18.sp)
    }
}

@Composable private fun WearCpr(listState: ScalingLazyListState, back: () -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val scope = rememberCoroutineScope()
    val metronome = remember { CprMetronome(context) }
    var running by remember { mutableStateOf(false) }
    var beat by remember { mutableLongStateOf(0) }
    DisposableEffect(running) {
        if (running) {
            metronome.start(scope, sound = false, haptics = true) { beat = it + 1 }
            (context as? ComponentActivity)?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else metronome.stop()
        onDispose { metronome.stop(); (context as? ComponentActivity)?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) { running = false; metronome.stop() } }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); metronome.stop() }
    }
    ScalingLazyColumn(Modifier.fillMaxSize().background(Color.Black), state = listState, contentPadding = PaddingValues(horizontal = 22.dp, vertical = 30.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text("NHỊP CPR", color = BrandYellow, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = .08.em) }
        item {
            Box(Modifier.size(120.dp), contentAlignment = Alignment.Center) {
                val on = running && beat % 2L == 0L
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(Brush.radialGradient(listOf(SosStart.copy(alpha = if (on) .4f else .2f), Color.Transparent)))
                    drawCircle(Brand.copy(alpha = if (on) 1f else .35f), size.minDimension * .45f, style = Stroke(3.dp.toPx()))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("110", fontSize = 40.sp, fontWeight = FontWeight.Black)
                    Text("lần/phút", color = Muted, fontSize = 11.sp)
                }
            }
        }
        item { WatchChip(if (running) "Tạm dừng" else "Bắt đầu rung", icon = if (running) WearIcons.Pause else WearIcons.Play, primary = !running) { running = !running } }
        item { Text("$beat nhịp hướng dẫn", color = Muted, fontSize = 11.sp) }
        item { Text("Chỉ dùng khi không phản ứng và không thở bình thường. Nhờ gọi 115. Nhịp dừng khi app chuyển nền.", color = Muted, fontSize = 11.sp, textAlign = TextAlign.Center) }
        item { WatchChip("Về trang chính", icon = WearIcons.House, click = back) }
    }
}
