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
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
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
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.engine.clamp
import com.example.model.CompanionInstance
import com.example.systems.BridgeLanes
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
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

internal data class TimeOfDayBlend(
    val currentPhase: Int,
    val nextPhase: Int,
    val blend: Float,
    val scrimAlpha: Float
)

/**
 * Rotates smoothly across 4 times of day (0=Morning, 1=Midday, 2=Evening, 3=Night)
 * every 120s (30s per phase, holding cleanly for 21s then crossfading over 9s).
 */
internal fun computeDayCycleBlend(elapsedSec: Double): TimeOfDayBlend {
    val phaseDuration = 30.0
    val fadeDuration = 9.0
    val holdDuration = phaseDuration - fadeDuration
    val cycleLen = phaseDuration * 4.0
    val t = ((elapsedSec % cycleLen) + cycleLen) % cycleLen
    val phase = (t / phaseDuration).toInt().coerceIn(0, 3)
    val nextPhase = (phase + 1) % 4
    val inPhase = t - phase * phaseDuration
    val rawBlend = if (inPhase <= holdDuration) 0.0 else ((inPhase - holdDuration) / fadeDuration).coerceIn(0.0, 1.0)
    // Smoothstep easing for cinematic sky transition
    val blend = (rawBlend * rawBlend * (3.0 - 2.0 * rawBlend)).toFloat()
    val phaseScrims = floatArrayOf(0.24f, 0.33f, 0.16f, 0.08f)
    val scrim = phaseScrims[phase] * (1f - blend) + phaseScrims[nextPhase] * blend
    return TimeOfDayBlend(phase, nextPhase, blend, scrim)
}

/** Exact cover-crop rectangle of the bridge background inside the viewport. */
internal data class BridgeCrop(
    val srcX: Int,
    val srcY: Int,
    val srcW: Int,
    val srcH: Int,
    val imgW: Float,
    val imgH: Float
)

internal fun computeBridgeCrop(cw: Float, ch: Float, imgW: Int, imgH: Int): BridgeCrop {
    val iw = imgW.toFloat().coerceAtLeast(1f)
    val ih = imgH.toFloat().coerceAtLeast(1f)
    val imgAspect = iw / ih
    val dstAspect = cw.coerceAtLeast(1f) / ch.coerceAtLeast(1f)
    return if (dstAspect > imgAspect) {
        val cropH = (iw / dstAspect).coerceIn(1f, ih)
        val sy = ((ih - cropH) * 0.42f).roundToInt().coerceIn(0, (ih - cropH).roundToInt())
        BridgeCrop(0, sy, imgW, cropH.roundToInt().coerceAtLeast(1), iw, ih)
    } else {
        val cropW = (ih * dstAspect).coerceIn(1f, iw)
        val sx = ((iw - cropW) * 0.5f).roundToInt().coerceIn(0, (iw - cropW).roundToInt())
        BridgeCrop(sx, 0, cropW.roundToInt().coerceAtLeast(1), imgH, iw, ih)
    }
}

/**
 * Perspective projection matching the 4 painted lanes of bg_bridge_*.jpg (756x1344).
 * Measured road crest at v=0.155; exact lane width fit: laneW(v) = 0.022 + 0.220 * v.
 */
internal class BridgeProjection(
    private val cw: Float,
    private val ch: Float,
    private val crop: BridgeCrop,
    private val bottomReservePx: Float,
    private val s: Float,
    private val shakeX: Float = 0f
) {
    private val vTop = 0.155f
    private val vHero: Float = run {
        val heroScreenY = (ch - bottomReservePx - 78f * s).coerceIn(ch * 0.58f, ch * 0.90f)
        ((crop.srcY + (heroScreenY / ch.coerceAtLeast(1f)) * crop.srcH) / crop.imgH).coerceIn(0.66f, 0.86f)
    }

    private fun laneWidthNorm(v: Float): Float = 0.022f + 0.220f * v

    fun logicalYToV(logicalY: Double): Float {
        val depth = (logicalY / BridgeLanes.HERO_Y).coerceIn(0.0, 1.45)
        val curved = depth.pow(1.45)
        return (vTop + (vHero - vTop) * curved).toFloat()
    }

    fun screenX(logicalX: Double, logicalY: Double): Float {
        val v = logicalYToV(logicalY)
        val laneOffset = ((logicalX - BridgeLanes.ROAD_CENTER_X) / BridgeLanes.LANE_WIDTH).toFloat()
        val u = 0.5f + laneOffset * laneWidthNorm(v)
        return (u * crop.imgW - crop.srcX) / crop.srcW.coerceAtLeast(1) * cw + shakeX
    }

    fun screenY(logicalY: Double): Float {
        val v = logicalYToV(logicalY)
        return (v * crop.imgH - crop.srcY) / crop.srcH.coerceAtLeast(1) * ch
    }

    fun depthScale(logicalY: Double): Float {
        val v = logicalYToV(logicalY)
        return (laneWidthNorm(v) / laneWidthNorm(vHero)).coerceIn(0.24f, 1.45f)
    }

    fun scaled(size: Double, logicalY: Double): Float = size.toFloat() * s * depthScale(logicalY)

    fun screenXToLogicalX(screenX: Float): Double {
        val u = (crop.srcX + (screenX / cw.coerceAtLeast(1f)) * crop.srcW) / crop.imgW
        val laneOffset = (u - 0.5f) / laneWidthNorm(vHero)
        return BridgeLanes.ROAD_CENTER_X + laneOffset * BridgeLanes.LANE_WIDTH
    }
}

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

    val hudTopFrame = ImageBitmap.imageResource(R.drawable.hud_top_panel)
    val hudMeterCyan = ImageBitmap.imageResource(R.drawable.hud_meter_cyan)
    val hudMeterViolet = ImageBitmap.imageResource(R.drawable.hud_meter_violet)
    val hudBossBar = ImageBitmap.imageResource(R.drawable.hud_boss_bar)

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

        // Top HUD + Vital Gauges + Active Winged Boss Bar + Collapsible Telemetry Drawer
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { topHudHeightPx = it.height.toFloat() }
                .statusBarsPadding()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            HudThreeSliceFrame(
                bitmap = hudTopFrame,
                leftCapSrcPx = 224,
                rightCapSrcPx = 224,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 18.dp, end = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HudBadges(
                        vm = vm,
                        uiVersion = uiVer,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 6.dp, top = 12.dp, bottom = 12.dp)
                    )
                    TelemetryToggleChip(
                        vm = vm,
                        expanded = telemetryExpanded,
                        onToggle = { telemetryExpanded = !telemetryExpanded }
                    )
                }
            }

            if (telemetryExpanded) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 6.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    TelemetryDrawer(vm = vm, uiVersion = uiVer)
                }
            }

            if (isActiveRun && run != null) {
                VitalBarsStrip(
                    vm = vm,
                    uiVersion = uiVer,
                    cyanFrame = hudMeterCyan,
                    violetFrame = hudMeterViolet
                )
                val activeBoss = run.boss
                if (activeBoss != null && activeBoss.active && !activeBoss.dead) {
                    BossHealthBanner(
                        frame = hudBossBar,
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

private val HudTextShadow = Shadow(
    color = Color(0xE6000000),
    offset = Offset(0f, 1f),
    blurRadius = 3f
)

private val HudTightPlatformStyle = PlatformTextStyle(includeFontPadding = false)

private fun hudTextStyle(
    lineHeightSp: Float,
    withShadow: Boolean = false
): TextStyle = TextStyle(
    lineHeight = lineHeightSp.sp,
    shadow = if (withShadow) HudTextShadow else null,
    platformStyle = HudTightPlatformStyle
)

@Composable
private fun HudThreeSliceFrame(
    bitmap: ImageBitmap,
    leftCapSrcPx: Int,
    rightCapSrcPx: Int,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.drawBehind {
            val dstW = size.width.roundToInt().coerceAtLeast(1)
            val dstH = size.height.roundToInt().coerceAtLeast(1)
            val srcW = bitmap.width
            val srcH = bitmap.height
            if (srcW <= 2 || srcH <= 2) return@drawBehind

            val leftSrc = leftCapSrcPx.coerceIn(1, srcW / 2 - 1)
            val rightSrc = rightCapSrcPx.coerceIn(1, srcW / 2 - 1)
            val midSrc = (srcW - leftSrc - rightSrc).coerceAtLeast(1)

            val maxCapDst = (dstW * 0.46f).roundToInt().coerceAtLeast(1)
            val leftDst = (dstH.toFloat() * leftSrc / srcH).roundToInt().coerceIn(1, maxCapDst)
            val rightDst = (dstH.toFloat() * rightSrc / srcH).roundToInt().coerceIn(1, maxCapDst)
            val midDst = (dstW - leftDst - rightDst).coerceAtLeast(0)

            drawImage(
                image = bitmap,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(leftSrc, srcH),
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(leftDst, dstH),
                filterQuality = FilterQuality.High
            )
            if (midDst > 0) {
                drawImage(
                    image = bitmap,
                    srcOffset = IntOffset(leftSrc, 0),
                    srcSize = IntSize(midSrc, srcH),
                    dstOffset = IntOffset(leftDst, 0),
                    dstSize = IntSize(midDst, dstH),
                    filterQuality = FilterQuality.High
                )
            }
            drawImage(
                image = bitmap,
                srcOffset = IntOffset(srcW - rightSrc, 0),
                srcSize = IntSize(rightSrc, srcH),
                dstOffset = IntOffset(dstW - rightDst, 0),
                dstSize = IntSize(rightDst, dstH),
                filterQuality = FilterQuality.High
            )
        },
        contentAlignment = contentAlignment,
        content = content
    )
}

@Composable
private fun VitalBarsStrip(
    vm: GameViewModel,
    uiVersion: Long,
    cyanFrame: ImageBitmap,
    violetFrame: ImageBitmap
) {
    val s = remember(uiVersion) { vm.state }
    val run = s.run ?: return
    val hpFrac = clamp(run.hp / run.stats.maxHp.coerceAtLeast(1.0), 0.0, 1.0).toFloat()
    val heatFrac = clamp(s.hero.heat / 150.0, 0.0, 1.0).toFloat()
    val entropyFrac = clamp(run.entropy / 100.0, 0.0, 1.0).toFloat()

    val hpBrush = if (hpFrac < 0.3f) {
        Brush.horizontalGradient(listOf(CrimsonRed, SignalRed))
    } else {
        Brush.horizontalGradient(listOf(Color(0xFF4CA81E), AcidLime))
    }
    val heatBrush = when {
        s.hero.heat >= 150.0 -> Brush.horizontalGradient(listOf(CrimsonRed, SignalRed))
        s.hero.heat >= 100.0 -> Brush.horizontalGradient(listOf(Color(0xFFB52B9E), NeonMagenta))
        else -> Brush.horizontalGradient(listOf(Color(0xFF0E7490), NeonCyan))
    }
    val entBrush = if (run.entropy >= 50.0) {
        Brush.horizontalGradient(listOf(SpectralViolet, NeonMagenta))
    } else {
        Brush.horizontalGradient(listOf(Color(0xFF5B21B6), BrightViolet))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val maxHpInt = run.stats.maxHp.roundToInt().coerceAtLeast(1)
        val hpInt = ceil(run.hp).toInt().coerceIn(0, maxHpInt)
        HudMeterBar(
            frame = cyanFrame,
            label = "HP $hpInt/$maxHpInt",
            fraction = hpFrac,
            fillBrush = hpBrush,
            modifier = Modifier.weight(1.32f)
        )
        HudMeterBar(
            frame = cyanFrame,
            label = "HEAT ${s.hero.heat.roundToInt()}",
            fraction = heatFrac,
            fillBrush = heatBrush,
            modifier = Modifier.weight(0.94f)
        )
        HudMeterBar(
            frame = violetFrame,
            label = "ENT ${run.entropy.roundToInt()}%",
            fraction = entropyFrac,
            fillBrush = entBrush,
            modifier = Modifier.weight(1.0f)
        )
    }
}

@Composable
private fun HudMeterBar(
    frame: ImageBitmap,
    label: String,
    fraction: Float,
    fillBrush: Brush,
    modifier: Modifier = Modifier
) {
    HudThreeSliceFrame(
        bitmap = frame,
        leftCapSrcPx = 112,
        rightCapSrcPx = 112,
        modifier = modifier.height(34.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 11.dp, end = 11.dp, top = 9.dp, bottom = 9.dp)
                .clip(RoundedCornerShape(3.dp)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .background(fillBrush)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(Color.White.copy(alpha = 0.28f))
                )
            }
            Text(
                text = label,
                color = BoneWhite,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = hudTextStyle(lineHeightSp = 10.5f, withShadow = true)
            )
        }
    }
}

@Composable
private fun BossHealthBanner(
    frame: ImageBitmap,
    name: String,
    hp: Double,
    maxHp: Double,
    phase: Int
) {
    val frac = clamp(hp / maxHp.coerceAtLeast(1.0), 0.0, 1.0).toFloat()
    val maxHpInt = maxHp.roundToInt().coerceAtLeast(1)
    val hpInt = ceil(hp).toInt().coerceIn(0, maxHpInt)
    val fillBrush = if (phase >= 2) {
        Brush.horizontalGradient(listOf(NeonMagenta, SignalRed, Color(0xFFFF6B6B)))
    } else {
        Brush.horizontalGradient(listOf(Color(0xFFC026D3), NeonMagenta, SignalRed))
    }

    HudThreeSliceFrame(
        bitmap = frame,
        leftCapSrcPx = 242,
        rightCapSrcPx = 242,
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 21.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(3.dp)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .fillMaxWidth(frac)
                    .background(fillBrush)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color.White.copy(alpha = 0.30f))
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "⚠ $name${if (phase >= 2) " · P2" else ""}",
                    color = BoneWhite,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = hudTextStyle(lineHeightSp = 12f, withShadow = true),
                    modifier = Modifier.weight(1f, fill = false)
                )
                Text(
                    text = "$hpInt / $maxHpInt",
                    color = BoneWhite,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    style = hudTextStyle(lineHeightSp = 12f, withShadow = true),
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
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
    val sniperSheet = ImageBitmap.imageResource(R.drawable.sprite_drone_sniper)
    val hybridSheet = ImageBitmap.imageResource(R.drawable.sprite_drone_hybrid)
    val orbitalSheet = ImageBitmap.imageResource(R.drawable.sprite_drone_orbital)
    val healFxSheet = ImageBitmap.imageResource(R.drawable.sprite_fx_heal)
    val gunnerProjSheet = ImageBitmap.imageResource(R.drawable.sprite_proj_gunner)
    val scoutProjSheet = ImageBitmap.imageResource(R.drawable.sprite_proj_scout)
    val sniperProjSheet = ImageBitmap.imageResource(R.drawable.sprite_proj_sniper)
    val orbitalProjSheet = ImageBitmap.imageResource(R.drawable.sprite_proj_orbital)
    val enemySwarmSheet = ImageBitmap.imageResource(R.drawable.sprite_enemy_swarm)
    val enemyEliteSheet = ImageBitmap.imageResource(R.drawable.sprite_enemy_elite)
    val enemyBruteSheet = ImageBitmap.imageResource(R.drawable.sprite_enemy_brute)
    val enemyCasterSheet = ImageBitmap.imageResource(R.drawable.sprite_enemy_caster)
    val enemyTurretSheet = ImageBitmap.imageResource(R.drawable.sprite_enemy_turret)
    val enemyAssassinSheet = ImageBitmap.imageResource(R.drawable.sprite_enemy_assassin)
    val enemyCommanderSheet = ImageBitmap.imageResource(R.drawable.sprite_enemy_commander)
    val bgBridgeMorning = ImageBitmap.imageResource(R.drawable.bg_bridge_morning)
    val bgBridgeMidday = ImageBitmap.imageResource(R.drawable.bg_bridge_midday)
    val bgBridgeEvening = ImageBitmap.imageResource(R.drawable.bg_bridge_evening)
    val bgBridgeNight = ImageBitmap.imageResource(R.drawable.bg_bridge_night)
    val latestTopReserve by rememberUpdatedState(topReservePx)
    val latestBottomReserve by rememberUpdatedState(bottomReservePx)

    val bgImgW = bgBridgeNight.width
    val bgImgH = bgBridgeNight.height

    Canvas(
        modifier = modifier
            .testTag("game_canvas")
            .pointerInput(bgImgW, bgImgH) {
                detectTapGestures { offset ->
                    val cwF = size.width.toFloat()
                    val chF = size.height.toFloat()
                    val s = min(cwF / LOGICAL_W.toFloat(), chF / LOGICAL_H.toFloat()).coerceAtLeast(0.01f)
                    val crop = computeBridgeCrop(cwF, chF, bgImgW, bgImgH)
                    val proj = BridgeProjection(cwF, chF, crop, latestBottomReserve, s)
                    val lxTap = proj.screenXToLogicalX(offset.x)
                    vm.onCanvasDown(lxTap, BridgeLanes.HERO_Y)
                    vm.onCanvasUp()
                }
            }
            .pointerInput(bgImgW, bgImgH) {
                detectDragGestures(
                    onDragStart = { offset ->
                        val cwF = size.width.toFloat()
                        val chF = size.height.toFloat()
                        val s = min(cwF / LOGICAL_W.toFloat(), chF / LOGICAL_H.toFloat()).coerceAtLeast(0.01f)
                        val crop = computeBridgeCrop(cwF, chF, bgImgW, bgImgH)
                        val proj = BridgeProjection(cwF, chF, crop, latestBottomReserve, s)
                        vm.onCanvasDown(proj.screenXToLogicalX(offset.x), BridgeLanes.HERO_Y)
                    },
                    onDrag = { change, _ ->
                        val cwF = size.width.toFloat()
                        val chF = size.height.toFloat()
                        val s = min(cwF / LOGICAL_W.toFloat(), chF / LOGICAL_H.toFloat()).coerceAtLeast(0.01f)
                        val crop = computeBridgeCrop(cwF, chF, bgImgW, bgImgH)
                        val proj = BridgeProjection(cwF, chF, crop, latestBottomReserve, s)
                        vm.onCanvasMove(proj.screenXToLogicalX(change.position.x), BridgeLanes.HERO_Y)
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
        val shakeX = if (shakeMag > 0.2f) (Random.nextFloat() - 0.5f) * shakeMag else 0f
        val ox = oxBase + shakeX
        val oy = oyBase + if (shakeMag > 0.2f) (Random.nextFloat() - 0.5f) * shakeMag else 0f
        val bridgeCrop = computeBridgeCrop(cw, ch, bgImgW, bgImgH)
        val proj = BridgeProjection(cw, ch, bridgeCrop, bottomReservePx, s, shakeX)

        fun bx(x: Double, y: Double) = proj.screenX(x, y)
        fun by(y: Double) = proj.screenY(y)
        fun bs(v: Double, y: Double) = proj.scaled(v, y)
        fun lx(v: Double) = ox + v.toFloat() * s
        fun ly(v: Double) = oy + v.toFloat() * s
        fun ls(v: Double) = v.toFloat() * s

        val state = vm.state
        val run = state.run
        val dist = if (run != null && run.active) run.distance else (System.currentTimeMillis() / 20.0)
        val scroll = dist % 80.0
        val daySec = if (run != null && run.active) run.t else (System.currentTimeMillis() / 1000.0)
        val dayBlend = computeDayCycleBlend(daySec)
        val bridgeBgs = arrayOf(bgBridgeMorning, bgBridgeMidday, bgBridgeEvening, bgBridgeNight)

        fun drawBridgeCover(img: ImageBitmap, alpha: Float) {
            if (alpha <= 0.005f || cw <= 0f || ch <= 0f) return
            val shakePad = (shakeMag * 0.4f).roundToInt().coerceAtLeast(0)
            drawImage(
                image = img,
                srcOffset = IntOffset(bridgeCrop.srcX, bridgeCrop.srcY),
                srcSize = IntSize(bridgeCrop.srcW, bridgeCrop.srcH),
                dstOffset = IntOffset(-shakePad, -shakePad),
                dstSize = IntSize(cw.roundToInt() + shakePad * 2, ch.roundToInt() + shakePad * 2),
                alpha = alpha,
                filterQuality = FilterQuality.Medium
            )
        }

        // Crossfading bridge scene: Morning -> Midday -> Evening -> Night -> Morning
        drawBridgeCover(bridgeBgs[dayBlend.currentPhase], 1f)
        if (dayBlend.blend > 0.005f) {
            drawBridgeCover(bridgeBgs[dayBlend.nextPhase], dayBlend.blend)
        }

        // Dynamic readability scrim & soft edge vignette so bullets, drones, and enemies stay crisp at midday
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFF070512).copy(alpha = dayBlend.scrimAlpha + 0.14f),
                    0.45f to Color(0xFF090616).copy(alpha = dayBlend.scrimAlpha),
                    1.0f to Color(0xFF05040B).copy(alpha = dayBlend.scrimAlpha + 0.16f)
                ),
                startY = 0f,
                endY = ch
            ),
            topLeft = Offset.Zero,
            size = Size(cw, ch)
        )

        // Subtle scrolling speed-lines along the bridge corridor to preserve forward-motion feel
        val stepPx = (80.0f * s).coerceAtLeast(16f)
        val firstGy = oy - ceil((oy / stepPx).toDouble()).toFloat() * stepPx + (scroll.toFloat() * s) - stepPx
        var gyPx = firstGy
        while (gyPx < ch + stepPx) {
            if (gyPx >= -2f) {
                val distFade = if (gyPx < oyBase) {
                    (0.18f + 0.82f * (gyPx / oyBase.coerceAtLeast(1f)).coerceIn(0f, 1f))
                } else {
                    1f
                }
                drawLine(
                    color = ElectricCyan.copy(alpha = 0.07f * distFade),
                    start = Offset(lx(48.0), gyPx),
                    end = Offset(lx(LOGICAL_W - 48.0), gyPx),
                    strokeWidth = 1f
                )
            }
            gyPx += stepPx
        }

        // Quiet two-layer parallax drifting void motes spanning the entire screen
        val slowScroll = (dist * 0.22).toFloat()
        val fastScroll = (dist * 0.52).toFloat()
        for (i in 0 until 20) {
            val isFast = i % 3 == 0
            val px = ((i * 197 + 43) % 1000) / 1000f * cw
            val seedY = ((i * 353 + 119) % 1000) / 1000f
            val py = ((seedY * ch) + (if (isFast) fastScroll else slowScroll) * s) % ch
            val depthAlpha = (0.08f + 0.14f * (py / ch.coerceAtLeast(1f))) * (if (isFast) 1.0f else 0.65f)
            val moteColor = when (i % 5) {
                0 -> NeonCyan
                1 -> AcidLime
                else -> BrightViolet
            }
            drawCircle(
                color = moteColor.copy(alpha = depthAlpha),
                radius = (if (isFast) 1.6f else 1.0f) * s.coerceAtLeast(0.6f),
                center = Offset(px, py)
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
            val heroSize = ls(256.0).roundToInt().coerceAtLeast(1)
            val heroCx = bx(BridgeLanes.ROAD_CENTER_X, BridgeLanes.HERO_Y)
            val heroCy = by(BridgeLanes.HERO_Y)
            drawOval(
                color = Color.Black.copy(alpha = 0.45f),
                topLeft = Offset(heroCx - ls(62.0), heroCy + ls(72.0)),
                size = Size(ls(124.0), ls(34.0))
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

        // Animated weather atmosphere & Chaos escalation aura across the bridge viewport
        val fxPhase = (run.t * 60.0).toFloat()
        val flashBoost = run.weatherFxFlash.coerceIn(0.0, 1.0).toFloat()
        when (run.weather) {
            "acid" -> {
                drawRect(Color(0x1839B54A), Offset.Zero, Size(cw, ch))
                for (i in 0 until 26) {
                    val rx = ((i * 131 + (fxPhase * 1.9f).toInt()) % 1000) / 1000f * cw
                    val ry = ((i * 257 + (fxPhase * 11.5f).toInt()) % 1000) / 1000f * ch
                    val streakLen = (18f + (i % 4) * 7f) * s
                    drawLine(
                        color = AcidLime.copy(alpha = 0.28f + flashBoost * 0.25f),
                        start = Offset(rx, ry),
                        end = Offset(rx - 4f * s, ry + streakLen),
                        strokeWidth = (1.3f * s).coerceAtLeast(1f)
                    )
                    if (i % 5 == 0 && ry > ch * 0.35f) {
                        drawOval(
                            color = AcidLime.copy(alpha = 0.16f),
                            topLeft = Offset(rx - 6f * s, ry + streakLen),
                            size = Size(12f * s, 3f * s)
                        )
                    }
                }
            }
            "emp" -> {
                drawRect(Color(0x182563EB).copy(alpha = 0.12f + flashBoost * 0.16f), Offset.Zero, Size(cw, ch))
                for (i in 0 until 8) {
                    val scanY = (((i * 137 + fxPhase * 3.8f) % 1000f) / 1000f) * ch
                    val bandH = (1.5f + (i % 3)) * s
                    drawRect(
                        color = ElectricCyan.copy(alpha = 0.10f + flashBoost * 0.22f),
                        topLeft = Offset(0f, scanY),
                        size = Size(cw, bandH)
                    )
                }
                if (flashBoost > 0.08f) {
                    val arcX = bx(BridgeLanes.ROAD_CENTER_X, 60.0)
                    val arcY = by(60.0)
                    drawLine(
                        color = NeonCyan.copy(alpha = flashBoost * 0.65f),
                        start = Offset(arcX - cw * 0.22f, arcY),
                        end = Offset(arcX + cw * 0.22f, arcY + 18f * s),
                        strokeWidth = (2.5f * s).coerceAtLeast(1.2f)
                    )
                }
            }
            "blackout" -> {
                val pulse = 0.55f + 0.45f * kotlin.math.sin(run.t * 4.5).toFloat()
                val edgeAlpha = (0.14f + pulse * 0.12f + flashBoost * 0.18f).coerceAtMost(0.45f)
                drawRect(
                    brush = Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.0f to SignalRed.copy(alpha = edgeAlpha),
                            0.18f to Color.Transparent,
                            0.82f to Color.Transparent,
                            1.0f to SignalRed.copy(alpha = edgeAlpha)
                        ),
                        startX = 0f,
                        endX = cw
                    ),
                    topLeft = Offset.Zero,
                    size = Size(cw, ch)
                )
            }
        }
        val activeChaosLv = run.chaos?.level ?: 0
        if (activeChaosLv > 0) {
            val cPulse = 0.65f + 0.35f * kotlin.math.sin(run.t * (1.8 + activeChaosLv * 0.6)).toFloat()
            val cAlpha = (activeChaosLv * 0.045f * cPulse).coerceAtMost(0.22f)
            drawRect(
                brush = Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0.0f to NeonMagenta.copy(alpha = cAlpha),
                        0.16f to Color.Transparent,
                        0.84f to Color.Transparent,
                        1.0f to SpectralViolet.copy(alpha = cAlpha)
                    ),
                    startX = 0f,
                    endX = cw
                ),
                topLeft = Offset.Zero,
                size = Size(cw, ch)
            )
        }

        // Gates locked to exact 1-lane road width scaling from bridge horizon crest toward the player
        for (g in pools.gates.items.sortedBy { it.y }) {
            if (!g.active) continue
            val gColor = Color(g.colorHex)
            val fillColor = if (g.decrypted) gColor.copy(alpha = 0.36f) else Color(0x4AFFCC66)
            val gLeft = bx(g.x - g.w / 2.0, g.y)
            val gRight = bx(g.x + g.w / 2.0, g.y)
            val gWidth = (gRight - gLeft).coerceAtLeast(8f)
            val gHeight = bs(84.0, g.y).coerceAtLeast(10f)
            val gCenterY = by(g.y)
            val gTop = gCenterY - gHeight * 0.85f
            val gBottom = gTop + gHeight
            val pScale = proj.depthScale(g.y)
            val topLeft = Offset(gLeft, gTop)
            val gSize = Size(gWidth, gHeight)
            // Soft ground reflection on the bridge deck
            drawRect(
                color = gColor.copy(alpha = 0.16f),
                topLeft = Offset(gLeft, gBottom - 2f * pScale),
                size = Size(gWidth, 8f * s * pScale)
            )
            // Holographic lane barrier panel
            drawRect(fillColor, topLeft, gSize)
            drawRect(gColor, topLeft, gSize, style = Stroke(width = (2.4f * s * pScale).coerceAtLeast(1f)))
            // Glowing side pylons hugging the lane dividers
            val pylonW = (6f * s * pScale).coerceAtLeast(2f)
            drawRect(gColor, Offset(gLeft - pylonW * 0.4f, gTop - pylonW * 0.5f), Size(pylonW, gHeight + pylonW * 0.5f))
            drawRect(gColor, Offset(gRight - pylonW * 0.6f, gTop - pylonW * 0.5f), Size(pylonW, gHeight + pylonW * 0.5f))

            val gCx = (gLeft + gRight) * 0.5f
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.isFakeBoldText = true
            textPaint.textSize = (24f * s * pScale).coerceAtLeast(8f)
            textPaint.color = 0xFFFFFFFF.toInt()
            val sym = when {
                g.doubleCross -> "☠"
                g.kind == "add" -> "+"
                g.kind == "mul" -> "×"
                g.kind == "sub" -> "−"
                g.decrypted -> "?"
                else -> "🔒"
            }
            if (g.kind in listOf("add", "mul", "sub")) {
                nc.drawText(sym + g.value.toString(), gCx, gTop + gHeight * 0.62f, textPaint)
            } else {
                nc.drawText(sym, gCx, gTop + gHeight * 0.62f, textPaint)
            }
        }

        val heroScreenX = bx(run.heroX, BridgeLanes.HERO_Y)
        val heroScreenY = by(BridgeLanes.HERO_Y)

        // Enemy attack wind-up telegraphs (drawn behind enemies in bridge perspective)
        for (e in pools.enemies.items) {
            if (!e.active || e.dead) continue
            val telegraphWindow = if (e.isBoss) 0.45 else 0.38
            if (e.fireCd in 0.0..telegraphWindow && e.y in 40.0..500.0 && e.freeze <= 0.0 && e.stun <= 0.0) {
                val charge = (1.0 - e.fireCd / telegraphWindow).coerceIn(0.0, 1.0).toFloat()
                val ex = bx(e.x, e.y)
                val ey = by(e.y)
                drawLine(
                    color = SignalRed.copy(alpha = 0.25f + 0.45f * charge),
                    start = Offset(ex, ey),
                    end = Offset(heroScreenX, heroScreenY),
                    strokeWidth = (1.2f + charge * 1.4f) * s,
                    pathEffect = telegraphDash
                )
                drawCircle(
                    color = SignalRed.copy(alpha = 0.4f + 0.5f * charge),
                    radius = bs((e.w * 0.55) + (1.0 - charge) * 14.0, e.y),
                    center = Offset(ex, ey),
                    style = Stroke(width = (2.0f * s * proj.depthScale(e.y)).coerceAtLeast(1f))
                )
            }
        }

        // Enemies depth-sorted far-to-near with 6-frame animated voxel sprites along the 4 bridge lanes
        for (e in pools.enemies.items.sortedBy { it.y }) {
            if (!e.active) continue
            val pScale = proj.depthScale(e.y)
            val cx = bx(e.x, e.y)
            val cy = by(e.y)
            val telegraphWindow = if (e.isBoss) 0.45 else 0.38
            val isCharging = e.fireCd in 0.0..telegraphWindow && e.y in 40.0..500.0 && e.freeze <= 0.0 && e.stun <= 0.0

            val enemySheet = when (e.type) {
                "swarm" -> enemySwarmSheet
                "elite" -> enemyEliteSheet
                "brute" -> enemyBruteSheet
                "caster" -> enemyCasterSheet
                "turret" -> enemyTurretSheet
                "assassin" -> enemyAssassinSheet
                "commander" -> enemyCommanderSheet
                else -> enemySwarmSheet
            }
            val baseSpriteSize = when {
                e.isBoss -> 210.0
                e.type == "commander" -> 132.0
                e.type == "brute" -> 118.0
                e.type == "elite" -> 98.0
                e.type == "turret" -> 96.0
                e.type == "caster" -> 88.0
                e.type == "assassin" -> 80.0
                else -> 72.0
            }
            val frame = when {
                e.hitFlash > 0.07 -> 4 // full red damage flash
                e.hitFlash > 0.0 -> 5  // hit recoil + sparks
                e.fireFlash > 0.0 -> 3 // attack / fire blast
                isCharging -> 2        // charge / wind-up / barrel deploy
                else -> ((run.t * 5.0 + e.x * 0.03 + e.y * 0.02).toInt().coerceAtLeast(0)) % 2
            }
            val drawSize = bs(baseSpriteSize, e.y).roundToInt().coerceAtLeast(1)
            val fx0 = (frame * enemySheet.width) / 6
            val fx1 = ((frame + 1) * enemySheet.width) / 6
            val bobAmp = if (e.type == "turret" || e.freeze > 0.0 || e.stun > 0.0) 0.0 else if (e.isBoss) 3.5 else 2.2
            val bobPx = (sin(run.t * 4.2 + e.x * 0.05) * bobAmp).toFloat() * s * pScale
            // Anchor sprite bottom near the lane ground point so enemies stand cleanly on the road
            val drawCy = cy - drawSize * 0.36f + bobPx

            if (e.isBoss) {
                val auraPulse = (0.5 + 0.5 * sin(run.t * 5.0)).toFloat()
                val auraColor = if (e.phase >= 2) SignalRed else Color(0xFFFF00FF)
                drawCircle(
                    color = auraColor.copy(alpha = 0.14f + 0.10f * auraPulse),
                    radius = drawSize * 0.56f,
                    center = Offset(cx, drawCy)
                )
                drawCircle(
                    color = auraColor.copy(alpha = 0.45f + 0.35f * auraPulse),
                    radius = drawSize * 0.49f,
                    center = Offset(cx, drawCy),
                    style = Stroke(width = (2.5f * s * pScale).coerceAtLeast(1f))
                )
            }

            // Soft contact shadow directly on the asphalt lane
            drawOval(
                color = Color.Black.copy(alpha = 0.38f),
                topLeft = Offset(cx - drawSize * 0.32f, cy - drawSize * 0.05f),
                size = Size(drawSize * 0.64f, drawSize * 0.16f)
            )

            drawImage(
                image = enemySheet,
                srcOffset = IntOffset(fx0, 0),
                srcSize = IntSize((fx1 - fx0).coerceAtLeast(1), enemySheet.height.coerceAtLeast(1)),
                dstOffset = IntOffset((cx - drawSize / 2f).roundToInt(), (drawCy - drawSize / 2f).roundToInt()),
                dstSize = IntSize(drawSize, drawSize),
                filterQuality = FilterQuality.Medium
            )

            if (e.barrier > 0.0) {
                drawCircle(
                    color = ElectricCyan,
                    radius = drawSize * 0.46f,
                    center = Offset(cx, drawCy),
                    style = Stroke(width = (2f * s * pScale).coerceAtLeast(1f))
                )
            }
            val barTop = drawCy - drawSize * 0.50f - 6f * s * pScale
            if (!e.isBoss && e.hp < e.maxHp && e.maxHp > 0.0) {
                val ratio = clamp(e.hp / e.maxHp, 0.0, 1.0).toFloat()
                val barW = (drawSize * 0.68f).coerceAtLeast(16f)
                val barH = (3.8f * s * pScale).coerceAtLeast(2f)
                drawRect(
                    color = Color(0xAA09090B),
                    topLeft = Offset(cx - barW / 2f, barTop),
                    size = Size(barW, barH)
                )
                drawRect(
                    color = AcidLime,
                    topLeft = Offset(cx - barW / 2f, barTop),
                    size = Size(barW * ratio, barH)
                )
            }
            if (e.isBoss) {
                textPaint.textAlign = Paint.Align.CENTER
                textPaint.isFakeBoldText = true
                textPaint.textSize = (12f * s * pScale).coerceAtLeast(8f)
                textPaint.color = 0xFFFFFFFF.toInt()
                nc.drawText(e.eliteName, cx, barTop - 4f * s * pScale, textPaint)
            } else if (e.eliteName.isNotEmpty() && pScale > 0.42f) {
                textPaint.textAlign = Paint.Align.CENTER
                textPaint.isFakeBoldText = false
                textPaint.textSize = (9.5f * s * pScale).coerceAtLeast(7f)
                textPaint.color = 0xFFFFFFFF.toInt()
                nc.drawText(e.eliteName, cx, barTop - 3f * s * pScale, textPaint)
            }

            val pipSz = (4.5f * s * pScale).coerceAtLeast(2f)
            val pipY = barTop - pipSz - 3f * s * pScale
            if (e.burn > 0.0) drawRect(Color(0xFFFF6666), Offset(cx - pipSz * 1.6f, pipY), Size(pipSz, pipSz))
            if (e.freeze > 0.0) drawRect(Color(0xFF66FFFF), Offset(cx - pipSz * 0.5f, pipY), Size(pipSz, pipSz))
            if (e.stun > 0.0) drawRect(Color(0xFFFFFF66), Offset(cx + pipSz * 0.6f, pipY), Size(pipSz, pipSz))
        }

        // Shockwave rings
        for (sw in pools.shockwaves.items) {
            if (!sw.active) continue
            val alpha = clamp(sw.life / sw.maxLife.coerceAtLeast(0.01), 0.0, 1.0).toFloat()
            drawCircle(
                color = Color(sw.colorHex).copy(alpha = alpha * 0.85f),
                radius = bs(sw.radius, sw.y),
                center = Offset(bx(sw.x, sw.y), by(sw.y)),
                style = Stroke(width = (sw.lineWidth.toFloat() * s * proj.depthScale(sw.y) * alpha.coerceAtLeast(0.3f)).coerceAtLeast(1f))
            )
        }

        // Projectiles
        val projCellW = (gunnerProjSheet.width / 6).coerceAtLeast(1)
        val projCellH = (gunnerProjSheet.height / 2).coerceAtLeast(1)
        val scoutProjCellW = (scoutProjSheet.width / 6).coerceAtLeast(1)
        val scoutProjCellH = (scoutProjSheet.height / 2).coerceAtLeast(1)
        val sniperProjCellW = (sniperProjSheet.width / 6).coerceAtLeast(1)
        val sniperProjCellH = (sniperProjSheet.height / 2).coerceAtLeast(1)
        val orbitalProjCellW = (orbitalProjSheet.width / 6).coerceAtLeast(1)
        val orbitalProjCellH = orbitalProjSheet.height.coerceAtLeast(1)
        for (p in pools.projectiles.items) {
            if (!p.active) continue
            if (p.spriteKind == "gunner" || p.spriteKind == "scout" || p.spriteKind == "sniper" || p.spriteKind == "orbital") {
                val sheet = when (p.spriteKind) {
                    "orbital" -> orbitalProjSheet
                    "sniper" -> sniperProjSheet
                    "scout" -> scoutProjSheet
                    else -> gunnerProjSheet
                }
                val cwCell = when (p.spriteKind) {
                    "orbital" -> orbitalProjCellW
                    "sniper" -> sniperProjCellW
                    "scout" -> scoutProjCellW
                    else -> projCellW
                }
                val chCell = when (p.spriteKind) {
                    "orbital" -> orbitalProjCellH
                    "sniper" -> sniperProjCellH
                    "scout" -> scoutProjCellH
                    else -> projCellH
                }
                val px = bx(p.x, p.y)
                val py = by(p.y)
                val drawSz = bs(
                    when (p.spriteKind) {
                        "orbital" -> 68.0
                        "sniper" -> 64.0
                        "scout" -> 52.0
                        else -> 46.0
                    },
                    p.y
                ).roundToInt().coerceAtLeast(1)
                val prevPx = bx(p.x - p.vx * 0.02, p.y - p.vy * 0.02)
                val prevPy = by(p.y - p.vy * 0.02)
                val angleDeg = ((atan2(py - prevPy, px - prevPx) + PI / 2.0) * (180.0 / PI)).toFloat()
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
                val px = bx(p.x, p.y)
                val py = by(p.y)
                val tx = bx(p.x - p.vx * 0.025, p.y - p.vy * 0.025)
                val ty = by(p.y - p.vy * 0.025)
                drawCircle(pc, radius = bs(p.radius, p.y).coerceAtLeast(2f), center = Offset(px, py))
                drawLine(
                    color = pc.copy(alpha = 0.5f),
                    start = Offset(px, py),
                    end = Offset(tx, ty),
                    strokeWidth = (2.0f * s * proj.depthScale(p.y)).coerceAtLeast(1f)
                )
            }
        }

        // Sprite impact bursts (6-frame row 1 for gunner/scout/sniper, 3-frame row 0 cols 3..5 for orbital_hit; heal domes drawn over hero/drone layer below)
        for (b in pools.bursts.items) {
            if (!b.active || b.kind == "heal_hero" || b.kind == "heal_drone" || b.kind == "heal") continue
            val isOrbitalBurst = b.kind == "orbital_hit"
            val sheet = when (b.kind) {
                "orbital_hit" -> orbitalProjSheet
                "sniper_hit" -> sniperProjSheet
                "scout_hit" -> scoutProjSheet
                else -> gunnerProjSheet
            }
            val cwCell = when (b.kind) {
                "orbital_hit" -> orbitalProjCellW
                "sniper_hit" -> sniperProjCellW
                "scout_hit" -> scoutProjCellW
                else -> projCellW
            }
            val chCell = when (b.kind) {
                "orbital_hit" -> orbitalProjCellH
                "sniper_hit" -> sniperProjCellH
                "scout_hit" -> scoutProjCellH
                else -> projCellH
            }
            val progress = clamp(1.0 - b.life / b.maxLife.coerceAtLeast(0.01), 0.0, 0.999)
            val col = if (isOrbitalBurst) {
                3 + (progress * 3.0).toInt().coerceIn(0, 2)
            } else {
                (progress * 6.0).toInt().coerceIn(0, 5)
            }
            val srcY = if (isOrbitalBurst) 0 else chCell
            val burstX = bx(b.x, b.y)
            val burstY = by(b.y)
            val bSize = bs(b.size, b.y).roundToInt().coerceAtLeast(1)
            drawImage(
                image = sheet,
                srcOffset = IntOffset(col * cwCell, srcY),
                srcSize = IntSize(cwCell, chCell),
                dstOffset = IntOffset((burstX - bSize / 2f).roundToInt(), (burstY - bSize / 2f).roundToInt()),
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
        val heroCx = heroScreenX
        val heroCy = heroScreenY - ls(46.0)
        fun compScreenX(worldX: Double) = heroCx + ((worldX - run.heroX).toFloat() * s * 0.92f)
        fun compScreenY(worldY: Double) = heroCy + ((worldY - heroLogicalCy).toFloat() * s * 0.92f)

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
                "sniper" -> sniperSheet
                "hybrid" -> hybridSheet
                "orbital" -> orbitalSheet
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
                    comp.id == "sniper" -> when {
                        comp.hitFlash > 0.0 -> 4 + (((run.t * 14.0).toInt()) % 2)
                        comp.fireFlash > 0.24 -> 2 // railgun crosshair charge
                        comp.fireFlash > 0.0 -> 3  // railgun muzzle blast
                        else -> ((run.t * 7.0).toInt() + compIdx) % 2
                    }
                    comp.id == "hybrid" -> when {
                        comp.hitFlash > 0.0 -> 4 + (((run.t * 14.0).toInt()) % 2)
                        comp.fireFlash > 0.24 -> 2 // cannon charge + buckler shield
                        comp.fireFlash > 0.0 -> 3  // cannon blast + buckler shield
                        comp.shieldTimer > 0.0 -> 2 // buckler shield raised on hit
                        else -> ((run.t * 7.0).toInt() + compIdx) % 2
                    }
                    comp.id == "orbital" -> when {
                        comp.hitFlash > 0.0 -> 4 + (((run.t * 14.0).toInt()) % 2)
                        comp.fireFlash > 0.26 -> 2 // orbital ring charge halo
                        comp.fireFlash > 0.0 -> 3  // orbital turret lance blast
                        else -> ((run.t * 7.0).toInt() + compIdx) % 2
                    }
                    else -> when {
                        comp.hitFlash > 0.0 -> 4 + (((run.t * 14.0).toInt()) % 2)
                        comp.fireFlash > 0.0 -> if (comp.fireFlash > 0.09) 3 else 2
                        else -> ((run.t * 7.0).toInt() + compIdx) % 2
                    }
                }.coerceIn(0, 5)
                val baseDroneSize = when (comp.id) {
                    "orbital" -> 160.0
                    "sniper", "hybrid" -> 152.0
                    "bulwark" -> 148.0
                    "medic" -> 144.0
                    "scout" -> 142.0
                    else -> 138.0
                }
                val fx0 = (frame * spriteSheet.width) / 6
                val fx1 = ((frame + 1) * spriteSheet.width) / 6
                val droneSize = ls(baseDroneSize * scaleFactor).roundToInt().coerceAtLeast(1)
                val dCx = compScreenX(comp.x)
                val dCy = compScreenY(comp.y + bob)
                drawOval(
                    color = Color.Black.copy(alpha = 0.34f * effectiveAlpha),
                    topLeft = Offset(dCx - ls(34.0 * scaleFactor), compScreenY(comp.y + 44.0 * scaleFactor)),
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
                val labelScreenY = compScreenY(labelY)
                textPaint.textAlign = Paint.Align.CENTER
                textPaint.isFakeBoldText = true
                textPaint.textSize = (9.0 * scaleFactor).toFloat() * s
                textPaint.color = labelColor
                nc.drawText(labelText, dCx, labelScreenY, textPaint)
                if (!isDown) {
                    val barW = 48.0 * scaleFactor
                    val barH = 4.5 * scaleFactor
                    val barTop = compScreenY(labelY + 4.0 * scaleFactor)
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
                val dCx = compScreenX(comp.x)
                val dCy = compScreenY(comp.y)
                drawCircle(
                    color = Color(comp.colorHex).copy(alpha = effectiveAlpha),
                    radius = ls(10.0 * scaleFactor),
                    center = Offset(dCx, dCy)
                )
                val labelY = comp.y - 16.0 * scaleFactor
                textPaint.textAlign = Paint.Align.CENTER
                textPaint.isFakeBoldText = false
                textPaint.textSize = (8.0 * scaleFactor).toFloat() * s
                textPaint.color = labelColor
                nc.drawText(labelText, dCx, compScreenY(labelY), textPaint)
                if (!isDown) {
                    val barW = 30.0 * scaleFactor
                    val barH = 3.5 * scaleFactor
                    val barTop = compScreenY(labelY + 3.0 * scaleFactor)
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
            }
        }

        // Back half of orbit ring (behind hero)
        if (isOrbit && positionedCompanions.isNotEmpty()) {
            val rxPx = ls(orbitRx * 0.92)
            val ryPx = ls(orbitRy * 0.92)
            val ocY = compScreenY(orbitCenterY)
            drawArc(
                color = ElectricCyan.copy(alpha = 0.22f),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(heroCx - rxPx, ocY - ryPx),
                size = Size(rxPx * 2f, ryPx * 2f),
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
                center = Offset(heroCx + ls(50.0), heroCy - ls(50.0))
            )
        }

        // Translucent 6-frame healing dome VFX layered over the hero so it visibly wraps them
        val healCellW = (healFxSheet.width / 6).coerceAtLeast(1)
        val healCellH = healFxSheet.height.coerceAtLeast(1)
        for (b in pools.bursts.items) {
            if (!b.active || (b.kind != "heal_hero" && b.kind != "heal")) continue
            val progress = clamp(1.0 - b.life / b.maxLife.coerceAtLeast(0.01), 0.0, 0.999)
            val col = (progress * 6.0).toInt().coerceIn(0, 5)
            val healX = if (b.kind == "heal_hero") heroCx else bx(b.x, b.y)
            val healY = if (b.kind == "heal_hero") heroCy else by(b.y)
            val bSize = ls(b.size).roundToInt().coerceAtLeast(1)
            drawImage(
                image = healFxSheet,
                srcOffset = IntOffset(col * healCellW, 0),
                srcSize = IntSize(healCellW, healCellH),
                dstOffset = IntOffset((healX - bSize / 2f).roundToInt(), (healY - bSize / 2f).roundToInt()),
                dstSize = IntSize(bSize, bSize),
                alpha = 0.88f,
                filterQuality = FilterQuality.Medium
            )
        }

        // Front half of orbit ring (in front of hero)
        if (isOrbit && positionedCompanions.isNotEmpty()) {
            val rxPx = ls(orbitRx * 0.92)
            val ryPx = ls(orbitRy * 0.92)
            val ocY = compScreenY(orbitCenterY)
            drawArc(
                color = ElectricCyan.copy(alpha = 0.30f),
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(heroCx - rxPx, ocY - ryPx),
                size = Size(rxPx * 2f, ryPx * 2f),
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
            val healX = compScreenX(tx)
            val healY = compScreenY(ty)
            drawImage(
                image = healFxSheet,
                srcOffset = IntOffset(col * healCellW, 0),
                srcSize = IntSize(healCellW, healCellH),
                dstOffset = IntOffset((healX - bSize / 2f).roundToInt(), (healY - bSize / 2f).roundToInt()),
                dstSize = IntSize(bSize, bSize),
                alpha = 0.88f,
                filterQuality = FilterQuality.Medium
            )
        }

        // Particles projected on the bridge road
        for (p in pools.particles.items) {
            if (!p.active) continue
            val alpha = clamp(p.life / p.maxLife, 0.0, 1.0).toFloat()
            val pSz = bs(p.size, p.y).coerceAtLeast(1.5f)
            drawRect(
                color = Color(p.colorHex).copy(alpha = alpha),
                topLeft = Offset(bx(p.x, p.y) - pSz / 2f, by(p.y) - pSz / 2f),
                size = Size(pSz, pSz)
            )
        }

        // Damage numbers projected above world targets
        for (d in pools.damageNumbers.items) {
            if (!d.active) continue
            val alpha = (clamp(d.life / 0.7, 0.0, 1.0) * 255).roundToInt()
            val pScale = proj.depthScale(d.y).coerceAtLeast(0.55f)
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.isFakeBoldText = d.scale > 1.05
            textPaint.textSize = (13.0 * d.scale).toFloat() * s * pScale
            textPaint.color = ((d.colorHex and 0x00FFFFFFL) or (alpha.toLong() shl 24)).toInt()
            nc.drawText(d.text, bx(d.x, d.y), by(d.y), textPaint)
        }

        // Callouts
        for (c in pools.callouts.items) {
            if (!c.active) continue
            val alpha = (clamp(c.life / 1.2, 0.0, 1.0) * 255).roundToInt()
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.isFakeBoldText = true
            textPaint.textSize = (16.0 * c.scale).toFloat() * s
            textPaint.color = ((c.colorHex and 0x00FFFFFFL) or (alpha.toLong() shl 24)).toInt()
            nc.drawText(c.text, bx(c.x, c.y), by(c.y), textPaint)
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

@Composable
private fun HudBadges(vm: GameViewModel, uiVersion: Long, modifier: Modifier = Modifier) {
    val s = remember(uiVersion) { vm.state }
    val run = s.run

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
    ) {
        if (run != null && run.active) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SCORE ${run.score}",
                    color = NeonCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = hudTextStyle(lineHeightSp = 13f, withShadow = true)
                )
                Text(
                    text = "×${String.format("%.1f", run.multiplier)}",
                    color = AcidLime,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    style = hudTextStyle(lineHeightSp = 13f, withShadow = true)
                )
                Text(
                    text = "K:${run.kills}",
                    color = BoneWhite,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    style = hudTextStyle(lineHeightSp = 12f)
                )
                Text(
                    text = "C:${run.gateChain}",
                    color = BoneWhite,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    style = hudTextStyle(lineHeightSp = 12f)
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HudInlinePill("LV ${s.hero.level}", BoneWhite, AshSlate)
                HudInlinePill("${s.progression.prestige.essence} ESS", AcidLime, AshSlate)
                if (run.weather != "none") {
                    HudInlinePill(run.weather.uppercase(), SoftRed, CrimsonRed)
                }
                if (s.hero.heatState != "Safe") {
                    HudInlinePill(
                        s.hero.heatState.uppercase(),
                        if (s.hero.heatState == "Meltdown") SoftRed else AcidLime,
                        if (s.hero.heatState == "Meltdown") CrimsonRed else AcidLime
                    )
                }
                run.chaos?.let {
                    HudInlinePill("C${it.level}", BrightViolet, NeonMagenta)
                }
                run.prophecy?.let {
                    val shortTag = when (it.def.id) {
                        "prop_boss" -> "BOSS"
                        "prop_swarm" -> "SWARM"
                        "prop_chaos" -> "CHAOS"
                        "prop_ruin" -> "RUIN"
                        else -> "OMEN"
                    }
                    HudInlinePill("$shortTag ${ceil(it.timer).toInt()}s", BrightViolet, SpectralViolet)
                }
            }
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "LV ${s.hero.level}",
                    color = NeonCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    style = hudTextStyle(lineHeightSp = 13f, withShadow = true)
                )
                Text(
                    text = "${s.progression.prestige.essence} ESS",
                    color = AcidLime,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    style = hudTextStyle(lineHeightSp = 13f, withShadow = true)
                )
                Text(
                    text = "${s.meta.totalRuns} RUNS",
                    color = BoneWhite,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    style = hudTextStyle(lineHeightSp = 12f)
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HudInlinePill("${s.world.sector} T${s.world.tier}", BoneWhite, AshSlate)
                HudInlinePill(s.world.worldState, NeonCyan, ElectricCyan)
                if (com.example.systems.MetaSystem.isWeatherUnlocked(s) && s.meta.selectedWeather != "none") {
                    HudInlinePill(s.meta.selectedWeather.uppercase(), SoftRed, CrimsonRed)
                }
                HudInlinePill(s.meta.variant, BrightViolet, SpectralViolet)
            }
        }
    }
}

@Composable
private fun HudInlinePill(
    text: String,
    textColor: Color = BoneWhite,
    borderColor: Color = AshSlate
) {
    Text(
        text = text,
        color = textColor,
        fontSize = 8.5.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        style = hudTextStyle(lineHeightSp = 10f),
        modifier = Modifier
            .background(Color(0xB3090C14), RoundedCornerShape(3.dp))
            .border(1.dp, borderColor.copy(alpha = 0.85f), RoundedCornerShape(3.dp))
            .padding(horizontal = 5.dp, vertical = 2.dp)
    )
}

@Composable
private fun TelemetryToggleChip(
    vm: GameViewModel,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val p = vm.pools
    val entityCount = p.enemies.activeCount + p.projectiles.activeCount + p.gates.activeCount + p.particles.activeCount

    Box(
        contentAlignment = Alignment.CenterEnd,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onToggle)
            .testTag("telemetry_toggle")
    ) {
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0xC00A0F14))
                .border(1.dp, TelemetryGreen.copy(alpha = 0.55f), RoundedCornerShape(3.dp))
                .padding(horizontal = 6.dp, vertical = 4.dp)
        ) {
            Text(
                text = "${vm.realFps} FPS ${if (expanded) "▾" else "▸"}",
                color = TelemetryGreen,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                style = hudTextStyle(lineHeightSp = 10.5f)
            )
            Text(
                text = "$entityCount ENT",
                color = MutedAsh,
                fontSize = 8.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                style = hudTextStyle(lineHeightSp = 9.5f)
            )
        }
    }
}

@Composable
private fun TelemetryDrawer(
    vm: GameViewModel,
    uiVersion: Long
) {
    val s = remember(uiVersion) { vm.state }
    val p = vm.pools
    val pHit = (p.projectiles.hitRate * 100).roundToInt()
    val eHit = (p.enemies.hitRate * 100).roundToInt()
    val gHit = (p.gates.hitRate * 100).roundToInt()

    Column(
        horizontalAlignment = Alignment.End,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(ObsidianPanel.copy(alpha = 0.92f))
            .border(1.dp, AshSlate, RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp)
    ) {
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
