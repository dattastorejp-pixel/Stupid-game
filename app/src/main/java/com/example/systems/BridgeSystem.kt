package com.example.systems

import com.example.engine.AudioEngine
import com.example.engine.EventBus
import com.example.engine.FxPools
import com.example.engine.Gate
import com.example.engine.clamp
import com.example.engine.lerp
import com.example.model.ENEMY_ARCHETYPES
import com.example.model.GameState
import com.example.model.RunSnapshotSummary
import com.example.model.RunState
import com.example.model.WEAPON_ARCHETYPES
import com.example.model.WEATHERS
import com.example.model.worldStageDef
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

const val LOGICAL_W = 960.0
const val LOGICAL_H = 600.0

/**
 * 4-lane bridge geometry in logical space (road spans x=80..880, centered at 480).
 * Every regular enemy and gate spawns on one of these 4 exact lane centers at y=0 (far bridge crest).
 */
object BridgeLanes {
    const val LANE_COUNT = 4
    const val LANE_WIDTH = 200.0
    const val ROAD_CENTER_X = LOGICAL_W / 2.0
    const val ROAD_LEFT_X = ROAD_CENTER_X - (LANE_COUNT * LANE_WIDTH) / 2.0   // 80.0
    const val ROAD_RIGHT_X = ROAD_CENTER_X + (LANE_COUNT * LANE_WIDTH) / 2.0  // 880.0
    const val HERO_Y = 520.0

    fun laneCenter(lane: Int): Double {
        val clamped = lane.coerceIn(0, LANE_COUNT - 1)
        return ROAD_LEFT_X + (clamped + 0.5) * LANE_WIDTH
    }

    fun nearestLane(x: Double): Int {
        return ((x - ROAD_LEFT_X) / LANE_WIDTH).toInt().coerceIn(0, LANE_COUNT - 1)
    }
}

object BridgeSystem {
    fun setWeather(state: GameState, weatherId: String, pools: FxPools? = null): Boolean {
        if (!MetaSystem.isWeatherUnlocked(state)) return false
        val def = WEATHERS.find { it.id == weatherId } ?: return false
        state.meta.selectedWeather = def.id
        val run = state.run
        if (run != null) {
            run.weather = def.id
            if (run.active) {
                run.weatherTimer = if (def.id == "none") 25.0 else 45.0
                run.weatherFxFlash = if (def.id == "none") 0.0 else 0.85
                if (pools != null) {
                    pools.spawnCallout(BridgeLanes.ROAD_CENTER_X, 92.0, "WEATHER: ${def.name}", 0xFF88CCFFL, 1.2)
                }
            }
        }
        return true
    }

    fun startRun(state: GameState, pools: FxPools) {
        val stats = BuildSystem.computeStats(state)
        state.meta.totalRuns++
        state.meta.seed += 1
        val stageDef = worldStageDef(state.world.worldState)
        val weatherUnlocked = MetaSystem.isWeatherUnlocked(state)
        val chosenWeather = if (weatherUnlocked) {
            state.meta.selectedWeather.takeIf { id -> WEATHERS.any { it.id == id } } ?: "none"
        } else {
            "none"
        }
        val run = RunState(
            active = true,
            hp = stats.maxHp,
            maxHp = stats.maxHp,
            stats = stats,
            weather = chosenWeather,
            weatherTimer = if (chosenWeather == "none") 25.0 else 45.0,
            weatherFxFlash = if (chosenWeather == "none") 0.0 else 0.75,
            multiplier = 1.0 + stageDef.startMultBonus,
            gateBonus = stageDef.gateBonus,
            gateMult = 1.0 + stageDef.gateMultBonus
        )
        state.run = run
        val selectedChaosLevel = if (MetaSystem.isChaosSystemUnlocked(state)) {
            state.meta.chaosLevel.coerceIn(0, 4)
        } else {
            0
        }
        val chaosLevel = if (state.meta.variant == "chaos") {
            selectedChaosLevel.coerceAtLeast(1)
        } else {
            selectedChaosLevel
        }
        if (chaosLevel > 0) MetaSystem.rollChaos(state, chaosLevel)
        val patron = if (MetaSystem.isPatronUnlocked(state)) state.hero.patronElem else null
        if (patron != null) {
            run.stats.elemMult[patron] = (run.stats.elemMult[patron] ?: 1.0) + 0.3
        }
        if (Random.nextDouble() < 0.5) {
            MetaSystem.applyModifier(state, pools)
        }
        MetaSystem.addChronicle(state, "Run started in ${state.world.sector}")
        AudioEngine.fanfare()
        CompanionsSystem.reviveDownedForNewRun(state)
        pools.resetRunPools()
    }

    fun endRun(state: GameState, victory: Boolean, pools: FxPools) {
        val run = state.run ?: return
        if (!run.active) return
        run.active = false
        state.meta.totalRuns = max(state.meta.totalRuns, 1)
        state.meta.lastSnapshots.add(
            RunSnapshotSummary(
                level = state.hero.level,
                kills = run.kills,
                score = run.score
            )
        )
        if (state.meta.lastSnapshots.size > 5) state.meta.lastSnapshots.removeAt(0)
        val stageDef = worldStageDef(state.world.worldState)
        state.progression.researchPoints += run.score / 500
        state.progression.prestige.essence += run.score / 2000
        state.idle.resources.raw += (run.score / 100).toDouble() * stageDef.rawMult
        state.totalKills += run.kills
        MetaSystem.addChronicle(
            state,
            "${if (victory) "Run completed" else "Run ended"} — score ${run.score}, kills ${run.kills}"
        )
        if (!victory) {
            WorldSystem.onPlayerDeath(state, "run_ended")
            if (state.meta.variant == "hardcore") {
                PrestigeSystem.resetHeroProgress(state)
            }
        }
        MetaSystem.unlockSystem(state, "hero")
        MetaSystem.unlockSystem(state, "world")
        MetaSystem.unlockSystem(state, "neural")
        if (state.totalKills >= 3) MetaSystem.unlockSystem(state, "squad")
        if (PrestigeSystem.canPrestige(state, "rebirth") || state.progression.prestige.rebirths >= 1) {
            MetaSystem.unlockSystem(state, "prestige")
        }
        for (imp in state.hero.implants) {
            imp.wear = clamp(imp.wear + 5.0, 0.0, 100.0)
        }
        pools.resetRunPools()
    }

    private fun spawnEnemy(state: GameState, pools: FxPools) {
        val run = state.run ?: return
        val e = pools.enemies.acquire() ?: return
        val tier = state.world.tier
        val weights = mutableMapOf(
            "swarm" to 30.0,
            "elite" to 14.0 + tier * 4.0 + run.eliteBonus * 20.0,
            "brute" to 8.0 + tier * 3.0,
            "caster" to 10.0,
            "turret" to 6.0,
            "assassin" to 8.0,
            "commander" to 2.0 + tier * 2.0
        )
        val chaosEliteRate = run.chaos?.mods?.find { it.id == "elite_rate" }?.value ?: 0.0
        weights["elite"] = (weights["elite"] ?: 14.0) * (1.0 + chaosEliteRate)
        val total = weights.values.sum()
        var r = Random.nextDouble() * total
        var type = "swarm"
        for ((k, v) in weights) {
            r -= v
            if (r <= 0.0) {
                type = k
                break
            }
        }
        val tpl = ENEMY_ARCHETYPES[type] ?: ENEMY_ARCHETYPES.getValue("swarm")
        val stageDef = worldStageDef(state.world.worldState)
        val chaosHp = run.chaos?.mods?.find { it.id == "enemy_hp" }?.value ?: 0.0
        val chaosDmg = run.chaos?.mods?.find { it.id == "enemy_dmg" }?.value ?: 0.0
        val ascendedHp = if (state.meta.variant == "ascended") 1.5 else 1.0
        val ascendedDmg = if (state.meta.variant == "ascended") 1.25 else 1.0
        val hpMult = (1.0 + tier * 0.35) * (1.0 + chaosHp) * ascendedHp * stageDef.enemyHpMult

        e.dead = false
        e.type = type
        e.w = tpl.w
        e.h = tpl.h
        e.x = BridgeLanes.laneCenter(Random.nextInt(BridgeLanes.LANE_COUNT))
        e.y = 0.0
        e.maxHp = (tpl.hp * hpMult).roundToInt().toDouble()
        e.hp = e.maxHp
        e.speed = tpl.speed * (0.9 + Random.nextDouble() * 0.2) * (1.0 - run.enemySlow)
        e.dmg = tpl.dmg * (1.0 + tier * 0.2) * (1.0 + chaosDmg) * ascendedDmg * stageDef.enemyDmgMult
        e.elem = tpl.elem
        e.colorHex = tpl.colorHex
        e.xp = tpl.xp * (1.0 + tier * 0.2)
        e.fireCd = tpl.fireCd * (0.6 + Random.nextDouble() * 0.8)
        e.barrier = 0.0
        e.armor = 0.0
        e.evasion = 0.0
        e.stun = 0.0
        e.freeze = 0.0
        e.burn = 0.0
        e.bleed = 0.0
        e.corruptStacks = 0.0
        e.vamp = 0.0
        e.elems.clear()
        e.state = "advance"
        e.stateTimer = 0.0
        e.isBoss = false
        e.phase = 0
        e.affixes.clear()
        e.eliteName = ""
        e.hitFlash = 0.0
        e.fireFlash = 0.0

        if (Random.nextDouble() < 0.15 + tier * 0.05) {
            val af = AFFIXES.random()
            af.apply(e)
            e.affixes.add(af.id)
            e.eliteName = af.name
        }
        val nem = state.world.nemesis
        if (nem != null && Random.nextDouble() < 0.02) {
            e.isBoss = true
            e.maxHp = (400.0 + nem.level * 30.0) * (1.0 + chaosHp) * ascendedHp
            e.hp = e.maxHp
            e.dmg *= 1.5
            e.colorHex = 0xFFFF00FFL
            e.eliteName = "NEMESIS"
            e.xp *= 5.0
        }
    }

    private fun spawnBoss(state: GameState, pools: FxPools) {
        val run = state.run ?: return
        val e = pools.enemies.acquire() ?: return
        val snapshots = state.meta.lastSnapshots
        val isParadox = snapshots.isNotEmpty() && Random.nextDouble() < 0.4
        val snap = if (isParadox) snapshots.random() else null

        e.dead = false
        e.type = "commander"
        e.w = 90.0
        e.h = 90.0
        e.x = BridgeLanes.ROAD_CENTER_X
        e.y = 0.0
        val chaosHp = run.chaos?.mods?.find { it.id == "enemy_hp" }?.value ?: 0.0
        val chaosDmg = run.chaos?.mods?.find { it.id == "enemy_dmg" }?.value ?: 0.0
        val ascendedHp = if (state.meta.variant == "ascended") 1.5 else 1.0
        val ascendedDmg = if (state.meta.variant == "ascended") 1.25 else 1.0
        e.maxHp = (600.0 + state.world.tier * 200.0 + (snap?.kills ?: 0) * 20.0) * (1.0 + chaosHp) * ascendedHp
        e.hp = e.maxHp
        e.speed = 22.0
        e.dmg = (26.0 + state.world.tier * 8.0) * (1.0 + chaosDmg) * ascendedDmg
        e.elem = "physical"
        e.colorHex = if (isParadox) 0xFFFF00FFL else 0xFFFFFF66L
        e.xp = 200.0
        e.fireCd = 1.2
        e.barrier = 0.0
        e.armor = 40.0
        e.evasion = 0.05
        e.stun = 0.0
        e.freeze = 0.0
        e.burn = 0.0
        e.bleed = 0.0
        e.corruptStacks = 0.0
        e.vamp = 0.0
        e.elems.clear()
        e.state = "advance"
        e.stateTimer = 0.0
        e.isBoss = true
        e.phase = 1
        e.affixes.clear()
        e.eliteName = if (isParadox) "PARADOX BOSS" else "BOSS"
        e.hitFlash = 0.0
        e.fireFlash = 0.0
        run.boss = e
        run.bossCd = 70.0
        pools.spawnCallout(
            LOGICAL_W / 2.0,
            120.0,
            "${if (isParadox) "PARADOX BOSS: " else "BOSS: "}${e.eliteName}",
            0xFFFF66FFL,
            1.6
        )
        AudioEngine.alarm()
    }

    private fun spawnGate(pools: FxPools) {
        val g = pools.gates.acquire() ?: return
        val r = Random.nextDouble()
        val kind = when {
            r < 0.35 -> "add"
            r < 0.60 -> "mul"
            r < 0.80 -> "sub"
            else -> "encrypted"
        }
        g.kind = kind
        val occupiedNearTop = pools.gates.items
            .filter { it.active && it.y < 140.0 }
            .map { BridgeLanes.nearestLane(it.x) }
            .toSet()
        val openLanes = (0 until BridgeLanes.LANE_COUNT).filter { it !in occupiedNearTop }
        val lane = if (openLanes.isNotEmpty()) openLanes.random() else Random.nextInt(BridgeLanes.LANE_COUNT)
        g.x = BridgeLanes.laneCenter(lane)
        g.y = 0.0
        g.w = BridgeLanes.LANE_WIDTH
        g.h = 68.0
        g.applied = false
        g.decrypted = kind != "encrypted"
        g.hp = if (kind == "encrypted") 30.0 else 0.0
        g.value = when (kind) {
            "add" -> 1 + Random.nextInt(3)
            "mul" -> 2
            else -> 1
        }
        g.doubleCross = Random.nextDouble() < 0.08
        g.colorHex = when {
            g.doubleCross -> 0xFFFFCC88L
            kind == "add" -> 0xFF66CCFFL
            kind == "mul" -> 0xFF66FF66L
            kind == "sub" -> 0xFFFF6666L
            else -> 0xFFFFCC66L
        }
    }

    private fun applyGate(state: GameState, g: Gate, pools: FxPools) {
        val run = state.run ?: return
        if (g.applied) return
        g.applied = true
        run.gateChain++
        run.gateChainTimer = 2.5
        val chaosLv = run.chaos?.level ?: 0
        run.entropy = clamp(run.entropy + (if (chaosLv >= 2) 4.0 else 2.0), 0.0, 100.0)
        val chainMult = 1.0 + run.gateChain * 0.1
        val valNum = g.value * chainMult * run.gateMult
        if (g.doubleCross) {
            WorldSystem.applyDoubleCross(state, WorldSystem.rollDoubleCross(), pools)
            AudioEngine.clang()
            pools.gates.release(g)
            return
        }
        when (g.kind) {
            "add" -> {
                run.multiplier += valNum
                run.score += (valNum * 50.0).roundToInt()
                pools.spawnCallout(g.x, g.y, "+${String.format("%.1f", valNum)}", 0xFF66CCFFL, 1.2)
                AudioEngine.gateGood()
            }
            "mul" -> {
                run.multiplier *= valNum
                run.score += (valNum * 100.0).roundToInt()
                pools.spawnCallout(g.x, g.y, "×${String.format("%.1f", valNum)}", 0xFF66FF66L, 1.4)
                AudioEngine.gateGood()
            }
            "sub" -> {
                run.multiplier = max(1.0, run.multiplier - valNum)
                pools.spawnCallout(g.x, g.y, "-${String.format("%.1f", valNum)}", 0xFFFF6666L, 1.2)
                AudioEngine.gateBad()
            }
        }
        pools.spawnParticles(g.x, g.y, g.colorHex, 10)
        pools.gates.release(g)
    }

    private fun fireWeapon(state: GameState, targetX: Double, targetY: Double, pools: FxPools) {
        val run = state.run ?: return
        val h = state.hero
        val w = h.weapons.getOrNull(h.activeWeapon) ?: return
        val arch = WEAPON_ARCHETYPES.find { it.id == w.arch } ?: return
        val s = run.stats
        val heatMult = s.heatMult * (if (run.weather == "blackout") 2.0 else 1.0)
        if (h.heatState == "Meltdown") return

        val gemProj = h.gems.sumOf { g -> g.supports.sumOf { it.addProj } }
        val gemPierce = h.gems.sumOf { g -> g.supports.sumOf { it.addPierce } }
        val gemChain = h.gems.sumOf { g -> g.supports.sumOf { it.addChain } }
        val gemEcho = h.gems.sumOf { g -> g.supports.sumOf { it.addEcho } }

        val projCount = arch.proj + s.multishot + (if ("multishot" in w.mods) 1 else 0) + gemProj
        val pierce = arch.pierce + s.pierce + (if ("pierce" in w.mods) 1 else 0) + gemPierce
        val chain = arch.chain + s.chain + (if ("chain" in w.mods) 1 else 0) + gemChain
        val echo = arch.echo + s.bounce + (if ("echo" in w.mods) 1 else 0) + gemEcho
        val dmg = arch.dmg * (1.0 + (w.level - 1) * 0.15) * (if (h.heatState == "Overclock") 1.3 else 1.0)

        for (i in 0 until projCount) {
            val p = pools.projectiles.acquire() ?: break
            val spread = arch.spread * (if (projCount > 1) (i - (projCount - 1) / 2.0) else 0.0) +
                (Random.nextDouble() - 0.5) * 0.02
            val muzzleX = run.heroX + 50.0
            val muzzleY = 416.0
            val dx = targetX - muzzleX
            val dy = targetY - muzzleY
            val dist = max(1.0, hypot(dx, dy))
            val spd = 700.0 * (1.0 - h.latency * 0.5)
            p.x = muzzleX
            p.y = muzzleY
            p.vx = (dx / dist) * spd + spread * 300.0
            p.vy = (dy / dist) * spd
            p.dmg = dmg
            p.elem = w.elem
            p.pierce = pierce
            p.chain = chain
            p.echo = echo
            p.owner = "player"
            p.life = 2.0
            p.radius = 3.5
            p.colorHex = arch.colorHex
            p.aoe = arch.aoe
            p.hitSet.clear()
            p.sourceWeapon = arch.id
            p.sourceEnemy = null
            p.spriteKind = ""
            p.scavengeOnKill = false
            p.companionDamage = false
        }
        h.heat += arch.heat * heatMult
        run.shotThisFrame = true
        pools.muzzleFlash = 0.08
        AudioEngine.shoot()
    }

    fun tickBridge(state: GameState, dt: Double, pools: FxPools, bus: EventBus) {
        pools.tickFx(dt)
        val run = state.run ?: return
        if (!run.active) return

        if (run.adBuffActive) {
            run.adBuffTimer -= dt
            if (run.adBuffTimer <= 0.0) {
                run.adBuffActive = false
                run.stats.dmgMult /= 3.0
                run.stats.rateMult /= 2.0
            }
        }

        run.statTimer += dt
        if (run.statTimer > 0.3) {
            run.statTimer = 0.0
            val previousMaxHp = run.maxHp
            val healthRatio = if (previousMaxHp > 0.0) {
                (run.hp / previousMaxHp).coerceIn(0.0, 1.0)
            } else {
                1.0
            }
            val recomputed = BuildSystem.computeStats(state)
            val patron = if (MetaSystem.isPatronUnlocked(state)) state.hero.patronElem else null
            if (patron != null) {
                recomputed.elemMult[patron] = (recomputed.elemMult[patron] ?: 1.0) + 0.3
            }
            for (modifier in run.modifiers) modifier.apply(recomputed, run)
            if (run.adBuffActive) {
                recomputed.dmgMult *= 3.0
                recomputed.rateMult *= 2.0
            }
            run.stats = recomputed
            run.maxHp = recomputed.maxHp
            run.hp = (healthRatio * run.maxHp).coerceIn(0.0, run.maxHp)
        }

        run.t += dt
        run.speed = 200.0 + min(420.0, run.t * 4.0) + (state.world.tier - 1) * 40.0
        run.distance += run.speed * dt
        run.heroX = lerp(run.heroX, run.heroTargetX, min(1.0, dt * 12.0 * run.stats.moveMult))
        run.heroX = clamp(run.heroX, BridgeLanes.ROAD_LEFT_X + 20.0, BridgeLanes.ROAD_RIGHT_X - 20.0)

        val stageDef = worldStageDef(state.world.worldState)
        run.gateCd -= dt
        if (run.gateCd <= 0.0) {
            run.gateCd = max(0.85, 2.2 - (run.gateBonus + stageDef.gateBonus) * 0.55)
            spawnGate(pools)
        }
        run.spawnCd -= dt
        if (run.spawnCd <= 0.0) {
            val chaosSpawnRate = run.chaos?.mods?.find { it.id == "spawn_rate" }?.value ?: 0.0
            val baseSpawnCd = 0.95 - min(0.42, run.t * 0.003) - run.swarmBonus * 0.25
            val ascendedSpawnScale = if (state.meta.variant == "ascended") 0.8 else 1.0
            val totalSpawnScale = (1.0 - chaosSpawnRate - stageDef.spawnRateBoost).coerceAtLeast(0.1)
            run.spawnCd = max(0.28, baseSpawnCd * totalSpawnScale * ascendedSpawnScale)
            spawnEnemy(state, pools)
        }
        val chaosLv = run.chaos?.level ?: 0
        val bossAlive = run.boss?.let { it.active && !it.dead } == true
        if (!bossAlive) {
            run.bossCd -= dt
            if (run.bossCd <= 0.0) {
                spawnBoss(state, pools)
            }
        }
        if (run.weatherFxFlash > 0.0) {
            run.weatherFxFlash = max(0.0, run.weatherFxFlash - dt)
        }
        if (MetaSystem.isWeatherUnlocked(state)) {
            run.weatherTimer -= dt
            if (run.weatherTimer <= 0.0) {
                run.weatherTimer = 25.0 + Random.nextDouble() * 20.0
                val w = WEATHERS.random()
                if (w.id != run.weather) {
                    run.weather = w.id
                    run.weatherFxFlash = if (w.id == "none") 0.0 else 0.75
                    pools.spawnCallout(BridgeLanes.ROAD_CENTER_X, 92.0, "WEATHER: ${w.name}", 0xFF88CCFFL, 1.2)
                }
            } else if (run.weather == "emp" && Random.nextDouble() < dt * 0.22) {
                run.weatherFxFlash = max(run.weatherFxFlash, 0.35)
            }
        }

        val paceMult = 1.0 + chaosLv * 0.15
        run.anomalyCooldown -= dt * paceMult
        if (run.anomalyCooldown <= 0.0) {
            MetaSystem.rollAnomaly(state, pools)
        }
        if (run.prophecy == null) {
            run.prophecyCooldown -= dt * paceMult
            if (run.prophecyCooldown <= 0.0) {
                MetaSystem.rollProphecy(state, pools)
            }
        }

        val h = state.hero
        val w = h.weapons.getOrNull(h.activeWeapon)
        if (w != null) {
            val arch = WEAPON_ARCHETYPES.find { it.id == w.arch }
            if (arch != null) {
                run.fireCd -= dt * run.stats.rateMult * (if (h.heatState == "Overclock") 1.4 else 1.0)
                if (run.fireCd <= 0.0) {
                    var tx: Double? = null
                    var ty: Double? = null
                    if (run.mouseAim) {
                        tx = run.mouseX
                        ty = run.mouseY
                    } else if (state.meta.autoAim) {
                        var nd = 1e9
                        for (e in pools.enemies.items) {
                            if (!e.active || e.dead) continue
                            val d = hypot(e.x - run.heroX, e.y - 520.0)
                            if (d < nd) {
                                nd = d
                                tx = e.x
                                ty = e.y
                            }
                        }
                        if (tx == null) {
                            for (g in pools.gates.items) {
                                if (!g.active || g.decrypted) continue
                                val d = hypot(g.x - run.heroX, g.y - 520.0)
                                if (d < nd) {
                                    nd = d
                                    tx = g.x
                                    ty = g.y
                                }
                            }
                        }
                    }
                    if (tx != null && ty != null) {
                        fireWeapon(state, tx, ty, pools)
                        run.fireCd = arch.rate
                    }
                }
            }
        }

        for (p in pools.projectiles.items) {
            if (!p.active) continue
            p.life -= dt
            if (p.life <= 0.0) {
                pools.projectiles.release(p)
                continue
            }
            p.x += p.vx * dt
            p.y += p.vy * dt
            if (p.y < -40.0 || p.y > LOGICAL_H + 40.0 || p.x < -40.0 || p.x > LOGICAL_W + 40.0) {
                pools.projectiles.release(p)
                continue
            }
            if (p.owner == "player") {
                for (e in pools.enemies.items) {
                    if (!e.active || e.dead) continue
                    if (e in p.hitSet) continue
                    if (abs(p.x - e.x) < e.w / 2.0 + p.radius && abs(p.y - e.y) < e.h / 2.0 + p.radius) {
                        p.hitSet.add(e)
                        CombatSystem.damageEnemy(
                            state, e, p.dmg, p.elem, pools, bus,
                            applyHeroModifiers = !p.companionDamage,
                            scavengeOnKill = p.scavengeOnKill
                        )
                        when (p.spriteKind) {
                            "gunner" -> pools.spawnBurst(p.x, p.y, size = 76.0, life = 0.32, kind = "gunner_hit")
                            "scout" -> pools.spawnBurst(p.x, p.y, size = 78.0, life = 0.32, kind = "scout_hit")
                            "sniper" -> pools.spawnBurst(p.x, p.y, size = 94.0, life = 0.36, kind = "sniper_hit")
                            "orbital" -> {
                                pools.spawnBurst(p.x, p.y, size = 128.0, life = 0.38, kind = "orbital_hit")
                                pools.spawnShockwave(p.x, p.y, 72.0, 0xFF66FFFFL, 2.5, 0.32)
                            }
                        }
                        if (p.aoe > 0.0) {
                            for (o in pools.enemies.items) {
                                if (!o.active || o.dead || o === e) continue
                                if (hypot(o.x - e.x, o.y - e.y) < p.aoe) {
                                    CombatSystem.damageEnemy(
                                        state, o, p.dmg * 0.5, p.elem, pools, bus,
                                        applyHeroModifiers = !p.companionDamage,
                                        scavengeOnKill = p.scavengeOnKill
                                    )
                                }
                            }
                            pools.spawnParticles(p.x, p.y, p.colorHex, 8)
                        }
                        if (p.chain > 0) {
                            var chained = 0
                            for (o in pools.enemies.items) {
                                if (!o.active || o.dead || o === e || chained >= p.chain) continue
                                if (hypot(o.x - e.x, o.y - e.y) < 140.0) {
                                    CombatSystem.damageEnemy(
                                        state, o, p.dmg * 0.6, "lightning", pools, bus,
                                        applyHeroModifiers = !p.companionDamage,
                                        scavengeOnKill = p.scavengeOnKill
                                    )
                                    pools.spawnParticles(o.x, o.y, 0xFF66FFFFL, 3, 90.0)
                                    chained++
                                }
                            }
                        }
                        if (p.echo > 0) {
                            var echoed = 0
                            for (o in pools.enemies.items) {
                                if (!o.active || o.dead || o === e || o in p.hitSet || echoed >= p.echo) continue
                                if (hypot(o.x - e.x, o.y - e.y) < 180.0) {
                                    p.hitSet.add(o)
                                    CombatSystem.damageEnemy(
                                        state, o, p.dmg * 0.5, p.elem, pools, bus,
                                        applyHeroModifiers = !p.companionDamage,
                                        scavengeOnKill = p.scavengeOnKill
                                    )
                                    echoed++
                                }
                            }
                        }
                        if (p.pierce > 0) {
                            p.pierce--
                        } else {
                            pools.projectiles.release(p)
                            break
                        }
                    }
                }
                if (!p.active) continue
                for (g in pools.gates.items) {
                    if (!g.active || g.decrypted) continue
                    if (abs(p.x - g.x) < g.w / 2.0 && abs(p.y - g.y) < g.h / 2.0) {
                        g.hp -= p.dmg
                        when (p.spriteKind) {
                            "gunner" -> pools.spawnBurst(p.x, p.y, size = 60.0, life = 0.28, kind = "gunner_hit")
                            "scout" -> pools.spawnBurst(p.x, p.y, size = 62.0, life = 0.28, kind = "scout_hit")
                            "sniper" -> pools.spawnBurst(p.x, p.y, size = 76.0, life = 0.32, kind = "sniper_hit")
                            "orbital" -> pools.spawnBurst(p.x, p.y, size = 96.0, life = 0.32, kind = "orbital_hit")
                            else -> pools.spawnParticles(p.x, p.y, 0xFFFFCC66L, 3)
                        }
                        if (g.hp <= 0.0) {
                            g.decrypted = true
                            pools.spawnCallout(g.x, g.y - 20.0, "DECRYPTED!", 0xFF66FF66L, 1.3)
                            AudioEngine.zap()
                        }
                        pools.projectiles.release(p)
                        break
                    }
                }
            } else {
                var absorbedByDrone = false
                for (uidStr in state.companions.active) {
                    val comp = state.companions.roster.find { it.uid == uidStr } ?: continue
                    if (!comp.hasPos || !comp.alive || comp.hp <= 0.0) continue
                    val hitRadius = if (comp.role == "Tank" || comp.id == "bulwark") 26.0 else 20.0
                    if (abs(p.x - comp.x) < hitRadius && abs(p.y - comp.y) < hitRadius) {
                        CompanionsSystem.damageCompanion(state, comp, p.dmg, pools)
                        pools.projectiles.release(p)
                        absorbedByDrone = true
                        break
                    }
                }
                if (!absorbedByDrone && abs(p.x - run.heroX) < 26.0 && abs(p.y - 520.0) < 26.0) {
                    val hpBeforeHit = run.hp
                    CombatSystem.damagePlayer(state, p.dmg, pools, bus)
                    val damageDealt = (hpBeforeHit - run.hp).coerceAtLeast(0.0)
                    val source = p.sourceEnemy
                    if (damageDealt > 0.0 && source != null && source.active && !source.dead && source.vamp > 0.0) {
                        source.hp = min(source.maxHp, source.hp + damageDealt * source.vamp)
                    }
                    pools.spawnParticles(p.x, p.y, 0xFFFF6666L, 4)
                    pools.projectiles.release(p)
                }
            }
        }

        for (e in pools.enemies.items) {
            if (!e.active) continue
            if (e.dead) {
                pools.enemies.release(e)
                continue
            }
            val incapacitated = e.freeze > 0.0 || e.stun > 0.0
            if (!incapacitated) {
                e.y += e.speed * dt * (if (e.isBoss) 0.22 else 0.42)
            }
            e.stateTimer -= dt
            if (e.stateTimer <= 0.0) {
                e.stateTimer = 1.5 + Random.nextDouble() * 2.0
                e.state = when (e.state) {
                    "advance" -> if (Random.nextDouble() < 0.5) "flank" else "attack"
                    else -> "advance"
                }
            }
            e.x = if (e.isBoss) {
                BridgeLanes.ROAD_CENTER_X
            } else {
                BridgeLanes.laneCenter(BridgeLanes.nearestLane(e.x))
            }
            if (e.fireFlash > 0.0) e.fireFlash = max(0.0, e.fireFlash - dt)
            e.fireCd -= dt
            if (!incapacitated && e.fireCd <= 0.0 && e.y > 40.0 && e.y < 500.0) {
                e.fireCd = (if (e.isBoss) 0.7 else 1.6) + Random.nextDouble() * 1.5
                e.fireFlash = 0.28
                val p = pools.projectiles.acquire()
                if (p != null) {
                    p.x = e.x
                    p.y = e.y
                    val dx = run.heroX - e.x
                    val dy = 520.0 - e.y
                    val d = max(1.0, hypot(dx, dy))
                    val spd = 260.0
                    p.vx = (dx / d) * spd
                    p.vy = (dy / d) * spd
                    p.dmg = e.dmg
                    p.elem = e.elem
                    p.pierce = 0
                    p.chain = 0
                    p.echo = 0
                    p.owner = "enemy"
                    p.life = 3.0
                    p.radius = 4.5
                    p.colorHex = e.colorHex
                    p.aoe = 0.0
                    p.hitSet.clear()
                    p.sourceWeapon = null
                    p.sourceEnemy = e
                    p.spriteKind = ""
                    p.scavengeOnKill = false
                    p.companionDamage = false
                }
            }
            if (e.isBoss && e.phase == 1 && e.hp < e.maxHp * 0.5) {
                e.phase = 2
                e.speed *= 1.8
                e.dmg *= 1.5
                e.fireCd = 0.4
                pools.spawnCallout(e.x, e.y - 40.0, "PHASE 2!", 0xFFFF8888L, 1.6)
                pools.spawnShockwave(e.x, e.y, 130.0, 0xFFFF2E4CL, 4.0, 0.45)
                pools.screenShake = max(pools.screenShake, 0.25)
                AudioEngine.bassDrop()
            }
            if (e.y > LOGICAL_H + 60.0) {
                pools.enemies.release(e)
            }
        }

        for (g in pools.gates.items) {
            if (!g.active) continue
            g.y += run.speed * dt * 0.26
            if (g.y > LOGICAL_H + 80.0) {
                pools.gates.release(g)
                continue
            }
            if (!g.applied && abs(g.x - run.heroX) < g.w * 0.48 && abs(g.y - BridgeLanes.HERO_Y) < g.h / 2.0 + 24.0) {
                if (g.decrypted) {
                    applyGate(state, g, pools)
                } else {
                    run.multiplier = max(1.0, run.multiplier * 0.9)
                    pools.spawnCallout(g.x, g.y, "ENCRYPTED!", 0xFFFF6666L, 1.2)
                    g.applied = true
                    pools.gates.release(g)
                }
            }
        }

        CombatSystem.tickCombat(state, dt, pools, bus)
        if (run.hp <= 0.0) endRun(state, false, pools)
    }
}
