package com.github.damontecres.wholphin.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.ProvideTextStyle
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.ChosenStreams
import com.github.damontecres.wholphin.preferences.AppThemeColors
import com.github.damontecres.wholphin.ui.FontAwesome
import com.github.damontecres.wholphin.ui.PreviewTvSpec
import com.github.damontecres.wholphin.ui.playback.PlayingFormat
import com.github.damontecres.wholphin.ui.playback.audioStreamCount
import com.github.damontecres.wholphin.ui.playback.embeddedSubtitleCount
import com.github.damontecres.wholphin.ui.playback.externalSubtitlesCount
import com.github.damontecres.wholphin.ui.playback.overlay.FormatBadges
import com.github.damontecres.wholphin.ui.theme.WholphinTheme
import com.github.damontecres.wholphin.ui.util.StreamFormatting.formatSubtitleCodec
import com.github.damontecres.wholphin.ui.util.StreamFormatting.formatVideoRange
import com.github.damontecres.wholphin.util.languageName
import org.jellyfin.sdk.model.api.MediaSourceInfo
import org.jellyfin.sdk.model.api.MediaStream

@Composable
@NonRestartableComposable
fun VideoStreamDetails(
    chosenStreams: ChosenStreams?,
    numberOfVersions: Int,
    modifier: Modifier = Modifier,
) = VideoStreamDetails(
    chosenStreams?.source,
    chosenStreams?.videoStream,
    chosenStreams?.audioStream?.stream,
    chosenStreams?.subtitleStream?.stream,
    numberOfVersions,
    modifier,
)

@Composable
fun VideoStreamDetails(
    source: MediaSourceInfo?,
    videoStream: MediaStream?,
    audioStream: MediaStream?,
    subtitleStream: MediaStream?,
    numberOfVersions: Int = 0,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val color = MaterialTheme.colorScheme.onSurface
    val video =
        remember(videoStream) {
            videoStream
                ?.let {
                    val range = formatVideoRange(resources, it.videoRange, it.videoRangeType, it.videoDoViTitle)
                    PlayingFormat.sourceVideoBadges(it, range)
                }.orEmpty()
        }
    val audioCount = remember(source) { source?.audioStreamCount ?: 0 }
    val audio = audioStream?.takeIf { audioCount > 0 }
    val audioBadges = remember(audio) { audio?.let { PlayingFormat.sourceAudioBadges(it) }.orEmpty() }
    Row(
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        // The logos can need more room than the text around this row is limited to
        modifier = modifier.wrapContentWidth(Alignment.Start, unbounded = true),
    ) {
        if (video.isNotEmpty() || audioBadges.isNotEmpty()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (video.isNotEmpty()) {
                    FormatBadges(video, color = color)
                    if (numberOfVersions > 1) {
                        TrackLabel("(+${numberOfVersions - 1})")
                    }
                }
                if (audioBadges.isNotEmpty()) {
                    FormatBadges(audioBadges, color = color)
                }
            }
        }

        TrackLabel(
            text = remember(audio) { audio?.let { languageName(it.language) } ?: resources.getString(R.string.none) },
            others = if (audio != null) audioCount - 1 else audioCount,
            icon = R.string.fa_volume_high,
        )

        val subtitleCount =
            remember(source) {
                (source?.embeddedSubtitleCount ?: 0) + (source?.externalSubtitlesCount ?: 0)
            }
        if (subtitleCount > 0) {
            val subtitle =
                remember(subtitleStream) {
                    subtitleStream?.let {
                        listOfNotNull(
                            languageName(it.language),
                            "SDH".takeIf { _ -> it.isHearingImpaired },
                            formatSubtitleCodec(it.codec),
                        ).joinToString(" ")
                    } ?: resources.getString(R.string.none)
                }
            TrackLabel(
                text = subtitle,
                others = if (subtitleStream != null) subtitleCount - 1 else subtitleCount,
                icon = R.string.fa_closed_captioning,
            )
        }
    }
}

/**
 * Plain text to go next to the logos, with how many [others] there are to choose from
 */
@Composable
private fun TrackLabel(
    text: String,
    modifier: Modifier = Modifier,
    @StringRes icon: Int? = null,
    others: Int = 0,
) {
    val color = MaterialTheme.colorScheme.onSurface
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        // Without a limit, the weight below would leave no room for the text
        modifier = modifier.widthIn(max = 200.dp),
    ) {
        if (icon != null) {
            Text(
                text = stringResource(icon),
                color = color,
                fontSize = 13.sp,
                fontFamily = FontAwesome,
            )
        }
        Text(
            text = text,
            color = color,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (others > 0) {
            Text(
                text = "(+$others)",
                color = color,
                fontSize = 14.sp,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun StreamLabel(
    text: String,
    modifier: Modifier = Modifier,
    @StringRes icon: Int? = null,
    count: Int = 0,
    disabled: Boolean = false,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier =
            modifier
                .background(
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = .5f),
//                    MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(4.dp),
                ).padding(vertical = 4.dp, horizontal = 6.dp),
    ) {
        ProvideTextStyle(
            TextStyle(
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            ),
        ) {
            if (icon != null) {
                Text(
                    text = stringResource(icon),
                    fontFamily = FontAwesome,
                    modifier = Modifier,
                )
            }
            val string =
                remember(text, disabled, count) {
                    val countToUse = if (disabled) count else count - 1
                    if (countToUse > 0) {
                        "$text (+$countToUse)"
                    } else {
                        text
                    }
                }
            Text(
                text = string,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier,
            )
        }
    }
}

@PreviewTvSpec
@Composable
private fun StreamLabelPreview() {
    WholphinTheme(appThemeColors = AppThemeColors.PURPLE) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier =
                    Modifier
                        .background(MaterialTheme.colorScheme.background)
                        .padding(8.dp),
            ) {
                StreamLabel("1080p")
                StreamLabel("HDR")
                StreamLabel("H264")
                StreamLabel("AC3 5.1", icon = R.string.fa_volume_high, count = 2)

                StreamLabel("PGS", count = 1)
                StreamLabel("PGS", count = 1, disabled = true)
                StreamLabel("PGS", count = 2)
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier =
                    Modifier
                        .background(MaterialTheme.colorScheme.background)
                        .padding(8.dp)
                        .fillMaxWidth(.7f),
            ) {
                StreamLabel("1080p")
                StreamLabel("HDR")
                StreamLabel("English Dolby Atmos 5.1", icon = R.string.fa_volume_high, count = 2)
                StreamLabel("English SDH SRT", icon = R.string.fa_closed_captioning, count = 35)
            }
        }
    }
}
