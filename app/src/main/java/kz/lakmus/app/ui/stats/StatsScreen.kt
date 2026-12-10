package kz.lakmus.app.ui.stats

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kz.lakmus.app.data.Verdict
import kz.lakmus.app.ui.appViewModel
import kz.lakmus.app.ui.components.EmptyState
import kz.lakmus.app.ui.components.ProgressBar
import kz.lakmus.app.ui.components.SectionCard
import kz.lakmus.app.ui.languageTitle
import kz.lakmus.app.ui.theme.Litmus
import kz.lakmus.app.ui.theme.MonoNumber

/** Палитра для диаграммы схем. */
private val schemePalette = listOf(
    Color(0xFF6C4BE0), Color(0xFFE5484D), Color(0xFFE0A000), Color(0xFF1FA463), Color(0xFF2F7CF6),
    Color(0xFFD9488F), Color(0xFF12A4B5), Color(0xFF8A6D3B), Color(0xFF7F8C9A), Color(0xFFB45AE6), Color(0xFF555555),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(openCheck: () -> Unit) {
    val vm = appViewModel { StatsViewModel(it) }
    val st by vm.stats.collectAsStateWithLifecycle()
    val s = st

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Статистика") },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        )
        if (s == null) return@Column
        if (s.total == 0) {
            EmptyState(
                Icons.Outlined.Insights, "Пока нет данных",
                "Проверьте несколько сообщений — здесь появятся диаграммы по схемам, дням и точности ИИ.",
                Modifier.fillMaxSize(),
            ) { Button(onClick = openCheck) { Text("Проверить сообщение") } }
            return@Column
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Ключевые числа
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("Проверок", s.total.toString(), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    StatTile("Опасных", s.byVerdict[Verdict.FRAUD].toString(), Litmus.colors.danger, Modifier.weight(1f))
                    StatTile("Подозрит.", s.byVerdict[Verdict.SUSPICIOUS].toString(), Litmus.colors.warn, Modifier.weight(1f))
                }
            }

            // Распределение по вердиктам
            item {
                SectionCard("Итоги проверок", Icons.Outlined.BarChart) {
                    Row(Modifier.fillMaxWidth().height(18.dp).clip(RoundedCornerShape(50))) {
                        Verdict.entries.forEach { v ->
                            val n = s.byVerdict[v] ?: 0
                            if (n > 0) Box(Modifier.weight(n.toFloat()).fillMaxHeight().background(Litmus.colors.of(v)))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Verdict.entries.forEach { v ->
                        val n = s.byVerdict[v] ?: 0
                        LegendRow(Litmus.colors.of(v), v.title, "$n · ${pct(n, s.total)}")
                    }
                }
            }

            // Схемы — кольцевая диаграмма
            if (s.bySchemes.isNotEmpty()) {
                item {
                    SectionCard("Типы схем", Icons.Outlined.DonutLarge) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Donut(s.bySchemes.map { it.second.toFloat() }, Modifier.size(130.dp), centerText = s.bySchemes.sumOf { it.second }.toString())
                            Spacer(Modifier.width(18.dp))
                            Column(Modifier.weight(1f)) {
                                s.bySchemes.forEachIndexed { i, (scheme, n) ->
                                    LegendRow(schemePalette[i % schemePalette.size], scheme.short, n.toString())
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Чаще всего: «${s.bySchemes.first().first.title}»",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Неделя по дням
            item {
                SectionCard("Последние 7 дней", Icons.Outlined.CalendarMonth) {
                    WeekChart(s.week)
                }
            }

            // ИИ
            item {
                SectionCard("Работа ИИ", Icons.Outlined.AutoAwesome) {
                    LegendRow(Litmus.colors.ai, "Проверено ИИ", "${s.aiCount} из ${s.total}")
                    Spacer(Modifier.height(6.dp))
                    ProgressBar(s.aiCount / s.total.toFloat(), Litmus.colors.ai)
                    Spacer(Modifier.height(16.dp))
                    if (s.feedbackTotal > 0) {
                        LegendRow(Litmus.colors.safe, "Точность по отметкам пользователя", pct(s.feedbackCorrect, s.feedbackTotal))
                        Spacer(Modifier.height(6.dp))
                        ProgressBar(s.feedbackCorrect / s.feedbackTotal.toFloat(), Litmus.colors.safe)
                        Text(
                            "Верно: ${s.feedbackCorrect}, ошибок: ${s.feedbackTotal - s.feedbackCorrect}",
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    } else {
                        Text(
                            "Отмечайте «Анализ верный?» на экране результата — здесь появится точность ИИ.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // ИИ против правил
            if (s.aiCount > 0) {
                item {
                    SectionCard("ИИ против офлайн-правил", Icons.Outlined.Psychology) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MiniStat("ИИ нашёл угрозу,\nправила — нет", s.aiOnlyThreats.toString(), Litmus.colors.ai, Modifier.weight(1f))
                            MiniStat("Правила подняли\nложную тревогу", s.rulesFalseAlarms.toString(), Litmus.colors.warn, Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(12.dp))
                        LegendRow(Litmus.colors.ai, "Средний риск по ИИ", "${s.avgAiRisk}%")
                        LegendRow(MaterialTheme.colorScheme.onSurfaceVariant, "Средний риск по правилам", "${s.avgRulesRisk}%")
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "ИИ понимает смысл сообщения, поэтому находит обман без «ключевых слов» и не пугается безобидных фраз.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Языки
            item {
                SectionCard("Языки сообщений", Icons.Outlined.Language) {
                    s.languages.forEach { (code, n) ->
                        LegendRow(MaterialTheme.colorScheme.primary, languageTitle(code), "$n · ${pct(n, s.total)}")
                    }
                }
            }
        }
    }
}

private fun pct(n: Int, total: Int) = if (total == 0) "0%" else "${Math.round(n * 100f / total)}%"

@Composable
private fun StatTile(label: String, value: String, color: Color, modifier: Modifier) {
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = modifier) {
        Column(Modifier.padding(14.dp)) {
            Text(value, style = MaterialTheme.typography.headlineMedium.merge(MonoNumber), color = color)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, color: Color, modifier: Modifier) {
    Surface(shape = RoundedCornerShape(16.dp), color = color.copy(alpha = 0.1f), modifier = modifier) {
        Column(Modifier.padding(12.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall.merge(MonoNumber), color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun LegendRow(color: Color, label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.labelLarge)
    }
}

/** Кольцевая диаграмма с анимацией. */
@Composable
private fun Donut(values: List<Float>, modifier: Modifier, centerText: String) {
    val total = values.sum().coerceAtLeast(1f)
    val anim = remember(values) { Animatable(0f) }
    LaunchedEffect(values) { anim.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 20.dp.toPx()
            val d = size.minDimension - stroke
            val tl = Offset((size.width - d) / 2, (size.height - d) / 2)
            var start = -90f
            values.forEachIndexed { i, v ->
                val sweep = 360f * v / total * anim.value
                drawArc(schemePalette[i % schemePalette.size], start, (sweep - 2f).coerceAtLeast(0.5f), false, tl, Size(d, d), style = Stroke(stroke, cap = StrokeCap.Butt))
                start += sweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(centerText, style = MaterialTheme.typography.headlineSmall.merge(MonoNumber))
            Text("угроз", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Столбики по дням недели, разбитые по вердиктам. */
@Composable
private fun WeekChart(week: List<DayStat>) {
    val max = week.maxOf { it.total }.coerceAtLeast(1)
    val anim = remember(week) { Animatable(0f) }
    LaunchedEffect(week) { anim.animateTo(1f, tween(800, easing = FastOutSlowInEasing)) }
    val colors = Litmus.colors
    val grid = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
    Column {
        Canvas(Modifier.fillMaxWidth().height(140.dp)) {
            val slot = size.width / week.size
            val barW = slot * 0.5f
            for (g in 1..3) {
                val y = size.height * g / 4
                drawLine(grid, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
            }
            week.forEachIndexed { i, d ->
                val x = slot * i + (slot - barW) / 2
                var y = size.height
                listOf(d.safe to colors.safe, d.suspicious to colors.warn, d.fraud to colors.danger).forEach { (n, col) ->
                    if (n > 0) {
                        val h = size.height * n / max * anim.value
                        drawRoundRect(col, Offset(x, y - h), Size(barW, h), CornerRadius(6.dp.toPx()))
                        y -= h + 2.dp.toPx()
                    }
                }
                if (d.total == 0) drawRoundRect(grid, Offset(x, size.height - 4.dp.toPx()), Size(barW, 4.dp.toPx()), CornerRadius(2.dp.toPx()))
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth()) {
            week.forEach { d ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(d.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                    if (d.total > 0) Text(d.total.toString(), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
