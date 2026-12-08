package rovs.censorship.ru

import org.junit.Assert.assertEquals
import org.junit.Test

class VpnConfigurationTest {
    @Test
    fun defaultMtuIs1500() {
        assertEquals(1500, RovsConstants.Vpn.DEFAULT_MTU)
    }
}
