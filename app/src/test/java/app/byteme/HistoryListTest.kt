package app.byteme

import app.byteme.history.HistoryList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryListTest {

    @Test
    fun newestFirstAndNoDuplicates() {
        val list = HistoryList().add("a.com").add("b.com").add("A.com")
        assertEquals(listOf("A.com", "b.com"), list.recent)
    }

    @Test
    fun limitedSize() {
        var list = HistoryList()
        repeat(20) { list = list.add("host$it") }
        assertEquals(HistoryList.MAX_RECENT, list.recent.size)
        assertEquals("host19", list.recent.first())
    }

    @Test
    fun favoritesComeFirstAndSurviveClear() {
        val list = HistoryList().add("a").add("b").add("c").toggleFavorite("a")
        assertEquals(listOf("a", "c", "b"), list.ordered)
        val cleared = list.clearRecent()
        assertEquals(listOf("a"), cleared.ordered)
    }

    @Test
    fun removeDropsFavoriteToo() {
        val list = HistoryList().add("a").toggleFavorite("a").remove("a")
        assertTrue(list.ordered.isEmpty())
    }

    @Test
    fun blankIgnored() {
        assertTrue(HistoryList().add("   ").recent.isEmpty())
    }
}
