package kz.lakmus.app.ui.guide

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kz.lakmus.app.ui.appViewModel
import kz.lakmus.app.ui.components.LitmusScanner
import kz.lakmus.app.ui.components.Pill
import kz.lakmus.app.ui.theme.Litmus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreen(onBack: () -> Unit) {
    val vm = appViewModel { QuizViewModel(it) }
    val s by vm.state.collectAsStateWithLifecycle()
    val c = Litmus.colors

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Распознай мошенника") },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Назад") } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        )
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp).windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            // Уровень и счёт
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Уровень", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            (1..3).forEach { lvl ->
                                Box(
                                    Modifier.padding(end = 4.dp).size(22.dp, 8.dp).clip(RoundedCornerShape(4.dp))
                                        .background(if (lvl <= s.level) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(levelTitle(s.level), style = MaterialTheme.typography.titleSmall)
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("${s.correct} / ${s.answered}", style = MaterialTheme.typography.titleLarge)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.LocalFireDepartment, null, tint = c.warn, modifier = Modifier.size(16.dp))
                            Text("серия ${s.streak}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            AnimatedVisibility(s.levelMessage != null) {
                Text(
                    s.levelMessage.orEmpty(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }

            Spacer(Modifier.height(18.dp))

            AnimatedContent(
                targetState = s.item to s.loading,
                transitionSpec = { (fadeIn() + slideInVertically { it / 8 }) togetherWith fadeOut() },
                label = "q",
            ) { (item, loading) ->
                if (loading || item == null) {
                    Column(Modifier.fillMaxWidth().heightIn(min = 220.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        LitmusScanner()
                        Spacer(Modifier.height(14.dp))
                        Text(if (s.aiMode) "ИИ придумывает сообщение…" else "Готовлю задание…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Вам пришло сообщение:", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                            if (item.aiGenerated) Pill("Создано ИИ", c.ai, c.aiContainer, Icons.Outlined.AutoAwesome)
                        }
                        Spacer(Modifier.height(10.dp))
                        // «Пузырь» сообщения в стиле мессенджера
                        Surface(
                            shape = RoundedCornerShape(topStart = 6.dp, topEnd = 22.dp, bottomEnd = 22.dp, bottomStart = 22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Text(item.text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(16.dp))
                        }
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            val answered = s.answer != null
            if (!answered) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AnswerButton("🚩 Мошенник", c.danger, Modifier.weight(1f), enabled = !s.loading && s.item != null) { vm.answer(true) }
                    AnswerButton("✅ Безопасно", c.safe, Modifier.weight(1f), enabled = !s.loading && s.item != null) { vm.answer(false) }
                }
            }

            AnimatedVisibility(answered, enter = fadeIn() + slideInVertically { it / 4 }) {
                val right = s.answer == s.item?.isScam
                val col = if (right) c.safe else c.danger
                Column {
                    Surface(shape = RoundedCornerShape(20.dp), color = if (right) c.safeContainer else c.dangerContainer) {
                        Column(Modifier.fillMaxWidth().padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(if (right) Icons.Outlined.CheckCircle else Icons.Outlined.Cancel, null, tint = col)
                                Spacer(Modifier.width(8.dp))
                                Text(if (right) "Верно!" else "Ошибка", style = MaterialTheme.typography.titleLarge, color = col)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Это " + if (s.item?.isScam == true) "мошенническое сообщение." else "безопасное сообщение.",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(s.item?.explanation.orEmpty(), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = vm::next,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(vertical = 16.dp),
                    ) { Text("Следующее сообщение") }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

private fun levelTitle(l: Int) = when (l) { 1 -> "Лёгкий"; 2 -> "Средний"; else -> "Сложный" }

@Composable
private fun AnswerButton(text: String, color: Color, modifier: Modifier, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick, enabled = enabled,
        shape = RoundedCornerShape(18.dp),
        color = color.copy(alpha = 0.14f),
        modifier = modifier,
    ) {
        Box(Modifier.padding(vertical = 20.dp), contentAlignment = Alignment.Center) {
            Text(text, style = MaterialTheme.typography.titleMedium, color = color)
        }
    }
}
