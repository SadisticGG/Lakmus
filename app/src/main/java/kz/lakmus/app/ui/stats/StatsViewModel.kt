package kz.lakmus.app.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kz.lakmus.app.LakmusApp
import kz.lakmus.app.data.CheckEntity
import kz.lakmus.app.data.Scheme
import kz.lakmus.app.data.Source
import kz.lakmus.app.data.Verdict
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class DayStat(val label: String, val safe: Int, val suspicious: Int, val fraud: Int) {
    val total get() = safe + suspicious + fraud
}

data class Stats(
    val total: Int,
    val byVerdict: Map<Verdict, Int>,
    val bySchemes: List<Pair<Scheme, Int>>,
    val week: List<DayStat>,
    val aiCount: Int,
    val feedbackTotal: Int,
    val feedbackCorrect: Int,
    val aiOnlyThreats: Int,
    val rulesFalseAlarms: Int,
    val avgAiRisk: Int,
    val avgRulesRisk: Int,
    val languages: List<Pair<String, Int>>,
)

class StatsViewModel(app: LakmusApp) : ViewModel() {
    val stats = app.repository.all.map(::compute).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private fun compute(all: List<CheckEntity>): Stats {
        val byVerdict = Verdict.entries.associateWith { v -> all.count { it.verdictEnum == v } }
        val schemes = all.filter { it.schemeEnum != Scheme.NONE }
            .groupingBy { it.schemeEnum }.eachCount()
            .toList().sortedByDescending { it.second }

        val dayFmt = SimpleDateFormat("EE", Locale("ru"))
        val week = (6 downTo 0).map { back ->
            val start = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                add(Calendar.DAY_OF_YEAR, -back)
            }
            val from = start.timeInMillis
            val to = from + 24 * 3600 * 1000L
            val day = all.filter { it.createdAt in from until to }
            DayStat(
                label = if (back == 0) "сег." else dayFmt.format(start.time).trimEnd('.'),
                safe = day.count { it.verdictEnum == Verdict.SAFE },
                suspicious = day.count { it.verdictEnum == Verdict.SUSPICIOUS },
                fraud = day.count { it.verdictEnum == Verdict.FRAUD },
            )
        }

        val ai = all.filter { it.sourceEnum == Source.AI }
        val marked = all.filter { it.feedback != 0 }
        return Stats(
            total = all.size,
            byVerdict = byVerdict,
            bySchemes = schemes,
            week = week,
            aiCount = ai.size,
            feedbackTotal = marked.size,
            feedbackCorrect = marked.count { it.feedback == 1 },
            aiOnlyThreats = ai.count { it.risk >= 30 && it.offlineRisk < 30 },
            rulesFalseAlarms = ai.count { it.risk < 30 && it.offlineRisk >= 30 },
            avgAiRisk = if (ai.isEmpty()) 0 else ai.map { it.risk }.average().toInt(),
            avgRulesRisk = if (ai.isEmpty()) 0 else ai.map { it.offlineRisk }.average().toInt(),
            languages = all.groupingBy { it.language }.eachCount().toList().sortedByDescending { it.second },
        )
    }
}
