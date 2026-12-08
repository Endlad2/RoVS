package rovs.censorship.ru

internal fun shouldConfirmTcpTransport(
    currentTransport: String,
    requestedTransport: String,
    warningAcknowledged: Boolean,
): Boolean =
    !warningAcknowledged &&
        currentTransport != RovsConstants.Tunnel.TURN_TRANSPORT_TCP_TLS &&
        requestedTransport == RovsConstants.Tunnel.TURN_TRANSPORT_TCP_TLS
