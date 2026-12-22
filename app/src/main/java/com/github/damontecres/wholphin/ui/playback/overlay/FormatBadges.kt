package com.github.damontecres.wholphin.ui.playback.overlay

import androidx.annotation.DrawableRes
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.PreviewTvSpec
import com.github.damontecres.wholphin.ui.playback.FormatBadge
import com.github.damontecres.wholphin.ui.playback.MediaFormat
import com.github.damontecres.wholphin.ui.playback.Speaker
import com.github.damontecres.wholphin.ui.theme.WholphinTheme

/**
 * Shows video, HDR and audio formats as logos, or as text for those without one
 */
@Composable
fun FormatBadges(
    badges: List<FormatBadge>,
    modifier: Modifier = Modifier,
    color: Color = badgeColor,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        badges.forEach { badge ->
            val logo = badge.format?.let(::logoFor)
            if (badge.speakers.isNotEmpty()) {
                SpeakerBadge(badge.label, badge.speakers, color)
            } else if (logo != null) {
                Icon(
                    painter = painterResource(logo.drawable),
                    contentDescription = badge.label,
                    tint = color,
                    modifier =
                        Modifier
                            .height(logo.height)
                            .aspectRatio(logo.aspectRatio),
                )
            } else {
                FormatTextBadge(badge.label, color)
            }
        }
    }
}

@Composable
private fun FormatTextBadge(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        color = color,
        fontSize = 12.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        modifier =
            modifier
                .border(1.dp, color, RoundedCornerShape(3.dp))
                .padding(horizontal = 5.dp, vertical = 1.dp),
    )
}

/**
 * A plan of the room with a dot for each speaker, a square for the subwoofer and the layout's name in the middle
 */
@Composable
private fun SpeakerBadge(
    text: String,
    speakers: Set<Speaker>,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .size(width = 38.dp, height = 24.dp)
                .border(1.dp, color, RoundedCornerShape(3.dp))
                .drawBehind {
                    val inset = 4.5.dp.toPx()
                    val radius = 1.75.dp.toPx()
                    speakers.forEach {
                        val center =
                            Offset(
                                inset + it.x * (size.width - 2 * inset),
                                inset + it.y * (size.height - 2 * inset),
                            )
                        if (it == Speaker.SUBWOOFER) {
                            drawRect(color, center - Offset(radius, radius), Size(radius * 2, radius * 2))
                        } else {
                            drawCircle(color, radius, center)
                        }
                    }
                },
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 10.sp,
            lineHeight = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

private class FormatLogo(
    @param:DrawableRes val drawable: Int,
    val height: Dp,
    val aspectRatio: Float,
)

/**
 * The logo for a format, or null to show its name. Heights are chosen so that the lettering looks about the same size.
 */
private fun logoFor(format: MediaFormat): FormatLogo? =
    when (format) {
        MediaFormat.ULTRA_HD -> FormatLogo(R.drawable.logo_ultra_hd, 22.dp, 1.75f)
        MediaFormat.FULL_HD -> FormatLogo(R.drawable.logo_full_hd, 22.dp, 1.75f)
        MediaFormat.HD -> FormatLogo(R.drawable.logo_hd, 14.dp, 2.1f)
        MediaFormat.HDR10 -> FormatLogo(R.drawable.logo_hdr10, 20.dp, 2.8f)
        MediaFormat.HDR10_PLUS -> FormatLogo(R.drawable.logo_hdr10_plus, 23.dp, 2.8f)
        MediaFormat.HEVC -> FormatLogo(R.drawable.logo_hevc, 22.dp, 2.32f)
        MediaFormat.H264 -> FormatLogo(R.drawable.logo_h264, 22.dp, 2.48f)
        MediaFormat.DOLBY_VISION -> FormatLogo(R.drawable.logo_dolby_vision, 14.dp, 6.74f)
        MediaFormat.DOLBY_ATMOS -> FormatLogo(R.drawable.logo_dolby_atmos, 14.dp, 7.08f)
        MediaFormat.DOLBY_TRUEHD -> FormatLogo(R.drawable.logo_dolby_truehd, 20.dp, 4.09f)
        MediaFormat.DOLBY_DIGITAL_PLUS -> FormatLogo(R.drawable.logo_dolby_digital_plus, 20.dp, 4.25f)
        MediaFormat.DOLBY_DIGITAL -> FormatLogo(R.drawable.logo_dolby_digital, 20.dp, 4.04f)
        MediaFormat.DTS_HD_MA -> FormatLogo(R.drawable.logo_dts_hd_ma, 24.dp, 2.89f)
        MediaFormat.DTS -> FormatLogo(R.drawable.logo_dts, 18.dp, 2.43f)
        MediaFormat.AV1 -> FormatLogo(R.drawable.logo_av1, 20.dp, 1.8f)
        MediaFormat.FLAC -> FormatLogo(R.drawable.logo_flac, 20.dp, 2.02f)
        MediaFormat.MP3 -> FormatLogo(R.drawable.logo_mp3, 20.dp, 1.98f)
        else -> null
    }

private val badgeColor = Color.White.copy(alpha = .9f)

@PreviewTvSpec
@Composable
private fun FormatBadgesPreview() {
    WholphinTheme {
        FormatBadges(listOf(FormatBadge("576p")) + MediaFormat.entries.take(6).map { FormatBadge(it) })
    }
}
