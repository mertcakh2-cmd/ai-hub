package com.aihub.app

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class BgHolder(val t: State<Float>, val size: MutableState<Size>, val colors: List<Color>)

val LocalBg = compositionLocalOf<BgHolder?> { null }

val DEFAULT_BLOBS = listOf(
    Color(0xFF7C3AED), Color(0xFF06B6D4), Color(0xFFEC4899), Color(0xFF3B82F6), Color(0xFFF59E0B)
)

private val BLOB_POS = listOf(
    floatArrayOf(0.25f, 0.20f, 1f, 0.00f, 0.80f),
    floatArrayOf(0.80f, 0.35f, 2f, 0.30f, 0.70f),
    floatArrayOf(0.30f, 0.65f, 1f, 0.55f, 0.75f),
    floatArrayOf(0.75f, 0.80f, 2f, 0.80f, 0.85f),
    floatArrayOf(0.50f, 0.45f, 3f, 0.15f, 0.45f)
)

fun DrawScope.drawLiquid(t: Float, sz: Size, colors: List<Color>) {
    if (sz.width <= 1f || sz.height <= 1f) return
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFF04050D), Color(0xFF0A0F2E), Color(0xFF12081F)),
            startY = 0f, endY = sz.height
        ),
        topLeft = Offset.Zero,
        size = sz
    )
    colors.forEachIndexed { i, c ->
        val p = BLOB_POS[i % BLOB_POS.size]
        val a = (t * p[2] + p[3]) * 2f * PI.toFloat()
        val cx = sz.width * (p[0] + 0.28f * sin(a))
        val cy = sz.height * (p[1] + 0.20f * cos(a))
        val r = sz.width * p[4]
        drawCircle(
            brush = Brush.radialGradient(
                listOf(c.copy(alpha = 0.55f), Color.Transparent),
                center = Offset(cx, cy), radius = r
            ),
            radius = r, center = Offset(cx, cy)
        )
    }
}

@Composable
fun LiquidRoot(colors: List<Color>, content: @Composable BoxScope.() -> Unit) {
    val t = rememberInfiniteTransition(label = "bg").animateFloat(
        0f, 1f, infiniteRepeatable(tween(26000, easing = LinearEasing)), label = "t"
    )
    val size = remember { mutableStateOf(Size.Zero) }
    val holder = remember(colors) { BgHolder(t, size, colors) }
    CompositionLocalProvider(LocalBg provides holder) {
        Box(
            Modifier
                .fillMaxSize()
                .onSizeChanged { size.value = Size(it.width.toFloat(), it.height.toFloat()) }
        ) {
            Canvas(Modifier.fillMaxSize()) { drawLiquid(t.value, size.value, colors) }
            content()
        }
    }
}

fun Modifier.glassLayer(shape: Shape, tint: Color, a: Float): Modifier = this
    .background(Brush.verticalGradient(listOf(tint.copy(alpha = 0.22f * a), tint.copy(alpha = 0.06f * a))))
    .drawWithCache {
        val hi = Brush.radialGradient(
            listOf(Color.White.copy(alpha = 0.26f * a), Color.Transparent),
            center = Offset(size.width * 0.12f, 0f),
            radius = (size.width * 0.8f).coerceAtLeast(1f)
        )
        onDrawBehind { drawRect(hi) }
    }
    .border(
        1.dp,
        Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.8f), Color.White.copy(alpha = 0.06f), Color.White.copy(alpha = 0.35f))
        ),
        shape
    )

fun Modifier.glass(
    shape: Shape = RoundedCornerShape(24.dp),
    tint: Color = Color.White,
    a: Float = 1f
): Modifier = this.clip(shape).glassLayer(shape, tint, a)

// Real frosted glass: blurs a copy of the animated background that sits right behind this panel.
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    tint: Color = Color.White,
    strength: Float = 1f,
    content: @Composable BoxScope.() -> Unit
) {
    val bg = LocalBg.current
    var origin by remember { mutableStateOf(Offset.Zero) }
    Box(modifier.clip(shape).onGloballyPositioned { origin = it.positionInRoot() }) {
        if (bg != null) {
            Canvas(Modifier.matchParentSize().blur(30.dp, BlurredEdgeTreatment.Unbounded)) {
                translate(-origin.x, -origin.y) { drawLiquid(bg.t.value, bg.size.value, bg.colors) }
            }
        }
        Box(Modifier.matchParentSize().glassLayer(shape, tint, strength))
        content()
    }
}

@Composable
fun Modifier.pressable(onClick: () -> Unit): Modifier {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(
        if (pressed) 0.96f else 1f, spring(dampingRatio = 0.5f, stiffness = 500f), label = "press"
    )
    return this
        .graphicsLayer { scaleX = s; scaleY = s }
        .clickable(interactionSource = src, indication = null, onClick = onClick)
}

private val DOMAINS = mapOf(
    "OpenAI" to "openai.com", "Anthropic" to "anthropic.com", "Google" to "gemini.google.com",
    "Mistral" to "mistral.ai", "MiniMax" to "minimax.io", "DeepSeek" to "deepseek.com",
    "Qwen" to "qwen.ai", "Meta" to "llama.com", "xAI" to "x.ai", "Moonshot" to "moonshot.ai",
    "Zhipu" to "z.ai", "Microsoft" to "microsoft.com", "Black Forest Labs" to "bfl.ai",
    "Pollinations" to "pollinations.ai", "Perplexity" to "perplexity.ai"
)

fun brandDomain(b: String): String = DOMAINS[b] ?: (b.lowercase().filter { it.isLetterOrDigit() } + ".com")

fun brandHue(b: String): Float = (abs(b.hashCode()) % 360).toFloat()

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
fun AiIcon(brand: String, name: String, size: Dp) {
    val hue = brandHue(brand)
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
            model = "https://www.google.com/s2/favicons?domain=" + brandDomain(brand) + "&sz=128",
            contentDescription = name,
            modifier = Modifier.fillMaxSize(),
            loading = { Mono(name, size) },
            error = { Mono(name, size) },
            success = {
                SubcomposeAsyncImageContent(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White.copy(alpha = 0.94f))
                        .padding(size * 0.2f)
                )
            }
        )
    }
}
