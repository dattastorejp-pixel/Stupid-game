package com.example.systems

import com.example.engine.AudioEngine
import com.example.engine.Enemy
import com.example.engine.EventBus
import com.example.engine.FxPools
import com.example.engine.clamp
import com.example.engine.uid
import com.example.model.COMPANION_TEMPLATES
import com.example.model.CompanionInstance
import com.example.model.GameState
import com.example.model.GhostEcho
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

object CompanionsSystem {
    const val HERO_DRAW_CENTER_Y = 496.0
    const val ORBIT_CENTER_Y = 486.0
    const val ORBIT_RADIUS_X = 136.0
    const val ORBIT_RADIUS_Y = 36.0

    fun recruitCompanion(state: GameState, templateId: String): CompanionInstance? {
        val t = COMPANION_TEMPLATES.find { it.id == templateId } ?: return null
        val c = CompanionInstance(
            uid = uid(),
            id = t.id,
            name = t.name,
            role = t.role,
            hp = 100.0 + t.hp,
            maxHp = 100.0 + t.hp,
            dmg = t.dmg,
            rate = t.rate,
            heal = t.heal,
            speed = t.speed,
            colorHex = t.colorHex
        )
        state.companions.roster.add(c)
        return c
    }

    fun setFormation(state: GameState, form: String) {
        if (form in listOf("vwedge", "broadside", "orbit")) {
            state.companions.formation = form
        }
    }

    fun tickCompanions(state: GameState, dt: Double, pools: FxPools, bus: EventBus) {
        val run = state.run
        val comp = state.companions
        if (run != null && run.active) {
            comp.syncRate = clamp(comp.syncRate + dt * 4.0, 0.0, 100.0)
            comp.rebootCd = (comp.rebootCd - dt).coerceAtLeast(0.0)
        } else {
            comp.syncRate = clamp(comp.syncRate - dt * 2.0, 0.0, 100.0)
        }
        if (run == null || !run.active) return

        val activeRoster = comp.active.mapNotNull { uidStr -> comp.roster.find { it.uid == uidStr } }
        val activeCount = activeRoster.size.coerceAtLeast(1)
        var idx = 0
        for (c in activeRoster) {
            when (comp.formation) {
                "vwedge" -> {
                    c.x = run.heroX + (idx - 1) * 55.0
                    c.y = 500.0 - 60.0
                }
                "broadside" -> {
                    c.x = run.heroX + (idx - 1) * 90.0
                    c.y = 500.0 - 30.0
                }
                "orbit" -> {
                    val a = run.t * 1.8 + idx * (2.0 * PI / activeCount)
                    c.x = run.heroX + cos(a) * ORBIT_RADIUS_X
                    c.y = ORBIT_CENTER_Y + sin(a) * ORBIT_RADIUS_Y
                }
                else -> {
                    c.x = run.heroX
                    c.y = 500.0
                }
            }
            c.hasPos = true
            if (c.fireFlash > 0.0) c.fireFlash = (c.fireFlash - dt).coerceAtLeast(0.0)
            if (c.hitFlash > 0.0) c.hitFlash = (c.hitFlash - dt).coerceAtLeast(0.0)
            idx++

            if (c.ai == "Defensive") {
                c.hp = min(c.maxHp, c.hp + dt * 3.0)
                run.hp = min(run.stats.maxHp, run.hp + dt * 0.5)
            }
            if (c.ai == "Support" && c.role != "Support") {
                val supportHeal = (if (c.heal > 0.0) c.heal else 1.0) * dt * 0.15
                run.hp = min(run.stats.maxHp, run.hp + supportHeal)
                for (ally in comp.roster) {
                    if (ally.uid != c.uid) ally.hp = min(ally.maxHp, ally.hp + dt * 0.5)
                }
            }

            when (c.role) {
                "Tank" -> c.hp = min(c.maxHp, c.hp + dt * 2.0)
                "Support" -> run.hp = min(run.stats.maxHp, run.hp + dt * (if (c.heal > 0) c.heal else 1.0) * 0.2)
                "DPS", "Hybrid", "Utility" -> {
                    c.fireCd -= dt
                    if (c.fireCd <= 0.0) {
                        var nearest: Enemy? = null
                        var nd = 1e9
                        val anchorX = if (c.ai == "Defensive") run.heroX else c.x
                        val anchorY = if (c.ai == "Defensive") 520.0 else c.y
                        for (e in pools.enemies.items) {
                            if (!e.active || e.dead) continue
                            val d = hypot(e.x - anchorX, e.y - anchorY)
                            if (d < nd) {
                                nd = d
                                nearest = e
                            }
                        }
                        if (nearest != null) {
                            val aiDamageMult = when (c.ai) {
                                "Aggressive" -> 1.25
                                "Defensive" -> 0.8
                                "Support" -> 0.75
                                "Scavenge" -> 0.9
                                else -> 1.0
                            }
                            val dmg = (if (c.dmg > 0) c.dmg else 3.0) *
                                (1.0 + c.level * 0.15) *
                                (1.0 + comp.syncRate * 0.002) *
                                aiDamageMult
                            val killed = CombatSystem.damageEnemy(state, nearest, dmg, "physical", pools, bus)
                            if (killed && c.ai == "Scavenge") {
                                state.idle.resources.raw += max(1.0, nearest.xp * 0.25)
                            }
                            c.fireFlash = 0.18
                            c.fireCd = (if (c.rate > 0) c.rate else 1.0) * (1.0 - comp.syncRate * 0.003)
                        } else {
                            c.fireCd = 0.5
                        }
                    }
                }
            }
            c.bond = clamp(c.bond + dt * 0.5, 0.0, 100.0)
        }

        for (g in comp.ghostEchoes) {
            g.timer -= dt
            if (g.timer <= 0.0) {
                g.timer = 3.0
                val e = findNearestEnemy(run.heroX, pools)
                if (e != null) CombatSystem.damageEnemy(state, e, g.dmg, g.elem, pools, bus)
            }
        }

        for (c in comp.roster) {
            if (c.id == "scout" && !c.evolved && c.bond >= 60.0) {
                c.evolved = true
                val roll = Random.nextDouble()
                when {
                    roll < 0.33 -> { c.name = "Striker"; c.dmg = 6.0 }
                    roll < 0.66 -> { c.name = "Hunter"; c.dmg = 9.0; c.rate = 0.7 }
                    else -> { c.name = "Sniper"; c.dmg = 16.0; c.rate = 1.0 }
                }
                pools.spawnCallout(480.0, 200.0, "SCOUT EVOLVED: ${c.name}", 0xFFFFCC88L, 1.4)
            }
        }
    }

    private fun findNearestEnemy(heroX: Double, pools: FxPools): Enemy? {
        var nearest: Enemy? = null
        var nd = 1e9
        for (e in pools.enemies.items) {
            if (!e.active || e.dead) continue
            val d = hypot(e.x - heroX, e.y - 500.0)
            if (d < nd) {
                nd = d
                nearest = e
            }
        }
        return nearest
    }

    fun rebootPulse(state: GameState, pools: FxPools): Boolean {
        val comp = state.companions
        if (comp.rebootCd > 0.0) return false
        comp.rebootCd = 25.0
        comp.syncRate = clamp(comp.syncRate + 25.0, 0.0, 100.0)
        for (c in comp.roster) c.hp = c.maxHp
        val run = state.run
        if (run != null) run.hp = min(run.stats.maxHp, run.hp + 30.0)
        AudioEngine.fanfare()
        pools.spawnShockwave(run?.heroX ?: 480.0, 512.0, 150.0, 0xFFB8FF3BL, 3.5, 0.38)
        pools.spawnCallout(run?.heroX ?: 480.0, 460.0, "REBOOT PULSE!", 0xFF66CCFFL, 1.5)
        return true
    }

    fun createGhostEcho(state: GameState, power: Double) {
        state.companions.ghostEchoes.add(GhostEcho(uid = uid(), dmg = 12.0 * power, elem = "true", timer = 0.0))
    }
}
