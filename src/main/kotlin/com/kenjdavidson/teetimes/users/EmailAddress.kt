package com.kenjdavidson.teetimes.users

import java.util.Locale

private val EMAIL = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

fun normalizeEmail(email: String): String = email.trim().lowercase(Locale.ROOT)

fun isValidEmail(email: String): Boolean = email.length <= 254 && EMAIL.matches(email)
