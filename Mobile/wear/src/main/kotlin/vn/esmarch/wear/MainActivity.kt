package vn.esmarch.wear

import android.content.SharedPreferences
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.*
import kotlinx.coroutines.*
import vn.esmarch.core.*
import vn.esmarch.platform.*

private val Teal = Color(0xFF58D8CA)
private val Coral = Color(0xFFFF726B)
private val Muted = Color(0xFFADBBD3)
private val Ink = Color(0xFF070B18)
private val Panel = Color(0xFF152038)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colors = Colors(primary = Teal, secondary = Coral, background = Ink, surface = Panel, onPrimary = Ink)) { WatchApp() } }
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
    LaunchedEffect(page, session?.step) { listState.scrollToItem(0) }
    Scaffold(timeText = { TimeText() }, positionIndicator = { PositionIndicator(listState) },
        vignette = { Vignette(vignettePosition = VignettePosition.TopAndBottom) }) {
        if (page == "cpr") WearCpr { page = "home" }
        else ScalingLazyColumn(Modifier.fillMaxSize().background(Ink), state = listState,
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 32.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            when (page) {
                "home" -> {
                    item { Text("Esmarch", color = Teal, fontSize = 22.sp, fontWeight = FontWeight.Bold) }
                    item { Text("Bình tĩnh. Bạn có thể.", color = Muted, fontSize = 11.sp, textAlign = TextAlign.Center) }
                    item { WatchChip("SOS · Điện thoại", "Yêu cầu mở luồng gọi 115", Coral) { page = "sos" } }
                    if (session != null) item { WatchChip("Tiếp tục hướng dẫn", "Bước ${session!!.step + 1} · ${FirstAid.find(session!!.scenarioId)?.title}") { page = "guide" } }
                    item { WatchChip("Chọn tình huống", "4 hướng dẫn offline") { page = "scenarios" } }
                    item { WatchChip("Nhịp CPR", "110 lần/phút · rung") { page = "cpr" } }
                    item { Text(if (peers.isEmpty()) "Chưa kết nối app điện thoại" else "● Đã thấy Esmarch điện thoại", color = Muted, fontSize = 10.sp, textAlign = TextAlign.Center) }
                    item { WatchChip("Thông tin", "Dành cho người lớn") { page = "about" } }
                }
                "scenarios" -> {
                    item { Text("Bạn cần giúp gì?", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) }
                    FirstAid.scenarios.forEach { scenario -> item { WatchChip(scenario.title, "${scenario.steps.size} bước · offline") { select(scenario) } } }
                    item { WatchChip("Về trang chính") { page = "home" } }
                }
                "guide" -> {
                    val currentSession = session
                    val scenario = FirstAid.find(currentSession?.scenarioId)
                    if (scenario == null || currentSession == null) {
                        item { Text("Chưa có hướng dẫn đang mở.", textAlign = TextAlign.Center) }
                        item { WatchChip("Chọn tình huống") { page = "scenarios" } }
                    } else {
                        val index = currentSession.step.coerceIn(scenario.steps.indices)
                        val step = scenario.steps[index]
                        item { Text(scenario.title, color = Muted, fontSize = 11.sp, textAlign = TextAlign.Center) }
                        item { Text("%02d / %02d".format(index + 1, scenario.steps.size), color = Teal, fontSize = 27.sp, fontWeight = FontWeight.Light) }
                        item { Text(step.title, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) }
                        item { Text(step.instruction, textAlign = TextAlign.Center, fontSize = 14.sp, lineHeight = 21.sp) }
                        item { Text(scenario.warning, color = Coral, textAlign = TextAlign.Center, fontSize = 12.sp, lineHeight = 18.sp) }
                        item { WatchChip(if (index == scenario.steps.lastIndex) "Đóng hướng dẫn" else "Bước tiếp theo") {
                            if (index < scenario.steps.lastIndex) save(Session(scenario.id, index + 1, System.currentTimeMillis()))
                            else {
                                store.clear(); session = null
                                scope.launch { runCatching { bridge.publish(currentSession.copy(updatedAt = System.currentTimeMillis(), active = false)) } }
                                page = "home"
                            }
                        } }
                        if (index > 0) item { WatchChip("Bước trước") { save(Session(scenario.id, index - 1, System.currentTimeMillis())) } }
                        if (scenario.id == "cardiac") item { WatchChip("Nhịp CPR") { page = "cpr" } }
                        item { WatchChip("SOS qua điện thoại", color = Coral) { page = "sos" } }
                        item { Text("Nguồn: St John Ambulance\nXem liên kết trên điện thoại", color = Muted, fontSize = 10.sp, textAlign = TextAlign.Center) }
                    }
                }
                "sos" -> {
                    item { Text("SOS", color = Coral, fontSize = 34.sp, fontWeight = FontWeight.Light) }
                    item { Text("Yêu cầu điện thoại mở luồng gọi 115.", textAlign = TextAlign.Center) }
                    item { Text(when (sosStatus) {
                        1 -> "Đang chờ điện thoại xác nhận…"
                        2 -> "Điện thoại đã nhận. Hãy mở thông báo hoặc Esmarch trên điện thoại để gọi 115."
                        3 -> sosError
                        else -> "Chưa gửi yêu cầu."
                    }, color = if (sosStatus == 2) Teal else Muted, textAlign = TextAlign.Center, fontSize = 12.sp) }
                    item { WatchChip(if (sosStatus == 1) "Đang gửi…" else "Gửi tới điện thoại", color = Coral, enabled = sosStatus != 1) {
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
                    } }
                    item { Text("Chưa gọi tổng đài hoặc điều phối cấp cứu. Thông báo cần được cho phép trên điện thoại.", color = Muted, fontSize = 11.sp, textAlign = TextAlign.Center) }
                    item { WatchChip("Về trang chính") { page = "home" } }
                }
                else -> {
                    item { Text("Esmarch · MVP", color = Teal, fontWeight = FontWeight.Bold) }
                    item { Text("Hướng dẫn tham khảo cho người lớn, không thay thế đào tạo sơ cứu. Ưu tiên hướng dẫn từ tổng đài 115.", textAlign = TextAlign.Center, fontSize = 13.sp) }
                    item { Text("Nhịp CPR là tín hiệu hướng dẫn, không đo nhịp tim. Rung cần phần cứng hỗ trợ. Đồng bộ cần cài hai ứng dụng có cùng chữ ký và ghép đôi Wear OS.", color = Muted, textAlign = TextAlign.Center, fontSize = 12.sp) }
                    item { WatchChip("Về trang chính") { page = "home" } }
                }
            }
        }
    }
}

@Composable private fun WatchChip(title: String, caption: String? = null, color: Color = Teal, enabled: Boolean = true, click: () -> Unit) {
    Chip(onClick = click, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        colors = ChipDefaults.chipColors(backgroundColor = Panel, contentColor = color, secondaryContentColor = Muted),
        label = { Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) },
        secondaryLabel = if (caption != null) ({ Text(caption, fontSize = 10.sp) }) else null)
}

@Composable private fun WearCpr(back: () -> Unit) {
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
    ScalingLazyColumn(contentPadding = PaddingValues(horizontal = 22.dp, vertical = 30.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text("NHỊP CPR", color = Teal, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
        item {
            Box(Modifier.size(120.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) { drawCircle(Brush.radialGradient(listOf(Teal.copy(alpha = .2f), Color.Transparent))); drawCircle(Teal.copy(alpha = if (running && beat % 2L == 0L) 1f else .3f), size.minDimension * .45f, style = Stroke(2f)) }
                Column(horizontalAlignment = Alignment.CenterHorizontally) { Text("110", fontSize = 44.sp, fontWeight = FontWeight.Light); Text("lần/phút", color = Muted, fontSize = 11.sp) }
            }
        }
        item { WatchChip(if (running) "Tạm dừng" else "Bắt đầu rung") { running = !running } }
        item { Text("$beat nhịp hướng dẫn", color = Muted, fontSize = 11.sp) }
        item { Text("Chỉ dùng khi không phản ứng và không thở bình thường. Nhờ gọi 115. Nhịp dừng khi app chuyển nền.", color = Muted, fontSize = 11.sp, textAlign = TextAlign.Center) }
        item { WatchChip("Về trang chính", click = back) }
    }
}
