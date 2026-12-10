package kz.lakmus.app.data

import org.json.JSONArray
import org.json.JSONObject

/** Итоговый вердикт — три цвета лакмуса. */
enum class Verdict(val title: String) {
    SAFE("Безопасно"),
    SUSPICIOUS("Подозрительно"),
    FRAUD("Мошенничество");

    companion object {
        fun fromRisk(risk: Int): Verdict = when {
            risk >= 65 -> FRAUD
            risk >= 30 -> SUSPICIOUS
            else -> SAFE
        }
    }
}

/** Класс сообщения (что вернул классификатор). */
enum class Category(val title: String) {
    FRAUD("Мошенничество"),
    SPAM("Спам"),
    ADS("Реклама"),
    SAFE("Обычное сообщение");

    companion object {
        fun parse(s: String?): Category = entries.firstOrNull { it.name.equals(s?.trim(), true) } ?: SAFE
    }
}

/** Типовые схемы мошенничества. */
enum class Scheme(val title: String, val short: String) {
    BANK_SECURITY("Служба безопасности банка", "Банк"),
    SMS_CODE("Просьба назвать код из SMS", "Код из SMS"),
    RELATIVE("Родственник в беде", "Родственник"),
    PRIZE("Выигрыш, приз, розыгрыш", "Выигрыш"),
    PHISHING("Фишинговая ссылка", "Ссылка"),
    INVESTMENT("Инвестиции и лёгкий заработок", "Инвестиции"),
    JOB("Работа с предоплатой", "Работа"),
    MARKETPLACE("Покупка/продажа с переводом наперёд", "Покупка"),
    GOV("Госорганы, штрафы, выплаты", "Госорганы"),
    DELIVERY("Доставка и посылки", "Доставка"),
    OTHER("Другая схема", "Другое"),
    NONE("Схема не обнаружена", "—");

    companion object {
        fun parse(s: String?): Scheme = entries.firstOrNull { it.name.equals(s?.trim(), true) } ?: OTHER
        val real get() = entries.filter { it != NONE }
    }
}

enum class Source(val title: String) { AI("ИИ"), OFFLINE("Офлайн") }

enum class SenderType(val title: String) {
    UNKNOWN("Не указано"),
    SMS("SMS"),
    MESSENGER("Мессенджер"),
    CALL("Звонок"),
    EMAIL("Почта"),
    SOCIAL("Соцсеть");

    companion object {
        fun parse(s: String?) = entries.firstOrNull { it.name == s } ?: UNKNOWN
    }
}

/** Найденный признак мошенничества. quote — точная цитата из текста (для подсветки). */
data class Sign(
    val title: String,
    val explanation: String,
    val quote: String = "",
    val severity: Int = 2, // 1 — слабый, 2 — средний, 3 — сильный
) {
    fun toJson() = JSONObject().put("title", title).put("explanation", explanation)
        .put("quote", quote).put("severity", severity)

    companion object {
        fun fromJson(o: JSONObject) = Sign(
            title = o.optString("title"),
            explanation = o.optString("explanation"),
            quote = o.optString("quote"),
            severity = o.optInt("severity", 2).coerceIn(1, 3),
        )
    }
}

/** Результат проверки ссылки. */
data class LinkInfo(val url: String, val domain: String, val danger: Int, val reason: String) {
    fun toJson() = JSONObject().put("url", url).put("domain", domain).put("danger", danger).put("reason", reason)

    companion object {
        fun fromJson(o: JSONObject) = LinkInfo(
            o.optString("url"), o.optString("domain"), o.optInt("danger"), o.optString("reason")
        )
    }
}

/** Полный результат анализа (из ИИ или офлайн-анализатора). */
data class AnalysisResult(
    val text: String,
    val risk: Int,
    val category: Category,
    val scheme: Scheme,
    val summary: String,
    val signs: List<Sign>,
    val advice: List<String>,
    val links: List<LinkInfo>,
    val language: String,
    val source: Source,
) {
    val verdict get() = Verdict.fromRisk(risk)
}

object JsonLists {
    fun signs(list: List<Sign>) = JSONArray().apply { list.forEach { put(it.toJson()) } }.toString()
    fun parseSigns(s: String): List<Sign> = runCatching {
        val a = JSONArray(s); (0 until a.length()).map { Sign.fromJson(a.getJSONObject(it)) }
    }.getOrDefault(emptyList())

    fun links(list: List<LinkInfo>) = JSONArray().apply { list.forEach { put(it.toJson()) } }.toString()
    fun parseLinks(s: String): List<LinkInfo> = runCatching {
        val a = JSONArray(s); (0 until a.length()).map { LinkInfo.fromJson(a.getJSONObject(it)) }
    }.getOrDefault(emptyList())

    fun strings(list: List<String>) = JSONArray(list).toString()
    fun parseStrings(s: String): List<String> = runCatching {
        val a = JSONArray(s); (0 until a.length()).map { a.getString(it) }
    }.getOrDefault(emptyList())
}
