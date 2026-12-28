package app.kanap.ui

import app.kanap.ui.player.chapterStarts
import app.kanap.ui.player.playerTime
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

    @Test
    fun seekBarJoinsChaptersThatAreTooShortToSee() {
        assertEquals(listOf(0f), chapterStarts(emptyList(), 100_000))
        assertEquals(
            listOf(0f, 0.25f, 0.5f),
            chapterStarts(listOf(0, 50_000, 25_000, 50_500, 99_900, 200_000), 100_000),
        )
        assertEquals(listOf(0f), chapterStarts(listOf(0, 10), 0))
    }
}
