package com.sortly.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BackupCodecTest {
    private val tricky = BackupMessage(
        address = "AX-HDFCBK",
        body = "Line one\nLine\ttwo with tab\r\nback\\slash and \u20B91,240 \uD83D\uDE00",
        date = 1_765_500_000_000L,
        type = 1,
        read = true,
    )

    @Test fun roundTripKeepsEveryField() {
        val data = BackupData(
            messages = listOf(tricky, BackupMessage("+919830012345", "Reached office", 1_765_500_100_000L, 2, false)),
            overrides = mapOf("AX-HDFCBK" to "TRANSACTIONS", "+919000011122" to "SPAM"),
        )
        assertEquals(data, BackupCodec.decode(BackupCodec.encode(data)))
    }

    @Test fun emptyBackupRoundTrips() {
        val data = BackupData(emptyList(), emptyMap())
        assertEquals(data, BackupCodec.decode(BackupCodec.encode(data)))
    }

    @Test fun encodedMessageStaysOnOneLine() {
        val lines = BackupCodec.encode(BackupData(listOf(tricky), emptyMap())).split('\n')
        assertEquals(2, lines.size)
    }

    @Test fun rejectsFilesThatAreNotBackups() {
        assertNull(BackupCodec.decode("hello world"))
        assertNull(BackupCodec.decode(""))
    }

    @Test fun skipsMalformedLines() {
        val text = "SORTLY-BACKUP\t1\nM\tonly\tthree\nM\tAX-X\tnotanumber\t1\t1\tbody\nO\tAX-X\tOFFERS"
        val data = BackupCodec.decode(text)!!
        assertEquals(emptyList<BackupMessage>(), data.messages)
        assertEquals(mapOf("AX-X" to "OFFERS"), data.overrides)
    }
}
