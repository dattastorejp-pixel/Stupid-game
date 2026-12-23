package com.example.model

data class WeaponArchetype(
    val id: String,
    val name: String,
    val dmg: Double,
    val rate: Double,
    val proj: Int,
    val pierce: Int,
    val chain: Int,
    val echo: Int,
    val heat: Double,
    val elem: String,
    val aoe: Double,
    val spread: Double,
    val colorHex: Long
)

val WEAPON_ARCHETYPES = listOf(
    WeaponArchetype("rifle", "Pulse Rifle", 12.0, 0.14, 1, 0, 0, 0, 1.4, "physical", 0.0, 0.04, 0xFF66CCFFL),
    WeaponArchetype("shotgun", "Scattergun", 6.0, 0.36, 5, 0, 0, 0, 3.2, "physical", 0.0, 0.32, 0xFFFFCC66L),
    WeaponArchetype("beam", "Laser Beam", 4.0, 0.05, 1, 1, 0, 0, 0.7, "fire", 0.0, 0.01, 0xFFFF6666L),
    WeaponArchetype("railgun", "Railgun", 40.0, 0.75, 1, 3, 0, 0, 5.5, "lightning", 0.0, 0.01, 0xFFFFFF66L),
    WeaponArchetype("plasma", "Plasma Caster", 16.0, 0.24, 1, 0, 0, 0, 2.6, "fire", 40.0, 0.03, 0xFFFF66FFL),
    WeaponArchetype("arc", "Arc Emitter", 9.0, 0.18, 1, 0, 2, 0, 2.0, "lightning", 0.0, 0.02, 0xFF66FFFFL),
    WeaponArchetype("launcher", "Grenade Launcher", 22.0, 0.55, 1, 0, 0, 0, 3.5, "fire", 70.0, 0.05, 0xFF66FF66L)
)

val ELEMENTS = listOf("physical", "fire", "ice", "lightning", "corruption", "true")
val POLARITIES = listOf("cyan", "magenta", "amber")
val STAT_NAMES = listOf("STR", "AGI", "VIT", "INT", "DEX", "LUK")

data class SectorDef(val id: String, val name: String, val desc: String, val colorHex: Long, val elemBias: String)

val SECTORS = listOf(
    SectorDef("industrial", "Industrial", "Rust and turbines.", 0xFF886644L, "physical"),
    SectorDef("alien", "Alien", "Bio-luminescent sprawl.", 0xFF44AA66L, "corruption"),
    SectorDef("orbital", "Orbital", "Zero-g ring stations.", 0xFF4466CCL, "lightning"),
    SectorDef("ruins", "Ruins", "Forgotten precursors.", 0xFFAA8844L, "true"),
    SectorDef("biotech", "Biotech", "Living architecture.", 0xFFCC44AAL, "ice"),
    SectorDef("city", "City", "Neon and noise.", 0xFFCC44CCL, "fire")
)

data class CompanionTemplate(
    val id: String,
    val name: String,
    val role: String,
    val dmg: Double = 0.0,
    val rate: Double = 1.0,
    val hp: Double = 0.0,
    val heal: Double = 0.0,
    val speed: Double = 1.0,
    val colorHex: Long,
    val costRaw: Double = 40.0,
    val costRefined: Double = 0.0,
    val costCrafted: Double = 0.0
)

val COMPANION_TEMPLATES = listOf(
    CompanionTemplate("gunner", "Gunner", "DPS", dmg = 4.0, rate = 0.4, colorHex = 0xFF66CCFFL, costRaw = 40.0),
    CompanionTemplate("bulwark", "Bulwark", "Tank", hp = 60.0, colorHex = 0xFFFFCC66L, costRaw = 50.0),
    CompanionTemplate("medic", "Medic", "Support", heal = 6.0, colorHex = 0xFF66FF66L, costRaw = 45.0),
    CompanionTemplate("scout", "Scout", "Utility", speed = 2.0, colorHex = 0xFFFFFF66L, costRaw = 35.0),
    CompanionTemplate("hybrid", "Hybrid", "Hybrid", dmg = 3.0, hp = 30.0, colorHex = 0xFFFF66FFL, costRaw = 65.0, costRefined = 10.0),
    CompanionTemplate("sniper", "Sniper", "DPS", dmg = 14.0, rate = 0.9, colorHex = 0xFF66FFFFL, costRaw = 75.0, costRefined = 12.0, costCrafted = 3.0),
    CompanionTemplate("orbital", "Orbital Platform", "Utility", dmg = 8.0, rate = 1.2, colorHex = 0xFFFF6666L, costRaw = 90.0, costRefined = 20.0, costCrafted = 8.0)
)

data class EnemyArchetype(
    val id: String,
    val name: String,
    val hp: Double,
    val speed: Double,
    val dmg: Double,
    val colorHex: Long,
    val w: Double,
    val h: Double,
    val xp: Double,
    val fireCd: Double,
    val elem: String
)

val ENEMY_ARCHETYPES = mapOf(
    "swarm" to EnemyArchetype("swarm", "Swarm", 18.0, 70.0, 4.0, 0xFFFF6666L, 22.0, 22.0, 6.0, 2.5, "physical"),
    "elite" to EnemyArchetype("elite", "Elite", 70.0, 55.0, 10.0, 0xFFFFCC66L, 34.0, 34.0, 18.0, 1.8, "physical"),
    "brute" to EnemyArchetype("brute", "Brute", 180.0, 35.0, 18.0, 0xFFCC6666L, 46.0, 46.0, 35.0, 2.2, "physical"),
    "caster" to EnemyArchetype("caster", "Caster", 50.0, 45.0, 14.0, 0xFF66CCFFL, 30.0, 30.0, 22.0, 1.6, "ice"),
    "turret" to EnemyArchetype("turret", "Turret", 120.0, 0.0, 12.0, 0xFFAAAAAAL, 38.0, 38.0, 25.0, 1.0, "physical"),
    "assassin" to EnemyArchetype("assassin", "Assassin", 45.0, 120.0, 22.0, 0xFFFF66FFL, 26.0, 26.0, 24.0, 2.0, "physical"),
    "commander" to EnemyArchetype("commander", "Commander", 260.0, 30.0, 20.0, 0xFFFFFF66L, 52.0, 52.0, 60.0, 1.4, "physical")
)

data class WeatherDef(val id: String, val name: String, val desc: String)

val WEATHERS = listOf(
    WeatherDef("none", "Clear", "No weather effect."),
    WeatherDef("acid", "Acid Rain", "Corrosion damage over time to all entities."),
    WeatherDef("emp", "EMP Fog", "Bandwidth halved, projectiles slower."),
    WeatherDef("blackout", "Blackout Surge", "Heat generation doubled.")
)

data class ElementalReactionDef(val name: String, val mult: Double, val aoe: Double, val colorHex: Long)

val ELEMENTAL_REACTIONS = mapOf(
    "fire+lightning" to ElementalReactionDef("Plasma", 1.8, 70.0, 0xFFFF66FFL),
    "fire+ice" to ElementalReactionDef("Thermal Shock", 1.6, 40.0, 0xFF66FFFFL),
    "ice+lightning" to ElementalReactionDef("Shatter", 2.0, 50.0, 0xFFFFFFFFL),
    "corruption+fire" to ElementalReactionDef("Ash Plague", 1.7, 60.0, 0xFF88FF66L),
    "corruption+ice" to ElementalReactionDef("Rotfreeze", 1.5, 40.0, 0xFF66FF88L),
    "corruption+lightning" to ElementalReactionDef("Void Arc", 2.1, 55.0, 0xFFAA66FFL)
)

data class GemDef(val id: String, val name: String, val elem: String, val dmgMult: Double, val rateMult: Double, val desc: String)

val GEM_LIBRARY = listOf(
    GemDef("fireball", "Fireball", "fire", 0.08, 0.0, "+8% damage, fire element."),
    GemDef("frostbolt", "Frostbolt", "ice", 0.06, 0.05, "+6% damage, +5% rate, ice."),
    GemDef("shock", "Shock", "lightning", 0.07, 0.03, "+7% damage, +3% rate, lightning."),
    GemDef("void", "Void", "corruption", 0.10, -0.05, "+10% damage, -5% rate, corruption."),
    GemDef("true", "True Strike", "true", 0.12, -0.10, "+12% damage, -10% rate, true."),
    GemDef("phys", "Physical Boon", "physical", 0.10, 0.0, "+10% physical damage.")
)

data class SupportDef(
    val id: String,
    val name: String,
    val effect: StatDelta,
    val desc: String,
    val addProj: Int = 0,
    val addPierce: Int = 0,
    val addChain: Int = 0,
    val addEcho: Int = 0
)

val SUPPORT_LIBRARY = listOf(
    SupportDef("multishot", "Multishot", StatDelta(dmgMult = -0.05), "-5% damage, +1 projectile.", addProj = 1),
    SupportDef("pierce", "Pierce", StatDelta(dmgMult = -0.02), "+1 pierce.", addPierce = 1),
    SupportDef("chain", "Chain", StatDelta(dmgMult = -0.04), "+1 chain.", addChain = 1),
    SupportDef("echo", "Echo", StatDelta(dmgMult = 0.10, rateMult = -0.10), "+10% damage, -10% rate, +1 echo.", addEcho = 1)
)

data class SocketItemDef(
    val id: String,
    val name: String,
    val polarity: String,
    val effect: StatDelta,
    val corrupt: Boolean = false
)

val SOCKET_ITEMS = listOf(
    SocketItemDef("chip_dmg", "DMG Chip", "cyan", StatDelta(dmgMult = 0.05)),
    SocketItemDef("chip_rate", "Rate Chip", "magenta", StatDelta(rateMult = 0.05)),
    SocketItemDef("chip_hp", "Vital Chip", "amber", StatDelta(hpMult = 0.05)),
    SocketItemDef("chip_crit", "Crit Chip", "cyan", StatDelta(crit = 0.02)),
    SocketItemDef("heatsink", "Heatsink", "amber", StatDelta(heatMult = -0.10)),
    SocketItemDef("corrupt_node", "Corrupt Node", "magenta", StatDelta(dmgMult = 0.12, hpMult = -0.08), corrupt = true),
    SocketItemDef("shield_node", "Shield Node", "cyan", StatDelta(armor = 8.0)),
    SocketItemDef("focus_node", "Focus Node", "amber", StatDelta(allElemMult = 0.05))
)

data class BuildingDef(val id: String, val name: String, val desc: String, val baseRate: Double, val costRaw: Double, val costRefined: Double)

val BUILDINGS = listOf(
    BuildingDef("workshop", "Workshop", "Produces raw resources.", 0.5, 10.0, 0.0),
    BuildingDef("refinery", "Refinery", "Converts raw -> refined.", 0.3, 50.0, 0.0),
    BuildingDef("foundry", "Foundry", "Converts refined -> crafted.", 0.2, 0.0, 20.0)
)

data class ResearchDef(val id: String, val name: String, val desc: String, val cost: Int, val maxLevel: Int, val effect: StatDelta)

val RESEARCH_TREE = listOf(
    ResearchDef("res_dmg", "Damage Calibration", "+5% damage per level", 1, 10, StatDelta(dmgMult = 0.05)),
    ResearchDef("res_rate", "Rate Overclock", "+5% fire rate per level", 1, 10, StatDelta(rateMult = 0.05)),
    ResearchDef("res_hp", "Vital Reinforcement", "+8% max HP per level", 1, 10, StatDelta(hpMult = 0.08)),
    ResearchDef("res_luck", "Probability Loom", "+10% LUK per level", 1, 10, StatDelta(luckMult = 0.10)),
    ResearchDef("res_xp", "XP Amplifier", "+15% XP per level", 2, 5, StatDelta(xpMult = 0.15))
)

data class AchievementDef(val id: String, val name: String, val desc: String, val star: Int, val rewardRp: Int, val rewardEssence: Int, val check: (GameState) -> Boolean)

val ACHIEVEMENTS = listOf(
    AchievementDef("ach_first_run", "First Steps", "Complete a run.", 1, 1, 0) { it.meta.totalRuns >= 1 },
    AchievementDef("ach_kills_100", "Centurion", "Defeat 100 enemies.", 1, 2, 0) { it.totalKills >= 100 },
    AchievementDef("ach_level_10", "Seasoned", "Reach level 10.", 2, 3, 0) { it.hero.level >= 10 },
    AchievementDef("ach_prestige_1", "Cycle Breaker", "Rebirth once.", 2, 0, 2) { it.progression.prestige.rebirths >= 1 },
    AchievementDef("ach_essence_10", "Essence Hoarder", "Hold 10 essence.", 1, 2, 0) { it.progression.prestige.essence >= 10 },
    AchievementDef("ach_tier_3", "Deep Diver", "Reach World Tier III.", 3, 0, 5) { it.world.tier >= 3 },
    AchievementDef("ach_nemesis", "Nemesis Slayer", "Defeat a Nemesis.", 3, 0, 5) { it.chronicle.any { c -> c.text.contains("Nemesis defeated") } },
    AchievementDef("ach_master", "Singularity", "Exalt once.", 3, 0, 10) { it.progression.prestige.exaltations >= 1 }
)

data class CodexDef(val id: String, val name: String, val desc: String)

val CODEX = listOf(
    CodexDef("codex_swarm", "Swarm", "Fast, fragile, numerous."),
    CodexDef("codex_elite", "Elite", "Tougher, hits harder."),
    CodexDef("codex_brute", "Brute", "Slow but devastating."),
    CodexDef("codex_caster", "Caster", "Ranged elemental damage."),
    CodexDef("codex_turret", "Turret", "Stationary, rapid fire."),
    CodexDef("codex_assassin", "Assassin", "Fast and lethal."),
    CodexDef("codex_commander", "Commander", "Boss-like presence.")
)

data class VariantDef(val id: String, val name: String, val desc: String)

val VARIANTS = listOf(
    VariantDef("normal", "Normal", "Standard simulation."),
    VariantDef("hardcore", "Hardcore", "One death = run reset."),
    VariantDef("ironman", "Ironman", "No save scumming."),
    VariantDef("chaos", "Chaos", "Chaos modifiers always active."),
    VariantDef("dream", "Dream", "Strange physics."),
    VariantDef("ascended", "Ascended", "Everything is harder.")
)

data class ChaosMod(val id: String, val value: Double)
data class ChaosLevelDef(val level: Int, val name: String, val desc: String, val mods: List<ChaosMod>)

val CHAOS_LEVELS = listOf(
    ChaosLevelDef(0, "Calm", "No chaos.", emptyList()),
    ChaosLevelDef(1, "Unrest", "Enemies +10% HP.", listOf(ChaosMod("enemy_hp", 0.1))),
    ChaosLevelDef(2, "Turbulence", "Enemies +25% HP, +10% dmg.", listOf(ChaosMod("enemy_hp", 0.25), ChaosMod("enemy_dmg", 0.1))),
    ChaosLevelDef(3, "Frenzy", "Enemies +50% HP, faster spawns.", listOf(ChaosMod("enemy_hp", 0.5), ChaosMod("spawn_rate", 0.3))),
    ChaosLevelDef(4, "Apocalypse", "Enemies +100% HP, +50% dmg, double elites.", listOf(ChaosMod("enemy_hp", 1.0), ChaosMod("enemy_dmg", 0.5), ChaosMod("elite_rate", 1.0)))
)

data class AnomalyDef(val id: String, val name: String, val desc: String, val apply: (GameState) -> Unit)

val ANOMALIES = listOf(
    AnomalyDef("anom_rain", "Acid Rain", "Weather becomes acid rain.") { s ->
        s.run?.let { it.weather = "acid"; it.weatherTimer = 28.0; it.weatherFxFlash = 0.7 }
    },
    AnomalyDef("anom_emp", "EMP Fog", "Weather becomes EMP fog.") { s ->
        s.run?.let { it.weather = "emp"; it.weatherTimer = 28.0; it.weatherFxFlash = 0.8 }
    },
    AnomalyDef("anom_blackout", "Blackout Surge", "Weather becomes blackout surge.") { s ->
        s.run?.let { it.weather = "blackout"; it.weatherTimer = 28.0; it.weatherFxFlash = 0.8 }
    },
    AnomalyDef("anom_gates", "Gate Surge", "More gates spawn (+50%, max +150%).") { s ->
        s.run?.let { it.gateBonus = kotlin.math.min(1.5, it.gateBonus + 0.5) }
    },
    AnomalyDef("anom_elites", "Elite Swarm", "Elites spawn more often (+35%).") { s ->
        s.run?.let { it.eliteBonus = kotlin.math.min(1.4, it.eliteBonus + 0.35) }
    },
    AnomalyDef("anom_treasure", "Treasure Nodes", "Gate score ×1.5 (max ×4.0).") { s ->
        s.run?.let { it.gateMult = kotlin.math.min(4.0, it.gateMult * 1.5) }
    }
)

data class ProphecyDef(val id: String, val name: String, val desc: String, val trigger: (RunState) -> Unit)

val PROPHECIES = listOf(
    ProphecyDef("prop_boss", "Omen of the Warden", "A boss approaches soon.") { r -> r.bossCd = kotlin.math.min(r.bossCd, 15.0) },
    ProphecyDef("prop_swarm", "Omen of the Swarm", "A great swarm approaches.") { r -> r.swarmBonus = 1.0 },
    ProphecyDef("prop_chaos", "Omen of Chaos", "Chaos surges.") { r -> r.multiplier *= 1.25 },
    ProphecyDef("prop_ruin", "Omen of Ruin", "Ecology degrades faster.") { r -> r.ecologyDrain = 2.0 }
)

data class WorldStageDef(
    val id: String,
    val name: String,
    val desc: String,
    val startMultBonus: Double = 0.0,
    val spawnRateBoost: Double = 0.0,
    val enemyHpMult: Double = 1.0,
    val enemyDmgMult: Double = 1.0,
    val xpMult: Double = 1.0,
    val gateMultBonus: Double = 0.0,
    val gateBonus: Double = 0.0,
    val rawMult: Double = 1.0,
    val ecologyDrainMult: Double = 1.0
)

val WORLD_STAGE_DEFS = listOf(
    WorldStageDef("peace", "Peace", "Stable front: standard spawns & 0.7× ecology drain.", ecologyDrainMult = 0.7),
    WorldStageDef("war", "War", "+25% score multiplier, +20% enemy spawn rate.", startMultBonus = 0.25, spawnRateBoost = 0.20),
    WorldStageDef("plague", "Plague", "Enemies -15% HP, +15% XP, 1.5× ecology drain.", enemyHpMult = 0.85, xpMult = 1.15, ecologyDrainMult = 1.5),
    WorldStageDef("prosperity", "Prosperity", "+25% gate bonus & +25% RAW resource gains.", gateMultBonus = 0.25, rawMult = 1.25),
    WorldStageDef("ruin", "Ruin", "Enemies +20% dmg, +40% XP, 1.5× ecology drain.", enemyDmgMult = 1.20, xpMult = 1.40, ecologyDrainMult = 1.5),
    WorldStageDef("festival", "Festival", "+25% score multiplier & +35% Gate frequency.", startMultBonus = 0.25, gateBonus = 0.35)
)

val WORLD_STATES = WORLD_STAGE_DEFS.map { it.id }

fun worldStageDef(id: String): WorldStageDef =
    WORLD_STAGE_DEFS.find { it.id == id } ?: WORLD_STAGE_DEFS.first()

data class PatronDef(val id: String, val name: String, val desc: String, val elem: String)

val CHAOS_PATRONS = listOf(
    PatronDef("patron_flame", "Flame Patron", "+30% fire damage.", "fire"),
    PatronDef("patron_frost", "Frost Patron", "+30% ice damage.", "ice"),
    PatronDef("patron_storm", "Storm Patron", "+30% lightning damage.", "lightning"),
    PatronDef("patron_void", "Void Patron", "+30% corruption damage.", "corruption")
)

data class ModifierDef(
    val id: String,
    val name: String,
    val desc: String,
    val apply: (ComputedStats, RunState) -> Unit
)

val MODIFIER_ENGINE = listOf(
    ModifierDef("mod_dmg", "Damage Amp", "+20% damage") { stats, _ -> stats.dmgMult += 0.2 },
    ModifierDef("mod_rate", "Rate Amp", "+20% fire rate") { stats, _ -> stats.rateMult += 0.2 },
    ModifierDef("mod_hp", "Vital Amp", "+20% max HP") { stats, _ -> stats.maxHp *= 1.2 },
    ModifierDef("mod_slow", "Slow Field", "-20% enemy speed") { _, run -> run.enemySlow = 0.2 },
    ModifierDef("mod_heat", "Heat Sink", "-30% heat generation") { stats, _ -> stats.heatMult -= 0.3 },
    ModifierDef("mod_luck", "Luck Surge", "+50% luck") { stats, _ -> stats.luckMult += 0.5 }
)

data class DrawerTabDef(val id: String, val label: String, val unlockKey: String)

val DRAWER_TABS = listOf(
    DrawerTabDef("bridge", "Bridge", "bridge"),
    DrawerTabDef("hero", "Hero/Tree", "hero"),
    DrawerTabDef("neural", "Neural 5×5", "neural"),
    DrawerTabDef("squad", "Squad/Drones", "squad"),
    DrawerTabDef("world", "World/Nemesis", "world"),
    DrawerTabDef("habitat", "Habitat/Idle", "habitat"),
    DrawerTabDef("prestige", "Prestige/Variants", "prestige"),
    DrawerTabDef("codex", "Codex/Chronicle", "codex")
)
