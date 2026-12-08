package rovs.censorship.ru.ui.v2.screens.deploy

import rovs.censorship.ru.RovsConstants

internal data class EffectiveServerPorts(
    val ssh: Int,
    val peer: Int,
    val web: Int,
)

internal fun resolveServerPorts(
    manualPorts: Boolean,
    sshPort: String,
    peerPort: String,
    webPort: String,
): EffectiveServerPorts {
    // SSH belongs to the VPS connection; the manual switch only controls Peer/Web.
    val ssh = sshPort.toIntOrNull()?.takeIf { it in 1..65535 }
        ?: RovsConstants.Network.DEFAULT_SSH_PORT
    if (!manualPorts) {
        return EffectiveServerPorts(
            ssh = ssh,
            peer = RovsConstants.Network.DEFAULT_SERVER_PEER_PORT,
            web = RovsConstants.Network.DEFAULT_SERVER_WEB_PORT,
        )
    }
    return EffectiveServerPorts(
        ssh = ssh,
        peer = peerPort.toIntOrNull()?.takeIf { it in 1..65535 }
            ?: RovsConstants.Network.DEFAULT_SERVER_PEER_PORT,
        web = webPort.toIntOrNull()?.takeIf { it in 1..65535 }
            ?: RovsConstants.Network.DEFAULT_SERVER_WEB_PORT,
    )
}

