package vn.esmarch.mobile

import android.location.Location
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import vn.esmarch.core.*
import vn.esmarch.platform.*

@Composable fun LearnScreen(best: Int, select: (Scenario) -> Unit, quiz: () -> Unit) {
    LazyColumn(contentPadding = PaddingValues(24.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        item { Eyebrow("Một chút mỗi ngày"); Spacer(Modifier.height(12.dp)); Heading("Học để sẵn sàng.\nGiúp khi cần.") }
        item { ECard(Modifier.fillMaxWidth(), quiz) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Eyebrow("Kiểm tra kiến thức"); LabelPill("${best}/${quizQuestions.size}") }
            Text("3 câu hỏi. Một bước tự tin hơn.", style = MaterialTheme.typography.titleLarge)
            Text("Kết quả tốt nhất được lưu trên thiết bị của bạn.", color = Muted)
            ActionButton("Bắt đầu luyện tập", icon = Icons.Default.PlayArrow, onClick = quiz)
        } }
        item { Eyebrow("Thư viện sơ cứu", Muted) }
        items(FirstAid.scenarios) { scenario -> ScenarioRow(scenario) { select(scenario) } }
        item { ECard(Modifier.fillMaxWidth()) {
            Eyebrow("Tập luyện cùng người hướng dẫn", Blue)
            Text("Các bài đọc và quiz hỗ trợ ôn tập. Hãy tham gia khóa sơ cứu thực hành để luyện đúng kỹ thuật.", color = Muted)
        } }
    }
}

@Composable fun QuizScreen(save: (Int) -> Unit) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    var selected by rememberSaveable { mutableIntStateOf(-1) }
    var score by rememberSaveable { mutableIntStateOf(0) }
    var finished by rememberSaveable { mutableStateOf(false) }
    val question = quizQuestions[index]
    val listState = rememberLazyListState()
    LaunchedEffect(index, finished) { listState.scrollToItem(0) }
    LazyColumn(state = listState, contentPadding = PaddingValues(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        if (finished) {
            item { Eyebrow("Đã hoàn thành lượt luyện tập"); Spacer(Modifier.height(20.dp)); Text("$score / ${quizQuestions.size}", fontSize = 72.sp, color = Teal, fontWeight = FontWeight.Light); Heading("Thêm một bước\nsẵn sàng.") }
            item { Text("Đây là kết quả ôn tập, không phải chứng chỉ năng lực sơ cứu.", color = Muted) }
            item { ActionButton("Luyện tập lại") { index = 0; selected = -1; score = 0; finished = false } }
        } else {
            item { Eyebrow("Câu ${index + 1} / ${quizQuestions.size}"); Spacer(Modifier.height(18.dp)); LinearProgressIndicator(progress = { (index + 1f) / quizQuestions.size }, modifier = Modifier.fillMaxWidth()); Spacer(Modifier.height(24.dp)); Heading(question.question) }
            items(question.options.indices.toList()) { option ->
                OutlinedButton(onClick = { if (selected == -1) selected = option }, modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = if (selected != -1 && option == question.correct) Teal else if (selected == option) Coral else MaterialTheme.colorScheme.onSurface)) {
                    Text("${'A' + option}.  ${question.options[option]}", Modifier.fillMaxWidth())
                }
            }
            if (selected != -1) {
                item { ECard(Modifier.fillMaxWidth()) { Eyebrow(if (selected == question.correct) "Chính xác" else "Cùng ghi nhớ nhé", if (selected == question.correct) Teal else Coral); Text(question.explanation) } }
                item { ActionButton(if (index == quizQuestions.lastIndex) "Xem kết quả" else "Câu tiếp theo") {
                    if (selected == question.correct) score++
                    if (index == quizQuestions.lastIndex) { save(score); finished = true } else { index++; selected = -1 }
                } }
            }
        }
    }
}

@Composable fun CommunityScreen(location: Location?, locating: Boolean, sending: Boolean, receipt: String?, configured: Boolean,
                                scenarioId: String, selectScenario: (String) -> Unit, locate: () -> Unit, share: () -> Unit,
                                send: () -> Unit, settings: () -> Unit, call: () -> Unit) {
    var consent by rememberSaveable { mutableStateOf(false) }
    LazyColumn(contentPadding = PaddingValues(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        item { Eyebrow("Kết nối để giúp đỡ"); Spacer(Modifier.height(12.dp)); Heading("Thêm một đôi tay.\nBắt đầu từ bạn.", "Chia sẻ yêu cầu qua ứng dụng bạn tin dùng.") }
        item { ECard(Modifier.fillMaxWidth()) {
            Icon(Icons.Default.LocationOn, null, tint = Teal, modifier = Modifier.size(30.dp))
            Text(if (location == null) "Chưa có vị trí hiện tại" else "Đã lấy vị trí thiết bị", fontWeight = FontWeight.SemiBold)
            if (location != null) Text("%.5f, %.5f · sai số khoảng %.0f m".format(location.latitude, location.longitude, location.accuracy), color = Muted, fontSize = 12.sp)
            Text("Vị trí chỉ được lấy khi bạn chạm nút; không theo dõi ngầm.", color = Muted, fontSize = 12.sp)
            ActionButton(if (locating) "Đang lấy vị trí…" else "Lấy / cập nhật vị trí", enabled = !locating && !sending, icon = Icons.Default.LocationOn, onClick = locate)
        } }
        item { ActionButton("Chia sẻ yêu cầu hỗ trợ", color = Blue, icon = Icons.Default.Share, onClick = share) }
        item { Eyebrow("Gửi tới máy chủ Esmarch", Muted) }
        item { ECard(Modifier.fillMaxWidth()) {
            Text("Chọn tình huống", fontWeight = FontWeight.SemiBold)
            FirstAid.scenarios.forEach { scenario ->
                Row(verticalAlignment = Alignment.CenterVertically) { RadioButton(scenarioId == scenario.id, { selectScenario(scenario.id) }, enabled = !sending); Text(scenario.title, style = MaterialTheme.typography.bodyMedium) }
            }
            Text(if (configured) "Máy chủ được cấu hình trong Cài đặt. Backend hiện lưu yêu cầu; chưa có mạng lưới điều phối hoặc người nhận hỗ trợ." else "Chưa cấu hình máy chủ. Bạn vẫn dùng được gọi 115 và chia sẻ qua ứng dụng khác.", color = Muted, fontSize = 12.sp)
            if (!configured) TextButton(settings) { Text("Cấu hình máy chủ") }
            Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(consent, { consent = it }, enabled = !sending); Text("Tôi đồng ý gửi vị trí và tình huống tới máy chủ đã cấu hình.", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall) }
            ActionButton(if (sending) "Đang chờ máy chủ xác nhận…" else "Gửi yêu cầu tới máy chủ", color = Coral, enabled = configured && location != null && consent && !sending, onClick = send)
        } }
        if (receipt != null) item { ECard(Modifier.fillMaxWidth()) { Eyebrow("Máy chủ đã xác nhận lưu"); Text("Mã yêu cầu: $receipt"); Text("Chưa xác nhận có người tiếp nhận hoặc xe cấp cứu. Nếu khẩn cấp hãy gọi 115.", color = Muted) } }
        item { ActionButton("Mở cuộc gọi 115", color = Coral, icon = Icons.Default.Phone, onClick = call) }
    }
}

@Composable fun DevicesScreen(bridge: WearBridge, resume: () -> Unit, session: Session?) {
    val scope = rememberCoroutineScope()
    var devices by remember { mutableStateOf<List<String>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    fun refresh() { scope.launch {
        loading = true; error = null
        runCatching { bridge.connectedDevices() }.onSuccess { devices = it }.onFailure { error = "Không đọc được kết nối Wear OS. Kiểm tra Google Play services và ghép đôi thiết bị." }
        loading = false
    } }
    LaunchedEffect(Unit) { refresh() }
    LazyColumn(contentPadding = PaddingValues(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        item { Eyebrow("Esmarch trên cổ tay"); Spacer(Modifier.height(12.dp)); Heading("Nhỏ gọn hơn.\nLuôn trong tầm tay.") }
        item { ECard(Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Settings, null, tint = Teal, modifier = Modifier.size(38.dp))
            Text(if (devices.isEmpty()) "Chưa thấy ứng dụng đồng hồ" else "Đã kết nối ứng dụng Wear OS", fontWeight = FontWeight.SemiBold)
            devices.forEach { Text(it, color = Teal) }
            if (error != null) Text(error!!, color = Coral)
            Text("Cài Esmarch trên cả điện thoại và đồng hồ, ghép đôi bằng ứng dụng Wear OS của thiết bị. Hai bản phải dùng cùng chữ ký ứng dụng.", color = Muted)
            ActionButton(if (loading) "Đang kiểm tra…" else "Kiểm tra kết nối", enabled = !loading, onClick = ::refresh)
        } }
        item { ECard(Modifier.fillMaxWidth()) {
            Eyebrow("Hướng dẫn dùng chung")
            Text("Chọn tình huống trên điện thoại hoặc đồng hồ. Bước đang xem được lưu và chia sẻ qua Wear OS Data Layer khi kết nối.")
            Text("Đồng hồ có thư viện offline và nhịp rung CPR 110 lần/phút. Ứng dụng không đo nhịp tim.", color = Muted)
            if (session != null) ActionButton("Tiếp tục bước ${session.step + 1}", onClick = resume)
        } }
        item { ECard(Modifier.fillMaxWidth()) {
            Eyebrow("SOS từ đồng hồ", Coral)
            Text("Đồng hồ yêu cầu điện thoại mở luồng gọi 115. Khi nhận, điện thoại hiển thị thông báo hoặc hộp thoại trong Esmarch; bạn chạm để mở trình gọi điện.", color = Muted)
            Text("“Điện thoại đã nhận” chỉ xác nhận ứng dụng nhận yêu cầu, không có nghĩa đã liên hệ tổng đài.", color = Muted)
        } }
    }
}

@Composable fun SettingToggle(title: String, caption: String, checked: Boolean, enabled: Boolean = true, change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text(title, fontWeight = FontWeight.Medium); Text(caption, color = Muted, fontSize = 11.sp, lineHeight = 17.sp) }
        Switch(checked, change, enabled = enabled)
    }
}

@Composable fun SettingsScreen(large: Boolean, calm: Boolean, endpoint: String, changeLarge: (Boolean) -> Unit,
                               changeCalm: (Boolean) -> Unit, changeEndpoint: (String) -> Unit, save: () -> Unit,
                               notification: () -> Unit, tts: () -> Unit) {
    LazyColumn(contentPadding = PaddingValues(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        item { Heading("Theo cách\nbạn thấy dễ nhất.") }
        item { ECard(Modifier.fillMaxWidth()) {
            SettingToggle("Chữ lớn", "Tăng cỡ chữ nội dung và hướng dẫn", large, change = changeLarge)
            SettingToggle("Chế độ êm", "Giảm chuyển động ở màn hình nhịp CPR", calm, change = changeCalm)
        } }
        item { ECard(Modifier.fillMaxWidth()) {
            Eyebrow("Quyền theo nhu cầu")
            Text("Vị trí được hỏi khi bạn lấy vị trí trong SOS Bump. Nhận dạng lời nói do dịch vụ Android cung cấp.", color = Muted)
            OutlinedButton(notification, Modifier.fillMaxWidth()) { Text("Cho phép thông báo từ đồng hồ") }
            OutlinedButton(tts, Modifier.fillMaxWidth()) { Text("Cài giọng đọc tiếng Việt") }
        } }
        item { ECard(Modifier.fillMaxWidth()) {
            Eyebrow("Máy chủ của bạn")
            OutlinedTextField(endpoint, { changeEndpoint(it.take(250)) }, label = { Text("Backend HTTPS URL") }, placeholder = { Text("https://api.example.com") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Text("Dùng backend Java sẵn có: POST /api/alerts. Để trống nếu chỉ dùng offline. Chỉ nhập máy chủ bạn tin cậy vì yêu cầu có chứa vị trí.", color = Muted, fontSize = 12.sp)
            ActionButton("Lưu cấu hình", onClick = save)
        } }
        item { ECard(Modifier.fillMaxWidth()) {
            Eyebrow("Esmarch · 0.1.0")
            Text("MVP sơ cứu dành cho người lớn. Nội dung tham khảo St John Ambulance, cần chuyên gia thẩm định theo quy trình Việt Nam trước khi phát hành thực tế.", color = Muted, fontSize = 12.sp)
            Text("Không có theo dõi nền, tự động gọi cấp cứu hoặc điều phối tình nguyện viên trong phiên bản này.", color = Muted, fontSize = 12.sp)
        } }
    }
}
