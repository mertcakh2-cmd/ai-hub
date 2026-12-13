@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)

package com.aihub.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent { AiHubTheme { HubScreen() } }
    }
}

class HubViewModel : ViewModel() {
    private val _all = MutableStateFlow(Catalog.builtIn())
    val all = _all.asStateFlow()
    private val _loading = MutableStateFlow(false)
    val loading = _loading.asStateFlow()
    private val _status = MutableStateFlow("curated catalog")
    val status = _status.asStateFlow()

    init { refresh() }

    fun refresh() {
        if (_loading.value) return
        viewModelScope.launch {
            _loading.value = true
            try {
                val live = withContext(Dispatchers.IO) { Remote.fetch() }
                _all.value = Catalog.merge(Catalog.builtIn(), live)
                _status.value = "live sync OK (" + live.size + " fetched)"
            } catch (e: Exception) {
                _status.value = "offline - curated catalog"
            } finally {
                _loading.value = false
            }
        }
    }
}

@Composable
fun AiHubTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFF8B5CF6),
            background = Color(0xFF05060F),
            surface = Color(0xFF0B1030)
        ),
        content = content
    )
}

// ---------- Liquid glass ----------

private data class Blob(val c: Color, val x: Float, val y: Float, val k: Int, val ph: Float, val r: Float)

@Composable
fun LiquidBackground() {
    val t by rememberInfiniteTransition(label = "bg").animateFloat(
        0f, 1f, infiniteRepeatable(tween(24000, easing = LinearEasing)), label = "t"
    )
    val blobs = remember {
        listOf(
            Blob(Color(0xFF7C3AED), 0.25f, 0.20f, 1, 0.00f, 0.80f),
            Blob(Color(0xFF06B6D4), 0.80f, 0.35f, 2, 0.30f, 0.70f),
            Blob(Color(0xFFEC4899), 0.30f, 0.65f, 1, 0.55f, 0.75f),
            Blob(Color(0xFF3B82F6), 0.75f, 0.80f, 2, 0.80f, 0.85f),
            Blob(Color(0xFFF59E0B), 0.50f, 0.45f, 3, 0.15f, 0.45f)
        )
    }
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF04050D), Color(0xFF0A0F2E), Color(0xFF12081F))))
        blobs.forEach { b ->
            val a = (t * b.k + b.ph) * 2f * PI.toFloat()
            val cx = size.width * (b.x + 0.28f * sin(a))
            val cy = size.height * (b.y + 0.20f * cos(a))
            val r = size.width * b.r
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(b.c.copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(cx, cy), radius = r
                ),
                radius = r, center = Offset(cx, cy)
            )
        }
    }
}

fun Modifier.glass(
    shape: Shape = RoundedCornerShape(24.dp),
    tint: Color = Color.White,
    a: Float = 1f
): Modifier = this
    .clip(shape)
    .background(Brush.verticalGradient(listOf(tint.copy(alpha = 0.20f * a), tint.copy(alpha = 0.05f * a))))
    .drawWithCache {
        val hi = Brush.radialGradient(
            listOf(Color.White.copy(alpha = 0.22f * a), Color.Transparent),
            center = Offset(size.width * 0.12f, 0f),
            radius = (size.width * 0.8f).coerceAtLeast(1f)
        )
        onDrawBehind { drawRect(hi) }
    }
    .border(
        1.dp,
        Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.7f), Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.3f))
        ),
        shape
    )

@Composable
fun Modifier.pressable(onClick: () -> Unit): Modifier {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(
        if (pressed) 0.95f else 1f, spring(dampingRatio = 0.5f, stiffness = 500f), label = "press"
    )
    return this
        .graphicsLayer { scaleX = s; scaleY = s }
        .clickable(interactionSource = src, indication = null, onClick = onClick)
}

fun genreColor(g: String): Color = when (g) {
    "Chat" -> Color(0xFF60A5FA)
    "Coding" -> Color(0xFF34D399)
    "Reasoning" -> Color(0xFFA78BFA)
    "Vision" -> Color(0xFFF472B6)
    "Image" -> Color(0xFFFB923C)
    "Video" -> Color(0xFFF87171)
    "Audio" -> Color(0xFF2DD4BF)
    "Embedding" -> Color(0xFF93C5FD)
    "Open" -> Color(0xFF4ADE80)
    "Fast" -> Color(0xFFFACC15)
    "Search" -> Color(0xFF38BDF8)
    "Multilingual" -> Color(0xFFC084FC)
    "Agents" -> Color(0xFFFB7185)
    else -> Color(0xFFA78BFA)
}

// ---------- Icons ----------

@Composable
fun Mono(name: String, size: Dp) {
    Text(
        name.first().uppercase(),
        color = Color.White,
        fontWeight = FontWeight.ExtraBold,
        fontSize = (size.value * 0.44f).sp
    )
}

@Composable
fun AiIcon(ai: Ai, size: Dp) {
    val hue = (abs(ai.provider.hashCode()) % 360).toFloat()
    val c1 = Color.hsv(hue, 0.6f, 1f)
    val c2 = Color.hsv((hue + 50f) % 360f, 0.85f, 0.65f)
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(c1, c2)))
            .border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        SubcomposeAsyncImage(
            model = "https://www.google.com/s2/favicons?domain=" + domainOf(ai.provider) + "&sz=128",
            contentDescription = ai.name,
            modifier = Modifier.fillMaxSize(),
            loading = { Mono(ai.name, size) },
            error = { Mono(ai.name, size) },
            success = {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.White.copy(alpha = 0.94f))
                        .padding(size * 0.2f),
                    contentAlignment = Alignment.Center
                ) { SubcomposeAsyncImageContent(modifier = Modifier.fillMaxSize()) }
            }
        )
    }
}

// ---------- Pieces ----------

@Composable
fun Header(count: Int, status: String, loading: Boolean, onRefresh: () -> Unit) {
    val rot by rememberInfiniteTransition(label = "r").animateFloat(
        0f, 360f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "rot"
    )
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                "AI Hub",
                style = TextStyle(
                    brush = Brush.linearGradient(listOf(Color.White, Color(0xFFC4B5FD), Color(0xFF67E8F9))),
                    fontSize = 34.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            )
            AnimatedContent(targetState = count.toString() + " AIs  -  " + status, label = "st") {
                Text(it, color = Color.White.copy(alpha = 0.65f), fontSize = 13.sp)
            }
        }
        Box(
            Modifier.pressable(onRefresh).size(46.dp).glass(CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.Refresh, null, tint = Color.White,
                modifier = Modifier.graphicsLayer { rotationZ = if (loading) rot else 0f }
            )
        }
    }
}

@Composable
fun SearchBar(q: String, onChange: (String) -> Unit) {
    Row(
        Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth()
            .height(52.dp)
            .glass(RoundedCornerShape(26.dp))
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.Search, null, tint = Color.White.copy(alpha = 0.8f))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (q.isEmpty()) Text("Search AIs, providers, genres...", color = Color.White.copy(alpha = 0.5f), fontSize = 15.sp)
            BasicTextField(
                value = q, onValueChange = onChange, singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
                cursorBrush = SolidColor(Color.White),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (q.isNotEmpty()) {
            Icon(Icons.Default.Close, null, tint = Color.White, modifier = Modifier.clickable { onChange("") })
        }
    }
}

@Composable
fun GenreChips(sel: String, onSel: (String) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(listOf("All") + GENRES) { g ->
            val on = g == sel
            val tint by animateColorAsState(if (on) genreColor(g) else Color.White, tween(300), label = "chip")
            val a by animateFloatAsState(if (on) 2.2f else 1f, tween(300), label = "chipA")
            Row(
                Modifier
                    .pressable { onSel(g) }
                    .glass(RoundedCornerShape(50), tint, a)
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    (GENRE_EMOJI[g] ?: "") + "  " + g,
                    color = Color.White, fontSize = 14.sp,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun SortBar(v: Float, onChange: (Float) -> Unit) {
    Column(
        Modifier
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .fillMaxWidth()
            .glass(RoundedCornerShape(22.dp))
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(Modifier.fillMaxWidth()) {
            Text("🧠 Smartest", color = Color.White.copy(alpha = 0.5f + 0.5f * (1f - v)), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text("Fastest ⚡", color = Color.White.copy(alpha = 0.5f + 0.5f * v), fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = v, onValueChange = onChange,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color(0xFFA78BFA),
                inactiveTrackColor = Color.White.copy(alpha = 0.2f)
            )
        )
    }
}

@Composable
fun StatBar(label: String, value: Int, color: Color) {
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { go = true }
    val f by animateFloatAsState(if (go) value / 100f else 0f, tween(1000, easing = FastOutSlowInEasing), label = "bar")
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color.White.copy(alpha = 0.6f), fontSize = 10.sp, modifier = Modifier.width(38.dp))
        Box(
            Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color.White.copy(alpha = 0.12f))
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(f.coerceIn(0f, 1f))
                    .clip(RoundedCornerShape(3.dp))
                    .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.6f), color)))
            )
        }
        Text(
            value.toString(), color = Color.White.copy(alpha = 0.8f), fontSize = 10.sp,
            textAlign = TextAlign.End, modifier = Modifier.width(26.dp)
        )
    }
}

@Composable
fun Pill(g: String) {
    Text(
        (GENRE_EMOJI[g] ?: "") + " " + g,
        color = Color.White.copy(alpha = 0.9f), fontSize = 10.sp, maxLines = 1,
        modifier = Modifier
            .glass(RoundedCornerShape(50), genreColor(g), 0.8f)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

@Composable
fun AiCard(ai: Ai, index: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var show by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay((index.coerceAtMost(10) * 45).toLong())
        show = true
    }
    val p by animateFloatAsState(
        if (show) 1f else 0f, spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessLow), label = "in"
    )
    Row(
        modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = p.coerceIn(0f, 1f)
                translationY = (1f - p) * 80f
            }
            .pressable(onClick)
            .glass()
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AiIcon(ai, 56.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(ai.name, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                ai.provider + (if (ai.live) "  -  LIVE" else ""),
                color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp
            )
            Spacer(Modifier.height(8.dp))
            StatBar("Smart", ai.smart, Color(0xFFA78BFA))
            Spacer(Modifier.height(4.dp))
            StatBar("Speed", ai.speed, Color(0xFF22D3EE))
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ai.genres.take(3).forEach { Pill(it) }
            }
        }
    }
}

@Composable
fun GlassButton(text: String, tint: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .pressable(onClick)
            .glass(RoundedCornerShape(20.dp), tint, 1.8f)
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}

@Composable
fun RowScope.Info(label: String, value: String) {
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
        Text(value, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun Detail(ai: Ai, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val pulse by rememberInfiniteTransition(label = "p").animateFloat(
        1f, 1.12f, infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "pulse"
    )
    ModalBottomSheet(
        onDismissRequest = onClose,
        containerColor = Color(0xF00B1030),
        contentColor = Color.White,
        scrimColor = Color.Black.copy(alpha = 0.5f),
        dragHandle = { BottomSheetDefaults.DragHandle(color = Color.White.copy(alpha = 0.4f)) }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 28.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(120.dp)
                        .graphicsLayer { scaleX = pulse; scaleY = pulse }
                        .background(Brush.radialGradient(listOf(Color(0x558B5CF6), Color.Transparent)), CircleShape)
                )
                AiIcon(ai, 84.dp)
            }
            Spacer(Modifier.height(10.dp))
            Text(ai.name, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
            Text(ai.provider + (if (ai.live) "  -  LIVE from OpenRouter" else ""), color = Color.White.copy(alpha = 0.65f), fontSize = 14.sp)
            Spacer(Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) { ai.genres.forEach { Pill(it) } }
            Spacer(Modifier.height(14.dp))
            Text(ai.desc, color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            StatBar("Smart", ai.smart, Color(0xFFA78BFA))
            Spacer(Modifier.height(8.dp))
            StatBar("Speed", ai.speed, Color(0xFF22D3EE))
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth().glass(RoundedCornerShape(20.dp)).padding(14.dp)) {
                Info("Context", ai.ctx)
                Info("Price", ai.price)
                Info("Source", if (ai.live) "Live" else "Curated")
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassButton(if (ai.live) "Chat" else "Open site", Color(0xFF8B5CF6), Modifier.weight(1f)) {
                    try {
                        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ai.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    } catch (e: Exception) {
                        Toast.makeText(ctx, "No browser found", Toast.LENGTH_SHORT).show()
                    }
                }
                GlassButton("Copy ID", Color(0xFF06B6D4), Modifier.weight(1f)) {
                    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("model id", ai.mid))
                    Toast.makeText(ctx, "Copied " + ai.mid, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}

@Composable
fun HubScreen(vm: HubViewModel = viewModel()) {
    val all by vm.all.collectAsState()
    val loading by vm.loading.collectAsState()
    val status by vm.status.collectAsState()
    var q by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf("All") }
    var sort by remember { mutableFloatStateOf(0f) }
    var sel by remember { mutableStateOf<Ai?>(null) }

    val list = remember(all, q, genre, sort) {
        val ql = q.trim().lowercase()
        all.filter {
            (genre == "All" || genre in it.genres) &&
                (ql.isEmpty() || (it.name + " " + it.provider + " " + it.genres.joinToString(" ")).lowercase().contains(ql))
        }.sortedByDescending { it.smart * (1f - sort) + it.speed * sort }
    }

    Box(Modifier.fillMaxSize()) {
        LiquidBackground()
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Header(all.size, status, loading) { vm.refresh() }
            Box(Modifier.fillMaxWidth().height(3.dp)) {
                if (loading) {
                    LinearProgressIndicator(Modifier.fillMaxSize(), color = Color(0xFFA78BFA), trackColor = Color.Transparent)
                }
            }
            SearchBar(q) { q = it }
            Spacer(Modifier.height(10.dp))
            GenreChips(genre) { genre = it }
            Spacer(Modifier.height(6.dp))
            SortBar(sort) { sort = it }
            val nav = WindowInsets.navigationBars.asPaddingValues()
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 20.dp, end = 20.dp, top = 8.dp,
                    bottom = nav.calculateBottomPadding() + 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (list.isEmpty()) {
                    item {
                        Text(
                            "No AI matches your filter", color = Color.White.copy(alpha = 0.6f),
                            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(40.dp)
                        )
                    }
                }
                itemsIndexed(list, key = { _, a -> a.id }) { i, a ->
                    AiCard(a, i, Modifier.animateItemPlacement()) { sel = a }
                }
                item {
                    Text(
                        "Smart / Speed are approximate editorial ratings. Live models come from OpenRouter.",
                        color = Color.White.copy(alpha = 0.4f), fontSize = 11.sp, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(12.dp)
                    )
                }
            }
        }
        sel?.let { Detail(it) { sel = null } }
    }
}
