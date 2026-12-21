package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AcidLime
import com.example.ui.theme.AshSlate
import com.example.ui.theme.BoneWhite
import com.example.ui.theme.BrightSlate
import com.example.ui.theme.BrightViolet
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.MutedTeal
import com.example.ui.theme.SignalRed
import com.example.ui.theme.SoftRed
import com.example.ui.theme.SpectralViolet
import kotlin.math.min
import kotlin.math.roundToInt

enum class ButtonTone { DEFAULT, RED, GREEN, GOLD }

/**
 * Draws a 9-slice bitmap so corner brackets and chamfered notches stay sharp at any aspect ratio.
 */
fun DrawScope.drawNineSlice(
    image: ImageBitmap,
    srcLeft: Int,
    srcTop: Int,
    srcRight: Int,
    srcBottom: Int,
    dstLeft: Int,
    dstTop: Int,
    dstRight: Int,
    dstBottom: Int,
    alpha: Float = 1f
) {
    val imgW = image.width
    val imgH = image.height
    val dstW = size.width.roundToInt().coerceAtLeast(2)
    val dstH = size.height.roundToInt().coerceAtLeast(2)

    val cl = dstLeft.coerceIn(1, dstW / 2)
    val cr = dstRight.coerceIn(1, dstW - cl)
    val ct = dstTop.coerceIn(1, dstH / 2)
    val cb = dstBottom.coerceIn(1, dstH - ct)

    val sx0 = 0
    val sx1 = srcLeft.coerceIn(1, imgW - 2)
    val sx2 = (imgW - srcRight).coerceIn(sx1 + 1, imgW - 1)
    val sx3 = imgW

    val sy0 = 0
    val sy1 = srcTop.coerceIn(1, imgH - 2)
    val sy2 = (imgH - srcBottom).coerceIn(sy1 + 1, imgH - 1)
    val sy3 = imgH

    val dx0 = 0
    val dx1 = cl
    val dx2 = (dstW - cr).coerceAtLeast(dx1)
    val dx3 = dstW

    val dy0 = 0
    val dy1 = ct
    val dy2 = (dstH - cb).coerceAtLeast(dy1)
    val dy3 = dstH

    val sx = intArrayOf(sx0, sx1, sx2, sx3)
    val sy = intArrayOf(sy0, sy1, sy2, sy3)
    val dx = intArrayOf(dx0, dx1, dx2, dx3)
    val dy = intArrayOf(dy0, dy1, dy2, dy3)

    for (row in 0 until 3) {
        val sh = sy[row + 1] - sy[row]
        val dh = dy[row + 1] - dy[row]
        if (sh <= 0 || dh <= 0) continue
        for (col in 0 until 3) {
            val sw = sx[col + 1] - sx[col]
            val dw = dx[col + 1] - dx[col]
            if (sw <= 0 || dw <= 0) continue
            drawImage(
                image = image,
                srcOffset = IntOffset(sx[col], sy[row]),
                srcSize = IntSize(sw, sh),
                dstOffset = IntOffset(dx[col], dy[row]),
                dstSize = IntSize(dw, dh),
                alpha = alpha
            )
        }
    }
}

@Composable
fun Modifier.voidButtonBackground(
    @DrawableRes drawableRes: Int,
    alpha: Float = 1f
): Modifier {
    val bmp = ImageBitmap.imageResource(drawableRes)
    return this.drawBehind {
        val hScale = size.height / bmp.height.toFloat()
        val rawLeft = (172f * hScale).roundToInt()
        val rawRight = (200f * hScale).roundToInt()
        val rawTop = (34f * hScale).roundToInt()
        val rawBottom = (34f * hScale).roundToInt()
        val maxCapX = (size.width * 0.44f).roundToInt().coerceAtLeast(4)
        val maxCapY = (size.height * 0.44f).roundToInt().coerceAtLeast(4)
        drawNineSlice(
            image = bmp,
            srcLeft = 172,
            srcTop = 34,
            srcRight = 200,
            srcBottom = 34,
            dstLeft = min(rawLeft, maxCapX),
            dstTop = min(rawTop, maxCapY),
            dstRight = min(rawRight, maxCapX),
            dstBottom = min(rawBottom, maxCapY),
            alpha = alpha
        )
    }
}

@Composable
fun Modifier.voidPanelBackground(
    capDp: Dp = 28.dp,
    alpha: Float = 1f
): Modifier {
    val bmp = ImageBitmap.imageResource(R.drawable.panel_void_frame)
    return this.drawBehind {
        val capPx = min(capDp.toPx(), min(size.width, size.height) * 0.42f).roundToInt().coerceAtLeast(6)
        drawNineSlice(
            image = bmp,
            srcLeft = 175,
            srcTop = 175,
            srcRight = 175,
            srcBottom = 175,
            dstLeft = capPx,
            dstTop = capPx,
            dstRight = capPx,
            dstBottom = capPx,
            alpha = alpha
        )
    }
}

@Composable
fun VoidPanelCard(
    modifier: Modifier = Modifier,
    capDp: Dp = 26.dp,
    contentPadding: Dp = 12.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .voidPanelBackground(capDp = capDp)
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(5.dp),
        content = content
    )
}

@Composable
fun CyberButton(
    text: String,
    modifier: Modifier = Modifier,
    tone: ButtonTone = ButtonTone.DEFAULT,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val (drawableRes, textColor) = when (tone) {
        ButtonTone.RED -> R.drawable.btn_void_danger to SoftRed
        ButtonTone.GREEN -> R.drawable.btn_void_primary to AcidLime
        ButtonTone.GOLD -> R.drawable.btn_void_rare to BrightViolet
        ButtonTone.DEFAULT -> R.drawable.btn_void_default to BoneWhite
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .alpha(if (enabled) 1f else 0.42f)
            .voidButtonBackground(drawableRes)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp)
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SectionHeader(title: String) {
    Column(modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 4.dp, height = 11.dp)
                    .border(1.dp, AcidLime)
            )
            Text(
                text = title.uppercase(),
                color = BoneWhite,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
        }
        Spacer(Modifier.height(3.dp))
        HorizontalDivider(color = AshSlate, thickness = 1.dp)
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
        Text(label, color = MutedAsh, fontSize = 11.sp)
        Spacer(Modifier.width(8.dp))
        Text(value, color = AcidLime, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun MiniNote(text: String) {
    Text(text, color = MutedTeal, fontSize = 10.sp, lineHeight = 14.sp)
}

@Composable
fun PillBadge(text: String, status: Boolean? = null) {
    val (border, fg) = when (status) {
        true -> AcidLime to AcidLime
        false -> SignalRed to SoftRed
        null -> BrightSlate to SpectralViolet
    }
    Text(
        text = text,
        color = fg,
        fontSize = 10.sp,
        modifier = Modifier
            .border(1.dp, border, RoundedCornerShape(4.dp))
            .padding(horizontal = 7.dp, vertical = 2.dp)
    )
}
