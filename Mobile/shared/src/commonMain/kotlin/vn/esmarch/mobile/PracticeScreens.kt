package vn.esmarch.mobile

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import kotlinx.coroutines.delay
import vn.esmarch.core.QuizQuestion
import vn.esmarch.core.quizQuestions
import vn.esmarch.shared.CalendarDate
import vn.esmarch.shared.KeyValueStore
import vn.esmarch.shared.localToday

// ---- Tokens of the practice pages (stroke-practice, practice.css, course-learning.tsx) ----
private val CautionText = Color(0xFF6D4A00)
private val CautionBg = Color(0xFFFFF8E8)
private val StageDark = Color(0xFF161616)
private val GoodText = Color(0xFF1E7D3A)
private val GoodBg = Color(0xFFEEF8F1)
private val GoodDeep = Color(0xFF145C2A)
private val BadBg = Color(0xFFFDECEA)
private val BadSoft = Color(0xFFFDF0ED)
private val BadDeep = Color(0xFF8A2412)
private val TrackGray = Color(0xFFF1F1F1)
private val LgShape = RoundedCornerShape(16.dp)
private val XlShape = RoundedCornerShape(22.4.dp)

/** Preference key of the day log (web localStorage DAY_STORAGE_KEY). */
const val PRACTICE_DAYS_KEY = "sos-now-stroke-days"

private class Move(val id: String, val title: String, val text: String)
private val dailyMoves = listOf(
    Move("fists", "Nắm tay", "Hít vào nắm chặt, thở ra thả lỏng. 100–200 lần."),
    Move("shoulders", "Mở vai", "Đưa khuỷu ra sau, mở ngực, rồi thả. 4–8 phút."),
    Move("neck", "Cổ", "Cúi đầu chậm theo hơi thở. Đừng ngửa quá."),
    Move("side", "Nghiêng người", "Tay qua đầu, nghiêng sang bên kia, rồi đổi bên."),
    Move("fengchi", "Huyệt Phong trì", "Day nhẹ hốc sau gáy, khoảng 3 phút."),
)

private class FastStep(val letter: String, val title: String, val text: String)
private val fastSteps = listOf(
    FastStep("F", "Mặt", "Nhờ cười. Một bên có xệ không?"),
    FastStep("A", "Tay", "Nhờ giơ hai tay. Một tay có rơi không?"),
    FastStep("S", "Lời nói", "Nhờ nói một câu. Có nói khó không?"),
    FastStep("T", "Thời gian", "Ghi giờ bắt đầu và gọi 115. Đừng tự lái xe."),
)

private enum class Pose { FACE, ARMS, SPEECH }
private class Frame(val pose: Pose, val title: String, val prompt: String)
private val frames = listOf(
    Frame(Pose.FACE, "Cười", "Nhìn thẳng và cười."), // web: "Nhìn thẳng camera và cười."
    Frame(Pose.ARMS, "Giơ hai tay", "Giơ cả hai tay về phía trước, ngang vai, rồi giữ."),
    Frame(Pose.SPEECH, "Nói một câu", "Nói to câu: Hôm nay trời đẹp."),
)

// ---- Text helpers ----

@Composable private fun Title1(text: String) {
    Text(text, Modifier.semantics { heading() }, color = Ink, fontFamily = Inter, fontWeight = FontWeight.Black,
        fontSize = scaledSp(30f), lineHeight = scaledSp(34.5f), letterSpacing = (-0.01).em)
}

@Composable private fun Title2(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.semantics { heading() }, color = Ink, fontFamily = Inter, fontWeight = FontWeight.ExtraBold,
        fontSize = scaledSp(22f), lineHeight = scaledSp(27.5f))
}

@Composable private fun MutedText(text: String, modifier: Modifier = Modifier, size: Float = 16f, line: Float = 1.6f) {
    Text(text, modifier, color = Gray, fontFamily = Inter, fontSize = scaledSp(size), lineHeight = scaledSp(size * line))
}

@Composable private fun CautionNote(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.fillMaxWidth().clip(XlShape).background(CautionBg).padding(horizontal = 14.dp, vertical = 12.dp),
        color = CautionText, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = scaledSp(14f), lineHeight = scaledSp(21f))
}

// ---- Practice page ----

/**
 * The "Luyện tập" page (FrontEnd stroke-practice/practice-screen.tsx): the daily movement log, the pose drill and the
 * FAST signs, then the entry to the quiz. The web drill reads the camera with MediaPipe; here it is a timed walk-through
 * of the same three poses that does not score anything. [speak] reads each pose prompt aloud.
 */
@Composable fun PracticeScreen(prefs: KeyValueStore, quizBest: Int, quizTotal: Int, onQuiz: () -> Unit, speak: (String) -> Boolean) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 40.dp, bottom = 64.dp)) {
        Title1("Nhận biết đột quỵ")
        DailyPractice(prefs)
        PoseDrill(speak)
        FastSection()
        QuizEntry(quizBest, quizTotal, onQuiz)
    }
}

@Composable private fun DailyPractice(prefs: KeyValueStore) {
    val today = remember { localToday() }
    val todayKey = PracticeDayLog.dateKey(today)
    var log by remember { mutableStateOf(PracticeDayLog.parse(prefs.getString(PRACTICE_DAYS_KEY, null))) }
    val moves = log[todayKey].orEmpty()
    fun toggle(id: String) {
        log = PracticeDayLog.toggle(log, todayKey, id)
        prefs.putString(PRACTICE_DAYS_KEY, PracticeDayLog.encode(log))
    }
    // No visible section title; the name is for screen readers only
    Column(Modifier.padding(top = 24.dp).semantics { contentDescription = "Năm động tác trong video" }) {
        MutedText("Đánh dấu động tác đã làm hôm nay.")
        Text("Đừng nín thở. Chóng mặt, đau ngực hoặc khó thở thì dừng.", Modifier.padding(top = 8.dp), color = CautionText,
            fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = scaledSp(14f), lineHeight = scaledSp(21f))
        Text("${moves.size}/${dailyMoves.size} động tác hôm nay", Modifier.padding(top = 16.dp), color = Ink, fontFamily = Inter,
            fontWeight = FontWeight.Bold, fontSize = scaledSp(14f))
        Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            dailyMoves.forEach { move ->
                val checked = move.id in moves
                Row(Modifier.fillMaxWidth().toggleable(checked, role = Role.Checkbox) { toggle(move.id) }.padding(vertical = 10.dp),
                    verticalAlignment = Alignment.Top) {
                    Checkbox(checked, null, Modifier.padding(top = 2.dp).size(18.dp),
                        colors = CheckboxDefaults.colors(checkedColor = Brand, uncheckedColor = Gray, checkmarkColor = Paper))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(move.title, color = Ink, fontFamily = Inter, fontWeight = FontWeight.ExtraBold, fontSize = scaledSp(15f), lineHeight = scaledSp(20.6f))
                        MutedText(move.text, size = 14f, line = 1.5f)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 24.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("7 ngày gần đây", Modifier.semantics { heading() }, color = Ink, fontFamily = Inter, fontWeight = FontWeight.ExtraBold, fontSize = scaledSp(16f))
            Text(PracticeDayLog.streakLabel(PracticeDayLog.streakEnding(log, today)), color = Brand, fontFamily = Inter,
                fontWeight = FontWeight.ExtraBold, fontSize = scaledSp(14f))
        }
        WeekStrip(log, today)
    }
}

/** The 7 day circles joined by a line where two practiced days follow each other. */
@Composable private fun WeekStrip(log: Map<String, List<String>>, today: CalendarDate) {
    val days = remember(today) { PracticeDayLog.recentDays(today) }
    val todayKey = PracticeDayLog.dateKey(today)
    val done = days.map { log.containsKey(it.key) }
    Row(Modifier.fillMaxWidth().padding(top = 16.dp).drawBehind {
        val cell = size.width / days.size
        val y = 16.dp.toPx()
        for (i in 0 until days.lastIndex) {
            drawLine(if (done[i] && done[i + 1]) Brand else Line, Offset(cell * (i + .5f), y), Offset(cell * (i + 1.5f), y), 2.dp.toPx())
        }
    }) {
        days.forEachIndexed { index, day ->
            val isToday = day.key == todayKey
            val label = buildString {
                append(day.label).append(' ').append(day.number)
                if (done[index]) append(", đã luyện tập")
                if (isToday) append(", hôm nay")
            }
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) { contentDescription = label },
                horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                    if (isToday) Box(Modifier.requiredSize(40.dp).clip(CircleShape).background(BrandSoft))
                    Box(Modifier.size(32.dp).clip(CircleShape).background(if (done[index]) Brand else Paper)
                        .border(2.dp, if (done[index] || isToday) Brand else Line, CircleShape))
                }
                Text(day.label, Modifier.padding(top = 8.dp), color = if (done[index] || isToday) Ink else Gray, fontFamily = Inter,
                    fontWeight = FontWeight.Bold, fontSize = scaledSp(11f), lineHeight = scaledSp(11f))
                Text(day.number.toString(), Modifier.padding(top = 4.dp), color = Gray, fontFamily = Inter,
                    fontWeight = FontWeight.Bold, fontSize = scaledSp(11f), lineHeight = scaledSp(11f))
            }
        }
    }
}

// ---- Pose drill (camera-drill.tsx without the camera) ----

private enum class DrillPhase { IDLE, COUNTDOWN, POSE, DONE }

@Composable private fun PoseDrill(speak: (String) -> Boolean) {
    var phase by remember { mutableStateOf(DrillPhase.IDLE) }
    var preview by remember { mutableIntStateOf(0) }
    var current by remember { mutableIntStateOf(0) }
    var count by remember { mutableIntStateOf(3) }
    var remain by remember { mutableIntStateOf(4) }
    var run by remember { mutableIntStateOf(0) }
    LaunchedEffect(run) {
        if (run == 0) return@LaunchedEffect
        frames.forEachIndexed { index, frame ->
            current = index; phase = DrillPhase.COUNTDOWN
            speak(frame.prompt)
            for (second in 3 downTo 1) { count = second; delay(1_000) }
            phase = DrillPhase.POSE
            for (second in 4 downTo 1) { remain = second; delay(1_000) }
        }
        phase = DrillPhase.DONE
    }
    val posing = phase == DrillPhase.COUNTDOWN || phase == DrillPhase.POSE
    val shown = if (posing) current else preview
    val canPick = !posing

    Column(Modifier.padding(top = 40.dp)) {
        Title2("Căn theo nét mẫu")
        MutedText("Bấm nút tròn và làm theo nét mẫu: cười, giơ hai tay, nói một câu.", Modifier.padding(top = 8.dp))
        MutedText("Trên điện thoại, bài này chỉ đếm giờ từng động tác, không dùng camera và không chấm kết quả. " +
            "Bài luyện có camera nằm trên trang web SOS NOW.", Modifier.padding(top = 6.dp), size = 13f, line = 1.5f)
        val stage = RoundedCornerShape(28.dp)
        Box(Modifier.padding(top = 22.dp).align(Alignment.CenterHorizontally).widthIn(max = 420.dp).fillMaxWidth().aspectRatio(3f / 4f)
            .webShadow(stage, 22.dp, 50.dp, StageDark.copy(alpha = .18f)).clip(stage).background(StageDark)) {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    BoxWithConstraints(Modifier.fillMaxSize()) {
                        PoseArt(frames[shown].pose, Color.White, Modifier.fillMaxSize()
                            .padding(top = maxHeight * .07f, bottom = maxHeight * .02f, start = maxWidth * .12f, end = maxWidth * .12f))
                    }
                    if (posing) Box(Modifier.padding(14.dp).width(74.dp).webShadow(LgShape, 10.dp, 24.dp, Color.Black.copy(alpha = .28f))
                        .clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = .94f)).padding(6.dp)) {
                        PoseArt(frames[shown].pose, Ink, Modifier.fillMaxWidth().height(64.dp))
                    }
                    Text("${shown + 1}/${frames.size} · ${frames[shown].title}",
                        Modifier.fillMaxWidth().padding(top = 16.dp, start = if (posing) 96.dp else 16.dp, end = 16.dp),
                        style = StageCaption.copy(fontWeight = FontWeight.Bold, fontSize = scaledSp(13f), letterSpacing = .04.em),
                        textAlign = TextAlign.Center)
                    if (phase == DrillPhase.COUNTDOWN) Box(Modifier.align(Alignment.TopCenter).padding(top = 44.dp).size(64.dp).clip(CircleShape)
                        .background(Color.Black.copy(alpha = .42f)), contentAlignment = Alignment.Center) {
                        Text(count.toString(), color = Color.White, fontFamily = Inter, fontWeight = FontWeight.Black, fontSize = scaledSp(32f))
                    }
                    // practice-stage::after: dark fade over the lower 42%
                    Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(.42f)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .55f)))))
                    if (posing) Column(Modifier.align(Alignment.BottomCenter).padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(frames[current].prompt, style = StageCaption.copy(fontWeight = FontWeight.ExtraBold, fontSize = scaledSp(16f),
                            lineHeight = scaledSp(21.6f)), textAlign = TextAlign.Center)
                        if (phase == DrillPhase.POSE) Text("Còn $remain giây", style = StageCaption.copy(fontWeight = FontWeight.SemiBold,
                            fontSize = scaledSp(13f)), textAlign = TextAlign.Center)
                    }
                }
                // practice-deck: shutter and the strip of the three poses
                Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (canPick) {
                        val label = if (phase == DrillPhase.IDLE) "Bắt đầu" else "Làm lại"
                        Column(Modifier.clip(LgShape).clickable(role = Role.Button) { run++ }
                            .semantics(mergeDescendants = true) { contentDescription = if (phase == DrillPhase.IDLE) "Bắt đầu bài luyện" else "Làm lại" },
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(Modifier.size(68.dp).webShadow(CircleShape, 10.dp, 24.dp, Color.Black.copy(alpha = .35f)).clip(CircleShape)
                                .border(4.dp, Color.White, CircleShape), contentAlignment = Alignment.Center) {
                                Box(Modifier.size(52.dp).clip(CircleShape).background(Brand))
                            }
                            Text(label, style = StageCaption.copy(fontWeight = FontWeight.Bold, fontSize = scaledSp(13f)))
                        }
                    }
                    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        frames.forEachIndexed { index, frame ->
                            val active = shown == index
                            Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = .94f))
                                .border(2.dp, if (active) Brand else Color.Transparent, RoundedCornerShape(14.dp))
                                .selectable(active, enabled = canPick, role = Role.Button) { preview = index }
                                .padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                PoseArt(frame.pose, Ink, Modifier.fillMaxWidth().height(42.dp))
                                Text(frame.title, color = Ink, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = scaledSp(11f),
                                    lineHeight = scaledSp(13.2f), textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }
        }
        if (phase == DrillPhase.DONE) Column(Modifier.padding(top = 16.dp).fillMaxWidth().clip(CardShape).background(Paper)
            .border(1.dp, Line, CardShape).padding(18.dp)) {
            Text("BÀI LUYỆN 3 ĐỘNG TÁC", color = Brand, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = scaledSp(13f), letterSpacing = .08.em)
            Text("Đã làm xong 3 động tác", Modifier.padding(top = 6.dp).semantics { heading() }, color = Ink, fontFamily = Inter,
                fontWeight = FontWeight.ExtraBold, fontSize = scaledSp(22f), lineHeight = scaledSp(30f))
            Text("Bản trên điện thoại không dùng camera nên không chấm mặt hay tay. Khi thấy mặt xệ, tay yếu hoặc nói khó ở người thật, hãy gọi 115.",
                Modifier.padding(top = 8.dp), color = Ink, fontFamily = Inter, fontSize = scaledSp(15f), lineHeight = scaledSp(22.5f))
            Text("Không dùng để chẩn đoán.", Modifier.padding(top = 12.dp), color = Gray, fontFamily = Inter,
                fontWeight = FontWeight.SemiBold, fontSize = scaledSp(13f), lineHeight = scaledSp(19.5f))
        }
    }
}

/** White stage text with the soft dark text shadow of practice.css. */
private val StageCaptionBase = TextStyle(color = Color.White, shadow = Shadow(Color.Black.copy(alpha = .7f), Offset(0f, 1f), 8f))
private val StageCaption: TextStyle @Composable get() = StageCaptionBase.copy(fontFamily = Inter)

// pose-frames.tsx outlines (viewBox 320 x 420), ellipses and circles written as arcs
private val portraitPaths = listOf(
    "M108 168c2-70 28-108 62-108s60 38 62 108", "M108 168c4 58 30 96 62 96s58-38 62-96",
    "M124 156c8-12 20-12 28 0", "M188 156c8-12 20-12 28 0", "M170 174v16",
    "M154 262C148 304 108 328 62 356", "M186 262C192 304 232 328 278 356",
)
private const val SMILE = "M140 206c12 18 24 24 30 24s18-6 30-24"
private const val OPEN_MOUTH = "M158 208a12 8 0 1 0 24 0a12 8 0 1 0 -24 0"
private val armsPaths = listOf(
    "M134 62a26 26 0 1 0 52 0a26 26 0 1 0 -52 0",
    "M148 86c-2 16-6 24-14 28", "M172 86c2 16 6 24 14 28", "M134 116c-28-6-62 2-86 22", "M48 138c6 10 16 12 24 4",
    "M186 116c28-6 62 2 86 22", "M272 138c-6 10-16 12-24 4",
    "M134 118c-4 36-8 78-2 112 4 22 16 32 28 32s24-10 28-32c6-34 2-76-2-112",
    "M148 258c-6 36-16 78-24 112", "M172 258c6 36 16 78 24 112", "M116 366c8 8 16 8 22-2", "M204 366c-8 8-16 8-22-2",
)
private val wavePaths = listOf("M250 138c14 12 14 46 0 58", "M266 120c20 18 20 76 0 94", "M282 102c26 24 26 104 0 128")

private val poseVectors = mutableMapOf<Pose, ImageVector>()
private fun poseVector(pose: Pose): ImageVector = poseVectors.getOrPut(pose) {
    val paths = when (pose) {
        Pose.FACE -> portraitPaths + SMILE
        Pose.ARMS -> armsPaths
        Pose.SPEECH -> portraitPaths + OPEN_MOUTH + wavePaths
    }
    ImageVector.Builder(pose.name, 320.dp, 420.dp, 320f, 420f).apply {
        paths.forEach { d ->
            addPath(PathParser().parsePathString(d).toNodes(), fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.75f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
        }
    }.build()
}

@Composable private fun PoseArt(pose: Pose, color: Color, modifier: Modifier) {
    Image(rememberVectorPainter(poseVector(pose)), null, modifier, contentScale = ContentScale.Fit, colorFilter = ColorFilter.tint(color))
}

// ---- FAST and the quiz entry ----

@Composable private fun FastSection() {
    Column(Modifier.padding(top = 40.dp)) {
        Title2("FAST — làm ngay")
        MutedText("Mặt xệ, tay yếu hoặc nói khó: ghi giờ và gọi 115.", Modifier.padding(top = 8.dp))
        Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            fastSteps.forEach { step ->
                Row(Modifier.fillMaxWidth().clip(CardShape).background(Paper).border(1.dp, Line, CardShape).padding(16.dp)
                    .semantics(mergeDescendants = true) {}) {
                    Box(Modifier.size(42.dp).clip(CircleShape).background(BrandSoft), contentAlignment = Alignment.Center) {
                        Text(step.letter, Modifier.clearAndSetSemantics {}, color = Brand, fontFamily = Inter,
                            fontWeight = FontWeight.ExtraBold, fontSize = scaledSp(16f))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(step.title, color = Ink, fontFamily = Inter, fontWeight = FontWeight.ExtraBold, fontSize = scaledSp(16f), lineHeight = scaledSp(22f))
                        MutedText(step.text, Modifier.padding(top = 4.dp), size = 14f, line = 1.5f)
                    }
                }
            }
        }
        CautionNote("Không ăn, uống hay tự uống thuốc.", Modifier.padding(top = 14.dp))
    }
}

@Composable private fun QuizEntry(best: Int, total: Int, onQuiz: () -> Unit) {
    SurfaceCard(Modifier.padding(top = 40.dp).fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Lucide.BookOpenCheck, null, Modifier.size(20.dp), tint = Brand)
            Spacer(Modifier.width(8.dp))
            Text("Kiểm tra nhanh", Modifier.weight(1f).semantics { heading() }, color = Ink, fontFamily = Inter,
                fontWeight = FontWeight.Bold, fontSize = scaledSp(18f))
            if (best > 0) Text("Tốt nhất $best/$total", color = Brand, fontFamily = Inter, fontWeight = FontWeight.ExtraBold, fontSize = scaledSp(14f))
        }
        MutedText("$total câu hỏi ôn tập sơ cứu. Kết quả tốt nhất được lưu trên thiết bị của bạn.", size = 14f, line = 1.5f)
        BrandButton(if (best > 0) "Làm lại bài kiểm tra" else "Làm bài kiểm tra", onQuiz, Modifier.padding(top = 4.dp), icon = Lucide.BookOpenCheck)
    }
}

// ---- Quiz page ----

/**
 * The quiz restyled after the web course quiz (QuizPanel in course-learning.tsx): every question on one page, answers
 * submitted together, the learner's answers marked right or wrong, the right answers and explanations shown once all are
 * right. [onSaveBest] receives the number of right answers of each submission.
 */
@Composable fun CourseQuizScreen(best: Int, onSaveBest: (Int) -> Unit, questions: List<QuizQuestion> = quizQuestions) {
    var answers by rememberSaveable { mutableStateOf(IntArray(questions.size) { -1 }) }
    var submitted by rememberSaveable { mutableStateOf(false) }
    var missing by rememberSaveable { mutableStateOf(false) }
    var bestShown by rememberSaveable { mutableIntStateOf(best) }
    val grade = if (submitted) gradeQuiz(questions, answers.map { if (it < 0) null else it }) else null
    val answered = answers.count { it >= 0 }
    val scroll = rememberScrollState()
    LaunchedEffect(submitted) { if (!submitted) scroll.scrollTo(0) }

    Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(start = 16.dp, end = 16.dp, top = 28.dp, bottom = 48.dp)) {
        Text("LUYỆN TẬP", color = Brand, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = scaledSp(12f), letterSpacing = .12.em)
        Text("Kiểm tra kiến thức", Modifier.padding(top = 4.dp).semantics { heading() }, color = Ink, fontFamily = Inter,
            fontWeight = FontWeight.Black, fontSize = scaledSp(26f), lineHeight = scaledSp(31.2f), letterSpacing = (-0.01).em)

        HorizontalDivider(Modifier.padding(top = 32.dp), 1.dp, Line)
        Row(Modifier.padding(top = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Lucide.BookOpenCheck, null, Modifier.size(20.dp), tint = Brand)
            Spacer(Modifier.width(8.dp))
            Text("Kiểm tra nhanh", Modifier.semantics { heading() }, color = Ink, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = scaledSp(18f))
        }
        MutedText("${questions.size} câu hỏi ôn tập sơ cứu cho người lớn. Trả lời đúng tất cả để hoàn thành; đáp án và giải thích hiện khi bạn làm đúng hết.",
            Modifier.padding(top = 4.dp), size = 14f, line = 1.5f)

        // Progress of the answers (course-learning.tsx progress bar style)
        Column(Modifier.padding(top = 16.dp)) {
            Box(Modifier.fillMaxWidth().height(6.dp).clip(PillShape).background(TrackGray)) {
                Box(Modifier.fillMaxWidth(answered / questions.size.coerceAtLeast(1).toFloat()).fillMaxHeight().clip(PillShape).background(Brand))
            }
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Đã trả lời $answered/${questions.size}", color = Ink, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = scaledSp(12f))
                Text(if (bestShown > 0) "Tốt nhất $bestShown/${questions.size}" else "Chưa có kết quả", color = Gray, fontFamily = Inter, fontSize = scaledSp(12f))
            }
        }

        Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            questions.forEachIndexed { q, question ->
                QuestionBlock(q, question, answers[q], grade?.correct?.get(q), grade?.passed == true, enabled = !submitted) { option ->
                    answers = answers.copyOf().also { it[q] = option }; missing = false
                }
            }
        }

        if (missing) Text("Hãy trả lời đủ các câu hỏi trước khi nộp.", Modifier.padding(top = 20.dp), color = Brand, fontFamily = Inter,
            fontWeight = FontWeight.SemiBold, fontSize = scaledSp(14f))

        if (grade != null) {
            val pass = grade.passed
            Column(Modifier.padding(top = 20.dp).fillMaxWidth().clip(XlShape).background(if (pass) GoodBg else BadSoft)
                .padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(if (pass) "Chính xác! Bạn đã trả lời đúng tất cả các câu."
                    else "Đúng ${grade.correctCount}/${grade.total} câu. Xem lại các câu sai rồi làm lại nhé.",
                    color = if (pass) GoodDeep else BadDeep, fontFamily = Inter, fontWeight = FontWeight.SemiBold,
                    fontSize = scaledSp(15f), lineHeight = scaledSp(22.5f))
                Text("Đây là kết quả ôn tập, không phải chứng chỉ năng lực sơ cứu.", Modifier.padding(top = 4.dp),
                    color = if (pass) GoodDeep else BadDeep, fontFamily = Inter, fontSize = scaledSp(14f), lineHeight = scaledSp(21f))
            }
        }

        Row(Modifier.padding(top = 20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (grade == null) QuizPill("Nộp bài", null, filled = true) {
                if (answers.any { it < 0 }) missing = true
                else {
                    val result = gradeQuiz(questions, answers.map { it })
                    onSaveBest(result.correctCount)
                    bestShown = maxOf(bestShown, result.correctCount)
                    submitted = true
                }
            } else {
                if (grade.passed) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f, fill = false)) {
                    Icon(Lucide.CircleCheck, null, Modifier.size(20.dp), tint = GoodText)
                    Spacer(Modifier.width(6.dp))
                    Text("Đã hoàn thành", color = GoodText, fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = scaledSp(15f))
                }
                QuizPill("Làm lại bài kiểm tra", Lucide.RotateCcw, filled = false) {
                    answers = IntArray(questions.size) { -1 }; submitted = false; missing = false
                }
            }
        }
    }
}

@Composable private fun QuestionBlock(index: Int, question: QuizQuestion, selected: Int, right: Boolean?, passed: Boolean,
                                      enabled: Boolean, choose: (Int) -> Unit) {
    Column {
        Text("${index + 1}. ${question.question}", Modifier.semantics { heading() }, color = Ink, fontFamily = Inter,
            fontWeight = FontWeight.Bold, fontSize = scaledSp(15f), lineHeight = scaledSp(22.5f))
        Column(Modifier.padding(top = 8.dp).selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            question.options.forEachIndexed { option, text ->
                // A failed quiz only marks the learner's own answers; the right ones come with a pass
                val graded = right != null
                val picked = graded && selected == option
                val correct = graded && ((passed && option == question.correct) || (picked && right == true))
                val wrong = picked && right == false
                val border = when { correct -> GoodText; wrong -> Brand; selected == option -> Brand; else -> Line }
                val background = when { correct -> GoodBg; wrong -> BadBg; selected == option -> BrandSoft; else -> Paper }
                Row(Modifier.fillMaxWidth().clip(XlShape).background(background).border(1.dp, border, XlShape)
                    .selectable(selected == option, enabled = enabled, role = Role.RadioButton) { choose(option) }
                    .padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.Top) {
                    RadioButton(selected == option, null, Modifier.padding(top = 3.dp).size(16.dp), enabled = enabled || selected == option,
                        colors = RadioButtonDefaults.colors(selectedColor = Brand, unselectedColor = Gray, disabledSelectedColor = Brand))
                    Spacer(Modifier.width(10.dp))
                    Text(text, Modifier.weight(1f), color = Ink, fontFamily = Inter, fontSize = scaledSp(15f), lineHeight = scaledSp(22.5f))
                    if (correct) Icon(Lucide.CircleCheck, "Đáp án đúng", Modifier.padding(top = 2.dp, start = 8.dp).size(18.dp), tint = GoodText)
                    if (wrong) Icon(Lucide.CircleX, "Câu trả lời sai", Modifier.padding(top = 2.dp, start = 8.dp).size(18.dp), tint = Brand)
                }
            }
        }
        if (right != null) {
            val good = right
            Text(if (good) question.explanation else "Chưa đúng. Hãy nhớ lại nội dung hướng dẫn ở phần này.",
                Modifier.padding(top = 8.dp).fillMaxWidth().clip(LgShape).background(if (good) GoodBg else BadSoft)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                color = if (good) GoodDeep else BadDeep, fontFamily = Inter, fontSize = scaledSp(14f), lineHeight = scaledSp(21.7f))
        }
    }
}

/** h-11 rounded-full button of the quiz: brand filled, or outlined. */
@Composable private fun QuizPill(text: String, icon: ImageVector?, filled: Boolean, onClick: () -> Unit) {
    Row(Modifier.heightIn(min = 44.dp).clip(PillShape).background(if (filled) Brand else Paper)
        .then(if (filled) Modifier else Modifier.border(1.dp, InputLine, PillShape))
        .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) { Icon(icon, null, Modifier.size(18.dp), tint = if (filled) Paper else Ink); Spacer(Modifier.width(8.dp)) }
        Text(text, color = if (filled) Paper else Ink, fontFamily = Inter, fontWeight = if (filled) FontWeight.Bold else FontWeight.SemiBold,
            fontSize = scaledSp(15f))
    }
}
