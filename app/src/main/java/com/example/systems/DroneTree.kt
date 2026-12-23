package com.example.systems

import com.example.model.GameState
import kotlin.math.max
import kotlin.math.round

data class DroneNode(
    val id: String,
    val name: String,
    val branch: String, // "core", "assault", "aegis", "neural"
    val type: String,   // "start", "minor", "cluster", "keystone"
    val x: Double,      // logical 0..960
    val y: Double,      // logical 0..560
    val cost: DroneCost = DroneCost(),
    val desc: String = "",
    val mods: DroneModifiers = DroneModifiers()
)

data class DroneModifiers(
    val atkMult: Double = 0.0,
    val rateMult: Double = 0.0,
    val hpMult: Double = 0.0,
    val defPct: Double = 0.0,
    val regenPerSec: Double = 0.0,
    val shieldMitigationBonus: Double = 0.0,
    val shieldDurationBonus: Double = 0.0,
    val downedCdReduction: Double = 0.0,
    val rebootCdReduction: Double = 0.0,
    val syncGainMult: Double = 0.0,
    val bondGainMult: Double = 0.0,
    val healMult: Double = 0.0,
    val scavengeBonusMult: Double = 0.0,
    val critChance: Double = 0.0,
    val addPierce: Int = 0,
    val addChain: Int = 0
) {
    operator fun plus(o: DroneModifiers) = DroneModifiers(
        atkMult = atkMult + o.atkMult,
        rateMult = rateMult + o.rateMult,
        hpMult = hpMult + o.hpMult,
        defPct = (defPct + o.defPct).coerceAtMost(0.60),
        regenPerSec = regenPerSec + o.regenPerSec,
        shieldMitigationBonus = (shieldMitigationBonus + o.shieldMitigationBonus).coerceAtMost(0.25),
        shieldDurationBonus = shieldDurationBonus + o.shieldDurationBonus,
        downedCdReduction = downedCdReduction + o.downedCdReduction,
        rebootCdReduction = rebootCdReduction + o.rebootCdReduction,
        syncGainMult = syncGainMult + o.syncGainMult,
        bondGainMult = bondGainMult + o.bondGainMult,
        healMult = healMult + o.healMult,
        scavengeBonusMult = scavengeBonusMult + o.scavengeBonusMult,
        critChance = (critChance + o.critChance).coerceAtMost(0.75),
        addPierce = addPierce + o.addPierce,
        addChain = addChain + o.addChain
    )

    fun summaryTags(): List<String> {
        val out = mutableListOf<String>()
        if (atkMult > 0.0) out += "ATK +${(atkMult * 100).toInt()}%"
        if (rateMult > 0.0) out += "SPD +${(rateMult * 100).toInt()}%"
        if (hpMult > 0.0) out += "HP +${(hpMult * 100).toInt()}%"
        if (defPct > 0.0) out += "DEF +${(defPct * 100).toInt()}%"
        if (regenPerSec > 0.0) out += "REGEN +${String.format("%.1f", regenPerSec)}/s"
        if (critChance > 0.0) out += "CRIT +${(critChance * 100).toInt()}%"
        if (addPierce > 0) out += "PIERCE +$addPierce"
        if (addChain > 0) out += "CHAIN +$addChain"
        if (shieldMitigationBonus > 0.0) out += "DOME +${(shieldMitigationBonus * 100).toInt()}%"
        if (shieldDurationBonus > 0.0) out += "DOME +${String.format("%.1f", shieldDurationBonus)}s"
        if (downedCdReduction > 0.0) out += "REBOOT -${downedCdReduction.toInt()}s"
        if (rebootCdReduction > 0.0) out += "PULSE CD -${rebootCdReduction.toInt()}s"
        if (syncGainMult > 0.0) out += "SYNC +${(syncGainMult * 100).toInt()}%"
        if (bondGainMult > 0.0) out += "BOND +${(bondGainMult * 100).toInt()}%"
        if (healMult > 0.0) out += "HEAL +${(healMult * 100).toInt()}%"
        if (scavengeBonusMult > 0.0) out += "SCAV +${(scavengeBonusMult * 100).toInt()}%"
        return out
    }
}

class DroneTreeData(
    val nodes: List<DroneNode>,
    val edges: List<Pair<String, String>>,
    val adj: Map<String, List<String>>,
    val nodeById: Map<String, DroneNode>
)

private fun buildDroneTree(): DroneTreeData {
    val nodes = listOf(
        DroneNode(
            id = "d_start", name = "Swarm Core", branch = "core", type = "start",
            x = 480.0, y = 275.0,
            desc = "Central command hub linking all drone upgrades."
        ),

        // ASSAULT WING (upper-left)
        DroneNode(
            id = "a1", name = "Kinetic Servos", branch = "assault", type = "minor",
            x = 365.0, y = 225.0,
            cost = DroneCost(raw = 25.0),
            mods = DroneModifiers(atkMult = 0.10)
        ),
        DroneNode(
            id = "a2", name = "Rapid Actuators", branch = "assault", type = "minor",
            x = 275.0, y = 175.0,
            cost = DroneCost(raw = 35.0, refined = 4.0),
            mods = DroneModifiers(rateMult = 0.10)
        ),
        DroneNode(
            id = "a3", name = "AP Core", branch = "assault", type = "cluster",
            x = 210.0, y = 265.0,
            cost = DroneCost(raw = 55.0, refined = 8.0, crafted = 2.0),
            desc = "All drone projectiles pierce through extra enemies.",
            mods = DroneModifiers(atkMult = 0.18, addPierce = 1)
        ),
        DroneNode(
            id = "a4", name = "Twin Sync Relays", branch = "assault", type = "minor",
            x = 185.0, y = 115.0,
            cost = DroneCost(raw = 65.0, refined = 10.0, crafted = 3.0),
            mods = DroneModifiers(rateMult = 0.12, bondGainMult = 0.15)
        ),
        DroneNode(
            id = "a5", name = "High-Yield Plasma", branch = "assault", type = "cluster",
            x = 115.0, y = 210.0,
            cost = DroneCost(raw = 85.0, refined = 15.0, crafted = 5.0),
            desc = "Enables critical strikes for all attacking drones (1.75× dmg).",
            mods = DroneModifiers(atkMult = 0.25, critChance = 0.10)
        ),
        DroneNode(
            id = "a_key", name = "APEX SALVO", branch = "assault", type = "keystone",
            x = 85.0, y = 105.0,
            cost = DroneCost(raw = 120.0, refined = 25.0, crafted = 10.0),
            desc = "Keystone: drone projectiles arc lightning to nearby foes.",
            mods = DroneModifiers(atkMult = 0.35, rateMult = 0.15, addChain = 1)
        ),

        // AEGIS HULL (upper-right)
        DroneNode(
            id = "d1", name = "Composite Plating", branch = "aegis", type = "minor",
            x = 595.0, y = 225.0,
            cost = DroneCost(raw = 25.0),
            mods = DroneModifiers(hpMult = 0.15, defPct = 0.08)
        ),
        DroneNode(
            id = "d2", name = "Nanite Hull Gel", branch = "aegis", type = "minor",
            x = 685.0, y = 175.0,
            cost = DroneCost(raw = 35.0, refined = 4.0),
            mods = DroneModifiers(regenPerSec = 3.0)
        ),
        DroneNode(
            id = "d3", name = "Reinforced Bulkhead", branch = "aegis", type = "cluster",
            x = 750.0, y = 265.0,
            cost = DroneCost(raw = 55.0, refined = 8.0, crafted = 2.0),
            mods = DroneModifiers(hpMult = 0.25, defPct = 0.12)
        ),
        DroneNode(
            id = "d4", name = "Capacitor Mesh", branch = "aegis", type = "minor",
            x = 775.0, y = 115.0,
            cost = DroneCost(raw = 65.0, refined = 10.0, crafted = 3.0),
            desc = "Strengthens drone shields and extends Bulwark's personal barrier.",
            mods = DroneModifiers(shieldMitigationBonus = 0.15, shieldDurationBonus = 1.0)
        ),
        DroneNode(
            id = "d5", name = "Auto-Repair Loom", branch = "aegis", type = "cluster",
            x = 845.0, y = 210.0,
            cost = DroneCost(raw = 85.0, refined = 15.0, crafted = 5.0),
            mods = DroneModifiers(regenPerSec = 5.0, downedCdReduction = 3.0)
        ),
        DroneNode(
            id = "d_key", name = "IMMORTAL AEGIS", branch = "aegis", type = "keystone",
            x = 875.0, y = 105.0,
            cost = DroneCost(raw = 120.0, refined = 25.0, crafted = 10.0),
            desc = "Keystone: massive drone durability & rapid recovery.",
            mods = DroneModifiers(hpMult = 0.40, defPct = 0.15, regenPerSec = 4.0, downedCdReduction = 4.0)
        ),

        // NEURAL SWARM (bottom)
        DroneNode(
            id = "s1", name = "Telemetry Bridge", branch = "neural", type = "minor",
            x = 480.0, y = 355.0,
            cost = DroneCost(raw = 25.0),
            mods = DroneModifiers(syncGainMult = 0.20, bondGainMult = 0.15)
        ),
        DroneNode(
            id = "s2", name = "Medic Uplink", branch = "neural", type = "minor",
            x = 390.0, y = 415.0,
            cost = DroneCost(raw = 35.0, refined = 4.0),
            mods = DroneModifiers(healMult = 0.25)
        ),
        DroneNode(
            id = "s3", name = "Salvage Protocols", branch = "neural", type = "cluster",
            x = 570.0, y = 415.0,
            cost = DroneCost(raw = 55.0, refined = 8.0, crafted = 2.0),
            mods = DroneModifiers(scavengeBonusMult = 0.15, healMult = 0.15)
        ),
        DroneNode(
            id = "s4", name = "Overclocked Link", branch = "neural", type = "minor",
            x = 345.0, y = 490.0,
            cost = DroneCost(raw = 65.0, refined = 10.0, crafted = 3.0),
            mods = DroneModifiers(syncGainMult = 0.20, rebootCdReduction = 3.0)
        ),
        DroneNode(
            id = "s5", name = "Swarm Synergy", branch = "neural", type = "cluster",
            x = 615.0, y = 490.0,
            cost = DroneCost(raw = 85.0, refined = 15.0, crafted = 5.0),
            mods = DroneModifiers(atkMult = 0.12, hpMult = 0.15, healMult = 0.25)
        ),
        DroneNode(
            id = "s_key", name = "HIVEMIND OVERRIDE", branch = "neural", type = "keystone",
            x = 480.0, y = 510.0,
            cost = DroneCost(raw = 120.0, refined = 25.0, crafted = 10.0),
            desc = "Keystone: unites all drones in a high-speed link.",
            mods = DroneModifiers(
                atkMult = 0.20, rateMult = 0.15, hpMult = 0.20,
                rebootCdReduction = 5.0, syncGainMult = 0.50
            )
        )
    )

    val edges = listOf(
        // Assault
        "d_start" to "a1",
        "a1" to "a2",
        "a1" to "a3",
        "a2" to "a4",
        "a3" to "a5",
        "a4" to "a_key",
        "a5" to "a_key",
        // Aegis
        "d_start" to "d1",
        "d1" to "d2",
        "d1" to "d3",
        "d2" to "d4",
        "d3" to "d5",
        "d4" to "d_key",
        "d5" to "d_key",
        // Neural
        "d_start" to "s1",
        "s1" to "s2",
        "s1" to "s3",
        "s2" to "s4",
        "s3" to "s5",
        "s4" to "s_key",
        "s5" to "s_key"
    )

    val adj = mutableMapOf<String, MutableList<String>>()
    for ((a, b) in edges) {
        adj.getOrPut(a) { mutableListOf() }.add(b)
        adj.getOrPut(b) { mutableListOf() }.add(a)
    }
    val nodeById = nodes.associateBy { it.id }
    return DroneTreeData(nodes, edges, adj, nodeById)
}

val DRONE_TREE: DroneTreeData = buildDroneTree()

object DroneTreeSystem {
    fun computeModifiers(state: GameState): DroneModifiers {
        var total = DroneModifiers()
        for (id in state.companions.passives) {
            val node = DRONE_TREE.nodeById[id] ?: continue
            total += node.mods
        }
        return total
    }

    fun isPathUnlocked(state: GameState, nodeId: String): Boolean {
        if (nodeId == "d_start") return true
        val allocated = state.companions.passives.toHashSet().apply { add("d_start") }
        return DRONE_TREE.adj[nodeId].orEmpty().any { it in allocated }
    }

    fun canAllocate(state: GameState, nodeId: String): Boolean {
        if (nodeId == "d_start") return false
        val node = DRONE_TREE.nodeById[nodeId] ?: return false
        if (nodeId in state.companions.passives) return false
        if (!isPathUnlocked(state, nodeId)) return false
        return CompanionsSystem.canAfford(state, node.cost)
    }

    fun allocate(state: GameState, nodeId: String): Boolean {
        if (!canAllocate(state, nodeId)) return false
        val node = DRONE_TREE.nodeById[nodeId] ?: return false
        val res = state.idle.resources
        val oldHpMult = 1.0 + computeModifiers(state).hpMult
        res.raw -= node.cost.raw
        res.refined -= node.cost.refined
        res.crafted -= node.cost.crafted
        state.companions.passives.add(nodeId)

        // Immediately reflect new Max HP bonus on existing drones
        if (node.mods.hpMult > 0.0) {
            val newHpMult = 1.0 + computeModifiers(state).hpMult
            val ratio = newHpMult / max(0.1, oldHpMult)
            for (c in state.companions.roster) {
                val oldMax = c.maxHp
                val baseHp = oldMax / max(0.1, oldHpMult)
                c.maxHp = round(baseHp * newHpMult)
                if (c.alive) c.hp = (c.hp * ratio).coerceAtMost(c.maxHp)
            }
        }
        return true
    }

    fun refundTotal(state: GameState): DroneCost {
        var raw = 0.0
        var ref = 0.0
        var crf = 0.0
        for (id in state.companions.passives) {
            val n = DRONE_TREE.nodeById[id] ?: continue
            raw += n.cost.raw * 0.75
            ref += n.cost.refined * 0.75
            crf += n.cost.crafted * 0.75
        }
        return DroneCost(raw = round(raw), refined = round(ref), crafted = round(crf))
    }

    fun refundAll(state: GameState): Boolean {
        if (state.companions.passives.isEmpty()) return false
        val oldHpMult = 1.0 + computeModifiers(state).hpMult
        val refund = refundTotal(state)
        state.idle.resources.raw += refund.raw
        state.idle.resources.refined += refund.refined
        state.idle.resources.crafted += refund.crafted
        state.companions.passives.clear()

        for (c in state.companions.roster) {
            val baseHp = c.maxHp / max(0.1, oldHpMult)
            c.maxHp = round(baseHp)
            if (c.hp > c.maxHp) c.hp = c.maxHp
        }
        return true
    }
}
