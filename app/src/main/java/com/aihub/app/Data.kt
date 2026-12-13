package com.aihub.app

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class Ai(
    val id: String,
    val mid: String,
    val name: String,
    val brand: String,
    val host: String,
    val image: Boolean,
    val desc: String
)

data class Msg(
    val id: Long,
    val role: String,
    val text: String,
    val imageUrl: String? = null,
    val error: Boolean = false
)

object Brands {
    fun of(mid: String): String {
        val k = mid.lowercase()
        return when {
            k.contains("claude") -> "Anthropic"
            k.contains("gpt") || k.contains("openai") -> "OpenAI"
            k.contains("gemma") || k.contains("gemini") -> "Google"
            k.contains("mistral") || k.contains("codestral") || k.contains("ministral") ||
                k.contains("devstral") || k.contains("mixtral") || k.contains("pixtral") -> "Mistral"
            k.contains("minimax") -> "MiniMax"
            k.contains("deepseek") -> "DeepSeek"
            k.contains("qwen") || k.contains("qwq") -> "Qwen"
            k.contains("llama") -> "Meta"
            k.contains("grok") -> "xAI"
            k.contains("kimi") -> "Moonshot"
            k.contains("glm") -> "Zhipu"
            k.startsWith("phi") -> "Microsoft"
            k.contains("flux") -> "Black Forest Labs"
            k.contains("turbo") -> "Pollinations"
            else -> k.split(Regex("[-_:/ ]")).first().replaceFirstChar { it.uppercase() }
        }
    }

    private val NAMES = mapOf(
        "gpt-oss" to "GPT-OSS 120B",
        "gpt-oss:20b" to "GPT-OSS 20B",
        "openai-fast" to "GPT-OSS 20B Fast",
        "minimax-m2.7" to "MiniMax M2.7",
        "codestral-latest" to "Codestral",
        "gemma4:31b" to "Gemma 4 31B",
        "mistral-nemo-instruct-2407" to "Mistral Nemo",
        "flux" to "FLUX (image)",
        "turbo" to "Turbo (image)"
    )

    fun pretty(mid: String): String {
        val hit = NAMES[mid.lowercase()]
        if (hit != null) return hit
        return mid.split(Regex("[-_:]")).filter { it.isNotEmpty() }.joinToString(" ") { w ->
            if (w.matches(Regex("[0-9.]+[bBkKmM]?"))) w.uppercase() else w.replaceFirstChar { it.uppercase() }
        }
    }

    fun desc(brand: String, host: String, image: Boolean): String {
        if (image) return "Image generator from " + brand + ". Type a prompt and get a picture. Served free by " + host + "."
        val base = when (brand) {
            "OpenAI" -> "Open-weight reasoning model from OpenAI. Strong at logic, coding and explanations."
            "Google" -> "Gemma, Google's open model family. Fast, friendly and multilingual."
            "Mistral" -> "Mistral's model. Sharp at code, writing and European languages."
            "MiniMax" -> "MiniMax's agent-grade model for coding and long tasks."
            else -> "Free model from " + brand + "."
        }
        return base + " Served free by " + host + " with no API key."
    }
}

object Remote {
    private val LLM7_SEED = listOf("gpt-oss", "codestral-latest", "gemma4:31b", "minimax-m2.7", "mistral-Nemo-Instruct-2407")
    private val POLLI_SEED = listOf("openai-fast")
    private val IMAGE_SEED = listOf("flux", "turbo")
    private val NON_CHAT = Regex("embed|tts|whisper|image|rerank|bge|speech|transcri|video")

    fun mk(host: String, mid: String, image: Boolean): Ai {
        val brand = Brands.of(mid)
        return Ai(
            id = host.lowercase() + ":" + mid.lowercase(),
            mid = mid,
            name = Brands.pretty(mid),
            brand = brand,
            host = host,
            image = image,
            desc = Brands.desc(brand, host, image)
        )
    }

    fun seeds(): List<Ai> =
        LLM7_SEED.map { mk("LLM7", it, false) } +
            POLLI_SEED.map { mk("Pollinations", it, false) } +
            IMAGE_SEED.map { mk("Pollinations", it, true) }

    private fun get(url: String, bearer: String?): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15000
        c.readTimeout = 20000
        c.setRequestProperty("Accept", "application/json")
        c.setRequestProperty("User-Agent", "AIHub-Android")
        if (bearer != null) c.setRequestProperty("Authorization", "Bearer " + bearer)
        try {
            if (c.responseCode !in 200..299) error("HTTP " + c.responseCode)
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    private fun scan(v: Any?, d: Int): Boolean {
        if (d > 3) return false
        return when (v) {
            is String -> v.equals("turbo", true) || v.equals("anonymous", true)
            is JSONObject -> v.keys().asSequence().any { k -> scan(v.opt(k), d + 1) }
            is JSONArray -> (0 until v.length()).any { scan(v.opt(it), d + 1) }
            else -> false
        }
    }

    fun fetchAll(): Pair<List<Ai>, String> {
        val out = LinkedHashMap<String, Ai>()
        seeds().forEach { out[it.id] = it }
        var okLlm7 = false
        var okPolli = false
        var found = 0

        try {
            val arr = JSONObject(get("https://api.llm7.io/v1/models", "unused")).optJSONArray("data")
            val ids = HashSet<String>()
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id")
                    if (id.isBlank()) continue
                    ids.add(id.lowercase())
                    if (NON_CHAT.containsMatchIn(id.lowercase())) continue
                    if (scan(o, 0)) {
                        val ai = mk("LLM7", id, false)
                        if (out.putIfAbsent(ai.id, ai) == null) found++
                    }
                }
            }
            if (ids.isNotEmpty()) {
                LLM7_SEED.forEach { s -> if (s.lowercase() !in ids) out.remove("llm7:" + s.lowercase()) }
                okLlm7 = true
            }
        } catch (e: Exception) {
        }

        try {
            val t = get("https://text.pollinations.ai/models", null).trim()
            val arr = if (t.startsWith("[")) JSONArray(t) else (JSONObject(t).optJSONArray("data") ?: JSONArray())
            val names = HashSet<String>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val n = o.optString("name")
                if (n.isBlank()) continue
                names.add(n.lowercase())
                if (o.optString("tier").equals("anonymous", true) && !NON_CHAT.containsMatchIn(n.lowercase())) {
                    val ai = mk("Pollinations", n, false)
                    if (out.putIfAbsent(ai.id, ai) == null) found++
                }
            }
            if (names.isNotEmpty()) {
                POLLI_SEED.forEach { s -> if (s.lowercase() !in names) out.remove("pollinations:" + s.lowercase()) }
                okPolli = true
            }
        } catch (e: Exception) {
        }

        val status = when {
            okLlm7 && okPolli -> "live from LLM7 + Pollinations"
            okLlm7 -> "live from LLM7"
            okPolli -> "live from Pollinations"
            else -> "offline, built-in keyless list"
        }
        return Pair(out.values.toList(), status)
    }
}

class ChatException(val code: Int, message: String) : Exception(message)

object ChatApi {
    @Volatile
    private var active: HttpURLConnection? = null

    fun cancel() {
        val c = active
        if (c != null) {
            Thread {
                try {
                    c.disconnect()
                } catch (e: Exception) {
                }
            }.start()
        }
    }

    private fun endpoint(ai: Ai): String =
        if (ai.host == "LLM7") "https://api.llm7.io/v1/chat/completions" else "https://text.pollinations.ai/openai"

    fun imageUrl(ai: Ai, prompt: String): String {
        val q = URLEncoder.encode(prompt, "UTF-8").replace("+", "%20")
        return "https://image.pollinations.ai/prompt/" + q + "?model=" + ai.mid +
            "&nologo=true&width=768&height=768&seed=" + (System.currentTimeMillis() % 100000)
    }

    fun stream(ai: Ai, history: List<Msg>, stop: () -> Boolean, onDelta: (String) -> Unit) {
        val msgs = JSONArray()
        for (m in history) {
            if (m.error || m.imageUrl != null || m.text.isBlank()) continue
            msgs.put(JSONObject().put("role", m.role).put("content", m.text))
        }
        val body = JSONObject().put("model", ai.mid).put("messages", msgs).put("stream", true)
        val c = URL(endpoint(ai)).openConnection() as HttpURLConnection
        active = c
        c.requestMethod = "POST"
        c.connectTimeout = 20000
        c.readTimeout = 120000
        c.doOutput = true
        c.setRequestProperty("Content-Type", "application/json")
        c.setRequestProperty("Accept", "text/event-stream")
        c.setRequestProperty("User-Agent", "AIHub-Android")
        if (ai.host == "LLM7") c.setRequestProperty("Authorization", "Bearer unused")
        try {
            c.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = c.responseCode
            if (code !in 200..299) {
                val err = try {
                    c.errorStream?.bufferedReader()?.use { it.readText() } ?: ""
                } catch (e: Exception) {
                    ""
                }
                throw ChatException(code, err.take(300))
            }
            val reader = BufferedReader(InputStreamReader(c.inputStream, Charsets.UTF_8))
            val raw = StringBuilder()
            var got = false
            while (true) {
                if (stop()) break
                val line = reader.readLine() ?: break
                val t = line.trim()
                if (t.isEmpty()) continue
                if (t.startsWith("data:")) {
                    val payload = t.substring(5).trim()
                    if (payload == "[DONE]") break
                    try {
                        val first = JSONObject(payload).optJSONArray("choices")?.optJSONObject(0)
                        val delta = first?.optJSONObject("delta")
                        if (delta != null && !delta.isNull("content")) {
                            val s = delta.getString("content")
                            if (s.isNotEmpty()) {
                                got = true
                                onDelta(s)
                            }
                        }
                    } catch (e: Exception) {
                    }
                } else {
                    raw.append(t)
                }
            }
            if (!got && !stop() && raw.isNotEmpty()) {
                try {
                    val msg = JSONObject(raw.toString()).optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")
                    if (msg != null && !msg.isNull("content")) onDelta(msg.getString("content"))
                } catch (e: Exception) {
                }
            }
        } catch (e: ChatException) {
            throw e
        } catch (e: Exception) {
            if (!stop()) throw e
        } finally {
            active = null
            try {
                c.disconnect()
            } catch (e: Exception) {
            }
        }
    }
}
