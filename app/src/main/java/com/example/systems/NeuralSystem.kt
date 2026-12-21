package com.example.systems

import com.example.engine.uid
import com.example.model.GameState
import com.example.model.ImplantInstance
import com.example.model.SOCKET_ITEMS
import com.example.model.SocketChipInstance
import com.example.model.StatDelta
import com.example.model.StatEffectItem
import kotlin.math.abs
import kotlin.random.Random

object NeuralSystem {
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
