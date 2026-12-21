package com.example.engine

import java.util.UUID
import kotlin.math.max
import kotlin.math.min

fun makeRNG(seed: Int): () -> Double {
    var a = if (seed == 0) 1 else seed
    return {
        a = a + 0x6D2B79F5
        var t = (a xor (a ushr 15)) * (1 or a)
        t = (t + (t xor (t ushr 7)) * (61 or t)) xor t
        val u = (t xor (t ushr 14)).toLong() and 0xFFFFFFFFL
        u.toDouble() / 4294967296.0
    }
}

fun clamp(v: Double, a: Double, b: Double): Double = max(a, min(b, v))
fun clamp(v: Float, a: Float, b: Float): Float = max(a, min(b, v))
fun clamp(v: Int, a: Int, b: Int): Int = max(a, min(b, v))
fun lerp(a: Double, b: Double, t: Double): Double = a + (b - a) * t
fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
fun uid(): String = UUID.randomUUID().toString().replace("-", "").take(8)

sealed interface GameEvent {
    data class CombatDamage(val targetType: String, val killed: Boolean) : GameEvent
    data class HeroLevelUp(val level: Int) : GameEvent
    data class PassiveAllocated(val nodeId: String) : GameEvent
    data class CompanionTamed(val type: String) : GameEvent
    data object WorldCollapse : GameEvent
    data class ProphecyFired(val prophecyId: String) : GameEvent
    data class PrestigeDone(val layer: String) : GameEvent
    data class AchievementUnlocked(val name: String) : GameEvent
    data object PlayerDied : GameEvent
}

class EventBus {
    private val listeners = mutableListOf<(GameEvent) -> Unit>()

    fun subscribe(listener: (GameEvent) -> Unit): () -> Unit {
        listeners.add(listener)
        return { listeners.remove(listener) }
    }

    fun emit(event: GameEvent) {
        val snapshot = listeners.toList()
        for (fn in snapshot) {
            try {
                fn(event)
            } catch (_: Throwable) {
            }
        }
    }
}

class WorldSimulationLayer(val fixedStep: Double = 1.0 / 60.0) {
    private var accumulator = 0.0
    private val systems = mutableListOf<Pair<String, (Double) -> Unit>>()
    var tickCount: Long = 0L
        private set
    var time: Double = 0.0
        private set
    var alpha: Double = 0.0
        private set

    fun register(name: String, tick: (Double) -> Unit) {
        systems.add(name to tick)
    }

    fun update(dt: Double) {
        accumulator += dt
        var steps = 0
        while (accumulator >= fixedStep && steps < 4) {
            accumulator -= fixedStep
            tickCount++
            time += fixedStep
            for ((_, tick) in systems) {
                tick(fixedStep)
            }
            steps++
        }
        alpha = accumulator / fixedStep
    }
}
