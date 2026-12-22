package com.ibadet.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeletedNoteRetentionTest {
    @Test
    fun multipleDeletedNotesRemainAvailableWithinSevenDays() {
        val now = 1_800_000_000_000L
        val first = encodeDeletedNote(now - 1_000L, "100|İlk not")
        val second = encodeDeletedNote(now - 2_000L, "200|İkinci not")

        val retained = pruneDeletedNoteRecords(setOf(first, second), now)

        assertEquals(setOf(first, second), retained)
        assertEquals("100|İlk not", deletedNoteEntry(first))
        assertEquals("200|İkinci not", deletedNoteEntry(second))
    }

    @Test
    fun historyUndoRefusesToOverwriteAChangedTrackingRecord() {
        assertEquals(false, historyUndoRestoredState(true, "Tamamlandı"))
        assertEquals(true, historyUndoRestoredState(false, "İşaret kaldırıldı"))
        assertEquals(null, historyUndoRestoredState(false, "Tamamlandı"))
        assertEquals(null, historyUndoRestoredState(true, "İşaret kaldırıldı"))
        assertEquals(null, historyUndoRestoredState(true, "Bilinmeyen işlem"))
    }

    @Test
    fun expiredMalformedAndFutureDatedNotesAreDiscarded() {
        val now = 1_800_000_000_000L
        val valid = encodeDeletedNote(now - DELETED_NOTE_RETENTION_MS + 1L, "1|Geçerli")
        val expired = encodeDeletedNote(now - DELETED_NOTE_RETENTION_MS - 1L, "2|Süresi dolmuş")
        val future = encodeDeletedNote(now + 1L, "3|Gelecek")
        val malformed = "zaman|bozuk kayıt"

        assertEquals(setOf(valid), pruneDeletedNoteRecords(setOf(valid, expired, future, malformed), now))
        assertTrue(pruneDeletedNoteRecords(emptySet(), now).isEmpty())
    }
}
