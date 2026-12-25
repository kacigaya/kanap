package app.kanap.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerControlsTest {
    @Test
    fun shortVideosHaveNoHours() {
        assertEquals("0:05", playerTime(5_999, 600_000))
        assertEquals("10:00", playerTime(600_000, 600_000))
    }

    @Test
    fun longVideosKeepHoursFromTheStart() {
        assertEquals("0:47:12", playerTime(2_832_000, 7_080_000))
        assertEquals("1:58:00", playerTime(7_080_000, 7_080_000))
    }
}
