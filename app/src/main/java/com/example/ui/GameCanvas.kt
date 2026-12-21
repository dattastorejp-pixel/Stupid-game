package com.example.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.activity.compose.BackHandler
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.engine.clamp
import com.example.systems.LOGICAL_H
import com.example.systems.LOGICAL_W
import com.example.ui.theme.BorderBright
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.DeepSpace
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.SoftRed
import com.example.ui.theme.TabBg
import com.example.ui.theme.TelemetryGreen
import com.example.ui.theme.VoidBlack
import com.example.viewmodel.GameViewModel
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun ArcadeArenaScreen(vm: GameViewModel) {
    val renderTick by vm.renderTick.collectAsStateWithLifecycle()
    val uiVer by vm.uiVersion.collectAsStateWithLifecycle()
    val drawerOpen by vm.drawerOpen.collectAsStateWithLifecycle()

    BackHandler(enabled = !drawerOpen) {
        vm.returnToMainMenu()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
    ) {
        ArcadeCanvas(
            vm = vm,
            renderTick = renderTick,
            modifier = Modifier.fillMaxSize()
        )

        // Top HUD + Telemetry overlay
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            HudBadges(vm = vm, uiVersion = uiVer, modifier = Modifier.weight(1f))
            TelemetryPanel(vm = vm, uiVersion = uiVer)
        }

        // Bottom-left MENU button & Bottom-right ALL SYSTEMS DRAWER toggle
        if (!drawerOpen) {
            Button(
                onClick = { vm.returnToMainMenu() },
                shape = RoundedCornerShape(4.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TabBg,
                    contentColor = NeonCyan
                ),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .navigationBarsPadding()
                    .padding(10.dp)
                    .border(1.dp, BorderBright, RoundedCornerShape(4.dp))
                    .testTag("game_menu_button")
            ) {
                Text(
                    text = "◂ ${stringResource(R.string.menu_back_btn)}",
                    style = MaterialTheme.typography.labelMedium
                )
            }

            Button(
                onClick = { vm.toggleDrawer() },
                shape = RoundedCornerShape(4.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TabBg,
                    contentColor = NeonCyan
                ),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(10.dp)
                    .border(1.dp, BorderBright, RoundedCornerShape(4.dp))
                    .testTag("drawer_toggle_button")
            ) {
                Text(
                    text = "▤ ${stringResource(R.string.drawer_toggle)}",
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
private fun ArcadeCanvas(
    vm: GameViewModel,
    renderTick: Long,
    modifier: Modifier = Modifier
) {
    val textPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.MONOSPACE
        }
    }

    Canvas(
        modifier = modifier
            .testTag("game_canvas")
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val w = size.width.toDouble()
                    val h = size.height.toDouble()
                    val s = min(w / LOGICAL_W, h / LOGICAL_H).coerceAtLeast(0.01)
                    val ox = (w - LOGICAL_W * s) / 2.0
                    val oy = (h - LOGICAL_H * s) / 2.0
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
                        val oy = (h - LOGICAL_H * s) / 2.0
                        vm.onCanvasDown((offset.x - ox) / s, (offset.y - oy) / s)
                    },
                    onDrag = { change, _ ->
                        val w = size.width.toDouble()
                        val h = size.height.toDouble()
                        val s = min(w / LOGICAL_W, h / LOGICAL_H).coerceAtLeast(0.01)
                        val ox = (w - LOGICAL_W * s) / 2.0
                        val oy = (h - LOGICAL_H * s) / 2.0
                        vm.onCanvasMove((change.position.x - ox) / s, (change.position.y - oy) / s)
                    },
                    onDragEnd = { vm.onCanvasUp() },
                    onDragCancel = { vm.onCanvasUp() }
                )
            }
    ) {
        // Read renderTick so DrawScope invalidates every frame
        @Suppress("UNUSED_VARIABLE")
        val frame = renderTick

        drawRect(VoidBlack)

        val cw = size.width
        val ch = size.height
        val s = min(cw / LOGICAL_W.toFloat(), ch / LOGICAL_H.toFloat())
        val ox = (cw - LOGICAL_W.toFloat() * s) / 2f
        val oy = (ch - LOGICAL_H.toFloat() * s) / 2f

        fun lx(v: Double) = ox + v.toFloat() * s
        fun ly(v: Double) = oy + v.toFloat() * s
        fun ls(v: Double) = v.toFloat() * s

        // Arena backdrop
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(DeepSpace, Color(0xFF04060C)),
                startY = oy,
                endY = oy + LOGICAL_H.toFloat() * s
            ),
            topLeft = Offset(ox, oy),
            size = Size(LOGICAL_W.toFloat() * s, LOGICAL_H.toFloat() * s)
        )

        val state = vm.state
        val run = state.run
        val scroll = if (run != null && run.active) (run.distance % 80.0) else ((System.currentTimeMillis() / 20.0) % 80.0)

        var gy = -80.0 + scroll
        while (gy < LOGICAL_H) {
            if (gy >= 0.0) {
                drawLine(
                    color = Color(0x263C78B4),
                    start = Offset(lx(0.0), ly(gy)),
                    end = Offset(lx(LOGICAL_W), ly(gy)),
                    strokeWidth = 1f
                )
            }
            gy += 80.0
        }
        var gx = 120.0
        while (gx < LOGICAL_W) {
            drawLine(
                color = Color(0x1F50A0FF),
                start = Offset(lx(gx), ly(0.0)),
                end = Offset(lx(gx), ly(LOGICAL_H)),
                strokeWidth = 1f
            )
            gx += 120.0
        }

        val nc = drawContext.canvas.nativeCanvas

        if (run == null || !run.active) {
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.isFakeBoldText = true
            textPaint.textSize = 28f * s
            textPaint.color = 0xFF88CCFF.toInt()
            nc.drawText("ADS GAME: OVERWORLDLY COMPLICATED", lx(LOGICAL_W / 2.0), ly(240.0), textPaint)

            textPaint.isFakeBoldText = false
            textPaint.textSize = 16f * s
            textPaint.color = 0xFF77AACC.toInt()
            nc.drawText("TAP ANYWHERE TO START THE RUN", lx(LOGICAL_W / 2.0), ly(290.0), textPaint)

            textPaint.textSize = 12f * s
            textPaint.color = 0xFF667788.toInt()
            nc.drawText("Drag to steer · Auto-fire is on · Drag aims manually", lx(LOGICAL_W / 2.0), ly(330.0), textPaint)
            nc.drawText("Open ALL SYSTEMS DRAWER (bottom-right) for everything else", lx(LOGICAL_W / 2.0), ly(350.0), textPaint)

            textPaint.color = 0xFF88FF88.toInt()
            nc.drawText(
                "Level ${state.hero.level} · ${state.progression.prestige.essence} Essence · ${state.meta.totalRuns} runs",
                lx(LOGICAL_W / 2.0),
                ly(400.0),
                textPaint
            )
            return@Canvas
        }

        when (run.weather) {
            "acid" -> drawRect(Color(0x0D50B43C), Offset(ox, oy), Size(LOGICAL_W.toFloat() * s, LOGICAL_H.toFloat() * s))
            "emp" -> drawRect(Color(0x0D5078FF), Offset(ox, oy), Size(LOGICAL_W.toFloat() * s, LOGICAL_H.toFloat() * s))
            "blackout" -> drawRect(Color(0x0AFF3C3C), Offset(ox, oy), Size(LOGICAL_W.toFloat() * s, LOGICAL_H.toFloat() * s))
        }

        val pools = vm.pools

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

        // Enemies
        for (e in pools.enemies.items) {
            if (!e.active) continue
            val eColor = Color(e.colorHex)
            val topLeft = Offset(lx(e.x - e.w / 2.0), ly(e.y - e.h / 2.0))
            val eSize = Size(ls(e.w), ls(e.h))
            drawRect(eColor.copy(alpha = 0.85f), topLeft, eSize)

            if (e.barrier > 0.0) {
                drawCircle(
                    color = Color(0xFF66CCFF),
                    radius = ls(e.w / 2.0 + 6.0),
                    center = Offset(lx(e.x), ly(e.y)),
                    style = Stroke(width = 2f * s)
                )
            }
            if (e.isBoss) {
                drawRect(
                    color = Color(0xFFFF00FF),
                    topLeft = Offset(lx(e.x - e.w / 2.0 - 4.0), ly(e.y - e.h / 2.0 - 4.0)),
                    size = Size(ls(e.w + 8.0), ls(e.h + 8.0)),
                    style = Stroke(width = 3f * s)
                )
                drawRect(
                    color = Color(0x99000000),
                    topLeft = Offset(lx(e.x - 50.0), ly(e.y - e.h / 2.0 - 18.0)),
                    size = Size(ls(100.0), ls(6.0))
                )
                val hpRatio = clamp(e.hp / e.maxHp, 0.0, 1.0)
                drawRect(
                    color = if (e.phase == 2) Color(0xFFFF6666) else Color(0xFFFFFF66),
                    topLeft = Offset(lx(e.x - 50.0), ly(e.y - e.h / 2.0 - 18.0)),
                    size = Size(ls(100.0 * hpRatio), ls(6.0))
                )
                textPaint.textAlign = Paint.Align.CENTER
                textPaint.isFakeBoldText = false
                textPaint.textSize = 10f * s
                textPaint.color = 0xFFFFFFFF.toInt()
                nc.drawText(e.eliteName, lx(e.x), ly(e.y - e.h / 2.0 - 24.0), textPaint)
            } else if (e.eliteName.isNotEmpty()) {
                textPaint.textAlign = Paint.Align.CENTER
                textPaint.isFakeBoldText = false
                textPaint.textSize = 9f * s
                textPaint.color = 0xFFFFFFFF.toInt()
                nc.drawText(e.eliteName, lx(e.x), ly(e.y - e.h / 2.0 - 6.0), textPaint)
            }

            if (e.burn > 0.0) drawRect(Color(0xFFFF6666), Offset(lx(e.x - 6.0), ly(e.y - e.h / 2.0 - 8.0)), Size(ls(4.0), ls(4.0)))
            if (e.freeze > 0.0) drawRect(Color(0xFF66FFFF), Offset(lx(e.x - 2.0), ly(e.y - e.h / 2.0 - 8.0)), Size(ls(4.0), ls(4.0)))
            if (e.stun > 0.0) drawRect(Color(0xFFFFFF66), Offset(lx(e.x + 2.0), ly(e.y - e.h / 2.0 - 8.0)), Size(ls(4.0), ls(4.0)))
        }

        // Projectiles
        for (p in pools.projectiles.items) {
            if (!p.active) continue
            val pc = Color(p.colorHex)
            drawCircle(pc, radius = ls(p.radius), center = Offset(lx(p.x), ly(p.y)))
            drawLine(
                color = pc.copy(alpha = 0.4f),
                start = Offset(lx(p.x), ly(p.y)),
                end = Offset(lx(p.x - p.vx * 0.02), ly(p.y - p.vy * 0.02)),
                strokeWidth = 1.5f * s
            )
        }

        // Active companions
        for (uidStr in state.companions.active) {
            val comp = state.companions.roster.find { it.uid == uidStr } ?: continue
            if (!comp.hasPos) continue
            drawCircle(Color(comp.colorHex), radius = ls(10.0), center = Offset(lx(comp.x), ly(comp.y)))
            textPaint.textAlign = Paint.Align.CENTER
            textPaint.isFakeBoldText = false
            textPaint.textSize = 8f * s
            textPaint.color = 0xFFFFFFFF.toInt()
            nc.drawText(comp.name, lx(comp.x), ly(comp.y - 14.0), textPaint)
        }

        // Hero ship
        val shipPath = Path().apply {
            moveTo(lx(run.heroX), ly(500.0))
            lineTo(lx(run.heroX - 18.0), ly(536.0))
            lineTo(lx(run.heroX + 18.0), ly(536.0))
            close()
        }
        drawPath(shipPath, color = ElectricCyan)
        drawCircle(Color.White, radius = ls(5.0), center = Offset(lx(run.heroX), ly(516.0)))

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
            textPaint.isFakeBoldText = false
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

        // Canvas Run Bars (bottom-left of arena so they never collide with top HUD)
        val barY = 552.0
        drawRect(Color(0x88000000), Offset(lx(20.0), ly(barY)), Size(ls(220.0), ls(14.0)))
        val hpFrac = clamp(run.hp / run.stats.maxHp, 0.0, 1.0)
        drawRect(Color(0xFF44FF88), Offset(lx(20.0), ly(barY)), Size(ls(220.0 * hpFrac), ls(14.0)))
        drawRect(Color(0xFF22AA66), Offset(lx(20.0), ly(barY)), Size(ls(220.0), ls(14.0)), style = Stroke(1f * s))
        textPaint.textAlign = Paint.Align.LEFT
        textPaint.isFakeBoldText = false
        textPaint.textSize = 10f * s
        textPaint.color = 0xFFFFFFFF.toInt()
        nc.drawText("HP ${kotlin.math.ceil(run.hp).toInt()}/${run.stats.maxHp.roundToInt()}", lx(26.0), ly(barY + 11.0), textPaint)

        val heat = state.hero.heat
        val heatColor = when {
            heat >= 150.0 -> Color(0xFFFF4444)
            heat >= 100.0 -> Color(0xFFFFCC66)
            else -> Color(0xFF66CCFF)
        }
        drawRect(Color(0x88000000), Offset(lx(20.0), ly(barY + 18.0)), Size(ls(220.0), ls(10.0)))
        drawRect(heatColor, Offset(lx(20.0), ly(barY + 18.0)), Size(ls(220.0 * clamp(heat / 150.0, 0.0, 1.0)), ls(10.0)))
        drawRect(Color(0xFF223344), Offset(lx(20.0), ly(barY + 18.0)), Size(ls(220.0), ls(10.0)), style = Stroke(1f * s))
        textPaint.textSize = 8.5f * s
        nc.drawText("HEAT ${heat.roundToInt()} · ${state.hero.heatState}", lx(26.0), ly(barY + 26.5), textPaint)

        val bwRatio = clamp(state.hero.bandwidthUsed / state.hero.bandwidth.coerceAtLeast(1.0), 0.0, 1.0)
        drawRect(Color(0x88000000), Offset(lx(20.0), ly(barY + 31.0)), Size(ls(220.0), ls(7.0)))
        drawRect(
            if (state.hero.bandwidthUsed > state.hero.bandwidth) CrimsonRed else NeonCyan,
            Offset(lx(20.0), ly(barY + 31.0)),
            Size(ls(220.0 * bwRatio), ls(7.0))
        )
        drawRect(Color(0xFF223344), Offset(lx(20.0), ly(barY + 31.0)), Size(ls(220.0), ls(7.0)), style = Stroke(1f * s))

        textPaint.textAlign = Paint.Align.LEFT
        textPaint.textSize = 10f * s
        textPaint.color = 0xFFAA66FF.toInt()
        nc.drawText("ENTROPY ${run.entropy.roundToInt()}/100", lx(260.0), ly(barY + 24.0), textPaint)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HudBadges(vm: GameViewModel, uiVersion: Long, modifier: Modifier = Modifier) {
    @Suppress("UNUSED_VARIABLE")
    val v = uiVersion
    val s = vm.state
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
                HudBadge(
                    run.weather.uppercase(),
                    if (run.weather != "none") Color(0xFFAA3333) else BorderBright,
                    if (run.weather != "none") SoftRed else Color(0xFFCCFFEE)
                )
                HudBadge("LV ${s.hero.level}")
                HudBadge("${s.progression.prestige.essence} ESSENCE")
                if (s.hero.heatState != "Safe") {
                    HudBadge(
                        s.hero.heatState.uppercase(),
                        if (s.hero.heatState == "Meltdown") Color(0xFFAA3333) else Color(0xFF22AA66),
                        if (s.hero.heatState == "Meltdown") SoftRed else NeonGreen
                    )
                }
            }
            if (run.chaos != null || run.prophecy != null) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    run.chaos?.let {
                        HudBadge("CHAOS ${it.level}: ${it.name}", NeonMagenta, NeonMagenta)
                    }
                    run.prophecy?.let {
                        HudBadge("${it.def.name} (${kotlin.math.ceil(it.timer).toInt()}s)", Color(0xFFAA8844), Color(0xFFFFCC88))
                    }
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
    borderColor: Color = Color(0xFF2A4A6A),
    textColor: Color = Color(0xFFCCFFEE)
) {
    Text(
        text = text,
        color = textColor,
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier
            .background(Color(0xCC08101C), RoundedCornerShape(3.dp))
            .border(1.dp, borderColor, RoundedCornerShape(3.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

@Composable
private fun TelemetryPanel(vm: GameViewModel, uiVersion: Long) {
    @Suppress("UNUSED_VARIABLE")
    val v = uiVersion
    val s = vm.state
    val p = vm.pools
    val entityCount = p.enemies.activeCount + p.projectiles.activeCount + p.gates.activeCount + p.particles.activeCount
    val pHit = (p.projectiles.hitRate * 100).roundToInt()
    val eHit = (p.enemies.hitRate * 100).roundToInt()
    val gHit = (p.gates.hitRate * 100).roundToInt()

    Column(horizontalAlignment = Alignment.End) {
        Text("FPS: 240 (DELUSIONAL)", color = NeonMagenta, fontSize = 9.sp, lineHeight = 12.sp)
        Text("REAL FPS: ${vm.realFps}", color = TelemetryGreen, fontSize = 9.sp, lineHeight = 12.sp)
        Text("THERMAL: LIQUID NITROGEN", color = TelemetryGreen, fontSize = 9.sp, lineHeight = 12.sp)
        Text("ACTIVE SYSTEMS: ALL OF THEM", color = TelemetryGreen, fontSize = 9.sp, lineHeight = 12.sp)
        Text("ENTITIES: $entityCount", color = TelemetryGreen, fontSize = 9.sp, lineHeight = 12.sp)
        Text("POOL HIT: P$pHit% E$eHit% G$gHit%", color = TelemetryGreen, fontSize = 9.sp, lineHeight = 12.sp)
        Text(
            "RUN: ${if (s.run?.active == true) "ACTIVE" else "IDLE"}",
            color = TelemetryGreen,
            fontSize = 9.sp,
            lineHeight = 12.sp
        )
    }
}
