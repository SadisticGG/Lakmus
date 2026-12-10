package kz.lakmus.app.analysis

import kz.lakmus.app.data.SenderType
import kz.lakmus.app.data.Verdict
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Проверка офлайн-анализатора на размеченном наборе сообщений (app/src/test/resources/dataset.tsv).
 * Результаты по каждому сообщению пишутся в build/offline_results.tsv — по ним считаются метрики.
 */
class OfflineAnalyzerTest {

    private data class Sample(val scam: Boolean, val lang: String, val sender: SenderType, val text: String)

    private fun dataset(): List<Sample> =
        javaClass.classLoader!!.getResource("dataset.tsv")!!.readText().lines()
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .map { line ->
                val (label, lang, sender, text) = line.split('\t', limit = 4)
                Sample(label == "1", lang, SenderType.valueOf(sender), text)
            }

    @Test
    fun datasetMetrics() {
        val data = dataset()
        val out = StringBuilder("idx\tlabel\tlang\trisk\tverdict\tscheme\tsigns\tmicros\n")
        var tp = 0; var fp = 0; var tn = 0; var fn = 0
        data.forEachIndexed { i, s ->
            val t0 = System.nanoTime()
            val r = OfflineAnalyzer.analyze(s.text, s.sender)
            val us = (System.nanoTime() - t0) / 1000
            val flagged = r.verdict != Verdict.SAFE
            when {
                s.scam && flagged -> tp++
                s.scam -> fn++
                flagged -> fp++
                else -> tn++
            }
            out.append("$i\t${if (s.scam) 1 else 0}\t${s.lang}\t${r.risk}\t${r.verdict}\t${r.scheme}\t${r.signs.size}\t$us\n")
        }
        File("build/offline_results.tsv").writeText(out.toString())
        // Подсказки по ссылкам — те же, что приложение передаёт в запрос к Gemini
        File("build/link_hints.tsv").writeText(data.joinToString("\n") { s ->
            LinkChecker.checkAll(s.text).joinToString(" | ") { "- ${it.url}: ${it.reason}" }
        })
        val accuracy = (tp + tn).toDouble() / data.size
        println("OFFLINE tp=$tp fp=$fp tn=$tn fn=$fn accuracy=$accuracy")
        assertTrue("точность офлайн-правил упала ниже 0.75: $accuracy", accuracy >= 0.75)
    }

    @Test
    fun safeMessageGetsLowRisk() {
        val r = OfflineAnalyzer.analyze("Привет! Завтра пара в 9:00 перенесена в 305 аудиторию.", SenderType.MESSENGER)
        assertEquals(Verdict.SAFE, r.verdict)
    }

    @Test
    fun smsCodeRequestIsFraud() {
        val r = OfflineAnalyzer.analyze("Служба безопасности банка. Продиктуйте код из SMS, это срочно.", SenderType.CALL)
        assertEquals(Verdict.FRAUD, r.verdict)
    }

    @Test
    fun riskIsClampedTo98() {
        val text = "Служба безопасности банка. Продиктуйте код из SMS, срочно переведите деньги на безопасный счёт, " +
            "назовите номер карты и CVV, никому не говорите. Перейдите по ссылке kaspi-bonus.top"
        assertTrue(OfflineAnalyzer.analyze(text, SenderType.CALL).risk <= 98)
    }
}
