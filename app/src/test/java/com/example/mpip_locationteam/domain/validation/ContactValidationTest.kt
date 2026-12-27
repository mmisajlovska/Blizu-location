package com.example.mpip_locationteam.domain.validation

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ContactValidationTest {

    @Test
    fun `valid emails pass`() {
        assertNull(validateEmail("user@example.com"))
        assertNull(validateEmail("  ana.petrovska+blizu@finki.ukim.mk  "))
        assertNull(validateEmail("caretaker_1@sub.domain.org"))
    }

    @Test
    fun `invalid emails fail`() {
        assertNotNull(validateEmail(""))
        assertNotNull(validateEmail("not-an-email"))
        assertNotNull(validateEmail("user@"))
        assertNotNull(validateEmail("@example.com"))
        assertNotNull(validateEmail("user@domain"))
        assertNotNull(validateEmail("user@domain.c"))
        assertNotNull(validateEmail("user..name@example.com"))
        assertNotNull(validateEmail(".user@example.com"))
        assertNotNull(validateEmail("user.@example.com"))
        assertNotNull(validateEmail("user@-example.com"))
        assertNotNull(validateEmail("user@example-.com"))
        assertNotNull(validateEmail("user name@example.com"))
    }

    @Test
    fun `valid North Macedonia mobile numbers pass`() {
        assertNull(validateMacedonianPhone("070123456"))
        assertNull(validateMacedonianPhone("071 123 456"))
        assertNull(validateMacedonianPhone("075-123-456"))
        assertNull(validateMacedonianPhone("(078) 123 456"))
        assertNull(validateMacedonianPhone("+38970123456"))
        assertNull(validateMacedonianPhone("+389 72 987 654"))
        assertNull(validateMacedonianPhone("00389 77 111 222"))
    }

    @Test
    fun `valid North Macedonia landline numbers pass`() {
        assertNull(validateMacedonianPhone("02 311 2233"))
        assertNull(validateMacedonianPhone("+389 2 311 2233"))
        assertNull(validateMacedonianPhone("031 411 222"))
        assertNull(validateMacedonianPhone("047 222 333"))
        assertNull(validateMacedonianPhone("+389 46 250 100"))
    }

    @Test
    fun `invalid North Macedonia phone numbers fail`() {
        assertNotNull(validateMacedonianPhone("", required = true))
        assertNotNull(validateMacedonianPhone("07012345"))        // too short (8 digits)
        assertNotNull(validateMacedonianPhone("0701234567"))      // too long (10 digits)
        assertNotNull(validateMacedonianPhone("+389070123456"))   // extra trunk 0 after +389
        assertNotNull(validateMacedonianPhone("+38170123456"))    // wrong country code
        assertNotNull(validateMacedonianPhone("080123456"))       // invalid prefix
        assertNotNull(validateMacedonianPhone("039123456"))       // invalid eastern area code
        assertNotNull(validateMacedonianPhone("070abc456"))       // letters
    }

    @Test
    fun `blank phone passes when optional`() {
        assertNull(validateMacedonianPhone("", required = false))
        assertNull(validateMacedonianPhone("   ", required = false))
    }
}
