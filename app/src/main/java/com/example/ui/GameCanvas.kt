package com.example.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.engine.clamp
import com.example.model.CompanionInstance
import com.example.systems.CompanionsSystem
import com.example.systems.LOGICAL_H
import com.example.systems.LOGICAL_W
import com.example.ui.components.ButtonTone
import com.example.ui.components.CyberButton
import com.example.ui.components.weaponIconRes
import com.example.ui.theme.AcidLime
import com.example.ui.theme.AshSlate
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.BorderBright
import com.example.ui.theme.BrightViolet
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.DeepSpace
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.ObsidianPanel
import com.example.ui.theme.SignalRed
import com.example.ui.theme.SoftRed
import com.example.ui.theme.SpectralViolet
import com.example.ui.theme.TelemetryGreen
import com.example.ui.theme.VoidBlack
import com.example.viewmodel.GameViewModel
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun ArcadeArenaScreen(vm: GameViewModel) {
    val renderTick by vm.renderTick.collectAsStateWithLifecycle()
    val uiVer by vm.uiVersion.collectAsStateWithLifecycle()
    var telemetryExpanded by remember { mutableStateOf(false) }
    var topHudHeightPx by remember { mutableFloatStateOf(0f) }
    var bottomBarHeightPx by remember { mutableFloatStateOf(0f) }

    BackHandler {
        vm.returnToMainMenu()
    }

    val s = remember(uiVer) { vm.state }
    val run = s.run
    val isActiveRun = run != null && run.active

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
    ) {
        ArcadeCanvas(
            vm = vm,
            renderTick = renderTick,
            topReservePx = topHudHeightPx,
            bottomReservePx = if (isActiveRun) bottomBarHeightPx else 0f,
            modifier = Modifier.fillMaxSize()
        )

        // Top HUD + Vital Strip + Active Boss Bar + Collapsible Telemetry
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { topHudHeightPx = it.height.toFloat() }
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                HudBadges(vm = vm, uiVersion = uiVer, modifier = Modifier.weight(1f))
                TelemetryPanel(
                    vm = vm,
                    uiVersion = uiVer,
                    expanded = telemetryExpanded,
                    onToggle = { telemetryExpanded = !telemetryExpanded }
                )
            }

            if (isActiveRun && run != null) {
                VitalBarsStrip(vm = vm, uiVersion = uiVer)
                val activeBoss = run.boss
                if (activeBoss != null && activeBoss.active && !activeBoss.dead) {
                    BossHealthBanner(
                        name = activeBoss.eliteName.ifBlank { "BOSS" },
                        hp = activeBoss.hp,
                        maxHp = activeBoss.maxHp,
                        phase = activeBoss.phase
                    )
                }
            }
        }

        // Bottom Controls: Quick Tactical Bar during active runs, Menu + Meta Hub when idle between runs
        if (isActiveRun && run != null) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .onSizeChanged { bottomBarHeightPx = it.height.toFloat() }
                        .navigationBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // 5-slot Quick Weapon Swap Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ObsidianPanel.copy(alpha = 0.86f), RoundedCornerShape(6.dp))
                            .border(1.dp, AshSlate, RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        s.hero.weapons.forEachIndexed { idx, w ->
                            val isActive = idx == s.hero.activeWeapon
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        if (isActive) Color(0xFF1A2810) else VoidBlack.copy(alpha = 0.72f)
                                    )
                                    .border(
                                        width = if (isActive) 1.5.dp else 1.dp,
                                        color = if (isActive) AcidLime else AshSlate,
                                        shape = RoundedCornerShape(4.dp)
                                    )
                                    .alpha(if (w.unlocked) 1f else 0.35f)
                                    .clickable(enabled = w.unlocked) { vm.selectWeapon(idx) }
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                                    .testTag("quick_weapon_$idx"),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(
                                    painter = painterResource(id = weaponIconRes(w.arch)),
                                    contentDescription = "Equip ${w.name}",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(26.dp)
                                )
                                Text(
                                    text = "L${w.level}",
                                    color = if (isActive) AcidLime else BoneWhite,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(start = 3.dp)
                                )
                            }
                        }
                    }

                    // Quick Action Triggers + Menu/Drawer Navigation
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CyberButton(
                            text = "◂",
                            tone = ButtonTone.DEFAULT,
                            modifier = Modifier.testTag("game_menu_button")
                        ) { vm.returnToMainMenu() }

                        val pulseReady = s.companions.rebootCd <= 0.0
                        CyberButton(
                            text = if (pulseReady) "⚡ PULSE" else "⚡ ${ceil(s.companions.rebootCd).toInt()}s",
                            tone = if (pulseReady) ButtonTone.GOLD else ButtonTone.DEFAULT,
                            enabled = pulseReady,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_pulse_button")
                        ) { vm.rebootPulse() }

                        val entropyReady = run.entropy >= 50.0
                        CyberButton(
                            text = if (entropyReady) "◈ NOVA" else "◈ ${run.entropy.roundToInt()}/50",
                            tone = if (entropyReady) ButtonTone.GREEN else ButtonTone.DEFAULT,
                            enabled = entropyReady,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_entropy_button")
                        ) { vm.weaponizeEntropy() }

                        val adReady = !run.adBuffActive
                        CyberButton(
                            text = if (adReady) "▶ ×3" else "×3 ${ceil(run.adBuffTimer).toInt()}s",
                            tone = ButtonTone.GOLD,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_ad_button")
                        ) { vm.triggerRewardedAd() }

                        CyberButton(
                            text = "■ END",
                            tone = ButtonTone.RED,
                            modifier = Modifier.testTag("end_run_button")
                        ) { vm.endRun() }
                    }
                }
        } else {
            CyberButton(
                text = "◂ ${stringResource(R.string.menu_back_btn)}",
                tone = ButtonTone.DEFAULT,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .navigationBarsPadding()
                    .padding(10.dp)
                    .testTag("game_menu_button")
            ) { vm.returnToMainMenu() }

            CyberButton(
                text = "◈ ${stringResource(R.string.menu_meta_progression)}",
                tone = ButtonTone.GOLD,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(10.dp)
                    .testTag("game_meta_button")
            ) { vm.menuOpenMetaProgression() }
        }
    }
}

@Composable
private fun VitalBarsStrip(vm: GameViewModel, uiVersion: Long) {
    val s = remember(uiVersion) { vm.state }
    val run = s.run ?: return
    val hpFrac = clamp(run.hp / run.stats.maxHp.coerceAtLeast(1.0), 0.0, 1.0).toFloat()
    val heatFrac = clamp(s.hero.heat / 150.0, 0.0, 1.0).toFloat()
    val entropyFrac = clamp(run.entropy / 100.0, 0.0, 1.0).toFloat()

    val heatColor = when {
        s.hero.heat >= 150.0 -> SignalRed
        s.hero.heat >= 100.0 -> BrightViolet
        else -> AcidLime
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ObsidianPanel.copy(alpha = 0.84f), RoundedCornerShape(4.dp))
            .border(1.dp, AshSlate, RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val maxHpInt = run.stats.maxHp.roundToInt().coerceAtLeast(1)
        val hpInt = ceil(run.hp).toInt().coerceIn(0, maxHpInt)
        HudMeterBar(
            label = "HP $hpInt/$maxHpInt",
            fraction = hpFrac,
            fillColor = if (hpFrac < 0.3f) SignalRed else AcidLime,
            modifier = Modifier.weight(1.35f)
        )
        HudMeterBar(
            label = "HEAT ${s.hero.heat.roundToInt()}",
            fraction = heatFrac,
            fillColor = heatColor,
            modifier = Modifier.weight(1f)
        )
        HudMeterBar(
            label = "ENT ${run.entropy.roundToInt()}%",
            fraction = entropyFrac,
            fillColor = if (run.entropy >= 50.0) BrightViolet else SpectralViolet,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun HudMeterBar(
    label: String,
    fraction: Float,
    fillColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            color = BoneWhite,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(VoidBlack)
                .border(1.dp, AshSlate, RoundedCornerShape(3.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .background(fillColor)
            )
        }
    }
}

@Composable
private fun BossHealthBanner(
    name: String,
    hp: Double,
    maxHp: Double,
    phase: Int
) {
    val frac = clamp(hp / maxHp.coerceAtLeast(1.0), 0.0, 1.0).toFloat()
    val barColor = if (phase >= 2) SignalRed else BrightViolet
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xD91A0A14), RoundedCornerShape(4.dp))
            .border(1.dp, barColor, RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "⚠ $name${if (phase >= 2) " · PHASE 2" else ""}",
                color = BoneWhite,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
            val maxHpInt = maxHp.roundToInt().coerceAtLeast(1)
            val hpInt = ceil(hp).toInt().coerceIn(0, maxHpInt)
            Text(
                text = "$hpInt / $maxHpInt",
                color = barColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(VoidBlack)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(frac)
                    .background(barColor)
            )
        }
    }
}

private fun computePlayfieldOriginY(
    canvasH: Float,
    arenaH: Float,
    topReservePx: Float,
    bottomReservePx: Float
): Float {
    if (bottomReservePx <= 0f) {
        return ((canvasH - arenaH) / 2f).coerceAtLeast(0f)
    }
    val freeH = canvasH - topReservePx - bottomReservePx
    return if (freeH > arenaH) {
        (canvasH - bottomReservePx - arenaH).coerceAtLeast(topReservePx)
    } else {
        ((canvasH - arenaH) / 2f).coerceAtLeast(0f)
    }
}

@Composable
private fun ArcadeCanvas(
    vm: GameViewModel,
    renderTick: Long,
    topReservePx: Float,
    bottomReservePx: Float,
    modifier: Modifier = Modifier
) {
    val textPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.MONOSPACE
        }
    }
    val telegraphDash = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f) }
    val heroSheet = ImageBitmap.imageResource(R.drawable.sprite_hero_sheet)
    val gunnerSheet = ImageBitmap.imageResource(R.drawable.sprite_drone_gunner)
    val bulwarkSheet = ImageBitmap.imageResource(R.drawable.sprite_drone_bulwark)
    val medicSheet = ImageBitmap.imageResource(R.drawable.sprite_drone_medic)
    val scoutSheet = ImageBitmap.imageResource(R.drawable.sprite_drone_scout)
    val healFxSheet = ImageBitmap.imageResource(R.drawable.sprite_fx_heal)
    val gunnerProjSheet = ImageBitmap.imageResource(R.drawable.sprite_proj_gunner)
    val scoutProjSheet = ImageBitmap.imageResource(R.drawable.sprite_proj_scout)
    val latestTopReserve by rememberUpdatedState(topReservePx)
    val latestBottomReserve by rememberUpdatedState(bottomReservePx)

    Canvas(
        modifier = modifier
            .testTag("game_canvas")
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val w = size.width.toDouble()
                    val h = size.height.toDouble()
                    val s = min(w / LOGICAL_W, h / LOGICAL_H).coerceAtLeast(0.01)
                    val ox = (w - LOGICAL_W * s) / 2.0
                    val oy = computePlayfieldOriginY(
                        h.toFloat(),
                        (LOGICAL_H * s).toFloat(),
                        latestTopReserve,
                        latestBottomReserve
                    ).toDouble()
                    vm.onCanvasDown((offset.x - ox) / s, (offset.y - oy) / s)
                    vm.onCanvasUp()
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        val w = size.width.toDouble()
                        val h = size.height.toDouble()
                        val s = min(w / LOGICAL_W, h / LOGICAL_H).coerceAtLeast(0.01)
                        val ox = (w - LOGICAL_W * s) / 2.0
                        val oy = computePlayfieldOriginY(
                            h.toFloat(),
                            (LOGICAL_H * s).toFloat(),
                            latestTopReserve,
                            latestBottomReserve
                        ).toDouble()
                        vm.onCanvasDown((offset.x - ox) / s, (offset.y - oy) / s)
                    },
                    onDrag = { change, _ ->
                        val w = size.width.toDouble()
                        val h = size.height.toDouble()
                        val s = min(w / LOGICAL_W, h / LOGICAL_H).coerceAtLeast(0.01)
                        val ox = (w - LOGICAL_W * s) / 2.0
                        val oy = computePlayfieldOriginY(
                            h.toFloat(),
                            (LOGICAL_H * s).toFloat(),
                            latestTopReserve,
                            latestBottomReserve
                        ).toDouble()
                        vm.onCanvasMove((change.position.x - ox) / s, (change.position.y - oy) / s)
                    },
                    onDragEnd = { vm.onCanvasUp() },
                    onDragCancel = { vm.onCanvasUp() }
                )
            }
    ) {
        @Suppress("UNUSED_VARIABLE")
        val frame = renderTick

        val cw = size.width
        val ch = size.height
        val s = min(cw / LOGICAL_W.toFloat(), ch / LOGICAL_H.toFloat())
        val oxBase = (cw - LOGICAL_W.toFloat() * s) / 2f
        val oyBase = computePlayfieldOriginY(ch, LOGICAL_H.toFloat() * s, topReservePx, bottomReservePx)

        val pools = vm.pools
        val shakeMag = (pools.screenShake * 18.0).toFloat() * s
        val ox = oxBase + if (shakeMag > 0.2f) (Random.nextFloat() - 0.5f) * shakeMag else 0f
        val oy = oyBase + if (shakeMag > 0.2f) (Random.nextFloat() - 0.5f) * shakeMag else 0f

        fun lx(v: Double) = ox + v.toFloat() * s
        fun ly(v: Double) = oy + v.toFloat() * s
        fun ls(v: Double) = v.toFloat() * s

        // Full-viewport Bio-Void gradient (eliminates the empty black top gap on portrait phones)
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFF0A0618),
                    0.42f to DeepSpace,
                    0.82f to Color(0xFF06040D),
                    1.0f to VoidBlack
                ),
                startY = 0f,
                endY = ch
            ),
            topLeft = Offset.Zero,
            size = Size(cw, ch)
        )

        // Subtle atmospheric horizon glow behind the upper corridor (quiet so bullets pop)
        val horizonY = (oyBase * 0.6f).coerceAtLeast(ch * 0.14f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x289D4EDD), Color(0x0F00E5FF), Color.Transparent),
                center = Offset(cw * 0.5f, horizonY),
                radius = maxOf(cw, ch) * 0.55f
            ),
            radius = maxOf(cw, ch) * 0.55f,
            center = Offset(cw * 0.5f, horizonY)
        )

        val state = vm.state
        val run = state.run
        val dist = if (run != null && run.active) run.distance else (System.currentTimeMillis() / 20.0)
        val scroll = dist % 80.0

        // Quiet two-layer parallax drifting void motes spanning the entire screen
        val slowScroll = (dist * 0.22).toFloat()
        val fastScroll = (dist * 0.52).toFloat()
        for (i in 0 until 26) {
            val isFast = i % 3 == 0
            val px = ((i * 197 + 43) % 1000) / 1000f * cw
            val seedY = ((i * 353 + 119) % 1000) / 1000f
            val py = ((seedY * ch) + (if (isFast) fastScroll else slowScroll) * s) % ch
            val depthAlpha = (0.10f + 0.18f * (py / ch.coerceAtLeast(1f))) * (if (isFast) 1.0f else 0.65f)
            val moteColor = when (i % 5) {
                0 -> NeonCyan
                1 -> AcidLime
                else -> BrightViolet
            }
            drawCircle(
                color = moteColor.copy(alpha = depthAlpha),
                radius = (if (isFast) 1.7f else 1.1f) * s.coerceAtLeast(0.6f),
                center = Offset(px, py)
            )
        }

        // Seamless vertical lane rails from top of viewport to bottom
        var gx = 120.0
        while (gx < LOGICAL_W) {
            val rx = lx(gx)
            drawLine(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0x05B8FF3B),
                        ((oyBase / ch.coerceAtLeast(1f)).coerceIn(0.05f, 0.85f)) to Color(0x1AB8FF3B),
                        1.0f to Color(0x12B8FF3B)
                    ),
                    startY = 0f,
                    endY = ch
                ),
                start = Offset(rx, 0f),
                end = Offset(rx, ch),
                strokeWidth = 1f
            )
            gx += 120.0
        }

        // Seamless scrolling horizontal corridor lines aligned with playfield coordinates
        val stepPx = (80.0f * s).coerceAtLeast(16f)
        val firstGy = oy - ceil((oy / stepPx).toDouble()).toFloat() * stepPx + (scroll.toFloat() * s) - stepPx
        var gyPx = firstGy
        while (gyPx < ch + stepPx) {
            if (gyPx >= -2f) {
                // Keep arena lines crisp and soften distant lines above the arena entry
                val distFade = if (gyPx < oyBase) {
                    (0.32f + 0.68f * (gyPx / oyBase.coerceAtLeast(1f)).coerceIn(0f, 1f))
                } else {
                    1f
                }
                drawLine(
                    color = Color(0x289D4EDD).copy(alpha = 0.16f * distFade),
                    start = Offset(0f, gyPx),
                    end = Offset(cw, gyPx),
                    strokeWidth = 1f
                )
            }
            gyPx += stepPx
        }

        // Subtle horizon entry line showing where the active combat arena begins on tall screens
        if (oyBase > 28f * s) {
            drawLine(
                color = BrightViolet.copy(alpha = 0.22f),
                start = Offset(lx(0.0), ly(0.0)),
                end = Offset(lx(LOGICAL_W), ly(0.0)),
                strokeWidth = 1.2f * s,
                pathEffect = telegraphDash
            )
        }

        val nc = drawContext.canvas.nativeCanvas

        if (run == null || !run.active) {
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.isFakeBoldText = true
            textPaint.textSize = 28f * s
            textPaint.color = 0xFFF1F5F9.toInt()
            nc.drawText("ADS GAME: OVERWORLDLY COMPLICATED", lx(LOGICAL_W / 2.0), ly(240.0), textPaint)

            textPaint.isFakeBoldText = false
            textPaint.textSize = 16f * s
            textPaint.color = 0xFFC77DFF.toInt()
            nc.drawText("TAP ANYWHERE TO START THE RUN", lx(LOGICAL_W / 2.0), ly(290.0), textPaint)

            textPaint.textSize = 12f * s
            textPaint.color = 0xFFA2A2B8.toInt()
            nc.drawText("Drag to steer · Auto-fire is on · Quick-swap weapons below", lx(LOGICAL_W / 2.0), ly(330.0), textPaint)
            nc.drawText("Visit META PROGRESSION between runs for builds & upgrades", lx(LOGICAL_W / 2.0), ly(350.0), textPaint)

            textPaint.color = 0xFFB8FF3B.toInt()
            nc.drawText(
                "Level ${state.hero.level} · ${state.progression.prestige.essence} Essence · ${state.meta.totalRuns} runs",
                lx(LOGICAL_W / 2.0),
                ly(382.0),
                textPaint
            )

            // Animated idle hero preview on the corridor before starting
            val idleCol = ((System.currentTimeMillis() / 110L) % 6L).toInt()
            val srcX0 = (idleCol * heroSheet.width) / 6
            val srcX1 = ((idleCol + 1) * heroSheet.width) / 6
            val srcY1 = heroSheet.height / 3
            val heroSize = ls(276.0).roundToInt().coerceAtLeast(1)
            val heroCx = lx(LOGICAL_W / 2.0)
            val heroCy = ly(500.0)
            drawOval(
                color = Color.Black.copy(alpha = 0.45f),
                topLeft = Offset(heroCx - ls(66.0), heroCy + ls(78.0)),
                size = Size(ls(132.0), ls(36.0))
            )
            drawImage(
                image = heroSheet,
                srcOffset = IntOffset(srcX0, 0),
                srcSize = IntSize((srcX1 - srcX0).coerceAtLeast(1), srcY1.coerceAtLeast(1)),
                dstOffset = IntOffset((heroCx - heroSize / 2f).roundToInt(), (heroCy - heroSize / 2f).roundToInt()),
                dstSize = IntSize(heroSize, heroSize),
                filterQuality = FilterQuality.Medium
            )
            return@Canvas
        }

        // Full-viewport weather tint so atmosphere extends cleanly past the top edge
        when (run.weather) {
            "acid" -> drawRect(Color(0x0D50B43C), Offset.Zero, Size(cw, ch))
            "emp" -> drawRect(Color(0x0D5078FF), Offset.Zero, Size(cw, ch))
            "blackout" -> drawRect(Color(0x0AFF3C3C), Offset.Zero, Size(cw, ch))
        }

        // Gates
        for (g in pools.gates.items) {
            if (!g.active) continue
            val gColor = Color(g.colorHex)
            val fillColor = if (g.decrypted) gColor.copy(alpha = 0.35f) else Color(0x40FFCC66)
            val topLeft = Offset(lx(g.x - g.w / 2.0), ly(g.y - g.h / 2.0))
            val gSize = Size(ls(g.w), ls(g.h))
            drawRect(fillColor, topLeft, gSize)
            drawRect(gColor, topLeft, gSize, style = Stroke(width = 2f * s))

            textPaint.textAlign = Paint.Align.CENTER
            textPaint.isFakeBoldText = true
            textPaint.textSize = 22f * s
            textPaint.color = 0xFFFFFFFF.toInt()
            val sym = when {
                g.doubleCross -> "☠"
                g.kind == "add" -> "+"
                g.kind == "mul" -> "×"
                g.kind == "sub" -> "−"
                g.decrypted -> "?"
                else -> "🔒"
            }
            nc.drawText(sym, lx(g.x), ly(g.y + 8.0), textPaint)
            if (g.kind in listOf("add", "mul", "sub")) {
                nc.drawText(g.value.toString(), lx(g.x), ly(g.y - 14.0), textPaint)
            }
        }

        // Enemy attack wind-up telegraphs (drawn behind enemies so lines look clean)
        for (e in pools.enemies.items) {
            if (!e.active || e.dead) continue
            val telegraphWindow = if (e.isBoss) 0.45 else 0.38
            if (e.fireCd in 0.0..telegraphWindow && e.y in 40.0..500.0 && e.freeze <= 0.0 && e.stun <= 0.0) {
                val charge = (1.0 - e.fireCd / telegraphWindow).coerceIn(0.0, 1.0).toFloat()
                drawLine(
                    color = SignalRed.copy(alpha = 0.25f + 0.45f * charge),
                    start = Offset(lx(e.x), ly(e.y)),
                    end = Offset(lx(run.heroX), ly(520.0)),
                    strokeWidth = (1.2f + charge * 1.4f) * s,
                    pathEffect = telegraphDash
                )
                drawCircle(
                    color = SignalRed.copy(alpha = 0.4f + 0.5f * charge),
                    radius = ls((e.w * 0.55) + (1.0 - charge) * 14.0),
                    center = Offset(lx(e.x), ly(e.y)),
                    style = Stroke(width = 2.0f * s)
                )
            }
        }

        // Enemies with distinct silhouettes + hit flash + HP bars
        for (e in pools.enemies.items) {
            if (!e.active) continue
            val eColor = Color(e.colorHex)
            val fillColor = eColor.copy(alpha = 0.88f)
            val cx = lx(e.x)
            val cy = ly(e.y)
            val halfW = ls(e.w / 2.0)
            val halfH = ls(e.h / 2.0)

            when (e.type) {
                "swarm" -> {
                    val path = Path().apply {
                        moveTo(cx, cy - halfH)
                        lineTo(cx + halfW, cy)
                        lineTo(cx, cy + halfH)
                        lineTo(cx - halfW, cy)
                        close()
                    }
                    drawPath(path, fillColor)
                    if (e.hitFlash > 0.0) {
                        val fa = clamp(e.hitFlash / 0.14, 0.0, 1.0).toFloat() * 0.8f
                        drawPath(path, BoneWhite.copy(alpha = fa))
                    }
                }
                "assassin" -> {
                    val path = Path().apply {
                        moveTo(cx - halfW, cy - halfH)
                        lineTo(cx + halfW, cy - halfH)
                        lineTo(cx, cy + halfH * 1.15f)
                        close()
                    }
                    drawPath(path, fillColor)
                    if (e.hitFlash > 0.0) {
                        val fa = clamp(e.hitFlash / 0.14, 0.0, 1.0).toFloat() * 0.8f
                        drawPath(path, BoneWhite.copy(alpha = fa))
                    }
                }
                "caster" -> {
                    drawCircle(fillColor, radius = halfW, center = Offset(cx, cy))
                    drawCircle(BrightViolet, radius = halfW * 0.45f, center = Offset(cx, cy), style = Stroke(width = 2f * s))
                    if (e.hitFlash > 0.0) {
                        val fa = clamp(e.hitFlash / 0.14, 0.0, 1.0).toFloat() * 0.8f
                        drawCircle(BoneWhite.copy(alpha = fa), radius = halfW, center = Offset(cx, cy))
                    }
                }
                else -> {
                    val topLeft = Offset(cx - halfW, cy - halfH)
                    val eSize = Size(halfW * 2f, halfH * 2f)
                    drawRect(fillColor, topLeft, eSize)
                    drawRect(BoneWhite.copy(alpha = 0.28f), topLeft, eSize, style = Stroke(width = 1.2f * s))
                    if (e.hitFlash > 0.0) {
                        val fa = clamp(e.hitFlash / 0.14, 0.0, 1.0).toFloat() * 0.8f
                        drawRect(BoneWhite.copy(alpha = fa), topLeft, eSize)
                    }
                }
            }

            if (e.barrier > 0.0) {
                drawCircle(
                    color = ElectricCyan,
                    radius = ls(e.w / 2.0 + 6.0),
                    center = Offset(cx, cy),
                    style = Stroke(width = 2f * s)
                )
            }
            if (!e.isBoss && e.hp < e.maxHp && e.maxHp > 0.0) {
                val ratio = clamp(e.hp / e.maxHp, 0.0, 1.0)
                val barW = e.w.coerceAtLeast(24.0)
                drawRect(
                    color = Color(0xAA09090B),
                    topLeft = Offset(lx(e.x - barW / 2.0), ly(e.y - e.h / 2.0 - 7.0)),
                    size = Size(ls(barW), ls(3.5))
                )
                drawRect(
                    color = AcidLime,
                    topLeft = Offset(lx(e.x - barW / 2.0), ly(e.y - e.h / 2.0 - 7.0)),
                    size = Size(ls(barW * ratio), ls(3.5))
                )
            }
            if (e.isBoss) {
                drawRect(
                    color = Color(0xFFFF00FF),
                    topLeft = Offset(lx(e.x - e.w / 2.0 - 4.0), ly(e.y - e.h / 2.0 - 4.0)),
                    size = Size(ls(e.w + 8.0), ls(e.h + 8.0)),
                    style = Stroke(width = 3f * s)
                )
                textPaint.textAlign = Paint.Align.CENTER
                textPaint.isFakeBoldText = true
                textPaint.textSize = 10f * s
                textPaint.color = 0xFFFFFFFF.toInt()
                nc.drawText(e.eliteName, cx, ly(e.y - e.h / 2.0 - 10.0), textPaint)
            } else if (e.eliteName.isNotEmpty()) {
                textPaint.textAlign = Paint.Align.CENTER
                textPaint.isFakeBoldText = false
                textPaint.textSize = 9f * s
                textPaint.color = 0xFFFFFFFF.toInt()
                nc.drawText(e.eliteName, cx, ly(e.y - e.h / 2.0 - 11.0), textPaint)
            }

            if (e.burn > 0.0) drawRect(Color(0xFFFF6666), Offset(lx(e.x - 6.0), ly(e.y - e.h / 2.0 - 12.0)), Size(ls(4.0), ls(4.0)))
            if (e.freeze > 0.0) drawRect(Color(0xFF66FFFF), Offset(lx(e.x - 2.0), ly(e.y - e.h / 2.0 - 12.0)), Size(ls(4.0), ls(4.0)))
            if (e.stun > 0.0) drawRect(Color(0xFFFFFF66), Offset(lx(e.x + 2.0), ly(e.y - e.h / 2.0 - 12.0)), Size(ls(4.0), ls(4.0)))
        }

        // Shockwave rings
        for (sw in pools.shockwaves.items) {
            if (!sw.active) continue
            val alpha = clamp(sw.life / sw.maxLife.coerceAtLeast(0.01), 0.0, 1.0).toFloat()
            drawCircle(
                color = Color(sw.colorHex).copy(alpha = alpha * 0.85f),
                radius = ls(sw.radius),
                center = Offset(lx(sw.x), ly(sw.y)),
                style = Stroke(width = sw.lineWidth.toFloat() * s * alpha.coerceAtLeast(0.3f))
            )
        }

        // Projectiles
        val projCellW = (gunnerProjSheet.width / 6).coerceAtLeast(1)
        val projCellH = (gunnerProjSheet.height / 2).coerceAtLeast(1)
        val scoutProjCellW = (scoutProjSheet.width / 6).coerceAtLeast(1)
        val scoutProjCellH = (scoutProjSheet.height / 2).coerceAtLeast(1)
        for (p in pools.projectiles.items) {
            if (!p.active) continue
            if (p.spriteKind == "gunner" || p.spriteKind == "scout") {
                val isScout = p.spriteKind == "scout"
                val sheet = if (isScout) scoutProjSheet else gunnerProjSheet
                val cwCell = if (isScout) scoutProjCellW else projCellW
                val chCell = if (isScout) scoutProjCellH else projCellH
                val px = lx(p.x)
                val py = ly(p.y)
                val drawSz = ls(if (isScout) 52.0 else 46.0).roundToInt().coerceAtLeast(1)
                val angleDeg = ((atan2(p.vy, p.vx) + PI / 2.0) * (180.0 / PI)).toFloat()
                withTransform({
                    rotate(degrees = angleDeg, pivot = Offset(px, py))
                }) {
                    drawImage(
                        image = sheet,
                        srcOffset = IntOffset(2 * cwCell, 0),
                        srcSize = IntSize(cwCell, chCell),
                        dstOffset = IntOffset((px - drawSz / 2f).roundToInt(), (py - drawSz / 2f).roundToInt()),
                        dstSize = IntSize(drawSz, drawSz),
                        filterQuality = FilterQuality.Medium
                    )
                }
            } else {
                val pc = Color(p.colorHex)
                drawCircle(pc, radius = ls(p.radius), center = Offset(lx(p.x), ly(p.y)))
                drawLine(
                    color = pc.copy(alpha = 0.5f),
                    start = Offset(lx(p.x), ly(p.y)),
                    end = Offset(lx(p.x - p.vx * 0.025), ly(p.y - p.vy * 0.025)),
                    strokeWidth = 2.0f * s
                )
            }
        }

        // Sprite impact bursts (6-frame violet or yellow-cyan voxel explosion on row 1; heal domes drawn over hero/drone layer below)
        for (b in pools.bursts.items) {
            if (!b.active || b.kind == "heal_hero" || b.kind == "heal_drone" || b.kind == "heal") continue
            val isScoutBurst = b.kind == "scout_hit"
            val sheet = if (isScoutBurst) scoutProjSheet else gunnerProjSheet
            val cwCell = if (isScoutBurst) scoutProjCellW else projCellW
            val chCell = if (isScoutBurst) scoutProjCellH else projCellH
            val progress = clamp(1.0 - b.life / b.maxLife.coerceAtLeast(0.01), 0.0, 0.999)
            val col = (progress * 6.0).toInt().coerceIn(0, 5)
            val bx = lx(b.x)
            val by = ly(b.y)
            val bSize = ls(b.size).roundToInt().coerceAtLeast(1)
            drawImage(
                image = sheet,
                srcOffset = IntOffset(col * cwCell, chCell),
                srcSize = IntSize(cwCell, chCell),
                dstOffset = IntOffset((bx - bSize / 2f).roundToInt(), (by - bSize / 2f).roundToInt()),
                dstSize = IntSize(bSize, bSize),
                filterQuality = FilterQuality.Medium
            )
        }

        // Active companions depth-sorted around hero so Orbit actually wraps behind & in front
        val isOrbit = state.companions.formation == "orbit"
        val orbitCenterY = CompanionsSystem.ORBIT_CENTER_Y
        val orbitRx = CompanionsSystem.ORBIT_RADIUS_X
        val orbitRy = CompanionsSystem.ORBIT_RADIUS_Y
        val heroLogicalCy = CompanionsSystem.HERO_DRAW_CENTER_Y
        val heroCx = lx(run.heroX)
        val heroCy = ly(heroLogicalCy)

        val positionedCompanions = state.companions.active
            .mapIndexedNotNull { idx, uidStr ->
                val c = state.companions.roster.find { it.uid == uidStr } ?: return@mapIndexedNotNull null
                if (!c.hasPos) return@mapIndexedNotNull null
                idx to c
            }
            .sortedBy { it.second.y }

        val backCompanions = positionedCompanions.filter { it.second.y < orbitCenterY }
        val frontCompanions = positionedCompanions.filter { it.second.y >= orbitCenterY }

        fun drawCompanion(compIdx: Int, comp: CompanionInstance) {
            val depth = if (isOrbit) {
                clamp((comp.y - (orbitCenterY - orbitRy)) / (orbitRy * 2.0), 0.0, 1.0)
            } else {
                0.75
            }
            val scaleFactor = if (isOrbit) (0.78 + depth * 0.26) else 1.0
            val spriteAlpha = if (isOrbit) (0.82 + depth * 0.18).toFloat() else 1f

            val isDown = !comp.alive || comp.hp <= 0.0
            val hpRatio = if (comp.maxHp > 0.0) clamp(comp.hp / comp.maxHp, 0.0, 1.0) else 0.0
            val effectiveAlpha = if (isDown) spriteAlpha * 0.28f else spriteAlpha
            val labelText = if (isDown) "${comp.name} DOWN ${ceil(comp.respawnCd).toInt()}s" else comp.name
            val labelColor = if (isDown) {
                (((spriteAlpha * 255).roundToInt().coerceIn(0, 255)) shl 24) or 0x00FF6666
            } else {
                (((spriteAlpha * 255).roundToInt().coerceIn(0, 255)) shl 24) or 0x00FFFFFF
            }
            val barColor = when {
                hpRatio > 0.5 -> AcidLime
                hpRatio > 0.25 -> BrightViolet
                else -> SignalRed
            }

            val spriteSheet = when (comp.id) {
                "gunner" -> gunnerSheet
                "bulwark" -> bulwarkSheet
                "medic" -> medicSheet
                "scout" -> scoutSheet
                else -> null
            }
            if (spriteSheet != null) {
                val bobAmp = if (isDown) 0.0 else if (isOrbit) 3.0 else 5.0
                val bob = sin(run.t * 4.5 + compIdx * 1.7) * bobAmp
                val frame = when {
                    isDown -> 0
                    comp.id == "bulwark" -> when {
                        comp.hitFlash > 0.0 -> 4 + (((run.t * 14.0).toInt()) % 2)
                        comp.shieldTimer > 2.30 -> 2 // activating barrier
                        comp.shieldTimer > 0.25 -> 3 // activated barrier dome
                        comp.shieldTimer > 0.0 -> 2  // barrier powering down
                        else -> ((run.t * 7.0).toInt() + compIdx) % 2
                    }
                    comp.id == "medic" -> when {
                        comp.hitFlash > 0.0 -> 4 + (((run.t * 14.0).toInt()) % 2)
                        comp.fireFlash > 0.85 -> 2 // activating heal halo
                        comp.fireFlash > 0.22 -> 3 // full heal aura pulse
                        comp.fireFlash > 0.0 -> 2  // heal aura fading
                        else -> ((run.t * 7.0).toInt() + compIdx) % 2
                    }
                    comp.id == "scout" -> when {
                        comp.hitFlash > 0.0 -> 4 + (((run.t * 14.0).toInt()) % 2)
                        comp.fireFlash > 0.24 -> 2 // lock-on sensor arc flare
                        comp.fireFlash > 0.0 -> 3  // active radar crosshair ping
                        else -> ((run.t * 7.0).toInt() + compIdx) % 2
                    }
                    else -> when {
                        comp.hitFlash > 0.0 -> 4 + (((run.t * 14.0).toInt()) % 2)
                        comp.fireFlash > 0.0 -> if (comp.fireFlash > 0.09) 3 else 2
                        else -> ((run.t * 7.0).toInt() + compIdx) % 2
                    }
                }.coerceIn(0, 5)
                val baseDroneSize = when (comp.id) {
                    "bulwark" -> 148.0
                    "medic" -> 144.0
                    "scout" -> 142.0
                    else -> 138.0
                }
                val fx0 = (frame * spriteSheet.width) / 6
                val fx1 = ((frame + 1) * spriteSheet.width) / 6
                val droneSize = ls(baseDroneSize * scaleFactor).roundToInt().coerceAtLeast(1)
                val dCx = lx(comp.x)
                val dCy = ly(comp.y + bob)
                drawOval(
                    color = Color.Black.copy(alpha = 0.34f * effectiveAlpha),
                    topLeft = Offset(dCx - ls(34.0 * scaleFactor), ly(comp.y + 44.0 * scaleFactor)),
                    size = Size(ls(68.0 * scaleFactor), ls(18.0 * scaleFactor))
                )
                drawImage(
                    image = spriteSheet,
                    srcOffset = IntOffset(fx0, 0),
                    srcSize = IntSize((fx1 - fx0).coerceAtLeast(1), spriteSheet.height.coerceAtLeast(1)),
                    dstOffset = IntOffset((dCx - droneSize / 2f).roundToInt(), (dCy - droneSize / 2f).roundToInt()),
                    dstSize = IntSize(droneSize, droneSize),
                    alpha = effectiveAlpha,
                    filterQuality = FilterQuality.Medium
                )
                val labelY = comp.y + bob - (baseDroneSize * 0.39) * scaleFactor
                textPaint.textAlign = Paint.Align.CENTER
                textPaint.isFakeBoldText = true
                textPaint.textSize = (9.0 * scaleFactor).toFloat() * s
                textPaint.color = labelColor
                nc.drawText(labelText, dCx, ly(labelY), textPaint)
                if (!isDown) {
                    val barW = 48.0 * scaleFactor
                    val barH = 4.5 * scaleFactor
                    val barTop = ly(labelY + 4.0 * scaleFactor)
                    drawRect(
                        color = Color.Black.copy(alpha = 0.7f * spriteAlpha),
                        topLeft = Offset(dCx - ls(barW / 2.0), barTop),
                        size = Size(ls(barW), ls(barH))
                    )
                    drawRect(
                        color = barColor.copy(alpha = spriteAlpha),
                        topLeft = Offset(dCx - ls(barW / 2.0), barTop),
                        size = Size(ls(barW * hpRatio), ls(barH))
                    )
                }
            } else {
                drawCircle(
                    color = Color(comp.colorHex).copy(alpha = effectiveAlpha),
                    radius = ls(10.0 * scaleFactor),
                    center = Offset(lx(comp.x), ly(comp.y))
                )
                val labelY = comp.y - 16.0 * scaleFactor
                textPaint.textAlign = Paint.Align.CENTER
                textPaint.isFakeBoldText = false
                textPaint.textSize = (8.0 * scaleFactor).toFloat() * s
                textPaint.color = labelColor
                nc.drawText(labelText, lx(comp.x), ly(labelY), textPaint)
                if (!isDown) {
                    val barW = 30.0 * scaleFactor
                    val barH = 3.5 * scaleFactor
                    val barTop = ly(labelY + 3.0 * scaleFactor)
                    drawRect(
                        color = Color.Black.copy(alpha = 0.7f * spriteAlpha),
                        topLeft = Offset(lx(comp.x) - ls(barW / 2.0), barTop),
                        size = Size(ls(barW), ls(barH))
                    )
                    drawRect(
                        color = barColor.copy(alpha = spriteAlpha),
                        topLeft = Offset(lx(comp.x) - ls(barW / 2.0), barTop),
                        size = Size(ls(barW * hpRatio), ls(barH))
                    )
                }
            }
        }

        // Back half of orbit ring (behind hero)
        if (isOrbit && positionedCompanions.isNotEmpty()) {
            drawArc(
                color = ElectricCyan.copy(alpha = 0.22f),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(lx(run.heroX - orbitRx), ly(orbitCenterY - orbitRy)),
                size = Size(ls(orbitRx * 2.0), ls(orbitRy * 2.0)),
                style = Stroke(width = 1.6f * s, pathEffect = telegraphDash)
            )
        }

        for ((compIdx, comp) in backCompanions) {
            drawCompanion(compIdx, comp)
        }

        // Hero sprite (6x3 sheet: row 0 = run, row 1 = run+fire, row 2 = hit flash)
        val isFiring = pools.muzzleFlash > 0.0 || run.shotThisFrame || run.fireCd < 0.14
        val spriteRow = when {
            pools.playerHitFlash > 0.0 -> 2
            isFiring -> 1
            else -> 0
        }
        val animFps = when (spriteRow) {
            2 -> 15.0
            1 -> 12.0
            else -> 10.0
        }
        val spriteCol = ((run.t * animFps).toInt() % 6).coerceIn(0, 5)
        val srcX0 = (spriteCol * heroSheet.width) / 6
        val srcX1 = ((spriteCol + 1) * heroSheet.width) / 6
        val srcY0 = (spriteRow * heroSheet.height) / 3
        val srcY1 = ((spriteRow + 1) * heroSheet.height) / 3
        val heroDrawSize = ls(276.0).roundToInt().coerceAtLeast(1)

        drawOval(
            color = Color.Black.copy(alpha = 0.45f),
            topLeft = Offset(heroCx - ls(66.0), heroCy + ls(78.0)),
            size = Size(ls(132.0), ls(36.0))
        )
        drawImage(
            image = heroSheet,
            srcOffset = IntOffset(srcX0, srcY0),
            srcSize = IntSize((srcX1 - srcX0).coerceAtLeast(1), (srcY1 - srcY0).coerceAtLeast(1)),
            dstOffset = IntOffset((heroCx - heroDrawSize / 2f).roundToInt(), (heroCy - heroDrawSize / 2f).roundToInt()),
            dstSize = IntSize(heroDrawSize, heroDrawSize),
            filterQuality = FilterQuality.Medium
        )
        if (pools.muzzleFlash > 0.0) {
            val ma = clamp(pools.muzzleFlash / 0.08, 0.0, 1.0).toFloat()
            drawCircle(
                color = AcidLime.copy(alpha = ma * 0.40f),
                radius = ls(22.0 * ma + 7.0),
                center = Offset(lx(run.heroX + 50.0), ly(416.0))
            )
        }

        // Translucent 6-frame healing dome VFX layered over the hero so it visibly wraps them
        val healCellW = (healFxSheet.width / 6).coerceAtLeast(1)
        val healCellH = healFxSheet.height.coerceAtLeast(1)
        for (b in pools.bursts.items) {
            if (!b.active || (b.kind != "heal_hero" && b.kind != "heal")) continue
            val progress = clamp(1.0 - b.life / b.maxLife.coerceAtLeast(0.01), 0.0, 0.999)
            val col = (progress * 6.0).toInt().coerceIn(0, 5)
            val bx = if (b.kind == "heal_hero") heroCx else lx(b.x)
            val by = if (b.kind == "heal_hero") heroCy else ly(b.y)
            val bSize = ls(b.size).roundToInt().coerceAtLeast(1)
            drawImage(
                image = healFxSheet,
                srcOffset = IntOffset(col * healCellW, 0),
                srcSize = IntSize(healCellW, healCellH),
                dstOffset = IntOffset((bx - bSize / 2f).roundToInt(), (by - bSize / 2f).roundToInt()),
                dstSize = IntSize(bSize, bSize),
                alpha = 0.88f,
                filterQuality = FilterQuality.Medium
            )
        }

        // Front half of orbit ring (in front of hero)
        if (isOrbit && positionedCompanions.isNotEmpty()) {
            drawArc(
                color = ElectricCyan.copy(alpha = 0.30f),
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(lx(run.heroX - orbitRx), ly(orbitCenterY - orbitRy)),
                size = Size(ls(orbitRx * 2.0), ls(orbitRy * 2.0)),
                style = Stroke(width = 1.8f * s, pathEffect = telegraphDash)
            )
        }

        for ((compIdx, comp) in frontCompanions) {
            drawCompanion(compIdx, comp)
        }

        // Drone-tracked healing domes drawn over active drones so they visibly wrap moving allies
        for (b in pools.bursts.items) {
            if (!b.active || b.kind != "heal_drone") continue
            val target = state.companions.roster.find { it.uid == b.targetUid }
            val progress = clamp(1.0 - b.life / b.maxLife.coerceAtLeast(0.01), 0.0, 0.999)
            val col = (progress * 6.0).toInt().coerceIn(0, 5)
            val tx = if (target != null && target.hasPos) target.x else b.x
            val ty = if (target != null && target.hasPos) target.y else b.y
            val depth = if (isOrbit && target != null && target.hasPos) {
                clamp((ty - (orbitCenterY - orbitRy)) / (orbitRy * 2.0), 0.0, 1.0)
            } else {
                0.75
            }
            val scaleFactor = if (isOrbit && target != null && target.hasPos) (0.78 + depth * 0.26) else 1.0
            val bSize = ls(b.size * scaleFactor).roundToInt().coerceAtLeast(1)
            val bx = lx(tx)
            val by = ly(ty)
            drawImage(
                image = healFxSheet,
                srcOffset = IntOffset(col * healCellW, 0),
                srcSize = IntSize(healCellW, healCellH),
                dstOffset = IntOffset((bx - bSize / 2f).roundToInt(), (by - bSize / 2f).roundToInt()),
                dstSize = IntSize(bSize, bSize),
                alpha = 0.88f,
                filterQuality = FilterQuality.Medium
            )
        }

        // Particles
        for (p in pools.particles.items) {
            if (!p.active) continue
            val alpha = clamp(p.life / p.maxLife, 0.0, 1.0).toFloat()
            drawRect(
                color = Color(p.colorHex).copy(alpha = alpha),
                topLeft = Offset(lx(p.x - p.size / 2.0), ly(p.y - p.size / 2.0)),
                size = Size(ls(p.size), ls(p.size))
            )
        }

        // Damage numbers
        for (d in pools.damageNumbers.items) {
            if (!d.active) continue
            val alpha = (clamp(d.life / 0.7, 0.0, 1.0) * 255).roundToInt()
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.isFakeBoldText = d.scale > 1.05
            textPaint.textSize = (12.0 * d.scale).toFloat() * s
            textPaint.color = ((d.colorHex and 0x00FFFFFFL) or (alpha.toLong() shl 24)).toInt()
            nc.drawText(d.text, lx(d.x), ly(d.y), textPaint)
        }

        // Callouts
        for (c in pools.callouts.items) {
            if (!c.active) continue
            val alpha = (clamp(c.life / 1.2, 0.0, 1.0) * 255).roundToInt()
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.isFakeBoldText = true
            textPaint.textSize = (16.0 * c.scale).toFloat() * s
            textPaint.color = ((c.colorHex and 0x00FFFFFFL) or (alpha.toLong() shl 24)).toInt()
            nc.drawText(c.text, lx(c.x), ly(c.y), textPaint)
        }

        // Player damage border flash vignette
        if (pools.playerHitFlash > 0.0) {
            val hitAlpha = clamp(pools.playerHitFlash / 0.35, 0.0, 1.0).toFloat() * 0.55f
            drawRect(
                color = SignalRed.copy(alpha = hitAlpha),
                topLeft = Offset.Zero,
                size = size,
                style = Stroke(width = 18f * s)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HudBadges(vm: GameViewModel, uiVersion: Long, modifier: Modifier = Modifier) {
    val s = remember(uiVersion) { vm.state }
    val run = s.run

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        if (run != null && run.active) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                HudBadge("SCORE ${run.score}", ElectricCyan, NeonCyan)
                HudBadge("×${String.format("%.1f", run.multiplier)}")
                HudBadge("KILLS ${run.kills}")
                HudBadge("CHAIN ${run.gateChain}")
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                HudBadge("LV ${s.hero.level}")
                HudBadge("${s.progression.prestige.essence} ESS")
                if (run.weather != "none") {
                    HudBadge(run.weather.uppercase(), CrimsonRed, SoftRed)
                }
                if (s.hero.heatState != "Safe") {
                    HudBadge(
                        s.hero.heatState.uppercase(),
                        if (s.hero.heatState == "Meltdown") CrimsonRed else AcidLime,
                        if (s.hero.heatState == "Meltdown") SoftRed else AcidLime
                    )
                }
                run.chaos?.let {
                    HudBadge("C${it.level}:${it.name}", NeonMagenta, BrightViolet)
                }
                run.prophecy?.let {
                    HudBadge("${it.def.name} ${ceil(it.timer).toInt()}s", SpectralViolet, BrightViolet)
                }
            }
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                HudBadge("LEVEL ${s.hero.level}", ElectricCyan, NeonCyan)
                HudBadge("${s.progression.prestige.essence} ESSENCE")
                HudBadge("${s.meta.totalRuns} RUNS")
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                HudBadge("${s.world.sector} T${s.world.tier}")
                HudBadge(s.world.worldState)
                HudBadge(s.meta.variant)
            }
        }
    }
}

@Composable
private fun HudBadge(
    text: String,
    borderColor: Color = AshSlate,
    textColor: Color = BoneWhite
) {
    Text(
        text = text,
        color = textColor,
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier
            .background(ObsidianPanel.copy(alpha = 0.85f), RoundedCornerShape(3.dp))
            .border(1.dp, borderColor, RoundedCornerShape(3.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

@Composable
private fun TelemetryPanel(
    vm: GameViewModel,
    uiVersion: Long,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val s = remember(uiVersion) { vm.state }
    val p = vm.pools
    val entityCount = p.enemies.activeCount + p.projectiles.activeCount + p.gates.activeCount + p.particles.activeCount

    Column(
        horizontalAlignment = Alignment.End,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(4.dp))
            .background(ObsidianPanel.copy(alpha = 0.80f))
            .border(1.dp, AshSlate, RoundedCornerShape(4.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 7.dp, vertical = 4.dp)
            .testTag("telemetry_toggle")
    ) {
        Text(
            text = "${vm.realFps} FPS · $entityCount ENT ${if (expanded) "▾" else "▸"}",
            color = TelemetryGreen,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )
        if (expanded) {
            val pHit = (p.projectiles.hitRate * 100).roundToInt()
            val eHit = (p.enemies.hitRate * 100).roundToInt()
            val gHit = (p.gates.hitRate * 100).roundToInt()
            Text("DELUSIONAL: 240 FPS", color = NeonMagenta, fontSize = 9.sp, lineHeight = 12.sp)
            Text("THERMAL: LIQUID NITROGEN", color = TelemetryGreen, fontSize = 9.sp, lineHeight = 12.sp)
            Text("POOL: P$pHit% E$eHit% G$gHit%", color = TelemetryGreen, fontSize = 9.sp, lineHeight = 12.sp)
            Text(
                "RUN: ${if (s.run?.active == true) "ACTIVE" else "IDLE"}",
                color = MutedAsh,
                fontSize = 9.sp,
                lineHeight = 12.sp
            )
        }
    }
}
