package vn.esmarch.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

// ---- Brand tokens (FrontEnd/src/app/globals.css) ----
val Brand = Color(0xFFDA361A)
val BrandDark = Color(0xFFB92D14)
val BrandSoft = Color(0xFFFDF0ED)
val BrandYellow = Color(0xFFF1BB2E)
val Ink = Color(0xFF2A2929)
val TextStrong = Color(0xFF111111)
val Gray = Color(0xFF5F5F5F)
val GraySoft = Color(0xFFF6F6F6)
val Line = Color(0xFFECECEC)
val Paper = Color(0xFFFFFFFF)
/** Inactive icon color of the bottom navigation bar. */
val NavGray = Color(0xFF6B6B6B)
/** SOS button gradient (sos-screen.tsx: linear-gradient(160deg, #e5484d, #f07b7b)). */
val SosRed = Color(0xFFE5484D)
val SosPink = Color(0xFFF07B7B)
/** shadcn `--input` border color of form fields. */
val InputLine = Color(0xFFDCDCDC)

/** Inter, the single font of the web app (static instances of Inter 4, latin + vietnamese subset). */
val Inter: FontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_extrabold, FontWeight.ExtraBold),
    Font(R.font.inter_black, FontWeight.Black),
)

// ---- Shapes (web --radius is 1rem: rounded-lg 16, rounded-2xl 28.8, rounded-full) ----
val PillShape = RoundedCornerShape(percent = 50)
val CardShape = RoundedCornerShape(28.8.dp)
val FieldShape = RoundedCornerShape(16.dp)

/** CSS-like `box-shadow: 0 <y> <blur> <color>` drawn outside [shape]. */
fun Modifier.webShadow(shape: Shape, y: Dp, blur: Dp, color: Color): Modifier =
    dropShadow(shape, Shadow(radius = blur, color = color, offset = DpOffset(0.dp, y)))

/** Text scale of the "large text" setting (1.18 when on); the components below multiply their font sizes by it. */
val LocalTextScale = staticCompositionLocalOf { 1f }

/** [size] in sp, scaled by [LocalTextScale]. */
@Composable fun scaledSp(size: Float) = (size * LocalTextScale.current).sp

private fun TextStyle.inter(scale: Float = 1f) =
    copy(fontFamily = Inter, fontSize = fontSize * scale, lineHeight = lineHeight * scale)

@Composable fun EsmarchTheme(large: Boolean = false, content: @Composable () -> Unit) {
    val factor = if (large) 1.18f else 1f
    val typography = remember(factor) {
        val base = Typography()
        base.copy(
            displayLarge = base.displayLarge.inter(), displayMedium = base.displayMedium.inter(), displaySmall = base.displaySmall.inter(),
            headlineLarge = base.headlineLarge.inter(), headlineMedium = base.headlineMedium.inter(), headlineSmall = base.headlineSmall.inter(),
            titleLarge = base.titleLarge.inter(factor), titleMedium = base.titleMedium.inter(factor), titleSmall = base.titleSmall.inter(factor),
            bodyLarge = base.bodyLarge.inter(factor), bodyMedium = base.bodyMedium.inter(factor), bodySmall = base.bodySmall.inter(factor),
            labelLarge = base.labelLarge.inter(factor), labelMedium = base.labelMedium.inter(factor), labelSmall = base.labelSmall.inter(factor),
        )
    }
    // shadcn tokens of the web mapped onto Material3 roles
    val colors = lightColorScheme(
        primary = Brand, onPrimary = Paper, primaryContainer = BrandSoft, onPrimaryContainer = BrandDark,
        secondary = BrandYellow, onSecondary = Ink, secondaryContainer = BrandSoft, onSecondaryContainer = BrandDark,
        tertiary = Ink, onTertiary = Paper,
        background = Paper, onBackground = Ink, surface = Paper, onSurface = Ink,
        surfaceVariant = GraySoft, onSurfaceVariant = Gray, surfaceTint = Paper,
        surfaceContainerLowest = Paper, surfaceContainerLow = Paper, surfaceContainer = Paper,
        surfaceContainerHigh = GraySoft, surfaceContainerHighest = GraySoft,
        inverseSurface = Ink, inverseOnSurface = Paper, inversePrimary = BrandSoft,
        outline = Line, outlineVariant = Line, error = BrandDark, onError = Paper,
        errorContainer = BrandSoft, onErrorContainer = BrandDark, scrim = Color.Black,
    )
    MaterialTheme(colorScheme = colors, typography = typography) {
        CompositionLocalProvider(LocalContentColor provides Ink, LocalTextScale provides factor, content = content)
    }
}

// ---- Page text (app-page.tsx / sos-screen.tsx) ----

/** Web page h1: font-black, ink, 1.15 line height, -.01em tracking. */
@Composable fun PageTitle(text: String, modifier: Modifier = Modifier, textAlign: TextAlign = TextAlign.Start) {
    Text(text, modifier.semantics { heading() }, color = Ink, fontFamily = Inter, fontWeight = FontWeight.Black,
        fontSize = scaledSp(28f), lineHeight = scaledSp(32.2f), letterSpacing = (-0.01).em, textAlign = textAlign)
}

/** Muted hint under a page title: 16sp, 1.55 line height. */
@Composable fun PageHint(text: String, modifier: Modifier = Modifier, textAlign: TextAlign = TextAlign.Start) {
    Text(text, modifier, color = Gray, fontFamily = Inter, fontSize = scaledSp(16f), lineHeight = scaledSp(24.8f), textAlign = textAlign)
}

// ---- Buttons ----

@Composable private fun PillContent(text: String, icon: ImageVector?, iconSize: Dp, weight: FontWeight, size: Int, color: Color) {
    if (icon != null) { Icon(icon, null, Modifier.size(iconSize), tint = color); Spacer(Modifier.width(8.dp)) }
    Text(text, color = color, fontFamily = Inter, fontWeight = weight, fontSize = scaledSp(size.toFloat()), lineHeight = scaledSp(size * 1.5f), textAlign = TextAlign.Center)
}

/** Dark pill (sos-screen.tsx link): ink background, white font-black text, rounded-full, shadow 0 10 24 rgba(0,0,0,.16). */
@Composable fun DarkPillButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    Row(modifier.heightIn(min = 48.dp).webShadow(PillShape, 10.dp, 24.dp, Color.Black.copy(alpha = .16f)).clip(PillShape)
        .background(Ink).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        PillContent(text, icon, 20.dp, FontWeight.Black, 16, Paper)
    }
}

/** Outline pill: white, 1dp line border, ink bold 15sp text, shadow 0 6 18 rgba(0,0,0,.06). */
@Composable fun OutlinePillButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    Row(modifier.heightIn(min = 44.dp).webShadow(PillShape, 6.dp, 18.dp, Color.Black.copy(alpha = .06f)).clip(PillShape)
        .background(Paper).border(1.dp, Line, PillShape).clickable(role = Role.Button, onClick = onClick)
        .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        PillContent(text, icon, 18.dp, FontWeight.Bold, 15, Ink)
    }
}

/** Primary brand button of the web screens (`Button` h-11 rounded-full font-bold), full width. */
@Composable fun BrandButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, enabled: Boolean = true) {
    Row(modifier.fillMaxWidth().heightIn(min = 48.dp).alpha(if (enabled) 1f else .5f).clip(PillShape).background(Brand)
        .clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        PillContent(text, icon, 18.dp, FontWeight.Bold, 16, Paper)
    }
}

// ---- Surfaces ----

/** White card: 1dp line border, rounded-2xl, soft shadow 0 8 24 rgba(0,0,0,.04). */
@Composable fun SurfaceCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    spacing: Dp = 10.dp,
    shape: Shape = CardShape,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.webShadow(shape, 8.dp, 24.dp, Color.Black.copy(alpha = .04f)).clip(shape).background(Paper)
        .border(1.dp, Line, shape).then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
        .padding(contentPadding), verticalArrangement = Arrangement.spacedBy(spacing), content = content)
}

/** Brand-soft pill ("Coming Soon"): brand bold 15sp text, .08em tracking. */
@Composable fun SoftPill(text: String, modifier: Modifier = Modifier, uppercase: Boolean = true) {
    Text(if (uppercase) text.uppercase() else text, modifier.clip(PillShape).background(BrandSoft).padding(horizontal = 18.dp, vertical = 6.dp),
        color = Brand, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = scaledSp(15f), letterSpacing = .08.em)
}

/** "Trong nguy hiểm tính mạng, hãy gọi ngay 115." with 115 as a bold brand link, above a top hairline. */
@Composable fun Call115Footer(onCall: () -> Unit, modifier: Modifier = Modifier, divider: Boolean = true, textAlign: TextAlign = TextAlign.Start) {
    val text = buildAnnotatedString {
        append("Trong nguy hiểm tính mạng, hãy gọi ngay ")
        withLink(LinkAnnotation.Clickable("call115", TextLinkStyles(SpanStyle(color = Brand, fontWeight = FontWeight.Bold))) { onCall() }) { append("115") }
        append(".")
    }
    Column(modifier.fillMaxWidth()) {
        if (divider) HorizontalDivider(thickness = 1.dp, color = Line)
        Text(text, Modifier.fillMaxWidth().padding(top = 16.dp), color = Gray, fontFamily = Inter, fontSize = scaledSp(14f), lineHeight = scaledSp(20f), textAlign = textAlign)
    }
}

/** Compose version of app-page.tsx: a title with its description, or a Coming Soon pill, then the 115 footer. */
@Composable fun AppPlaceholderScreen(title: String, description: String?, comingSoon: Boolean = false, onCall: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Coming Soon pages are centered in the viewport (web: min-h-[calc(100svh-...)] flex center)
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight)
            .padding(start = 16.dp, end = 16.dp, top = 40.dp, bottom = 64.dp),
            horizontalAlignment = if (comingSoon) Alignment.CenterHorizontally else Alignment.Start,
            verticalArrangement = if (comingSoon) Arrangement.Center else Arrangement.Top) {
            val align = if (comingSoon) TextAlign.Center else TextAlign.Start
            PageTitle(title, textAlign = align)
            if (comingSoon) SoftPill("Coming Soon", Modifier.padding(top = 14.dp))
            else if (description != null) Text(description, Modifier.padding(top = 12.dp), color = Gray, fontFamily = Inter,
                fontSize = scaledSp(17f), lineHeight = scaledSp(27.2f))
            Call115Footer(onCall, Modifier.padding(top = 40.dp), divider = !comingSoon, textAlign = align)
        }
    }
}

/** Slim row under the header of sub-pages: back chevron and the page title, bottom hairline. */
@Composable fun BackBar(title: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(Paper).height(48.dp).padding(start = 6.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).clip(CircleShape).clickable(role = Role.Button, onClickLabel = "Quay lại", onClick = onBack), contentAlignment = Alignment.Center) {
            Icon(Lucide.ChevronLeft, "Quay lại", Modifier.size(22.dp), tint = Ink)
        }
        Spacer(Modifier.width(4.dp))
        Text(title, Modifier.weight(1f).semantics { heading() }, color = Ink, fontFamily = Inter, fontWeight = FontWeight.Bold,
            fontSize = scaledSp(16f), lineHeight = scaledSp(20f), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
    HorizontalDivider(thickness = 1.dp, color = Line)
}

// ---- Temporary compatibility shims for the screens that are not rebuilt yet ----

@Deprecated("Replaced by the web design system", ReplaceWith("Brand")) val Teal = Brand
@Deprecated("Replaced by the web design system", ReplaceWith("BrandDark")) val Coral = BrandDark
@Deprecated("Replaced by the web design system", ReplaceWith("Gray")) val Muted = Gray
@Deprecated("Replaced by the web design system", ReplaceWith("GraySoft")) val Panel = GraySoft
@Deprecated("Replaced by the web design system", ReplaceWith("Ink")) val Blue = Ink
@Deprecated("Replaced by the web design system", ReplaceWith("Lucide.Mic")) val VoiceIcon: ImageVector get() = Lucide.Mic

@Deprecated("Replaced by the web design system")
@Composable fun AmbientBackground(content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxSize().background(Paper), content = content)
}

@Deprecated("Replaced by the web design system")
@Composable fun Eyebrow(text: String, color: Color = Brand) {
    Text(text.uppercase(), color = color, fontFamily = Inter, fontSize = 11.sp, letterSpacing = .08.em, fontWeight = FontWeight.Bold)
}

@Deprecated("Replaced by the web design system", ReplaceWith("PageTitle(title)"))
@Composable fun Heading(title: String, subtitle: String? = null) {
    PageTitle(title)
    if (subtitle != null) PageHint(subtitle)
}

@Deprecated("Replaced by the web design system", ReplaceWith("SurfaceCard(modifier, onClick, content = content)"))
@Composable fun ECard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    SurfaceCard(modifier, onClick, content = content)
}

@Deprecated("Replaced by the web design system", ReplaceWith("BrandButton(text, onClick, modifier, icon, enabled)"))
@Composable fun ActionButton(text: String, modifier: Modifier = Modifier, color: Color = Brand, enabled: Boolean = true,
                             icon: ImageVector? = null, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = enabled, modifier = modifier.fillMaxWidth().heightIn(min = 48.dp),
        shape = PillShape, contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Paper)) {
        if (icon != null) { Icon(icon, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 16.sp, textAlign = TextAlign.Center)
    }
}

@Deprecated("Replaced by the web design system")
@Composable fun RoundIcon(icon: ImageVector, description: String, onClick: () -> Unit) {
    IconButton(onClick, Modifier.size(48.dp).clip(CircleShape).background(GraySoft)) {
        Icon(icon, description, Modifier.size(21.dp), tint = Ink)
    }
}

@Deprecated("Replaced by the web design system", ReplaceWith("SoftPill(text)"))
@Composable fun LabelPill(text: String, color: Color = Brand) {
    Text(text, color = color, fontFamily = Inter, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clip(PillShape).background(color.copy(alpha = .1f)).padding(horizontal = 11.dp, vertical = 6.dp))
}
