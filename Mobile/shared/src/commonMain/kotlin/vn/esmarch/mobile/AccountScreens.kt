package vn.esmarch.mobile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import vn.esmarch.shared.Endpoint
import vn.esmarch.shared.LightSystemBarIcons
import vn.esmarch.shared.LocalAppPlatform
import vn.esmarch.shared.resources.Res
import vn.esmarch.shared.resources.hero_illustration
import vn.esmarch.shared.resources.landing_hands
import vn.esmarch.shared.resources.logo_mark

private val OkGreen = Color(0xFF1E7D3A)
private val OkSoft = Color(0xFFF1FBF4)

/** authCopy of FrontEnd/src/content/auth.ts (sign-in screen) plus the app-only notes. */
private object AuthCopy {
    const val EMERGENCY = "Nút SOS và trợ lý sơ cứu vẫn dùng được khi chưa đăng nhập. Trong nguy hiểm tính mạng, hãy gọi ngay"
    const val PHONE = "Số điện thoại"
    const val COUNTRY_CODE = "Mã quốc gia"
    const val PASSWORD = "Mật khẩu"
    const val LOGIN_TITLE = "Đăng nhập"
    const val LOGIN_LEDE = "Đăng nhập để bắt đầu"
    const val LOGIN_SUBMIT = "Đăng nhập"
    const val FORGOT = "Quên mật khẩu?"
    const val NO_ACCOUNT = "Chưa có tài khoản?"
    const val TO_REGISTER = "Đăng ký"
    const val ACCOUNT_TITLE = "Tài khoản"
    // App-only: the app has no Supabase sign-in yet
    const val MOBILE_SOON = "Đăng nhập trên ứng dụng sắp ra mắt. Hiện bạn tạo và quản lý tài khoản trên trang web SOS NOW; mọi tính năng khẩn cấp của ứng dụng vẫn dùng được khi chưa đăng nhập."
    const val SIGNED_IN_NOTE = "Thông tin cá nhân, mật khẩu và phiên đăng nhập được quản lý trên trang web SOS NOW."
}

private object SettingsCopy {
    const val TITLE = "Cài đặt ứng dụng"
    const val LARGE = "Chữ lớn"
    const val LARGE_HINT = "Tăng cỡ chữ nội dung và hướng dẫn"
    const val CALM = "Chế độ êm"
    const val CALM_HINT = "Giảm chuyển động ở màn hình nhịp CPR và tín hiệu SOS"
    const val PERMISSIONS = "Quyền theo nhu cầu"
    const val PERMISSIONS_HINT = "Vị trí được hỏi khi bạn cần gửi tín hiệu hoặc tìm cơ sở y tế. Nhận dạng lời nói do dịch vụ Android cung cấp."
    const val PERMISSIONS_HINT_IOS = "Vị trí được hỏi khi bạn cần gửi tín hiệu hoặc tìm cơ sở y tế. Nhận dạng lời nói do Apple cung cấp."
    const val NOTIFICATIONS = "Cho phép thông báo từ đồng hồ"
    const val TTS = "Cài giọng đọc tiếng Việt"
    /** iOS opens the app's page in Settings; the voices live under Accessibility. */
    const val TTS_IOS = "Giọng đọc tiếng Việt: Cài đặt › Trợ năng › Nội dung được đọc › Giọng nói"
    const val DEVICES = "Đồng hồ của bạn"
    const val SERVER = "Máy chủ SOS NOW"
    const val SERVER_LABEL = "Địa chỉ máy chủ (HTTPS)"
    const val SERVER_HINT = "Dùng để gửi tín hiệu tìm người hỗ trợ. Để trống để dùng chế độ demo. Chỉ nhập máy chủ bạn tin cậy vì yêu cầu có chứa vị trí và số điện thoại."
    const val SAVE = "Lưu cấu hình"
    const val SAVED = "Đã lưu cấu hình máy chủ."
    const val CLEARED = "Đã xoá máy chủ, tìm người hỗ trợ chạy chế độ demo."
    const val INVALID = "Dùng địa chỉ HTTPS hợp lệ, ví dụ https://api.example.com"
    const val ABOUT = "SOS NOW · 0.1.0"
    const val ABOUT_TEXT = "Hướng dẫn sơ cứu dành cho người lớn, chỉ để tham khảo. Luôn ưu tiên làm theo hướng dẫn của tổng đài 115."
}

// ---- Account (/tai-khoan, signed out: /dang-nhap) ----

/**
 * Account page: the web sign-in screen (login-form.tsx) while signed out, with a note that sign-in comes later on the
 * app (nothing is submitted), then the app settings. [signedIn] mirrors the "signed_in" preference.
 */
@Composable fun AccountScreen(
    signedIn: Boolean,
    large: Boolean,
    calm: Boolean,
    endpoint: String,
    onLargeChange: (Boolean) -> Unit,
    onCalmChange: (Boolean) -> Unit,
    onEndpointSave: (String) -> Unit,
    onNotifications: () -> Unit,
    onTtsSettings: () -> Unit,
    onDevices: (() -> Unit)?,
    onCall: () -> Unit,
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 40.dp, bottom = 64.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)) {
        if (signedIn) SignedInHeader() else SignInPreview()
        HorizontalDivider(thickness = 1.dp, color = Line)
        SettingsSections(large, calm, endpoint, onLargeChange, onCalmChange, onEndpointSave, onNotifications, onTtsSettings, onDevices)
        EmergencyLine(onCall)
    }
}

/** App settings in the web design (also the SETTINGS route). */
@Composable fun AppSettingsScreen(
    large: Boolean,
    calm: Boolean,
    endpoint: String,
    onLargeChange: (Boolean) -> Unit,
    onCalmChange: (Boolean) -> Unit,
    onEndpointSave: (String) -> Unit,
    onNotifications: () -> Unit,
    onTtsSettings: () -> Unit,
    onDevices: (() -> Unit)?,
    onCall: () -> Unit,
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 28.dp, bottom = 64.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)) {
        SettingsSections(large, calm, endpoint, onLargeChange, onCalmChange, onEndpointSave, onNotifications, onTtsSettings, onDevices)
        EmergencyLine(onCall)
    }
}

/** auth-shell.tsx reminder: centered muted text, "115" as a bold brand link. */
@Composable private fun EmergencyLine(onCall: () -> Unit) {
    val text = buildAnnotatedString {
        append(AuthCopy.EMERGENCY + " ")
        withLink(LinkAnnotation.Clickable("call115", TextLinkStyles(SpanStyle(color = Brand, fontWeight = FontWeight.Bold))) { onCall() }) { append("115") }
        append(".")
    }
    Text(text, Modifier.fillMaxWidth(), color = Gray, fontFamily = Inter, fontSize = scaledSp(14f), lineHeight = scaledSp(20f), textAlign = TextAlign.Center)
}

@Composable private fun AppNote(text: String, icon: ImageVector = Lucide.Info) {
    Row(Modifier.fillMaxWidth().clip(SupportFieldShape).background(BrandSoft).padding(14.dp), verticalAlignment = Alignment.Top) {
        Icon(icon, null, Modifier.size(18.dp).padding(top = 1.dp), tint = Brand)
        Spacer(Modifier.width(10.dp))
        Text(text, color = Ink, fontFamily = Inter, fontSize = scaledSp(14f), lineHeight = scaledSp(20f))
    }
}

@Composable private fun SignedInHeader() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(AuthCopy.ACCOUNT_TITLE, Modifier.semantics { heading() }, color = Ink, fontFamily = Inter, fontWeight = FontWeight.Black, fontSize = scaledSp(30f))
        AppNote(AuthCopy.SIGNED_IN_NOTE)
    }
}

/** login-form.tsx layout: title, lede, phone with the +84 code, password with "Quên mật khẩu?", submit, register link. */
@Composable private fun SignInPreview() {
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(AuthCopy.LOGIN_TITLE, Modifier.semantics { heading() }, color = Ink, fontFamily = Inter, fontWeight = FontWeight.Black,
                fontSize = scaledSp(30f), lineHeight = scaledSp(36f))
            Text(AuthCopy.LOGIN_LEDE, color = Gray, fontFamily = Inter, fontSize = scaledSp(16f))
        }
        AppNote(AuthCopy.MOBILE_SOON)
        // The fields keep the web layout but are disabled: nothing is sent until the app has real sign-in
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SupportFieldLabel(AuthCopy.PHONE)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                val left = RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp)
                Box(Modifier.height(44.dp).clip(left).background(GraySoft).border(1.dp, InputLine, left).padding(horizontal = 12.dp)
                    .semantics { contentDescription = AuthCopy.COUNTRY_CODE }, contentAlignment = Alignment.Center) {
                    Text("+84", color = Ink, fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = scaledSp(16f))
                }
                SupportTextField("", {}, "912 345 678", AuthCopy.PHONE, Modifier.weight(1f), keyboardType = KeyboardType.Phone,
                    shape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp), enabled = false, borderColor = InputLine)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { SupportFieldLabel(AuthCopy.PASSWORD) }
                Text(AuthCopy.FORGOT, Modifier.alpha(.5f), color = Brand, fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = scaledSp(14f))
            }
            SupportTextField("", {}, "", AuthCopy.PASSWORD, shape = FieldShape, enabled = false, borderColor = InputLine,
                keyboardType = KeyboardType.Password, visualTransformation = PasswordVisualTransformation())
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            BrandButton(AuthCopy.LOGIN_SUBMIT, {}, enabled = false)
            Text(buildAnnotatedString {
                append(AuthCopy.NO_ACCOUNT + " ")
                pushStyle(SpanStyle(color = Brand, fontWeight = FontWeight.Medium)); append(AuthCopy.TO_REGISTER); pop()
            }, color = Gray, fontFamily = Inter, fontSize = scaledSp(14f))
        }
    }
}

// ---- Settings ----

@Composable private fun SettingsSections(
    large: Boolean, calm: Boolean, endpoint: String,
    onLargeChange: (Boolean) -> Unit, onCalmChange: (Boolean) -> Unit, onEndpointSave: (String) -> Unit,
    onNotifications: () -> Unit, onTtsSettings: () -> Unit, onDevices: (() -> Unit)?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(SettingsCopy.TITLE, Modifier.semantics { heading() }, color = Ink, fontFamily = Inter, fontWeight = FontWeight.Black,
            fontSize = scaledSp(22f), lineHeight = scaledSp(28f))
        SurfaceCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp), spacing = 0.dp) {
            ToggleRow(Lucide.Type, SettingsCopy.LARGE, SettingsCopy.LARGE_HINT, large, onLargeChange)
            HorizontalDivider(thickness = 1.dp, color = Line)
            ToggleRow(Lucide.Wind, SettingsCopy.CALM, SettingsCopy.CALM_HINT, calm, onCalmChange)
        }
        SurfaceCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp), spacing = 0.dp) {
            Text(SettingsCopy.PERMISSIONS, Modifier.padding(top = 12.dp), color = Ink, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = scaledSp(15f))
            val ios = LocalAppPlatform.current.isIos
            Text(if (ios) SettingsCopy.PERMISSIONS_HINT_IOS else SettingsCopy.PERMISSIONS_HINT, Modifier.padding(top = 4.dp, bottom = 6.dp), color = Gray, fontFamily = Inter,
                fontSize = scaledSp(13f), lineHeight = scaledSp(18f))
            // Watch SOS notifications only exist where a watch app does (not on iOS)
            if (!ios) {
                HorizontalDivider(thickness = 1.dp, color = Line)
                LinkRow(Lucide.Bell, SettingsCopy.NOTIFICATIONS, onNotifications)
            }
            HorizontalDivider(thickness = 1.dp, color = Line)
            LinkRow(Lucide.Volume2, if (ios) SettingsCopy.TTS_IOS else SettingsCopy.TTS, onTtsSettings)
            // Only where a watch app exists (not on iOS)
            if (onDevices != null) {
                HorizontalDivider(thickness = 1.dp, color = Line)
                LinkRow(Lucide.Watch, SettingsCopy.DEVICES, onDevices)
            }
        }
        ServerCard(endpoint, onEndpointSave)
        SurfaceCard(Modifier.fillMaxWidth(), spacing = 6.dp) {
            Text(SettingsCopy.ABOUT, color = Ink, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = scaledSp(15f))
            Text(SettingsCopy.ABOUT_TEXT, color = Gray, fontFamily = Inter, fontSize = scaledSp(13f), lineHeight = scaledSp(18f))
        }
    }
}

@Composable private fun RowIcon(icon: ImageVector) {
    Box(Modifier.size(36.dp).clip(CircleShape).background(BrandSoft), contentAlignment = Alignment.Center) {
        Icon(icon, null, Modifier.size(18.dp), tint = Brand)
    }
}

@Composable private fun ToggleRow(icon: ImageVector, title: String, caption: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(role = Role.Switch) { onChange(!checked) }.padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        RowIcon(icon)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Ink, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = scaledSp(15f))
            Text(caption, color = Gray, fontFamily = Inter, fontSize = scaledSp(13f), lineHeight = scaledSp(18f))
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked, null, colors = SwitchDefaults.colors(checkedThumbColor = Paper, checkedTrackColor = Brand,
            uncheckedThumbColor = Paper, uncheckedTrackColor = InputLine, uncheckedBorderColor = InputLine))
    }
}

@Composable private fun LinkRow(icon: ImageVector, title: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(role = Role.Button, onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        RowIcon(icon)
        Spacer(Modifier.width(12.dp))
        Text(title, Modifier.weight(1f), color = Ink, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = scaledSp(15f))
        Icon(Lucide.ChevronRight, null, Modifier.size(18.dp), tint = Gray)
    }
}

@Composable private fun ServerCard(endpoint: String, onSave: (String) -> Unit) {
    var draft by rememberSaveable(endpoint) { mutableStateOf(endpoint) }
    var message by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf(false) }
    SurfaceCard(Modifier.fillMaxWidth(), spacing = 10.dp) {
        Text(SettingsCopy.SERVER, color = Ink, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = scaledSp(15f))
        SupportFieldLabel(SettingsCopy.SERVER_LABEL)
        SupportTextField(draft, { draft = it.take(250); message = "" }, "https://api.example.com", SettingsCopy.SERVER_LABEL,
            keyboardType = KeyboardType.Uri, borderColor = if (error && message.isNotEmpty()) Brand else Line)
        SupportFieldHint(SettingsCopy.SERVER_HINT)
        if (message.isNotEmpty()) Text(message, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = if (error) Brand else OkGreen, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = scaledSp(14f))
        SupportPill(SettingsCopy.SAVE, {
            val value = draft.trim()
            if (value.isEmpty() || Endpoint.valid(value)) {
                onSave(value); error = false
                message = if (value.isEmpty()) SettingsCopy.CLEARED else SettingsCopy.SAVED
            } else { error = true; message = SettingsCopy.INVALID }
        }, outline = true)
    }
}

// ---- Devices (Wear OS) ----

/**
 * The Wear OS page in the web design: connected watches (from [loadDevices], node display names), the shared guide
 * and the watch SOS explanation. [resumeStep] is the 0-based step of a running guide, or null.
 */
@Composable fun WatchDevicesScreen(loadDevices: suspend () -> List<String>, resumeStep: Int?, onResume: () -> Unit) {
    val scope = rememberCoroutineScope()
    var devices by remember { mutableStateOf<List<String>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    fun refresh() {
        scope.launch {
            loading = true; failed = false
            runCatching { loadDevices() }.onSuccess { devices = it }.onFailure { failed = true }
            loading = false
        }
    }
    LaunchedEffect(Unit) { refresh() }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 28.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        PageTitle("Nhỏ gọn hơn. Luôn trong tầm tay.")
        PageHint("Cài SOS NOW trên cả điện thoại và đồng hồ, ghép đôi bằng ứng dụng Wear OS của thiết bị. Hai bản phải dùng cùng chữ ký ứng dụng.")
        SurfaceCard(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, spacing = 12.dp) {
            if (devices.isEmpty()) DeviceRow(if (loading) "Đang kiểm tra…" else "Chưa thấy ứng dụng đồng hồ", connected = false)
            else devices.forEachIndexed { index, name ->
                if (index > 0) HorizontalDivider(thickness = 1.dp, color = Line)
                DeviceRow(name, connected = true)
            }
            if (failed) Text("Không đọc được kết nối Wear OS. Kiểm tra Google Play services và ghép đôi thiết bị.", color = Brand, fontFamily = Inter,
                fontWeight = FontWeight.SemiBold, fontSize = scaledSp(14f), lineHeight = scaledSp(20f))
            SupportPill(if (loading) "Đang kiểm tra…" else "Kiểm tra kết nối", ::refresh, icon = Lucide.RefreshCw, outline = true,
                enabled = !loading, spinning = loading)
        }
        SurfaceCard(Modifier.fillMaxWidth(), spacing = 8.dp) {
            CardHeading(Lucide.BookOpen, "Hướng dẫn dùng chung")
            Text("Chọn tình huống trên điện thoại hoặc đồng hồ. Bước đang xem được lưu và chia sẻ qua Wear OS Data Layer khi kết nối.",
                color = Ink, fontFamily = Inter, fontSize = scaledSp(15f), lineHeight = scaledSp(22f))
            Text("Đồng hồ có thư viện offline và nhịp rung CPR 110 lần/phút. Ứng dụng không đo nhịp tim.", color = Gray, fontFamily = Inter,
                fontSize = scaledSp(14f), lineHeight = scaledSp(20f))
            if (resumeStep != null) BrandButton("Tiếp tục bước ${resumeStep + 1}", onResume, Modifier.padding(top = 6.dp), icon = Lucide.Play)
        }
        SurfaceCard(Modifier.fillMaxWidth(), spacing = 8.dp) {
            CardHeading(Lucide.Siren, "SOS từ đồng hồ", Brand)
            Text("Đồng hồ yêu cầu điện thoại mở luồng gọi 115. Khi nhận, điện thoại hiển thị thông báo hoặc hộp thoại trong SOS NOW; bạn chạm để mở trình gọi điện.",
                color = Gray, fontFamily = Inter, fontSize = scaledSp(14f), lineHeight = scaledSp(20f))
            Text("“Điện thoại đã nhận” chỉ xác nhận ứng dụng nhận yêu cầu, không có nghĩa đã liên hệ tổng đài.", color = Gray, fontFamily = Inter,
                fontSize = scaledSp(14f), lineHeight = scaledSp(20f))
        }
    }
}

@Composable private fun CardHeading(icon: ImageVector, text: String, tint: Color = Ink) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(18.dp), tint = tint)
        Spacer(Modifier.width(8.dp))
        Text(text, Modifier.semantics { heading() }, color = Ink, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = scaledSp(16f))
    }
}

@Composable private fun DeviceRow(name: String, connected: Boolean) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(if (connected) BrandSoft else GraySoft), contentAlignment = Alignment.Center) {
            Icon(Lucide.Watch, null, Modifier.size(22.dp), tint = if (connected) Brand else Gray)
        }
        Spacer(Modifier.width(12.dp))
        Text(name, Modifier.weight(1f), color = Ink, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = scaledSp(15f))
        Spacer(Modifier.width(8.dp))
        val (label, fg, bg) = if (connected) Triple("Đã kết nối", OkGreen, OkSoft) else Triple("Chưa kết nối", Gray, GraySoft)
        Row(Modifier.clip(PillShape).background(bg).padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(fg))
            Spacer(Modifier.width(6.dp))
            Text(label, color = fg, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = scaledSp(12f))
        }
    }
}

// ---- Onboarding (landing page look: Hero, Problem, Features of FrontEnd/src/components/site/landing) ----

private val LandingBg = Color(0xFF111111)
private val LandingRed = Color(0xFFE01E1E)
private val LandingIconRed = Color(0xFFFF5A3C)
private val FramePillBg = Color(0xFF424242)

private object LandingCopy {
    const val EYEBROW = "Sơ cứu khẩn cấp với"
    const val TITLE = "SOS NOW"
    const val DESCRIPTION = "Giọng nói AI hướng dẫn bạn sơ cứu từng bước, đào tạo kỹ năng và kết nối nhanh với 115 cùng cơ sở y tế gần nhất."
    const val PROMPT = "Ấn để tìm hiểu thêm"
    const val CTA = "Bắt đầu ngay"
    const val IMAGE_ALT = "Hai bàn tay nắm chặt lấy nhau"
    const val PROBLEM_LABEL = "Vấn đề"
    const val PROBLEM_TITLE = "Khi sự cố xảy ra, bạn sẽ làm gì?"
    val problems = listOf(
        Triple(Lucide.CircleHelp, "Lúng túng, hoảng loạn", "Khi có người bất tỉnh, hóc dị vật hay đột quỵ, phần lớn người chứng kiến không biết nên bắt đầu từ đâu."),
        Triple(Lucide.Timer, "Bỏ lỡ thời gian vàng", "Mỗi phút chậm trễ trước khi được sơ cứu đúng cách đều làm giảm cơ hội sống của nạn nhân."),
        Triple(Lucide.PhoneOff, "Không biết gọi ai", "Khi 115 bận hoặc không kết nối được, ít ai biết số của bệnh viện, cơ sở y tế gần mình nhất."),
        Triple(Lucide.BookOpen, "Kiến thức dễ quên", "Ít người được học sơ cứu bài bản, và những gì đã học rất dễ quên khi lâu không thực hành."),
    )
    const val FEATURES_LABEL = "Tính năng"
    const val SOS_TITLE = "SOS khẩn cấp"
    val sosLines = listOf("Một lần chạm, tìm kiếm trợ giúp trong tình huống khẩn cấp", "Phát tín hiệu SOS chỉ với một chạm")
    val sosIcons = listOf(Lucide.Siren to "Phát tín hiệu SOS", Lucide.MapPin to "Định vị, chia sẻ vị trí", Lucide.Hospital to "Cơ sở y tế gần nhất")
    val features = listOf(
        Triple(Lucide.Mic, "AI Voice", listOf("Rảnh tay sơ cứu, AI đọc từng bước cho bạn", "Nhận diện tình huống qua giọng nói tiếng Việt")),
        Triple(Lucide.Search, "Tìm người hỗ trợ", listOf("Tìm người sơ cứu đã được xác minh ở gần bạn", "Gửi yêu cầu hỗ trợ kèm vị trí hiện tại")),
        Triple(Lucide.ScanFace, "Luyện tập", listOf("Nhận biết dấu hiệu đột quỵ theo quy tắc FAST", "Luyện động tác trước camera, có nhận xét ngay")),
    )
}

/**
 * First-run slides in the look of the web landing page (dark #111, "SOS NOW" in red, glass pill with "Bắt đầu ngay"):
 * the hero, the problem and the features. "Bắt đầu ngay" calls [done] from any slide.
 */
@Composable fun LandingOnboardingScreen(done: () -> Unit) {
    val pager = rememberPagerState { 3 }
    val scope = rememberCoroutineScope()
    // White system bar icons on the dark slides; restored when the onboarding closes
    LightSystemBarIcons()
    Box(Modifier.fillMaxSize().background(LandingBg)) {
        HorizontalPager(pager, Modifier.fillMaxSize()) { page ->
            when (page) {
                0 -> HeroSlide()
                1 -> ProblemSlide()
                else -> FeaturesSlide()
            }
        }
        // Glass navbar with the logo (HeroNav, Logo variant "glass")
        Row(Modifier.fillMaxWidth().background(Color(0xF216181A)).statusBarsPadding().height(64.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.clearAndSetSemantics { contentDescription = "SOSNOW - Trang chủ" }, verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(Res.drawable.logo_mark), null, Modifier.height(32.dp), contentScale = ContentScale.FillHeight)
                Spacer(Modifier.width(8.dp))
                Text("SOS NOW", color = Paper, fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 17.sp, lineHeight = 17.sp)
            }
        }
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.clearAndSetSemantics {
                contentDescription = "Trang ${pager.currentPage + 1} / 3"
            }) {
                repeat(3) { dot ->
                    Box(Modifier.size(if (dot == pager.currentPage) 22.dp else 7.dp, 7.dp).clip(PillShape)
                        .background(if (dot == pager.currentPage) Paper else Paper.copy(alpha = .3f)))
                }
            }
            GlassCta(
                prompt = LandingCopy.PROMPT,
                onPrompt = if (pager.currentPage < 2) ({ scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } }) else null,
                onStart = done,
            )
        }
    }
}

/** The hero "glass" pill: prompt text on the left, white "Bắt đầu ngay" button on the right. */
@Composable private fun GlassCta(prompt: String, onPrompt: (() -> Unit)?, onStart: () -> Unit) {
    val glass = Brush.linearGradient(listOf(Color.White.copy(alpha = .2f), Color.White.copy(alpha = .1f), Color.White.copy(alpha = .15f)))
    Row(Modifier.widthIn(max = 440.dp).fillMaxWidth().height(52.dp).webShadow(PillShape, 10.dp, 36.dp, Color.Black.copy(alpha = .38f))
        .clip(PillShape).background(LandingBg).background(glass).border(BorderStroke(1.dp, Color.White.copy(alpha = .16f)), PillShape)
        .padding(start = 20.dp, end = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(prompt, Modifier.weight(1f).alpha(if (onPrompt != null) 1f else .4f)
            .then(if (onPrompt != null) Modifier.clickable(role = Role.Button, onClick = onPrompt) else Modifier).padding(vertical = 8.dp),
            color = Color.White.copy(alpha = .8f), fontFamily = Inter, fontSize = 15.sp, maxLines = 1)
        Box(Modifier.height(42.dp).clip(PillShape).background(Paper).clickable(role = Role.Button, onClick = onStart).padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center) {
            Text(LandingCopy.CTA, color = LandingBg, fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 15.sp)
        }
    }
}

/** Space the fixed navbar (top) and the dots + glass pill (bottom) take over the slides. */
private val SlideTop = 64.dp
private val SlideBottom = 120.dp

@Composable private fun HeroSlide() {
    Box(Modifier.fillMaxSize()) {
        Image(painterResource(Res.drawable.landing_hands), LandingCopy.IMAGE_ALT, Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
            alignment = androidx.compose.ui.BiasAlignment(.24f, 0f))
        // Mobile hero overlay: linear-gradient(to bottom, rgba(17,17,17,.55) 0%, rgba(17,17,17,.75) 55%, #111 100%)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to LandingBg.copy(alpha = .55f), .55f to LandingBg.copy(alpha = .75f), 1f to LandingBg)))
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = SlideBottom + 16.dp)) {
            Text(LandingCopy.EYEBROW, color = Paper, fontFamily = Inter, fontSize = 18.sp, lineHeight = 18.sp)
            Text(LandingCopy.TITLE, Modifier.padding(top = 12.dp).semantics { heading() }, color = LandingRed, fontFamily = Inter,
                fontWeight = FontWeight.ExtraBold, fontSize = 60.sp, lineHeight = 60.sp, letterSpacing = (-0.02).em, maxLines = 1)
            Text(LandingCopy.DESCRIPTION, Modifier.padding(top = 16.dp), color = Paper.copy(alpha = .9f), fontFamily = Inter,
                fontSize = scaledSp(16f), lineHeight = scaledSp(24f))
        }
    }
}

@Composable private fun FramePill(text: String) {
    Box(Modifier.height(32.dp).clip(PillShape).background(FramePillBg).padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
        Text(text, color = Color(0xFFE8E8E8), fontFamily = Inter, fontSize = 14.sp, lineHeight = 14.sp)
    }
}

@Composable private fun SlideColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding()
        .padding(start = 20.dp, end = 20.dp, top = SlideTop + 24.dp, bottom = SlideBottom + 8.dp), content = content)
}

@Composable private fun SlideTitle(text: String) {
    Text(text, Modifier.padding(top = 20.dp).semantics { heading() }, color = Paper, fontFamily = Inter, fontWeight = FontWeight.Bold,
        fontSize = 30.sp, lineHeight = 33.sp, letterSpacing = (-0.02).em)
}

private val stripes = Brush.horizontalGradient(0f to Color(0xFF333333), .16f to Color(0xFF202020), .34f to Color(0xFF2C2C2C),
    .52f to Color(0xFF151515), .72f to Color(0xFF262626), 1f to Color(0xFF363636))

@Composable private fun ProblemSlide() {
    SlideColumn {
        FramePill(LandingCopy.PROBLEM_LABEL)
        SlideTitle(LandingCopy.PROBLEM_TITLE)
        Image(painterResource(Res.drawable.hero_illustration), null, Modifier.padding(top = 20.dp).fillMaxWidth().height(170.dp)
            .clip(RoundedCornerShape(20.dp)).background(Paper), contentScale = ContentScale.Fit)
        Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LandingCopy.problems.forEachIndexed { index, (icon, title, text) ->
                Box(Modifier.fillMaxWidth().background(stripes).border(2.dp, Color(0xFFE9E9E9)).padding(18.dp)) {
                    Text((index + 1).toString().padStart(2, '0'), Modifier.align(Alignment.TopEnd), color = Paper.copy(alpha = .12f), fontFamily = Inter,
                        fontWeight = FontWeight.ExtraBold, fontSize = 32.sp, lineHeight = 32.sp)
                    Column {
                        Box(Modifier.size(44.dp).clip(CircleShape).border(1.dp, Paper.copy(alpha = .25f), CircleShape), contentAlignment = Alignment.Center) {
                            Icon(icon, null, Modifier.size(22.dp), tint = LandingIconRed)
                        }
                        Text(title, Modifier.padding(top = 14.dp), color = Paper, fontFamily = Inter, fontWeight = FontWeight.Bold,
                            fontSize = scaledSp(20f), lineHeight = scaledSp(24f))
                        Text(text, Modifier.padding(top = 6.dp), color = Paper.copy(alpha = .7f), fontFamily = Inter,
                            fontSize = scaledSp(15f), lineHeight = scaledSp(23f))
                    }
                }
            }
        }
    }
}

@Composable private fun FeaturesSlide() {
    SlideColumn {
        FramePill(LandingCopy.FEATURES_LABEL)
        SlideTitle(LandingCopy.SOS_TITLE)
        Column(Modifier.padding(top = 12.dp)) {
            LandingCopy.sosLines.forEach { line ->
                Text(line, color = Paper.copy(alpha = .75f), fontFamily = Inter, fontSize = scaledSp(16f), lineHeight = scaledSp(25f))
            }
        }
        Row(Modifier.padding(top = 24.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            LandingCopy.sosIcons.forEach { (icon, label) ->
                Box(Modifier.size(64.dp).clip(CircleShape).border(1.5.dp, Paper.copy(alpha = .55f), CircleShape)
                    .semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
                    Icon(icon, null, Modifier.size(28.dp), tint = Paper.copy(alpha = .85f))
                }
            }
        }
        Column(Modifier.padding(top = 40.dp), verticalArrangement = Arrangement.spacedBy(32.dp)) {
            LandingCopy.features.forEach { (icon, title, points) ->
                Column {
                    Icon(icon, null, Modifier.size(28.dp), tint = Paper.copy(alpha = .8f))
                    Text(title, Modifier.padding(top = 12.dp), color = Paper, fontFamily = Inter, fontWeight = FontWeight.Bold,
                        fontSize = scaledSp(24f), lineHeight = scaledSp(28f), letterSpacing = (-0.01).em)
                    Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        points.forEach { point ->
                            Text(point, color = Paper.copy(alpha = .65f), fontFamily = Inter, fontSize = scaledSp(15f), lineHeight = scaledSp(22f))
                        }
                    }
                }
            }
        }
    }
}
