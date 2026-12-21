package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.ButtonTone
import com.example.ui.components.CyberButton
import com.example.ui.components.KeyValRow
import com.example.ui.theme.BorderBlue
import com.example.ui.theme.BorderBright
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.PanelBg
import com.example.ui.theme.SoftRed
import com.example.ui.theme.VoidBlack
import com.example.viewmodel.ActiveModal
import com.example.viewmodel.GameViewModel
import kotlin.math.floor

@Composable
fun GameModals(vm: GameViewModel) {
    val modal by vm.modal.collectAsStateWithLifecycle()
    val importError by vm.importError.collectAsStateWithLifecycle()
    val current = modal ?: return

    BackHandler { vm.dismissModal() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xBF000000))
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .background(PanelBg, RoundedCornerShape(6.dp))
                .border(1.dp, BorderBright, RoundedCornerShape(6.dp))
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (current) {
                is ActiveModal.Diff -> {
                    val d = current.diff
                    Text(
                        text = "${d.layer.uppercase()} COMPLETE",
                        color = NeonCyan,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text("LOST: ${d.lost.joinToString(", ").ifEmpty { "nothing" }}", color = SoftRed, fontSize = 11.sp)
                    Text("KEPT: ${d.kept.joinToString(", ").ifEmpty { "nothing" }}", color = NeonCyan, fontSize = 11.sp)
                    Text("GAINED: ${d.gained.joinToString(", ").ifEmpty { "nothing" }}", color = NeonGreen, fontSize = 11.sp)
                    CyberButton("OK", modifier = Modifier.testTag("modal_ok_button")) {
                        vm.dismissModal()
                    }
                }

                is ActiveModal.ExportJson -> {
                    val clipboard = LocalClipboardManager.current
                    var copied by remember { mutableStateOf(false) }
                    Text("EXPORT JSON", color = NeonCyan, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    OutlinedTextField(
                        value = current.json,
                        onValueChange = {},
                        readOnly = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 140.dp, max = 260.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = VoidBlack,
                            unfocusedContainerColor = VoidBlack,
                            focusedTextColor = NeonCyan,
                            unfocusedTextColor = NeonCyan,
                            focusedBorderColor = BorderBlue,
                            unfocusedBorderColor = BorderBlue
                        )
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CyberButton(if (copied) "COPIED" else "COPY JSON", tone = ButtonTone.GREEN) {
                            clipboard.setText(AnnotatedString(current.json))
                            copied = true
                        }
                        CyberButton("CLOSE") { vm.dismissModal() }
                    }
                }

                ActiveModal.ImportJson -> {
                    var input by remember { mutableStateOf("") }
                    Text("IMPORT JSON", color = NeonCyan, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = { Text("Paste exported JSON here", fontSize = 11.sp) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 140.dp, max = 260.dp)
                            .testTag("import_json_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = VoidBlack,
                            unfocusedContainerColor = VoidBlack,
                            focusedTextColor = NeonCyan,
                            unfocusedTextColor = NeonCyan,
                            focusedBorderColor = BorderBlue,
                            unfocusedBorderColor = BorderBlue
                        )
                    )
                    if (importError != null) {
                        Text(importError.orEmpty(), color = SoftRed, fontSize = 11.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CyberButton("IMPORT", tone = ButtonTone.GREEN, modifier = Modifier.testTag("import_confirm_button")) {
                            vm.importJson(input)
                        }
                        CyberButton("CANCEL") { vm.dismissModal() }
                    }
                }

                ActiveModal.ResetConfirm -> {
                    val s = vm.state
                    val lost = listOf(
                        "Hero level ${s.hero.level}",
                        "XP ${floor(s.hero.xp).toInt()}",
                        "Passives ${s.hero.passives.size}",
                        "Runs ${s.meta.totalRuns}",
                        "Essence ${s.progression.prestige.essence}"
                    )
                    val kept = listOf("Storage namespace ${s.meta.variant}")
                    val gained = listOf("Fresh state: level 1, 100 HP")

                    Text("RESET SAVE?", color = SoftRed, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("LOST: ${lost.joinToString(", ")}", color = SoftRed, fontSize = 11.sp)
                    Text("KEPT: ${kept.joinToString(", ")}", color = NeonCyan, fontSize = 11.sp)
                    Text("GAINED: ${gained.joinToString(", ")}", color = NeonGreen, fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CyberButton("CONFIRM RESET", tone = ButtonTone.RED, modifier = Modifier.testTag("reset_confirm_button")) {
                            vm.confirmReset()
                        }
                        CyberButton("CANCEL") { vm.dismissModal() }
                    }
                }

                ActiveModal.Settings -> {
                    val audioOn by vm.audioEnabled.collectAsStateWithLifecycle()
                    val uiVer by vm.uiVersion.collectAsStateWithLifecycle()
                    val s = remember(uiVer) { vm.state }

                    Text("SETTINGS", color = NeonCyan, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    KeyValRow("Synth Audio", if (audioOn) "ON" else "OFF")
                    CyberButton(
                        text = if (audioOn) "AUDIO: ON (TAP TO MUTE)" else "AUDIO: OFF (TAP TO ENABLE)",
                        tone = if (audioOn) ButtonTone.GREEN else ButtonTone.RED,
                        modifier = Modifier.testTag("settings_audio_button")
                    ) { vm.toggleAudio() }

                    KeyValRow("Auto Aim", if (s.meta.autoAim) "ON" else "OFF")
                    CyberButton(
                        text = "AUTO AIM: ${if (s.meta.autoAim) "ON" else "OFF"}",
                        tone = if (s.meta.autoAim) ButtonTone.GREEN else ButtonTone.RED,
                        modifier = Modifier.testTag("settings_auto_aim_button")
                    ) { vm.toggleAutoAim() }

                    KeyValRow("Godmode (400 Systems)", if (s.meta.godmode) "ON" else "OFF")
                    CyberButton(
                        text = "GODMODE: ${if (s.meta.godmode) "ON" else "OFF"}",
                        tone = if (s.meta.godmode) ButtonTone.GREEN else ButtonTone.DEFAULT,
                        modifier = Modifier.testTag("settings_godmode_button")
                    ) { vm.toggleGodmode() }

                    KeyValRow("Variant", s.meta.variant.uppercase())
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CyberButton("SAVE NOW") { vm.saveNow() }
                        CyberButton("EXPORT") { vm.openExportModal() }
                        CyberButton("IMPORT") { vm.openImportModal() }
                        CyberButton("RESET", tone = ButtonTone.RED) { vm.openResetModal() }
                    }
                    CyberButton("CLOSE", modifier = Modifier.testTag("settings_close_button")) {
                        vm.dismissModal()
                    }
                }
            }
        }
    }
}
