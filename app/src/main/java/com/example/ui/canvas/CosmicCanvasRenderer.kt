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
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private val EmeraldGlow = Color(0xFF10B981)
private val EmeraldBright = Color(0xFF34D399)

fun DrawScope.drawCosmicBackground(world: GameWorldState) {
    val w = size.width
    val h = size.height
    val stage = world.activeCampaignLevel?.stage
    val bgTop = if (stage != null) Color(stage.bgTopHex) else SpaceVoidBlack
    val bgMid = if (stage != null) Color(stage.bgMidHex) else DeepNavy
    val bgLower = if (stage != null) Color(stage.bgMidHex).copy(alpha = 0.72f) else CosmicIndigo

    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(bgTop, bgMid, bgLower, bgTop)
        )
    )

    val stageNebula = stage?.let { Color(it.nebulaPrimaryHex) }
    val stageAccent = stage?.let { Color(it.accentHex) }

    for (cloud in world.nebulae) {
        val cx = cloud.x * w
        val cy = cloud.y * h
        val r = cloud.radiusW * w
        val baseColor = when (cloud.colorIndex) {
            0 -> stageNebula ?: CosmicPurple
            1 -> stageAccent ?: ElectricBlue
            else -> NebulaPink
        }
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    baseColor.copy(alpha = cloud.alpha),
                    baseColor.copy(alpha = cloud.alpha * 0.35f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = r
            ),
            radius = r,
            center = Offset(cx, cy)
        )
    }

    for (planet in world.planets) {
        val cx = planet.x * w
        val cy = planet.y * h
        val r = planet.radiusW * w
        val mainColor = if (planet.colorIndex == 0) Color(0xFF4F46E5) else Color(0xFF0E7490)
        val shadowColor = Color(0xFF080C22)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(mainColor.copy(alpha = 0.25f), Color.Transparent),
                center = Offset(cx, cy),
                radius = r * 1.55f
            ),
            radius = r * 1.55f,
            center = Offset(cx, cy)
        )

        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(mainColor.copy(alpha = 0.72f), shadowColor.copy(alpha = 0.92f)),
                start = Offset(cx - r, cy - r),
                end = Offset(cx + r, cy + r)
            ),
            radius = r,
            center = Offset(cx, cy)
        )

        drawCircle(
            color = NeonCyan.copy(alpha = 0.16f),
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = 1.5f)
        )

        if (planet.hasRing) {
            rotate(degrees = (planet.ringTiltRad * 180f / PI.toFloat()), pivot = Offset(cx, cy)) {
                drawOval(
                    color = CosmicPurple.copy(alpha = 0.42f),
                    topLeft = Offset(cx - r * 1.85f, cy - r * 0.36f),
                    size = Size(r * 3.7f, r * 0.72f),
                    style = Stroke(width = (r * 0.12f).coerceAtLeast(2f))
                )
                drawOval(
                    color = NeonCyan.copy(alpha = 0.22f),
                    topLeft = Offset(cx - r * 1.55f, cy - r * 0.28f),
                    size = Size(r * 3.1f, r * 0.56f),
                    style = Stroke(width = 1.5f)
                )
            }
        }
    }

    for (star in world.bgStars) {
        val sx = star.x * w
        val sy = star.y * h
        val twinkle = 0.68f + 0.32f * sin(world.totalTimeSec * 3.2f + star.twinkleOffset)
        val alpha = (star.alpha * twinkle).coerceIn(0.08f, 1f)
        val color = when (star.tintIndex) {
            1 -> NeonCyan
            2 -> Color(0xFFD8B4FE)
            else -> Color.White
        }
        val radiusPx = star.radiusDp * density

        if (star.layer == 2) {
            drawLine(
                color = color.copy(alpha = alpha * 0.45f),
                start = Offset(sx, sy - radiusPx * 4.5f),
                end = Offset(sx, sy),
                strokeWidth = radiusPx * 0.9f,
                cap = StrokeCap.Round
            )
        }
        drawCircle(
            color = color.copy(alpha = alpha),
            radius = radiusPx,
            center = Offset(sx, sy)
        )
    }
}

private data class ShipVisualPalette(
    val hullLight: Color,
    val hullDark: Color,
    val trimAccent: Color,
    val flameColors: List<Color>
)

private fun resolvePalette(shipId: ShipId, skin: ShipSkin, trail: EngineTrail): ShipVisualPalette {
    val flameColors = when (trail) {
        EngineTrail.PLASMA_CYAN -> listOf(Color.White, NeonCyan, ElectricBlue.copy(alpha = 0.22f))
        EngineTrail.VIOLET_NEBULA -> listOf(Color.White, MagnetMagenta, CosmicPurple.copy(alpha = 0.22f))
        EngineTrail.SOLAR_FLARE -> listOf(Color.White, StarGoldBright, ExplosionOrange.copy(alpha = 0.22f))
        EngineTrail.EMERALD_ION -> listOf(Color.White, EmeraldBright, EmeraldGlow.copy(alpha = 0.22f))
        EngineTrail.HYPER_PRISM -> listOf(Color.White, NeonCyan, MagnetMagenta.copy(alpha = 0.28f))
    }

    if (skin == ShipSkin.CYBER_DEFAULT) {
        return when (shipId) {
            ShipId.NOVA -> ShipVisualPalette(Color(0xFFCBD5E1), Color(0xFF334155), NeonCyan, flameColors)
            ShipId.PHANTOM -> ShipVisualPalette(Color(0xFF312E81), Color(0xFF0F172A), MagnetMagenta, flameColors)
            ShipId.TITAN -> ShipVisualPalette(Color(0xFF94A3B8), Color(0xFF1E293B), ElectricBlue, flameColors)
            ShipId.VORTEX -> ShipVisualPalette(Color(0xFF93C5FD), Color(0xFF1E3A8A), NeonCyan, flameColors)
            ShipId.PULSAR -> ShipVisualPalette(Color(0xFFCBD5E1), Color(0xFF0F172A), CosmicPurple, flameColors)
            ShipId.ECLIPSE -> ShipVisualPalette(Color(0xFF334155), Color(0xFF090D16), StarGold, flameColors)
        }
    }

    val primary = Color(skin.primaryHex)
    val accent = Color(skin.accentHex)
    val dark = Color(
        red = primary.red * 0.34f,
        green = primary.green * 0.34f,
        blue = primary.blue * 0.42f,
        alpha = 1f
    )
    return ShipVisualPalette(
        hullLight = primary,
        hullDark = dark,
        trimAccent = accent,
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

    if (magnetRemainingSec > 0f) {
        val p1 = (timeSec * 1.6f) % 1f
        val p2 = (timeSec * 1.6f + 0.5f) % 1f
        for (p in listOf(p1, p2)) {
            drawCircle(
                color = MagnetMagenta.copy(alpha = (1f - p) * 0.42f),
                radius = shipScalePx * (1.2f + p * 1.8f),
                center = Offset(cx, cy),
                style = Stroke(width = 2.5f)
            )
        }
    }

    if (doubleScoreRemainingSec > 0f) {
        val pulse = 0.88f + 0.12f * sin(timeSec * 6f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(StarGold.copy(alpha = 0.28f), Color.Transparent),
                center = Offset(cx, cy),
                radius = shipScalePx * 1.8f * pulse
            ),
            radius = shipScalePx * 1.8f * pulse,
            center = Offset(cx, cy)
        )
    }

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(palette.trimAccent.copy(alpha = 0.26f), palette.flameColors[1].copy(alpha = 0.10f), Color.Transparent),
            center = Offset(cx, cy),
            radius = shipScalePx * 1.85f
        ),
        radius = shipScalePx * 1.85f,
        center = Offset(cx, cy)
    )

    rotate(degrees = bankAngleDeg, pivot = Offset(cx, cy)) {
        val s = shipScalePx
        val flicker = 0.82f + 0.28f * sin(timeSec * 42f)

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
            0.45f + 0.35f * sin(timeSec * 18f)
        } else {
            0.78f
        }
        val shieldR = shipScalePx * 1.44f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Transparent,
                    ShieldCyan.copy(alpha = shieldAlpha * 0.26f),
                    ShieldCyan.copy(alpha = shieldAlpha * 0.52f)
                ),
                center = Offset(cx, cy),
                radius = shieldR
            ),
            radius = shieldR,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = NeonCyan.copy(alpha = shieldAlpha),
            radius = shieldR,
            center = Offset(cx, cy),
            style = Stroke(width = 3.2f)
        )
    }
}

private fun DrawScope.drawNovaHull(cx: Float, cy: Float, s: Float, flicker: Float, p: ShipVisualPalette) {
    val flamePath = Path().apply {
        moveTo(cx - s * 0.19f, cy + s * 0.62f)
        lineTo(cx, cy + s * (1.24f + 0.34f * flicker))
        lineTo(cx + s * 0.19f, cy + s * 0.62f)
        close()
    }
    drawPath(
        path = flamePath,
        brush = Brush.verticalGradient(
            colors = p.flameColors,
            startY = cy + s * 0.6f,
            endY = cy + s * 1.55f
        )
    )
    for (side in listOf(-1f, 1f)) {
        val sideFlame = Path().apply {
            moveTo(cx + side * s * 0.42f, cy + s * 0.56f)
            lineTo(cx + side * s * 0.48f, cy + s * (0.94f + 0.18f * flicker))
            lineTo(cx + side * s * 0.54f, cy + s * 0.56f)
            close()
        }
        drawPath(sideFlame, color = p.flameColors[1].copy(alpha = 0.85f))
    }

    for (side in listOf(-1f, 1f)) {
        val wing = Path().apply {
            moveTo(cx + side * s * 0.22f, cy - s * 0.18f)
            lineTo(cx + side * s * 0.96f, cy + s * 0.48f)
            lineTo(cx + side * s * 0.78f, cy + s * 0.64f)
            lineTo(cx + side * s * 0.24f, cy + s * 0.42f)
            close()
        }
        drawPath(
            wing,
            brush = Brush.linearGradient(
                colors = listOf(p.hullDark, Color(0xFF0F172A), p.trimAccent.copy(alpha = 0.55f))
            )
        )
        drawLine(
            color = p.trimAccent,
            start = Offset(cx + side * s * 0.94f, cy + s * 0.48f),
            end = Offset(cx + side * s * 0.24f, cy - s * 0.15f),
            strokeWidth = (s * 0.055f).coerceAtLeast(2f),
            cap = StrokeCap.Round
        )
    }

    val hull = Path().apply {
        moveTo(cx, cy - s * 1.02f)
        lineTo(cx + s * 0.34f, cy - s * 0.18f)
        lineTo(cx + s * 0.28f, cy + s * 0.62f)
        lineTo(cx - s * 0.28f, cy + s * 0.62f)
        lineTo(cx - s * 0.34f, cy - s * 0.18f)
        close()
    }
    drawPath(
        path = hull,
        brush = Brush.horizontalGradient(
            colors = listOf(p.hullDark, p.hullLight, p.hullDark),
            startX = cx - s * 0.35f,
            endX = cx + s * 0.35f
        )
    )
    drawPath(hull, color = p.trimAccent.copy(alpha = 0.88f), style = Stroke(width = (s * 0.045f).coerceAtLeast(1.8f)))

    val cockpit = Path().apply {
        moveTo(cx, cy - s * 0.56f)
        lineTo(cx + s * 0.15f, cy - s * 0.12f)
        lineTo(cx, cy + s * 0.12f)
        lineTo(cx - s * 0.15f, cy - s * 0.12f)
        close()
    }
    drawPath(cockpit, brush = Brush.verticalGradient(listOf(Color.White, p.trimAccent, ElectricBlue)))
}

private fun DrawScope.drawPhantomHull(cx: Float, cy: Float, s: Float, flicker: Float, p: ShipVisualPalette) {
    val flame = Path().apply {
        moveTo(cx - s * 0.14f, cy + s * 0.64f)
        lineTo(cx, cy + s * (1.28f + 0.36f * flicker))
        lineTo(cx + s * 0.14f, cy + s * 0.64f)
        close()
    }
    drawPath(flame, brush = Brush.verticalGradient(p.flameColors))

    val delta = Path().apply {
        moveTo(cx, cy - s * 1.12f)
        lineTo(cx + s * 0.92f, cy + s * 0.58f)
        lineTo(cx + s * 0.34f, cy + s * 0.42f)
        lineTo(cx + s * 0.18f, cy + s * 0.68f)
        lineTo(cx - s * 0.18f, cy + s * 0.68f)
        lineTo(cx - s * 0.34f, cy + s * 0.42f)
        lineTo(cx - s * 0.92f, cy + s * 0.58f)
        close()
    }
    drawPath(delta, brush = Brush.verticalGradient(listOf(p.hullLight, p.hullDark, Color(0xFF090D16))))
    drawPath(delta, color = p.trimAccent.copy(alpha = 0.92f), style = Stroke(width = (s * 0.05f).coerceAtLeast(2f)))

    for (side in listOf(-1f, 1f)) {
        drawLine(
            color = NeonCyan,
            start = Offset(cx + side * s * 0.15f, cy - s * 0.42f),
            end = Offset(cx + side * s * 0.72f, cy + s * 0.48f),
            strokeWidth = (s * 0.04f).coerceAtLeast(1.8f),
            cap = StrokeCap.Round
        )
    }

    val canopy = Path().apply {
        moveTo(cx, cy - s * 0.68f)
        lineTo(cx + s * 0.11f, cy - s * 0.10f)
        lineTo(cx, cy + s * 0.14f)
        lineTo(cx - s * 0.11f, cy - s * 0.10f)
        close()
    }
    drawPath(canopy, brush = Brush.verticalGradient(listOf(Color.White, p.trimAccent, CosmicPurple)))
}

private fun DrawScope.drawTitanHull(cx: Float, cy: Float, s: Float, flicker: Float, p: ShipVisualPalette) {
    for (side in listOf(-1f, 1f)) {
        val flame = Path().apply {
            moveTo(cx + side * s * 0.42f - s * 0.14f, cy + s * 0.68f)
            lineTo(cx + side * s * 0.42f, cy + s * (1.22f + 0.28f * flicker))
            lineTo(cx + side * s * 0.42f + s * 0.14f, cy + s * 0.68f)
            close()
        }
        drawPath(flame, brush = Brush.verticalGradient(p.flameColors))
    }

    val wings = Path().apply {
        moveTo(cx, cy - s * 0.65f)
        lineTo(cx + s * 0.98f, cy + s * 0.15f)
        lineTo(cx + s * 0.88f, cy + s * 0.68f)
        lineTo(cx - s * 0.88f, cy + s * 0.68f)
        lineTo(cx - s * 0.98f, cy + s * 0.15f)
        close()
    }
    drawPath(wings, brush = Brush.horizontalGradient(listOf(p.hullDark, p.hullLight, p.hullDark)))
    drawPath(wings, color = p.trimAccent, style = Stroke(width = (s * 0.055f).coerceAtLeast(2.2f)))

    for (side in listOf(-1f, 1f)) {
        val prong = Path().apply {
            moveTo(cx + side * s * 0.18f, cy - s * 0.96f)
            lineTo(cx + side * s * 0.44f, cy - s * 0.30f)
            lineTo(cx + side * s * 0.48f, cy + s * 0.68f)
            lineTo(cx + side * s * 0.14f, cy + s * 0.68f)
            close()
        }
        drawPath(prong, color = p.hullLight)
        drawPath(prong, color = p.trimAccent.copy(alpha = 0.85f), style = Stroke(width = 1.8f))
    }

    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color.White, p.trimAccent, ElectricBlue)),
        topLeft = Offset(cx - s * 0.18f, cy - s * 0.35f),
        size = Size(s * 0.36f, s * 0.55f),
        cornerRadius = CornerRadius(s * 0.10f)
    )
}

private fun DrawScope.drawVortexHull(cx: Float, cy: Float, s: Float, flicker: Float, p: ShipVisualPalette) {
    for (ox in listOf(-0.46f, 0f, 0.46f)) {
        val flame = Path().apply {
            moveTo(cx + ox * s - s * 0.10f, cy + s * 0.62f)
            lineTo(cx + ox * s, cy + s * (1.14f + 0.30f * flicker))
            lineTo(cx + ox * s + s * 0.10f, cy + s * 0.62f)
            close()
        }
        drawPath(flame, brush = Brush.verticalGradient(p.flameColors))
    }

    for (side in listOf(-1f, 1f)) {
        val wing = Path().apply {
            moveTo(cx + side * s * 0.22f, cy + s * 0.10f)
            lineTo(cx + side * s * 0.96f, cy - s * 0.32f)
            lineTo(cx + side * s * 0.78f, cy + s * 0.58f)
            lineTo(cx + side * s * 0.24f, cy + s * 0.54f)
            close()
        }
        drawPath(wing, brush = Brush.linearGradient(listOf(p.hullDark, p.hullLight, p.trimAccent.copy(alpha = 0.55f))))
        drawPath(wing, color = p.trimAccent, style = Stroke(width = (s * 0.045f).coerceAtLeast(1.8f)))
    }

    val core = Path().apply {
        moveTo(cx, cy - s * 1.04f)
        lineTo(cx + s * 0.30f, cy - s * 0.10f)
        lineTo(cx + s * 0.22f, cy + s * 0.64f)
        lineTo(cx - s * 0.22f, cy + s * 0.64f)
        lineTo(cx - s * 0.30f, cy - s * 0.10f)
        close()
    }
    drawPath(core, brush = Brush.horizontalGradient(listOf(p.hullDark, p.hullLight, p.hullDark)))
    drawCircle(color = p.trimAccent, radius = s * 0.14f, center = Offset(cx, cy - s * 0.15f))
}

private fun DrawScope.drawPulsarHull(cx: Float, cy: Float, s: Float, flicker: Float, p: ShipVisualPalette) {
    val flame = Path().apply {
        moveTo(cx - s * 0.22f, cy + s * 0.64f)
        lineTo(cx, cy + s * (1.28f + 0.30f * flicker))
        lineTo(cx + s * 0.22f, cy + s * 0.64f)
        close()
    }
    drawPath(flame, brush = Brush.verticalGradient(p.flameColors))

    val body = Path().apply {
        moveTo(cx, cy - s * 0.75f)
        lineTo(cx + s * 0.90f, cy + s * 0.25f)
        lineTo(cx + s * 0.68f, cy + s * 0.65f)
        lineTo(cx - s * 0.68f, cy + s * 0.65f)
        lineTo(cx - s * 0.90f, cy + s * 0.25f)
        close()
    }
    drawPath(body, brush = Brush.verticalGradient(listOf(p.hullLight, p.hullDark)))
    drawPath(body, color = p.trimAccent, style = Stroke(width = (s * 0.05f).coerceAtLeast(2f)))

    for (side in listOf(-1f, 1f)) {
        drawRoundRect(
            color = p.hullLight,
            topLeft = Offset(cx + side * s * 0.30f - s * 0.07f, cy - s * 1.06f),
            size = Size(s * 0.14f, s * 1.15f),
            cornerRadius = CornerRadius(s * 0.04f)
        )
        drawLine(
            color = p.trimAccent,
            start = Offset(cx + side * s * 0.30f, cy - s * 1.02f),
            end = Offset(cx + side * s * 0.30f, cy - s * 0.10f),
            strokeWidth = (s * 0.055f).coerceAtLeast(2f),
            cap = StrokeCap.Round
        )
    }

    val core = Path().apply {
        moveTo(cx, cy - s * 0.55f)
        lineTo(cx + s * 0.16f, cy - s * 0.05f)
        lineTo(cx, cy + s * 0.25f)
        lineTo(cx - s * 0.16f, cy - s * 0.05f)
        close()
    }
    drawPath(core, brush = Brush.verticalGradient(listOf(Color.White, p.trimAccent, CosmicPurple)))
}

private fun DrawScope.drawEclipseHull(cx: Float, cy: Float, s: Float, flicker: Float, p: ShipVisualPalette) {
    val flame = Path().apply {
        moveTo(cx - s * 0.20f, cy + s * 0.62f)
        lineTo(cx, cy + s * (1.30f + 0.35f * flicker))
        lineTo(cx + s * 0.20f, cy + s * 0.62f)
        close()
    }
    drawPath(flame, brush = Brush.verticalGradient(p.flameColors))

    for (side in listOf(-1f, 1f)) {
        val crescentWing = Path().apply {
            moveTo(cx + side * s * 0.20f, cy - s * 0.30f)
            lineTo(cx + side * s * 1.02f, cy + s * 0.20f)
            lineTo(cx + side * s * 0.72f, cy + s * 0.70f)
            lineTo(cx + side * s * 0.25f, cy + s * 0.45f)
            close()
        }
        drawPath(
            crescentWing,
            brush = Brush.linearGradient(listOf(p.hullDark, Color(0xFF090D16), p.trimAccent.copy(alpha = 0.45f)))
        )
        drawLine(
            color = p.trimAccent,
            start = Offset(cx + side * s * 0.22f, cy - s * 0.28f),
            end = Offset(cx + side * s * 0.98f, cy + s * 0.20f),
            strokeWidth = (s * 0.055f).coerceAtLeast(2.2f),
            cap = StrokeCap.Round
        )
    }

    val hull = Path().apply {
        moveTo(cx, cy - s * 1.08f)
        lineTo(cx + s * 0.32f, cy - s * 0.14f)
        lineTo(cx + s * 0.24f, cy + s * 0.64f)
        lineTo(cx - s * 0.24f, cy + s * 0.64f)
        lineTo(cx - s * 0.32f, cy - s * 0.14f)
        close()
    }
    drawPath(hull, brush = Brush.verticalGradient(listOf(p.hullLight, p.hullDark)))
    drawPath(hull, color = p.trimAccent, style = Stroke(width = (s * 0.05f).coerceAtLeast(2f)))

    val core = Path().apply {
        moveTo(cx, cy - s * 0.60f)
        lineTo(cx + s * 0.14f, cy - s * 0.08f)
        lineTo(cx, cy + s * 0.18f)
        lineTo(cx - s * 0.14f, cy - s * 0.08f)
        close()
    }
    drawPath(core, brush = Brush.verticalGradient(listOf(Color.White, StarGoldBright, p.trimAccent)))
}

fun DrawScope.drawLaserBolt(laser: LaserBolt) {
    val w = size.width
    val h = size.height
    val cx = laser.x * w
    val cy = laser.y * h
    val r = laser.radiusW * w
    val lvScale = 1f + (laser.weaponLevel - 1) * 0.18f

    when (laser.weaponType) {
        WeaponType.PLASMA_CANNON -> {
            val orbR = r * lvScale
            val outerColor = if (laser.weaponLevel >= 3) MagnetMagenta else ElectricBlue
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, NeonCyan, outerColor.copy(alpha = 0.32f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = orbR * 2.25f
                ),
                radius = orbR * 2.25f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = Color.White,
                radius = orbR * 0.72f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = if (laser.weaponLevel >= 2) StarGoldBright else NeonCyan,
                radius = orbR * 1.15f,
                center = Offset(cx, cy),
                style = Stroke(width = 2.6f)
            )
        }

        WeaponType.MISSILE_LAUNCHER -> {
            val angleDeg = (atan2(laser.vy, laser.vx) * 180.0 / PI).toFloat() + 90f
            val ms = r * 1.35f * lvScale
            rotate(degrees = angleDeg, pivot = Offset(cx, cy)) {
                // Exhaust glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(StarGoldBright, ExplosionOrange, Color.Transparent),
                        center = Offset(cx, cy + ms * 0.95f),
                        radius = ms * 1.2f
                    ),
                    radius = ms * 1.2f,
                    center = Offset(cx, cy + ms * 0.95f)
                )
                // Side fins
                val fins = Path().apply {
                    moveTo(cx - ms * 0.72f, cy + ms * 0.85f)
                    lineTo(cx, cy + ms * 0.15f)
                    lineTo(cx + ms * 0.72f, cy + ms * 0.85f)
                    close()
                }
                drawPath(fins, color = ExplosionOrange)
                // Missile body
                val body = Path().apply {
                    moveTo(cx, cy - ms * 1.15f)
                    lineTo(cx + ms * 0.36f, cy - ms * 0.25f)
                    lineTo(cx + ms * 0.32f, cy + ms * 0.75f)
                    lineTo(cx - ms * 0.32f, cy + ms * 0.75f)
                    lineTo(cx - ms * 0.36f, cy - ms * 0.25f)
                    close()
                }
                drawPath(body, color = Color(0xFFE2E8F0))
                drawPath(body, color = NeonCyan, style = Stroke(width = 1.6f))
                // Warhead tip
                val nose = Path().apply {
                    moveTo(cx, cy - ms * 1.15f)
                    lineTo(cx + ms * 0.28f, cy - ms * 0.45f)
                    lineTo(cx - ms * 0.28f, cy - ms * 0.45f)
                    close()
                }
                drawPath(nose, color = if (laser.weaponLevel >= 3) StarGold else WarningRed)
            }
        }

        else -> {
            val angleDeg = (atan2(laser.vy, laser.vx) * 180.0 / PI).toFloat() + 90f
            val beamLen = r * (4.8f + laser.weaponLevel * 0.65f)
            val beamColor = when {
                laser.weaponLevel >= 3 -> StarGoldBright
                laser.shipId == ShipId.ECLIPSE -> StarGold
                laser.weaponType == WeaponType.SPREAD_SHOT -> CrystalBlue
                laser.weaponType == WeaponType.TRIPLE_LASER -> MagnetMagenta
                else -> NeonCyan
            }
            val tailColor = when (laser.weaponType) {
                WeaponType.TRIPLE_LASER -> CosmicPurple
                else -> ElectricBlue
            }

            rotate(degrees = angleDeg, pivot = Offset(cx, cy)) {
                drawLine(
                    brush = Brush.verticalGradient(
                        colors = listOf(beamColor, tailColor.copy(alpha = 0.18f)),
                        startY = cy - beamLen * 0.5f,
                        endY = cy + beamLen * 0.8f
                    ),
                    start = Offset(cx, cy - beamLen * 0.5f),
                    end = Offset(cx, cy + beamLen * 0.75f),
                    strokeWidth = (r * 1.95f * lvScale).coerceAtLeast(6f),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White,
                    start = Offset(cx, cy - beamLen * 0.45f),
                    end = Offset(cx, cy + beamLen * 0.45f),
                    strokeWidth = (r * 0.82f * lvScale).coerceAtLeast(2.5f),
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
        val pulse = 0.45f + 0.55f * kotlin.math.abs(sin(timeSec * 14f))
        val cx = warn.x * w
        when (warn.attackType) {
            EnemyProjectileKind.LASER_BEAM -> {
                val laneW = warn.widthW * w
                drawRect(
                    color = WarningRed.copy(alpha = 0.14f + 0.16f * pulse),
                    topLeft = Offset(cx - laneW * 0.5f, 0f),
                    size = Size(laneW, h)
                )
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f), timeSec * 160f)
                for (edgeX in listOf(cx - laneW * 0.5f, cx + laneW * 0.5f)) {
                    drawLine(
                        color = WarningRed.copy(alpha = 0.75f * pulse),
                        start = Offset(edgeX, 0f),
                        end = Offset(edgeX, h),
                        strokeWidth = 3f,
                        pathEffect = dashEffect
                    )
                }
                drawContext.canvas.nativeCanvas.apply {
                    val paint = Paint().apply {
                        color = android.graphics.Color.argb((220 * pulse).toInt().coerceIn(80, 255), 255, 59, 92)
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
                    color = WarningRed.copy(alpha = 0.7f * pulse),
                    radius = r,
                    center = Offset(cx, y),
                    style = Stroke(width = 3f)
                )
                drawLine(
                    color = StarGold.copy(alpha = 0.85f * pulse),
                    start = Offset(cx - r * 1.2f, y),
                    end = Offset(cx + r * 1.2f, y),
                    strokeWidth = 2.2f
                )
                drawLine(
                    color = StarGold.copy(alpha = 0.85f * pulse),
                    start = Offset(cx, y - r * 1.2f),
                    end = Offset(cx, y + r * 1.2f),
                    strokeWidth = 2.2f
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
                    colors = listOf(Color.Transparent, WarningRed.copy(alpha = 0.65f), Color.White, WarningRed.copy(alpha = 0.65f), Color.Transparent),
                    startX = cx - beamW * 1.3f,
                    endX = cx + beamW * 1.3f
                ),
                topLeft = Offset(cx - beamW * 1.3f, cy),
                size = Size(beamW * 2.6f, h - cy)
            )
            drawRect(
                color = Color.White.copy(alpha = flicker),
                topLeft = Offset(cx - beamW * 0.28f, cy),
                size = Size(beamW * 0.56f, h - cy)
            )
        }

        EnemyProjectileKind.PLASMA_ORB -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, WarningRed, NebulaPink.copy(alpha = 0.25f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = r * 2.0f
                ),
                radius = r * 2.0f,
                center = Offset(cx, cy)
            )
            drawCircle(color = StarGoldBright, radius = r * 0.55f, center = Offset(cx, cy))
        }

        EnemyProjectileKind.HOMING_MISSILE -> {
            val angleDeg = (atan2(ep.vy, ep.vx) * 180.0 / PI).toFloat() + 90f
            rotate(degrees = angleDeg, pivot = Offset(cx, cy)) {
                drawCircle(
                    color = ExplosionOrange.copy(alpha = 0.45f),
                    radius = r * 1.6f,
                    center = Offset(cx, cy)
                )
                val missile = Path().apply {
                    moveTo(cx, cy - r * 1.35f)
                    lineTo(cx + r * 0.58f, cy + r * 0.9f)
                    lineTo(cx, cy + r * 0.45f)
                    lineTo(cx - r * 0.58f, cy + r * 0.9f)
                    close()
                }
                drawPath(missile, color = WarningRed)
                drawPath(missile, color = StarGoldBright, style = Stroke(width = 2f))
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
    val hover = sin(timeSec * 3.5f) * r * 0.05f
    val y = cy + hover

    val phase2 = boss.phase >= 2
    val auraColor = if (phase2) WarningRed else when (boss.kind) {
        BossKind.IRON_DREADNOUGHT -> ExplosionOrange
        BossKind.VOID_SENTINEL -> MagnetMagenta
        BossKind.CRIMSON_LEVIATHAN -> WarningRed
        BossKind.CHRONO_VORTEX -> NeonCyan
        BossKind.OMEGA_OBLITERATOR -> StarGold
        BossKind.COSMIC_OVERLORD -> WarningRed
    }

    // Outer boss aura
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(auraColor.copy(alpha = if (phase2) 0.36f else 0.22f), Color.Transparent),
            center = Offset(cx, y),
            radius = r * 1.7f
        ),
        radius = r * 1.7f,
        center = Offset(cx, y)
    )

    when (boss.kind) {
        BossKind.IRON_DREADNOUGHT -> {
            // Armored angular dreadnought battleship
            val hull = Path().apply {
                moveTo(cx - r * 1.15f, y - r * 0.25f)
                lineTo(cx - r * 0.60f, y - r * 0.72f)
                lineTo(cx + r * 0.60f, y - r * 0.72f)
                lineTo(cx + r * 1.15f, y - r * 0.25f)
                lineTo(cx + r * 0.85f, y + r * 0.62f)
                lineTo(cx, y + r * 0.92f)
                lineTo(cx - r * 0.85f, y + r * 0.62f)
                close()
            }
            drawPath(hull, brush = Brush.verticalGradient(listOf(Color(0xFF475569), Color(0xFF1E293B), Color(0xFF0F172A))))
            drawPath(hull, color = auraColor, style = Stroke(width = 3.2f, join = StrokeJoin.Round))

            for (side in listOf(-1f, 1f)) {
                drawRoundRect(
                    color = Color(0xFF334155),
                    topLeft = Offset(cx + side * r * 0.62f - r * 0.14f, y + r * 0.15f),
                    size = Size(r * 0.28f, r * 0.72f),
                    cornerRadius = CornerRadius(r * 0.06f)
                )
            }
        }

        BossKind.VOID_SENTINEL -> {
            // Alien mechanical crescent cruiser
            val outerRing = Path().apply {
                moveTo(cx, y - r * 0.82f)
                lineTo(cx + r * 1.15f, y + r * 0.05f)
                lineTo(cx + r * 0.72f, y + r * 0.82f)
                lineTo(cx + r * 0.32f, y + r * 0.32f)
                lineTo(cx, y + r * 0.75f)
                lineTo(cx - r * 0.32f, y + r * 0.32f)
                lineTo(cx - r * 0.72f, y + r * 0.82f)
                lineTo(cx - r * 1.15f, y + r * 0.05f)
                close()
            }
            drawPath(outerRing, brush = Brush.verticalGradient(listOf(CosmicPurple, Color(0xFF1E1B4B))))
            drawPath(outerRing, color = MagnetMagenta, style = Stroke(width = 3.0f, join = StrokeJoin.Round))
        }

        BossKind.CRIMSON_LEVIATHAN -> {
            // Magma siege warship with twin spiked prows
            val body = Path().apply {
                moveTo(cx - r * 1.18f, y + r * 0.22f)
                lineTo(cx - r * 0.90f, y - r * 0.65f)
                lineTo(cx - r * 0.25f, y - r * 0.38f)
                lineTo(cx + r * 0.25f, y - r * 0.38f)
                lineTo(cx + r * 0.90f, y - r * 0.65f)
                lineTo(cx + r * 1.18f, y + r * 0.22f)
                lineTo(cx + r * 0.45f, y + r * 0.88f)
                lineTo(cx - r * 0.45f, y + r * 0.88f)
                close()
            }
            drawPath(body, brush = Brush.verticalGradient(listOf(Color(0xFF7F1D1D), Color(0xFF180E12))))
            drawPath(body, color = ExplosionOrange, style = Stroke(width = 3.2f, join = StrokeJoin.Round))
        }

        BossKind.CHRONO_VORTEX -> {
            // Geometric rotating cosmic matrix machine
            rotate(degrees = timeSec * 45f, pivot = Offset(cx, y)) {
                val hex = Path()
                for (i in 0 until 6) {
                    val a = (i * PI / 3.0).toFloat()
                    val px = cx + cos(a) * r * 1.04f
                    val py = y + sin(a) * r * 1.04f
                    if (i == 0) hex.moveTo(px, py) else hex.lineTo(px, py)
                }
                hex.close()
                drawPath(hex, color = DeepNavy)
                drawPath(hex, color = NeonCyan, style = Stroke(width = 3.4f))
            }
            rotate(degrees = -timeSec * 65f, pivot = Offset(cx, y)) {
                val inner = Path()
                for (i in 0 until 4) {
                    val a = (i * PI / 2.0).toFloat()
                    val px = cx + cos(a) * r * 0.72f
                    val py = y + sin(a) * r * 0.72f
                    if (i == 0) inner.moveTo(px, py) else inner.lineTo(px, py)
                }
                inner.close()
                drawPath(inner, color = CosmicPurple.copy(alpha = 0.75f))
                drawPath(inner, color = StarGoldBright, style = Stroke(width = 2.6f))
            }
        }

        BossKind.OMEGA_OBLITERATOR -> {
            // Sovereign multi-wing Omega flagship
            val fortress = Path().apply {
                moveTo(cx, y - r * 0.92f)
                lineTo(cx + r * 1.24f, y - r * 0.25f)
                lineTo(cx + r * 1.02f, y + r * 0.58f)
                lineTo(cx + r * 0.45f, y + r * 0.45f)
                lineTo(cx, y + r * 0.96f)
                lineTo(cx - r * 0.45f, y + r * 0.45f)
                lineTo(cx - r * 1.02f, y + r * 0.58f)
                lineTo(cx - r * 1.24f, y - r * 0.25f)
                close()
            }
            drawPath(fortress, brush = Brush.verticalGradient(listOf(Color(0xFF1E293B), Color(0xFF090D16))))
            drawPath(fortress, color = StarGold, style = Stroke(width = 3.6f, join = StrokeJoin.Round))
        }

        BossKind.COSMIC_OVERLORD -> {
            // Supreme Galaxy Destroyer: rotating dark-crimson halo + twin gold-armored scythes
            rotate(degrees = timeSec * 52f, pivot = Offset(cx, y)) {
                drawCircle(
                    color = WarningRed.copy(alpha = 0.55f),
                    radius = r * 1.18f,
                    center = Offset(cx, y),
                    style = Stroke(width = 3.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(22f, 12f), 0f))
                )
            }
            rotate(degrees = -timeSec * 38f, pivot = Offset(cx, y)) {
                drawCircle(
                    color = StarGold.copy(alpha = 0.6f),
                    radius = r * 0.92f,
                    center = Offset(cx, y),
                    style = Stroke(width = 2.6f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f))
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
                brush = Brush.verticalGradient(listOf(Color(0xFF881337), Color(0xFF2E1065), Color(0xFF090D16)))
            )
            drawPath(overlordHull, color = StarGoldBright, style = Stroke(width = 3.8f, join = StrokeJoin.Round))
        }
    }

    // Glowing Reactor Core
    val corePulse = 0.85f + 0.15f * sin(timeSec * if (phase2) 14f else 6f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, auraColor, Color.Transparent),
            center = Offset(cx, y),
            radius = r * 0.48f * corePulse
        ),
        radius = r * 0.48f * corePulse,
        center = Offset(cx, y)
    )

    if (boss.hitFlashSec > 0f) {
        drawCircle(
            color = Color.White.copy(alpha = 0.42f),
            radius = r * 0.95f,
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

    val vertices = asteroid.vertexScales
    val count = vertices.size
    val rockPath = Path()
    for (i in 0 until count) {
        val angle = asteroid.rotationRad + (i.toFloat() / count) * GameWorldState.TWO_PI
        val vr = r * vertices[i]
        val vx = cx + cos(angle) * vr
        val vy = cy + sin(angle) * vr
        if (i == 0) rockPath.moveTo(vx, vy) else rockPath.lineTo(vx, vy)
    }
    rockPath.close()

    val (lightRock, darkRock, rimColor) = when (asteroid.kind) {
        AsteroidKind.SMALL_FAST -> Triple(Color(0xFF78716C), Color(0xFF292524), Color(0xFFA8A29E))
        AsteroidKind.MEDIUM_IRREGULAR -> Triple(Color(0xFF6B5B53), Color(0xFF272220), Color(0xFF9CA3AF))
        AsteroidKind.LARGE_SLOW -> Triple(Color(0xFF64748B), Color(0xFF1E293B), Color(0xFF94A3B8))
        AsteroidKind.MAGMA_CRACKED -> Triple(Color(0xFF451A1A), Color(0xFF180E12), ExplosionOrange)
    }

    drawPath(
        path = rockPath,
        brush = Brush.linearGradient(
            colors = listOf(lightRock, darkRock),
            start = Offset(cx - r, cy - r),
            end = Offset(cx + r, cy + r)
        )
    )
    if (asteroid.hitFlashSec > 0f) {
        drawPath(
            path = rockPath,
            color = NeonCyan.copy(alpha = 0.45f)
        )
    }
    drawPath(
        path = rockPath,
        color = if (asteroid.hitFlashSec > 0f) Color.White else rimColor.copy(alpha = if (asteroid.kind == AsteroidKind.MAGMA_CRACKED) 0.9f else 0.55f),
        style = Stroke(width = 2.2f, join = StrokeJoin.Round)
    )

    for ((ox, oy) in asteroid.craterOffsets) {
        val rotX = ox * cos(asteroid.rotationRad) - oy * sin(asteroid.rotationRad)
        val rotY = ox * sin(asteroid.rotationRad) + oy * cos(asteroid.rotationRad)
        drawCircle(
            color = Color.Black.copy(alpha = 0.34f),
            radius = r * 0.16f,
            center = Offset(cx + rotX * r, cy + rotY * r)
        )
    }

    if (asteroid.kind == AsteroidKind.MAGMA_CRACKED) {
        for (k in 0 until 3) {
            val angle = asteroid.rotationRad + k * 2.1f
            val endX = cx + cos(angle) * r * 0.72f
            val endY = cy + sin(angle) * r * 0.72f
            drawLine(
                color = ExplosionOrange,
                start = Offset(cx, cy),
                end = Offset(endX, endY),
                strokeWidth = 3.2f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = StarGold,
                start = Offset(cx, cy),
                end = Offset(cx + (endX - cx) * 0.6f, cy + (endY - cy) * 0.6f),
                strokeWidth = 1.4f,
                cap = StrokeCap.Round
            )
        }
    }

    if (asteroid.maxHp > 1.2f && asteroid.hp < asteroid.maxHp && asteroid.hp > 0f) {
        val frac = (asteroid.hp / asteroid.maxHp).coerceIn(0f, 1f)
        val barW = (r * 1.55f).coerceAtLeast(28f)
        val barH = 6f
        val barX = cx - barW * 0.5f
        val barY = cy - r - 14f

        drawRoundRect(
            color = DeepNavy.copy(alpha = 0.85f),
            topLeft = Offset(barX - 1f, barY - 1f),
            size = Size(barW + 2f, barH + 2f),
            cornerRadius = CornerRadius(3f)
        )
        drawRoundRect(
            color = if (frac > 0.45f) NeonCyan else ExplosionOrange,
            topLeft = Offset(barX, barY),
            size = Size(barW * frac, barH),
            cornerRadius = CornerRadius(2.5f)
        )
    }
}

fun DrawScope.drawCollectible(item: Collectible) {
    val w = size.width
    val h = size.height
    val cx = item.x * w
    val cy = item.y * h
    val r = item.radiusW * w
    val pulse = 0.92f + 0.12f * sin(item.pulsePhase)

    when (item.kind) {
        CollectibleKind.GOLDEN_STAR -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(StarGold.copy(alpha = 0.45f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = r * 1.9f * pulse
                ),
                radius = r * 1.9f * pulse,
                center = Offset(cx, cy)
            )
            val starPath = buildStarPath(cx, cy, r * pulse, r * 0.44f * pulse, item.rotationRad)
            drawPath(
                path = starPath,
                brush = Brush.radialGradient(
                    colors = listOf(StarGoldBright, StarGold, ExplosionOrange),
                    center = Offset(cx, cy),
                    radius = r * pulse
                )
            )
            drawPath(
                path = starPath,
                color = Color.White.copy(alpha = 0.85f),
                style = Stroke(width = 1.6f, join = StrokeJoin.Round)
            )
        }

        CollectibleKind.BLUE_CRYSTAL -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(NeonCyan.copy(alpha = 0.48f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = r * 2.0f * pulse
                ),
                radius = r * 2.0f * pulse,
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
                drawPath(
                    path = crystal,
                    color = NeonCyan,
                    style = Stroke(width = 2.0f, join = StrokeJoin.Round)
                )
            }
        }

        CollectibleKind.COSMIC_COIN -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(StarGold.copy(alpha = 0.42f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = r * 1.75f * pulse
                ),
                radius = r * 1.75f * pulse,
                center = Offset(cx, cy)
            )
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(StarGoldBright, StarGold, ExplosionOrange),
                    start = Offset(cx - r, cy - r),
                    end = Offset(cx + r, cy + r)
                ),
                radius = r * pulse,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = r * pulse,
                center = Offset(cx, cy),
                style = Stroke(width = 2.0f)
            )
            drawCircle(
                color = DeepNavy.copy(alpha = 0.75f),
                radius = r * 0.56f * pulse,
                center = Offset(cx, cy),
                style = Stroke(width = 1.6f)
            )
            drawContext.canvas.nativeCanvas.apply {
                val paint = Paint().apply {
                    color = android.graphics.Color.parseColor("#070B1E")
                    textAlign = Paint.Align.CENTER
                    textSize = r * 0.95f * pulse
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    isAntiAlias = true
                }
                drawText("C", cx, cy + r * 0.34f * pulse, paint)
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
    val pulse = 0.94f + 0.10f * sin(powerUp.pulsePhase)

    val mainColor = when (powerUp.kind) {
        PowerUpKind.SHIELD -> ShieldCyan
        PowerUpKind.MAGNET -> MagnetMagenta
        PowerUpKind.DOUBLE_SCORE -> StarGold
    }

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(mainColor.copy(alpha = 0.55f), Color.Transparent),
            center = Offset(cx, cy),
            radius = r * 1.9f * pulse
        ),
        radius = r * 1.9f * pulse,
        center = Offset(cx, cy)
    )

    drawCircle(color = DeepNavy.copy(alpha = 0.92f), radius = r * pulse, center = Offset(cx, cy))
    drawCircle(color = mainColor, radius = r * pulse, center = Offset(cx, cy), style = Stroke(width = 3.0f))

    when (powerUp.kind) {
        PowerUpKind.SHIELD -> {
            val shield = Path().apply {
                moveTo(cx, cy - r * 0.52f)
                lineTo(cx + r * 0.44f, cy - r * 0.28f)
                lineTo(cx + r * 0.34f, cy + r * 0.24f)
                lineTo(cx, cy + r * 0.55f)
                lineTo(cx - r * 0.34f, cy + r * 0.24f)
                lineTo(cx - r * 0.44f, cy - r * 0.28f)
                close()
            }
            drawPath(shield, color = NeonCyan.copy(alpha = 0.45f))
            drawPath(shield, color = Color.White, style = Stroke(width = 2.0f, join = StrokeJoin.Round))
        }

        PowerUpKind.MAGNET -> {
            drawArc(
                color = MagnetMagenta,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(cx - r * 0.42f, cy - r * 0.42f),
                size = Size(r * 0.84f, r * 0.84f),
                style = Stroke(width = (r * 0.18f).coerceAtLeast(3f), cap = StrokeCap.Round)
            )
            drawLine(
                color = Color.White,
                start = Offset(cx - r * 0.42f, cy),
                end = Offset(cx - r * 0.42f, cy + r * 0.34f),
                strokeWidth = (r * 0.18f).coerceAtLeast(3f),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White,
                start = Offset(cx + r * 0.42f, cy),
                end = Offset(cx + r * 0.42f, cy + r * 0.34f),
                strokeWidth = (r * 0.18f).coerceAtLeast(3f),
                cap = StrokeCap.Round
            )
        }

        PowerUpKind.DOUBLE_SCORE -> {
            drawContext.canvas.nativeCanvas.apply {
                val paint = Paint().apply {
                    color = android.graphics.Color.parseColor("#FFD147")
                    textAlign = Paint.Align.CENTER
                    textSize = r * 0.92f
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
    val pulse = 0.94f + 0.10f * sin(item.pulsePhase)

    val accent = when (item.weaponType) {
        WeaponType.BASIC_LASER -> NeonCyan
        WeaponType.DOUBLE_LASER -> NeonCyan
        WeaponType.TRIPLE_LASER -> MagnetMagenta
        WeaponType.SPREAD_SHOT -> CrystalBlue
        WeaponType.PLASMA_CANNON -> ElectricBlue
        WeaponType.MISSILE_LAUNCHER -> ExplosionOrange
    }

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(accent.copy(alpha = 0.55f), Color.Transparent),
            center = Offset(cx, cy),
            radius = r * 2.0f * pulse
        ),
        radius = r * 2.0f * pulse,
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
    drawPath(hex, color = CosmicIndigo.copy(alpha = 0.94f))
    drawPath(hex, color = accent, style = Stroke(width = 3.0f, join = StrokeJoin.Round))

    when (item.weaponType) {
        WeaponType.BASIC_LASER -> {
            drawLine(
                color = Color.White,
                start = Offset(cx, cy - r * 0.45f),
                end = Offset(cx, cy + r * 0.45f),
                strokeWidth = (r * 0.18f).coerceAtLeast(3f),
                cap = StrokeCap.Round
            )
        }

        WeaponType.DOUBLE_LASER -> {
            for (ox in listOf(-0.22f, 0.22f)) {
                drawLine(
                    color = Color.White,
                    start = Offset(cx + ox * r, cy - r * 0.44f),
                    end = Offset(cx + ox * r, cy + r * 0.44f),
                    strokeWidth = (r * 0.15f).coerceAtLeast(2.8f),
                    cap = StrokeCap.Round
                )
            }
        }

        WeaponType.TRIPLE_LASER -> {
            for (dx in listOf(-0.32f, 0f, 0.32f)) {
                drawLine(
                    color = Color.White,
                    start = Offset(cx + dx * r * 0.45f, cy + r * 0.40f),
                    end = Offset(cx + dx * r, cy - r * 0.44f),
                    strokeWidth = (r * 0.13f).coerceAtLeast(2.4f),
                    cap = StrokeCap.Round
                )
            }
        }

        WeaponType.SPREAD_SHOT -> {
            for (dx in listOf(-0.42f, -0.18f, 0.18f, 0.42f)) {
                drawLine(
                    color = Color.White,
                    start = Offset(cx, cy + r * 0.38f),
                    end = Offset(cx + dx * r, cy - r * 0.42f),
                    strokeWidth = (r * 0.12f).coerceAtLeast(2.2f),
                    cap = StrokeCap.Round
                )
            }
        }

        WeaponType.PLASMA_CANNON -> {
            drawCircle(
                brush = Brush.radialGradient(listOf(Color.White, NeonCyan, ElectricBlue)),
                radius = r * 0.44f,
                center = Offset(cx, cy)
            )
        }

        WeaponType.MISSILE_LAUNCHER -> {
            val missile = Path().apply {
                moveTo(cx, cy - r * 0.50f)
                lineTo(cx + r * 0.26f, cy + r * 0.35f)
                lineTo(cx, cy + r * 0.18f)
                lineTo(cx - r * 0.26f, cy + r * 0.35f)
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
            ParticleColor.BLUE -> ElectricBlue
            ParticleColor.GOLD -> StarGold
            ParticleColor.ORANGE -> ExplosionOrange
            ParticleColor.RED -> WarningRed
            ParticleColor.ROCK_GREY -> Color(0xFF9CA3AF)
            ParticleColor.MAGENTA -> MagnetMagenta
            ParticleColor.EMERALD -> EmeraldGlow
            ParticleColor.WHITE -> Color.White
        }
        val cx = p.x * w
        val cy = p.y * h
        if (p.isRing) {
            val radius = (1f - progress) * p.radiusW * w
            drawCircle(
                color = color.copy(alpha = progress * 0.8f),
                radius = radius.coerceAtLeast(2f),
                center = Offset(cx, cy),
                style = Stroke(width = (4f * progress).coerceAtLeast(1.2f))
            )
        } else {
            drawCircle(
                color = color.copy(alpha = progress),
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
                    android.graphics.Color.argb((alpha * 255).toInt(), 0, 240, 255)
                } else {
                    android.graphics.Color.argb((alpha * 255).toInt(), 255, 209, 71)
                }
                textAlign = Paint.Align.CENTER
                textSize = (w * 0.044f).coerceAtLeast(26f)
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                isAntiAlias = true
                setShadowLayer(8f, 0f, 0f, android.graphics.Color.BLACK)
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
