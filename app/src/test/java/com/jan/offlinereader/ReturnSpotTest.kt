package com.jan.offlinereader

import org.junit.Assert.*
import org.junit.Test

class ReturnSpotTest {
    private fun at(index: Int, offset: Int = 0, book: String = "b") = ReadingPosition(book, index, offset, index / 100f)

    @Test fun aJumpOffersThePlaceItLeft() {
        val spot = afterJump(null, at(34, 87), "EPUB", 70, 0)
        assertEquals(ReturnSpot("b", 34, 87, .34f, 70), spot)
        assertEquals("Back to where you were (34%)", returnLabel(spot!!, "EPUB"))
        assertEquals("Back to page 35", returnLabel(spot, "PDF"))
    }

    @Test fun aJumpToTheSameSpotOffersNothing() {
        assertNull(afterJump(null, at(34, 5), "EPUB", 34, 0))
        assertNotNull(afterJump(null, at(34, 400), "EPUB", 34, 0))
    }

    @Test fun searchingAroundKeepsTheFirstPlace() {
        val first = afterJump(null, at(34, 87), "EPUB", 70, 0)
        val second = afterJump(first, at(72), "EPUB", 10, 0)
        assertEquals(ReturnSpot("b", 34, 87, .34f, 10), second)
        assertNull(afterJump(second, at(10), "EPUB", 34, 80))
    }

    @Test fun aJumpAfterReadingOnOffersTheNewPlace() {
        val first = afterJump(null, at(5), "EPUB", 40, 0)
        assertEquals(60, afterJump(first, at(60), "EPUB", 90, 0)!!.index)
        // Pages are longer than passages, so two pages on already counts as reading.
        val page = afterJump(null, at(5), "PDF", 40, 0)
        assertEquals(5, afterJump(page, at(41), "PDF", 90, 0)!!.index)
        assertEquals(42, afterJump(page, at(42), "PDF", 90, 0)!!.index)
    }

    @Test fun anotherBooksPlaceIsNeverOffered() {
        val other = afterJump(null, at(5, book = "a"), "EPUB", 40, 0)
        assertEquals(ReturnSpot("b", 40, 0, .4f, 90), afterJump(other, at(40), "EPUB", 90, 0))
    }

    @Test fun deletedBookmarksKeepTheirRowOnce() {
        val marks = listOf(10, 20, 30).mapIndexed { i, p -> Bookmark(id = i + 1L, bookId = "b", position = p, offset = 0, label = "$p") }
        assertEquals(marks, bookmarkRows(marks - marks[1], listOf(marks[1])))
        assertEquals(marks, bookmarkRows(marks, listOf(marks[1])))
    }
}
