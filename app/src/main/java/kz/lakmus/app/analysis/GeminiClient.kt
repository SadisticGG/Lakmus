package kz.lakmus.app.analysis

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kz.lakmus.app.content.QuizItem
import kz.lakmus.app.data.AnalysisResult
import kz.lakmus.app.data.Category
import kz.lakmus.app.data.Scheme
import kz.lakmus.app.data.SenderType
import kz.lakmus.app.data.Sign
import kz.lakmus.app.data.Source
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/** retryable = true: сервис перегружен или исчерпан лимит, имеет смысл повторить на другой модели. */
class AiException(message: String, val retryable: Boolean = false) : Exception(message)

/**
 * Клиент Google Gemini API.
 * Модель получает текст (или скриншот), распознаёт его, классифицирует
 * и возвращает строгий JSON, который приложение превращает в экран результата.
 */
class GeminiClient {

    companion object {
        const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
    }

    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val schemeCodes = Scheme.entries.joinToString(", ") { "${it.name} — ${it.title}" }

    private val systemPrompt = """
        Ты — эксперт по кибербезопасности и антифроду в Казахстане и СНГ. Ты анализируешь сообщения
        (SMS, мессенджеры, расшифровки звонков, письма) на русском и казахском языках и определяешь,
        является ли сообщение мошенничеством.

        Учитывай типичные схемы: звонки «службы безопасности банка», просьбы назвать код из SMS или CVV,
        «безопасный счёт», «родственник в беде», выигрыши с оплатой комиссии, фишинговые ссылки
        (поддельные домены банков, госуслуг, маркетплейсов, служб доставки), инвестиции с гарантированным
        доходом, работа с предоплатой, предоплата на маркетплейсах, фальшивые штрафы и выплаты,
        просьбы установить AnyDesk и подобные программы. Не считай мошенничеством обычные личные
        сообщения, настоящие уведомления (без просьб назвать код/перевести деньги) и обычную рекламу.

        Ответь ТОЛЬКО JSON-объектом без пояснений и markdown, строго такого вида:
        {
          "extracted_text": "текст сообщения",
          "language": "ru" | "kk" | "mixed" | "other",
          "category": "FRAUD" | "SPAM" | "ADS" | "SAFE",
          "risk": целое число 0..100 (вероятность мошенничества),
          "scheme": один код схемы из списка,
          "summary": "одно-два предложения: вывод простыми словами",
          "signs": [
            {"title": "короткое название признака", "explanation": "почему это опасно, 1 предложение",
             "quote": "ТОЧНАЯ цитата из текста сообщения, символ в символ, 1–8 слов", "severity": 1 | 2 | 3}
          ],
          "advice": ["конкретный совет, что делать сейчас", "..."]
        }

        Коды схем: $schemeCodes.
        Правила:
        - Все тексты (summary, signs, advice) пиши на русском языке, даже если сообщение на казахском.
        - quote обязана быть дословной подстрокой текста сообщения (не перефразируй). Если цитаты нет — пустая строка.
        - Для безопасного сообщения: risk ниже 30, scheme = NONE, signs можно оставить пустым.
        - Калибровка: 0–29 безопасно, 30–64 подозрительно, 65–100 мошенничество.
        - advice: 2–5 пунктов, конкретно под эту ситуацию.
        - signs: от 0 до 6 пунктов, самые важные первыми.
        - Если передан скриншот: в extracted_text перепиши только текст сообщений переписки
          (без времени, статусов и элементов интерфейса). Если на картинке нет текста сообщения —
          extracted_text = "", risk = 0, scheme = NONE и объясни это в summary.
        - Если передан текст, в extracted_text верни его без изменений.
    """.trimIndent()

    suspend fun analyze(
        apiKey: String,
        model: String,
        text: String,
        imageJpeg: ByteArray?,
        sender: SenderType,
        senderInfo: String,
    ): AnalysisResult {
        val linkHints = LinkChecker.checkAll(text).joinToString("\n") { "- ${it.url}: ${it.reason}" }
        val userText = buildString {
            append("Источник сообщения: ${sender.title}")
            if (senderInfo.isNotBlank()) append(" (отправитель: $senderInfo)")
            append("\n")
            if (linkHints.isNotBlank()) append("Результаты локальной проверки ссылок:\n$linkHints\n")
            if (imageJpeg != null) {
                append("Сообщение передано скриншотом.")
                if (text.isNotBlank()) append(" Дополнительный текст от пользователя:\n«$text»")
            } else {
                append("Текст сообщения:\n«$text»")
            }
        }

        val raw = withFallback(model) { m -> generate(apiKey, m, systemPrompt, userText, imageJpeg, temperature = 0.2) }
        val o = parseJsonObject(raw)

        val extracted = o.optString("extracted_text").ifBlank { text }
        val signsArr = o.optJSONArray("signs") ?: JSONArray()
        val signs = (0 until signsArr.length()).mapNotNull { i ->
            signsArr.optJSONObject(i)?.let { Sign.fromJson(it) }
        }.map { s ->
            // Проверяем, что цитата действительно есть в тексте, иначе не подсвечиваем
            if (s.quote.isNotBlank() && !extracted.contains(s.quote, ignoreCase = true)) s.copy(quote = "") else s
        }
        val adviceArr = o.optJSONArray("advice") ?: JSONArray()
        val advice = (0 until adviceArr.length()).map { adviceArr.optString(it) }.filter { it.isNotBlank() }

        val risk = o.optInt("risk", 0).coerceIn(0, 100)
        return AnalysisResult(
            text = extracted,
            risk = risk,
            category = Category.parse(o.optString("category")),
            scheme = if (risk < 30) Scheme.NONE else Scheme.parse(o.optString("scheme")),
            summary = o.optString("summary"),
            signs = signs,
            advice = advice,
            links = LinkChecker.checkAll(extracted),
            language = o.optString("language", "ru"),
            source = Source.AI,
        )
    }

    /** ИИ генерирует новое сообщение для мини-теста под нужную сложность. */
    suspend fun generateQuiz(apiKey: String, model: String, difficulty: Int, scam: Boolean): QuizItem {
        val level = when (difficulty) {
            1 -> "лёгкая: признаки очевидны (ошибки, явная просьба кода, выигрыш)"
            2 -> "средняя: правдоподобный текст, но с 1–2 явными признаками"
            else -> "сложная: очень правдоподобно, признак один и тонкий (например, похожий домен или просьба «подтвердить» данные)"
        }
        val kind = if (scam) "МОШЕННИЧЕСКОЕ" else "БЕЗОПАСНОЕ (настоящее, без обмана — но может выглядеть похоже на мошенническое)"
        val prompt = """
            Придумай одно реалистичное $kind сообщение (SMS или мессенджер) для обучающего теста
            «Распознай мошенника» в Казахстане. Сложность — $level.
            Используй вымышленные имена и вымышленные ссылки. Сообщение на русском, 1–4 предложения.
            Ответь только JSON: {"text": "сообщение", "explanation": "1–2 предложения, почему это ${if (scam) "мошенничество" else "безопасно"}"}
        """.trimIndent()
        val o = parseJsonObject(withFallback(model) { m -> generate(apiKey, m, null, prompt, null, temperature = 1.0) })
        val t = o.optString("text")
        if (t.isBlank()) throw AiException("ИИ вернул пустое задание")
        return QuizItem(t, scam, difficulty, o.optString("explanation"), aiGenerated = true)
    }

    /**
     * Если основная модель перегружена (503) или исчерпан её лимит (429),
     * один раз повторяем запрос на облегчённой модели — у неё отдельная квота.
     */
    private inline fun withFallback(model: String, call: (String) -> String): String = try {
        call(model)
    } catch (e: AiException) {
        if (!e.retryable || model == FALLBACK_MODEL) throw e
        call(FALLBACK_MODEL)
    }

    /** Проверка ключа: короткий тестовый запрос. */
    suspend fun ping(apiKey: String, model: String) {
        generate(apiKey, model, null, "Ответь JSON: {\"ok\": true}", null, 0.0)
    }

    private suspend fun generate(
        apiKey: String,
        model: String,
        system: String?,
        userText: String,
        imageJpeg: ByteArray?,
        temperature: Double,
    ): String = withContext(Dispatchers.IO) {
        val parts = JSONArray().put(JSONObject().put("text", userText))
        if (imageJpeg != null) {
            parts.put(
                JSONObject().put(
                    "inlineData", JSONObject()
                        .put("mimeType", "image/jpeg")
                        .put("data", Base64.encodeToString(imageJpeg, Base64.NO_WRAP))
                )
            )
        }
        val genConfig = JSONObject()
            .put("temperature", temperature)
            .put("responseMimeType", "application/json")
        // Минимум «размышлений»: ответ приходит в разы быстрее — для проверки сообщений этого достаточно
        when {
            model.contains("2.5-flash") ->
                genConfig.put("thinkingConfig", JSONObject().put("thinkingBudget", 0))
            model.startsWith("gemini-3") ->
                genConfig.put("thinkingConfig", JSONObject().put("thinkingLevel", "low"))
        }
        val body = JSONObject()
            .put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", parts)))
            .put("generationConfig", genConfig)
        if (system != null) {
            body.put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system))))
        }

        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent")
            .header("x-goog-api-key", apiKey)
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()

        val response = try {
            http.newCall(request).execute()
        } catch (e: IOException) {
            throw AiException("Нет связи с сервером ИИ")
        }
        response.use { r ->
            val text = r.body?.string().orEmpty()
            if (!r.isSuccessful) {
                val msg = runCatching { JSONObject(text).getJSONObject("error").optString("message") }.getOrNull()
                throw AiException(
                    when (r.code) {
                        400 -> if (msg?.contains("API key", true) == true) "Неверный ключ API" else "Ошибка запроса: ${msg ?: r.code}"
                        401, 403 -> "Ключ API не подходит или нет доступа"
                        404 -> "Модель «$model» не найдена — проверьте название в настройках"
                        429 -> "Превышен лимит запросов к ИИ, попробуйте через минуту"
                        in 500..599 -> "Сервер ИИ перегружен, попробуйте позже"
                        else -> "Ошибка ИИ: ${r.code}"
                    },
                    retryable = r.code == 429 || r.code in 500..599,
                )
            }
            val root = JSONObject(text)
            val candidate = root.optJSONArray("candidates")?.optJSONObject(0)
                ?: throw AiException("ИИ не вернул ответ (возможно, сработал фильтр безопасности)")
            val partsOut = candidate.optJSONObject("content")?.optJSONArray("parts") ?: JSONArray()
            val out = (0 until partsOut.length())
                .mapNotNull { partsOut.optJSONObject(it) }
                .filter { !it.optBoolean("thought", false) }
                .joinToString("") { it.optString("text") }
            if (out.isBlank()) throw AiException("ИИ вернул пустой ответ")
            out
        }
    }

    private fun parseJsonObject(raw: String): JSONObject {
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        if (start < 0 || end <= start) throw AiException("ИИ ответил в неожиданном формате")
        return try {
            JSONObject(raw.substring(start, end + 1))
        } catch (e: Exception) {
            throw AiException("Не удалось разобрать ответ ИИ")
        }
    }
}
