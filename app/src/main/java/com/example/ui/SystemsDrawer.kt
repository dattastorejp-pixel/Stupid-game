package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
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
import com.example.ui.theme.AcidLime
import com.example.ui.theme.AshSlate
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.DrawerBg
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.ObsidianPanel
import com.example.ui.theme.TabBg
import com.example.viewmodel.GameViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SystemsDrawerOverlay(vm: GameViewModel) {
    val open by vm.drawerOpen.collectAsStateWithLifecycle()
    val activeTab by vm.activeTab.collectAsStateWithLifecycle()
    val uiVer by vm.uiVersion.collectAsStateWithLifecycle()

    if (open) {
        BackHandler { vm.closeDrawer() }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = open,
            enter = slideInHorizontally(initialOffsetX = { it }),
            exit = slideOutHorizontally(targetOffsetX = { it }),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            val state = remember(uiVer) { vm.state }

            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = 460.dp)
                    .fillMaxWidth(0.92f)
                    .background(DrawerBg)
                    .border(1.dp, AshSlate)
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Header with close button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianPanel)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "▤ ${stringResource(R.string.drawer_toggle).uppercase()}",
                            color = BoneWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = "LV ${state.hero.level} · ${state.progression.prestige.essence} ESS · ${state.idle.resources.raw.toInt()} RAW",
                            color = AcidLime,
                            fontSize = 10.sp
                        )
                    }
                    CyberButton(
                        text = "✕ CLOSE",
                        tone = ButtonTone.RED,
                        modifier = Modifier.testTag("drawer_close_button")
                    ) {
                        vm.closeDrawer()
                    }
                }

                // Tab bar
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianPanel.copy(alpha = 0.85f))
                        .border(1.dp, AshSlate)
                        .padding(5.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (tab in DRAWER_TABS) {
                        if (!MetaSystem.isUnlocked(state, tab.unlockKey)) continue
                        val selected = activeTab == tab.id
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .background(
                                    if (selected) Color(0xFF14200B) else TabBg,
                                    RoundedCornerShape(4.dp)
                                )
                                .border(
                                    1.dp,
                                    if (selected) AcidLime else AshSlate,
                                    RoundedCornerShape(4.dp)
                                )
                                .clickable { vm.selectTab(tab.id) }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("tab_${tab.id}")
                        ) {
                            Text(
                                text = tab.label,
                                color = if (selected) AcidLime else MutedAsh,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }

                // Scrollable tab body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val tabDef = DRAWER_TABS.find { it.id == activeTab }
                    if (tabDef == null || !MetaSystem.isUnlocked(state, tabDef.unlockKey)) {
                        VoidPanelCard(modifier = Modifier.fillMaxWidth()) {
                            MiniNote("LOCKED — toggle GODMODE or progress to unlock.")
                        }
                    } else {
                        when (activeTab) {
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
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}
