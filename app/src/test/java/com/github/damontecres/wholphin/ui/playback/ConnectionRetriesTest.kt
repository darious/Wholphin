package com.github.damontecres.wholphin.ui.playback

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

class ConnectionRetriesTest {
    @Test
    fun `starts over after playing for a while`() {
        val time = TestTimeSource()
        val retries = ConnectionRetries(time)

        repeat(ConnectionRetries.MAX_RETRIES) { assertTrue(retries.tryAgain()) }
        assertFalse(retries.tryAgain())

        time += ConnectionRetries.RESET_AFTER + 1.seconds
        assertTrue(retries.tryAgain())
    }
}
