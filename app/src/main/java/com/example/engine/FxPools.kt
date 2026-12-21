package com.example.engine

import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

interface Poolable {
    var active: Boolean
}

class Pool<T : Poolable>(size: Int, factory: () -> T) {
    val items: List<T> = List(size) { factory().apply { active = false } }
    val free: ArrayDeque<T> = ArrayDeque<T>(size).apply { addAll(items) }
    var requests: Long = 0L
        private set
    var hits: Long = 0L
        private set

    fun acquire(): T? {
        requests++
        val it = free.removeLastOrNull() ?: return null
        it.active = true
        hits++
        return it
    }

    fun release(it: T) {
        if (!it.active) return
        it.active = false
        free.addLast(it)
    }

    fun reset() {
        free.clear()
        for (it in items) {
            it.active = false
            free.addLast(it)
        }
    }

    val hitRate: Double
        get() = if (requests > 0L) hits.toDouble() / requests.toDouble() else 0.0

    val activeCount: Int
        get() = items.size - free.size
}

class Projectile : Poolable {
    override var active: Boolean = false
    var x: Double = 0.0
    var y: Double = 0.0
    var vx: Double = 0.0
    var vy: Double = 0.0
    var dmg: Double = 0.0
    var elem: String = "physical"
    var pierce: Int = 0
    var chain: Int = 0
    var echo: Int = 0
    var owner: String = "player"
    var life: Double = 0.0
    var radius: Double = 3.0
    var colorHex: Long = 0xFFFFFFFFL
    var aoe: Double = 0.0
    val hitSet: MutableSet<Enemy> = HashSet()
    var sourceWeapon: String? = null
    var sourceEnemy: Enemy? = null
}

class Enemy : Poolable {
    override var active: Boolean = false
    var x: Double = 0.0
    var y: Double = 0.0
    var w: Double = 30.0
    var h: Double = 30.0
    var hp: Double = 0.0
    var maxHp: Double = 0.0
    var type: String = "swarm"
    var state: String = "idle"
    var stateTimer: Double = 0.0
    var speed: Double = 0.0
    var dmg: Double = 0.0
    var elem: String = "physical"
    val affixes: MutableList<String> = mutableListOf()
    var colorHex: Long = 0xFFFF6666L
    var fireCd: Double = 0.0
    var barrier: Double = 0.0
    var armor: Double = 0.0
    var evasion: Double = 0.0
    var stun: Double = 0.0
    var freeze: Double = 0.0
    var burn: Double = 0.0
    var bleed: Double = 0.0
    var corruptStacks: Double = 0.0
    var vamp: Double = 0.0
    var xp: Double = 0.0
    val elems: MutableMap<String, Double> = mutableMapOf()
    var isBoss: Boolean = false
    var phase: Int = 0
    var dead: Boolean = false
    var eliteName: String = ""
}

class Gate : Poolable {
    override var active: Boolean = false
    var x: Double = 0.0
    var y: Double = 0.0
    var w: Double = 96.0
    var h: Double = 56.0
    var kind: String = "add"
    var value: Int = 1
    var decrypted: Boolean = false
    var hp: Double = 0.0
    var colorHex: Long = 0xFF66CCFFL
    var doubleCross: Boolean = false
    var applied: Boolean = false
}

class DamageNumber : Poolable {
    override var active: Boolean = false
    var x: Double = 0.0
    var y: Double = 0.0
    var vy: Double = 0.0
    var life: Double = 0.0
    var text: String = ""
    var colorHex: Long = 0xFFFFFFFFL
    var scale: Double = 1.0
}

class Particle : Poolable {
    override var active: Boolean = false
    var x: Double = 0.0
    var y: Double = 0.0
    var vx: Double = 0.0
    var vy: Double = 0.0
    var life: Double = 0.0
    var maxLife: Double = 0.0
    var colorHex: Long = 0xFFFFFFFFL
    var size: Double = 2.0
}

class Callout : Poolable {
    override var active: Boolean = false
    var x: Double = 0.0
    var y: Double = 0.0
    var vy: Double = 0.0
    var life: Double = 0.0
    var text: String = ""
    var colorHex: Long = 0xFFFFFFFFL
    var scale: Double = 1.0
}

class FxPools {
    val projectiles = Pool(640) { Projectile() }
    val enemies = Pool(192) { Enemy() }
    val gates = Pool(96) { Gate() }
    val damageNumbers = Pool(256) { DamageNumber() }
    val particles = Pool(640) { Particle() }
    val callouts = Pool(96) { Callout() }

    fun resetRunPools() {
        projectiles.reset()
        enemies.reset()
        gates.reset()
    }

    fun spawnParticles(x: Double, y: Double, colorHex: Long, count: Int = 6, speed: Double = 140.0) {
        repeat(count) {
            val p = particles.acquire() ?: return
            val a = Random.nextDouble() * Math.PI * 2.0
            val sp = speed * (0.5 + Random.nextDouble())
            p.x = x
            p.y = y
            p.vx = cos(a) * sp
            p.vy = sin(a) * sp
            p.life = 0.4 + Random.nextDouble() * 0.4
            p.maxLife = p.life
            p.colorHex = colorHex
            p.size = 2.0 + Random.nextDouble() * 3.0
        }
    }

    fun spawnDamageNumber(
        x: Double,
        y: Double,
        text: String,
        colorHex: Long = 0xFFFFFFFFL,
        scale: Double = 1.0
    ) {
        val d = damageNumbers.acquire() ?: return
        d.x = x
        d.y = y
        d.vy = -40.0
        d.life = 0.7
        d.text = text
        d.colorHex = colorHex
        d.scale = scale
    }

    fun spawnCallout(
        x: Double,
        y: Double,
        text: String,
        colorHex: Long = 0xFFFFFFFFL,
        scale: Double = 1.0
    ) {
        val c = callouts.acquire() ?: return
        c.x = x
        c.y = y
        c.vy = -30.0
        c.life = 1.2
        c.text = text
        c.colorHex = colorHex
        c.scale = scale
    }

    fun tickFx(dt: Double) {
        for (p in particles.items) {
            if (!p.active) continue
            p.life -= dt
            if (p.life <= 0.0) {
                particles.release(p)
                continue
            }
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.vy += 200.0 * dt
        }
        for (d in damageNumbers.items) {
            if (!d.active) continue
            d.life -= dt
            if (d.life <= 0.0) {
                damageNumbers.release(d)
                continue
            }
            d.y += d.vy * dt
            d.vy *= 0.96
        }
        for (c in callouts.items) {
            if (!c.active) continue
            c.life -= dt
            if (c.life <= 0.0) {
                callouts.release(c)
                continue
            }
            c.y += c.vy * dt
        }
    }
}
