package com.aihub.app

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.log10

data class Ai(
    val id: String,
    val mid: String,
    val name: String,
    val provider: String,
    val genres: List<String>,
    val smart: Int,
    val speed: Int,
    val ctx: String,
    val desc: String,
    val price: String,
    val live: Boolean,
    val url: String
)

val GENRES = listOf(
    "Chat", "Coding", "Reasoning", "Vision", "Image", "Video", "Audio",
    "Embedding", "Open", "Fast", "Search", "Multilingual", "Agents"
)

val GENRE_EMOJI = mapOf(
    "All" to "✨", "Chat" to "💬", "Coding" to "💻", "Reasoning" to "🧠", "Vision" to "👀",
    "Image" to "🎨", "Video" to "🎬", "Audio" to "🎧", "Embedding" to "🧬", "Open" to "🔓",
    "Fast" to "⚡", "Search" to "🔎", "Multilingual" to "🌍", "Agents" to "🤖"
)

val GENRE_BLURB = mapOf(
    "Chat" to "Great for everyday conversation and writing.",
    "Coding" to "Strong at writing and debugging code.",
    "Reasoning" to "Thinks step by step on hard problems.",
    "Vision" to "Understands images and screenshots.",
    "Image" to "Generates and edits images.",
    "Video" to "Generates video clips.",
    "Audio" to "Speech, voice or music.",
    "Embedding" to "Turns text into vectors for search and RAG.",
    "Open" to "Open weights, can be self-hosted.",
    "Fast" to "Low latency and cheap to run.",
    "Search" to "Grounded in live web results.",
    "Multilingual" to "Works well across many languages.",
    "Agents" to "Built for tool use and long tasks."
)

val DOMAINS = mapOf(
    "OpenAI" to "openai.com", "Anthropic" to "anthropic.com", "Google" to "gemini.google.com",
    "Meta" to "llama.com", "Mistral" to "mistral.ai", "DeepSeek" to "deepseek.com",
    "xAI" to "x.ai", "Qwen" to "qwen.ai", "Moonshot" to "moonshot.ai", "Zhipu" to "z.ai",
    "MiniMax" to "minimax.io", "Cohere" to "cohere.com", "Microsoft" to "microsoft.com",
    "NVIDIA" to "nvidia.com", "Amazon" to "aws.amazon.com", "AI21" to "ai21.com",
    "Perplexity" to "perplexity.ai", "IBM" to "ibm.com", "Stability AI" to "stability.ai",
    "Black Forest Labs" to "bfl.ai", "Midjourney" to "midjourney.com", "Runway" to "runwayml.com",
    "Luma" to "lumalabs.ai", "ElevenLabs" to "elevenlabs.io", "Suno" to "suno.com",
    "Nous Research" to "nousresearch.com", "Liquid AI" to "liquid.ai", "Allen AI" to "allenai.org",
    "Databricks" to "databricks.com", "Snowflake" to "snowflake.com", "TII" to "tii.ae",
    "Baidu" to "ernie.baidu.com", "Tencent" to "hunyuan.tencent.com", "ByteDance" to "seed.bytedance.com",
    "StepFun" to "stepfun.com", "Xiaomi" to "mi.com", "01.AI" to "01.ai",
    "Shanghai AI Lab" to "internlm.intern-ai.org.cn", "Upstage" to "upstage.ai", "Writer" to "writer.com",
    "Groq" to "groq.com", "Hugging Face" to "huggingface.co", "Reka" to "reka.ai",
    "Voyage AI" to "voyageai.com", "Jina AI" to "jina.ai", "Nomic" to "nomic.ai", "Sarvam" to "sarvam.ai"
)

fun domainOf(provider: String): String =
    DOMAINS[provider] ?: (provider.lowercase().filter { it.isLetterOrDigit() } + ".com")

fun describe(name: String, provider: String, genres: List<String>): String {
    val b = genres.take(3).mapNotNull { GENRE_BLURB[it] }.joinToString(" ")
    return "$name from $provider. $b"
}

object Catalog {
    private val RAW = """
GPT-5|OpenAI|Chat,Reasoning,Coding,Vision,Agents|98|55|400k
GPT-5 mini|OpenAI|Chat,Reasoning,Fast|88|82|400k
GPT-5 nano|OpenAI|Chat,Fast|74|95|400k
GPT-4.1|OpenAI|Chat,Coding,Vision|90|70|1M
GPT-4.1 mini|OpenAI|Chat,Coding,Fast|82|88|1M
GPT-4o|OpenAI|Chat,Vision,Audio|86|78|128k
GPT-4o mini|OpenAI|Chat,Vision,Fast|76|92|128k
o3|OpenAI|Reasoning,Coding,Vision|96|35|200k
o3-pro|OpenAI|Reasoning|98|15|200k
o4-mini|OpenAI|Reasoning,Coding,Fast|90|70|200k
gpt-oss-120b|OpenAI|Open,Reasoning,Agents|88|68|128k
gpt-oss-20b|OpenAI|Open,Reasoning,Fast|78|88|128k
GPT Image 1|OpenAI|Image,Vision|90|50|-
Sora 2|OpenAI|Video,Audio|92|30|-
Whisper Large v3|OpenAI|Audio,Multilingual,Open|88|65|-
text-embedding-3-large|OpenAI|Embedding|85|90|8k
Claude Opus 5.5|Anthropic|Chat,Reasoning,Coding,Agents,Vision|99|45|200k+
Claude Sonnet 5.5|Anthropic|Chat,Reasoning,Coding,Agents,Vision|97|68|200k+
Claude Haiku 5.5|Anthropic|Chat,Coding,Fast,Vision|88|93|200k+
Claude Opus 4.1|Anthropic|Chat,Reasoning,Coding|93|40|200k
Claude Sonnet 4.5|Anthropic|Chat,Coding,Agents|94|68|200k
Claude Haiku 4.5|Anthropic|Chat,Coding,Fast|85|92|200k
Gemini 3 Pro|Google|Chat,Reasoning,Vision,Coding,Agents|98|55|1M
Gemini 2.5 Pro|Google|Chat,Reasoning,Vision,Coding|95|55|1M
Gemini 2.5 Flash|Google|Chat,Vision,Fast|88|88|1M
Gemini 2.5 Flash-Lite|Google|Chat,Fast|78|96|1M
Gemma 3 27B|Google|Open,Chat,Vision,Multilingual|80|72|128k
Gemma 3 12B|Google|Open,Chat,Vision,Fast|74|82|128k
Gemma 3n E4B|Google|Open,Fast|66|94|32k
Imagen 4|Google|Image|91|60|-
Veo 3|Google|Video,Audio|93|28|-
Gemini Embedding|Google|Embedding,Multilingual|88|90|8k
Llama 4 Maverick|Meta|Open,Chat,Vision,Multilingual|85|78|1M
Llama 4 Scout|Meta|Open,Chat,Vision,Fast|80|86|10M
Llama 3.3 70B|Meta|Open,Chat,Multilingual|80|72|128k
Llama 3.1 405B|Meta|Open,Chat,Reasoning|86|40|128k
Llama 3.1 8B|Meta|Open,Chat,Fast|62|96|128k
Llama 3.2 3B|Meta|Open,Fast|52|98|128k
Llama 3.2 11B Vision|Meta|Open,Vision|66|85|128k
Code Llama 70B|Meta|Open,Coding|66|62|100k
Mistral Large 2|Mistral|Chat,Multilingual,Coding|85|65|128k
Mistral Medium 3|Mistral|Chat,Coding,Vision|86|75|128k
Mistral Small 3.2|Mistral|Open,Chat,Vision,Fast|78|88|128k
Magistral Medium|Mistral|Reasoning,Multilingual|86|50|40k
Codestral|Mistral|Coding,Fast|80|90|256k
Devstral Medium|Mistral|Coding,Agents|84|75|128k
Pixtral Large|Mistral|Vision|82|68|128k
Ministral 8B|Mistral|Open,Fast|62|96|128k
Mixtral 8x22B|Mistral|Open,Chat,Multilingual|74|66|64k
Voxtral Small|Mistral|Audio,Multilingual|78|80|32k
DeepSeek V3.1|DeepSeek|Open,Chat,Coding,Reasoning|90|70|128k
DeepSeek V3.2|DeepSeek|Open,Chat,Reasoning,Agents|91|72|128k
DeepSeek R1|DeepSeek|Open,Reasoning|92|42|128k
DeepSeek Coder V2|DeepSeek|Open,Coding|80|75|128k
Grok 4|xAI|Chat,Reasoning,Search,Vision|96|50|256k
Grok 4 Fast|xAI|Chat,Reasoning,Fast|88|92|2M
Grok 3|xAI|Chat,Reasoning|88|60|131k
Grok 3 mini|xAI|Reasoning,Fast|80|85|131k
Grok Code Fast 1|xAI|Coding,Fast,Agents|82|95|256k
Qwen3 Max|Qwen|Chat,Reasoning,Multilingual|92|60|256k
Qwen3 235B A22B|Qwen|Open,Chat,Reasoning,Multilingual|90|65|128k
Qwen3 Coder 480B|Qwen|Open,Coding,Agents|90|60|256k
Qwen3 32B|Qwen|Open,Chat,Reasoning|82|76|128k
Qwen3 8B|Qwen|Open,Chat,Fast|70|92|128k
QwQ 32B|Qwen|Open,Reasoning|84|60|128k
Qwen2.5 VL 72B|Qwen|Open,Vision,Multilingual|82|62|128k
Qwen-Image|Qwen|Image,Open|84|55|-
Kimi K2|Moonshot|Open,Chat,Coding,Agents|91|66|256k
Kimi K2 Thinking|Moonshot|Open,Reasoning,Agents|93|45|256k
GLM-4.6|Zhipu|Open,Coding,Agents,Reasoning|90|70|200k
GLM-4.5 Air|Zhipu|Open,Chat,Fast|80|88|128k
GLM-4.5V|Zhipu|Open,Vision|80|72|64k
MiniMax M2|MiniMax|Open,Coding,Agents|89|75|200k
MiniMax-01|MiniMax|Open,Chat,Vision|80|70|1M
Hailuo 02|MiniMax|Video|86|30|-
Command A|Cohere|Chat,Agents,Multilingual|84|72|256k
Command R+|Cohere|Chat,Search,Multilingual|78|65|128k
Command R7B|Cohere|Chat,Fast|66|93|128k
Aya Expanse 32B|Cohere|Open,Multilingual|74|70|128k
Embed v4|Cohere|Embedding,Multilingual|88|88|128k
Phi-4|Microsoft|Open,Chat|74|88|16k
Phi-4 mini|Microsoft|Open,Fast|64|96|128k
Phi-4 reasoning|Microsoft|Open,Reasoning|80|75|32k
Nemotron Ultra 253B|NVIDIA|Open,Reasoning|90|45|128k
Nemotron Nano 9B|NVIDIA|Open,Fast,Reasoning|70|94|128k
Llama 3.1 Nemotron 70B|NVIDIA|Open,Chat|80|70|128k
Nova Premier|Amazon|Chat,Vision,Reasoning|86|55|1M
Nova Pro|Amazon|Chat,Vision|80|78|300k
Nova Lite|Amazon|Chat,Vision,Fast|70|92|300k
Nova Micro|Amazon|Chat,Fast|60|98|128k
Nova Canvas|Amazon|Image|75|60|-
Nova Reel|Amazon|Video|72|30|-
Jamba Large 1.7|AI21|Open,Chat|78|68|256k
Jamba Mini 1.7|AI21|Open,Fast|66|90|256k
Sonar Pro|Perplexity|Search,Chat|86|65|200k
Sonar Reasoning Pro|Perplexity|Search,Reasoning|88|50|128k
Sonar|Perplexity|Search,Fast|76|90|128k
Granite 4.0 H Small|IBM|Open,Chat,Agents|72|86|128k
Granite 3.3 8B|IBM|Open,Fast|62|93|128k
Stable Diffusion 3.5 Large|Stability AI|Image,Open|82|55|-
Stable Audio 2.5|Stability AI|Audio|74|50|-
FLUX.1 Kontext Pro|Black Forest Labs|Image|90|55|-
FLUX.1 schnell|Black Forest Labs|Image,Open,Fast|76|95|-
Midjourney v7|Midjourney|Image|93|45|-
Runway Gen-4|Runway|Video|90|30|-
Luma Ray 2|Luma|Video|86|35|-
ElevenLabs v3|ElevenLabs|Audio,Multilingual|93|60|-
Suno v4.5|Suno|Audio|88|45|-
Hermes 4 405B|Nous Research|Open,Chat,Reasoning|86|40|128k
LFM2 8B|Liquid AI|Open,Fast|62|96|32k
OLMo 2 32B|Allen AI|Open,Chat|72|72|4k
Tulu 3 405B|Allen AI|Open,Chat|82|40|128k
DBRX Instruct|Databricks|Open,Coding|72|68|32k
Arctic Instruct|Snowflake|Open,Coding|66|70|4k
Falcon H1 34B|TII|Open,Multilingual|74|72|256k
ERNIE 4.5 300B|Baidu|Open,Chat,Multilingual|84|60|128k
Hunyuan A13B|Tencent|Open,Reasoning,Fast|78|85|256k
Seed-OSS 36B|ByteDance|Open,Reasoning,Agents|82|70|512k
Step-3|StepFun|Reasoning,Vision|84|60|64k
MiMo-7B RL|Xiaomi|Open,Reasoning,Fast|70|92|32k
Yi-Lightning|01.AI|Chat,Fast,Multilingual|76|92|16k
InternLM3 8B|Shanghai AI Lab|Open,Fast|66|92|32k
Solar Pro 2|Upstage|Chat,Multilingual|78|75|64k
Palmyra X5|Writer|Chat,Agents|82|72|1M
Groq Compound|Groq|Search,Agents,Fast|80|98|128k
SmolLM3 3B|Hugging Face|Open,Fast|54|98|64k
Reka Flash 3|Reka|Reasoning,Fast|74|85|64k
Voyage 3.5|Voyage AI|Embedding|88|90|32k
Jina Embeddings v4|Jina AI|Embedding,Multilingual,Open|84|90|32k
Nomic Embed Text v2|Nomic|Embedding,Open|76|95|8k
Sarvam-M|Sarvam|Open,Multilingual|70|85|32k
""".trimIndent()

    fun slug(s: String): String =
        Regex("[^a-z0-9]+").replace(s.lowercase(), "-").trim('-')

    private fun norm(s: String): String = s.lowercase().filter { it.isLetterOrDigit() }

    fun builtIn(): List<Ai> = RAW.lines().filter { it.isNotBlank() }.map { l ->
        val p = l.split("|")
        val genres = p[2].split(",")
        val mid = slug(p[1]) + "/" + slug(p[0])
        Ai(
            id = mid, mid = mid, name = p[0], provider = p[1], genres = genres,
            smart = p[3].toInt(), speed = p[4].toInt(),
            ctx = if (p[5] == "-") "n/a" else p[5],
            desc = describe(p[0], p[1], genres),
            price = "n/a", live = false, url = "https://" + domainOf(p[1])
        )
    }

    fun merge(base: List<Ai>, live: List<Ai>): List<Ai> {
        val seen = base.map { norm(it.name) }.toHashSet()
        val extra = live.filter { seen.add(norm(it.name)) }
        return base + extra
    }
}

object Remote {
    private val PROV = mapOf(
        "openai" to "OpenAI", "anthropic" to "Anthropic", "google" to "Google",
        "meta-llama" to "Meta", "mistralai" to "Mistral", "deepseek" to "DeepSeek",
        "x-ai" to "xAI", "qwen" to "Qwen", "moonshotai" to "Moonshot", "z-ai" to "Zhipu",
        "minimax" to "MiniMax", "cohere" to "Cohere", "microsoft" to "Microsoft",
        "nvidia" to "NVIDIA", "amazon" to "Amazon", "ai21" to "AI21", "perplexity" to "Perplexity",
        "ibm-granite" to "IBM", "nousresearch" to "Nous Research", "allenai" to "Allen AI",
        "baidu" to "Baidu", "tencent" to "Tencent", "bytedance" to "ByteDance",
        "bytedance-seed" to "ByteDance", "stepfun-ai" to "StepFun"
    )

    private val reReason = Regex("(^|[^a-z0-9])(r1|o1|o3|o4)([^a-z0-9]|$)|reason|thinking|qwq")
    private val reCode = Regex("code|coder|codex|codestral|devstral")
    private val reFast = Regex("flash|haiku|(^|[^a-z0-9])(mini|nano|lite|small|tiny|instant|fast|turbo)|[-: ]([1-9]|1[0-4])b([^a-z0-9]|\$)")
    private val reOpen = Regex("llama|gemma|qwen|deepseek|phi-|mixtral|gpt-oss|glm|kimi|olmo|granite|nemotron|hermes|minimax|openchat|wizard")
    private val reSearch = Regex("search|sonar|online")
    private val reBig = Regex("opus|ultra|max|large|405b|480b|235b|maverick|sonnet|gpt-5|grok-4|-pro")

    private fun list(a: JSONArray?): List<String> =
        if (a == null) emptyList() else (0 until a.length()).map { a.optString(it) }

    private fun fmtCtx(n: Long): String = when {
        n >= 1_000_000 -> String.format(Locale.US, "%.1fM", n / 1e6).replace(".0M", "M")
        n >= 1000 -> "${n / 1000}k"
        else -> "n/a"
    }

    fun fetch(): List<Ai> {
        val c = URL("https://openrouter.ai/api/v1/models").openConnection() as HttpURLConnection
        c.connectTimeout = 15000
        c.readTimeout = 25000
        c.setRequestProperty("Accept", "application/json")
        c.setRequestProperty("User-Agent", "AIHub-Android")
        try {
            if (c.responseCode !in 200..299) error("HTTP " + c.responseCode)
            val text = c.inputStream.bufferedReader().use { it.readText() }
            val arr = JSONObject(text).getJSONArray("data")
            val out = ArrayList<Ai>()
            for (i in 0 until arr.length()) {
                parse(arr.getJSONObject(i))?.let { out.add(it) }
            }
            return out
        } finally {
            c.disconnect()
        }
    }

    private fun parse(o: JSONObject): Ai? {
        val id = o.optString("id")
        if (id.isBlank() || !id.contains("/")) return null
        val slug = id.substringBefore("/")
        val rawName = o.optString("name", id)
        val name = rawName.substringAfter(": ", rawName)
        val provider = PROV[slug] ?: slug.replaceFirstChar { it.uppercase() }
        val arch = o.optJSONObject("architecture")
        val ins = list(arch?.optJSONArray("input_modalities"))
        val outs = list(arch?.optJSONArray("output_modalities"))
        val pr = o.optJSONObject("pricing")
        val perM = (pr?.optString("prompt")?.toDoubleOrNull() ?: 0.0) * 1_000_000
        val free = id.endsWith(":free") || perM <= 0.0
        val key = (id + " " + name).lowercase()

        val g = LinkedHashSet<String>()
        if (outs.isEmpty() || outs.contains("text")) g.add("Chat")
        if (ins.contains("image")) g.add("Vision")
        if (outs.contains("image")) g.add("Image")
        if (ins.contains("audio") || outs.contains("audio")) g.add("Audio")
        if (reCode.containsMatchIn(key)) g.add("Coding")
        if (reReason.containsMatchIn(key)) g.add("Reasoning")
        if (reFast.containsMatchIn(key)) g.add("Fast")
        if (reOpen.containsMatchIn(key)) g.add("Open")
        if (reSearch.containsMatchIn(key)) g.add("Search")
        if (g.isEmpty()) g.add("Chat")

        var smart = if (free) 58 else (55 + 22 * log10(1 + perM)).toInt()
        if ("Reasoning" in g) smart += 6
        if (reBig.containsMatchIn(key)) smart += 6
        if ("Fast" in g) smart -= 6
        smart = smart.coerceIn(35, 97)
        var speed = (118 - smart * 0.75).toInt()
        if ("Fast" in g) speed += 12
        if ("Reasoning" in g) speed -= 8
        speed = speed.coerceIn(20, 98)

        val genres = g.toList()
        val d = o.optString("description").replace("\n", " ").trim().take(220)
        return Ai(
            id = "or:" + id, mid = id, name = name, provider = provider, genres = genres,
            smart = smart, speed = speed, ctx = fmtCtx(o.optLong("context_length", 0)),
            desc = if (d.isBlank()) describe(name, provider, genres) else d,
            price = if (free) "Free" else String.format(Locale.US, "\$%.2f / 1M", perM),
            live = true, url = "https://openrouter.ai/chat?models=" + id
        )
    }
}
