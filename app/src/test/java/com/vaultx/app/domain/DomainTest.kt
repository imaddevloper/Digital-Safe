package com.vaultx.app.domain

import com.vaultx.app.core.security.*
import com.vaultx.app.data.local.VaultPayloadCodec
import com.vaultx.app.domain.model.*
import com.vaultx.app.domain.usecase.*
import org.junit.Assert.*
import org.junit.Test

class DomainTest {
    private fun e(id: String, pw: String, updated: Long = 0) = LoginEntry(id = id, title = id, password = pw, createdAt = 0, updatedAt = updated)

    @Test fun passwordPolicy() {
        assertEquals(PasswordIssue.EMPTY, PasswordPolicy.validate(""))
        assertEquals(PasswordIssue.TOO_SHORT, PasswordPolicy.validate("short"))
        assertNull(PasswordPolicy.validate("longenough"))
        assertNull(PasswordPolicy.validate("كلمة مرور عربية طويلة")) // Unicode allowed
        assertTrue(PasswordPolicy.matches("caf\u00e9", "cafe\u0301"))
        assertFalse(PasswordPolicy.matches("abc", "abc "))
    }

    @Test fun strength() {
        assertEquals(Strength.VERY_WEAK, PasswordStrength.estimate("password"))
        assertTrue(PasswordStrength.estimate("aaaaaaaaaaaa") <= Strength.WEAK)
        assertTrue(PasswordStrength.estimate("correct horse battery staple") >= Strength.STRONG)
        assertTrue(PasswordStrength.estimate("k9#Qv!2mZp@7xLw4Rt") >= Strength.STRONG)
    }

    @Test fun generator_respectsOptions() {
        repeat(200) {
            val p = PasswordGenerator.generate(GeneratorOptions(length = 12, excludeAmbiguous = true))
            assertEquals(12, p.length)
            assertTrue(p.any { it.isLowerCase() } && p.any { it.isUpperCase() } && p.any { it.isDigit() } && p.any { !it.isLetterOrDigit() })
            assertTrue(p.none { it in "O0oIl1|" })
        }
        assertTrue(PasswordGenerator.generate(GeneratorOptions(length = 30, upper = false, symbols = false, digits = false)).all { it in 'a'..'z' })
        assertThrows(IllegalArgumentException::class.java) {
            PasswordGenerator.generate(GeneratorOptions(lower = false, upper = false, digits = false, symbols = false))
        }
        assertThrows(IllegalArgumentException::class.java) { PasswordGenerator.generate(GeneratorOptions(length = 3)) }
    }

    @Test fun generator_roughlyUniform() {
        val counts = IntArray(10)
        repeat(20000) { counts[PasswordGenerator.generate(GeneratorOptions(length = 8, lower = false, upper = false, symbols = false)).first().digitToInt()]++ }
        assertTrue(counts.all { it in 1500..2500 })
    }

    @Test fun audit() {
        val now = 400L * 24 * 3600 * 1000
        val r = SecurityAudit.run(listOf(e("a", "same-pass-1"), e("b", "same-pass-1"), e("c", ""), e("d", "123456", now), e("f", "Zq8#vL2!mXp9@w", now)), now)
        assertEquals(1, r.missingPassword.size)
        assertEquals(1, r.reused.size); assertEquals(2, r.reused[0].size)
        assertTrue(r.weak.any { it.id == "d" })
        assertEquals(2, r.old.size) // a,b are > 180 days old
        assertFalse(r.isClean)
    }

    @Test fun payloadCodec_roundTrip() {
        val p = VaultPayload(profile = Profile("سارة", "علي"), entries = listOf(
            LoginEntry("1", "Instagram", "IG", "u", "a@b.c", "p\"w\\", "https://x.y", "social", "ملاحظة\nline2", true, 1, 2, 3),
            e("2", "x"),
        ))
        assertEquals(p, VaultPayloadCodec.decode(VaultPayloadCodec.encode(p)))
        assertThrows(VaultFormatException::class.java) { VaultPayloadCodec.decode("not json".toByteArray()) }
    }

    @Test fun payloadCodec_migratesSchemaV1ToV2_andRejectsFutureSchema() {
        val v1Json = """
            {"schema":1,"profile":{"first":"Ali","surname":"Hassan"},"entries":[
              {"id":"e1","title":"Google","user":"ali","pw":"secret","cat":"email","fav":true,"created":10,"updated":20}
            ]}
        """.trimIndent().toByteArray(Charsets.UTF_8)
        val decoded = VaultPayloadCodec.decode(v1Json)
        assertEquals(VaultPayload.CURRENT_SCHEMA, decoded.schemaVersion)
        assertEquals("Ali", decoded.profile?.firstName)
        assertEquals("e1", decoded.entries.single().id)
        assertNull(decoded.entries.single().deletedAt)
        assertTrue(decoded.notes.isEmpty())
        assertTrue(decoded.customCategories.isEmpty())

        val futureJson = """{"schema":99,"entries":[]}""".toByteArray(Charsets.UTF_8)
        val ex = assertThrows(VaultFormatException::class.java) { VaultPayloadCodec.decode(futureJson) }
        assertEquals(VaultFormatException.Kind.UNSUPPORTED, ex.kind)
    }
}
