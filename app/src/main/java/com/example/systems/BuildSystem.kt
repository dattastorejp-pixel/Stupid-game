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
            val stat = STAT_NAMES[floor(rng() * 6).toInt().coerceIn(0, 5)]
            addNode(
                PassiveNode(
                    id = cid,
                    x = cx,
                    y = cy,
                    type = "cluster",
                    name = "$stat Cluster",
                    stats = mapOf(stat to 2.0),
                    cluster = clusterIdx
                )
            )
            for (s in 0 until 5) {
                val a2 = (s.toDouble() / 5.0) * Math.PI * 2.0 + rng() * 0.5
                val r2 = 26.0 + rng() * 16.0
                val sstat = STAT_NAMES[floor(rng() * 6).toInt().coerceIn(0, 5)]
                val sid = "${cid}s$s"
                addNode(
                    PassiveNode(
                        id = sid,
                        x = cx + cos(a2) * r2,
                        y = cy + sin(a2) * r2,
                        type = "minor",
                        name = "+$sstat",
                        stats = mapOf(sstat to 1.0),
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
            if (clusterIdx > 0 && clusterIdx % 2 == 0) {
                edges.add("c${clusterIdx - 2}" to cid)
            }
            clusterIdx++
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

    fun allocatePassive(state: GameState, nodeId: String, bus: EventBus): Boolean {
        if (state.hero.passivePoints <= 0) return false
        if (state.hero.passives.contains(nodeId)) return false
        PASSIVE_TREE.nodeById[nodeId] ?: return false
        val adj = PASSIVE_TREE.adj[nodeId].orEmpty()
        val allocated = state.hero.passives.toHashSet().apply { add("start") }
        if (adj.none { it in allocated }) return false
        state.hero.passives.add(nodeId)
        state.hero.passivePoints--
        bus.emit(GameEvent.PassiveAllocated(nodeId))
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
                    "STR" -> s.str += v.toInt()
                    "AGI" -> s.agi += v.toInt()
                    "VIT" -> s.vit += v.toInt()
                    "INT" -> s.intStat += v.toInt()
                    "DEX" -> s.dex += v.toInt()
                    "LUK" -> s.luk += v.toInt()
                }
            }
            if (n.type == "keystone" && n.keystone != null) {
                KEYSTONES.find { it.id == n.keystone }?.apply?.invoke(s)
            }
        }
        s.maxHp = (100.0 + s.vit * 15.0) * s.hpMult
        s.armor += s.str * 1.5
        s.evasion += s.agi * 1.2
        s.ward += s.intStat * 1.0
        s.crit += s.dex * 0.008
        s.dodge += s.agi * 0.002
        s.maxHp += (h.level - 1) * 20.0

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
        s.dmgMult += socketPolarityBonus(state)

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
        s.maxHp *= 1.0 + pr.lineage * 0.03
        s.maxHp = s.maxHp.coerceAtLeast(10.0)
        s.dmgMult = s.dmgMult.coerceAtLeast(0.1)
        s.rateMult = s.rateMult.coerceAtLeast(0.1)
        s.heatMult = s.heatMult.coerceAtLeast(0.1)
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
            h.hp = computeStats(state).maxHp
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
        if (state.hero.gems.size > 6) state.hero.gems.removeAt(0)
        return g
    }

    fun addSupport(state: GameState, gemUid: String, supId: String): Boolean {
        val g = state.hero.gems.find { it.uid == gemUid } ?: return false
        val t = SUPPORT_LIBRARY.find { it.id == supId } ?: return false
        if (g.supports.size >= 3) return false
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
        return true
    }

    fun levelGem(state: GameState, gemUid: String): Boolean {
        val g = state.hero.gems.find { it.uid == gemUid } ?: return false
        if (g.level >= 20 || state.hero.jobPoints <= 0) return false
        g.level++
        state.hero.jobPoints--
        g.dmgMult *= 1.08
        return true
    }

    fun awakenGem(state: GameState, gemUid: String): Boolean {
        val g = state.hero.gems.find { it.uid == gemUid } ?: return false
        if (g.awakened || state.progression.prestige.essence < 1 || g.level < 10) return false
        g.awakened = true
        g.dmgMult *= 1.5
        state.progression.prestige.essence--
        return true
    }

    fun socketItem(state: GameState, cellIndex: Int, itemId: String): Boolean {
        val cell = state.hero.sockets.getOrNull(cellIndex) ?: return false
        val item = SOCKET_ITEMS.find { it.id == itemId } ?: return false
        cell.item = SocketChipInstance(
            uid = uid(),
            id = item.id,
            name = item.name,
            polarity = item.polarity,
            effect = item.effect,
            corrupt = item.corrupt
        )
        cell.polarity = item.polarity
        if (item.corrupt) {
            val neighbors = listOf(cellIndex - 1, cellIndex + 1, cellIndex - 5, cellIndex + 5)
                .filter { it in 0 until 25 && abs((it % 5) - (cellIndex % 5)) <= 1 }
            for (ni in neighbors) {
                val nCell = state.hero.sockets[ni]
                if (nCell.item == null && Random.nextDouble() < 0.3) {
                    nCell.polarity = "magenta"
                }
            }
        }
        return true
    }

    fun clearSocket(state: GameState, cellIndex: Int): Boolean {
        val cell = state.hero.sockets.getOrNull(cellIndex) ?: return false
        cell.item = null
        cell.polarity = null
        return true
    }

    fun socketPolarityBonus(state: GameState): Double {
        var bonus = 0.0
        val s = state.hero.sockets
        if (s.size < 25) return 0.0
        for (i in 0 until 25) {
            val c = s[i]
            val pol = c.polarity ?: continue
            val neigh = mutableListOf<Int>()
            if (i % 5 > 0) neigh.add(i - 1)
            if (i % 5 < 4) neigh.add(i + 1)
            if (i >= 5) neigh.add(i - 5)
            if (i < 20) neigh.add(i + 5)
            for (n in neigh) {
                if (s[n].polarity == pol) bonus += 0.01
            }
        }
        return bonus
    }

    fun addMutation(state: GameState) {
        val pool = listOf(
            Triple("mut_claw", "Claw Mutation", StatDelta(dmgMult = 0.15, hpMult = -0.10)),
            Triple("mut_wing", "Wing Mutation", StatDelta(evasion = 20.0)),
            Triple("mut_eye", "Eye Mutation", StatDelta(crit = 0.08)),
            Triple("mut_bile", "Bile Mutation", StatDelta(elemMult = mapOf("corruption" to 0.2)))
        )
        val (id, name, effect) = pool.random()
        state.hero.mutations.add(StatEffectItem(uid = uid(), id = id, name = name, effect = effect))
    }

    fun addRelic(state: GameState) {
        val pool = listOf(
            Triple("rel_emblem", "Emblem of Strength", StatDelta(dmgMult = 0.20)),
            Triple("rel_core", "Frozen Core", StatDelta(armor = 30.0)),
            Triple("rel_dice", "Loaded Dice", StatDelta(crit = 0.15)),
            Triple("rel_flask", "Surge Flask", StatDelta(rateMult = 0.25))
        )
        val (id, name, effect) = pool.random()
        state.hero.relics.add(StatEffectItem(uid = uid(), id = id, name = name, effect = effect))
    }

    fun recalibrateImplant(state: GameState, uidStr: String): Boolean {
        val imp = state.hero.implants.find { it.uid == uidStr } ?: return false
        if (state.idle.resources.refined < 5.0) return false
        state.idle.resources.refined -= 5.0
        imp.wear = 0.0
        return true
    }

    fun addImplant(state: GameState) {
        val pool = listOf(
            "Adrenal Booster" to StatDelta(rateMult = 0.10, heatMult = 0.20),
            "Titan Plating" to StatDelta(armor = 25.0, moveMult = -0.10),
            "Neural Link" to StatDelta(crit = 0.05, xpMult = 0.15),
            "Cryo Coil" to StatDelta(elemMult = mapOf("ice" to 0.20))
        )
        val (name, effect) = pool.random()
        state.hero.implants.add(ImplantInstance(uid = uid(), name = name, effect = effect, wear = 0.0))
    }
}
