package rovs.censorship.ru.ui.legacy

import rovs.censorship.ru.ui.legacy.utils.decryptRovsPayload
import rovs.censorship.ru.ui.legacy.utils.encryptRovsPayload
import rovs.censorship.ru.ui.legacy.utils.formatRovsLink
import rovs.censorship.ru.ui.legacy.utils.generate16CharPassword
import rovs.censorship.ru.ui.legacy.utils.isValidTunnelPassword
import rovs.censorship.ru.ui.legacy.utils.parseWorkspaceLinkForArchive
import rovs.censorship.ru.ui.legacy.utils.parseRovsLink
import rovs.censorship.ru.ui.legacy.utils.peerAddress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RovsLinkTest {
    private fun enc(plain: String): String = "rovs://" + encryptRovsPayload(plain)

    @Test
    fun workspaceLinkIsImportableAsDataButNeverAsConnection() {
        val payload = "connect?v=2&host=example.test&peer=46100&password=sample-password" +
            "&provider=vk_workspace&hashes=abcdefghijklmnop1+abcdefghijklmnop2+abcdefghijklmnop3"
        for (link in listOf("rovs://$payload", enc(payload))) {
            val imported = parseWorkspaceLinkForArchive(link)
            assertEquals("example.test", imported?.host)
            assertEquals(46100, imported?.port)
            assertEquals(3, imported?.hashes?.size)
            assertNull(parseRovsLink(link))
        }
        for (invalid in listOf(
            payload.replace("vk_workspace", "vk_calls"),
            payload.replace("vk_workspace", "unknown"),
            payload.replace("sample-password", ""),
            payload + "&provider=vk_calls",
        )) assertNull(parseWorkspaceLinkForArchive("rovs://$invalid"))
    }

    @Test
    fun keepsFirstPayloadCharacterInPlainAndWrappedLinks() {
        val raw = "connect?v=2&host=example.test&peer=46100&password=sample-password"
        val links = listOf("rovs://$raw", "  ROVS://$raw  ", enc("rovs://$raw"))
        for (link in links) {
            assertEquals("sample-password", parseRovsLink(link)?.password)
        }
    }

    @Test
    fun rejectsExplicitProviderAndroidDoesNotSupport() {
        val raw = "connect?v=2&host=example.test&peer=46100&password=sample-password"
        assertNull(parseRovsLink("rovs://$raw&provider=unsupported"))
        assertNull(parseRovsLink(enc("$raw&provider=unsupported")))
        assertEquals("example.test", parseRovsLink("rovs://$raw&provider=vk_calls")?.host)
    }

    @Test
    fun parsesV2WithoutHashes() {
        val link = parseRovsLink(enc("connect?v=2&host=203.0.113.7&peer=46000&password=p%40ss"))
        requireNotNull(link)
        assertEquals("203.0.113.7", link.host)
        assertEquals(46000, link.port)
        assertEquals("p@ss", link.password)
        assertEquals(emptyList<String>(), link.hashes)
    }

    @Test
    fun parsesV2ConcatenatedParameters() {
        val link = parseRovsLink(enc("connect?v=2host=203.0.113.88peer=46000password=dummy_secret_pass"))
        requireNotNull(link)
        assertEquals("203.0.113.88", link.host)
        assertEquals(46000, link.port)
        assertEquals("dummy_secret_pass", link.password)
        assertEquals(emptyList<String>(), link.hashes)
    }

    @Test
    fun parsesV2WithSixPlusSeparatedHashes() {
        val hashes = (1..6).map { "abcdefghijklmnop$it" }
        val link = parseRovsLink(
            enc("connect?v=2&host=vps.example&peer=46000&password=secret&hashes=${hashes.joinToString("+")}"),
        )
        requireNotNull(link)
        assertEquals(hashes, link.hashes)
    }

    @Test
    fun parsesV2WithVkToken() {
        val link = parseRovsLink(
            enc("connect?v=2&host=vps.example&peer=46000&password=secret&token=vk1.aBc-_%2B9"),
        )
        requireNotNull(link)
        assertEquals("vk1.aBc-_+9", link.vkAccessToken)
        assertEquals(emptyList<String>(), link.hashes)
    }

    @Test
    fun preservesEncodedPlusInsideHash() {
        val link = parseRovsLink(
            enc("connect?v=2&host=vps.example&peer=46000&password=secret&hashes=abcdefghijklmno%2Bp"),
        )
        requireNotNull(link)
        assertEquals(listOf("abcdefghijklmno+p"), link.hashes)
    }

    @Test
    fun formatsAndParsesCleanV2LinkWithPassword() {
        val formatted = formatRovsLink("203.0.113.7", 46000, "SecretPass123456", listOf("abcdefghijklmnop1"))
        val link = parseRovsLink(formatted)
        requireNotNull(link)
        assertEquals("203.0.113.7", link.host)
        assertEquals(46000, link.port)
        assertEquals("SecretPass123456", link.password)
        assertEquals(listOf("abcdefghijklmnop1"), link.hashes)
    }

    @Test
    fun formatsAnyValidPasswordSoItParsesBack() {
        for (pass in listOf("Пароль-туннеля", "p#ss&w=rd?x", "100%+plus;semi/slash:colon!", "a".repeat(128), "ж".repeat(64))) {
            val link = parseRovsLink(formatRovsLink("203.0.113.7", 46000, pass))
            requireNotNull(link) { pass }
            assertEquals(pass, link.password)
        }
    }

    @Test
    fun aLettersAndDigitsPasswordIsWrittenAsBefore() {
        val plain = decryptRovsPayload(formatRovsLink("203.0.113.7", 46000, "SecretPass123456").removePrefix("rovs://"))
        assertEquals("connect?v=2&host=203.0.113.7&peer=46000&password=SecretPass123456", plain)
    }

    @Test
    fun tunnelPasswordRuleIsTheServers() {
        assertTrue(isValidTunnelPassword("Пароль18символовЁё"))
        assertTrue(isValidTunnelPassword("a".repeat(128)))
        assertTrue(isValidTunnelPassword("ж".repeat(64)))
        assertFalse(isValidTunnelPassword("a".repeat(129)))
        assertFalse(isValidTunnelPassword("ж".repeat(65)))
        assertFalse(isValidTunnelPassword(""))
        assertFalse(isValidTunnelPassword("a|b"))
        assertFalse(isValidTunnelPassword("a b"))
        assertFalse(isValidTunnelPassword("a\tb"))
        assertFalse(isValidTunnelPassword("a\u0000b"))
    }

    @Test
    fun generate16CharPasswordProducesValidPassword() {
        val pass = generate16CharPassword()
        assertEquals(16, pass.length)
        assertTrue(pass.matches(Regex("^[0-9A-Za-z]{16}$")))
    }

    @Test
    fun parsesOpenLegacyAndV2Links() {
        val legacy = parseRovsLink("rovs://secret@203.0.113.7:46000")
        requireNotNull(legacy)
        assertEquals("203.0.113.7", legacy.host)
        assertEquals(46000, legacy.port)
        assertEquals("secret", legacy.password)

        val v2 = parseRovsLink("rovs://connect?v=2&host=203.0.113.7&peer=46000&password=secret")
        requireNotNull(v2)
        assertEquals("203.0.113.7", v2.host)
        assertEquals(46000, v2.port)
        assertEquals("secret", v2.password)

        val rawPayload = "connect?v=2&host=203.0.113.7&peer=46000&password=secret"
        val base64 = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(rawPayload.toByteArray(Charsets.UTF_8))
        assertNull(parseRovsLink("rovs://$base64"))
    }

    @Test
    fun parsesAndNormalizesPower() {
        val link = parseRovsLink(
            enc("connect?v=2&host=203.0.113.7&peer=46000&password=secret&power=4"),
        )
        requireNotNull(link)
        assertEquals(10, link.power)

        val workers = parseRovsLink(
            enc("connect?v=2&host=203.0.113.7&peer=46000&password=secret&workers=500"),
        )
        requireNotNull(workers)
        assertEquals(100, workers.power)
    }

    @Test
    fun formatsIpv6PeerWithBrackets() {
        val link = parseRovsLink(enc("connect?v=2&host=2001%3Adb8%3A%3A1&peer=46000&password=secret"))
        requireNotNull(link)
        assertEquals("[2001:db8::1]:46000", link.peerAddress())
    }

    @Test
    fun rejectsMalformedV2Links() {
        assertNull(parseRovsLink(enc("connect?v=3&host=1.2.3.4&peer=46000&password=secret")))
        assertNull(parseRovsLink(enc("connect?v=2&host=1.2.3.4&peer=0&password=secret")))
        assertNull(parseRovsLink(enc("connect?v=2&host=1.2.3.4&peer=46000&password=secret&hashes=")))
        assertNull(parseRovsLink(enc("connect?v=2&host=1.2.3.4&peer=46000&password=secret&hashes=short")))
        assertNull(parseRovsLink(enc("connect?v=2&host=1.2.3.4&peer=46000&password=secret&token=bad%20token")))
        assertNull(parseRovsLink(enc("connect?v=2&host=1.2.3.4&peer=46000&password=secret&token=one&token=two")))
        assertNull(
            parseRovsLink(
                enc("connect?v=2&host=1.2.3.4&peer=46000&password=secret&hashes=abcdefghijklmnop&token=token"),
            ),
        )
        assertNull(
            parseRovsLink(
                enc("connect?v=2&host=1.2.3.4&peer=46000&password=secret&hashes=" +
                    (1..7).joinToString("+") { "abcdefghijklmnop$it" }),
            ),
        )
    }

    @Test
    fun ignoresWorkersInOldLinks() {
        val link = parseRovsLink(enc("connect?v=2&host=203.0.113.7&peer=46000&workers=36"))
        requireNotNull(link)
        assertEquals("203.0.113.7", link.host)

        val malformed = parseRovsLink(enc("connect?v=2&host=203.0.113.7&peer=46000&workers=not-a-number"))
        requireNotNull(malformed)
        assertEquals("203.0.113.7", malformed.host)
    }

    @Test
    fun parsesEncryptedLink() {
        val rawPayload = "connect?v=2&host=203.0.113.7&peer=46000&workers=36"
        val encryptedBase64 = encryptRovsPayload(rawPayload)
        val encryptedLink = "rovs://$encryptedBase64"
        val link = parseRovsLink(encryptedLink)
        requireNotNull(link)
        assertEquals("203.0.113.7", link.host)
        assertEquals(46000, link.port)
    }

    @Test
    fun parsesRustEncryptedLink() {
        val rustLink = "rovs://GNANVH0fhD6MisDFiWP_P0Bm_FHr-frawgfwur3Zx4ipjJx8gk-M6ZZbnDr_2clwPmzO-QS8AkiHLaMXyYO1RHyPeehXPqTc6jJi_iw72fRQJ9AR918ne5XsBRg"
        val link = parseRovsLink(rustLink)
        requireNotNull(link)
        assertEquals("1.2.3.4", link.host)
        assertEquals(46000, link.port)
    }

    @Test
    fun deterministicLinkEncryption() {
        val rawPayload = "connect?v=2&host=203.0.113.7&peer=46000"
        val enc1 = encryptRovsPayload(rawPayload)
        val enc2 = encryptRovsPayload(rawPayload)
        assertEquals(enc1, enc2)
    }

    @Test
    fun parsesV2OwnerLinkWithoutPassword() {
        val link = parseRovsLink(enc("connect?v=2&host=203.0.113.7&peer=46000"))
        requireNotNull(link)
        assertEquals("203.0.113.7", link.host)
        assertEquals(46000, link.port)
        assertEquals("", link.password)
    }

    @Test
    fun parsesV2WithHashesWithoutPassword() {
        val link = parseRovsLink(enc("connect?v=2&host=203.0.113.7&peer=46000&hashes=abcdefghijklmnop1"))
        requireNotNull(link)
        assertEquals("203.0.113.7", link.host)
        assertEquals(46000, link.port)
        assertEquals("", link.password)
        assertEquals(listOf("abcdefghijklmnop1"), link.hashes)
    }

    @Test
    fun tamperedEncryptedLinkFailsToDecrypt() {
        val validEncrypted = encryptRovsPayload("connect?v=2&host=203.0.113.7&peer=46000")
        val decoded = java.util.Base64.getUrlDecoder().decode(validEncrypted)
        decoded[decoded.size - 1] = (decoded[decoded.size - 1].toInt() xor 1).toByte()
        val tamperedBase64 = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(decoded)
        assertNull(parseRovsLink("rovs://$tamperedBase64"))
    }

    @Test
    fun truncatedEncryptedLinkFailsToDecrypt() {
        assertNull(parseRovsLink("rovs://" + java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(10))))
    }
}
