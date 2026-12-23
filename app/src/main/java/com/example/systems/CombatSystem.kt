package com.example.systems

import com.example.engine.AudioEngine
import com.example.engine.Enemy
import com.example.engine.EventBus
import com.example.engine.FxPools
import com.example.engine.GameEvent
import com.example.engine.clamp
import com.example.model.ELEMENTAL_REACTIONS
import com.example.model.ElementalReactionDef
import com.example.model.EnemyCard
import com.example.model.GameState
import com.example.model.RunState
import com.example.model.TamedEnemy
import com.example.model.worldStageDef
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

data class AffixDef(val id: String, val name: String, val apply: (Enemy) -> Unit)

val AFFIXES = listOf(
    AffixDef("frenzied", "Frenzied") { e -> e.speed *= 1.6; e.fireCd *= 0.7 },
    AffixDef("shielded", "Shielded") { e -> e.barrier = e.maxHp * 0.6 },
    AffixDef("corrupted", "Corrupted") { e -> e.elem = "corruption"; e.dmg *= 1.3 },
    AffixDef("vampiric", "Vampiric") { e -> e.vamp = 0.4 }
)

object CombatSystem {
    fun checkReaction(e: Enemy, elem: String): ElementalReactionDef? {
        for ((k, t) in e.elems) {
            if (k == elem || t <= 0.0) continue
            val r = ELEMENTAL_REACTIONS["$k+$elem"] ?: ELEMENTAL_REACTIONS["$elem+$k"]
            if (r != null) {
                e.elems.remove(k)
                e.elems.remove(elem)
                return r
            }
        }
        return null
    }

    fun applyStatus(e: Enemy, elem: String, dur: Double) {
        when (elem) {
            "fire" -> e.burn = max(e.burn, dur)
            "ice" -> e.freeze = max(e.freeze, dur)
            "lightning" -> e.stun = max(e.stun, dur * 0.3)
            "corruption" -> e.corruptStacks += 1.0
        }
    }

    fun damageEnemy(
        state: GameState,
        e: Enemy,
        raw: Double,
        elem: String,
        pools: FxPools,
        bus: EventBus,
        applyHeroModifiers: Boolean = true,
        scavengeOnKill: Boolean = false
    ): Boolean {
        val run = state.run ?: return false
        if (!e.active || e.dead || e.hp <= 0.0) return false
        val s = run.stats
        var dmg = if (applyHeroModifiers) raw * (s.elemMult[elem] ?: 1.0) * s.dmgMult else raw
        val crit = applyHeroModifiers && Random.nextDouble() < s.crit
        if (crit) dmg *= 2.0
        if (e.evasion > 0.0 && Random.nextDouble() < e.evasion) {
            pools.spawnDamageNumber(e.x, e.y, "MISS", 0xFFAAAAAAL)
            return false
        }
        if (elem != "true") {
            dmg = max(1.0, dmg - e.armor * 0.5)
        }
        if (e.barrier > 0.0) {
            val abs = min(e.barrier, dmg)
            e.barrier -= abs
            dmg -= abs
            if (dmg <= 0.0) {
                pools.spawnDamageNumber(e.x, e.y, "BLOCK", 0xFF66CCFFL)
                return false
            }
        }
        if (elem != "physical" && elem != "true") {
            val reaction = checkReaction(e, elem)
            if (reaction != null) {
                dmg *= reaction.mult
                pools.spawnCallout(e.x, e.y - 16.0, "${reaction.name}!", reaction.colorHex, 1.4)
                pools.spawnShockwave(e.x, e.y, max(48.0, reaction.aoe), reaction.colorHex, 3.0, 0.34)
                AudioEngine.zap()
                if (reaction.aoe > 0.0) {
                    for (o in pools.enemies.items) {
                        if (!o.active || o === e || o.dead) continue
                        if (hypot(o.x - e.x, o.y - e.y) < reaction.aoe) {
                            o.hp -= dmg * 0.5
                            o.hitFlash = 0.12
                            if (o.hp <= 0.0) killEnemy(state, o, pools, bus, scavengeOnKill)
                        }
                    }
                }
            }
            e.elems[elem] = 3.0
            applyStatus(e, elem, 3.0)
        }
        e.hp -= dmg
        e.hitFlash = 0.14
        pools.spawnParticles(
            e.x,
            e.y,
            if (crit) 0xFFFFFF66L else e.colorHex,
            if (crit) 6 else 3,
            if (crit) 180.0 else 110.0
        )
        if (crit) {
            pools.spawnShockwave(e.x, e.y, 32.0, 0xFFFFFF66L, 2.0, 0.2)
        }
        pools.spawnDamageNumber(
            e.x + (Random.nextDouble() - 0.5) * 20.0,
            e.y,
            dmg.roundToInt().toString(),
            if (crit) 0xFFFFFF00L else 0xFFFFFFFFL,
            if (crit) 1.3 else 1.0
        )
        val killed = e.hp <= 0.0
        if (killed) {
            killEnemy(state, e, pools, bus, scavengeOnKill)
        } else {
            bus.emit(GameEvent.CombatDamage(e.type, false))
        }
        return killed
    }

    fun damagePlayer(state: GameState, amount: Double, pools: FxPools, bus: EventBus) {
        val run = state.run ?: return
        val s = run.stats
        val evasionChance = (s.dodge + s.evasion / 100.0).coerceIn(0.0, 0.75)
        if (Random.nextDouble() < evasionChance) {
            pools.spawnDamageNumber(run.heroX, 500.0, "DODGE", 0xFF88CCFFL)
            return
        }
        var dmg = max(1.0, amount - s.armor * 0.5)
        if (s.barrier > 0.0) {
            val abs = min(s.barrier, dmg)
            s.barrier -= abs
            dmg -= abs
        }
        if (s.ward > 0.0) {
            val abs = min(s.ward, dmg)
            s.ward -= abs
            dmg -= abs
        }
        run.hp -= dmg
        pools.playerHitFlash = 0.35
        pools.screenShake = max(pools.screenShake, 0.22)
        pools.spawnShockwave(run.heroX, 516.0, 56.0, 0xFFFF2E4CL, 3.0, 0.26)
        pools.spawnDamageNumber(run.heroX, 500.0, "-${dmg.roundToInt()}", 0xFFFF6666L, 1.2)
        AudioEngine.hit()
        if (run.hp <= 0.0) {
            run.hp = 0.0
            bus.emit(GameEvent.PlayerDied)
        }
    }

    fun killEnemy(state: GameState, e: Enemy, pools: FxPools, bus: EventBus, scavengeOnKill: Boolean = false) {
        if (e.dead) return
        e.dead = true
        val run = state.run ?: return
        val stageDef = worldStageDef(state.world.worldState)
        if (scavengeOnKill) {
            val scavMult = 1.0 + DroneTreeSystem.computeModifiers(state).scavengeBonusMult
            state.idle.resources.raw += max(1.0, e.xp * 0.25 * scavMult * stageDef.rawMult)
        }
        run.kills++
        run.killsStreak++
        run.killsStreakTimer = 2.5
        run.score += (e.xp * run.multiplier).roundToInt()
        BuildSystem.gainXP(state, e.xp * run.stats.xpMult * stageDef.xpMult, bus)
        BuildSystem.gainJobXP(state, 2.0)
        pools.spawnParticles(e.x, e.y, e.colorHex, if (e.isBoss) 24 else 12, if (e.isBoss) 240.0 else 150.0)
        pools.spawnShockwave(
            e.x,
            e.y,
            if (e.isBoss) 115.0 else 40.0,
            e.colorHex,
            if (e.isBoss) 4.0 else 2.2,
            if (e.isBoss) 0.45 else 0.28
        )
        if (e.isBoss) pools.screenShake = max(pools.screenShake, 0.38)
        pools.spawnDamageNumber(e.x, e.y - 10.0, "+${e.xp.roundToInt()}", 0xFF66FF66L)
        state.world.bestiary[e.type] = (state.world.bestiary[e.type] ?: 0) + 1
        state.progression.codex["codex_${e.type}"] = true
        state.world.ecology.health = max(0.0, state.world.ecology.health - 0.2)
        if (e.eliteName == "NEMESIS") {
            WorldSystem.defeatNemesis(state)
        }

        val luck = run.stats.luckMult
        if (Random.nextDouble() < 0.08 * luck) {
            state.companions.cards.add(EnemyCard(id = e.type, name = e.type, count = 1, elem = e.elem))
            pools.spawnCallout(e.x, e.y - 30.0, "CARD!", 0xFFFFCC88L, 1.2)
        }
        if (Random.nextDouble() < 0.03 * luck && state.companions.tamed.none { it.type == e.type }) {
            state.companions.tamed.add(TamedEnemy(id = e.type, type = e.type, name = "${e.type} (Tamed)"))
            pools.spawnCallout(e.x, e.y - 44.0, "TAMED!", 0xFF88FF88L, 1.3)
            bus.emit(GameEvent.CompanionTamed(e.type))
        }
        if (run.killsStreak >= 5) {
            val key = "streak_${min(10, floor(run.killsStreak / 5.0).toInt() * 5)}"
            state.progression.combos[key] = (state.progression.combos[key] ?: 0) + 1
        }
        bus.emit(GameEvent.CombatDamage(e.type, true))
    }

    fun tickStatuses(state: GameState, e: Enemy, dt: Double, pools: FxPools, bus: EventBus) {
        if (!e.active || e.dead) return
        if (e.hitFlash > 0.0) e.hitFlash = max(0.0, e.hitFlash - dt)
        val iter = e.elems.entries.iterator()
        while (iter.hasNext()) {
            val entry = iter.next()
            entry.setValue(entry.value - dt)
            if (entry.value <= 0.0) iter.remove()
        }
        if (e.burn > 0.0) {
            e.burn -= dt
            e.hp -= 3.0 * dt
            pools.spawnParticles(e.x, e.y, 0xFFFF6666L, 1, 40.0)
            if (e.hp <= 0.0) killEnemy(state, e, pools, bus)
        }
        if (e.freeze > 0.0) e.freeze -= dt
        if (e.stun > 0.0) e.stun -= dt
        if (e.bleed > 0.0) {
            e.bleed -= dt
            e.hp -= 5.0 * dt
            if (e.hp <= 0.0) killEnemy(state, e, pools, bus)
        }
        if (e.corruptStacks > 0.0) {
            e.corruptStacks = max(0.0, e.corruptStacks - dt * 0.1)
            if (e.corruptStacks > 5.0 && Random.nextDouble() < dt * 0.5) {
                e.hp -= 4.0
                pools.spawnParticles(e.x, e.y, 0xFF88FF66L, 2, 40.0)
                if (e.hp <= 0.0) killEnemy(state, e, pools, bus)
            }
        }
    }

    fun updateHeat(state: GameState, dt: Double, shotThisFrame: Boolean, pools: FxPools, bus: EventBus) {
        val h = state.hero
        if (!shotThisFrame) h.heat = max(0.0, h.heat - 18.0 * dt)
        h.heatState = when {
            h.heat >= 150.0 -> "Meltdown"
            h.heat >= 100.0 -> "Overclock"
            else -> "Safe"
        }
        if (h.heatState == "Meltdown") {
            h.heat -= 25.0 * dt
            damagePlayer(state, 4.0 * dt, pools, bus)
        }
    }

    fun tickCombat(state: GameState, dt: Double, pools: FxPools, bus: EventBus) {
        val run: RunState = state.run ?: return
        if (run.weather == "acid") {
            for (e in pools.enemies.items) {
                if (e.active && !e.dead) {
                    e.hp -= 2.0 * dt
                    if (e.hp <= 0.0) killEnemy(state, e, pools, bus)
                }
            }
        }
        for (e in pools.enemies.items) {
            if (e.active) tickStatuses(state, e, dt, pools, bus)
        }
        var bw = 0.0
        for (p in pools.projectiles.items) {
            if (p.active && p.owner == "player") bw += 0.5
        }
        bw += state.companions.active.size.toDouble()
        if (run.weather == "emp") bw *= 2.0
        state.hero.bandwidthUsed = bw
        if (bw > state.hero.bandwidth) {
            state.hero.packetLoss = min(1.0, state.hero.packetLoss + dt * 0.5)
        } else {
            state.hero.packetLoss = max(0.0, state.hero.packetLoss - dt * 0.5)
        }
        state.hero.latency = if (run.weather == "emp") 0.5 else 0.0

        if (run.killsStreakTimer > 0.0) {
            run.killsStreakTimer -= dt
            if (run.killsStreakTimer <= 0.0) run.killsStreak = 0
        }
        if (run.gateChainTimer > 0.0) {
            run.gateChainTimer -= dt
            if (run.gateChainTimer <= 0.0) run.gateChain = 0
        }
        updateHeat(state, dt, run.shotThisFrame, pools, bus)
        run.shotThisFrame = false
        run.momentum = clamp(run.momentum + (if (run.killsStreak > 0) dt * 10.0 else -dt * 5.0), 0.0, 100.0)
        val chaosLv = run.chaos?.level ?: 0
        run.entropy = clamp(run.entropy + dt * (2.0 + chaosLv * 0.6), 0.0, 100.0)

        val prop = run.prophecy
        if (prop != null) {
            prop.timer -= dt
            if (prop.timer <= 0.0) {
                prop.def.trigger(run)
                run.entropy = clamp(run.entropy + 18.0, 0.0, 100.0)
                pools.spawnShockwave(BridgeLanes.ROAD_CENTER_X, 130.0, 260.0, 0xFFFF66FFL, 3.5, 0.45)
                pools.screenShake = max(pools.screenShake, 0.20)
                pools.spawnCallout(
                    BridgeLanes.ROAD_CENTER_X,
                    168.0,
                    "OMEN: ${prop.def.name.uppercase()}!",
                    0xFFFF66FFL,
                    1.45
                )
                AudioEngine.bassDrop()
                bus.emit(GameEvent.ProphecyFired(prop.def.id))
                run.prophecy = null
            }
        }
    }
}
