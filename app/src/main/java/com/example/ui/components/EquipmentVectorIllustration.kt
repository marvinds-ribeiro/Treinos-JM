package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.domain.EquipmentVectorType
import kotlin.math.min

/**
 * Unified clinical-industrial vector illustration system for every gym machine in Treinos JM.
 * Every illustration shares the exact same blueprint ivory canvas, charcoal steel tubes,
 * chrome bearings, Clinical Sage ergonomic pads, and Anatomical Crimson selector accents.
 */
@Composable
fun EquipmentVectorIllustration(
    type: EquipmentVectorType,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Box(modifier = modifier.background(EquipBgIvory)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawBlueprintGrid(compact = compact)
            when (type) {
                EquipmentVectorType.MULTISTATION_ATHLETIC -> drawMultistationAthleticVector()
                EquipmentVectorType.PULLEY_ACCESSORIES -> drawPulleyAccessoriesVector()
                EquipmentVectorType.SMITH_MACHINE -> drawSmithMachineVector()
                EquipmentVectorType.LEG_PRESS -> drawLegPressVector()
                EquipmentVectorType.LEG_EXTENSION -> drawLegExtensionVector()
                EquipmentVectorType.LEG_CURL -> drawLegCurlVector()
                EquipmentVectorType.ABDUCTOR_ADDUCTOR -> drawAbductorAdductorVector()
                EquipmentVectorType.BARBELL_PLATES -> drawBarbellPlatesVector()
                EquipmentVectorType.DUMBBELLS -> drawDumbbellsVector()
                EquipmentVectorType.KETTLEBELL -> drawKettlebellVector()
                EquipmentVectorType.ANKLE_WEIGHTS -> drawAnkleWeightsVector()
                EquipmentVectorType.TREADMILL -> drawTreadmillVector()
                EquipmentVectorType.STATIONARY_BIKE -> drawStationaryBikeVector()
                EquipmentVectorType.ELLIPTICAL -> drawEllipticalVector()
                EquipmentVectorType.ADJUSTABLE_BENCH -> drawAdjustableBenchVector()
                EquipmentVectorType.MAT_BANDS -> drawMatBandsVector()
                EquipmentVectorType.SWISS_BALL -> drawSwissBallVector()
                EquipmentVectorType.CUSTOM_GENERIC -> drawCustomGenericVector()
            }
        }
    }
}

private fun DrawScope.drawMultistationAthleticVector() {
    val u = min(size.width, size.height)
    val cx = size.width * 0.50f
    val baseY = size.height * 0.82f
    val stroke = u * 0.036f

    // Base steel rail
    drawLine(EquipFrameDark, Offset(cx - u * 0.44f, baseY), Offset(cx + u * 0.44f, baseY), strokeWidth = stroke * 1.25f, cap = StrokeCap.Round)

    // Left main weight stack tower (Athletic Dinamic style)
    drawWeightStack(
        left = cx - u * 0.36f,
        top = baseY - u * 0.66f,
        width = u * 0.24f,
        height = u * 0.64f,
        plates = 6,
        pinIndex = 2
    )

    // Top lat-pulldown boom beam extending right
    val boomY = baseY - u * 0.66f
    drawLine(EquipFrameDark, Offset(cx - u * 0.24f, boomY), Offset(cx + u * 0.34f, boomY), strokeWidth = stroke * 1.15f, cap = StrokeCap.Round)
    // Top pulley wheel + crimson hub
    drawCircle(EquipChrome, radius = u * 0.04f, center = Offset(cx + u * 0.22f, boomY))
    drawCircle(EquipCrimsonPin, radius = u * 0.018f, center = Offset(cx + u * 0.22f, boomY))
    // High pulley cable & curved lat bar
    drawLine(EquipChrome, Offset(cx + u * 0.22f, boomY + u * 0.04f), Offset(cx + u * 0.22f, boomY + u * 0.16f), strokeWidth = stroke * 0.5f)
    val latBar = Path().apply {
        moveTo(cx + u * 0.05f, boomY + u * 0.19f)
        lineTo(cx + u * 0.12f, boomY + u * 0.15f)
        lineTo(cx + u * 0.32f, boomY + u * 0.15f)
        lineTo(cx + u * 0.39f, boomY + u * 0.19f)
    }
    drawPath(latBar, EquipFrameDark, style = Stroke(width = stroke * 0.85f, cap = StrokeCap.Round, join = StrokeJoin.Round))

    // Center upright column & seat support
    drawLine(EquipFrameDark, Offset(cx + u * 0.02f, baseY), Offset(cx + u * 0.02f, boomY), strokeWidth = stroke * 1.15f, cap = StrokeCap.Round)
    // Backrest & seat (Clinical Sage)
    drawRoundRect(EquipSagePad, Offset(cx + u * 0.04f, baseY - u * 0.44f), Size(u * 0.085f, u * 0.24f), CornerRadius(u * 0.03f, u * 0.03f))
    drawRoundRect(EquipSagePad, Offset(cx + u * 0.06f, baseY - u * 0.24f), Size(u * 0.24f, u * 0.075f), CornerRadius(u * 0.03f, u * 0.03f))

    // Pec-deck / seated press arm
    drawLine(EquipFrameMid, Offset(cx + u * 0.02f, baseY - u * 0.44f), Offset(cx + u * 0.24f, baseY - u * 0.37f), strokeWidth = stroke * 0.85f, cap = StrokeCap.Round)
    drawRoundRect(EquipSageLight, Offset(cx + u * 0.22f, baseY - u * 0.43f), Size(u * 0.06f, u * 0.14f), CornerRadius(u * 0.025f, u * 0.025f))

    // Front leg extension developer & foam rollers
    drawLine(EquipFrameDark, Offset(cx + u * 0.28f, baseY - u * 0.20f), Offset(cx + u * 0.36f, baseY - u * 0.05f), strokeWidth = stroke * 0.8f, cap = StrokeCap.Round)
    drawCircle(EquipSageLight, radius = u * 0.045f, center = Offset(cx + u * 0.35f, baseY - u * 0.09f))
    // Low pulley wheel near base
    drawCircle(EquipChrome, radius = u * 0.036f, center = Offset(cx + u * 0.40f, baseY - u * 0.02f))
    drawCircle(EquipCrimsonPin, radius = u * 0.015f, center = Offset(cx + u * 0.40f, baseY - u * 0.02f))
}

private fun DrawScope.drawPulleyAccessoriesVector() {
    val u = min(size.width, size.height)
    val cx = size.width * 0.50f
    val cy = size.height * 0.50f
    val stroke = u * 0.036f

    // 1. Left: Triceps Double Rope
    val rx = cx - u * 0.28f
    drawCircle(EquipChrome, radius = u * 0.045f, center = Offset(rx, cy - u * 0.24f), style = Stroke(width = stroke * 0.7f))
    val ropeLeft = Path().apply {
        moveTo(rx, cy - u * 0.20f)
        quadraticTo(rx - u * 0.12f, cy, rx - u * 0.09f, cy + u * 0.18f)
    }
    val ropeRight = Path().apply {
        moveTo(rx, cy - u * 0.20f)
        quadraticTo(rx + u * 0.12f, cy, rx + u * 0.09f, cy + u * 0.18f)
    }
    drawPath(ropeLeft, EquipFrameDark, style = Stroke(width = stroke * 1.15f, cap = StrokeCap.Round))
    drawPath(ropeRight, EquipFrameDark, style = Stroke(width = stroke * 1.15f, cap = StrokeCap.Round))
    // Rubber stoppers
    drawRoundRect(EquipSagePad, Offset(rx - u * 0.14f, cy + u * 0.16f), Size(u * 0.10f, u * 0.07f), CornerRadius(u * 0.025f, u * 0.025f))
    drawRoundRect(EquipSagePad, Offset(rx + u * 0.04f, cy + u * 0.16f), Size(u * 0.10f, u * 0.07f), CornerRadius(u * 0.025f, u * 0.025f))

    // 2. Center: Chrome V-Grip Row Triangle + Crimson Carabiner
    val tx = cx + u * 0.03f
    drawCircle(EquipCrimsonPin, radius = u * 0.038f, center = Offset(tx, cy - u * 0.23f), style = Stroke(width = stroke * 0.8f))
    val tri = Path().apply {
        moveTo(tx, cy - u * 0.17f)
        lineTo(tx - u * 0.13f, cy + u * 0.12f)
        lineTo(tx + u * 0.13f, cy + u * 0.12f)
        close()
    }
    drawPath(tri, EquipChrome, style = Stroke(width = stroke * 1.0f, join = StrokeJoin.Round))
    // Knurled side handles
    drawLine(EquipFrameDark, Offset(tx - u * 0.13f, cy + u * 0.05f), Offset(tx - u * 0.13f, cy + u * 0.20f), strokeWidth = stroke * 1.25f, cap = StrokeCap.Round)
    drawLine(EquipFrameDark, Offset(tx + u * 0.13f, cy + u * 0.05f), Offset(tx + u * 0.13f, cy + u * 0.20f), strokeWidth = stroke * 1.25f, cap = StrokeCap.Round)

    // 3. Right: Padded Glute Ankle Strap
    val ax = cx + u * 0.30f
    drawRoundRect(EquipSagePad, Offset(ax - u * 0.11f, cy - u * 0.12f), Size(u * 0.22f, u * 0.30f), CornerRadius(u * 0.06f, u * 0.06f))
    drawRoundRect(EquipFrameDark, Offset(ax - u * 0.13f, cy - u * 0.01f), Size(u * 0.26f, u * 0.075f), CornerRadius(u * 0.02f, u * 0.02f))
    drawCircle(EquipChrome, radius = u * 0.048f, center = Offset(ax, cy - u * 0.17f), style = Stroke(width = stroke * 0.85f))
}

private fun DrawScope.drawSmithMachineVector() {
    val u = min(size.width, size.height)
    val cx = size.width * 0.50f
    val baseY = size.height * 0.82f
    val topY = baseY - u * 0.68f
    val stroke = u * 0.038f

    // Base floor rails
    drawLine(EquipFrameDark, Offset(cx - u * 0.42f, baseY), Offset(cx + u * 0.42f, baseY), strokeWidth = stroke * 1.2f, cap = StrokeCap.Round)
    // Main left & right pillars
    drawLine(EquipFrameDark, Offset(cx - u * 0.29f, baseY), Offset(cx - u * 0.25f, topY), strokeWidth = stroke * 1.25f, cap = StrokeCap.Round)
    drawLine(EquipFrameDark, Offset(cx + u * 0.29f, baseY), Offset(cx + u * 0.25f, topY), strokeWidth = stroke * 1.25f, cap = StrokeCap.Round)
    // Top crossbar
    drawLine(EquipFrameDark, Offset(cx - u * 0.27f, topY), Offset(cx + u * 0.27f, topY), strokeWidth = stroke * 1.2f, cap = StrokeCap.Round)
    // Twin vertical chrome guide rods
    drawLine(EquipChrome, Offset(cx - u * 0.20f, baseY - u * 0.02f), Offset(cx - u * 0.19f, topY + u * 0.02f), strokeWidth = stroke * 0.55f)
    drawLine(EquipChrome, Offset(cx + u * 0.20f, baseY - u * 0.02f), Offset(cx + u * 0.19f, topY + u * 0.02f), strokeWidth = stroke * 0.55f)

    // Safety catch pins along pillars
    for (i in 0..3) {
        val py = topY + u * (0.14f + i * 0.13f)
        drawCircle(EquipSageLight, radius = stroke * 0.45f, center = Offset(cx - u * 0.265f, py))
        drawCircle(EquipSageLight, radius = stroke * 0.45f, center = Offset(cx + u * 0.265f, py))
    }

    // Horizontal Olympic bar + crimson safety latches
    val barY = topY + u * 0.30f
    drawLine(EquipChrome, Offset(cx - u * 0.46f, barY), Offset(cx + u * 0.46f, barY), strokeWidth = stroke * 0.95f, cap = StrokeCap.Round)
    drawCircle(EquipCrimsonPin, radius = stroke * 0.65f, center = Offset(cx - u * 0.20f, barY))
    drawCircle(EquipCrimsonPin, radius = stroke * 0.65f, center = Offset(cx + u * 0.20f, barY))

    // Bumper plates on both sleeves
    drawRoundRect(EquipSagePad, Offset(cx - u * 0.41f, barY - u * 0.12f), Size(u * 0.06f, u * 0.24f), CornerRadius(u * 0.015f, u * 0.015f))
    drawRoundRect(EquipFrameDark, Offset(cx - u * 0.34f, barY - u * 0.09f), Size(u * 0.045f, u * 0.18f), CornerRadius(u * 0.012f, u * 0.012f))
    drawRoundRect(EquipSagePad, Offset(cx + u * 0.35f, barY - u * 0.12f), Size(u * 0.06f, u * 0.24f), CornerRadius(u * 0.015f, u * 0.015f))
    drawRoundRect(EquipFrameDark, Offset(cx + u * 0.295f, barY - u * 0.09f), Size(u * 0.045f, u * 0.18f), CornerRadius(u * 0.012f, u * 0.012f))
}

private fun DrawScope.drawLegPressVector() {
    val u = min(size.width, size.height)
    val cx = size.width * 0.50f
    val baseY = size.height * 0.81f
    val stroke = u * 0.042f

    // Heavy horizontal base beam
    drawLine(EquipFrameDark, Offset(cx - u * 0.44f, baseY), Offset(cx + u * 0.44f, baseY), strokeWidth = stroke * 1.2f, cap = StrokeCap.Round)

    // 45-degree angled sled rails
    val railBottom = Offset(cx - u * 0.18f, baseY - u * 0.06f)
    val railTop = Offset(cx + u * 0.36f, baseY - u * 0.58f)
    drawLine(EquipChrome, railBottom, railTop, strokeWidth = stroke * 0.9f, cap = StrokeCap.Round)
    drawLine(EquipFrameDark, Offset(cx + u * 0.36f, baseY), railTop, strokeWidth = stroke * 1.15f, cap = StrokeCap.Round)
    drawLine(EquipFrameDark, Offset(cx - u * 0.34f, baseY), Offset(cx - u * 0.34f, baseY - u * 0.24f), strokeWidth = stroke * 1.0f, cap = StrokeCap.Round)

    // Reclined backrest & seat (Clinical Sage)
    drawLine(EquipSagePad, Offset(cx - u * 0.14f, baseY - u * 0.18f), Offset(cx - u * 0.40f, baseY - u * 0.44f), strokeWidth = stroke * 2.1f, cap = StrokeCap.Round)
    drawRoundRect(EquipSagePad, Offset(cx - u * 0.16f, baseY - u * 0.21f), Size(u * 0.18f, u * 0.08f), CornerRadius(u * 0.03f, u * 0.03f))
    // Side crimson safety stop handle
    drawCircle(EquipCrimsonPin, radius = u * 0.035f, center = Offset(cx - u * 0.04f, baseY - u * 0.08f))

    // Wide sliding footplate
    val platePath = Path().apply {
        moveTo(cx + u * 0.10f, baseY - u * 0.38f)
        lineTo(cx + u * 0.25f, baseY - u * 0.53f)
        lineTo(cx + u * 0.33f, baseY - u * 0.45f)
        lineTo(cx + u * 0.18f, baseY - u * 0.30f)
        close()
    }
    drawPath(platePath, EquipFrameDark)
    drawLine(EquipSageLight, Offset(cx + u * 0.13f, baseY - u * 0.38f), Offset(cx + u * 0.24f, baseY - u * 0.49f), strokeWidth = stroke * 0.55f, cap = StrokeCap.Round)

    // Loaded weight plates on side horn
    val hornCenter = Offset(cx + u * 0.30f, baseY - u * 0.34f)
    drawCircle(EquipSagePad, radius = u * 0.105f, center = hornCenter)
    drawCircle(EquipFrameMid, radius = u * 0.07f, center = hornCenter)
    drawCircle(EquipChrome, radius = u * 0.025f, center = hornCenter)
}

private fun DrawScope.drawLegExtensionVector() {
    val u = min(size.width, size.height)
    val cx = size.width * 0.50f
    val baseY = size.height * 0.81f
    val stroke = u * 0.038f

    // Base rail
    drawLine(EquipFrameDark, Offset(cx - u * 0.42f, baseY), Offset(cx + u * 0.40f, baseY), strokeWidth = stroke * 1.15f, cap = StrokeCap.Round)

    // Left weight stack tower
    drawWeightStack(
        left = cx - u * 0.40f,
        top = baseY - u * 0.62f,
        width = u * 0.22f,
        height = u * 0.60f,
        plates = 5,
        pinIndex = 2
    )

    // Seat pillar & frame
    drawLine(EquipFrameDark, Offset(cx + u * 0.04f, baseY), Offset(cx + u * 0.04f, baseY - u * 0.28f), strokeWidth = stroke * 1.15f)
    // Backrest & horizontal seat (Clinical Sage)
    drawLine(EquipSagePad, Offset(cx - u * 0.02f, baseY - u * 0.29f), Offset(cx - u * 0.10f, baseY - u * 0.56f), strokeWidth = stroke * 2.1f, cap = StrokeCap.Round)
    drawRoundRect(EquipSagePad, Offset(cx - u * 0.03f, baseY - u * 0.32f), Size(u * 0.26f, u * 0.09f), CornerRadius(u * 0.035f, u * 0.035f))

    // Knee cam pivot (Crimson accent) & shin roller lever arm
    val pivot = Offset(cx + u * 0.22f, baseY - u * 0.27f)
    drawLine(EquipChrome, pivot, Offset(cx + u * 0.37f, baseY - u * 0.09f), strokeWidth = stroke * 0.9f, cap = StrokeCap.Round)
    drawCircle(EquipFrameDark, radius = u * 0.05f, center = pivot)
    drawCircle(EquipCrimsonPin, radius = u * 0.024f, center = pivot)
    // Thick cylindrical shin roller pad
    drawCircle(EquipSageLight, radius = u * 0.068f, center = Offset(cx + u * 0.37f, baseY - u * 0.10f))
    drawCircle(EquipFrameDark, radius = u * 0.022f, center = Offset(cx + u * 0.37f, baseY - u * 0.10f))
}

private fun DrawScope.drawLegCurlVector() {
    val u = min(size.width, size.height)
    val cx = size.width * 0.50f
    val baseY = size.height * 0.81f
    val stroke = u * 0.038f

    // Base rail
    drawLine(EquipFrameDark, Offset(cx - u * 0.42f, baseY), Offset(cx + u * 0.42f, baseY), strokeWidth = stroke * 1.15f, cap = StrokeCap.Round)

    // Left weight stack tower
    drawWeightStack(
        left = cx - u * 0.40f,
        top = baseY - u * 0.62f,
        width = u * 0.21f,
        height = u * 0.60f,
        plates = 5,
        pinIndex = 3
    )

    // Seated leg curl frame
    drawLine(EquipFrameDark, Offset(cx + u * 0.02f, baseY), Offset(cx + u * 0.02f, baseY - u * 0.28f), strokeWidth = stroke * 1.15f)
    drawLine(EquipSagePad, Offset(cx - u * 0.04f, baseY - u * 0.29f), Offset(cx - u * 0.11f, baseY - u * 0.56f), strokeWidth = stroke * 2.0f, cap = StrokeCap.Round)
    drawRoundRect(EquipSagePad, Offset(cx - u * 0.05f, baseY - u * 0.32f), Size(u * 0.26f, u * 0.085f), CornerRadius(u * 0.035f, u * 0.035f))

    // Upper thigh stabilization roller (distinguishes Seated Leg Curl from Leg Extension!)
    drawLine(EquipFrameMid, Offset(cx + u * 0.16f, baseY - u * 0.32f), Offset(cx + u * 0.14f, baseY - u * 0.43f), strokeWidth = stroke * 0.7f)
    drawRoundRect(EquipSageLight, Offset(cx + u * 0.08f, baseY - u * 0.47f), Size(u * 0.14f, u * 0.075f), CornerRadius(u * 0.04f, u * 0.04f))

    // Lower curved hamstring curl lever & rear heel roller
    val pivot = Offset(cx + u * 0.22f, baseY - u * 0.27f)
    drawLine(EquipChrome, pivot, Offset(cx + u * 0.39f, baseY - u * 0.22f), strokeWidth = stroke * 0.85f, cap = StrokeCap.Round)
    drawLine(EquipChrome, Offset(cx + u * 0.39f, baseY - u * 0.22f), Offset(cx + u * 0.30f, baseY - u * 0.08f), strokeWidth = stroke * 0.85f, cap = StrokeCap.Round)
    drawCircle(EquipFrameDark, radius = u * 0.05f, center = pivot)
    drawCircle(EquipCrimsonPin, radius = u * 0.024f, center = pivot)
    drawCircle(EquipFrameDark, radius = u * 0.062f, center = Offset(cx + u * 0.30f, baseY - u * 0.09f))
    drawCircle(EquipSageLight, radius = u * 0.035f, center = Offset(cx + u * 0.30f, baseY - u * 0.09f))
}

private fun DrawScope.drawAbductorAdductorVector() {
    val u = min(size.width, size.height)
    val cx = size.width * 0.50f
    val baseY = size.height * 0.81f
    val stroke = u * 0.038f

    // Base rail
    drawLine(EquipFrameDark, Offset(cx - u * 0.42f, baseY), Offset(cx + u * 0.42f, baseY), strokeWidth = stroke * 1.15f, cap = StrokeCap.Round)

    // Left weight stack tower
    drawWeightStack(
        left = cx - u * 0.40f,
        top = baseY - u * 0.62f,
        width = u * 0.22f,
        height = u * 0.60f,
        plates = 5,
        pinIndex = 1
    )

    // Seat pillar
    drawLine(EquipFrameDark, Offset(cx + u * 0.04f, baseY), Offset(cx + u * 0.04f, baseY - u * 0.26f), strokeWidth = stroke * 1.1f)
    // Backrest & seat
    drawLine(EquipSagePad, Offset(cx, baseY - u * 0.27f), Offset(cx - u * 0.08f, baseY - u * 0.56f), strokeWidth = stroke * 2.0f, cap = StrokeCap.Round)
    drawRoundRect(EquipSagePad, Offset(cx - u * 0.02f, baseY - u * 0.29f), Size(u * 0.24f, u * 0.085f), CornerRadius(u * 0.035f, u * 0.035f))

    // Twin articulating thigh pads & footrest arm
    val hinge = Offset(cx + u * 0.22f, baseY - u * 0.23f)
    drawLine(EquipChrome, hinge, Offset(cx + u * 0.38f, baseY - u * 0.08f), strokeWidth = stroke * 0.75f, cap = StrokeCap.Round)
    drawRoundRect(EquipSageLight, Offset(cx + u * 0.20f, baseY - u * 0.40f), Size(u * 0.13f, u * 0.15f), CornerRadius(u * 0.04f, u * 0.04f))
    drawRoundRect(EquipSagePad, Offset(cx + u * 0.30f, baseY - u * 0.34f), Size(u * 0.12f, u * 0.14f), CornerRadius(u * 0.04f, u * 0.04f))
    drawCircle(EquipCrimsonPin, radius = u * 0.03f, center = hinge)
}

private fun DrawScope.drawBarbellPlatesVector() {
    val u = min(size.width, size.height)
    val cx = size.width * 0.50f
    val cy = size.height * 0.52f
    val stroke = u * 0.038f

    // Main Olympic chrome shaft with central knurling band
    drawLine(EquipChrome, Offset(cx - u * 0.46f, cy), Offset(cx + u * 0.46f, cy), strokeWidth = stroke * 1.05f, cap = StrokeCap.Round)
    drawLine(EquipFrameMid, Offset(cx - u * 0.16f, cy), Offset(cx + u * 0.16f, cy), strokeWidth = stroke * 1.15f, cap = StrokeCap.Butt)

    // Left loaded bumper plates + crimson lock collar
    drawRoundRect(EquipFrameDark, Offset(cx - u * 0.31f, cy - u * 0.24f), Size(u * 0.075f, u * 0.48f), CornerRadius(u * 0.025f, u * 0.025f))
    drawRoundRect(EquipSagePad, Offset(cx - u * 0.385f, cy - u * 0.19f), Size(u * 0.06f, u * 0.38f), CornerRadius(u * 0.02f, u * 0.02f))
    drawRoundRect(EquipCrimsonPin, Offset(cx - u * 0.43f, cy - u * 0.06f), Size(u * 0.035f, u * 0.12f), CornerRadius(u * 0.012f, u * 0.012f))

    // Right loaded bumper plates + crimson lock collar
    drawRoundRect(EquipFrameDark, Offset(cx + u * 0.235f, cy - u * 0.24f), Size(u * 0.075f, u * 0.48f), CornerRadius(u * 0.025f, u * 0.025f))
    drawRoundRect(EquipSagePad, Offset(cx + u * 0.325f, cy - u * 0.19f), Size(u * 0.06f, u * 0.38f), CornerRadius(u * 0.02f, u * 0.02f))
    drawRoundRect(EquipCrimsonPin, Offset(cx + u * 0.395f, cy - u * 0.06f), Size(u * 0.035f, u * 0.12f), CornerRadius(u * 0.012f, u * 0.012f))

    // Spare resting weight disc detail in lower center
    val spareCenter = Offset(cx, cy + u * 0.20f)
    drawCircle(EquipFrameMid, radius = u * 0.085f, center = spareCenter)
    drawCircle(EquipSageLight, radius = u * 0.05f, center = spareCenter, style = Stroke(width = stroke * 0.55f))
    drawCircle(EquipBgIvory, radius = u * 0.022f, center = spareCenter)
}

private fun DrawScope.drawDumbbellsVector() {
    val u = min(size.width, size.height)
    val cx = size.width * 0.50f
    val cy = size.height * 0.52f
    val stroke = u * 0.038f

    fun drawHexDumbbell(centerX: Float, centerY: Float, scale: Float, headColor: Color, accentBand: Boolean) {
        val barHalf = u * 0.17f * scale
        val headW = u * 0.095f * scale
        val headH = u * 0.22f * scale
        // Chrome knurled grip
        drawLine(EquipChrome, Offset(centerX - barHalf, centerY), Offset(centerX + barHalf, centerY), strokeWidth = stroke * 0.95f * scale, cap = StrokeCap.Round)
        // Left & right sculpted rubber heads
        drawRoundRect(headColor, Offset(centerX - barHalf - headW * 0.7f, centerY - headH / 2f), Size(headW, headH), CornerRadius(u * 0.025f, u * 0.025f))
        drawRoundRect(headColor, Offset(centerX + barHalf - headW * 0.3f, centerY - headH / 2f), Size(headW, headH), CornerRadius(u * 0.025f, u * 0.025f))
        if (accentBand) {
            drawLine(EquipCrimsonPin, Offset(centerX - barHalf - headW * 0.2f, centerY - headH * 0.32f), Offset(centerX - barHalf - headW * 0.2f, centerY + headH * 0.32f), strokeWidth = stroke * 0.45f)
            drawLine(EquipCrimsonPin, Offset(centerX + barHalf + headW * 0.2f, centerY - headH * 0.32f), Offset(centerX + barHalf + headW * 0.2f, centerY + headH * 0.32f), strokeWidth = stroke * 0.45f)
        }
    }

    // Minimal studio rack silhouette behind
    drawLine(EquipFrameMid.copy(alpha = 0.4f), Offset(cx - u * 0.38f, cy + u * 0.26f), Offset(cx + u * 0.38f, cy + u * 0.26f), strokeWidth = stroke * 0.9f, cap = StrokeCap.Round)

    // Upper light pair
    drawHexDumbbell(cx - u * 0.06f, cy - u * 0.17f, 0.85f, EquipFrameDark, accentBand = false)
    // Lower primary pair (Clinical Sage with crimson weight stripe)
    drawHexDumbbell(cx + u * 0.06f, cy + u * 0.10f, 1.05f, EquipSagePad, accentBand = true)
}
