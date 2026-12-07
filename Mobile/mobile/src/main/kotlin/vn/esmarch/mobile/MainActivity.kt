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

    // While the app is on screen a watch SOS shows as an in-app dialog, so it can be acknowledged without a notification
    override fun onStart() { super.onStart(); AppVisibility.visible = true }
    override fun onStop() { AppVisibility.visible = false; super.onStop() }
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
    var guideId by rememberSaveable { mutableStateOf(Guides3D.all.first().id) }
    var transcript by rememberSaveable { mutableStateOf("") }
    // Bumped on every recognised utterance so the assistant answers the same words said twice
    var heard by rememberSaveable { mutableIntStateOf(0) }
    var heardHandled by rememberSaveable { mutableIntStateOf(0) }
    var listening by remember { mutableStateOf(false) }
    var endpoint by rememberSaveable { mutableStateOf(prefs.getString("backend", "") ?: "") }
    var location by remember { mutableStateOf<Location?>(null) }
    var locationLoading by remember { mutableStateOf(false) }
    // The last location request ended without a position (denied or unavailable)
    var locationFailed by remember { mutableStateOf(false) }
    // SOS tapped: the facilities page opens with the 115 dialog (web /app/co-so-y-te?sos=1)
    var sosDialog by rememberSaveable { mutableStateOf(false) }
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
            locationFailed = location == null
            if (location == null) notice("Chưa lấy được vị trí hiện tại. Bật định vị và thử lại; bạn vẫn có thể gọi 115.")
        }
    }
    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (result.values.any { it }) loadLocation() else { locationFailed = true; notice("Chưa có quyền vị trí. Bạn có thể mô tả địa chỉ khi gọi 115.") }
    }
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        notice(if (allowed) "Đã bật thông báo yêu cầu từ đồng hồ." else "Thông báo chưa được cấp quyền. Mở Esmarch để xem yêu cầu từ đồng hồ.")
    }
    val speech = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        listening = false
        val text = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!text.isNullOrBlank()) { transcript = text; heard++; if (navParent(page) != Routes.ASSISTANT) navigate(Routes.ASSISTANT) }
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
    // On onboarding, Back leaves the app instead of skipping onboarding without saving it
    BackHandler(page != Routes.ONBOARDING && (stack.size > 1 || page != Routes.SOS)) { back() }
    // The 3D guide draws its own bar (back, title, 115) and takes the whole screen, as on the web
    val chrome = page != Routes.ONBOARDING && page != Routes.GUIDE_3D
    val imeVisible = WindowInsets.isImeVisible
    fun listen() {
        listening = true
        runCatching { speech.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Mô tả tình huống cần sơ cứu")
        }) }.onFailure { listening = false; notice("Thiết bị chưa có nhận dạng giọng nói. Hãy nhập mô tả bên dưới.") }
    }
    fun requestLocation() {
        locationFailed = false
        locationPermission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }
    fun endGuide() {
        val end = Session(current.id, session?.step ?: 0, System.currentTimeMillis(), false)
        store.clear(); session = null; speaker.stop()
        scope.launch { runCatching { bridge.publish(end) } }
        resetTo(Routes.SOS)
    }
    fun setLarge(value: Boolean) { large = value; prefs.edit().putBoolean("large_text", value).apply() }
    fun setCalm(value: Boolean) { calm = value; prefs.edit().putBoolean("calm", value).apply() }
    // The settings screens validate the URL (EmergencyActions.validEndpoint) before calling this
    fun saveEndpoint(value: String) { endpoint = value; prefs.edit().putString("backend", value).apply() }
    fun askNotifications() {
        if (android.os.Build.VERSION.SDK_INT >= 33) notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        else notice("Thiết bị này không cần cấp quyền thông báo riêng.")
    }
    fun openTts() { EmergencyActions.launch(context, Intent("com.android.settings.TTS_SETTINGS")) }

    EsmarchTheme(large) {
        Box(Modifier.fillMaxSize().background(Paper)) {
            Column(Modifier.fillMaxSize()) {
                if (chrome) AppHeader(onLogoClick = { resetTo(Routes.SOS) })
                if (chrome && page in subRoutes) BackBar(subPageTitle(page, current), ::back)
                // The floating bottom bar covers the last BottomNavReserve of the screen; keep content above it
                val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                val bottom = when {
                    imeVisible -> Modifier.imePadding()
                    chrome -> Modifier.padding(bottom = BottomNavReserve + navBottom)
                    else -> Modifier
                }
                Box(Modifier.weight(1f).fillMaxWidth().then(bottom)) {
                    when (page) {
                        Routes.ONBOARDING -> LandingOnboardingScreen {
                            prefs.edit().putBoolean("onboarded", true).apply()
                            resetTo(Routes.SOS)
                            // Ask once up front so a watch SOS can reach the user while the app is closed
                            if (android.os.Build.VERSION.SDK_INT >= 33) notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        Routes.SOS -> SosScreen(session, { sosDialog = true; navigate(Routes.FACILITIES) },
                            { navigate(Routes.GUIDE) }, { navigate(Routes.HELPERS) }, { navigate(Routes.GUIDE_STEPS) })
                        Routes.FACILITIES -> FacilitiesScreen(sosDialog, { sosDialog = false }, location, locationLoading, locationFailed,
                            endpoint, ::requestLocation, ::call, ::notice)
                        Routes.GUIDE -> SituationScreen({ id -> guideId = id; navigate(Routes.GUIDE_3D) }, ::startScenario,
                            { navigate(Routes.ASSISTANT) }, ::call)
                        Routes.GUIDE_STEPS -> GuideStepsScreen(current, session?.step ?: 0, voiceReady,
                            { text, asked -> if (!speaker.speak(text) && asked) notice("Thiết bị chưa có giọng đọc tiếng Việt. Bạn có thể cài trong mục Chuyển văn bản thành giọng nói của Android.") },
                            { step -> updateStep(step) }, { navigate(Routes.CPR) }, ::call, ::endGuide)
                        Routes.GUIDE_3D -> Guide3DScreen(guideId, ::back, ::call)
                        Routes.CPR -> CprRhythmScreen(calm, ::call)
                        Routes.ASSISTANT, Routes.ASSISTANT_RESULT -> AssistantScreen(transcript, heard, heardHandled, { heardHandled = it }, listening, calm, ::listen,
                            ::startScenario, { navigate(Routes.GUIDE) }, ::call, { resetTo(Routes.SOS) }, speaker::speak, speaker::stop)
                        Routes.PRACTICE -> PracticeScreen(prefs, prefs.getInt("quiz_best", 0), quizQuestions.size, { navigate(Routes.QUIZ) }, speaker::speak)
                        Routes.QUIZ -> CourseQuizScreen(prefs.getInt("quiz_best", 0), { score -> prefs.edit().putInt("quiz_best", maxOf(score, prefs.getInt("quiz_best", 0))).apply() })
                        Routes.HELPERS -> FindHelpersScreen(location, locationLoading, endpoint, calm, ::requestLocation, ::call,
                            { navigate(Routes.FACILITIES) }, { resetTo(Routes.SUPPORTER) })
                        Routes.SUPPORTER -> SupporterScreen(verifiedSupporter, { resetTo(Routes.ACCOUNT) }, ::call)
                        Routes.DEVICES -> WatchDevicesScreen({ bridge.connectedDevices() }, session?.step, { navigate(Routes.GUIDE_STEPS) })
                        Routes.ACCOUNT -> AccountScreen(signedIn, large, calm, endpoint, ::setLarge, ::setCalm, ::saveEndpoint,
                            ::askNotifications, ::openTts, { navigate(Routes.DEVICES) }, ::call)
                        else -> AppSettingsScreen(large, calm, endpoint, ::setLarge, ::setCalm, ::saveEndpoint, // Routes.SETTINGS
                            ::askNotifications, ::openTts, { navigate(Routes.DEVICES) }, ::call)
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
