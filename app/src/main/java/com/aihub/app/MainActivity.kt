@file:OptIn(ExperimentalLayoutApi::class)

package com.aihub.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent { AiHubTheme { AppRoot() } }
    }
}

fun copyText(ctx: Context, text: String) {
    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("AI Hub", text))
    Toast.makeText(ctx, "Copied", Toast.LENGTH_SHORT).show()
}

class HubViewModel : ViewModel() {
    private val _models = MutableStateFlow(Remote.seeds())
    val models = _models.asStateFlow()
    private val _loading = MutableStateFlow(false)
    val loading = _loading.asStateFlow()
    private val _status = MutableStateFlow("built-in keyless list")
    val status = _status.asStateFlow()
    private val _chats = MutableStateFlow<Map<String, List<Msg>>>(emptyMap())
    val chats = _chats.asStateFlow()
    private val _busy = MutableStateFlow<String?>(null)
    val busy = _busy.asStateFlow()
    private val _dead = MutableStateFlow<Set<String>>(emptySet())
    val dead = _dead.asStateFlow()

    private var job: Job? = null
    private var nextId = 1L

    @Volatile
    private var stopped = false

    init {
        refresh()
    }

    fun refresh() {
        if (_loading.value) return
        viewModelScope.launch {
            _loading.value = true
            try {
                val (list, st) = withContext(Dispatchers.IO) { Remote.fetchAll() }
                _models.value = list
                _dead.value = emptySet()
                _status.value = st
            } catch (e: Exception) {
                _status.value = "offline, built-in keyless list"
            } finally {
                _loading.value = false
            }
        }
    }

    private fun edit(aid: String, f: (List<Msg>) -> List<Msg>) {
        _chats.update { m -> m + (aid to f(m[aid] ?: emptyList())) }
    }

    private fun patch(aid: String, mid: Long, f: (Msg) -> Msg) {
        edit(aid) { l -> l.map { if (it.id == mid) f(it) else it } }
    }

    fun send(ai: Ai, text: String) {
        val t = text.trim()
        if (t.isEmpty() || _busy.value != null) return
        val user = Msg(nextId++, "user", t)
        val bot = Msg(nextId++, "assistant", "")
        edit(ai.id) { it + user + bot }
        _busy.value = ai.id
        stopped = false
        job = viewModelScope.launch {
            try {
                if (ai.image) {
                    patch(ai.id, bot.id) { it.copy(imageUrl = ChatApi.imageUrl(ai, t)) }
                } else {
                    val history = (_chats.value[ai.id] ?: emptyList()).filter { it.id != bot.id }
                    withContext(Dispatchers.IO) {
                        ChatApi.stream(ai, history, { stopped }) { d ->
                            patch(ai.id, bot.id) { it.copy(text = it.text + d) }
                        }
                    }
                    val cur = (_chats.value[ai.id] ?: emptyList()).firstOrNull { it.id == bot.id }
                    if (cur != null && cur.text.isBlank()) {
                        val msg = if (stopped) "Stopped." else "No response. The free gateway may be busy, try again."
                        patch(ai.id, bot.id) { it.copy(text = msg, error = !stopped) }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: ChatException) {
                val msg = when (e.code) {
                    401, 402, 403 -> {
                        _dead.update { it + ai.id }
                        "This model now needs an API key, so it is no longer free. Pick another AI from the menu above."
                    }
                    404 -> {
                        _dead.update { it + ai.id }
                        "This model is not available on the free gateway anymore. Pick another AI."
                    }
                    429 -> "Rate limit reached on the free keyless tier. Wait a minute and try again."
                    else -> "Error " + e.code + ": " + (e.message ?: "")
                }
                patch(ai.id, bot.id) { it.copy(text = msg, error = true) }
            } catch (e: Exception) {
                if (!stopped) {
                    patch(ai.id, bot.id) { it.copy(text = "Network error: " + (e.message ?: "unknown"), error = true) }
                }
            } finally {
                _busy.value = null
            }
        }
    }

    fun stop() {
        stopped = true
        ChatApi.cancel()
        job?.cancel()
    }

    fun retry(ai: Ai) {
        if (_busy.value != null) return
        val l = _chats.value[ai.id] ?: return
        val lastUser = l.lastOrNull { it.role == "user" } ?: return
        val idx = l.indexOfLast { it.id == lastUser.id }
        edit(ai.id) { it.take(idx) }
        send(ai, lastUser.text)
    }

    fun clear(aid: String) {
        if (_busy.value == aid) stop()
        _chats.update { it - aid }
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

@Composable
fun AppRoot(vm: HubViewModel = viewModel()) {
    val models by vm.models.collectAsState()
    val dead by vm.dead.collectAsState()
    val loading by vm.loading.collectAsState()
    val status by vm.status.collectAsState()
    val chats by vm.chats.collectAsState()
    val busy by vm.busy.collectAsState()
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    val visible = remember(models, dead) { models.filter { it.id !in dead } }

    Crossfade(targetState = openId, animationSpec = tween(300), label = "nav") { id ->
        val ai = models.firstOrNull { it.id == id }
        if (ai == null) {
            HubScreen(visible, loading, status, { vm.refresh() }, { openId = it.id })
        } else {
            ChatScreen(
                ai = ai,
                models = visible,
                messages = chats[ai.id] ?: emptyList(),
                busy = busy == ai.id,
                onSend = { vm.send(ai, it) },
                onStop = { vm.stop() },
                onRetry = { vm.retry(ai) },
                onNew = { vm.clear(ai.id) },
                onPick = { openId = it.id },
                onBack = { openId = null }
            )
        }
    }
}

@Composable
fun HubScreen(
    models: List<Ai>,
    loading: Boolean,
    status: String,
    onRefresh: () -> Unit,
    onOpen: (Ai) -> Unit
) {
    val rot by rememberInfiniteTransition(label = "r").animateFloat(
        0f, 360f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "rot"
    )
    LiquidRoot(DEFAULT_BLOBS) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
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
                    Text(
                        models.size.toString() + " keyless AIs  -  " + status,
                        color = Color.White.copy(alpha = 0.65f), fontSize = 13.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                GlassPanel(Modifier.pressable(onRefresh).size(46.dp), CircleShape) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Refresh, null, tint = Color.White,
                            modifier = Modifier.graphicsLayer { rotationZ = if (loading) rot else 0f }
                        )
                    }
                }
            }
            val nav = WindowInsets.navigationBars.asPaddingValues()
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 20.dp, end = 20.dp, top = 4.dp,
                    bottom = nav.calculateBottomPadding() + 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item { InfoCard() }
                itemsIndexed(models, key = { _, a -> a.id }) { i, a -> HubCard(a, i, onOpen) }
                item {
                    Text(
                        "Free keyless gateways change over time. If a model starts asking for a key it is hidden automatically.",
                        color = Color.White.copy(alpha = 0.45f), fontSize = 11.sp, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun InfoCard() {
    GlassPanel(Modifier.fillMaxWidth(), RoundedCornerShape(24.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text("Chat with free AIs, no API key", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.size(4.dp))
            Text(
                "Pick an AI. If it has its own app, the chat looks like that app. Otherwise you get a liquid glass space. Free tiers allow roughly 10 messages a minute.",
                color = Color.White.copy(alpha = 0.75f), fontSize = 13.sp, lineHeight = 18.sp
            )
        }
    }
}

@Composable
fun Tag(text: String) {
    Text(
        text,
        color = Color.White.copy(alpha = 0.9f),
        fontSize = 11.sp,
        maxLines = 1,
        modifier = Modifier
            .glass(RoundedCornerShape(50), Color.White, 0.9f)
            .padding(horizontal = 9.dp, vertical = 4.dp)
    )
}

@Composable
fun HubCard(ai: Ai, index: Int, onOpen: (Ai) -> Unit) {
    val theme = remember(ai.id) { themeFor(ai) }
    var show by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay((index.coerceAtMost(8) * 60).toLong())
        show = true
    }
    val p by animateFloatAsState(
        if (show) 1f else 0f, spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessLow), label = "in"
    )
    GlassPanel(
        Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = p.coerceIn(0f, 1f)
                translationY = (1f - p) * 70f
            }
            .pressable { onOpen(ai) }
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            AiIcon(ai.brand, ai.name, 54.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    ai.name, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    ai.brand + "  -  via " + ai.host,
                    color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.size(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Tag(if (ai.image) "🎨 Image" else "💬 Chat")
                    Tag("🔓 No key")
                    Tag(if (theme.glass) "✨ Liquid glass" else "📱 " + theme.name + " look")
                }
            }
            Text("›", color = Color.White.copy(alpha = 0.7f), fontSize = 28.sp)
        }
    }
}
