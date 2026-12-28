package app.kanap.ui.player

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toRect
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
    fun paneFitsThePictureWithoutItsSideBars() {
        val picture = IntRect(100, 0, 740, 360)
        val pane = PlayerPane(area = Rect(20f, 10f, 520f, 190f), picture = picture, end = 0.dp)

        assertEquals(picture.toRect(), pane.pictureAt(0f))
        assertEquals(Rect(110f, 10f, 430f, 190f), pane.pictureAt(1f))
    }

    @Test
    fun mpvPictureLeavesOutTheBarsThatMpvDraws() {
        val view = IntRect(0, 0, 2400, 1080)

        assertEquals(IntRect(240, 0, 2160, 1080), view.fit(IntSize(1920, 1080)))
        assertEquals(IntRect(0, 40, 2400, 1040), view.fit(IntSize(1200, 500)))
        assertEquals(view, view.fit(IntSize.Zero))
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
