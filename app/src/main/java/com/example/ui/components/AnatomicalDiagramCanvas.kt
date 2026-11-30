package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.BiologicalSex
import com.example.domain.MuscleGroupId
import com.example.ui.theme.AnatomicalCoral
import com.example.ui.theme.AnatomicalCrimson
import com.example.ui.theme.ClinicalSage
import com.example.ui.theme.DeepGraphite
import com.example.ui.theme.EditorialHairline
import com.example.ui.theme.PaleMintContainer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnatomicalDiagramCard(
    sex: BiologicalSex,
    primaryMuscles: List<String>,
    secondaryMuscles: List<String>,
    postpartumSafeMode: Boolean,
    breathingCue: String,
    modifier: Modifier = Modifier
) {
    val defaultPosterior = remember(primaryMuscles) {
        MuscleGroupId.prefersPosteriorView(primaryMuscles)
    }
    var showPosterior by remember(primaryMuscles) { mutableStateOf(defaultPosterior) }
    var animateCadence by remember { mutableStateOf(true) }

    val transition = rememberInfiniteTransition(label = "muscle_breath_pacer")
    val rawPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "contraction_cycle"
    )
    val pulse = if (animateCadence) rawPhase else 0.75f
    val isExhaleEffortPhase = pulse >= 0.45f

    val primarySet = remember(primaryMuscles) {
        primaryMuscles.mapNotNull { MuscleGroupId.fromId(it) }.toSet()
    }
    val secondarySet = remember(secondaryMuscles) {
        secondaryMuscles.mapNotNull { MuscleGroupId.fromId(it) }.toSet() - primarySet
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, EditorialHairline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Top bar: Anterior / Posterior toggle + cadence play/pause
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !showPosterior,
                        onClick = { showPosterior = false },
                        label = { Text("Vista Frontal") },
                        modifier = Modifier.testTag("anatomy_view_front"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                    FilterChip(
                        selected = showPosterior,
                        onClick = { showPosterior = true },
                        label = { Text("Vista Costas") },
                        modifier = Modifier.testTag("anatomy_view_back"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }

                IconButton(
                    onClick = { animateCadence = !animateCadence },
                    modifier = Modifier.testTag("anatomy_toggle_animation")
                ) {
                    Icon(
                        imageVector = if (animateCadence) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (animateCadence) "Pausar ritmo muscular" else "Iniciar ritmo muscular",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Clinical B&W Anatomical Figure + Crimson Muscle Highlights Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(310.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFFAF9F6)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(296.dp)
                        .padding(vertical = 8.dp)
                ) {
                    drawClinicalGrid()
                    drawAnatomicalFigure(
                        sex = sex,
                        posterior = showPosterior,
                        primary = primarySet,
                        secondary = secondarySet,
                        pulse = pulse,
                        showPostpartumShield = postpartumSafeMode && !showPosterior
                    )
                }

                // Subtle clinical figure caption
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = Color.White.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, EditorialHairline)
                ) {
                    Text(
                        text = "${if (sex == BiologicalSex.FEMALE) "Anatomia Feminina" else "Anatomia Masculina"} • ${if (showPosterior) "Posterior" else "Anterior"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = DeepGraphite,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                if (postpartumSafeMode) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = PaleMintContainer,
                        border = BorderStroke(1.dp, ClinicalSage.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = "Zona linha alba protegida",
                                tint = ClinicalSage,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Linha Alba Segura",
                                style = MaterialTheme.typography.labelSmall,
                                color = ClinicalSage
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Synchronized Breathing & Contraction Pacer Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = if (isExhaleEffortPhase) {
                    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                } else {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Air,
                        contentDescription = "Ritmo respiratório",
                        tint = if (isExhaleEffortPhase) AnatomicalCrimson else ClinicalSage,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isExhaleEffortPhase) {
                                "EXPIRE • Acione o músculo alvo${if (postpartumSafeMode) " + transverso" else ""}"
                            } else {
                                "INSPIRE • Retorno controlado e costelas abertas"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isExhaleEffortPhase) AnatomicalCrimson else ClinicalSage
                        )
                        if (breathingCue.isNotBlank()) {
                            Text(
                                text = breathingCue,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Muscle Legend Chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                primaryMuscles.distinct().forEach { muscleId ->
                    MuscleLegendPill(
                        label = MuscleGroupId.labelFor(muscleId),
                        color = AnatomicalCrimson,
                        isPrimary = true
                    )
                }
                secondaryMuscles.distinct().filterNot { it in primaryMuscles }.forEach { muscleId ->
                    MuscleLegendPill(
                        label = MuscleGroupId.labelFor(muscleId),
                        color = AnatomicalCoral,
                        isPrimary = false
                    )
                }
            }
        }
    }
}

@Composable
private fun MuscleLegendPill(
    label: String,
    color: Color,
    isPrimary: Boolean
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (isPrimary) color.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, color.copy(alpha = if (isPrimary) 0.5f else 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = if (isPrimary) "$label (Alvo)" else "$label (Apoio)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isPrimary) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isPrimary) AnatomicalCrimson else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun DrawScope.drawClinicalGrid() {
    val gridColor = Color(0xFFEAE7DF)
    val step = 28f
    var x = step
    while (x < size.width) {
        drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
        x += step
    }
    var y = step
    while (y < size.height) {
        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        y += step
    }
}

private fun DrawScope.drawAnatomicalFigure(
    sex: BiologicalSex,
    posterior: Boolean,
    primary: Set<MuscleGroupId>,
    secondary: Set<MuscleGroupId>,
    pulse: Float,
    showPostpartumShield: Boolean
) {
    val cx = size.width / 2f
    val h = size.height
    val unit = h / 100f

    val isFemale = sex == BiologicalSex.FEMALE
    val shoulderHalf = (if (isFemale) 14.5f else 17.5f) * unit
    val waistHalf = (if (isFemale) 9.8f else 12.2f) * unit
    val hipHalf = (if (isFemale) 14.8f else 13.0f) * unit

    val inkColor = Color(0xFF222726)
    val bodyFill = Color(0xFFF2F0EA)
    val outlineStroke = Stroke(width = 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)

    fun muscleColor(id: MuscleGroupId): Color? = when {
        id in primary -> AnatomicalCrimson.copy(alpha = 0.62f + 0.34f * pulse)
        id in secondary -> AnatomicalCoral.copy(alpha = 0.55f + 0.25f * pulse)
        else -> null
    }

    fun isPrimaryMuscle(id: MuscleGroupId): Boolean = id in primary

    // 1. HEAD & NECK
    drawOval(
        color = bodyFill,
        topLeft = Offset(cx - 5.2f * unit, 2f * unit),
        size = Size(10.4f * unit, 12.2f * unit)
    )
    drawOval(
        color = inkColor,
        topLeft = Offset(cx - 5.2f * unit, 2f * unit),
        size = Size(10.4f * unit, 12.2f * unit),
        style = outlineStroke
    )
    // Neck
    drawRect(
        color = bodyFill,
        topLeft = Offset(cx - 3.2f * unit, 13.8f * unit),
        size = Size(6.4f * unit, 4.4f * unit)
    )
    drawLine(inkColor, Offset(cx - 3.2f * unit, 13.8f * unit), Offset(cx - 3.5f * unit, 18.2f * unit), 2.2f)
    drawLine(inkColor, Offset(cx + 3.2f * unit, 13.8f * unit), Offset(cx + 3.5f * unit, 18.2f * unit), 2.2f)

    // 2. TORSO SILHOUETTE
    val torsoPath = Path().apply {
        moveTo(cx - 3.5f * unit, 18.2f * unit)
        lineTo(cx - shoulderHalf, 21.0f * unit)
        cubicTo(
            cx - shoulderHalf * 0.92f, 30f * unit,
            cx - waistHalf * 1.05f, 36f * unit,
            cx - waistHalf, 41.5f * unit
        )
        cubicTo(
            cx - hipHalf * 1.04f, 46.5f * unit,
            cx - hipHalf, 52.5f * unit,
            cx - hipHalf * 0.92f, 56.0f * unit
        )
        lineTo(cx + hipHalf * 0.92f, 56.0f * unit)
        cubicTo(
            cx + hipHalf, 52.5f * unit,
            cx + hipHalf * 1.04f, 46.5f * unit,
            cx + waistHalf, 41.5f * unit
        )
        cubicTo(
            cx + waistHalf * 1.05f, 36f * unit,
            cx + shoulderHalf * 0.92f, 30f * unit,
            cx + shoulderHalf, 21.0f * unit
        )
        lineTo(cx + 3.5f * unit, 18.2f * unit)
        close()
    }
    drawPath(torsoPath, color = bodyFill)
    drawPath(torsoPath, color = inkColor, style = outlineStroke)

    // 3. ARMS (Left & Right symmetrical)
    listOf(-1f, 1f).forEach { dir ->
        val shX = cx + dir * shoulderHalf
        val elbowX = cx + dir * (shoulderHalf + 4.8f * unit)
        val wristX = cx + dir * (shoulderHalf + 7.4f * unit)

        val armPath = Path().apply {
            moveTo(shX, 21.2f * unit)
            lineTo(shX + dir * 3.8f * unit, 23.2f * unit)
            lineTo(elbowX + dir * 2.5f * unit, 39.0f * unit)
            lineTo(wristX + dir * 1.7f * unit, 54.5f * unit)
            lineTo(wristX - dir * 1.5f * unit, 54.5f * unit)
            lineTo(elbowX - dir * 2.2f * unit, 39.0f * unit)
            lineTo(shX - dir * 1.2f * unit, 27.5f * unit)
            close()
        }
        drawPath(armPath, color = bodyFill)
        drawPath(armPath, color = inkColor, style = outlineStroke)
    }

    // 4. LEGS (Left & Right symmetrical)
    listOf(-1f, 1f).forEach { dir ->
        val hipOuter = cx + dir * (hipHalf * 0.92f)
        val hipInner = cx + dir * (1.2f * unit)
        val kneeOuter = cx + dir * (10.4f * unit)
        val kneeInner = cx + dir * (2.6f * unit)
        val ankleOuter = cx + dir * (8.4f * unit)
        val ankleInner = cx + dir * (3.8f * unit)

        val legPath = Path().apply {
            moveTo(hipOuter, 55.8f * unit)
            lineTo(kneeOuter, 75.5f * unit)
            lineTo(ankleOuter, 95.5f * unit)
            lineTo(ankleInner, 95.5f * unit)
            lineTo(kneeInner, 75.5f * unit)
            lineTo(hipInner, 55.8f * unit)
            close()
        }
        drawPath(legPath, color = bodyFill)
        drawPath(legPath, color = inkColor, style = outlineStroke)
    }

    // 5. MUSCLE REGIONS OVERLAY (ANTERIOR vs POSTERIOR)
    if (!posterior) {
        // --- ANTERIOR VIEW ---
        // Chest (Pectorals)
        muscleColor(MuscleGroupId.CHEST)?.let { col ->
            listOf(-1f, 1f).forEach { dir ->
                val left = if (dir < 0) cx - shoulderHalf * 0.78f else cx + 1.0f * unit
                val width = shoulderHalf * 0.78f - 1.0f * unit
                drawRoundRect(
                    color = col,
                    topLeft = Offset(left, 22.5f * unit),
                    size = Size(width, 8.6f * unit),
                    cornerRadius = CornerRadius(4f * unit, 4f * unit)
                )
                if (isPrimaryMuscle(MuscleGroupId.CHEST)) {
                    drawMuscleStriations(left + 3f, 24.5f * unit, left + width - 3f, 29.5f * unit, 3)
                }
            }
        }

        // Front & Side Deltoids
        val deltCol = muscleColor(MuscleGroupId.FRONT_DELTS) ?: muscleColor(MuscleGroupId.SIDE_DELTS)
        deltCol?.let { col ->
            listOf(-1f, 1f).forEach { dir ->
                val x = cx + dir * (shoulderHalf + 0.4f * unit)
                drawOval(
                    color = col,
                    topLeft = Offset(x - 3.6f * unit, 20.4f * unit),
                    size = Size(7.2f * unit, 7.6f * unit)
                )
            }
        }

        // Biceps
        muscleColor(MuscleGroupId.BICEPS)?.let { col ->
            listOf(-1f, 1f).forEach { dir ->
                val bx = cx + dir * (shoulderHalf + 3.0f * unit)
                drawOval(
                    color = col,
                    topLeft = Offset(bx - 2.3f * unit, 28.0f * unit),
                    size = Size(4.6f * unit, 10.2f * unit)
                )
            }
        }

        // Forearms
        muscleColor(MuscleGroupId.FOREARMS)?.let { col ->
            listOf(-1f, 1f).forEach { dir ->
                val fx = cx + dir * (shoulderHalf + 6.0f * unit)
                drawOval(
                    color = col,
                    topLeft = Offset(fx - 1.7f * unit, 40.5f * unit),
                    size = Size(3.4f * unit, 11.5f * unit)
                )
            }
        }

        // Transverse Abdominis (Deep Core corset band)
        muscleColor(MuscleGroupId.TRANSVERSE_ABDOMINIS)?.let { col ->
            drawRoundRect(
                color = col,
                topLeft = Offset(cx - waistHalf * 0.72f, 33.5f * unit),
                size = Size(waistHalf * 1.44f, 14.2f * unit),
                cornerRadius = CornerRadius(4f * unit, 4f * unit)
            )
            // Horizontal corset fiber lines
            for (i in 0..3) {
                val ly = (36.0f + i * 3.1f) * unit
                drawLine(
                    color = Color.White.copy(alpha = 0.55f),
                    start = Offset(cx - waistHalf * 0.55f, ly),
                    end = Offset(cx + waistHalf * 0.55f, ly),
                    strokeWidth = 1.6f
                )
            }
        }

        // Obliques
        muscleColor(MuscleGroupId.OBLIQUES)?.let { col ->
            listOf(-1f, 1f).forEach { dir ->
                val ox = cx + dir * (waistHalf * 0.82f)
                drawOval(
                    color = col,
                    topLeft = Offset(ox - 2.2f * unit, 34.0f * unit),
                    size = Size(4.4f * unit, 12.5f * unit)
                )
            }
        }

        // Quadriceps
        muscleColor(MuscleGroupId.QUADS)?.let { col ->
            listOf(-1f, 1f).forEach { dir ->
                val qx = cx + dir * (6.8f * unit)
                drawOval(
                    color = col,
                    topLeft = Offset(qx - 3.6f * unit, 57.5f * unit),
                    size = Size(7.2f * unit, 16.5f * unit)
                )
                if (isPrimaryMuscle(MuscleGroupId.QUADS)) {
                    drawMuscleStriations(qx - 1.8f * unit, 60f * unit, qx + 1.8f * unit, 71f * unit, 3)
                }
            }
        }

        // Adductors
        muscleColor(MuscleGroupId.ADDUCTORS)?.let { col ->
            listOf(-1f, 1f).forEach { dir ->
                val ax = cx + dir * (3.2f * unit)
                drawOval(
                    color = col,
                    topLeft = Offset(ax - 1.8f * unit, 57.5f * unit),
                    size = Size(3.6f * unit, 12.5f * unit)
                )
            }
        }

        // Calves (anterior shin/gastroc hint)
        muscleColor(MuscleGroupId.CALVES)?.let { col ->
            listOf(-1f, 1f).forEach { dir ->
                val vx = cx + dir * (6.4f * unit)
                drawOval(
                    color = col,
                    topLeft = Offset(vx - 2.0f * unit, 78.5f * unit),
                    size = Size(4.0f * unit, 12.0f * unit)
                )
            }
        }

        // Postpartum Linha Alba Safe Zone Indicator (clean dashed clinical sage shield line)
        if (showPostpartumShield) {
            drawRoundRect(
                color = ClinicalSage.copy(alpha = 0.14f + 0.10f * pulse),
                topLeft = Offset(cx - waistHalf * 0.84f, 34.5f * unit),
                size = Size(waistHalf * 1.68f, 14.5f * unit),
                cornerRadius = CornerRadius(5f * unit, 5f * unit)
            )
            drawRoundRect(
                color = ClinicalSage.copy(alpha = 0.8f),
                topLeft = Offset(cx - waistHalf * 0.84f, 34.5f * unit),
                size = Size(waistHalf * 1.68f, 14.5f * unit),
                cornerRadius = CornerRadius(5f * unit, 5f * unit),
                style = Stroke(
                    width = 2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                )
            )
            // Vertical linea alba guide line
            drawLine(
                color = ClinicalSage,
                start = Offset(cx, 35.5f * unit),
                end = Offset(cx, 48.0f * unit),
                strokeWidth = 2f
            )
        }
    } else {
        // --- POSTERIOR VIEW ---
        // Upper Back / Trapezius
        muscleColor(MuscleGroupId.UPPER_BACK)?.let { col ->
            val trapPath = Path().apply {
                moveTo(cx, 17.5f * unit)
                lineTo(cx - shoulderHalf * 0.78f, 22.0f * unit)
                lineTo(cx, 31.0f * unit)
                lineTo(cx + shoulderHalf * 0.78f, 22.0f * unit)
                close()
            }
            drawPath(trapPath, color = col)
        }

        // Rear & Side Delts
        val rearDeltCol = muscleColor(MuscleGroupId.REAR_DELTS) ?: muscleColor(MuscleGroupId.SIDE_DELTS)
        rearDeltCol?.let { col ->
            listOf(-1f, 1f).forEach { dir ->
                val x = cx + dir * (shoulderHalf + 0.4f * unit)
                drawOval(
                    color = col,
                    topLeft = Offset(x - 3.6f * unit, 20.5f * unit),
                    size = Size(7.2f * unit, 7.6f * unit)
                )
            }
        }

        // Mid Back / Rhomboids
        muscleColor(MuscleGroupId.MID_BACK)?.let { col ->
            drawRoundRect(
                color = col,
                topLeft = Offset(cx - 6.8f * unit, 24.5f * unit),
                size = Size(13.6f * unit, 10.5f * unit),
                cornerRadius = CornerRadius(3.5f * unit, 3.5f * unit)
            )
            if (isPrimaryMuscle(MuscleGroupId.MID_BACK)) {
                drawMuscleStriations(cx - 5f * unit, 26.5f * unit, cx + 5f * unit, 33f * unit, 3)
            }
        }

        // Lats (Latissimus Dorsi)
        muscleColor(MuscleGroupId.LATS)?.let { col ->
            listOf(-1f, 1f).forEach { dir ->
                val latPath = Path().apply {
                    moveTo(cx + dir * (shoulderHalf * 0.82f), 26.0f * unit)
                    lineTo(cx + dir * (waistHalf * 0.90f), 40.0f * unit)
                    lineTo(cx + dir * (2.5f * unit), 37.5f * unit)
                    lineTo(cx + dir * (4.0f * unit), 27.5f * unit)
                    close()
                }
                drawPath(latPath, color = col)
            }
        }

        // Lower Back / Erector Spinae
        muscleColor(MuscleGroupId.LOWER_BACK)?.let { col ->
            drawRoundRect(
                color = col,
                topLeft = Offset(cx - 5.2f * unit, 38.0f * unit),
                size = Size(10.4f * unit, 9.2f * unit),
                cornerRadius = CornerRadius(3f * unit, 3f * unit)
            )
        }

        // Triceps
        muscleColor(MuscleGroupId.TRICEPS)?.let { col ->
            listOf(-1f, 1f).forEach { dir ->
                val tx = cx + dir * (shoulderHalf + 3.0f * unit)
                drawOval(
                    color = col,
                    topLeft = Offset(tx - 2.3f * unit, 28.0f * unit),
                    size = Size(4.6f * unit, 10.4f * unit)
                )
            }
        }

        // Glutes
        muscleColor(MuscleGroupId.GLUTES)?.let { col ->
            listOf(-1f, 1f).forEach { dir ->
                val gx = cx + dir * (hipHalf * 0.45f)
                drawOval(
                    color = col,
                    topLeft = Offset(gx - hipHalf * 0.42f, 47.0f * unit),
                    size = Size(hipHalf * 0.84f, 10.8f * unit)
                )
            }
        }

        // Hamstrings
        muscleColor(MuscleGroupId.HAMSTRINGS)?.let { col ->
            listOf(-1f, 1f).forEach { dir ->
                val hx = cx + dir * (6.8f * unit)
                drawOval(
                    color = col,
                    topLeft = Offset(hx - 3.3f * unit, 58.5f * unit),
                    size = Size(6.6f * unit, 15.8f * unit)
                )
            }
        }

        // Calves
        muscleColor(MuscleGroupId.CALVES)?.let { col ->
            listOf(-1f, 1f).forEach { dir ->
                val vx = cx + dir * (6.4f * unit)
                drawOval(
                    color = col,
                    topLeft = Offset(vx - 2.4f * unit, 77.5f * unit),
                    size = Size(4.8f * unit, 13.0f * unit)
                )
            }
        }

        // Subtle spine axis line for clinical posture clarity
        drawLine(
            color = inkColor.copy(alpha = 0.28f),
            start = Offset(cx, 19.0f * unit),
            end = Offset(cx, 48.0f * unit),
            strokeWidth = 1.6f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
        )
    }
}

private fun DrawScope.drawMuscleStriations(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    lines: Int
) {
    val step = (bottom - top) / (lines + 1)
    for (i in 1..lines) {
        val y = top + i * step
        drawLine(
            color = Color.White.copy(alpha = 0.48f),
            start = Offset(left, y),
            end = Offset(right, y),
            strokeWidth = 1.5f
        )
    }
}
