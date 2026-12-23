package com.example.systems

import com.example.engine.AudioEngine
import com.example.engine.EventBus
import com.example.engine.GameEvent
import com.example.engine.clamp
import com.example.model.GameState
import com.example.model.PrestigeDiff

object PrestigeSystem {
    fun canPrestige(state: GameState, layer: String): Boolean {
        val p = state.progression.prestige
        return when (layer) {
            "rebirth" -> state.hero.level >= 10 && state.meta.totalRuns >= 1
            "collapse" -> p.rebirths >= 1 && state.world.ecology.collapsed
            "override" -> p.collapses >= (p.overrides + 1) * 2
            "ascend" -> p.overrides >= p.ascensions + 1
            "exalt" -> p.ascensions >= p.exaltations + 1
            else -> false
        }
    }

    fun prestige(state: GameState, layer: String, bus: EventBus): PrestigeDiff? {
        if (!canPrestige(state, layer)) return null
        val prevPrestiges = MetaSystem.totalPrestiges(state)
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
                state.world.ecology.collapsed = false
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
        val newPrestiges = MetaSystem.totalPrestiges(state)
        if (prevPrestiges < MetaSystem.CHAOS_UNLOCK_PRESTIGES && newPrestiges >= MetaSystem.CHAOS_UNLOCK_PRESTIGES) {
            gained.add("Unlocked: Chaos System (Bridge tab)")
        }
        if (prevPrestiges < MetaSystem.WEATHER_UNLOCK_PRESTIGES && newPrestiges >= MetaSystem.WEATHER_UNLOCK_PRESTIGES) {
            gained.add("Unlocked: Weather Control (Bridge tab)")
        }
        if (prevPrestiges < MetaSystem.PATRON_UNLOCK_PRESTIGES && newPrestiges >= MetaSystem.PATRON_UNLOCK_PRESTIGES) {
            gained.add("Unlocked: Chaos Patrons (Bridge tab)")
        }
        if (layer != "collapse") {
            resetHeroProgress(state)
        }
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
