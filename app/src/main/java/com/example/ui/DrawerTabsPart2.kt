package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ACHIEVEMENTS
import com.example.model.BUILDINGS
import com.example.model.CODEX
import com.example.model.DRAWER_TABS
import com.example.model.RESEARCH_TREE
import com.example.model.SECTORS
import com.example.model.VARIANTS
import com.example.systems.MetaSystem
import com.example.systems.ProgressionSystem
import com.example.ui.theme.BorderBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.VoidBlack
import com.example.viewmodel.GameViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.floor
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorldTabContent(vm: GameViewModel) {
    val s = vm.state
    val w = s.world

    SectionHeader("Sector")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (sec in SECTORS) {
            CyberButton(
                text = sec.name,
                tone = if (w.sector == sec.id) ButtonTone.GREEN else ButtonTone.DEFAULT
            ) { vm.setSector(sec.id) }
        }
    }
    MiniNote(SECTORS.find { it.id == w.sector }?.desc.orEmpty())
    KeyValRow("Tier", "${w.tier} / 3")
    KeyValRow("Day Time", "${String.format("%.1f", w.dayTime * 24)}h")
    KeyValRow("World State", w.worldState)
    KeyValRow("Ecology Health", "${w.ecology.health.roundToInt()}/100")

    SectionHeader("Named Nemesis")
    val nem = w.nemesis
    if (nem != null) {
        KeyValRow(nem.name, "Level ${nem.level}")
        MiniNote("Cause: ${nem.cause}")
        MiniNote("Stats: ${nem.stats.entries.joinToString(", ") { "${it.key}:${it.value}" }}")
    } else {
        MiniNote("No Nemesis. Die to create one.")
    }

    SectionHeader("Factions / Reputation")
    for ((k, v) in w.factions) {
        KeyValRow(k, v.roundToInt().toString())
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        CyberButton("+Syndicate") { vm.changeFaction("syndicate") }
        CyberButton("+Collective") { vm.changeFaction("collective") }
        CyberButton("+Cabal") { vm.changeFaction("cabal") }
    }

    SectionHeader("Bounties")
    if (w.bounties.isEmpty()) {
        MiniNote("None active.")
    } else {
        for (b in w.bounties) MiniNote("${b.desc} — ${b.progress}/${b.need}")
    }

    SectionHeader("Bestiary")
    for ((k, v) in w.bestiary) KeyValRow(k, "×$v")

    SectionHeader("Double-Cross Gates")
    MiniNote("Random gates have 8% chance to be ☠ double-cross gates.")
    CyberButton("TEST DOUBLE CROSS") { vm.testDoubleCross() }
}

@Composable
fun HabitatTabContent(vm: GameViewModel) {
    val s = vm.state
    val idle = s.idle
    var workerText by remember(idle.workers) { mutableStateOf(idle.workers.toString()) }

    SectionHeader("Habitat Resources")
    KeyValRow("Raw", floor(idle.resources.raw).toInt().toString())
    KeyValRow("Refined", floor(idle.resources.refined).toInt().toString())
    KeyValRow("Crafted", floor(idle.resources.crafted).toInt().toString())
    KeyValRow("Morale", "${idle.morale.roundToInt()}%")
    KeyValRow("Workers", idle.workers.toString())

    SectionHeader("Buildings")
    for (b in BUILDINGS) {
        val lv = idle.buildings[b.id] ?: 0
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("${b.name} Lv$lv", color = Color(0xFFCCFFEE), fontSize = 11.sp)
            CyberButton("UPGRADE") { vm.upgradeBuilding(b.id) }
        }
        MiniNote("${b.desc} — cost ×${lv + 1}")
    }

    SectionHeader("Workers")
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = workerText,
            onValueChange = { workerText = it.filter { ch -> ch.isDigit() } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.width(84.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = VoidBlack,
                unfocusedContainerColor = VoidBlack,
                focusedTextColor = NeonCyan,
                unfocusedTextColor = NeonCyan,
                focusedBorderColor = BorderBlue,
                unfocusedBorderColor = BorderBlue
            )
        )
        CyberButton("ASSIGN") {
            vm.assignWorkers(workerText.toIntOrNull() ?: 0)
        }
    }

    SectionHeader("Offline Simulation Ledger")
    KeyValRow("Total Offline", "${idle.ledger.totalOffline.roundToInt()}s")
    KeyValRow("Suspicious Events", idle.ledger.suspicious.toString())
    CyberButton("SIMULATE OFFLINE (1h)") { vm.simulateOffline() }

    SectionHeader("Ghost Echo Patrols (max 3)")
    MiniNote("${idle.ghostPatrols.size} active")
    for (g in idle.ghostPatrols) {
        MiniNote("Patrol ${g.uid.take(4)} — yield ${g.yieldAmount.toInt()}/5s")
    }
    CyberButton("+ GHOST PATROL") { vm.addGhostPatrol() }

    SectionHeader("Cross-Timeline Reactions")
    MiniNote("${idle.crossTimeline.size} reactions logged")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrestigeTabContent(vm: GameViewModel) {
    val s = vm.state
    val p = s.progression.prestige

    SectionHeader("4-Layer Prestige Hierarchy")
    KeyValRow("Rebirths", p.rebirths.toString())
    KeyValRow("Collapses", p.collapses.toString())
    KeyValRow("Overrides", p.overrides.toString())
    KeyValRow("Ascensions", p.ascensions.toString())
    KeyValRow("Exaltations", p.exaltations.toString())
    KeyValRow("Essence", p.essence.toString())
    KeyValRow("Lineage", p.lineage.toString())
    KeyValRow("Paragon", "${p.paragon} (${p.paragonXp.toInt()}/1000)")

    val layers = listOf(
        Triple("rebirth", "Rebirth", "Level 10+, 1 run"),
        Triple("collapse", "Sector Collapse", "Rebirth + ecology collapse"),
        Triple("override", "Simulation Override", "2 Collapses"),
        Triple("ascend", "Ascension", "1 Override"),
        Triple("exalt", "Exaltation", "1 Ascension")
    )
    for ((id, name, req) in layers) {
        val can = ProgressionSystem.canPrestige(s, id)
        CyberButton(
            text = name,
            tone = if (can) ButtonTone.GREEN else ButtonTone.DEFAULT,
            enabled = can
        ) { vm.executePrestige(id) }
        MiniNote("Requires: $req")
    }

    SectionHeader("Simulation Variants (isolated storage namespaces)")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (v in VARIANTS) {
            CyberButton(
                text = v.name,
                tone = if (s.meta.variant == v.id) ButtonTone.GREEN else ButtonTone.DEFAULT
            ) { vm.switchVariant(v.id) }
        }
    }
    MiniNote(VARIANTS.find { it.id == s.meta.variant }?.desc.orEmpty())

    SectionHeader("Save / Load")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        CyberButton("SAVE", modifier = Modifier.testTag("save_button")) { vm.saveNow() }
        CyberButton("EXPORT JSON", modifier = Modifier.testTag("export_button")) { vm.openExportModal() }
        CyberButton("IMPORT JSON", modifier = Modifier.testTag("import_button")) { vm.openImportModal() }
        CyberButton("RESET (with diff)", tone = ButtonTone.RED, modifier = Modifier.testTag("reset_button")) {
            vm.openResetModal()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CodexTabContent(vm: GameViewModel) {
    val s = vm.state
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
            Text("${r.name} Lv$lv/${r.maxLevel}", color = Color(0xFFCCFFEE), fontSize = 11.sp)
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
