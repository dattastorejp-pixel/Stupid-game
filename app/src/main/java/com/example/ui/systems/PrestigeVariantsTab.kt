package com.example.ui.systems

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.VARIANTS
import com.example.systems.PrestigeSystem
import com.example.ui.components.ButtonTone
import com.example.ui.components.CyberButton
import com.example.ui.components.KeyValRow
import com.example.ui.components.MiniNote
import com.example.ui.components.SectionHeader
import com.example.viewmodel.GameViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrestigeTabContent(vm: GameViewModel, refreshVersion: Long) {
    val s = remember(refreshVersion) { vm.state }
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
        Triple("override", "Simulation Override", "2 more Collapses per Override"),
        Triple("ascend", "Ascension", "1 new Override per Ascension"),
        Triple("exalt", "Exaltation", "1 new Ascension per Exaltation")
    )
    for ((id, name, req) in layers) {
        val can = PrestigeSystem.canPrestige(s, id)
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
