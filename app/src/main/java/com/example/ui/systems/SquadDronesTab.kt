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
import com.example.model.COMPANION_TEMPLATES
import com.example.model.CompanionTemplate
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

private fun templateEffectSummary(t: CompanionTemplate): String {
    val parts = mutableListOf<String>()
    if (t.dmg > 0.0) parts += "${t.dmg.toInt()} dmg / ${t.rate}s"
    if (t.hp > 0.0) parts += "+${t.hp.toInt()} squad HP · +2 HP/s"
    if (t.heal > 0.0) parts += "+${String.format("%.1f", t.heal * 0.2)}/s hero heal"
    if (t.id == "scout") parts += "Evolves at 60% bond"
    return parts.joinToString(" · ").ifEmpty { t.role }
}

private fun aiBehaviorSummary(ai: String): String = when (ai) {
    "Aggressive" -> "1.25× dmg · forward pursuit"
    "Defensive" -> "0.80× dmg · +3 HP/s ally, +0.5 HP/s hero"
    "Support" -> "0.75× dmg · continuous hero & ally heal"
    "Scavenge" -> "0.90× dmg · +25% kill XP as RAW"
    else -> ai
}

private fun formationSummary(form: String): String = when (form) {
    "vwedge" -> "V-Wedge: angled vanguard flank"
    "broadside" -> "Broadside: wide horizontal firing line"
    "orbit" -> "Orbit: rotating perimeter defense"
    else -> form
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SquadTabContent(vm: GameViewModel, refreshVersion: Long) {
    val s = remember(refreshVersion) { vm.state }
    val comp = s.companions
    val rebootReady = comp.rebootCd <= 0.0
    val echoPower = 1.0 + s.progression.prestige.lineage * 0.5
    val echoDmg = (12.0 * echoPower).roundToInt()

    SectionHeader("Squad Sync & Reboot Pulse")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        KeyValRow("Sync Rate", "${comp.syncRate.roundToInt()}% (+${String.format("%.1f", comp.syncRate * 0.2)}% dmg, -${String.format("%.1f", comp.syncRate * 0.3)}% CD)")
        KeyValRow("Reboot Pulse CD", if (rebootReady) "READY" else "${String.format("%.1f", comp.rebootCd)}s / 25s")
        MiniNote("Reboot Pulse adds +25% Sync, full-heals roster & heals hero +30 HP.")
        CyberButton(
            text = if (rebootReady) "⚡ REBOOT PULSE (READY)" else "⚡ REBOOT PULSE (${String.format("%.0f", comp.rebootCd)}s)",
            tone = ButtonTone.GOLD,
            enabled = rebootReady,
            modifier = Modifier.fillMaxWidth()
        ) { vm.rebootPulse() }
    }

    SectionHeader("Recruit Companion")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            for (t in COMPANION_TEMPLATES) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PanelBg, RoundedCornerShape(4.dp))
                        .border(1.dp, BorderBlue, RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                        Text("${t.name} · ${t.role}", color = BoneWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(templateEffectSummary(t), color = MutedTeal, fontSize = 10.sp)
                    }
                    CyberButton("+ RECRUIT", tone = ButtonTone.GREEN) { vm.recruitCompanion(t.id) }
                }
            }
        }
    }

    SectionHeader("Formation & AI Directives")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        Text("FORMATION", color = BoneWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (f in listOf("vwedge", "broadside", "orbit")) {
                CyberButton(
                    text = f.uppercase(),
                    tone = if (comp.formation == f) ButtonTone.GREEN else ButtonTone.DEFAULT
                ) { vm.setFormation(f) }
            }
        }
        MiniNote(formationSummary(comp.formation))

        Text("SQUAD AI DIRECTIVE", color = BoneWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (ai in listOf("Aggressive", "Defensive", "Support", "Scavenge")) {
                val allSame = comp.roster.isNotEmpty() && comp.roster.all { it.ai == ai }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PanelBg, RoundedCornerShape(4.dp))
                        .border(1.dp, if (allSame) AcidLime else BorderBlue, RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                        Text(ai, color = BoneWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(aiBehaviorSummary(ai), color = MutedTeal, fontSize = 10.sp)
                    }
                    CyberButton("SET AI", tone = if (allSame) ButtonTone.GREEN else ButtonTone.DEFAULT) {
                        vm.setAllCompanionsAi(ai)
                    }
                }
            }
        }
    }

    SectionHeader("Active Squad · ${comp.active.size}/3 deployed")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        if (comp.roster.isEmpty()) {
            MiniNote("Roster is empty. Recruit companions above.")
        } else {
            val canAddMore = comp.active.size < 3
            for (c in comp.roster) {
                val active = c.uid in comp.active
                val evoHint = if (c.id == "scout" && !c.evolved) " · Evolves at 60% bond" else if (c.evolved) " · EVOLVED" else ""
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PanelBg, RoundedCornerShape(4.dp))
                        .border(1.dp, if (active) AcidLime else BorderBlue, RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                        Text(
                            "${c.name} Lv${c.level} · ${c.role} · ${c.ai}",
                            color = BoneWhite,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "HP ${c.hp.roundToInt()}/${c.maxHp.roundToInt()} · Bond ${c.bond.roundToInt()}%$evoHint",
                            color = if (active) AcidLime else MutedTeal,
                            fontSize = 10.sp
                        )
                    }
                    CyberButton(
                        text = if (active) "ACTIVE" else "ACTIVATE",
                        tone = if (active) ButtonTone.GREEN else ButtonTone.DEFAULT,
                        enabled = active || canAddMore
                    ) { vm.toggleActiveCompanion(c.uid) }
                }
            }
        }
    }

    SectionHeader("Ghost Echoes, Tamed Pilots & Card Fusion")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        KeyValRow("Ghost Echo Allies", "${comp.ghostEchoes.size} active ($echoDmg true dmg / 3s)")
        CyberButton("+ CREATE GHOST ECHO ($echoDmg TRUE DMG)", tone = ButtonTone.GOLD, modifier = Modifier.fillMaxWidth()) {
            vm.createGhostEcho()
        }

        Text("TAMED ENEMY PILOTS · ${comp.tamed.size}", color = BoneWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        if (comp.tamed.isEmpty()) {
            MiniNote("Defeat bosses or drop cards during runs to tame pilots.")
        } else {
            for (t in comp.tamed) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PanelBg, RoundedCornerShape(4.dp))
                        .border(1.dp, BorderBlue, RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${t.name} (${t.type}) · Lv${t.level}", color = BoneWhite, fontSize = 10.sp)
                    PillBadge(t.role)
                }
            }
        }

        Text("CARD FUSION · ${comp.cards.size} cards held", color = BrightViolet, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        val cardIds = comp.cards.map { it.id }.distinct()
        if (cardIds.size < 2) {
            MiniNote("Collect 2+ distinct enemy cards to fuse toward True-damage cards (fuses at 3 stacks).")
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (i in cardIds.indices) {
                    for (j in i + 1 until cardIds.size) {
                        CyberButton("FUSE ${cardIds[i]} + ${cardIds[j]}") {
                            vm.fuseCards(cardIds[i], cardIds[j])
                        }
                    }
                }
            }
        }
    }
}
