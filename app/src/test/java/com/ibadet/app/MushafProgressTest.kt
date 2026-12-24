package com.ibadet.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MushafProgressTest {
    @Test fun turkeyEditionUsesTwentyPageJuzAndEndsAtPage604() {
        assertEquals(1..20, MushafProgress.pagesForJuz(1, MushafEdition.TURKEY))
        assertEquals(561..580, MushafProgress.pagesForJuz(29, MushafEdition.TURKEY))
        assertEquals(581..604, MushafProgress.pagesForJuz(30, MushafEdition.TURKEY))
        assertEquals(604, (1..30).sumOf { MushafProgress.pageCount(it, MushafEdition.TURKEY) })
    }

    @Test fun madinahEditionUsesQuranJuzMarkersAndSharedBoundaryPages() {
        assertEquals(1..21, MushafProgress.pagesForJuz(1, MushafEdition.MADINAH))
        assertEquals(22..41, MushafProgress.pagesForJuz(2, MushafEdition.MADINAH))
        assertEquals(42..62, MushafProgress.pagesForJuz(3, MushafEdition.MADINAH))
        assertEquals(62..81, MushafProgress.pagesForJuz(4, MushafEdition.MADINAH))
        assertEquals(102..121, MushafProgress.pagesForJuz(6, MushafEdition.MADINAH))
        assertEquals(121..141, MushafProgress.pagesForJuz(7, MushafEdition.MADINAH))
        assertEquals(182..201, MushafProgress.pagesForJuz(10, MushafEdition.MADINAH))
        assertEquals(201..221, MushafProgress.pagesForJuz(11, MushafEdition.MADINAH))
        assertEquals(482..502, MushafProgress.pagesForJuz(25, MushafEdition.MADINAH))
        assertEquals(502..521, MushafProgress.pagesForJuz(26, MushafEdition.MADINAH))
        assertEquals(582..604, MushafProgress.pagesForJuz(30, MushafEdition.MADINAH))
    }

    @Test fun madinahRangesCoverEveryPageAndOnlyRealBoundaryPagesOverlap() {
        val ranges = (1..30).map { MushafProgress.pagesForJuz(it, MushafEdition.MADINAH) }
        val covered = ranges.flatMap { it.toList() }.toSet()
        assertEquals((1..604).toSet(), covered)
        val sharedBoundaries = ranges.zipWithNext()
            .filter { (current, next) -> current.last == next.first }
            .map { it.first.last }
        assertEquals(listOf(62, 121, 201, 502), sharedBoundaries)
    }

    @Test fun turkeyRangesCoverEveryPageExactlyOnce() {
        val ranges = (1..30).map { MushafProgress.pagesForJuz(it, MushafEdition.TURKEY) }
        val covered = ranges.flatMap { it.toList() }
        assertEquals(604, covered.size)
        assertEquals((1..604).toSet(), covered.toSet())
    }

    @Test fun makkahUsesVerifiedMakkahPaginationInsteadOfInventedRanges() {
        (1..30).forEach { juz ->
            assertEquals(
                MushafProgress.pagesForJuz(juz, MushafEdition.MADINAH),
                MushafProgress.pagesForJuz(juz, MushafEdition.MAKKAH)
            )
        }
    }

    @Test fun aJuzIsNotCompleteUntilEveryPageIncludingBoundaryPageIsMarked() {
        val threeJuzPages = (42..62).filter { it != 62 }.toSet()
        assertFalse(MushafProgress.isJuzComplete(3, MushafEdition.MADINAH, threeJuzPages))
        assertTrue(MushafProgress.isJuzComplete(3, MushafEdition.MADINAH, threeJuzPages + 62))
    }

    @Test fun completingJuzOutOfOrderCountsItImmediately() {
        val progress = mapOf(28 to MushafProgress.pagesForJuz(28, MushafEdition.TURKEY).toSet())
        assertEquals(1, MushafProgress.completedJuzCount(MushafEdition.TURKEY, progress))
        assertTrue(MushafProgress.isJuzComplete(28, MushafEdition.TURKEY, progress[28].orEmpty()))
        assertFalse(MushafProgress.isHatimComplete(MushafEdition.TURKEY, progress))
    }

    @Test fun oneCompletedJuzDoesNotCompleteTheWholeHatim() {
        val progress = mapOf(1 to MushafProgress.pagesForJuz(1, MushafEdition.TURKEY).toSet())
        assertEquals(1, MushafProgress.completedJuzCount(MushafEdition.TURKEY, progress))
        assertFalse(MushafProgress.isHatimComplete(MushafEdition.TURKEY, progress))
    }

    @Test fun editionStorageFallsBackSafely() {
        assertEquals(MushafEdition.TURKEY, MushafEdition.fromStorage(null))
        assertEquals(MushafEdition.MAKKAH, MushafEdition.fromStorage("MAKKAH"))
    }
}
