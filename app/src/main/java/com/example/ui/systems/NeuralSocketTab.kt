package com.example.ui.systems

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.SOCKET_ITEMS
import com.example.systems.NeuralSystem
import com.example.ui.components.ButtonTone
import com.example.ui.components.CyberButton
import com.example.ui.components.KeyValRow
import com.example.ui.components.MiniNote
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AcidLime
import com.example.ui.theme.AshSlate
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.PanelBg
import com.example.ui.theme.SignalRed
import com.example.ui.theme.SpectralViolet
import com.example.viewmodel.GameViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NeuralTabContent(vm: GameViewModel, refreshVersion: Long) {
    val s = remember(refreshVersion) { vm.state }
    val clearMode by vm.clearSocketMode.collectAsStateWithLifecycle()

    SectionHeader("Neural Socket Grid (5×5)")
    Column(
        modifier = Modifier.widthIn(max = 260.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        for (row in 0 until 5) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (col in 0 until 5) {
                    val idx = row * 5 + col
                    val cell = s.hero.sockets.getOrNull(idx)
                    val (borderColor, bgColor) = when (cell?.polarity) {
                        "cyan" -> AcidLime to Color(0xFF14200B)
                        "magenta" -> SpectralViolet to Color(0xFF1E112E)
                        "amber" -> SignalRed to Color(0xFF260B12)
                        else -> AshSlate to PanelBg
                    }
                    val label = cell?.item?.name?.split(" ")?.firstOrNull()
                        ?: cell?.polarity?.first()?.uppercase()
                        ?: "·"
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .aspectRatio(1f)
                            .background(bgColor, RoundedCornerShape(3.dp))
                            .border(1.dp, borderColor, RoundedCornerShape(3.dp))
                            .clickable { vm.tapSocketCell(idx) }
                            .testTag("socket_cell_$idx")
                    ) {
                        Text(
                            text = label,
                            color = BoneWhite,
                            fontSize = 9.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
    MiniNote("Tap a cell to install the selected chip (or cycle). Toggle Clear Mode to remove.")
    CyberButton(
        text = if (clearMode) "CLEAR MODE: ON (TAP CELL TO REMOVE)" else "CLEAR MODE: OFF",
        tone = if (clearMode) ButtonTone.RED else ButtonTone.DEFAULT
    ) { vm.toggleClearSocketMode() }

    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (it in SOCKET_ITEMS) {
            CyberButton(
                text = "${it.name} (${it.polarity})",
                tone = if (s.selectedSocketItem == it.id) ButtonTone.GREEN else ButtonTone.DEFAULT
            ) { vm.selectSocketItem(it.id) }
        }
    }
    KeyValRow("Polarity Bonus", "+${String.format("%.1f", NeuralSystem.socketPolarityBonus(s) * 100)}%")

    SectionHeader("Order / Glitch Alignment")
    KeyValRow("Order", s.hero.orderAlignment.toString())
    KeyValRow("Glitch", s.hero.glitchAlignment.toString())
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        CyberButton("+Order") { vm.alignOrder() }
        CyberButton("+Glitch") { vm.alignGlitch() }
    }

    SectionHeader("Implants")
    for (imp in s.hero.implants) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("${imp.name} (wear ${imp.wear.roundToInt()}%)", color = BoneWhite, fontSize = 11.sp)
            CyberButton("RECALIBRATE (5 ref)") { vm.recalibrateImplant(imp.uid) }
        }
    }
    CyberButton("+ ROLL IMPLANT") { vm.addImplant() }

    SectionHeader("Mutations / Corruption")
    KeyValRow("Corruption", s.hero.corruption.toString())
    for (m in s.hero.mutations) MiniNote(m.name)
    CyberButton("+ MUTATE (adds corruption)") { vm.addMutation() }

    SectionHeader("Relics")
    for (r in s.hero.relics) MiniNote(r.name)
    CyberButton("+ ROLL RELIC") { vm.addRelic() }
}
