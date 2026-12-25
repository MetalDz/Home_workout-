package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.data.DemoAnimationType
import com.example.ui.theme.PlayerCardElevated
import com.example.ui.theme.PlayerOutline
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.VitalityTealLight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val STUDIO_BG_TOP = Color(0xFF151920)
private val STUDIO_BG_BOTTOM = Color(0xFF0E1116)
private val ATHLETE_BODY_COLOR = Color(0xFFF3F5F8)
private val STUDIO_BACKDROP_BRUSH = Brush.verticalGradient(colors = listOf(STUDIO_BG_TOP, STUDIO_BG_BOTTOM))
private val GRID_COLOR = PlayerOutline.copy(alpha = 0.25f)
private val RING_STROKE_4 = Stroke(width = 4f)
private val ORBIT_STROKE = Stroke(width = 2.5f)
private val PAUSED_PHASE_STATE = mutableFloatStateOf(0.35f)

private class DemoDrawCache {
    val spinePath = Path()
    private var lastHeadWidth = -1f
    private var cachedHeadStroke = Stroke(width = 1f)
    private var lastSpineWidth = -1f
    private var cachedSpineStroke = Stroke(width = 1f, cap = StrokeCap.Round)

    fun headStroke(width: Float): Stroke {
        if (width != lastHeadWidth) {
            lastHeadWidth = width
            cachedHeadStroke = Stroke(width = width)
        }
        return cachedHeadStroke
    }

    fun spineStroke(width: Float): Stroke {
        if (width != lastSpineWidth) {
            lastSpineWidth = width
            cachedSpineStroke = Stroke(width = width, cap = StrokeCap.Round)
        }
        return cachedSpineStroke
    }
}

/**
 * Animated 60fps biomechanical form demonstration stage rendered on Compose Canvas.
 * Suspends the infinite frame loop while paused and hoists static brushes to cut
 * per-frame allocations.
 */
@Composable
fun ExerciseDemoCanvas(
    animationType: DemoAnimationType,
    isPlaying: Boolean,
    speedMultiplier: Float = 1f,
    accentColor: Color = PulseCoral,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val cycleMs = when (animationType) {
        DemoAnimationType.JUMPING_JACK,
        DemoAnimationType.HIGH_KNEE,
        DemoAnimationType.MOUNTAIN_CLIMBER,
        DemoAnimationType.JAB_CROSS -> 1050
        DemoAnimationType.BURPEE -> 2400
        DemoAnimationType.PLANK,
        DemoAnimationType.WALL_SIT,
        DemoAnimationType.HORSE_STANCE,
        DemoAnimationType.HOLLOW_HOLD -> 2600
        DemoAnimationType.STRETCH,
        DemoAnimationType.TORSO_TWIST -> 2600
        DemoAnimationType.STOMACH_VACUUM -> 4200
        DemoAnimationType.BREATH_FOCUS -> 4800
        DemoAnimationType.TENDON_HOLD -> 3400
        DemoAnimationType.SUPERMAN -> 2400
        DemoAnimationType.DEAD_BUG -> 2800
        DemoAnimationType.ARM_CIRCLES -> 1500
        else -> 1900
    }
    val adjustedMs = (cycleMs / speedMultiplier.coerceIn(0.5f, 1.5f)).toInt()

    val phaseState: State<Float> = if (isPlaying) {
        val infinite = rememberInfiniteTransition(label = "exercise_demo")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = adjustedMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "demo_phase"
        )
    } else {
        PAUSED_PHASE_STATE
    }
    val drawCache = remember { DemoDrawCache() }

    Canvas(modifier = modifier) {
        // Read phase exclusively in the Draw phase so 60fps animation triggers zero recompositions
        val phase = phaseState.value
        val wave = ((sin(phase * 2.0 * PI - PI / 2.0) + 1.0) / 2.0).toFloat()
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val groundY = h * (if (compact) 0.80f else 0.82f)
        val unit = minOf(w, h) * (if (compact) 0.085f else 0.09f)

        // Studio backdrop
        drawRect(brush = STUDIO_BACKDROP_BRUSH)

        if (!compact) {
            // Subtle perspective grid lines
            for (i in 1..4) {
                val y = h * (0.16f * i)
                drawLine(GRID_COLOR, Offset(w * 0.08f, y), Offset(w * 0.92f, y), strokeWidth = 1f)
            }
            // Breathing layered halo behind athlete (avoids per-frame radialGradient allocation)
            val haloRadius = minOf(w, h) * (0.42f + 0.05f * wave)
            val haloCenter = Offset(cx, h * 0.48f)
            val peakAlpha = 0.14f + 0.08f * wave
            drawCircle(color = accentColor.copy(alpha = peakAlpha * 0.35f), radius = haloRadius, center = haloCenter)
            drawCircle(color = accentColor.copy(alpha = peakAlpha * 0.65f), radius = haloRadius * 0.68f, center = haloCenter)
            drawCircle(color = accentColor.copy(alpha = peakAlpha), radius = haloRadius * 0.40f, center = haloCenter)
        }

        // Exercise Mat
        val matWidth = w * (if (compact) 0.68f else 0.64f)
        val matHeight = if (compact) 4f else 8f
        drawRoundRect(
            color = PlayerCardElevated,
            topLeft = Offset(cx - matWidth / 2f, groundY),
            size = Size(matWidth, matHeight),
            cornerRadius = CornerRadius(matHeight / 2f, matHeight / 2f)
        )
        drawLine(
            color = accentColor.copy(alpha = 0.55f),
            start = Offset(cx - matWidth * 0.42f, groundY + 1f),
            end = Offset(cx + matWidth * 0.42f, groundY + 1f),
            strokeWidth = if (compact) 1.5f else 2.5f,
            cap = StrokeCap.Round
        )

        val limbWidth = if (compact) unit * 0.62f else unit * 0.68f
        val bodyColor = ATHLETE_BODY_COLOR
        val headStroke = drawCache.headStroke(unit * 0.56f * 0.22f)

        when (animationType) {
            DemoAnimationType.JUMPING_JACK -> drawJumpingJack(cx, groundY, unit, wave, bodyColor, accentColor, limbWidth, headStroke)
            DemoAnimationType.SQUAT -> drawSquat(cx, groundY, unit, wave, bodyColor, accentColor, limbWidth, headStroke)
            DemoAnimationType.PUSH_UP -> drawPushUp(cx, groundY, unit, wave, bodyColor, accentColor, limbWidth, headStroke)
            DemoAnimationType.PLANK -> drawPlank(cx, groundY, unit, wave, bodyColor, accentColor, limbWidth, headStroke)
            DemoAnimationType.LUNGE -> drawLunge(cx, groundY, unit, wave, bodyColor, accentColor, limbWidth, headStroke)
            DemoAnimationType.MOUNTAIN_CLIMBER -> drawMountainClimber(cx, groundY, unit, phase, bodyColor, accentColor, limbWidth, headStroke)
            DemoAnimationType.HIGH_KNEE -> drawHighKnee(cx, groundY, unit, phase, bodyColor, accentColor, limbWidth, headStroke)
            DemoAnimationType.GLUTE_BRIDGE -> drawGluteBridge(cx, groundY, unit, wave, bodyColor, accentColor, limbWidth, headStroke)
            DemoAnimationType.CRUNCH -> drawCrunch(cx, groundY, unit, wave, bodyColor, accentColor, limbWidth, headStroke)
            DemoAnimationType.BICYCLE_CRUNCH -> drawBicycleCrunch(cx, groundY, unit, phase, bodyColor, accentColor, limbWidth, headStroke)
            DemoAnimationType.BURPEE -> drawBurpee(cx, groundY, unit, phase, bodyColor, accentColor, limbWidth, headStroke)
            DemoAnimationType.SHOULDER_TAP -> drawShoulderTap(cx, groundY, unit, phase, bodyColor, accentColor, limbWidth, headStroke)
            DemoAnimationType.RUSSIAN_TWIST -> drawRussianTwist(cx, groundY, unit, wave, bodyColor, accentColor, limbWidth, headStroke)
            DemoAnimationType.WALL_SIT -> drawWallSit(cx, groundY, unit, wave, bodyColor, accentColor, limbWidth, headStroke)
            DemoAnimationType.STRETCH -> drawStretch(cx, groundY, unit, wave, bodyColor, accentColor, limbWidth, headStroke)
            DemoAnimationType.CALF_RAISE -> drawCalfRaise(cx, groundY, unit, wave, bodyColor, accentColor, limbWidth, headStroke)
            DemoAnimationType.PIKE_PUSH_UP -> drawPikePushUp(cx, groundY, unit, wave, bodyColor, accentColor, limbWidth, headStroke)
            DemoAnimationType.HORSE_STANCE -> drawHorseStance(cx, groundY, unit, wave, bodyColor, accentColor, limbWidth, headStroke)
            DemoAnimationType.MARTIAL_KICK -> drawMartialKick(cx, groundY, unit, phase, bodyColor, accentColor, limbWidth, headStroke)
            DemoAnimationType.JAB_CROSS -> drawJabCross(cx, groundY, unit, phase, bodyColor, accentColor, limbWidth, headStroke)
            DemoAnimationType.HOLLOW_HOLD -> drawHollowHold(cx, groundY, unit, wave, bodyColor, accentColor, limbWidth, headStroke)
            DemoAnimationType.ARM_CIRCLES -> drawArmCircles(cx, groundY, unit, phase, bodyColor, accentColor, limbWidth, headStroke)
            DemoAnimationType.TORSO_TWIST -> drawTorsoTwist(cx, groundY, unit, phase, bodyColor, accentColor, limbWidth, headStroke)
            DemoAnimationType.STOMACH_VACUUM -> drawStomachVacuum(cx, groundY, unit, wave, bodyColor, accentColor, limbWidth, drawCache.spinePath, drawCache.spineStroke(limbWidth * 1.15f), headStroke)
            DemoAnimationType.BREATH_FOCUS -> drawBreathFocus(cx, groundY, unit, wave, bodyColor, accentColor, limbWidth, headStroke)
            DemoAnimationType.DEAD_BUG -> drawDeadBug(cx, groundY, unit, phase, bodyColor, accentColor, limbWidth, headStroke)
            DemoAnimationType.SUPERMAN -> drawSuperman(cx, groundY, unit, wave, bodyColor, accentColor, limbWidth, headStroke)
            DemoAnimationType.TRICEP_DIP -> drawTricepDip(cx, groundY, unit, wave, bodyColor, accentColor, limbWidth, headStroke)
            DemoAnimationType.TENDON_HOLD -> drawTendonHold(cx, groundY, unit, wave, bodyColor, accentColor, limbWidth, headStroke)
        }

        // Tempo progress bar along bottom edge when not compact
        if (!compact) {
            val barW = w * 0.84f
            val barLeft = cx - barW / 2f
            val barY = h - 18f
            drawLine(
                color = PlayerOutline,
                start = Offset(barLeft, barY),
                end = Offset(barLeft + barW, barY),
                strokeWidth = 5f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = VitalityTealLight,
                start = Offset(barLeft, barY),
                end = Offset(barLeft + barW * wave, barY),
                strokeWidth = 5f,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.joint(p: Offset, r: Float, color: Color) {
    drawCircle(color = color, radius = r, center = p)
}

private fun DrawScope.limb(a: Offset, b: Offset, width: Float, color: Color) {
    drawLine(color = color, start = a, end = b, strokeWidth = width, cap = StrokeCap.Round)
}

private fun DrawScope.head(center: Offset, r: Float, color: Color, accent: Color, ringStroke: Stroke) {
    drawCircle(color = color, radius = r, center = center)
    drawCircle(color = accent, radius = r * 1.15f, center = center, style = ringStroke)
}

private fun DrawScope.drawJumpingJack(
    cx: Float, groundY: Float, u: Float, w: Float, body: Color, accent: Color, lw: Float, hs: Stroke
) {
    val jumpOffset = -w * u * 0.9f
    val hip = Offset(cx, groundY - u * 3.1f + jumpOffset)
    val shoulder = Offset(cx, hip.y - u * 2.15f)
    val footSpread = u * (0.45f + w * 1.55f)
    val kneeSpread = footSpread * 0.65f
    val handX = u * (0.6f + w * 1.75f)
    val handY = shoulder.y + u * (1.8f - w * 3.4f)

    // Legs
    limb(hip, Offset(cx - kneeSpread, (hip.y + groundY + jumpOffset) / 2f), lw, body)
    limb(Offset(cx - kneeSpread, (hip.y + groundY + jumpOffset) / 2f), Offset(cx - footSpread, groundY + jumpOffset), lw, accent)
    limb(hip, Offset(cx + kneeSpread, (hip.y + groundY + jumpOffset) / 2f), lw, body)
    limb(Offset(cx + kneeSpread, (hip.y + groundY + jumpOffset) / 2f), Offset(cx + footSpread, groundY + jumpOffset), lw, accent)
    // Torso
    limb(hip, shoulder, lw * 1.15f, body)
    // Arms
    limb(shoulder, Offset(cx - handX, handY), lw * 0.9f, accent)
    limb(shoulder, Offset(cx + handX, handY), lw * 0.9f, accent)
    head(Offset(cx, shoulder.y - u * 0.95f), u * 0.58f, body, accent, hs)
    joint(hip, lw * 0.42f, accent)
}

private fun DrawScope.drawSquat(
    cx: Float, groundY: Float, u: Float, w: Float, body: Color, accent: Color, lw: Float, hs: Stroke
) {
    val hipDrop = w * u * 1.55f
    val hipBack = -w * u * 1.0f
    val foot = Offset(cx + u * 0.35f, groundY)
    val knee = Offset(cx + u * (0.35f + w * 0.95f), groundY - u * (1.65f - w * 0.25f))
    val hip = Offset(cx + hipBack, groundY - u * 3.2f + hipDrop)
    val shoulder = Offset(hip.x + u * (0.25f + w * 1.05f), hip.y - u * (2.2f - w * 0.45f))
    val hand = Offset(shoulder.x + u * (0.5f + w * 1.65f), shoulder.y + u * (1.1f - w * 1.1f))

    limb(foot, knee, lw, body)
    limb(knee, hip, lw, accent)
    limb(hip, shoulder, lw * 1.15f, body)
    limb(shoulder, hand, lw * 0.9f, accent)
    head(Offset(shoulder.x + u * 0.15f, shoulder.y - u * 0.95f), u * 0.56f, body, accent, hs)
    joint(knee, lw * 0.38f, accent)
    joint(hip, lw * 0.42f, accent)
}

private fun DrawScope.drawPushUp(
    cx: Float, groundY: Float, u: Float, w: Float, body: Color, accent: Color, lw: Float, hs: Stroke
) {
    val drop = w * u * 1.25f
    val toe = Offset(cx - u * 2.9f, groundY - u * 0.2f)
    val hip = Offset(cx - u * 0.5f, groundY - u * 1.55f + drop * 0.65f)
    val shoulder = Offset(cx + u * 1.85f, groundY - u * 2.55f + drop)
    val hand = Offset(cx + u * 2.15f, groundY - u * 0.1f)
    val elbow = Offset(shoulder.x - u * (0.1f + w * 0.7f), (shoulder.y + hand.y) / 2f + u * 0.05f)

    limb(toe, hip, lw, body)
    limb(hip, shoulder, lw * 1.15f, body)
    limb(shoulder, elbow, lw * 0.95f, accent)
    limb(elbow, hand, lw * 0.95f, accent)
    head(Offset(shoulder.x + u * 0.85f, shoulder.y - u * 0.35f), u * 0.52f, body, accent, hs)
    joint(hip, lw * 0.38f, accent)
}

private fun DrawScope.drawPlank(
    cx: Float, groundY: Float, u: Float, w: Float, body: Color, accent: Color, lw: Float, hs: Stroke
) {
    val breathe = (w - 0.5f) * u * 0.12f
    val toe = Offset(cx - u * 2.9f, groundY - u * 0.15f)
    val hip = Offset(cx - u * 0.5f, groundY - u * 1.25f + breathe)
    val shoulder = Offset(cx + u * 1.8f, groundY - u * 1.55f + breathe * 0.5f)
    val elbow = Offset(cx + u * 1.8f, groundY - u * 0.2f)
    val fist = Offset(cx + u * 2.7f, groundY - u * 0.2f)

    limb(toe, hip, lw, body)
    limb(hip, shoulder, lw * 1.15f, accent)
    limb(shoulder, elbow, lw * 0.9f, body)
    limb(elbow, fist, lw * 0.9f, body)
    head(Offset(shoulder.x + u * 0.9f, shoulder.y - u * 0.2f), u * 0.52f, body, accent, hs)
    // Core glow pulse
    drawCircle(accent.copy(alpha = 0.25f + 0.2f * w), u * 0.7f, hip)
}

private fun DrawScope.drawLunge(
    cx: Float, groundY: Float, u: Float, w: Float, body: Color, accent: Color, lw: Float, hs: Stroke
) {
    val drop = w * u * 1.25f
    val hip = Offset(cx, groundY - u * 3.15f + drop)
    val shoulder = Offset(cx + u * 0.1f, hip.y - u * 2.15f)
    val frontKnee = Offset(cx + u * 1.35f, groundY - u * (1.7f - w * 0.2f))
    val frontFoot = Offset(cx + u * 1.5f, groundY)
    val backKnee = Offset(cx - u * 1.15f, groundY - u * (1.6f - w * 1.25f))
    val backFoot = Offset(cx - u * 2.35f, groundY)

    limb(hip, backKnee, lw, body.copy(alpha = 0.65f))
    limb(backKnee, backFoot, lw, body.copy(alpha = 0.65f))
    limb(hip, frontKnee, lw, accent)
    limb(frontKnee, frontFoot, lw, accent)
    limb(hip, shoulder, lw * 1.15f, body)
    limb(shoulder, Offset(shoulder.x + u * 0.5f, shoulder.y + u * 1.2f), lw * 0.85f, body)
    head(Offset(shoulder.x, shoulder.y - u * 0.95f), u * 0.55f, body, accent, hs)
    joint(frontKnee, lw * 0.36f, accent)
}

private fun DrawScope.drawMountainClimber(
    cx: Float, groundY: Float, u: Float, phase: Float, body: Color, accent: Color, lw: Float, hs: Stroke
) {
    val drive = sin(phase * 2.0 * PI).toFloat()
    val hip = Offset(cx - u * 0.5f, groundY - u * 1.7f)
    val shoulder = Offset(cx + u * 1.85f, groundY - u * 2.55f)
    val hand = Offset(cx + u * 2.0f, groundY - u * 0.1f)
    val legA = Offset(cx - u * 2.8f + (drive * 0.5f + 0.5f) * u * 2.9f, groundY - u * (0.2f + (drive * 0.5f + 0.5f) * 0.9f))
    val legB = Offset(cx - u * 2.8f + (-drive * 0.5f + 0.5f) * u * 2.9f, groundY - u * (0.2f + (-drive * 0.5f + 0.5f) * 0.9f))

    limb(hip, legB, lw, body.copy(alpha = 0.65f))
    limb(hip, legA, lw, accent)
    limb(hip, shoulder, lw * 1.15f, body)
    limb(shoulder, hand, lw * 0.95f, body)
    head(Offset(shoulder.x + u * 0.85f, shoulder.y - u * 0.35f), u * 0.5f, body, accent, hs)
}

private fun DrawScope.drawHighKnee(
    cx: Float, groundY: Float, u: Float, phase: Float, body: Color, accent: Color, lw: Float, hs: Stroke
) {
    val s = sin(phase * 2.0 * PI).toFloat()
    val leftUp = s.coerceAtLeast(0f)
    val rightUp = (-s).coerceAtLeast(0f)
    val hip = Offset(cx, groundY - u * 3.2f)
    val shoulder = Offset(cx + u * 0.15f, hip.y - u * 2.15f)

    // Back leg
    val lk = Offset(cx + u * leftUp * 1.35f, groundY - u * (1.6f + leftUp * 1.4f))
    val lf = Offset(cx + u * leftUp * 1.15f, groundY - u * leftUp * 1.5f)
    val rk = Offset(cx + u * rightUp * 1.35f, groundY - u * (1.6f + rightUp * 1.4f))
    val rf = Offset(cx + u * rightUp * 1.15f, groundY - u * rightUp * 1.5f)

    limb(hip, rk, lw, body.copy(alpha = 0.7f))
    limb(rk, rf, lw, body.copy(alpha = 0.7f))
    limb(hip, lk, lw, accent)
    limb(lk, lf, lw, accent)
    limb(hip, shoulder, lw * 1.15f, body)
    limb(shoulder, Offset(shoulder.x + u * (s * 1.1f), shoulder.y + u * 1.1f), lw * 0.85f, accent)
    head(Offset(shoulder.x, shoulder.y - u * 0.95f), u * 0.55f, body, accent, hs)
}

private fun DrawScope.drawGluteBridge(
    cx: Float, groundY: Float, u: Float, w: Float, body: Color, accent: Color, lw: Float, hs: Stroke
) {
    val lift = w * u * 1.45f
    val shoulder = Offset(cx - u * 2.1f, groundY - u * 0.35f)
    val hip = Offset(cx - u * 0.15f, groundY - u * 0.35f - lift)
    val knee = Offset(cx + u * 1.35f, groundY - u * 1.95f)
    val foot = Offset(cx + u * 2.1f, groundY - u * 0.15f)

    limb(shoulder, hip, lw * 1.15f, accent)
    limb(hip, knee, lw, body)
    limb(knee, foot, lw, body)
    head(Offset(shoulder.x - u * 0.8f, shoulder.y - u * 0.25f), u * 0.52f, body, accent, hs)
    joint(hip, lw * 0.45f, accent)
}

private fun DrawScope.drawCrunch(
    cx: Float, groundY: Float, u: Float, w: Float, body: Color, accent: Color, lw: Float, hs: Stroke
) {
    val hip = Offset(cx - u * 0.3f, groundY - u * 0.35f)
    val shoulder = Offset(cx - u * (2.15f - w * 0.75f), groundY - u * (0.4f + w * 1.3f))
    val knee = Offset(cx + u * 1.25f, groundY - u * 1.95f)
    val foot = Offset(cx + u * 2.25f, groundY - u * 0.15f)

    limb(hip, knee, lw, body)
    limb(knee, foot, lw, body)
    limb(hip, shoulder, lw * 1.15f, accent)
    head(Offset(shoulder.x - u * 0.55f, shoulder.y - u * 0.65f), u * 0.52f, body, accent, hs)
}

private fun DrawScope.drawBicycleCrunch(
    cx: Float, groundY: Float, u: Float, phase: Float, body: Color, accent: Color, lw: Float, hs: Stroke
) {
    val s = sin(phase * 2.0 * PI).toFloat()
    val hip = Offset(cx - u * 0.3f, groundY - u * 0.45f)
    val shoulder = Offset(cx - u * 1.6f, groundY - u * (1.2f + kotlin.math.abs(s) * 0.5f))
    val kneeA = Offset(cx + u * (1.15f - s * 0.7f), groundY - u * (1.6f + s * 0.3f))
    val footA = Offset(kneeA.x + u * (1.1f - s * 0.6f), groundY - u * (1.1f + s * 0.25f))
    val kneeB = Offset(cx + u * (1.15f + s * 0.7f), groundY - u * (1.6f - s * 0.3f))

    limb(hip, kneeB, lw, body.copy(alpha = 0.65f))
    limb(hip, kneeA, lw, accent)
    limb(kneeA, footA, lw, accent)
    limb(hip, shoulder, lw * 1.15f, body)
    limb(shoulder, kneeA, lw * 0.75f, accent.copy(alpha = 0.85f))
    head(Offset(shoulder.x - u * 0.55f, shoulder.y - u * 0.65f), u * 0.5f, body, accent, hs)
}

private fun DrawScope.drawBurpee(
    cx: Float, groundY: Float, u: Float, phase: Float, body: Color, accent: Color, lw: Float, hs: Stroke
) {
    when {
        phase < 0.35f -> drawSquat(cx, groundY, u, phase / 0.35f, body, accent, lw, hs)
        phase < 0.72f -> drawPushUp(cx, groundY, u, sin(((phase - 0.35f) / 0.37f) * PI).toFloat(), body, accent, lw, hs)
        else -> drawJumpingJack(cx, groundY, u, sin(((phase - 0.72f) / 0.28f) * PI).toFloat(), body, accent, lw, hs)
    }
}

private fun DrawScope.drawShoulderTap(
    cx: Float, groundY: Float, u: Float, phase: Float, body: Color, accent: Color, lw: Float, hs: Stroke
) {
    val tap = sin(phase * 2.0 * PI).toFloat()
    val lift = kotlin.math.abs(tap)
    val toe = Offset(cx - u * 2.85f, groundY - u * 0.2f)
    val hip = Offset(cx - u * 0.45f, groundY - u * 1.55f)
    val shoulder = Offset(cx + u * 1.85f, groundY - u * 2.55f)
    val handFixed = Offset(cx + u * 2.1f, groundY - u * 0.1f)
    val handTap = Offset(
        cx + u * (2.1f - lift * 0.3f),
        groundY - u * (0.1f + lift * 2.3f)
    )

    limb(toe, hip, lw, body)
    limb(hip, shoulder, lw * 1.15f, body)
    limb(shoulder, handFixed, lw * 0.9f, body.copy(alpha = 0.7f))
    limb(shoulder, handTap, lw * 0.95f, accent)
    head(Offset(shoulder.x + u * 0.85f, shoulder.y - u * 0.35f), u * 0.52f, body, accent, hs)
}

private fun DrawScope.drawRussianTwist(
    cx: Float, groundY: Float, u: Float, w: Float, body: Color, accent: Color, lw: Float, hs: Stroke
) {
    val hip = Offset(cx - u * 0.2f, groundY - u * 0.35f)
    val shoulder = Offset(cx - u * 1.15f, groundY - u * 2.35f)
    val knee = Offset(cx + u * 1.35f, groundY - u * 1.65f)
    val foot = Offset(cx + u * 2.2f, groundY - u * 0.55f)
    val handX = (w - 0.5f) * u * 2.1f
    val hands = Offset(cx + handX, groundY - u * 1.95f)

    limb(hip, knee, lw, body)
    limb(knee, foot, lw, body)
    limb(hip, shoulder, lw * 1.15f, body)
    limb(shoulder, hands, lw * 0.9f, accent)
    joint(hands, u * 0.32f, accent)
    head(Offset(shoulder.x - u * 0.15f, shoulder.y - u * 0.88f), u * 0.52f, body, accent, hs)
}

private fun DrawScope.drawWallSit(
    cx: Float, groundY: Float, u: Float, w: Float, body: Color, accent: Color, lw: Float, hs: Stroke
) {
    val wallX = cx - u * 1.55f
    drawLine(
        color = PlayerOutline,
        start = Offset(wallX, groundY - u * 6.2f),
        end = Offset(wallX, groundY),
        strokeWidth = 6f,
        cap = StrokeCap.Round
    )
    val hip = Offset(wallX + u * 0.45f, groundY - u * 1.95f)
    val shoulder = Offset(wallX + u * 0.45f, groundY - u * 4.25f)
    val knee = Offset(hip.x + u * 1.95f, hip.y + (w - 0.5f) * u * 0.08f)
    val foot = Offset(knee.x, groundY)

    limb(hip, knee, lw, accent)
    limb(knee, foot, lw, accent)
    limb(hip, shoulder, lw * 1.15f, body)
    head(Offset(shoulder.x + u * 0.15f, shoulder.y - u * 0.9f), u * 0.54f, body, accent, hs)
}

private fun DrawScope.drawStretch(
    cx: Float, groundY: Float, u: Float, w: Float, body: Color, accent: Color, lw: Float, hs: Stroke
) {
    val tilt = sin(w * PI).toFloat() * u * 0.9f
    val hip = Offset(cx, groundY - u * 3.25f)
    val shoulder = Offset(cx + tilt * 0.65f, hip.y - u * 2.15f)
    val reach = Offset(shoulder.x + tilt * 1.05f, shoulder.y - u * 1.9f)

    limb(hip, Offset(cx - u * 0.6f, groundY), lw, body)
    limb(hip, Offset(cx + u * 0.6f, groundY), lw, body)
    limb(hip, shoulder, lw * 1.15f, body)
    limb(shoulder, reach, lw * 0.95f, accent)
    limb(shoulder, Offset(shoulder.x - u * 0.7f, reach.y + u * 0.25f), lw * 0.9f, accent)
    head(Offset(shoulder.x + tilt * 0.2f, shoulder.y - u * 0.92f), u * 0.55f, body, accent, hs)
}

private fun DrawScope.drawCalfRaise(
    cx: Float, groundY: Float, u: Float, w: Float, body: Color, accent: Color, lw: Float, hs: Stroke
) {
    val lift = w * u * 0.72f
    val hip = Offset(cx, groundY - u * 3.25f - lift)
    val shoulder = Offset(cx, hip.y - u * 2.15f)

    limb(hip, Offset(cx - u * 0.45f, groundY - lift * 0.65f), lw, body)
    limb(Offset(cx - u * 0.45f, groundY - lift * 0.65f), Offset(cx - u * 0.45f, groundY), lw, accent)
    limb(hip, Offset(cx + u * 0.45f, groundY - lift * 0.65f), lw, body)
    limb(Offset(cx + u * 0.45f, groundY - lift * 0.65f), Offset(cx + u * 0.45f, groundY), lw, accent)
    limb(hip, shoulder, lw * 1.15f, body)
    limb(shoulder, Offset(cx - u * 0.65f, shoulder.y + u * 1.5f), lw * 0.85f, body)
    limb(shoulder, Offset(cx + u * 0.65f, shoulder.y + u * 1.5f), lw * 0.85f, body)
    head(Offset(cx, shoulder.y - u * 0.92f), u * 0.55f, body, accent, hs)
}

private fun DrawScope.drawPikePushUp(
    cx: Float, groundY: Float, u: Float, w: Float, body: Color, accent: Color, lw: Float, hs: Stroke
) {
    val dip = w * u * 1.25f
    val foot = Offset(cx - u * 2.1f, groundY - u * 0.1f)
    val hand = Offset(cx + u * 2.0f, groundY - u * 0.1f)
    val hip = Offset(cx - u * 0.1f, groundY - u * 4.5f + dip * 0.25f)
    val shoulder = Offset(cx + u * 1.45f, groundY - u * 2.55f + dip)
    val elbow = Offset(shoulder.x + u * (0.1f + w * 0.55f), (shoulder.y + hand.y) / 2f)

    limb(foot, hip, lw, body)
    limb(hip, shoulder, lw * 1.15f, body)
    limb(shoulder, elbow, lw * 0.95f, accent)
    limb(elbow, hand, lw * 0.95f, accent)
    head(Offset(shoulder.x + u * 0.55f, shoulder.y + u * 0.45f), u * 0.5f, body, accent, hs)
    joint(hip, lw * 0.36f, accent)
}

private fun DrawScope.drawHorseStance(
    cx: Float, groundY: Float, u: Float, w: Float, body: Color, accent: Color, lw: Float, hs: Stroke
) {
    val breath = (w - 0.5f) * u * 0.18f
    val hip = Offset(cx, groundY - u * 2.15f + breath)
    val shoulder = Offset(cx, hip.y - u * 2.15f)
    val lk = Offset(cx - u * 1.85f, groundY - u * 1.85f)
    val rk = Offset(cx + u * 1.85f, groundY - u * 1.85f)
    val lf = Offset(cx - u * 1.95f, groundY)
    val rf = Offset(cx + u * 1.95f, groundY)
    val armOut = w * u * 0.7f

    limb(hip, lk, lw, accent)
    limb(lk, lf, lw, accent)
    limb(hip, rk, lw, accent)
    limb(rk, rf, lw, accent)
    limb(hip, shoulder, lw * 1.15f, body)
    // Chambered fists pushing subtly outward with breath
    limb(shoulder, Offset(cx - u * (1.25f + armOut * 0.5f), shoulder.y + u * 1.35f), lw * 0.88f, body)
    limb(shoulder, Offset(cx + u * (1.25f + armOut * 0.5f), shoulder.y + u * 1.35f), lw * 0.88f, body)
    joint(Offset(cx - u * (1.25f + armOut * 0.5f), shoulder.y + u * 1.35f), u * 0.28f, accent)
    joint(Offset(cx + u * (1.25f + armOut * 0.5f), shoulder.y + u * 1.35f), u * 0.28f, accent)
    head(Offset(cx, shoulder.y - u * 0.92f), u * 0.55f, body, accent, hs)
}

private fun DrawScope.drawMartialKick(
    cx: Float, groundY: Float, u: Float, phase: Float, body: Color, accent: Color, lw: Float, hs: Stroke
) {
    val kick = kotlin.math.abs(sin(phase * 2.0 * PI)).toFloat()
    val hip = Offset(cx - u * 0.2f, groundY - u * 3.15f)
    val shoulder = Offset(hip.x - u * kick * 0.45f, hip.y - u * 2.15f)
    val standingFoot = Offset(cx - u * 0.45f, groundY)
    val standingKnee = Offset(cx - u * 0.35f, groundY - u * 1.6f)
    val kickFoot = Offset(
        hip.x + u * (0.4f + kick * 2.6f),
        groundY - u * (kick * 3.6f)
    )
    val kickKnee = Offset(
        (hip.x + kickFoot.x) / 2f,
        (hip.y + kickFoot.y) / 2f - u * (0.25f * (1f - kick))
    )

    limb(hip, standingKnee, lw, body)
    limb(standingKnee, standingFoot, lw, body)
    limb(hip, kickKnee, lw, accent)
    limb(kickKnee, kickFoot, lw, accent)
    limb(hip, shoulder, lw * 1.15f, body)
    limb(shoulder, Offset(shoulder.x - u * 1.1f, shoulder.y + u * 0.8f), lw * 0.85f, body)
    limb(shoulder, Offset(shoulder.x + u * (0.9f + kick * 0.8f), shoulder.y - u * kick * 0.4f), lw * 0.85f, accent)
    head(Offset(shoulder.x, shoulder.y - u * 0.92f), u * 0.54f, body, accent, hs)
    joint(kickFoot, u * 0.28f, accent)
}

private fun DrawScope.drawJabCross(
    cx: Float, groundY: Float, u: Float, phase: Float, body: Color, accent: Color, lw: Float, hs: Stroke
) {
    val s = sin(phase * 2.0 * PI).toFloat()
    val hip = Offset(cx - u * 0.1f, groundY - u * 3.05f)
    val shoulder = Offset(cx + s * u * 0.25f, hip.y - u * 2.15f)
    val punchRight = s.coerceAtLeast(0f)
    val punchLeft = (-s).coerceAtLeast(0f)

    limb(hip, Offset(cx - u * 1.1f, groundY - u * 1.55f), lw, body)
    limb(Offset(cx - u * 1.1f, groundY - u * 1.55f), Offset(cx - u * 1.35f, groundY), lw, body)
    limb(hip, Offset(cx + u * 0.9f, groundY - u * 1.55f), lw, body)
    limb(Offset(cx + u * 0.9f, groundY - u * 1.55f), Offset(cx + u * 1.25f, groundY), lw, body)
    limb(hip, shoulder, lw * 1.15f, body)
    // Lead & rear strikes
    val handA = Offset(shoulder.x + u * (0.9f + punchRight * 1.85f), shoulder.y + u * (0.35f - punchRight * 0.35f))
    val handB = Offset(shoulder.x + u * (0.65f + punchLeft * 1.55f), shoulder.y + u * (0.55f - punchLeft * 0.35f))
    limb(shoulder, handB, lw * 0.85f, body.copy(alpha = 0.78f))
    limb(shoulder, handA, lw * 0.92f, accent)
    joint(handA, u * 0.30f, accent)
    head(Offset(shoulder.x + u * 0.1f, shoulder.y - u * 0.92f), u * 0.54f, body, accent, hs)
}

private fun DrawScope.drawHollowHold(
    cx: Float, groundY: Float, u: Float, w: Float, body: Color, accent: Color, lw: Float, hs: Stroke
) {
    val sway = (w - 0.5f) * u * 0.2f
    val hip = Offset(cx, groundY - u * 0.45f)
    val shoulder = Offset(cx - u * 1.75f, groundY - u * 1.35f + sway)
    val hand = Offset(shoulder.x - u * 1.35f, shoulder.y - u * 0.95f)
    val knee = Offset(cx + u * 1.35f, groundY - u * 0.85f - sway)
    val foot = Offset(cx + u * 2.75f, groundY - u * 1.45f - sway)

    limb(hip, knee, lw, accent)
    limb(knee, foot, lw, accent)
    limb(hip, shoulder, lw * 1.15f, body)
    limb(shoulder, hand, lw * 0.88f, accent)
    head(Offset(shoulder.x - u * 0.55f, shoulder.y - u * 0.55f), u * 0.5f, body, accent, hs)
    drawCircle(accent.copy(alpha = 0.24f + 0.18f * w), u * 0.65f, hip)
}

private fun DrawScope.drawArmCircles(
    cx: Float, groundY: Float, u: Float, phase: Float, body: Color, accent: Color, lw: Float, hs: Stroke
) {
    val angle = phase * 2.0 * PI
    val hip = Offset(cx, groundY - u * 3.1f)
    val shoulder = Offset(cx, hip.y - u * 2.15f)
    val r = u * 0.95f
    val leftBase = Offset(cx - u * 1.45f, shoulder.y + u * 0.1f)
    val rightBase = Offset(cx + u * 1.45f, shoulder.y + u * 0.1f)
    val leftHand = Offset(leftBase.x + cos(angle).toFloat() * r * 0.55f, leftBase.y + sin(angle).toFloat() * r)
    val rightHand = Offset(rightBase.x + cos(angle + PI).toFloat() * r * 0.55f, rightBase.y + sin(angle + PI).toFloat() * r)

    // Legs
    limb(hip, Offset(cx - u * 0.55f, groundY - u * 1.55f), lw, body)
    limb(Offset(cx - u * 0.55f, groundY - u * 1.55f), Offset(cx - u * 0.6f, groundY), lw, body)
    limb(hip, Offset(cx + u * 0.55f, groundY - u * 1.55f), lw, body)
    limb(Offset(cx + u * 0.55f, groundY - u * 1.55f), Offset(cx + u * 0.6f, groundY), lw, body)
    // Torso
    limb(hip, shoulder, lw * 1.15f, body)
    // Subtle circular orbit guides
    drawCircle(color = accent.copy(alpha = 0.28f), radius = r * 0.78f, center = leftBase, style = ORBIT_STROKE)
    drawCircle(color = accent.copy(alpha = 0.28f), radius = r * 0.78f, center = rightBase, style = ORBIT_STROKE)
    // Circling arms
    limb(shoulder, leftHand, lw * 0.88f, accent)
    limb(shoulder, rightHand, lw * 0.88f, accent)
    joint(leftHand, u * 0.26f, accent)
    joint(rightHand, u * 0.26f, accent)
    head(Offset(cx, shoulder.y - u * 0.92f), u * 0.55f, body, accent, hs)
}

private fun DrawScope.drawTorsoTwist(
    cx: Float, groundY: Float, u: Float, phase: Float, body: Color, accent: Color, lw: Float, hs: Stroke
) {
    val sway = sin(phase * 2.0 * PI).toFloat()
    val hip = Offset(cx, groundY - u * 3.05f)
    val shoulder = Offset(cx + sway * u * 0.22f, hip.y - u * 2.15f)
    val reachX = sway * u * 1.45f

    // Grounded wide stance
    limb(hip, Offset(cx - u * 0.85f, groundY - u * 1.5f), lw, body)
    limb(Offset(cx - u * 0.85f, groundY - u * 1.5f), Offset(cx - u * 0.95f, groundY), lw, body)
    limb(hip, Offset(cx + u * 0.85f, groundY - u * 1.5f), lw, body)
    limb(Offset(cx + u * 0.85f, groundY - u * 1.5f), Offset(cx + u * 0.95f, groundY), lw, body)
    // Torso
    limb(hip, shoulder, lw * 1.15f, body)
    // Sweeping elbows / hands
    val handL = Offset(shoulder.x + reachX - u * 0.85f, shoulder.y + u * 0.7f - kotlin.math.abs(sway) * u * 0.2f)
    val handR = Offset(shoulder.x + reachX + u * 0.85f, shoulder.y + u * 0.7f + kotlin.math.abs(sway) * u * 0.2f)
    limb(shoulder, handL, lw * 0.88f, accent)
    limb(shoulder, handR, lw * 0.88f, accent)
    joint(hip, lw * 0.44f, accent)
    head(Offset(shoulder.x, shoulder.y - u * 0.92f), u * 0.55f, body, accent, hs)
}

private fun DrawScope.drawStomachVacuum(
    cx: Float, groundY: Float, u: Float, w: Float, body: Color, accent: Color, lw: Float,
    spinePath: Path, spineStroke: Stroke, hs: Stroke
) {
    // w = 0 relaxed exhale start, w = 1 deep inward abdominal draw-in hold
    val hip = Offset(cx - u * 0.1f, groundY - u * 2.9f)
    val shoulder = Offset(cx + u * 0.25f, hip.y - u * 2.25f)
    val midSpine = Offset(cx - u * (0.05f + w * 0.35f), (hip.y + shoulder.y) / 2f)
    val bellyDraw = u * (0.45f - w * 0.42f)

    // Legs
    limb(hip, Offset(cx - u * 0.65f, groundY - u * 1.45f), lw, body)
    limb(Offset(cx - u * 0.65f, groundY - u * 1.45f), Offset(cx - u * 0.7f, groundY), lw, body)
    limb(hip, Offset(cx + u * 0.55f, groundY - u * 1.45f), lw, body)
    limb(Offset(cx + u * 0.55f, groundY - u * 1.45f), Offset(cx + u * 0.5f, groundY), lw, body)
    // Hands resting slightly forward on thighs
    limb(shoulder, Offset(cx + u * 0.85f, hip.y - u * 0.3f), lw * 0.85f, body)

    // Curved abdominal draw-in silhouette using hoisted Path and cached Stroke
    spinePath.reset()
    spinePath.moveTo(hip.x, hip.y)
    spinePath.quadraticTo(midSpine.x, midSpine.y, shoulder.x, shoulder.y)
    drawPath(spinePath, color = body, style = spineStroke)

    // Glowing TVA inward arrow/ring indicator
    val coreCenter = Offset(midSpine.x + bellyDraw + u * 0.25f, midSpine.y + u * 0.15f)
    drawCircle(
        color = accent.copy(alpha = 0.2f + 0.32f * w),
        radius = u * (1.05f - w * 0.45f),
        center = Offset(cx + u * 0.15f, midSpine.y + u * 0.15f),
        style = RING_STROKE_4
    )
    drawCircle(color = accent.copy(alpha = 0.45f + 0.45f * w), radius = u * 0.32f, center = coreCenter)
    // Inward pull indicator line
    limb(
        Offset(coreCenter.x + u * 0.9f, coreCenter.y),
        Offset(coreCenter.x + u * 0.15f, coreCenter.y),
        lw * 0.35f,
        accent.copy(alpha = 0.35f + 0.6f * w)
    )
    head(Offset(shoulder.x + u * 0.1f, shoulder.y - u * 0.92f), u * 0.55f, body, accent, hs)
}

private fun DrawScope.drawBreathFocus(
    cx: Float, groundY: Float, u: Float, w: Float, body: Color, accent: Color, lw: Float, hs: Stroke
) {
    val hip = Offset(cx, groundY - u * 0.55f)
    val shoulder = Offset(cx, hip.y - u * 2.75f - w * u * 0.12f)
    // Calm seated breathing rings
    drawCircle(
        color = accent.copy(alpha = 0.16f + 0.14f * w),
        radius = u * (1.6f + w * 1.25f),
        center = Offset(cx, shoulder.y + u * 1.0f),
        style = RING_STROKE_4
    )
    drawCircle(
        color = accent.copy(alpha = 0.25f + 0.2f * w),
        radius = u * (0.95f + w * 0.85f),
        center = Offset(cx, shoulder.y + u * 1.0f)
    )
    // Crossed legs seated base
    limb(hip, Offset(cx - u * 1.65f, groundY - u * 0.25f), lw * 0.95f, body)
    limb(hip, Offset(cx + u * 1.65f, groundY - u * 0.25f), lw * 0.95f, body)
    limb(Offset(cx - u * 1.65f, groundY - u * 0.25f), Offset(cx - u * 0.45f, groundY - u * 0.15f), lw * 0.85f, accent)
    limb(Offset(cx + u * 1.65f, groundY - u * 0.25f), Offset(cx + u * 0.45f, groundY - u * 0.15f), lw * 0.85f, accent)
    // Tall spine & relaxed arms resting on knees
    limb(hip, shoulder, lw * 1.15f, body)
    limb(shoulder, Offset(cx - u * 1.35f, groundY - u * 1.0f), lw * 0.85f, body)
    limb(shoulder, Offset(cx + u * 1.35f, groundY - u * 1.0f), lw * 0.85f, body)
    joint(Offset(cx - u * 1.35f, groundY - u * 1.0f), u * 0.25f, accent)
    joint(Offset(cx + u * 1.35f, groundY - u * 1.0f), u * 0.25f, accent)
    head(Offset(cx, shoulder.y - u * 0.95f), u * 0.56f, body, accent, hs)
}

private fun DrawScope.drawDeadBug(
    cx: Float, groundY: Float, u: Float, phase: Float, body: Color, accent: Color, lw: Float, hs: Stroke
) {
    val s = sin(phase * 2.0 * PI).toFloat()
    val reach = (s * 0.5f + 0.5f)
    val oppReach = (-s * 0.5f + 0.5f)
    val hip = Offset(cx + u * 0.2f, groundY - u * 0.4f)
    val shoulder = Offset(cx - u * 1.85f, groundY - u * 0.42f)

    // Back torso flat on mat
    limb(shoulder, hip, lw * 1.15f, body)
    // Fixed subtle background limbs
    val fixedKnee = Offset(hip.x + u * 0.1f, hip.y - u * 1.55f)
    val fixedFoot = Offset(fixedKnee.x + u * (0.95f + oppReach * 1.1f), fixedKnee.y + u * (0.0f + oppReach * 0.9f))
    limb(hip, fixedKnee, lw * 0.88f, body.copy(alpha = 0.55f))
    limb(fixedKnee, fixedFoot, lw * 0.88f, body.copy(alpha = 0.55f))
    val fixedHand = Offset(shoulder.x - u * (0.15f + oppReach * 1.35f), shoulder.y - u * (1.75f - oppReach * 1.1f))
    limb(shoulder, fixedHand, lw * 0.8f, body.copy(alpha = 0.55f))

    // Active opposite arm & leg extension
    val knee = Offset(hip.x + u * (0.15f + reach * 1.1f), hip.y - u * (1.55f - reach * 0.7f))
    val foot = Offset(knee.x + u * (1.0f + reach * 0.95f), knee.y + u * (0.1f + reach * 0.35f))
    val hand = Offset(shoulder.x - u * (0.15f + reach * 1.45f), shoulder.y - u * (1.8f - reach * 1.15f))
    limb(hip, knee, lw, accent)
    limb(knee, foot, lw, accent)
    limb(shoulder, hand, lw * 0.9f, accent)
    head(Offset(shoulder.x - u * 0.65f, shoulder.y - u * 0.38f), u * 0.5f, body, accent, hs)
}

private fun DrawScope.drawSuperman(
    cx: Float, groundY: Float, u: Float, w: Float, body: Color, accent: Color, lw: Float, hs: Stroke
) {
    val lift = w * u * 1.1f
    val hip = Offset(cx, groundY - u * 0.35f)
    val shoulder = Offset(cx + u * 1.65f, groundY - u * 0.45f - lift * 0.75f)
    val hand = Offset(shoulder.x + u * 1.5f, shoulder.y - u * (0.25f + w * 0.65f))
    val knee = Offset(cx - u * 1.45f, groundY - u * 0.35f - lift * 0.45f)
    val foot = Offset(cx - u * 2.85f, groundY - u * 0.35f - lift * 1.0f)

    limb(foot, knee, lw, accent)
    limb(knee, hip, lw, accent)
    limb(hip, shoulder, lw * 1.15f, body)
    limb(shoulder, hand, lw * 0.9f, accent)
    head(Offset(shoulder.x + u * 0.65f, shoulder.y - u * 0.35f), u * 0.48f, body, accent, hs)
    joint(hip, lw * 0.38f, accent)
}

private fun DrawScope.drawTricepDip(
    cx: Float, groundY: Float, u: Float, w: Float, body: Color, accent: Color, lw: Float, hs: Stroke
) {
    val dip = w * u * 0.95f
    val hand = Offset(cx - u * 1.35f, groundY - u * 1.55f)
    val shoulder = Offset(cx - u * 1.05f, groundY - u * 2.95f + dip)
    val elbow = Offset(cx - u * (1.45f + w * 0.35f), (shoulder.y + hand.y) / 2f)
    val hip = Offset(cx - u * 0.1f, groundY - u * 1.85f + dip)
    val knee = Offset(cx + u * 1.35f, groundY - u * 1.55f + dip * 0.25f)
    val foot = Offset(cx + u * 1.75f, groundY)

    // Simple low bench/platform line under hand
    drawLine(PlayerOutline, Offset(cx - u * 2.25f, hand.y + u * 0.1f), Offset(cx - u * 0.9f, hand.y + u * 0.1f), strokeWidth = 6f, cap = StrokeCap.Round)
    drawLine(PlayerOutline, Offset(cx - u * 2.15f, hand.y + u * 0.1f), Offset(cx - u * 2.15f, groundY), strokeWidth = 5f, cap = StrokeCap.Round)

    limb(hip, knee, lw, body)
    limb(knee, foot, lw, body)
    limb(hip, shoulder, lw * 1.15f, body)
    limb(shoulder, elbow, lw * 0.95f, accent)
    limb(elbow, hand, lw * 0.95f, accent)
    head(Offset(shoulder.x + u * 0.25f, shoulder.y - u * 0.85f), u * 0.52f, body, accent, hs)
}

private fun DrawScope.drawTendonHold(
    cx: Float, groundY: Float, u: Float, w: Float, body: Color, accent: Color, lw: Float, hs: Stroke
) {
    val sway = (w - 0.5f) * u * 0.08f
    val hip = Offset(cx, groundY - u * 2.95f)
    val shoulder = Offset(cx, hip.y - u * 2.2f + sway)
    val leftKnee = Offset(cx - u * 0.72f, groundY - u * 1.48f)
    val rightKnee = Offset(cx + u * 0.72f, groundY - u * 1.48f)
    val leftFoot = Offset(cx - u * 0.82f, groundY)
    val rightFoot = Offset(cx + u * 0.82f, groundY)
    val elbowY = shoulder.y + u * 1.05f
    val leftElbow = Offset(cx - u * 1.45f, elbowY)
    val rightElbow = Offset(cx + u * 1.45f, elbowY)
    val handsCenter = Offset(cx, shoulder.y + u * 0.92f)

    // Grounded legs with soft pulsing tension rings on knees/ankles
    limb(hip, leftKnee, lw, body)
    limb(leftKnee, leftFoot, lw, body)
    limb(hip, rightKnee, lw, body)
    limb(rightKnee, rightFoot, lw, body)

    // Upright spine
    limb(hip, shoulder, lw * 1.15f, body)

    // Isometric palms-press / tendon claw arms
    limb(shoulder, leftElbow, lw * 0.9f, accent)
    limb(leftElbow, handsCenter, lw * 0.9f, accent)
    limb(shoulder, rightElbow, lw * 0.9f, accent)
    limb(rightElbow, handsCenter, lw * 0.9f, accent)

    // Pulsing isometric tension indicators at wrists/hands and elbows
    val ringR = u * (0.55f + 0.35f * w)
    drawCircle(
        color = accent.copy(alpha = 0.25f + 0.35f * w),
        radius = ringR,
        center = handsCenter,
        style = RING_STROKE_4
    )
    drawCircle(
        color = accent.copy(alpha = 0.2f + 0.25f * w),
        radius = u * (0.42f + 0.2f * w),
        center = leftElbow,
        style = ORBIT_STROKE
    )
    drawCircle(
        color = accent.copy(alpha = 0.2f + 0.25f * w),
        radius = u * (0.42f + 0.2f * w),
        center = rightElbow,
        style = ORBIT_STROKE
    )
    joint(handsCenter, u * 0.3f, accent)
    head(Offset(cx, shoulder.y - u * 0.95f), u * 0.55f, body, accent, hs)
}


