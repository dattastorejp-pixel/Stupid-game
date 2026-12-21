package com.example.ui.systems

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import com.example.model.SECTORS
import com.example.ui.components.ButtonTone
import com.example.ui.components.CyberButton
import com.example.ui.components.KeyValRow
import com.example.ui.components.MiniNote
import com.example.ui.components.SectionHeader
import com.example.viewmodel.GameViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorldTabContent(vm: GameViewModel, refreshVersion: Long) {
    val s = remember(refreshVersion) { vm.state }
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
