package rovs.censorship.ru.ui.v2.screens.settings

import rovs.censorship.ru.ui.v2.dialogs.V2AutoVkRiskDialog
import rovs.censorship.ru.ui.v2.dialogs.V2HashesDialog
import rovs.censorship.ru.ui.v2.dialogs.V2ExtraWorkersInfoDialog
import rovs.censorship.ru.ui.v2.dialogs.V2HashModeInfoDialog
import rovs.censorship.ru.ui.v2.dialogs.V2ImportExportDialog
import rovs.censorship.ru.ui.v2.dialogs.V2TcpTransportRiskDialog
import rovs.censorship.ru.ui.v2.dialogs.V2TurnTransportInfoDialog
import rovs.censorship.ru.ui.v2.dialogs.V2VkTokenRevokeDialog
import rovs.censorship.ru.ui.v2.dialogs.V2WifiAutoPauseInfoDialog
import rovs.censorship.ru.ui.v2.dialogs.V2WifiNetworkListDialog
import rovs.censorship.ru.ui.v2.dialogs.V2WorkModeInfoDialog

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import rovs.censorship.ru.RovsConstants
import rovs.censorship.ru.SettingsStore
import rovs.censorship.ru.TunnelAuthSnapshot
import rovs.censorship.ru.TunnelManager
import rovs.censorship.ru.VkHashValidationCodec
import rovs.censorship.ru.VkHashValidator
import rovs.censorship.ru.showRaisedToast
import rovs.censorship.ru.shouldConfirmAutoJsMode
import rovs.censorship.ru.shouldConfirmTcpTransport
import rovs.censorship.ru.vkAuthModeForHashMode
import rovs.censorship.ru.ui.v2.dialogs.V2TurnSubnetsDialog
import rovs.censorship.ru.ui.legacy.utils.stripVkUrlStatic
import rovs.censorship.ru.ui.v2.components.V2ActionSetting
import rovs.censorship.ru.ui.v2.components.V2Card
import rovs.censorship.ru.ui.v2.components.V2DropdownPill
import rovs.censorship.ru.ui.v2.components.V2DropdownSetting
import rovs.censorship.ru.ui.v2.components.V2HeroCard
import rovs.censorship.ru.ui.v2.components.V2PillButton
import rovs.censorship.ru.ui.v2.components.V2PillStyle
import rovs.censorship.ru.ui.v2.components.V2SettingRow
import rovs.censorship.ru.ui.v2.components.V2SquareIconButton
import rovs.censorship.ru.ui.v2.components.V2SwitchSetting
import rovs.censorship.ru.ui.v2.components.V2TopBar
import rovs.censorship.ru.ui.v2.design.V2AccentFamily
import rovs.censorship.ru.ui.v2.design.V2BodyFamily
import rovs.censorship.ru.ui.v2.design.V2Shapes
import rovs.censorship.ru.ui.v2.design.V2Sizes
import rovs.censorship.ru.ui.v2.design.V2Spacing
import rovs.censorship.ru.ui.v2.design.V2Theme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private val fingerprintLabels = listOf(
    "chrome" to "Chrome",
    "safari" to "Safari",
    "firefox" to "Firefox",
    "edge" to "Edge",
    "opera" to "Opera",
)

@Composable
fun V2SettingsScreen(
    settingsStore: SettingsStore,
    version: String,
    onBack: () -> Unit,
    onAbout: () -> Unit,
    onVkAuthRequested: () -> Unit = {},
    onOpenTunnelSettings: () -> Unit = {},
    onOpenResourceMonitor: () -> Unit = {},
    onVersionClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val colors = V2Theme.colors

    val tunnelAuthSettings by settingsStore.tunnelAuthSnapshot.collectAsStateWithLifecycle(
        initialValue = TunnelAuthSnapshot(),
    )
    val activeProfile = tunnelAuthSettings.profile
    val rovsLinkMode = tunnelAuthSettings.rovsLinkMode
    val participantMode = rovsLinkMode
    val ownerMode by settingsStore.uiOwnerMode.collectAsStateWithLifecycle(false)

    val activeFingerprint by settingsStore.selectedFingerprint.collectAsStateWithLifecycle(
        initialValue = RovsConstants.Tunnel.DEFAULT_FINGERPRINT,
    )
    val activeClientIds by settingsStore.activeClientIds.collectAsStateWithLifecycle(
        initialValue = RovsConstants.Tunnel.DEFAULT_CLIENT_IDS,
    )
    val vkHashCheckResultsJson by settingsStore.vkHashCheckResults.collectAsStateWithLifecycle(initialValue = "{}")
    val vkHashCheckResults = remember(vkHashCheckResultsJson) {
        VkHashValidationCodec.decode(vkHashCheckResultsJson)
    }
    val savedHashMode by settingsStore.vkHashMode.collectAsStateWithLifecycle(initialValue = SettingsStore.cachedVkHashMode)
    val savedVkAccessToken by settingsStore.vkAccessToken.collectAsStateWithLifecycle(initialValue = SettingsStore.cachedVkAccessToken)
    val autoJsRiskAcknowledged by settingsStore.autoJsRiskAcknowledged.collectAsStateWithLifecycle(initialValue = false)
    val tcpTransportRiskAcknowledged by settingsStore.tcpTransportRiskAcknowledged.collectAsStateWithLifecycle(initialValue = false)
    val turnTransport by settingsStore.turnTransport.collectAsStateWithLifecycle(
        initialValue = SettingsStore.cachedTurnTransport ?: RovsConstants.Tunnel.DEFAULT_TURN_TRANSPORT,
    )
    val srtpMode by settingsStore.srtpMode.collectAsStateWithLifecycle(
        initialValue = SettingsStore.cachedSrtpMode ?: RovsConstants.SrtpMode.DEFAULT,
    )
    val loggingEnabled by settingsStore.loggingEnabled.collectAsStateWithLifecycle(initialValue = true)
    val themeMode by settingsStore.themeMode.collectAsStateWithLifecycle(initialValue = RovsConstants.Theme.MODE_SYSTEM)
    val autoPauseOnWifi by settingsStore.autoPauseOnWifi.collectAsStateWithLifecycle(initialValue = false)
    val wifiNetworkListMode by settingsStore.wifiNetworkListMode.collectAsStateWithLifecycle(initialValue = "whitelist")
    val wifiNetworkListSsids by settingsStore.wifiNetworkListSsids.collectAsStateWithLifecycle(initialValue = "")
    val participantShowLogs by settingsStore.participantShowLogs.collectAsStateWithLifecycle(initialValue = false)
    val extraWorkers by settingsStore.extraWorkers.collectAsStateWithLifecycle(
        initialValue = SettingsStore.cachedExtraWorkers ?: false,
    )
    val selectedTurnSubnet by settingsStore.selectedTurnSubnet.collectAsStateWithLifecycle(initialValue = "")
    val turnSubnetIpLimit by settingsStore.turnSubnetIpLimit.collectAsStateWithLifecycle(initialValue = "ALL")
    val tunnelRunning by TunnelManager.running.collectAsStateWithLifecycle()

    var vkAuthMode by rememberSaveable { mutableStateOf(RovsConstants.VkAuth.MODE_CALLS) }
    var vkHash1 by rememberSaveable { mutableStateOf("") }
    var vkHash2 by rememberSaveable { mutableStateOf("") }
    var vkHash3 by rememberSaveable { mutableStateOf("") }
    var vkHash4 by rememberSaveable { mutableStateOf("") }
    var vkHash5 by rememberSaveable { mutableStateOf("") }
    var vkHash6 by rememberSaveable { mutableStateOf("") }
    var initialized by rememberSaveable(activeProfile) { mutableStateOf(false) }

    var autoCaptchaEnabled by rememberSaveable(activeProfile) { mutableStateOf(true) }
    var useWVCaptcha by rememberSaveable(activeProfile) { mutableStateOf(false) }
    var isManualMode by rememberSaveable(activeProfile) { mutableStateOf(true) }
    var wbvManualMode by rememberSaveable(activeProfile) { mutableStateOf(true) }

    // dialogs
    var showHashesDialog by rememberSaveable { mutableStateOf(false) }
    var showImportExportDialog by rememberSaveable { mutableStateOf(false) }
    var showVkRevokeDialog by rememberSaveable { mutableStateOf(false) }
    var showHashModeGeneralDialog by rememberSaveable { mutableStateOf(false) }
    var showHashModeDetailDialog by rememberSaveable { mutableStateOf<String?>(null) }
    var showWorkModeGeneralDialog by rememberSaveable { mutableStateOf(false) }
    var showWorkModeDetailDialog by rememberSaveable { mutableStateOf<String?>(null) }
    var showTurnTransportGeneralDialog by rememberSaveable { mutableStateOf(false) }
    var showTurnTransportDetailDialog by rememberSaveable { mutableStateOf<String?>(null) }
    var showAutoPauseInfoDialog by rememberSaveable { mutableStateOf(false) }
    var showWifiNetworkListDialog by rememberSaveable { mutableStateOf(false) }
    var showBatterySaverInfoDialog by rememberSaveable { mutableStateOf(false) }
    val batterySaverMode by settingsStore.batterySaverMode.collectAsStateWithLifecycle(
        initialValue = rovs.censorship.ru.BatterySaver.DEFAULT_MODE,
    )
    val batterySaverPercent by settingsStore.batterySaverPercent.collectAsStateWithLifecycle(
        initialValue = rovs.censorship.ru.BatterySaver.DEFAULT_PERCENT,
    )
    var showExtraWorkersInfoDialog by rememberSaveable { mutableStateOf(false) }
    var showTurnSubnetsDialog by rememberSaveable { mutableStateOf(false) }
    var showAutoJsRiskDialog by remember { mutableStateOf(false) }
    var showTcpTransportRiskDialog by remember { mutableStateOf(false) }
    var pendingAutoJsSelection by remember { mutableStateOf<(() -> Unit)?>(null) }
    var pendingTcpTransportSelection by remember { mutableStateOf<(() -> Unit)?>(null) }

    LaunchedEffect(activeProfile) {
        val hashes = settingsStore.vkHashes.first()
        vkAuthMode = settingsStore.vkAuthMode.first()
        val parts = hashes.split(Regex("[,\\s\\n]+")).map { stripVkUrlStatic(it) }.filter { it.isNotEmpty() }
        vkHash1 = parts.getOrElse(0) { "" }
        vkHash2 = parts.getOrElse(1) { "" }
        vkHash3 = parts.getOrElse(2) { "" }
        vkHash4 = parts.getOrElse(3) { "" }
        vkHash5 = parts.getOrElse(4) { "" }
        vkHash6 = parts.getOrElse(5) { "" }
        val captchaMode = settingsStore.captchaMode.first()
        val captchaMethod = settingsStore.captchaSolveMethod.first()
        val wbvMethod = settingsStore.captchaWbvSolveMethod.first()
        autoCaptchaEnabled = captchaMode == "auto"
        useWVCaptcha = captchaMode != "rjs"
        wbvManualMode = wbvMethod != "auto"
        isManualMode = if (captchaMode == "wv") wbvManualMode else captchaMethod != "auto"
        initialized = true
    }

    val allHashes = listOf(vkHash1, vkHash2, vkHash3, vkHash4, vkHash5, vkHash6)
    val activeHashes = remember(allHashes, vkHashCheckResults) {
        VkHashValidationCodec.active(allHashes, vkHashCheckResults)
    }
    val filledHashCount = activeHashes.size

    val parsedRovsLink = remember(tunnelAuthSettings.rovsLink) {
        rovs.censorship.ru.ui.legacy.utils.parseRovsLink(tunnelAuthSettings.rovsLink)
    }
    val linkHashes = parsedRovsLink?.hashes.orEmpty()
    val linkHashesRemoved by settingsStore.linkHashesRemoved.collectAsStateWithLifecycle(initialValue = emptySet())
    val linkVkAccessToken = parsedRovsLink?.vkAccessToken.orEmpty()
    val linkTokenActive = participantMode && linkVkAccessToken.isNotEmpty()

    val hashSettingsLoaded = savedHashMode != null && savedVkAccessToken != null
    val effectiveHashMode = if (linkTokenActive && savedHashMode == RovsConstants.VkAutoHash.MODE_MANUAL) {
        RovsConstants.VkAutoHash.MODE_AUTO_API
    } else {
        savedHashMode
    }
    val effectiveVkAuthMode = if (
        participantMode && linkHashes.isNotEmpty() && vkAuthMode == RovsConstants.VkAuth.MODE_AUTO_JS
    ) {
        RovsConstants.VkAuth.MODE_CALLS
    } else {
        vkAuthMode
    }
    val accountAutoJsMode = effectiveVkAuthMode == RovsConstants.VkAuth.MODE_AUTO_JS
    val autoHashMode = accountAutoJsMode || (
        effectiveHashMode != null && effectiveHashMode != RovsConstants.VkAutoHash.MODE_MANUAL
    )
    val vkTokenActive = savedVkAccessToken?.isNotBlank() == true

    val hashModeOptions = if (linkTokenActive) {
        listOf("Авто API", "Авто ВК")
    } else {
        listOf("Ручной", "Авто API", "Авто ВК")
    }
    val workModeOptions = if (participantMode && linkHashes.isNotEmpty()) {
        listOf("Капча", "Авто")
    } else {
        listOf("Капча", "Авто", "Авто ВК", "VK Workspace")
    }

    fun hashModeKey(label: String): String = when (label) {
        "Авто API" -> RovsConstants.VkAutoHash.MODE_AUTO_API
        "Авто ВК" -> RovsConstants.VkAutoHash.MODE_AUTO_JS
        else -> RovsConstants.VkAutoHash.MODE_MANUAL
    }

    fun hashModeLabel(mode: String?): String = when (mode) {
        RovsConstants.VkAutoHash.MODE_AUTO_API -> "Авто API"
        RovsConstants.VkAutoHash.MODE_AUTO_JS -> "Авто ВК"
        else -> "Ручной"
    }

    fun workModeKey(label: String): String = when (label) {
        "VK Workspace" -> RovsConstants.VkAuth.MODE_WORKSPACE
        "Авто" -> RovsConstants.VkAuth.MODE_CALLS
        "Авто ВК" -> RovsConstants.VkAuth.MODE_AUTO_JS
        else -> RovsConstants.VkAuth.MODE_CAPTCHA
    }

    fun workModeLabel(mode: String): String = when (mode) {
        RovsConstants.VkAuth.MODE_WORKSPACE -> "VK Workspace"
        RovsConstants.VkAuth.MODE_CALLS -> "Авто"
        RovsConstants.VkAuth.MODE_AUTO_JS -> "Авто ВК"
        else -> "Капча"
    }

    fun transportKey(label: String): String = if (label == "TCP") {
        RovsConstants.Tunnel.TURN_TRANSPORT_TCP_TLS
    } else {
        RovsConstants.Tunnel.DEFAULT_TURN_TRANSPORT
    }

    fun applyWorkMode(mode: String) {
        vkAuthMode = mode
        scope.launch { settingsStore.saveVkAuthMode(mode) }
    }

    fun applyHashMode(mode: String) {
        val nextWorkMode = vkAuthModeForHashMode(mode, vkAuthMode)
        vkAuthMode = nextWorkMode
        scope.launch { settingsStore.saveVkHashMode(mode) }
    }

    fun requestWorkMode(mode: String) {
        if (shouldConfirmAutoJsMode(vkAuthMode, mode, autoJsRiskAcknowledged)) {
            pendingAutoJsSelection = { applyWorkMode(mode) }
            showAutoJsRiskDialog = true
        } else {
            applyWorkMode(mode)
        }
    }
    fun requestHashMode(mode: String) {
        val nextWorkMode = vkAuthModeForHashMode(mode, vkAuthMode)
        if (shouldConfirmAutoJsMode(vkAuthMode, nextWorkMode, autoJsRiskAcknowledged)) {
            pendingAutoJsSelection = { applyHashMode(mode) }
            showAutoJsRiskDialog = true
        } else {
            applyHashMode(mode)
        }
    }

    fun applyTurnTransport(transport: String) {
        scope.launch { settingsStore.saveTurnTransport(transport) }
    }

    fun requestTurnTransport(transport: String) {
        if (shouldConfirmTcpTransport(turnTransport, transport, tcpTransportRiskAcknowledged)) {
            pendingTcpTransportSelection = { applyTurnTransport(transport) }
            showTcpTransportRiskDialog = true
        } else {
            applyTurnTransport(transport)
        }
    }

    LaunchedEffect(effectiveVkAuthMode, extraWorkers) {
        if (effectiveVkAuthMode == RovsConstants.VkAuth.MODE_AUTO_JS && extraWorkers) {
            settingsStore.saveExtraWorkers(false)
        }
    }

    LaunchedEffect(initialized, participantMode, linkHashes, linkTokenActive, vkAuthMode, savedHashMode) {
        if (!initialized || !participantMode) return@LaunchedEffect
        when {
            linkHashes.isNotEmpty() && vkAuthMode == RovsConstants.VkAuth.MODE_AUTO_JS ->
                applyWorkMode(RovsConstants.VkAuth.MODE_CALLS)
            linkTokenActive && savedHashMode == RovsConstants.VkAutoHash.MODE_MANUAL ->
                applyHashMode(RovsConstants.VkAutoHash.MODE_AUTO_API)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = V2Sizes.ScreenPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        V2TopBar(
            onBack = onBack,
            title = "Настройки",
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 480.dp)
                .verticalScroll(rememberScrollState())
                .padding(bottom = V2Spacing.Xxl),
            verticalArrangement = Arrangement.spacedBy(V2Spacing.Sm),
        ) {
            V2HeroCard(
                title = "RoVS",
                version = version,
                showGithub = true,
                onGithubClick = {
                    val url = RovsConstants.Links.REPOSITORY
                    runCatching {
                        android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            .let { context.startActivity(it) }
                    }
                },
            )

            V2SettingsSection("Подключение")

            V2DropdownSetting(
                title = "Режим интерфейса",
                value = if (ownerMode) "Владелец" else "Участник",
                options = listOf("Владелец", "Участник"),
                onSelected = { label -> scope.launch { settingsStore.saveUiOwnerMode(label == "Владелец") } },
            )
            if (!ownerMode) {
                V2SwitchSetting(
                    title = "Показывать вкладку «Логи»",
                    checked = participantShowLogs,
                    onCheckedChange = { checked -> scope.launch { settingsStore.saveParticipantShowLogs(checked) } },
                )
            }
            V2ActionSetting(title = "Туннель", action = "Настроить", onAction = onOpenTunnelSettings)
            V2ActionSetting(title = "Монитор ресурсов", action = "Открыть", onAction = onOpenResourceMonitor)
            V2ActionSetting(title = "Версия и обновления", action = "Открыть", onAction = onVersionClick)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(V2Spacing.Sm),
            ) {
                V2PillButton(
                    text = "Владелец",
                    onClick = {
                        if (participantMode) {
                            scope.launch { settingsStore.saveRovsLinkMode(false) }
                        }
                    },
                    style = if (participantMode) V2PillStyle.Outline else V2PillStyle.Contrast,
                    modifier = Modifier.weight(1f),
                    height = 44.dp,
                )
                V2PillButton(
                    text = "Участник",
                    onClick = {
                        if (!participantMode) {
                            scope.launch { settingsStore.saveRovsLinkMode(true) }
                        }
                    },
                    style = if (participantMode) V2PillStyle.Contrast else V2PillStyle.Outline,
                    modifier = Modifier.weight(1f),
                    height = 44.dp,
                )
            }

            if (participantMode) {
                if (linkHashes.isNotEmpty()) {
                    // the owner's hashes (never shown) plus the participant's own, edited in one sheet
                    V2ActionSetting(
                        title = "VK хеши",
                        action = "От владельца: ${linkHashes.count { it !in linkHashesRemoved }} · свои: $filledHashCount",
                        onAction = { showHashesDialog = true },
                    )
                } else if (linkTokenActive) {
                    V2SettingRow(title = "VK токен активен")
                }
                V2SwitchSetting(
                    title = "Логи участника",
                    checked = participantShowLogs,
                    onCheckedChange = { checked ->
                        scope.launch { settingsStore.saveParticipantShowLogs(checked) }
                    },
                )
            }

            if (effectiveVkAuthMode != RovsConstants.VkAuth.MODE_AUTO_JS) {
                V2SwitchSetting(
                    title = "Экстра потоки",
                    checked = extraWorkers,
                    enabled = !tunnelRunning,
                    onCheckedChange = { checked ->
                        scope.launch { settingsStore.saveExtraWorkers(checked) }
                    },
                    onInfoClick = { showExtraWorkersInfoDialog = true },
                )
            }
            // Режим хешей + под-действие (соединять только для ручных хешей)
            if (effectiveVkAuthMode != RovsConstants.VkAuth.MODE_WORKSPACE && hashSettingsLoaded && (!participantMode || linkHashes.isEmpty())) {
                val showHashSubAction = !participantMode || !linkTokenActive
                val joinWithManualHashes = !autoHashMode && showHashSubAction

                if (joinWithManualHashes) {
                    // Соединяем только для хешей (ручной режим)
                    V2Card(
                        shape = V2Shapes.Row,
                        color = colors.bottomSurface,
                        borderColor = null,
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Режим хешей",
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = V2BodyFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                ),
                                color = colors.textPrimary,
                            )
                            V2SquareIconButton(
                                icon = Icons.AutoMirrored.Filled.HelpOutline,
                                contentDescription = "Подробнее",
                                onClick = { showHashModeGeneralDialog = true },
                                size = 30.dp,
                                iconSize = 16.dp,
                                shape = V2Shapes.Pill,
                                backgroundColor = Color.Transparent,
                                contentColor = colors.textMuted,
                            )
                            V2DropdownPill(
                                value = hashModeLabel(effectiveHashMode),
                                options = hashModeOptions,
                                onSelected = { label -> requestHashMode(hashModeKey(label)) },
                                onInfo = { label -> showHashModeDetailDialog = hashModeKey(label) },
                            )
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            thickness = 1.dp,
                            color = colors.field,
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { showHashesDialog = true },
                                )
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Ручные VK хеши",
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = V2BodyFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                ),
                                color = colors.textPrimary,
                            )
                            Text(
                                text = if (filledHashCount > 0) "Заполнено: $filledHashCount" else "Настроить",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = V2BodyFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                ),
                                color = colors.textSecondary,
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(V2Sizes.IconSmall),
                            )
                        }
                    }
                } else {
                    // Режим хешей отдельной плашкой
                    V2Card(
                        shape = V2Shapes.Row,
                        color = colors.bottomSurface,
                        borderColor = null,
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Режим хешей",
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = V2BodyFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                ),
                                color = colors.textPrimary,
                            )
                            V2SquareIconButton(
                                icon = Icons.AutoMirrored.Filled.HelpOutline,
                                contentDescription = "Подробнее",
                                onClick = { showHashModeGeneralDialog = true },
                                size = 30.dp,
                                iconSize = 16.dp,
                                shape = V2Shapes.Pill,
                                backgroundColor = Color.Transparent,
                                contentColor = colors.textMuted,
                            )
                            V2DropdownPill(
                                value = hashModeLabel(effectiveHashMode),
                                options = hashModeOptions,
                                onSelected = { label -> requestHashMode(hashModeKey(label)) },
                                onInfo = { label -> showHashModeDetailDialog = hashModeKey(label) },
                            )
                        }
                    }

                    // Для остальных режимов (Авто ВК / Интерактивный) выводим токен/авторизацию отдельной плашкой
                    if (showHashSubAction) {
                        if (vkTokenActive) {
                            V2Card(
                                shape = V2Shapes.Row,
                                color = colors.bottomSurface,
                                borderColor = null,
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 60.dp)
                                        .padding(horizontal = 18.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = "Сбросить VK токен",
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontFamily = V2BodyFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp,
                                        ),
                                        color = colors.textPrimary,
                                    )
                                    V2PillButton(
                                        text = "Сбросить",
                                        onClick = { showVkRevokeDialog = true },
                                        style = V2PillStyle.Danger,
                                        height = 38.dp,
                                        horizontalPadding = 16.dp,
                                        fontSize = 14.sp,
                                    )
                                }
                            }
                        } else {
                            V2Card(
                                shape = V2Shapes.Row,
                                color = colors.bottomSurface,
                                borderColor = null,
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 60.dp)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = onVkAuthRequested,
                                        )
                                        .padding(horizontal = 18.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = "VK авторизация",
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontFamily = V2BodyFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp,
                                        ),
                                        color = colors.textPrimary,
                                    )
                                    Text(
                                        text = "Войти",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = V2BodyFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                        ),
                                        color = colors.textSecondary,
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Режим работы
            V2DropdownSetting(
                title = "Режим работы",
                value = workModeLabel(effectiveVkAuthMode),
                options = workModeOptions,
                onTitleInfo = { showWorkModeGeneralDialog = true },
                onInfo = { label -> showWorkModeDetailDialog = workModeKey(label) },
                onSelected = { label -> requestWorkMode(workModeKey(label)) },
            )

            // Маскировка
            V2DropdownSetting(
                title = "Маскировка",
                value = when (srtpMode) {
                    RovsConstants.SrtpMode.WRAP -> "WRAP-SRTP"
                    RovsConstants.SrtpMode.DTLS -> "DTLS-SRTP"
                    else -> "Авто"
                },
                options = listOf("WRAP-SRTP", "DTLS-SRTP", "Авто"),
                onSelected = { label ->
                    val mode = when (label) {
                        "WRAP-SRTP" -> RovsConstants.SrtpMode.WRAP
                        "DTLS-SRTP" -> RovsConstants.SrtpMode.DTLS
                        else -> RovsConstants.SrtpMode.AUTO
                    }
                    scope.launch { settingsStore.saveSrtpMode(mode) }
                },
            )

            // Транспорт
            V2DropdownSetting(
                title = "Транспорт",
                value = if (turnTransport == RovsConstants.Tunnel.TURN_TRANSPORT_TCP_TLS) "TCP" else "UDP",
                options = listOf("UDP", "TCP"),
                onTitleInfo = { showTurnTransportGeneralDialog = true },
                onInfo = { label -> showTurnTransportDetailDialog = transportKey(label) },
                onSelected = { label -> requestTurnTransport(transportKey(label)) },
            )

            if (effectiveVkAuthMode == RovsConstants.VkAuth.MODE_CAPTCHA) {
                V2SwitchSetting(
                    title = if (autoCaptchaEnabled) "Авто капча" else "Ручная капча",
                    checked = autoCaptchaEnabled,
                    enabled = !tunnelRunning,
                    onCheckedChange = { enabled ->
                        autoCaptchaEnabled = enabled
                        scope.launch {
                            if (enabled) {
                                settingsStore.saveCaptchaMode("auto")
                                settingsStore.saveCaptchaSolveMethod("auto")
                            } else {
                                val mode = if (useWVCaptcha) "wv" else "rjs"
                                settingsStore.saveCaptchaMode(mode)
                                settingsStore.saveCaptchaSolveMethod(if (mode == "wv" && isManualMode) "manual" else "auto")
                            }
                        }
                    },
                )
                if (!autoCaptchaEnabled) {
                    V2DropdownSetting(
                        title = "Метод обхода капчи",
                        value = if (useWVCaptcha) "WBV" else "RJS",
                        options = listOf("WBV", "RJS"),
                        enabled = !tunnelRunning,
                        onSelected = { label ->
                            val useWv = label == "WBV"
                            useWVCaptcha = useWv
                            isManualMode = if (useWv) wbvManualMode else false
                            scope.launch {
                                settingsStore.saveCaptchaMode(if (useWv) "wv" else "rjs")
                                settingsStore.saveCaptchaSolveMethod(if (useWv && wbvManualMode) "manual" else "auto")
                            }
                        },
                    )
                    if (useWVCaptcha) {
                        V2DropdownSetting(
                            title = "Режим обхода",
                            value = if (isManualMode) "Ручной" else "Авто",
                            options = listOf("Ручной", "Авто"),
                            enabled = !tunnelRunning,
                            onSelected = { label ->
                                val manual = label == "Ручной"
                                isManualMode = manual
                                wbvManualMode = manual
                                scope.launch {
                                    settingsStore.saveWbvCaptchaSolveMethod(if (manual) "manual" else "auto")
                                }
                            },
                        )
                    } else {
                        V2SettingRow(title = "Режим обхода") {
                            Text(text = "Авто", color = V2Theme.colors.textSecondary)
                        }
                    }
                }
            }

            if (!participantMode) {
                V2ActionSetting(
                    title = "TURN подсети",
                    action = "Настроить",
                    onAction = { showTurnSubnetsDialog = true },
                )
            }

            // Отпечаток
            V2DropdownSetting(
                title = "Отпечаток",
                value = fingerprintLabels.firstOrNull { it.first == activeFingerprint }?.second ?: "Firefox",
                options = fingerprintLabels.map { it.second },
                onSelected = { label ->
                    fingerprintLabels.firstOrNull { it.second == label }?.first?.let { key ->
                        scope.launch { settingsStore.saveFingerprint(key) }
                    }
                },
            )

            V2SwitchSetting(
                title = "Автопауза при Wi-Fi",
                checked = autoPauseOnWifi,
                onCheckedChange = { checked ->
                    scope.launch { settingsStore.saveAutoPauseOnWifi(checked) }
                },
                onInfoClick = { showAutoPauseInfoDialog = true },
            )

            val wifiListCount = rovs.censorship.ru.decodeWifiSsids(wifiNetworkListSsids).size
            val wifiListLabel = if (wifiNetworkListMode == "blacklist") "Чёрный" else "Белый"
            V2ActionSetting(
                title = "Wi-Fi списки",
                action = "$wifiListLabel · $wifiListCount",
                onAction = { showWifiNetworkListDialog = true },
            )

            val saverModes = rovs.censorship.ru.BatterySaver.MODES
            V2DropdownSetting(
                title = rovs.censorship.ru.BatterySaver.TITLE,
                value = saverModes.firstOrNull { it.first == batterySaverMode }?.second ?: saverModes.first().second,
                options = saverModes.map { it.second },
                onSelected = { label ->
                    saverModes.firstOrNull { it.second == label }?.let { (mode, _) ->
                        scope.launch { settingsStore.saveBatterySaverMode(mode) }
                    }
                },
                onTitleInfo = { showBatterySaverInfoDialog = true },
            )

            // the level counts only in «Свой уровень»; «Авто» follows the phone's battery saver, so it is shown greyed
            if (batterySaverMode != rovs.censorship.ru.BatterySaver.MODE_OFF) {
                val choices = (rovs.censorship.ru.BatterySaver.PERCENT_CHOICES + batterySaverPercent).distinct().sorted()
                V2DropdownSetting(
                    title = rovs.censorship.ru.BatterySaver.LEVEL_TITLE,
                    value = "≤ $batterySaverPercent %",
                    enabled = batterySaverMode == rovs.censorship.ru.BatterySaver.MODE_LEVEL,
                    options = choices.map { "≤ $it %" },
                    onSelected = { label ->
                        choices.firstOrNull { "≤ $it %" == label }?.let { percent ->
                            scope.launch { settingsStore.saveBatterySaverPercent(percent) }
                        }
                    },
                )
            }

            V2SettingsSection("Приложение")

            V2SwitchSetting(
                title = "Логи",
                checked = loggingEnabled,
                onCheckedChange = { checked ->
                    TunnelManager.isLoggingEnabled = checked
                    scope.launch { settingsStore.saveLoggingEnabled(checked) }
                },
            )

            V2DropdownSetting(
                title = "Тема оформления",
                value = when (themeMode) {
                    RovsConstants.Theme.MODE_LIGHT -> "Светлая"
                    RovsConstants.Theme.MODE_DARK -> "Тёмная"
                    else -> "Системная"
                },
                options = listOf("Системная", "Тёмная", "Светлая"),
                onSelected = { label ->
                    val mode = when (label) {
                        "Светлая" -> RovsConstants.Theme.MODE_LIGHT
                        "Тёмная" -> RovsConstants.Theme.MODE_DARK
                        else -> RovsConstants.Theme.MODE_SYSTEM
                    }
                    scope.launch { settingsStore.saveThemeMode(mode) }
                },
            )

            V2DropdownSetting(
                title = "Дизайн",
                value = "Новый",
                options = listOf("Классический", "Новый"),
                onSelected = { label ->
                    if (label == "Классический") {
                        scope.launch { settingsStore.saveUiDesign(RovsConstants.Theme.DESIGN_CLASSIC) }
                    }
                },
            )

            V2ActionSetting(
                title = "Импорт и экспорт",
                action = "Открыть",
                onAction = { showImportExportDialog = true },
            )

            V2SettingRow(
                title = "О проекте",
                onClick = onAbout,
            ) {
                rovs.censorship.ru.ui.v2.components.V2Chevron()
            }

            Spacer(modifier = Modifier.height(V2Spacing.Xl))

            Text(
                text = "design by luminescq",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = V2AccentFamily),
                color = colors.textMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = V2Spacing.Sm),
            )
        }
    }

    if (showHashesDialog) {
        V2HashesDialog(
            ownerHashes = if (participantMode) linkHashes else emptyList(),
            removedOwnerHashes = linkHashesRemoved,
            onRemovedOwnerHashesChange = { removed -> scope.launch { settingsStore.saveLinkHashesRemoved(removed) } },
            hash1 = vkHash1,
            hash2 = vkHash2,
            hash3 = vkHash3,
            hash4 = vkHash4,
            hash5 = vkHash5,
            hash6 = vkHash6,
            validationResults = vkHashCheckResults,
            onValidationResultsChange = { results ->
                scope.launch {
                    settingsStore.saveVkHashCheckResults(VkHashValidationCodec.encode(results))
                }
            },
            onCheck = { hashes ->
                VkHashValidator.check(context, hashes, activeFingerprint, activeClientIds)
            },
            onAutoSave = { h1: String, h2: String, h3: String, h4: String, h5: String, h6: String ->
                vkHash1 = stripVkUrlStatic(h1)
                vkHash2 = stripVkUrlStatic(h2)
                vkHash3 = stripVkUrlStatic(h3)
                vkHash4 = stripVkUrlStatic(h4)
                vkHash5 = stripVkUrlStatic(h5)
                vkHash6 = stripVkUrlStatic(h6)
                scope.launch {
                    settingsStore.saveVkHashesOnly(
                        listOf(vkHash1, vkHash2, vkHash3, vkHash4, vkHash5, vkHash6)
                            .filter { it.isNotBlank() && it.length >= 16 }
                            .distinct()
                            .joinToString(","),
                    )
                }
            },
            onSave = { h1: String, h2: String, h3: String, h4: String, h5: String, h6: String ->
                vkHash1 = stripVkUrlStatic(h1)
                vkHash2 = stripVkUrlStatic(h2)
                vkHash3 = stripVkUrlStatic(h3)
                vkHash4 = stripVkUrlStatic(h4)
                vkHash5 = stripVkUrlStatic(h5)
                vkHash6 = stripVkUrlStatic(h6)
                scope.launch {
                    settingsStore.saveVkHashesOnly(
                        listOf(vkHash1, vkHash2, vkHash3, vkHash4, vkHash5, vkHash6)
                            .filter { it.isNotBlank() && it.length >= 16 }
                            .distinct()
                            .joinToString(","),
                    )
                }
            },
            onDismiss = { showHashesDialog = false },
        )
    }

    if (showImportExportDialog) {
        V2ImportExportDialog(
            settingsStore = settingsStore,
            onDismissRequest = { showImportExportDialog = false },
        )
    }

    if (showVkRevokeDialog) {
        V2VkTokenRevokeDialog(
            onCancel = { showVkRevokeDialog = false },
            onCopyToken = {
                val token = savedVkAccessToken.orEmpty()
                if (token.isNotBlank()) {
                    val clipboard = context.getSystemService(ClipboardManager::class.java)
                    if (clipboard != null) {
                        clipboard.setPrimaryClip(ClipData.newPlainText("VK token", token))
                        context.showRaisedToast("Токен VK скопирован", Toast.LENGTH_SHORT)
                    }
                }
            },
            onRevokeToken = {
                showVkRevokeDialog = false
                scope.launch { settingsStore.clearVkAccessToken() }
            },
        )
    }

    if (showHashModeGeneralDialog) {
        V2HashModeInfoDialog(mode = null, onDismiss = { showHashModeGeneralDialog = false })
    }
    showHashModeDetailDialog?.let { mode ->
        V2HashModeInfoDialog(mode = mode, onDismiss = { showHashModeDetailDialog = null })
    }
    if (showWorkModeGeneralDialog) {
        V2WorkModeInfoDialog(mode = null, onDismiss = { showWorkModeGeneralDialog = false })
    }
    showWorkModeDetailDialog?.let { mode ->
        V2WorkModeInfoDialog(mode = mode, onDismiss = { showWorkModeDetailDialog = null })
    }
    if (showBatterySaverInfoDialog) {
        rovs.censorship.ru.ui.v2.dialogs.V2BatterySaverInfoDialog(onDismiss = { showBatterySaverInfoDialog = false })
    }

    if (showAutoPauseInfoDialog) {
        V2WifiAutoPauseInfoDialog(onDismiss = { showAutoPauseInfoDialog = false })
    }
    if (showWifiNetworkListDialog) {
        V2WifiNetworkListDialog(
            settingsStore = settingsStore,
            onDismiss = { showWifiNetworkListDialog = false },
        )
    }
    if (showExtraWorkersInfoDialog) {
        V2ExtraWorkersInfoDialog(onDismiss = { showExtraWorkersInfoDialog = false })
    }
    if (showTurnSubnetsDialog) {
        V2TurnSubnetsDialog(
            selectedSubnetId = selectedTurnSubnet,
            turnSubnetIpLimit = turnSubnetIpLimit,
            onSelectSubnet = { id -> scope.launch { settingsStore.saveSelectedTurnSubnet(id) } },
            onSelectIpLimit = { limit -> scope.launch { settingsStore.saveTurnSubnetIpLimit(limit) } },
            onDismiss = { showTurnSubnetsDialog = false },
        )
    }
    if (showTurnTransportGeneralDialog) {
        V2TurnTransportInfoDialog(mode = null, onDismiss = { showTurnTransportGeneralDialog = false })
    }
    showTurnTransportDetailDialog?.let { transport ->
        V2TurnTransportInfoDialog(mode = transport, onDismiss = { showTurnTransportDetailDialog = null })
    }
    if (showAutoJsRiskDialog) {
        V2AutoVkRiskDialog(
            requireAcknowledgement = true,
            onAcknowledge = {
                showAutoJsRiskDialog = false
                pendingAutoJsSelection?.invoke()
                pendingAutoJsSelection = null
            },
            onDoNotRemind = {
                scope.launch { settingsStore.saveAutoJsRiskAcknowledged(true) }
                showAutoJsRiskDialog = false
                pendingAutoJsSelection?.invoke()
                pendingAutoJsSelection = null
            },
        )
    }
    if (showTcpTransportRiskDialog) {
        V2TcpTransportRiskDialog(
            onAcknowledge = {
                showTcpTransportRiskDialog = false
                pendingTcpTransportSelection?.invoke()
                pendingTcpTransportSelection = null
            },
            onDoNotRemind = {
                scope.launch { settingsStore.saveTcpTransportRiskAcknowledged(true) }
                showTcpTransportRiskDialog = false
                pendingTcpTransportSelection?.invoke()
                pendingTcpTransportSelection = null
            },
        )
    }
}

@Composable
private fun V2SettingsSection(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium.copy(
            fontFamily = V2BodyFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 12.sp,
            letterSpacing = 1.sp,
        ),
        color = V2Theme.colors.textMuted,
        modifier = Modifier.padding(start = 4.dp, top = V2Spacing.Xs),
    )
}
