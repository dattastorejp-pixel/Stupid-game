package com.example.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.VoidPanelCard
import com.example.ui.components.voidButtonBackground
import com.example.ui.theme.AbyssalBlack
import com.example.ui.theme.AcidLime
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.BrightViolet
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.SoftRed
import com.example.viewmodel.GameViewModel

@Composable
fun MainMenuScreen(
    vm: GameViewModel,
    onExit: () -> Unit
) {
    val uiVer by vm.uiVersion.collectAsStateWithLifecycle()
    val s = remember(uiVer) { vm.state }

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

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            VoidPanelCard(
                capDp = 30.dp,
                contentPadding = 22.dp,
                modifier = Modifier
                    .widthIn(max = 380.dp)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.menu_title_placeholder),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 28.sp,
                            letterSpacing = 2.sp
                        ),
                        color = BoneWhite,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.menu_subtitle),
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.5.sp),
                        color = BrightViolet,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "LV ${s.hero.level} · ${s.progression.prestige.essence} ESSENCE · ${s.meta.totalRuns} RUNS",
                        color = AcidLime,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${s.world.sector.uppercase()} T${s.world.tier} · ${s.meta.variant.uppercase()}",
                        color = MutedAsh,
                        fontSize = 10.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(Modifier.height(28.dp))

            Column(
                modifier = Modifier
                    .widthIn(max = 340.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MenuActionButton(
                    label = stringResource(R.string.menu_start),
                    icon = Icons.Filled.PlayArrow,
                    drawableRes = R.drawable.btn_void_primary,
                    textColor = AcidLime,
                    modifier = Modifier.testTag("menu_start_button"),
                    onClick = { vm.menuStartGame() }
                )

                MenuActionButton(
                    label = stringResource(R.string.menu_meta_progression),
                    icon = Icons.Filled.AutoAwesome,
                    drawableRes = R.drawable.btn_void_rare,
                    textColor = BrightViolet,
                    modifier = Modifier.testTag("menu_meta_button"),
                    onClick = { vm.menuOpenMetaProgression() }
                )

                MenuActionButton(
                    label = stringResource(R.string.menu_settings),
                    icon = Icons.Filled.Settings,
                    drawableRes = R.drawable.btn_void_default,
                    textColor = BoneWhite,
                    modifier = Modifier.testTag("menu_settings_button"),
                    onClick = { vm.menuOpenSettings() }
                )

                MenuActionButton(
                    label = stringResource(R.string.menu_exit),
                    icon = Icons.AutoMirrored.Filled.ExitToApp,
                    drawableRes = R.drawable.btn_void_danger,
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
    @DrawableRes drawableRes: Int,
    textColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .heightIn(min = 58.dp)
            .voidButtonBackground(drawableRes)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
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
