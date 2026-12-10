package kz.lakmus.app.ui.result

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Rule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import kz.lakmus.app.data.Scheme
import kz.lakmus.app.data.Sign
import kz.lakmus.app.data.Source
import kz.lakmus.app.data.Verdict
import kz.lakmus.app.export.Exporter
import kz.lakmus.app.ui.appViewModel
import kz.lakmus.app.ui.components.FileImage
import kz.lakmus.app.ui.components.Pill
import kz.lakmus.app.ui.components.ProgressBar
import kz.lakmus.app.ui.components.RiskGauge
import kz.lakmus.app.ui.components.SectionCard
import kz.lakmus.app.ui.fullDate
import kz.lakmus.app.ui.icon
import kz.lakmus.app.ui.languageTitle
import kz.lakmus.app.ui.theme.Litmus

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ResultScreen(id: Long, onBack: () -> Unit) {
    val vm = appViewModel(key = "result_$id") { ResultViewModel(it, id) }
    val check by vm.check.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var menu by remember { mutableStateOf(false) }
    var noteDialog by remember { mutableStateOf(false) }
    var deleteDialog by remember { mutableStateOf(false) }
    var focused by rememberSaveable { mutableStateOf(-1) }
    var showImage by remember { mutableStateOf(false) }

    val c = check
    val tint = c?.let { Litmus.colors.containerOf(it.verdictEnum) } ?: MaterialTheme.colorScheme.surface
    val bg by animateColorAsState(tint, label = "bg")

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopAppBar(
            title = { Text("Результат", maxLines = 1) },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Назад") } },
            actions = {
                if (c != null) {
                    IconButton(onClick = { vm.toggleFavorite() }) {
                        Icon(
                            if (c.favorite) Icons.Outlined.Star else Icons.Outlined.StarBorder, "Избранное",
                            tint = if (c.favorite) Litmus.colors.warn else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    IconButton(onClick = { Exporter.shareText(context, Exporter.shareText(c)) }) { Icon(Icons.Outlined.Share, "Поделиться") }
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, "Ещё") }
                        DropdownMenu(menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(
                                text = { Text("PDF-отчёт") }, leadingIcon = { Icon(Icons.Outlined.PictureAsPdf, null) },
                                onClick = {
                                    menu = false
                                    scope.launch { Exporter.shareFile(context, Exporter.pdf(context, c), "application/pdf", "Отчёт о проверке") }
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Заметка") }, leadingIcon = { Icon(Icons.Outlined.EditNote, null) },
                                onClick = { menu = false; noteDialog = true },
                            )
                            DropdownMenuItem(
                                text = { Text("Удалить") }, leadingIcon = { Icon(Icons.Outlined.Delete, null) },
                                onClick = { menu = false; deleteDialog = true },
                            )
                        }
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = bg),
        )

        if (c == null) return@Column

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Герой: шкала риска и вердикт
            item {
                Column(
                    Modifier.fillMaxWidth()
                        .background(bg, RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                        .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    RiskGauge(c.risk, c.verdictEnum)
                    Spacer(Modifier.height(10.dp))
                    Text(c.verdictEnum.title, style = MaterialTheme.typography.headlineLarge, color = Litmus.colors.of(c.verdictEnum))
                    Spacer(Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (c.schemeEnum != Scheme.NONE) {
                            Pill(c.schemeEnum.title, MaterialTheme.colorScheme.onSurface, MaterialTheme.colorScheme.surfaceContainerLow, c.schemeEnum.icon())
                        }
                        // Класс показываем, только если он добавляет информацию (спам, реклама)
                        if (c.categoryEnum == kz.lakmus.app.data.Category.SPAM || c.categoryEnum == kz.lakmus.app.data.Category.ADS) {
                            Pill(c.categoryEnum.title, MaterialTheme.colorScheme.onSurface, MaterialTheme.colorScheme.surfaceContainerLow, Icons.Outlined.Rule)
                        }
                        if (c.sourceEnum == Source.AI) {
                            Pill("Проанализировано ИИ", Litmus.colors.ai, Litmus.colors.aiContainer, Icons.Outlined.AutoAwesome)
                        } else {
                            Pill("Офлайн-проверка", MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.surfaceContainerLow, Icons.Outlined.WifiOff)
                        }
                    }
                    if (c.summary.isNotBlank()) {
                        Spacer(Modifier.height(14.dp))
                        Text(c.summary, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                    }
                    if (c.aiError != null) {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            Modifier.clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Outlined.Info, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(8.dp))
                            Text("ИИ недоступен (${c.aiError}) — проверено офлайн по правилам", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // Сообщение с подсветкой признаков
            item {
                SectionCard("Сообщение", Icons.Outlined.Language, Modifier.padding(horizontal = 16.dp), trailing = {
                    Text(languageTitle(c.language), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }) {
                    if (c.imagePath != null) {
                        Box(Modifier.fillMaxWidth().height(if (showImage) 420.dp else 120.dp).clip(RoundedCornerShape(14.dp))) {
                            FileImage(c.imagePath, Modifier.fillMaxSize(), if (showImage) ContentScale.Fit else ContentScale.Crop)
                        }
                        TextButton(onClick = { showImage = !showImage }) {
                            Icon(Icons.Outlined.Image, null, Modifier.size(16.dp)); Spacer(Modifier.width(6.dp))
                            Text(if (showImage) "Свернуть скриншот" else "Показать скриншот целиком")
                        }
                        Text("Распознанный текст:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                    }
                    Text(highlight(c.text, c.signs, focused), style = MaterialTheme.typography.bodyLarge)
                    if (c.signs.any { it.quote.isNotBlank() }) {
                        Spacer(Modifier.height(10.dp))
                        Text("Нажмите на признак ниже, чтобы выделить его в тексте", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (c.senderInfo.isNotBlank() || c.senderEnum.name != "UNKNOWN") {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Источник: ${c.senderEnum.title}" + if (c.senderInfo.isNotBlank()) " · ${c.senderInfo}" else "",
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Признаки
            if (c.signs.isNotEmpty()) {
                item {
                    SectionCard("Найденные признаки · ${c.signs.size}", Icons.Outlined.WarningAmber, Modifier.padding(horizontal = 16.dp)) {
                        c.signs.forEachIndexed { i, s ->
                            SignRow(s, selected = focused == i, onClick = { focused = if (focused == i) -1 else i })
                            if (i < c.signs.lastIndex) Spacer(Modifier.height(10.dp))
                        }
                    }
                }
            }

            // Ссылки
            if (c.links.isNotEmpty()) {
                item {
                    SectionCard("Проверка ссылок", Icons.Outlined.Link, Modifier.padding(horizontal = 16.dp)) {
                        c.links.forEachIndexed { i, l ->
                            val col = when (l.danger) { 0 -> Litmus.colors.safe; 1 -> Litmus.colors.warn; else -> Litmus.colors.danger }
                            Row(verticalAlignment = Alignment.Top) {
                                Box(Modifier.padding(top = 6.dp).size(10.dp).clip(CircleShape).background(col))
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(l.domain, style = MaterialTheme.typography.titleSmall)
                                    Text(l.reason, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (i < c.links.lastIndex) Spacer(Modifier.height(10.dp))
                        }
                    }
                }
            }

            // Советы
            if (c.advice.isNotEmpty()) {
                item {
                    SectionCard("Что делать", Icons.Outlined.TaskAlt, Modifier.padding(horizontal = 16.dp)) {
                        c.advice.forEachIndexed { i, a ->
                            Row(verticalAlignment = Alignment.Top) {
                                Box(
                                    Modifier.size(24.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center,
                                ) { Text("${i + 1}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary) }
                                Spacer(Modifier.width(12.dp))
                                Text(a, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 2.dp))
                            }
                            if (i < c.advice.lastIndex) Spacer(Modifier.height(10.dp))
                        }
                        if (c.verdictEnum == Verdict.FRAUD) {
                            Spacer(Modifier.height(14.dp))
                            OutlinedButton(
                                onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:102"))) },
                                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
                            ) { Text("Уже перевели деньги? Позвонить 102") }
                        }
                    }
                }
            }

            // Сравнение ИИ и офлайн-правил
            item {
                SectionCard("ИИ и правила", Icons.Outlined.Psychology, Modifier.padding(horizontal = 16.dp)) {
                    CompareRow("ИИ (Gemini)", if (c.sourceEnum == Source.AI) c.risk else null, Litmus.colors.ai)
                    Spacer(Modifier.height(10.dp))
                    CompareRow("Офлайн-правила", c.offlineRisk, MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(10.dp))
                    val diff = c.risk - c.offlineRisk
                    Text(
                        when {
                            c.sourceEnum != Source.AI -> "Эта проверка выполнена без ИИ. С ИИ анализ учитывает смысл и контекст, а не только ключевые слова."
                            diff >= 25 -> "ИИ увидел угрозу, которую простые правила недооценили: он понимает смысл и контекст, а не только ключевые слова."
                            diff <= -25 -> "ИИ оценил сообщение спокойнее правил: ключевые слова есть, но по смыслу это не похоже на обман."
                            else -> "Оценки ИИ и правил совпадают — результат надёжный."
                        },
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Обратная связь
            item {
                SectionCard("Анализ верный?", Icons.Outlined.ThumbUp, Modifier.padding(horizontal = 16.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FeedbackButton("Да, верно", Icons.Outlined.ThumbUp, c.feedback == 1, Litmus.colors.safe, Modifier.weight(1f)) { vm.setFeedback(1) }
                        FeedbackButton("Ошибся", Icons.Outlined.ThumbDown, c.feedback == -1, Litmus.colors.danger, Modifier.weight(1f)) { vm.setFeedback(-1) }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Отметки попадают в статистику точности ИИ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            if (c.note.isNotBlank()) {
                item {
                    SectionCard("Заметка", Icons.Outlined.EditNote, Modifier.padding(horizontal = 16.dp), trailing = {
                        TextButton(onClick = { noteDialog = true }) { Text("Изменить") }
                    }) { Text(c.note, style = MaterialTheme.typography.bodyMedium) }
                }
            }

            item {
                Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { Exporter.shareText(context, Exporter.shareText(c)) },
                        modifier = Modifier.weight(1f).heightIn(min = 52.dp), shape = RoundedCornerShape(16.dp),
                    ) { Icon(Icons.Outlined.Share, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("Предупредить") }
                    FilledTonalButton(
                        onClick = { scope.launch { Exporter.shareFile(context, Exporter.pdf(context, c), "application/pdf", "Отчёт о проверке") } },
                        modifier = Modifier.weight(1f).heightIn(min = 52.dp), shape = RoundedCornerShape(16.dp),
                    ) { Icon(Icons.Outlined.PictureAsPdf, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text("PDF-отчёт") }
                }
            }
            item {
                Text(
                    fullDate(c.createdAt) + " · оценка носит рекомендательный характер",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars).padding(horizontal = 16.dp),
                )
            }
        }
    }

    if (noteDialog && c != null) NoteDialog(c.note, onDismiss = { noteDialog = false }) { vm.setNote(it); noteDialog = false }
    if (deleteDialog) {
        AlertDialog(
            onDismissRequest = { deleteDialog = false },
            title = { Text("Удалить проверку?") },
            text = { Text("Запись исчезнет из истории и статистики.") },
            confirmButton = { TextButton(onClick = { deleteDialog = false; vm.delete(); onBack() }) { Text("Удалить") } },
            dismissButton = { TextButton(onClick = { deleteDialog = false }) { Text("Отмена") } },
        )
    }
}

/** Подсветка цитат-признаков прямо в тексте сообщения. */
@Composable
private fun highlight(text: String, signs: List<Sign>, focused: Int): AnnotatedString {
    val colors = Litmus.colors
    return buildAnnotatedString {
        append(text)
        signs.forEachIndexed { i, s ->
            if (s.quote.isBlank()) return@forEachIndexed
            var from = 0
            while (true) {
                val idx = text.indexOf(s.quote, from, ignoreCase = true)
                if (idx < 0) break
                val col = colors.severity(s.severity)
                val strong = focused == i
                addStyle(
                    SpanStyle(
                        background = col.copy(alpha = if (strong) 0.55f else 0.2f),
                        fontWeight = if (strong) FontWeight.Bold else FontWeight.SemiBold,
                    ),
                    idx, idx + s.quote.length,
                )
                from = idx + s.quote.length
            }
        }
    }
}

@Composable
private fun SignRow(s: Sign, selected: Boolean, onClick: () -> Unit) {
    val col = Litmus.colors.severity(s.severity)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) col.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().then(if (selected) Modifier.border(1.5.dp, col, RoundedCornerShape(16.dp)) else Modifier),
    ) {
        Row(Modifier.padding(14.dp)) {
            Box(Modifier.width(4.dp).height(40.dp).clip(RoundedCornerShape(2.dp)).background(col))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(s.title, style = MaterialTheme.typography.titleSmall)
                if (s.quote.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text("«${s.quote}»", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = col)
                }
                Spacer(Modifier.height(4.dp))
                Text(s.explanation, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun CompareRow(label: String, value: Int?, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(130.dp))
        Box(Modifier.weight(1f)) { ProgressBar((value ?: 0) / 100f, color) }
        Spacer(Modifier.width(10.dp))
        Text(value?.let { "$it%" } ?: "—", style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(40.dp), textAlign = TextAlign.End)
    }
}

@Composable
private fun FeedbackButton(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, selected: Boolean, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) color.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.then(if (selected) Modifier.border(1.5.dp, color, RoundedCornerShape(14.dp)) else Modifier),
    ) {
        Row(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = if (selected) color else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun NoteDialog(initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Заметка к проверке") },
        text = {
            OutlinedTextField(
                value = text, onValueChange = { text = it.take(500) },
                placeholder = { Text("Например: звонили с номера +7…, сообщил в банк") },
                minLines = 3, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = { TextButton(onClick = { onSave(text) }) { Text("Сохранить") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}
