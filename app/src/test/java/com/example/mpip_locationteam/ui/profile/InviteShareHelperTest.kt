package com.example.mpip_locationteam.ui.profile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InviteShareHelperTest {

    @Test
    fun `buildInviteQrPayload uppercases and trims code`() {
        assertEquals("blizu://invite/AB12CD", buildInviteQrPayload(" ab12cd "))
    }

    @Test
    fun `parseInviteCodeFromQr extracts code from blizu uri`() {
        assertEquals("AB12CD", parseInviteCodeFromQr("blizu://invite/ab12cd"))
    }

    @Test
    fun `parseInviteCodeFromQr accepts plain 6-char code`() {
        assertEquals("ZX98QP", parseInviteCodeFromQr(" zx98qp "))
    }

    @Test
    fun `parseInviteCodeFromQr handles uppercase scheme`() {
        assertEquals("AB12CD", parseInviteCodeFromQr("BLIZU://INVITE/AB12CD"))
    }

    @Test
    fun `parseInviteCodeFromQr rejects invalid values`() {
        assertNull(parseInviteCodeFromQr(null))
        assertNull(parseInviteCodeFromQr(""))
        assertNull(parseInviteCodeFromQr("blizu://invite/12345"))
        assertNull(parseInviteCodeFromQr("blizu://invite/AB12CD3"))
        assertNull(parseInviteCodeFromQr("https://example.com/invite/AB12CD"))
        assertNull(parseInviteCodeFromQr("AB12-D"))
    }

    @Test
    fun `buildInviteShareText includes elderly name and code`() {
        val message = buildInviteShareText("Ana", "ab12cd")
        assertTrue(message.contains("Ana"))
        assertTrue(message.contains("AB12CD"))
    }
}
