package vn.esmarch.mobile

import android.Manifest
import android.content.Intent
import android.content.SharedPreferences
import android.location.Location
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.launch
import vn.esmarch.core.*
import vn.esmarch.platform.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            // Dark scrim only where the system cannot draw dark navigation icons (API 26)
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.argb(0x80, 0x1B, 0x1B, 0x1B))
        )
        setContent { EsmarchApp() }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable fun EsmarchApp() {
    val context = LocalContext.current
    val store = remember { SessionStore(context) }
    val prefs = store.preferences
    val scope = rememberCoroutineScope()
    val snack = remember { SnackbarHostState() }
    fun notice(text: String) { scope.launch { snack.showSnackbar(text) } }
    var large by rememberSaveable { mutableStateOf(prefs.getBoolean("large_text", false)) }
    var calm by rememberSaveable { mutableStateOf(prefs.getBoolean("calm", false)) }
    // Back stack of Routes; bottom-bar taps reset it to the tapped page
    val stack = rememberSaveable(saver = listSaver({ it.toList() }, { it.toMutableStateList() })) {
        mutableStateListOf(if (prefs.getBoolean("onboarded", false)) Routes.SOS else Routes.ONBOARDING)
    }
    val page = stack.last()
    fun navigate(route: String) { val target = normalizeRoute(route); if (stack.last() != target) stack.add(target) }
    fun resetTo(route: String) { stack.clear(); stack.add(normalizeRoute(route)) }
    fun back() { if (stack.size > 1) stack.removeAt(stack.lastIndex) else resetTo(Routes.SOS) }
    // Account state shown by the bottom bar; set by the sign-in and supporter flows
    var signedIn by remember { mutableStateOf(prefs.getBoolean("signed_in", false)) }
    var verifiedSupporter by remember { mutableStateOf(prefs.getBoolean("supporter_verified", false)) }
    var session by remember { mutableStateOf(store.session()) }
    var pendingSos by remember { mutableStateOf<String?>(null) }
    var selectedId by rememberSaveable { mutableStateOf("cardiac") }
    var transcript by rememberSaveable { mutableStateOf("") }
    var endpoint by rememberSaveable { mutableStateOf(prefs.getString("backend", "") ?: "") }
    var location by remember { mutableStateOf<Location?>(null) }
    var locationLoading by remember { mutableStateOf(false) }
    var sending by remember { mutableStateOf(false) }
    var alertReceipt by remember { mutableStateOf<String?>(null) }
    var voiceReady by remember { mutableStateOf(false) }
    val speaker = remember { GuidanceSpeaker(context) { voiceReady = it } }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val bridge = remember { WearBridge(context) }
    val current = FirstAid.find(session?.scenarioId) ?: FirstAid.find(selectedId)!!
    fun call() { if (!EmergencyActions.openDialer(context)) notice("Không có ứng dụng gọi điện. Hãy dùng điện thoại khác gọi 115.") }
    fun startScenario(scenario: Scenario) {
        selectedId = scenario.id
        val next = Session(scenario.id, 0, System.currentTimeMillis())
        store.save(next); session = next
        scope.launch { runCatching { bridge.publish(next) } }
        navigate(Routes.GUIDE_STEPS)
    }
    fun updateStep(step: Int) {
        val next = Session(current.id, step, System.currentTimeMillis())
        store.save(next); session = next
        scope.launch { runCatching { bridge.publish(next) } }
    }
    fun loadLocation() {
        scope.launch {
            locationLoading = true
            location = EmergencyActions.currentLocation(context)
            locationLoading = false
            if (location == null) notice("Chưa lấy được vị trí hiện tại. Bật định vị và thử lại; bạn vẫn có thể gọi 115.")
        }
    }
    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.any { it }) loadLocation() else notice("Chưa có quyền vị trí. Bạn có thể mô tả địa chỉ khi gọi 115.")
    }
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        notice(if (allowed) "Đã bật thông báo yêu cầu từ đồng hồ." else "Thông báo chưa được cấp quyền. Mở Esmarch để xem yêu cầu từ đồng hồ.")
    }
    val speech = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val text = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!text.isNullOrBlank()) { transcript = text; navigate(Routes.ASSISTANT_RESULT) }
        else notice("Chưa nhận được lời nói. Bạn có thể nhập mô tả hoặc chọn tình huống.")
    }
    DisposableEffect(Unit) {
        fun refresh() {
            session = store.session()
            signedIn = prefs.getBoolean("signed_in", false)
            verifiedSupporter = prefs.getBoolean("supporter_verified", false)
            val age = System.currentTimeMillis() - prefs.getLong("pending_sos_at", 0)
            pendingSos = prefs.getString("pending_sos", null)?.takeIf { age in 0..300_000 }
        }
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> refresh() }
        prefs.registerOnSharedPreferenceChangeListener(listener); refresh()
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener); speaker.close() }
    }
    LaunchedEffect(page) { speaker.stop() }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) speaker.stop() }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    BackHandler(stack.size > 1 || page != Routes.SOS) { back() }
    val chrome = page != Routes.ONBOARDING
    val imeVisible = WindowInsets.isImeVisible
    fun listen() {
        runCatching { speech.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Mô tả tình huống cần sơ cứu")
        }) }.onFailure { notice("Thiết bị chưa có nhận dạng giọng nói. Hãy nhập mô tả bên dưới.") }
    }
    fun requestLocation() {
        locationPermission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }
    fun endGuide() {
        val end = Session(current.id, session?.step ?: 0, System.currentTimeMillis(), false)
        store.clear(); session = null; speaker.stop()
        scope.launch { runCatching { bridge.publish(end) } }
        resetTo(Routes.SOS)
    }
    fun sendAlert() {
        val currentLocation = location
        if (currentLocation == null || android.os.SystemClock.elapsedRealtimeNanos() - currentLocation.elapsedRealtimeNanos > 120_000_000_000L) {
            location = null; notice("Vị trí chưa có hoặc đã quá 2 phút. Hãy lấy lại vị trí trước khi gửi.")
        } else scope.launch {
            sending = true; alertReceipt = null
            runCatching { EmergencyActions.sendAlert(endpoint, selectedId, currentLocation) }
                .onSuccess { alertReceipt = it }
                .onFailure { notice(it.message ?: "Chưa xác minh được kết quả gửi. Kiểm tra máy chủ trước khi thử lại.") }
            sending = false
        }
    }
    @Composable fun SettingsPage() = SettingsScreen(large, calm, endpoint, { value -> large = value; prefs.edit().putBoolean("large_text", value).apply() },
        { value -> calm = value; prefs.edit().putBoolean("calm", value).apply() }, { endpoint = it }, {
            if (endpoint.isBlank() || EmergencyActions.validEndpoint(endpoint)) {
                prefs.edit().putString("backend", endpoint.trim()).apply(); notice("Đã lưu cấu hình máy chủ.")
            } else notice("Dùng địa chỉ HTTPS hợp lệ, ví dụ https://api.example.com")
        }, {
            if (android.os.Build.VERSION.SDK_INT >= 33) notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
            else notice("Thiết bị này không cần cấp quyền thông báo riêng.")
        }, { EmergencyActions.launch(context, Intent("com.android.settings.TTS_SETTINGS")) })

    EsmarchTheme(large) {
        Box(Modifier.fillMaxSize().background(Paper)) {
            Column(Modifier.fillMaxSize()) {
                if (chrome) AppHeader(onLogoClick = { resetTo(Routes.SOS) })
                if (page in subRoutes) BackBar(subPageTitle(page, current), ::back)
                // The floating bottom bar covers the last BottomNavReserve of the screen; keep content above it
                val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                val bottom = when {
                    imeVisible -> Modifier.imePadding()
                    chrome -> Modifier.padding(bottom = BottomNavReserve + navBottom)
                    else -> Modifier
                }
                Box(Modifier.weight(1f).fillMaxWidth().then(bottom)) {
                    when (page) {
                        Routes.ONBOARDING -> OnboardingScreen {
                            prefs.edit().putBoolean("onboarded", true).apply()
                            resetTo(Routes.SOS)
                        }
                        Routes.SOS -> HomeScreen(calm, session, ::call, ::navigate, ::startScenario)
                        Routes.FACILITIES -> AppPlaceholderScreen("Cơ sở y tế gần nhất",
                            "Danh sách bệnh viện, cơ sở y tế gần vị trí hiện tại kèm số điện thoại để gọi khi không liên lạc được 115, cùng nút chỉ đường.", onCall = ::call)
                        Routes.GUIDE -> ScenariosScreen(::startScenario)
                        Routes.GUIDE_STEPS -> GuideScreen(current, session?.step ?: 0, voiceReady,
                            { if (!speaker.speak(current.steps[session?.step ?: 0].instruction)) notice("Thiết bị chưa có giọng đọc tiếng Việt. Bạn có thể cài trong mục Chuyển văn bản thành giọng nói của Android.") },
                            { step -> updateStep(step) }, { navigate(Routes.CPR) }, ::call, ::endGuide)
                        Routes.GUIDE_3D -> AppPlaceholderScreen("Hướng dẫn sơ cứu",
                            "Chọn hoặc mô tả tình huống để mở ngay hướng dẫn 3D có giọng đọc từng bước.", comingSoon = true, onCall = ::call)
                        Routes.CPR -> CprScreen(calm, ::call)
                        Routes.ASSISTANT -> VoiceScreen(transcript, { transcript = it }, ::listen,
                            { navigate(Routes.ASSISTANT_RESULT) }, { navigate(Routes.GUIDE) })
                        Routes.ASSISTANT_RESULT -> ResultScreen(transcript, ::startScenario) { navigate(Routes.GUIDE) }
                        Routes.PRACTICE -> LearnScreen(prefs.getInt("quiz_best", 0), ::startScenario) { navigate(Routes.QUIZ) }
                        Routes.QUIZ -> QuizScreen { score -> prefs.edit().putInt("quiz_best", maxOf(score, prefs.getInt("quiz_best", 0))).apply() }
                        Routes.HELPERS -> CommunityScreen(location, locationLoading, sending, alertReceipt, endpoint.isNotBlank(), selectedId,
                            { selectedId = it }, ::requestLocation,
                            { if (!EmergencyActions.share(context, location)) notice("Không tìm thấy ứng dụng chia sẻ.") },
                            ::sendAlert, { navigate(Routes.SETTINGS) }, ::call)
                        // Not verified yet: the web shows the supporter sign-up page (onboardingCopy)
                        Routes.SUPPORTER -> if (verifiedSupporter) AppPlaceholderScreen("Sẵn sàng hỗ trợ", null, comingSoon = true, onCall = ::call)
                            else AppPlaceholderScreen("Đăng ký làm người hỗ trợ",
                                "Người hỗ trợ nhận yêu cầu từ người cần giúp ở gần và đến tận nơi sơ cứu trong lúc chờ xe cấp cứu. Để bảo đảm an toàn cho người được giúp, chúng tôi chỉ nhận người đã học xong khóa sơ cứu của SOS NOW và được quản trị viên xác minh.",
                                onCall = ::call)
                        Routes.DEVICES -> DevicesScreen(bridge, { navigate(Routes.GUIDE_STEPS) }, session)
                        else -> SettingsPage() // Routes.ACCOUNT and Routes.SETTINGS
                    }
                }
            }
            if (chrome && !imeVisible) Box(Modifier.align(Alignment.BottomCenter)) {
                AppBottomNav(page, signedIn, verifiedSupporter, ::resetTo)
            }
            SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
                .padding(bottom = if (chrome && !imeVisible) BottomNavReserve else 0.dp).imePadding())
            if (pendingSos != null) AlertDialog(onDismissRequest = { prefs.edit().remove("pending_sos").apply() },
                containerColor = Paper,
                title = { Text("SOS từ đồng hồ", fontWeight = FontWeight.Black, color = Ink) },
                text = { Text("Esmarch đã nhận yêu cầu của bạn. Chưa có cuộc gọi hay điều phối cấp cứu. Mở trình gọi điện để gọi 115 ngay.", color = Gray) },
                confirmButton = { TextButton({ prefs.edit().remove("pending_sos").apply(); call() }) {
                    Icon(Lucide.Phone, null, Modifier.size(18.dp)); Text(" Gọi 115", fontWeight = FontWeight.Bold) } },
                dismissButton = { TextButton({ prefs.edit().remove("pending_sos").apply() }) { Text("Đóng", color = Ink) } })
        }
    }
}

/** Title of the [BackBar] of each sub-page. */
private fun subPageTitle(route: String, scenario: Scenario): String = when (route) {
    Routes.GUIDE_STEPS -> scenario.title
    Routes.GUIDE_3D -> "Hướng dẫn sơ cứu"
    Routes.CPR -> "Nhịp CPR"
    Routes.QUIZ -> "Kiểm tra kiến thức"
    Routes.FACILITIES -> "Cơ sở y tế gần bạn"
    Routes.SETTINGS -> "Cài đặt"
    Routes.DEVICES -> "Đồng hồ của bạn"
    Routes.ASSISTANT_RESULT -> "Trợ lý sơ cứu"
    else -> ""
}
