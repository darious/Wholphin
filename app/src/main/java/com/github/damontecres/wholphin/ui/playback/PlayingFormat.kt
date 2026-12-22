package com.github.damontecres.wholphin.ui.playback

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import com.github.damontecres.wholphin.preferences.PlayerBackend
import com.github.damontecres.wholphin.ui.util.StreamFormatting
import com.github.damontecres.wholphin.util.profile.Codec
import org.jellyfin.sdk.model.api.MediaStream
import org.jellyfin.sdk.model.api.MediaStreamType
import org.jellyfin.sdk.model.api.PlayMethod
import org.jellyfin.sdk.model.api.VideoRangeType

/**
 * A video, HDR or audio format that can be shown while playing. The labels are product names, so not translated.
 */
enum class MediaFormat(
    val label: String,
) {
    ULTRA_HD("4K"),
    FULL_HD("1080p"),
    HD("720p"),

    DOLBY_VISION("Dolby Vision"),
    HDR10_PLUS("HDR10+"),
    HDR10("HDR10"),
    HLG("HLG"),

    HEVC("HEVC"),
    AV1("AV1"),
    H264("H.264"),
    VP9("VP9"),
    VP8("VP8"),
    MPEG2("MPEG-2"),
    MPEG4("MPEG-4"),
    VC1("VC-1"),

    DOLBY_ATMOS("Dolby Atmos"),
    DOLBY_TRUEHD("Dolby TrueHD"),
    DOLBY_DIGITAL_PLUS("Dolby Digital+"),
    DOLBY_DIGITAL("Dolby Digital"),
    DTS_X("DTS:X"),
    DTS_HD_MA("DTS-HD MA"),
    DTS_HD("DTS-HD"),
    DTS("DTS"),
    AAC("AAC"),
    MP3("MP3"),
    MP2("MP2"),
    FLAC("FLAC"),
    ALAC("ALAC"),
    OPUS("Opus"),
    VORBIS("Vorbis"),
    PCM("PCM"),
}

/**
 * Where a speaker is in the room, as fractions of its width and depth
 */
enum class Speaker(
    val x: Float,
    val y: Float,
) {
    FRONT_LEFT(0f, 0f),
    FRONT_CENTER(.5f, 0f),
    FRONT_RIGHT(1f, 0f),
    SIDE_LEFT(0f, .5f),
    SIDE_RIGHT(1f, .5f),
    BACK_LEFT(0f, 1f),
    BACK_CENTER(.5f, 1f),
    BACK_RIGHT(1f, 1f),
    SUBWOOFER(.25f, 0f),
}

/**
 * One badge: a known [format], a [speakers] layout or just text
 */
data class FormatBadge(
    val label: String,
    val format: MediaFormat? = null,
    val speakers: Set<Speaker> = emptySet(),
) {
    constructor(format: MediaFormat) : this(format.label, format)
}

/**
 * Describes what is being sent to the decoders, which may differ from the source file if the server is transcoding or
 * the device had to fall back to another format
 */
@OptIn(UnstableApi::class)
object PlayingFormat {
    fun badges(playback: CurrentPlayback): List<FormatBadge> = videoBadges(playback) + audioBadges(playback)

    /**
     * Describes a video stream in a file, whether or not this device can play it as it is
     *
     * @param range the name of its HDR format from [StreamFormatting.formatVideoRange]
     */
    fun sourceVideoBadges(
        stream: MediaStream,
        range: String?,
    ): List<FormatBadge> {
        val width = stream.width
        val height = stream.height
        val resolution =
            if (width != null && height != null) StreamFormatting.resolutionString(width, height, stream.isInterlaced) else null
        val rangeFormat =
            when (stream.videoRangeType) {
                VideoRangeType.HDR10 -> MediaFormat.HDR10
                VideoRangeType.HDR10_PLUS -> MediaFormat.HDR10_PLUS
                VideoRangeType.HLG -> MediaFormat.HLG
                VideoRangeType.DOVI_INVALID -> null
                else -> MediaFormat.DOLBY_VISION
            }
        return listOfNotNull(
            resolution?.let { FormatBadge(it, resolutionFormatOf(it)) },
            range?.let { FormatBadge(it, rangeFormat) },
            stream.codec?.let { FormatBadge(it.uppercase(), videoCodecOf(it)) },
        )
    }

    /**
     * Describes an audio stream in a file, whether or not this device can play it as it is
     */
    fun sourceAudioBadges(stream: MediaStream): List<FormatBadge> {
        val format = withProfile(audioCodecOf(stream.codec), stream.profile)
        return listOfNotNull(
            format?.let { FormatBadge(it) } ?: stream.codec?.let { FormatBadge(it.uppercase()) },
            channelsOf(stream)?.let { FormatBadge(it, speakers = speakersOf(it)) },
        )
    }

    private fun videoBadges(playback: CurrentPlayback): List<FormatBadge> {
        val stream = playback.mediaSourceInfo.mediaStreams?.firstOrNull { it.type == MediaStreamType.VIDEO }
        val format = playback.videoFormat
        val direct = playback.isVideoDirect
        if (stream == null && format == null) return emptyList()

        val width = format?.width?.takeIf { it > 0 } ?: stream?.width?.takeIf { direct }
        val height = format?.height?.takeIf { it > 0 } ?: stream?.height?.takeIf { direct }
        val resolution =
            if (width != null && height != null) {
                StreamFormatting.resolutionString(width, height, direct && stream?.isInterlaced == true)
            } else {
                null
            }
        val codec =
            format?.let { videoCodecOf(it) }
                ?: videoCodecOf(if (direct) stream?.codec else playback.transcodeInfo?.videoCodec)
        val range = videoRange(format, stream?.videoRangeType?.takeIf { direct }, playback.decodesDolbyVision)
        return listOfNotNull(
            resolution?.let { FormatBadge(it, resolutionFormatOf(it)) },
            range?.let { FormatBadge(it) },
            codec?.let { FormatBadge(it) },
        )
    }

    private fun audioBadges(playback: CurrentPlayback): List<FormatBadge> {
        val stream =
            playback.mediaSourceInfo.mediaStreams?.firstOrNull {
                it.type == MediaStreamType.AUDIO && it.index == playback.audioIndex
            }
        val format = playback.audioFormat
        val sourceCodec = stream?.let { audioCodecOf(it.codec) }
        val playingCodec =
            format?.let { audioCodecOf(it) }
                ?: if (playback.isAudioDirect) sourceCodec else audioCodecOf(playback.transcodeInfo?.audioCodec)
        // The server knows more about the source than the player does, as long as it is what is playing
        val source = stream?.takeIf { playback.isAudioDirect && (playingCodec == null || playingCodec.family == sourceCodec?.family) }
        val detailed = source?.let { withProfile(sourceCodec, it.profile) } ?: playingCodec
        val codec = if (playback.isAudioSoftwareDecoded) detailed?.withoutObjects(playingCodec) else detailed
        val channels = source?.let { channelsOf(it) } ?: format?.channelCount?.let { channelsOf(it) }
        return listOfNotNull(
            codec?.let { FormatBadge(it) },
            channels?.takeIf { codec != null }?.let { FormatBadge(it, speakers = speakersOf(it)) },
        )
    }

    private fun resolutionFormatOf(resolution: String): MediaFormat? =
        when (resolution) {
            "4K" -> MediaFormat.ULTRA_HD
            "1080p", "1080i" -> MediaFormat.FULL_HD
            "720p", "720i" -> MediaFormat.HD
            else -> null
        }

    /**
     * The speakers in a layout such as 5.1, or empty if it isn't a common one
     */
    internal fun speakersOf(layout: String): Set<Speaker> {
        val main =
            when (layout.substringBefore('.')) {
                "1" -> setOf(Speaker.FRONT_CENTER)
                "2" -> stereo
                "3" -> stereo + Speaker.FRONT_CENTER
                "4" -> stereo + Speaker.FRONT_CENTER + Speaker.BACK_CENTER
                "5" -> stereo + Speaker.FRONT_CENTER + back
                "6" -> stereo + Speaker.FRONT_CENTER + side + Speaker.BACK_CENTER
                "7" -> stereo + Speaker.FRONT_CENTER + side + back
                else -> return emptySet()
            }
        return when (layout.substringAfter('.', "")) {
            "0" -> main
            "1" -> main + Speaker.SUBWOOFER
            else -> emptySet()
        }
    }

    private val stereo = setOf(Speaker.FRONT_LEFT, Speaker.FRONT_RIGHT)
    private val side = setOf(Speaker.SIDE_LEFT, Speaker.SIDE_RIGHT)
    private val back = setOf(Speaker.BACK_LEFT, Speaker.BACK_RIGHT)

    internal fun videoRange(
        format: Format?,
        source: VideoRangeType?,
        decodesDolbyVision: Boolean?,
    ): MediaFormat? {
        if (format?.sampleMimeType == MimeTypes.VIDEO_DOLBY_VISION && decodesDolbyVision != false) {
            return MediaFormat.DOLBY_VISION
        }
        val hdr10 = if (source in hdr10PlusTypes) MediaFormat.HDR10_PLUS else MediaFormat.HDR10
        return when (format?.colorInfo?.colorTransfer) {
            C.COLOR_TRANSFER_ST2084 -> hdr10
            C.COLOR_TRANSFER_HLG -> MediaFormat.HLG
            C.COLOR_TRANSFER_SDR, C.COLOR_TRANSFER_SRGB, C.COLOR_TRANSFER_GAMMA_2_2 -> null
            else -> baseLayerOf(source)
        }
    }

    private val hdr10PlusTypes =
        setOf(
            VideoRangeType.HDR10_PLUS,
            VideoRangeType.DOVI_WITH_HDR10_PLUS,
            VideoRangeType.DOVI_WITH_ELHDR10_PLUS,
        )

    /**
     * What is left when any Dolby Vision data is ignored
     */
    private fun baseLayerOf(type: VideoRangeType?): MediaFormat? =
        when (type) {
            in hdr10PlusTypes -> MediaFormat.HDR10_PLUS

            VideoRangeType.HDR10,
            VideoRangeType.DOVI_WITH_HDR10,
            VideoRangeType.DOVI_WITH_EL,
            -> MediaFormat.HDR10

            VideoRangeType.HLG,
            VideoRangeType.DOVI_WITH_HLG,
            -> MediaFormat.HLG

            else -> null
        }

    private fun videoCodecOf(format: Format): MediaFormat? =
        when (format.sampleMimeType) {
            MimeTypes.VIDEO_H265 -> {
                MediaFormat.HEVC
            }

            MimeTypes.VIDEO_AV1 -> {
                MediaFormat.AV1
            }

            MimeTypes.VIDEO_H264 -> {
                MediaFormat.H264
            }

            MimeTypes.VIDEO_VP9 -> {
                MediaFormat.VP9
            }

            MimeTypes.VIDEO_VP8 -> {
                MediaFormat.VP8
            }

            MimeTypes.VIDEO_MPEG2 -> {
                MediaFormat.MPEG2
            }

            MimeTypes.VIDEO_MP4V -> {
                MediaFormat.MPEG4
            }

            MimeTypes.VIDEO_VC1 -> {
                MediaFormat.VC1
            }

            MimeTypes.VIDEO_DOLBY_VISION -> {
                val codecs = format.codecs.orEmpty()
                when {
                    codecs.startsWith("dva") -> MediaFormat.H264
                    codecs.startsWith("dav1") -> MediaFormat.AV1
                    else -> MediaFormat.HEVC
                }
            }

            else -> {
                null
            }
        }

    private fun videoCodecOf(codec: String?): MediaFormat? =
        when (codec?.lowercase()) {
            Codec.Video.HEVC, "h265" -> MediaFormat.HEVC
            Codec.Video.AV1 -> MediaFormat.AV1
            Codec.Video.H264 -> MediaFormat.H264
            Codec.Video.VP9 -> MediaFormat.VP9
            Codec.Video.VP8 -> MediaFormat.VP8
            Codec.Video.MPEG2VIDEO -> MediaFormat.MPEG2
            "mpeg4" -> MediaFormat.MPEG4
            Codec.Video.VC1 -> MediaFormat.VC1
            else -> null
        }

    private fun audioCodecOf(format: Format): MediaFormat? =
        when (format.sampleMimeType) {
            MimeTypes.AUDIO_E_AC3_JOC -> MediaFormat.DOLBY_ATMOS
            MimeTypes.AUDIO_TRUEHD -> MediaFormat.DOLBY_TRUEHD
            MimeTypes.AUDIO_E_AC3 -> MediaFormat.DOLBY_DIGITAL_PLUS
            MimeTypes.AUDIO_AC3 -> MediaFormat.DOLBY_DIGITAL
            MimeTypes.AUDIO_DTS_X -> MediaFormat.DTS_X
            MimeTypes.AUDIO_DTS_HD -> MediaFormat.DTS_HD
            MimeTypes.AUDIO_DTS, MimeTypes.AUDIO_DTS_EXPRESS -> MediaFormat.DTS
            MimeTypes.AUDIO_AAC -> MediaFormat.AAC
            MimeTypes.AUDIO_MPEG -> MediaFormat.MP3
            MimeTypes.AUDIO_MPEG_L2 -> MediaFormat.MP2
            MimeTypes.AUDIO_FLAC -> MediaFormat.FLAC
            MimeTypes.AUDIO_ALAC -> MediaFormat.ALAC
            MimeTypes.AUDIO_OPUS -> MediaFormat.OPUS
            MimeTypes.AUDIO_VORBIS -> MediaFormat.VORBIS
            MimeTypes.AUDIO_RAW -> MediaFormat.PCM
            else -> null
        }

    private fun audioCodecOf(codec: String?): MediaFormat? =
        when (val name = codec?.lowercase()) {
            Codec.Audio.TRUEHD -> MediaFormat.DOLBY_TRUEHD
            Codec.Audio.EAC3 -> MediaFormat.DOLBY_DIGITAL_PLUS
            Codec.Audio.AC3 -> MediaFormat.DOLBY_DIGITAL
            Codec.Audio.DTS, Codec.Audio.DCA -> MediaFormat.DTS
            Codec.Audio.AAC, Codec.Audio.AAC_LATM -> MediaFormat.AAC
            Codec.Audio.MP3 -> MediaFormat.MP3
            Codec.Audio.MP2 -> MediaFormat.MP2
            Codec.Audio.FLAC -> MediaFormat.FLAC
            Codec.Audio.ALAC -> MediaFormat.ALAC
            Codec.Audio.OPUS -> MediaFormat.OPUS
            Codec.Audio.VORBIS -> MediaFormat.VORBIS
            else -> if (name?.startsWith(Codec.Audio.PCM) == true) MediaFormat.PCM else null
        }

    private fun withProfile(
        codec: MediaFormat?,
        profile: String?,
    ): MediaFormat? =
        when {
            profile == null -> codec
            profile.contains("Atmos", true) -> MediaFormat.DOLBY_ATMOS
            codec != MediaFormat.DTS -> codec
            profile.contains("DTS:X", true) -> MediaFormat.DTS_X
            profile.contains("DTS-HD MA", true) -> MediaFormat.DTS_HD_MA
            profile.contains("DTS-HD", true) -> MediaFormat.DTS_HD
            else -> codec
        }

    /**
     * Software decoders only output the channels, not the objects of Dolby Atmos or DTS:X
     */
    private fun MediaFormat.withoutObjects(playing: MediaFormat?): MediaFormat =
        when (this) {
            MediaFormat.DOLBY_ATMOS -> playing?.takeIf { it != MediaFormat.DOLBY_ATMOS } ?: MediaFormat.DOLBY_DIGITAL_PLUS
            MediaFormat.DTS_X -> MediaFormat.DTS_HD_MA
            else -> this
        }

    private val MediaFormat.family: MediaFormat
        get() =
            when (this) {
                MediaFormat.DTS_X, MediaFormat.DTS_HD_MA, MediaFormat.DTS_HD -> MediaFormat.DTS

                // Only Dolby Digital Plus has its own type for Atmos
                MediaFormat.DOLBY_ATMOS -> MediaFormat.DOLBY_DIGITAL_PLUS

                else -> this
            }

    private fun channelsOf(stream: MediaStream): String? =
        when (val layout = stream.channelLayout?.substringBefore('(')?.trim()) {
            null, "" -> stream.channels?.let { channelsOf(it) }
            "mono" -> "1.0"
            "stereo" -> "2.0"
            else -> layout.replaceFirstChar { it.uppercase() }
        }

    private fun channelsOf(count: Int): String? =
        when (count) {
            1 -> "1.0"
            2 -> "2.0"
            6 -> "5.1"
            7 -> "6.1"
            8 -> "7.1"
            else -> null
        }

    private val CurrentPlayback.isVideoDirect: Boolean
        get() = playMethod != PlayMethod.TRANSCODE || transcodeInfo?.isVideoDirect == true

    private val CurrentPlayback.isAudioDirect: Boolean
        get() = playMethod != PlayMethod.TRANSCODE || transcodeInfo?.isAudioDirect == true

    private val CurrentPlayback.isAudioSoftwareDecoded: Boolean
        get() =
            backend != PlayerBackend.EXO_PLAYER ||
                softwareDecoders.any { audioDecoder?.startsWith(it, ignoreCase = true) == true }

    private val softwareDecoders = listOf("ffmpeg", "c2.android.", "OMX.google.")
}
