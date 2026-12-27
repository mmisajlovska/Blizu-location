package com.example.mpip_locationteam.domain.validation

private val EMAIL_REGEX = Regex(
    "^[A-Za-z0-9+_.-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$"
)

private val MK_PHONE_REGEX = Regex(
    "^(?:0|\\+389|00389)(?:7[0-9]|2[0-9]|3[1-4]|4[2-8])[0-9]{6}$"
)

private val ALLOWED_PHONE_SEPARATORS = Regex("[\\s\\-()]")

fun validateEmail(rawEmail: String): String? {
    val email = rawEmail.trim()
    if (email.isBlank()) return "Email address is required."
    if (email.contains("..")) return "Enter a valid email address."

    val atIndex = email.indexOf('@')
    if (atIndex <= 0 || atIndex != email.lastIndexOf('@')) {
        return "Enter a valid email address."
    }

    val localPart = email.substring(0, atIndex)
    val domainPart = email.substring(atIndex + 1)

    if (localPart.startsWith('.') || localPart.endsWith('.')) {
        return "Enter a valid email address."
    }
    if (domainPart.split('.').any { it.isEmpty() || it.startsWith('-') || it.endsWith('-') }) {
        return "Enter a valid email address."
    }

    return if (EMAIL_REGEX.matches(email)) null else "Enter a valid email address."
}

fun validateMacedonianPhone(rawPhone: String, required: Boolean = true): String? {
    val trimmed = rawPhone.trim()
    if (trimmed.isBlank()) {
        return if (required) "Phone number is required." else null
    }

    val compact = trimmed.replace(ALLOWED_PHONE_SEPARATORS, "")
    return if (MK_PHONE_REGEX.matches(compact)) {
        null
    } else {
        "Enter a valid North Macedonia phone number (e.g. 070 123 456 or +389 70 123 456)."
    }
}
