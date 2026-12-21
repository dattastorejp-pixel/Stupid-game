package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.DRAWER_TABS
import com.example.systems.MetaSystem
import com.example.ui.components.ButtonTone
import com.example.ui.components.CyberButton
import com.example.ui.components.MiniNote
import com.example.ui.components.VoidPanelCard
import com.example.ui.systems.BridgeTabContent
import com.example.ui.systems.CodexTabContent
import com.example.ui.systems.HabitatTabContent
import com.example.ui.systems.HeroTabContent
import com.example.ui.systems.NeuralTabContent
import com.example.ui.systems.PrestigeTabContent
import com.example.ui.systems.SquadTabContent
import com.example.ui.systems.WorldTabContent
import com.example.ui.theme.AbyssalBlack
import com.example.ui.theme.AcidLime
import com.example.ui.theme.AshSlate
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.BrightViolet
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.ObsidianPanel
import com.example.viewmodel.GameViewModel

@Composable
fun MetaProgressionScreen(vm: GameViewModel) {
    val activeTab by vm.activeTab.collectAsStateWithLifecycle()
    val uiVer by vm.uiVersion.collectAsStateWithLifecycle()
    val state = remember(uiVer) { vm.state }

    val metaTabs = DRAWER_TABS
    val isHub = activeTab == "meta_home"
    val currentTab = activeTab

    BackHandler {
        if (isHub) vm.returnToMainMenu() else vm.selectTab("meta_home")
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AbyssalBlack)
    ) {
        Image(
            painter = painterResource(R.drawable.bg_biovoid),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x9909090B))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianPanel.copy(alpha = 0.92f))
                    .border(1.dp, AshSlate)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CyberButton(
                    text = if (isHub) "◂ MENU" else "◂ HUB",
                    modifier = Modifier.testTag("meta_back_button")
                ) {
                    if (isHub) vm.returnToMainMenu() else vm.selectTab("meta_home")
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "META PROGRESSION",
                        color = BoneWhite,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "LV ${state.hero.level} · ${state.progression.prestige.essence} ESS · ${state.progression.researchPoints} RP",
                        color = AcidLime,
                        fontSize = 10.sp
                    )
                }

                CyberButton(
                    text = "▶ START",
                    tone = ButtonTone.GREEN,
                    modifier = Modifier.testTag("meta_start_button")
                ) { vm.menuStartGame() }
            }

            if (isHub) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .align(Alignment.CenterHorizontally)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "META SYSTEMS",
                        color = BrightViolet,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                    Text(
                        text = "Choose a corrupted subsystem to inspect and upgrade.",
                        color = MutedAsh,
                        fontSize = 11.sp
                    )
                    for (menuRow in metaTabs.chunked(2)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            for (tab in menuRow) {
                                val unlocked = MetaSystem.isUnlocked(state, tab.unlockKey)
                                val title = when (tab.id) {
                                    "bridge" -> "BRIDGE / CHAOS"
                                    "hero" -> "HERO / TREE"
                                    "neural" -> "NEURAL / 5×5"
                                    "squad" -> "SQUAD / DRONE"
                                    "world" -> "WORLD / NEMESIS"
                                    "habitat" -> "HABITAT"
                                    "codex" -> "CODEX / CHRONICLE"
                                    "prestige" -> "PRESTIGE"
                                    else -> tab.label.uppercase()
                                }
                                val description = when (tab.id) {
                                    "bridge" -> "Chaos levels, patrons and world state"
                                    "hero" -> "Attributes, passive tree and hero builds"
                                    "neural" -> "Neural grid, sockets and implants"
                                    "squad" -> "Companions, drones and formations"
                                    "world" -> "Sectors, Nemeses and factions"
                                    "habitat" -> "Buildings, workers and idle economy"
                                    "codex" -> "Research, discoveries and chronicle"
                                    "prestige" -> "Prestige layers and simulation variants"
                                    else -> tab.label
                                }
                                VoidPanelCard(
                                    capDp = 24.dp,
                                    contentPadding = 14.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(132.dp)
                                        .alpha(if (unlocked) 1f else 0.55f)
                                        .then(
                                            if (unlocked) Modifier.clickable { vm.selectTab(tab.id) }
                                            else Modifier
                                        )
                                        .testTag("meta_menu_${tab.id}")
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Text(
                                                text = title,
                                                color = if (unlocked) BoneWhite else MutedAsh,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = description,
                                                color = MutedAsh,
                                                fontSize = 10.sp,
                                                lineHeight = 13.sp
                                            )
                                        }
                                        Text(
                                            text = if (unlocked) "OPEN  ›" else "LOCKED",
                                            color = if (unlocked) AcidLime else MutedAsh,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            if (menuRow.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }
            } else {
                val tabDef = metaTabs.find { it.id == currentTab }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .align(Alignment.CenterHorizontally)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (tabDef == null || !MetaSystem.isUnlocked(state, tabDef.unlockKey)) {
                        VoidPanelCard(modifier = Modifier.fillMaxWidth()) {
                            MiniNote("LOCKED — toggle GODMODE or progress to unlock.")
                        }
                    } else {
                        when (currentTab) {
                            "bridge" -> BridgeTabContent(vm, uiVer)
                            "hero" -> HeroTabContent(vm, uiVer)
                            "neural" -> NeuralTabContent(vm, uiVer)
                            "squad" -> SquadTabContent(vm, uiVer)
                            "world" -> WorldTabContent(vm, uiVer)
                            "habitat" -> HabitatTabContent(vm, uiVer)
                            "prestige" -> PrestigeTabContent(vm, uiVer)
                            "codex" -> CodexTabContent(vm, uiVer)
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }
        }
    }
}
