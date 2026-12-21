package com.example.systems

import com.example.engine.Enemy
import com.example.engine.EventBus
import com.example.engine.FxPools
import com.example.engine.GameEvent
import com.example.model.GameState
import com.example.model.GemInstance
import com.example.model.HeroState
import com.example.model.SocketCell
import com.example.model.StatDelta
import com.example.model.StatEffectItem
import com.example.model.WeaponInstance
import com.example.model.RunState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
    fun passiveNodesRequirePointsAndAnAllocatedNeighbor() {
        val state = GameState()
        val bus = EventBus()

        assertFalse(BuildSystem.canAllocatePassive(state, "c1"))
        state.hero.passivePoints = 1
        assertTrue(BuildSystem.canAllocatePassive(state, "c0"))
        assertTrue(BuildSystem.allocatePassive(state, "c0", bus))
        assertEquals(0, state.hero.passivePoints)
        assertFalse(BuildSystem.allocatePassive(state, "c0", bus))
        assertTrue("c0" in state.hero.passives)
    }

    @Test
    fun passiveTreeUsesCombatModifiersInsteadOfPrimaryAttributes() {
        val state = GameState()
        val combatKeys = listOf("ATK", "DEF", "ATKSPD", "MULTISHOT", "PIERCE", "FIRE", "ICE", "LIGHTNING", "CHAIN", "BOUNCE")
        val selected = combatKeys.map { key ->
            PASSIVE_TREE.nodes.firstOrNull { key in it.stats }
                ?: throw AssertionError("Missing passive node for $key")
        }
        assertTrue(PASSIVE_TREE.nodes.none { node ->
            node.stats.keys.any { it in setOf("STR", "AGI", "DEX", "INT", "VIT", "LUK") }
        })
        selected.forEach { state.hero.passives.add(it.id) }
        val stats = BuildSystem.computeStats(state)
        assertTrue(stats.dmgMult > 1.0)
        assertTrue(stats.armor > 0.0)
        assertTrue(stats.rateMult > 1.0)
        assertTrue(stats.multishot > 0)
        assertTrue(stats.pierce > 0)
        assertTrue((stats.elemMult["fire"] ?: 1.0) > 1.0)
        assertTrue((stats.elemMult["ice"] ?: 1.0) > 1.0)
        assertTrue((stats.elemMult["lightning"] ?: 1.0) > 1.0)
        assertTrue(stats.chain > 0)
        assertTrue(stats.bounce > 0)
    }

    @Test
    fun attributePointsChangeTheActualCombatStats() {
        val state = GameState()
        state.hero.attributePoints = 1

        assertTrue(BuildSystem.allocateAttribute(state, "STR"))
        assertEquals(6, state.hero.stats["STR"] ?: 0)
        assertEquals(0, state.hero.attributePoints)
        assertEquals(1.01, BuildSystem.computeStats(state).dmgMult, 0.000000001)
        assertFalse(BuildSystem.allocateAttribute(state, "STR"))
    }

    @Test
    fun passiveTreeRefundReturnsPointsAndCostsOneEssence() {
        val state = GameState()
        state.hero.passives.addAll(listOf("c0", "c1"))
        state.progression.prestige.essence = 1

        assertTrue(BuildSystem.refundPassiveTree(state))
        assertTrue(state.hero.passives.isEmpty())
        assertEquals(2, state.hero.passivePoints)
        assertEquals(0, state.progression.prestige.essence)
        assertFalse(BuildSystem.refundPassiveTree(state))
    }

    @Test
    fun salvageActionsReturnTheirDocumentedRawCosts() {
        val state = GameState()
        state.hero.weapons.add(WeaponInstance("test-rifle", "rifle", "Pulse Rifle"))
        state.hero.weapons[0].mods.add("multishot")
        state.hero.gems.add(
            GemInstance(
                uid = "test-gem",
                id = "fireball",
                name = "Fireball",
                elem = "fire",
                dmgMult = 0.08,
                rateMult = 0.0
            )
        )
        state.hero.gems[0].supports.add(
            com.example.model.SupportGemInstance(
                uid = "test-support",
                id = "pierce",
                name = "Pierce"
            )
        )

        assertTrue(BuildSystem.removeWeaponMod(state, 0, "multishot"))
        assertTrue(BuildSystem.removeSupport(state, "test-gem", "test-support"))
        assertTrue(BuildSystem.removeGem(state, "test-gem"))
        assertEquals(32.0, state.idle.resources.raw, 0.000000001)
    }

    @Test
    fun legacyHeroLevelsReceiveRetroactiveAttributePoints() {
        val legacyHero = HeroState(level = 10)
        assertEquals(18, legacyHero.attributePoints)
    }

    @Test
    fun eachHeroLevelGrantsOnePassiveAndTwoAttributePoints() {
        val state = GameState()
        BuildSystem.gainXP(state, 100.0, EventBus())

        assertEquals(2, state.hero.level)
        assertEquals(1, state.hero.passivePoints)
        assertEquals(2, state.hero.attributePoints)
    }

    @Test
    fun hpBonusesAreAppliedAfterAllHeroModifiers() {
        val state = GameState()
        state.hero.relics.add(
            StatEffectItem(
                uid = "test-vitality",
                id = "test-vitality",
                name = "Vitality Test",
                effect = StatDelta(hpMult = 0.5)
            )
        )

        assertEquals(262.5, BuildSystem.computeStats(state).maxHp, 0.000000001)
    }

    @Test
    fun jobPointsUpgradeWeaponsWithIncreasingCosts() {
        val state = GameState()
        state.hero.weapons.add(WeaponInstance("test-rifle", "rifle", "Pulse Rifle"))
        state.hero.jobPoints = 1

        assertTrue(BuildSystem.upgradeWeapon(state, 0))
        assertEquals(2, state.hero.weapons[0].level)
        assertEquals(0, state.hero.jobPoints)
        assertFalse(BuildSystem.upgradeWeapon(state, 0))
    }

    @Test
    fun weaponModsAreCraftedOnceAndUseWeaponSlots() {
        val state = GameState()
        state.hero.weapons.add(WeaponInstance("test-rifle", "rifle", "Pulse Rifle"))
        state.idle.resources.raw = 40.0

        assertTrue(BuildSystem.addWeaponMod(state, 0, "multishot"))
        assertFalse(BuildSystem.addWeaponMod(state, 0, "multishot"))
        assertEquals(listOf("multishot"), state.hero.weapons[0].mods)
        assertEquals(20.0, state.idle.resources.raw, 0.000000001)
    }

    @Test
    fun gemCraftingConsumesRawResourcesAndRespectsSixGemLimit() {
        val state = GameState()
        state.idle.resources.raw = 180.0

        val gemIds = listOf("fireball", "frostbolt", "shock", "void", "true", "phys")
        for (gemId in gemIds) assertNotNull(BuildSystem.addGem(state, gemId))
        assertNull(BuildSystem.addGem(state, "fireball"))
        assertEquals(6, state.hero.gems.size)
        assertEquals(0.0, state.idle.resources.raw, 0.000000001)
    }

    @Test
    fun supportLinksConsumeResourcesAndCannotBeDuplicated() {
        val state = GameState()
        state.hero.gems.add(
            GemInstance(
                uid = "test-gem",
                id = "fireball",
                name = "Fireball",
                elem = "fire",
                dmgMult = 0.08,
                rateMult = 0.0
            )
        )
        state.idle.resources.raw = 30.0

        assertTrue(BuildSystem.addSupport(state, "test-gem", "multishot"))
        assertFalse(BuildSystem.addSupport(state, "test-gem", "multishot"))
        assertEquals(15.0, state.idle.resources.raw, 0.000000001)
        assertTrue(BuildSystem.addSupport(state, "test-gem", "pierce"))
        assertEquals(0.0, state.idle.resources.raw, 0.000000001)
    }

    @Test
    fun agilityImprovesHeroMovementAndEvasion() {
        val state = GameState()
        state.hero.attributePoints = 1

        assertTrue(BuildSystem.allocateAttribute(state, "AGI"))
        val stats = BuildSystem.computeStats(state)
        assertEquals(1.005, stats.moveMult, 0.000000001)
        assertEquals(7.2, stats.evasion, 0.000000001)
    }

    @Test
    fun socketAdjacencyBonusCountsEachPairOnce() {
        val state = GameState()
        state.hero.sockets.addAll(List(25) { SocketCell(i = it) })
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

    @Test
    fun linkedSupportGemsCanBeUpgradedUpToMaxLevel() {
        val state = GameState()
        state.idle.resources.raw = 200.0
        val gem = BuildSystem.addGem(state, "fireball")!!
        assertTrue(BuildSystem.addSupport(state, gem.uid, "multishot"))
        val sup = gem.supports.first()

        assertEquals(1, sup.level)
        assertEquals(1, sup.addProj)
        assertEquals(-0.05, sup.effect.dmgMult, 0.000000001)

        repeat(4) {
            assertTrue(BuildSystem.upgradeSupport(state, gem.uid, sup.uid))
        }
        assertFalse(BuildSystem.upgradeSupport(state, gem.uid, sup.uid))
        assertEquals(BuildSystem.MAX_SUPPORT_LEVEL, sup.level)
        assertEquals(5, sup.addProj)
        assertEquals(-0.01, sup.effect.dmgMult, 0.000000001)
        assertEquals(5.0, state.idle.resources.raw, 0.000000001)

        assertTrue(BuildSystem.removeSupport(state, gem.uid, sup.uid))
        assertEquals(117.0, state.idle.resources.raw, 0.000000001)
    }
}
