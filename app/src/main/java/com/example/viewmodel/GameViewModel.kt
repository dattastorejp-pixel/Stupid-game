package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.engine.AudioEngine
import com.example.engine.EventBus
import com.example.engine.FxPools
import com.example.engine.GameEvent
import com.example.engine.WorldSimulationLayer
import com.example.model.GameState
import com.example.model.PrestigeDiff
import com.example.model.SOCKET_ITEMS
import com.example.model.StatePersistence
import com.example.model.makeInitialState
import com.example.systems.BridgeSystem
import com.example.systems.BuildSystem
import com.example.systems.CompanionsSystem
import com.example.systems.IdleSystem
import com.example.systems.MetaSystem
import com.example.systems.NeuralSystem
import com.example.systems.PrestigeSystem
import com.example.systems.ProgressionSystem
import com.example.systems.WorldSystem
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class AppScreen { MAIN_MENU, META_PROGRESSION, GAME_PLAY }

sealed interface ActiveModal {
    data class Diff(val diff: PrestigeDiff) : ActiveModal
    data class ExportJson(val json: String) : ActiveModal
    data object ImportJson : ActiveModal
    data object ResetConfirm : ActiveModal
    data object Settings : ActiveModal
}

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    val bus = EventBus()
    val pools = FxPools()
    val sim = WorldSimulationLayer(1.0 / 60.0)

    var state: GameState = loadOrInit()
        private set

    private val _currentScreen = MutableStateFlow(AppScreen.MAIN_MENU)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _renderTick = MutableStateFlow(0L)
    val renderTick: StateFlow<Long> = _renderTick.asStateFlow()

    private val _uiVersion = MutableStateFlow(0L)
    val uiVersion: StateFlow<Long> = _uiVersion.asStateFlow()

    private val _drawerOpen = MutableStateFlow(false)
    val drawerOpen: StateFlow<Boolean> = _drawerOpen.asStateFlow()

    private val _activeTab = MutableStateFlow("bridge")
    val activeTab: StateFlow<String> = _activeTab.asStateFlow()

    private val _modal = MutableStateFlow<ActiveModal?>(null)
    val modal: StateFlow<ActiveModal?> = _modal.asStateFlow()

    private val _clearSocketMode = MutableStateFlow(false)
    val clearSocketMode: StateFlow<Boolean> = _clearSocketMode.asStateFlow()

    private val _importError = MutableStateFlow<String?>(null)
    val importError: StateFlow<String?> = _importError.asStateFlow()

    private val _audioEnabled = MutableStateFlow(AudioEngine.enabled)
    val audioEnabled: StateFlow<Boolean> = _audioEnabled.asStateFlow()

    var realFps: Int = 60
        private set
    private var fpsAcc = 0.0
    private var fpsCount = 0
    private var uiRefreshTimer = 0.0

    init {
        IdleSystem.offlineSim(state, pools)
        registerSystems()
        bus.subscribe { ev ->
            when (ev) {
                is GameEvent.CombatDamage -> {
                    if (ev.killed && state.world.bounties.isNotEmpty()) {
                        for (b in state.world.bounties) {
                            if (ev.targetType == b.target) b.progress++
                        }
                    }
                }
                is GameEvent.PrestigeDone -> refreshUi()
                else -> {}
            }
        }
        viewModelScope.launch {
            while (true) {
                delay(10_000L)
                saveNow()
            }
        }
    }

    private fun loadOrInit(): GameState {
        return StatePersistence.loadState(appContext, "normal")
            ?: makeInitialState("normal").also { StatePersistence.saveState(appContext, it) }
    }

    private fun registerSystems() {
        sim.register("bridge") { dt -> BridgeSystem.tickBridge(state, dt, pools, bus) }
        sim.register("combat") { dt -> CombatSystemTick(dt) }
        sim.register("world") { dt -> WorldSystem.tickWorld(state, dt, pools, bus) }
        sim.register("idle") { dt -> IdleSystem.tickIdle(state, dt) }
        sim.register("companions") { dt -> CompanionsSystem.tickCompanions(state, dt, pools, bus) }
        sim.register("progression") { _ -> ProgressionSystem.checkAchievements(state, bus) }
    }

    private fun CombatSystemTick(dt: Double) {
        state.meta.playtime += dt
    }

    fun stepFrame(dtSec: Double) {
        val dt = dtSec.coerceIn(0.0, 0.1)
        fpsAcc += dt
        fpsCount++
        if (fpsAcc >= 0.5) {
            realFps = (fpsCount / fpsAcc).toInt().coerceAtLeast(1)
            fpsAcc = 0.0
            fpsCount = 0
        }
        sim.update(dt)
        _renderTick.value = _renderTick.value + 1L

        uiRefreshTimer += dt
        if (uiRefreshTimer >= 0.4) {
            uiRefreshTimer = 0.0
            if (_modal.value == null) {
                _uiVersion.value = _uiVersion.value + 1L
            }
        }
    }

    fun refreshUi() {
        _uiVersion.value = _uiVersion.value + 1L
    }

    fun saveNow() {
        StatePersistence.saveState(appContext, state)
    }

    override fun onCleared() {
        saveNow()
        super.onCleared()
    }

    fun toggleDrawer() {
        _drawerOpen.value = !_drawerOpen.value
        refreshUi()
    }

    fun closeDrawer() {
        _drawerOpen.value = false
    }

    fun selectTab(tabId: String) {
        _activeTab.value = tabId
        refreshUi()
    }

    fun dismissModal() {
        _modal.value = null
        _importError.value = null
        refreshUi()
    }

    fun menuStartGame() {
        _drawerOpen.value = false
        _modal.value = null
        _currentScreen.value = AppScreen.GAME_PLAY
        if (state.run?.active != true) {
            BridgeSystem.startRun(state, pools)
        }
        refreshUi()
    }

    fun menuOpenMetaProgression() {
        _drawerOpen.value = false
        _modal.value = null
        _activeTab.value = "meta_home"
        _currentScreen.value = AppScreen.META_PROGRESSION
        refreshUi()
    }

    fun menuOpenSettings() {
        _modal.value = ActiveModal.Settings
    }

    fun returnToMainMenu() {
        if (state.run?.active == true) {
            BridgeSystem.endRun(state, true, pools)
        }
        saveNow()
        _drawerOpen.value = false
        _modal.value = null
        _currentScreen.value = AppScreen.MAIN_MENU
        refreshUi()
    }

    fun toggleAudio() {
        val next = !AudioEngine.enabled
        AudioEngine.enabled = next
        _audioEnabled.value = next
        if (next) AudioEngine.gateGood()
        refreshUi()
    }

    // Canvas interactions
    fun onCanvasDown(lx: Double, ly: Double) {
        val run = state.run
        if (run == null || !run.active) {
            BridgeSystem.startRun(state, pools)
            refreshUi()
            return
        }
        run.mouseAim = !state.meta.autoAim
        run.mouseX = lx
        run.mouseY = ly
        run.heroTargetX = lx.coerceIn(40.0, 920.0)
    }

    fun onCanvasMove(lx: Double, ly: Double) {
        val run = state.run ?: return
        if (!run.active) return
        run.mouseX = lx
        run.mouseY = ly
        run.heroTargetX = lx.coerceIn(40.0, 920.0)
    }

    fun onCanvasUp() {
        state.run?.mouseAim = false
    }

    // Actions
    fun startRun() {
        if (state.run?.active != true) {
            BridgeSystem.startRun(state, pools)
            refreshUi()
        }
    }

    fun endRun() {
        if (state.run?.active == true) {
            BridgeSystem.endRun(state, true, pools)
            saveNow()
            refreshUi()
        }
    }

    fun weaponizeEntropy() {
        MetaSystem.entropyWeaponize(state, pools, bus)
        refreshUi()
    }

    fun setChaosLevel(level: Int) {
        if (MetaSystem.setChaosLevel(state, level)) {
            saveNow()
            refreshUi()
        }
    }

    fun setWeather(weatherId: String) {
        if (BridgeSystem.setWeather(state, weatherId, pools)) {
            saveNow()
            refreshUi()
        }
    }

    fun setWorldState(worldStateId: String) {
        if (WorldSystem.setWorldState(state, worldStateId, pools)) {
            saveNow()
            refreshUi()
        }
    }

    fun toggleWorldStateAuto() {
        if (state.world.worldStateLocked) {
            WorldSystem.setWorldStateAuto(state)
        } else {
            state.world.worldStateLocked = true
        }
        saveNow()
        refreshUi()
    }

    fun triggerRewardedAd() {
        AudioEngine.crtJingle()
        val run = state.run
        if (run != null && run.active) {
            if (!run.adBuffActive) {
                run.adBuffActive = true
                run.stats.dmgMult *= 3.0
                run.stats.rateMult *= 2.0
            }
            run.adBuffTimer = 30.0
            run.hp = run.stats.maxHp
            state.hero.heat = 0.0
            pools.spawnCallout(run.heroX, 420.0, "AD BUFF: 3x DMG / 2x RATE!", 0xFFFFCC88L, 1.4)
        } else {
            state.hero.hp = BuildSystem.computeStats(state).maxHp
            state.hero.heat = 0.0
        }
        refreshUi()
    }

    fun selectPatron(patronId: String) {
        if (MetaSystem.selectPatron(state, patronId)) saveNow()
        refreshUi()
    }

    fun selectWeapon(idx: Int) {
        val weapon = state.hero.weapons.getOrNull(idx) ?: return
        if (!weapon.unlocked) return
        state.hero.activeWeapon = idx
        saveNow()
        refreshUi()
    }

    fun upgradeHeroWeapon(idx: Int) {
        if (BuildSystem.upgradeWeapon(state, idx)) {
            saveNow()
            refreshUi()
        }
    }

    fun removeHeroWeaponMod(idx: Int, modId: String) {
        if (BuildSystem.removeWeaponMod(state, idx, modId)) {
            saveNow()
            refreshUi()
        }
    }

    fun addHeroWeaponMod(idx: Int, modId: String) {
        if (BuildSystem.addWeaponMod(state, idx, modId)) {
            saveNow()
            refreshUi()
        }
    }

    fun refundHeroTree() {
        if (BuildSystem.refundPassiveTree(state)) {
            saveNow()
            refreshUi()
        }
    }

    fun allocateHeroStat(stat: String) {
        if (BuildSystem.allocateAttribute(state, stat)) {
            saveNow()
            refreshUi()
        }
    }

    fun allocatePassive(nodeId: String) {
        if (BuildSystem.allocatePassive(state, nodeId, bus)) {
            saveNow()
            refreshUi()
        }
    }

    fun removeGem(gemUid: String) {
        if (BuildSystem.removeGem(state, gemUid)) {
            saveNow()
            refreshUi()
        }
    }

    fun addGem(gemId: String) {
        if (BuildSystem.addGem(state, gemId) != null) saveNow()
        refreshUi()
    }

    fun addSupport(gemUid: String, supId: String) {
        if (BuildSystem.addSupport(state, gemUid, supId)) saveNow()
        refreshUi()
    }

    fun removeSupport(gemUid: String, supportUid: String) {
        if (BuildSystem.removeSupport(state, gemUid, supportUid)) {
            saveNow()
            refreshUi()
        }
    }

    fun upgradeSupport(gemUid: String, supportUid: String) {
        if (BuildSystem.upgradeSupport(state, gemUid, supportUid)) {
            saveNow()
            refreshUi()
        }
    }

    fun levelGem(gemUid: String) {
        if (BuildSystem.levelGem(state, gemUid)) saveNow()
        refreshUi()
    }

    fun awakenGem(gemUid: String) {
        if (BuildSystem.awakenGem(state, gemUid)) saveNow()
        refreshUi()
    }

    fun selectSocketItem(itemId: String) {
        state.selectedSocketItem = itemId
        _clearSocketMode.value = false
        refreshUi()
    }

    fun toggleClearSocketMode() {
        _clearSocketMode.value = !_clearSocketMode.value
        refreshUi()
    }

    fun tapSocketCell(idx: Int) {
        if (_clearSocketMode.value) {
            NeuralSystem.clearSocket(state, idx)
        } else {
            val sel = state.selectedSocketItem
            if (sel != null) {
                NeuralSystem.socketItem(state, idx, sel)
            } else {
                state.socketCycle = (state.socketCycle + 1) % SOCKET_ITEMS.size
                NeuralSystem.socketItem(state, idx, SOCKET_ITEMS[state.socketCycle].id)
            }
        }
        refreshUi()
    }

    fun alignOrder() {
        state.hero.orderAlignment++
        refreshUi()
    }

    fun alignGlitch() {
        state.hero.glitchAlignment++
        refreshUi()
    }

    fun recalibrateImplant(uidStr: String) {
        NeuralSystem.recalibrateImplant(state, uidStr)
        refreshUi()
    }

    fun addImplant() {
        NeuralSystem.addImplant(state)
        refreshUi()
    }

    fun addMutation() {
        state.hero.corruption += 5
        NeuralSystem.addMutation(state)
        refreshUi()
    }

    fun addRelic() {
        NeuralSystem.addRelic(state)
        refreshUi()
    }

    fun recruitCompanion(templateId: String) {
        if (CompanionsSystem.recruitCompanion(state, templateId) != null) {
            saveNow()
        }
        refreshUi()
    }

    fun upgradeCompanion(uidStr: String) {
        if (CompanionsSystem.upgradeCompanion(state, uidStr)) {
            saveNow()
        }
        refreshUi()
    }

    fun repairCompanion(uidStr: String) {
        if (CompanionsSystem.repairCompanion(state, uidStr)) {
            saveNow()
        }
        refreshUi()
    }

    fun overchargeSquad() {
        if (CompanionsSystem.overchargeSquad(state, pools)) {
            saveNow()
        }
        refreshUi()
    }

    fun dismissCompanion(uidStr: String) {
        if (CompanionsSystem.dismissCompanion(state, uidStr)) {
            saveNow()
        }
        refreshUi()
    }

    fun cycleCompanionAi(uidStr: String) {
        if (CompanionsSystem.cycleCompanionAi(state, uidStr)) {
            saveNow()
        }
        refreshUi()
    }

    fun allocateDronePassive(nodeId: String) {
        if (com.example.systems.DroneTreeSystem.allocate(state, nodeId)) {
            saveNow()
        }
        refreshUi()
    }

    fun refundDroneTree() {
        if (com.example.systems.DroneTreeSystem.refundAll(state)) {
            saveNow()
        }
        refreshUi()
    }

    fun setFormation(form: String) {
        CompanionsSystem.setFormation(state, form)
        saveNow()
        refreshUi()
    }

    fun toggleActiveCompanion(uidStr: String) {
        if (state.companions.roster.none { it.uid == uidStr }) return
        val active = state.companions.active
        if (uidStr in active) active.remove(uidStr)
        else if (active.size < 3) active.add(uidStr)
        saveNow()
        refreshUi()
    }

    fun setAllCompanionsAi(ai: String) {
        for (c in state.companions.roster) c.ai = ai
        saveNow()
        refreshUi()
    }

    fun rebootPulse() {
        if (CompanionsSystem.rebootPulse(state, pools)) saveNow()
        refreshUi()
    }

    fun createGhostEcho() {
        CompanionsSystem.createGhostEcho(state, 1.0 + state.progression.prestige.lineage * 0.5)
        saveNow()
        refreshUi()
    }

    fun fuseCards(a: String, b: String) {
        if (WorldSystem.fuseCards(state, a, b, pools)) saveNow()
        refreshUi()
    }

    fun setSector(sectorId: String) {
        WorldSystem.setSector(state, sectorId)
        refreshUi()
    }

    fun changeFaction(faction: String) {
        WorldSystem.factionChange(state, faction, 5.0)
        refreshUi()
    }

    fun testDoubleCross() {
        WorldSystem.applyDoubleCross(state, WorldSystem.rollDoubleCross(), pools)
        refreshUi()
    }

    fun upgradeBuilding(id: String) {
        IdleSystem.upgradeBuilding(state, id)
        refreshUi()
    }

    fun assignWorkers(n: Int) {
        IdleSystem.assignWorkers(state, n)
        refreshUi()
    }

    fun simulateOffline() {
        state.idle.ledger.lastSeen = System.currentTimeMillis() - 3600L * 1000L
        IdleSystem.offlineSim(state, pools)
        refreshUi()
    }

    fun addGhostPatrol() {
        IdleSystem.addGhostPatrol(state)
        refreshUi()
    }

    fun executePrestige(layer: String) {
        val diff = PrestigeSystem.prestige(state, layer, bus)
        if (diff != null) {
            _modal.value = ActiveModal.Diff(diff)
            saveNow()
            refreshUi()
        }
    }

    fun switchVariant(variantId: String) {
        saveNow()
        val loaded = StatePersistence.loadState(appContext, variantId)
        state = loaded ?: makeInitialState(variantId)
        pools.resetRunPools()
        saveNow()
        refreshUi()
    }

    fun openExportModal() {
        _modal.value = ActiveModal.ExportJson(StatePersistence.exportState(state))
    }

    fun openImportModal() {
        _importError.value = null
        _modal.value = ActiveModal.ImportJson
    }

    fun importJson(raw: String) {
        if (state.meta.variant == "ironman") {
            _importError.value = "JSON import is disabled in Ironman mode."
            return
        }
        val imported = StatePersistence.importState(raw)
        if (imported?.meta?.variant == "ironman") {
            _importError.value = "Ironman saves cannot be imported."
            return
        }
        if (imported != null) {
            state = imported
            pools.resetRunPools()
            saveNow()
            _modal.value = null
            _importError.value = null
            refreshUi()
        } else {
            _importError.value = "Invalid JSON or version mismatch."
        }
    }

    fun openResetModal() {
        _modal.value = ActiveModal.ResetConfirm
    }

    fun confirmReset() {
        val variant = state.meta.variant
        StatePersistence.deleteSave(appContext, variant)
        state = makeInitialState(variant)
        pools.resetRunPools()
        saveNow()
        _modal.value = null
        refreshUi()
    }

    fun toggleAutoAim() {
        state.meta.autoAim = !state.meta.autoAim
        saveNow()
        refreshUi()
    }

    fun toggleGodmode() {
        state.meta.godmode = !state.meta.godmode
        saveNow()
        refreshUi()
    }

    fun unlockResearch(id: String) {
        ProgressionSystem.research(state, id)
        refreshUi()
    }
}
