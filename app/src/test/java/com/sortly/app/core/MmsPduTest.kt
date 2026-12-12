package com.sortly.app.core

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

class MmsPduTest {
    private fun bytes(vararg parts: Any): ByteArray {
        val out = ByteArrayOutputStream()
        for (p in parts) when (p) {
            is Int -> out.write(p)
            is String -> { out.write(p.toByteArray()); out.write(0) }
            is ByteArray -> out.write(p)
            else -> error("bad part")
        }
        return out.toByteArray()
    }

    @Test fun parsesNotification() {
        val addr = "+919830012345/TYPE=PLMN"
        val pdu = bytes(
            0x8C, 0x82, 0x98, "T123", 0x8D, 0x92,
            0x89, addr.length + 2, 0x80, addr,
            0x8A, 0x80,
            0x8E, 0x02, 0x04, 0x00,
            0x88, 0x05, 0x81, 0x03, 0x02, 0xA3, 0x00,
            0x83, "http://mms.example/abc",
        )
        val n = MmsPdu.parseNotification(pdu)
        assertNotNull(n)
        assertEquals("T123", n!!.transactionId)
        assertEquals("http://mms.example/abc", n.contentLocation)
        assertEquals("+919830012345", n.from)
        assertEquals(1024L, n.size)
    }

    @Test fun rejectsNonNotification() {
        val pdu = bytes(0x8C, 0x84, 0x98, "T1")
        assertNull(MmsPdu.parseNotification(pdu))
        assertEquals(MmsPdu.TYPE_RETRIEVE_CONF, MmsPdu.messageType(pdu))
    }

    @Test fun parsesRetrieveConfWithTextAndImage() {
        val addr = "+919830012345/TYPE=PLMN"
        val photo = byteArrayOf(1, 2, 3, 4, 5)
        val text = "Hello there".toByteArray()
        val textHeaders = bytes(0x83, 0xC0, 0x22, "<t0>")
        val imgHeaders = bytes(0x9E, 0x8E, "pic.jpg", 0xC0, 0x22, "<p0>")
        val pdu = bytes(
            0x8C, 0x84, 0x98, "T9", 0x8D, 0x90,
            0x85, 0x04, 0x65, 0x00, 0x00, 0x00,
            0x89, addr.length + 2, 0x80, addr,
            0x96, "Lunch pic",
            0x84, 0xB3,
            2,
            textHeaders.size, text.size, textHeaders, text,
            imgHeaders.size, photo.size, imgHeaders, photo,
        )
        val m = MmsPdu.parseMessage(pdu)
        assertNotNull(m)
        assertEquals("+919830012345", m!!.from)
        assertEquals("Lunch pic", m.subject)
        assertEquals(0x65000000L, m.dateSeconds)
        assertEquals(2, m.parts.size)
        assertEquals("Hello there", m.text)
        assertEquals(1, m.media.size)
        assertEquals("image/jpeg", m.media[0].contentType)
        assertEquals("pic.jpg", m.media[0].contentLocation)
        assertEquals("p0", m.media[0].contentId)
        assertArrayEquals(photo, m.media[0].data)
    }

    @Test fun textPartHonoursCharset() {
        val text = "caf\u00e9".toByteArray(Charsets.ISO_8859_1)
        val headers = bytes(0x03, 0x83, 0x81, 0x84)
        val ct = bytes(0x03, 0x83, 0x81, 0x84)
        val pdu = bytes(0x8C, 0x84, 0x98, "T", 0x84, 0xA3, 1, ct.size, text.size, ct, text)
        assertEquals(headers.size, ct.size)
        assertEquals("caf\u00e9", MmsPdu.parseMessage(pdu)!!.text)
    }

    @Test fun builtSendReqParsesBack() {
        val photo = ByteArray(300) { (it % 251).toByte() }
        val pdu = MmsPdu.buildSendReq("+919830012345", "tx1", "See this", photo, "image/jpeg")
        assertEquals(MmsPdu.TYPE_SEND_REQ, MmsPdu.messageType(pdu))
        val m = MmsPdu.parseMessage(pdu)
        assertNotNull(m)
        assertEquals(listOf("+919830012345"), m!!.to)
        assertEquals("See this", m.text)
        assertEquals(1, m.media.size)
        assertEquals("image/jpeg", m.media[0].contentType)
        assertArrayEquals(photo, m.media[0].data)
        assertTrue(m.parts.any { it.isSmil })
    }

    @Test fun textOnlySendReq() {
        val m = MmsPdu.parseMessage(MmsPdu.buildSendReq("+911234567890", "tx2", "just words", null, null))!!
        assertEquals("just words", m.text)
        assertTrue(m.media.isEmpty())
    }

    @Test fun garbageDoesNotThrow() {
        assertNull(MmsPdu.parseNotification(byteArrayOf(1, 2, 3)))
        assertNull(MmsPdu.parseMessage(ByteArray(0)))
    }
}
