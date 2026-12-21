package com.example.systems

import com.example.engine.AudioEngine
import com.example.engine.EventBus
import com.example.engine.GameEvent
import com.example.model.ACHIEVEMENTS
import com.example.model.AchievementEarned
import com.example.model.GameState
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
}
