package com.github.damontecres.wholphin.ui.playback

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.ColorInfo
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import com.github.damontecres.wholphin.preferences.PlayerBackend
import io.mockk.every
import io.mockk.mockk
import org.jellyfin.sdk.model.api.MediaSourceInfo
import org.jellyfin.sdk.model.api.MediaStream
import org.jellyfin.sdk.model.api.MediaStreamType
import org.jellyfin.sdk.model.api.PlayMethod
import org.jellyfin.sdk.model.api.VideoRangeType
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(UnstableApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [30])
class PlayingFormatTest {
    private fun stream(
        type: MediaStreamType,
        index: Int,
        codec: String,
        profile: String? = null,
        layout: String? = null,
        range: VideoRangeType? = null,
    ) = MediaStream(
        type = type,
        index = index,
        codec = codec,
        profile = profile,
        channelLayout = layout,
        videoRangeType = range ?: VideoRangeType.UNKNOWN,
        width = 3840.takeIf { type == MediaStreamType.VIDEO },
        height = 1600.takeIf { type == MediaStreamType.VIDEO },
        isDefault = true,
        isForced = false,
        isHearingImpaired = false,
        isInterlaced = false,
        isExternal = false,
        isTextSubtitleStream = false,
        supportsExternalStream = false,
        isOriginal = true,
    )

    private fun video(
        range: VideoRangeType,
        codec: String = "hevc",
    ) = stream(MediaStreamType.VIDEO, 0, codec, range = range)

    private fun audio(
        codec: String,
        profile: String? = null,
        layout: String = "5.1",
    ) = stream(MediaStreamType.AUDIO, 1, codec, profile, layout)

    private fun playback(
        vararg streams: MediaStream,
        method: PlayMethod = PlayMethod.DIRECT_PLAY,
        backend: PlayerBackend = PlayerBackend.EXO_PLAYER,
    ): CurrentPlayback {
        val source =
            mockk<MediaSourceInfo> {
                every { id } returns null
                every { mediaStreams } returns streams.toList()
            }
        return CurrentPlayback(mockk(), emptyList(), backend, method, null, null, source, audioIndex = 1)
    }

    private fun format(
        mime: String,
        transfer: Int? = null,
        channels: Int = Format.NO_VALUE,
        width: Int = Format.NO_VALUE,
        height: Int = Format.NO_VALUE,
    ) = Format
        .Builder()
        .setSampleMimeType(mime)
        .setChannelCount(channels)
        .setWidth(width)
        .setHeight(height)
        .setColorInfo(transfer?.let { ColorInfo.Builder().setColorTransfer(it).build() })
        .build()

    private fun CurrentPlayback.labels() = PlayingFormat.badges(this).map { it.label }

    @Test
    fun `Dolby Vision and passed through Atmos`() {
        val playback =
            playback(video(VideoRangeType.DOVI_WITH_HDR10), audio("truehd", "Dolby TrueHD + Dolby Atmos", "7.1")).copy(
                videoFormat = format(MimeTypes.VIDEO_DOLBY_VISION, C.COLOR_TRANSFER_ST2084),
                decodesDolbyVision = true,
                audioFormat = format(MimeTypes.AUDIO_TRUEHD, channels = 8),
            )
        assertEquals(listOf("4K", "Dolby Vision", "HEVC", "Dolby Atmos", "7.1"), playback.labels())
    }

    @Test
    fun `Dolby Vision falls back to the format the decoder supports`() {
        fun labelFor(range: VideoRangeType) =
            PlayingFormat.videoRange(format(MimeTypes.VIDEO_DOLBY_VISION, C.COLOR_TRANSFER_ST2084), range, false)
        assertEquals(MediaFormat.HDR10, labelFor(VideoRangeType.DOVI_WITH_HDR10))
        assertEquals(MediaFormat.HDR10, labelFor(VideoRangeType.DOVI_WITH_EL))
        assertEquals(MediaFormat.HDR10_PLUS, labelFor(VideoRangeType.DOVI_WITH_HDR10_PLUS))
    }

    @Test
    fun `Each HDR type`() {
        fun labels(
            range: VideoRangeType,
            transfer: Int?,
        ) = PlayingFormat.videoRange(format(MimeTypes.VIDEO_H265, transfer), range, null)
        assertEquals(MediaFormat.HDR10, labels(VideoRangeType.HDR10, C.COLOR_TRANSFER_ST2084))
        assertEquals(MediaFormat.HDR10_PLUS, labels(VideoRangeType.HDR10_PLUS, C.COLOR_TRANSFER_ST2084))
        assertEquals(MediaFormat.HLG, labels(VideoRangeType.HLG, C.COLOR_TRANSFER_HLG))
        assertEquals(MediaFormat.HDR10, labels(VideoRangeType.HDR10, null))
        assertEquals(null, labels(VideoRangeType.SDR, C.COLOR_TRANSFER_SDR))
        assertEquals(null, labels(VideoRangeType.SDR, null))
    }

    @Test
    fun `Software decoding loses audio objects`() {
        val atmos = playback(audio("truehd", "Dolby TrueHD + Dolby Atmos", "7.1"))
        assertEquals(
            listOf("Dolby TrueHD", "7.1"),
            atmos.copy(audioFormat = format(MimeTypes.AUDIO_TRUEHD), audioDecoder = "ffmpeg6.0-truehd").labels(),
        )
        val joc = playback(audio("eac3", "Dolby Digital Plus + Dolby Atmos"))
        assertEquals(
            listOf("Dolby Digital+", "5.1"),
            joc.copy(audioFormat = format(MimeTypes.AUDIO_E_AC3_JOC), audioDecoder = "ffmpeg6.0-eac3").labels(),
        )
        assertEquals(
            listOf("Dolby Atmos", "5.1"),
            joc.copy(audioFormat = format(MimeTypes.AUDIO_E_AC3_JOC), audioDecoder = "OMX.MTK.AUDIO.DECODER.DSPEAC3").labels(),
        )
    }

    @Test
    fun `DTS variants`() {
        fun label(profile: String) = playback(audio("dts", profile)).labels().first()
        assertEquals("DTS", label("DTS"))
        assertEquals("DTS", label("DTS-ES"))
        assertEquals("DTS-HD", label("DTS-HD HRA"))
        assertEquals("DTS-HD MA", label("DTS-HD MA"))
        assertEquals("DTS:X", label("DTS-HD MA + DTS:X"))
        assertEquals("DTS:X", label("DTS-HD MA + DTS:X IMAX"))
    }

    @Test
    fun `Transcoding shows the result and not the source`() {
        val playback =
            playback(
                video(VideoRangeType.DOVI_WITH_HDR10_PLUS),
                audio("truehd", "Dolby TrueHD + Dolby Atmos", "7.1"),
                method = PlayMethod.TRANSCODE,
            ).copy(
                videoFormat = format(MimeTypes.VIDEO_H264, C.COLOR_TRANSFER_SDR, width = 1920, height = 800),
                audioFormat = format(MimeTypes.AUDIO_AAC, channels = 6),
            )
        assertEquals(listOf("1080p", "H.264", "AAC", "5.1"), playback.labels())
    }

    @Test
    fun `Nothing is claimed before a transcode is known`() {
        val playback = playback(video(VideoRangeType.HDR10), audio("dts", "DTS-HD MA"), method = PlayMethod.TRANSCODE)
        assertEquals(emptyList<String>(), playback.labels())
    }

    @Test
    fun `MPV uses the source without Dolby Vision or audio objects`() {
        val playback =
            playback(
                video(VideoRangeType.DOVI_WITH_HDR10, "av1"),
                audio("eac3", "Dolby Digital Plus + Dolby Atmos"),
                backend = PlayerBackend.MPV,
            )
        assertEquals(listOf("4K", "HDR10", "AV1", "Dolby Digital+", "5.1"), playback.labels())
    }

    @Test
    fun `Speaker layouts`() {
        fun speakers(layout: String) = PlayingFormat.badges(playback(audio("aac", layout = layout))).last()
        assertEquals("2.0", speakers("stereo").label)
        assertEquals(setOf(Speaker.FRONT_LEFT, Speaker.FRONT_RIGHT), speakers("stereo").speakers)
        assertEquals("1.0", speakers("mono").label)
        assertEquals(setOf(Speaker.FRONT_CENTER), speakers("mono").speakers)
        assertEquals("5.1", speakers("5.1(side)").label)
        listOf("3.0" to 3, "4.0" to 4, "5.0" to 5, "5.1" to 6, "6.1" to 7, "7.1" to 8).forEach { (layout, count) ->
            assertEquals(layout, count, speakers(layout).speakers.size)
        }
        assertEquals(emptySet<Speaker>(), speakers("hexadecagonal").speakers)
    }

    @Test
    fun `Resolutions with a logo`() {
        fun format(
            width: Int,
            height: Int,
        ) = playback(video(VideoRangeType.SDR)).copy(videoFormat = format(MimeTypes.VIDEO_H265, width = width, height = height)).let {
            PlayingFormat.badges(it).first().format
        }
        assertEquals(MediaFormat.ULTRA_HD, format(3840, 1600))
        assertEquals(MediaFormat.FULL_HD, format(1920, 800))
        assertEquals(MediaFormat.HD, format(1280, 720))
        assertEquals(null, format(720, 576))
    }

    @Test
    fun `Video in a file`() {
        fun badges(
            range: VideoRangeType,
            name: String?,
            codec: String = "hevc",
        ) = PlayingFormat.sourceVideoBadges(video(range, codec), name)

        assertEquals(
            listOf(MediaFormat.ULTRA_HD, MediaFormat.DOLBY_VISION, MediaFormat.HEVC),
            badges(VideoRangeType.DOVI_WITH_EL, "Dolby Vision").map { it.format },
        )
        assertEquals(
            listOf(MediaFormat.ULTRA_HD, MediaFormat.HDR10_PLUS, MediaFormat.AV1),
            badges(VideoRangeType.HDR10_PLUS, "HDR10+", "av1").map { it.format },
        )
        assertEquals(
            listOf(MediaFormat.ULTRA_HD, MediaFormat.H264),
            badges(VideoRangeType.SDR, null, "h264").map { it.format },
        )
        assertEquals(
            listOf(FormatBadge("Invalid Dolby Vision"), FormatBadge("WMV3")),
            badges(VideoRangeType.DOVI_INVALID, "Invalid Dolby Vision", "wmv3").drop(1),
        )
    }

    @Test
    fun `Audio in a file`() {
        fun badges(
            codec: String,
            profile: String? = null,
            layout: String = "5.1",
        ) = PlayingFormat.sourceAudioBadges(audio(codec, profile, layout))

        assertEquals(
            listOf(FormatBadge(MediaFormat.DOLBY_ATMOS), FormatBadge("7.1", speakers = PlayingFormat.speakersOf("7.1"))),
            badges("truehd", "Dolby TrueHD + Dolby Atmos", "7.1"),
        )
        assertEquals(MediaFormat.DTS_HD_MA, badges("dts", "DTS-HD MA").first().format)
        assertEquals(MediaFormat.DTS_X, badges("dts", "DTS-HD MA + DTS:X").first().format)
        assertEquals(listOf("MP3", "2.0"), badges("mp3", layout = "stereo").map { it.label })
        assertEquals(FormatBadge("WMAV2"), badges("wmav2").first())
    }
}
