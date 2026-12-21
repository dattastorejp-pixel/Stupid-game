package com.example.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.theme.BorderBlue
import com.example.ui.theme.BorderBright
import com.example.ui.theme.DarkGreenBg
import com.example.ui.theme.DarkRedBg
import com.example.ui.theme.DeepSpace
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MutedTeal
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.PanelBg
import com.example.ui.theme.SoftRed
import com.example.ui.theme.TabBg
import com.example.ui.theme.VoidBlack
import com.example.viewmodel.GameViewModel

@Composable
fun MainMenuScreen(
    vm: GameViewModel,
    onExit: () -> Unit
) {
    val renderTick by vm.renderTick.collectAsStateWithLifecycle()
    val uiVer by vm.uiVersion.collectAsStateWithLifecycle()

    val s = remember(uiVer) { vm.state }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
    ) {
        // Animated cyber-grid backdrop matching the arena
        Canvas(modifier = Modifier.fillMaxSize()) {
            @Suppress("UNUSED_VARIABLE")
            val frame = renderTick
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(DeepSpace, VoidBlack)
                )
            )
            val scroll = ((System.currentTimeMillis() / 24.0) % 80.0).toFloat()
            var y = -80f + scroll
            while (y < size.height) {
                if (y >= 0f) {
                    drawLine(
                        color = Color(0x223C78B4),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f
                    )
                }
                y += 80f
            }
            var x = 80f
            while (x < size.width) {
                drawLine(
                    color = Color(0x1850A0FF),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 1f
                )
                x += 80f
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Game Title Block
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .widthIn(max = 380.dp)
                    .fillMaxWidth()
                    .background(PanelBg.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
                    .border(1.dp, BorderBright, RoundedCornerShape(6.dp))
                    .padding(horizontal = 20.dp, vertical = 22.dp)
            ) {
                Text(
                    text = stringResource(R.string.menu_title_placeholder),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 28.sp,
                        letterSpacing = 2.sp
                    ),
                    color = NeonCyan,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.menu_subtitle),
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.5.sp),
                    color = ElectricCyan,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "LV ${s.hero.level} · ${s.progression.prestige.essence} ESSENCE · ${s.meta.totalRuns} RUNS",
                    color = NeonGreen,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "${s.world.sector.uppercase()} T${s.world.tier} · ${s.meta.variant.uppercase()}",
                    color = MutedTeal,
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(28.dp))

            // Menu Buttons Stack
            Column(
                modifier = Modifier
                    .widthIn(max = 340.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MenuActionButton(
                    label = stringResource(R.string.menu_start),
                    icon = Icons.Filled.PlayArrow,
                    bgColor = DarkGreenBg,
                    borderColor = Color(0xFF22AA66),
                    textColor = NeonGreen,
                    modifier = Modifier.testTag("menu_start_button"),
                    onClick = { vm.menuStartGame() }
                )

                MenuActionButton(
                    label = stringResource(R.string.menu_meta_progression),
                    icon = Icons.Filled.AutoAwesome,
                    bgColor = TabBg,
                    borderColor = BorderBright,
                    textColor = NeonCyan,
                    modifier = Modifier.testTag("menu_meta_button"),
                    onClick = { vm.menuOpenMetaProgression() }
                )

                MenuActionButton(
                    label = stringResource(R.string.menu_settings),
                    icon = Icons.Filled.Settings,
                    bgColor = TabBg,
                    borderColor = BorderBlue,
                    textColor = Color(0xFFAADDFF),
                    modifier = Modifier.testTag("menu_settings_button"),
                    onClick = { vm.menuOpenSettings() }
                )

                MenuActionButton(
                    label = stringResource(R.string.menu_exit),
                    icon = Icons.AutoMirrored.Filled.ExitToApp,
                    bgColor = DarkRedBg,
                    borderColor = Color(0xFFAA3333),
                    textColor = SoftRed,
                    modifier = Modifier.testTag("menu_exit_button"),
                    onClick = {
                        vm.saveNow()
                        onExit()
                    }
                )
            }
        }
    }
}

@Composable
private fun MenuActionButton(
    label: String,
    icon: ImageVector,
    bgColor: Color,
    borderColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(4.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clip(shape)
            .background(bgColor, shape)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = textColor,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.size(10.dp))
        Text(
            text = label,
            color = textColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp
        )
    }
}
