package com.sahintaksi.app

import android.Manifest
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AirportShuttle
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.FlightLand
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// VIP Turizm & Lüks Transfer Renk Paleti
private val VipGold = Color(0xFFF59E0B)
private val VipGoldLight = Color(0xFFFBBF24)
private val VipDarkBg = Color(0xFF0B1120)
private val VipCardBg = Color(0xFF152036)
private val VipCardBorder = Color(0xFF263554)
private val VipEmerald = Color(0xFF10B981)
private val VipTextPrimary = Color(0xFFF8FAFC)
private val VipTextSecondary = Color(0xFF94A3B8)

/**
 * Ana VIP Transfer Çağrı, Canlı Araç Takip ve Geçmiş Talepler Ekranı.
 * Çoklu dil (TR / EN / AR) ve RTL (Sağdan Sola Arapça) düzenini otomatik uygular.
 */
@Composable
fun CallAndTrackScreen(viewModel: TrackingViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val hostContext = LocalContext.current
    val localizedContext = remember(uiState.language, hostContext) {
        viewModel.getLocalizedContext(hostContext)
    }

    var pendingCallAfterPermission by remember { mutableStateOf(false) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

        if (granted) {
            if (pendingCallAfterPermission) {
                viewModel.requestVehicleAndSendWhatsApp(hostContext)
            } else {
                viewModel.refreshLocationOnly()
            }
        } else {
            viewModel.onPermissionDenied()
        }
        pendingCallAfterPermission = false
    }

    val requestPermissionsAndRun: (Boolean) -> Unit = { triggerWhatsAppCall ->
        if (viewModel.hasLocationPermission()) {
            if (triggerWhatsAppCall) {
                viewModel.requestVehicleAndSendWhatsApp(hostContext)
            } else {
                viewModel.refreshLocationOnly()
            }
        } else {
            pendingCallAfterPermission = triggerWhatsAppCall
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides uiState.language.layoutDirection) {
        if (uiState.isSettingsDialogOpen) {
            DispatchSettingsDialog(
                localizedContext = localizedContext,
                initialPhone = uiState.dispatchWhatsAppNumber,
                initialApiUrl = uiState.trackingApiUrl,
                onDismiss = viewModel::closeSettingsDialog,
                onSave = viewModel::saveDispatchSettings,
                onResetDefaults = viewModel::resetDispatchSettings
            )
        }

        Scaffold(
            containerColor = VipDarkBg,
            topBar = {
                VipTopHeader(
                    localizedContext = localizedContext,
                    selectedLanguage = uiState.language,
                    onSelectLanguage = viewModel::selectLanguage,
                    onOpenSettings = viewModel::openSettingsDialog
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // 4 Aşamalı Canlı Çağrı Durumu Çubuğu
                CallStatusStepperBanner(
                    localizedContext = localizedContext,
                    callStatus = uiState.callStatus
                )

                // Bilgi / Uyarı Bandı
                AnimatedVisibility(visible = uiState.bannerMessageRes != null) {
                    uiState.bannerMessageRes?.let { msgRes ->
                        Surface(
                            color = Color(0xFF3B2A14),
                            border = BorderStroke(1.dp, VipGold.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .clickable { viewModel.clearBannerMessage() }
                        ) {
                            Text(
                                text = localizedContext.getString(msgRes),
                                color = VipGoldLight,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                // 3 Sekme: 1) Transfer Çağır | 2) Aracı Takip Et | 3) Taleplerim
                TabRow(
                    selectedTabIndex = uiState.activeTab.ordinal,
                    containerColor = VipCardBg,
                    contentColor = VipGold,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tabPositions[uiState.activeTab.ordinal]),
                            height = 3.dp,
                            color = VipGold
                        )
                    }
                ) {
                    Tab(
                        selected = uiState.activeTab == ActiveScreenTab.CALL_TRANSFER,
                        onClick = { viewModel.selectTab(ActiveScreenTab.CALL_TRANSFER) },
                        text = {
                            Text(
                                text = localizedContext.getString(R.string.tab_call),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontSize = 12.sp
                            )
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.MyLocation,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                    Tab(
                        selected = uiState.activeTab == ActiveScreenTab.TRACK_VEHICLE,
                        onClick = { viewModel.selectTab(ActiveScreenTab.TRACK_VEHICLE) },
                        text = {
                            Text(
                                text = localizedContext.getString(R.string.tab_track),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontSize = 12.sp
                            )
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.DirectionsCar,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                    Tab(
                        selected = uiState.activeTab == ActiveScreenTab.TRIP_HISTORY,
                        onClick = { viewModel.selectTab(ActiveScreenTab.TRIP_HISTORY) },
                        text = {
                            Text(
                                text = localizedContext.getString(R.string.tab_history),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontSize = 12.sp
                            )
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                }

                when (uiState.activeTab) {
                    ActiveScreenTab.CALL_TRANSFER -> {
                        CallTransferTabContent(
                            localizedContext = localizedContext,
                            hostContext = hostContext,
                            uiState = uiState,
                            onSelectVehicleClass = viewModel::selectVehicleClass,
                            onSelectScenario = viewModel::selectTourismScenario,
                            onGuestNameChange = viewModel::updateGuestNameInput,
                            onFlightCodeChange = viewModel::updateFlightCodeInput,
                            onAdjustPassengers = viewModel::adjustPassengerCount,
                            onAdjustLuggage = viewModel::adjustLuggageCount,
                            onDestinationChange = viewModel::updateDestinationInput,
                            onPassengerNoteChange = viewModel::updatePassengerLuggageInput,
                            onCallVehicleClick = { requestPermissionsAndRun(true) },
                            onRefreshLocationClick = { requestPermissionsAndRun(false) },
                            onOpenTrackingTab = { viewModel.selectTab(ActiveScreenTab.TRACK_VEHICLE) },
                            onCopyCoordinates = { loc ->
                                WhatsAppHelper.copyLocationToClipboard(hostContext, loc)
                                viewModel.notifyCoordinatesCopied()
                            },
                            onOpenPassengerMap = { loc ->
                                WhatsAppHelper.openCoordinatesInGoogleMaps(
                                    context = hostContext,
                                    latitude = loc.latitude,
                                    longitude = loc.longitude,
                                    label = localizedContext.getString(R.string.card_passenger_location)
                                )
                            }
                        )
                    }

                    ActiveScreenTab.TRACK_VEHICLE -> {
                        VehicleTrackingTabContent(
                            localizedContext = localizedContext,
                            hostContext = hostContext,
                            uiState = uiState,
                            onToggleMode = viewModel::toggleTrackingSourceMode,
                            onStartTracking = viewModel::startVehicleTracking,
                            onStopTracking = viewModel::stopVehicleTracking,
                            onContactWhatsAppAgain = { requestPermissionsAndRun(true) }
                        )
                    }

                    ActiveScreenTab.TRIP_HISTORY -> {
                        TripHistoryTabContent(
                            localizedContext = localizedContext,
                            hostContext = hostContext,
                            historyItems = uiState.historyItems,
                            onLoadIntoForm = viewModel::loadHistoryItemIntoForm,
                            onClearHistory = viewModel::clearHistory
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VipTopHeader(
    localizedContext: Context,
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onOpenSettings: () -> Unit
) {
    Surface(
        color = VipCardBg,
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(listOf(VipGold, Color(0xFFD97706)))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.DirectionsCar,
                        contentDescription = null,
                        tint = Color(0xFF0B1120),
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = localizedContext.getString(R.string.app_name),
                        color = VipTextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = localizedContext.getString(R.string.app_subtitle),
                        color = VipGoldLight,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AppLanguage.entries.forEach { lang ->
                    val isSelected = lang == selectedLanguage
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) VipGold else Color(0xFF0F172A),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) VipGold else VipCardBorder
                        ),
                        modifier = Modifier.clickable { onSelectLanguage(lang) }
                    ) {
                        Text(
                            text = lang.badgeLabel,
                            color = if (isSelected) Color(0xFF0B1120) else VipTextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = localizedContext.getString(R.string.settings_title),
                        tint = VipTextSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CallStatusStepperBanner(
    localizedContext: Context,
    callStatus: CallStatusStep
) {
    val accentColor = when (callStatus) {
        CallStatusStep.IDLE -> VipTextSecondary
        CallStatusStep.FETCHING_LOCATION -> VipGoldLight
        CallStatusStep.WHATSAPP_READY -> VipGold
        CallStatusStep.VEHICLE_EN_ROUTE -> VipEmerald
        CallStatusStep.VEHICLE_ARRIVING -> VipEmerald
    }

    Surface(
        color = Color(0xFF10192D),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = localizedContext.getString(callStatus.statusTextRes),
                    color = VipTextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (step in 1..4) {
                    val active = callStatus.stepNumber >= step
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (active) accentColor else VipCardBorder)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CallTransferTabContent(
    localizedContext: Context,
    hostContext: Context,
    uiState: TransferUiState,
    onSelectVehicleClass: (VipVehicleClass) -> Unit,
    onSelectScenario: (TourismScenario) -> Unit,
    onGuestNameChange: (String) -> Unit,
    onFlightCodeChange: (String) -> Unit,
    onAdjustPassengers: (Int) -> Unit,
    onAdjustLuggage: (Int) -> Unit,
    onDestinationChange: (String) -> Unit,
    onPassengerNoteChange: (String) -> Unit,
    onCallVehicleClick: () -> Unit,
    onRefreshLocationClick: () -> Unit,
    onOpenTrackingTab: () -> Unit,
    onCopyCoordinates: (PassengerLocation) -> Unit,
    onOpenPassengerMap: (PassengerLocation) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Ana Büyük "ARAÇ ÇAĞIR / KONUM GÖNDER" + Doğrudan Arama Kartı
        Card(
            colors = CardDefaults.cardColors(containerColor = VipCardBg),
            border = BorderStroke(1.dp, VipGold.copy(alpha = 0.45f)),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onCallVehicleClick,
                    enabled = !uiState.isFetchingLocation,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VipGold,
                        contentColor = Color(0xFF0B1120),
                        disabledContainerColor = VipGold.copy(alpha = 0.5f),
                        disabledContentColor = Color(0xFF0B1120)
                    ),
                    contentPadding = PaddingValues(vertical = 18.dp, horizontal = 20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (uiState.isFetchingLocation) {
                        CircularProgressIndicator(
                            color = Color(0xFF0B1120),
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = localizedContext.getString(R.string.btn_getting_location),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = localizedContext.getString(R.string.btn_call_vehicle),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                // Doğrudan Telefonla Arama & Canlı Takip Geçişi
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            WhatsAppHelper.openPhoneDialer(
                                hostContext,
                                uiState.dispatchWhatsAppNumber
                            )
                        },
                        border = BorderStroke(1.dp, VipCardBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Call,
                            contentDescription = null,
                            tint = VipGoldLight,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = localizedContext.getString(R.string.btn_call_driver_phone),
                            color = VipTextPrimary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (uiState.isTrackingActive) {
                        OutlinedButton(
                            onClick = onOpenTrackingTab,
                            border = BorderStroke(1.dp, VipEmerald),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DirectionsCar,
                                contentDescription = null,
                                tint = VipEmerald,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = localizedContext.getString(R.string.tab_track),
                                color = VipEmerald,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 2. VIP Araç Filosu Sınıfı Seçici (Vito VIP / Sprinter / Executive Sedan)
        Card(
            colors = CardDefaults.cardColors(containerColor = VipCardBg),
            border = BorderStroke(1.dp, VipCardBorder),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = localizedContext.getString(R.string.section_vehicle_class),
                    color = VipGoldLight,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    VipVehicleClass.entries.forEach { vClass ->
                        val selected = uiState.selectedVehicleClass == vClass
                        val icon = when (vClass) {
                            VipVehicleClass.VITO_VIP -> Icons.Default.AirportShuttle
                            VipVehicleClass.SPRINTER_MINIBUS -> Icons.Default.Groups
                            VipVehicleClass.EXECUTIVE_SEDAN -> Icons.Default.DirectionsCar
                        }
                        Surface(
                            color = if (selected) Color(0xFF271F10) else Color(0xFF0F172A),
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) VipGold else VipCardBorder
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .width(158.dp)
                                .clickable { onSelectVehicleClass(vClass) }
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) VipGold else VipTextSecondary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = localizedContext.getString(vClass.titleRes),
                                    color = VipTextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = localizedContext.getString(vClass.capacitySubtitleRes),
                                    color = if (selected) VipGoldLight else VipTextSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Hızlı Turizm Senaryoları (Chips)
        Card(
            colors = CardDefaults.cardColors(containerColor = VipCardBg),
            border = BorderStroke(1.dp, VipCardBorder),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = localizedContext.getString(R.string.section_quick_scenarios),
                    color = VipGoldLight,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TourismScenario.entries.forEach { scenario ->
                        val selected = uiState.selectedScenario == scenario
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectScenario(scenario) },
                            label = {
                                Text(
                                    text = localizedContext.getString(scenario.chipLabelRes),
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = Color(0xFF0F172A),
                                labelColor = VipTextPrimary,
                                selectedContainerColor = VipGold,
                                selectedLabelColor = Color(0xFF0B1120)
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = VipCardBorder,
                                selectedBorderColor = VipGold
                            )
                        )
                    }
                }
            }
        }

        // 4. Karşılama Tabelası, Uçuş Kodu, Yolcu/Valiz Sayaçları ve Rota Bilgileri
        Card(
            colors = CardDefaults.cardColors(containerColor = VipCardBg),
            border = BorderStroke(1.dp, VipCardBorder),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = localizedContext.getString(R.string.section_trip_details),
                    color = VipGoldLight,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )

                // Yolcu & Bagaj Hızlı Sayaçları
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CounterStepperBox(
                        label = localizedContext.getString(R.string.label_passengers_count),
                        count = uiState.passengerCount,
                        icon = Icons.Default.Groups,
                        onDecrement = { onAdjustPassengers(-1) },
                        onIncrement = { onAdjustPassengers(1) },
                        modifier = Modifier.weight(1f)
                    )
                    CounterStepperBox(
                        label = localizedContext.getString(R.string.label_luggage_count),
                        count = uiState.luggageCount,
                        icon = Icons.Default.Luggage,
                        onDecrement = { onAdjustLuggage(-1) },
                        onIncrement = { onAdjustLuggage(1) },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Misafir / Karşılama Tabelası Adı
                OutlinedTextField(
                    value = uiState.guestNameInput,
                    onValueChange = onGuestNameChange,
                    label = { Text(localizedContext.getString(R.string.label_guest_name)) },
                    placeholder = { Text(localizedContext.getString(R.string.hint_guest_name)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Badge,
                            contentDescription = null,
                            tint = VipGold
                        )
                    },
                    singleLine = true,
                    colors = vipTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Uçuş Kodu / Karşılama Saati
                OutlinedTextField(
                    value = uiState.flightCodeInput,
                    onValueChange = onFlightCodeChange,
                    label = { Text(localizedContext.getString(R.string.label_flight_code)) },
                    placeholder = { Text(localizedContext.getString(R.string.hint_flight_code)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.FlightLand,
                            contentDescription = null,
                            tint = VipGold
                        )
                    },
                    singleLine = true,
                    colors = vipTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Gidilecek Yer / Rota
                OutlinedTextField(
                    value = uiState.destinationInput,
                    onValueChange = onDestinationChange,
                    label = { Text(localizedContext.getString(R.string.label_destination)) },
                    placeholder = { Text(localizedContext.getString(R.string.hint_destination)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Route,
                            contentDescription = null,
                            tint = VipGold
                        )
                    },
                    singleLine = false,
                    maxLines = 2,
                    colors = vipTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Özel İstek / Ekstra Not
                OutlinedTextField(
                    value = uiState.passengerLuggageInput,
                    onValueChange = onPassengerNoteChange,
                    label = { Text(localizedContext.getString(R.string.label_passengers_luggage)) },
                    placeholder = { Text(localizedContext.getString(R.string.hint_passengers_luggage)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Luggage,
                            contentDescription = null,
                            tint = VipGold
                        )
                    },
                    singleLine = true,
                    colors = vipTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 5. Anlık Yolcu GPS Konumu & Açık Adres Önizleme Kartı
        Card(
            colors = CardDefaults.cardColors(containerColor = VipCardBg),
            border = BorderStroke(1.dp, VipCardBorder),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.GpsFixed,
                            contentDescription = null,
                            tint = VipEmerald,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = localizedContext.getString(R.string.card_passenger_location),
                            color = VipTextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                    }

                    IconButton(
                        onClick = onRefreshLocationClick,
                        enabled = !uiState.isFetchingLocation
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = localizedContext.getString(R.string.btn_refresh_location),
                            tint = VipGoldLight
                        )
                    }
                }

                val loc = uiState.passengerLocation
                if (loc == null) {
                    Text(
                        text = localizedContext.getString(R.string.location_not_fetched),
                        color = VipTextSecondary,
                        fontSize = 13.sp
                    )
                } else {
                    Text(
                        text = loc.readableAddress
                            ?: localizedContext.getString(R.string.address_unavailable),
                        color = VipTextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    val accuracyInfo = loc.accuracyMeters?.let { " (±${it.toInt()}m)" } ?: ""
                    Text(
                        text = "GPS: ${loc.formattedCoordinates}$accuracyInfo",
                        color = VipTextSecondary,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onOpenPassengerMap(loc) },
                            border = BorderStroke(1.dp, VipCardBorder),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = VipGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Google Maps",
                                color = VipTextPrimary,
                                fontSize = 12.sp
                            )
                        }

                        OutlinedButton(
                            onClick = { onCopyCoordinates(loc) },
                            border = BorderStroke(1.dp, VipCardBorder),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = null,
                                tint = VipGoldLight,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = localizedContext.getString(R.string.btn_copy_coords),
                                color = VipTextPrimary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VehicleTrackingTabContent(
    localizedContext: Context,
    hostContext: Context,
    uiState: TransferUiState,
    onToggleMode: (Boolean) -> Unit,
    onStartTracking: () -> Unit,
    onStopTracking: () -> Unit,
    onContactWhatsAppAgain: () -> Unit
) {
    val snapshot = uiState.vehicleSnapshot
    val passengerLat = uiState.passengerLocation?.latitude ?: AppConfig.DEFAULT_FALLBACK_LAT
    val passengerLng = uiState.passengerLocation?.longitude ?: AppConfig.DEFAULT_FALLBACK_LNG

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Veri Kaynağı Seçici: Canlı Simülasyon <-> Gerçek Backend (API)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = uiState.useSimulationMode,
                onClick = { onToggleMode(true) },
                label = {
                    Text(
                        text = localizedContext.getString(R.string.mode_simulation),
                        fontSize = 12.sp
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = VipCardBg,
                    labelColor = VipTextSecondary,
                    selectedContainerColor = VipGold,
                    selectedLabelColor = Color(0xFF0B1120)
                ),
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = !uiState.useSimulationMode,
                onClick = { onToggleMode(false) },
                label = {
                    Text(
                        text = localizedContext.getString(R.string.mode_remote_api),
                        fontSize = 12.sp
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = VipCardBg,
                    labelColor = VipTextSecondary,
                    selectedContainerColor = VipGold,
                    selectedLabelColor = Color(0xFF0B1120)
                ),
                modifier = Modifier.weight(1f)
            )
        }

        // Canlı Radar / Rota Yaklaşım Görselleştirme Kartı
        Card(
            colors = CardDefaults.cardColors(containerColor = VipCardBg),
            border = BorderStroke(1.dp, VipCardBorder),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = localizedContext.getString(R.string.route_progress_title),
                        color = VipGoldLight,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    if (snapshot != null) {
                        Text(
                            text = "${snapshot.speedKmh.toInt()} km/h • ${snapshot.bearingDegrees.toInt()}°",
                            color = VipEmerald,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                LiveRouteTelemetryCanvas(
                    progress = snapshot?.progressFraction ?: 0f,
                    isTracking = uiState.isTrackingActive
                )

                Spacer(modifier = Modifier.height(12.dp))

                LinearProgressIndicator(
                    progress = { snapshot?.progressFraction ?: 0f },
                    color = VipEmerald,
                    trackColor = Color(0xFF0F172A),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }
        }

        // Mesafe, ETA ve Araç Detayları Kartı
        Card(
            colors = CardDefaults.cardColors(containerColor = VipCardBg),
            border = BorderStroke(1.dp, VipGold.copy(alpha = 0.35f)),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (snapshot != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricHighlightBox(
                            title = localizedContext.getString(R.string.label_distance),
                            value = LocationHelper.formatDistance(
                                snapshot.distanceMeters,
                                uiState.language.locale
                            ),
                            icon = Icons.Default.Navigation,
                            accent = VipGold,
                            modifier = Modifier.weight(1f)
                        )

                        val etaText = if (snapshot.etaMinutes <= 0) {
                            localizedContext.getString(R.string.unit_arriving_now)
                        } else {
                            localizedContext.getString(R.string.unit_minutes, snapshot.etaMinutes)
                        }

                        MetricHighlightBox(
                            title = localizedContext.getString(R.string.label_eta),
                            value = etaText,
                            icon = Icons.Default.Schedule,
                            accent = VipEmerald,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    HorizontalDivider(color = VipCardBorder)

                    // Kaptan ve Araç Bilgisi + Hızlı Telefon Arama İkonu
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = VipEmerald,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "${snapshot.vehicleModel} • ${snapshot.plateNumber}",
                                    color = VipTextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = snapshot.driverName,
                                    color = VipTextSecondary,
                                    fontSize = 13.sp
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                WhatsAppHelper.openPhoneDialer(
                                    hostContext,
                                    uiState.dispatchWhatsAppNumber
                                )
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Call,
                                contentDescription = localizedContext.getString(R.string.btn_call_driver_phone),
                                tint = VipGold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = localizedContext.getString(R.string.label_vehicle_coords),
                                color = VipTextSecondary,
                                fontSize = 11.sp
                            )
                            Text(
                                text = snapshot.formattedCoordinates,
                                color = VipTextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = localizedContext.getString(R.string.label_last_updated),
                                color = VipTextSecondary,
                                fontSize = 11.sp
                            )
                            Text(
                                text = snapshot.updatedAtTime,
                                color = VipGoldLight,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    // "Aracı Haritada Aç" Butonu
                    Button(
                        onClick = {
                            WhatsAppHelper.openCoordinatesInGoogleMaps(
                                context = hostContext,
                                latitude = snapshot.latitude,
                                longitude = snapshot.longitude,
                                label = "${snapshot.vehicleModel} (${snapshot.plateNumber})"
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VipGold,
                            contentColor = Color(0xFF0B1120)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Map,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = localizedContext.getString(R.string.btn_open_vehicle_in_maps),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }

                    // Şoför -> Yolcu Canlı Sürüş Rotası (Google Maps Directions)
                    OutlinedButton(
                        onClick = {
                            WhatsAppHelper.openRouteDirectionsInGoogleMaps(
                                context = hostContext,
                                originLat = snapshot.latitude,
                                originLng = snapshot.longitude,
                                destLat = passengerLat,
                                destLng = passengerLng
                            )
                        },
                        border = BorderStroke(1.dp, VipEmerald.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Directions,
                            contentDescription = null,
                            tint = VipEmerald,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = localizedContext.getString(R.string.btn_open_route_directions),
                            color = VipEmerald,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = VipGold)
                    }
                }

                // Takip Başlat / Durdur ve Şoföre WhatsApp'tan Yaz Aksiyonları
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (uiState.isTrackingActive) {
                        OutlinedButton(
                            onClick = onStopTracking,
                            border = BorderStroke(1.dp, VipCardBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Stop,
                                contentDescription = null,
                                tint = VipTextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = localizedContext.getString(R.string.btn_stop_tracking),
                                color = VipTextPrimary,
                                fontSize = 12.sp
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = onStartTracking,
                            border = BorderStroke(1.dp, VipEmerald),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = VipEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = localizedContext.getString(R.string.btn_start_demo_tracking),
                                color = VipEmerald,
                                fontSize = 12.sp
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onContactWhatsAppAgain,
                        border = BorderStroke(1.dp, VipGold.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = null,
                            tint = VipGoldLight,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = localizedContext.getString(R.string.btn_contact_whatsapp_again),
                            color = VipGoldLight,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TripHistoryTabContent(
    localizedContext: Context,
    hostContext: Context,
    historyItems: List<TransferHistoryItem>,
    onLoadIntoForm: (TransferHistoryItem) -> Unit,
    onClearHistory: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = localizedContext.getString(R.string.section_recent_requests),
                color = VipGoldLight,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            if (historyItems.isNotEmpty()) {
                TextButton(onClick = onClearHistory) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = null,
                        tint = VipTextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = localizedContext.getString(R.string.btn_clear_history),
                        color = VipTextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        }

        if (historyItems.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = VipCardBg),
                border = BorderStroke(1.dp, VipCardBorder),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = localizedContext.getString(R.string.history_empty),
                    color = VipTextSecondary,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(20.dp)
                )
            }
        } else {
            historyItems.forEach { item ->
                val vClass = VipVehicleClass.fromNameOrDefault(item.vehicleClassName)
                Card(
                    colors = CardDefaults.cardColors(containerColor = VipCardBg),
                    border = BorderStroke(1.dp, VipCardBorder),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = localizedContext.getString(vClass.titleRes),
                                color = VipGoldLight,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = item.createdAtFormatted,
                                color = VipTextSecondary,
                                fontSize = 12.sp
                            )
                        }

                        if (item.destination.isNotBlank()) {
                            Text(
                                text = "🏁 ${item.destination}",
                                color = VipTextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                        }

                        Text(
                            text = "📍 ${item.pickupAddress}",
                            color = VipTextSecondary,
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        val detailsLine = buildList {
                            add("${item.passengerCount} ${localizedContext.getString(R.string.label_passengers_count)}")
                            add("${item.luggageCount} ${localizedContext.getString(R.string.label_luggage_count)}")
                            if (item.flightCode.isNotBlank()) add("✈️ ${item.flightCode}")
                            if (item.guestName.isNotBlank()) add("🪪 ${item.guestName}")
                        }.joinToString(" • ")

                        Text(
                            text = detailsLine,
                            color = VipTextPrimary,
                            fontSize = 12.sp
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onLoadIntoForm(item) },
                                border = BorderStroke(1.dp, VipGold),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Replay,
                                    contentDescription = null,
                                    tint = VipGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = localizedContext.getString(R.string.btn_repeat_request),
                                    color = VipGoldLight,
                                    fontSize = 12.sp
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    WhatsAppHelper.openCoordinatesInGoogleMaps(
                                        context = hostContext,
                                        latitude = item.latitude,
                                        longitude = item.longitude,
                                        label = item.pickupAddress
                                    )
                                },
                                border = BorderStroke(1.dp, VipCardBorder),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = VipEmerald,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CounterStepperBox(
    label: String,
    count: Int,
    icon: ImageVector,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xFF0F172A),
        border = BorderStroke(1.dp, VipCardBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onDecrement,
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Remove,
                    contentDescription = null,
                    tint = VipTextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = VipGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = count.toString(),
                        color = VipTextPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp
                    )
                }
                Text(
                    text = label,
                    color = VipTextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onIncrement,
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = VipGoldLight,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun DispatchSettingsDialog(
    localizedContext: Context,
    initialPhone: String,
    initialApiUrl: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
    onResetDefaults: () -> Unit
) {
    var phoneInput by remember(initialPhone) { mutableStateOf(initialPhone) }
    var apiInput by remember(initialApiUrl) { mutableStateOf(initialApiUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VipCardBg,
        titleContentColor = VipTextPrimary,
        textContentColor = VipTextSecondary,
        title = {
            Text(
                text = localizedContext.getString(R.string.settings_title),
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = { phoneInput = it },
                    label = { Text(localizedContext.getString(R.string.settings_whatsapp_label)) },
                    singleLine = true,
                    colors = vipTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = apiInput,
                    onValueChange = { apiInput = it },
                    label = { Text(localizedContext.getString(R.string.settings_api_label)) },
                    singleLine = false,
                    maxLines = 2,
                    colors = vipTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(onClick = onResetDefaults) {
                    Text(
                        text = localizedContext.getString(R.string.btn_reset_defaults),
                        color = VipGoldLight,
                        fontSize = 12.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(phoneInput, apiInput) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = VipGold,
                    contentColor = Color(0xFF0B1120)
                )
            ) {
                Text(
                    text = localizedContext.getString(R.string.btn_save),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = localizedContext.getString(R.string.btn_cancel),
                    color = VipTextSecondary
                )
            }
        }
    )
}

@Composable
private fun LiveRouteTelemetryCanvas(
    progress: Float,
    isTracking: Boolean
) {
    val infiniteTransition = rememberInfiniteTransition(label = "radarPulse")
    val pulseRadiusMultiplier by infiniteTransition.animateFloat(
        initialValue = 0.7f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(145.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0A101D))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val gridColor = Color(0xFF192642)
            for (i in 1..5) {
                val x = (w / 6f) * i
                drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
            }
            for (j in 1..3) {
                val y = (h / 4f) * j
                drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
            }

            val start = Offset(w * 0.14f, h * 0.72f)
            val control = Offset(w * 0.50f, h * 0.16f)
            val end = Offset(w * 0.86f, h * 0.46f)

            val routePath = Path().apply {
                moveTo(start.x, start.y)
                quadraticTo(control.x, control.y, end.x, end.y)
            }

            drawPath(
                path = routePath,
                color = Color(0xFF334155),
                style = Stroke(
                    width = 6f,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                )
            )

            val t = progress.coerceIn(0f, 1f)
            val oneMinusT = 1f - t
            val carX = (oneMinusT * oneMinusT * start.x) +
                (2f * oneMinusT * t * control.x) +
                (t * t * end.x)
            val carY = (oneMinusT * oneMinusT * start.y) +
                (2f * oneMinusT * t * control.y) +
                (t * t * end.y)
            val carPos = Offset(carX, carY)

            drawCircle(color = Color(0xFF475569), radius = 8f, center = start)

            drawCircle(
                color = VipEmerald.copy(alpha = 0.25f),
                radius = 22f,
                center = end
            )
            drawCircle(color = VipEmerald, radius = 9f, center = end)

            if (isTracking) {
                drawCircle(
                    color = VipGold.copy(alpha = 0.28f),
                    radius = 20f * pulseRadiusMultiplier,
                    center = carPos
                )
            }
            drawCircle(color = VipGold, radius = 11f, center = carPos)
            drawCircle(color = Color(0xFF0B1120), radius = 4.5f, center = carPos)
        }
    }
}

@Composable
private fun MetricHighlightBox(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xFF0F172A),
        border = BorderStroke(1.dp, VipCardBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = title,
                    color = VipTextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                color = VipTextPrimary,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun vipTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = VipTextPrimary,
    unfocusedTextColor = VipTextPrimary,
    focusedContainerColor = Color(0xFF0F172A),
    unfocusedContainerColor = Color(0xFF0F172A),
    focusedBorderColor = VipGold,
    unfocusedBorderColor = VipCardBorder,
    focusedLabelColor = VipGoldLight,
    unfocusedLabelColor = VipTextSecondary,
    focusedPlaceholderColor = VipTextSecondary.copy(alpha = 0.7f),
    unfocusedPlaceholderColor = VipTextSecondary.copy(alpha = 0.7f),
    cursorColor = VipGold
)
