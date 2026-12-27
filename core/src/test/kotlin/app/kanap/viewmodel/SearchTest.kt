package app.kanap.viewmodel

import app.kanap.preview.dummyMovie
import org.junit.Assert.assertEquals
import org.junit.Test

class SearchTest {
    @Test
    fun recentTitlesAreUniqueAndLimited() {
        assertEquals(listOf("B", "A"), listOf("A", "B").withRecent("B"))
        assertEquals(
            listOf("F", "A", "B", "C", "D"),
            listOf("A", "B", "C", "D", "E").withRecent("F"),
        )
    }

    @Test
    fun theBestMatchComesFirst() {
        val names = listOf("Hydra", "The Dragon", "Dracula", "Dr")
        val items = names.map { dummyMovie.copy(name = it) }
        assertEquals(
            listOf("Dr", "Dracula", "The Dragon", "Hydra"),
            items.bestMatchFirst("dr ").map { it.name },
        )
    }
}
