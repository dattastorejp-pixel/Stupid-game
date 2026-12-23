package com.example.ui.systems

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.COMPANION_TEMPLATES
import com.example.model.CompanionInstance
import com.example.model.CompanionTemplate
import com.example.systems.CompanionsSystem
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
import com.example.ui.theme.SignalRed
import com.example.ui.theme.VoidBlack
import com.example.viewmodel.GameViewModel
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

private fun templateEffectSummary(t: CompanionTemplate): String {
    val parts = mutableListOf<String>()
    parts += "${(100.0 + t.hp).toInt()} HP"
    if (t.dmg > 0.0) parts += "${t.dmg.toInt()} dmg / ${t.rate}s"
    if (t.role == "Tank") parts += "65% dome shield · +2.5 HP/s"
    if (t.heal > 0.0) parts += "+${String.format("%.1f", t.heal * 0.2)}/s heal"
    if (t.id == "scout") parts += "Evolves at 60% bond"
    return parts.joinToString(" · ")
}

private fun droneStatLine(c: CompanionInstance): String {
    val parts = mutableListOf<String>()
    if (c.dmg > 0.0) parts += "${String.format("%.1f", c.dmg)} dmg / ${String.format("%.2f", c.rate)}s"
    if (c.role == "Tank") parts += "65% dome shield"
    if (c.heal > 0.0) parts += "+${String.format("%.1f", c.heal * 0.2)}/s heal"
    parts += "Bond ${c.bond.roundToInt()}%"
    if (c.id == "scout" && !c.evolved) parts += "Evolves @60%"
    if (c.evolved) parts += "EVOLVED"
    return parts.joinToString(" · ")
}

private fun aiBehaviorSummary(ai: String): String = when (ai) {
    "Aggressive" -> "1.25× attack-drone dmg · targets nearest threat"
    "Defensive" -> "0.80× attack-drone dmg · +3 HP/s self, +0.5 HP/s hero"
    "Support" -> "0.75× attack-drone dmg · heals hero & active squad; Medic heals +25%"
    "Scavenge" -> "0.90× attack-drone dmg · +25% kill XP as RAW"
    else -> ai
}

private fun formationSummary(form: String): String = when (form) {
    "vwedge" -> "V-Wedge: angled vanguard flank"
    "broadside" -> "Broadside: wide horizontal firing line"
    "orbit" -> "Orbit: 3D ring intercepting shots around hero"
    else -> form
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SquadTabContent(vm: GameViewModel, refreshVersion: Long) {
    val s = remember(refreshVersion) { vm.state }
    val comp = s.companions
    val res = s.idle.resources
    val rebootReady = comp.rebootCd <= 0.0
    val echoPower = 1.0 + s.progression.prestige.lineage * 0.5
    val echoDmg = (12.0 * echoPower).roundToInt()

    SectionHeader("Squad Sync & Resources")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PillBadge("${floor(res.raw).toInt()} RAW", status = if (res.raw > 0.0) true else null)
            PillBadge("${floor(res.refined).toInt()} REF", status = null)
            PillBadge("${floor(res.crafted).toInt()} CRF", status = if (res.crafted >= CompanionsSystem.OVERCHARGE_COST_CRAFTED) true else null)
        }
        KeyValRow("Sync Rate", "${comp.syncRate.roundToInt()}% (+${String.format("%.1f", comp.syncRate * 0.2)}% dmg, -${String.format("%.1f", comp.syncRate * 0.3)}% CD)")
        KeyValRow("Reboot Pulse CD", if (rebootReady) "READY" else "${String.format("%.1f", comp.rebootCd)}s / 25s")
        MiniNote("Drones intercept enemy fire with their own HP. Overcharge (5 CRF) revives & full-heals squad, sets 100% Sync, resets Pulse CD & adds +5% Bond.")
        MiniNote("Attack damage and Scavenge bonuses apply to attacking drones; Medic uses healing directives and Bulwark uses shield timing.")
        CyberButton(
            text = if (rebootReady) "⚡ REBOOT PULSE (READY)" else "⚡ REBOOT PULSE (${String.format("%.0f", comp.rebootCd)}s)",
            tone = ButtonTone.GOLD,
            enabled = rebootReady,
            modifier = Modifier.fillMaxWidth()
        ) { vm.rebootPulse() }
        val canOvercharge = comp.roster.isNotEmpty() && res.crafted >= CompanionsSystem.OVERCHARGE_COST_CRAFTED
        CyberButton(
            text = "◆ OVERCHARGE SQUAD (${CompanionsSystem.OVERCHARGE_COST_CRAFTED.toInt()} CRF)",
            tone = if (canOvercharge) ButtonTone.GREEN else ButtonTone.DEFAULT,
            enabled = canOvercharge,
            modifier = Modifier.fillMaxWidth()
        ) { vm.overchargeSquad() }
    }

    SectionHeader("Recruit Companion")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            for (t in COMPANION_TEMPLATES) {
                val cost = CompanionsSystem.recruitCost(t.id)
                val affordable = CompanionsSystem.canAfford(s, cost)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PanelBg, RoundedCornerShape(4.dp))
                        .border(1.dp, if (affordable) BorderBlue else SignalRed.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                        Text("${t.name} · ${t.role}", color = BoneWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(templateEffectSummary(t), color = MutedTeal, fontSize = 10.sp)
                        Text("Cost: ${cost.format()}", color = if (affordable) AcidLime else SignalRed, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    CyberButton(
                        text = "+ HIRE",
                        tone = if (affordable) ButtonTone.GREEN else ButtonTone.DEFAULT,
                        enabled = affordable
                    ) { vm.recruitCompanion(t.id) }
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

        Text("ALL-SQUAD AI OVERRIDE", color = BoneWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold)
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
                    CyberButton("SET ALL", tone = if (allSame) ButtonTone.GREEN else ButtonTone.DEFAULT) {
                        vm.setAllCompanionsAi(ai)
                    }
                }
            }
        }
    }

    SectionHeader("Squad Roster · ${comp.active.size}/3 deployed")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        if (comp.roster.isEmpty()) {
            MiniNote("Roster is empty. Hire companions above.")
        } else {
            val canAddMore = comp.active.size < 3
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (c in comp.roster) {
                    val active = c.uid in comp.active
                    val isDown = !c.alive || c.hp <= 0.0
                    val hpFrac = if (c.maxHp > 0.0) (c.hp / c.maxHp).coerceIn(0.0, 1.0).toFloat() else 0f
                    val needsRepair = isDown || c.hp < c.maxHp - 0.5
                    val canRepair = needsRepair && res.raw >= CompanionsSystem.REPAIR_COST_RAW
                    val isMaxLv = c.level >= CompanionsSystem.MAX_COMPANION_LEVEL
                    val upCost = CompanionsSystem.upgradeCost(c)
                    val canUpgrade = !isMaxLv && CompanionsSystem.canAfford(s, upCost)
                    val refundRaw = CompanionsSystem.dismissRefundRaw(c).toInt()
                    val hpColor = when {
                        isDown -> SignalRed
                        hpFrac > 0.5f -> AcidLime
                        hpFrac > 0.25f -> BrightViolet
                        else -> SignalRed
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(PanelBg, RoundedCornerShape(4.dp))
                            .border(
                                width = 1.dp,
                                color = when {
                                    isDown -> SignalRed
                                    active -> AcidLime
                                    else -> BorderBlue
                                },
                                shape = RoundedCornerShape(4.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                                Text(
                                    "${c.name} Lv${c.level}/${CompanionsSystem.MAX_COMPANION_LEVEL} · ${c.role}",
                                    color = if (isDown) SignalRed else BoneWhite,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(droneStatLine(c), color = MutedTeal, fontSize = 10.sp)
                            }
                            CyberButton(
                                text = if (active) "ACTIVE" else "DEPLOY",
                                tone = if (active) ButtonTone.GREEN else ButtonTone.DEFAULT,
                                enabled = active || canAddMore
                            ) { vm.toggleActiveCompanion(c.uid) }
                        }

                        // HP bar + status
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(VoidBlack)
                                    .border(1.dp, BorderBlue, RoundedCornerShape(3.dp))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(hpFrac)
                                        .background(hpColor)
                                )
                            }
                            Text(
                                text = if (isDown) "DOWN (${ceil(c.respawnCd).toInt()}s)" else "HP ${c.hp.roundToInt()}/${c.maxHp.roundToInt()}",
                                color = hpColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            CyberButton(
                                text = if (isMaxLv) "MAX LV" else "LV+ (${upCost.format()})",
                                tone = if (canUpgrade) ButtonTone.GOLD else ButtonTone.DEFAULT,
                                enabled = canUpgrade
                            ) { vm.upgradeCompanion(c.uid) }

                            if (needsRepair) {
                                CyberButton(
                                    text = "REPAIR (${CompanionsSystem.REPAIR_COST_RAW.toInt()} RAW)",
                                    tone = if (canRepair) ButtonTone.GREEN else ButtonTone.DEFAULT,
                                    enabled = canRepair
                                ) { vm.repairCompanion(c.uid) }
                            }

                            CyberButton(
                                text = "AI: ${c.ai.uppercase()}",
                                tone = ButtonTone.DEFAULT
                            ) { vm.cycleCompanionAi(c.uid) }

                            CyberButton(
                                text = "DISMISS (+${refundRaw})",
                                tone = ButtonTone.RED
                            ) { vm.dismissCompanion(c.uid) }
                        }
                    }
                }
            }
        }
    }

    SectionHeader("Drone Passive Matrix · ${comp.passives.size}/${com.example.systems.DRONE_TREE.nodes.size - 1} unlocked")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        DroneTreeCanvas(vm, refreshVersion)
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
