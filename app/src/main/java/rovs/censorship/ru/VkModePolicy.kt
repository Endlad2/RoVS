package rovs.censorship.ru

internal data class VkModeSelection(
    val authMode: String,
    val hashMode: String,
)

internal fun normalizeVkModeSelection(
    requestedAuthMode: String?,
    requestedHashMode: String?,
    hasVkToken: Boolean,
): VkModeSelection {
    val authMode = when (requestedAuthMode) {
        RovsConstants.VkAuth.MODE_CAPTCHA -> RovsConstants.VkAuth.MODE_CAPTCHA
        RovsConstants.VkAuth.MODE_AUTO_JS -> RovsConstants.VkAuth.MODE_AUTO_JS
        RovsConstants.VkAuth.MODE_WORKSPACE -> RovsConstants.VkAuth.MODE_WORKSPACE
        else -> RovsConstants.VkAuth.MODE_CALLS
    }
    val hashMode = when (requestedHashMode) {
        "auto", RovsConstants.VkAutoHash.MODE_AUTO_API -> RovsConstants.VkAutoHash.MODE_AUTO_API
        RovsConstants.VkAutoHash.MODE_AUTO_JS -> RovsConstants.VkAutoHash.MODE_AUTO_JS
        else -> RovsConstants.VkAutoHash.MODE_MANUAL
    }
    return when {
        authMode == RovsConstants.VkAuth.MODE_WORKSPACE ->
            VkModeSelection(
                authMode = RovsConstants.VkAuth.MODE_WORKSPACE,
                hashMode = RovsConstants.VkAutoHash.MODE_MANUAL,
            )
        authMode == RovsConstants.VkAuth.MODE_AUTO_JS ||
            hashMode == RovsConstants.VkAutoHash.MODE_AUTO_JS ->
            VkModeSelection(
                authMode = RovsConstants.VkAuth.MODE_AUTO_JS,
                hashMode = RovsConstants.VkAutoHash.MODE_AUTO_JS,
            )
        else -> VkModeSelection(authMode = authMode, hashMode = hashMode)
    }
}

internal fun vkHashModeForAuthMode(
    requestedAuthMode: String,
    currentHashMode: String?,
    hasVkToken: Boolean,
): String = when (requestedAuthMode) {
    RovsConstants.VkAuth.MODE_WORKSPACE -> RovsConstants.VkAutoHash.MODE_MANUAL
    RovsConstants.VkAuth.MODE_AUTO_JS -> RovsConstants.VkAutoHash.MODE_AUTO_JS
    RovsConstants.VkAuth.MODE_CALLS -> if (currentHashMode == RovsConstants.VkAutoHash.MODE_AUTO_JS) {
        if (hasVkToken) RovsConstants.VkAutoHash.MODE_AUTO_API else RovsConstants.VkAutoHash.MODE_MANUAL
    } else {
        normalizeVkModeSelection(requestedAuthMode, currentHashMode, hasVkToken).hashMode
    }
    else -> normalizeVkModeSelection(requestedAuthMode, currentHashMode, hasVkToken).hashMode
}

internal fun vkAuthModeForHashMode(requestedHashMode: String, currentAuthMode: String?): String =
    when (requestedHashMode) {
        RovsConstants.VkAutoHash.MODE_AUTO_JS -> RovsConstants.VkAuth.MODE_AUTO_JS
        RovsConstants.VkAutoHash.MODE_AUTO_API -> RovsConstants.VkAuth.MODE_CALLS
        else -> if (currentAuthMode == RovsConstants.VkAuth.MODE_AUTO_JS ||
            currentAuthMode == RovsConstants.VkAuth.MODE_WORKSPACE
        ) {
            RovsConstants.VkAuth.MODE_CALLS
        } else {
            normalizeVkModeSelection(currentAuthMode, requestedHashMode, false).authMode
        }
    }

internal fun shouldReplaceUnavailableVkHash(hashMode: String): Boolean =
    hashMode != RovsConstants.VkAutoHash.MODE_MANUAL

internal fun shouldConfirmAutoJsMode(
    currentMode: String,
    requestedMode: String,
    warningAcknowledged: Boolean,
): Boolean =
    !warningAcknowledged &&
        currentMode != RovsConstants.VkAuth.MODE_AUTO_JS &&
        requestedMode == RovsConstants.VkAuth.MODE_AUTO_JS
