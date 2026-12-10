package kz.lakmus.app

import android.app.Application
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kz.lakmus.app.analysis.GeminiClient
import kz.lakmus.app.data.AppDatabase
import kz.lakmus.app.data.CheckRepository
import kz.lakmus.app.data.SettingsStore
import kz.lakmus.app.notify.Notifications

/** Что пришло через «Поделиться» из другого приложения. */
data class SharedContent(val text: String = "", val imageUri: Uri? = null, val stamp: Long = System.nanoTime())

/** Простой контейнер зависимостей (ручной DI). */
class LakmusApp : Application() {
    lateinit var settings: SettingsStore
        private set
    lateinit var repository: CheckRepository
        private set

    /** Входящий контент из Share-интента — его подхватывает экран проверки. */
    val incomingShare = MutableStateFlow<SharedContent?>(null)

    /** Область корутин уровня приложения — для операций, которые должны пережить экран. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onCreate() {
        super.onCreate()
        settings = SettingsStore(this)
        repository = CheckRepository(this, AppDatabase.create(this).checks(), settings, GeminiClient())
        Notifications.createChannel(this)
        Notifications.schedule(this, settings.current.notifications)
    }
}
