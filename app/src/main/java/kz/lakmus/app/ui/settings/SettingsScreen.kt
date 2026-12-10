package kz.lakmus.app.ui.settings

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import kz.lakmus.app.BuildConfig
import kz.lakmus.app.data.AppSettings
import kz.lakmus.app.data.ThemeMode
import kz.lakmus.app.export.Exporter
import kz.lakmus.app.notify.Notifications
import kz.lakmus.app.ui.app
import kz.lakmus.app.ui.components.LitmusStrip
import kz.lakmus.app.ui.components.SectionCard
import kz.lakmus.app.ui.theme.Litmus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val a = app()
    val settings by a.settings.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var key by remember { mutableStateOf(settings.apiKey) }
    var model by remember { mutableStateOf(settings.model) }
    var showKey by remember { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var clearDialog by remember { mutableStateOf(false) }

    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) Notifications.show(context)
    }

    fun saveAi() = a.settings.update { it.copy(apiKey = key, model = model) }
    // Сохраняем ключ и модель и при выходе системным жестом «Назад»
    DisposableEffect(Unit) { onDispose { saveAi() } }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Настройки") },
            navigationIcon = { IconButton(onClick = { saveAi(); onBack() }) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Назад") } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        )
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)
                .windowInsetsPadding(WindowInsets.navigationBars),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // ИИ
            SectionCard("Искусственный интеллект", Icons.Outlined.AutoAwesome) {
                SettingSwitch(
                    "Анализ с помощью ИИ",
                    if (settings.useAi) "Gemini понимает смысл сообщения и читает скриншоты" else "Проверка только по офлайн-правилам",
                    settings.useAi,
                ) { v -> a.settings.update { it.copy(useAi = v) } }

                AnimatedVisibility(settings.useAi) {
                    Column {
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = key,
                            onValueChange = { key = it.trim(); testResult = null },
                            label = { Text("Ключ Gemini API") },
                            placeholder = { Text(if (BuildConfig.GEMINI_API_KEY.isNotBlank()) "Используется ключ из сборки" else "AIza…") },
                            leadingIcon = { Icon(Icons.Outlined.Key, null) },
                            trailingIcon = {
                                IconButton(onClick = { showKey = !showKey }) {
                                    Icon(if (showKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, "Показать ключ")
                                }
                            },
                            visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = model,
                            onValueChange = { model = it.trim(); testResult = null },
                            label = { Text("Модель") },
                            leadingIcon = { Icon(Icons.Outlined.Psychology, null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Button(
                                onClick = {
                                    saveAi()
                                    testing = true; testResult = null
                                    scope.launch {
                                        testResult = try {
                                            val k = key.ifBlank { BuildConfig.GEMINI_API_KEY }
                                            if (k.isBlank()) error("Введите ключ")
                                            a.repository.testKey(k, model.ifBlank { AppSettings.DEFAULT_MODEL })
                                            true to "Ключ работает — ИИ подключён"
                                        } catch (e: Exception) {
                                            false to (e.message ?: "Ошибка")
                                        }
                                        testing = false
                                    }
                                },
                                enabled = !testing,
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                if (testing) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                else Text("Сохранить и проверить")
                            }
                            Spacer(Modifier.width(8.dp))
                            TextButton(onClick = {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey")))
                            }) {
                                Text("Получить ключ")
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.Outlined.OpenInNew, null, Modifier.size(16.dp))
                            }
                        }
                        testResult?.let { (ok, msg) ->
                            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    if (ok) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline, null,
                                    tint = if (ok) Litmus.colors.safe else Litmus.colors.danger, modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(msg, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            Modifier.clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainer).padding(12.dp),
                        ) {
                            Icon(Icons.Outlined.WifiOff, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Без интернета или ключа текст проверяется офлайн-правилами на русском и казахском. Скриншоты требуют ИИ.",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Внешний вид
            SectionCard("Оформление", Icons.Outlined.Palette) {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { i, t ->
                        SegmentedButton(
                            selected = settings.theme == t,
                            onClick = { a.settings.update { it.copy(theme = t) } },
                            shape = SegmentedButtonDefaults.itemShape(i, ThemeMode.entries.size),
                        ) { Text(t.title) }
                    }
                }
            }

            // Уведомления
            SectionCard("Уведомления", Icons.Outlined.Notifications) {
                SettingSwitch(
                    "Советы по безопасности",
                    "Раз в неделю: совет или напоминание пройти мини-тест",
                    settings.notifications,
                ) { v ->
                    a.settings.update { it.copy(notifications = v) }
                    Notifications.schedule(context, v)
                    if (v && Build.VERSION.SDK_INT >= 33 && !Notifications.canPost(context)) {
                        notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= 33 && !Notifications.canPost(context)) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        else Notifications.show(context)
                    },
                    shape = RoundedCornerShape(14.dp),
                ) { Text("Показать пример уведомления") }
            }

            // Данные
            SectionCard("Данные", Icons.Outlined.TableChart) {
                OutlinedButton(
                    onClick = { scope.launch { Exporter.shareFile(context, Exporter.csv(context, a.repository.getAll()), "text/csv", "Экспорт истории") } },
                    shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth(),
                ) { Text("Экспорт истории в CSV") }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { clearDialog = true },
                    shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth(),
                ) { Text("Очистить историю", color = Litmus.colors.danger) }
            }

            // О приложении
            SectionCard("О приложении", Icons.Outlined.Info) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LitmusStrip(width = 10.dp, height = 32.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Лакмус ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleSmall)
                        Text("Курсовой проект · Kotlin, Jetpack Compose, Room, Gemini", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(10.dp))
                Text(
                    "Оценка приложения носит рекомендательный характер. Никогда не сообщайте коды из SMS и данные карты — даже если Лакмус показал «безопасно».",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    if (clearDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { clearDialog = false },
            title = { Text("Очистить историю?") },
            text = { Text("Все проверки будут удалены. Это действие нельзя отменить.") },
            confirmButton = { TextButton(onClick = { a.appScope.launch { a.repository.clear() }; clearDialog = false }) { Text("Очистить", color = Litmus.colors.danger) } },
            dismissButton = { TextButton(onClick = { clearDialog = false }) { Text("Отмена") } },
        )
    }
}

@Composable
private fun SettingSwitch(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked, onChange)
    }
}

/** Экран приветствия при первом запуске. */
@Composable
fun WelcomeScreen(onDone: () -> Unit) {
    val a = app()
    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        a.settings.update { s -> s.copy(onboarded = true) }
        onDone()
    }
    val c = Litmus.colors
    Column(
        Modifier.fillMaxSize().statusBarsPadding().windowInsetsPadding(WindowInsets.navigationBars)
            .verticalScroll(rememberScrollState()).padding(24.dp),
    ) {
        Spacer(Modifier.height(32.dp))
        LitmusStrip(width = 22.dp, height = 72.dp)
        Spacer(Modifier.height(24.dp))
        Text("Лакмус", style = MaterialTheme.typography.displaySmall)
        Spacer(Modifier.height(8.dp))
        Text(
            "Проверяйте подозрительные сообщения за пару секунд — как лакмусовой бумажкой.",
            style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(32.dp))
        Feature(Icons.Outlined.Shield, c.safe, "Риск в процентах", "Зелёный — безопасно, жёлтый — подозрительно, красный — мошенничество")
        Feature(Icons.Outlined.AutoAwesome, c.ai, "ИИ понимает смысл", "Находит схему, подсвечивает опасные фразы и советует, что делать")
        Feature(Icons.Outlined.Psychology, c.warn, "Русский и казахский", "Текст, скриншоты и «Поделиться» прямо из мессенджеров")
        Feature(Icons.Outlined.WifiOff, MaterialTheme.colorScheme.primary, "Работает и без интернета", "Офлайн-проверка по правилам, если сети нет")
        Spacer(Modifier.height(32.dp))
        Button(
            onClick = {
                if (Build.VERSION.SDK_INT >= 33 && !Notifications.canPost(a)) {
                    notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    a.settings.update { s -> s.copy(onboarded = true) }
                    onDone()
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            contentPadding = PaddingValues(vertical = 18.dp),
        ) { Text("Начать", style = MaterialTheme.typography.titleMedium) }
    }
}

@Composable
private fun Feature(icon: androidx.compose.ui.graphics.vector.ImageVector, color: androidx.compose.ui.graphics.Color, title: String, text: String) {
    Row(Modifier.padding(vertical = 10.dp)) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(color.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = color)
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
