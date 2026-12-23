package com.example.systems

import com.example.engine.AudioEngine
import com.example.engine.EventBus
import com.example.engine.FxPools
import com.example.model.ANOMALIES
import com.example.model.ActiveProphecy
import com.example.model.AnomalyDef
import com.example.model.CHAOS_LEVELS
import com.example.model.CHAOS_PATRONS
import com.example.model.ChaosLevelDef
import com.example.model.ChronicleEntry
import com.example.model.GameState
import com.example.model.MODIFIER_ENGINE
import com.example.model.ModifierDef
import com.example.model.PROPHECIES
import com.example.model.ProphecyDef

object MetaSystem {
    fun rollChaos(state: GameState, level: Int): ChaosLevelDef {
        val c = CHAOS_LEVELS.getOrNull(level) ?: CHAOS_LEVELS.first()
        val run = state.run ?: return c
        run.chaos = c
        run.multiplier *= 1.0 + c.level * 0.25
        return c
    }

    fun rollAnomaly(state: GameState, pools: FxPools): AnomalyDef? {
        val run = state.run ?: return null
        val candidates = ANOMALIES.filter { def ->
            when (def.id) {
                "anom_rain" -> run.weather != "acid"
                "anom_emp" -> run.weather != "emp"
                "anom_blackout" -> run.weather != "blackout"
                else -> run.anomalies.none { it.id == def.id }
            }
        }
        val a = if (candidates.isNotEmpty()) candidates.random() else ANOMALIES.random()
        if (run.anomalies.none { it.id == a.id }) {
            run.anomalies.add(a)
            if (run.anomalies.size > 6) run.anomalies.removeAt(0)
        }
        a.apply(state)
        val chaosLv = run.chaos?.level ?: 0
        run.entropy = com.example.engine.clamp(run.entropy + 12.0, 0.0, 100.0)
        run.anomalyCooldown = kotlin.math.max(18.0, 32.0 - chaosLv * 3.0)
        pools.spawnShockwave(BridgeLanes.ROAD_CENTER_X, 110.0, 160.0, 0xFFFF66FFL, 2.5, 0.35)
        pools.screenShake = kotlin.math.max(pools.screenShake, 0.14)
        pools.spawnCallout(BridgeLanes.ROAD_CENTER_X, 148.0, "ANOMALY: ${a.name}", 0xFFFF66FFL, 1.3)
        return a
    }

    fun rollProphecy(state: GameState, pools: FxPools): ProphecyDef? {
        val run = state.run ?: return null
        if (run.prophecy != null) return null
        val p = PROPHECIES.random()
        run.prophecy = ActiveProphecy(p, 20.0)
        val chaosLv = run.chaos?.level ?: 0
        run.prophecyCooldown = kotlin.math.max(22.0, 40.0 - chaosLv * 4.0)
        pools.spawnCallout(BridgeLanes.ROAD_CENTER_X, 192.0, "OMEN: ${p.name}", 0xFFFFCC88L, 1.25)
        return p
    }

    fun applyModifier(state: GameState, pools: FxPools): ModifierDef? {
        val run = state.run ?: return null
        val m = MODIFIER_ENGINE.random()
        run.modifiers.add(m)
        m.apply(run.stats, run)
        run.maxHp = run.stats.maxHp
        run.hp = run.maxHp
        pools.spawnCallout(run.heroX, 240.0, "MODIFIER: ${m.name}", 0xFF88CCFFL, 1.2)
        return m
    }

    const val CHAOS_UNLOCK_PRESTIGES = 1
    const val WEATHER_UNLOCK_PRESTIGES = 3
    const val PATRON_UNLOCK_PRESTIGES = 5

    fun totalPrestiges(state: GameState): Int {
        val p = state.progression.prestige
        return p.rebirths + p.collapses + p.overrides + p.ascensions + p.exaltations
    }

    fun isChaosSystemUnlocked(state: GameState): Boolean =
        state.meta.godmode || totalPrestiges(state) >= CHAOS_UNLOCK_PRESTIGES

    fun isWeatherUnlocked(state: GameState): Boolean =
        state.meta.godmode || totalPrestiges(state) >= WEATHER_UNLOCK_PRESTIGES

    fun isPatronUnlocked(state: GameState): Boolean =
        state.meta.godmode || totalPrestiges(state) >= PATRON_UNLOCK_PRESTIGES

    fun setChaosLevel(state: GameState, level: Int): Boolean {
        if (!isChaosSystemUnlocked(state)) return false
        state.meta.chaosLevel = level.coerceIn(0, 4)
        return true
    }

    fun selectPatron(state: GameState, patronId: String): Boolean {
        if (!isPatronUnlocked(state)) return false
        val p = CHAOS_PATRONS.find { it.id == patronId } ?: return false
        state.hero.patronElem = p.elem
        addChronicle(state, "Chaos Patron chosen: ${p.name}")
        return true
    }

    fun addChronicle(state: GameState, text: String) {
        state.chronicle.add(ChronicleEntry(System.currentTimeMillis(), text))
        if (state.chronicle.size > 200) state.chronicle.removeAt(0)
    }

    fun entropyWeaponize(state: GameState, pools: FxPools, bus: EventBus): Boolean {
        val run = state.run ?: return false
        if (run.entropy < 50.0) return false
        val dmg = run.entropy * 2.0
        run.entropy = 0.0
        pools.spawnShockwave(run.heroX, 500.0, 440.0, 0xFF9D4EDDL, 5.0, 0.45)
        pools.screenShake = kotlin.math.max(pools.screenShake, 0.30)
        for (e in pools.enemies.items) {
            if (!e.active || e.dead) continue
            e.hp -= dmg
            e.hitFlash = 0.14
            pools.spawnParticles(e.x, e.y, 0xFFC77DFFL, 4, 130.0)
            if (e.hp <= 0.0) {
                CombatSystem.killEnemy(state, e, pools, bus)
            }
        }
        pools.spawnCallout(run.heroX, 300.0, "ENTROPY WEAPONIZED!", 0xFFFF66FFL, 1.5)
        AudioEngine.bassDrop()
        return true
    }

    fun isUnlocked(state: GameState, systemId: String): Boolean {
        if (state.meta.godmode) return true
        return state.meta.unlocked[systemId] == true
    }

    fun unlockSystem(state: GameState, systemId: String) {
        state.meta.unlocked[systemId] = true
    }
}
