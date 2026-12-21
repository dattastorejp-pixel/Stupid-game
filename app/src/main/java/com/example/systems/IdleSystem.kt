package com.example.systems

import com.example.engine.FxPools
import com.example.engine.clamp
import com.example.engine.uid
import com.example.model.BUILDINGS
import com.example.model.CrossTimelineEvent
import com.example.model.GameState
import com.example.model.GhostPatrol
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

object IdleSystem {
    fun upgradeBuilding(state: GameState, id: String): Boolean {
        val b = BUILDINGS.find { it.id == id } ?: return false
        val cur = state.idle.buildings[id] ?: 0
        val costRaw = b.costRaw * (cur + 1)
        val costRef = b.costRefined * (cur + 1)
        if (costRaw > state.idle.resources.raw) return false
        if (costRef > state.idle.resources.refined) return false
        state.idle.resources.raw -= costRaw
        state.idle.resources.refined -= costRef
        state.idle.buildings[id] = cur + 1
        return true
    }

    fun assignWorkers(state: GameState, n: Int) {
        state.idle.workers = clamp(n, 0, 100)
    }

    fun tickIdle(state: GameState, dt: Double) {
        val idle = state.idle
        val moraleMult = 0.5 + idle.morale / 200.0
        val w = idle.buildings["workshop"] ?: 0
        val r = idle.buildings["refinery"] ?: 0
        val f = idle.buildings["foundry"] ?: 0
        val workersMult = 1.0 + idle.workers * 0.02

        idle.resources.raw += w * 0.5 * moraleMult * workersMult * dt
        val refineRate = min(idle.resources.raw, r * 0.3 * moraleMult * workersMult * dt)
        idle.resources.raw -= refineRate
        idle.resources.refined += refineRate
        val craftRate = min(idle.resources.refined, f * 0.2 * moraleMult * workersMult * dt)
        idle.resources.refined -= craftRate
        idle.resources.crafted += craftRate

        idle.morale = clamp(idle.morale + (if (idle.workers > 0) 0.2 else -0.1) * dt, 0.0, 100.0)

        for (g in idle.ghostPatrols) {
            g.timer -= dt
            if (g.timer <= 0.0) {
                g.timer = 5.0
                idle.resources.raw += g.yieldAmount
                if (idle.ghostPatrols.size >= 2) {
                    idle.crossTimeline.add(CrossTimelineEvent(System.currentTimeMillis(), 1))
                    if (idle.crossTimeline.size > 20) idle.crossTimeline.removeAt(0)
                }
            }
        }
        idle.ledger.lastSeen = System.currentTimeMillis()
    }

    fun addGhostPatrol(state: GameState): Boolean {
        if (state.idle.ghostPatrols.size >= 3) return false
        state.idle.ghostPatrols.add(
            GhostPatrol(uid = uid(), yieldAmount = 2.0 + Random.nextInt(3), timer = 5.0)
        )
        return true
    }

    fun offlineSim(state: GameState, pools: FxPools) {
        val now = System.currentTimeMillis()
        val last = state.idle.ledger.lastSeen
        var elapsed = (now - last) / 1000.0
        if (elapsed < 0.0) {
            state.idle.ledger.suspicious++
            elapsed = 0.0
        }
        val maxOffline = 8.0 * 3600.0
        elapsed = min(elapsed, maxOffline)
        if (elapsed > 1.0) {
            val moraleMult = 0.5 + state.idle.morale / 200.0
            val w = state.idle.buildings["workshop"] ?: 0
            val r = state.idle.buildings["refinery"] ?: 0
            val f = state.idle.buildings["foundry"] ?: 0
            state.idle.resources.raw += w * 0.5 * moraleMult * elapsed
            val refineRate = min(state.idle.resources.raw, r * 0.3 * moraleMult * elapsed)
            state.idle.resources.raw -= refineRate
            state.idle.resources.refined += refineRate
            val craftRate = min(state.idle.resources.refined, f * 0.2 * moraleMult * elapsed)
            state.idle.resources.refined -= craftRate
            state.idle.resources.crafted += craftRate
            state.idle.ledger.totalOffline += elapsed
            pools.spawnCallout(480.0, 100.0, "OFFLINE SIM: ${elapsed.roundToInt()}s", 0xFF88CCFFL, 1.2)
        }
        state.idle.ledger.lastSeen = now
    }
}
