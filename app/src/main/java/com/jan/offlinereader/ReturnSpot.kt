package com.jan.offlinereader

import java.io.Serializable
import kotlin.math.abs

/** The place a reader was at before a jump, so a stray tap can be taken back. */
internal data class ReturnSpot(val bookId: String, val index: Int, val offset: Int, val progress: Float,
    /** Where the last jump ended, to tell a glance around from reading on. */
    val landed: Int) : Serializable {

    /** True until the reader has clearly read on from where the jump ended. */
    fun isNearLanding(current: Int, format: String): Boolean =
        abs(current - landed) <= if (format == "PDF") 1 else 8
}

/**
 * The place to offer after a jump, or null if the jump went nowhere. Several jumps in a row, such as
 * dragging the slider around to find the page again, keep offering the place where reading stopped.
 */
internal fun afterJump(previous: ReturnSpot?, from: ReadingPosition, format: String,
    toIndex: Int, toOffset: Int): ReturnSpot? {
    val lookingAround = previous != null && previous.bookId == from.bookId && previous.isNearLanding(from.index, format)
    val spot = if (lookingAround) previous!!.copy(landed = toIndex)
        else ReturnSpot(from.bookId, from.index, from.offset, from.progress, toIndex)
    return spot.takeUnless { it.index == toIndex && abs(it.offset - toOffset) < 20 }
}

internal fun returnLabel(spot: ReturnSpot, format: String): String =
    if (format == "PDF") "Back to page ${spot.index + 1}"
    else "Back to where you were (${(spot.progress.coerceIn(0f, 1f) * 100).toInt()}%)"

/** Saved and just-deleted bookmarks in reading order; a deleted one keeps its row so it can be put back. */
internal fun bookmarkRows(saved: List<Bookmark>, deleted: List<Bookmark>): List<Bookmark> {
    val gone = deleted.mapTo(mutableSetOf()) { it.id }
    // During a delete or an undo a bookmark can briefly be in both lists; it must only show once.
    return (saved.filter { it.id !in gone } + deleted).sortedWith(compareBy({ it.position }, { it.offset }, { it.id }))
}
