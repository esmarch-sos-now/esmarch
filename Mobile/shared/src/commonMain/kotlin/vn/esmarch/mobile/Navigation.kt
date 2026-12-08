package vn.esmarch.mobile

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.painterResource
import vn.esmarch.shared.resources.Res
import vn.esmarch.shared.resources.logo_mark

/** Route names; the web paths under /app/ where the web has the page. */
object Routes {
    const val SOS = "sos"
    const val GUIDE = "huong-dan"
    const val ASSISTANT = "tro-ly"
    const val PRACTICE = "luyen-tap"
    const val HELPERS = "nguoi-ho-tro"
    const val SUPPORTER = "san-sang-ho-tro"
    const val ACCOUNT = "tai-khoan"
    const val FACILITIES = "co-so-y-te"
    const val GUIDE_STEPS = "guide"
    const val GUIDE_3D = "guide-3d"
    const val CPR = "cpr"
    const val QUIZ = "quiz"
    const val SETTINGS = "settings"
    const val DEVICES = "devices"
    const val ONBOARDING = "onboarding"
    /** Situations matched from what the user said to the assistant. */
    const val ASSISTANT_RESULT = "tro-ly-ket-qua"
}

/** Bottom bar pages in web order (appNav); the account item comes last, after a divider. */
val bottomRoutes = listOf(Routes.SOS, Routes.GUIDE, Routes.ASSISTANT, Routes.PRACTICE, Routes.HELPERS, Routes.SUPPORTER, Routes.ACCOUNT)

/** Sub-pages: they show a [BackBar] under the header and highlight their parent in the bottom bar. */
val subRoutes = mapOf(
    Routes.GUIDE_STEPS to Routes.GUIDE, Routes.GUIDE_3D to Routes.GUIDE, Routes.CPR to Routes.GUIDE,
    Routes.QUIZ to Routes.PRACTICE, Routes.FACILITIES to Routes.SOS, Routes.SETTINGS to Routes.ACCOUNT,
    Routes.DEVICES to Routes.ACCOUNT, Routes.ASSISTANT_RESULT to Routes.ASSISTANT,
)

/** Bottom-bar item that is highlighted while [route] is shown. */
fun navParent(route: String): String = subRoutes[route] ?: route

/** Maps the route names of the first app version onto [Routes]. */
fun normalizeRoute(route: String): String = when (route) {
    "home" -> Routes.SOS
    "scenarios" -> Routes.GUIDE
    "voice" -> Routes.ASSISTANT
    "result" -> Routes.ASSISTANT_RESULT
    "learn" -> Routes.PRACTICE
    "community" -> Routes.HELPERS
    else -> route
}

/** Labels of the bottom bar (appNav in FrontEnd/src/content/app.ts), used as accessibility labels. */
object NavLabels {
    const val SOS = "SOS"
    const val GUIDE = "Hướng dẫn sơ cứu"
    const val ASSISTANT = "Trợ lý sơ cứu"
    const val PRACTICE = "Luyện tập"
    const val HELPERS = "Tìm kiếm AED và người hỗ trợ"
    const val SUPPORTER = "Chế độ hỗ trợ"
    const val BECOME_SUPPORTER = "Đăng ký làm người hỗ trợ"
    const val ACCOUNT = "Tài khoản"
    const val LOGIN = "Đăng nhập"
}

// ---- Header (app-nav.tsx + Logo.tsx default variant) ----

/** Logo mark and the "SOS NOW" wordmark. */
@Composable fun BrandLogo(modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Image(painterResource(Res.drawable.logo_mark), null, Modifier.height(30.dp), contentScale = ContentScale.FillHeight)
        Spacer(Modifier.width(8.dp))
        Text("SOS NOW", Modifier.offset(y = (-1).dp), color = Ink, fontFamily = Inter, fontWeight = FontWeight.ExtraBold,
            fontSize = 18.sp, lineHeight = 18.sp, letterSpacing = (-0.02).em)
    }
}

/** White header with the logo only: status-bar inset, 56dp high, bottom hairline. */
@Composable fun AppHeader(modifier: Modifier = Modifier, onLogoClick: (() -> Unit)? = null) {
    Column(modifier.fillMaxWidth().background(Paper).statusBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(55.dp).padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) {
            val logo = Modifier.clearAndSetSemantics { contentDescription = "SOSNOW - Trang chủ"; if (onLogoClick != null) role = Role.Button }
            BrandLogo(if (onLogoClick != null) logo.clip(RoundedCornerShape(8.dp)).clickable(onClick = onLogoClick) else logo)
        }
        HorizontalDivider(thickness = 1.dp, color = Line)
    }
}

// ---- Floating bottom bar ----

/** Space the floating bar covers above the navigation-bar inset (web: body padding-bottom 84px). */
val BottomNavReserve = 84.dp

private class NavEntry(val route: String, val label: String, val paths: Array<String>, val sos: Boolean = false)

@Composable private fun NavButton(entry: NavEntry, active: Boolean, navigate: (String) -> Unit, modifier: Modifier = Modifier) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .92f else 1f, tween(200), label = "navScale")
    val background by animateColorAsState(
        if (active) (if (entry.sos) Brand else Ink) else Color.Transparent, tween(200), label = "navBg")
    val tint by animateColorAsState(
        if (active) Paper else if (entry.sos) Brand else NavGray, tween(200), label = "navTint")
    // Lucide strokes: 2.2 when active, 1.9 otherwise (app-nav.tsx)
    val activeIcon = remember(entry) { lucide(entry.label, *entry.paths, strokeWidth = 2.2f) }
    val idleIcon = remember(entry) { lucide(entry.label, *entry.paths, strokeWidth = 1.9f) }
    val icon: ImageVector = if (active) activeIcon else idleIcon
    Box(modifier, contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(44.dp).graphicsLayer { scaleX = scale; scaleY = scale }
                .then(if (active && entry.sos) Modifier.webShadow(CircleShape, 6.dp, 16.dp, Brand.copy(alpha = .35f)) else Modifier)
                .clip(CircleShape).background(background)
                .selectable(active, interactionSource = source, indication = null, role = Role.Tab) { navigate(entry.route) }
                .semantics { contentDescription = entry.label },
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, Modifier.size(22.dp), tint = tint) }
    }
}

/**
 * The web floating bar: white 92% pill with a line border and shadow, icon-only items (labels are accessibility labels),
 * active item ink with a white icon, SOS in brand red. Place it at the bottom of a full-screen Box; it applies the
 * navigation-bar inset and a 10dp margin itself.
 */
@Composable fun AppBottomNav(selected: String, signedIn: Boolean, verifiedSupporter: Boolean, navigate: (String) -> Unit) {
    val entries = remember(verifiedSupporter) {
        listOf(
            NavEntry(Routes.SOS, NavLabels.SOS, LucidePaths.Siren, sos = true),
            NavEntry(Routes.GUIDE, NavLabels.GUIDE, LucidePaths.BriefcaseMedical),
            NavEntry(Routes.ASSISTANT, NavLabels.ASSISTANT, LucidePaths.Mic),
            NavEntry(Routes.PRACTICE, NavLabels.PRACTICE, LucidePaths.ScanFace),
            NavEntry(Routes.HELPERS, NavLabels.HELPERS, LucidePaths.UsersRound),
            NavEntry(Routes.SUPPORTER, if (verifiedSupporter) NavLabels.SUPPORTER else NavLabels.BECOME_SUPPORTER, LucidePaths.HandHeart),
        )
    }
    val account = remember(signedIn) {
        if (signedIn) NavEntry(Routes.ACCOUNT, NavLabels.ACCOUNT, LucidePaths.UserRound)
        else NavEntry(Routes.ACCOUNT, NavLabels.LOGIN, LucidePaths.LogIn)
    }
    val current = navParent(selected)
    val shape = RoundedCornerShape(22.dp)
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 12.dp, end = 12.dp, bottom = 10.dp), contentAlignment = Alignment.BottomCenter) {
        Row(
            Modifier.widthIn(max = 480.dp).fillMaxWidth()
                .webShadow(shape, 12.dp, 32.dp, Color.Black.copy(alpha = .14f))
                .clip(shape).background(Paper.copy(alpha = .92f)).border(1.dp, Line, shape)
                .padding(6.dp).selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            entries.forEach { NavButton(it, current == it.route, navigate, Modifier.weight(1f)) }
            Box(Modifier.padding(horizontal = 4.dp).size(width = 1.dp, height = 28.dp).background(Line))
            NavButton(account, current == Routes.ACCOUNT, navigate, Modifier.weight(1f))
        }
    }
}
