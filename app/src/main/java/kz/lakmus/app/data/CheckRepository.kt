package kz.lakmus.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kz.lakmus.app.analysis.AiException
import kz.lakmus.app.analysis.GeminiClient
import kz.lakmus.app.analysis.OfflineAnalyzer
import kz.lakmus.app.content.QUIZ_BANK
import kz.lakmus.app.content.QuizItem
import java.io.ByteArrayOutputStream
import java.io.File

class UserFacingException(message: String) : Exception(message)

/**
 * Репозиторий проверок: решает, кто анализирует (ИИ или офлайн),
 * сохраняет результат в Room и отдаёт историю.
 */
class CheckRepository(
    private val context: Context,
    private val dao: CheckDao,
    private val settings: SettingsStore,
    private val gemini: GeminiClient,
) {
    val all = dao.observeAll()
    fun observe(id: Long) = dao.observe(id)
    suspend fun get(id: Long) = dao.get(id)
    suspend fun getAll() = dao.getAll()

    /** Анализирует сообщение и сохраняет проверку. Возвращает id записи. */
    suspend fun analyzeAndSave(
        text: String,
        imageUri: Uri?,
        sender: SenderType,
        senderInfo: String,
    ): Long {
        val s = settings.current
        val trimmed = text.trim()
        if (trimmed.isBlank() && imageUri == null) throw UserFacingException("Вставьте текст сообщения или выберите скриншот")
        if (trimmed.length > 4000) throw UserFacingException("Слишком длинный текст — максимум 4000 символов")

        val image = imageUri?.let { loadJpeg(it) ?: throw UserFacingException("Не удалось открыть изображение") }

        var aiError: String? = null
        val result: AnalysisResult = when {
            !s.aiAvailable -> {
                if (image != null) throw UserFacingException(
                    if (!s.useAi) "Для скриншотов нужен ИИ — включите его в настройках"
                    else "Для скриншотов нужен ключ ИИ — добавьте его в настройках"
                )
                OfflineAnalyzer.analyze(trimmed, sender)
            }
            !isOnline() -> {
                if (image != null) throw UserFacingException("Нет интернета — скриншот проверить нельзя. Вставьте текст, он проверится офлайн")
                aiError = "Нет интернета"
                OfflineAnalyzer.analyze(trimmed, sender)
            }
            else -> try {
                gemini.analyze(s.effectiveKey, s.model, trimmed, image, sender, senderInfo)
            } catch (e: AiException) {
                if (image != null) throw UserFacingException(e.message ?: "Ошибка ИИ")
                aiError = e.message
                OfflineAnalyzer.analyze(trimmed, sender)
            }
        }

        if (result.text.isBlank()) throw UserFacingException(result.summary.ifBlank { "На изображении не найден текст сообщения" })

        val offline = OfflineAnalyzer.analyze(result.text, sender)
        val imagePath = image?.let { saveImage(it) }

        return dao.insert(
            CheckEntity(
                createdAt = System.currentTimeMillis(),
                text = result.text,
                sender = sender.name,
                senderInfo = senderInfo.trim(),
                risk = result.risk,
                verdict = result.verdict.name,
                category = result.category.name,
                scheme = result.scheme.name,
                summary = result.summary,
                signsJson = JsonLists.signs(result.signs),
                adviceJson = JsonLists.strings(result.advice),
                linksJson = JsonLists.links(result.links),
                language = result.language,
                source = result.source.name,
                offlineRisk = offline.risk,
                imagePath = imagePath,
                aiError = aiError,
            )
        )
    }

    suspend fun setFavorite(id: Long, fav: Boolean) = dao.setFavorite(id, fav)
    suspend fun setNote(id: Long, note: String) = dao.setNote(id, note.trim())
    suspend fun setFeedback(id: Long, v: Int) = dao.setFeedback(id, v)

    suspend fun delete(ids: List<Long>) {
        ids.forEach { id -> dao.get(id)?.imagePath?.let { File(it).delete() } }
        dao.delete(ids)
    }

    suspend fun clear() {
        File(context.filesDir, "shots").deleteRecursively()
        dao.clear()
    }

    /** Задание для мини-теста: от ИИ, если он доступен, иначе из встроенного банка. */
    suspend fun nextQuiz(difficulty: Int, exclude: Set<String>): QuizItem {
        val s = settings.current
        if (s.aiAvailable && isOnline()) {
            runCatching {
                return gemini.generateQuiz(s.effectiveKey, s.model, difficulty, scam = Math.random() < 0.55)
            }
        }
        val pool = QUIZ_BANK.filter { it.difficulty == difficulty && it.text !in exclude }
            .ifEmpty { QUIZ_BANK.filter { it.text !in exclude } }
            .ifEmpty { QUIZ_BANK }
        return pool.random()
    }

    suspend fun testKey(key: String, model: String) {
        if (!isOnline()) throw AiException("Нет интернета")
        gemini.ping(key, model)
    }

    fun isOnline(): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /** Загружает картинку, уменьшает до 1600 px и сжимает в JPEG. */
    private suspend fun loadJpeg(uri: Uri): ByteArray? = withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 1600) sample *= 2
            val bmp = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: return@runCatching null
            val scale = 1600f / maxOf(bmp.width, bmp.height)
            val scaled = if (scale < 1f) Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt(), (bmp.height * scale).toInt(), true) else bmp
            ByteArrayOutputStream().use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
                out.toByteArray()
            }
        }.getOrNull()
    }

    private suspend fun saveImage(bytes: ByteArray): String = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "shots").apply { mkdirs() }
        val f = File(dir, "shot_${System.currentTimeMillis()}.jpg")
        f.writeBytes(bytes)
        f.absolutePath
    }
}
