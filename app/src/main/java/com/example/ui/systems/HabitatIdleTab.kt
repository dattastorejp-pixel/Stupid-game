package com.example.ui.systems

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BUILDINGS
import com.example.ui.components.CyberButton
import com.example.ui.components.KeyValRow
import com.example.ui.components.MiniNote
import com.example.ui.components.SectionHeader
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.BorderBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.VoidBlack
import com.example.viewmodel.GameViewModel
import kotlin.math.floor
import kotlin.math.roundToInt

@Composable
fun HabitatTabContent(vm: GameViewModel, refreshVersion: Long) {
    val s = remember(refreshVersion) { vm.state }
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
            Text("${b.name} Lv$lv", color = BoneWhite, fontSize = 11.sp)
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
