package com.example.systems

import com.example.engine.AudioEngine
import com.example.engine.EventBus
import com.example.engine.GameEvent
import com.example.engine.clamp
import com.example.model.ACHIEVEMENTS
import com.example.model.AchievementEarned
import com.example.model.GameState
import com.example.model.PrestigeDiff
import com.example.model.RESEARCH_TREE

object ProgressionSystem {
    fun research(state: GameState, id: String): Boolean {
        val t = RESEARCH_TREE.find { it.id == id } ?: return false
        val cur = state.progression.research[id] ?: 0
        if (cur >= t.maxLevel || state.progression.researchPoints < t.cost) return false
        state.progression.researchPoints -= t.cost
        state.progression.research[id] = cur + 1
        return true
    }

    fun checkAchievements(state: GameState, bus: EventBus) {
        for (a in ACHIEVEMENTS) {
            val cur = state.progression.achievements[a.id]
            if (cur != null && cur.tier >= a.star) continue
            if (a.check(state)) {
                state.progression.achievements[a.id] = AchievementEarned(a.star, a.name, a.desc)
                state.progression.researchPoints += a.rewardRp
                state.progression.prestige.essence += a.rewardEssence
                MetaSystem.addChronicle(state, "Achievement unlocked: ${a.name} (${a.star}★)")
                bus.emit(GameEvent.AchievementUnlocked(a.name))
                AudioEngine.fanfare()
            }
        }
    }

    fun canPrestige(state: GameState, layer: String): Boolean {
        val p = state.progression.prestige
        return when (layer) {
            "rebirth" -> state.hero.level >= 10 && state.meta.totalRuns >= 1
            "collapse" -> p.rebirths >= 1 && state.world.ecology.collapsed
            "override" -> p.collapses >= 2
            "ascend" -> p.overrides >= 1
            "exalt" -> p.ascensions >= 1
            else -> false
        }
    }

    fun prestige(state: GameState, layer: String, bus: EventBus): PrestigeDiff? {
        if (!canPrestige(state, layer)) return null
        val p = state.progression.prestige
        val lost = mutableListOf<String>()
        val kept = mutableListOf<String>()
        val gained = mutableListOf<String>()

        when (layer) {
            "rebirth" -> {
                p.rebirths++
                val eGain = (state.hero.level / 2) + 5
                p.essence += eGain
                p.lineage++
                lost.add("Hero level, XP, passives")
                kept.add("Meta, idle resources, research, codex")
                gained.add("+$eGain essence, +1 lineage")
            }
            "collapse" -> {
                p.collapses++
                p.essence += 10
                p.lineage += 2
                state.world.tier = clamp(state.world.tier + 1, 1, 3)
                lost.add("World tier progress resets partially")
                kept.add("Rebirth state, hero level")
                gained.add("+10 essence, +2 lineage, world tier up")
            }
            "override" -> {
                p.overrides++
                p.essence += 25
                p.paragon += 5
                lost.add("Most run progress")
                kept.add("Essence, lineage, paragon")
                gained.add("+25 essence, +5 paragon")
            }
            "ascend" -> {
                p.ascensions++
                p.essence += 100
                p.paragon += 20
                lost.add("All run progress")
                kept.add("Lineage, paragon")
                gained.add("+100 essence, +20 paragon")
            }
            "exalt" -> {
                p.exaltations++
                p.essence += 500
                p.paragon += 50
                lost.add("Everything except meta")
                kept.add("Meta timeline")
                gained.add("+500 essence, +50 paragon")
            }
        }
        resetHeroProgress(state)
        state.hero.passivePoints += p.lineage + (p.paragon / 2)
        MetaSystem.addChronicle(state, "Prestige: $layer executed.")
        AudioEngine.bassDrop()
        bus.emit(GameEvent.PrestigeDone(layer))
        return PrestigeDiff(layer, lost, kept, gained)
    }

    fun resetHeroProgress(state: GameState) {
        val h = state.hero
        h.level = 1
        h.xp = 0.0
        h.xpNext = 100.0
        h.jobLevel = 1
        h.jobXp = 0.0
        h.jobXpNext = 100.0
        h.passives.clear()
        h.passivePoints = 0
        h.jobPoints = 0
        h.mutations.clear()
        h.corruption = 0
        h.heat = 0.0
    }
}
