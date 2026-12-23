package com.example.systems

import com.example.engine.AudioEngine
import com.example.engine.EventBus
import com.example.engine.FxPools
import com.example.engine.GameEvent
import com.example.engine.clamp
import com.example.engine.uid
import com.example.model.Bounty
import com.example.model.ChronicleEntry
import com.example.model.GameState
import com.example.model.NemesisState
import com.example.model.SECTORS
import com.example.model.WORLD_STATES
import com.example.model.worldStageDef
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

data class DoubleCrossRoll(val id: String, val kind: String)

object WorldSystem {
    fun tickWorld(state: GameState, dt: Double, pools: FxPools, bus: EventBus) {
        val w = state.world
        w.dayTime = (w.dayTime + dt * 0.005) % 1.0
        val stageDef = worldStageDef(w.worldState)
        val drainMult = (state.run?.ecologyDrain ?: 1.0) * stageDef.ecologyDrainMult
        if (!w.ecology.collapsed) {
            w.ecology.health = clamp(w.ecology.health - dt * 0.02 * drainMult, 0.0, 100.0)
            if (w.ecology.health <= 0.0) ecologyCollapse(state, bus)
        }
        if (!w.worldStateLocked) {
            w.worldStateTimer -= dt
            if (w.worldStateTimer <= 0.0) {
                w.worldStateTimer = 45.0 + Random.nextDouble() * 60.0
                val old = w.worldState
                w.worldState = WORLD_STATES.random()
                if (w.worldState != old) {
                    MetaSystem.addChronicle(state, "World state shifts: $old → ${w.worldState}")
                    pools.spawnCallout(BridgeLanes.ROAD_CENTER_X, 80.0, "WORLD STATE: ${w.worldState.uppercase()}", 0xFF88CCFFL, 1.3)
                }
            }
        }
        if (w.bounties.isEmpty() && Random.nextDouble() < dt * 0.05) {
            val target = listOf("swarm", "elite", "brute", "assassin").random()
            val need = 3 + Random.nextInt(5)
            w.bounties.add(
                Bounty(
                    id = uid(),
                    desc = "Defeat $need ${target}s",
                    target = target,
                    need = need,
                    progress = 0,
                    rewardEssence = 1,
                    rewardRaw = 20.0
                )
            )
        }
        val iter = w.bounties.iterator()
        while (iter.hasNext()) {
            val b = iter.next()
            if (b.progress >= b.need) {
                state.progression.prestige.essence += b.rewardEssence
                state.idle.resources.raw += b.rewardRaw
                MetaSystem.addChronicle(state, "Bounty complete: ${b.desc}")
                pools.spawnCallout(480.0, 120.0, "BOUNTY COMPLETE!", 0xFFFFCC88L, 1.3)
                iter.remove()
            }
        }
        for (k in w.factions.keys.toList()) {
            if (Random.nextDouble() < dt * 0.02) {
                val cur = w.factions[k] ?: 0.0
                w.factions[k] = clamp(cur + (Random.nextDouble() * 2.0 - 1.0) * 2.0, -100.0, 100.0)
            }
        }
    }

    fun onPlayerDeath(state: GameState, cause: String) {
        val w = state.world
        w.nemesis = NemesisState(
            uid = uid(),
            name = "Nemesis of ${state.meta.totalRuns + 1}",
            cause = cause,
            level = state.hero.level,
            stats = state.hero.stats.toMap(),
            killCount = 0
        )
        MetaSystem.addChronicle(state, "You died to $cause. A Nemesis is born.")
        w.ecology.health = clamp(w.ecology.health - 15.0, 0.0, 100.0)
    }

    fun defeatNemesis(state: GameState) {
        val nem = state.world.nemesis ?: return
        MetaSystem.addChronicle(state, "Nemesis defeated: ${nem.name}")
        state.progression.prestige.essence += 3
        state.world.nemesis = null
    }

    fun fuseCards(state: GameState, a: String, b: String, pools: FxPools): Boolean {
        val cards = state.companions.cards
        val ia = cards.indexOfFirst { it.id == a }
        val ib = cards.indexOfFirst { it.id == b }
        if (ia < 0 || ib < 0 || ia == ib) return false
        val c = cards[ia]
        c.count += cards[ib].count.coerceAtLeast(1)
        cards.removeAt(ib)
        if (c.count >= 3 && !c.fused) {
            c.fused = true
            c.name = "Fused ${c.name}"
            c.elem = "true"
            pools.spawnCallout(480.0, 180.0, "CARD FUSED!", 0xFFFF66FFL, 1.3)
        }
        return true
    }

    fun factionChange(state: GameState, faction: String, amount: Double) {
        val cur = state.world.factions[faction] ?: return
        state.world.factions[faction] = clamp(cur + amount, -100.0, 100.0)
    }

    fun rollDoubleCross(): DoubleCrossRoll {
        return DoubleCrossRoll(id = uid(), kind = listOf("power", "greed", "curse").random())
    }

    fun applyDoubleCross(state: GameState, dc: DoubleCrossRoll, pools: FxPools) {
        val run = state.run ?: return
        if (!run.active) return
        when (dc.kind) {
            "power" -> {
                run.multiplier *= 1.5
                pools.spawnCallout(run.heroX, 400.0, "DOUBLE CROSS: ×1.5 MULTIPLIER", 0xFFFFCC88L, 1.4)
            }
            "greed" -> {
                state.idle.resources.raw += 100.0
                run.hp = max(1.0, run.hp - 15.0)
                pools.spawnCallout(run.heroX, 400.0, "DOUBLE CROSS: +100 RAW, -15 HP", 0xFFFFCC88L, 1.4)
            }
            else -> {
                state.hero.corruption += 5
                run.multiplier = max(1.0, run.multiplier * 0.8)
                pools.spawnCallout(run.heroX, 400.0, "DOUBLE CROSS: CURSE", 0xFFFF8888L, 1.4)
            }
        }
    }

    fun ecologyCollapse(state: GameState, bus: EventBus) {
        state.world.ecology.collapsed = true
        state.world.ecology.health = 100.0
        state.progression.prestige.collapses++
        state.progression.prestige.essence += 2
        MetaSystem.addChronicle(state, "Sector ecology collapsed! Collapse layer +1.")
        state.world.tier = clamp(state.world.tier + 1, 1, 3)
        bus.emit(GameEvent.WorldCollapse)
        AudioEngine.alarm()
    }

    fun setSector(state: GameState, sectorId: String) {
        if (SECTORS.any { it.id == sectorId }) {
            state.world.sector = sectorId
            state.world.seed = Random.nextInt(1, 1_000_000_000)
            state.world.ecology.health = 100.0
            state.world.ecology.collapsed = false
        }
    }

    fun setWorldState(state: GameState, worldStateId: String, pools: FxPools? = null): Boolean {
        if (worldStateId !in WORLD_STATES) return false
        val w = state.world
        val changed = w.worldState != worldStateId
        w.worldState = worldStateId
        w.worldStateLocked = true
        w.worldStateTimer = 90.0
        if (changed) {
            MetaSystem.addChronicle(state, "World stage set: ${worldStateId.uppercase()}")
        }
        if (state.run?.active == true && pools != null) {
            pools.spawnCallout(BridgeLanes.ROAD_CENTER_X, 78.0, "STAGE: ${worldStateId.uppercase()}", 0xFF88CCFFL, 1.25)
        }
        return true
    }

    fun setWorldStateAuto(state: GameState) {
        state.world.worldStateLocked = false
        if (state.world.worldStateTimer <= 0.0) {
            state.world.worldStateTimer = 45.0
        }
    }
}
