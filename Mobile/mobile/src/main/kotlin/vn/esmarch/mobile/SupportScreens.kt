package vn.esmarch.mobile

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.esmarch.platform.EmergencyActions
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min

// ---- Colors used only by the support screens (Tailwind values of the web components) ----
private val Success = Color(0xFF1E7D3A)
private val SuccessBorder = Color(0xFFCDEBD6)
private val SuccessSoft = Color(0xFFF1FBF4)
private val SuccessStrong = Color(0xFF1E9E4A)
private val Emerald600 = Color(0xFF059669)
private val Emerald700 = Color(0xFF047857)
private val Emerald800 = Color(0xFF065F46)
private val Emerald200 = Color(0xFFA7F3D0)
private val Blue600 = Color(0xFF2563EB)
private val CallBlue = Color(0xFF1A73E8)
private val CallBlueSoft = Color(0xFFF6F9FE)
private val ErrorRed = Color(0xFFB3261E)
private val WaveRed = Color(0x24EA5455) // rgba(234,84,85,.14)
private val BrandSoftBorder = Color(0xFFF5D0C8)
private val StepIdle = Color(0xFFF1F1F2)
/** rounded-xl of the web (1.4 x 1rem). */
internal val SupportFieldShape = RoundedCornerShape(22.4.dp)
private val SectionShape = CardShape

// ---- Shared form pieces (also used by AccountScreens.kt) ----

/** Field label: 14sp bold ink, a brand "*" when required. */
@Composable internal fun SupportFieldLabel(text: String, required: Boolean = false, optionalNote: String? = null) {
    val label = buildAnnotatedString {
        append(text)
        if (required) { pushStyle(SpanStyle(color = Brand)); append(" *"); pop() }
        if (optionalNote != null) { pushStyle(SpanStyle(color = Gray, fontWeight = FontWeight.Normal)); append(" $optionalNote"); pop() }
    }
    Text(label, color = Ink, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = scaledSp(14f), lineHeight = scaledSp(20f))
}

/** Muted 12sp hint under a field. */
@Composable internal fun SupportFieldHint(text: String, modifier: Modifier = Modifier, color: Color = Gray) {
    Text(text, modifier, color = color, fontFamily = Inter, fontSize = scaledSp(12f), lineHeight = scaledSp(16f))
}

/** The web text input: white, 1dp border that turns brand on focus, 44dp high (or a multi-line box). */
@Composable internal fun SupportTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    label: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    minHeight: Dp = 44.dp,
    shape: Shape = SupportFieldShape,
    enabled: Boolean = true,
    borderColor: Color = Line,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val style = TextStyle(color = Ink, fontFamily = Inter, fontSize = scaledSp(16f), lineHeight = scaledSp(24f))
    BasicTextField(
        value, onValueChange,
        modifier.fillMaxWidth().heightIn(min = minHeight).semantics { contentDescription = label },
        enabled = enabled, singleLine = singleLine, textStyle = style, interactionSource = source,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType), visualTransformation = visualTransformation,
        cursorBrush = SolidColor(Brand),
        decorationBox = { inner ->
            Box(Modifier.fillMaxWidth().heightIn(min = minHeight).clip(shape).background(if (enabled) Paper else GraySoft)
                .border(1.dp, if (focused) Brand else borderColor, shape)
                .padding(horizontal = 14.dp, vertical = if (singleLine) 10.dp else 12.dp),
                contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart) {
                if (value.isEmpty()) Text(placeholder, color = Gray, fontFamily = Inter, fontSize = scaledSp(16f), lineHeight = scaledSp(24f))
                inner()
            }
        },
    )
}

/** Compact pill button (shadcn Button h-11 rounded-full): brand filled or outline, wraps its content. */
@Composable internal fun SupportPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    outline: Boolean = false,
    enabled: Boolean = true,
    height: Dp = 44.dp,
    fontSize: Float = 15f,
    spinning: Boolean = false,
) {
    Row(modifier.heightIn(min = height).alpha(if (enabled) 1f else .5f).clip(PillShape)
        .background(if (outline) Paper else Brand).then(if (outline) Modifier.border(1.dp, Line, PillShape) else Modifier)
        .clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        val color = if (outline) Ink else Paper
        if (spinning) { SupportSpinner(color, 18.dp); Spacer(Modifier.width(8.dp)) }
        else if (icon != null) { Icon(icon, null, Modifier.size(18.dp), tint = color); Spacer(Modifier.width(8.dp)) }
        Text(text, color = color, fontFamily = Inter, fontWeight = if (outline) FontWeight.SemiBold else FontWeight.Bold,
            fontSize = scaledSp(fontSize), lineHeight = scaledSp(fontSize * 1.4f), textAlign = TextAlign.Center)
    }
}

/** Spinning LoaderCircle (lucide Loader2 + animate-spin). */
@Composable internal fun SupportSpinner(color: Color, size: Dp) {
    val transition = rememberInfiniteTransition(label = "spin")
    val angle by transition.animateFloat(0f, 360f, infiniteRepeatable(tween(1000, easing = LinearEasing)), label = "spinAngle")
    Icon(Lucide.LoaderCircle, null, Modifier.size(size).graphicsLayer { rotationZ = angle }, tint = color)
}

/** Brand-colored checkbox row with the label text (web: accent-[#da361a]). */
@Composable internal fun SupportCheckbox(checked: Boolean, onChange: (Boolean) -> Unit, text: String, enabled: Boolean = true) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(enabled = enabled, role = Role.Checkbox) { onChange(!checked) },
        verticalAlignment = Alignment.Top) {
        Checkbox(checked, null, Modifier.size(32.dp), enabled = enabled,
            colors = CheckboxDefaults.colors(checkedColor = Brand, uncheckedColor = InputLine, checkmarkColor = Paper))
        Spacer(Modifier.width(6.dp))
        Text(text, Modifier.weight(1f).padding(top = 6.dp), color = Ink, fontFamily = Inter, fontSize = scaledSp(14f), lineHeight = scaledSp(19f))
    }
}

/** Expanding rings of the SOS button (animate-sos-wave: scale .8 -> 1.35, fade out, 2.6s, staggered .85s). */
@Composable private fun WaveRings(color: Color, count: Int, calm: Boolean, modifier: Modifier) {
    val transition = rememberInfiniteTransition(label = "sosWave")
    val progress by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "sosWaveProgress")
    Canvas(modifier) {
        val radius = size.minDimension / 2
        repeat(count) { index ->
            if (calm) { drawCircle(color.copy(alpha = color.alpha * .5f), radius); return@repeat }
            val p = (progress + index * (850f / 2600f)) % 1f
            val eased = 1f - (1f - p) * (1f - p)
            drawCircle(color.copy(alpha = color.alpha * (1f - eased)), radius * (.8f + .55f * eased))
        }
    }
}

// ---- Persisted request (web: sessionStorage "sos-support-request") ----

private class SavedSupportRequest(context: Context) {
    private val prefs = context.getSharedPreferences("esmarch_support", Context.MODE_PRIVATE)
    fun load(): Pair<String, CreatedSupportRequest>? {
        val base = prefs.getString("base", null) ?: return null
        val id = prefs.getString("id", null) ?: return null
        val token = prefs.getString("token", null) ?: return null
        return base to CreatedSupportRequest(id, token, prefs.getInt("invited", 0), prefs.getString("expires", "") ?: "")
    }
    fun save(base: String, request: CreatedSupportRequest?) {
        prefs.edit {
            if (request == null) clear()
            else putString("base", base).putString("id", request.id).putString("token", request.token)
                .putInt("invited", request.invitedCount).putString("expires", request.expiresAt)
        }
    }
}

private fun hasLocationPermission(context: Context) =
    context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

private fun Location.isFresh() = SystemClock.elapsedRealtimeNanos() - elapsedRealtimeNanos <= SupportLogic.MAX_LOCATION_AGE_MS * 1_000_000

private object Phase {
    const val FORM = "form"; const val SENDING = "sending"; const val SEARCHING = "searching"; const val ACCEPTED = "accepted"
    const val ENDED = "ended"; const val NONE = "none"; const val DEMO = "demo"
}

/**
 * "Tìm người hỗ trợ gần bạn" (requester-screen.tsx + incident-report-fields.tsx). With a backend [endpoint] the form
 * creates an anonymous request (POST /api/support-requests), uploads the photos and polls the request every 3 s; without
 * one it runs the web demo (made-up nearby supporters and a simulated call). [onLocate] asks for the position.
 */
@Composable fun FindHelpersScreen(
    location: Location?,
    locating: Boolean,
    endpoint: String,
    calm: Boolean,
    onLocate: () -> Unit,
    onCall: () -> Unit,
    onFacilities: () -> Unit,
    onBecomeSupporter: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val saved = remember { SavedSupportRequest(context) }
    val demoMode = endpoint.isBlank() || !EmergencyActions.validEndpoint(endpoint)

    var phase by rememberSaveable { mutableStateOf(Phase.FORM) }
    var ended by rememberSaveable { mutableStateOf(RequesterCopy.ENDED_COMPLETED) }
    var phone by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var consent by rememberSaveable { mutableStateOf(false) }
    val photos = rememberSaveable(saver = listSaver({ it.toList() }, { it.toMutableStateList() })) { mutableStateListOf<String>() }
    var formError by rememberSaveable { mutableStateOf("") }
    var mediaNote by rememberSaveable { mutableStateOf("") }
    var noOneYet by rememberSaveable { mutableStateOf(false) }
    var demoLat by rememberSaveable { mutableDoubleStateOf(Double.NaN) }
    var demoLng by rememberSaveable { mutableDoubleStateOf(Double.NaN) }
    var active by remember { mutableStateOf(saved.load()) }
    var info by remember { mutableStateOf<RequesterState?>(null) }

    // Resume a request after the page was left (web: after a reload of the tab)
    LaunchedEffect(Unit) { if (active != null && phase == Phase.FORM) phase = Phase.SEARCHING }

    // Location: asked once when the page opens (web: useLivePosition); the state line follows the permission
    var asked by rememberSaveable { mutableStateOf(false) }
    var resumeTick by remember { mutableIntStateOf(0) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) resumeTick++ }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(Unit) { if (location == null && !locating) { asked = true; onLocate() } }
    val granted = remember(resumeTick, locating, location) { hasLocationPermission(context) }
    val fresh = location != null && location.isFresh()

    fun finish(reason: String) { saved.save("", null); active = null; ended = reason; phase = Phase.ENDED }
    fun apply(state: RequesterState) {
        info = state
        when (state.status) {
            "ACCEPTED" -> phase = Phase.ACCEPTED
            "COMPLETED" -> finish(RequesterCopy.ENDED_COMPLETED)
            "CANCELLED" -> finish(RequesterCopy.ENDED_CANCELLED)
        }
    }
    val live = phase == Phase.SEARCHING || phase == Phase.ACCEPTED
    // No realtime channel on the app: poll like the web fallback ("cập nhật mỗi 3 giây")
    LaunchedEffect(live, active?.second?.id) {
        val (base, request) = active ?: return@LaunchedEffect
        if (!live) return@LaunchedEffect
        while (isActive) {
            when (val result = SupportApi.state(base, request)) {
                is StateResult.Found -> apply(result.state)
                StateResult.Gone -> { finish(RequesterCopy.ENDED_EXPIRED); return@LaunchedEffect }
                StateResult.Error -> Unit
            }
            delay(SupportLogic.POLL_MS)
        }
    }
    LaunchedEffect(phase) {
        if (phase == Phase.SEARCHING) { delay(SupportLogic.NO_ONE_HINT_MS); noOneYet = true }
    }

    fun submit() {
        formError = ""
        SupportLogic.validate(fresh, phone, description, consent)?.let { error ->
            formError = error
            if (!fresh && !locating) { asked = true; onLocate() }
            return
        }
        val here = location ?: return
        if (demoMode) { demoLat = here.latitude; demoLng = here.longitude; phase = Phase.DEMO; return }
        phase = Phase.SENDING
        val base = endpoint.trim()
        val body = SupportLogic.createRequestBody(here.latitude, here.longitude, phone, description)
        scope.launch {
            when (val result = SupportApi.create(base, body)) {
                CreateResult.Network -> { phase = Phase.FORM; formError = RequesterCopy.NETWORK }
                is CreateResult.Failed -> if (result.status == 409) phase = Phase.NONE else {
                    phase = Phase.FORM
                    formError = if (result.status == 400 || result.status == 422) RequesterCopy.BAD_INPUT else RequesterCopy.NETWORK
                }
                is CreateResult.Created -> {
                    val created = result.request
                    saved.save(base, created)
                    active = base to created
                    info = RequesterState("OPEN", created.invitedCount, null)
                    noOneYet = false; mediaNote = ""
                    phase = Phase.SEARCHING
                    // Photos go up right after the request exists; invited supporters see them as they arrive
                    var failed = 0
                    for (uri in photos.toList()) {
                        val jpeg = SupportApi.compressPhoto(context, uri.toUri())
                        if (jpeg == null || !SupportApi.uploadPhoto(base, created, jpeg)) failed++
                    }
                    if (failed > 0) mediaNote = RequesterCopy.mediaFailed(failed)
                }
            }
        }
    }
    fun cancel() {
        val (base, request) = active ?: return
        scope.launch { SupportApi.cancel(base, request); finish(RequesterCopy.ENDED_CANCELLED) }
    }
    fun restart() {
        saved.save("", null); active = null; info = null
        demoLat = Double.NaN; demoLng = Double.NaN
        mediaNote = ""; noOneYet = false; phase = Phase.FORM
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 28.dp, bottom = 48.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            PageTitle(RequesterCopy.TITLE, Modifier.weight(1f).padding(end = 12.dp))
            Row(Modifier.webShadow(PillShape, 10.dp, 24.dp, Color(0x4DDA361A)).clip(PillShape).background(Brand)
                .clickable(role = Role.Button, onClick = onCall).padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(Lucide.Phone, null, Modifier.size(18.dp), tint = Paper)
                Spacer(Modifier.width(6.dp))
                Text("Gọi 115", color = Paper, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = scaledSp(16f))
            }
        }

        when (phase) {
            Phase.FORM, Phase.SENDING -> RequestForm(
                located = location != null, denied = asked && !granted && !locating, retryLocation = asked && granted && !locating && location == null,
                onLocate = { asked = true; onLocate() },
                phone = phone, onPhone = { phone = it.take(30) }, description = description, onDescription = { description = it.take(500) },
                photos = photos, consent = consent, onConsent = { consent = it }, error = formError,
                sending = phase == Phase.SENDING, demo = demoMode, onSubmit = ::submit,
            )
            Phase.DEMO -> if (!demoLat.isNaN()) Column(Modifier.padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                DemoNearbyResponders(demoLat, demoLng, calm)
                OutlinePillButton(RequesterCopy.DEMO_DONE, ::restart)
            }
            Phase.SEARCHING -> Searching(info, mediaNote, noOneYet, calm, onCall, onFacilities, ::cancel)
            Phase.ACCEPTED -> info?.responder?.let { responder ->
                Accepted(responder, { dial(context, responder.contactPhone) }, ::cancel)
            } ?: Searching(info, mediaNote, noOneYet, calm, onCall, onFacilities, ::cancel)
            Phase.ENDED -> ResultCard(ended) { SupportPill(RequesterCopy.AGAIN, ::restart) }
            Phase.NONE -> ResultCard(RequesterCopy.NONE, RequesterCopy.NONE_HINT) {
                SupportPill("Gọi 115", onCall)
                SupportPill(RequesterCopy.FACILITIES, onFacilities, outline = true)
                SupportPill(RequesterCopy.RETRY, { phase = Phase.FORM }, outline = true)
            }
        }

        HorizontalDivider(Modifier.padding(top = 32.dp), thickness = 1.dp, color = Line)
        val prompt = buildAnnotatedString {
            append(RequesterCopy.HELPER_PROMPT + " ")
            withLink(LinkAnnotation.Clickable("supporter", TextLinkStyles(SpanStyle(color = Brand, fontWeight = FontWeight.Bold))) { onBecomeSupporter() }) {
                append(RequesterCopy.HELPER_LINK)
            }
        }
        Text(prompt, Modifier.padding(top = 16.dp), color = Gray, fontFamily = Inter, fontSize = scaledSp(14f), lineHeight = scaledSp(20f))
    }
}

private fun dial(context: Context, phone: String) {
    EmergencyActions.launch(context, Intent(Intent.ACTION_DIAL, ("tel:" + SupportLogic.cleanPhone(phone)).toUri()))
}

@Composable private fun RequestForm(
    located: Boolean, denied: Boolean, retryLocation: Boolean, onLocate: () -> Unit,
    phone: String, onPhone: (String) -> Unit, description: String, onDescription: (String) -> Unit,
    photos: MutableList<String>, consent: Boolean, onConsent: (Boolean) -> Unit, error: String,
    sending: Boolean, demo: Boolean, onSubmit: () -> Unit,
) {
    Column(Modifier.padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        // Location state line (green when located, brand when denied)
        Row(verticalAlignment = Alignment.CenterVertically) {
            val color = when { located -> Success; denied -> Brand; else -> Gray }
            Icon(Lucide.MapPin, null, Modifier.size(16.dp), tint = color)
            Spacer(Modifier.width(6.dp))
            Text(when { located -> RequesterCopy.LOCATED; denied -> RequesterCopy.LOCATION_DENIED; else -> RequesterCopy.LOCATING },
                Modifier.weight(1f, fill = false), color = color, fontFamily = Inter, fontSize = scaledSp(14f), lineHeight = scaledSp(20f))
            if (denied || retryLocation) {
                Spacer(Modifier.width(8.dp))
                Text(RequesterCopy.RETRY, Modifier.clip(PillShape).clickable(role = Role.Button, onClick = onLocate).padding(horizontal = 6.dp, vertical = 4.dp),
                    color = Brand, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = scaledSp(14f))
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SupportFieldLabel(RequesterCopy.PHONE, required = true)
            SupportTextField(phone, onPhone, "0901 234 567", RequesterCopy.PHONE, keyboardType = KeyboardType.Phone, enabled = !sending)
            SupportFieldHint(RequesterCopy.PHONE_HINT)
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SupportFieldLabel(RequesterCopy.DESCRIPTION_LEGEND, required = true)
            SupportFieldHint(RequesterCopy.DESCRIPTION_REQUIRED, Modifier.offset(y = (-4).dp))
            SupportTextField(description, onDescription, RequesterCopy.DESCRIPTION_PLACEHOLDER, RequesterCopy.DESCRIPTION_LEGEND,
                singleLine = false, minHeight = 96.dp, enabled = !sending)
        }

        PhotoPicker(photos, enabled = !sending)

        SupportCheckbox(consent, onConsent, RequesterCopy.CONSENT, enabled = !sending)

        if (error.isNotEmpty()) Text(error, Modifier.semantics { liveRegion = LiveRegionMode.Assertive }, color = Brand, fontFamily = Inter,
            fontWeight = FontWeight.SemiBold, fontSize = scaledSp(14f), lineHeight = scaledSp(20f))
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).alpha(if (sending) .5f else 1f).clip(PillShape).background(Brand)
            .clickable(enabled = !sending, role = Role.Button, onClick = onSubmit).padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (sending) SupportSpinner(Paper, 20.dp) else Icon(Lucide.HandHeart, null, Modifier.size(20.dp), tint = Paper)
            Spacer(Modifier.width(8.dp))
            Text(if (demo) RequesterCopy.DEMO_START else RequesterCopy.SEND, color = Paper, fontFamily = Inter, fontWeight = FontWeight.Bold,
                fontSize = scaledSp(16f), lineHeight = scaledSp(22f), textAlign = TextAlign.Center)
        }
    }
}

/** "Ảnh hiện trường": Android photo picker, up to [SupportLogic.MAX_PHOTOS] thumbnails with a remove button. */
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun PhotoPicker(photos: MutableList<String>, enabled: Boolean) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(SupportLogic.MAX_PHOTOS)) { uris ->
        val room = SupportLogic.MAX_PHOTOS - photos.size
        uris.map { it.toString() }.filter { it !in photos }.take(max(0, room)).forEach { photos.add(it) }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SupportFieldLabel("Ảnh hiện trường", optionalNote = "(không bắt buộc)")
        val canAdd = enabled && photos.size < SupportLogic.MAX_PHOTOS
        Row(Modifier.heightIn(min = 44.dp).alpha(if (canAdd) 1f else .5f).clip(PillShape).background(Paper).border(1.dp, Line, PillShape)
            .clickable(enabled = canAdd, role = Role.Button) {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Lucide.ImagePlus, null, Modifier.size(16.dp), tint = Ink)
            Spacer(Modifier.width(8.dp))
            Text(RequesterCopy.ADD_PHOTO, color = Ink, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = scaledSp(14f))
        }
        if (photos.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            photos.toList().forEachIndexed { index, uri ->
                PhotoThumb(uri, "${RequesterCopy.PHOTO} ${index + 1}", enabled) { photos.remove(uri) }
            }
        }
        SupportFieldHint(RequesterCopy.photoLimit(SupportLogic.MAX_PHOTOS))
    }
}

@Composable private fun PhotoThumb(uri: String, label: String, enabled: Boolean, onRemove: () -> Unit) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(null, uri) {
        value = withContext(Dispatchers.IO) { runCatching { SupportApi.decodeSampled(context, uri.toUri(), 192)?.asImageBitmap() }.getOrNull() }
    }
    val shape = SupportFieldShape
    Box(Modifier.size(96.dp).clip(shape).border(1.dp, Line, shape).background(GraySoft)) {
        bitmap?.let { Image(it, label, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        if (enabled) Box(Modifier.align(Alignment.TopEnd).padding(4.dp).size(24.dp).clip(CircleShape).background(Color.Black.copy(alpha = .6f))
            .clickable(role = Role.Button, onClickLabel = RequesterCopy.REMOVE_PHOTO, onClick = onRemove)
            .semantics { contentDescription = "${RequesterCopy.REMOVE_PHOTO} ${label.removePrefix(RequesterCopy.PHOTO).trim()}" },
            contentAlignment = Alignment.Center) {
            Icon(Lucide.X, null, Modifier.size(14.dp), tint = Paper)
        }
    }
}

/** The SOS button with spreading waves, "Đang tìm người hỗ trợ…", the invited count and the cancel button. */
@Composable private fun Searching(
    info: RequesterState?, mediaNote: String, noOneYet: Boolean, calm: Boolean,
    onCall: () -> Unit, onFacilities: () -> Unit, onCancel: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(top = 24.dp).padding(horizontal = 20.dp).semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.padding(vertical = 20.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val size = min(300f, maxWidth.value * .8f).dp
            Box(Modifier.size(size), contentAlignment = Alignment.Center) {
                WaveRings(WaveRed, 3, calm, Modifier.size(size * .72f))
                Box(Modifier.size(size * .62f).webShadow(CircleShape, 18.dp, 40.dp, SosRed.copy(alpha = .45f)).clip(CircleShape)
                    .background(sosGradient(with(LocalDensity.current) { (size * .62f).toPx() })),
                    contentAlignment = Alignment.Center) {
                    Text("SOS", color = Paper, fontFamily = Inter, fontWeight = FontWeight.Black, fontSize = 48.sp, letterSpacing = .04.em)
                }
            }
        }
        Text(RequesterCopy.SEARCHING, color = Ink, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = scaledSp(20f), textAlign = TextAlign.Center)
        Text(info?.let { RequesterCopy.invited(it.invitedCount) } ?: RequesterCopy.SENDING_SIGNAL, Modifier.padding(top = 6.dp),
            color = Gray, fontFamily = Inter, fontSize = scaledSp(15f), textAlign = TextAlign.Center)
        Text(RequesterCopy.POLLING, Modifier.padding(top = 4.dp), color = Gray.copy(alpha = .8f), fontFamily = Inter, fontSize = scaledSp(12f), textAlign = TextAlign.Center)
        if (mediaNote.isNotEmpty()) Text(mediaNote, Modifier.padding(top = 8.dp), color = ErrorRed, fontFamily = Inter, fontWeight = FontWeight.SemiBold,
            fontSize = scaledSp(14f), textAlign = TextAlign.Center)
        if (noOneYet) Column(Modifier.padding(top = 16.dp).fillMaxWidth().clip(SupportFieldShape).background(BrandSoft)
            .border(1.dp, BrandSoftBorder, SupportFieldShape).padding(14.dp)) {
            Text(RequesterCopy.NO_ONE_YET, color = Ink, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = scaledSp(14f), lineHeight = scaledSp(19f))
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SupportPill("Gọi 115", onCall, height = 34.dp, fontSize = 14f)
                SupportPill(RequesterCopy.FACILITIES, onFacilities, outline = true, height = 34.dp, fontSize = 14f)
            }
        }
        OutlinePillButton(RequesterCopy.CANCEL, onCancel, Modifier.padding(top = 20.dp))
    }
}

/** CSS linear-gradient(160deg, #e5484d, #f07b7b) over a square of [side] px. */
private fun sosGradient(side: Float): Brush {
    val angle = Math.toRadians(160.0)
    val dx = kotlin.math.sin(angle).toFloat(); val dy = -kotlin.math.cos(angle).toFloat()
    val half = side * (kotlin.math.abs(dx) + kotlin.math.abs(dy)) / 2
    val center = Offset(side / 2, side / 2)
    return Brush.linearGradient(listOf(SosRed, SosPink), start = center - Offset(dx, dy) * half, end = center + Offset(dx, dy) * half)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable private fun Accepted(responder: SupportResponder, onDial: () -> Unit, onCancel: () -> Unit) {
    val shape = SectionShape
    Column(Modifier.padding(top = 24.dp).fillMaxWidth().clip(shape).background(SuccessSoft).border(1.dp, SuccessBorder, shape).padding(18.dp)
        .semantics { liveRegion = LiveRegionMode.Polite }) {
        Text(RequesterCopy.ACCEPTED, color = Success, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = scaledSp(14f))
        Text(responder.displayName, Modifier.padding(top = 4.dp), color = Ink, fontFamily = Inter, fontWeight = FontWeight.Black, fontSize = scaledSp(24f))
        Text(responder.distanceMeters?.let { RequesterCopy.distance(SupportLogic.formatDistance(it)) } ?: RequesterCopy.ON_THE_WAY,
            Modifier.padding(top = 4.dp), color = Gray, fontFamily = Inter, fontSize = scaledSp(15f))
        FlowRow(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (responder.contactPhone.isNotBlank())
                SupportPill("${RequesterCopy.CALL_RESPONDER} ${SupportLogic.formatPhone(responder.contactPhone)}", onDial, icon = Lucide.Phone)
            SupportPill(RequesterCopy.CANCEL, onCancel, outline = true)
        }
    }
}

/** White rounded-2xl box with a centered title, an optional hint and actions (ended / nobody ready). */
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun ResultCard(title: String, hint: String? = null, actions: @Composable () -> Unit) {
    SurfaceCard(Modifier.padding(top = 24.dp).fillMaxWidth(), contentPadding = PaddingValues(24.dp), spacing = 0.dp) {
        Text(title, Modifier.fillMaxWidth(), color = Ink, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = scaledSp(20f),
            lineHeight = scaledSp(26f), textAlign = TextAlign.Center)
        if (hint != null) Text(hint, Modifier.fillMaxWidth().padding(top = 8.dp), color = Gray, fontFamily = Inter, fontSize = scaledSp(15f),
            lineHeight = scaledSp(21f), textAlign = TextAlign.Center)
        FlowRow(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(10.dp)) { actions() }
    }
}

// ---- Demo (demo-nearby-responders-map.tsx + demo-call-flow.tsx), drawn as a radar instead of a map ----

@Composable private fun DemoNearbyResponders(latitude: Double, longitude: Double, calm: Boolean) {
    val nearest = remember(latitude, longitude) { SupportLogic.nearestDemoResponders(latitude, longitude, SupportLogic.DEMO_RESPONDER_COUNT) }
    var callingId by rememberSaveable { mutableIntStateOf(0) }
    val calling = nearest.firstOrNull { it.id == callingId }
    if (calling != null) { DemoCallFlow(latitude, longitude, nearest, calling, calm) { callingId = 0 }; return }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(Modifier.fillMaxWidth().clip(SectionShape).background(Paper).border(1.dp, Line, SectionShape)
            .semantics { contentDescription = "Bản đồ demo người hỗ trợ quanh bạn" }) {
            Box(Modifier.fillMaxWidth().height(340.dp)) {
                ResponderRadar(latitude, longitude, nearest, null, Modifier.fillMaxSize())
                Text("${SupportLogic.DEMO_RESPONDER_COUNT} người đang sẵn sàng giúp",
                    Modifier.padding(12.dp).clip(PillShape).background(Paper.copy(alpha = .95f)).border(1.dp, Emerald200, PillShape)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    color = Emerald800, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = scaledSp(12f))
            }
            Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                LegendDot(Emerald600, "Người hỗ trợ mô phỏng")
                LegendDot(Blue600, "Vị trí hiện tại")
            }
        }
        Column(Modifier.fillMaxWidth().clip(SectionShape).background(Paper).border(1.dp, Line, SectionShape).padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Text("Người hỗ trợ gần bạn", Modifier.semantics { heading() }, color = Ink, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = scaledSp(18f))
                    Text("Sẵn sàng hỗ trợ quanh bạn", Modifier.padding(top = 4.dp), color = Gray, fontFamily = Inter, fontSize = scaledSp(14f))
                }
                Text("GẦN BẠN", Modifier.clip(PillShape).background(BrandSoft).padding(horizontal = 10.dp, vertical = 4.dp),
                    color = Brand, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = scaledSp(12f))
            }
            // The web list scrolls inside a fixed-height panel
            Column(Modifier.padding(top = 20.dp).heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                nearest.forEachIndexed { index, responder -> ResponderRow(index, responder, calm) { callingId = responder.id } }
            }
        }
    }
}

@Composable private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(12.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(8.dp))
        Text(label, color = Ink, fontFamily = Inter, fontSize = scaledSp(12f))
    }
}

@Composable private fun ResponderRow(index: Int, responder: SupportLogic.DemoResponder, calm: Boolean, onCall: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(SupportFieldShape).background(Color(0xFFFFFDFC)).border(1.dp, Line, SupportFieldShape).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
            WaveRings(WaveRed, 2, calm, Modifier.size(40.dp))
            Box(Modifier.size(32.dp).clip(CircleShape).background(Emerald600), contentAlignment = Alignment.Center) {
                Icon(Lucide.UserRound, null, Modifier.size(16.dp), tint = Paper)
            }
            Box(Modifier.align(Alignment.BottomEnd).offset(4.dp, 4.dp).size(16.dp).clip(CircleShape).background(Paper).padding(1.dp)
                .clip(CircleShape).background(Brand), contentAlignment = Alignment.Center) {
                Text("${index + 1}", color = Paper, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 9.sp, lineHeight = 9.sp)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(responder.name, color = Ink, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = scaledSp(14f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(Emerald600))
                Spacer(Modifier.width(6.dp))
                Text("Sẵn sàng", color = Emerald700, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = scaledSp(12f))
            }
        }
        Column(Modifier.padding(horizontal = 8.dp), horizontalAlignment = Alignment.End) {
            Text(SupportLogic.formatDistance(responder.distanceMeters), color = Ink, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = scaledSp(14f))
            Text("cách bạn", color = Gray, fontFamily = Inter, fontSize = scaledSp(11f))
        }
        Row(Modifier.height(36.dp).clip(PillShape).background(Brand).clickable(role = Role.Button, onClick = onCall).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(Lucide.Phone, null, Modifier.size(14.dp), tint = Paper)
            Spacer(Modifier.width(6.dp))
            Text("Gọi ngay", color = Paper, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = scaledSp(12f))
        }
    }
}

/**
 * Non-map stand-in for the Mapbox demo map: the user ("Bạn", blue) at the center, the demo supporters (green, numbered
 * by distance) at their real bearing and scaled distance, rings every 500 m. With [highlight], only that supporter is
 * drawn, joined to the user by a dashed line.
 */
@Composable private fun ResponderRadar(
    latitude: Double, longitude: Double, responders: List<SupportLogic.DemoResponder>, highlight: SupportLogic.DemoResponder?, modifier: Modifier,
) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val small = TextStyle(color = Paper, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 10.sp)
    val strong = small.copy(fontWeight = FontWeight.Black)
    Canvas(modifier.background(Color(0xFFE8EFE8))) {
        val center = Offset(size.width / 2, size.height / 2)
        val markerPx = with(density) { 16.dp.toPx() }
        val maxMeters = max(1.0, responders.maxOf { it.distanceMeters })
        val radiusPx = min(size.width, size.height) / 2 - markerPx - 4f
        val pxPerMeter = radiusPx / maxMeters
        var ring = 500.0
        while (ring <= maxMeters + 1) {
            drawCircle(Emerald600.copy(alpha = .18f), (ring * pxPerMeter).toFloat(), center, style = Stroke(1.5f))
            ring += 500.0
        }
        val metersPerLng = 111_320.0 * cos(latitude * Math.PI / 180)
        fun point(r: SupportLogic.DemoResponder) = Offset(
            center.x + ((r.longitude - longitude) * metersPerLng * pxPerMeter).toFloat(),
            center.y - ((r.latitude - latitude) * 111_320.0 * pxPerMeter).toFloat(),
        )
        val shown = if (highlight != null) listOf(highlight) else responders
        if (highlight != null) drawLine(CallBlue, center, point(highlight), 4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f)))
        shown.forEach { responder ->
            val rank = responders.indexOf(responder) + 1
            val at = point(responder)
            drawCircle(Paper, markerPx, at)
            drawCircle(Emerald600, markerPx - 4f, at)
            val label = measurer.measure("$rank", small)
            drawText(label, topLeft = Offset(at.x - label.size.width / 2, at.y - label.size.height / 2))
        }
        val me = with(density) { 20.dp.toPx() }
        drawCircle(Paper, me, center)
        drawCircle(Blue600, me - 6f, center)
        val you = measurer.measure("Bạn", strong)
        drawText(you, topLeft = Offset(center.x - you.size.width / 2, center.y - you.size.height / 2))
    }
}

@Composable private fun DemoCallFlow(
    latitude: Double, longitude: Double, responders: List<SupportLogic.DemoResponder>, responder: SupportLogic.DemoResponder,
    calm: Boolean, onBack: () -> Unit,
) {
    var connected by rememberSaveable(responder.id) { mutableStateOf(false) }
    LaunchedEffect(responder.id) { if (!connected) { delay(SupportLogic.CONNECT_DELAY_MS); connected = true } }
    val distance = SupportLogic.formatDistance(responder.distanceMeters)
    if (!connected) {
        SurfaceCard(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, contentPadding = PaddingValues(horizontal = 20.dp, vertical = 56.dp),
            spacing = 0.dp) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(80.dp), contentAlignment = Alignment.Center) {
                    WaveRings(WaveRed, 2, calm, Modifier.size(80.dp))
                    Box(Modifier.size(56.dp).clip(CircleShape).background(Brand), contentAlignment = Alignment.Center) { SupportSpinner(Paper, 28.dp) }
                }
                Text("Đợi xíu, mình đang liên hệ người giúp nha.", Modifier.padding(top = 24.dp), color = Ink, fontFamily = Inter,
                    fontWeight = FontWeight.Black, fontSize = scaledSp(24f), lineHeight = scaledSp(30f), textAlign = TextAlign.Center)
                Text("Đang gọi ${responder.name} · cách bạn $distance", Modifier.padding(top = 8.dp), color = Gray, fontFamily = Inter,
                    fontSize = scaledSp(14f), textAlign = TextAlign.Center)
                SupportPill("Chọn người khác", onBack, Modifier.padding(top = 24.dp), icon = Lucide.ArrowLeft, outline = true)
            }
        }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        Column(Modifier.fillMaxWidth().clip(SectionShape).background(Paper).border(BorderStroke(2.dp, CallBlue), SectionShape).padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Lucide.PhoneCall, null, Modifier.size(14.dp), tint = CallBlue)
                Spacer(Modifier.width(6.dp))
                Text("ĐÃ KẾT NỐI", color = CallBlue, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = scaledSp(12f), letterSpacing = .03.em)
            }
            Text("${responder.name} đang tới chỗ bạn", Modifier.padding(top = 4.dp), color = Ink, fontFamily = Inter, fontWeight = FontWeight.Black,
                fontSize = scaledSp(24f), lineHeight = scaledSp(29f))
            Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // No directions service on the app: like the web before a route arrives, time is "—" and distance is straight-line
                CallStat("Thời gian đến", "—", CallBlue, Modifier.weight(1f))
                CallStat("Đường chim bay", distance, Ink, Modifier.weight(1f))
            }
            SupportPill("Chọn người khác", onBack, Modifier.padding(top = 16.dp), icon = Lucide.ArrowLeft, outline = true)
        }
        Box(Modifier.fillMaxWidth().height(300.dp).clip(SectionShape).border(1.dp, Line, SectionShape)) {
            ResponderRadar(latitude, longitude, responders, responder, Modifier.fillMaxSize())
        }
    }
}

@Composable private fun CallStat(label: String, value: String, valueColor: Color, modifier: Modifier) {
    Column(modifier.clip(SupportFieldShape).background(CallBlueSoft).padding(12.dp)) {
        Text(label, color = Gray, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = scaledSp(12f))
        Text(value, Modifier.padding(top = 4.dp), color = valueColor, fontFamily = Inter, fontWeight = FontWeight.Black, fontSize = scaledSp(24f))
    }
}

// ---- Supporter mode (/app/san-sang-ho-tro) ----

/** onboardingCopy and supportCopy.responder of FrontEnd/src/content/app.ts. */
private object SupporterCopy {
    const val TITLE = "Đăng ký làm người hỗ trợ"
    const val INTRO = "Người hỗ trợ nhận yêu cầu từ người cần giúp ở gần và đến tận nơi sơ cứu trong lúc chờ xe cấp cứu. Để bảo đảm an toàn cho người được giúp, chúng tôi chỉ nhận người đã học xong khóa sơ cứu của SOS NOW và được quản trị viên xác minh."
    const val CONDITIONS_TITLE = "Điều kiện đăng ký"
    val conditions = listOf(
        "Có tài khoản SOS NOW đã xác minh số điện thoại (số người cần giúp sẽ gọi lại).",
        "Hoàn thành tất cả khóa sơ cứu của SOS NOW: xem video từng bài và trả lời đúng hết câu hỏi kiểm tra.",
        "Cam kết chỉ nhận yêu cầu khi thực sự có thể đến giúp và giữ kín thông tin của người cần giúp.",
        "Được quản trị viên xác minh. Kết quả được gửi qua email bạn cung cấp khi đăng ký.",
    )
    const val SIGN_IN_TO_BEGIN = "Đăng nhập để bắt đầu"
    const val SIGN_IN_HINT = "Chưa có tài khoản? Bạn có thể tạo tài khoản bằng số điện thoại ở trang đăng nhập."
    const val STEP_COURSES = "Hoàn thành khóa sơ cứu"
    const val STEP_APPLY = "Gửi đăng ký"
    const val STEP_VERIFY = "Chờ xác minh"
    const val STATE_DONE = "Xong"
    const val STATE_CURRENT = "Đang ở bước này"
    const val STATE_NEXT = "Tiếp theo"
    const val COURSES_HINT = "Mỗi bài có video và bài kiểm tra 5 câu; trả lời đúng hết để hoàn thành bài."
    // App-only note: accounts (Supabase auth) are not on the app yet
    const val WEB_ONLY = "Đăng nhập, khóa học sơ cứu và xác minh người hỗ trợ hiện thực hiện trên trang web SOS NOW. Ứng dụng sẽ sớm hỗ trợ đăng nhập."
    const val WEB_ONLY_VERIFIED = "Bật sẵn sàng và nhận yêu cầu hiện thực hiện trên trang web SOS NOW. Ứng dụng sẽ sớm hỗ trợ chế độ này."
    // supportCopy.responder
    const val RESPONDER_TITLE = "Sẵn sàng hỗ trợ"
    const val OFF = "Chưa sẵn sàng"
    const val TURN_ON = "Bật sẵn sàng"
    const val LOCATION_PRIVACY = "Khi bật sẵn sàng, trang dùng vị trí của bạn để báo cho bạn những người cần giúp ở gần trước và cho bạn biết khoảng cách. Vị trí chỉ được lưu khi bạn đang sẵn sàng hoặc đang hỗ trợ, và bị xoá khi bạn tắt."
    const val INCOMING = "Yêu cầu trợ giúp"
    const val OFF_HINT = "Bật sẵn sàng để nhận yêu cầu."
}

/**
 * "Đăng ký làm người hỗ trợ" (supporter-onboarding.tsx, signed out) or, for a [verified] supporter, the layout of
 * responder-screen.tsx with its empty state. Sign-in, courses and verification happen on the website for now.
 */
@Composable fun SupporterScreen(verified: Boolean, onSignIn: () -> Unit, onCall: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 28.dp, bottom = 48.dp)) {
        PageTitle(if (verified) SupporterCopy.RESPONDER_TITLE else SupporterCopy.TITLE)
        if (verified) VerifiedEmpty() else SupporterIntro(onSignIn)
        Call115Footer(onCall, Modifier.padding(top = 32.dp))
    }
}

@Composable private fun WebOnlyNote(text: String) {
    Row(Modifier.fillMaxWidth().clip(SupportFieldShape).background(GraySoft).padding(14.dp), verticalAlignment = Alignment.Top) {
        Icon(Lucide.Info, null, Modifier.size(18.dp).padding(top = 1.dp), tint = Gray)
        Spacer(Modifier.width(10.dp))
        Text(text, color = Ink, fontFamily = Inter, fontSize = scaledSp(14f), lineHeight = scaledSp(20f))
    }
}

@Composable private fun SupporterIntro(onSignIn: () -> Unit) {
    Column(Modifier.padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(SupporterCopy.INTRO, color = Gray, fontFamily = Inter, fontSize = scaledSp(15f), lineHeight = scaledSp(24f))
        Column {
            Text(SupporterCopy.CONDITIONS_TITLE, Modifier.semantics { heading() }, color = Ink, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = scaledSp(15f))
            Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SupporterCopy.conditions.forEachIndexed { index, condition ->
                    Row(verticalAlignment = Alignment.Top) {
                        Box(Modifier.size(22.dp).clip(CircleShape).background(Brand), contentAlignment = Alignment.Center) {
                            Text("${index + 1}", color = Paper, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 12.sp)
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(condition, Modifier.weight(1f), color = Ink, fontFamily = Inter, fontSize = scaledSp(14f), lineHeight = scaledSp(21.7f))
                    }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SupportPill(SupporterCopy.SIGN_IN_TO_BEGIN, onSignIn, icon = Lucide.LogIn)
            SupportFieldHint(SupporterCopy.SIGN_IN_HINT)
        }
        WebOnlyNote(SupporterCopy.WEB_ONLY)
        // The three steps of supporter-onboarding.tsx; the first one starts after signing in
        Column {
            HorizontalDivider(thickness = 1.dp, color = Line)
            OnboardingStep(1, SupporterCopy.STEP_COURSES, current = true, hint = SupporterCopy.COURSES_HINT)
            HorizontalDivider(thickness = 1.dp, color = Line)
            OnboardingStep(2, SupporterCopy.STEP_APPLY, current = false)
            HorizontalDivider(thickness = 1.dp, color = Line)
            OnboardingStep(3, SupporterCopy.STEP_VERIFY, current = false)
            HorizontalDivider(thickness = 1.dp, color = Line)
        }
    }
}

@Composable private fun OnboardingStep(index: Int, title: String, current: Boolean, hint: String? = null) {
    Column(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(32.dp).clip(CircleShape).background(if (current) Brand else StepIdle), contentAlignment = Alignment.Center) {
                if (!current && index == 3) Icon(Lucide.Clock3, null, Modifier.size(16.dp), tint = Gray)
                else Text("$index", color = if (current) Paper else Gray, fontFamily = Inter, fontWeight = FontWeight.Black, fontSize = 14.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, color = if (current) Ink else Gray, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = scaledSp(16f))
                Text(if (current) SupporterCopy.STATE_CURRENT else SupporterCopy.STATE_NEXT, color = Gray, fontFamily = Inter, fontSize = scaledSp(12f))
            }
        }
        if (hint != null) SupportFieldHint(hint, Modifier.padding(top = 8.dp))
    }
}

@Composable private fun VerifiedEmpty() {
    Column(Modifier.padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(SupporterCopy.OFF, Modifier.weight(1f), color = Ink, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = scaledSp(18f))
            // Going available needs a signed-in session, which the app does not have yet
            SupportPill(SupporterCopy.TURN_ON, {}, icon = Lucide.Power, enabled = false)
        }
        WebOnlyNote(SupporterCopy.WEB_ONLY_VERIFIED)
        Text(SupporterCopy.LOCATION_PRIVACY, color = Gray, fontFamily = Inter, fontSize = scaledSp(14f), lineHeight = scaledSp(19f))
        Text(SupporterCopy.INCOMING, Modifier.padding(top = 12.dp).semantics { heading() }, color = Ink, fontFamily = Inter,
            fontWeight = FontWeight.Bold, fontSize = scaledSp(18f))
        Text(SupporterCopy.OFF_HINT, color = Gray, fontFamily = Inter, fontSize = scaledSp(14f))
    }
}
