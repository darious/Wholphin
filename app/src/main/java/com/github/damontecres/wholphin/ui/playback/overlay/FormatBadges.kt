package com.github.damontecres.wholphin.ui.playback.overlay

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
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
        badges.forEach { FormatTextBadge(it.label) }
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

private val badgeColor = Color.White.copy(alpha = .9f)

@PreviewTvSpec
@Composable
private fun FormatBadgesPreview() {
    WholphinTheme {
        FormatBadges(listOf(FormatBadge("4K")) + MediaFormat.entries.take(6).map { FormatBadge(it) })
    }
}
