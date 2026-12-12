package com.example.ui.canvas

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import com.example.game.Asteroid
import com.example.game.AsteroidKind
import com.example.game.BossEntity
import com.example.game.BossKind
import com.example.game.BossWarning
import com.example.game.Collectible
import com.example.game.CollectibleKind
import com.example.game.EnemyProjectile
import com.example.game.EnemyProjectileKind
import com.example.game.EngineTrail
import com.example.game.FloatingScoreText
import com.example.game.FxParticle
import com.example.game.GameWorldState
import com.example.game.LaserBolt
import com.example.game.ParticleColor
import com.example.game.PowerUpItem
import com.example.game.PowerUpKind
import com.example.game.ShipId
import com.example.game.ShipSkin
import com.example.game.WeaponType
import com.example.game.WeaponUpgradeItem
import com.example.ui.theme.CosmicIndigo
import com.example.ui.theme.CosmicPurple
import com.example.ui.theme.CrystalBlue
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ExplosionOrange
import com.example.ui.theme.MagnetMagenta
import com.example.ui.theme.NebulaPink
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ShieldCyan
import com.example.ui.theme.SpaceVoidBlack
import com.example.ui.theme.StarGold
import com.example.ui.theme.StarGoldBright
import com.example.ui.theme.WarningRed
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private val EmeraldGlow = Color(0xFF2B9E78)
private val EmeraldBright = Color(0xFF56D6AA)
private val GunmetalDark = Color(0xFF0E141F)
private val GunmetalMid = Color(0xFF283549)
private val GunmetalLight = Color(0xFF6B7F99)

fun DrawScope.drawCosmicBackground(world: GameWorldState) {
    val w = size.width
    val h = size.height
    val stage = world.activeCampaignLevel?.stage
    val bgTop = if (stage != null) Color(stage.bgTopHex) else SpaceVoidBlack
    val bgMid = if (stage != null) Color(stage.bgMidHex) else DeepNavy
    val bgLower = if (stage != null) Color(stage.bgMidHex).copy(alpha = 0.85f) else Color(0xFF0D1422)

    // Atmospheric deep charcoal-navy space gradient
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(bgTop, bgMid, bgLower, bgTop)
        )
    )

    val stageNebula = stage?.let { Color(it.nebulaPrimaryHex) }
    val stageAccent = stage?.let { Color(it.accentHex) }

    // Painterly, subdued multi-lobe nebula clouds
    for (cloud in world.nebulae) {
        val cx = cloud.x * w
        val cy = cloud.y * h
        val r = cloud.radiusW * w
        val baseColor = when (cloud.colorIndex) {
            0 -> stageNebula ?: Color(0xFF264769)
            1 -> stageAccent ?: Color(0xFF235C6E)
            else -> NebulaPink.copy(alpha = 0.72f)
        }
        val softAlpha = (cloud.alpha * 0.65f).coerceIn(0.03f, 0.16f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    baseColor.copy(alpha = softAlpha),
                    baseColor.copy(alpha = softAlpha * 0.42f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = r
            ),
            radius = r,
            center = Offset(cx, cy)
        )
        // Secondary offset dust lobe for organic cosmic texture
        val lobeOffset = Offset(cx + r * 0.28f, cy - r * 0.16f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    baseColor.copy(alpha = softAlpha * 0.55f),
                    Color.Transparent
                ),
                center = lobeOffset,
                radius = r * 0.75f
            ),
            radius = r * 0.75f,
            center = lobeOffset
        )
    }

    // Distant planets with directional top-left key light & atmospheric crescent rim
    for (planet in world.planets) {
        val cx = planet.x * w
        val cy = planet.y * h
        val r = planet.radiusW * w
        val litColor = if (planet.colorIndex == 0) Color(0xFF476A8E) else Color(0xFF2D6D74)
        val midColor = if (planet.colorIndex == 0) Color(0xFF1E2D45) else Color(0xFF153844)
        val shadowColor = Color(0xFF060911)

        // Subtle atmospheric scattering behind lit edge
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(litColor.copy(alpha = 0.18f), Color.Transparent),
                center = Offset(cx - r * 0.2f, cy - r * 0.2f),
                radius = r * 1.42f
            ),
            radius = r * 1.42f,
            center = Offset(cx - r * 0.15f, cy - r * 0.15f)
        )

        // Planet body shaded from top-left to dark terminator
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(litColor, midColor, shadowColor),
                center = Offset(cx - r * 0.36f, cy - r * 0.36f),
                radius = r * 1.38f
            ),
            radius = r,
            center = Offset(cx, cy)
        )

        // Atmospheric horizon rim highlight (top-left arc)
        drawArc(
            color = CrystalBlue.copy(alpha = 0.24f),
            startAngle = 155f,
            sweepAngle = 125f,
            useCenter = false,
            topLeft = Offset(cx - r, cy - r),
            size = Size(r * 2f, r * 2f),
            style = Stroke(width = 2.0f, cap = StrokeCap.Round)
        )

        // Small companion moon
        val moonCenter = Offset(cx + r * 1.45f, cy - r * 0.85f)
        val moonR = (r * 0.16f).coerceAtLeast(3.5f)
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF9FB0C4), Color(0xFF182030)),
                start = Offset(moonCenter.x - moonR, moonCenter.y - moonR),
                end = Offset(moonCenter.x + moonR, moonCenter.y + moonR)
            ),
            radius = moonR,
            center = moonCenter
        )

        if (planet.hasRing) {
            rotate(degrees = (planet.ringTiltRad * 180f / PI.toFloat()), pivot = Offset(cx, cy)) {
                drawOval(
                    color = Color(0xFF7B93B2).copy(alpha = 0.32f),
                    topLeft = Offset(cx - r * 1.88f, cy - r * 0.34f),
                    size = Size(r * 3.76f, r * 0.68f),
                    style = Stroke(width = (r * 0.11f).coerceAtLeast(2f))
                )
                drawOval(
                    color = StarGoldBright.copy(alpha = 0.16f),
                    topLeft = Offset(cx - r * 1.56f, cy - r * 0.27f),
                    size = Size(r * 3.12f, r * 0.54f),
                    style = Stroke(width = 1.4f)
                )
            }
        }
    }

    // Multi-temperature parallax starfield
    for (star in world.bgStars) {
        val sx = star.x * w
        val sy = star.y * h
        val twinkle = 0.72f + 0.28f * sin(world.totalTimeSec * 2.6f + star.twinkleOffset)
        val alpha = (star.alpha * twinkle).coerceIn(0.08f, 0.96f)
        val color = when (star.tintIndex) {
            1 -> Color(0xFFB5E2FA)   // Cool blue-white star
            2 -> Color(0xFFF6D59B)   // Warm amber-ivory star
            else -> Color(0xFFF1F5F9)
        }
        val radiusPx = star.radiusDp * density

        if (star.layer == 2) {
            drawLine(
                color = color.copy(alpha = alpha * 0.32f),
                start = Offset(sx, sy - radiusPx * 3.8f),
                end = Offset(sx, sy),
                strokeWidth = (radiusPx * 0.75f).coerceAtLeast(1f),
                cap = StrokeCap.Round
            )
        }
        drawCircle(
            color = color.copy(alpha = alpha),
            radius = radiusPx,
            center = Offset(sx, sy)
        )
        // Subtle 4-point glint on largest foreground stars
        if (star.layer == 2 && star.radiusDp >= 1.7f && alpha > 0.72f) {
            val glintLen = radiusPx * 3.0f
            drawLine(
                color = color.copy(alpha = alpha * 0.42f),
                start = Offset(sx - glintLen, sy),
                end = Offset(sx + glintLen, sy),
                strokeWidth = 0.9f
            )
            drawLine(
                color = color.copy(alpha = alpha * 0.42f),
                start = Offset(sx, sy - glintLen),
                end = Offset(sx, sy + glintLen),
                strokeWidth = 0.9f
            )
        }
    }
}

private data class ShipVisualPalette(
    val hullHighlight: Color,
    val hullMid: Color,
    val hullShadow: Color,
    val trimAccent: Color,
    val canopyTop: Color,
    val canopyBottom: Color,
    val flameColors: List<Color>
)

private fun resolvePalette(shipId: ShipId, skin: ShipSkin, trail: EngineTrail): ShipVisualPalette {
    val flameColors = when (trail) {
        EngineTrail.PLASMA_CYAN -> listOf(Color.White, Color(0xFF7AE5F5), ElectricBlue.copy(alpha = 0.22f))
        EngineTrail.VIOLET_NEBULA -> listOf(Color.White, Color(0xFF9CB4E8), Color(0xFF475C8C).copy(alpha = 0.24f))
        EngineTrail.SOLAR_FLARE -> listOf(Color.White, StarGoldBright, ExplosionOrange.copy(alpha = 0.25f))
        EngineTrail.EMERALD_ION -> listOf(Color.White, EmeraldBright, EmeraldGlow.copy(alpha = 0.24f))
        EngineTrail.HYPER_PRISM -> listOf(Color.White, NeonCyan, StarGold.copy(alpha = 0.26f))
    }

    if (skin == ShipSkin.CYBER_DEFAULT) {
        return when (shipId) {
            ShipId.NOVA -> ShipVisualPalette(
                hullHighlight = Color(0xFFD5DFEA),
                hullMid = Color(0xFF7B8FA6),
                hullShadow = Color(0xFF28364A),
                trimAccent = NeonCyan,
                canopyTop = Color(0xFF8BE5F2),
                canopyBottom = Color(0xFF154259),
                flameColors = flameColors
            )
            ShipId.PHANTOM -> ShipVisualPalette(
                hullHighlight = Color(0xFF5D6B82),
                hullMid = Color(0xFF2D384B),
                hullShadow = Color(0xFF101724),
                trimAccent = Color(0xFF4FD1C5),
                canopyTop = Color(0xFF9AE6B4),
                canopyBottom = Color(0xFF163B40),
                flameColors = flameColors
            )
            ShipId.TITAN -> ShipVisualPalette(
                hullHighlight = Color(0xFFB4C0CE),
                hullMid = Color(0xFF66768A),
                hullShadow = Color(0xFF222D3D),
                trimAccent = StarGold,
                canopyTop = Color(0xFFFDE08D),
                canopyBottom = Color(0xFF523514),
                flameColors = flameColors
            )
            ShipId.VORTEX -> ShipVisualPalette(
                hullHighlight = Color(0xFFC0D4EB),
                hullMid = Color(0xFF4F749E),
                hullShadow = Color(0xFF1B304D),
                trimAccent = CrystalBlue,
                canopyTop = Color(0xFFB3E5FC),
                canopyBottom = Color(0xFF153B5E),
                flameColors = flameColors
            )
            ShipId.PULSAR -> ShipVisualPalette(
                hullHighlight = Color(0xFFCED8E3),
                hullMid = Color(0xFF5D6C80),
                hullShadow = Color(0xFF1C2331),
                trimAccent = ExplosionOrange,
                canopyTop = Color(0xFFFBD38D),
                canopyBottom = Color(0xFF5C2415),
                flameColors = flameColors
            )
            ShipId.ECLIPSE -> ShipVisualPalette(
                hullHighlight = Color(0xFF515E73),
                hullMid = Color(0xFF232C3B),
                hullShadow = Color(0xFF0A0E17),
                trimAccent = StarGold,
                canopyTop = Color(0xFFFCE192),
                canopyBottom = Color(0xFF4F3412),
                flameColors = flameColors
            )
        }
    }

    val primary = Color(skin.primaryHex)
    val accent = Color(skin.accentHex)
    val highlight = Color(
        red = (primary.red + 0.22f).coerceAtMost(1f),
        green = (primary.green + 0.22f).coerceAtMost(1f),
        blue = (primary.blue + 0.22f).coerceAtMost(1f),
        alpha = 1f
    )
    val shadow = Color(
        red = primary.red * 0.28f,
        green = primary.green * 0.28f,
        blue = primary.blue * 0.34f,
        alpha = 1f
    )
    return ShipVisualPalette(
        hullHighlight = highlight,
        hullMid = primary,
        hullShadow = shadow,
        trimAccent = accent,
        canopyTop = accent,
        canopyBottom = shadow,
        flameColors = flameColors
    )
}

fun DrawScope.drawSpaceship(
    cx: Float,
    cy: Float,
    shipScalePx: Float,
    bankAngleDeg: Float,
    timeSec: Float,
    shipId: ShipId = ShipId.NOVA,
    skin: ShipSkin = ShipSkin.CYBER_DEFAULT,
    trail: EngineTrail = EngineTrail.PLASMA_CYAN,
    shieldRemainingSec: Float = 0f,
    magnetRemainingSec: Float = 0f,
    doubleScoreRemainingSec: Float = 0f,
    invulnerableSec: Float = 0f
) {
    if (invulnerableSec > 0f && ((invulnerableSec * 14f).toInt() % 2 == 0)) {
        return
    }

    val palette = resolvePalette(shipId, skin, trail)

    // Subtle magnet pulse rings
    if (magnetRemainingSec > 0f) {
        val p1 = (timeSec * 1.5f) % 1f
        val p2 = (timeSec * 1.5f + 0.5f) % 1f
        for (p in listOf(p1, p2)) {
            drawCircle(
                color = MagnetMagenta.copy(alpha = (1f - p) * 0.36f),
                radius = shipScalePx * (1.15f + p * 1.65f),
                center = Offset(cx, cy),
                style = Stroke(width = 2.0f)
            )
        }
    }

    // Subtle warm gold shimmer for 2x score
    if (doubleScoreRemainingSec > 0f) {
        val pulse = 0.90f + 0.10f * sin(timeSec * 6f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(StarGold.copy(alpha = 0.20f), Color.Transparent),
                center = Offset(cx, cy),
                radius = shipScalePx * 1.65f * pulse
            ),
            radius = shipScalePx * 1.65f * pulse,
            center = Offset(cx, cy)
        )
    }

    // Grounded subtle engine backlight behind ship (no gaudy neon bloom)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(palette.flameColors[1].copy(alpha = 0.16f), Color.Transparent),
            center = Offset(cx, cy + shipScalePx * 0.65f),
            radius = shipScalePx * 1.25f
        ),
        radius = shipScalePx * 1.25f,
        center = Offset(cx, cy + shipScalePx * 0.65f)
    )

    rotate(degrees = bankAngleDeg, pivot = Offset(cx, cy)) {
        val s = shipScalePx
        val flicker = 0.85f + 0.22f * sin(timeSec * 40f)

        when (shipId) {
            ShipId.NOVA -> drawNovaHull(cx, cy, s, flicker, palette)
            ShipId.PHANTOM -> drawPhantomHull(cx, cy, s, flicker, palette)
            ShipId.TITAN -> drawTitanHull(cx, cy, s, flicker, palette)
            ShipId.VORTEX -> drawVortexHull(cx, cy, s, flicker, palette)
            ShipId.PULSAR -> drawPulsarHull(cx, cy, s, flicker, palette)
            ShipId.ECLIPSE -> drawEclipseHull(cx, cy, s, flicker, palette)
        }
    }

    if (shieldRemainingSec > 0f) {
        val shieldAlpha = if (shieldRemainingSec < 1.2f) {
            0.40f + 0.30f * sin(timeSec * 18f)
        } else {
            0.72f
        }
        val shieldR = shipScalePx * 1.42f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Transparent,
                    ShieldCyan.copy(alpha = shieldAlpha * 0.16f),
                    ShieldCyan.copy(alpha = shieldAlpha * 0.40f)
                ),
                center = Offset(cx, cy),
                radius = shieldR
            ),
            radius = shieldR,
            center = Offset(cx, cy)
        )
        rotate(degrees = timeSec * 42f, pivot = Offset(cx, cy)) {
            drawCircle(
                color = ShieldCyan.copy(alpha = shieldAlpha * 0.85f),
                radius = shieldR,
                center = Offset(cx, cy),
                style = Stroke(
                    width = 2.6f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(28f, 10f), 0f)
                )
            )
        }
    }
}

private fun DrawScope.drawThrusterPlume(
    nx: Float,
    ny: Float,
    nozzleW: Float,
    plumeLen: Float,
    flameColors: List<Color>
) {
    // Mechanical engine bell
    drawRoundRect(
        color = GunmetalDark,
        topLeft = Offset(nx - nozzleW * 0.56f, ny - nozzleW * 0.22f),
        size = Size(nozzleW * 1.12f, nozzleW * 0.42f),
        cornerRadius = CornerRadius(nozzleW * 0.15f)
    )
    drawLine(
        color = GunmetalLight.copy(alpha = 0.65f),
        start = Offset(nx - nozzleW * 0.45f, ny + nozzleW * 0.16f),
        end = Offset(nx + nozzleW * 0.45f, ny + nozzleW * 0.16f),
        strokeWidth = 1.4f
    )
    // Outer plume
    val outer = Path().apply {
        moveTo(nx - nozzleW * 0.45f, ny + nozzleW * 0.16f)
        lineTo(nx, ny + plumeLen)
        lineTo(nx + nozzleW * 0.45f, ny + nozzleW * 0.16f)
        close()
    }
    drawPath(
        path = outer,
        brush = Brush.verticalGradient(
            colors = listOf(flameColors[1].copy(alpha = 0.92f), flameColors[2], Color.Transparent),
            startY = ny,
            endY = ny + plumeLen
        )
    )
    // White-hot inner core
    val core = Path().apply {
        moveTo(nx - nozzleW * 0.24f, ny + nozzleW * 0.16f)
        lineTo(nx, ny + plumeLen * 0.54f)
        lineTo(nx + nozzleW * 0.24f, ny + nozzleW * 0.16f)
        close()
    }
    drawPath(core, color = flameColors[0].copy(alpha = 0.95f))
}

private fun DrawScope.drawTintedCanopy(
    cx: Float,
    topY: Float,
    bottomY: Float,
    halfW: Float,
    p: ShipVisualPalette
) {
    val canopy = Path().apply {
        moveTo(cx, topY)
        lineTo(cx + halfW, (topY + bottomY) * 0.46f)
        lineTo(cx + halfW * 0.68f, bottomY * 0.92f + topY * 0.08f)
        lineTo(cx, bottomY)
        lineTo(cx - halfW * 0.68f, bottomY * 0.92f + topY * 0.08f)
        lineTo(cx - halfW, (topY + bottomY) * 0.46f)
        close()
    }
    // Frame bezel
    drawPath(canopy, color = GunmetalDark)
    drawPath(
        canopy,
        brush = Brush.linearGradient(
            colors = listOf(p.canopyTop, p.canopyBottom),
            start = Offset(cx - halfW, topY),
            end = Offset(cx + halfW, bottomY)
        )
    )
    // Crisp specular glass reflection on top-left facet
    drawLine(
        color = Color.White.copy(alpha = 0.78f),
        start = Offset(cx - halfW * 0.22f, topY + (bottomY - topY) * 0.18f),
        end = Offset(cx - halfW * 0.56f, topY + (bottomY - topY) * 0.52f),
        strokeWidth = (halfW * 0.18f).coerceAtLeast(1.6f),
        cap = StrokeCap.Round
    )
    drawPath(
        canopy,
        color = p.trimAccent.copy(alpha = 0.55f),
        style = Stroke(width = 1.4f, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawWingtipLights(cx: Float, wingX: Float, wingY: Float, s: Float) {
    val r = (s * 0.055f).coerceAtLeast(1.8f)
    // Port nav light (crimson)
    drawCircle(color = WarningRed, radius = r, center = Offset(cx - wingX, wingY))
    // Starboard nav light (cyan)
    drawCircle(color = NeonCyan, radius = r, center = Offset(cx + wingX, wingY))
}

private fun DrawScope.drawNovaHull(cx: Float, cy: Float, s: Float, flicker: Float, p: ShipVisualPalette) {
    // Dual main thrusters + wing vernier jets
    drawThrusterPlume(cx - s * 0.17f, cy + s * 0.58f, s * 0.20f, s * (0.64f + 0.24f * flicker), p.flameColors)
    drawThrusterPlume(cx + s * 0.17f, cy + s * 0.58f, s * 0.20f, s * (0.64f + 0.24f * flicker), p.flameColors)
    drawThrusterPlume(cx - s * 0.52f, cy + s * 0.54f, s * 0.12f, s * (0.36f + 0.12f * flicker), p.flameColors)
    drawThrusterPlume(cx + s * 0.52f, cy + s * 0.54f, s * 0.12f, s * (0.36f + 0.12f * flicker), p.flameColors)

    // Twin forward wing cannons
    for (side in listOf(-1f, 1f)) {
        drawRoundRect(
            color = GunmetalMid,
            topLeft = Offset(cx + side * s * 0.50f - s * 0.04f, cy - s * 0.22f),
            size = Size(s * 0.08f, s * 0.45f),
            cornerRadius = CornerRadius(s * 0.03f)
        )
        drawCircle(
            color = p.trimAccent,
            radius = (s * 0.035f).coerceAtLeast(1.4f),
            center = Offset(cx + side * s * 0.50f, cy - s * 0.23f)
        )
    }

    // Swept tactical main wings with shaded bevels
    for (side in listOf(-1f, 1f)) {
        val wing = Path().apply {
            moveTo(cx + side * s * 0.22f, cy - s * 0.24f)
            lineTo(cx + side * s * 0.96f, cy + s * 0.42f)
            lineTo(cx + side * s * 0.84f, cy + s * 0.62f)
            lineTo(cx + side * s * 0.24f, cy + s * 0.48f)
            close()
        }
        drawPath(
            wing,
            brush = Brush.linearGradient(
                colors = if (side < 0) listOf(p.hullHighlight, p.hullMid, p.hullShadow)
                else listOf(p.hullMid, p.hullShadow, GunmetalDark),
                start = Offset(cx - s, cy - s * 0.2f),
                end = Offset(cx + s, cy + s * 0.6f)
            )
        )
        // Wing panel seam & leading edge stripe
        drawLine(
            color = p.trimAccent.copy(alpha = 0.85f),
            start = Offset(cx + side * s * 0.28f, cy - s * 0.16f),
            end = Offset(cx + side * s * 0.88f, cy + s * 0.40f),
            strokeWidth = (s * 0.045f).coerceAtLeast(1.8f),
            cap = StrokeCap.Round
        )
        drawLine(
            color = GunmetalDark.copy(alpha = 0.7f),
            start = Offset(cx + side * s * 0.34f, cy + s * 0.14f),
            end = Offset(cx + side * s * 0.68f, cy + s * 0.52f),
            strokeWidth = 1.4f
        )
    }
    drawWingtipLights(cx, s * 0.93f, cy + s * 0.46f, s)

    // Forward canard fins
    for (side in listOf(-1f, 1f)) {
        val canard = Path().apply {
            moveTo(cx + side * s * 0.16f, cy - s * 0.64f)
            lineTo(cx + side * s * 0.42f, cy - s * 0.36f)
            lineTo(cx + side * s * 0.22f, cy - s * 0.30f)
            close()
        }
        drawPath(canard, color = if (side < 0) p.hullHighlight else p.hullMid)
    }

    // Main sculpted fuselage (port lit / starboard shaded)
    val hull = Path().apply {
        moveTo(cx, cy - s * 1.04f)
        lineTo(cx + s * 0.30f, cy - s * 0.24f)
        lineTo(cx + s * 0.34f, cy + s * 0.56f)
        lineTo(cx - s * 0.34f, cy + s * 0.56f)
        lineTo(cx - s * 0.30f, cy - s * 0.24f)
        close()
    }
    drawPath(
        path = hull,
        brush = Brush.horizontalGradient(
            colors = listOf(p.hullHighlight, p.hullMid, p.hullShadow),
            startX = cx - s * 0.35f,
            endX = cx + s * 0.35f
        )
    )
    // Dorsal ridge armor seam
    drawLine(
        color = p.hullHighlight.copy(alpha = 0.8f),
        start = Offset(cx, cy - s * 0.96f),
        end = Offset(cx, cy + s * 0.52f),
        strokeWidth = 1.6f
    )
    drawPath(hull, color = GunmetalDark, style = Stroke(width = 1.8f, join = StrokeJoin.Round))

    // Cooling vents on stern spine
    for (vy in listOf(0.24f, 0.35f, 0.46f)) {
        drawLine(
            color = GunmetalDark,
            start = Offset(cx - s * 0.13f, cy + s * vy),
            end = Offset(cx + s * 0.13f, cy + s * vy),
            strokeWidth = (s * 0.04f).coerceAtLeast(1.6f),
            cap = StrokeCap.Round
        )
    }

    drawTintedCanopy(cx, cy - s * 0.56f, cy + s * 0.12f, s * 0.14f, p)
}

private fun DrawScope.drawPhantomHull(cx: Float, cy: Float, s: Float, flicker: Float, p: ShipVisualPalette) {
    drawThrusterPlume(cx, cy + s * 0.62f, s * 0.24f, s * (0.72f + 0.28f * flicker), p.flameColors)

    // Razor stealth delta airframe with notched trailing edges
    val delta = Path().apply {
        moveTo(cx, cy - s * 1.14f)
        lineTo(cx + s * 0.32f, cy - s * 0.22f)
        lineTo(cx + s * 0.96f, cy + s * 0.52f)
        lineTo(cx + s * 0.42f, cy + s * 0.38f)
        lineTo(cx + s * 0.20f, cy + s * 0.64f)
        lineTo(cx - s * 0.20f, cy + s * 0.64f)
        lineTo(cx - s * 0.42f, cy + s * 0.38f)
        lineTo(cx - s * 0.96f, cy + s * 0.52f)
        lineTo(cx - s * 0.32f, cy - s * 0.22f)
        close()
    }
    drawPath(
        delta,
        brush = Brush.linearGradient(
            colors = listOf(p.hullHighlight, p.hullMid, p.hullShadow),
            start = Offset(cx - s * 0.8f, cy - s),
            end = Offset(cx + s * 0.8f, cy + s * 0.6f)
        )
    )
    // Stealth faceted spine plates
    val portFacet = Path().apply {
        moveTo(cx, cy - s * 1.14f)
        lineTo(cx, cy + s * 0.64f)
        lineTo(cx - s * 0.20f, cy + s * 0.64f)
        lineTo(cx - s * 0.32f, cy - s * 0.22f)
        close()
    }
    drawPath(portFacet, color = p.hullHighlight.copy(alpha = 0.24f))

    // Intake vents & accent chine stripes
    for (side in listOf(-1f, 1f)) {
        drawLine(
            color = p.trimAccent.copy(alpha = 0.88f),
            start = Offset(cx + side * s * 0.16f, cy - s * 0.44f),
            end = Offset(cx + side * s * 0.78f, cy + s * 0.46f),
            strokeWidth = (s * 0.036f).coerceAtLeast(1.6f),
            cap = StrokeCap.Round
        )
        drawLine(
            color = GunmetalDark,
            start = Offset(cx + side * s * 0.14f, cy + s * 0.05f),
            end = Offset(cx + side * s * 0.36f, cy + s * 0.36f),
            strokeWidth = 2.0f
        )
    }
    drawPath(delta, color = GunmetalDark, style = Stroke(width = 1.8f, join = StrokeJoin.Round))
    drawWingtipLights(cx, s * 0.92f, cy + s * 0.50f, s)

    drawTintedCanopy(cx, cy - s * 0.70f, cy + s * 0.10f, s * 0.11f, p)
}

private fun DrawScope.drawTitanHull(cx: Float, cy: Float, s: Float, flicker: Float, p: ShipVisualPalette) {
    // Heavy twin main thrusters
    for (side in listOf(-1f, 1f)) {
        drawThrusterPlume(
            cx + side * s * 0.42f,
            cy + s * 0.64f,
            s * 0.26f,
            s * (0.64f + 0.22f * flicker),
            p.flameColors
        )
    }

    // Broad armored cruiser hull
    val wings = Path().apply {
        moveTo(cx, cy - s * 0.54f)
        lineTo(cx + s * 0.98f, cy + s * 0.10f)
        lineTo(cx + s * 0.90f, cy + s * 0.64f)
        lineTo(cx - s * 0.90f, cy + s * 0.64f)
        lineTo(cx - s * 0.98f, cy + s * 0.10f)
        close()
    }
    drawPath(
        wings,
        brush = Brush.linearGradient(
            colors = listOf(p.hullHighlight, p.hullMid, p.hullShadow),
            start = Offset(cx - s, cy - s * 0.4f),
            end = Offset(cx + s, cy + s * 0.6f)
        )
    )
    drawPath(wings, color = GunmetalDark, style = Stroke(width = 2.0f, join = StrokeJoin.Round))

    // Shoulder heavy cannons
    for (side in listOf(-1f, 1f)) {
        drawRoundRect(
            color = GunmetalMid,
            topLeft = Offset(cx + side * s * 0.72f - s * 0.06f, cy - s * 0.18f),
            size = Size(s * 0.12f, s * 0.54f),
            cornerRadius = CornerRadius(s * 0.03f)
        )
        drawCircle(color = p.trimAccent, radius = (s * 0.04f).coerceAtLeast(1.6f), center = Offset(cx + side * s * 0.72f, cy - s * 0.20f))
    }

    // Twin armored forward prongs
    for (side in listOf(-1f, 1f)) {
        val prong = Path().apply {
            moveTo(cx + side * s * 0.22f, cy - s * 0.98f)
            lineTo(cx + side * s * 0.46f, cy - s * 0.34f)
            lineTo(cx + side * s * 0.50f, cy + s * 0.64f)
            lineTo(cx + side * s * 0.14f, cy + s * 0.64f)
            close()
        }
        drawPath(
            prong,
            brush = Brush.horizontalGradient(
                colors = if (side < 0) listOf(p.hullHighlight, p.hullMid) else listOf(p.hullMid, p.hullShadow)
            )
        )
        drawPath(prong, color = GunmetalDark, style = Stroke(width = 1.6f, join = StrokeJoin.Round))
        drawLine(
            color = p.trimAccent,
            start = Offset(cx + side * s * 0.26f, cy - s * 0.84f),
            end = Offset(cx + side * s * 0.36f, cy + s * 0.48f),
            strokeWidth = (s * 0.04f).coerceAtLeast(1.6f),
            cap = StrokeCap.Round
        )
    }

    // Armored bridge deck & viewport glass
    drawRoundRect(
        color = p.hullShadow,
        topLeft = Offset(cx - s * 0.22f, cy - s * 0.38f),
        size = Size(s * 0.44f, s * 0.62f),
        cornerRadius = CornerRadius(s * 0.08f)
    )
    drawTintedCanopy(cx, cy - s * 0.32f, cy + s * 0.16f, s * 0.16f, p)
    drawWingtipLights(cx, s * 0.94f, cy + s * 0.24f, s)
}

private fun DrawScope.drawVortexHull(cx: Float, cy: Float, s: Float, flicker: Float, p: ShipVisualPalette) {
    // Triple high-output thruster array
    drawThrusterPlume(cx, cy + s * 0.60f, s * 0.20f, s * (0.64f + 0.24f * flicker), p.flameColors)
    drawThrusterPlume(cx - s * 0.48f, cy + s * 0.54f, s * 0.15f, s * (0.48f + 0.18f * flicker), p.flameColors)
    drawThrusterPlume(cx + s * 0.48f, cy + s * 0.54f, s * 0.15f, s * (0.48f + 0.18f * flicker), p.flameColors)

    // Forward-swept strike wings
    for (side in listOf(-1f, 1f)) {
        val wing = Path().apply {
            moveTo(cx + side * s * 0.20f, cy + s * 0.08f)
            lineTo(cx + side * s * 0.96f, cy - s * 0.34f)
            lineTo(cx + side * s * 0.84f, cy + s * 0.54f)
            lineTo(cx + side * s * 0.24f, cy + s * 0.56f)
            close()
        }
        drawPath(
            wing,
            brush = Brush.linearGradient(
                colors = if (side < 0) listOf(p.hullHighlight, p.hullMid, p.hullShadow)
                else listOf(p.hullMid, p.hullShadow, GunmetalDark)
            )
        )
        drawLine(
            color = p.trimAccent,
            start = Offset(cx + side * s * 0.92f, cy - s * 0.28f),
            end = Offset(cx + side * s * 0.30f, cy + s * 0.20f),
            strokeWidth = (s * 0.045f).coerceAtLeast(1.8f),
            cap = StrokeCap.Round
        )
        drawPath(wing, color = GunmetalDark, style = Stroke(width = 1.6f))
    }
    drawWingtipLights(cx, s * 0.94f, cy - s * 0.30f, s)

    // Central fuselage spine
    val core = Path().apply {
        moveTo(cx, cy - s * 1.06f)
        lineTo(cx + s * 0.28f, cy - s * 0.14f)
        lineTo(cx + s * 0.24f, cy + s * 0.62f)
        lineTo(cx - s * 0.24f, cy + s * 0.62f)
        lineTo(cx - s * 0.28f, cy - s * 0.14f)
        close()
    }
    drawPath(core, brush = Brush.horizontalGradient(listOf(p.hullHighlight, p.hullMid, p.hullShadow)))
    drawPath(core, color = GunmetalDark, style = Stroke(width = 1.8f))
    drawTintedCanopy(cx, cy - s * 0.60f, cy + s * 0.08f, s * 0.13f, p)
}

private fun DrawScope.drawPulsarHull(cx: Float, cy: Float, s: Float, flicker: Float, p: ShipVisualPalette) {
    drawThrusterPlume(cx, cy + s * 0.62f, s * 0.30f, s * (0.72f + 0.26f * flicker), p.flameColors)

    // Broad armored rear chassis
    val body = Path().apply {
        moveTo(cx, cy - s * 0.68f)
        lineTo(cx + s * 0.92f, cy + s * 0.24f)
        lineTo(cx + s * 0.70f, cy + s * 0.64f)
        lineTo(cx - s * 0.70f, cy + s * 0.64f)
        lineTo(cx - s * 0.92f, cy + s * 0.24f)
        close()
    }
    drawPath(
        body,
        brush = Brush.linearGradient(
            colors = listOf(p.hullHighlight, p.hullMid, p.hullShadow),
            start = Offset(cx - s, cy - s * 0.6f),
            end = Offset(cx + s, cy + s * 0.6f)
        )
    )
    drawPath(body, color = GunmetalDark, style = Stroke(width = 1.8f))

    // Twin forward magnetic railgun barrels with energized coil rings
    for (side in listOf(-1f, 1f)) {
        val railX = cx + side * s * 0.32f
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(p.hullHighlight, p.hullShadow)),
            topLeft = Offset(railX - s * 0.08f, cy - s * 1.08f),
            size = Size(s * 0.16f, s * 1.18f),
            cornerRadius = CornerRadius(s * 0.04f)
        )
        for (coilY in listOf(-0.88f, -0.66f, -0.44f)) {
            drawLine(
                color = p.trimAccent,
                start = Offset(railX - s * 0.09f, cy + s * coilY),
                end = Offset(railX + s * 0.09f, cy + s * coilY),
                strokeWidth = (s * 0.045f).coerceAtLeast(1.8f),
                cap = StrokeCap.Round
            )
        }
    }
    drawWingtipLights(cx, s * 0.88f, cy + s * 0.26f, s)
    drawTintedCanopy(cx, cy - s * 0.52f, cy + s * 0.20f, s * 0.15f, p)
}

private fun DrawScope.drawEclipseHull(cx: Float, cy: Float, s: Float, flicker: Float, p: ShipVisualPalette) {
    drawThrusterPlume(cx - s * 0.18f, cy + s * 0.60f, s * 0.18f, s * (0.68f + 0.26f * flicker), p.flameColors)
    drawThrusterPlume(cx + s * 0.18f, cy + s * 0.60f, s * 0.18f, s * (0.68f + 0.26f * flicker), p.flameColors)

    // Scimitar obsidian wings with gold/amber inlaid trim
    for (side in listOf(-1f, 1f)) {
        val crescentWing = Path().apply {
            moveTo(cx + side * s * 0.18f, cy - s * 0.34f)
            lineTo(cx + side * s * 1.02f, cy + s * 0.18f)
            lineTo(cx + side * s * 0.76f, cy + s * 0.68f)
            lineTo(cx + side * s * 0.24f, cy + s * 0.46f)
            close()
        }
        drawPath(
            crescentWing,
            brush = Brush.linearGradient(
                colors = if (side < 0) listOf(p.hullHighlight, p.hullMid, p.hullShadow)
                else listOf(p.hullMid, p.hullShadow, GunmetalDark)
            )
        )
        drawLine(
            color = p.trimAccent,
            start = Offset(cx + side * s * 0.22f, cy - s * 0.30f),
            end = Offset(cx + side * s * 0.96f, cy + s * 0.18f),
            strokeWidth = (s * 0.045f).coerceAtLeast(1.8f),
            cap = StrokeCap.Round
        )
        drawPath(crescentWing, color = GunmetalDark, style = Stroke(width = 1.6f))
    }
    drawWingtipLights(cx, s * 0.99f, cy + s * 0.20f, s)

    // Sovereign central spine
    val hull = Path().apply {
        moveTo(cx, cy - s * 1.08f)
        lineTo(cx + s * 0.30f, cy - s * 0.16f)
        lineTo(cx + s * 0.24f, cy + s * 0.62f)
        lineTo(cx - s * 0.24f, cy + s * 0.62f)
        lineTo(cx - s * 0.30f, cy - s * 0.16f)
        close()
    }
    drawPath(hull, brush = Brush.horizontalGradient(listOf(p.hullHighlight, p.hullMid, p.hullShadow)))
    drawPath(hull, color = p.trimAccent.copy(alpha = 0.72f), style = Stroke(width = 1.6f))
    drawTintedCanopy(cx, cy - s * 0.62f, cy + s * 0.14f, s * 0.13f, p)
}

fun DrawScope.drawLaserBolt(laser: LaserBolt) {
    val w = size.width
    val h = size.height
    val cx = laser.x * w
    val cy = laser.y * h
    val r = laser.radiusW * w
    val lvScale = 1f + (laser.weaponLevel - 1) * 0.16f

    when (laser.weaponType) {
        WeaponType.PLASMA_CANNON -> {
            val orbR = r * lvScale
            val outerColor = if (laser.weaponLevel >= 3) StarGold else ElectricBlue
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, NeonCyan, outerColor.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = orbR * 1.95f
                ),
                radius = orbR * 1.95f,
                center = Offset(cx, cy)
            )
            drawCircle(color = Color.White, radius = orbR * 0.66f, center = Offset(cx, cy))
            drawCircle(
                color = if (laser.weaponLevel >= 2) StarGoldBright else NeonCyan,
                radius = orbR * 1.05f,
                center = Offset(cx, cy),
                style = Stroke(width = 2.2f)
            )
        }

        WeaponType.MISSILE_LAUNCHER -> {
            val angleDeg = (atan2(laser.vy, laser.vx) * 180.0 / PI).toFloat() + 90f
            val ms = r * 1.32f * lvScale
            rotate(degrees = angleDeg, pivot = Offset(cx, cy)) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(StarGoldBright, ExplosionOrange, Color.Transparent),
                        center = Offset(cx, cy + ms * 0.92f),
                        radius = ms * 1.1f
                    ),
                    radius = ms * 1.1f,
                    center = Offset(cx, cy + ms * 0.92f)
                )
                val fins = Path().apply {
                    moveTo(cx - ms * 0.68f, cy + ms * 0.82f)
                    lineTo(cx, cy + ms * 0.14f)
                    lineTo(cx + ms * 0.68f, cy + ms * 0.82f)
                    close()
                }
                drawPath(fins, color = ExplosionOrange)
                val body = Path().apply {
                    moveTo(cx, cy - ms * 1.15f)
                    lineTo(cx + ms * 0.34f, cy - ms * 0.25f)
                    lineTo(cx + ms * 0.30f, cy + ms * 0.75f)
                    lineTo(cx - ms * 0.30f, cy + ms * 0.75f)
                    lineTo(cx - ms * 0.34f, cy - ms * 0.25f)
                    close()
                }
                drawPath(body, brush = Brush.horizontalGradient(listOf(Color(0xFFD5DFEA), Color(0xFF64748B))))
                val nose = Path().apply {
                    moveTo(cx, cy - ms * 1.15f)
                    lineTo(cx + ms * 0.26f, cy - ms * 0.44f)
                    lineTo(cx - ms * 0.26f, cy - ms * 0.44f)
                    close()
                }
                drawPath(nose, color = if (laser.weaponLevel >= 3) StarGold else WarningRed)
            }
        }

        else -> {
            val angleDeg = (atan2(laser.vy, laser.vx) * 180.0 / PI).toFloat() + 90f
            val beamLen = r * (4.4f + laser.weaponLevel * 0.55f)
            val beamColor = when {
                laser.weaponLevel >= 3 -> StarGoldBright
                laser.shipId == ShipId.ECLIPSE -> StarGold
                laser.weaponType == WeaponType.SPREAD_SHOT -> CrystalBlue
                laser.weaponType == WeaponType.TRIPLE_LASER -> MagnetMagenta
                else -> NeonCyan
            }
            val tailColor = when (laser.weaponType) {
                WeaponType.TRIPLE_LASER -> ElectricBlue
                else -> ElectricBlue
            }

            rotate(degrees = angleDeg, pivot = Offset(cx, cy)) {
                drawLine(
                    brush = Brush.verticalGradient(
                        colors = listOf(beamColor.copy(alpha = 0.9f), tailColor.copy(alpha = 0.14f)),
                        startY = cy - beamLen * 0.5f,
                        endY = cy + beamLen * 0.8f
                    ),
                    start = Offset(cx, cy - beamLen * 0.5f),
                    end = Offset(cx, cy + beamLen * 0.72f),
                    strokeWidth = (r * 1.65f * lvScale).coerceAtLeast(5.2f),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White,
                    start = Offset(cx, cy - beamLen * 0.45f),
                    end = Offset(cx, cy + beamLen * 0.40f),
                    strokeWidth = (r * 0.72f * lvScale).coerceAtLeast(2.2f),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

fun DrawScope.drawBossWarnings(warnings: List<BossWarning>, timeSec: Float) {
    val w = size.width
    val h = size.height
    for (warn in warnings) {
        val pulse = 0.45f + 0.55f * abs(sin(timeSec * 14f))
        val cx = warn.x * w
        when (warn.attackType) {
            EnemyProjectileKind.LASER_BEAM -> {
                val laneW = warn.widthW * w
                drawRect(
                    color = WarningRed.copy(alpha = 0.10f + 0.14f * pulse),
                    topLeft = Offset(cx - laneW * 0.5f, 0f),
                    size = Size(laneW, h)
                )
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f), timeSec * 150f)
                for (edgeX in listOf(cx - laneW * 0.5f, cx + laneW * 0.5f)) {
                    drawLine(
                        color = WarningRed.copy(alpha = 0.72f * pulse),
                        start = Offset(edgeX, 0f),
                        end = Offset(edgeX, h),
                        strokeWidth = 2.4f,
                        pathEffect = dashEffect
                    )
                }
                drawContext.canvas.nativeCanvas.apply {
                    val paint = Paint().apply {
                        color = android.graphics.Color.argb((220 * pulse).toInt().coerceIn(80, 255), 223, 74, 88)
                        textAlign = Paint.Align.CENTER
                        textSize = (w * 0.036f).coerceAtLeast(22f)
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        isAntiAlias = true
                    }
                    drawText("!", cx, h * 0.42f, paint)
                }
            }

            else -> {
                val r = (warn.widthW * w * 0.7f).coerceAtLeast(22f)
                val y = h * 0.78f
                drawCircle(
                    color = WarningRed.copy(alpha = 0.65f * pulse),
                    radius = r,
                    center = Offset(cx, y),
                    style = Stroke(width = 2.4f)
                )
                drawLine(
                    color = StarGold.copy(alpha = 0.80f * pulse),
                    start = Offset(cx - r * 1.15f, y),
                    end = Offset(cx + r * 1.15f, y),
                    strokeWidth = 2.0f
                )
                drawLine(
                    color = StarGold.copy(alpha = 0.80f * pulse),
                    start = Offset(cx, y - r * 1.15f),
                    end = Offset(cx, y + r * 1.15f),
                    strokeWidth = 2.0f
                )
            }
        }
    }
}

fun DrawScope.drawEnemyProjectile(ep: EnemyProjectile, timeSec: Float) {
    val w = size.width
    val h = size.height
    val cx = ep.x * w
    val cy = ep.y * h
    val r = ep.radiusW * w

    when (ep.kind) {
        EnemyProjectileKind.LASER_BEAM -> {
            val beamW = r * 2f
            val flicker = 0.88f + 0.12f * sin(timeSec * 36f)
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, WarningRed.copy(alpha = 0.62f), Color.White, WarningRed.copy(alpha = 0.62f), Color.Transparent),
                    startX = cx - beamW * 1.25f,
                    endX = cx + beamW * 1.25f
                ),
                topLeft = Offset(cx - beamW * 1.25f, cy),
                size = Size(beamW * 2.5f, h - cy)
            )
            drawRect(
                color = Color.White.copy(alpha = flicker),
                topLeft = Offset(cx - beamW * 0.25f, cy),
                size = Size(beamW * 0.50f, h - cy)
            )
        }

        EnemyProjectileKind.PLASMA_ORB -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, ExplosionOrange, WarningRed.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = r * 1.85f
                ),
                radius = r * 1.85f,
                center = Offset(cx, cy)
            )
            drawCircle(color = StarGoldBright, radius = r * 0.52f, center = Offset(cx, cy))
        }

        EnemyProjectileKind.HOMING_MISSILE -> {
            val angleDeg = (atan2(ep.vy, ep.vx) * 180.0 / PI).toFloat() + 90f
            rotate(degrees = angleDeg, pivot = Offset(cx, cy)) {
                drawCircle(
                    color = ExplosionOrange.copy(alpha = 0.36f),
                    radius = r * 1.45f,
                    center = Offset(cx, cy)
                )
                val missile = Path().apply {
                    moveTo(cx, cy - r * 1.35f)
                    lineTo(cx + r * 0.56f, cy + r * 0.9f)
                    lineTo(cx, cy + r * 0.45f)
                    lineTo(cx - r * 0.56f, cy + r * 0.9f)
                    close()
                }
                drawPath(missile, color = WarningRed)
                drawPath(missile, color = StarGoldBright, style = Stroke(width = 1.6f))
            }
        }
    }
}

fun DrawScope.drawBoss(boss: BossEntity, timeSec: Float) {
    val w = size.width
    val h = size.height
    val cx = boss.x * w
    val cy = boss.y * h
    val r = boss.radiusW * w
    val hover = sin(timeSec * 3.2f) * r * 0.04f
    val y = cy + hover

    val phase2 = boss.phase >= 2
    val auraColor = if (phase2) WarningRed else when (boss.kind) {
        BossKind.IRON_DREADNOUGHT -> ExplosionOrange
        BossKind.VOID_SENTINEL -> MagnetMagenta
        BossKind.CRIMSON_LEVIATHAN -> ExplosionOrange
        BossKind.CHRONO_VORTEX -> NeonCyan
        BossKind.OMEGA_OBLITERATOR -> StarGold
        BossKind.COSMIC_OVERLORD -> WarningRed
    }

    // Restrained threat backlight
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(auraColor.copy(alpha = if (phase2) 0.28f else 0.16f), Color.Transparent),
            center = Offset(cx, y),
            radius = r * 1.55f
        ),
        radius = r * 1.55f,
        center = Offset(cx, y)
    )

    when (boss.kind) {
        BossKind.IRON_DREADNOUGHT -> {
            // Heavy armored warship with flanking weapon sponsons & gun barrels
            for (side in listOf(-1f, 1f)) {
                // Forward heavy turret barrels
                drawRoundRect(
                    color = GunmetalMid,
                    topLeft = Offset(cx + side * r * 0.62f - r * 0.07f, y + r * 0.35f),
                    size = Size(r * 0.14f, r * 0.65f),
                    cornerRadius = CornerRadius(r * 0.04f)
                )
                // Sponson armor pods
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = if (side < 0) listOf(Color(0xFF64748B), Color(0xFF283549)) else listOf(Color(0xFF3A4961), Color(0xFF131B29))
                    ),
                    topLeft = Offset(cx + side * r * 0.72f - r * 0.22f, y - r * 0.28f),
                    size = Size(r * 0.44f, r * 0.88f),
                    cornerRadius = CornerRadius(r * 0.08f)
                )
            }
            val hull = Path().apply {
                moveTo(cx - r * 1.12f, y - r * 0.24f)
                lineTo(cx - r * 0.58f, y - r * 0.72f)
                lineTo(cx + r * 0.58f, y - r * 0.72f)
                lineTo(cx + r * 1.12f, y - r * 0.24f)
                lineTo(cx + r * 0.82f, y + r * 0.60f)
                lineTo(cx, y + r * 0.90f)
                lineTo(cx - r * 0.82f, y + r * 0.60f)
                close()
            }
            drawPath(
                hull,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF6C7D94), Color(0xFF2E3C52), Color(0xFF111827)),
                    start = Offset(cx - r, y - r * 0.7f),
                    end = Offset(cx + r, y + r * 0.9f)
                )
            )
            // Armored bridge deck plates & heat vents
            drawRoundRect(
                color = GunmetalDark,
                topLeft = Offset(cx - r * 0.38f, y - r * 0.52f),
                size = Size(r * 0.76f, r * 0.96f),
                cornerRadius = CornerRadius(r * 0.12f)
            )
            drawPath(hull, color = auraColor.copy(alpha = 0.78f), style = Stroke(width = 2.4f, join = StrokeJoin.Round))
        }

        BossKind.VOID_SENTINEL -> {
            // Articulated biomechanical crescent cruiser
            val outerRing = Path().apply {
                moveTo(cx, y - r * 0.84f)
                lineTo(cx + r * 1.15f, y + r * 0.04f)
                lineTo(cx + r * 0.76f, y + r * 0.82f)
                lineTo(cx + r * 0.34f, y + r * 0.34f)
                lineTo(cx, y + r * 0.76f)
                lineTo(cx - r * 0.34f, y + r * 0.34f)
                lineTo(cx - r * 0.76f, y + r * 0.82f)
                lineTo(cx - r * 1.15f, y + r * 0.04f)
                close()
            }
            drawPath(
                outerRing,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF4F668A), Color(0xFF23304A), Color(0xFF0D1422)),
                    start = Offset(cx - r, y - r),
                    end = Offset(cx + r, y + r)
                )
            )
            // Inner wing struts
            for (side in listOf(-1f, 1f)) {
                drawLine(
                    color = auraColor.copy(alpha = 0.82f),
                    start = Offset(cx + side * r * 0.25f, y - r * 0.35f),
                    end = Offset(cx + side * r * 0.88f, y + r * 0.15f),
                    strokeWidth = 2.6f,
                    cap = StrokeCap.Round
                )
            }
            drawPath(outerRing, color = auraColor.copy(alpha = 0.85f), style = Stroke(width = 2.4f, join = StrokeJoin.Round))
        }

        BossKind.CRIMSON_LEVIATHAN -> {
            // Molten siege dreadnought with twin armored ramming prows & thermal vents
            val body = Path().apply {
                moveTo(cx - r * 1.18f, y + r * 0.20f)
                lineTo(cx - r * 0.88f, y - r * 0.66f)
                lineTo(cx - r * 0.26f, y - r * 0.38f)
                lineTo(cx + r * 0.26f, y - r * 0.38f)
                lineTo(cx + r * 0.88f, y - r * 0.66f)
                lineTo(cx + r * 1.18f, y + r * 0.20f)
                lineTo(cx + r * 0.45f, y + r * 0.88f)
                lineTo(cx - r * 0.45f, y + r * 0.88f)
                close()
            }
            drawPath(
                body,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF7D2E28), Color(0xFF33151A), Color(0xFF120B0F)),
                    start = Offset(cx - r, y - r),
                    end = Offset(cx + r, y + r)
                )
            )
            // Radiator fins
            for (side in listOf(-1f, 1f)) {
                for (slot in listOf(-0.12f, 0.12f, 0.36f)) {
                    drawLine(
                        color = StarGold.copy(alpha = 0.85f),
                        start = Offset(cx + side * r * 0.42f, y + r * slot),
                        end = Offset(cx + side * r * 0.82f, y + r * (slot + 0.12f)),
                        strokeWidth = 2.4f,
                        cap = StrokeCap.Round
                    )
                }
            }
            drawPath(body, color = ExplosionOrange.copy(alpha = 0.90f), style = Stroke(width = 2.6f, join = StrokeJoin.Round))
        }

        BossKind.CHRONO_VORTEX -> {
            // Astrolabe clockwork matrix machine
            rotate(degrees = timeSec * 42f, pivot = Offset(cx, y)) {
                val hex = Path()
                for (i in 0 until 6) {
                    val a = (i * PI / 3.0).toFloat()
                    val px = cx + cos(a) * r * 1.04f
                    val py = y + sin(a) * r * 1.04f
                    if (i == 0) hex.moveTo(px, py) else hex.lineTo(px, py)
                }
                hex.close()
                drawPath(hex, brush = Brush.linearGradient(listOf(Color(0xFF30435E), Color(0xFF0E1726))))
                drawPath(hex, color = NeonCyan.copy(alpha = 0.9f), style = Stroke(width = 2.8f, join = StrokeJoin.Round))
            }
            rotate(degrees = -timeSec * 60f, pivot = Offset(cx, y)) {
                val inner = Path()
                for (i in 0 until 4) {
                    val a = (i * PI / 2.0).toFloat()
                    val px = cx + cos(a) * r * 0.72f
                    val py = y + sin(a) * r * 0.72f
                    if (i == 0) inner.moveTo(px, py) else inner.lineTo(px, py)
                }
                inner.close()
                drawPath(inner, color = Color(0xFF1F2D42))
                drawPath(inner, color = StarGoldBright.copy(alpha = 0.9f), style = Stroke(width = 2.2f))
            }
        }

        BossKind.OMEGA_OBLITERATOR -> {
            // Command carrier with stepped deck armor & missile bays
            val fortress = Path().apply {
                moveTo(cx, y - r * 0.92f)
                lineTo(cx + r * 1.24f, y - r * 0.24f)
                lineTo(cx + r * 1.02f, y + r * 0.58f)
                lineTo(cx + r * 0.45f, y + r * 0.45f)
                lineTo(cx, y + r * 0.96f)
                lineTo(cx - r * 0.45f, y + r * 0.45f)
                lineTo(cx - r * 1.02f, y + r * 0.58f)
                lineTo(cx - r * 1.24f, y - r * 0.24f)
                close()
            }
            drawPath(
                fortress,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF475872), Color(0xFF1C2638), Color(0xFF0B101B)),
                    start = Offset(cx - r, y - r),
                    end = Offset(cx + r, y + r)
                )
            )
            // Deck inlays
            for (side in listOf(-1f, 1f)) {
                drawLine(
                    color = StarGold.copy(alpha = 0.85f),
                    start = Offset(cx + side * r * 0.34f, y - r * 0.48f),
                    end = Offset(cx + side * r * 0.88f, y + r * 0.42f),
                    strokeWidth = 2.5f,
                    cap = StrokeCap.Round
                )
            }
            drawPath(fortress, color = StarGold.copy(alpha = 0.9f), style = Stroke(width = 2.8f, join = StrokeJoin.Round))
        }

        BossKind.COSMIC_OVERLORD -> {
            // Supreme Warship Flagship: precision rotating armor rings + twin scythe wings
            rotate(degrees = timeSec * 46f, pivot = Offset(cx, y)) {
                drawCircle(
                    color = WarningRed.copy(alpha = 0.50f),
                    radius = r * 1.18f,
                    center = Offset(cx, y),
                    style = Stroke(width = 3.0f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(22f, 12f), 0f))
                )
            }
            rotate(degrees = -timeSec * 36f, pivot = Offset(cx, y)) {
                drawCircle(
                    color = StarGold.copy(alpha = 0.58f),
                    radius = r * 0.92f,
                    center = Offset(cx, y),
                    style = Stroke(width = 2.4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f))
                )
            }
            val overlordHull = Path().apply {
                moveTo(cx, y - r * 1.05f)
                lineTo(cx + r * 0.48f, y - r * 0.55f)
                lineTo(cx + r * 1.32f, y - r * 0.72f)
                lineTo(cx + r * 1.12f, y + r * 0.46f)
                lineTo(cx + r * 0.52f, y + r * 0.34f)
                lineTo(cx + r * 0.32f, y + r * 0.98f)
                lineTo(cx, y + r * 0.75f)
                lineTo(cx - r * 0.32f, y + r * 0.98f)
                lineTo(cx - r * 0.52f, y + r * 0.34f)
                lineTo(cx - r * 1.12f, y + r * 0.46f)
                lineTo(cx - r * 1.32f, y - r * 0.72f)
                lineTo(cx - r * 0.48f, y - r * 0.55f)
                close()
            }
            drawPath(
                overlordHull,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF7B2635), Color(0xFF28182C), Color(0xFF0A0D16)),
                    start = Offset(cx - r, y - r),
                    end = Offset(cx + r, y + r)
                )
            )
            drawPath(overlordHull, color = StarGoldBright.copy(alpha = 0.92f), style = Stroke(width = 3.0f, join = StrokeJoin.Round))
        }
    }

    // Pressurized Reactor Core
    val corePulse = 0.88f + 0.12f * sin(timeSec * if (phase2) 14f else 6f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, auraColor, Color.Transparent),
            center = Offset(cx, y),
            radius = r * 0.40f * corePulse
        ),
        radius = r * 0.40f * corePulse,
        center = Offset(cx, y)
    )
    drawCircle(
        color = GunmetalDark,
        radius = r * 0.22f,
        center = Offset(cx, y),
        style = Stroke(width = 2.2f)
    )

    if (boss.hitFlashSec > 0f) {
        drawCircle(
            color = Color.White.copy(alpha = 0.34f),
            radius = r * 0.92f,
            center = Offset(cx, y)
        )
    }
}

fun DrawScope.drawAsteroid(asteroid: Asteroid) {
    val w = size.width
    val h = size.height
    val cx = asteroid.x * w
    val cy = asteroid.y * h
    val r = asteroid.radiusW * w

    // Subdivide vertexScales into a natural craggy rock perimeter (16 facets)
    val baseVerts = asteroid.vertexScales
    val baseCount = baseVerts.size.coerceAtLeast(3)
    val rockPath = Path()
    val pts = mutableListOf<Offset>()
    for (i in 0 until baseCount) {
        val nextI = (i + 1) % baseCount
        val a0 = asteroid.rotationRad + (i.toFloat() / baseCount) * GameWorldState.TWO_PI
        val aMid = asteroid.rotationRad + ((i + 0.5f) / baseCount) * GameWorldState.TWO_PI
        val r0 = r * baseVerts[i]
        val rMid = r * ((baseVerts[i] + baseVerts[nextI]) * 0.5f + if (i % 2 == 0) 0.04f else -0.05f)
        pts.add(Offset(cx + cos(a0) * r0, cy + sin(a0) * r0))
        pts.add(Offset(cx + cos(aMid) * rMid, cy + sin(aMid) * rMid))
    }
    pts.forEachIndexed { idx, p ->
        if (idx == 0) rockPath.moveTo(p.x, p.y) else rockPath.lineTo(p.x, p.y)
    }
    rockPath.close()

    val (lightRock, midRock, darkRock, rimColor) = when (asteroid.kind) {
        AsteroidKind.SMALL_FAST -> listOf(Color(0xFF8C8681), Color(0xFF534E4A), Color(0xFF23201F), Color(0xFFA8A29E))
        AsteroidKind.MEDIUM_IRREGULAR -> listOf(Color(0xFF7D7069), Color(0xFF4B423D), Color(0xFF1F1B19), Color(0xFF9EA4AE))
        AsteroidKind.LARGE_SLOW -> listOf(Color(0xFF7A8899), Color(0xFF424E5E), Color(0xFF1A222D), Color(0xFF9FB0C4))
        AsteroidKind.MAGMA_CRACKED -> listOf(Color(0xFF543330), Color(0xFF2F1A1B), Color(0xFF140D0E), ExplosionOrange)
    }

    // Directional rock volume shading from top-left light source
    drawPath(
        path = rockPath,
        brush = Brush.radialGradient(
            colors = listOf(lightRock, midRock, darkRock),
            center = Offset(cx - r * 0.32f, cy - r * 0.34f),
            radius = r * 1.48f
        )
    )

    // Subtle faceted ridge line across the boulder
    if (pts.size >= 8) {
        drawLine(
            color = lightRock.copy(alpha = 0.28f),
            start = pts[1],
            end = pts[pts.size / 2 + 1],
            strokeWidth = 1.6f
        )
    }

    // 3D recessed craters (dark inner basin + lit bottom-right crater rim)
    for ((idx, offsetPair) in asteroid.craterOffsets.withIndex()) {
        val (ox, oy) = offsetPair
        val rotX = ox * cos(asteroid.rotationRad) - oy * sin(asteroid.rotationRad)
        val rotY = ox * sin(asteroid.rotationRad) + oy * cos(asteroid.rotationRad)
        val craterCenter = Offset(cx + rotX * r, cy + rotY * r)
        val cr = r * (0.14f + (idx % 2) * 0.05f)
        drawCircle(
            color = Color.Black.copy(alpha = 0.38f),
            radius = cr,
            center = craterCenter
        )
        drawArc(
            color = lightRock.copy(alpha = 0.35f),
            startAngle = 15f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(craterCenter.x - cr, craterCenter.y - cr),
            size = Size(cr * 2f, cr * 2f),
            style = Stroke(width = 1.4f, cap = StrokeCap.Round)
        )
    }

    // Glowing magma veins ONLY on MAGMA_CRACKED boulders
    if (asteroid.kind == AsteroidKind.MAGMA_CRACKED) {
        for (k in 0 until 3) {
            val angle = asteroid.rotationRad + k * 2.1f
            val midX = cx + cos(angle + 0.18f) * r * 0.38f
            val midY = cy + sin(angle + 0.18f) * r * 0.38f
            val endX = cx + cos(angle) * r * 0.72f
            val endY = cy + sin(angle) * r * 0.72f
            drawLine(
                color = ExplosionOrange,
                start = Offset(cx, cy),
                end = Offset(midX, midY),
                strokeWidth = 3.2f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = ExplosionOrange.copy(alpha = 0.85f),
                start = Offset(midX, midY),
                end = Offset(endX, endY),
                strokeWidth = 2.0f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = StarGoldBright,
                start = Offset(cx, cy),
                end = Offset(midX, midY),
                strokeWidth = 1.3f,
                cap = StrokeCap.Round
            )
        }
    }

    if (asteroid.hitFlashSec > 0f) {
        drawPath(
            path = rockPath,
            color = Color.White.copy(alpha = 0.36f)
        )
    }
    drawPath(
        path = rockPath,
        color = if (asteroid.hitFlashSec > 0f) Color.White else rimColor.copy(alpha = if (asteroid.kind == AsteroidKind.MAGMA_CRACKED) 0.72f else 0.42f),
        style = Stroke(width = 1.6f, join = StrokeJoin.Round)
    )

    // Slim floating hull bar when multi-HP boulder is damaged
    if (asteroid.maxHp > 1.2f && asteroid.hp < asteroid.maxHp && asteroid.hp > 0f) {
        val frac = (asteroid.hp / asteroid.maxHp).coerceIn(0f, 1f)
        val barW = (r * 1.45f).coerceAtLeast(26f)
        val barH = 4.5f
        val barX = cx - barW * 0.5f
        val barY = cy - r - 12f

        drawRoundRect(
            color = SpaceVoidBlack.copy(alpha = 0.85f),
            topLeft = Offset(barX - 1f, barY - 1f),
            size = Size(barW + 2f, barH + 2f),
            cornerRadius = CornerRadius(2.5f)
        )
        drawRoundRect(
            color = if (frac > 0.45f) NeonCyan else ExplosionOrange,
            topLeft = Offset(barX, barY),
            size = Size(barW * frac, barH),
            cornerRadius = CornerRadius(2f)
        )
    }
}

fun DrawScope.drawCollectible(item: Collectible) {
    val w = size.width
    val h = size.height
    val cx = item.x * w
    val cy = item.y * h
    val r = item.radiusW * w
    val pulse = 0.94f + 0.09f * sin(item.pulsePhase)

    when (item.kind) {
        CollectibleKind.GOLDEN_STAR -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(StarGold.copy(alpha = 0.30f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = r * 1.65f * pulse
                ),
                radius = r * 1.65f * pulse,
                center = Offset(cx, cy)
            )
            val starPath = buildStarPath(cx, cy, r * pulse, r * 0.44f * pulse, item.rotationRad)
            drawPath(
                path = starPath,
                brush = Brush.linearGradient(
                    colors = listOf(StarGoldBright, StarGold, ExplosionOrange),
                    start = Offset(cx - r, cy - r),
                    end = Offset(cx + r, cy + r)
                )
            )
            drawPath(
                path = starPath,
                color = StarGoldBright.copy(alpha = 0.82f),
                style = Stroke(width = 1.4f, join = StrokeJoin.Round)
            )
        }

        CollectibleKind.BLUE_CRYSTAL -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(NeonCyan.copy(alpha = 0.30f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = r * 1.7f * pulse
                ),
                radius = r * 1.7f * pulse,
                center = Offset(cx, cy)
            )
            rotate(degrees = (item.rotationRad * 180f / PI.toFloat()), pivot = Offset(cx, cy)) {
                val crystal = Path().apply {
                    moveTo(cx, cy - r * 1.15f)
                    lineTo(cx + r * 0.72f, cy)
                    lineTo(cx, cy + r * 1.15f)
                    lineTo(cx - r * 0.72f, cy)
                    close()
                }
                drawPath(
                    path = crystal,
                    brush = Brush.linearGradient(
                        colors = listOf(Color.White, CrystalBlue, ElectricBlue),
                        start = Offset(cx - r, cy - r),
                        end = Offset(cx + r, cy + r)
                    )
                )
                // Inner crystal facet line
                drawLine(
                    color = Color.White.copy(alpha = 0.65f),
                    start = Offset(cx, cy - r * 1.1f),
                    end = Offset(cx, cy + r * 1.1f),
                    strokeWidth = 1.4f
                )
                drawPath(
                    path = crystal,
                    color = NeonCyan.copy(alpha = 0.85f),
                    style = Stroke(width = 1.6f, join = StrokeJoin.Round)
                )
            }
        }

        CollectibleKind.COSMIC_COIN -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(StarGold.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = r * 1.55f * pulse
                ),
                radius = r * 1.55f * pulse,
                center = Offset(cx, cy)
            )
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(StarGoldBright, StarGold, Color(0xFFB56B14)),
                    start = Offset(cx - r, cy - r),
                    end = Offset(cx + r, cy + r)
                ),
                radius = r * pulse,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = StarGoldBright.copy(alpha = 0.75f),
                radius = r * pulse,
                center = Offset(cx, cy),
                style = Stroke(width = 1.6f)
            )
            drawCircle(
                color = DeepNavy.copy(alpha = 0.70f),
                radius = r * 0.56f * pulse,
                center = Offset(cx, cy),
                style = Stroke(width = 1.4f)
            )
            drawContext.canvas.nativeCanvas.apply {
                val paint = Paint().apply {
                    color = android.graphics.Color.parseColor("#0B111C")
                    textAlign = Paint.Align.CENTER
                    textSize = r * 0.92f * pulse
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    isAntiAlias = true
                }
                drawText("C", cx, cy + r * 0.33f * pulse, paint)
            }
        }
    }
}

fun DrawScope.drawPowerUpItem(powerUp: PowerUpItem) {
    val w = size.width
    val h = size.height
    val cx = powerUp.x * w
    val cy = powerUp.y * h
    val r = powerUp.radiusW * w
    val pulse = 0.94f + 0.08f * sin(powerUp.pulsePhase)

    val mainColor = when (powerUp.kind) {
        PowerUpKind.SHIELD -> ShieldCyan
        PowerUpKind.MAGNET -> MagnetMagenta
        PowerUpKind.DOUBLE_SCORE -> StarGold
    }

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(mainColor.copy(alpha = 0.34f), Color.Transparent),
            center = Offset(cx, cy),
            radius = r * 1.65f * pulse
        ),
        radius = r * 1.65f * pulse,
        center = Offset(cx, cy)
    )

    drawCircle(color = DeepNavy.copy(alpha = 0.94f), radius = r * pulse, center = Offset(cx, cy))
    drawCircle(color = mainColor, radius = r * pulse, center = Offset(cx, cy), style = Stroke(width = 2.4f))

    when (powerUp.kind) {
        PowerUpKind.SHIELD -> {
            val shield = Path().apply {
                moveTo(cx, cy - r * 0.50f)
                lineTo(cx + r * 0.42f, cy - r * 0.26f)
                lineTo(cx + r * 0.32f, cy + r * 0.24f)
                lineTo(cx, cy + r * 0.54f)
                lineTo(cx - r * 0.32f, cy + r * 0.24f)
                lineTo(cx - r * 0.42f, cy - r * 0.26f)
                close()
            }
            drawPath(shield, color = ShieldCyan.copy(alpha = 0.42f))
            drawPath(shield, color = Color.White, style = Stroke(width = 1.8f, join = StrokeJoin.Round))
        }

        PowerUpKind.MAGNET -> {
            drawArc(
                color = MagnetMagenta,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(cx - r * 0.40f, cy - r * 0.40f),
                size = Size(r * 0.80f, r * 0.80f),
                style = Stroke(width = (r * 0.17f).coerceAtLeast(2.6f), cap = StrokeCap.Round)
            )
            drawLine(
                color = Color.White,
                start = Offset(cx - r * 0.40f, cy),
                end = Offset(cx - r * 0.40f, cy + r * 0.32f),
                strokeWidth = (r * 0.17f).coerceAtLeast(2.6f),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White,
                start = Offset(cx + r * 0.40f, cy),
                end = Offset(cx + r * 0.40f, cy + r * 0.32f),
                strokeWidth = (r * 0.17f).coerceAtLeast(2.6f),
                cap = StrokeCap.Round
            )
        }

        PowerUpKind.DOUBLE_SCORE -> {
            drawContext.canvas.nativeCanvas.apply {
                val paint = Paint().apply {
                    color = android.graphics.Color.parseColor("#F2A33C")
                    textAlign = Paint.Align.CENTER
                    textSize = r * 0.90f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    isAntiAlias = true
                }
                drawText("2X", cx, cy + r * 0.32f, paint)
            }
        }
    }
}

fun DrawScope.drawWeaponUpgradeItem(item: WeaponUpgradeItem) {
    val w = size.width
    val h = size.height
    val cx = item.x * w
    val cy = item.y * h
    val r = item.radiusW * w
    val pulse = 0.94f + 0.08f * sin(item.pulsePhase)

    val accent = when (item.weaponType) {
        WeaponType.BASIC_LASER -> NeonCyan
        WeaponType.DOUBLE_LASER -> CrystalBlue
        WeaponType.TRIPLE_LASER -> MagnetMagenta
        WeaponType.SPREAD_SHOT -> ShieldCyan
        WeaponType.PLASMA_CANNON -> ElectricBlue
        WeaponType.MISSILE_LAUNCHER -> ExplosionOrange
    }

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(accent.copy(alpha = 0.34f), Color.Transparent),
            center = Offset(cx, cy),
            radius = r * 1.70f * pulse
        ),
        radius = r * 1.70f * pulse,
        center = Offset(cx, cy)
    )

    val hex = Path()
    for (i in 0 until 6) {
        val angle = (i * PI / 3.0).toFloat()
        val px = cx + cos(angle) * r * pulse
        val py = cy + sin(angle) * r * pulse
        if (i == 0) hex.moveTo(px, py) else hex.lineTo(px, py)
    }
    hex.close()
    drawPath(hex, color = CosmicIndigo.copy(alpha = 0.95f))
    drawPath(hex, color = accent, style = Stroke(width = 2.4f, join = StrokeJoin.Round))

    when (item.weaponType) {
        WeaponType.BASIC_LASER -> {
            drawLine(
                color = Color.White,
                start = Offset(cx, cy - r * 0.44f),
                end = Offset(cx, cy + r * 0.44f),
                strokeWidth = (r * 0.16f).coerceAtLeast(2.6f),
                cap = StrokeCap.Round
            )
        }

        WeaponType.DOUBLE_LASER -> {
            for (ox in listOf(-0.22f, 0.22f)) {
                drawLine(
                    color = Color.White,
                    start = Offset(cx + ox * r, cy - r * 0.42f),
                    end = Offset(cx + ox * r, cy + r * 0.42f),
                    strokeWidth = (r * 0.14f).coerceAtLeast(2.4f),
                    cap = StrokeCap.Round
                )
            }
        }

        WeaponType.TRIPLE_LASER -> {
            for (dx in listOf(-0.32f, 0f, 0.32f)) {
                drawLine(
                    color = Color.White,
                    start = Offset(cx + dx * r * 0.44f, cy + r * 0.40f),
                    end = Offset(cx + dx * r, cy - r * 0.42f),
                    strokeWidth = (r * 0.12f).coerceAtLeast(2.2f),
                    cap = StrokeCap.Round
                )
            }
        }

        WeaponType.SPREAD_SHOT -> {
            for (dx in listOf(-0.42f, -0.18f, 0.18f, 0.42f)) {
                drawLine(
                    color = Color.White,
                    start = Offset(cx, cy + r * 0.36f),
                    end = Offset(cx + dx * r, cy - r * 0.40f),
                    strokeWidth = (r * 0.11f).coerceAtLeast(2.0f),
                    cap = StrokeCap.Round
                )
            }
        }

        WeaponType.PLASMA_CANNON -> {
            drawCircle(
                brush = Brush.radialGradient(listOf(Color.White, NeonCyan, ElectricBlue)),
                radius = r * 0.42f,
                center = Offset(cx, cy)
            )
        }

        WeaponType.MISSILE_LAUNCHER -> {
            val missile = Path().apply {
                moveTo(cx, cy - r * 0.48f)
                lineTo(cx + r * 0.24f, cy + r * 0.34f)
                lineTo(cx, cy + r * 0.16f)
                lineTo(cx - r * 0.24f, cy + r * 0.34f)
                close()
            }
            drawPath(missile, color = StarGoldBright)
        }
    }
}

fun DrawScope.drawFxParticlesAndTexts(
    particles: List<FxParticle>,
    floatingTexts: List<FloatingScoreText>
) {
    val w = size.width
    val h = size.height

    for (p in particles) {
        val progress = (p.lifeSec / p.maxLifeSec).coerceIn(0f, 1f)
        val color = when (p.colorType) {
            ParticleColor.CYAN -> NeonCyan
            ParticleColor.BLUE -> CrystalBlue
            ParticleColor.GOLD -> StarGold
            ParticleColor.ORANGE -> ExplosionOrange
            ParticleColor.RED -> WarningRed
            ParticleColor.ROCK_GREY -> Color(0xFF9EA4AE)
            ParticleColor.MAGENTA -> MagnetMagenta
            ParticleColor.EMERALD -> EmeraldGlow
            ParticleColor.WHITE -> Color.White
        }
        val cx = p.x * w
        val cy = p.y * h
        if (p.isRing) {
            val radius = (1f - progress) * p.radiusW * w
            drawCircle(
                color = color.copy(alpha = progress * 0.65f),
                radius = radius.coerceAtLeast(2f),
                center = Offset(cx, cy),
                style = Stroke(width = (3.2f * progress).coerceAtLeast(1.1f))
            )
        } else {
            drawCircle(
                color = color.copy(alpha = progress * 0.92f),
                radius = (p.radiusW * w * (0.45f + 0.55f * progress)).coerceAtLeast(1.5f),
                center = Offset(cx, cy)
            )
        }
    }

    for (ft in floatingTexts) {
        val alpha = (ft.lifeSec / ft.maxLifeSec).coerceIn(0f, 1f)
        drawContext.canvas.nativeCanvas.apply {
            val paint = Paint().apply {
                color = if (ft.isBonus) {
                    android.graphics.Color.argb((alpha * 255).toInt(), 86, 207, 225)
                } else {
                    android.graphics.Color.argb((alpha * 255).toInt(), 242, 163, 60)
                }
                textAlign = Paint.Align.CENTER
                textSize = (w * 0.042f).coerceAtLeast(24f)
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
                setShadowLayer(6f, 0f, 2f, android.graphics.Color.BLACK)
            }
            drawText(ft.text, ft.x * w, ft.y * h, paint)
        }
    }
}

fun buildStarPath(
    cx: Float,
    cy: Float,
    outerR: Float,
    innerR: Float,
    rotationRad: Float
): Path {
    val path = Path()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outerR else innerR
        val angle = rotationRad - (PI / 2.0).toFloat() + (i * PI / 5.0).toFloat()
        val px = cx + cos(angle) * r
        val py = cy + sin(angle) * r
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    return path
}
