package com.aihub.app

import androidx.compose.ui.graphics.Color

data class ChatTheme(
    val name: String,
    val glass: Boolean,
    val dark: Boolean,
    val bg: List<Color>,
    val aiBubble: Color?,
    val userBubble: Color,
    val onUser: Color,
    val text: Color,
    val sub: Color,
    val accent: Color,
    val accent2: Color,
    val onAccent: Color,
    val input: Color,
    val serif: Boolean,
    val greeting: String,
    val sparkle: Boolean
)

fun themeColors(brand: String): List<Color> {
    val h = brandHue(brand)
    return listOf(
        Color.hsv(h, 0.75f, 0.95f),
        Color.hsv((h + 40f) % 360f, 0.8f, 0.9f),
        Color.hsv((h + 320f) % 360f, 0.7f, 0.95f),
        Color.hsv((h + 180f) % 360f, 0.6f, 0.9f),
        Color.hsv((h + 90f) % 360f, 0.7f, 0.8f)
    )
}

private fun app(
    name: String,
    dark: Boolean,
    bgA: Long,
    bgB: Long,
    user: Long,
    onUser: Long,
    text: Long,
    sub: Long,
    accent: Long,
    accent2: Long,
    onAccent: Long,
    input: Long,
    greeting: String,
    serif: Boolean = false,
    sparkle: Boolean = false
): ChatTheme = ChatTheme(
    name = name, glass = false, dark = dark,
    bg = listOf(Color(bgA), Color(bgB)),
    aiBubble = null,
    userBubble = Color(user), onUser = Color(onUser),
    text = Color(text), sub = Color(sub),
    accent = Color(accent), accent2 = Color(accent2), onAccent = Color(onAccent),
    input = Color(input), serif = serif, greeting = greeting, sparkle = sparkle
)

fun themeFor(ai: Ai): ChatTheme {
    return when (ai.brand) {
        "OpenAI" -> app("ChatGPT", true, 0xFF212121, 0xFF212121, 0xFF303030, 0xFFECECEC, 0xFFECECEC, 0xFF9B9B9B,
            0xFF10A37F, 0xFF10A37F, 0xFFFFFFFF, 0xFF303030, "What can I help with?")
        "Anthropic" -> app("Claude", false, 0xFFFAF9F5, 0xFFF5F4ED, 0xFFEDE9DD, 0xFF29261B, 0xFF29261B, 0xFF7A766B,
            0xFFD97757, 0xFFD97757, 0xFFFFFFFF, 0xFFFFFFFF, "How can I help you today?", serif = true)
        "Google" -> app("Gemini", true, 0xFF131314, 0xFF131314, 0xFF282A2C, 0xFFE3E3E3, 0xFFE3E3E3, 0xFF9AA0A6,
            0xFF4285F4, 0xFFD96570, 0xFFFFFFFF, 0xFF1E1F20, "Hello", sparkle = true)
        "Mistral" -> app("Le Chat", true, 0xFF15120F, 0xFF1F1510, 0xFF2E2520, 0xFFF8EFE8, 0xFFF5EDE6, 0xFFA89A90,
            0xFFFA520F, 0xFFFFAF00, 0xFFFFFFFF, 0xFF241F1B, "Le Chat")
        "DeepSeek" -> app("DeepSeek", false, 0xFFFFFFFF, 0xFFF7F9FF, 0xFFE9EEFF, 0xFF1F2329, 0xFF1F2329, 0xFF6B7280,
            0xFF4D6BFE, 0xFF4D6BFE, 0xFFFFFFFF, 0xFFF1F3F9, "Hi, I'm DeepSeek")
        "Qwen" -> app("Qwen", true, 0xFF0F0F14, 0xFF14122A, 0xFF2B2A52, 0xFFFFFFFF, 0xFFEDEDF5, 0xFF9C9CB5,
            0xFF615CED, 0xFF9B8CFF, 0xFFFFFFFF, 0xFF1C1B33, "Hello, I'm Qwen")
        "MiniMax" -> app("MiniMax", true, 0xFF0B0B10, 0xFF1A0B16, 0xFF2A1520, 0xFFFFFFFF, 0xFFF3EAF0, 0xFFA895A0,
            0xFFFF3B6B, 0xFFFF8A00, 0xFFFFFFFF, 0xFF211219, "MiniMax Agent")
        "Meta" -> app("Meta AI", false, 0xFFF7FAFF, 0xFFEAF2FF, 0xFF0064E0, 0xFFFFFFFF, 0xFF1C1E21, 0xFF65676B,
            0xFF0064E0, 0xFF9B5CFF, 0xFFFFFFFF, 0xFFFFFFFF, "Ask Meta AI anything")
        "xAI" -> app("Grok", true, 0xFF000000, 0xFF000000, 0xFF1F1F1F, 0xFFFFFFFF, 0xFFFFFFFF, 0xFF8A8A8A,
            0xFFFFFFFF, 0xFFBBBBBB, 0xFF000000, 0xFF111111, "Grok")
        "Moonshot" -> app("Kimi", true, 0xFF0A0A0A, 0xFF0D1117, 0xFF1B2433, 0xFFFFFFFF, 0xFFEDEDED, 0xFF8A94A6,
            0xFF1783FF, 0xFF56B4FF, 0xFFFFFFFF, 0xFF161B22, "Hi, I'm Kimi")
        "Perplexity" -> app("Perplexity", true, 0xFF191A1A, 0xFF191A1A, 0xFF2A2B2B, 0xFFEDEDED, 0xFFEDEDED, 0xFF9AA0A0,
            0xFF20B8CD, 0xFF20B8CD, 0xFF000000, 0xFF242525, "Where knowledge begins")
        "Microsoft" -> app("Copilot", true, 0xFF1A1A2E, 0xFF16213E, 0xFF2B2F55, 0xFFFFFFFF, 0xFFEDEDF7, 0xFF9DA3C7,
            0xFF7B83EB, 0xFF4FC3F7, 0xFFFFFFFF, 0xFF222645, "How can I help?")
        else -> {
            val cols = themeColors(ai.brand)
            ChatTheme(
                name = "Liquid Glass", glass = true, dark = true, bg = cols, aiBubble = null,
                userBubble = cols[0], onUser = Color.White,
                text = Color.White, sub = Color.White.copy(alpha = 0.65f),
                accent = cols[0], accent2 = cols[1], onAccent = Color.Black,
                input = Color.White.copy(alpha = 0.10f), serif = false,
                greeting = "Ask " + ai.name + " anything", sparkle = false
            )
        }
    }
}
