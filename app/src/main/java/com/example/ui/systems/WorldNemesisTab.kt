package com.example.ui.systems

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.SECTORS
import com.example.model.WORLD_STAGE_DEFS
import com.example.model.worldStageDef
import com.example.ui.components.ButtonTone
import com.example.ui.components.CyberButton
import com.example.ui.components.KeyValRow
import com.example.ui.components.MiniNote
import com.example.ui.components.PillBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.VoidPanelCard
import com.example.ui.theme.AcidLime
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.BorderBlue
import com.example.ui.theme.BrightViolet
import com.example.ui.theme.MutedTeal
import com.example.ui.theme.PanelBg
import com.example.viewmodel.GameViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorldTabContent(vm: GameViewModel, refreshVersion: Long) {
    val s = remember(refreshVersion) { vm.state }
    val w = s.world
    val activeSector = SECTORS.find { it.id == w.sector }

    SectionHeader("Sector & Ecology")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (sec in SECTORS) {
                CyberButton(
                    text = "${sec.name} (${sec.elemBias})",
                    tone = if (w.sector == sec.id) ButtonTone.GREEN else ButtonTone.DEFAULT
                ) { vm.setSector(sec.id) }
            }
        }
        if (activeSector != null) {
            Text("${activeSector.name} · Element Bias: ${activeSector.elemBias.uppercase()}", color = AcidLime, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            MiniNote("${activeSector.desc} Switching sector resets ecology to 100.")
        }
        KeyValRow("World Tier", "Tier ${w.tier} / 3 (×${String.format("%.1f", 1.0 + (w.tier - 1) * 0.5)} scaling)")
        KeyValRow("Day Time", "${String.format("%.1f", w.dayTime * 24)}h")
        val stageDef = worldStageDef(w.worldState)
        KeyValRow("World Stage", "${stageDef.name.uppercase()} (${if (w.worldStateLocked) "LOCKED" else "AUTO"})")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (ws in WORLD_STAGE_DEFS) {
                CyberButton(
                    text = ws.name.uppercase(),
                    tone = if (w.worldState == ws.id) ButtonTone.GREEN else ButtonTone.DEFAULT
                ) { vm.setWorldState(ws.id) }
            }
            CyberButton(
                text = if (w.worldStateLocked) "🔒 LOCKED" else "⟳ AUTO",
                tone = if (w.worldStateLocked) ButtonTone.GOLD else ButtonTone.DEFAULT
            ) { vm.toggleWorldStateAuto() }
        }
        MiniNote(stageDef.desc)
        KeyValRow("Ecology Health", "${w.ecology.health.roundToInt()}/100 (Collapses at 0 -> +1 Collapse, +2 ESS)")
    }

    SectionHeader("Named Nemesis")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        val nem = w.nemesis
        if (nem != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(nem.name, color = BoneWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                PillBadge("LV ${nem.level} · +3 ESS BOUNTY", status = false)
            }
            MiniNote("Spawn Cause: ${nem.cause} · Kills scored: ${nem.killCount}")
            MiniNote("Stats: ${nem.stats.entries.joinToString(", ") { "${it.key}:${it.value}" }}")
        } else {
            MiniNote("No active Nemesis. Dying during a run creates a Nemesis carrying your stats; defeating it awards +3 Essence.")
        }
    }

    SectionHeader("Factions & Reputation (-100 to +100)")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        for ((k, v) in w.factions) {
            KeyValRow(k.replaceFirstChar { it.uppercase() }, v.roundToInt().toString())
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            CyberButton("+5 Syndicate") { vm.changeFaction("syndicate") }
            CyberButton("+5 Collective") { vm.changeFaction("collective") }
            CyberButton("+5 Cabal") { vm.changeFaction("cabal") }
        }
    }

    SectionHeader("Bounties & Bestiary")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        Text("ACTIVE BOUNTIES", color = BrightViolet, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        if (w.bounties.isEmpty()) {
            MiniNote("No active bounties right now — new contracts appear automatically during runs.")
        } else {
            for (b in w.bounties) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PanelBg, RoundedCornerShape(4.dp))
                        .border(1.dp, BorderBlue, RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                        Text(b.desc, color = BoneWhite, fontSize = 11.sp)
                        Text("Reward: +${b.rewardEssence} ESS · +${b.rewardRaw.toInt()} RAW", color = MutedTeal, fontSize = 10.sp)
                    }
                    PillBadge("${b.progress}/${b.need}", status = b.progress >= b.need)
                }
            }
        }

        Text("BESTIARY KILLS", color = BoneWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        if (w.bestiary.isEmpty()) {
            MiniNote("Defeat enemies in combat to populate the Bestiary.")
        } else {
            for ((k, v) in w.bestiary) KeyValRow(k.replaceFirstChar { it.uppercase() }, "×$v")
        }
    }

    SectionHeader("Double-Cross Gates")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        MiniNote("8% of arena gates roll Double-Cross: Power (×1.5 Mult), Greed (+100 RAW, -15 HP), or Curse (+5 Corruption, ×0.8 Mult).")
        CyberButton("TEST DOUBLE CROSS", tone = ButtonTone.GOLD, modifier = Modifier.fillMaxWidth()) {
            vm.testDoubleCross()
        }
    }
}
