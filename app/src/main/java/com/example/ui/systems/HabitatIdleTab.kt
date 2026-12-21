package com.example.ui.systems

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BUILDINGS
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
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PanelBg
import com.example.ui.theme.VoidBlack
import com.example.viewmodel.GameViewModel
import kotlin.math.floor
import kotlin.math.roundToInt

@Composable
fun HabitatTabContent(vm: GameViewModel, refreshVersion: Long) {
    val s = remember(refreshVersion) { vm.state }
    val idle = s.idle
    var workerText by remember(idle.workers) { mutableStateOf(idle.workers.toString()) }

    val moraleMult = 0.5 + idle.morale / 200.0
    val workersMult = 1.0 + idle.workers * 0.02
    val totalMult = moraleMult * workersMult

    SectionHeader("Habitat Resources")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        KeyValRow("Raw Stock", floor(idle.resources.raw).toInt().toString())
        KeyValRow("Refined Stock", floor(idle.resources.refined).toInt().toString())
        KeyValRow("Crafted Stock", floor(idle.resources.crafted).toInt().toString())
        KeyValRow("Morale", "${idle.morale.roundToInt()}% (×${String.format("%.2f", moraleMult)} output)")
        KeyValRow("Workers", "${idle.workers}/100 (+${idle.workers * 2}% output)")
        KeyValRow("Total Habitat Multiplier", "×${String.format("%.2f", totalMult)}")
    }

    SectionHeader("Production Buildings")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        for (b in BUILDINGS) {
            val lv = idle.buildings[b.id] ?: 0
            val costRaw = (b.costRaw * (lv + 1)).toInt()
            val costRef = (b.costRefined * (lv + 1)).toInt()
            val canAfford = idle.resources.raw >= costRaw && idle.resources.refined >= costRef
            val curRate = lv * b.baseRate * totalMult
            val nextRate = (lv + 1) * b.baseRate * totalMult
            val costText = buildString {
                if (costRaw > 0) append("$costRaw RAW")
                if (costRaw > 0 && costRef > 0) append(" + ")
                if (costRef > 0) append("$costRef REF")
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PanelBg, RoundedCornerShape(4.dp))
                    .border(1.dp, BorderBlue, RoundedCornerShape(4.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${b.name} · Lv$lv", color = BoneWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    CyberButton(
                        text = "UP · $costText",
                        tone = if (canAfford) ButtonTone.GREEN else ButtonTone.DEFAULT,
                        enabled = canAfford
                    ) { vm.upgradeBuilding(b.id) }
                }
                Text(
                    "${b.desc} Current: ${String.format("%.2f", curRate)}/s -> Next: ${String.format("%.2f", nextRate)}/s",
                    color = if (lv > 0) AcidLime else MutedTeal,
                    fontSize = 10.sp
                )
            }
        }
    }

    SectionHeader("Workers & Offline Simulation")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        MiniNote("Each worker grants +2% production and stabilizes Morale (+0.2/s when >0 workers).")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = workerText,
                onValueChange = { workerText = it.filter { ch -> ch.isDigit() } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.width(96.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = VoidBlack,
                    unfocusedContainerColor = VoidBlack,
                    focusedTextColor = NeonCyan,
                    unfocusedTextColor = NeonCyan,
                    focusedBorderColor = BorderBlue,
                    unfocusedBorderColor = BorderBlue
                )
            )
            CyberButton("ASSIGN WORKERS", tone = ButtonTone.GREEN, modifier = Modifier.weight(1f)) {
                vm.assignWorkers(workerText.toIntOrNull() ?: 0)
            }
        }
        KeyValRow("Total Offline Simulated", "${idle.ledger.totalOffline.roundToInt()}s (cap 8h/session)")
        KeyValRow("Suspicious Clock Events", idle.ledger.suspicious.toString())
        CyberButton("SIMULATE OFFLINE (1h)", tone = ButtonTone.GOLD, modifier = Modifier.fillMaxWidth()) {
            vm.simulateOffline()
        }
    }

    SectionHeader("Ghost Echo Patrols · ${idle.ghostPatrols.size}/3 active")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        MiniNote("Each patrol harvests 2–4 RAW every 5s. Running 2+ patrols generates Cross-Timeline Reactions.")
        for (g in idle.ghostPatrols) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PanelBg, RoundedCornerShape(4.dp))
                    .border(1.dp, BorderBlue, RoundedCornerShape(4.dp))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Patrol ${g.uid.take(4)}", color = BoneWhite, fontSize = 11.sp)
                Text("+${g.yieldAmount.toInt()} RAW / 5s", color = AcidLime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
        KeyValRow("Cross-Timeline Reactions", "${idle.crossTimeline.size} logged")
        val canAddPatrol = idle.ghostPatrols.size < 3
        CyberButton(
            text = if (canAddPatrol) "+ DEPLOY GHOST PATROL" else "MAX PATROLS (3/3)",
            tone = ButtonTone.GREEN,
            enabled = canAddPatrol,
            modifier = Modifier.fillMaxWidth()
        ) { vm.addGhostPatrol() }
        Text("Tip: Refined & Crafted feed upgrades and Implant Recalibration.", color = BrightViolet, fontSize = 10.sp)
    }
}
