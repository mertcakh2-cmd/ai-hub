package com.aihub.app

data class AppInfo(val url: String, val pkg: String?)

private val PROVIDER_APPS = mapOf(
    "OpenAI" to AppInfo("https://chatgpt.com", "com.openai.chatgpt"),
    "Anthropic" to AppInfo("https://claude.ai", "com.anthropic.claude"),
    "Google" to AppInfo("https://gemini.google.com/app", "com.google.android.apps.bard"),
    "xAI" to AppInfo("https://grok.com", "ai.x.grok"),
    "DeepSeek" to AppInfo("https://chat.deepseek.com", "com.deepseek.chat"),
    "Mistral" to AppInfo("https://chat.mistral.ai", "ai.mistral.chat"),
    "Perplexity" to AppInfo("https://www.perplexity.ai", "ai.perplexity.app.android"),
    "Microsoft" to AppInfo("https://copilot.microsoft.com", "com.microsoft.copilot"),
    "Qwen" to AppInfo("https://chat.qwen.ai", null),
    "Moonshot" to AppInfo("https://www.kimi.com", "com.moonshot.kimichat"),
    "Zhipu" to AppInfo("https://chat.z.ai", null),
    "MiniMax" to AppInfo("https://agent.minimax.io", null),
    "Meta" to AppInfo("https://www.meta.ai", "com.facebook.stella"),
    "Midjourney" to AppInfo("https://www.midjourney.com", null),
    "ElevenLabs" to AppInfo("https://elevenlabs.io/app", null),
    "Suno" to AppInfo("https://suno.com", "com.suno.android"),
    "Cohere" to AppInfo("https://coral.cohere.com", null),
    "Hugging Face" to AppInfo("https://huggingface.co/chat", null),
    "Runway" to AppInfo("https://app.runwayml.com", null),
    "Luma" to AppInfo("https://lumalabs.ai/dream-machine", null),
    "Baidu" to AppInfo("https://yiyan.baidu.com", null)
)

fun appFor(ai: Ai): AppInfo? {
    if (ai.name.startsWith("Sora")) return AppInfo("https://sora.com", "com.openai.sora")
    if ("Embedding" in ai.genres) return null
    if ("Open" in ai.genres && ai.provider in setOf("OpenAI", "Google", "Microsoft")) return null
    return PROVIDER_APPS[ai.provider]
}
