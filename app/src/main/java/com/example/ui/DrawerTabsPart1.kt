package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.CHAOS_LEVELS
import com.example.model.CHAOS_PATRONS
import com.example.model.COMPANION_TEMPLATES
import com.example.model.GEM_LIBRARY
import com.example.model.SOCKET_ITEMS
import com.example.model.STAT_NAMES
import com.example.model.SUPPORT_LIBRARY
import com.example.model.WEAPON_ARCHETYPES
import com.example.model.WORLD_STATES
import com.example.systems.BuildSystem
import com.example.systems.PASSIVE_TREE
import com.example.ui.theme.BorderBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PanelBg
import com.example.ui.theme.VoidBlack
import com.example.viewmodel.GameViewModel
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BridgeTabContent(vm: GameViewModel) {
    val s = vm.state
    val run = s.run

    SectionHeader("Run Control")
    if (run != null && run.active) {
        KeyValRow("Score", run.score.toString())
        KeyValRow("Multiplier", "×${String.format("%.2f", run.multiplier)}")
        KeyValRow("Kills", run.kills.toString())
        KeyValRow("Gate Chain", run.gateChain.toString())
        KeyValRow("Weather", run.weather)
        KeyValRow("Entropy", "${run.entropy.roundToInt()}/100")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            CyberButton("END RUN", tone = ButtonTone.RED, modifier = Modifier.testTag("end_run_button")) {
                vm.endRun()
            }
            CyberButton("WEAPONIZE ENTROPY", modifier = Modifier.testTag("weaponize_entropy_button")) {
                vm.weaponizeEntropy()
            }
        }
    } else {
        CyberButton("▶ START RUN", tone = ButtonTone.GREEN, modifier = Modifier.testTag("start_run_button")) {
            vm.startRun()
        }
    }

    SectionHeader("Chaos System (Pre-Run)")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (c in CHAOS_LEVELS) {
            CyberButton(
                text = "C${c.level} ${c.name}",
                tone = if (s.meta.chaosLevel == c.level) ButtonTone.GREEN else ButtonTone.DEFAULT
            ) { vm.setChaosLevel(c.level) }
        }
    }
    MiniNote(CHAOS_LEVELS.getOrNull(s.meta.chaosLevel)?.desc.orEmpty())

    SectionHeader("Optional Rewarded Ad (Parody)")
    CyberButton(
        text = "▶ OPTIONAL REWARDED AD (0s, NO TRACKING, JUST DOPAMINE)",
        tone = ButtonTone.GOLD,
        modifier = Modifier.testTag("rewarded_ad_button")
    ) { vm.triggerRewardedAd() }
    MiniNote("Grants a 30s 3× damage + full heal + 2× fire rate buff.")

    SectionHeader("Anomalies / Prophecies")
    MiniNote("Anomalies: ${run?.anomalies?.joinToString(", ") { it.name }?.ifEmpty { "none" } ?: "none"}")
    MiniNote("Prophecy: ${run?.prophecy?.let { "${it.def.name} (${ceil(it.timer).toInt()}s)" } ?: "none"}")
    MiniNote("Modifiers: ${run?.modifiers?.joinToString(", ") { it.name }?.ifEmpty { "none" } ?: "none"}")

    SectionHeader("Chaos Patrons")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (p in CHAOS_PATRONS) {
            CyberButton(
                text = p.name,
                tone = if (s.hero.patronElem == p.elem) ButtonTone.GREEN else ButtonTone.DEFAULT
            ) { vm.selectPatron(p.id) }
        }
    }
    MiniNote("Current patron elem: ${s.hero.patronElem ?: "none"}")

    SectionHeader("World State Matrix")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (ws in WORLD_STATES) {
            PillBadge(ws, status = if (s.world.worldState == ws) true else null)
        }
    }
}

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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NeuralTabContent(vm: GameViewModel) {
    val s = vm.state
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
                        "cyan" -> Color(0xFF33CCFF) to Color(0xFF0A2432)
                        "magenta" -> Color(0xFFFF33CC) to Color(0xFF2A0A28)
                        "amber" -> Color(0xFFFFCC33) to Color(0xFF2A220A)
                        else -> Color(0xFF223344) to PanelBg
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
                            color = Color(0xFFCCFFEE),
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
    KeyValRow("Polarity Bonus", "+${String.format("%.1f", BuildSystem.socketPolarityBonus(s) * 100)}%")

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
            Text("${imp.name} (wear ${imp.wear.roundToInt()}%)", color = Color(0xFFCCFFEE), fontSize = 11.sp)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SquadTabContent(vm: GameViewModel) {
    val s = vm.state

    SectionHeader("Companion Roster")
    KeyValRow("Sync Rate", "${s.companions.syncRate.roundToInt()}%")
    KeyValRow("Reboot Pulse CD", "${String.format("%.1f", s.companions.rebootCd)}s")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (t in COMPANION_TEMPLATES) {
            CyberButton("+ ${t.name} (${t.role})") { vm.recruitCompanion(t.id) }
        }
    }

    SectionHeader("Formation")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (f in listOf("vwedge", "broadside", "orbit")) {
            CyberButton(
                text = f,
                tone = if (s.companions.formation == f) ButtonTone.GREEN else ButtonTone.DEFAULT
            ) { vm.setFormation(f) }
        }
    }

    SectionHeader("Active (max 3)")
    for (c in s.companions.roster) {
        val active = c.uid in s.companions.active
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "${c.name} Lv${c.level} · ${c.role} · bond ${c.bond.roundToInt()}",
                color = Color(0xFFCCFFEE),
                fontSize = 10.sp,
                modifier = Modifier.weight(1f)
            )
            CyberButton(
                text = if (active) "ACTIVE" else "ACTIVATE",
                tone = if (active) ButtonTone.GREEN else ButtonTone.DEFAULT
            ) { vm.toggleActiveCompanion(c.uid) }
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (ai in listOf("Aggressive", "Defensive", "Support", "Scavenge")) {
            CyberButton("AI: $ai") { vm.setAllCompanionsAi(ai) }
        }
    }

    SectionHeader("Reboot Pulse")
    CyberButton("⚡ REBOOT PULSE", tone = ButtonTone.GOLD) { vm.rebootPulse() }

    SectionHeader("Ghost Echo Allies")
    MiniNote("${s.companions.ghostEchoes.size} active")
    CyberButton("+ CREATE GHOST ECHO") { vm.createGhostEcho() }

    SectionHeader("Tamed Enemies (Cards → Pilots)")
    for (t in s.companions.tamed) MiniNote("${t.name} (${t.type})")

    SectionHeader("Card Fusion")
    val cardIds = s.companions.cards.map { it.id }.distinct()
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (i in cardIds.indices) {
            for (j in i + 1 until cardIds.size) {
                CyberButton("FUSE ${cardIds[i]} + ${cardIds[j]}") {
                    vm.fuseCards(cardIds[i], cardIds[j])
                }
            }
        }
    }
    MiniNote("Cards: ${s.companions.cards.size}")
}
