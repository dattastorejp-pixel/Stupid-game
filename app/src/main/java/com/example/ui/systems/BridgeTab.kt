package com.example.ui.systems

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.CHAOS_LEVELS
import com.example.model.CHAOS_PATRONS
import com.example.model.WORLD_STATES
import com.example.ui.components.ButtonTone
import com.example.ui.components.CyberButton
import com.example.ui.components.KeyValRow
import com.example.ui.components.MiniNote
import com.example.ui.components.PillBadge
import com.example.ui.components.SectionHeader
import com.example.viewmodel.GameViewModel
import kotlin.math.ceil
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BridgeTabContent(vm: GameViewModel, refreshVersion: Long = 0L) {
    val s = remember(refreshVersion) { vm.state }
    val run = s.run

    SectionHeader("Run Control")
    if (run != null && run.active) {
        KeyValRow("Score", run.score.toString())
        KeyValRow("Multiplier", "×${String.format("%.2f", run.multiplier)}")
        KeyValRow("Kills", run.kills.toString())
        KeyValRow("Gate Chain", run.gateChain.toString())
        KeyValRow("Weather", run.weather)
        KeyValRow("Entropy", "${run.entropy.roundToInt()}/100")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            CyberButton("END RUN", tone = ButtonTone.RED, modifier = Modifier.testTag("end_run_button")) {
                vm.endRun()
            }
            CyberButton("WEAPONIZE ENTROPY", modifier = Modifier.testTag("weaponize_entropy_button")) {
                vm.weaponizeEntropy()
            }
        }
    } else {
        CyberButton("▶ START RUN", tone = ButtonTone.GREEN, modifier = Modifier.testTag("start_run_button")) {
            vm.startRun()
        }
    }

    SectionHeader("Chaos System (Pre-Run)")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (c in CHAOS_LEVELS) {
            CyberButton(
                text = "C${c.level} ${c.name}",
                tone = if (s.meta.chaosLevel == c.level) ButtonTone.GREEN else ButtonTone.DEFAULT
            ) { vm.setChaosLevel(c.level) }
        }
    }
    MiniNote(CHAOS_LEVELS.getOrNull(s.meta.chaosLevel)?.desc.orEmpty())

    SectionHeader("Optional Rewarded Ad (Parody)")
    CyberButton(
        text = "▶ OPTIONAL REWARDED AD (0s, NO TRACKING, JUST DOPAMINE)",
        tone = ButtonTone.GOLD,
        modifier = Modifier.testTag("rewarded_ad_button")
    ) { vm.triggerRewardedAd() }
    MiniNote("Grants a 30s 3× damage + full heal + 2× fire rate buff.")

    SectionHeader("Anomalies / Prophecies")
    MiniNote("Anomalies: ${run?.anomalies?.joinToString(", ") { it.name }?.ifEmpty { "none" } ?: "none"}")
    MiniNote("Prophecy: ${run?.prophecy?.let { "${it.def.name} (${ceil(it.timer).toInt()}s)" } ?: "none"}")
    MiniNote("Modifiers: ${run?.modifiers?.joinToString(", ") { it.name }?.ifEmpty { "none" } ?: "none"}")

    SectionHeader("Chaos Patrons")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (p in CHAOS_PATRONS) {
            CyberButton(
                text = p.name,
                tone = if (s.hero.patronElem == p.elem) ButtonTone.GREEN else ButtonTone.DEFAULT
            ) { vm.selectPatron(p.id) }
        }
    }
    MiniNote("Current patron elem: ${s.hero.patronElem ?: "none"}")

    SectionHeader("World State Matrix")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (ws in WORLD_STATES) {
            PillBadge(ws, status = if (s.world.worldState == ws) true else null)
        }
    }
}
