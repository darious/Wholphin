package com.github.damontecres.wholphin.ui.playback.overlay

import androidx.annotation.DrawableRes
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.github.damontecres.wholphin.ui.theme.WholphinTheme

/**
 * Shows the video, HDR and audio formats being played
 */
@Composable
fun FormatBadges(
    badges: List<FormatBadge>,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        badges.forEach { badge ->
            val logo = badge.format?.let(::logoFor)
            if (logo != null) {
                Icon(
                    painter = painterResource(logo.drawable),
                    contentDescription = badge.label,
                    tint = badgeColor,
                    modifier =
                        Modifier
                            .height(logo.height)
                            .aspectRatio(logo.aspectRatio),
                )
            } else {
                FormatTextBadge(badge.label)
            }
        }
    }
}

@Composable
private fun FormatTextBadge(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        color = badgeColor,
        fontSize = 12.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        modifier =
            modifier
                .border(1.dp, badgeColor, RoundedCornerShape(3.dp))
                .padding(horizontal = 5.dp, vertical = 1.dp),
    )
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
        FormatBadges(listOf(FormatBadge("4K")) + MediaFormat.entries.take(6).map { FormatBadge(it) })
    }
}
