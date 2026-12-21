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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.ui.theme.BorderBlue
import com.example.ui.theme.BorderBright
import com.example.ui.theme.ButtonBg
import com.example.ui.theme.DarkGoldBg
import com.example.ui.theme.DarkGreenBg
import com.example.ui.theme.DarkRedBg
import com.example.ui.theme.DrawerBg
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MutedTeal
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGold
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.SoftCyan
import com.example.ui.theme.SoftRed
import com.example.ui.theme.TabActiveBg
import com.example.ui.theme.TabBg
import com.example.viewmodel.GameViewModel

enum class ButtonTone { DEFAULT, RED, GREEN, GOLD }

@Composable
fun CyberButton(
    text: String,
    modifier: Modifier = Modifier,
    tone: ButtonTone = ButtonTone.DEFAULT,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val (bg, fg, border) = when (tone) {
        ButtonTone.RED -> Triple(DarkRedBg, SoftRed, Color(0xFFAA3333))
        ButtonTone.GREEN -> Triple(DarkGreenBg, NeonGreen, Color(0xFF22AA66))
        ButtonTone.GOLD -> Triple(DarkGoldBg, NeonGold, Color(0xFFAA8844))
        ButtonTone.DEFAULT -> Triple(ButtonBg, Color(0xFFAADDFF), BorderBright)
    }
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(3.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = bg,
            contentColor = fg,
            disabledContainerColor = bg.copy(alpha = 0.4f),
            disabledContentColor = fg.copy(alpha = 0.4f)
        ),
        modifier = modifier.border(
            1.dp,
            if (enabled) border else border.copy(alpha = 0.4f),
            RoundedCornerShape(3.dp)
        )
    ) {
        Text(text = text, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun SectionHeader(title: String) {
    Column(modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)) {
        Text(title, color = NeonCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        HorizontalDivider(color = BorderBlue, thickness = 1.dp)
    }
}

@Composable
fun KeyValRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Color(0xFFCCFFEE), fontSize = 11.sp)
        Text(value, color = NeonGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun MiniNote(text: String) {
    Text(text, color = MutedTeal, fontSize = 10.sp, lineHeight = 14.sp)
}

@Composable
fun PillBadge(text: String, status: Boolean? = null) {
    val (border, fg) = when (status) {
        true -> Color(0xFF22AA66) to NeonGreen
        false -> Color(0xFFAA3333) to SoftRed
        null -> BorderBright to SoftCyan
    }
    Text(
        text = text,
        color = fg,
        fontSize = 10.sp,
        modifier = Modifier
            .border(1.dp, border, RoundedCornerShape(8.dp))
            .padding(horizontal = 7.dp, vertical = 2.dp)
    )
}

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
            @Suppress("UNUSED_VARIABLE")
            val v = uiVer
            val state = vm.state

            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = 460.dp)
                    .fillMaxWidth(0.92f)
                    .background(DrawerBg)
                    .border(1.dp, BorderBlue)
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Header with close button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "▤ ${stringResource(R.string.drawer_toggle)}",
                        color = NeonCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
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
                        .border(1.dp, BorderBlue)
                        .padding(4.dp),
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
                                .background(if (selected) TabActiveBg else TabBg, RoundedCornerShape(3.dp))
                                .border(
                                    1.dp,
                                    if (selected) ElectricCyan else BorderBlue,
                                    RoundedCornerShape(3.dp)
                                )
                                .clickable { vm.selectTab(tab.id) }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("tab_${tab.id}")
                        ) {
                            Text(
                                text = tab.label,
                                color = if (selected) Color(0xFFBBDDFF) else SoftCyan,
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
                        MiniNote("LOCKED — toggle GODMODE or progress to unlock.")
                    } else {
                        when (activeTab) {
                            "bridge" -> BridgeTabContent(vm)
                            "hero" -> HeroTabContent(vm)
                            "neural" -> NeuralTabContent(vm)
                            "squad" -> SquadTabContent(vm)
                            "world" -> WorldTabContent(vm)
                            "habitat" -> HabitatTabContent(vm)
                            "prestige" -> PrestigeTabContent(vm)
                            "codex" -> CodexTabContent(vm)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}
