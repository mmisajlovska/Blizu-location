package com.example.mpip_locationteam.data.link

import com.example.mpip_locationteam.domain.model.PairInvite
import org.junit.Assert.assertTrue
import org.junit.Test

class CareLinkValidationTest {

    private val now = 1_000_000L

    @Test
    fun `null invite returns invalid`() {
        val result = validateInviteForRedemption(null, "caretaker1", now, alreadyLinked = false)
        assertTrue(result is InviteValidationResult.Invalid)
    }

    @Test
    fun `used invite returns invalid`() {
        val invite = PairInvite("AB12CD", "elderly1", "Ana", expiresAtMillis = now + 10_000, used = true)
        val result = validateInviteForRedemption(invite, "caretaker1", now, alreadyLinked = false)
        assertTrue(result is InviteValidationResult.Invalid)
    }

    @Test
    fun `expired invite returns invalid`() {
        val invite = PairInvite("AB12CD", "elderly1", "Ana", expiresAtMillis = now - 1, used = false)
        val result = validateInviteForRedemption(invite, "caretaker1", now, alreadyLinked = false)
        assertTrue(result is InviteValidationResult.Invalid)
    }

    @Test
    fun `already linked returns invalid`() {
        val invite = PairInvite("AB12CD", "elderly1", "Ana", expiresAtMillis = now + 10_000, used = false)
        val result = validateInviteForRedemption(invite, "caretaker1", now, alreadyLinked = true)
        assertTrue(result is InviteValidationResult.Invalid)
    }

    @Test
    fun `valid unused non-expired invite returns valid`() {
        val invite = PairInvite("AB12CD", "elderly1", "Ana", expiresAtMillis = now + 10_000, used = false)
        val result = validateInviteForRedemption(invite, "caretaker1", now, alreadyLinked = false)
        assertTrue(result is InviteValidationResult.Valid)
    }
}
