package com.github.damontecres.wholphin.ui.playback

import androidx.annotation.OptIn
import androidx.media3.common.PlaybackException
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

internal val CONNECTION_RETRY_DELAY = 2.seconds

/**
 * Limits how often playback is retried after losing the connection to the server
 */
internal class ConnectionRetries(
    private val timeSource: TimeSource = TimeSource.Monotonic,
) {
    private var count = 0
    private var last: TimeMark? = null

    /**
     * Whether to try again now, starting over if it has been a while since the last problem
     */
    fun tryAgain(): Boolean {
        if (last?.let { it.elapsedNow() > RESET_AFTER } == true) {
            count = 0
        }
        last = timeSource.markNow()
        return count++ < MAX_RETRIES
    }

    companion object {
        const val MAX_RETRIES = 3
        val RESET_AFTER = 2.minutes
    }
}

/**
 * Whether playback failed because the server couldn't be reached, rather than due to the file or this device
 */
@get:OptIn(UnstableApi::class)
internal val PlaybackException.isConnectionProblem: Boolean
    get() =
        when (errorCode) {
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
            -> {
                true
            }

            // Such as from a reverse proxy while the server is restarting
            PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS -> {
                generateSequence<Throwable>(this) { it.cause }
                    .filterIsInstance<HttpDataSource.InvalidResponseCodeException>()
                    .any { it.responseCode in 502..504 }
            }

            else -> {
                false
            }
        }
