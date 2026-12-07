package vn.esmarch.mobile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Ink = Color(0xFF070B18)
val Panel = Color(0xFF141E34)
val Muted = Color(0xFFABB8CD)
val Teal = Color(0xFF58D8CA)
val Coral = Color(0xFFFF726B)
val Blue = Color(0xFF527CFF)
val VoiceIcon: ImageVector by lazy {
    ImageVector.Builder("Voice", 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(12f, 14f); curveTo(13.66f,14f,15f,12.66f,15f,11f)
            verticalLineTo(5f); curveTo(15f,3.34f,13.66f,2f,12f,2f)
            curveTo(10.34f,2f,9f,3.34f,9f,5f); verticalLineTo(11f)
            curveTo(9f,12.66f,10.34f,14f,12f,14f); close()
            moveTo(17f,11f); curveTo(17f,13.76f,14.76f,16f,12f,16f)
            curveTo(9.24f,16f,7f,13.76f,7f,11f); horizontalLineTo(5f)
            curveTo(5f,14.53f,7.61f,17.43f,11f,17.92f); verticalLineTo(21f)
            horizontalLineTo(13f); verticalLineTo(17.92f)
            curveTo(16.39f,17.43f,19f,14.53f,19f,11f); close()
        }
    }.build()
}

@Composable fun EsmarchTheme(large: Boolean = false, content: @Composable () -> Unit) {
    val base = Typography()
    val factor = if (large) 1.18f else 1f
    MaterialTheme(colorScheme = darkColorScheme(primary = Teal, secondary = Blue, tertiary = Coral,
        background = Ink, surface = Panel, onPrimary = Ink, onSurface = Color(0xFFF4F7FF), onBackground = Color(0xFFF4F7FF)),
        typography = base.copy(
            bodyLarge = base.bodyLarge.copy(fontSize = (16 * factor).sp, lineHeight = (25 * factor).sp),
            bodyMedium = base.bodyMedium.copy(fontSize = (14 * factor).sp, lineHeight = (22 * factor).sp),
            titleMedium = base.titleMedium.copy(fontSize = (16 * factor).sp, fontWeight = FontWeight.SemiBold),
            labelLarge = base.labelLarge.copy(fontSize = (14 * factor).sp))) {
        CompositionLocalProvider(LocalContentColor provides Color(0xFFF4F7FF), content = content)
    }
}

@Composable fun AmbientBackground(content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Ink, Color(0xFF0B142C), Color(0xFF0B1E45))))) {
        Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Blue.copy(alpha = .13f), Color.Transparent), radius = 1000f)))
        content()
    }
}

@Composable fun Eyebrow(text: String, color: Color = Teal) {
    Text(text.uppercase(), color = color, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
}
@Composable fun Heading(title: String, subtitle: String? = null) {
    Text(title, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.SemiBold, lineHeight = 40.sp)
    if (subtitle != null) Text(subtitle, color = Muted, style = MaterialTheme.typography.bodyMedium)
}
@Composable fun ECard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier = modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(22.dp), color = Panel.copy(alpha = .92f), border = BorderStroke(1.dp, Color.White.copy(alpha = .07f))) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}
@Composable fun ActionButton(text: String, modifier: Modifier = Modifier, color: Color = Teal, enabled: Boolean = true,
                             icon: ImageVector? = null, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = enabled, modifier = modifier.fillMaxWidth().heightIn(min = 54.dp),
        shape = RoundedCornerShape(18.dp), contentPadding = PaddingValues(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Ink)) {
        if (icon != null) { Icon(icon, null, Modifier.size(19.dp)); Spacer(Modifier.width(9.dp)) }
        Text(text, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}
@Composable fun RoundIcon(icon: ImageVector, description: String, onClick: () -> Unit) {
    IconButton(onClick, Modifier.size(48.dp).clip(CircleShape).background(Color.White.copy(alpha = .06f))) {
        Icon(icon, description, Modifier.size(21.dp))
    }
}
@Composable fun LabelPill(text: String, color: Color = Teal) {
    Text(text, color = color, fontSize = 11.sp, fontWeight = FontWeight.Medium,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(color.copy(alpha = .12f)).padding(horizontal = 11.dp, vertical = 7.dp))
}
@Composable fun TopBar(title: String, back: (() -> Unit)?, settings: () -> Unit, call: () -> Unit) {
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 22.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        if (back != null) { RoundIcon(Icons.AutoMirrored.Filled.ArrowBack, "Quay lại", back); Spacer(Modifier.width(12.dp)) }
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = if (back == null) 23.sp else 17.sp, fontWeight = FontWeight.Bold)
            if (back == null) Text("BÌNH TĨNH. BẠN CÓ THỂ.", color = Muted, fontSize = 8.sp, letterSpacing = 1.6.sp)
        }
        if (back == null) RoundIcon(Icons.Default.Settings, "Cài đặt", settings)
        else TextButton(call, colors = ButtonDefaults.textButtonColors(contentColor = Coral)) { Icon(Icons.Default.Phone, null, Modifier.size(16.dp)); Text(" 115") }
    }
}

data class NavItem(val page: String, val label: String, val icon: ImageVector)
val navItems = listOf(NavItem("home", "Khẩn cấp", Icons.Default.Favorite), NavItem("learn", "Học tập", Icons.Default.Info),
    NavItem("community", "SOS Bump", Icons.Default.Person), NavItem("devices", "Đồng hồ", Icons.Default.Settings))
@Composable fun BottomBar(selected: String, navigate: (String) -> Unit) {
    NavigationBar(containerColor = Ink.copy(alpha = .9f), tonalElevation = 0.dp) {
        navItems.forEach { item -> NavigationBarItem(selected == item.page, { navigate(item.page) },
            icon = { Icon(item.icon, item.label, Modifier.size(21.dp)) }, label = { Text(item.label, fontSize = 10.sp) },
            colors = NavigationBarItemDefaults.colors(selectedIconColor = Teal, selectedTextColor = Teal, indicatorColor = Teal.copy(alpha = .1f), unselectedIconColor = Muted, unselectedTextColor = Muted)) }
    }
}
