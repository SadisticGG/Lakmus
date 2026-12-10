package kz.lakmus.app.ui.check

import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kz.lakmus.app.content.EXAMPLES
import kz.lakmus.app.data.SenderType
import kz.lakmus.app.ui.appViewModel
import kz.lakmus.app.ui.components.LitmusScanner
import kz.lakmus.app.ui.components.LitmusStrip
import kz.lakmus.app.ui.components.VerdictDot
import kz.lakmus.app.ui.friendlyDate
import kz.lakmus.app.ui.theme.Litmus
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CheckScreen(openResult: (Long) -> Unit, openSettings: () -> Unit, openHistory: () -> Unit) {
    val vm = appViewModel { CheckViewModel(it) }
    val state by vm.state.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val recent by vm.recent.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val focus = LocalFocusManager.current

    LaunchedEffect(Unit) { vm.openResult.collect(openResult) }

    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.setImage(uri)
    }
    var cameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    val takePhoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) vm.setImage(cameraUri)
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
        ) {
            // Шапка
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                LitmusStrip(width = 12.dp, height = 38.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Лакмус", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Проверка сообщений на мошенничество",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FilledTonalIconButton(onClick = openSettings) { Icon(Icons.Outlined.Settings, "Настройки") }
            }

            Spacer(Modifier.height(14.dp))
            ModeBadge(aiOn = settings.aiAvailable, useAi = settings.useAi, model = settings.model, onClick = openSettings)
            Spacer(Modifier.height(14.dp))

            // Поле ввода сообщения
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(Modifier.padding(18.dp)) {
                    Box {
                        if (state.text.isEmpty()) {
                            Text(
                                "Вставьте текст подозрительного SMS, сообщения из мессенджера или опишите звонок…",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            )
                        }
                        BasicTextField(
                            value = state.text,
                            onValueChange = vm::setText,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp)
                                .padding(end = if (state.text.isNotEmpty()) 28.dp else 0.dp),
                        )
                        if (state.text.isNotEmpty() || state.imageUri != null) {
                            Box(
                                Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = (-6).dp).size(30.dp).clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh).clickable(onClick = vm::clear),
                                contentAlignment = Alignment.Center,
                            ) { Icon(Icons.Outlined.Close, "Очистить", modifier = Modifier.size(18.dp)) }
                        }
                    }

                    AnimatedVisibility(state.imageUri != null, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                        state.imageUri?.let { ImagePreview(it) { vm.setImage(null) } }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        InputAction(Icons.Outlined.ContentPaste, "Вставить") {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                            if (clip.isNotBlank()) vm.setText(clip)
                        }
                        Spacer(Modifier.width(8.dp))
                        InputAction(Icons.Outlined.Image, "Скриншот") {
                            pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                        Spacer(Modifier.width(8.dp))
                        InputAction(Icons.Outlined.PhotoCamera, "Камера") {
                            val dir = File(context.cacheDir, "camera").apply { mkdirs() }
                            val f = File(dir, "photo_${System.currentTimeMillis()}.jpg")
                            val uri = FileProvider.getUriForFile(context, context.packageName + ".files", f)
                            cameraUri = uri
                            takePhoto.launch(uri)
                        }
                    }
                    if (state.text.length > 3000) {
                        Text("${state.text.length} / 4000", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text("Откуда пришло сообщение", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SenderType.entries.filter { it != SenderType.UNKNOWN }.forEach { s ->
                    FilterChip(
                        selected = state.sender == s,
                        onClick = { vm.setSender(s) },
                        label = { Text(s.title) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                    )
                }
            }
            AnimatedVisibility(state.sender != SenderType.UNKNOWN) {
                OutlinedTextField(
                    value = state.senderInfo,
                    onValueChange = vm::setSenderInfo,
                    label = { Text("Номер или имя отправителя (необязательно)") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                )
            }

            AnimatedVisibility(state.error != null) {
                Surface(
                    color = Litmus.colors.dangerContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.ErrorOutline, null, tint = Litmus.colors.danger)
                        Spacer(Modifier.width(10.dp))
                        Text(state.error.orEmpty(), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        IconButton(onClick = vm::dismissError) { Icon(Icons.Outlined.Close, null) }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Button(
                onClick = { focus.clearFocus(); vm.analyze() },
                enabled = (state.text.isNotBlank() || state.imageUri != null) && !state.loading,
                shape = RoundedCornerShape(18.dp),
                contentPadding = PaddingValues(vertical = 18.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            ) {
                Icon(Icons.Outlined.Shield, null)
                Spacer(Modifier.width(10.dp))
                Text("Проверить сообщение", style = MaterialTheme.typography.titleMedium)
            }

            // Примеры для быстрой демонстрации
            Spacer(Modifier.height(22.dp))
            Text("Попробуйте на примере", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(EXAMPLES) { ex ->
                    AssistChip(
                        onClick = { vm.setText(ex.text) },
                        label = { Text(ex.label) },
                        shape = RoundedCornerShape(50),
                        colors = AssistChipDefaults.assistChipColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    )
                }
            }

            // Последние проверки
            if (recent.isNotEmpty()) {
                Spacer(Modifier.height(22.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Недавние проверки", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = openHistory) { Text("Вся история") }
                }
                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column {
                        recent.forEachIndexed { i, c ->
                            Row(
                                Modifier.fillMaxWidth().clickable { openResult(c.id) }.padding(horizontal = 16.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                VerdictDot(c.verdictEnum)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "${c.verdictEnum.title} · ${c.risk}% · ${friendlyDate(c.createdAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            }
                            if (i < recent.lastIndex) Box(Modifier.fillMaxWidth().padding(start = 38.dp).height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
                        }
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
        }

        if (state.loading) AnalyzingDialog(ai = settings.aiAvailable, image = state.imageUri != null)
    }
}

@Composable
private fun ModeBadge(aiOn: Boolean, useAi: Boolean, model: String, onClick: () -> Unit) {
    val c = Litmus.colors
    val (icon, title, sub) = when {
        aiOn -> Triple(Icons.Outlined.AutoAwesome, "ИИ-анализ включён", "Модель $model · распознаёт скриншоты")
        useAi -> Triple(Icons.Outlined.WifiOff, "Офлайн-режим", "Добавьте ключ ИИ в настройках для точного анализа")
        else -> Triple(Icons.Outlined.WifiOff, "Офлайн-режим", "ИИ выключен в настройках — проверка по правилам")
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (aiOn) c.aiContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = if (aiOn) c.ai else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.labelLarge, color = if (aiOn) c.ai else MaterialTheme.colorScheme.onSurface)
                Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun InputAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun ImagePreview(uri: Uri, onRemove: () -> Unit) {
    val context = LocalContext.current
    val bmp = remember(uri) {
        runCatching {
            context.contentResolver.openInputStream(uri)?.use {
                android.graphics.BitmapFactory.decodeStream(it, null, android.graphics.BitmapFactory.Options().apply { inSampleSize = 4 })
            }?.asImageBitmap()
        }.getOrNull()
    }
    Box(Modifier.padding(top = 10.dp)) {
        if (bmp != null) {
            androidx.compose.foundation.Image(
                bmp, "Скриншот",
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(16.dp)),
            )
        } else {
            Text("Изображение выбрано", style = MaterialTheme.typography.bodyMedium)
        }
        Box(
            Modifier.align(Alignment.TopEnd).padding(8.dp).size(30.dp).clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)).clickable(onClick = onRemove),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Outlined.Close, "Убрать", modifier = Modifier.size(18.dp)) }
    }
}

private val STEPS_AI = listOf("Читаю сообщение…", "Ищу признаки обмана…", "Проверяю ссылки…", "Сверяю со схемами…", "Готовлю советы…")
private val STEPS_IMAGE = listOf("Распознаю текст на скриншоте…") + STEPS_AI.drop(1)

@Composable
private fun AnalyzingDialog(ai: Boolean, image: Boolean) {
    val steps = if (image) STEPS_IMAGE else STEPS_AI
    var step by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) { delay(1300); step = (step + 1) % steps.size }
    }
    Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)) {
        Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column(Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                LitmusScanner()
                Spacer(Modifier.height(22.dp))
                Text(if (ai) "Анализирует ИИ" else "Офлайн-проверка", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                AnimatedContent(steps[step], transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "step") { s ->
                    Text(s, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}
