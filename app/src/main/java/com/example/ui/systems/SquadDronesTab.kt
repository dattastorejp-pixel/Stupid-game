package com.example.ui.systems

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.COMPANION_TEMPLATES
import com.example.ui.components.ButtonTone
import com.example.ui.components.CyberButton
import com.example.ui.components.KeyValRow
import com.example.ui.components.MiniNote
import com.example.ui.components.SectionHeader
import com.example.ui.theme.BoneWhite
import com.example.viewmodel.GameViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SquadTabContent(vm: GameViewModel, refreshVersion: Long) {
    val s = remember(refreshVersion) { vm.state }

    SectionHeader("Companion Roster")
    KeyValRow("Sync Rate", "${s.companions.syncRate.roundToInt()}%")
    KeyValRow("Reboot Pulse CD", "${String.format("%.1f", s.companions.rebootCd)}s")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (t in COMPANION_TEMPLATES) {
            CyberButton("+ ${t.name} (${t.role})") { vm.recruitCompanion(t.id) }
        }
    }

    SectionHeader("Formation")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (f in listOf("vwedge", "broadside", "orbit")) {
            CyberButton(
                text = f,
                tone = if (s.companions.formation == f) ButtonTone.GREEN else ButtonTone.DEFAULT
            ) { vm.setFormation(f) }
        }
    }

    SectionHeader("Active (max 3)")
    for (c in s.companions.roster) {
        val active = c.uid in s.companions.active
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "${c.name} Lv${c.level} · ${c.role} · bond ${c.bond.roundToInt()}",
                color = BoneWhite,
                fontSize = 10.sp,
                modifier = Modifier.weight(1f)
            )
            CyberButton(
                text = if (active) "ACTIVE" else "ACTIVATE",
                tone = if (active) ButtonTone.GREEN else ButtonTone.DEFAULT
            ) { vm.toggleActiveCompanion(c.uid) }
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (ai in listOf("Aggressive", "Defensive", "Support", "Scavenge")) {
            CyberButton("AI: $ai") { vm.setAllCompanionsAi(ai) }
        }
    }

    SectionHeader("Reboot Pulse")
    CyberButton("⚡ REBOOT PULSE", tone = ButtonTone.GOLD) { vm.rebootPulse() }

    SectionHeader("Ghost Echo Allies")
    MiniNote("${s.companions.ghostEchoes.size} active")
    CyberButton("+ CREATE GHOST ECHO") { vm.createGhostEcho() }

    SectionHeader("Tamed Enemies (Cards → Pilots)")
    for (t in s.companions.tamed) MiniNote("${t.name} (${t.type})")

    SectionHeader("Card Fusion")
    val cardIds = s.companions.cards.map { it.id }.distinct()
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (i in cardIds.indices) {
            for (j in i + 1 until cardIds.size) {
                CyberButton("FUSE ${cardIds[i]} + ${cardIds[j]}") {
                    vm.fuseCards(cardIds[i], cardIds[j])
                }
            }
        }
    }
    MiniNote("Cards: ${s.companions.cards.size}")
}
