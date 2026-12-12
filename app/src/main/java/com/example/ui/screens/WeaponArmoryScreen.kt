package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Upgrade
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CosmicRecords
import com.example.game.GameWorldState
import com.example.game.LaserBolt
import com.example.game.WeaponType
import com.example.game.WeaponUpgradeItem
import com.example.ui.canvas.drawCosmicBackground
import com.example.ui.canvas.drawLaserBolt
import com.example.ui.canvas.drawSpaceship
import com.example.ui.canvas.drawWeaponUpgradeItem
import com.example.ui.components.CoinBalanceBadge
import com.example.ui.components.CosmicTopBar
import com.example.ui.components.NeonArcadeButton
import com.example.ui.theme.CosmicIndigo
import com.example.ui.theme.CrystalBlue
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ExplosionOrange
import com.example.ui.theme.MagnetMagenta
import com.example.ui.theme.NeonBorder
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ShieldCyan
import com.example.ui.theme.SpaceVoidBlack
import com.example.ui.theme.StarGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun WeaponArmoryScreen(
    world: GameWorldState,
    records: CosmicRecords,
    onSelectWeapon: (WeaponType) -> Unit,
    onUnlockOrUpgradeWeapon: (WeaponType) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val equippedLevel = records.weaponLevels[records.equippedWeapon] ?: 1

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCosmicBackground(world)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CosmicTopBar(
                title = stringResource(R.string.armory_title),
                onBack = onBack,
                modifier = Modifier.widthIn(max = 600.dp),
                trailingContent = { CoinBalanceBadge(coins = records.coins) }
            )

            // Live Active Ordnance Calibration Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 18.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(SpaceVoidBlack.copy(alpha = 0.72f))
                    .border(1.dp, NeonBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Canvas(
                    modifier = Modifier
                        .size(width = 76.dp, height = 46.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(DeepNavy)
                ) {
                    drawSpaceship(
                        cx = size.width * 0.24f,
                        cy = size.height * 0.56f,
                        shipScalePx = size.minDimension * 0.28f,
                        bankAngleDeg = 90f,
                        timeSec = world.totalTimeSec,
                        shipId = records.selectedShipId,
                        skin = records.selectedSkin,
                        trail = records.selectedTrail
                    )
                    val travel = ((world.totalTimeSec * 1.4f) % 1f)
                    drawLaserBolt(
                        LaserBolt(
                            id = 99L,
                            x = 0.45f + travel * 0.48f,
                            y = 0.52f,
                            vx = 1f,
                            vy = 0f,
                            damage = records.equippedWeapon.baseDamage,
                            radiusW = 0.055f,
                            weaponType = records.equippedWeapon,
                            weaponLevel = equippedLevel,
                            isHoming = records.equippedWeapon == WeaponType.MISSILE_LAUNCHER,
                            shipId = records.selectedShipId
                        )
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ACTIVE ORDNANCE",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = TextSecondary
                    )
                    Text(
                        text = "${records.equippedWeapon.displayName}  •  LV.$equippedLevel",
                        style = MaterialTheme.typography.titleMedium,
                        color = NeonCyan
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(WeaponType.entries, key = { it.name }) { weapon ->
                    val currentLevel = records.weaponLevels[weapon] ?: 0
                    val isUnlocked = currentLevel >= 1
                    val isEquipped = records.equippedWeapon == weapon && isUnlocked
                    val nextUpgradeCost = if (!isUnlocked) weapon.unlockPrice else weapon.upgradeCostForNextLevel(currentLevel)
                    val canAfford = nextUpgradeCost != null && records.coins >= nextUpgradeCost

                    val accent = when (weapon) {
                        WeaponType.BASIC_LASER -> NeonCyan
                        WeaponType.DOUBLE_LASER -> CrystalBlue
                        WeaponType.TRIPLE_LASER -> MagnetMagenta
                        WeaponType.SPREAD_SHOT -> ShieldCyan
                        WeaponType.PLASMA_CANNON -> ElectricBlue
                        WeaponType.MISSILE_LAUNCHER -> ExplosionOrange
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("weapon_card_${weapon.name}"),
                        shape = RoundedCornerShape(10.dp),
                        color = if (isEquipped) CosmicIndigo.copy(alpha = 0.96f) else DeepNavy.copy(alpha = 0.90f),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isEquipped) NeonCyan.copy(alpha = 0.75f) else NeonBorder
                        )
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Ordnance Schematic Bay
                                Box(
                                    modifier = Modifier
                                        .size(58.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(SpaceVoidBlack.copy(alpha = 0.72f))
                                        .border(1.dp, NeonBorder.copy(alpha = 0.75f), RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        drawWeaponUpgradeItem(
                                            WeaponUpgradeItem(
                                                id = weapon.ordinal.toLong(),
                                                x = 0.5f,
                                                y = 0.56f,
                                                vy = 0f,
                                                radiusW = 0.32f,
                                                weaponType = weapon,
                                                pulsePhase = world.totalTimeSec * 3.0f
                                            )
                                        )
                                        drawLaserBolt(
                                            LaserBolt(
                                                id = 1L,
                                                x = 0.5f,
                                                y = 0.24f,
                                                vx = 0f,
                                                vy = -1.0f,
                                                damage = weapon.baseDamage,
                                                radiusW = 0.08f,
                                                weaponType = weapon,
                                                weaponLevel = currentLevel.coerceAtLeast(1),
                                                isHoming = weapon == WeaponType.MISSILE_LAUNCHER,
                                                shipId = records.selectedShipId
                                            )
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = weapon.displayName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (isEquipped) NeonCyan else TextPrimary
                                        )
                                        // Crisp Segment Level Pips
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            repeat(3) { idx ->
                                                val filled = idx < currentLevel
                                                Box(
                                                    modifier = Modifier
                                                        .size(width = 12.dp, height = 5.dp)
                                                        .clip(RoundedCornerShape(1.5.dp))
                                                        .background(if (filled) StarGold else Color.White.copy(alpha = 0.14f))
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = if (isUnlocked) "LV.$currentLevel" else "LOCKED",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = if (isUnlocked) StarGold else TextSecondary
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = weapon.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))

                                    val shownLevel = currentLevel.coerceAtLeast(1)
                                    val dmgPct = (weapon.baseDamage * weapon.damageMultiplierForLevel(shownLevel) * 100).roundToInt()
                                    val speedPct = ((1f / (weapon.cooldownFactor * weapon.fireRateMultiplierForLevel(shownLevel))) * 100).roundToInt()
                                    Text(
                                        text = "DMG $dmgPct%   •   FIRE RATE $speedPct%",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = accent
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = NeonBorder.copy(alpha = 0.5f))
                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (isUnlocked) {
                                    NeonArcadeButton(
                                        text = if (isEquipped) stringResource(R.string.hangar_equipped) else stringResource(R.string.hangar_select),
                                        onClick = { onSelectWeapon(weapon) },
                                        modifier = Modifier.weight(1f),
                                        testTag = "equip_weapon_${weapon.name}",
                                        icon = if (isEquipped) Icons.Default.CheckCircle else Icons.Default.Bolt,
                                        isPrimary = !isEquipped,
                                        enabled = !isEquipped
                                    )
                                }

                                when {
                                    !isUnlocked -> {
                                        NeonArcadeButton(
                                            text = "${stringResource(R.string.hangar_unlock)} (${weapon.unlockPrice} C)",
                                            onClick = { onUnlockOrUpgradeWeapon(weapon) },
                                            modifier = Modifier.weight(1f),
                                            testTag = "upgrade_weapon_${weapon.name}",
                                            icon = Icons.Default.LockOpen,
                                            isPrimary = canAfford,
                                            enabled = canAfford
                                        )
                                    }

                                    nextUpgradeCost != null -> {
                                        NeonArcadeButton(
                                            text = "${stringResource(R.string.armory_upgrade)} LV.${currentLevel + 1} ($nextUpgradeCost C)",
                                            onClick = { onUnlockOrUpgradeWeapon(weapon) },
                                            modifier = Modifier.weight(1.3f),
                                            testTag = "upgrade_weapon_${weapon.name}",
                                            icon = Icons.Default.Upgrade,
                                            isPrimary = canAfford,
                                            enabled = canAfford
                                        )
                                    }

                                    else -> {
                                        NeonArcadeButton(
                                            text = stringResource(R.string.armory_max_level),
                                            onClick = {},
                                            modifier = Modifier.weight(1f),
                                            testTag = "upgrade_weapon_${weapon.name}",
                                            icon = Icons.Default.CheckCircle,
                                            isPrimary = false,
                                            enabled = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}
