package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CosmicRecords
import com.example.game.EngineTrail
import com.example.game.GameWorldState
import com.example.game.ShipCatalog
import com.example.game.ShipId
import com.example.game.ShipSkin
import com.example.game.SpaceshipSpec
import com.example.ui.canvas.drawCosmicBackground
import com.example.ui.canvas.drawSpaceship
import com.example.ui.components.CoinBalanceBadge
import com.example.ui.components.CosmicTopBar
import com.example.ui.components.NeonArcadeButton
import com.example.ui.theme.CosmicIndigo
import com.example.ui.theme.CosmicPurple
import com.example.ui.theme.CrystalBlue
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ExplosionOrange
import com.example.ui.theme.MagnetMagenta
import com.example.ui.theme.NebulaSurface
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.StarGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.sin

private enum class HangarTab { SHIPS, SKINS, TRAILS }

@Composable
fun SpaceshipHangarScreen(
    world: GameWorldState,
    records: CosmicRecords,
    onSelectShip: (ShipId) -> Unit,
    onUnlockShip: (SpaceshipSpec) -> Unit,
    onSelectSkin: (ShipSkin) -> Unit,
    onUnlockSkin: (ShipSkin) -> Unit,
    onSelectTrail: (EngineTrail) -> Unit,
    onUnlockTrail: (EngineTrail) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var activeTab by remember { mutableStateOf(HangarTab.SHIPS) }
    var previewShipId by remember(records.selectedShipId) { mutableStateOf(records.selectedShipId) }
    var previewSkin by remember(records.selectedSkin) { mutableStateOf(records.selectedSkin) }
    var previewTrail by remember(records.selectedTrail) { mutableStateOf(records.selectedTrail) }

    val previewShip = ShipCatalog.byId(previewShipId)

    val infiniteTransition = rememberInfiniteTransition(label = "hangarPreview")
    val hoverPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "hangarHover"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCosmicBackground(world)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CosmicTopBar(
                title = stringResource(R.string.hangar_title),
                onBack = onBack,
                modifier = Modifier.widthIn(max = 600.dp),
                trailingContent = { CoinBalanceBadge(coins = records.coins) }
            )

            // Segmented Tabs: SHIPS / SKINS / TRAILS
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 18.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HangarTabChip(
                    label = "SHIPS",
                    selected = activeTab == HangarTab.SHIPS,
                    testTag = "hangar_tab_ships",
                    onClick = { activeTab = HangarTab.SHIPS },
                    modifier = Modifier.weight(1f)
                )
                HangarTabChip(
                    label = "SKINS",
                    selected = activeTab == HangarTab.SKINS,
                    testTag = "hangar_tab_skins",
                    onClick = { activeTab = HangarTab.SKINS },
                    modifier = Modifier.weight(1f)
                )
                HangarTabChip(
                    label = "TRAILS",
                    selected = activeTab == HangarTab.TRAILS,
                    testTag = "hangar_tab_trails",
                    onClick = { activeTab = HangarTab.TRAILS },
                    modifier = Modifier.weight(1f)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Live Holographic Stage Previewing Ship + Skin + Engine Trail
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.radialGradient(
                                colors = listOf(CosmicIndigo.copy(alpha = 0.72f), DeepNavy.copy(alpha = 0.85f))
                            )
                        )
                        .border(
                            1.dp,
                            Brush.linearGradient(listOf(NeonCyan.copy(alpha = 0.55f), CosmicPurple.copy(alpha = 0.55f))),
                            RoundedCornerShape(22.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.48f
                        val ringR = size.minDimension * 0.36f
                        drawCircle(
                            color = NeonCyan.copy(alpha = 0.16f),
                            radius = ringR,
                            center = Offset(cx, cy),
                            style = Stroke(width = 2.2f)
                        )
                        drawCircle(
                            color = CosmicPurple.copy(alpha = 0.22f),
                            radius = ringR * 1.18f,
                            center = Offset(cx, cy),
                            style = Stroke(width = 1.4f)
                        )

                        val shipScale = (size.minDimension * 0.26f).coerceIn(38f, 64f)
                        val hoverY = sin(hoverPhase) * 9f
                        val bank = sin(hoverPhase * 0.5f) * 10f
                        drawSpaceship(
                            cx = cx,
                            cy = cy + hoverY,
                            shipScalePx = shipScale,
                            bankAngleDeg = bank,
                            timeSec = world.totalTimeSec,
                            shipId = previewShip.id,
                            skin = previewSkin,
                            trail = previewTrail
                        )
                    }

                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = DeepNavy.copy(alpha = 0.82f),
                        border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "${previewShip.name} • ${previewSkin.displayName.uppercase()}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = NeonCyan,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    val badgePrice = when (activeTab) {
                        HangarTab.SHIPS -> if (previewShip.id !in records.unlockedShipIds) previewShip.priceCoins else 0
                        HangarTab.SKINS -> if (previewSkin !in records.unlockedSkins) previewSkin.priceCoins else 0
                        HangarTab.TRAILS -> if (previewTrail !in records.unlockedTrails) previewTrail.priceCoins else 0
                    }
                    if (badgePrice > 0) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = DeepNavy.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, StarGold.copy(alpha = 0.7f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = StarGold,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "$badgePrice C",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = StarGold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                when (activeTab) {
                    HangarTab.SHIPS -> {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp)
                        ) {
                            items(ShipCatalog.ships, key = { it.id.name }) { ship ->
                                val cardSelected = ship.id == previewShipId
                                val cardUnlocked = ship.id in records.unlockedShipIds
                                val cardEquipped = ship.id == records.selectedShipId

                                Surface(
                                    modifier = Modifier
                                        .width(108.dp)
                                        .testTag("ship_card_${ship.id.name}")
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { previewShipId = ship.id },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (cardSelected) CosmicIndigo.copy(alpha = 0.92f) else DeepNavy.copy(alpha = 0.85f),
                                    border = BorderStroke(
                                        width = if (cardSelected) 2.dp else 1.dp,
                                        color = when {
                                            cardSelected -> NeonCyan
                                            cardEquipped -> StarGold.copy(alpha = 0.8f)
                                            else -> ElectricBlue.copy(alpha = 0.35f)
                                        }
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Canvas(modifier = Modifier.size(48.dp)) {
                                            drawSpaceship(
                                                cx = size.width * 0.5f,
                                                cy = size.height * 0.52f,
                                                shipScalePx = size.minDimension * 0.36f,
                                                bankAngleDeg = 0f,
                                                timeSec = world.totalTimeSec,
                                                shipId = ship.id,
                                                skin = previewSkin,
                                                trail = previewTrail
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = ship.name,
                                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                                            color = if (cardSelected) NeonCyan else TextPrimary
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = when {
                                                cardEquipped -> "EQUIPPED"
                                                cardUnlocked -> "OWNED"
                                                else -> "${ship.priceCoins} C"
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = when {
                                                cardEquipped -> NeonCyan
                                                cardUnlocked -> TextSecondary
                                                else -> StarGold
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = DeepNavy.copy(alpha = 0.90f),
                            border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.45f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = previewShip.name,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "${previewShip.maxLives} LIVES",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = NeonCyan
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = previewShip.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )

                                Spacer(modifier = Modifier.height(12.dp))
                                StatBar(label = stringResource(R.string.hangar_speed), fraction = previewShip.speedRating, color = NeonCyan)
                                Spacer(modifier = Modifier.height(8.dp))
                                StatBar(label = stringResource(R.string.hangar_health), fraction = previewShip.healthRating, color = CrystalBlue)
                                Spacer(modifier = Modifier.height(8.dp))
                                StatBar(label = stringResource(R.string.hangar_fire_rate), fraction = previewShip.fireRateRating, color = MagnetMagenta)
                                Spacer(modifier = Modifier.height(8.dp))
                                StatBar(label = stringResource(R.string.hangar_damage), fraction = previewShip.damageRating, color = ExplosionOrange)

                                Spacer(modifier = Modifier.height(12.dp))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = CosmicIndigo.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, CosmicPurple.copy(alpha = 0.55f))
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                        Text(
                                            text = "${stringResource(R.string.hangar_special)}: ${previewShip.specialTitle.uppercase()}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StarGold
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = previewShip.specialDescription,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HangarTab.SKINS -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            ShipSkin.entries.forEach { skin ->
                                val unlocked = skin in records.unlockedSkins
                                val equipped = skin == records.selectedSkin
                                val selected = skin == previewSkin
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("skin_card_${skin.name}")
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { previewSkin = skin },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (selected) CosmicIndigo.copy(alpha = 0.90f) else DeepNavy.copy(alpha = 0.85f),
                                    border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) NeonCyan else Color(skin.accentHex).copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(Brush.linearGradient(listOf(Color(skin.primaryHex), Color(skin.accentHex))))
                                                .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(text = skin.displayName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                            Text(
                                                text = when {
                                                    equipped -> "EQUIPPED"
                                                    unlocked -> "OWNED"
                                                    else -> "${skin.priceCoins} COINS"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (equipped) NeonCyan else if (unlocked) TextSecondary else StarGold
                                            )
                                        }
                                        Icon(imageVector = Icons.Default.Palette, contentDescription = null, tint = Color(skin.accentHex))
                                    }
                                }
                            }
                        }
                    }

                    HangarTab.TRAILS -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            EngineTrail.entries.forEach { trail ->
                                val unlocked = trail in records.unlockedTrails
                                val equipped = trail == records.selectedTrail
                                val selected = trail == previewTrail
                                val trailColor = when (trail) {
                                    EngineTrail.PLASMA_CYAN -> NeonCyan
                                    EngineTrail.VIOLET_NEBULA -> MagnetMagenta
                                    EngineTrail.SOLAR_FLARE -> StarGold
                                    EngineTrail.EMERALD_ION -> Color(0xFF10B981)
                                    EngineTrail.HYPER_PRISM -> CrystalBlue
                                }
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("trail_card_${trail.name}")
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { previewTrail = trail },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (selected) CosmicIndigo.copy(alpha = 0.90f) else DeepNavy.copy(alpha = 0.85f),
                                    border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) NeonCyan else trailColor.copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(trailColor.copy(alpha = 0.25f))
                                                .border(2.dp, trailColor, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(imageVector = Icons.Default.Whatshot, contentDescription = null, tint = trailColor, modifier = Modifier.size(18.dp))
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(text = trail.displayName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                            Text(
                                                text = when {
                                                    equipped -> "EQUIPPED"
                                                    unlocked -> "OWNED"
                                                    else -> "${trail.priceCoins} COINS"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (equipped) NeonCyan else if (unlocked) TextSecondary else StarGold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }

            // Context-aware Bottom Action Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .padding(horizontal = 20.dp)
            ) {
                when (activeTab) {
                    HangarTab.SHIPS -> {
                        val isUnlocked = previewShip.id in records.unlockedShipIds
                        val isEquipped = previewShip.id == records.selectedShipId
                        val canAfford = records.coins >= previewShip.priceCoins
                        when {
                            isEquipped -> NeonArcadeButton(
                                text = stringResource(R.string.hangar_equipped),
                                onClick = {},
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "ship_action_button",
                                icon = Icons.Default.CheckCircle,
                                isPrimary = false,
                                enabled = false
                            )
                            isUnlocked -> NeonArcadeButton(
                                text = stringResource(R.string.hangar_select),
                                onClick = { onSelectShip(previewShip.id) },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "ship_action_button",
                                icon = Icons.Default.RocketLaunch,
                                isPrimary = true
                            )
                            else -> NeonArcadeButton(
                                text = "${stringResource(R.string.hangar_unlock)} (${previewShip.priceCoins} C)",
                                onClick = { onUnlockShip(previewShip) },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "ship_action_button",
                                icon = Icons.Default.LockOpen,
                                isPrimary = canAfford,
                                enabled = canAfford
                            )
                        }
                    }

                    HangarTab.SKINS -> {
                        val isUnlocked = previewSkin in records.unlockedSkins
                        val isEquipped = previewSkin == records.selectedSkin
                        val canAfford = records.coins >= previewSkin.priceCoins
                        when {
                            isEquipped -> NeonArcadeButton(
                                text = stringResource(R.string.hangar_equipped),
                                onClick = {},
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "skin_action_button",
                                icon = Icons.Default.CheckCircle,
                                enabled = false
                            )
                            isUnlocked -> NeonArcadeButton(
                                text = stringResource(R.string.hangar_select),
                                onClick = { onSelectSkin(previewSkin) },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "skin_action_button",
                                icon = Icons.Default.Palette,
                                isPrimary = true
                            )
                            else -> NeonArcadeButton(
                                text = "${stringResource(R.string.hangar_unlock)} (${previewSkin.priceCoins} C)",
                                onClick = { onUnlockSkin(previewSkin) },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "skin_action_button",
                                icon = Icons.Default.LockOpen,
                                isPrimary = canAfford,
                                enabled = canAfford
                            )
                        }
                    }

                    HangarTab.TRAILS -> {
                        val isUnlocked = previewTrail in records.unlockedTrails
                        val isEquipped = previewTrail == records.selectedTrail
                        val canAfford = records.coins >= previewTrail.priceCoins
                        when {
                            isEquipped -> NeonArcadeButton(
                                text = stringResource(R.string.hangar_equipped),
                                onClick = {},
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "trail_action_button",
                                icon = Icons.Default.CheckCircle,
                                enabled = false
                            )
                            isUnlocked -> NeonArcadeButton(
                                text = stringResource(R.string.hangar_select),
                                onClick = { onSelectTrail(previewTrail) },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "trail_action_button",
                                icon = Icons.Default.Whatshot,
                                isPrimary = true
                            )
                            else -> NeonArcadeButton(
                                text = "${stringResource(R.string.hangar_unlock)} (${previewTrail.priceCoins} C)",
                                onClick = { onUnlockTrail(previewTrail) },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "trail_action_button",
                                icon = Icons.Default.LockOpen,
                                isPrimary = canAfford,
                                enabled = canAfford
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HangarTabChip(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) CosmicIndigo else DeepNavy.copy(alpha = 0.78f),
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) NeonCyan else ElectricBlue.copy(alpha = 0.35f))
    ) {
        Box(
            modifier = Modifier.padding(vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                color = if (selected) NeonCyan else TextSecondary
            )
        }
    }
}

@Composable
private fun StatBar(
    label: String,
    fraction: Float,
    color: Color
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = TextSecondary
            )
            Text(
                text = "${(fraction * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = color
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(NebulaSurface)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(
                        Brush.horizontalGradient(listOf(color.copy(alpha = 0.7f), color))
                    )
            )
        }
    }
}
