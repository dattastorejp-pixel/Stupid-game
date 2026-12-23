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

data class DroneCost(
    val raw: Double = 0.0,
    val refined: Double = 0.0,
    val crafted: Double = 0.0
) {
    fun format(): String {
        val parts = mutableListOf<String>()
        if (raw > 0.0) parts += "${raw.toInt()} RAW"
        if (refined > 0.0) parts += "${refined.toInt()} REF"
        if (crafted > 0.0) parts += "${crafted.toInt()} CRF"
        return parts.joinToString(" · ").ifEmpty { "FREE" }
    }
}

object CompanionsSystem {
    const val HERO_DRAW_CENTER_Y = 496.0
    const val ORBIT_CENTER_Y = 486.0
    const val ORBIT_RADIUS_X = 136.0
    const val ORBIT_RADIUS_Y = 36.0
    const val MAX_COMPANION_LEVEL = 10
    const val REPAIR_COST_RAW = 10.0
    const val OVERCHARGE_COST_CRAFTED = 5.0
    const val DOWNED_RESPAWN_SECONDS = 15.0
    val AI_MODES = listOf("Aggressive", "Defensive", "Support", "Scavenge")

    fun canAfford(state: GameState, cost: DroneCost): Boolean {
        val res = state.idle.resources
        return res.raw >= cost.raw && res.refined >= cost.refined && res.crafted >= cost.crafted
    }

    private fun spend(state: GameState, cost: DroneCost): Boolean {
        if (!canAfford(state, cost)) return false
        val res = state.idle.resources
        res.raw -= cost.raw
        res.refined -= cost.refined
        res.crafted -= cost.crafted
        return true
    }

    fun recruitCost(templateId: String): DroneCost {
        val t = COMPANION_TEMPLATES.find { it.id == templateId } ?: return DroneCost()
        return DroneCost(raw = t.costRaw, refined = t.costRefined, crafted = t.costCrafted)
    }

    fun upgradeCost(c: CompanionInstance): DroneCost {
        if (c.level >= MAX_COMPANION_LEVEL) return DroneCost()
        return DroneCost(
            raw = 25.0 + (c.level - 1) * 20.0,
            refined = if (c.level >= 3) (c.level - 2) * 5.0 else 0.0,
            crafted = if (c.level >= 4) (c.level - 3) * 2.0 else 0.0
        )
    }

    fun dismissRefundRaw(c: CompanionInstance): Double {
        val base = COMPANION_TEMPLATES.find { it.id == c.id }?.costRaw ?: 40.0
        return (base * 0.5) + (c.level - 1) * 10.0
    }

    fun recruitCompanion(state: GameState, templateId: String): CompanionInstance? {
        val t = COMPANION_TEMPLATES.find { it.id == templateId } ?: return null
        val cost = DroneCost(raw = t.costRaw, refined = t.costRefined, crafted = t.costCrafted)
        if (!spend(state, cost)) return null
        val hpMult = 1.0 + DroneTreeSystem.computeModifiers(state).hpMult
        val startMaxHp = kotlin.math.round((100.0 + t.hp) * hpMult)
        val c = CompanionInstance(
            uid = uid(),
            id = t.id,
            name = t.name,
            role = t.role,
            hp = startMaxHp,
            maxHp = startMaxHp,
            dmg = t.dmg,
            rate = t.rate,
            heal = t.heal,
            speed = t.speed,
            colorHex = t.colorHex
        )
        state.companions.roster.add(c)
        return c
    }

    fun upgradeCompanion(state: GameState, uidStr: String): Boolean {
        val c = state.companions.roster.find { it.uid == uidStr } ?: return false
        if (c.level >= MAX_COMPANION_LEVEL) return false
        val cost = upgradeCost(c)
        if (!spend(state, cost)) return false
        c.level += 1
        val hpGain = max(18.0, (c.maxHp * 0.20))
        c.maxHp = kotlin.math.round(c.maxHp + hpGain)
        if (c.alive) {
            c.hp = min(c.maxHp, c.hp + max(hpGain, c.maxHp * 0.25))
        } else {
            c.alive = true
            c.respawnCd = 0.0
            c.hp = c.maxHp * 0.5
        }
        if (c.dmg > 0.0) c.dmg = c.dmg * 1.20 + 0.5
        if (c.heal > 0.0) c.heal = c.heal * 1.18 + 0.4
        if (c.rate > 0.18) c.rate = (c.rate * 0.96).coerceAtLeast(0.18)
        return true
    }

    fun repairCompanion(state: GameState, uidStr: String): Boolean {
        val c = state.companions.roster.find { it.uid == uidStr } ?: return false
        if (c.alive && c.hp >= c.maxHp - 0.5) return false
        if (!spend(state, DroneCost(raw = REPAIR_COST_RAW))) return false
        c.alive = true
        c.respawnCd = 0.0
        c.hp = c.maxHp
        return true
    }

    fun overchargeSquad(state: GameState, pools: FxPools): Boolean {
        val comp = state.companions
        if (comp.roster.isEmpty()) return false
        if (!spend(state, DroneCost(crafted = OVERCHARGE_COST_CRAFTED))) return false
        comp.syncRate = 100.0
        comp.rebootCd = 0.0
        for (c in comp.roster) {
            c.alive = true
            c.respawnCd = 0.0
            c.hp = c.maxHp
            c.bond = clamp(c.bond + 5.0, 0.0, 100.0)
            if (c.role == "Tank") {
                c.shieldTimer = 2.6
                c.fireCd = 4.6
            } else if (c.id == "medic") {
                c.fireFlash = 1.05
                c.fireCd = 3.2
            }
        }
        AudioEngine.fanfare()
        state.run?.let {
            pools.spawnShockwave(it.heroX, 500.0, 170.0, 0xFFC77DFFL, 3.5, 0.42)
            pools.spawnBurst(it.heroX, HERO_DRAW_CENTER_Y, size = 250.0, life = 0.92, kind = "heal_hero")
            for (uidStr in comp.active) {
                val ally = comp.roster.find { r -> r.uid == uidStr } ?: continue
                pools.spawnBurst(ally.x, ally.y, size = 152.0, life = 0.88, kind = "heal_drone", targetUid = ally.uid)
            }
            pools.spawnCallout(it.heroX, 440.0, "SQUAD OVERCHARGED!", 0xFFC77DFFL, 1.45)
        }
        return true
    }

    fun dismissCompanion(state: GameState, uidStr: String): Boolean {
        val c = state.companions.roster.find { it.uid == uidStr } ?: return false
        state.idle.resources.raw += dismissRefundRaw(c)
        state.companions.active.remove(uidStr)
        state.companions.roster.remove(c)
        return true
    }

    fun cycleCompanionAi(state: GameState, uidStr: String): Boolean {
        val c = state.companions.roster.find { it.uid == uidStr } ?: return false
        val idx = AI_MODES.indexOf(c.ai).coerceAtLeast(0)
        c.ai = AI_MODES[(idx + 1) % AI_MODES.size]
        return true
    }

    fun reviveDownedForNewRun(state: GameState) {
        for (c in state.companions.roster) {
            if (!c.alive || c.hp <= 0.0) {
                c.alive = true
                c.respawnCd = 0.0
                c.hp = max(1.0, c.maxHp * 0.5)
            }
            c.hitFlash = 0.0
            c.fireFlash = 0.0
            c.shieldTimer = 0.0
        }
    }

    fun damageCompanion(
        state: GameState,
        c: CompanionInstance,
        rawDmg: Double,
        pools: FxPools
    ): Boolean {
        if (!c.alive || c.hp <= 0.0) return false
        val mods = DroneTreeSystem.computeModifiers(state)
        val bulwarkShielded = c.id == "bulwark" && c.shieldTimer > 0.25
        val hybridBuckler = c.id == "hybrid" && (c.fireFlash > 0.0 || c.shieldTimer > 0.0)
        val defMult = (1.0 - mods.defPct).coerceAtLeast(0.40)
        val domeMult = when {
            bulwarkShielded -> (1.0 - (0.65 + mods.shieldMitigationBonus).coerceAtMost(0.85))
            hybridBuckler -> (1.0 - (0.35 + mods.shieldMitigationBonus * 0.5).coerceAtMost(0.55))
            else -> 1.0
        }
        val dmg = max(1.0, rawDmg * defMult * domeMult)
        c.hp = (c.hp - dmg).coerceAtLeast(0.0)
        c.hitFlash = 0.24
        if (c.id == "hybrid" && !hybridBuckler && c.hp > 0.0) {
            c.shieldTimer = 1.4
        }
        when {
            bulwarkShielded -> {
                pools.spawnParticles(c.x, c.y, 0xFF66FFFFL, 5, 130.0)
                pools.spawnDamageNumber(c.x, c.y - 24.0, "SHIELD -${dmg.toInt()}", 0xFF66FFFFL, 0.95)
            }
            hybridBuckler -> {
                pools.spawnParticles(c.x, c.y, 0xFFFF66FFL, 4, 125.0)
                pools.spawnDamageNumber(c.x, c.y - 24.0, "BUCKLER -${dmg.toInt()}", 0xFFFF88FFL, 0.95)
            }
            else -> {
                pools.spawnParticles(c.x, c.y, 0xFFFF6666L, 4, 120.0)
                pools.spawnDamageNumber(c.x, c.y - 24.0, "-${dmg.toInt()}", 0xFFFF8888L, 0.95)
            }
        }
        if (c.hp <= 0.0) {
            c.alive = false
            c.hp = 0.0
            c.respawnCd = max(5.0, DOWNED_RESPAWN_SECONDS - mods.downedCdReduction)
            c.shieldTimer = 0.0
            pools.spawnShockwave(c.x, c.y, 64.0, 0xFFFF4466L, 3.0, 0.35)
            pools.spawnBurst(c.x, c.y, size = 86.0, life = 0.34, kind = "gunner_hit")
            pools.spawnCallout(c.x, c.y - 40.0, "${c.name.uppercase()} DOWN!", 0xFFFF6666L, 1.15)
            AudioEngine.hit()
            return true
        }
        return false
    }

    fun setFormation(state: GameState, form: String) {
        if (form in listOf("vwedge", "broadside", "orbit")) {
            state.companions.formation = form
        }
    }

    fun tickCompanions(state: GameState, dt: Double, pools: FxPools, bus: EventBus) {
        val run = state.run
        val comp = state.companions
        val mods = DroneTreeSystem.computeModifiers(state)
        comp.rebootCd = (comp.rebootCd - dt).coerceAtLeast(0.0)
        if (run != null && run.active) {
            comp.syncRate = clamp(comp.syncRate + dt * 4.0 * (1.0 + mods.syncGainMult), 0.0, 100.0)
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
            if (c.shieldTimer > 0.0) c.shieldTimer = (c.shieldTimer - dt).coerceAtLeast(0.0)
            idx++

            // Handle downed reboot countdown
            if (!c.alive || c.hp <= 0.0) {
                c.respawnCd = (c.respawnCd - dt).coerceAtLeast(0.0)
                if (c.respawnCd <= 0.0) {
                    c.alive = true
                    c.hp = max(1.0, c.maxHp * 0.5)
                    pools.spawnShockwave(c.x, c.y, 44.0, 0xFFB8FF3BL, 2.5, 0.28)
                    pools.spawnCallout(c.x, c.y - 36.0, "${c.name.uppercase()} ONLINE", 0xFFB8FF3BL, 1.0)
                }
                continue
            }

            // Passive Drone Matrix hull regeneration
            if (mods.regenPerSec > 0.0) {
                c.hp = min(c.maxHp, c.hp + dt * mods.regenPerSec)
            }

            if (c.ai == "Defensive") {
                c.hp = min(c.maxHp, c.hp + dt * 3.0)
                run.hp = min(run.stats.maxHp, run.hp + dt * 0.5)
            }
            if (c.ai == "Support" && c.role != "Support") {
                val supportHeal = (if (c.heal > 0.0) c.heal else 1.0) * dt * 0.15 * (1.0 + mods.healMult)
                run.hp = min(run.stats.maxHp, run.hp + supportHeal)
                for (ally in activeRoster) {
                    if (ally.uid != c.uid && ally.alive) ally.hp = min(ally.maxHp, ally.hp + dt * 0.8 * (1.0 + mods.healMult))
                }
            }

            when (c.role) {
                "Tank" -> {
                    c.hp = min(c.maxHp, c.hp + dt * 2.5)
                    c.fireCd -= dt
                    if (c.fireCd <= 0.0) {
                        val lowHp = run.hp < run.stats.maxHp * 0.6
                        c.shieldTimer = 2.6 + mods.shieldDurationBonus
                        c.fireCd = if (c.ai == "Defensive" || lowHp) 3.4 else 4.8
                    }
                }
                "Support" -> {
                    val stanceHealMult = if (c.ai == "Support") 1.25 else 1.0
                    val healAmt = (if (c.heal > 0) c.heal else 1.0) * 0.2 * (1.0 + mods.healMult) * stanceHealMult
                    val heroWasInjured = run.hp < run.stats.maxHp - 0.5
                    run.hp = min(run.stats.maxHp, run.hp + dt * healAmt)
                    val injuredAllies = mutableListOf<CompanionInstance>()
                    var downedAllyCount = 0
                    for (ally in activeRoster) {
                        if (ally.uid == c.uid) continue
                        if (ally.alive) {
                            if (ally.hp < ally.maxHp - 0.5) {
                                injuredAllies += ally
                                ally.hp = min(ally.maxHp, ally.hp + dt * (healAmt * 1.6))
                            }
                        } else {
                            downedAllyCount++
                            ally.respawnCd = (ally.respawnCd - dt * 0.4).coerceAtLeast(0.0)
                        }
                    }
                    val selfInjured = c.hp < c.maxHp - 0.5
                    if (selfInjured) {
                        c.hp = min(c.maxHp, c.hp + dt * (healAmt * 0.6))
                    }
                    c.fireCd -= dt
                    if (c.fireCd <= 0.0 && (heroWasInjured || injuredAllies.isNotEmpty() || selfInjured || downedAllyCount > 0)) {
                        c.fireFlash = 1.05
                        val urgent = run.hp < run.stats.maxHp * 0.75 || injuredAllies.any { it.hp < it.maxHp * 0.65 }
                        c.fireCd = if (urgent) 2.4 else 3.2
                        val pulseHeal = (if (c.heal > 0) c.heal else 1.0) * 1.35 * (1.0 + mods.healMult)
                        if (heroWasInjured) {
                            val before = run.hp
                            run.hp = min(run.stats.maxHp, run.hp + pulseHeal)
                            val gained = (run.hp - before).toInt()
                            pools.spawnBurst(run.heroX, HERO_DRAW_CENTER_Y, size = 240.0, life = 0.90, kind = "heal_hero")
                            if (gained > 0) {
                                pools.spawnDamageNumber(run.heroX, HERO_DRAW_CENTER_Y - 58.0, "+$gained", 0xFF66FFFFL, 1.0)
                            }
                        }
                        for (ally in injuredAllies) {
                            val before = ally.hp
                            ally.hp = min(ally.maxHp, ally.hp + pulseHeal * 1.35)
                            val gained = (ally.hp - before).toInt()
                            pools.spawnBurst(ally.x, ally.y, size = 152.0, life = 0.88, kind = "heal_drone", targetUid = ally.uid)
                            if (gained > 0) {
                                pools.spawnDamageNumber(ally.x, ally.y - 28.0, "+$gained", 0xFF66FFFFL, 0.92)
                            }
                        }
                        if (selfInjured && !heroWasInjured && injuredAllies.isEmpty()) {
                            val before = c.hp
                            c.hp = min(c.maxHp, c.hp + pulseHeal * 0.9)
                            val gained = (c.hp - before).toInt()
                            pools.spawnBurst(c.x, c.y, size = 148.0, life = 0.85, kind = "heal_drone", targetUid = c.uid)
                            if (gained > 0) {
                                pools.spawnDamageNumber(c.x, c.y - 28.0, "+$gained", 0xFF66FFFFL, 0.92)
                            }
                        }
                    }
                }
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
                            val critMult = if (mods.critChance > 0.0 && Random.nextDouble() < mods.critChance) 1.75 else 1.0
                            val dmg = (if (c.dmg > 0) c.dmg else 3.0) *
                                (1.0 + mods.atkMult) *
                                (1.0 + comp.syncRate * 0.002) *
                                aiDamageMult *
                                critMult
                            if (c.id == "gunner" || c.id == "scout" || c.id == "sniper" || c.id == "hybrid" || c.id == "orbital") {
                                val p = pools.projectiles.acquire()
                                if (p != null) {
                                    val spawnX = when (c.id) {
                                        "sniper" -> c.x + 18.0
                                        "hybrid" -> c.x - 18.0
                                        else -> c.x
                                    }
                                    val spawnY = when (c.id) {
                                        "orbital" -> c.y - 44.0
                                        "sniper", "hybrid" -> c.y - 42.0
                                        else -> c.y - 34.0
                                    }
                                    val dx = nearest.x - spawnX
                                    val dy = nearest.y - spawnY
                                    val dist = max(1.0, hypot(dx, dy))
                                    val spd = when (c.id) {
                                        "sniper" -> 980.0
                                        "orbital" -> 820.0
                                        "hybrid" -> 760.0
                                        "scout" -> 740.0
                                        else -> 680.0
                                    }
                                    p.x = spawnX
                                    p.y = spawnY
                                    p.vx = (dx / dist) * spd
                                    p.vy = (dy / dist) * spd
                                    p.dmg = dmg
                                    p.elem = "physical"
                                    p.pierce = mods.addPierce + if (c.id == "sniper") 1 else 0
                                    p.chain = mods.addChain
                                    p.echo = 0
                                    p.owner = "player"
                                    p.life = 2.0
                                    p.radius = when (c.id) {
                                        "orbital" -> 15.0
                                        "sniper" -> 13.0
                                        else -> 12.0
                                    }
                                    p.colorHex = when (c.id) {
                                        "sniper", "orbital" -> 0xFF66FFFFL
                                        "hybrid" -> 0xFFFF66FFL
                                        "scout" -> 0xFFFFFF66L
                                        else -> 0xFFC77DFFL
                                    }
                                    p.aoe = if (c.id == "orbital") 68.0 else 0.0
                                    p.hitSet.clear()
                                    p.sourceWeapon = c.id
                                    p.sourceEnemy = null
                                    p.spriteKind = if (c.id == "hybrid") "gunner" else c.id
                                    p.scavengeOnKill = (c.ai == "Scavenge")
                                    p.companionDamage = true
                                }
                            } else {
                                CombatSystem.damageEnemy(
                                    state, nearest, dmg, "physical", pools, bus,
                                    applyHeroModifiers = false,
                                    scavengeOnKill = c.ai == "Scavenge"
                                )
                            }
                            c.fireFlash = when (c.id) {
                                "orbital" -> 0.50
                                "sniper", "hybrid" -> 0.46
                                "scout" -> 0.42
                                else -> 0.20
                            }
                            val rateDivisor = (1.0 + mods.rateMult).coerceAtLeast(1.0)
                            c.fireCd = ((if (c.rate > 0) c.rate else 1.0) * (1.0 - comp.syncRate * 0.003)) / rateDivisor
                        } else {
                            c.fireCd = 0.5
                        }
                    }
                }
            }
            c.bond = clamp(c.bond + dt * 0.5 * (1.0 + mods.bondGainMult), 0.0, 100.0)
        }

        for (g in comp.ghostEchoes) {
            g.timer -= dt
            if (g.timer <= 0.0) {
                g.timer = 3.0
                val e = findNearestEnemy(run.heroX, pools)
                if (e != null) {
                    CombatSystem.damageEnemy(state, e, g.dmg, g.elem, pools, bus, applyHeroModifiers = false)
                }
            }
        }

        for (c in comp.roster) {
            if (c.id == "scout" && !c.evolved && c.bond >= 60.0) {
                val roll = Random.nextDouble()
                val evolution = when {
                    roll < 0.33 -> "Striker"
                    roll < 0.66 -> "Hunter"
                    else -> "Sniper"
                }
                evolveScout(c, evolution)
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
        val mods = DroneTreeSystem.computeModifiers(state)
        comp.rebootCd = max(10.0, 25.0 - mods.rebootCdReduction)
        comp.syncRate = clamp(comp.syncRate + 25.0 * (1.0 + mods.syncGainMult), 0.0, 100.0)
        for (c in comp.roster) {
            c.alive = true
            c.respawnCd = 0.0
            c.hp = c.maxHp
            if (c.role == "Tank") {
                c.shieldTimer = 2.6 + mods.shieldDurationBonus
                c.fireCd = 4.6
            } else if (c.id == "medic") {
                c.fireFlash = 1.05
                c.fireCd = 3.2
            }
        }
        val run = state.run
        if (run != null) {
            run.hp = min(run.stats.maxHp, run.hp + 30.0)
            pools.spawnBurst(run.heroX, HERO_DRAW_CENTER_Y, size = 250.0, life = 0.92, kind = "heal_hero")
            for (uidStr in comp.active) {
                val ally = comp.roster.find { r -> r.uid == uidStr } ?: continue
                pools.spawnBurst(ally.x, ally.y, size = 152.0, life = 0.88, kind = "heal_drone", targetUid = ally.uid)
            }
        }
        AudioEngine.fanfare()
        pools.spawnShockwave(run?.heroX ?: 480.0, 512.0, 150.0, 0xFFB8FF3BL, 3.5, 0.38)
        pools.spawnCallout(run?.heroX ?: 480.0, 460.0, "REBOOT PULSE!", 0xFF66CCFFL, 1.5)
        return true
    }

    fun evolveScout(c: CompanionInstance, evolution: String): Boolean {
        if (c.id != "scout" || c.evolved) return false
        val (name, baseDmg, baseRate) = when (evolution) {
            "Striker" -> Triple("Striker", 6.0, 1.0)
            "Hunter" -> Triple("Hunter", 9.0, 0.7)
            "Sniper" -> Triple("Sniper", 16.0, 1.0)
            else -> return false
        }
        c.name = name
        c.dmg = baseDmg
        c.rate = baseRate
        repeat((c.level - 1).coerceAtLeast(0)) {
            c.dmg = c.dmg * 1.20 + 0.5
            if (c.rate > 0.18) c.rate = (c.rate * 0.96).coerceAtLeast(0.18)
        }
        c.evolved = true
        return true
    }

    fun createGhostEcho(state: GameState, power: Double) {
        state.companions.ghostEchoes.add(GhostEcho(uid = uid(), dmg = 12.0 * power, elem = "true", timer = 0.0))
    }
}
