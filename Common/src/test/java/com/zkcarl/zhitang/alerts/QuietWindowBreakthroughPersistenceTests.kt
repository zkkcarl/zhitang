package com.zkcarl.zhitang.alerts

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import com.zkcarl.zhitang.Applic

/**
 * After a process kill the in-memory episode maps are empty. The breakthrough
 * check still has to see the silenced hypo that was written to prefs.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = AlertVolumeTestApplication::class)
class QuietWindowBreakthroughPersistenceTests {
    private val kind = AlertType.VERY_LOW.id

    @Before
    fun prepare() {
        Applic.app = RuntimeEnvironment.getApplication() as AlertVolumeTestApplication
        Applic.app.getSharedPreferences("com.zkcarl.zhitang.alerts", Context.MODE_PRIVATE)
            .edit().clear().commit()
        Applic.app.getSharedPreferences("com.zkcarl.zhitang.snooze", Context.MODE_PRIVATE)
            .edit().clear().commit()
        QuietWindow.clearSilencedEpisode(kind)
        AlertStateTracker.resetState(AlertType.VERY_LOW)
    }

    @Test
    fun breakthroughRestoresASilencedHypoWhenTheEpisodeTrackerIsEmpty() {
        val now = System.currentTimeMillis()
        val since = now - 10 * 60_000L
        val prefs = Applic.app.getSharedPreferences("com.zkcarl.zhitang.alerts", Context.MODE_PRIVATE)
        prefs.edit()
            .putLong("quiet_window_until_ms", now + 60 * 60_000L)
            .putLong("quiet_window_silenced_since_$kind", since)
            .putLong("quiet_window_silenced_last_$kind", now - 60_000L)
            .commit()

        assertTrue(!AlertStateTracker.isEpisodeActive(AlertType.VERY_LOW))
        try {
            QuietWindow.breakThroughIfStillActive(kind)
        } catch (_: UnsatisfiedLinkError) {
            // Delivery reaches Notify, whose class init loads the native library.
            // Getting that far is the decision this test is checking.
        }

        val field = QuietWindow::class.java.getDeclaredField("silencedEpisodes").apply { isAccessible = true }
        val tracker = field.get(QuietWindow) as SilencedEpisodeTracker
        assertTrue(tracker.has(kind))
        assertEquals(since, prefs.getLong("quiet_window_silenced_since_$kind", 0L))
    }

    @Test
    fun aDismissedHypoDoesNotBreakThroughAfterItsSilencedRecordWasCleared() {
        val now = System.currentTimeMillis()
        val prefs = Applic.app.getSharedPreferences("com.zkcarl.zhitang.alerts", Context.MODE_PRIVATE)
        prefs.edit()
            .putLong("quiet_window_until_ms", now + 60 * 60_000L)
            .commit()

        QuietWindow.breakThroughIfStillActive(kind)

        assertEquals(0L, prefs.getLong("quiet_window_silenced_last_$kind", 0L))
    }
}
