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
import com.example.model.VARIANTS
import com.example.systems.PrestigeSystem
import com.example.ui.components.ButtonTone
import com.example.ui.components.CyberButton
import com.example.ui.components.KeyValRow
import com.example.ui.components.MiniNote
import com.example.ui.components.SectionHeader
import com.example.ui.components.VoidPanelCard
import com.example.ui.theme.AcidLime
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.BorderBlue
import com.example.ui.theme.BrightViolet
import com.example.ui.theme.MutedTeal
import com.example.ui.theme.PanelBg
import com.example.viewmodel.GameViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrestigeTabContent(vm: GameViewModel, refreshVersion: Long) {
    val s = remember(refreshVersion) { vm.state }
    val p = s.progression.prestige

    SectionHeader("4-Layer Prestige Hierarchy")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        KeyValRow("Rebirths / Collapses", "${p.rebirths} / ${p.collapses}")
        KeyValRow("Overrides / Ascensions / Exaltations", "${p.overrides} / ${p.ascensions} / ${p.exaltations}")
        KeyValRow("Essence", p.essence.toString())
        KeyValRow("Lineage", "${p.lineage} (+${p.lineage * 5}% dmg · +${p.lineage * 3}% HP · +${p.lineage * 50}% Ghost Echo)")
        KeyValRow("Paragon", "${p.paragon} (+${p.paragon}% dmg · XP ${p.paragonXp.toInt()}/1000)")
    }

    SectionHeader("Execute Prestige Layer")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        val rebirthEss = (s.hero.level / 2) + 5
        val layers = listOf(
            Triple("rebirth", "Rebirth", "Requires: Level 10+ & 1 run -> +$rebirthEss ESS, +1 Lineage"),
            Triple("collapse", "Sector Collapse", "Requires: Rebirth & Ecology Collapse -> +10 ESS, +2 Lineage, Tier +1"),
            Triple("override", "Simulation Override", "Requires: ${(p.overrides + 1) * 2} Collapses -> +25 ESS, +5 Paragon"),
            Triple("ascend", "Ascension", "Requires: ${p.ascensions + 1} Overrides -> +100 ESS, +20 Paragon"),
            Triple("exalt", "Exaltation", "Requires: ${p.exaltations + 1} Ascensions -> +500 ESS, +50 Paragon")
        )
        for ((id, name, desc) in layers) {
            val can = PrestigeSystem.canPrestige(s, id)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PanelBg, RoundedCornerShape(4.dp))
                    .border(1.dp, if (can) AcidLime else BorderBlue, RoundedCornerShape(4.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(name, color = BoneWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    CyberButton(
                        text = if (can) "EXECUTE" else "LOCKED",
                        tone = if (can) ButtonTone.GREEN else ButtonTone.DEFAULT,
                        enabled = can
                    ) { vm.executePrestige(id) }
                }
                Text(desc, color = if (can) AcidLime else MutedTeal, fontSize = 10.sp)
            }
        }
    }

    SectionHeader("Simulation Variants (Isolated Storage)")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (v in VARIANTS) {
                CyberButton(
                    text = v.name,
                    tone = if (s.meta.variant == v.id) ButtonTone.GREEN else ButtonTone.DEFAULT
                ) { vm.switchVariant(v.id) }
            }
        }
        val activeVar = VARIANTS.find { it.id == s.meta.variant }
        if (activeVar != null) {
            Text("ACTIVE: ${activeVar.name.uppercase()} — ${activeVar.desc}", color = BrightViolet, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }

    SectionHeader("Save / Export / Reset")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            CyberButton("SAVE", tone = ButtonTone.GREEN, modifier = Modifier.testTag("save_button")) { vm.saveNow() }
            CyberButton("EXPORT JSON", modifier = Modifier.testTag("export_button")) { vm.openExportModal() }
            CyberButton("IMPORT JSON", modifier = Modifier.testTag("import_button")) { vm.openImportModal() }
            CyberButton("RESET (with diff)", tone = ButtonTone.RED, modifier = Modifier.testTag("reset_button")) {
                vm.openResetModal()
            }
        }
    }
}
