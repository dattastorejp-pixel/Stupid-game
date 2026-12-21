package com.example.systems

import com.example.engine.EventBus
import com.example.engine.GameEvent
import com.example.engine.makeRNG
import com.example.engine.uid
import com.example.model.ComputedStats
import com.example.model.GEM_LIBRARY
import com.example.model.GameState
import com.example.model.GemInstance
import com.example.model.ImplantInstance
import com.example.model.RESEARCH_TREE
import com.example.model.SOCKET_ITEMS
import com.example.model.STAT_NAMES
import com.example.model.SUPPORT_LIBRARY
import com.example.model.SocketChipInstance
import com.example.model.StatDelta
import com.example.model.StatEffectItem
import com.example.model.SupportGemInstance
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

data class KeystoneDef(
    val id: String,
    val name: String,
    val desc: String,
    val apply: (ComputedStats) -> Unit
)

val KEYSTONES = listOf(
    KeystoneDef("berserk", "Berserker", "+50% damage, -25% max HP") { s ->
        s.dmgMult += 0.5
        s.hpMult -= 0.25
    },
    KeystoneDef("fortress", "Fortress", "+100 armor, -20% move speed") { s ->
        s.armor += 100.0
        s.moveMult -= 0.2
    },
    KeystoneDef("frenzy", "Frenzy", "+80% fire rate, +50% heat") { s ->
        s.rateMult += 0.8
        s.heatMult += 0.5
    },
    KeystoneDef("aegis", "Aegis", "+50 ward, +10% dodge") { s ->
        s.ward += 50.0
        s.dodge += 0.1
    },
    KeystoneDef("scholar", "Scholar", "+100% XP, -30% damage") { s ->
        s.xpMult += 1.0
        s.dmgMult -= 0.3
    },
    KeystoneDef("gambler", "Gambler", "+25% LUK, +25% crit") { s ->
        s.luckMult += 0.25
        s.crit += 0.25
    },
    KeystoneDef("pyro", "Pyromaniac", "Fire damage +60%") { s ->
        s.elemMult["fire"] = (s.elemMult["fire"] ?: 1.0) + 0.6
    },
    KeystoneDef("cryo", "Cryomancer", "Ice damage +60%") { s ->
        s.elemMult["ice"] = (s.elemMult["ice"] ?: 1.0) + 0.6
    }
)

data class PassiveNode(
    val id: String,
    val x: Double,
    val y: Double,
    val type: String,
    val name: String,
    val desc: String = "",
    val keystone: String? = null,
    val stats: Map<String, Double> = emptyMap(),
    val cluster: Int = -1
)

class PassiveTreeData(
    val nodes: List<PassiveNode>,
    val edges: List<Pair<String, String>>,
    val adj: Map<String, List<String>>,
    val nodeById: Map<String, PassiveNode>
)

private fun buildPassiveTree(): PassiveTreeData {
    val rng = makeRNG(1337)
    val nodes = mutableListOf<PassiveNode>()
    val edges = mutableListOf<Pair<String, String>>()
    val nodeById = mutableMapOf<String, PassiveNode>()
    fun addNode(n: PassiveNode): PassiveNode {
        nodes.add(n)
        nodeById[n.id] = n
        return n
    }

    addNode(PassiveNode(id = "start", x = 480.0, y = 320.0, type = "start", name = "Origin"))
    val rings = listOf(8 to 110.0, 8 to 210.0, 8 to 310.0)
    var clusterIdx = 0
    rings.forEachIndexed { ri, (count, radius) ->
        for (i in 0 until count) {
            val angle = (i.toDouble() / count) * Math.PI * 2.0 + ri * 0.35
            val cx = 480.0 + cos(angle) * radius
            val cy = 320.0 + sin(angle) * radius * 0.72
            val cid = "c$clusterIdx"
            val combatStats = listOf("ATK", "DEF", "ATKSPD", "MULTISHOT", "PIERCE", "FIRE", "ICE", "LIGHTNING", "CHAIN", "BOUNCE")
            val stat = combatStats[floor(rng() * combatStats.size).toInt().coerceIn(0, combatStats.lastIndex)]
            val clusterValue = when (stat) {
                "ATK" -> 0.10
                "DEF" -> 20.0
                "ATKSPD" -> 0.08
                "FIRE", "ICE", "LIGHTNING" -> 0.25
                else -> 1.0
            }
            addNode(
                PassiveNode(
                    id = cid,
                    x = cx,
                    y = cy,
                    type = "cluster",
                    name = "$stat Cluster",
                    desc = when (stat) {
                        "ATK" -> "+10% attack damage"
                        "DEF" -> "+20 defense"
                        "ATKSPD" -> "+8% attack speed"
                        "MULTISHOT" -> "+1 projectile"
                        "PIERCE" -> "+1 projectile pierce"
                        "FIRE" -> "+25% fire damage"
                        "ICE" -> "+25% ice damage"
                        "LIGHTNING" -> "+25% lightning damage"
                        "CHAIN" -> "+1 lightning chain target"
                        else -> "+1 bounce target"
                    },
                    stats = mapOf(stat to clusterValue),
                    cluster = clusterIdx
                )
            )
            for (s in 0 until 5) {
                val a2 = (s.toDouble() / 5.0) * Math.PI * 2.0 + rng() * 0.5
                val r2 = 26.0 + rng() * 16.0
                val combatStats = listOf("ATK", "DEF", "ATKSPD", "MULTISHOT", "PIERCE", "FIRE", "ICE", "LIGHTNING", "CHAIN", "BOUNCE")
                val sstat = combatStats[floor(rng() * combatStats.size).toInt().coerceIn(0, combatStats.lastIndex)]
                val sid = "${cid}s$s"
                val minorValue = when (sstat) {
                    "ATK" -> 0.05
                    "DEF" -> 10.0
                    "ATKSPD" -> 0.04
                    "FIRE", "ICE", "LIGHTNING" -> 0.12
                    else -> 1.0
                }
                val effectText = when (sstat) {
                    "ATK" -> "+5% attack damage"
                    "DEF" -> "+10 defense"
                    "ATKSPD" -> "+4% attack speed"
                    "MULTISHOT" -> "+1 projectile"
                    "PIERCE" -> "+1 projectile pierce"
                    "FIRE" -> "+12% fire damage"
                    "ICE" -> "+12% ice damage"
                    "LIGHTNING" -> "+12% lightning damage"
                    "CHAIN" -> "+1 lightning chain target"
                    else -> "+1 bounce target"
                }
                addNode(
                    PassiveNode(
                        id = sid,
                        x = cx + cos(a2) * r2,
                        y = cy + sin(a2) * r2,
                        type = "minor",
                        name = effectText,
                        stats = mapOf(sstat to minorValue),
                        cluster = clusterIdx
                    )
                )
                edges.add(cid to sid)
            }
            if (ri == 2) {
                val k = KEYSTONES[clusterIdx % KEYSTONES.size]
                val kid = "${cid}k"
                val a3 = angle + 0.2
                addNode(
                    PassiveNode(
                        id = kid,
                        x = 480.0 + cos(a3) * (radius + 55.0),
                        y = 320.0 + sin(a3) * (radius + 55.0) * 0.72,
                        type = "keystone",
                        name = k.name,
                        desc = k.desc,
                        keystone = k.id
                    )
                )
                edges.add(cid to kid)
            }
            if (i > 0) {
                edges.add("c${clusterIdx - 1}" to cid)
            }
            clusterIdx++
        }
        // Close each orbital ring so every branch offers more than a single linear path.
        val ringStart = clusterIdx - count
        edges.add("c${clusterIdx - 1}" to "c$ringStart")
        if (ri > 0) {
            val previousRingStart = ringStart - count
            for (i in 0 until count) {
                edges.add("c${previousRingStart + i}" to "c${ringStart + i}")
            }
        }
    }
    edges.add("start" to "c0")
    edges.add("start" to "c8")
    edges.add("start" to "c16")

    val adj = mutableMapOf<String, MutableList<String>>()
    for (n in nodes) adj[n.id] = mutableListOf()
    for ((a, b) in edges) {
        adj[a]?.add(b)
        adj[b]?.add(a)
    }
    return PassiveTreeData(nodes, edges, adj, nodeById)
}

val PASSIVE_TREE: PassiveTreeData = buildPassiveTree()

object BuildSystem {
    private fun applyDelta(s: ComputedStats, d: StatDelta, scale: Double = 1.0) {
        s.dmgMult += d.dmgMult * scale
        s.hpMult += d.hpMult * scale
        s.rateMult += d.rateMult * scale
        s.heatMult += d.heatMult * scale
        s.moveMult += d.moveMult * scale
        s.xpMult += d.xpMult * scale
        s.luckMult += d.luckMult * scale
        s.crit += d.crit * scale
        s.armor += d.armor * scale
        s.evasion += d.evasion * scale
        s.ward += d.ward * scale
        s.dodge += d.dodge * scale
        if (d.allElemMult != 0.0) {
            for (el in s.elemMult.keys.toList()) {
                s.elemMult[el] = (s.elemMult[el] ?: 1.0) + d.allElemMult * scale
            }
        }
        for ((el, v) in d.elemMult) {
            s.elemMult[el] = (s.elemMult[el] ?: 1.0) + v * scale
        }
    }

    private fun syncHeroVitals(state: GameState) {
        val computed = computeStats(state)
        state.hero.maxHp = computed.maxHp
        state.hero.hp = state.hero.hp.coerceAtMost(computed.maxHp)
    }

    fun canAllocatePassive(state: GameState, nodeId: String): Boolean {
        if (nodeId == "start" || state.hero.passivePoints <= 0) return false
        if (nodeId in state.hero.passives) return false
        if (nodeId !in PASSIVE_TREE.nodeById) return false
        val allocated = state.hero.passives.toHashSet().apply { add("start") }
        return PASSIVE_TREE.adj[nodeId].orEmpty().any { it in allocated }
    }

    fun allocatePassive(state: GameState, nodeId: String, bus: EventBus): Boolean {
        if (!canAllocatePassive(state, nodeId)) return false
        state.hero.passives.add(nodeId)
        state.hero.passivePoints--
        syncHeroVitals(state)
        bus.emit(GameEvent.PassiveAllocated(nodeId))
        return true
    }

    fun allocateAttribute(state: GameState, stat: String): Boolean {
        if (stat !in STAT_NAMES || state.hero.attributePoints <= 0) return false
        val current = state.hero.stats[stat] ?: 5
        if (current >= 100) return false
        state.hero.stats[stat] = current + 1
        state.hero.attributePoints--
        syncHeroVitals(state)
        return true
    }

    fun refundPassiveTree(state: GameState): Boolean {
        val spent = state.hero.passives.size
        if (spent <= 0 || state.progression.prestige.essence < 1) return false
        state.hero.passives.clear()
        state.hero.passivePoints += spent
        state.progression.prestige.essence--
        syncHeroVitals(state)
        return true
    }

    fun upgradeWeapon(state: GameState, weaponIndex: Int): Boolean {
        val weapon = state.hero.weapons.getOrNull(weaponIndex) ?: return false
        if (!weapon.unlocked || weapon.level >= 30) return false
        val cost = ((weapon.level + 2) / 3).coerceAtLeast(1)
        if (state.hero.jobPoints < cost) return false
        state.hero.jobPoints -= cost
        weapon.level++
        return true
    }

    fun addWeaponMod(state: GameState, weaponIndex: Int, modId: String): Boolean {
        val weapon = state.hero.weapons.getOrNull(weaponIndex) ?: return false
        if (!weapon.unlocked || weapon.mods.size >= 3 || modId in weapon.mods) return false
        if (SUPPORT_LIBRARY.none { it.id == modId }) return false
        if (state.idle.resources.raw < 20.0) return false
        state.idle.resources.raw -= 20.0
        weapon.mods.add(modId)
        return true
    }

    fun removeWeaponMod(state: GameState, weaponIndex: Int, modId: String): Boolean {
        val weapon = state.hero.weapons.getOrNull(weaponIndex) ?: return false
        if (!weapon.mods.remove(modId)) return false
        state.idle.resources.raw += 10.0
        return true
    }

    fun computeStats(state: GameState): ComputedStats {
        val h = state.hero
        val s = ComputedStats(
            str = h.stats["STR"] ?: 5,
            agi = h.stats["AGI"] ?: 5,
            vit = h.stats["VIT"] ?: 5,
            intStat = h.stats["INT"] ?: 5,
            dex = h.stats["DEX"] ?: 5,
            luk = h.stats["LUK"] ?: 5
        )
        for (pid in h.passives) {
            val n = PASSIVE_TREE.nodeById[pid] ?: continue
            for ((k, v) in n.stats) {
                when (k) {
                    "ATK" -> s.dmgMult += v
                    "DEF" -> s.armor += v
                    "ATKSPD" -> s.rateMult += v
                    "MULTISHOT" -> s.multishot += v.toInt()
                    "PIERCE" -> s.pierce += v.toInt()
                    "FIRE" -> s.elemMult["fire"] = (s.elemMult["fire"] ?: 1.0) + v
                    "ICE" -> s.elemMult["ice"] = (s.elemMult["ice"] ?: 1.0) + v
                    "LIGHTNING" -> s.elemMult["lightning"] = (s.elemMult["lightning"] ?: 1.0) + v
                    "CHAIN" -> s.chain += v.toInt()
                    "BOUNCE" -> s.bounce += v.toInt()
                }
            }
            if (n.type == "keystone" && n.keystone != null) {
                KEYSTONES.find { it.id == n.keystone }?.apply?.invoke(s)
            }
        }
        s.dmgMult += (s.str - 5) * 0.01
        s.moveMult += (s.agi - 5) * 0.005
        s.armor += s.str * 1.5
        s.evasion += s.agi * 1.2
        s.ward += s.intStat * 1.0
        s.crit += s.dex * 0.008
        s.dodge += s.agi * 0.002
        s.luckMult += s.luk * 0.01

        for (g in h.gems) {
            s.elemMult[g.elem] = (s.elemMult[g.elem] ?: 1.0) + 0.15 * g.level / 20.0
            s.dmgMult += g.dmgMult
            s.rateMult += g.rateMult
            for (sup in g.supports) {
                applyDelta(s, sup.effect)
            }
        }
        for (c in h.sockets) {
            val item = c.item ?: continue
            applyDelta(s, item.effect)
        }
        s.dmgMult += NeuralSystem.socketPolarityBonus(state)

        for (m in h.mutations) applyDelta(s, m.effect)
        for (r in h.relics) applyDelta(s, r.effect)

        s.dmgMult += h.orderAlignment * 0.001
        s.luckMult += h.glitchAlignment * 0.001

        for (imp in h.implants) {
            val scale = (1.0 - imp.wear / 100.0).coerceAtLeast(0.0)
            applyDelta(s, imp.effect, scale)
        }
        for (res in RESEARCH_TREE) {
            val lv = state.progression.research[res.id] ?: 0
            if (lv > 0) applyDelta(s, res.effect, lv.toDouble())
        }
        val pr = state.progression.prestige
        s.dmgMult += pr.lineage * 0.05 + pr.paragon * 0.01
        // Rebuild max HP after every support, implant, research and relic modifier.
        s.maxHp = ((100.0 + s.vit * 15.0) * s.hpMult + (h.level - 1) * 20.0) *
            (1.0 + pr.lineage * 0.03)
        s.maxHp = s.maxHp.coerceAtLeast(10.0)
        s.dmgMult = s.dmgMult.coerceAtLeast(0.1)
        s.rateMult = s.rateMult.coerceAtLeast(0.1)
        s.heatMult = s.heatMult.coerceAtLeast(0.1)
        s.moveMult = s.moveMult.coerceIn(0.25, 2.5)
        s.evasion = s.evasion.coerceAtLeast(0.0)
        s.dodge = s.dodge.coerceIn(0.0, 0.75)
        return s
    }

    fun gainXP(state: GameState, amount: Double, bus: EventBus) {
        val h = state.hero
        h.xp += amount
        while (h.xp >= h.xpNext) {
            h.xp -= h.xpNext
            h.level++
            h.xpNext = floor(100.0 * 1.22.pow(h.level - 1))
            h.passivePoints += 1
            h.attributePoints += 2
            val updatedStats = computeStats(state)
            h.maxHp = updatedStats.maxHp
            h.hp = updatedStats.maxHp
            bus.emit(GameEvent.HeroLevelUp(h.level))
        }
    }

    fun gainJobXP(state: GameState, amount: Double) {
        val h = state.hero
        h.jobXp += amount
        while (h.jobXp >= h.jobXpNext) {
            h.jobXp -= h.jobXpNext
            h.jobLevel++
            h.jobXpNext = floor(120.0 * 1.25.pow(h.jobLevel - 1))
            h.jobPoints += 1
        }
    }

    fun addGem(state: GameState, gemId: String): GemInstance? {
        val t = GEM_LIBRARY.find { it.id == gemId } ?: return null
        if (state.hero.gems.size >= 6) return null
        val resources = state.idle.resources
        if (resources.raw < 30.0) return null
        resources.raw -= 30.0
        val g = GemInstance(
            uid = uid(),
            id = t.id,
            name = t.name,
            level = 1,
            awakened = false,
            elem = t.elem,
            dmgMult = t.dmgMult,
            rateMult = t.rateMult
        )
        state.hero.gems.add(g)
        syncHeroVitals(state)
        return g
    }

    fun removeGem(state: GameState, gemUid: String): Boolean {
        val gem = state.hero.gems.find { it.uid == gemUid } ?: return false
        state.hero.gems.remove(gem)
        state.idle.resources.raw += 15.0
        syncHeroVitals(state)
        return true
    }

    fun addSupport(state: GameState, gemUid: String, supId: String): Boolean {
        val g = state.hero.gems.find { it.uid == gemUid } ?: return false
        val t = SUPPORT_LIBRARY.find { it.id == supId } ?: return false
        if (g.supports.size >= 3 || g.supports.any { it.id == supId }) return false
        val resources = state.idle.resources
        if (resources.raw < 15.0) return false
        resources.raw -= 15.0
        g.supports.add(
            SupportGemInstance(
                uid = uid(),
                id = t.id,
                name = t.name,
                effect = t.effect,
                addProj = t.addProj,
                addPierce = t.addPierce,
                addChain = t.addChain,
                addEcho = t.addEcho
            )
        )
        syncHeroVitals(state)
        return true
    }

    const val MAX_SUPPORT_LEVEL = 5

    fun supportUpgradeCost(level: Int): Double = 15.0 * level

    fun supportSalvageRefund(level: Int): Double = floor(15.0 * level * (level + 1) / 4.0)

    fun upgradeSupport(state: GameState, gemUid: String, supportUid: String): Boolean {
        val gem = state.hero.gems.find { it.uid == gemUid } ?: return false
        val sup = gem.supports.find { it.uid == supportUid } ?: return false
        if (sup.level >= MAX_SUPPORT_LEVEL) return false
        val cost = supportUpgradeCost(sup.level)
        if (state.idle.resources.raw < cost) return false
        val template = SUPPORT_LIBRARY.find { it.id == sup.id } ?: return false
        state.idle.resources.raw -= cost
        sup.level++
        sup.addProj = template.addProj * sup.level
        sup.addPierce = template.addPierce * sup.level
        sup.addChain = template.addChain * sup.level
        sup.addEcho = template.addEcho * sup.level
        sup.effect = when (sup.id) {
            "echo" -> template.effect.copy(
                dmgMult = template.effect.dmgMult + 0.04 * (sup.level - 1)
            )
            else -> template.effect.copy(
                dmgMult = (template.effect.dmgMult + 0.01 * (sup.level - 1)).coerceAtMost(0.0)
            )
        }
        syncHeroVitals(state)
        return true
    }

    fun removeSupport(state: GameState, gemUid: String, supportUid: String): Boolean {
        val gem = state.hero.gems.find { it.uid == gemUid } ?: return false
        val support = gem.supports.find { it.uid == supportUid } ?: return false
        gem.supports.remove(support)
        state.idle.resources.raw += supportSalvageRefund(support.level)
        syncHeroVitals(state)
        return true
    }

    fun levelGem(state: GameState, gemUid: String): Boolean {
        val g = state.hero.gems.find { it.uid == gemUid } ?: return false
        if (g.level >= 20 || state.hero.jobPoints <= 0) return false
        g.level++
        state.hero.jobPoints--
        g.dmgMult *= 1.08
        g.rateMult += 0.005
        syncHeroVitals(state)
        return true
    }

    fun awakenGem(state: GameState, gemUid: String): Boolean {
        val g = state.hero.gems.find { it.uid == gemUid } ?: return false
        if (g.awakened || state.progression.prestige.essence < 1 || g.level < 10) return false
        g.awakened = true
        g.dmgMult *= 1.5
        g.rateMult += 0.05
        state.progression.prestige.essence--
        syncHeroVitals(state)
        return true
    }
}
