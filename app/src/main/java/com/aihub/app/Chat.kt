@file:OptIn(ExperimentalMaterial3Api::class)

package com.aihub.app

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent

private const val FENCE = "\u0060\u0060\u0060"

@Composable
fun SystemBarsEffect(dark: Boolean) {
    val view = LocalView.current
    DisposableEffect(dark) {
        val w = (view.context as? Activity)?.window
        if (w != null) {
            val c = WindowCompat.getInsetsController(w, view)
            c.isAppearanceLightStatusBars = !dark
            c.isAppearanceLightNavigationBars = !dark
        }
        onDispose {
            val w2 = (view.context as? Activity)?.window
            if (w2 != null) {
                val c2 = WindowCompat.getInsetsController(w2, view)
                c2.isAppearanceLightStatusBars = false
                c2.isAppearanceLightNavigationBars = false
            }
        }
    }
}

@Composable
fun ChatScreen(
    ai: Ai,
    models: List<Ai>,
    messages: List<Msg>,
    busy: Boolean,
    onSend: (String) -> Unit,
    onStop: () -> Unit,
    onRetry: () -> Unit,
    onNew: () -> Unit,
    onPick: (Ai) -> Unit,
    onBack: () -> Unit
) {
    val theme = remember(ai.id) { themeFor(ai) }
    BackHandler(onBack = onBack)
    SystemBarsEffect(theme.dark)
    val bg0 = theme.bg.first()
    val scheme = if (theme.dark) {
        darkColorScheme(primary = theme.accent, background = bg0, surface = theme.input, onSurface = theme.text, onBackground = theme.text)
    } else {
        lightColorScheme(primary = theme.accent, background = bg0, surface = theme.input, onSurface = theme.text, onBackground = theme.text)
    }
    val body: @Composable () -> Unit = {
        ChatBody(ai, models, theme, messages, busy, onSend, onStop, onRetry, onNew, onPick, onBack)
    }
    MaterialTheme(colorScheme = scheme) {
        if (theme.glass) {
            LiquidRoot(theme.bg) { body() }
        } else {
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(theme.bg))) { body() }
        }
    }
}

@Composable
fun ChatBody(
    ai: Ai,
    models: List<Ai>,
    theme: ChatTheme,
    messages: List<Msg>,
    busy: Boolean,
    onSend: (String) -> Unit,
    onStop: () -> Unit,
    onRetry: () -> Unit,
    onNew: () -> Unit,
    onPick: (Ai) -> Unit,
    onBack: () -> Unit
) {
    val lastBotId = messages.lastOrNull { it.role == "assistant" }?.id
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        ChatTopBar(ai, models, theme, onBack, onNew, onPick)
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (messages.isEmpty()) {
                EmptyState(ai, theme, onSend)
            } else {
                LazyColumn(
                    reverseLayout = true,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(messages.asReversed(), key = { it.id }) { m ->
                        MessageRow(m, ai, theme, m.id == lastBotId, busy, onRetry)
                    }
                }
            }
        }
        InputBar(theme, busy, ai.image, onSend, onStop)
    }
}

@Composable
fun ChatTopBar(
    ai: Ai,
    models: List<Ai>,
    theme: ChatTheme,
    onBack: () -> Unit,
    onNew: () -> Unit,
    onPick: (Ai) -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    val row: @Composable () -> Unit = {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Text("‹", color = theme.text, fontSize = 30.sp)
            }
            Spacer(Modifier.weight(1f))
            Box {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { menu = true }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AiIcon(ai.brand, ai.name, 30.dp)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(ai.name, color = theme.text, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(theme.name + "  -  " + ai.host, color = theme.sub, fontSize = 11.sp, maxLines = 1)
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("▾", color = theme.sub, fontSize = 14.sp)
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    models.forEach { m ->
                        DropdownMenuItem(
                            text = { Text(m.name) },
                            onClick = {
                                menu = false
                                onPick(m)
                            },
                            leadingIcon = { AiIcon(m.brand, m.name, 24.dp) }
                        )
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onNew) {
                Icon(Icons.Default.Add, null, tint = theme.text)
            }
        }
    }
    if (theme.glass) {
        GlassPanel(Modifier.padding(12.dp).fillMaxWidth(), RoundedCornerShape(28.dp)) { row() }
    } else {
        Box(Modifier.fillMaxWidth()) { row() }
    }
}

@Composable
fun EmptyState(ai: Ai, theme: ChatTheme, onSend: (String) -> Unit) {
    val prompts = if (ai.image) {
        listOf(
            "A neon city at night, glass reflections",
            "A cute robot painting a sunset",
            "A cozy cabin in a snowy forest, watercolor",
            "Futuristic phone UI floating in space"
        )
    } else {
        listOf(
            "Explain how black holes form",
            "Write a Kotlin function that reverses a string",
            "Give me a simple 3-day workout plan",
            "Summarize the plot of Inception"
        )
    }
    val chipBg = if (theme.glass) Color.White.copy(alpha = 0.12f) else theme.input
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (theme.sparkle) {
            Text(
                "Hello",
                style = TextStyle(
                    brush = Brush.linearGradient(listOf(theme.accent, theme.accent2)),
                    fontSize = 54.sp,
                    fontWeight = FontWeight.Medium
                )
            )
            Text("How can I help you today?", color = theme.sub, fontSize = 22.sp)
        } else {
            AiIcon(ai.brand, ai.name, 72.dp)
            Spacer(Modifier.height(16.dp))
            Text(
                theme.greeting,
                color = theme.text,
                fontSize = 26.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = if (theme.serif) FontFamily.Serif else FontFamily.Default,
                textAlign = TextAlign.Center
            )
        }
        Spacer(Modifier.height(28.dp))
        prompts.forEach { p ->
            AssistChip(
                onClick = { onSend(p) },
                label = { Text(p, color = theme.text, fontSize = 14.sp) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                shape = RoundedCornerShape(16.dp),
                colors = AssistChipDefaults.assistChipColors(containerColor = chipBg, labelColor = theme.text)
            )
        }
    }
}

@Composable
fun InputBar(theme: ChatTheme, busy: Boolean, image: Boolean, onSend: (String) -> Unit, onStop: () -> Unit) {
    var text by remember { mutableStateOf("") }
    val doSend = {
        val t = text.trim()
        if (t.isNotEmpty()) {
            onSend(t)
            text = ""
        }
    }
    val shape = RoundedCornerShape(28.dp)
    val bar: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.Bottom) {
            TextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text(if (image) "Describe an image..." else "Message", color = theme.sub) },
                maxLines = 5,
                colors = TextFieldDefaults.colors(
                    focusedTextColor = theme.text,
                    unfocusedTextColor = theme.text,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    cursorColor = theme.accent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedPlaceholderColor = theme.sub,
                    unfocusedPlaceholderColor = theme.sub
                )
            )
            Spacer(Modifier.width(6.dp))
            FilledIconButton(
                onClick = { if (busy) onStop() else doSend() },
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = theme.accent,
                    contentColor = theme.onAccent
                )
            ) {
                Text(if (busy) "■" else "↑", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
    if (theme.glass) {
        GlassPanel(Modifier.padding(horizontal = 12.dp, vertical = 8.dp).fillMaxWidth(), shape) {
            Box(Modifier.padding(6.dp)) { bar() }
        }
    } else {
        Box(
            Modifier
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .fillMaxWidth()
                .clip(shape)
                .background(theme.input)
                .padding(6.dp)
        ) { bar() }
    }
}

@Composable
fun MessageRow(m: Msg, ai: Ai, theme: ChatTheme, isLastBot: Boolean, busy: Boolean, onRetry: () -> Unit) {
    val ctx = LocalContext.current
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val p by animateFloatAsState(if (shown) 1f else 0f, tween(320), label = "msgIn")
    val anim = Modifier.graphicsLayer {
        alpha = p
        translationY = (1f - p) * 28f
    }
    if (m.role == "user") {
        val shape = RoundedCornerShape(22.dp, 22.dp, 6.dp, 22.dp)
        val bubble = if (theme.glass) Modifier.glass(shape, theme.accent, 1.8f) else Modifier.clip(shape).background(theme.userBubble)
        Row(Modifier.fillMaxWidth().then(anim), horizontalArrangement = Arrangement.End) {
            Text(
                m.text,
                color = theme.onUser,
                fontSize = 16.sp,
                lineHeight = 23.sp,
                modifier = Modifier.widthIn(max = 300.dp).then(bubble).padding(horizontal = 16.dp, vertical = 11.dp)
            )
        }
    } else {
        val shape = RoundedCornerShape(6.dp, 22.dp, 22.dp, 22.dp)
        val ab = theme.aiBubble
        val wrap = when {
            theme.glass -> Modifier.glass(shape, Color.White, 1f).padding(14.dp)
            ab != null -> Modifier.clip(shape).background(ab).padding(14.dp)
            else -> Modifier
        }
        val url = m.imageUrl
        Row(Modifier.fillMaxWidth().then(anim)) {
            AiIcon(ai.brand, ai.name, 30.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Box(wrap) {
                    when {
                        url != null -> ImageResult(url, theme)
                        m.error -> Text(m.text, color = Color(0xFFFF6B6B), fontSize = 15.sp)
                        m.text.isEmpty() -> TypingDots(theme)
                        else -> Markdown(m.text, theme)
                    }
                }
                val generating = busy && isLastBot
                if (!generating && (m.text.isNotEmpty() || url != null)) {
                    Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        if (url == null && !m.error) {
                            Text(
                                "Copy", color = theme.sub, fontSize = 13.sp,
                                modifier = Modifier.clickable { copyText(ctx, m.text) }.padding(vertical = 4.dp)
                            )
                        }
                        if (isLastBot) {
                            Text(
                                "Retry", color = theme.sub, fontSize = 13.sp,
                                modifier = Modifier.clickable { onRetry() }.padding(vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TypingDots(theme: ChatTheme) {
    val tr = rememberInfiniteTransition(label = "dots")
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.padding(vertical = 8.dp)) {
        for (i in 0 until 3) {
            val a by tr.animateFloat(
                0.25f, 1f,
                infiniteRepeatable(tween(500, delayMillis = i * 160), RepeatMode.Reverse),
                label = "d" + i
            )
            Box(
                Modifier
                    .size(8.dp)
                    .graphicsLayer {
                        alpha = a
                        scaleX = 0.6f + 0.4f * a
                        scaleY = 0.6f + 0.4f * a
                    }
                    .background(theme.accent, CircleShape)
            )
        }
    }
}

@Composable
fun ImageResult(url: String, theme: ChatTheme) {
    SubcomposeAsyncImage(
        model = url,
        contentDescription = "Generated image",
        modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(18.dp)),
        loading = {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { TypingDots(theme) }
        },
        error = {
            Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                Text(
                    "Could not load the image. The free tier allows about one image every 15 seconds. Tap Retry.",
                    color = theme.sub, fontSize = 14.sp, textAlign = TextAlign.Center
                )
            }
        },
        success = { SubcomposeAsyncImageContent() }
    )
}

// ---------- tiny markdown ----------

data class Part(val code: Boolean, val body: String, val lang: String)

fun splitFences(src: String): List<Part> {
    val out = ArrayList<Part>()
    val buf = StringBuilder()
    var inCode = false
    var lang = ""
    for (line in src.split("\n")) {
        if (line.trimStart().startsWith(FENCE)) {
            if (inCode) {
                out.add(Part(true, buf.toString().trimEnd('\n'), lang))
                buf.setLength(0)
                inCode = false
            } else {
                if (buf.isNotBlank()) out.add(Part(false, buf.toString().trim('\n'), ""))
                buf.setLength(0)
                inCode = true
                lang = line.trim().removePrefix(FENCE).trim()
            }
        } else {
            buf.append(line).append('\n')
        }
    }
    if (buf.isNotBlank()) out.add(Part(inCode, buf.toString().trimEnd('\n'), if (inCode) lang else ""))
    return out
}

fun inlineMd(src: String, accent: Color): AnnotatedString = buildAnnotatedString {
    fun emit(line: String) {
        var i = 0
        while (i < line.length) {
            if (line.startsWith("**", i)) {
                val e = line.indexOf("**", i + 2)
                if (e > 0) {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(line.substring(i + 2, e)) }
                    i = e + 2
                    continue
                }
            }
            if (line[i] == '`') {
                val e = line.indexOf('`', i + 1)
                if (e > 0) {
                    withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = accent.copy(alpha = 0.18f))) {
                        append(line.substring(i + 1, e))
                    }
                    i = e + 1
                    continue
                }
            }
            append(line[i])
            i++
        }
    }
    val lines = src.split("\n")
    lines.forEachIndexed { idx, raw ->
        var line = raw
        var head = false
        if (line.startsWith("### ")) { line = line.substring(4); head = true }
        else if (line.startsWith("## ")) { line = line.substring(3); head = true }
        else if (line.startsWith("# ")) { line = line.substring(2); head = true }
        if (line.startsWith("- ") || line.startsWith("* ")) line = "•  " + line.substring(2)
        if (head) {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = 19.sp)) { emit(line) }
        } else {
            emit(line)
        }
        if (idx < lines.size - 1) append("\n")
    }
}

@Composable
fun Markdown(text: String, theme: ChatTheme) {
    val parts = remember(text) { splitFences(text) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        parts.forEach { p ->
            if (p.code) {
                CodeBlock(p.body, p.lang, theme)
            } else {
                Text(
                    inlineMd(p.body, theme.accent),
                    color = theme.text,
                    fontSize = 16.sp,
                    lineHeight = 24.sp,
                    fontFamily = if (theme.serif) FontFamily.Serif else FontFamily.Default
                )
            }
        }
    }
}

@Composable
fun CodeBlock(code: String, lang: String, theme: ChatTheme) {
    val ctx = LocalContext.current
    val shape = RoundedCornerShape(14.dp)
    val bg = if (theme.dark) Color.Black.copy(alpha = 0.38f) else Color.Black.copy(alpha = 0.06f)
    Column(Modifier.fillMaxWidth().clip(shape).background(bg)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(if (lang.isEmpty()) "code" else lang, color = theme.sub, fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            Text(
                "Copy", color = theme.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { copyText(ctx, code) }.padding(4.dp)
            )
        }
        Text(
            code,
            color = theme.text,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            fontFamily = FontFamily.Monospace,
            softWrap = false,
            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
        )
    }
}
