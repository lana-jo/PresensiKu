package com.presensiku.app.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ErrorCatalogTest {
    private val codePattern = Regex("ATT_\\d{3}")
    private val forbiddenSubstrings = listOf(
        "stack", "exception", "http", "endpoint", "query", "database", "sql", "null", ".kt",
    )
    private val forbiddenWords = Regex("\\b(post|get|put|delete|class|method)\\b", RegexOption.IGNORE_CASE)

    @Test
    fun `kode error unik dan berformat ATT_xxx`() {
        val codes = ErrorCode.entries.map { it.code }
        assertEquals(codes.size, codes.toSet().size)
        for (code in codes) {
            assertTrue(codePattern.matches(code), "format kode salah: $code")
        }
    }

    @Test
    fun `pesan pengguna selalu terisi`() {
        for (entry in ErrorCode.entries) {
            assertTrue(entry.userMessage.isNotBlank(), "pesan kosong: ${entry.code}")
        }
    }

    @Test
    fun `pesan pengguna tanpa istilah teknis terlarang`() {
        for (entry in ErrorCode.entries) {
            val lower = entry.userMessage.lowercase()
            for (term in forbiddenSubstrings) {
                assertTrue(term !in lower, "istilah '$term' muncul di ${entry.code}")
            }
            assertTrue(
                !forbiddenWords.containsMatchIn(entry.userMessage),
                "nama metode/kelas muncul di ${entry.code}",
            )
        }
    }

    @Test
    fun `pesan pengguna tanpa emoji`() {
        for (entry in ErrorCode.entries) {
            assertTrue(!hasEmoji(entry.userMessage), "emoji muncul di ${entry.code}")
        }
    }

    @Test
    fun `fromCode menemukan kembali kode yang terdaftar`() {
        for (entry in ErrorCode.entries) {
            assertEquals(entry, ErrorCode.fromCode(entry.code))
        }
    }

    private fun hasEmoji(text: String): Boolean =
        text.codePoints().anyMatch { cp ->
            cp in 0x1F000..0x1FAFF || cp in 0x2600..0x27BF || cp in 0x2B00..0x2BFF ||
                cp == 0xFE0F || cp in 0x1F1E6..0x1F1FF
        }
}
