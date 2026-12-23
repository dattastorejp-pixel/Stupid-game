package com.example.model

import com.example.engine.Enemy
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

const val SAVE_VERSION = 1
const val STORAGE_PREFIX = "adgame.singularity.v1"

@Serializable
data class GameState(
    val version: Int = SAVE_VERSION,
    val meta: MetaState = MetaState(),
    val hero: HeroState = HeroState(),
    val companions: CompanionsState = CompanionsState(),
    val world: WorldState = WorldState(),
    val idle: IdleState = IdleState(),
    val progression: ProgressionState = ProgressionState(),
    val chronicle: MutableList<ChronicleEntry> = mutableListOf(),
    var totalKills: Int = 0,
    var selectedSocketItem: String? = null,
    var socketCycle: Int = 0,
    @Transient var run: RunState? = null
)

@Serializable
data class MetaState(
    var godmode: Boolean = false,
    var autoAim: Boolean = true,
    var variant: String = "normal",
    var timeline: Int = 0,
    var totalRuns: Int = 0,
    var playtime: Double = 0.0,
    var seed: Int = 123456,
    var chaosLevel: Int = 0,
    var selectedWeather: String = "none",
    val unlocked: MutableMap<String, Boolean> = mutableMapOf(
        "bridge" to true,
        "hero" to true,
        "neural" to false,
        "squad" to false,
        "world" to false,
        "habitat" to true,
        "prestige" to false,
        "codex" to true
    ),
    val lastSnapshots: MutableList<RunSnapshotSummary> = mutableListOf()
)

@Serializable
data class RunSnapshotSummary(
    val level: Int = 1,
    val kills: Int = 0,
    val score: Int = 0
)

@Serializable
data class HeroState(
    val stats: MutableMap<String, Int> = mutableMapOf(
        "STR" to 5, "AGI" to 5, "VIT" to 5, "INT" to 5, "DEX" to 5, "LUK" to 5
    ),
    var level: Int = 1,
    var xp: Double = 0.0,
    var xpNext: Double = 100.0,
    var jobLevel: Int = 1,
    var jobXp: Double = 0.0,
    var jobXpNext: Double = 100.0,
    var hp: Double = 100.0,
    var maxHp: Double = 100.0,
    var heat: Double = 0.0,
    var heatState: String = "Safe",
    var bandwidth: Double = 10.0,
    var bandwidthUsed: Double = 0.0,
    var packetLoss: Double = 0.0,
    var latency: Double = 0.0,
    var orderAlignment: Int = 0,
    var glitchAlignment: Int = 0,
    var corruption: Int = 0,
    val mutations: MutableList<StatEffectItem> = mutableListOf(),
    val relics: MutableList<StatEffectItem> = mutableListOf(),
    val passives: MutableList<String> = mutableListOf(),
    var passivePoints: Int = 0,
    var attributePoints: Int = (level - 1).coerceAtLeast(0) * 2,
    var jobPoints: Int = 0,
    val weapons: MutableList<WeaponInstance> = mutableListOf(),
    var activeWeapon: Int = 0,
    val gems: MutableList<GemInstance> = mutableListOf(),
    val sockets: MutableList<SocketCell> = mutableListOf(),
    val implants: MutableList<ImplantInstance> = mutableListOf(),
    var momentum: Double = 0.0,
    var flow: Double = 0.0,
    var patronElem: String? = null
)

@Serializable
data class WeaponInstance(
    val uid: String,
    val arch: String,
    val name: String,
    var level: Int = 1,
    val mods: MutableList<String> = mutableListOf(),
    val elem: String = "physical",
    var unlocked: Boolean = true
)

@Serializable
data class GemInstance(
    val uid: String,
    val id: String,
    val name: String,
    var level: Int = 1,
    var awakened: Boolean = false,
    val elem: String,
    var dmgMult: Double,
    var rateMult: Double,
    val supports: MutableList<SupportGemInstance> = mutableListOf()
)

@Serializable
data class SupportGemInstance(
    val uid: String,
    val id: String,
    val name: String,
    var level: Int = 1,
    var effect: StatDelta = StatDelta(),
    var addProj: Int = 0,
    var addPierce: Int = 0,
    var addChain: Int = 0,
    var addEcho: Int = 0
)

@Serializable
data class StatDelta(
    val dmgMult: Double = 0.0,
    val hpMult: Double = 0.0,
    val rateMult: Double = 0.0,
    val heatMult: Double = 0.0,
    val moveMult: Double = 0.0,
    val xpMult: Double = 0.0,
    val luckMult: Double = 0.0,
    val crit: Double = 0.0,
    val armor: Double = 0.0,
    val evasion: Double = 0.0,
    val ward: Double = 0.0,
    val dodge: Double = 0.0,
    val allElemMult: Double = 0.0,
    val elemMult: Map<String, Double> = emptyMap()
)

@Serializable
data class SocketCell(
    val i: Int,
    var polarity: String? = null,
    var item: SocketChipInstance? = null
)

@Serializable
data class SocketChipInstance(
    val uid: String,
    val id: String,
    val name: String,
    val polarity: String,
    val effect: StatDelta,
    val corrupt: Boolean = false
)

@Serializable
data class StatEffectItem(
    val uid: String,
    val id: String,
    val name: String,
    val effect: StatDelta
)

@Serializable
data class ImplantInstance(
    val uid: String,
    val name: String,
    val effect: StatDelta,
    var wear: Double = 0.0
)

@Serializable
data class CompanionsState(
    val roster: MutableList<CompanionInstance> = mutableListOf(),
    val active: MutableList<String> = mutableListOf(),
    var formation: String = "vwedge",
    var syncRate: Double = 0.0,
    var rebootCd: Double = 0.0,
    val cards: MutableList<EnemyCard> = mutableListOf(),
    val ghostEchoes: MutableList<GhostEcho> = mutableListOf(),
    val tamed: MutableList<TamedEnemy> = mutableListOf(),
    val passives: MutableList<String> = mutableListOf()
)

@Serializable
data class CompanionInstance(
    val uid: String,
    val id: String,
    var name: String,
    val role: String,
    var level: Int = 1,
    var xp: Double = 0.0,
    var xpNext: Double = 50.0,
    var bond: Double = 0.0,
    var ai: String = "Aggressive",
    var evolved: Boolean = false,
    var alive: Boolean = true,
    var hp: Double = 100.0,
    var maxHp: Double = 100.0,
    var dmg: Double = 0.0,
    var rate: Double = 1.0,
    var heal: Double = 0.0,
    var speed: Double = 1.0,
    val colorHex: Long = 0xFF66CCFFL,
    var fireCd: Double = 0.0,
    @Transient var x: Double = 0.0,
    @Transient var y: Double = 0.0,
    @Transient var hasPos: Boolean = false,
    @Transient var fireFlash: Double = 0.0,
    @Transient var hitFlash: Double = 0.0,
    @Transient var shieldTimer: Double = 0.0,
    @Transient var respawnCd: Double = 0.0
)

@Serializable
data class EnemyCard(
    val id: String,
    var name: String,
    var count: Int = 1,
    var elem: String = "physical",
    var fused: Boolean = false
)

@Serializable
data class GhostEcho(
    val uid: String,
    val dmg: Double,
    val elem: String = "true",
    var timer: Double = 0.0
)

@Serializable
data class TamedEnemy(
    val id: String,
    val type: String,
    val name: String,
    val role: String = "Hybrid",
    val level: Int = 1,
    val bond: Double = 0.0,
    val ai: String = "Aggressive",
    val evolved: Boolean = false
)

@Serializable
data class WorldState(
    var sector: String = "industrial",
    var tier: Int = 1,
    var dayTime: Double = 0.25,
    var seed: Int = 54321,
    val ecology: EcologyState = EcologyState(),
    var nemesis: NemesisState? = null,
    val factions: MutableMap<String, Double> = mutableMapOf(
        "syndicate" to 0.0,
        "collective" to 0.0,
        "cabal" to 0.0
    ),
    val bounties: MutableList<Bounty> = mutableListOf(),
    val bestiary: MutableMap<String, Int> = mutableMapOf(),
    var worldState: String = "peace",
    var worldStateTimer: Double = 0.0,
    var worldStateLocked: Boolean = false
)

@Serializable
data class EcologyState(
    var health: Double = 100.0,
    var collapseTimer: Double = 0.0,
    var collapsed: Boolean = false
)

@Serializable
data class NemesisState(
    val uid: String,
    val name: String,
    val cause: String,
    val level: Int,
    val stats: Map<String, Int>,
    var killCount: Int = 0
)

@Serializable
data class Bounty(
    val id: String,
    val desc: String,
    val target: String,
    val need: Int,
    var progress: Int = 0,
    val rewardEssence: Int = 1,
    val rewardRaw: Double = 20.0
)

@Serializable
data class IdleState(
    val resources: IdleResources = IdleResources(),
    val buildings: MutableMap<String, Int> = mutableMapOf(
        "workshop" to 1,
        "refinery" to 0,
        "foundry" to 0
    ),
    var morale: Double = 100.0,
    var workers: Int = 0,
    var lastTick: Long = System.currentTimeMillis(),
    val ledger: IdleLedger = IdleLedger(),
    val ghostPatrols: MutableList<GhostPatrol> = mutableListOf(),
    val crossTimeline: MutableList<CrossTimelineEvent> = mutableListOf()
)

@Serializable
data class IdleResources(
    var raw: Double = 0.0,
    var refined: Double = 0.0,
    var crafted: Double = 0.0
)

@Serializable
data class IdleLedger(
    var lastSeen: Long = System.currentTimeMillis(),
    var totalOffline: Double = 0.0,
    var suspicious: Int = 0
)

@Serializable
data class GhostPatrol(
    val uid: String,
    val yieldAmount: Double,
    var timer: Double = 5.0
)

@Serializable
data class CrossTimelineEvent(
    val t: Long,
    val bonus: Int
)

@Serializable
data class ProgressionState(
    val research: MutableMap<String, Int> = mutableMapOf(),
    var researchPoints: Int = 0,
    val achievements: MutableMap<String, AchievementEarned> = mutableMapOf(),
    val codex: MutableMap<String, Boolean> = mutableMapOf(),
    val prestige: PrestigeState = PrestigeState(),
    val combos: MutableMap<String, Int> = mutableMapOf()
)

@Serializable
data class AchievementEarned(
    val tier: Int,
    val name: String,
    val desc: String
)

@Serializable
data class PrestigeState(
    var level: Int = 0,
    var rebirths: Int = 0,
    var collapses: Int = 0,
    var overrides: Int = 0,
    var ascensions: Int = 0,
    var exaltations: Int = 0,
    var essence: Int = 0,
    var lineage: Int = 0,
    var paragon: Int = 0,
    var paragonXp: Double = 0.0
)

@Serializable
data class ChronicleEntry(
    val t: Long,
    val text: String
)

data class ComputedStats(
    var str: Int = 5,
    var agi: Int = 5,
    var vit: Int = 5,
    var intStat: Int = 5,
    var dex: Int = 5,
    var luk: Int = 5,
    var dmgMult: Double = 1.0,
    var hpMult: Double = 1.0,
    var rateMult: Double = 1.0,
    var heatMult: Double = 1.0,
    var moveMult: Double = 1.0,
    var xpMult: Double = 1.0,
    var luckMult: Double = 1.0,
    var crit: Double = 0.05,
    var armor: Double = 0.0,
    var evasion: Double = 0.0,
    var ward: Double = 0.0,
    var barrier: Double = 0.0,
    var dodge: Double = 0.0,
    var multishot: Int = 0,
    var pierce: Int = 0,
    var chain: Int = 0,
    var bounce: Int = 0,
    val elemMult: MutableMap<String, Double> = mutableMapOf(
        "physical" to 1.0,
        "fire" to 1.0,
        "ice" to 1.0,
        "lightning" to 1.0,
        "corruption" to 1.0,
        "true" to 1.0
    ),
    var maxHp: Double = 100.0
)

data class RunState(
    var active: Boolean = true,
    var t: Double = 0.0,
    var distance: Double = 0.0,
    var speed: Double = 220.0,
    var score: Int = 0,
    var multiplier: Double = 1.0,
    var gateChain: Int = 0,
    var gateChainTimer: Double = 0.0,
    var kills: Int = 0,
    var killsStreak: Int = 0,
    var killsStreakTimer: Double = 0.0,
    var hp: Double = 100.0,
    var maxHp: Double = 100.0,
    var heroX: Double = 480.0,
    var heroTargetX: Double = 480.0,
    var fireCd: Double = 0.0,
    var spawnCd: Double = 1.0,
    var gateCd: Double = 0.8,
    var bossCd: Double = 55.0,
    var weather: String = "none",
    var weatherTimer: Double = 20.0,
    var entropy: Double = 0.0,
    var momentum: Double = 0.0,
    var chaos: ChaosLevelDef? = null,
    val anomalies: MutableList<AnomalyDef> = mutableListOf(),
    var prophecy: ActiveProphecy? = null,
    val modifiers: MutableList<ModifierDef> = mutableListOf(),
    var boss: Enemy? = null,
    var stats: ComputedStats = ComputedStats(),
    var mouseAim: Boolean = false,
    var mouseX: Double = 480.0,
    var mouseY: Double = 100.0,
    var shotThisFrame: Boolean = false,
    var statTimer: Double = 0.0,
    var gateBonus: Double = 0.0,
    var eliteBonus: Double = 0.0,
    var gateMult: Double = 1.0,
    var swarmBonus: Double = 0.0,
    var ecologyDrain: Double = 1.0,
    var enemySlow: Double = 0.0,
    var adBuffTimer: Double = 0.0,
    var adBuffActive: Boolean = false,
    var anomalyCooldown: Double = 18.0,
    var prophecyCooldown: Double = 26.0,
    var weatherFxFlash: Double = 0.0
)

data class ActiveProphecy(
    val def: ProphecyDef,
    var timer: Double
)

data class PrestigeDiff(
    val layer: String,
    val lost: List<String>,
    val kept: List<String>,
    val gained: List<String>
)
