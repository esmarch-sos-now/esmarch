package vn.esmarch.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.launch
import vn.esmarch.core.*
import vn.esmarch.shared.AppPermission
import vn.esmarch.shared.AppPlatform
import vn.esmarch.shared.GeoFix
import vn.esmarch.shared.LocalAppPlatform
import vn.esmarch.shared.PlatformBackHandler
import vn.esmarch.shared.SessionRepository
import vn.esmarch.shared.currentTimeMillis

/**
 * The whole phone app: back stack of [Routes], header, bottom bar, snackbar and the pending watch SOS dialog.
 * Android hosts it in MainActivity, iOS in `MainViewController()`.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable fun EsmarchApp(platform: AppPlatform) {
    CompositionLocalProvider(LocalAppPlatform provides platform) { AppContent(platform) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable private fun AppContent(platform: AppPlatform) {
    val prefs = platform.prefs
    val store = remember(platform) { SessionRepository(prefs) }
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
    var endpoint by rememberSaveable { mutableStateOf(prefs.getString("backend", platform.defaultBackendUrl) ?: "") }
    var location by remember { mutableStateOf<GeoFix?>(null) }
    var locationLoading by remember { mutableStateOf(false) }
    // The last location request ended without a position (denied or unavailable)
    var locationFailed by remember { mutableStateOf(false) }
    // SOS tapped: the facilities page opens with the 115 dialog (web /app/co-so-y-te?sos=1)
    var sosDialog by rememberSaveable { mutableStateOf(false) }
    val speaker = remember(platform) { platform.createSpeaker() }
    val voiceReady by speaker.ready.collectAsState()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val watch = platform.watch
    val current = FirstAid.find(session?.scenarioId) ?: FirstAid.find(selectedId)!!
    fun call() { if (!platform.dial("115")) notice("Không có ứng dụng gọi điện. Hãy dùng điện thoại khác gọi 115.") }
    fun publish(next: Session) { if (watch != null) scope.launch { runCatching { watch.publish(next) } } }
    fun startScenario(scenario: Scenario) {
        selectedId = scenario.id
        val next = Session(scenario.id, 0, currentTimeMillis())
        store.save(next); session = next
        publish(next)
        navigate(Routes.GUIDE_STEPS)
    }
    fun updateStep(step: Int) {
        val next = Session(current.id, step, currentTimeMillis())
        store.save(next); session = next
        publish(next)
    }
    fun loadLocation() {
        scope.launch {
            locationLoading = true
            location = platform.currentLocation()
            locationLoading = false
            locationFailed = location == null
            if (location == null) notice("Chưa lấy được vị trí hiện tại. Bật định vị và thử lại; bạn vẫn có thể gọi 115.")
        }
    }
    val locationPermission = platform.rememberPermissionRequest(AppPermission.LOCATION) { granted ->
        if (granted) loadLocation() else { locationFailed = true; notice("Chưa có quyền vị trí. Bạn có thể mô tả địa chỉ khi gọi 115.") }
    }
    val notifications = platform.rememberPermissionRequest(AppPermission.NOTIFICATIONS) { allowed ->
        notice(if (allowed) "Đã bật thông báo yêu cầu từ đồng hồ." else "Thông báo chưa được cấp quyền. Mở Esmarch để xem yêu cầu từ đồng hồ.")
    }
    val speech = platform.rememberSpeechInput("Mô tả tình huống cần sơ cứu") { result ->
        listening = false
        val text = result.text
        if (!text.isNullOrBlank()) { transcript = text; heard++; if (navParent(page) != Routes.ASSISTANT) navigate(Routes.ASSISTANT) }
        else notice("Chưa nhận được lời nói. Bạn có thể nhập mô tả hoặc chọn tình huống.")
    }
    fun refresh() {
        session = store.session()
        signedIn = prefs.getBoolean("signed_in", false)
        verifiedSupporter = prefs.getBoolean("supporter_verified", false)
        val age = currentTimeMillis() - prefs.getLong("pending_sos_at", 0)
        pendingSos = prefs.getString("pending_sos", null)?.takeIf { age in 0..300_000 }
    }
    LaunchedEffect(prefs) { refresh(); prefs.changes.collect { refresh() } }
    DisposableEffect(speaker) { onDispose { speaker.close() } }
    LaunchedEffect(page) { speaker.stop() }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) speaker.stop() }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    // On onboarding, Back leaves the app instead of skipping onboarding without saving it
    PlatformBackHandler(page != Routes.ONBOARDING && (stack.size > 1 || page != Routes.SOS)) { back() }
    // The 3D guide draws its own bar (back, title, 115) and takes the whole screen, as on the web
    val chrome = page != Routes.ONBOARDING && page != Routes.GUIDE_3D
    // isImeVisible is Android-only; the IME inset height works on every platform
    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    fun listen() {
        listening = true
        if (!speech()) { listening = false; notice("Thiết bị chưa có nhận dạng giọng nói. Hãy nhập mô tả bên dưới.") }
    }
    fun requestLocation() {
        locationFailed = false
        locationPermission()
    }
    fun endGuide() {
        val end = Session(current.id, session?.step ?: 0, currentTimeMillis(), false)
        store.clear(); session = null; speaker.stop()
        publish(end)
        resetTo(Routes.SOS)
    }
    fun setLarge(value: Boolean) { large = value; prefs.putBoolean("large_text", value) }
    fun setCalm(value: Boolean) { calm = value; prefs.putBoolean("calm", value) }
    // The settings screens validate the URL (Endpoint.valid) before calling this
    fun saveEndpoint(value: String) { endpoint = value; prefs.putString("backend", value) }
    fun askNotifications() {
        if (platform.notificationPermissionNeeded) notifications()
        else notice("Thiết bị này không cần cấp quyền thông báo riêng.")
    }
    fun openTts() { platform.openTtsSettings() }
    val openDevices: (() -> Unit)? = if (platform.supportsWatch) ({ navigate(Routes.DEVICES) }) else null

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
                            prefs.putBoolean("onboarded", true)
                            resetTo(Routes.SOS)
                            // Ask once up front so a watch SOS can reach the user while the app is closed
                            if (platform.supportsWatch && platform.notificationPermissionNeeded) notifications()
                        }
                        Routes.SOS -> SosScreen(session, { sosDialog = true; navigate(Routes.FACILITIES) },
                            { navigate(Routes.GUIDE) }, { navigate(Routes.HELPERS) }, { navigate(Routes.GUIDE_STEPS) })
                        Routes.FACILITIES -> FacilitiesScreen(sosDialog, { sosDialog = false }, location, locationLoading, locationFailed,
                            endpoint, ::requestLocation, ::call, ::notice)
                        Routes.GUIDE -> SituationScreen({ id -> guideId = id; navigate(Routes.GUIDE_3D) }, ::startScenario,
                            { navigate(Routes.ASSISTANT) }, ::call)
                        Routes.GUIDE_STEPS -> GuideStepsScreen(current, session?.step ?: 0, voiceReady,
                            { text, asked -> if (!speaker.speak(text) && asked) notice(if (platform.isIos) "Thiết bị chưa có giọng đọc tiếng Việt. Bạn có thể tải trong Cài đặt › Trợ năng › Nội dung được đọc › Giọng nói."
                                else "Thiết bị chưa có giọng đọc tiếng Việt. Bạn có thể cài trong mục Chuyển văn bản thành giọng nói của Android.") },
                            { step -> updateStep(step) }, { navigate(Routes.CPR) }, ::call, ::endGuide)
                        Routes.GUIDE_3D -> Guide3DScreen(guideId, ::back, ::call)
                        Routes.CPR -> CprRhythmScreen(calm, ::call)
                        Routes.ASSISTANT, Routes.ASSISTANT_RESULT -> AssistantScreen(transcript, heard, heardHandled, { heardHandled = it }, listening, calm, ::listen,
                            ::startScenario, { navigate(Routes.GUIDE) }, ::call, { resetTo(Routes.SOS) }, speaker::speak, speaker::stop)
                        Routes.PRACTICE -> PracticeScreen(prefs, prefs.getInt("quiz_best", 0), quizQuestions.size, { navigate(Routes.QUIZ) }, speaker::speak)
                        Routes.QUIZ -> CourseQuizScreen(prefs.getInt("quiz_best", 0), { score -> prefs.putInt("quiz_best", maxOf(score, prefs.getInt("quiz_best", 0))) })
                        Routes.HELPERS -> FindHelpersScreen(location, locationLoading, endpoint, calm, ::requestLocation, ::call,
                            { navigate(Routes.FACILITIES) }, { resetTo(Routes.SUPPORTER) })
                        Routes.SUPPORTER -> SupporterScreen(verifiedSupporter, { resetTo(Routes.ACCOUNT) }, ::call)
                        Routes.DEVICES -> if (watch != null) WatchDevicesScreen({ watch.connectedDevices() }, session?.step, { navigate(Routes.GUIDE_STEPS) })
                        Routes.ACCOUNT -> AccountScreen(signedIn, large, calm, endpoint, ::setLarge, ::setCalm, ::saveEndpoint,
                            ::askNotifications, ::openTts, openDevices, ::call)
                        else -> AppSettingsScreen(large, calm, endpoint, ::setLarge, ::setCalm, ::saveEndpoint, // Routes.SETTINGS
                            ::askNotifications, ::openTts, openDevices, ::call)
                    }
                }
            }
            if (chrome && !imeVisible) Box(Modifier.align(Alignment.BottomCenter)) {
                AppBottomNav(page, signedIn, verifiedSupporter, ::resetTo)
            }
            SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).navigationBarsPadding()
                .padding(bottom = if (chrome && !imeVisible) BottomNavReserve else 0.dp).imePadding())
            if (pendingSos != null && platform.supportsWatch) AlertDialog(onDismissRequest = { prefs.remove("pending_sos") },
                containerColor = Paper,
                title = { Text("SOS từ đồng hồ", fontWeight = FontWeight.Black, color = Ink) },
                text = { Text("Esmarch đã nhận yêu cầu của bạn. Chưa có cuộc gọi hay điều phối cấp cứu. Mở trình gọi điện để gọi 115 ngay.", color = Gray) },
                confirmButton = { TextButton({ prefs.remove("pending_sos"); call() }) {
                    Icon(Lucide.Phone, null, Modifier.size(18.dp)); Text(" Gọi 115", fontWeight = FontWeight.Bold) } },
                dismissButton = { TextButton({ prefs.remove("pending_sos") }) { Text("Đóng", color = Ink) } })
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
