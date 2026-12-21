package com.example.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BorderBlue
import com.example.ui.theme.BorderBright
import com.example.ui.theme.ButtonBg
import com.example.ui.theme.DarkGoldBg
import com.example.ui.theme.DarkGreenBg
import com.example.ui.theme.DarkRedBg
import com.example.ui.theme.MutedTeal
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGold
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.SoftCyan
import com.example.ui.theme.SoftRed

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
