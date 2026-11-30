package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.AbdominalComfortStatus
import com.example.domain.StudentProfile
import com.example.domain.WorkoutGenerator
import com.example.domain.WorkoutSessionLog
import com.example.ui.components.ChoicePill
import com.example.ui.components.EmptyState
import com.example.ui.components.Panel
import com.example.ui.components.PanelDivider
import com.example.ui.components.ScreenGutter
import com.example.ui.components.ScreenTitle
import com.example.ui.components.SectionHeading
import com.example.ui.components.StatFigure
import com.example.ui.theme.ClinicalSage
import com.example.ui.theme.MeasureStyle
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.OnAmberSoft
import com.example.ui.theme.SoftLinen
import com.example.ui.theme.TherapeuticAmber
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val Brazil: Locale = Locale.forLanguageTag("pt-BR")

private data class LoadTrend(val name: String, val loads: List<Double>)

private fun weekStart(date: Date): Long {
    val calendar = Calendar.getInstance(Brazil)
    calendar.time = date
    calendar.firstDayOfWeek = Calendar.MONDAY
    calendar.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
    calendar.set(Calendar.HOUR_OF_DAY, 0)
    calendar.set(Calendar.MINUTE, 0)
    calendar.set(Calendar.SECOND, 0)
    calendar.set(Calendar.MILLISECOND, 0)
    return calendar.timeInMillis
}

@Composable
fun HistoryScreen(
    sessions: List<WorkoutSessionLog>,
    activeProfile: StudentProfile?,
    modifier: Modifier = Modifier,
    now: Date = Date()
) {
    var onlyActive by remember { mutableStateOf(true) }

    val filtered = remember(sessions, activeProfile?.id, onlyActive) {
        if (onlyActive && activeProfile != null) sessions.filter { it.profileId == activeProfile.id } else sessions
    }
    val thisWeek = remember(now) { weekStart(now) }
    val weekCounts = remember(filtered, thisWeek) {
        val week = 7L * 24 * 60 * 60 * 1000
        (7 downTo 0).map { back ->
            val start = thisWeek - back * week
            filtered.count { session ->
                val at = session.createdAt?.toDate() ?: return@count false
                weekStart(at) == start
            }
        }
    }
    val trends = remember(filtered) {
        filtered
            .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
            .flatMap { session -> session.exerciseLogs.filter { it.maxLoadKg > 0.0 } }
            .groupBy { it.libraryId.ifBlank { it.exerciseName } }
            .map { (_, logs) -> LoadTrend(logs.last().exerciseName, logs.map { it.maxLoadKg }) }
            .filter { it.loads.size >= 2 }
            .sortedByDescending { it.loads.size }
            .take(6)
    }
    val dateFormat = remember { SimpleDateFormat("EEE, d 'de' MMM", Brazil) }
    val numberFormat = remember { NumberFormat.getIntegerInstance(Brazil) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = ScreenGutter, end = ScreenGutter, top = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "title") { ScreenTitle(title = "Histórico") }

        if (activeProfile != null) {
            item(key = "filter") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoicePill(
                        label = activeProfile.firstName,
                        selected = onlyActive,
                        onClick = { onlyActive = true },
                        modifier = Modifier.testTag("history_filter_active")
                    )
                    ChoicePill(
                        label = "Todos",
                        selected = !onlyActive,
                        onClick = { onlyActive = false },
                        modifier = Modifier.testTag("history_filter_all")
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item(key = "empty") {
                Panel {
                    EmptyState(
                        title = "Nenhum treino registrado",
                        body = "Quando você concluir as séries e tocar em Finalizar treino, a sessão aparece aqui com tempo, séries e cargas."
                    )
                }
            }
        } else {
            item(key = "summary") {
                Panel(modifier = Modifier.testTag("history_summary")) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatFigure(
                            value = "${filtered.size}",
                            label = if (filtered.size == 1) "treino feito" else "treinos feitos",
                            modifier = Modifier.weight(1f)
                        )
                        StatFigure(
                            value = "${weekCounts.last()}",
                            label = "nesta semana",
                            modifier = Modifier.weight(1f)
                        )
                        StatFigure(
                            value = numberFormat.format(filtered.sumOf { it.totalVolumeKg }.toLong()),
                            label = "kg levantados",
                            modifier = Modifier.weight(1.2f)
                        )
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                    Text("Treinos por semana", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(10.dp))
                    WeekBars(counts = weekCounts)
                }
            }

            if (trends.isNotEmpty()) {
                item(key = "trend_heading") { SectionHeading("Evolução de carga") }
                item(key = "trends") {
                    Panel {
                        trends.forEachIndexed { index, trend ->
                            if (index > 0) {
                                Spacer(modifier = Modifier.height(12.dp))
                                PanelDivider()
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                            TrendRow(trend)
                        }
                    }
                }
            }

            item(key = "sessions_heading") { SectionHeading("Sessões") }
            items(filtered, key = { it.id.ifBlank { "${it.workoutId}_${it.createdAt?.seconds}" } }) { session ->
                SessionRow(
                    session = session,
                    dateLabel = session.createdAt?.toDate()?.let { dateFormat.format(it) } ?: "Agora há pouco",
                    volumeLabel = numberFormat.format(session.totalVolumeKg.toLong())
                )
            }
        }
    }
}

@Composable
private fun WeekBars(counts: List<Int>) {
    val peak = (counts.maxOrNull() ?: 0).coerceAtLeast(1)
    val summary = "Treinos nas últimas oito semanas: ${counts.joinToString(", ")}"
    Column {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .semantics { contentDescription = summary }
        ) {
            val gap = 8.dp.toPx()
            val barWidth = (size.width - gap * (counts.size - 1)) / counts.size
            val floor = 6.dp.toPx()
            counts.forEachIndexed { index, count ->
                val barHeight = if (count == 0) floor else floor + (size.height - floor) * (count.toFloat() / peak)
                drawRoundRect(
                    color = if (count == 0) SoftLinen else ClinicalSage,
                    topLeft = Offset(index * (barWidth + gap), size.height - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(6.dp.toPx())
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row {
            counts.forEachIndexed { index, count ->
                Text(
                    text = if (index == counts.lastIndex) "agora" else "$count",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedAsh,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun TrendRow(trend: LoadTrend) {
    val first = trend.loads.first()
    val last = trend.loads.last()
    val diff = last - first
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(trend.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = when {
                    diff > 0 -> "Subiu ${WorkoutGenerator.formatKg(diff)} kg em ${trend.loads.size} treinos"
                    diff < 0 -> "Baixou ${WorkoutGenerator.formatKg(-diff)} kg em ${trend.loads.size} treinos"
                    else -> "Mesma carga em ${trend.loads.size} treinos"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Canvas(modifier = Modifier.size(width = 72.dp, height = 32.dp)) {
            val low = trend.loads.min()
            val high = trend.loads.max()
            val span = (high - low).takeIf { it > 0.0 } ?: 1.0
            val stepX = size.width / (trend.loads.size - 1)
            val path = Path()
            trend.loads.forEachIndexed { index, load ->
                val x = index * stepX
                val y = size.height - ((load - low) / span).toFloat() * (size.height - 6.dp.toPx()) - 3.dp.toPx()
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, ClinicalSage, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        Text(
            text = "${WorkoutGenerator.formatKg(last)} kg",
            style = MeasureStyle,
            modifier = Modifier.width(76.dp),
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun SessionRow(session: WorkoutSessionLog, dateLabel: String, volumeLabel: String) {
    Panel(modifier = Modifier.testTag("session_card_${session.id}")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(session.workoutTitle, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = "${session.profileName} · $dateLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(text = "${session.durationMinutes} min", style = MeasureStyle)
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = buildString {
                append("${session.completedSets} séries")
                if (session.totalVolumeKg > 0) append(" · $volumeLabel kg no total")
                append(" · esforço ${session.perceivedExertion} de 10")
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (session.postpartumFilterUsed && session.comfortEnum != AbdominalComfortStatus.NOT_APPLICABLE) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Barriga: ${session.comfortEnum.labelPt.lowercase()}",
                style = MaterialTheme.typography.bodyMedium,
                color = if (session.comfortEnum == AbdominalComfortStatus.CONING_NOTICED) TherapeuticAmber else OnAmberSoft
            )
        }
        if (session.sessionNotes.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = session.sessionNotes,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(start = 2.dp)
            )
        }
    }
}
