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
import com.example.model.WORLD_STATES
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

    SectionHeader("Run Control")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        if (run != null && run.active) {
            val canEntropyBurst = run.entropy >= 50.0
            val burstDmg = (run.entropy * 2.0).roundToInt()
            KeyValRow("Score", run.score.toString())
            KeyValRow("Multiplier", "×${String.format("%.2f", run.multiplier)}")
            KeyValRow("Kills / Gate Chain", "${run.kills} / ${run.gateChain}")
            KeyValRow("Weather", run.weather.uppercase())
            KeyValRow("Entropy", "${run.entropy.roundToInt()}/100 (Burst ready at ≥50 -> $burstDmg AoE dmg)")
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
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (c in CHAOS_LEVELS) {
                CyberButton(
                    text = "C${c.level} ${c.name}",
                    tone = if (s.meta.chaosLevel == c.level) ButtonTone.GREEN else ButtonTone.DEFAULT
                ) { vm.setChaosLevel(c.level) }
            }
        }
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

    SectionHeader("Optional Rewarded Ad (Parody)")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        CyberButton(
            text = "▶ OPTIONAL REWARDED AD (0s, NO TRACKING, JUST DOPAMINE)",
            tone = ButtonTone.GOLD,
            modifier = Modifier.fillMaxWidth().testTag("rewarded_ad_button")
        ) { vm.triggerRewardedAd() }
        MiniNote("Grants a 30s 3× damage + 2× fire rate buff, full heal, and resets weapon Heat to 0%.")
    }

    SectionHeader("Anomalies, Prophecies & Modifiers")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        val anomaliesText = run?.anomalies?.joinToString(", ") { "${it.name} (${it.desc})" }?.ifEmpty { "none" } ?: "none"
        val prophecyText = run?.prophecy?.let { "${it.def.name} (${ceil(it.timer).toInt()}s) — ${it.def.desc}" } ?: "none"
        val modifiersText = run?.modifiers?.joinToString(", ") { "${it.name} (${it.desc})" }?.ifEmpty { "none" } ?: "none"
        MiniNote("Anomalies: $anomaliesText")
        MiniNote("Prophecy: $prophecyText")
        MiniNote("Modifiers: $modifiersText")
    }

    SectionHeader("Chaos Patrons (+30% Elemental Bias)")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (p in CHAOS_PATRONS) {
                CyberButton(
                    text = "${p.name} (+30% ${p.elem})",
                    tone = if (s.hero.patronElem == p.elem) ButtonTone.GREEN else ButtonTone.DEFAULT
                ) { vm.selectPatron(p.id) }
            }
        }
        val activePatron = CHAOS_PATRONS.find { it.elem == s.hero.patronElem }
        Text(
            text = if (activePatron != null) "ACTIVE: ${activePatron.name} (${activePatron.desc})" else "No patron pledged",
            color = BrightViolet,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }

    SectionHeader("World State Matrix")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (ws in WORLD_STATES) {
                PillBadge(ws.uppercase(), status = if (s.world.worldState == ws) true else null)
            }
        }
    }
}
