package kz.lakmus.app.ui.guide

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.ShieldMoon
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import kz.lakmus.app.content.HELP_CONTACTS
import kz.lakmus.app.content.SCHEME_GUIDE
import kz.lakmus.app.content.SchemeGuide
import kz.lakmus.app.ui.icon
import kz.lakmus.app.ui.theme.Litmus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuideScreen(openQuiz: () -> Unit) {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Справочник") },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
        )
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Мини-тест
            item {
                val c = Litmus.colors
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF7B5CF0), Color(0xFF4A2FB8))))
                        .padding(20.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Quiz, null, tint = Color.White)
                            Spacer(Modifier.width(8.dp))
                            Text("Мини-тест", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.85f))
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Распознай мошенника", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Сообщения подбираются под ваш уровень, а ИИ придумывает новые задания и объясняет ответы.",
                            style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f),
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = openQuiz,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF4A2FB8)),
                            shape = RoundedCornerShape(14.dp),
                        ) { Text("Начать тест") }
                    }
                    Row(Modifier.align(Alignment.TopEnd)) {
                        listOf(c.safe, c.warn, c.danger).forEach {
                            Box(Modifier.padding(start = 4.dp).size(10.dp, 30.dp).clip(RoundedCornerShape(4.dp)).background(it))
                        }
                    }
                }
            }

            // Помощь
            item {
                Surface(shape = RoundedCornerShape(22.dp), color = Litmus.colors.dangerContainer) {
                    Column(Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.HealthAndSafety, null, tint = Litmus.colors.danger)
                            Spacer(Modifier.width(8.dp))
                            Text("Если вы уже перевели деньги", style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(Modifier.height(10.dp))
                        HELP_CONTACTS.forEach { h ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(h.title + (h.phone?.let { " · $it" } ?: ""), style = MaterialTheme.typography.titleSmall)
                                    Text(h.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (h.phone != null) {
                                    FilledTonalIconButton(onClick = {
                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${h.phone}")))
                                    }) { Icon(Icons.Outlined.Call, "Позвонить") }
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Сохраните переписку и скриншоты — они пригодятся для заявления.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item {
                Row(Modifier.padding(top = 6.dp, start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.ShieldMoon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Схемы мошенничества", style = MaterialTheme.typography.titleMedium)
                }
            }
            items(SCHEME_GUIDE) { g -> SchemeCard(g) }
        }
    }
}

@Composable
private fun SchemeCard(g: SchemeGuide) {
    var open by rememberSaveable(g.scheme) { mutableStateOf(false) }
    val rot by animateFloatAsState(if (open) 180f else 0f, label = "rot")
    Surface(
        onClick = { open = !open },
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(42.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) { Icon(g.scheme.icon(), null, tint = MaterialTheme.colorScheme.primary) }
                Spacer(Modifier.width(12.dp))
                Text(g.scheme.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Icon(Icons.Outlined.ExpandMore, null, modifier = Modifier.rotate(rot))
            }
            AnimatedVisibility(open) {
                Column(Modifier.padding(top = 12.dp)) {
                    Text(g.description, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(12.dp)
                    ) {
                        Icon(Icons.Outlined.FormatQuote, null, tint = Litmus.colors.danger, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(g.example, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Как защититься", style = MaterialTheme.typography.labelLarge, color = Litmus.colors.safe)
                    g.protect.forEach {
                        Row(Modifier.padding(top = 4.dp)) {
                            Text("✓", color = Litmus.colors.safe, style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.width(8.dp))
                            Text(it, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}
