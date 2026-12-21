package com.example.systems

import com.example.engine.Enemy
import com.example.engine.EventBus
import com.example.engine.FxPools
import com.example.engine.GameEvent
import com.example.model.GameState
import com.example.model.RunState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreSystemsTest {
    @Test
    fun everyPassiveTreeNodeIsReachableFromOrigin() {
        val reachable = mutableSetOf("start")
        var changed = true

        while (changed) {
            changed = false
            for ((a, b) in PASSIVE_TREE.edges) {
                if (a in reachable && reachable.add(b)) changed = true
                if (b in reachable && reachable.add(a)) changed = true
            }
        }

        assertEquals(PASSIVE_TREE.nodes.map { it.id }.toSet(), reachable)
    }

    @Test
    fun socketAdjacencyBonusCountsEachPairOnce() {
        val state = GameState()
        state.hero.sockets[0].polarity = "cyan"
        state.hero.sockets[1].polarity = "cyan"

        assertEquals(0.01, NeuralSystem.socketPolarityBonus(state), 0.000000001)
    }

    @Test
    fun higherPrestigeLayersRequireNewLowerTierProgress() {
        val state = GameState()
        val prestige = state.progression.prestige

        prestige.collapses = 2
        assertTrue(PrestigeSystem.canPrestige(state, "override"))
        prestige.overrides = 1
        assertTrue(!PrestigeSystem.canPrestige(state, "override"))
        prestige.collapses = 4
        assertTrue(PrestigeSystem.canPrestige(state, "override"))

        prestige.ascensions = 1
        assertTrue(!PrestigeSystem.canPrestige(state, "ascend"))
        prestige.overrides = 2
        assertTrue(PrestigeSystem.canPrestige(state, "ascend"))

        prestige.exaltations = 1
        assertTrue(!PrestigeSystem.canPrestige(state, "exalt"))
        prestige.ascensions = 2
        assertTrue(PrestigeSystem.canPrestige(state, "exalt"))
    }

    @Test
    fun enemyKillEmitsExactlyOneKillEvent() {
        val state = GameState(run = RunState())
        val enemy = Enemy().apply {
            active = true
            dead = false
            hp = 0.0
            xp = 1.0
            type = "swarm"
        }
        val bus = EventBus()
        val events = mutableListOf<GameEvent>()
        bus.subscribe { events.add(it) }

        CombatSystem.killEnemy(state, enemy, FxPools(), bus)

        val killEvents = events
            .filterIsInstance<GameEvent.CombatDamage>()
            .filter { it.killed }
        assertEquals(1, killEvents.size)
        assertTrue(enemy.dead)
    }
}
