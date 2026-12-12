package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.BossEntity
import com.example.game.PowerUpKind
import com.example.game.WeaponType
import com.example.ui.theme.CosmicIndigo
import com.example.ui.theme.CrystalBlue
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ExplosionOrange
import com.example.ui.theme.MagnetMagenta
import com.example.ui.theme.NebulaSurface
import com.example.ui.theme.NeonBorder
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ShieldCyan
import com.example.ui.theme.SpaceVoidBlack
import com.example.ui.theme.StarGold
import com.example.ui.theme.StarGoldBright
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningRed
import java.util.Locale

@Composable
fun NeonArcadeButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "",
    icon: ImageVector? = null,
    isPrimary: Boolean = false,
    enabled: Boolean = true,
    subtitle: String? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.975f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 560f),
        label = "buttonScale"
    )

    val shape = RoundedCornerShape(10.dp)
    val alphaFactor = if (enabled) 1f else 0.48f

    val backgroundBrush = when {
        !enabled -> Brush.verticalGradient(
            listOf(Color(0xFF101622), Color(0xFF0C111B))
        )
        isPrimary -> Brush.verticalGradient(
            listOf(Color(0xFFF3AA40), Color(0xFFD67E1E))
        )
        else -> Brush.verticalGradient(
            listOf(CosmicIndigo.copy(alpha = 0.96f), DeepNavy.copy(alpha = 0.98f))
        )
    }

    val borderColor = when {
        !enabled -> NeonBorder.copy(alpha = 0.45f)
        isPrimary -> StarGoldBright.copy(alpha = 0.75f)
        else -> NeonBorder
    }

    val contentColor = when {
        !enabled -> TextSecondary.copy(alpha = 0.65f)
        isPrimary -> SpaceVoidBlack
        else -> TextPrimary
    }

    val iconTint = when {
        !enabled -> TextSecondary.copy(alpha = 0.55f)
        isPrimary -> SpaceVoidBlack
        else -> NeonCyan.copy(alpha = 0.92f)
    }

    Box(
        modifier = modifier
            .scale(scale)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
            .clip(shape)
            .background(backgroundBrush)
            .border(BorderStroke(1.dp, borderColor), shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(
                    color = if (isPrimary) Color.White else NeonCyan
                ),
                onClick = onClick
            )
            .minimumInteractiveComponentSize()
            .padding(horizontal = 18.dp, vertical = if (subtitle != null) 13.dp else 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(if (isPrimary) 22.dp else 18.dp)
                )
                Spacer(modifier = Modifier.width(9.dp))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = if (isPrimary) 15.sp else 13.sp,
                        letterSpacing = if (isPrimary) 1.4.sp else 0.9.sp,
                        fontWeight = if (isPrimary) FontWeight.ExtraBold else FontWeight.SemiBold
                    ),
                    color = contentColor.copy(alpha = if (enabled) 1f else alphaFactor)
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp
                        ),
                        color = if (isPrimary) SpaceVoidBlack.copy(alpha = 0.78f) else TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun HudLifeShipIcon(
    active: Boolean,
    modifier: Modifier = Modifier
) {
    val desc = stringResource(R.string.hud_life_desc)
    Canvas(
        modifier = modifier
            .size(16.dp)
            .semantics { contentDescription = desc }
    ) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.5f, h * 0.08f)
            lineTo(w * 0.90f, h * 0.84f)
            lineTo(w * 0.5f, h * 0.66f)
            lineTo(w * 0.10f, h * 0.84f)
            close()
        }
        drawPath(
            path = path,
            color = if (active) NeonCyan else Color(0xFF3A4961).copy(alpha = 0.42f)
        )
        if (active) {
            drawCircle(
                color = StarGoldBright.copy(alpha = 0.9f),
                radius = w * 0.09f,
                center = Offset(w * 0.5f, h * 0.44f)
            )
        }
    }
}

@Composable
fun PowerUpTimerPill(
    kind: PowerUpKind,
    remainingSec: Float,
    modifier: Modifier = Modifier
) {
    val accent = when (kind) {
        PowerUpKind.SHIELD -> ShieldCyan
        PowerUpKind.MAGNET -> MagnetMagenta
        PowerUpKind.DOUBLE_SCORE -> StarGold
    }
    TimerPillInternal(
        label = kind.label,
        remainingSec = remainingSec,
        maxDurationSec = kind.durationSec,
        accent = accent,
        modifier = modifier
    )
}

@Composable
fun WeaponTimerPill(
    weaponType: WeaponType,
    level: Int,
    remainingSec: Float,
    modifier: Modifier = Modifier
) {
    val accent = when (weaponType) {
        WeaponType.BASIC_LASER -> NeonCyan
        WeaponType.DOUBLE_LASER -> CrystalBlue
        WeaponType.TRIPLE_LASER -> MagnetMagenta
        WeaponType.SPREAD_SHOT -> ShieldCyan
        WeaponType.PLASMA_CANNON -> ElectricBlue
        WeaponType.MISSILE_LAUNCHER -> ExplosionOrange
    }
    TimerPillInternal(
        label = "${weaponType.displayName} LV.$level",
        remainingSec = remainingSec,
        maxDurationSec = 10f,
        accent = accent,
        modifier = modifier
    )
}

@Composable
private fun TimerPillInternal(
    label: String,
    remainingSec: Float,
    maxDurationSec: Float,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val fraction = (remainingSec / maxDurationSec).coerceIn(0f, 1f)
    val formatted = String.format(Locale.US, "%.1fs", remainingSec)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = DeepNavy.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.42f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = accent
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = formatted,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = TextPrimary
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Box(
                modifier = Modifier
                    .width(78.dp)
                    .height(2.5.dp)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(Color.White.copy(alpha = 0.12f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(2.5.dp)
                        .background(accent)
                )
            }
        }
    }
}

@Composable
fun BossHealthBarOverlay(
    boss: BossEntity,
    campaignLevel: Int,
    modifier: Modifier = Modifier
) {
    val barColor = if (boss.phase >= 2) WarningRed else ExplosionOrange
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("boss_health_bar")
            .clip(RoundedCornerShape(8.dp))
            .background(SpaceVoidBlack.copy(alpha = 0.72f))
            .border(1.dp, barColor.copy(alpha = 0.48f), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = barColor,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = boss.kind.displayName,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "SEC $campaignLevel • ${if (boss.phase >= 2) "OVERDRIVE" else "PHASE I"}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = if (boss.phase >= 2) WarningRed else TextSecondary
                )
            }
            Text(
                text = "${boss.hpPercent}%",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = barColor
            )
        }
        Spacer(modifier = Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color.White.copy(alpha = 0.12f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(boss.hpFraction)
                    .height(6.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(barColor, StarGold)
                        )
                    )
            )
        }
    }
}

@Composable
fun RewardCelebrationBanner(
    message: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn() + slideInVertically { -it },
        exit = fadeOut() + slideOutVertically { -it },
        modifier = modifier
    ) {
        if (message != null) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CosmicIndigo.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, StarGold.copy(alpha = 0.75f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.MonetizationOn,
                        contentDescription = null,
                        tint = StarGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.labelLarge,
                        color = StarGoldBright,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.close_button_desc),
                            tint = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CoinBalanceBadge(
    coins: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = DeepNavy.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, StarGold.copy(alpha = 0.42f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.MonetizationOn,
                contentDescription = stringResource(R.string.hud_coins_label),
                tint = StarGold,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = coins.toString(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = StarGoldBright
            )
        }
    }
}

@Composable
fun CosmicTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailingContent: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .size(48.dp)
                .testTag("back_button")
                .clip(RoundedCornerShape(10.dp))
                .background(CosmicIndigo.copy(alpha = 0.86f))
                .border(1.dp, NeonBorder, RoundedCornerShape(10.dp))
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.back_button_desc),
                tint = TextPrimary
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
        if (trailingContent != null) {
            trailingContent()
        }
    }
}

@Composable
fun ComboMultiplierBadge(
    comboCount: Int,
    comboMultiplier: Int,
    comboTimerSec: Float,
    announcementText: String?,
    modifier: Modifier = Modifier
) {
    val tierColor = when {
        comboMultiplier >= 10 -> WarningRed
        comboMultiplier >= 5 -> ExplosionOrange
        comboMultiplier >= 3 -> StarGold
        comboMultiplier >= 2 -> NeonCyan
        else -> TextSecondary
    }
    val targetScale = if (comboMultiplier >= 2) 1.04f else 0.98f
    val animScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 460f),
        label = "comboScale"
    )
    val timerFraction = (comboTimerSec / com.example.game.ComboSystem.COMBO_WINDOW_SEC).coerceIn(0f, 1f)

    Column(
        modifier = modifier.scale(animScale),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (announcementText != null) {
            Text(
                text = announcementText,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    shadow = Shadow(SpaceVoidBlack, offset = Offset(0f, 2f), blurRadius = 8f)
                ),
                color = tierColor,
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }

        if (comboCount > 0) {
            Column(
                modifier = Modifier
                    .testTag("hud_combo_badge")
                    .clip(RoundedCornerShape(6.dp))
                    .background(SpaceVoidBlack.copy(alpha = 0.52f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${comboMultiplier}X COMBO",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = tierColor
                    )
                    Text(
                        text = "$comboCount HITS",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = TextSecondary
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .width(96.dp)
                        .height(2.5.dp)
                        .clip(RoundedCornerShape(1.5.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(timerFraction)
                            .height(2.5.dp)
                            .background(tierColor)
                    )
                }
            }
        }
    }
}
