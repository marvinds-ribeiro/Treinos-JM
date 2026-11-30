package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.EquipmentVectorType
import com.example.domain.GymEquipmentCatalog
import com.example.ui.theme.SoftLinen
import com.example.ui.theme.SoftSlate

/** Foto do aparelho, quando existe. Os demais usam um pictograma de traço único. */
@DrawableRes
fun equipmentPhoto(type: EquipmentVectorType): Int? = when (type) {
    EquipmentVectorType.MULTISTATION_ATHLETIC -> R.drawable.img_equip_multistation
    EquipmentVectorType.PULLEY_ACCESSORIES -> R.drawable.img_equip_pulley_accessories
    EquipmentVectorType.LEG_PRESS -> R.drawable.img_equip_leg_press
    EquipmentVectorType.LEG_EXTENSION -> R.drawable.img_equip_leg_extension
    EquipmentVectorType.LEG_CURL -> R.drawable.img_equip_leg_curl
    EquipmentVectorType.BARBELL_PLATES -> R.drawable.img_equip_barbell
    EquipmentVectorType.DUMBBELLS -> R.drawable.img_equip_dumbbells
    EquipmentVectorType.TREADMILL -> R.drawable.img_equip_treadmill
    EquipmentVectorType.STATIONARY_BIKE -> R.drawable.img_equip_bike
    EquipmentVectorType.ADJUSTABLE_BENCH -> R.drawable.img_equip_bench
    EquipmentVectorType.MAT_BANDS -> R.drawable.img_equip_mat_bands
    EquipmentVectorType.SWISS_BALL -> R.drawable.img_equip_swiss_ball
    else -> null
}

fun equipmentTypeForKey(equipmentKey: String, equipmentName: String = ""): EquipmentVectorType? =
    if (equipmentKey == "bodyweight") null else GymEquipmentCatalog.vectorTypeForKey(equipmentKey, equipmentName)

/**
 * Imagem do aparelho recortada para preencher o espaço dado.
 * [type] nulo representa exercício só com o peso do corpo.
 */
@Composable
fun EquipmentImage(
    type: EquipmentVectorType?,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    val photo = type?.let { equipmentPhoto(it) }
    Box(modifier = modifier.background(SoftLinen)) {
        if (photo != null) {
            Image(
                painter = painterResource(id = photo),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp)
            ) {
                drawPictogram(type)
            }
        }
    }
}

private fun DrawScope.drawPictogram(type: EquipmentVectorType?) {
    val unit = size.minDimension / 100f
    val origin = Offset((size.width - 100f * unit) / 2f, (size.height - 100f * unit) / 2f)
    val ink = SoftSlate
    val stroke = Stroke(width = 4.2f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round)

    fun p(x: Float, y: Float) = Offset(origin.x + x * unit, origin.y + y * unit)
    fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
        drawLine(ink, p(x1, y1), p(x2, y2), strokeWidth = stroke.width, cap = StrokeCap.Round)
    fun box(x: Float, y: Float, w: Float, h: Float, r: Float = 4f) =
        drawRoundRect(ink, p(x, y), Size(w * unit, h * unit), CornerRadius(r * unit), style = stroke)
    fun ring(cx: Float, cy: Float, r: Float) = drawCircle(ink, r * unit, p(cx, cy), style = stroke)
    fun dot(cx: Float, cy: Float, r: Float) = drawCircle(ink, r * unit, p(cx, cy))

    when (type) {
        EquipmentVectorType.KETTLEBELL -> {
            val handle = Path().apply {
                moveTo(p(36f, 46f).x, p(36f, 46f).y)
                cubicTo(p(28f, 18f).x, p(28f, 18f).y, p(72f, 18f).x, p(72f, 18f).y, p(64f, 46f).x, p(64f, 46f).y)
            }
            drawPath(handle, ink, style = stroke)
            ring(50f, 62f, 24f)
        }

        EquipmentVectorType.SMITH_MACHINE -> {
            line(28f, 16f, 28f, 84f)
            line(72f, 16f, 72f, 84f)
            line(28f, 16f, 72f, 16f)
            line(18f, 84f, 38f, 84f)
            line(62f, 84f, 82f, 84f)
            line(12f, 48f, 88f, 48f)
            box(14f, 38f, 7f, 20f, 3f)
            box(79f, 38f, 7f, 20f, 3f)
        }

        EquipmentVectorType.ABDUCTOR_ADDUCTOR -> {
            box(37f, 16f, 26f, 30f, 8f)
            box(32f, 50f, 36f, 10f, 5f)
            rotate(degrees = 24f, pivot = p(40f, 64f)) { box(34f, 62f, 12f, 26f, 6f) }
            rotate(degrees = -24f, pivot = p(60f, 64f)) { box(54f, 62f, 12f, 26f, 6f) }
        }

        EquipmentVectorType.ANKLE_WEIGHTS -> {
            box(14f, 36f, 60f, 28f, 10f)
            line(29f, 36f, 29f, 64f)
            line(44f, 36f, 44f, 64f)
            line(59f, 36f, 59f, 64f)
            line(74f, 50f, 88f, 50f)
            box(84f, 44f, 6f, 12f, 2f)
        }

        EquipmentVectorType.ELLIPTICAL -> {
            line(16f, 86f, 84f, 86f)
            ring(30f, 66f, 13f)
            dot(30f, 66f, 2.6f)
            line(62f, 86f, 66f, 30f)
            line(66f, 30f, 52f, 18f)
            line(64f, 52f, 46f, 34f)
            line(30f, 66f, 76f, 76f)
            box(64f, 72f, 16f, 6f, 3f)
        }

        null -> {
            // Peso do corpo: figura em pé.
            dot(50f, 20f, 8f)
            line(50f, 34f, 50f, 60f)
            line(50f, 40f, 32f, 54f)
            line(50f, 40f, 68f, 54f)
            line(50f, 60f, 38f, 86f)
            line(50f, 60f, 62f, 86f)
        }

        else -> {
            // Aparelho personalizado: anilha.
            ring(50f, 50f, 32f)
            ring(50f, 50f, 9f)
            line(50f, 18f, 50f, 28f)
            line(50f, 72f, 50f, 82f)
            line(18f, 50f, 28f, 50f)
            line(72f, 50f, 82f, 50f)
        }
    }
}
