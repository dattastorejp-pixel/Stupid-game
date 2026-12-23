package com.example.ui.systems

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CHAOS_LEVELS
import com.example.model.CHAOS_PATRONS
import com.example.model.WEATHERS
import com.example.model.WORLD_STAGE_DEFS
import com.example.model.worldStageDef
import com.example.systems.MetaSystem
import com.example.ui.components.ButtonTone
import com.example.ui.components.CyberButton
import com.example.ui.components.KeyValRow
import com.example.ui.components.MiniNote
import com.example.ui.components.PillBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.VoidPanelCard
import com.example.ui.theme.AcidLime
import com.example.ui.theme.BrightViolet
import com.example.viewmodel.GameViewModel
import kotlin.math.ceil
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BridgeTabContent(vm: GameViewModel, refreshVersion: Long = 0L) {
    val s = remember(refreshVersion) { vm.state }
    val run = s.run
    val activeRun = run?.takeIf { it.active }
    val prestiges = MetaSystem.totalPrestiges(s)
    val chaosUnlocked = MetaSystem.isChaosSystemUnlocked(s)
    val weatherUnlocked = MetaSystem.isWeatherUnlocked(s)
    val patronUnlocked = MetaSystem.isPatronUnlocked(s)

    SectionHeader("Run Control")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        if (activeRun != null) {
            val canEntropyBurst = activeRun.entropy >= 50.0
            val burstDmg = (activeRun.entropy * 2.0).roundToInt()
            KeyValRow("Score", activeRun.score.toString())
            KeyValRow("Multiplier", "×${String.format("%.2f", activeRun.multiplier)}")
            KeyValRow("Kills / Gate Chain", "${activeRun.kills} / ${activeRun.gateChain}")
            KeyValRow("Weather", activeRun.weather.uppercase())
            KeyValRow("Entropy", "${activeRun.entropy.roundToInt()}/100 (Burst ready at ≥50 -> $burstDmg AoE dmg)")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CyberButton("END RUN", tone = ButtonTone.RED, modifier = Modifier.testTag("end_run_button")) {
                    vm.endRun()
                }
                CyberButton(
                    text = if (canEntropyBurst) "WEAPONIZE ENTROPY ($burstDmg DMG)" else "ENTROPY < 50",
                    tone = ButtonTone.GOLD,
                    enabled = canEntropyBurst,
                    modifier = Modifier.testTag("weaponize_entropy_button")
                ) {
                    vm.weaponizeEntropy()
                }
            }
        } else {
            MiniNote("No active run. Launch into the corridor to start collecting RAW, XP, and Gates.")
            CyberButton("▶ START RUN", tone = ButtonTone.GREEN, modifier = Modifier.fillMaxWidth().testTag("start_run_button")) {
                vm.menuStartGame()
            }
        }
    }

    SectionHeader("Chaos System (Pre-Run)")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        if (!chaosUnlocked) {
            PillBadge("LOCKED · $prestiges/${MetaSystem.CHAOS_UNLOCK_PRESTIGES} PRESTIGE", status = false)
            MiniNote("Complete 1 prestige to unlock Chaos Levels (+25% score multiplier per level).")
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (c in CHAOS_LEVELS) {
                CyberButton(
                    text = "C${c.level} ${c.name}",
                    tone = if (chaosUnlocked && s.meta.chaosLevel == c.level) ButtonTone.GREEN else ButtonTone.DEFAULT,
                    enabled = chaosUnlocked
                ) { vm.setChaosLevel(c.level) }
            }
        }
        if (chaosUnlocked) {
            val activeChaos = CHAOS_LEVELS.getOrNull(s.meta.chaosLevel)
            if (activeChaos != null) {
                Text(
                    "C${activeChaos.level} ${activeChaos.name} · +${activeChaos.level * 25}% run score multiplier",
                    color = AcidLime,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                MiniNote(activeChaos.desc)
            }
        }
    }

    SectionHeader("Optional Rewarded Ad (Parody)")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        CyberButton(
            text = "▶ OPTIONAL REWARDED AD (0s, NO TRACKING, JUST DOPAMINE)",
            tone = ButtonTone.GOLD,
            modifier = Modifier.fillMaxWidth().testTag("rewarded_ad_button")
        ) { vm.triggerRewardedAd() }
        MiniNote("Grants a 30s 3× damage + 2× fire rate buff, full heal, and resets weapon Heat to 0%.")
    }

    SectionHeader("Weather, Anomalies, Prophecies & Modifiers")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        if (!weatherUnlocked) {
            PillBadge("WEATHER LOCKED · $prestiges/${MetaSystem.WEATHER_UNLOCK_PRESTIGES} PRESTIGES", status = false)
            MiniNote("Complete 3 prestiges to unlock Weather selection.")
        }
        val selectedWeatherId = if (weatherUnlocked) (activeRun?.weather ?: s.meta.selectedWeather) else "none"
        val selectedWeatherDef = WEATHERS.find { it.id == selectedWeatherId } ?: WEATHERS.first()
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (w in WEATHERS) {
                CyberButton(
                    text = w.name,
                    tone = if (weatherUnlocked && selectedWeatherId == w.id) ButtonTone.GREEN else ButtonTone.DEFAULT,
                    enabled = weatherUnlocked,
                    modifier = Modifier.testTag("weather_btn_${w.id}")
                ) { vm.setWeather(w.id) }
            }
        }
        if (weatherUnlocked) {
            Text(
                text = "${selectedWeatherDef.name}: ${selectedWeatherDef.desc}",
                color = AcidLime,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val chaosInfo = activeRun?.chaos
            if (chaosInfo != null && chaosInfo.level > 0) {
                PillBadge(
                    text = "CHAOS C${chaosInfo.level} · +${chaosInfo.level * 25}% MULT · +${String.format("%.1f", chaosInfo.level * 0.6)} ENT/s",
                    status = true
                )
            }
            val prop = activeRun?.prophecy
            if (prop != null) {
                PillBadge("OMEN: ${prop.def.name} (${ceil(prop.timer).toInt()}s)", status = false)
            }
        }
        if (activeRun != null && activeRun.anomalies.isNotEmpty()) {
            MiniNote("Active Anomalies:")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (a in activeRun.anomalies) {
                    PillBadge(a.name.uppercase(), status = true)
                }
            }
        } else {
            MiniNote("Anomalies: none active")
        }
        if (activeRun != null && activeRun.modifiers.isNotEmpty()) {
            MiniNote("Modifiers: ${activeRun.modifiers.joinToString(", ") { "${it.name} (${it.desc})" }}")
        } else {
            MiniNote("Modifiers: none active")
        }
        val activeProphecy = activeRun?.prophecy
        if (activeProphecy == null) {
            MiniNote("Prophecy: scanning bridge horizon...")
        } else {
            MiniNote("Omen Effect: ${activeProphecy.def.desc}")
        }
    }

    SectionHeader("Chaos Patrons (+30% Elemental Bias)")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        if (!patronUnlocked) {
            PillBadge("LOCKED · $prestiges/${MetaSystem.PATRON_UNLOCK_PRESTIGES} PRESTIGES", status = false)
            MiniNote("Complete 5 prestiges to unlock Chaos Patrons (+30% Elemental Bias).")
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (p in CHAOS_PATRONS) {
                CyberButton(
                    text = "${p.name} (+30% ${p.elem})",
                    tone = if (patronUnlocked && s.hero.patronElem == p.elem) ButtonTone.GREEN else ButtonTone.DEFAULT,
                    enabled = patronUnlocked
                ) { vm.selectPatron(p.id) }
            }
        }
        if (patronUnlocked) {
            val activePatron = CHAOS_PATRONS.find { it.elem == s.hero.patronElem }
            Text(
                text = if (activePatron != null) "ACTIVE: ${activePatron.name} (${activePatron.desc})" else "No patron pledged",
                color = BrightViolet,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }

    SectionHeader("World State Matrix")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        val activeStage = worldStageDef(s.world.worldState)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (ws in WORLD_STAGE_DEFS) {
                CyberButton(
                    text = ws.name.uppercase(),
                    tone = if (s.world.worldState == ws.id) ButtonTone.GREEN else ButtonTone.DEFAULT,
                    modifier = Modifier.testTag("world_stage_btn_${ws.id}")
                ) { vm.setWorldState(ws.id) }
            }
            CyberButton(
                text = if (s.world.worldStateLocked) "🔒 LOCKED" else "⟳ AUTO SHIFT",
                tone = if (s.world.worldStateLocked) ButtonTone.GOLD else ButtonTone.DEFAULT,
                modifier = Modifier.testTag("world_stage_auto_btn")
            ) { vm.toggleWorldStateAuto() }
        }
        Text(
            text = "${activeStage.name.uppercase()}: ${activeStage.desc}",
            color = AcidLime,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
