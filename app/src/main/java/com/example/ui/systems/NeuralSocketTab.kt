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
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.text.font.FontWeight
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
import com.example.ui.components.PillBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.VoidPanelCard
import com.example.ui.components.formatSignedPct
import com.example.ui.components.formatStatDelta
import com.example.ui.theme.AcidLime
import com.example.ui.theme.AshSlate
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.BorderBlue
import com.example.ui.theme.BrightViolet
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.MutedTeal
import com.example.ui.theme.PanelBg
import com.example.ui.theme.SignalRed
import com.example.ui.theme.SpectralViolet
import com.example.viewmodel.GameViewModel
import kotlin.math.floor
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NeuralTabContent(vm: GameViewModel, refreshVersion: Long) {
    val s = remember(refreshVersion) { vm.state }
    val clearMode by vm.clearSocketMode.collectAsStateWithLifecycle()
    val refinedStock = floor(s.idle.resources.refined).toInt()
    val polBonus = NeuralSystem.socketPolarityBonus(s)

    SectionHeader("Neural Socket Grid (5×5)")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("MATCHING ADJACENCY", color = BoneWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                MiniNote("+1% dmg per orthogonal matching polarity pair")
            }
            PillBadge("+${String.format("%.0f", polBonus * 100)}% DMG", status = polBonus > 0.0)
        }

        Column(
            modifier = Modifier
                .widthIn(max = 276.dp)
                .align(Alignment.CenterHorizontally)
                .padding(vertical = 4.dp),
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
                                fontWeight = if (cell?.item != null) FontWeight.Bold else FontWeight.Normal,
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
            tone = if (clearMode) ButtonTone.RED else ButtonTone.DEFAULT,
            modifier = Modifier.fillMaxWidth()
        ) { vm.toggleClearSocketMode() }

        Text("SELECT CHIP TO INSTALL", color = BrightViolet, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (it in SOCKET_ITEMS) {
                val selected = s.selectedSocketItem == it.id && !clearMode
                val polColor = when (it.polarity) {
                    "cyan" -> AcidLime
                    "magenta" -> BrightViolet
                    else -> SignalRed
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .background(if (selected) Color(0xFF1A2210) else PanelBg, RoundedCornerShape(4.dp))
                        .border(1.dp, if (selected) AcidLime else BorderBlue, RoundedCornerShape(4.dp))
                        .clickable { vm.selectSocketItem(it.id) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(it.name, color = BoneWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "[${it.polarity.uppercase()}]",
                                color = polColor,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        val corruptNote = if (it.corrupt) " · 30% paints empty neighbor Magenta" else ""
                        Text(
                            "${formatStatDelta(it.effect)}$corruptNote",
                            color = if (selected) AcidLime else MutedTeal,
                            fontSize = 10.sp
                        )
                    }
                    PillBadge(if (selected) "EQUIPPED" else "SELECT", status = if (selected) true else null)
                }
            }
        }
    }

    SectionHeader("Order / Glitch Alignment")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        KeyValRow("Order Alignment", "${s.hero.orderAlignment} (${formatSignedPct(s.hero.orderAlignment * 0.001)} dmg)")
        KeyValRow("Glitch Alignment", "${s.hero.glitchAlignment} (${formatSignedPct(s.hero.glitchAlignment * 0.001)} luck)")
        MiniNote("Order grants +0.1% damage per point · Glitch grants +0.1% luck per point.")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CyberButton("+ ORDER (+0.1% DMG)", tone = ButtonTone.GREEN, modifier = Modifier.weight(1f)) {
                vm.alignOrder()
            }
            CyberButton("+ GLITCH (+0.1% LUCK)", tone = ButtonTone.GOLD, modifier = Modifier.weight(1f)) {
                vm.alignGlitch()
            }
        }
    }

    SectionHeader("Cybernetic Implants · ${s.hero.implants.size} installed")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        MiniNote("Implants degrade during runs (wear reduces effectiveness). Recalibrating costs 5 Refined (Stock: $refinedStock REF).")
        if (s.hero.implants.isEmpty()) {
            MiniNote("No implants installed yet. Roll one below.")
        } else {
            for (imp in s.hero.implants) {
                val scale = (1.0 - imp.wear / 100.0).coerceAtLeast(0.0)
                val effPct = (scale * 100.0).roundToInt()
                val canRecal = imp.wear > 0.5 && s.idle.resources.refined >= 5.0
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PanelBg, RoundedCornerShape(4.dp))
                        .border(1.dp, BorderBlue, RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                        Text("${imp.name} · ${effPct}% eff (wear ${imp.wear.roundToInt()}%)", color = BoneWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(formatStatDelta(imp.effect, scale), color = AcidLime, fontSize = 10.sp)
                    }
                    CyberButton("RECALIBRATE (5 REF)", enabled = canRecal) { vm.recalibrateImplant(imp.uid) }
                }
            }
        }
        CyberButton("+ ROLL IMPLANT (FREE)", tone = ButtonTone.GOLD, modifier = Modifier.fillMaxWidth()) { vm.addImplant() }
    }

    SectionHeader("Mutations & Corruption")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        KeyValRow("Corruption", s.hero.corruption.toString())
        if (s.hero.mutations.isEmpty()) {
            MiniNote("No mutations yet. Each mutation adds +5 Corruption and a permanent run-tier perk.")
        } else {
            for (m in s.hero.mutations) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PanelBg, RoundedCornerShape(4.dp))
                        .border(1.dp, BorderBlue, RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(m.name, color = BoneWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(formatStatDelta(m.effect), color = BrightViolet, fontSize = 10.sp)
                }
            }
        }
        CyberButton("+ MUTATE (+5 CORRUPTION)", tone = ButtonTone.RED, modifier = Modifier.fillMaxWidth()) { vm.addMutation() }
    }

    SectionHeader("Void Relics · ${s.hero.relics.size} active")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        if (s.hero.relics.isEmpty()) {
            MiniNote("No relics discovered yet.")
        } else {
            for (r in s.hero.relics) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PanelBg, RoundedCornerShape(4.dp))
                        .border(1.dp, BorderBlue, RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(r.name, color = BoneWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(formatStatDelta(r.effect), color = AcidLime, fontSize = 10.sp)
                }
            }
        }
        CyberButton("+ ROLL RELIC", tone = ButtonTone.GOLD, modifier = Modifier.fillMaxWidth()) { vm.addRelic() }
    }
}
