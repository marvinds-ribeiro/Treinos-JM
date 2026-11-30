package com.example.ui.components

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ClinicalSage
import com.example.ui.theme.ClinicalSageDark
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.RestTimerState

private val OnTimer = Color.White
private val OnTimerSoft = Color(0xFFD3E6E2)

fun formatClock(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    return if (safe >= 60) "%d:%02d".format(safe / 60, safe % 60) else safe.toString()
}

/**
 * Cronômetro de descanso, feito para ser lido com o celular apoiado a dois metros:
 * anel grande, números enormes e três ações com alvo largo.
 * Fica preso ao rodapé; o vídeo do exercício continua visível acima.
 */
@Composable
fun RestTimerPanel(
    state: RestTimerState,
    nextUp: String,
    onTogglePause: () -> Unit,
    onAddSeconds: (Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!state.active) return
    var compact by rememberSaveable { mutableStateOf(false) }
    val finished = state.remainingSeconds <= 0

    RestTimerAlerts(state)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("rest_timer_panel"),
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        color = if (finished) ClinicalSageDark else ClinicalSage,
        contentColor = OnTimer,
        shadowElevation = 12.dp
    ) {
        Column(
            modifier = Modifier
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp)
                .padding(top = 10.dp, bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (finished) "Descanso concluído" else if (state.running) "Descanso" else "Descanso pausado",
                        style = MaterialTheme.typography.titleLarge,
                        color = OnTimer
                    )
                    if (nextUp.isNotBlank()) {
                        Text(
                            text = nextUp,
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnTimerSoft,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (compact) {
                    Text(
                        text = formatClock(state.remainingSeconds),
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 40.sp,
                        color = OnTimer,
                        modifier = Modifier
                            .padding(horizontal = 8.dp)
                            .semantics { contentDescription = "${state.remainingSeconds} segundos de descanso" }
                    )
                }
                IconButton(
                    onClick = { compact = !compact },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (compact) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (compact) "Ampliar cronômetro" else "Reduzir cronômetro",
                        tint = OnTimer
                    )
                }
            }

            if (!compact) {
                Spacer(modifier = Modifier.height(8.dp))
                CountdownRing(state = state, finished = finished)
                Spacer(modifier = Modifier.height(14.dp))
            } else {
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (finished) {
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .testTag("timer_dismiss"),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = OnTimer, contentColor = ClinicalSageDark)
                ) {
                    Text("Começar a próxima série", style = MaterialTheme.typography.labelLarge)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TimerAction(
                        label = "+15 s",
                        onClick = { onAddSeconds(15) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("timer_add_15")
                    )
                    TimerAction(
                        label = if (state.running) "Pausar" else "Retomar",
                        icon = { Icon(if (state.running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null) },
                        onClick = onTogglePause,
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("timer_pause_resume")
                    )
                    TimerAction(
                        label = "Pular",
                        icon = { Icon(Icons.Rounded.SkipNext, contentDescription = null) },
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("timer_dismiss")
                    )
                }
            }
        }
    }
}

@Composable
private fun CountdownRing(state: RestTimerState, finished: Boolean) {
    val fraction = if (state.totalSeconds > 0) {
        (state.remainingSeconds.toFloat() / state.totalSeconds).coerceIn(0f, 1f)
    } else 0f
    val animated by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(durationMillis = 900),
        label = "anel do descanso"
    )
    val clock = formatClock(state.remainingSeconds)

    Box(
        modifier = Modifier
            .size(236.dp)
            .semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = "${state.remainingSeconds} segundos de descanso"
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(236.dp)) {
            val strokeWidth = 16.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            drawArc(
                color = Color.White.copy(alpha = 0.2f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeWidth)
            )
            drawArc(
                color = Color.White,
                startAngle = -90f,
                sweepAngle = 360f * animated,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (finished) "0" else clock,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (clock.length > 2) 72.sp else 104.sp,
                lineHeight = if (clock.length > 2) 76.sp else 108.sp,
                letterSpacing = (-3).sp,
                color = OnTimer,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
            Text(
                text = if (clock.length > 2) "minutos" else "segundos",
                style = MaterialTheme.typography.labelMedium,
                color = OnTimerSoft
            )
        }
    }
}

@Composable
private fun TimerAction(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 60.dp),
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.16f),
        contentColor = OnTimer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                icon()
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(text = label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

/** Avisa pelo som e pela vibração: três bipes curtos no fim e um longo ao zerar. */
@Composable
private fun RestTimerAlerts(state: RestTimerState) {
    val context = LocalContext.current
    var lastSeen by remember { mutableIntStateOf(state.remainingSeconds) }
    LaunchedEffect(state.remainingSeconds, state.running) {
        val now = state.remainingSeconds
        val counting = now < lastSeen
        lastSeen = now
        if (!counting) return@LaunchedEffect
        when (now) {
            3, 2, 1 -> beep(durationMs = 90)
            0 -> {
                beep(durationMs = 450)
                vibrate(context, 500L)
            }
        }
    }
}

private fun beep(durationMs: Int) {
    runCatching {
        val tone = ToneGenerator(AudioManager.STREAM_MUSIC, 80)
        tone.startTone(ToneGenerator.TONE_PROP_BEEP, durationMs)
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ runCatching { tone.release() } }, durationMs + 250L)
    }
}

@Suppress("DEPRECATION")
private fun vibrate(context: Context, millis: Long) {
    runCatching {
        val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(millis, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            vibrator.vibrate(millis)
        }
    }
}

/** Faixa compacta do descanso para telas em que o cronômetro não é o foco. */
@Composable
fun RestTimerStrip(state: RestTimerState, onOpen: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    if (!state.active) return
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(18.dp),
        color = ClinicalSage,
        contentColor = OnTimer
    ) {
        Row(
            modifier = Modifier.padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatClock(state.remainingSeconds),
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 30.sp,
                color = OnTimer
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = if (state.remainingSeconds <= 0) "Descanso concluído" else "Descansando",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Pular descanso", tint = OnTimer)
            }
        }
    }
}
