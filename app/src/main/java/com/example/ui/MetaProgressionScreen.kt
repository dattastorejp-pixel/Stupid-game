package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.DRAWER_TABS
import com.example.systems.MetaSystem
import com.example.ui.components.ButtonTone
import com.example.ui.components.CyberButton
import com.example.ui.components.MiniNote
import com.example.ui.systems.CodexTabContent
import com.example.ui.systems.HabitatTabContent
import com.example.ui.systems.HeroTabContent
import com.example.ui.systems.NeuralTabContent
import com.example.ui.systems.PrestigeTabContent
import com.example.ui.systems.SquadTabContent
import com.example.ui.systems.WorldTabContent
import com.example.ui.theme.BorderBlue
import com.example.ui.theme.BorderBright
import com.example.ui.theme.DeepSpace
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.PanelBg
import com.example.ui.theme.SoftCyan
import com.example.ui.theme.TabActiveBg
import com.example.ui.theme.TabBg
import com.example.ui.theme.VoidBlack
import com.example.viewmodel.GameViewModel

@Composable
fun MetaProgressionScreen(vm: GameViewModel) {
    val activeTab by vm.activeTab.collectAsStateWithLifecycle()
    val uiVer by vm.uiVersion.collectAsStateWithLifecycle()

    @Suppress("UNUSED_VARIABLE")
    val v = uiVer
    val state = vm.state

    BackHandler { vm.returnToMainMenu() }

    val metaTabs = DRAWER_TABS.filter { it.id != "bridge" }
    val currentTab = if (metaTabs.any { it.id == activeTab }) activeTab else "prestige"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DeepSpace, VoidBlack)))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(PanelBg)
                .border(1.dp, BorderBlue)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CyberButton(
                text = "◂ MENU",
                modifier = Modifier.testTag("meta_back_button")
            ) { vm.returnToMainMenu() }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "META PROGRESSION",
                    color = NeonCyan,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "LV ${state.hero.level} · ${state.progression.prestige.essence} ESS · ${state.progression.researchPoints} RP",
                    color = NeonGreen,
                    fontSize = 10.sp
                )
            }

            CyberButton(
                text = "▶ START",
                tone = ButtonTone.GREEN,
                modifier = Modifier.testTag("meta_start_button")
            ) { vm.menuStartGame() }
        }

        // Scrollable Meta Category Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(VoidBlack)
                .border(1.dp, BorderBlue)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (tab in metaTabs) {
                if (!MetaSystem.isUnlocked(state, tab.unlockKey)) continue
                val selected = currentTab == tab.id
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .background(if (selected) TabActiveBg else TabBg, RoundedCornerShape(4.dp))
                        .border(
                            1.dp,
                            if (selected) ElectricCyan else BorderBlue,
                            RoundedCornerShape(4.dp)
                        )
                        .clickable { vm.selectTab(tab.id) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("meta_tab_${tab.id}")
                ) {
                    Text(
                        text = tab.label,
                        color = if (selected) Color(0xFFBBDDFF) else SoftCyan,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        // Full-screen Meta Content Body
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val tabDef = metaTabs.find { it.id == currentTab }
                if (tabDef == null || !MetaSystem.isUnlocked(state, tabDef.unlockKey)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(PanelBg, RoundedCornerShape(4.dp))
                            .border(1.dp, BorderBright, RoundedCornerShape(4.dp))
                            .padding(16.dp)
                    ) {
                        MiniNote("LOCKED — toggle GODMODE or progress to unlock.")
                    }
                } else {
                    when (currentTab) {
                        "hero" -> HeroTabContent(vm)
                        "neural" -> NeuralTabContent(vm)
                        "squad" -> SquadTabContent(vm)
                        "world" -> WorldTabContent(vm)
                        "habitat" -> HabitatTabContent(vm)
                        "prestige" -> PrestigeTabContent(vm)
                        "codex" -> CodexTabContent(vm)
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}
