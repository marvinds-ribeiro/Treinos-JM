package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.domain.AbdominalComfortStatus
import com.example.domain.StudentProfile
import com.example.domain.WorkoutSessionLog
import com.example.ui.theme.AmberSoftContainer
import com.example.ui.theme.AnatomicalCrimson
import com.example.ui.theme.ClinicalSage
import com.example.ui.theme.CrimsonSoftContainer
import com.example.ui.theme.EditorialHairline
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.OnAmberSoft
import com.example.ui.theme.PaleMintContainer
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun HistoryScreen(
    sessions: List<WorkoutSessionLog>,
    activeProfile: StudentProfile?,
    modifier: Modifier = Modifier
) {
    var filterOnlyActiveProfile by remember { mutableStateOf(true) }

    val filteredSessions = remember(sessions, activeProfile, filterOnlyActiveProfile) {
        if (filterOnlyActiveProfile && activeProfile != null) {
            sessions.filter { it.profileId == activeProfile.id }
        } else {
            sessions
        }
    }

    val totalSets = remember(filteredSessions) { filteredSessions.sumOf { it.completedSets } }
    val totalMinutes = remember(filteredSessions) { filteredSessions.sumOf { it.durationMinutes } }
    val dateFormatter = remember { SimpleDateFormat("dd MMM • HH:mm", Locale.forLanguageTag("pt-BR")) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Histórico & Evolução",
                    style = MaterialTheme.typography.headlineMedium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Acompanhe consistência semanal, séries concluídas e conforto abdominal pós-treino.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (activeProfile != null) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = filterOnlyActiveProfile,
                        onClick = { filterOnlyActiveProfile = true },
                        label = { Text("Apenas ${activeProfile.name}") }
                    )
                    FilterChip(
                        selected = !filterOnlyActiveProfile,
                        onClick = { filterOnlyActiveProfile = false },
                        label = { Text("Todos os perfis") }
                    )
                }
            }
        }

        // Metrics Summary Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricStatCard(
                    label = "Sessões",
                    value = filteredSessions.size.toString(),
                    modifier = Modifier.weight(1f)
                )
                MetricStatCard(
                    label = "Séries Feitas",
                    value = totalSets.toString(),
                    modifier = Modifier.weight(1f)
                )
                MetricStatCard(
                    label = "Minutos",
                    value = "$totalMinutes min",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (filteredSessions.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, EditorialHairline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Rounded.CalendarMonth,
                            contentDescription = "Sem histórico",
                            tint = ClinicalSage,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Nenhum treino concluído ainda",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Gere um treino na aba Treinar, marque suas séries e toque em 'Finalizar Treino' para registrar sua evolução aqui.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredSessions, key = { it.id }) { session ->
                val dateLabel = session.createdAt?.toDate()?.let { dateFormatter.format(it) } ?: "Recente"
                SessionLogCard(session = session, dateLabel = dateLabel)
            }
        }
    }
}

@Composable
private fun MetricStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, EditorialHairline)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                color = ClinicalSage
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SessionLogCard(
    session: WorkoutSessionLog,
    dateLabel: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, EditorialHairline)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = session.workoutTitle,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${session.profileName} • $dateLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = PaleMintContainer
                ) {
                    Text(
                        text = "RPE ${session.perceivedExertion}/10",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = ClinicalSage,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(16.dp), tint = ClinicalSage)
                    Text("${session.durationMinutes} min", style = MaterialTheme.typography.bodySmall)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.FitnessCenter, contentDescription = null, modifier = Modifier.size(16.dp), tint = ClinicalSage)
                    Text("${session.completedSets} séries", style = MaterialTheme.typography.bodySmall)
                }
                if (session.totalVolumeKg > 0.0) {
                    Text(
                        text = "${session.totalVolumeKg.toInt()} kg vol.",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (session.postpartumFilterUsed) {
                val (bg, fg, icon) = when (session.comfortEnum) {
                    AbdominalComfortStatus.CONING_NOTICED -> Triple(CrimsonSoftContainer, AnatomicalCrimson, Icons.Rounded.WarningAmber)
                    AbdominalComfortStatus.MILD_TENSION -> Triple(AmberSoftContainer, OnAmberSoft, Icons.Rounded.Shield)
                    else -> Triple(PaleMintContainer, ClinicalSage, Icons.Rounded.CheckCircle)
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = bg
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(icon, contentDescription = "Check-in pós-parto", tint = fg, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Pós-Parto: ${session.comfortEnum.labelPt}",
                            style = MaterialTheme.typography.labelMedium,
                            color = fg
                        )
                    }
                }
            }

            if (session.sessionNotes.isNotBlank()) {
                Text(
                    text = "\"${session.sessionNotes}\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
