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
import androidx.compose.ui.platform.testTag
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
import com.example.ui.theme.BoneWhite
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
    CyberButton(
        text = "GODMODE: UNLOCK ALL 400 SYSTEMS: ${if (s.meta.godmode) "ON" else "OFF"}",
        tone = if (s.meta.godmode) ButtonTone.GREEN else ButtonTone.DEFAULT,
        modifier = Modifier.testTag("godmode_button")
    ) { vm.toggleGodmode() }

    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (t in DRAWER_TABS) {
            PillBadge(t.label, status = MetaSystem.isUnlocked(s, t.unlockKey))
        }
    }

    SectionHeader("Research Tree")
    KeyValRow("Research Points", s.progression.researchPoints.toString())
    for (r in RESEARCH_TREE) {
        val lv = s.progression.research[r.id] ?: 0
        val canBuy = lv < r.maxLevel && s.progression.researchPoints >= r.cost
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("${r.name} Lv$lv/${r.maxLevel}", color = BoneWhite, fontSize = 11.sp)
            CyberButton("RESEARCH (${r.cost})", enabled = canBuy) { vm.unlockResearch(r.id) }
        }
        MiniNote(r.desc)
    }

    SectionHeader("Achievements (1/2/3★)")
    for (a in ACHIEVEMENTS) {
        val got = s.progression.achievements[a.id] != null
        KeyValRow("${"★".repeat(a.star)} ${a.name}", if (got) "✓" else "—")
        MiniNote(a.desc)
    }

    SectionHeader("Codex")
    for (c in CODEX) {
        val unlocked = s.progression.codex[c.id] == true
        MiniNote("${if (unlocked) "✓" else "?"} ${c.name} — ${c.desc}")
    }

    SectionHeader("Combo Codex")
    for ((k, v) in s.progression.combos) KeyValRow(k, "×$v")

    SectionHeader("Chronicle Timeline")
    for (c in s.chronicle.takeLast(30).reversed()) {
        MiniNote("${timeFmt.format(Date(c.t))} — ${c.text}")
    }
}
