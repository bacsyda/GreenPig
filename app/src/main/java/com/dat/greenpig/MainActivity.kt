package com.dat.greenpig

import android.app.Activity
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

val Teal = Color(0xFF0F6B5C)
val Teal2 = Color(0xFF1F8577)
val Ink = Color(0xFF1C2321)
val Muted = Color(0xFF5A625F)
val Line = Color(0xFFE3DFD5)
val Cream = Color(0xFFF6F4EF)
val Mint = Color(0xFFE1F0EA)
val Danger = Color(0xFFA33A1F)
val TealBrush = Brush.linearGradient(listOf(Teal, Teal2))

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Teal)) { App() }
        }
    }
}

@Composable
fun App(vm: GoalsVM = viewModel()) {
    var screen by rememberSaveable { mutableStateOf("main") }
    var editId by rememberSaveable { mutableStateOf(0L) }
    BackHandler(screen != "main") { screen = "main" }
    val view = LocalView.current
    SideEffect {
        val w = (view.context as Activity).window
        WindowCompat.getInsetsController(w, view).isAppearanceLightStatusBars = screen != "main"
    }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Cream, Mint)))) {
        val back = { screen = "main" }
        when (screen) {
            "adjust" -> AdjustScreen(vm, back)
            "history" -> HistoryScreen(vm, back)
            "add" -> GoalFormScreen(vm, null, back)
            "edit" -> {
                val g = vm.active.firstOrNull { it.id == editId }
                if (g == null) back() else GoalFormScreen(vm, g, back)
            }
            else -> MainScreen(vm, { screen = "adjust" }, { screen = "history" }, { screen = "add" }) {
                editId = it.id; screen = "edit"
            }
        }
        UpdateHost()
    }
}

// ---------- ảnh ----------

fun decodeImage(ctx: Context, src: Any): ImageBitmap? = runCatching {
    fun open() = if (src is Uri) ctx.contentResolver.openInputStream(src)
    else java.io.File(ctx.filesDir, src as String).inputStream()
    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    open()?.use { BitmapFactory.decodeStream(it, null, o) }
    var s = 1
    while (o.outWidth / s > 800) s *= 2
    val o2 = BitmapFactory.Options().apply { inSampleSize = s }
    open()?.use { BitmapFactory.decodeStream(it, null, o2) }?.asImageBitmap()
}.getOrNull()

@Composable
fun Thumb(src: Any?, mod: Modifier, label: String = "Ảnh") {
    val ctx = LocalContext.current
    val bmp = produceState<ImageBitmap?>(null, src) {
        value = if (src == null) null else withContext(Dispatchers.IO) { decodeImage(ctx, src) }
    }.value
    Box(mod.clip(RoundedCornerShape(12.dp)).background(Color(0xFFE9E5DA)), contentAlignment = Alignment.Center) {
        if (bmp != null) Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Text(label, color = Muted, fontSize = 13.sp)
    }
}

// ---------- thành phần chung ----------

@Composable
fun GradButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val bg = if (enabled) TealBrush else SolidColor(Color(0xFF8A9490))
    Box(
        modifier.height(56.dp).clip(RoundedCornerShape(28.dp)).background(bg)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
}

@Composable
fun TopBar(title: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(12.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(44.dp).clickable(role = Role.Button, onClick = onBack).semantics { contentDescription = "Quay lại" },
            contentAlignment = Alignment.Center,
        ) { Text("‹", fontSize = 34.sp, color = Ink) }
        Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
    }
}

/** Gợi ý: thêm lần lượt 3, 4, 5, 6 số 0 vào sau số đã nhập (nhập 2 -> 2.000, 20.000, 200.000, 2.000.000). */
fun suggestAmounts(typed: Long): List<Long> {
    if (typed <= 0) return emptyList()
    return listOf(1_000L, 10_000L, 100_000L, 1_000_000L)
        .filter { typed <= 999_999_999_999L / it }
        .map { typed * it }
}

@Composable
fun MoneyField(label: String, value: String, big: Boolean = false, onChange: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = value,
            onValueChange = { onChange(it.filter(Char::isDigit).take(12)) },
            label = { Text(label) },
            suffix = { Text("₫") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            supportingText = { if (value.isNotEmpty()) Text(money(value.toLong())) },
            textStyle = LocalTextStyle.current.copy(
                fontSize = if (big) 22.sp else 16.sp,
                fontWeight = if (big) FontWeight.Bold else FontWeight.Normal,
            ),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
        )
        val tips = suggestAmounts(value.toLongOrNull() ?: 0L)
        if (tips.isNotEmpty()) {
            tips.chunked(2).forEach { rowTips ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowTips.forEach { t ->
                        Box(
                            Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(20.dp))
                                .background(Color(0xFFDCEDE8))
                                .border(1.dp, Color(0xFFB9DFD3), RoundedCornerShape(20.dp))
                                .clickable(role = Role.Button, onClickLabel = "Chọn ${money(t)}") { onChange(t.toString()) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                money(t).removeSuffix(" ₫"), color = Color(0xFF0B4A40),
                                fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                            )
                        }
                    }
                    if (rowTips.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun SumRow(label: String, value: String, bold: Boolean = false, color: Color = Ink) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Ink, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
        Text(value, color = color, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
    }
}

// ---------- màn hình chính ----------

@Composable
fun MainScreen(vm: GoalsVM, onAdjust: () -> Unit, onHistory: () -> Unit, onAdd: () -> Unit, onEdit: (Goal) -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var completing by remember { mutableStateOf<Goal?>(null) }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Header(vm.balance, vm.active.sumOf { it.target }, vm.active.size, onAdjust, onHistory)
            Spacer(Modifier.height(8.dp))
            Tabs(tab, vm.active.size, vm.done.size) { tab = it }
            if (tab == 0) ActiveList(vm, Modifier.weight(1f), onEdit) { completing = it }
            else DoneList(vm, Modifier.weight(1f))
        }
        Box(
            Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 20.dp, bottom = 24.dp)
                .shadow(8.dp, CircleShape).size(60.dp).clip(CircleShape).background(TealBrush)
                .clickable(role = Role.Button, onClick = onAdd)
                .semantics { contentDescription = "Thêm mục tiêu" },
            contentAlignment = Alignment.Center,
        ) { Text("+", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Light) }
    }
    completing?.let { CompleteDialog(vm, it) { completing = null } }
}

@Composable
fun Header(balance: Long, total: Long, count: Int, onAdjust: () -> Unit, onHistory: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF0B4A40), Teal, Teal2)))
    ) {
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(20.dp, 24.dp, 20.dp, 20.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    Modifier.clickable(role = Role.Button, onClickLabel = "Thay đổi số tiền hiện có", onClick = onAdjust),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("Số tiền hiện có", color = Color.White, fontSize = 14.sp)
                    Text(money(balance), color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold)
                    Box(Modifier.clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.2f)).padding(12.dp, 5.dp)) {
                        Text("Chạm để thay đổi", color = Color.White, fontSize = 13.sp)
                    }
                }
                Box(
                    Modifier.height(36.dp).clip(RoundedCornerShape(18.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                        .clickable(role = Role.Button, onClick = onHistory).padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) { Text("Lịch sử", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
            }
            if (count > 0) {
                Spacer(Modifier.height(16.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.15f)).padding(14.dp, 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text("Tổng cần đạt · $count mục tiêu", color = Color.White, fontSize = 12.sp)
                        Text(money(total), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Còn thiếu", color = Color.White, fontSize = 12.sp)
                        Text(money((total - balance).coerceAtLeast(0L)), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun Tabs(sel: Int, a: Int, b: Int, onSel: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        listOf("Đang thực hiện ($a)", "Đã hoàn thành ($b)").forEachIndexed { i, t ->
            val on = sel == i
            Box(
                Modifier.weight(1f).height(44.dp).clickable(role = Role.Tab) { onSel(i) }.drawBehind {
                    val h = (if (on) 3.dp else 1.dp).toPx()
                    drawRect(if (on) Teal else Line, Offset(0f, size.height - h), Size(size.width, h))
                },
                contentAlignment = Alignment.Center,
            ) {
                Text(t, color = if (on) Teal else Muted, fontSize = 15.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium)
            }
        }
    }
}

@Composable
fun ActiveList(vm: GoalsVM, mod: Modifier, onEdit: (Goal) -> Unit, onTick: (Goal) -> Unit) {
    val lazy = rememberLazyListState()
    val reorder = rememberReorderableLazyListState(lazy) { from, to -> vm.move(from.index, to.index) }
    var rem = vm.balance.coerceAtLeast(0L)
    val funded = vm.active.map { val f = minOf(rem, it.target); rem -= f; f }
    Column(mod) {
        Text(
            "Chạm để sửa · giữ và kéo để đổi thứ tự · chạm vòng tròn khi hoàn thành",
            Modifier.padding(20.dp, 8.dp, 20.dp, 0.dp), color = Muted, fontSize = 13.sp,
        )
        if (vm.active.isEmpty()) {
            Text("Chưa có mục tiêu nào. Bấm “Thêm mục tiêu” để bắt đầu.", Modifier.padding(20.dp), color = Muted)
        }
        LazyColumn(
            Modifier.weight(1f), state = lazy,
            contentPadding = PaddingValues(20.dp, 18.dp, 20.dp, 110.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            itemsIndexed(vm.active, key = { _, g -> g.id }) { i, g ->
                ReorderableItem(reorder, key = g.id) { dragging ->
                    GoalCard(
                        i, g, funded.getOrElse(i) { 0L }, dragging, { onTick(g) }, { onEdit(g) },
                        Modifier.longPressDraggableHandle(onDragStopped = { vm.commit() }),
                    )
                }
            }
        }
    }
}

@Composable
fun GoalCard(i: Int, g: Goal, funded: Long, dragging: Boolean, onTick: () -> Unit, onEdit: () -> Unit, dragMod: Modifier) {
    val first = i == 0
    val shape = RoundedCornerShape(16.dp)
    val base = when (i) { 0 -> "Đang thực hiện"; 1 -> "Tiếp theo"; else -> "Đang chờ" }
    val detail = when {
        funded >= g.target -> "đủ tiền, sẵn sàng hoàn thành"
        funded > 0 -> "còn thiếu ${money(g.target - funded)}"
        else -> "chưa bắt đầu"
    }
    val progress = (funded.toFloat() / g.target.coerceAtLeast(1)).coerceIn(0f, 1f)
    val size = listOf(40, 34, 30)[minOf(i, 2)]
    val badgeBrush = when (i) {
        0 -> TealBrush
        1 -> Brush.linearGradient(listOf(Color(0xFFC4E5DB), Color(0xFF8FC7B8)))
        else -> Brush.linearGradient(listOf(Color(0xFFEAF5F1), Color(0xFFC9E5DC)))
    }
    Box(
        dragMod.clickable(role = Role.Button, onClickLabel = "Sửa mục tiêu", onClick = onEdit).graphicsLayer { scaleX = if (dragging) 1.02f else 1f; scaleY = if (dragging) 1.02f else 1f }
            .shadow(if (dragging) 12.dp else 0.dp, shape)
    ) {
        Row(
            Modifier.fillMaxWidth().clip(shape)
                .background(if (first) Brush.linearGradient(listOf(Color.White, Color(0xFFD5EBE4))) else SolidColor(Color.White))
                .border(if (first) 2.dp else 1.dp, if (first) Teal else Line, shape)
                .padding(14.dp, 14.dp, 8.dp, 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Thumb(g.image, Modifier.size(80.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(g.name, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text("Cần ${money(g.target)}", color = Muted, fontSize = 14.sp)
                Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(Line)) {
                    Box(Modifier.fillMaxWidth(progress).height(8.dp).background(Brush.horizontalGradient(listOf(Teal, Color(0xFF4FC3A1)))))
                }
                Text("$base · $detail", color = if (first) Teal else Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(44.dp).clickable(role = Role.Checkbox, onClickLabel = "Đánh dấu hoàn thành ${g.name}", onClick = onTick),
                    contentAlignment = Alignment.Center,
                ) { Box(Modifier.size(26.dp).border(2.dp, Teal, CircleShape)) }
                Text("≡", color = Muted, fontSize = 22.sp)
            }
        }
        Box(
            Modifier.align(Alignment.TopStart).offset((-8).dp, (-10).dp).size(size.dp).clip(CircleShape)
                .background(badgeBrush).border(2.dp, Cream, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "${i + 1}", color = if (i == 0) Color.White else Color(0xFF0B4A40),
                fontSize = (listOf(18, 16, 14)[minOf(i, 2)]).sp, fontWeight = FontWeight.ExtraBold,
            )
        }
    }
}

@Composable
fun DoneList(vm: GoalsVM, mod: Modifier) {
    var deleting by remember { mutableStateOf<Goal?>(null) }
    deleting?.let { g ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Xóa “${g.name}”?") },
            text = { Text("Chỉ xóa mục tiêu khỏi danh sách đã hoàn thành. Số tiền đã chi vẫn giữ trong lịch sử và không được hoàn lại.") },
            confirmButton = { TextButton(onClick = { vm.deleteDone(g); deleting = null }) { Text("Xóa", color = Danger) } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Hủy") } },
        )
    }
    LazyColumn(
        mod, contentPadding = PaddingValues(20.dp, 22.dp, 20.dp, 110.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        if (vm.done.isEmpty()) item { Text("Chưa có mục tiêu nào hoàn thành.", color = Muted) }
        items(vm.done, key = { it.id }) { g ->
            val shape = RoundedCornerShape(16.dp)
            Box {
                Row(
                    Modifier.fillMaxWidth().clip(shape).background(Color.White).border(1.dp, Line, shape)
                        .clickable(role = Role.Button, onClickLabel = "Xóa mục tiêu đã hoàn thành") { deleting = g }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Thumb(g.image, Modifier.size(80.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(g.name, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text("Mục tiêu ${money(g.target)}", color = Muted, fontSize = 14.sp)
                        Text("Đã chi ${money(g.spent)}", color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text("Hoàn thành ${fmtDate(g.doneAt)}", color = Teal, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Box(
                    Modifier.align(Alignment.TopStart).offset((-8).dp, (-10).dp).size(32.dp).clip(CircleShape)
                        .background(TealBrush).border(2.dp, Cream, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Text("✓", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
fun CompleteDialog(vm: GoalsVM, g: Goal, onClose: () -> Unit) {
    var spent by remember { mutableStateOf(g.target.toString()) }
    val v = spent.toLongOrNull() ?: 0L
    val ok = v > 0 && v <= vm.balance
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Hoàn thành “${g.name}”?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Mục tiêu ${money(g.target)}", color = Muted)
                MoneyField("Số tiền đã chi thực tế", spent) { spent = it }
                SumRow("Số tiền hiện có", money(vm.balance))
                SumRow("Trừ đã chi", "− " + money(v))
                SumRow("Còn lại", money(vm.balance - v), true, if (ok) Ink else Danger)
                if (v > vm.balance) Text("Số đã chi vượt số tiền hiện có.", color = Danger, fontSize = 13.sp)
                Text("Mục tiêu chuyển sang “Đã hoàn thành”, các mục phía dưới tự đẩy lên.", color = Muted, fontSize = 13.sp)
            }
        },
        confirmButton = { TextButton(onClick = { vm.complete(g, v); onClose() }, enabled = ok) { Text("Xác nhận") } },
        dismissButton = { TextButton(onClick = onClose) { Text("Hủy") } },
    )
}

// ---------- thay đổi số tiền ----------

@Composable
fun AdjustScreen(vm: GoalsVM, onDone: () -> Unit) {
    var add by remember { mutableStateOf(true) }
    var amt by remember { mutableStateOf("") }
    var why by remember { mutableStateOf("") }
    val v = amt.toLongOrNull() ?: 0L
    val after = if (add) vm.balance + v else vm.balance - v
    val ok = v > 0 && why.isNotBlank() && after >= 0
    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())) {
        TopBar("Thay đổi số tiền", onDone)
        Column(Modifier.padding(20.dp, 12.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White).padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Số tiền hiện có", color = Muted)
                Text(money(vm.balance), color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFFE9E5DA)).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("Thêm tiền" to true, "Bớt tiền" to false).forEach { (t, isAdd) ->
                    val on = add == isAdd
                    Box(
                        Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(10.dp))
                            .background(if (on) TealBrush else SolidColor(Color.Transparent))
                            .clickable(role = Role.Tab) { add = isAdd },
                        contentAlignment = Alignment.Center,
                    ) { Text(t, color = if (on) Color.White else Color(0xFF3E4642), fontWeight = FontWeight.Bold) }
                }
            }
            MoneyField(if (add) "Số tiền thêm" else "Số tiền bớt", amt, big = true) { amt = it }
            OutlinedTextField(
                value = why, onValueChange = { why = it }, label = { Text("Lý do / mục đích") },
                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
            )
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFFDCEDE8), Color(0xFFB9DFD3)))).padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Sau khi lưu", color = Color(0xFF0B4A40))
                Text(money(after), color = if (after >= 0) Color(0xFF0B4A40) else Danger, fontWeight = FontWeight.Bold)
            }
            if (after < 0) Text("Số tiền bớt vượt quá số tiền hiện có.", color = Danger, fontSize = 13.sp)
            GradButton("Lưu thay đổi", Modifier.fillMaxWidth().navigationBarsPadding(), ok) {
                vm.adjust(if (add) v else -v, why); onDone()
            }
        }
    }
}

// ---------- lịch sử ----------

@Composable
fun HistoryScreen(vm: GoalsVM, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        TopBar("Lịch sử thay đổi", onBack)
        LazyColumn(
            contentPadding = PaddingValues(20.dp, 12.dp, 20.dp, 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (vm.txns.isEmpty()) item { Text("Chưa có thay đổi nào.", color = Muted) }
            items(vm.txns, key = { it.id }) { t ->
                val shape = RoundedCornerShape(14.dp)
                Row(
                    Modifier.fillMaxWidth().clip(shape).background(Color.White).border(1.dp, Line, shape).padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(t.reason, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        if (t.forGoal) {
                            Box(Modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xFFDCEDE8)).padding(8.dp, 2.dp)) {
                                Text("Chi cho mục tiêu", color = Color(0xFF0B4A40), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Text(fmtDateTime(t.time), color = Muted, fontSize = 13.sp)
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val pos = t.amount >= 0
                        Text(
                            (if (pos) "+ " else "− ") + money(kotlin.math.abs(t.amount)),
                            color = if (pos) Teal else Danger, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                        )
                        Text("Còn ${money(t.after)}", color = Muted, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

// ---------- thêm / sửa mục tiêu ----------

@Composable
fun GoalFormScreen(vm: GoalsVM, goal: Goal?, onDone: () -> Unit) {
    var uri by remember { mutableStateOf<Uri?>(null) }
    var name by remember { mutableStateOf(goal?.name ?: "") }
    var amt by remember { mutableStateOf(goal?.target?.toString() ?: "") }
    var confirmDelete by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) uri = it }
    val v = amt.toLongOrNull() ?: 0L
    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())) {
        TopBar(if (goal == null) "Thêm mục tiêu" else "Sửa mục tiêu", onDone)
        Column(Modifier.padding(20.dp, 12.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Thumb(
                uri ?: goal?.image,
                Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button) {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                "Chạm để thêm ảnh",
            )
            OutlinedTextField(
                value = name, onValueChange = { name = it }, label = { Text("Tên mục tiêu") },
                singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
            )
            MoneyField("Số tiền cần đạt", amt) { amt = it }
            GradButton(
                if (goal == null) "Lưu mục tiêu" else "Lưu thay đổi",
                Modifier.fillMaxWidth(), name.isNotBlank() && v > 0,
            ) {
                if (goal == null) vm.addGoal(name, v, uri) else vm.updateGoal(goal, name, v, uri)
                onDone()
            }
            if (goal != null) {
                Box(
                    Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(26.dp))
                        .border(1.5.dp, Danger, RoundedCornerShape(26.dp))
                        .clickable(role = Role.Button) { confirmDelete = true },
                    contentAlignment = Alignment.Center,
                ) { Text("Xóa mục tiêu", color = Danger, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
            }
            Spacer(Modifier.navigationBarsPadding())
        }
    }
    if (confirmDelete && goal != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Xóa “${goal.name}”?") },
            text = { Text("Mục tiêu và ảnh sẽ bị xóa khỏi danh sách. Số tiền hiện có không thay đổi.") },
            confirmButton = { TextButton(onClick = { vm.deleteGoal(goal); onDone() }) { Text("Xóa", color = Danger) } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Hủy") } },
        )
    }
}

// ---------- cập nhật online ----------

@Composable
fun UpdateHost() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var info by remember { mutableStateOf<Updater.Info?>(null) }
    var progress by remember { mutableIntStateOf(-1) }
    var file by remember { mutableStateOf<File?>(null) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { info = Updater.check() }
    val downloading = progress in 0..99
    info?.let { i ->
        AlertDialog(
            onDismissRequest = { if (!downloading) info = null },
            title = { Text("Có bản cập nhật mới") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Bản build ${i.build} (đang dùng ${BuildConfig.VERSION_CODE}).")
                    if (i.notes.isNotBlank()) Text(i.notes, color = Muted, fontSize = 14.sp)
                    if (downloading) LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth())
                    if (failed) Text("Tải thất bại, hãy thử lại.", color = Danger, fontSize = 14.sp)
                }
            },
            confirmButton = {
                TextButton(enabled = !downloading, onClick = {
                    val f = file
                    if (f != null) Updater.install(ctx, f)
                    else {
                        failed = false; progress = 0
                        scope.launch {
                            runCatching {
                                val d = Updater.download(ctx, i.url) { progress = it }
                                file = d
                                Updater.install(ctx, d)
                            }.onFailure { failed = true; progress = -1 }
                        }
                    }
                }) { Text(if (file != null) "Cài đặt" else "Cập nhật ngay") }
            },
            dismissButton = { TextButton(enabled = !downloading, onClick = { info = null }) { Text("Để sau") } },
        )
    }
}
