package rovs.censorship.ru

import org.junit.Assert.assertEquals
import org.junit.Test

class VkModePolicyTest {
    @Test
    fun autoVkHashSelectsAutoVkWorkMode() {
        assertEquals(
            RovsConstants.VkAuth.MODE_AUTO_JS,
            vkAuthModeForHashMode(
                RovsConstants.VkAutoHash.MODE_AUTO_JS,
                RovsConstants.VkAuth.MODE_CALLS,
            ),
        )
    }

    @Test
    fun autoVkWorkModeSelectsAutoVkHashes() {
        assertEquals(
            RovsConstants.VkAutoHash.MODE_AUTO_JS,
            vkHashModeForAuthMode(
                RovsConstants.VkAuth.MODE_AUTO_JS,
                RovsConstants.VkAutoHash.MODE_AUTO_API,
                hasVkToken = true,
            ),
        )
    }

    @Test
    fun autoApiHashLeavesAutoVkWorkMode() {
        assertEquals(
            RovsConstants.VkAuth.MODE_CALLS,
            vkAuthModeForHashMode(
                RovsConstants.VkAutoHash.MODE_AUTO_API,
                RovsConstants.VkAuth.MODE_AUTO_JS,
            ),
        )
    }

    @Test
    fun autoWorkModeMovesAutoVkHashesToAvailableNonVkMode() {
        assertEquals(
            RovsConstants.VkAutoHash.MODE_AUTO_API,
            vkHashModeForAuthMode(
                RovsConstants.VkAuth.MODE_CALLS,
                RovsConstants.VkAutoHash.MODE_AUTO_JS,
                hasVkToken = true,
            ),
        )
        assertEquals(
            RovsConstants.VkAutoHash.MODE_MANUAL,
            vkHashModeForAuthMode(
                RovsConstants.VkAuth.MODE_CALLS,
                RovsConstants.VkAutoHash.MODE_AUTO_JS,
                hasVkToken = false,
            ),
        )
    }

    @Test
    fun manualHashLeavesAutoVkWorkMode() {
        assertEquals(
            RovsConstants.VkAuth.MODE_CALLS,
            vkAuthModeForHashMode(
                RovsConstants.VkAutoHash.MODE_MANUAL,
                RovsConstants.VkAuth.MODE_AUTO_JS,
            ),
        )
    }

    @Test
    fun unavailableManualHashStaysInCurrentProcessWhileAutoHashIsReplaced() {
        assertEquals(
            false,
            shouldReplaceUnavailableVkHash(RovsConstants.VkAutoHash.MODE_MANUAL),
        )
        assertEquals(
            true,
            shouldReplaceUnavailableVkHash(RovsConstants.VkAutoHash.MODE_AUTO_API),
        )
        assertEquals(
            true,
            shouldReplaceUnavailableVkHash(RovsConstants.VkAutoHash.MODE_AUTO_JS),
        )
    }

    @Test
    fun autoVkWarningAppearsOnlyWhenEnteringTheModeWithoutAcknowledgement() {
        assertEquals(
            true,
            shouldConfirmAutoJsMode(
                currentMode = RovsConstants.VkAuth.MODE_CALLS,
                requestedMode = RovsConstants.VkAuth.MODE_AUTO_JS,
                warningAcknowledged = false,
            ),
        )
        assertEquals(
            false,
            shouldConfirmAutoJsMode(
                currentMode = RovsConstants.VkAuth.MODE_AUTO_JS,
                requestedMode = RovsConstants.VkAuth.MODE_AUTO_JS,
                warningAcknowledged = false,
            ),
        )
        assertEquals(
            false,
            shouldConfirmAutoJsMode(
                currentMode = RovsConstants.VkAuth.MODE_CALLS,
                requestedMode = RovsConstants.VkAuth.MODE_AUTO_JS,
                warningAcknowledged = true,
            ),
        )
    }
}
