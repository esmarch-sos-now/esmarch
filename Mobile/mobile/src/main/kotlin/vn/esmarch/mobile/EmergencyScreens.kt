package vn.esmarch.mobile

import android.content.Intent
import android.net.Uri
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import vn.esmarch.core.*
import vn.esmarch.platform.*

@Composable fun OnboardingScreen(done: () -> Unit) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    val titles = listOf("Bình tĩnh sơ cứu.\nNgay lúc cần.", "Từng bước rõ ràng.\nBạn không một mình.", "Thêm một đôi tay.\nChỉ trong vài phút.")
    val captions = listOf("Hướng dẫn sơ cứu trong tầm tay, ngay cả khi không có mạng.",
        "Chọn tình huống, nghe hướng dẫn và giữ nhịp CPR trên điện thoại hoặc đồng hồ.",
        "Chia sẻ vị trí, mở cuộc gọi 115 và gửi yêu cầu tới máy chủ Esmarch của bạn.")
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(26.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Eyebrow("ESMARCH")
            TextButton(done) { Text("Bỏ qua") }
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val c = center
                drawCircle(Brush.radialGradient(listOf(Blue.copy(alpha = .7f), Color.Transparent), center = c, radius = size.minDimension * .6f), size.minDimension * .6f, c)
                repeat(3) { i -> drawCircle(Teal.copy(alpha = .1f + i * .03f), size.minDimension * (.25f + i * .1f), c, style = Stroke(1.5f)) }
                drawLine(Teal, Offset(c.x - 35, c.y), Offset(c.x + 35, c.y), 22f)
                drawLine(Teal, Offset(c.x, c.y - 35), Offset(c.x, c.y + 35), 22f)
                drawCircle(Coral, 9f, Offset(c.x + 70, c.y - 65))
            }
            Text("SẴN SÀNG KHI BẠN CẦN", color = Muted, fontSize = 9.sp, letterSpacing = 2.sp, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 32.dp))
        }
        Eyebrow("0${index + 1} / 03")
        Heading(titles[index])
        Text(captions[index], color = Muted)
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) { repeat(3) { dot -> Box(Modifier.size(if (dot == index) 23.dp else 7.dp, 4.dp).clip(CircleShape).background(if (dot == index) Teal else Muted.copy(alpha = .3f))) } }
        ActionButton(if (index == 2) "Bắt đầu" else "Tiếp tục", color = Blue) { if (index < 2) index++ else done() }
        TextButton(done, Modifier.fillMaxWidth()) { Text("Cần trợ giúp ngay? Mở màn hình khẩn cấp", color = Coral, fontSize = 12.sp) }
    }
}

@Composable fun HomeScreen(calm: Boolean, session: Session?, call: () -> Unit, navigate: (String) -> Unit, select: (Scenario) -> Unit) {
    val context = LocalContext.current
    LazyColumn(contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        item { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { LabelPill("● Hướng dẫn offline"); LabelPill("Dành cho người lớn", Muted) } }
        item {
            Box(Modifier.fillMaxWidth().height(if (calm) 215.dp else 255.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val r = size.minDimension * .44f
                    drawCircle(Brush.radialGradient(listOf(Coral.copy(alpha = .6f), Coral.copy(alpha = .16f), Color.Transparent), center, r), r)
                    repeat(3) { i -> drawCircle(Coral.copy(alpha = .18f - i * .04f), r * (.43f + i * .18f), style = Stroke(1f)) }
                }
                Column(Modifier.size(150.dp).clip(CircleShape).clickable(role = Role.Button, onClickLabel = "Mở cuộc gọi 115", onClick = call), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Icon(Icons.Default.Phone, null, tint = Color.White, modifier = Modifier.size(23.dp))
                    Text("115", fontSize = 54.sp, fontWeight = FontWeight.Light, lineHeight = 62.sp)
                    Text("GỌI CẤP CỨU", fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.7.sp)
                }
                Text("Chạm để mở trình gọi điện", color = Muted, fontSize = 11.sp, modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
        item {
            ECard(Modifier.fillMaxWidth(), { navigate("voice") }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(VoiceIcon, null, tint = Teal, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) { Text("Chạm và nói tình huống", fontWeight = FontWeight.SemiBold); Text("Trợ lý hướng dẫn bạn bắt đầu", color = Muted, fontSize = 12.sp) }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = Muted)
                }
            }
        }
        item { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Eyebrow("Bạn đang gặp tình huống gì?", Muted); TextButton({ navigate("scenarios") }) { Text("Xem tất cả", fontSize = 11.sp) } } }
        items(FirstAid.scenarios.chunked(2)) { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { row.forEach { scenario ->
                ECard(Modifier.weight(1f), { select(scenario) }) {
                    Text(scenario.symbol, color = if (scenario.id == "cardiac") Coral else Teal, fontSize = 26.sp)
                    Text(scenario.title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                    Text(scenario.subtitle, color = Muted, fontSize = 10.sp)
                }
            } }
        }
        if (session != null) item {
            ECard(Modifier.fillMaxWidth(), { navigate("guide") }) {
                Eyebrow("Tiếp tục hướng dẫn")
                Text("${FirstAid.find(session.scenarioId)?.title} · Bước ${session.step + 1}")
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton({ navigate("cpr") }, Modifier.weight(1f).heightIn(min = 50.dp)) { Text("Nhịp CPR", color = Teal) }
                OutlinedButton({ if (!EmergencyActions.hospitals(context)) EmergencyActions.launch(context, Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/search/bệnh+viện+cấp+cứu+gần+đây/"))) }, Modifier.weight(1f).heightIn(min = 50.dp)) { Text("Bệnh viện", color = Teal) }
            }
        }
        item { Text("Bản MVP · Hướng dẫn tham khảo, ưu tiên làm theo tổng đài 115. Chưa kết nối điều phối cấp cứu.", color = Muted, fontSize = 11.sp, lineHeight = 17.sp) }
    }
}

@Composable fun ScenariosScreen(select: (Scenario) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Heading("Chọn nhanh\ntình huống.", "Dành cho người lớn · Có sẵn khi offline") }
        items(FirstAid.scenarios) { scenario -> ScenarioRow(scenario) { select(scenario) } }
        item { Text("Nếu nguy hiểm đến tính mạng, hãy gọi 115 ngay. Không cần hoàn thành các bước kiểm tra trong ứng dụng để gọi.", color = Muted) }
    }
}
@Composable fun ScenarioRow(scenario: Scenario, click: () -> Unit) {
    ECard(Modifier.fillMaxWidth(), click) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(Teal.copy(alpha = .1f)), contentAlignment = Alignment.Center) { Text(scenario.symbol, color = Teal, fontSize = 24.sp) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) { Text(scenario.title, fontWeight = FontWeight.SemiBold); Text("${scenario.steps.size} bước · ${scenario.subtitle}", color = Muted, fontSize = 11.sp) }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = Muted)
        }
    }
}

@Composable fun VoiceScreen(text: String, change: (String) -> Unit, listen: () -> Unit, result: () -> Unit, manual: () -> Unit) {
    LazyColumn(contentPadding = PaddingValues(24.dp), verticalArrangement = Arrangement.spacedBy(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        item { Eyebrow("Một lời nói. Một bước bắt đầu.") }
        item { Spacer(Modifier.height(8.dp)); Heading("Chuyện gì\nđang xảy ra?") }
        item {
            Canvas(Modifier.fillMaxWidth().height(125.dp)) {
                repeat(43) { i ->
                    val x = size.width * i / 42f
                    val height = (12 + 58 * kotlin.math.abs(kotlin.math.sin(i * 1.8))).toFloat()
                    drawLine(Blue.copy(alpha = .3f + .6f * (1 - kotlin.math.abs(i - 21) / 22f)), Offset(x, center.y - height / 2), Offset(x, center.y + height / 2), 4f)
                }
            }
        }
        item { ActionButton("Nói tình huống", color = Blue, icon = VoiceIcon, onClick = listen) }
        item { Text("Ví dụ: “Có người bất tỉnh và không thở”. Nhận dạng giọng nói tùy thuộc dịch vụ trên thiết bị và có thể cần mạng.", color = Muted, style = MaterialTheme.typography.bodyMedium) }
        item { OutlinedTextField(value = text, onValueChange = { change(it.take(500)) }, label = { Text("Hoặc nhập mô tả") }, modifier = Modifier.fillMaxWidth(), minLines = 3, shape = RoundedCornerShape(18.dp)) }
        item { ActionButton("Xem tình huống phù hợp", enabled = text.isNotBlank(), onClick = result) }
        item { TextButton(manual) { Text("Chọn tình huống thủ công") } }
    }
}

@Composable fun ResultScreen(text: String, select: (Scenario) -> Unit, manual: () -> Unit) {
    val matches = remember(text) { FirstAid.classify(text) }
    LazyColumn(contentPadding = PaddingValues(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        item { Eyebrow("Dựa trên từ khóa trong mô tả"); Spacer(Modifier.height(12.dp)); Heading(if (matches.isEmpty()) "Cần thêm\nthông tin." else "Bạn hãy xác nhận\ntình huống.") }
        item { ECard(Modifier.fillMaxWidth()) { Text("“$text”", color = Muted) } }
        if (matches.isEmpty()) item { Text("Chưa tìm thấy tình huống phù hợp. Hãy chọn thủ công; ứng dụng không tự suy đoán khi thiếu thông tin.") }
        items(matches) { scenario -> ScenarioRow(scenario) { select(scenario) } }
        item { Text("Đây là gợi ý từ khóa, không phải chẩn đoán y khoa. Gọi 115 nếu có dấu hiệu nguy kịch.", color = Muted) }
        item { ActionButton("Chọn tình huống khác", color = Blue, onClick = manual) }
    }
}

@Composable fun GuideScreen(scenario: Scenario, stepIndex: Int, voiceReady: Boolean, speak: () -> Unit, next: (Int) -> Unit,
                           cpr: () -> Unit, call: () -> Unit, finish: () -> Unit) {
    val context = LocalContext.current
    val index = stepIndex.coerceIn(scenario.steps.indices)
    val step = scenario.steps[index]
    val listState = rememberLazyListState()
    LaunchedEffect(index, scenario.id) { listState.scrollToItem(0) }
    LazyColumn(state = listState, contentPadding = PaddingValues(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        item { LabelPill(scenario.title); Spacer(Modifier.height(14.dp)); LinearProgressIndicator(progress = { (index + 1f) / scenario.steps.size }, modifier = Modifier.fillMaxWidth(), color = Teal, trackColor = Panel) }
        item {
            Row(verticalAlignment = Alignment.Bottom) { Text("%02d".format(index + 1), fontSize = 82.sp, fontWeight = FontWeight.ExtraLight, color = Teal, lineHeight = 90.sp); Text(" / %02d".format(scenario.steps.size), color = Muted, modifier = Modifier.padding(bottom = 16.dp)) }
            Heading(step.title)
        }
        item { Text(step.instruction, style = MaterialTheme.typography.bodyLarge) }
        item { ECard(Modifier.fillMaxWidth()) { Eyebrow("Lưu ý", Coral); Text(scenario.warning, style = MaterialTheme.typography.bodyMedium) } }
        if (scenario.id == "cardiac") item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("5–6 cm" to "ĐỘ SÂU", "100–120" to "LẦN / PHÚT", "30 : 2" to "NẾU ĐÃ TẬP").forEach { metric ->
                ECard(Modifier.weight(1f)) { Text(metric.first, color = Teal, fontSize = 16.sp); Text(metric.second, color = Muted, fontSize = 8.sp) }
            } }
        }
        item { OutlinedButton(speak, Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Icon(Icons.Default.PlayArrow, null); Text(if (voiceReady) " Nghe hướng dẫn bước này" else " Giọng đọc tiếng Việt", color = Teal) } }
        if (scenario.id == "cardiac") item { ActionButton("Mở nhịp CPR", color = Blue, onClick = cpr) }
        item { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton({ next(index - 1) }, Modifier.weight(.8f).heightIn(min = 54.dp), enabled = index > 0) { Text("Bước trước") }
            ActionButton(if (index == scenario.steps.lastIndex) "Đóng hướng dẫn" else "Bước tiếp theo", modifier = Modifier.weight(1.2f), onClick = { if (index == scenario.steps.lastIndex) finish() else next(index + 1) })
        } }
        item { ActionButton("Gọi 115", color = Coral, icon = Icons.Default.Phone, onClick = call) }
        item { TextButton({ EmergencyActions.launch(context, Intent(Intent.ACTION_VIEW, Uri.parse(scenario.source))) }) { Text("Nguồn: St John Ambulance ↗", color = Muted, fontSize = 11.sp) } }
    }
}

@Composable fun CprScreen(calm: Boolean, call: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val metronome = remember { CprMetronome(context) }
    var running by remember { mutableStateOf(false) }
    var sound by rememberSaveable { mutableStateOf(true) }
    var haptics by rememberSaveable { mutableStateOf(true) }
    var beat by remember { mutableLongStateOf(0) }
    val pulse by animateFloatAsState(if (running && beat % 2L == 0L && !calm) 1f else .82f, label = "cprPulse")
    DisposableEffect(running) {
        if (running) {
            metronome.start(scope, sound, haptics) { beat = it + 1 }
            (context as? ComponentActivity)?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else metronome.stop()
        onDispose { metronome.stop(); (context as? ComponentActivity)?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) { running = false; metronome.stop() } }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); metronome.stop() }
    }
    LazyColumn(contentPadding = PaddingValues(24.dp), verticalArrangement = Arrangement.spacedBy(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        item { Eyebrow("Giữ nhịp. Tiếp tục giúp đỡ.") }
        item { Text("Chỉ dùng CPR khi không phản ứng và không thở bình thường. Gọi 115, bật loa ngoài.", color = Muted, textAlign = TextAlign.Center) }
        item {
            Box(Modifier.size(250.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(Brush.radialGradient(listOf(Teal.copy(alpha = .18f), Color.Transparent)), size.minDimension / 2)
                    drawCircle(Teal.copy(alpha = if (running) .8f else .3f), size.minDimension * .37f * pulse, style = Stroke(2.5f))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) { Text("110", fontSize = 72.sp, fontWeight = FontWeight.ExtraLight); Eyebrow("Lần / phút", Muted) }
            }
        }
        item { Text("$beat", fontSize = 34.sp, fontWeight = FontWeight.Light); Text("nhịp hướng dẫn trong lượt", color = Muted, fontSize = 12.sp) }
        item { ActionButton(if (running) "Tạm dừng" else "Bắt đầu nhịp CPR", icon = if (running) null else Icons.Default.PlayArrow) { running = !running } }
        item { ECard(Modifier.fillMaxWidth()) {
            SettingToggle("Âm thanh", "Nhịp ngắn theo âm lượng media", sound, !running) { sound = it }
            SettingToggle("Rung theo nhịp", "Phụ thuộc phần cứng thiết bị", haptics, !running) { haptics = it }
        } }
        item { Text("110 là nhịp hướng dẫn, không phải số đo nhịp tim hay số lần ép thực tế. Nhịp dừng khi ứng dụng chuyển nền; chạm Bắt đầu để chạy lại.", color = Muted, fontSize = 12.sp) }
        item { ActionButton("Mở cuộc gọi 115", color = Coral, icon = Icons.Default.Phone, onClick = call) }
    }
}
