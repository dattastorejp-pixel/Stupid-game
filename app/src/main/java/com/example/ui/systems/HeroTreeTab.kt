package com.example.ui.systems

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GEM_LIBRARY
import com.example.model.STAT_NAMES
import com.example.model.SUPPORT_LIBRARY
import com.example.model.WEAPON_ARCHETYPES
import com.example.systems.BuildSystem
import com.example.systems.PASSIVE_TREE
import com.example.ui.components.ButtonTone
import com.example.ui.components.CyberButton
import com.example.ui.components.KeyValRow
import com.example.ui.components.MiniNote
import com.example.ui.components.PillBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.BorderBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.VoidBlack
import com.example.viewmodel.GameViewModel
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HeroTabContent(vm: GameViewModel) {
    val s = vm.state
    val st = BuildSystem.computeStats(s)

    SectionHeader("Hero Stats")
    KeyValRow("Level", "${s.hero.level} (${floor(s.hero.xp).toInt()}/${s.hero.xpNext.toInt()} XP)")
    KeyValRow("Job Level", "${s.hero.jobLevel} (${floor(s.hero.jobXp).toInt()}/${s.hero.jobXpNext.toInt()})")
    KeyValRow("Passive Points", s.hero.passivePoints.toString())
    KeyValRow("Job Points", s.hero.jobPoints.toString())
    KeyValRow("Max HP", st.maxHp.roundToInt().toString())
    KeyValRow("Damage Mult", "×${String.format("%.2f", st.dmgMult)}")
    KeyValRow("Rate Mult", "×${String.format("%.2f", st.rateMult)}")
    KeyValRow("Crit", "${String.format("%.1f", st.crit * 100)}%")
    KeyValRow("Armor / Evasion / Ward", "${st.armor.roundToInt()} / ${st.evasion.roundToInt()} / ${st.ward.roundToInt()}")

    SectionHeader("Base Stats")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (k in STAT_NAMES) {
            PillBadge("$k: ${s.hero.stats[k] ?: 5}")
        }
    }

    SectionHeader("Passive Tree (tap node to allocate)")
    PassiveTreeCanvas(vm)

    SectionHeader("Weapons (5 Loadout Slots)")
    s.hero.weapons.forEachIndexed { i, w ->
        val arch = WEAPON_ARCHETYPES.find { it.id == w.arch }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("${i + 1}. ${w.name} Lv${w.level}", color = Color(0xFFCCFFEE), fontSize = 11.sp)
            CyberButton(
                text = if (i == s.hero.activeWeapon) "ACTIVE" else "EQUIP",
                tone = if (i == s.hero.activeWeapon) ButtonTone.GREEN else ButtonTone.DEFAULT
            ) { vm.selectWeapon(i) }
        }
        if (arch != null) {
            MiniNote("${arch.dmg.toInt()} dmg · ${arch.rate}s · ${arch.proj} proj · ${arch.elem} · heat ${arch.heat}")
        }
    }

    SectionHeader("Skill Gems (up to 6)")
    for (g in s.hero.gems) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "${g.name} Lv${g.level}${if (g.awakened) " ★" else ""} [${g.elem}]",
                color = Color(0xFFCCFFEE),
                fontSize = 11.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                CyberButton("LV+") { vm.levelGem(g.uid) }
                CyberButton("AWAKEN", tone = ButtonTone.GOLD) { vm.awakenGem(g.uid) }
            }
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (g in GEM_LIBRARY) {
            CyberButton("+ ${g.name}") { vm.addGem(g.id) }
        }
    }

    SectionHeader("Support Gems")
    for (g in s.hero.gems) {
        for (sup in g.supports) {
            MiniNote("${g.name} ← ${sup.name}")
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (g in s.hero.gems) {
            for (sup in SUPPORT_LIBRARY) {
                CyberButton("${g.name}+${sup.name}") { vm.addSupport(g.uid, sup.id) }
            }
        }
    }
}

@Composable
private fun PassiveTreeCanvas(vm: GameViewModel) {
    val s = vm.state
    val allocated = s.hero.passives.toHashSet().apply { add("start") }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .background(VoidBlack, RoundedCornerShape(3.dp))
            .border(1.dp, BorderBlue, RoundedCornerShape(3.dp))
            .testTag("passive_tree_canvas")
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val sx = size.width / 960f
                    val sy = size.height / 640f
                    val mx = offset.x / sx
                    val my = offset.y / sy
                    var bestId: String? = null
                    var bd = 1e9
                    for (n in PASSIVE_TREE.nodes) {
                        val d = hypot(n.x - mx, n.y - my)
                        if (d < bd) {
                            bd = d
                            bestId = n.id
                        }
                    }
                    if (bestId != null && bd < 35.0) {
                        vm.allocatePassive(bestId)
                    }
                }
            }
    ) {
        drawRect(VoidBlack)
        val sx = size.width / 960f
        val sy = size.height / 640f

        for ((a, b) in PASSIVE_TREE.edges) {
            val na = PASSIVE_TREE.nodeById[a] ?: continue
            val nb = PASSIVE_TREE.nodeById[b] ?: continue
            val active = a in allocated && b in allocated
            drawLine(
                color = if (active) ElectricCyan else BorderBlue,
                start = Offset(na.x.toFloat() * sx, na.y.toFloat() * sy),
                end = Offset(nb.x.toFloat() * sx, nb.y.toFloat() * sy),
                strokeWidth = if (active) 2.5f else 1.2f
            )
        }
        for (n in PASSIVE_TREE.nodes) {
            val isAlloc = n.id in allocated
            val fill = when {
                isAlloc -> ElectricCyan
                n.type == "keystone" -> Color(0xFFAA8844)
                n.type == "cluster" -> Color(0xFF2A4A6A)
                else -> Color(0xFF1A2A3A)
            }
            val r = when (n.type) {
                "keystone" -> 9f
                "cluster" -> 7f
                else -> 5f
            }
            val center = Offset(n.x.toFloat() * sx, n.y.toFloat() * sy)
            drawCircle(fill, radius = r, center = center)
            drawCircle(
                color = if (isAlloc) NeonCyan else Color(0xFF2A4A6A),
                radius = r,
                center = center,
                style = Stroke(1.5f)
            )
        }
    }
}
