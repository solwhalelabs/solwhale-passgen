package com.solwhalelabs.passgen

import com.solwhalelabs.passgen.core.EntropyMath
import com.solwhalelabs.passgen.core.PassphraseGenerator
import com.solwhalelabs.passgen.core.PassphraseOptions
import com.solwhalelabs.passgen.core.PasswordGenerator
import com.solwhalelabs.passgen.core.PasswordOptions
import com.solwhalelabs.passgen.core.Separator
import com.solwhalelabs.passgen.core.TokenGenerator
import com.solwhalelabs.passgen.core.TokenKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs
import kotlin.math.log2

class PassGenUnitTest {

    val passwords = PasswordGenerator()
    val tokens = TokenGenerator()

    fun wordlistFile(): File {
        val candidates = listOf(File("src/main/assets/wordlist.txt"), File("app/src/main/assets/wordlist.txt"))
        return candidates.first { it.exists() }
    }

    fun words(): List<String> = PassphraseGenerator.parseWordlist(wordlistFile().readText())

    fun projectRoot(): File {
        var dir = File(".").absoluteFile
        while (dir.parentFile != null && !File(dir, "settings.gradle.kts").exists()) dir = dir.parentFile
        return dir
    }

    // ---------- Password ----------

    @Test
    fun passwordLength_respectsBounds8To128() {
        assertEquals(8, PasswordGenerator.clampLength(1))
        assertEquals(128, PasswordGenerator.clampLength(500))
        for (len in 8..128) {
            assertEquals(len, passwords.generate(PasswordOptions(length = len)).length)
        }
        assertEquals(8, passwords.generate(PasswordOptions(length = 2)).length)
        assertEquals(128, passwords.generate(PasswordOptions(length = 999)).length)
        assertEquals(20, PasswordGenerator.DEFAULT_LENGTH)
    }

    @Test
    fun password_includesAtLeastOneCharFromEachEnabledSet() {
        repeat(300) {
            val p = passwords.generate(PasswordOptions(length = 8))
            assertTrue(p.any { it in PasswordGenerator.UPPERCASE })
            assertTrue(p.any { it in PasswordGenerator.LOWERCASE })
            assertTrue(p.any { it in PasswordGenerator.DIGITS })
            assertTrue(p.any { it in PasswordGenerator.SYMBOLS })
        }
        repeat(200) {
            val p = passwords.generate(PasswordOptions(length = 12, symbols = false, digits = false))
            assertTrue(p.all { it in PasswordGenerator.UPPERCASE || it in PasswordGenerator.LOWERCASE })
            assertTrue(p.any { it in PasswordGenerator.UPPERCASE })
            assertTrue(p.any { it in PasswordGenerator.LOWERCASE })
        }
        repeat(100) {
            val p = passwords.generate(PasswordOptions(length = 16, uppercase = false, lowercase = false, symbols = false))
            assertTrue(p.all { it in PasswordGenerator.DIGITS })
        }
    }

    @Test
    fun password_excludesAmbiguousCharacters() {
        val opts = PasswordOptions(length = 64, excludeAmbiguous = true)
        repeat(200) {
            val p = passwords.generate(opts)
            assertTrue(p.none { it in PasswordGenerator.AMBIGUOUS })
        }
        val pool = PasswordGenerator.pool(opts)
        assertEquals(26 - 2 + 26 - 2 + 10 - 2 + PasswordGenerator.SYMBOLS.length - 1, pool.length)
        assertEquals(PasswordGenerator.AMBIGUOUS, "0Oo1lI|")
    }

    @Test
    fun password_poolSizesAndEntropyMath() {
        assertEquals(26 + 26 + 10 + 24, PasswordGenerator.poolSize(PasswordOptions()))
        val opts = PasswordOptions(length = 20)
        assertEquals(20 * log2(86.0), PasswordGenerator.entropyBits(opts), 1e-9)
        assertEquals(0.0, EntropyMath.poolEntropy(10, 1), 1e-9)
        assertTrue(abs(EntropyMath.poolEntropy(1, 2048) - 11.0) < 1e-9)
    }

    @Test
    fun crackTime_tiersAreSensible() {
        assertEquals("< 1 second", EntropyMath.crackTime(10.0))
        assertEquals("1 second", EntropyMath.crackTime(PasswordGenerator.entropyBits(PasswordOptions(length = 8, uppercase = false, symbols = false, digits = false))))
        val pin4 = EntropyMath.crackTime(TokenGenerator.pinEntropyBits(4))
        assertTrue(pin4 == "< 1 second")
        val samples = listOf(40.0, 50.0, 60.0, 66.0, 75.0, 90.0, 128.0, 256.0)
        val outputs = samples.map { EntropyMath.crackTime(it) }
        println(outputs)
        assertTrue(outputs.any { it.endsWith("days") || it.endsWith("day") || it.endsWith("hours") })
        assertTrue(outputs.any { it.endsWith("years") || it.endsWith("year") })
        assertEquals("Centuries+", EntropyMath.crackTime(512.0))
        assertEquals("Weak", EntropyMath.strengthLabel(30.0))
        assertEquals("Extreme", EntropyMath.strengthLabel(200.0))
    }

    @Test
    fun password_outputsVaryBetweenGenerations() {
        val set = (1..50).map { passwords.generate(PasswordOptions()) }.toSet()
        assertEquals(50, set.size)
    }

    // ---------- Passphrase ----------

    @Test
    fun wordlist_hasAtLeast1024UniqueLowercaseWords() {
        val w = words()
        assertTrue("wordlist size " + w.size, w.size >= 1024)
        assertEquals(w.size, w.toSet().size)
        assertTrue(w.all { it.matches(Regex("^[a-z]{3,8}$")) })
        assertEquals(2048, w.size)
    }

    @Test
    fun passphrase_wordCountBoundsAndSeparators() {
        val gen = PassphraseGenerator(words())
        assertEquals(3, PassphraseGenerator.clampWordCount(0))
        assertEquals(10, PassphraseGenerator.clampWordCount(50))
        val dict = words().toSet()
        for (count in 3..10) {
            for (sep in Separator.entries) {
                val phrase = gen.generate(PassphraseOptions(wordCount = count, separator = sep))
                val parts = if (sep == Separator.NONE) null else phrase.split(sep.value)
                if (parts != null) {
                    assertEquals(count, parts.size)
                    assertTrue(parts.all { it in dict })
                } else {
                    assertTrue(phrase.all { it in 'a'..'z' })
                }
            }
        }
        assertEquals("-", Separator.HYPHEN.value)
        assertEquals(".", Separator.DOT.value)
        assertEquals("_", Separator.UNDERLINE.value)
        assertEquals(" ", Separator.SPACE.value)
        assertEquals("", Separator.NONE.value)
    }

    @Test
    fun passphrase_capitaliseAndDigitAppend() {
        val gen = PassphraseGenerator(words())
        val dict = words().toSet()
        repeat(100) {
            val phrase = gen.generate(PassphraseOptions(wordCount = 5, capitalise = true, appendDigit = true))
            val parts = phrase.split("-")
            assertEquals(6, parts.size)
            assertTrue(parts.take(5).all { it[0].isUpperCase() && it.lowercase() in dict })
            assertTrue(parts[5].length == 1 && parts[5][0].isDigit())
        }
        val none = gen.generate(PassphraseOptions(separator = Separator.NONE, appendDigit = true))
        assertTrue(none.last().isDigit())
    }

    @Test
    fun passphrase_entropyMath() {
        val gen = PassphraseGenerator(words())
        assertEquals(5 * 11.0, gen.entropyBits(PassphraseOptions(wordCount = 5)), 1e-9)
        assertEquals(6 * 11.0 + log2(10.0), gen.entropyBits(PassphraseOptions(wordCount = 6, appendDigit = true)), 1e-9)
        assertEquals(3 * 11.0, gen.entropyBits(PassphraseOptions(wordCount = 1)), 1e-9)
        assertEquals(10 * 11.0, gen.entropyBits(PassphraseOptions(wordCount = 99)), 1e-9)
    }

    // ---------- Tokens ----------

    @Test
    fun hexKeys_haveCorrectLengthAndCharset() {
        repeat(50) {
            val h256 = tokens.generate(TokenKind.HEX_256)
            val h512 = tokens.generate(TokenKind.HEX_512)
            assertEquals(64, h256.length)
            assertEquals(128, h512.length)
            assertTrue(h256.matches(Regex("^[0-9a-f]{64}$")))
            assertTrue(h512.matches(Regex("^[0-9a-f]{128}$")))
        }
        assertEquals(256.0, tokens.entropyOf(TokenKind.HEX_256), 0.0)
        assertEquals(512.0, tokens.entropyOf(TokenKind.HEX_512), 0.0)
    }

    @Test
    fun base64UrlToken_is43CharsWithoutPadding() {
        repeat(100) {
            val t = tokens.generate(TokenKind.BASE64URL)
            assertEquals(43, t.length)
            assertTrue(t.matches(Regex("^[A-Za-z0-9_-]{43}$")))
            assertFalse(t.contains("="))
        }
        assertEquals("Base64URL Token", TokenKind.BASE64URL.label)
        assertEquals(256.0, tokens.entropyOf(TokenKind.BASE64URL), 0.0)
    }

    @Test
    fun uuidV4_hasCorrectFormatVersionAndVariant() {
        val re = Regex("^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$")
        repeat(200) {
            assertTrue(tokens.uuidV4().matches(re))
        }
        assertEquals(122.0, tokens.entropyOf(TokenKind.UUID_V4), 0.0)
    }

    @Test
    fun pins_haveRequestedDigitsOnly() {
        for (n in listOf(4, 6, 8)) {
            repeat(100) {
                val pin = tokens.pin(n)
                assertEquals(n, pin.length)
                assertTrue(pin.all { it.isDigit() })
            }
            assertEquals(n * log2(10.0), tokens.entropyOf(TokenKind.PIN, n), 1e-9)
        }
        assertEquals(6, tokens.pin(5).length)
        // Leading zeros are preserved: over many samples some PIN should start with 0.
        assertTrue((1..500).any { tokens.pin(4).startsWith("0") })
    }

    // ---------- Hygiene ----------

    // Banned terms are assembled from parts so this test file itself stays clean.
    val banned = listOf(
        "v" + "ip", "fr" + "ee", "sa" + "fe", "aud" + "it", "find" + "ing", "guaran" + "tee",
        "veri" + "fied", "sc" + "ore", "relia" + "b", "pub" + "lic", "be" + "ta", "v" + "2",
        "ai " + "agents", "exclu" + "sive", "inter" + "nal", "exp" + "ert", "specia" + "list",
        "coming " + "soon", "sign" + "als", "pri" + "vate", "usu" + "ally", "not financial " + "advice",
        "security " + "headers",
    )
    val pii = listOf("jos" + "eph", "wa" + "rd", "war" + "djoe010", "sks" + "1578", "gm" + "ail", "grok" + "bot")

    @Test
    fun copy_containsNoBannedWordsOrPii() {
        val root = projectRoot()
        val files = root.walkTopDown()
            .onEnter { it.name !in setOf("build", ".gradle", ".git", ".kotlin") }
            .filter { it.isFile && it.extension in setOf("kt", "kts", "xml", "md", "txt", "pro", "properties") }
            .toList()
        assertTrue(files.size >= 8)
        val hits = mutableListOf<String>()
        for (f in files) {
            val text = f.readText().lowercase()
            for (b in banned) if (text.contains(b)) hits += f.relativeTo(root).path + ": " + b
            for (p in pii) if (Regex("\\b" + p + "\\b").containsMatchIn(text)) hits += f.relativeTo(root).path + ": pii " + p
        }
        assertTrue(hits.joinToString(), hits.isEmpty())
    }

    @Test
    fun manifest_declaresZeroPermissions() {
        val manifest = File(projectRoot(), "app/src/main/AndroidManifest.xml").readText()
        assertFalse(manifest.contains("uses-permission"))
        assertFalse(manifest.contains("INTERNET"))
        assertTrue(manifest.contains("android:allowBackup=\"false\""))
        assertTrue(manifest.contains("android:usesCleartextTraffic=\"false\""))
    }
}
