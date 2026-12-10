package kz.lakmus.app.analysis

import kz.lakmus.app.data.LinkInfo

/**
 * Локальная проверка ссылок: ищет поддельные домены, сокращатели, IP-адреса,
 * punycode и подозрительные доменные зоны. Работает без интернета.
 */
object LinkChecker {

    // Зоны ly, gd, at, to, id, gy добавлены ради сокращателей ссылок (bit.ly, is.gd, shorturl.at, rb.gy…),
    // которые в сообщениях обычно пишут без http://
    private val urlRegex = Regex(
        """(?i)\b((?:https?://|www\.)[^\s<>"«»]+|(?:[a-z0-9-]+\.)+(?:kz|ru|com|net|org|info|xyz|top|site|online|shop|click|link|me|io|cc|su|biz|live|store|app|pro|icu|buzz|rest|cfd|sbs|ly|gd|at|to|id|gy)(?:/[^\s<>"«»]*)?)"""
    )

    /** Официальные домены популярных сервисов — им доверяем. */
    private val official = listOf(
        "kaspi.kz", "halykbank.kz", "homebank.kz", "egov.kz", "gov.kz", "jusan.kz", "bcc.kz",
        "forte.kz", "ffin.kz", "freedombank.kz", "kazpost.kz", "post.kz", "olx.kz", "kolesa.kz",
        "krisha.kz", "wildberries.ru", "wildberries.kz", "ozon.ru", "ozon.kz", "google.com",
        "youtube.com", "instagram.com", "t.me", "whatsapp.com", "telegram.org", "beeline.kz",
        "kcell.kz", "activ.kz", "tele2.kz", "altel.kz", "sber.kz", "bereke.kz", "eubank.kz",
    )

    /** Бренды, которые мошенники часто подделывают. */
    private val brands = listOf(
        "kaspi", "halyk", "homebank", "egov", "gov", "jusan", "forte", "freedom", "kazpost",
        "olx", "kolesa", "krisha", "wildberries", "ozon", "sber", "bereke", "beeline", "kcell",
        "tele2", "whatsapp", "telegram", "instagram", "google", "apple", "icloud",
    )

    private val shorteners = listOf(
        "bit.ly", "tinyurl.com", "clck.ru", "cutt.ly", "t.ly", "goo.su", "is.gd", "rb.gy",
        "shorturl.at", "vk.cc", "tiny.cc", "ow.ly", "s.id", "u.to",
    )

    private val riskyTlds = listOf(
        "xyz", "top", "site", "online", "click", "link", "shop", "live", "info", "cc", "biz",
        "icu", "buzz", "rest", "cfd", "sbs", "su",
    )

    private val baitWords = listOf(
        "secure", "login", "verify", "bonus", "pay", "account", "confirm", "support", "prize",
        "gift", "promo", "auth", "update", "kyc", "refund", "delivery", "dostavka", "vyplata",
    )

    fun extract(text: String): List<String> =
        urlRegex.findAll(text).map { it.value.trimEnd('.', ',', ')', '!', '?', ';', ':') }
            .filter { it.contains('.') }
            .distinct().toList()

    fun domainOf(url: String): String =
        url.replace(Regex("(?i)^https?://"), "").removePrefix("www.").substringBefore('/')
            .substringBefore('?').substringBefore(':').lowercase()

    fun check(url: String): LinkInfo {
        val domain = domainOf(url)
        fun info(danger: Int, reason: String) = LinkInfo(url, domain, danger, reason)

        if (official.any { domain == it || domain.endsWith(".$it") }) {
            return info(0, "Официальный домен")
        }
        if (Regex("""^\d{1,3}(\.\d{1,3}){3}$""").matches(domain)) {
            return info(3, "Вместо адреса сайта — IP-адрес. Так делают поддельные сайты")
        }
        if (domain.contains("xn--")) {
            return info(3, "Домен с подменой букв (punycode) — может имитировать известный сайт")
        }
        brands.firstOrNull { domain.contains(it) }?.let { brand ->
            return info(3, "Похоже на «$brand», но это не официальный адрес — признак фишинга")
        }
        if (shorteners.any { domain == it }) {
            return info(2, "Сокращённая ссылка скрывает настоящий адрес")
        }
        val tld = domain.substringAfterLast('.')
        val bait = baitWords.firstOrNull { domain.contains(it) }
        if (tld in riskyTlds) {
            return info(2, "Подозрительная доменная зона .$tld — её часто используют мошенники")
        }
        if (bait != null || domain.count { it == '-' } >= 2) {
            return info(2, "В адресе слова-приманки или много дефисов — типично для поддельных сайтов")
        }
        if (url.startsWith("http://", ignoreCase = true)) {
            return info(1, "Соединение без шифрования (http)")
        }
        return info(1, "Неизвестный сайт — открывайте с осторожностью")
    }

    fun checkAll(text: String): List<LinkInfo> = extract(text).map(::check)
}
