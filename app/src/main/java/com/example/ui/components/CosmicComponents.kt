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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
import com.example.ui.theme.CosmicPurple
import com.example.ui.theme.CrystalBlue
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ExplosionOrange
import com.example.ui.theme.MagnetMagenta
import com.example.ui.theme.NebulaSurface
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ShieldCyan
import com.example.ui.theme.StarGold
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
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
        label = "buttonScale"
    )

    val shape = RoundedCornerShape(16.dp)
    val alphaFactor = if (enabled) 1f else 0.45f
    val borderBrush = if (isPrimary) {
        Brush.horizontalGradient(listOf(NeonCyan.copy(alpha = alphaFactor), ElectricBlue.copy(alpha = alphaFactor), CosmicPurple.copy(alpha = alphaFactor)))
    } else {
        Brush.horizontalGradient(listOf(ElectricBlue.copy(alpha = 0.85f * alphaFactor), NeonCyan.copy(alpha = 0.65f * alphaFactor)))
    }
    val fillBrush = if (isPrimary) {
        Brush.horizontalGradient(
            listOf(
                ElectricBlue.copy(alpha = 0.42f * alphaFactor),
                CosmicIndigo.copy(alpha = 0.92f * alphaFactor),
                CosmicPurple.copy(alpha = 0.45f * alphaFactor)
            )
        )
    } else {
        Brush.horizontalGradient(
            listOf(
                NebulaSurface.copy(alpha = 0.88f * alphaFactor),
                DeepNavy.copy(alpha = 0.92f * alphaFactor)
            )
        )
    }

    Box(
        modifier = modifier
            .scale(scale)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
            .shadow(
                elevation = if (isPrimary && enabled) 14.dp else 4.dp,
                shape = shape,
                ambientColor = NeonCyan,
                spotColor = ElectricBlue
            )
            .clip(shape)
            .background(fillBrush)
            .border(BorderStroke(if (isPrimary) 2.dp else 1.5.dp, borderBrush), shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = NeonCyan),
                onClick = onClick
            )
            .minimumInteractiveComponentSize()
            .padding(horizontal = 20.dp, vertical = 13.dp),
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
                    tint = if (isPrimary) NeonCyan.copy(alpha = alphaFactor) else TextPrimary.copy(alpha = alphaFactor),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = if (isPrimary) 16.sp else 14.sp,
                    letterSpacing = 2.sp
                ),
                color = TextPrimary.copy(alpha = alphaFactor)
            )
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
            .size(18.dp)
            .semantics { contentDescription = desc }
    ) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.5f, h * 0.08f)
            lineTo(w * 0.92f, h * 0.84f)
            lineTo(w * 0.5f, h * 0.68f)
            lineTo(w * 0.08f, h * 0.84f)
            close()
        }
        drawPath(
            path = path,
            color = if (active) NeonCyan else Color(0xFF334155).copy(alpha = 0.45f)
        )
        if (active) {
            drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = w * 0.10f,
                center = Offset(w * 0.5f, h * 0.45f)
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
        WeaponType.DOUBLE_LASER -> NeonCyan
        WeaponType.TRIPLE_LASER -> MagnetMagenta
        WeaponType.SPREAD_SHOT -> CrystalBlue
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
        shape = RoundedCornerShape(10.dp),
        color = DeepNavy.copy(alpha = 0.84f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.75f))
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
                    .width(84.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.12f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(3.dp)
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
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("boss_health_bar"),
        shape = RoundedCornerShape(14.dp),
        color = DeepNavy.copy(alpha = 0.88f),
        border = BorderStroke(1.5.dp, barColor.copy(alpha = 0.85f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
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
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = boss.kind.displayName,
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                            color = TextPrimary
                        )
                        Text(
                            text = "SECTOR $campaignLevel • PHASE ${if (boss.phase >= 2) "II (OVERDRIVE)" else "I"}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = if (boss.phase >= 2) WarningRed else TextSecondary
                        )
                    }
                }
                Text(
                    text = "${boss.hpPercent}%",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = barColor
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(9.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color.White.copy(alpha = 0.12f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(boss.hpFraction)
                        .height(9.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(barColor, StarGold)
                            )
                        )
                )
            }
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
                shape = RoundedCornerShape(16.dp),
                color = NebulaSurface.copy(alpha = 0.96f),
                border = BorderStroke(1.5.dp, StarGold)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.MonetizationOn,
                        contentDescription = null,
                        tint = StarGold,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.labelLarge,
                        color = StarGold,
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
        shape = RoundedCornerShape(20.dp),
        color = DeepNavy.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, StarGold.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.MonetizationOn,
                contentDescription = stringResource(R.string.hud_coins_label),
                tint = StarGold,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = coins.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = StarGold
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
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .size(48.dp)
                .testTag("back_button")
                .clip(RoundedCornerShape(12.dp))
                .background(NebulaSurface.copy(alpha = 0.75f))
                .border(1.dp, ElectricBlue.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.back_button_desc),
                tint = NeonCyan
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
        comboMultiplier >= 5 -> MagnetMagenta
        comboMultiplier >= 3 -> StarGold
        comboMultiplier >= 2 -> NeonCyan
        else -> ElectricBlue
    }
    val targetScale = if (comboMultiplier >= 2) 1.05f else 0.96f
    val animScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 450f),
        label = "comboScale"
    )
    val timerFraction = (comboTimerSec / com.example.game.ComboSystem.COMBO_WINDOW_SEC).coerceIn(0f, 1f)

    Column(
        modifier = modifier.scale(animScale),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (announcementText != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = DeepNavy.copy(alpha = 0.92f),
                border = BorderStroke(1.5.dp, tierColor),
                modifier = Modifier.padding(bottom = 4.dp)
            ) {
                Text(
                    text = announcementText,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = tierColor,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }

        if (comboCount > 0) {
            Surface(
                modifier = Modifier.testTag("hud_combo_badge"),
                shape = RoundedCornerShape(12.dp),
                color = DeepNavy.copy(alpha = 0.82f),
                border = BorderStroke(1.2.dp, tierColor.copy(alpha = 0.85f))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${comboMultiplier}X COMBO",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = tierColor
                        )
                        Text(
                            text = "$comboCount HITS",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .width(104.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(timerFraction)
                                .height(3.dp)
                                .background(tierColor)
                        )
                    }
                }
            }
        }
    }
}

