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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ACHIEVEMENTS
import com.example.model.CODEX
import com.example.model.DRAWER_TABS
import com.example.model.RESEARCH_TREE
import com.example.systems.MetaSystem
import com.example.ui.components.ButtonTone
import com.example.ui.components.CyberButton
import com.example.ui.components.KeyValRow
import com.example.ui.components.MiniNote
import com.example.ui.components.PillBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.VoidPanelCard
import com.example.ui.components.formatStatDelta
import com.example.ui.theme.AcidLime
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.BorderBlue
import com.example.ui.theme.BrightViolet
import com.example.ui.theme.MutedTeal
import com.example.ui.theme.PanelBg
import com.example.viewmodel.GameViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CodexTabContent(vm: GameViewModel, refreshVersion: Long) {
    val s = remember(refreshVersion) { vm.state }
    val timeFmt = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }

    SectionHeader("Progressive Disclosure Master Tree")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        CyberButton(
            text = "GODMODE: UNLOCK ALL 400 SYSTEMS: ${if (s.meta.godmode) "ON" else "OFF"}",
            tone = if (s.meta.godmode) ButtonTone.GREEN else ButtonTone.DEFAULT,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("godmode_button")
        ) { vm.toggleGodmode() }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (t in DRAWER_TABS) {
                PillBadge(t.label, status = MetaSystem.isUnlocked(s, t.unlockKey))
            }
        }
    }

    SectionHeader("Research Tree")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        KeyValRow("Research Points (RP)", s.progression.researchPoints.toString())
        for (r in RESEARCH_TREE) {
            val lv = s.progression.research[r.id] ?: 0
            val maxed = lv >= r.maxLevel
            val canBuy = !maxed && s.progression.researchPoints >= r.cost
            val currentBonus = if (lv > 0) formatStatDelta(r.effect, lv.toDouble()) else "None yet"
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PanelBg, RoundedCornerShape(4.dp))
                    .border(1.dp, if (lv > 0) AcidLime else BorderBlue, RoundedCornerShape(4.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${r.name} · Lv$lv/${r.maxLevel}", color = BoneWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    CyberButton(
                        text = if (maxed) "MAXED" else "RESEARCH (${r.cost} RP)",
                        tone = if (canBuy) ButtonTone.GREEN else ButtonTone.DEFAULT,
                        enabled = canBuy
                    ) { vm.unlockResearch(r.id) }
                }
                Text("Per level: ${r.desc}", color = MutedTeal, fontSize = 10.sp)
                Text("Current total: $currentBonus", color = if (lv > 0) AcidLime else MutedTeal, fontSize = 10.sp)
            }
        }
    }

    SectionHeader("Achievements (1/2/3★)")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        for (a in ACHIEVEMENTS) {
            val got = s.progression.achievements[a.id] != null
            val rewards = buildList {
                if (a.rewardRp > 0) add("+${a.rewardRp} RP")
                if (a.rewardEssence > 0) add("+${a.rewardEssence} ESS")
            }.joinToString(" · ")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PanelBg, RoundedCornerShape(4.dp))
                    .border(1.dp, if (got) AcidLime else BorderBlue, RoundedCornerShape(4.dp))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                    Text("${"★".repeat(a.star)} ${a.name}", color = BoneWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("${a.desc} · Reward: $rewards", color = MutedTeal, fontSize = 10.sp)
                }
                PillBadge(if (got) "UNLOCKED" else "LOCKED", status = if (got) true else null)
            }
        }
    }

    SectionHeader("Codex & Elemental Combos")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        Text("ENEMY CODEX", color = BoneWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        for (c in CODEX) {
            val unlocked = s.progression.codex[c.id] == true
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PanelBg, RoundedCornerShape(4.dp))
                    .border(1.dp, BorderBlue, RoundedCornerShape(4.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${c.name} — ${c.desc}", color = if (unlocked) BoneWhite else MutedTeal, fontSize = 10.sp, modifier = Modifier.weight(1f))
                PillBadge(if (unlocked) "SEEN" else "?", status = if (unlocked) true else null)
            }
        }

        Text("ELEMENTAL REACTION COMBOS", color = BrightViolet, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        if (s.progression.combos.isEmpty()) {
            MiniNote("Trigger elemental reactions in combat (e.g. Fire + Ice = Thermal Shock) to log combos.")
        } else {
            for ((k, v) in s.progression.combos) KeyValRow(k, "×$v")
        }
    }

    SectionHeader("Chronicle Timeline")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        if (s.chronicle.isEmpty()) {
            MiniNote("No chronicle entries yet.")
        } else {
            for (c in s.chronicle.takeLast(30).reversed()) {
                MiniNote("${timeFmt.format(Date(c.t))} — ${c.text}")
            }
        }
    }
}
