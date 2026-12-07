package vn.esmarch.mobile

import android.Manifest
import android.content.Intent
import android.content.SharedPreferences
import android.location.Location
import android.os.Bundle
import android.speech.RecognizerIntent
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.rgb(7, 11, 24))
        )
        setContent { EsmarchApp() }
    }
}

@Composable fun EsmarchApp() {
    val context = LocalContext.current
    val store = remember { SessionStore(context) }
    val prefs = store.preferences
    val scope = rememberCoroutineScope()
    val snack = remember { SnackbarHostState() }
    fun notice(text: String) { scope.launch { snack.showSnackbar(text) } }
    var large by rememberSaveable { mutableStateOf(prefs.getBoolean("large_text", false)) }
    var calm by rememberSaveable { mutableStateOf(prefs.getBoolean("calm", false)) }
    val stack = remember { mutableStateListOf(if (prefs.getBoolean("onboarded", false)) "home" else "onboarding") }
    val page = stack.last()
    fun navigate(route: String) { if (stack.last() != route) stack.add(route) }
    fun back() { if (stack.size > 1) stack.removeAt(stack.lastIndex) else { stack.clear(); stack.add("home") } }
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
        navigate("guide")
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
        if (!text.isNullOrBlank()) { transcript = text; navigate("result") }
        else notice("Chưa nhận được lời nói. Bạn có thể nhập mô tả hoặc chọn tình huống.")
    }
    DisposableEffect(Unit) {
        fun refresh() {
            session = store.session()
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
    BackHandler(page != "home") { back() }

    EsmarchTheme(large) {
        AmbientBackground {
            Scaffold(containerColor = androidx.compose.ui.graphics.Color.Transparent,
                snackbarHost = { SnackbarHost(snack) },
                topBar = { if (page != "onboarding") TopBar(when (page) {
                    "home" -> "Esmarch"; "scenarios" -> "Khẩn cấp"; "voice", "result" -> "Trợ lý sơ cứu"
                    "guide" -> "Hướng dẫn"; "cpr" -> "Nhịp CPR"; "learn", "quiz" -> "Học & luyện tập"
                    "community" -> "SOS Bump"; "devices" -> "Đồng hồ của bạn"; else -> "Cài đặt"
                }, if (page in navItems.map { it.page }) null else ::back, { navigate("settings") }, ::call) },
                bottomBar = { if (page in navItems.map { it.page }) BottomBar(page) { route -> stack.clear(); stack.add(route) } }
            ) { padding ->
                Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()) {
                    when (page) {
                        "onboarding" -> OnboardingScreen {
                            prefs.edit().putBoolean("onboarded", true).apply()
                            stack.clear(); stack.add("home")
                        }
                        "home" -> HomeScreen(calm, session, ::call, ::navigate, ::startScenario)
                        "scenarios" -> ScenariosScreen(::startScenario)
                        "voice" -> VoiceScreen(transcript, { transcript = it }, {
                            runCatching { speech.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN")
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "Mô tả tình huống cần sơ cứu")
                            }) }.onFailure { notice("Thiết bị chưa có nhận dạng giọng nói. Hãy nhập mô tả bên dưới.") }
                        }, { navigate("result") }, { navigate("scenarios") })
                        "result" -> ResultScreen(transcript, ::startScenario, { navigate("scenarios") })
                        "guide" -> GuideScreen(current, session?.step ?: 0, voiceReady,
                            { if (!speaker.speak(current.steps[session?.step ?: 0].instruction)) notice("Thiết bị chưa có giọng đọc tiếng Việt. Bạn có thể cài trong mục Chuyển văn bản thành giọng nói của Android.") },
                            { step -> updateStep(step) }, { navigate("cpr") }, ::call, {
                                val end = Session(current.id, session?.step ?: 0, System.currentTimeMillis(), false)
                                store.clear(); session = null; speaker.stop()
                                scope.launch { runCatching { bridge.publish(end) } }
                                stack.clear(); stack.add("home")
                            })
                        "cpr" -> CprScreen(calm, ::call)
                        "learn" -> LearnScreen(prefs.getInt("quiz_best", 0), ::startScenario) { navigate("quiz") }
                        "quiz" -> QuizScreen { score -> prefs.edit().putInt("quiz_best", maxOf(score, prefs.getInt("quiz_best", 0))).apply() }
                        "community" -> CommunityScreen(location, locationLoading, sending, alertReceipt, endpoint.isNotBlank(), selectedId,
                            { selectedId = it }, { locationPermission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) },
                            { if (!EmergencyActions.share(context, location)) notice("Không tìm thấy ứng dụng chia sẻ.") },
                            {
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
                            }, { navigate("settings") }, ::call)
                        "devices" -> DevicesScreen(bridge, { navigate("guide") }, session)
                        else -> SettingsScreen(large, calm, endpoint, { value -> large = value; prefs.edit().putBoolean("large_text", value).apply() },
                            { value -> calm = value; prefs.edit().putBoolean("calm", value).apply() }, { endpoint = it }, {
                                if (endpoint.isBlank() || EmergencyActions.validEndpoint(endpoint)) {
                                    prefs.edit().putString("backend", endpoint.trim()).apply(); notice("Đã lưu cấu hình máy chủ.")
                                } else notice("Dùng địa chỉ HTTPS hợp lệ, ví dụ https://api.example.com")
                            }, {
                                if (android.os.Build.VERSION.SDK_INT >= 33) notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                                else notice("Thiết bị này không cần cấp quyền thông báo riêng.")
                            }, { EmergencyActions.launch(context, Intent("com.android.settings.TTS_SETTINGS")) })
                    }
                }
            }
            if (pendingSos != null) AlertDialog(onDismissRequest = { prefs.edit().remove("pending_sos").apply() },
                title = { Text("SOS từ đồng hồ") }, text = { Text("Esmarch đã nhận yêu cầu của bạn. Chưa có cuộc gọi hay điều phối cấp cứu. Mở trình gọi điện để gọi 115 ngay.") },
                confirmButton = { TextButton({ prefs.edit().remove("pending_sos").apply(); call() }) { Icon(Icons.Default.Phone, null); Text(" Gọi 115") } },
                dismissButton = { TextButton({ prefs.edit().remove("pending_sos").apply() }) { Text("Đóng") } })
        }
    }
}
