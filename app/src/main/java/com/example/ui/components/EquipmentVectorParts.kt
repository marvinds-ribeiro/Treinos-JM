package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.min

// Unified Industrial-Clinical Vector Palette for Treinos JM
internal val EquipBgIvory = Color(0xFFF6F4EE)
internal val EquipGridLine = Color(0xFFE7E4DA)
internal val EquipFloorShadow = Color(0xFFE1DED3)
internal val EquipFrameDark = Color(0xFF232A2E)
internal val EquipFrameMid = Color(0xFF47545B)
internal val EquipChrome = Color(0xFF93A0A8)
internal val EquipSagePad = Color(0xFF245C55)
internal val EquipSageLight = Color(0xFF3E7F76)
internal val EquipCrimsonPin = Color(0xFFC63637)

internal fun DrawScope.drawBlueprintGrid(compact: Boolean) {
    val w = size.width
    val h = size.height
    if (!compact) {
        val step = min(w, h) * 0.16f
        if (step >= 12f) {
            var x = step
            while (x < w) {
                drawLine(EquipGridLine.copy(alpha = 0.65f), Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                x += step
            }
            var y = step
            while (y < h) {
                drawLine(EquipGridLine.copy(alpha = 0.65f), Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                y += step
            }
        }
    }
    // Grounded baseline & soft elliptical floor shadow
    val floorY = h * 0.85f
    drawOval(
        color = EquipFloorShadow,
        topLeft = Offset(w * 0.16f, floorY - h * 0.045f),
        size = Size(w * 0.68f, h * 0.10f)
    )
    drawLine(
        color = EquipFrameMid.copy(alpha = 0.20f),
        start = Offset(w * 0.12f, floorY),
        end = Offset(w * 0.88f, floorY),
        strokeWidth = (min(w, h) * 0.01f).coerceAtLeast(1f),
        cap = StrokeCap.Round
    )
}

internal fun DrawScope.drawWeightStack(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    plates: Int = 6,
    pinIndex: Int = 2
) {
    val stroke = (min(size.width, size.height) * 0.022f).coerceIn(2f, 6f)
    drawRoundRect(
        color = EquipFrameDark,
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(stroke * 1.6f, stroke * 1.6f),
        style = Stroke(width = stroke)
    )
    // Inner chrome guide rods
    drawLine(EquipChrome, Offset(left + width * 0.25f, top + stroke), Offset(left + width * 0.25f, top + height - stroke), strokeWidth = stroke * 0.45f)
    drawLine(EquipChrome, Offset(left + width * 0.75f, top + stroke), Offset(left + width * 0.75f, top + height - stroke), strokeWidth = stroke * 0.45f)

    val stackTop = top + height * 0.26f
    val stackHeight = height * 0.68f
    val plateGap = stackHeight / plates
    for (i in 0 until plates) {
        val py = stackTop + i * plateGap
        val isPinned = i == pinIndex
        drawRoundRect(
            color = if (isPinned) EquipSagePad else EquipFrameMid,
            topLeft = Offset(left + width * 0.12f, py),
            size = Size(width * 0.76f, plateGap * 0.68f),
            cornerRadius = CornerRadius(stroke * 0.6f, stroke * 0.6f)
        )
        if (isPinned) {
            drawCircle(
                color = EquipCrimsonPin,
                radius = stroke * 0.85f,
                center = Offset(left + width * 0.50f, py + plateGap * 0.34f)
            )
        }
    }
}

internal fun DrawScope.drawKettlebellVector() {
    val u = min(size.width, size.height)
    val cx = size.width * 0.50f
    val cy = size.height * 0.56f
    val stroke = u * 0.055f

    // Rear medium kettlebell (charcoal)
    val bx = cx + u * 0.20f
    val by = cy + u * 0.05f
    drawArc(
        color = EquipFrameDark,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(bx - u * 0.13f, by - u * 0.32f),
        size = Size(u * 0.26f, u * 0.32f),
        style = Stroke(width = stroke * 0.85f, cap = StrokeCap.Round)
    )
    drawCircle(EquipFrameMid, radius = u * 0.19f, center = Offset(bx, by + u * 0.03f))
    drawCircle(EquipChrome.copy(alpha = 0.35f), radius = u * 0.05f, center = Offset(bx - u * 0.06f, by - u * 0.02f))
    // Flat bottom trim
    drawRect(EquipBgIvory, topLeft = Offset(bx - u * 0.20f, by + u * 0.19f), size = Size(u * 0.40f, u * 0.06f))
    drawLine(EquipFrameDark, Offset(bx - u * 0.13f, by + u * 0.19f), Offset(bx + u * 0.13f, by + u * 0.19f), strokeWidth = stroke * 0.55f, cap = StrokeCap.Round)

    // Front large kettlebell (Clinical Sage with crimson weight band)
    val fx = cx - u * 0.10f
    val fy = cy + u * 0.02f
    drawArc(
        color = EquipFrameDark,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(fx - u * 0.17f, fy - u * 0.41f),
        size = Size(u * 0.34f, u * 0.42f),
        style = Stroke(width = stroke * 1.15f, cap = StrokeCap.Round)
    )
    drawCircle(EquipSagePad, radius = u * 0.25f, center = Offset(fx, fy + u * 0.02f))
    drawCircle(EquipSageLight, radius = u * 0.075f, center = Offset(fx - u * 0.08f, fy - u * 0.06f))
    // Crimson weight collar band
    drawLine(
        EquipCrimsonPin,
        Offset(fx - u * 0.15f, fy - u * 0.19f),
        Offset(fx + u * 0.15f, fy - u * 0.19f),
        strokeWidth = stroke * 0.65f,
        cap = StrokeCap.Round
    )
    drawRect(EquipBgIvory, topLeft = Offset(fx - u * 0.26f, fy + u * 0.23f), size = Size(u * 0.52f, u * 0.06f))
    drawLine(EquipFrameDark, Offset(fx - u * 0.17f, fy + u * 0.23f), Offset(fx + u * 0.17f, fy + u * 0.23f), strokeWidth = stroke * 0.65f, cap = StrokeCap.Round)
}

internal fun DrawScope.drawAnkleWeightsVector() {
    val u = min(size.width, size.height)
    val cx = size.width * 0.50f
    val cy = size.height * 0.54f
    val stroke = u * 0.024f

    fun drawCuff(leftX: Float, topY: Float, bodyColor: Color, strapColor: Color) {
        val cw = u * 0.44f
        val ch = u * 0.31f
        drawRoundRect(bodyColor, Offset(leftX, topY), Size(cw, ch), CornerRadius(u * 0.08f, u * 0.08f))
        // Quilted weight compartments
        for (i in 1..3) {
            val sx = leftX + cw * (i / 4f)
            drawLine(
                EquipBgIvory.copy(alpha = 0.45f),
                Offset(sx, topY + u * 0.03f),
                Offset(sx, topY + ch - u * 0.03f),
                strokeWidth = stroke
            )
        }
        // Velcro strap
        drawRoundRect(
            strapColor,
            Offset(leftX - u * 0.03f, topY + ch * 0.36f),
            Size(cw + u * 0.06f, ch * 0.28f),
            CornerRadius(u * 0.03f, u * 0.03f)
        )
        // Crimson stitching accent
        drawLine(
            EquipCrimsonPin,
            Offset(leftX + u * 0.03f, topY + ch * 0.50f),
            Offset(leftX + cw * 0.34f, topY + ch * 0.50f),
            strokeWidth = stroke * 0.9f,
            cap = StrokeCap.Round
        )
        // Steel D-ring buckle
        drawCircle(
            EquipChrome,
            radius = u * 0.045f,
            center = Offset(leftX + cw + u * 0.02f, topY + ch * 0.50f),
            style = Stroke(width = stroke * 1.4f)
        )
    }

    drawCuff(cx - u * 0.44f, cy - u * 0.22f, EquipFrameDark, EquipSageLight)
    drawCuff(cx - u * 0.02f, cy - u * 0.02f, EquipSagePad, EquipFrameDark)
}

internal fun DrawScope.drawTreadmillVector() {
    val u = min(size.width, size.height)
    val cx = size.width * 0.50f
    val baseY = size.height * 0.80f
    val stroke = u * 0.044f

    // Running belt deck (slight 4-degree incline)
    val deckLeft = Offset(cx - u * 0.48f, baseY)
    val deckRight = Offset(cx + u * 0.36f, baseY - u * 0.07f)
    drawLine(EquipFrameDark, deckLeft, deckRight, strokeWidth = stroke * 1.9f, cap = StrokeCap.Round)
    drawLine(EquipSagePad, Offset(deckLeft.x + u * 0.06f, deckLeft.y - u * 0.03f), Offset(deckRight.x - u * 0.08f, deckRight.y - u * 0.03f), strokeWidth = stroke * 0.7f, cap = StrokeCap.Round)

    // Rear roller & front motor hood
    drawCircle(EquipChrome, radius = u * 0.042f, center = deckLeft)
    drawRoundRect(
        EquipFrameMid,
        topLeft = Offset(cx + u * 0.20f, baseY - u * 0.20f),
        size = Size(u * 0.24f, u * 0.14f),
        cornerRadius = CornerRadius(u * 0.05f, u * 0.05f)
    )

    // Angled front upright mast
    val mastTop = Offset(cx + u * 0.25f, baseY - u * 0.62f)
    drawLine(EquipFrameDark, Offset(cx + u * 0.34f, baseY - u * 0.16f), mastTop, strokeWidth = stroke * 1.15f, cap = StrokeCap.Round)

    // Side safety handrail
    drawLine(EquipChrome, Offset(cx + u * 0.25f, baseY - u * 0.46f), Offset(cx - u * 0.02f, baseY - u * 0.41f), strokeWidth = stroke * 0.72f, cap = StrokeCap.Round)

    // Digital console head
    val consolePath = Path().apply {
        moveTo(mastTop.x - u * 0.16f, mastTop.y + u * 0.04f)
        lineTo(mastTop.x + u * 0.12f, mastTop.y - u * 0.07f)
        lineTo(mastTop.x + u * 0.16f, mastTop.y + u * 0.03f)
        lineTo(mastTop.x - u * 0.12f, mastTop.y + u * 0.13f)
        close()
    }
    drawPath(consolePath, EquipFrameDark)
    // Screen & crimson emergency/start key
    drawCircle(EquipSageLight, radius = u * 0.028f, center = Offset(mastTop.x + u * 0.02f, mastTop.y + u * 0.01f))
    drawCircle(EquipCrimsonPin, radius = u * 0.025f, center = Offset(mastTop.x - u * 0.07f, mastTop.y + u * 0.05f))
}

internal fun DrawScope.drawStationaryBikeVector() {
    val u = min(size.width, size.height)
    val cx = size.width * 0.50f
    val baseY = size.height * 0.81f
    val stroke = u * 0.042f

    // Base floor stabilizer bar
    drawLine(EquipFrameDark, Offset(cx - u * 0.42f, baseY), Offset(cx + u * 0.42f, baseY), strokeWidth = stroke * 1.1f, cap = StrokeCap.Round)

    // Front flywheel
    val wheelCenter = Offset(cx + u * 0.27f, baseY - u * 0.19f)
    drawCircle(EquipFrameMid, radius = u * 0.165f, center = wheelCenter)
    drawCircle(EquipChrome, radius = u * 0.115f, center = wheelCenter, style = Stroke(width = stroke * 0.7f))
    drawCircle(EquipSagePad, radius = u * 0.045f, center = wheelCenter)

    // Crank hub
    val crankCenter = Offset(cx - u * 0.06f, baseY - u * 0.18f)

    // Main bike frame triangle
    drawLine(EquipFrameDark, crankCenter, wheelCenter, strokeWidth = stroke * 0.95f, cap = StrokeCap.Round)
    drawLine(EquipFrameDark, crankCenter, Offset(cx + u * 0.18f, baseY - u * 0.46f), strokeWidth = stroke * 1.0f, cap = StrokeCap.Round)
    drawLine(EquipFrameDark, Offset(cx - u * 0.28f, baseY), crankCenter, strokeWidth = stroke * 0.95f, cap = StrokeCap.Round)
    // Seat post
    drawLine(EquipChrome, crankCenter, Offset(cx - u * 0.24f, baseY - u * 0.50f), strokeWidth = stroke * 0.85f, cap = StrokeCap.Round)
    // Ergonomic sage saddle
    drawRoundRect(
        EquipSagePad,
        topLeft = Offset(cx - u * 0.34f, baseY - u * 0.54f),
        size = Size(u * 0.21f, u * 0.075f),
        cornerRadius = CornerRadius(u * 0.04f, u * 0.04f)
    )

    // Front handlebar stem + curved aero grip
    val stemTop = Offset(cx + u * 0.22f, baseY - u * 0.58f)
    drawLine(EquipChrome, Offset(cx + u * 0.18f, baseY - u * 0.44f), stemTop, strokeWidth = stroke * 0.85f, cap = StrokeCap.Round)
    drawLine(EquipFrameDark, Offset(stemTop.x - u * 0.12f, stemTop.y), Offset(stemTop.x + u * 0.08f, stemTop.y - u * 0.04f), strokeWidth = stroke * 0.95f, cap = StrokeCap.Round)
    // Crimson resistance dial on frame
    drawCircle(EquipCrimsonPin, radius = u * 0.036f, center = Offset(cx + u * 0.11f, baseY - u * 0.36f))

    // Pedal crank arm & pedal
    drawCircle(EquipFrameDark, radius = u * 0.065f, center = crankCenter)
    drawLine(EquipChrome, crankCenter, Offset(crankCenter.x - u * 0.09f, crankCenter.y + u * 0.09f), strokeWidth = stroke * 0.6f, cap = StrokeCap.Round)
    drawLine(EquipSagePad, Offset(crankCenter.x - u * 0.14f, crankCenter.y + u * 0.09f), Offset(crankCenter.x - u * 0.04f, crankCenter.y + u * 0.09f), strokeWidth = stroke * 0.75f, cap = StrokeCap.Round)
}

internal fun DrawScope.drawEllipticalVector() {
    val u = min(size.width, size.height)
    val cx = size.width * 0.50f
    val baseY = size.height * 0.81f
    val stroke = u * 0.042f

    // Main floor rail
    drawLine(EquipFrameDark, Offset(cx - u * 0.45f, baseY), Offset(cx + u * 0.45f, baseY), strokeWidth = stroke * 1.1f, cap = StrokeCap.Round)
    // Front flywheel housing
    val hub = Offset(cx + u * 0.26f, baseY - u * 0.17f)
    drawCircle(EquipSagePad, radius = u * 0.155f, center = hub)
    drawCircle(EquipBgIvory, radius = u * 0.06f, center = hub)
    drawCircle(EquipCrimsonPin, radius = u * 0.025f, center = hub)

    // Front upright console mast
    val mastTop = Offset(cx + u * 0.30f, baseY - u * 0.62f)
    drawLine(EquipFrameDark, Offset(cx + u * 0.27f, baseY - u * 0.18f), mastTop, strokeWidth = stroke * 1.1f, cap = StrokeCap.Round)
    drawRoundRect(
        EquipFrameDark,
        topLeft = Offset(mastTop.x - u * 0.12f, mastTop.y - u * 0.06f),
        size = Size(u * 0.18f, u * 0.11f),
        cornerRadius = CornerRadius(u * 0.03f, u * 0.03f)
    )
    drawLine(EquipSageLight, Offset(mastTop.x - u * 0.08f, mastTop.y - u * 0.01f), Offset(mastTop.x + u * 0.02f, mastTop.y - u * 0.01f), strokeWidth = stroke * 0.45f, cap = StrokeCap.Round)

    // Twin articulating arm poles
    drawLine(EquipChrome, Offset(cx + u * 0.20f, baseY - u * 0.55f), Offset(cx + u * 0.07f, baseY - u * 0.14f), strokeWidth = stroke * 0.78f, cap = StrokeCap.Round)
    drawLine(EquipSageLight, Offset(cx + u * 0.10f, baseY - u * 0.52f), Offset(cx - u * 0.03f, baseY - u * 0.12f), strokeWidth = stroke * 0.78f, cap = StrokeCap.Round)

    // Stride rails & offset foot pedals
    drawLine(EquipChrome, hub, Offset(cx - u * 0.38f, baseY - u * 0.21f), strokeWidth = stroke * 0.62f, cap = StrokeCap.Round)
    drawLine(EquipFrameDark, hub, Offset(cx - u * 0.30f, baseY - u * 0.10f), strokeWidth = stroke * 0.62f, cap = StrokeCap.Round)
    drawRoundRect(EquipSagePad, Offset(cx - u * 0.42f, baseY - u * 0.26f), Size(u * 0.18f, u * 0.065f), CornerRadius(u * 0.025f, u * 0.025f))
    drawRoundRect(EquipFrameDark, Offset(cx - u * 0.34f, baseY - u * 0.14f), Size(u * 0.18f, u * 0.065f), CornerRadius(u * 0.025f, u * 0.025f))
}

internal fun DrawScope.drawAdjustableBenchVector() {
    val u = min(size.width, size.height)
    val cx = size.width * 0.50f
    val baseY = size.height * 0.80f
    val stroke = u * 0.044f

    // Base chassis beam & rubber feet
    drawLine(EquipFrameDark, Offset(cx - u * 0.40f, baseY), Offset(cx + u * 0.40f, baseY), strokeWidth = stroke * 1.1f, cap = StrokeCap.Round)
    // Vertical support pillars
    drawLine(EquipFrameDark, Offset(cx - u * 0.26f, baseY), Offset(cx - u * 0.26f, baseY - u * 0.26f), strokeWidth = stroke * 1.0f, cap = StrokeCap.Round)
    drawLine(EquipFrameDark, Offset(cx + u * 0.24f, baseY), Offset(cx + u * 0.24f, baseY - u * 0.24f), strokeWidth = stroke * 1.0f, cap = StrokeCap.Round)
    // Horizontal main spine
    drawLine(EquipFrameDark, Offset(cx - u * 0.32f, baseY - u * 0.24f), Offset(cx + u * 0.32f, baseY - u * 0.24f), strokeWidth = stroke * 1.0f, cap = StrokeCap.Round)

    // Incline chrome ladder strut & crimson selector pin
    drawLine(EquipChrome, Offset(cx - u * 0.18f, baseY - u * 0.24f), Offset(cx - u * 0.26f, baseY - u * 0.47f), strokeWidth = stroke * 0.72f, cap = StrokeCap.Round)
    drawCircle(EquipCrimsonPin, radius = u * 0.036f, center = Offset(cx - u * 0.18f, baseY - u * 0.24f))

    // Angled backrest cushion (Clinical Sage)
    drawLine(
        EquipSagePad,
        Offset(cx - u * 0.02f, baseY - u * 0.28f),
        Offset(cx - u * 0.34f, baseY - u * 0.58f),
        strokeWidth = stroke * 2.15f,
        cap = StrokeCap.Round
    )
    drawLine(
        EquipSageLight,
        Offset(cx - u * 0.04f, baseY - u * 0.30f),
        Offset(cx - u * 0.31f, baseY - u * 0.55f),
        strokeWidth = stroke * 0.55f,
        cap = StrokeCap.Round
    )

    // Seat pad
    drawRoundRect(
        EquipSagePad,
        topLeft = Offset(cx + u * 0.04f, baseY - u * 0.32f),
        size = Size(u * 0.29f, u * 0.09f),
        cornerRadius = CornerRadius(u * 0.035f, u * 0.035f)
    )
    // Rear transport wheel
    drawCircle(EquipChrome, radius = u * 0.04f, center = Offset(cx - u * 0.40f, baseY))
}

internal fun DrawScope.drawMatBandsVector() {
    val u = min(size.width, size.height)
    val cx = size.width * 0.50f
    val baseY = size.height * 0.78f
    val stroke = u * 0.036f

    // Unrolled flat mat section
    drawRoundRect(
        EquipSagePad,
        topLeft = Offset(cx - u * 0.44f, baseY - u * 0.10f),
        size = Size(u * 0.68f, u * 0.11f),
        cornerRadius = CornerRadius(u * 0.03f, u * 0.03f)
    )
    // Rolled cylinder end of mat
    val rollCenter = Offset(cx + u * 0.24f, baseY - u * 0.12f)
    drawCircle(EquipSageLight, radius = u * 0.135f, center = rollCenter)
    drawCircle(EquipBgIvory, radius = u * 0.09f, center = rollCenter, style = Stroke(width = stroke * 0.7f))
    drawCircle(EquipFrameDark, radius = u * 0.045f, center = rollCenter, style = Stroke(width = stroke * 0.6f))

    // 3 stacked fabric mini-bands floating cleanly above the mat
    fun drawBand(offsetX: Float, offsetY: Float, bandColor: Color) {
        drawOval(
            color = bandColor,
            topLeft = Offset(offsetX, offsetY),
            size = Size(u * 0.38f, u * 0.14f),
            style = Stroke(width = stroke * 1.45f)
        )
    }

    drawBand(cx - u * 0.42f, baseY - u * 0.34f, EquipFrameDark)
    drawBand(cx - u * 0.34f, baseY - u * 0.46f, EquipSageLight)
    drawBand(cx - u * 0.26f, baseY - u * 0.57f, EquipCrimsonPin)
}

internal fun DrawScope.drawSwissBallVector() {
    val u = min(size.width, size.height)
    val cx = size.width * 0.50f
    val cy = size.height * 0.49f
    val r = u * 0.33f
    val stroke = u * 0.025f

    // Main sphere
    drawCircle(EquipSagePad, radius = r, center = Offset(cx, cy))
    // Subtle inner specular highlight
    drawCircle(EquipSageLight, radius = r * 0.32f, center = Offset(cx - r * 0.30f, cy - r * 0.28f))
    // Technical posture rings (equatorial & meridian)
    drawOval(
        color = EquipBgIvory.copy(alpha = 0.55f),
        topLeft = Offset(cx - r * 0.96f, cy - r * 0.22f),
        size = Size(r * 1.92f, r * 0.44f),
        style = Stroke(width = stroke)
    )
    drawOval(
        color = EquipBgIvory.copy(alpha = 0.32f),
        topLeft = Offset(cx - r * 0.32f, cy - r * 0.96f),
        size = Size(r * 0.64f, r * 1.92f),
        style = Stroke(width = stroke * 0.85f)
    )
    // Rim outline + crimson valve plug
    drawCircle(EquipFrameDark, radius = r, center = Offset(cx, cy), style = Stroke(width = stroke * 1.1f))
    drawCircle(EquipCrimsonPin, radius = u * 0.03f, center = Offset(cx + r * 0.42f, cy - r * 0.35f))
}

internal fun DrawScope.drawCustomGenericVector() {
    val u = min(size.width, size.height)
    val cx = size.width * 0.50f
    val cy = size.height * 0.49f
    val stroke = u * 0.042f

    // Architectural machine frame blueprint silhouette
    drawRoundRect(
        EquipFrameDark,
        topLeft = Offset(cx - u * 0.34f, cy - u * 0.30f),
        size = Size(u * 0.68f, u * 0.58f),
        cornerRadius = CornerRadius(u * 0.08f, u * 0.08f),
        style = Stroke(width = stroke)
    )
    // Precision pulley/cam emblem inside
    drawCircle(EquipSagePad, radius = u * 0.16f, center = Offset(cx, cy - u * 0.02f))
    drawCircle(EquipBgIvory, radius = u * 0.07f, center = Offset(cx, cy - u * 0.02f))
    drawCircle(EquipCrimsonPin, radius = u * 0.032f, center = Offset(cx, cy - u * 0.02f))
    // Diagonal tension cable
    drawLine(EquipChrome, Offset(cx - u * 0.24f, cy + u * 0.18f), Offset(cx + u * 0.24f, cy - u * 0.20f), strokeWidth = stroke * 0.6f, cap = StrokeCap.Round)
    // Base pads
    drawLine(EquipSageLight, Offset(cx - u * 0.22f, cy + u * 0.28f), Offset(cx + u * 0.22f, cy + u * 0.28f), strokeWidth = stroke * 1.2f, cap = StrokeCap.Round)
}
