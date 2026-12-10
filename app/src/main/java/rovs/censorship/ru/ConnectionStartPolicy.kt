package rovs.censorship.ru

internal enum class ConnectionStartBlocker(val message: String) {
    Link("нужна корректная ссылка RoVS"),
    Server("не указан корректный адрес сервера"),
    Port("указан некорректный порт сервера"),
    Password("не указан пароль подключения"),
    StoredSecret("не удалось прочитать сохранённый пароль подключения; введите его заново"),
    Hashes("нет действующих VK хешей или VK токена"),
}

internal object ConnectionStartPolicy {
    fun hasReadyVkCredentials(
        linkMode: Boolean,
        linkHashCount: Int,
        linkTokenPresent: Boolean,
        autoHashMode: Boolean,
        storedTokenPresent: Boolean,
        manualHashCount: Int,
        workspaceProvider: Boolean = false,
    ): Boolean = when {
        workspaceProvider -> true
        linkMode -> linkHashCount > 0 || linkTokenPresent || manualHashCount > 0 ||
            (autoHashMode && storedTokenPresent)
        autoHashMode -> storedTokenPresent
        else -> manualHashCount > 0
    }

    fun hasNativeCredentials(vkAuthMode: String, vkHashMode: String, hashes: String): Boolean =
        vkAuthMode == RovsConstants.VkAuth.MODE_WORKSPACE ||
            vkHashMode == RovsConstants.VkAutoHash.MODE_AUTO_JS || hashes.isNotBlank()

    fun blocker(
        linkMode: Boolean,
        linkValid: Boolean,
        peerValid: Boolean,
        peerPortValid: Boolean,
        connectionPasswordSet: Boolean,
        connectionPasswordReadable: Boolean = true,
        hashesReady: Boolean,
    ): ConnectionStartBlocker? {
        if (!hashesReady) return ConnectionStartBlocker.Hashes
        if (linkMode) return if (linkValid) null else ConnectionStartBlocker.Link
        if (!peerValid) return ConnectionStartBlocker.Server
        if (!peerPortValid) return ConnectionStartBlocker.Port
        return null
    }
}
