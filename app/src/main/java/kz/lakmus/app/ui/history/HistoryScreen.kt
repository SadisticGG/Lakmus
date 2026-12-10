package kz.lakmus.app.ui.history

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import kz.lakmus.app.data.CheckEntity
import kz.lakmus.app.data.Scheme
import kz.lakmus.app.data.Source
import kz.lakmus.app.data.Verdict
import kz.lakmus.app.export.Exporter
import kz.lakmus.app.ui.appViewModel
import kz.lakmus.app.ui.components.EmptyState
import kz.lakmus.app.ui.friendlyDate
import kz.lakmus.app.ui.icon
import kz.lakmus.app.ui.theme.Litmus

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HistoryScreen(openResult: (Long) -> Unit) {
    val vm = appViewModel { HistoryViewModel(it) }
    val ui by vm.ui.collectAsStateWithLifecycle()
    val total by vm.total.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var clearDialog by remember { mutableStateOf(false) }
    var schemeMenu by remember { mutableStateOf(false) }
    val selecting = ui.selected.isNotEmpty()

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopAppBar(
                title = { Text(if (selecting) "Выбрано: ${ui.selected.size}" else "История") },
                navigationIcon = {
                    if (selecting) IconButton(onClick = vm::clearSelection) { Icon(Icons.Outlined.Close, "Отменить выбор") }
                },
                actions = {
                    if (selecting) {
                        IconButton(onClick = vm::deleteSelected) { Icon(Icons.Outlined.Delete, "Удалить выбранные") }
                    } else if (total > 0) {
                        IconButton(onClick = { scope.launch { Exporter.shareFile(context, vm.exportCsv(context), "text/csv", "Экспорт истории") } }) {
                            Icon(Icons.Outlined.TableChart, "Экспорт CSV")
                        }
                        IconButton(onClick = { clearDialog = true }) { Icon(Icons.Outlined.DeleteSweep, "Очистить историю") }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )

            if (total < 0) return@Column
            if (total == 0) {
                EmptyState(
                    Icons.Outlined.History, "История пуста",
                    "Здесь появятся все проверенные сообщения. Проверьте первое на вкладке «Проверка».",
                    Modifier.fillMaxSize(),
                )
                return@Column
            }

            // Поиск
            TextField(
                value = ui.query, onValueChange = vm::setQuery,
                placeholder = { Text("Поиск по тексту и заметкам", maxLines = 1) },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                trailingIcon = { if (ui.query.isNotEmpty()) IconButton(onClick = { vm.setQuery("") }) { Icon(Icons.Outlined.Close, "Очистить") } },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = TextFieldDefaults.colors(
                    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            )

            // Фильтры и сортировка
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        selected = true, onClick = vm::toggleSort,
                        label = { Text(if (ui.sort == HistorySort.NEW) "Сначала новые" else "Сначала опасные") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Sort, null, Modifier.size(18.dp)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primaryContainer),
                    )
                }
                items(Verdict.entries.reversed()) { v ->
                    val col = Litmus.colors.of(v)
                    FilterChip(
                        selected = v in ui.verdicts, onClick = { vm.toggleVerdict(v) },
                        label = { Text(v.title) },
                        leadingIcon = { Box(Modifier.size(10.dp).clip(CircleShape).background(col)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Litmus.colors.containerOf(v)),
                    )
                }
                item {
                    FilterChip(
                        selected = ui.favorites, onClick = vm::toggleFavorites,
                        label = { Text("Избранное") },
                        leadingIcon = { Icon(Icons.Outlined.Star, null, Modifier.size(18.dp)) },
                    )
                }
                item {
                    Box {
                        FilterChip(
                            selected = ui.scheme != null, onClick = { schemeMenu = true },
                            label = { Text(ui.scheme?.short ?: "Тип схемы") },
                            leadingIcon = ui.scheme?.let { s -> { Icon(s.icon(), null, Modifier.size(18.dp)) } },
                        )
                        DropdownMenu(schemeMenu, onDismissRequest = { schemeMenu = false }) {
                            DropdownMenuItem(text = { Text("Все схемы") }, onClick = { vm.setScheme(null); schemeMenu = false })
                            Scheme.real.forEach { s ->
                                DropdownMenuItem(
                                    text = { Text(s.title) },
                                    leadingIcon = { Icon(s.icon(), null) },
                                    onClick = { vm.setScheme(s); schemeMenu = false },
                                )
                            }
                        }
                    }
                }
            }

            if (ui.items.isEmpty()) {
                EmptyState(Icons.Outlined.SearchOff, "Ничего не найдено", "Измените запрос или сбросьте фильтры", Modifier.fillMaxSize()) {
                    TextButton(onClick = vm::resetFilters) { Text("Сбросить фильтры") }
                }
                return@Column
            }

            Text(
                "Найдено: ${ui.items.size}" + if (!selecting) " · удерживайте для выбора, смахните для удаления" else "",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp),
            )

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(ui.items, key = { it.id }) { c ->
                    val dismiss = rememberSwipeToDismissBoxState(confirmValueChange = { value ->
                        if (value == SwipeToDismissBoxValue.EndToStart) {
                            vm.hide(c.id)
                            scope.launch {
                                val r = snackbar.showSnackbar("Проверка удалена", actionLabel = "Вернуть", withDismissAction = true)
                                if (r == SnackbarResult.ActionPerformed) vm.unhide(c.id) else vm.deleteNow(c.id)
                            }
                            true
                        } else false
                    })
                    SwipeToDismissBox(
                        state = dismiss,
                        enableDismissFromStartToEnd = false,
                        enableDismissFromEndToStart = !selecting,
                        backgroundContent = {
                            Box(
                                Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp)).background(Litmus.colors.danger).padding(horizontal = 24.dp),
                                contentAlignment = Alignment.CenterEnd,
                            ) { Icon(Icons.Outlined.Delete, "Удалить", tint = Color.White) }
                        },
                        modifier = Modifier.animateItem(),
                    ) {
                        HistoryItem(
                            c, selected = c.id in ui.selected,
                            onClick = { if (selecting) vm.toggleSelect(c.id) else openResult(c.id) },
                            onLongClick = { vm.toggleSelect(c.id) },
                        )
                    }
                }
            }
        }

        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }

    if (clearDialog) {
        AlertDialog(
            onDismissRequest = { clearDialog = false },
            title = { Text("Очистить историю?") },
            text = { Text("Будут удалены все проверки ($total). Статистика обнулится. Это действие нельзя отменить.") },
            confirmButton = { TextButton(onClick = { vm.clearAll(); clearDialog = false }) { Text("Очистить", color = Litmus.colors.danger) } },
            dismissButton = { TextButton(onClick = { clearDialog = false }) { Text("Отмена") } },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HistoryItem(c: CheckEntity, selected: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    val col = Litmus.colors.of(c.verdictEnum)
    val bg by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow, label = "bg",
    )
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = bg,
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .then(if (selected) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(20.dp)) else Modifier),
    ) {
        Row(Modifier.padding(14.dp)) {
            Box(
                Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(Litmus.colors.containerOf(c.verdictEnum)),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) Icon(Icons.Outlined.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                else Text("${c.risk}", style = MaterialTheme.typography.titleMedium, color = col)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(c.verdictEnum.title, style = MaterialTheme.typography.titleSmall, color = col)
                    if (c.schemeEnum != Scheme.NONE) {
                        Text(" · ${c.schemeEnum.short}", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    }
                    Spacer(Modifier.weight(1f))
                    if (c.favorite) Icon(Icons.Outlined.Star, null, tint = Litmus.colors.warn, modifier = Modifier.size(16.dp))
                    if (c.imagePath != null) Icon(Icons.Outlined.Image, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp).size(16.dp))
                    if (c.sourceEnum == Source.AI) Icon(Icons.Outlined.AutoAwesome, null, tint = Litmus.colors.ai, modifier = Modifier.padding(start = 4.dp).size(16.dp))
                }
                Spacer(Modifier.height(2.dp))
                Text(c.text, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Text(
                    friendlyDate(c.createdAt) + if (c.note.isNotBlank()) " · 📝 ${c.note}" else "",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
