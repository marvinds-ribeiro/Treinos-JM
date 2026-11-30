package com.example.ui.components

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.domain.BiologicalSex
import com.example.domain.MuscleGroupId
import com.example.ui.theme.AnatomicalCoral
import com.example.ui.theme.AnatomicalCrimson
import com.example.ui.theme.MutedAsh
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/*
 * Contornos do corpo: react-native-body-highlighter (MIT, © 2022 Hicham Elabbassi),
 * convertidos para assets/body_map.json.
 */

private class BodySide(val viewBox: Rect, val outline: Path, val parts: Map<String, List<Path>>)
private class BodyFigure(val front: BodySide, val back: BodySide)

private object BodyMapLoader {
    private val cache = HashMap<String, BodyFigure>()

    fun load(context: Context, sex: BiologicalSex): BodyFigure? {
        val key = if (sex == BiologicalSex.MALE) "male" else "female"
        synchronized(cache) { cache[key]?.let { return it } }
        val figure = runCatching {
            val text = context.applicationContext.assets.open("body_map.json")
                .bufferedReader(Charsets.UTF_8).use { it.readText() }
            val node = JSONObject(text).getJSONObject(key)
            BodyFigure(parseSide(node.getJSONObject("front")), parseSide(node.getJSONObject("back")))
        }.getOrNull() ?: return null
        synchronized(cache) { cache[key] = figure }
        return figure
    }

    private fun parseSide(node: JSONObject): BodySide {
        val vb = node.getJSONArray("vb")
        val left = vb.getDouble(0).toFloat()
        val top = vb.getDouble(1).toFloat()
        val rect = Rect(left, top, left + vb.getDouble(2).toFloat(), top + vb.getDouble(3).toFloat())
        val partsNode = node.getJSONObject("parts")
        val parts = HashMap<String, List<Path>>()
        val names = partsNode.keys()
        while (names.hasNext()) {
            val name = names.next()
            val arr = partsNode.getJSONArray(name)
            parts[name] = (0 until arr.length()).mapNotNull { toPath(arr.getString(it)) }
        }
        return BodySide(rect, toPath(node.getString("outline")) ?: Path(), parts)
    }

    private fun toPath(data: String): Path? =
        runCatching { PathParser().parsePathString(data).toPath() }.getOrNull()
}

private val BodyBase = Color(0xFFDCD8CE)
private val BodySoft = Color(0xFFE8E5DC)
private val BodyHair = Color(0xFFBDB8AC)
private val BodyOutline = Color(0xFFA8A396)
private val NonMuscleParts = setOf("head", "hands", "feet", "neck", "knees", "ankles")

/**
 * Corpo de frente e de costas com os músculos do exercício acesos:
 * principais em vermelhão, auxiliares em coral.
 */
@Composable
fun MuscleMap(
    sex: BiologicalSex,
    primaryMuscles: List<String>,
    secondaryMuscles: List<String>,
    modifier: Modifier = Modifier,
    showLabels: Boolean = true
) {
    val context = LocalContext.current
    val figure by produceState<BodyFigure?>(initialValue = null, sex) {
        value = withContext(Dispatchers.Default) { BodyMapLoader.load(context, sex) }
    }

    val primary = remember(primaryMuscles) { primaryMuscles.mapNotNull { MuscleGroupId.fromId(it) } }
    val secondary = remember(secondaryMuscles, primaryMuscles) {
        secondaryMuscles.mapNotNull { MuscleGroupId.fromId(it) }.filter { it !in primary }
    }
    val primaryFront = remember(primary) { primary.flatMap { it.frontRegions }.toSet() }
    val primaryBack = remember(primary) { primary.flatMap { it.backRegions }.toSet() }
    val secondaryFront = remember(secondary, primaryFront) { secondary.flatMap { it.frontRegions }.toSet() - primaryFront }
    val secondaryBack = remember(secondary, primaryBack) { secondary.flatMap { it.backRegions }.toSet() - primaryBack }

    val description = remember(primary, secondary) {
        buildString {
            append("Mapa muscular. Principais: ")
            append(primary.joinToString { it.labelPt }.ifBlank { "não informado" })
            if (secondary.isNotEmpty()) {
                append(". Auxiliares: ")
                append(secondary.joinToString { it.labelPt })
            }
        }
    }

    Row(
        modifier = modifier.semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val loaded = figure
        BodyColumn(loaded?.front, primaryFront, secondaryFront, "Frente", showLabels, Modifier.weight(1f).fillMaxHeight())
        BodyColumn(loaded?.back, primaryBack, secondaryBack, "Costas", showLabels, Modifier.weight(1f).fillMaxHeight())
    }
}

@Composable
private fun BodyColumn(
    side: BodySide?,
    primaryRegions: Set<String>,
    secondaryRegions: Set<String>,
    label: String,
    showLabel: Boolean,
    modifier: Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Canvas(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (side == null) return@Canvas
            val vb = side.viewBox
            val factor = minOf(size.width / vb.width, size.height / vb.height)
            val dx = (size.width - vb.width * factor) / 2f
            val dy = (size.height - vb.height * factor) / 2f
            withTransform({
                translate(dx, dy)
                scale(factor, factor, pivot = Offset.Zero)
                translate(-vb.left, -vb.top)
            }) {
                side.parts.forEach { (name, paths) ->
                    val color = when {
                        name in primaryRegions -> AnatomicalCrimson
                        name in secondaryRegions -> AnatomicalCoral
                        name == "hair" -> BodyHair
                        name in NonMuscleParts -> BodySoft
                        else -> BodyBase
                    }
                    paths.forEach { drawPath(it, color) }
                }
                drawPath(
                    side.outline,
                    BodyOutline,
                    style = Stroke(width = 1.4.dp.toPx() / factor, join = StrokeJoin.Round)
                )
            }
        }
        if (showLabel) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MutedAsh
            )
        }
    }
}

@Composable
fun MuscleMapFill(
    sex: BiologicalSex,
    primaryMuscles: List<String>,
    secondaryMuscles: List<String>,
    modifier: Modifier = Modifier
) {
    MuscleMap(sex, primaryMuscles, secondaryMuscles, modifier.fillMaxSize())
}
