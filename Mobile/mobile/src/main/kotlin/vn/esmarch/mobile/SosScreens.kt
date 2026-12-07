package vn.esmarch.mobile

import android.content.Context
import android.content.Intent
import android.location.Location
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.min
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import vn.esmarch.core.FirstAid
import vn.esmarch.core.Session
import vn.esmarch.platform.EmergencyActions
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

// SOS screen (FrontEnd/src/components/site/sos-screen.tsx) and nearby facilities screen
// (FrontEnd/src/components/site/facilities/facilities-screen.tsx); copy from FrontEnd/src/content/app.ts.

private object SosCopy {
    const val QUESTION = "Bạn đang gặp nguy hiểm?"
    const val HINT = "Nhấn nút bên dưới để gọi 115 và xem cơ sở y tế gần bạn nhất."
    const val BUTTON = "SOS"
    const val BUTTON_LABEL = "Gọi 115 ngay"
    const val NOTE = "Cuộc gọi đến 115 hoàn toàn miễn phí."
    const val FIND_HELPER = "Tìm người biết sơ cứu gần bạn"
    const val GUIDE_LINK = "Hướng dẫn sơ cứu ngay" // situationScreen.sosLink
}

private object FacilityCopy {
    const val TITLE = "Cơ sở y tế gần bạn"
    const val LOCATING = "Đang xác định vị trí của bạn…"
    const val LOCATED = "Đã xác định vị trí. Đây là các cơ sở y tế gần bạn nhất."
    const val FAILED = "Không lấy được vị trí, đang hiển thị các cơ sở gần trung tâm TP.HCM."
    const val RETRY = "Thử định vị lại"
    const val CALL_115 = "Gọi 115"
    const val CALL_NUMBER = "Gọi"
    const val DIRECTIONS = "Dẫn đường"
    const val EMERGENCY = "Có cấp cứu"
    const val HOURS_24 = "Trực 24/24"
    const val DISTANCE_NOTE = "đường chim bay"
    const val DISTANCE_ROAD = "theo đường đi"
    const val SOURCE = "Số điện thoại theo danh sách bệnh viện của Tổng lãnh sự quán Singapore tại TP.HCM (cập nhật 06/11/2025); vị trí theo OpenStreetMap. Khoảng cách theo đường đi (hoặc đường chim bay khi ngoài vùng bản đồ đường)."
    const val LOADING = "Đang tìm cơ sở y tế…"
    const val EMPTY = "Chưa có cơ sở nào trong danh mục. Hãy gọi 115."
    const val TRY_AGAIN = "Thử lại"
    const val LIST_LABEL = "Danh sách cơ sở y tế"
    const val DIALOG_TITLE = "Gọi cấp cứu 115?"
    const val DIALOG_TEXT = "Bạn sắp gọi đến tổng đài cấp cứu 115. Danh sách cơ sở y tế gần bạn vẫn hiện ở phía sau."
    const val DIALOG_CALL = "Gọi"
    const val DIALOG_CANCEL = "Hủy"
    // Mobile-only copy: the location card that stands in for the web map
    const val YOUR_LOCATION = "Vị trí của bạn"
    const val CITY_CENTER = "Trung tâm TP.HCM (chợ Bến Thành)"
    const val OFFLINE = "Đang dùng danh sách cơ sở y tế có sẵn trong ứng dụng (ngoại tuyến), khoảng cách theo đường chim bay."
    const val NO_DIALER = "Không có ứng dụng gọi điện trên máy này."
    const val NO_MAPS = "Không có ứng dụng bản đồ để dẫn đường."
}

private val WaveColor = Color(0x24EA5455) // rgba(234,84,85,.14)
private val ErrorText = Color(0xFF942025)
private val MapSurface = Color(0xFFEEF1EE)
private val PillGray = Color(0xFFF2F2F2)
private val HoursBg = Color(0xFFFFF4D6)
private val HoursText = Color(0xFF8A5A00)
/** CSS `ease-out`. */
private val EaseOut = CubicBezierEasing(0f, 0f, .58f, 1f)

/** True when the system animator duration scale is 0 (the Android counterpart of prefers-reduced-motion). */
@Composable private fun reducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

// ---- SOS ----

/**
 * The SOS page: the big SOS button (opens the facilities page with the 115 dialog), the 115 line, and links to the
 * step-by-step guide and to nearby helpers. A card to resume the active guide session sits above the links.
 */
@Composable fun SosScreen(
    session: Session?,
    onSos: () -> Unit,
    onGuide: () -> Unit,
    onHelpers: () -> Unit,
    onResume: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // w-[min(360px,86vw)], mt-[clamp(24px,5vh,48px)], mb-[clamp(16px,3vh,28px)]
        val circle = min(360.dp, maxWidth * .86f)
        val gapTop = (maxHeight * .05f).coerceIn(24.dp, 48.dp)
        val gapBottom = (maxHeight * .03f).coerceIn(16.dp, 28.dp)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 40.dp, bottom = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PageTitle(SosCopy.QUESTION, textAlign = TextAlign.Center)
            PageHint(SosCopy.HINT, Modifier.padding(top = 12.dp).widthIn(max = 460.dp), textAlign = TextAlign.Center)
            SosCircle(circle, onSos, Modifier.padding(top = gapTop, bottom = gapBottom))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Lucide.Phone, null, Modifier.size(20.dp), tint = Brand)
                Spacer(Modifier.width(8.dp))
                Text(SosCopy.BUTTON_LABEL, color = Brand, fontFamily = Inter, fontWeight = FontWeight.Bold,
                    fontSize = scaledSp(18f), lineHeight = scaledSp(28f))
            }
            Text(SosCopy.NOTE, Modifier.padding(top = 8.dp), color = Gray, fontFamily = Inter, fontSize = scaledSp(13f),
                lineHeight = scaledSp(19.5f), textAlign = TextAlign.Center)
            if (session != null) ResumeCard(session, onResume, Modifier.padding(top = 20.dp))
            DarkPillButton(SosCopy.GUIDE_LINK, onGuide, Modifier.padding(top = 24.dp), icon = Lucide.BookOpen)
            OutlinePillButton(SosCopy.FIND_HELPER, onHelpers, Modifier.padding(top = 12.dp), icon = Lucide.HandHeart)
        }
    }
}

/** The SOS circle: three wave rings (inset 14%) behind the round button (62% of the circle). */
@Composable private fun SosCircle(diameter: Dp, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val still = reducedMotion()
    Box(modifier.size(diameter), contentAlignment = Alignment.Center) {
        val ring = Modifier.fillMaxSize(.72f)
        if (still) {
            // motion-reduce: no animation, rings at half opacity
            repeat(3) { Box(ring.graphicsLayer { alpha = .5f }.clip(CircleShape).background(WaveColor)) }
        } else {
            // sos-wave: scale .8 -> 1.35 and opacity 1 -> 0 over 2.6 s ease-out, delays 0 / .85 / 1.7 s
            val transition = rememberInfiniteTransition("sosWave")
            listOf(0, 850, 1700).forEach { delay ->
                val progress by transition.animateFloat(0f, 1f,
                    infiniteRepeatable(tween(2600, easing = EaseOut), initialStartOffset = StartOffset(delay)), "wave$delay")
                Box(ring.graphicsLayer {
                    val scale = .8f + .55f * progress
                    scaleX = scale; scaleY = scale; alpha = 1f - progress
                }.clip(CircleShape).background(WaveColor))
            }
        }
        SosButton(diameter * .62f, still, onClick)
    }
}

/** linear-gradient(160deg, #e5484d, #f07b7b), shadow 0 18 40 rgba(229,72,77,.45), inset 0 -6 0 rgba(0,0,0,.08). */
@Composable private fun SosButton(diameter: Dp, still: Boolean, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .96f else 1f, tween(if (still) 0 else 150), label = "sosScale")
    Box(
        Modifier.size(diameter).graphicsLayer { scaleX = scale; scaleY = scale }
            .webShadow(CircleShape, 18.dp, 40.dp, SosRed.copy(alpha = .45f))
            .clip(CircleShape)
            .drawWithCache {
                // CSS gradient line for 160deg: direction (sin a, -cos a), length w|sin a| + h|cos a|
                val angle = Math.toRadians(160.0)
                val dx = sin(angle).toFloat(); val dy = -cos(angle).toFloat()
                val half = (size.width * abs(dx) + size.height * abs(dy)) / 2
                val center = Offset(size.width / 2, size.height / 2)
                val brush = Brush.linearGradient(listOf(SosRed, SosPink),
                    start = center - Offset(dx * half, dy * half), end = center + Offset(dx * half, dy * half))
                // Inset bottom shade: the circle minus itself moved up by 6dp
                val shift = 6.dp.toPx()
                val band = Path().apply {
                    op(Path().apply { addOval(Rect(Offset.Zero, size)) },
                        Path().apply { addOval(Rect(Offset(0f, -shift), size)) }, PathOperation.Difference)
                }
                onDrawBehind {
                    drawRect(brush)
                    drawPath(band, Color.Black.copy(alpha = .08f))
                }
            }
            .clickable(source, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = SosCopy.BUTTON_LABEL },
        contentAlignment = Alignment.Center,
    ) {
        Text(SosCopy.BUTTON, Modifier.clearAndSetSemantics {}, color = Paper, fontFamily = Inter, fontWeight = FontWeight.Black,
            fontSize = scaledSp(40f), lineHeight = scaledSp(40f), letterSpacing = .04.em)
    }
}

/** Small card to go back to the active step-by-step guide. */
@Composable private fun ResumeCard(session: Session, onResume: () -> Unit, modifier: Modifier = Modifier) {
    val title = FirstAid.find(session.scenarioId)?.title ?: return
    SurfaceCard(modifier.widthIn(max = 460.dp).fillMaxWidth(), onClick = onResume,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp), shape = RoundedCornerShape(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(BrandSoft), contentAlignment = Alignment.Center) {
                Icon(Lucide.BookOpenCheck, null, Modifier.size(20.dp), tint = Brand)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Tiếp tục hướng dẫn", color = Brand, fontFamily = Inter, fontWeight = FontWeight.Bold,
                    fontSize = scaledSp(13f), lineHeight = scaledSp(18f))
                Text("$title · Bước ${session.step + 1}", color = Ink, fontFamily = Inter, fontWeight = FontWeight.SemiBold,
                    fontSize = scaledSp(15f), lineHeight = scaledSp(21f))
            }
            Icon(Lucide.ChevronRight, null, Modifier.size(20.dp), tint = Gray)
        }
    }
}

// ---- Nearby facilities ----

private enum class LocateStatus { LOADING, READY, ERROR }

/**
 * Nearest medical facilities with their phone numbers and a directions button. [location], [locating] and
 * [locationFailed] come from the activity's location flow, which [onRequestLocation] starts (once on entry, again on
 * retry). [startWithCallDialog] opens the "Gọi cấp cứu 115?" dialog on entry (the web `?sos=1`); [onCallDialogShown]
 * clears that flag so going back to the page later does not open it again. [onCall] opens the dialer on 115.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable fun FacilitiesScreen(
    startWithCallDialog: Boolean,
    onCallDialogShown: () -> Unit,
    location: Location?,
    locating: Boolean,
    locationFailed: Boolean,
    endpoint: String,
    onRequestLocation: () -> Unit,
    onCall: () -> Unit,
    onNotice: (String) -> Unit,
) {
    val context = LocalContext.current
    var dialog by rememberSaveable { mutableStateOf(startWithCallDialog) }
    var requested by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (startWithCallDialog) onCallDialogShown()
        if (!requested) { requested = true; onRequestLocation() }
    }
    val status = when {
        locating -> LocateStatus.LOADING
        location != null -> LocateStatus.READY
        locationFailed -> LocateStatus.ERROR
        else -> LocateStatus.LOADING
    }
    // Wait for the location result, fall back to the city centre on failure (~11 m precision keeps the key stable)
    val searchPoint = when (status) {
        LocateStatus.READY -> location?.let { GeoPoint(round4(it.latitude), round4(it.longitude)) }
        LocateStatus.ERROR -> CityCenter
        LocateStatus.LOADING -> null
    }
    var result by remember { mutableStateOf<FacilitiesResult?>(null) }
    var loading by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    LaunchedEffect(searchPoint, endpoint, reload) {
        if (searchPoint == null) return@LaunchedEffect
        loading = true
        try { result = FacilitiesRepository.nearby(context, endpoint, searchPoint) } finally { loading = false }
    }
    val facilities = result?.facilities.orEmpty()

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 28.dp, bottom = 40.dp)) {
        item(key = "header") {
            Column {
                Text(FacilityCopy.TITLE, Modifier.semantics { heading() }, color = Ink, fontFamily = Inter, fontWeight = FontWeight.Black,
                    fontSize = scaledSp(26f), lineHeight = scaledSp(29.9f))
                LocationStatus(status, onRequestLocation, Modifier.padding(top = 8.dp))
                CallPill(Modifier.padding(top = 16.dp)) { dialog = true }
            }
        }
        item(key = "location") { LocationCard(status, searchPoint, result?.offline == true, Modifier.padding(top = 20.dp)) }
        item(key = "state") {
            Column {
                result?.error?.let { message ->
                    FlowRow(Modifier.padding(top = 12.dp).semantics { liveRegion = LiveRegionMode.Polite }, verticalArrangement = Arrangement.Center) {
                        Text(message, Modifier.align(Alignment.CenterVertically), color = ErrorText, fontFamily = Inter,
                            fontSize = scaledSp(13f), lineHeight = scaledSp(22.1f))
                        Box(Modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button) { reload++ }
                            .padding(horizontal = 12.dp, vertical = 4.dp), contentAlignment = Alignment.Center) {
                            Text(FacilityCopy.TRY_AGAIN, color = ErrorText, fontFamily = Inter, fontSize = scaledSp(13f),
                                textDecoration = TextDecoration.Underline)
                        }
                    }
                }
                val message = when {
                    loading || (result == null && status == LocateStatus.LOADING) -> FacilityCopy.LOADING
                    result != null && facilities.isEmpty() -> FacilityCopy.EMPTY
                    else -> null
                }
                if (message != null) Text(message, Modifier.padding(top = 12.dp).padding(12.dp).semantics { liveRegion = LiveRegionMode.Polite },
                    color = Gray, fontFamily = Inter, fontSize = scaledSp(14f), lineHeight = scaledSp(20f))
            }
        }
        itemsIndexed(facilities, key = { _, facility -> facility.id }) { index, facility ->
            FacilityCard(index, facility, Modifier.padding(top = 12.dp),
                onDial = { number -> if (!dial(context, number)) onNotice(FacilityCopy.NO_DIALER) },
                onDirections = { if (!openDirections(context, facility)) onNotice(FacilityCopy.NO_MAPS) })
        }
        item(key = "source") {
            Text(FacilityCopy.SOURCE, Modifier.padding(top = 20.dp), color = Gray, fontFamily = Inter,
                fontSize = scaledSp(12f), lineHeight = scaledSp(19.2f))
        }
    }

    if (dialog) Call115Dialog(onDismiss = { dialog = false }, onCall = { dialog = false; onCall() })
}

private fun round4(value: Double) = Math.round(value * 10_000) / 10_000.0

/** LocateFixed icon, the status text (brand when locating failed) and the "Thử định vị lại" pill. */
@Composable private fun LocationStatus(status: LocateStatus, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val color = if (status == LocateStatus.ERROR) Brand else Gray
    val text = when (status) {
        LocateStatus.LOADING -> FacilityCopy.LOCATING
        LocateStatus.READY -> FacilityCopy.LOCATED
        LocateStatus.ERROR -> FacilityCopy.FAILED
    }
    Column(modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
        Row {
            Icon(Lucide.LocateFixed, null, Modifier.padding(top = 2.dp).size(16.dp), tint = color)
            Spacer(Modifier.width(6.dp))
            Text(text, Modifier.weight(1f), color = color, fontFamily = Inter, fontSize = scaledSp(14f), lineHeight = scaledSp(20f))
        }
        if (status == LocateStatus.ERROR) {
            Text(FacilityCopy.RETRY, Modifier.padding(start = 22.dp, top = 6.dp).clip(PillShape).border(1.dp, color, PillShape)
                .clickable(role = Role.Button, onClick = onRetry).padding(horizontal = 10.dp, vertical = 4.dp),
                color = color, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = scaledSp(13f), lineHeight = scaledSp(18f))
        }
    }
}

/** Header "Gọi 115" button: brand pill, px 22 py 12, shadow 0 10 24 rgba(218,54,26,.3). */
@Composable private fun CallPill(modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(modifier.heightIn(min = 48.dp).webShadow(PillShape, 10.dp, 24.dp, Brand.copy(alpha = .3f)).clip(PillShape).background(Brand)
        .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 22.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(Lucide.Phone, null, Modifier.size(18.dp), tint = Paper)
        Spacer(Modifier.width(8.dp))
        Text(FacilityCopy.CALL_115, color = Paper, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = scaledSp(16f), lineHeight = scaledSp(24f))
    }
}

/** Stand-in for the web map: where the search starts from, and whether the list is the bundled offline one. */
@Composable private fun LocationCard(status: LocateStatus, point: GeoPoint?, offline: Boolean, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Row(modifier.fillMaxWidth().clip(shape).background(MapSurface).border(1.dp, Line, shape).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(Paper), contentAlignment = Alignment.Center) {
            Icon(if (status == LocateStatus.READY) Lucide.LocateFixed else Lucide.MapPin, null, Modifier.size(20.dp), tint = Brand)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            val (title, detail) = when {
                status == LocateStatus.READY && point != null ->
                    FacilityCopy.YOUR_LOCATION to String.format(Locale.US, "%.4f, %.4f", point.lat, point.lng)
                status == LocateStatus.ERROR -> FacilityCopy.CITY_CENTER to null
                else -> FacilityCopy.LOCATING to null
            }
            Text(title, color = Ink, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = scaledSp(14f), lineHeight = scaledSp(20f))
            if (detail != null) Text(detail, color = Gray, fontFamily = Inter, fontSize = scaledSp(13f), lineHeight = scaledSp(18f))
            if (offline) Text(FacilityCopy.OFFLINE, Modifier.padding(top = 4.dp), color = HoursText, fontFamily = Inter,
                fontSize = scaledSp(12f), lineHeight = scaledSp(17f))
        }
    }
}

@Composable private fun SmallPill(text: String, background: Color, color: Color, modifier: Modifier = Modifier) {
    Text(text, modifier.clip(PillShape).background(background).padding(horizontal = 10.dp, vertical = 3.dp), color = color,
        fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = scaledSp(12f), lineHeight = scaledSp(16f))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable private fun FacilityCard(index: Int, facility: Facility, modifier: Modifier, onDial: (String) -> Unit, onDirections: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(modifier.fillMaxWidth().clip(shape).background(Paper).border(1.dp, Line, shape).padding(horizontal = 18.dp, vertical = 16.dp)) {
        Row(Modifier.semantics(mergeDescendants = true) { heading() }) {
            Box(Modifier.size(26.dp).clip(CircleShape).background(BrandSoft), contentAlignment = Alignment.Center) {
                Text("${index + 1}", color = Brand, fontFamily = Inter, fontWeight = FontWeight.ExtraBold, fontSize = scaledSp(13f))
            }
            Spacer(Modifier.width(10.dp))
            Text(facility.name, Modifier.weight(1f), color = Ink, fontFamily = Inter, fontWeight = FontWeight.ExtraBold,
                fontSize = scaledSp(17f), lineHeight = scaledSp(22.95f))
        }
        Row(Modifier.padding(top = 8.dp)) {
            Icon(Lucide.MapPin, null, Modifier.padding(top = 3.dp).size(15.dp), tint = Gray)
            Spacer(Modifier.width(6.dp))
            Text(facility.address, color = Gray, fontFamily = Inter, fontSize = scaledSp(14f), lineHeight = scaledSp(20f))
        }
        FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (facility.hasEmergency) SmallPill(FacilityCopy.EMERGENCY, BrandSoft, Brand)
            val method = if (facility.distanceMethod == "ROAD") FacilityCopy.DISTANCE_ROAD else FacilityCopy.DISTANCE_NOTE
            SmallPill("${formatDistance(facility.distanceMeters?.toDouble())} · $method", PillGray, Ink)
        }
        // Each switchboard number has a "Gọi" button that opens the dialer
        Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            facility.phones.forEach { phone -> PhoneRow(facility, phone) { onDial(phone.number) } }
        }
        Row(Modifier.padding(top = 12.dp).clip(PillShape).border(1.dp, Line, PillShape).clickable(role = Role.Button, onClick = onDirections)
            .semantics(mergeDescendants = true) { contentDescription = "${FacilityCopy.DIRECTIONS} ${facility.name}" }
            .padding(horizontal = 14.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Lucide.Navigation, null, Modifier.size(14.dp), tint = Ink)
            Spacer(Modifier.width(6.dp))
            Text(FacilityCopy.DIRECTIONS, color = Ink, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = scaledSp(13f), lineHeight = scaledSp(18f))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable private fun PhoneRow(facility: Facility, phone: FacilityPhone, onDial: () -> Unit) {
    val formatted = formatPhone(phone.number)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Lucide.Phone, null, Modifier.size(14.dp), tint = Brand)
        Spacer(Modifier.width(6.dp))
        FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(buildAnnotatedString {
                append("${phone.label}: ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum")) { append(formatted) }
            }, Modifier.align(Alignment.CenterVertically), color = Ink, fontFamily = Inter, fontSize = scaledSp(14f), lineHeight = scaledSp(20f))
            if (phone.is24h) Text(FacilityCopy.HOURS_24, Modifier.align(Alignment.CenterVertically).clip(PillShape).background(HoursBg)
                .padding(horizontal = 8.dp, vertical = 1.dp), color = HoursText, fontFamily = Inter, fontStyle = FontStyle.Normal,
                fontSize = scaledSp(11f), lineHeight = scaledSp(15f))
        }
        Spacer(Modifier.width(6.dp))
        Row(Modifier.webShadow(PillShape, 6.dp, 14.dp, Brand.copy(alpha = .25f)).clip(PillShape).background(Brand)
            .clickable(role = Role.Button, onClick = onDial)
            .semantics(mergeDescendants = true) { contentDescription = "${FacilityCopy.CALL_NUMBER} ${phone.label} ${facility.name}: $formatted" }
            .padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Lucide.Phone, null, Modifier.size(14.dp), tint = Paper)
            Spacer(Modifier.width(6.dp))
            Text(FacilityCopy.CALL_NUMBER, color = Paper, fontFamily = Inter, fontWeight = FontWeight.SemiBold,
                fontSize = scaledSp(13f), lineHeight = scaledSp(13f))
        }
    }
}

/** "Gọi cấp cứu 115?" with Hủy / Gọi (facilities-screen.tsx dialog); on the phone "Gọi" opens the dialer. */
@Composable private fun Call115Dialog(onDismiss: () -> Unit, onCall: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val shape = RoundedCornerShape(20.dp)
        Column(
            Modifier.padding(horizontal = 16.dp).widthIn(max = 400.dp).fillMaxWidth()
                .webShadow(shape, 24.dp, 60.dp, Color.Black.copy(alpha = .25f)).clip(shape).background(Paper)
                .padding(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(60.dp).clip(CircleShape).background(BrandSoft), contentAlignment = Alignment.Center) {
                Icon(Lucide.Phone, null, Modifier.size(26.dp), tint = Brand)
            }
            Text(FacilityCopy.DIALOG_TITLE, Modifier.padding(top = 14.dp).semantics { heading() }, color = Ink, fontFamily = Inter,
                fontWeight = FontWeight.Black, fontSize = scaledSp(24f), lineHeight = scaledSp(28.8f), textAlign = TextAlign.Center)
            Text(FacilityCopy.DIALOG_TEXT, Modifier.padding(top = 10.dp), color = Gray, fontFamily = Inter,
                fontSize = scaledSp(15f), lineHeight = scaledSp(23.25f), textAlign = TextAlign.Center)
            Row(Modifier.padding(top = 22.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DialogButton(FacilityCopy.DIALOG_CANCEL, null, Modifier.weight(1f).border(2.dp, Line, PillShape), Paper, Ink, onDismiss)
                DialogButton(FacilityCopy.DIALOG_CALL, Lucide.Phone, Modifier.weight(1f), Brand, Paper, onCall)
            }
        }
    }
}

@Composable private fun DialogButton(text: String, icon: ImageVector?, modifier: Modifier, background: Color, color: Color, onClick: () -> Unit) {
    Row(modifier.heightIn(min = 48.dp).clip(PillShape).background(background).clickable(role = Role.Button, onClick = onClick)
        .padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        if (icon != null) { Icon(icon, null, Modifier.size(18.dp), tint = color); Spacer(Modifier.width(8.dp)) }
        Text(text, color = color, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = scaledSp(16f), lineHeight = scaledSp(24f))
    }
}

// ---- Intents ----

private fun dial(context: Context, number: String): Boolean =
    EmergencyActions.launch(context, Intent(Intent.ACTION_DIAL, ("tel:" + Uri.encode(number)).toUri()))

/** Turn-by-turn navigation by motorbike in Google Maps, else any map app, else Google Maps on the web. */
private fun openDirections(context: Context, facility: Facility): Boolean {
    val destination = "${facility.latitude},${facility.longitude}"
    return EmergencyActions.launch(context, Intent(Intent.ACTION_VIEW, "google.navigation:q=$destination&mode=l".toUri())
            .setPackage("com.google.android.apps.maps")) ||
        EmergencyActions.launch(context, Intent(Intent.ACTION_VIEW, "geo:$destination?q=$destination(${Uri.encode(facility.name)})".toUri())) ||
        EmergencyActions.launch(context, Intent(Intent.ACTION_VIEW,
            "https://www.google.com/maps/dir/?api=1&destination=$destination&travelmode=two-wheeler".toUri()))
}
