package kz.lakmus.app.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kz.lakmus.app.data.Verdict
import kz.lakmus.app.ui.theme.Litmus
import kz.lakmus.app.ui.theme.MonoNumber

/** Фирменная лакмусовая полоска (логотип). */
@Composable
fun LitmusStrip(modifier: Modifier = Modifier, width: Dp = 14.dp, height: Dp = 44.dp) {
    val c = Litmus.colors
    Column(
        modifier
            .size(width, height)
            .clip(RoundedCornerShape(width / 3))
    ) {
        Box(Modifier.weight(1f).fillMaxWidth().background(c.safe))
        Box(Modifier.weight(1f).fillMaxWidth().background(c.warn))
        Box(Modifier.weight(1f).fillMaxWidth().background(c.danger))
    }
}

/** Анимированная полоска на время анализа: «бумажка впитывает» цвета. */
@Composable
fun LitmusScanner(modifier: Modifier = Modifier) {
    val c = Litmus.colors
    val t = rememberInfiniteTransition(label = "scan")
    val p by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart), label = "p")
    Canvas(modifier.size(220.dp, 18.dp)) {
        val r = CornerRadius(size.height / 2)
        drawRoundRect(Color.Gray.copy(alpha = 0.15f), cornerRadius = r)
        val brush = Brush.horizontalGradient(
            listOf(c.safe, c.warn, c.danger, c.warn, c.safe),
            startX = -size.width + p * size.width * 2,
            endX = p * size.width * 2,
        )
        drawRoundRect(brush, cornerRadius = r)
    }
}

/** Полукруглая шкала риска 0–100 с анимацией. */
@Composable
fun RiskGauge(risk: Int, verdict: Verdict, modifier: Modifier = Modifier, size: Dp = 210.dp) {
    val c = Litmus.colors
    val anim = remember(risk) { Animatable(0f) }
    LaunchedEffect(risk) { anim.animateTo(risk / 100f, tween(1100, easing = FastOutSlowInEasing)) }
    val track = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    Box(modifier.size(size, size * 0.62f), contentAlignment = Alignment.BottomCenter) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 18.dp.toPx()
            val diameter = this.size.width - stroke
            val topLeft = Offset(stroke / 2, stroke / 2)
            val arcSize = Size(diameter, diameter)
            drawArc(track, 180f, 180f, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            val brush = Brush.sweepGradient(
                0f to c.danger, 0.5f to c.safe, 0.62f to c.safe, 0.75f to c.warn, 1f to c.danger,
                center = Offset(this.size.width / 2, stroke / 2 + diameter / 2),
            )
            drawArc(brush, 180f, 180f * anim.value.coerceAtLeast(0.005f), false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(bottom = 2.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text("${(anim.value * 100).toInt()}", style = MonoNumber.copy(fontSize = 52.sp), color = c.of(verdict))
                Text("%", style = MonoNumber.copy(fontSize = 22.sp), color = c.of(verdict), modifier = Modifier.padding(bottom = 10.dp))
            }
            Text("риск мошенничества", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Карточка-секция с заголовком. */
@Composable
fun SectionCard(
    title: String? = null,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(Modifier.padding(18.dp)) {
            if (title != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (icon != null) {
                        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    trailing?.invoke()
                }
                Spacer(Modifier.height(12.dp))
            }
            content()
        }
    }
}

/** Маленькая «таблетка» с цветом. */
@Composable
fun Pill(text: String, color: Color, container: Color, icon: ImageVector? = null, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(container)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = color, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(text, color = color, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun VerdictDot(verdict: Verdict, size: Dp = 10.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(Litmus.colors.of(verdict)))
}

/** Пустое состояние экрана. */
@Composable
fun EmptyState(icon: ImageVector, title: String, text: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Column(
        modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.size(84.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp)) }
        Spacer(Modifier.height(18.dp))
        Text(title, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(6.dp))
        Text(
            text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        if (action != null) {
            Spacer(Modifier.height(18.dp)); action()
        }
    }
}

/** Картинка из файла (скриншот). */
@Composable
fun FileImage(path: String, modifier: Modifier = Modifier, contentScale: ContentScale = ContentScale.Crop) {
    val bmp by produceState<ImageBitmap?>(null, path) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val o = BitmapFactory.Options().apply { inSampleSize = 2 }
                BitmapFactory.decodeFile(path, o)?.asImageBitmap()
            }.getOrNull()
        }
    }
    bmp?.let { Image(it, null, modifier, contentScale = contentScale) }
        ?: Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant))
}

/** Горизонтальная полоса-прогресс (для статистики и сравнения). */
@Composable
fun ProgressBar(fraction: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 10.dp) {
    val anim = remember(fraction) { Animatable(0f) }
    LaunchedEffect(fraction) { anim.animateTo(fraction.coerceIn(0f, 1f), tween(800)) }
    Box(
        modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f))
    ) {
        Box(Modifier.fillMaxWidth(anim.value).height(height).clip(RoundedCornerShape(50)).background(color))
    }
}
