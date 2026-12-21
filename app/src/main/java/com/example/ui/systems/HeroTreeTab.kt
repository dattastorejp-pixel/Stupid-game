package com.example.ui.systems

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.GEM_LIBRARY
import com.example.model.GemInstance
import com.example.model.STAT_NAMES
import com.example.model.SUPPORT_LIBRARY
import com.example.model.StatDelta
import com.example.model.WEAPON_ARCHETYPES
import com.example.systems.BuildSystem
import com.example.systems.PASSIVE_TREE
import com.example.ui.components.ButtonTone
import com.example.ui.components.CyberButton
import com.example.ui.components.KeyValRow
import com.example.ui.components.MiniNote
import com.example.ui.components.PillBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.VoidPanelCard
import com.example.ui.components.formatSignedPct
import com.example.ui.components.gemIconRes
import com.example.ui.components.weaponIconRes
import com.example.ui.theme.AcidLime
import com.example.ui.theme.AshSlate
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.BorderBlue
import com.example.ui.theme.BrightSlate
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MutedTeal
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.PanelBg
import com.example.ui.theme.SoftCyan
import com.example.ui.theme.SpectralViolet
import com.example.ui.theme.VoidBlack
import com.example.viewmodel.GameViewModel
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HeroTabContent(vm: GameViewModel, refreshVersion: Long) {
    val s = remember(refreshVersion) { vm.state }
    val st = BuildSystem.computeStats(s)
    val resources = s.idle.resources
    val rawStock = floor(resources.raw).toInt()

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_core_overclock),
            contentDescription = "Hero Core",
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(32.dp)
        )
        SectionHeader("Hero Core")
    }
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        KeyValRow("Hero Level", "${s.hero.level} · ${floor(s.hero.xp).toInt()}/${s.hero.xpNext.toInt()} XP")
        KeyValRow("Job Level", "${s.hero.jobLevel} · ${floor(s.hero.jobXp).toInt()}/${s.hero.jobXpNext.toInt()} XP")
        KeyValRow("Passive / Attribute / Job Pts", "${s.hero.passivePoints} / ${s.hero.attributePoints} / ${s.hero.jobPoints}")
        KeyValRow("Max HP", st.maxHp.roundToInt().toString())
        KeyValRow("Damage / Fire Rate", "×${String.format("%.2f", st.dmgMult)} / ×${String.format("%.2f", st.rateMult)}")
        KeyValRow("Heat / Movement", "×${String.format("%.2f", st.heatMult)} / ×${String.format("%.2f", st.moveMult)}")
        KeyValRow("XP / Luck", "×${String.format("%.2f", st.xpMult)} / ×${String.format("%.2f", st.luckMult)}")
        KeyValRow("Crit / Dodge", "${String.format("%.1f", st.crit * 100)}% / ${String.format("%.1f", st.dodge * 100)}%")
        KeyValRow("Armor / Evasion / Ward", "${st.armor.roundToInt()} / ${st.evasion.roundToInt()} / ${st.ward.roundToInt()}")
        KeyValRow("Projectile Mods", "Multi +${st.multishot} · Pierce +${st.pierce} · Chain +${st.chain} · Bounce +${st.bounce}")
        KeyValRow("Fire / Ice / Lightning", "×${String.format("%.2f", st.elemMult["fire"] ?: 1.0)} · ×${String.format("%.2f", st.elemMult["ice"] ?: 1.0)} · ×${String.format("%.2f", st.elemMult["lightning"] ?: 1.0)}")
        KeyValRow("Crafting Stock", "$rawStock RAW")
    }

    SectionHeader("Attribute Allocation · 2 points per level")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        Text(
            "Each attribute has a distinct combat effect. Spend points here; attributes are saved immediately.",
            color = SoftCyan,
            fontSize = 10.sp
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            for (stat in STAT_NAMES) {
                val value = s.hero.stats[stat] ?: 5
                Column(
                    modifier = Modifier
                        .background(PanelBg, RoundedCornerShape(4.dp))
                        .border(1.dp, BorderBlue, RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text("$stat  $value", color = NeonCyan, fontSize = 11.sp)
                    if (s.hero.attributePoints > 0 && value < 100) {
                        CyberButton("+1", tone = ButtonTone.GREEN) { vm.allocateHeroStat(stat) }
                    } else {
                        MiniNote(if (value >= 100) "MAX" else "NO POINTS")
                    }
                }
            }
        }
    }

    SectionHeader("Combat Passive Tree · ${s.hero.passives.size}/${PASSIVE_TREE.nodes.size - 1} allocated")
    VoidPanelCard(capDp = 22.dp, contentPadding = 12.dp, modifier = Modifier.fillMaxWidth()) {
        Text("Build direct combat power: attack, defense, attack speed, multishot, pierce, fire, ice, lightning, chain and bounce. Attributes remain in Attribute Allocation above.", color = SoftCyan, fontSize = 10.sp)
        PassiveTreeCanvas(vm, refreshVersion)
    }

    SectionHeader("Weapon Loadout · 5 slots")
    Text("Job Points upgrade weapons. Each upgrade increases that weapon's base damage by 15%.", color = SoftCyan, fontSize = 10.sp)
    s.hero.weapons.forEachIndexed { i, w ->
        val arch = WEAPON_ARCHETYPES.find { it.id == w.arch }
        VoidPanelCard(
            capDp = 22.dp,
            contentPadding = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (i == s.hero.activeWeapon) Modifier.border(1.dp, AcidLime, RoundedCornerShape(4.dp))
                    else Modifier
                )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = weaponIconRes(w.arch)),
                        contentDescription = w.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(44.dp)
                    )
                    Text("${i + 1}. ${w.name} · Lv${w.level}", color = BoneWhite, fontSize = 11.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    CyberButton(
                        text = if (i == s.hero.activeWeapon) "ACTIVE" else "EQUIP",
                        tone = if (i == s.hero.activeWeapon) ButtonTone.GREEN else ButtonTone.DEFAULT
                    ) { vm.selectWeapon(i) }
                    val upgradeCost = ((w.level + 2) / 3).coerceAtLeast(1)
                    if (w.level < 30 && s.hero.jobPoints >= upgradeCost) {
                        CyberButton("UP · ${upgradeCost} JP", tone = ButtonTone.GOLD) { vm.upgradeHeroWeapon(i) }
                    } else {
                        MiniNote(if (w.level >= 30) "MAX" else "NEED ${upgradeCost} JP")
                    }
                }
            }
            if (arch != null) {
                MiniNote("${arch.dmg.toInt()} base dmg · ${arch.rate}s interval · ${arch.proj} projectiles · ${arch.elem} · heat ${arch.heat}")
            }
            Text("Weapon Mods · ${w.mods.size}/3", color = NeonCyan, fontSize = 10.sp)
            if (w.mods.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (modId in w.mods) {
                        val modName = SUPPORT_LIBRARY.find { it.id == modId }?.name ?: modId
                        val modFx = weaponModEffectText(modId)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(PanelBg, RoundedCornerShape(4.dp))
                                .border(1.dp, BorderBlue, RoundedCornerShape(4.dp))
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                                Text(modName, color = BoneWhite, fontSize = 11.sp)
                                if (modFx.isNotEmpty()) {
                                    Text(modFx, color = AcidLime, fontSize = 10.sp)
                                }
                            }
                            CyberButton("REMOVE · +10R") { vm.removeHeroWeaponMod(i, modId) }
                        }
                    }
                }
            }
            if (w.mods.size < 3) {
                val canAffordMod = resources.raw >= 20.0
                if (!canAffordMod) {
                    MiniNote("Stock: ${rawStock}/20 RAW — earn RAW to install.")
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (mod in SUPPORT_LIBRARY) {
                        if (mod.id !in w.mods) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(PanelBg, RoundedCornerShape(4.dp))
                                    .border(1.dp, BorderBlue, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                                    Text(mod.name, color = BoneWhite, fontSize = 11.sp)
                                    Text(weaponModEffectText(mod.id), color = MutedTeal, fontSize = 10.sp)
                                }
                                CyberButton("+ ${mod.name} · 20R", enabled = canAffordMod) {
                                    vm.addHeroWeaponMod(i, mod.id)
                                }
                            }
                        }
                    }
                }
            } else {
                MiniNote("All weapon mod slots are occupied.")
            }
        }
    }

    SectionHeader("Skill Gems · ${s.hero.gems.size}/6 equipped")
    MiniNote("Craft a gem for 30 RAW (Stock: ${rawStock} RAW). Job Points level gems; 1 Essence awakens a Lv10+ gem.")
    if (s.hero.gems.isEmpty()) MiniNote("No skill gems equipped. Craft one below.")
    for (g in s.hero.gems) {
        val gemDef = GEM_LIBRARY.find { it.id == g.id }
        VoidPanelCard(
            capDp = 22.dp,
            contentPadding = 10.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = gemIconRes(g.id)),
                        contentDescription = g.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(38.dp)
                    )
                    Text("${g.name} Lv${g.level}${if (g.awakened) " ★" else ""} [${g.elem}]", color = BoneWhite, fontSize = 11.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (g.level < 20 && s.hero.jobPoints > 0) {
                        CyberButton("LV+ · 1 JP") { vm.levelGem(g.uid) }
                    } else {
                        MiniNote(if (g.level >= 20) "MAX" else "NEED 1 JP")
                    }
                    if (!g.awakened && g.level >= 10 && s.progression.prestige.essence > 0) {
                        CyberButton("AWAKEN · 1E", tone = ButtonTone.GOLD) { vm.awakenGem(g.uid) }
                    } else {
                        MiniNote(if (g.awakened) "AWAKENED" else "LV10 + 1E")
                    }
                }
            }
            if (gemDef != null) {
                MiniNote("Role: ${gemDef.desc}")
            }
            Text("Current effect: ${gemCurrentEffectText(g)}", color = AcidLime, fontSize = 10.sp)
            if (g.supports.isNotEmpty()) {
                Text("Net with links: ${gemCombinedEffectText(g)}", color = SoftCyan, fontSize = 10.sp)
            }
            CyberButton("SALVAGE GEM · +15R", tone = ButtonTone.GOLD) { vm.removeGem(g.uid) }
            for (sup in g.supports) {
                val maxLv = BuildSystem.MAX_SUPPORT_LEVEL
                val isMax = sup.level >= maxLv
                val upCost = BuildSystem.supportUpgradeCost(sup.level).toInt()
                val canUpgradeSup = !isMax && resources.raw >= upCost
                val refund = BuildSystem.supportSalvageRefund(sup.level).toInt()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PanelBg, RoundedCornerShape(4.dp))
                        .border(1.dp, BorderBlue, RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "LINKED: ${sup.name} · Lv${sup.level}/$maxLv",
                            color = SoftCyan,
                            fontSize = 10.sp
                        )
                        if (isMax) {
                            PillBadge("MAX", status = true)
                        }
                    }
                    Text(
                        supportEffectText(sup.effect, sup.addProj, sup.addPierce, sup.addChain, sup.addEcho),
                        color = AcidLime,
                        fontSize = 10.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!isMax) {
                            CyberButton(
                                text = "LV+ · ${upCost}R",
                                tone = if (canUpgradeSup) ButtonTone.GREEN else ButtonTone.DEFAULT,
                                enabled = canUpgradeSup,
                                modifier = Modifier.weight(1f)
                            ) { vm.upgradeSupport(g.uid, sup.uid) }
                        }
                        CyberButton(
                            text = "UNLINK · +${refund}R",
                            tone = ButtonTone.RED,
                            modifier = Modifier.weight(1f)
                        ) { vm.removeSupport(g.uid, sup.uid) }
                    }
                }
            }
        }
    }

    val canCraftBySlots = s.hero.gems.size < 6
    val canAffordGem = resources.raw >= 30.0
    Text("Craft Skill Gem · 30 RAW (Stock: ${rawStock} RAW)", color = NeonCyan, fontSize = 11.sp)
    if (!canCraftBySlots) {
        MiniNote("All 6 skill gem slots are occupied. Salvage a gem above to free a slot.")
    } else if (!canAffordGem) {
        MiniNote("Need 30 RAW to craft (you have ${rawStock} RAW).")
    }
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        for (gemDef in GEM_LIBRARY) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PanelBg, RoundedCornerShape(4.dp))
                    .border(1.dp, BorderBlue, RoundedCornerShape(4.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = gemIconRes(gemDef.id)),
                        contentDescription = gemDef.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(34.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("${gemDef.name} [${gemDef.elem}]", color = BoneWhite, fontSize = 11.sp)
                        Text(gemDef.desc, color = MutedTeal, fontSize = 10.sp)
                    }
                }
                CyberButton(
                    text = "+ CRAFT · 30R",
                    tone = if (canCraftBySlots && canAffordGem) ButtonTone.GREEN else ButtonTone.DEFAULT,
                    enabled = canCraftBySlots && canAffordGem
                ) { vm.addGem(gemDef.id) }
            }
        }
    }

    SectionHeader("Support Gems · 3 links per skill")
    MiniNote("Each support costs 15 RAW (Stock: ${rawStock} RAW) and can be upgraded up to Lv${BuildSystem.MAX_SUPPORT_LEVEL} with RAW.")
    if (s.hero.gems.isEmpty()) {
        MiniNote("Craft a skill gem above to link supports:")
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (sup in SUPPORT_LIBRARY) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PanelBg, RoundedCornerShape(4.dp))
                        .border(1.dp, BorderBlue, RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(sup.name, color = BoneWhite, fontSize = 11.sp)
                    Text(
                        supportEffectText(sup.effect, sup.addProj, sup.addPierce, sup.addChain, sup.addEcho),
                        color = AcidLime,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
    val canAffordSupport = resources.raw >= 15.0
    for (g in s.hero.gems) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Image(
                painter = painterResource(id = gemIconRes(g.id)),
                contentDescription = g.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(22.dp)
            )
            Text("${g.name} · ${g.supports.size}/3 links", color = NeonCyan, fontSize = 11.sp)
        }
        if (g.supports.size >= 3) {
            MiniNote("All 3 support slots linked on ${g.name}.")
        } else {
            if (!canAffordSupport) {
                MiniNote("Need 15 RAW to link (you have ${rawStock} RAW).")
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (sup in SUPPORT_LIBRARY) {
                    if (g.supports.none { it.id == sup.id }) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(PanelBg, RoundedCornerShape(4.dp))
                                .border(1.dp, BorderBlue, RoundedCornerShape(4.dp))
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                                Text(sup.name, color = BoneWhite, fontSize = 11.sp)
                                Text(
                                    supportEffectText(sup.effect, sup.addProj, sup.addPierce, sup.addChain, sup.addEcho),
                                    color = AcidLime,
                                    fontSize = 10.sp
                                )
                            }
                            CyberButton("LINK · 15R", enabled = canAffordSupport) { vm.addSupport(g.uid, sup.id) }
                        }
                    }
                }
            }
        }
    }
}


private fun weaponModEffectText(modId: String): String = when (modId) {
    "multishot" -> "+1 shot"
    "pierce" -> "+1 pierce"
    "chain" -> "+1 chain"
    "echo" -> "+1 echo bounce"
    else -> ""
}

private fun supportEffectText(
    effect: StatDelta,
    addProj: Int,
    addPierce: Int,
    addChain: Int,
    addEcho: Int
): String {
    val parts = mutableListOf<String>()
    if (addProj > 0) parts += "+$addProj shot${if (addProj > 1) "s" else ""}"
    if (addPierce > 0) parts += "+$addPierce pierce"
    if (addChain > 0) parts += "+$addChain chain"
    if (addEcho > 0) parts += "+$addEcho echo bounce"
    if (effect.dmgMult != 0.0) parts += "${formatSignedPct(effect.dmgMult)} dmg"
    if (effect.rateMult != 0.0) parts += "${formatSignedPct(effect.rateMult)} rate"
    return parts.joinToString(" · ")
}

private fun gemCurrentEffectText(g: GemInstance): String {
    val elemBonus = 0.15 * g.level / 20.0
    val parts = mutableListOf(
        "${formatSignedPct(g.dmgMult)} dmg",
        "${formatSignedPct(elemBonus)} ${g.elem} dmg"
    )
    if (g.rateMult != 0.0) {
        parts.add(1, "${formatSignedPct(g.rateMult)} rate")
    }
    return parts.joinToString(" · ")
}

private fun gemCombinedEffectText(g: GemInstance): String {
    val elemBonus = 0.15 * g.level / 20.0
    val netDmg = g.dmgMult + g.supports.sumOf { it.effect.dmgMult }
    val netRate = g.rateMult + g.supports.sumOf { it.effect.rateMult }
    val totalProj = g.supports.sumOf { it.addProj }
    val totalPierce = g.supports.sumOf { it.addPierce }
    val totalChain = g.supports.sumOf { it.addChain }
    val totalEcho = g.supports.sumOf { it.addEcho }
    val parts = mutableListOf(
        "${formatSignedPct(netDmg)} dmg",
        "${formatSignedPct(elemBonus)} ${g.elem} dmg"
    )
    if (netRate != 0.0) parts.add(1, "${formatSignedPct(netRate)} rate")
    if (totalProj > 0) parts += "+$totalProj shot${if (totalProj > 1) "s" else ""}"
    if (totalPierce > 0) parts += "+$totalPierce pierce"
    if (totalChain > 0) parts += "+$totalChain chain"
    if (totalEcho > 0) parts += "+$totalEcho echo bounce"
    return parts.joinToString(" · ")
}


@Composable
private fun PassiveTreeCanvas(vm: GameViewModel, refreshVersion: Long) {
    val s = remember(refreshVersion) { vm.state }
    val allocated = s.hero.passives.toHashSet().apply { add("start") }
    var selectedId by remember { mutableStateOf("start") }
    var zoom by remember { mutableStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    val selectedNode = PASSIVE_TREE.nodeById[selectedId] ?: PASSIVE_TREE.nodeById.getValue("start")
    val canAllocate = BuildSystem.canAllocatePassive(s, selectedNode.id)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Pinch to zoom · drag to pan · tap a node to inspect it.", color = SoftCyan, fontSize = 10.sp)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(VoidBlack, RoundedCornerShape(4.dp))
                .border(1.dp, BorderBlue, RoundedCornerShape(4.dp))
                .testTag("passive_tree_canvas")
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, gesturePan, gestureZoom, _ ->
                        val nextZoom = (zoom * gestureZoom).coerceIn(0.75f, 4.0f)
                        val factor = nextZoom / zoom
                        pan = Offset(
                            centroid.x - (centroid.x - pan.x) * factor + gesturePan.x,
                            centroid.y - (centroid.y - pan.y) * factor + gesturePan.y
                        )
                        zoom = nextZoom
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val sx = size.width / 960f
                        val sy = size.height / 640f
                        val hitRadiusPx = 26.dp.toPx().toDouble()
                        val nearest = PASSIVE_TREE.nodes
                            .map { node ->
                                val x = node.x.toFloat() * sx * zoom + pan.x
                                val y = node.y.toFloat() * sy * zoom + pan.y
                                node to hypot((x - offset.x).toDouble(), (y - offset.y).toDouble())
                            }
                            .minByOrNull { it.second }
                        if (nearest != null && nearest.second <= hitRadiusPx) {
                            selectedId = nearest.first.id
                        }
                    }
                }
        ) {
            if (refreshVersion < 0L) return@Canvas
            clipRect {
                drawRect(VoidBlack)
                val sx = size.width / 960f
                val sy = size.height / 640f

                for ((a, b) in PASSIVE_TREE.edges) {
                    val na = PASSIVE_TREE.nodeById[a] ?: continue
                    val nb = PASSIVE_TREE.nodeById[b] ?: continue
                    val active = a in allocated && b in allocated
                    drawLine(
                        color = if (active) ElectricCyan else BorderBlue,
                        start = Offset(na.x.toFloat() * sx * zoom + pan.x, na.y.toFloat() * sy * zoom + pan.y),
                        end = Offset(nb.x.toFloat() * sx * zoom + pan.x, nb.y.toFloat() * sy * zoom + pan.y),
                        strokeWidth = (if (active) 2.6f else 1.2f) * zoom.coerceAtLeast(0.8f)
                    )
                }
                for (node in PASSIVE_TREE.nodes) {
                    val isAllocated = node.id in allocated
                    val isSelected = node.id == selectedId
                    val fill = when {
                        isAllocated -> AcidLime
                        node.type == "keystone" -> SpectralViolet
                        node.type == "cluster" -> BrightSlate
                        else -> AshSlate
                    }
                    val baseRadius = when (node.type) {
                        "start" -> 11f
                        "keystone" -> 9f
                        "cluster" -> 7f
                        else -> 5f
                    }
                    val center = Offset(
                        node.x.toFloat() * sx * zoom + pan.x,
                        node.y.toFloat() * sy * zoom + pan.y
                    )
                    drawCircle(fill, radius = baseRadius * zoom, center = center)
                    drawCircle(
                        color = if (isSelected) BoneWhite else if (isAllocated) AcidLime else BrightSlate,
                        radius = (baseRadius + if (isSelected) 4f else 1.5f) * zoom,
                        center = center,
                        style = Stroke(width = (if (isSelected) 2.5f else 1.2f) * zoom.coerceAtLeast(0.8f))
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("VIEW ×${String.format("%.1f", zoom)}", color = SoftCyan, fontSize = 10.sp)
            CyberButton("RESET VIEW") {
                zoom = 1f
                pan = Offset.Zero
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(PanelBg, RoundedCornerShape(4.dp))
                .border(1.dp, if (canAllocate) ElectricCyan else BorderBlue, RoundedCornerShape(4.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("${selectedNode.name} · ${selectedNode.type.uppercase()}", color = NeonCyan, fontSize = 12.sp)
            val statText = selectedNode.stats.entries.joinToString(" · ") { (key, value) ->
                when (key) {
                    "ATK", "ATKSPD", "FIRE", "ICE", "LIGHTNING" -> "${key} +${(value * 100).roundToInt()}%"
                    "DEF" -> "DEF +${value.roundToInt()}"
                    "MULTISHOT" -> "MULTISHOT +${value.roundToInt()}"
                    "PIERCE" -> "PIERCE +${value.roundToInt()}"
                    "CHAIN" -> "LIGHTNING CHAIN +${value.roundToInt()}"
                    "BOUNCE" -> "BOUNCE +${value.roundToInt()}"
                    else -> "${key} +${value.roundToInt()}"
                }
            }
            val description = selectedNode.desc.ifBlank {
                if (statText.isNotBlank()) statText else "The origin of your hero's passive build."
            }
            Text(description, color = SoftCyan, fontSize = 10.sp)
            if (statText.isNotBlank() && selectedNode.desc.isNotBlank()) {
                Text(statText, color = NeonGreen, fontSize = 10.sp)
            }
            when {
                selectedNode.id in allocated -> MiniNote("ALLOCATED · this node's effects are active.")
                canAllocate -> CyberButton("ALLOCATE · 1 PASSIVE POINT", tone = ButtonTone.GREEN) {
                    vm.allocatePassive(selectedNode.id)
                }
                s.hero.passivePoints <= 0 -> MiniNote("Need a Passive Point. Earn one each Hero Level.")
                else -> MiniNote("LOCKED PATH · allocate an adjacent node first.")
            }
            if (s.hero.passives.isNotEmpty() && s.progression.prestige.essence > 0) {
                CyberButton("REFUND TREE · 1 ESSENCE", tone = ButtonTone.GOLD) { vm.refundHeroTree() }
            } else if (s.hero.passives.isNotEmpty()) {
                MiniNote("Tree refund requires 1 Essence.")
            }
        }
    }
}
