package kz.lakmus.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Password
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Work
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kz.lakmus.app.LakmusApp
import kz.lakmus.app.data.Scheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun app(): LakmusApp = LocalContext.current.applicationContext as LakmusApp

/** ViewModel с доступом к контейнеру зависимостей. */
@Composable
inline fun <reified VM : ViewModel> appViewModel(key: String? = null, crossinline create: (LakmusApp) -> VM): VM {
    val a = app()
    return viewModel(key = key, factory = viewModelFactory { initializer { create(a) } })
}

fun Scheme.icon(): ImageVector = when (this) {
    Scheme.BANK_SECURITY -> Icons.Outlined.AccountBalance
    Scheme.SMS_CODE -> Icons.Outlined.Password
    Scheme.RELATIVE -> Icons.Outlined.FamilyRestroom
    Scheme.PRIZE -> Icons.Outlined.CardGiftcard
    Scheme.PHISHING -> Icons.Outlined.Link
    Scheme.INVESTMENT -> Icons.Outlined.TrendingUp
    Scheme.JOB -> Icons.Outlined.Work
    Scheme.MARKETPLACE -> Icons.Outlined.ShoppingBag
    Scheme.GOV -> Icons.Outlined.Gavel
    Scheme.DELIVERY -> Icons.Outlined.LocalShipping
    Scheme.OTHER -> Icons.Outlined.HelpOutline
    Scheme.NONE -> Icons.Outlined.CheckCircle
}

private val timeFmt = SimpleDateFormat("HH:mm", Locale("ru"))
private val dateFmt = SimpleDateFormat("d MMM, HH:mm", Locale("ru"))
private val fullFmt = SimpleDateFormat("d MMMM yyyy, HH:mm", Locale("ru"))

/** «Сегодня, 14:05», «Вчера, 09:12» или «3 дек, 18:40». */
fun friendlyDate(ts: Long): String {
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { timeInMillis = ts }
    val sameYear = now.get(Calendar.YEAR) == then.get(Calendar.YEAR)
    val dayDiff = now.get(Calendar.DAY_OF_YEAR) - then.get(Calendar.DAY_OF_YEAR)
    return when {
        sameYear && dayDiff == 0 -> "Сегодня, " + timeFmt.format(Date(ts))
        sameYear && dayDiff == 1 -> "Вчера, " + timeFmt.format(Date(ts))
        else -> dateFmt.format(Date(ts))
    }
}

fun fullDate(ts: Long): String = fullFmt.format(Date(ts))

fun languageTitle(code: String) = when (code) {
    "kk" -> "Казахский"
    "mixed" -> "Рус + каз"
    "other" -> "Другой язык"
    else -> "Русский"
}
