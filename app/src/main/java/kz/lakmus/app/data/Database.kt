package kz.lakmus.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** Одна проверка сообщения в истории. */
@Entity(tableName = "checks")
data class CheckEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val createdAt: Long,
    val text: String,
    val sender: String,               // SenderType.name
    val senderInfo: String = "",      // номер / имя, если указаны
    val risk: Int,
    val verdict: String,              // Verdict.name
    val category: String,             // Category.name
    val scheme: String,               // Scheme.name
    val summary: String,
    val signsJson: String,
    val adviceJson: String,
    val linksJson: String,
    val language: String,
    val source: String,               // Source.name — кто анализировал
    val offlineRisk: Int,             // оценка офлайн-анализатора (для сравнения с ИИ)
    val imagePath: String? = null,    // скриншот, если проверяли по картинке
    val note: String = "",
    val favorite: Boolean = false,
    val feedback: Int = 0,            // 0 — нет отметки, 1 — верно, -1 — ошибка
    val aiError: String? = null,      // почему ИИ не сработал (если был офлайн-фолбэк)
) {
    val verdictEnum get() = runCatching { Verdict.valueOf(verdict) }.getOrDefault(Verdict.SAFE)
    val schemeEnum get() = Scheme.parse(scheme)
    val categoryEnum get() = Category.parse(category)
    val sourceEnum get() = runCatching { Source.valueOf(source) }.getOrDefault(Source.OFFLINE)
    val senderEnum get() = SenderType.parse(sender)
    val signs get() = JsonLists.parseSigns(signsJson)
    val advice get() = JsonLists.parseStrings(adviceJson)
    val links get() = JsonLists.parseLinks(linksJson)
}

@Dao
interface CheckDao {
    @Query("SELECT * FROM checks ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<CheckEntity>>

    @Query("SELECT * FROM checks WHERE id = :id")
    fun observe(id: Long): Flow<CheckEntity?>

    @Query("SELECT * FROM checks WHERE id = :id")
    suspend fun get(id: Long): CheckEntity?

    @Query("SELECT * FROM checks ORDER BY createdAt DESC")
    suspend fun getAll(): List<CheckEntity>

    @Insert
    suspend fun insert(e: CheckEntity): Long

    @Update
    suspend fun update(e: CheckEntity)

    @Query("DELETE FROM checks WHERE id IN (:ids)")
    suspend fun delete(ids: List<Long>)

    @Query("DELETE FROM checks")
    suspend fun clear()

    @Query("UPDATE checks SET favorite = :fav WHERE id = :id")
    suspend fun setFavorite(id: Long, fav: Boolean)

    @Query("UPDATE checks SET note = :note WHERE id = :id")
    suspend fun setNote(id: Long, note: String)

    @Query("UPDATE checks SET feedback = :value WHERE id = :id")
    suspend fun setFeedback(id: Long, value: Int)
}

@Database(entities = [CheckEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun checks(): CheckDao

    companion object {
        fun create(context: Context) =
            Room.databaseBuilder(context, AppDatabase::class.java, "lakmus.db")
                .fallbackToDestructiveMigration()
                .build()
    }
}
