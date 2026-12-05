package com.sahintaksi.app

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Desteklenen diller: Türkçe (TR), İngilizce (EN) ve Arapça (AR - RTL uyumlu).
 */
enum class AppLanguage(
    val code: String,
    val badgeLabel: String,
    val locale: Locale,
    val layoutDirection: LayoutDirection
) {
    TR("tr", "TR", Locale("tr", "TR"), LayoutDirection.Ltr),
    EN("en", "EN", Locale("en", "US"), LayoutDirection.Ltr),
    AR("ar", "عربي", Locale("ar", "SA"), LayoutDirection.Rtl);

    companion object {
        fun fromCode(code: String?): AppLanguage? =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) }
    }
}

/**
 * Turizm & VIP Transfer Araç Filosu Sınıfları.
 */
enum class VipVehicleClass(
    @StringRes val titleRes: Int,
    @StringRes val capacitySubtitleRes: Int,
    val defaultMaxPassengers: Int,
    val displayVehicleModel: String
) {
    VITO_VIP(
        titleRes = R.string.vehicle_vito_title,
        capacitySubtitleRes = R.string.vehicle_vito_cap,
        defaultMaxPassengers = 6,
        displayVehicleModel = "Mercedes-Benz Vito Maybach VIP"
    ),
    SPRINTER_MINIBUS(
        titleRes = R.string.vehicle_sprinter_title,
        capacitySubtitleRes = R.string.vehicle_sprinter_cap,
        defaultMaxPassengers = 16,
        displayVehicleModel = "Mercedes-Benz Sprinter VIP Lounge"
    ),
    EXECUTIVE_SEDAN(
        titleRes = R.string.vehicle_sedan_title,
        capacitySubtitleRes = R.string.vehicle_sedan_cap,
        defaultMaxPassengers = 3,
        displayVehicleModel = "Mercedes-Benz E-Class Executive"
    );

    companion object {
        fun fromNameOrDefault(name: String): VipVehicleClass =
            entries.firstOrNull { it.name == name } ?: VITO_VIP
    }
}

/**
 * Turizm odaklı hızlı seçim (Chip) senaryoları.
 */
enum class TourismScenario(
    @StringRes val chipLabelRes: Int,
    @StringRes val presetDestinationRes: Int
) {
    AIRPORT(R.string.scenario_airport, R.string.preset_airport),
    HOTEL(R.string.scenario_hotel, R.string.preset_hotel),
    DAILY_TOUR(R.string.scenario_tour, R.string.preset_tour),
    INTERCITY(R.string.scenario_intercity, R.string.preset_intercity)
}

/**
 * 4 Aşamalı VIP Transfer Çağrı Durumu Akışı.
 */
enum class CallStatusStep(val stepNumber: Int, @StringRes val statusTextRes: Int) {
    IDLE(0, R.string.status_idle),
    FETCHING_LOCATION(1, R.string.status_fetching_location),
    WHATSAPP_READY(2, R.string.status_whatsapp_ready),
    VEHICLE_EN_ROUTE(3, R.string.status_vehicle_en_route),
    VEHICLE_ARRIVING(4, R.string.status_vehicle_arriving)
}

/**
 * Ana ekran sekme yapısı.
 */
enum class ActiveScreenTab {
    CALL_TRANSFER,
    TRACK_VEHICLE,
    TRIP_HISTORY
}

/**
 * Tek doğruluk kaynağı (Single Source of Truth) olan UI State modeli.
 */
data class TransferUiState(
    val language: AppLanguage = AppLanguage.TR,
    val activeTab: ActiveScreenTab = ActiveScreenTab.CALL_TRANSFER,
    val callStatus: CallStatusStep = CallStatusStep.IDLE,
    val selectedVehicleClass: VipVehicleClass = VipVehicleClass.VITO_VIP,
    val selectedScenario: TourismScenario? = null,
    val guestNameInput: String = "",
    val flightCodeInput: String = "",
    val passengerCount: Int = 2,
    val luggageCount: Int = 2,
    val destinationInput: String = "",
    val passengerLuggageInput: String = "",
    val passengerLocation: PassengerLocation? = null,
    val isFetchingLocation: Boolean = false,
    val useSimulationMode: Boolean = AppConfig.DEFAULT_USE_SIMULATION,
    val isTrackingActive: Boolean = false,
    val vehicleSnapshot: VehicleTrackingSnapshot? = null,
    val historyItems: List<TransferHistoryItem> = emptyList(),
    val dispatchWhatsAppNumber: String = AppConfig.DRIVER_WHATSAPP_NUMBER,
    val trackingApiUrl: String = AppConfig.VEHICLE_TRACKING_API_URL,
    val isSettingsDialogOpen: Boolean = false,
    @StringRes val bannerMessageRes: Int? = null
)

/**
 * MVVM Mimarisi: Konum alma, VIP araç sınıfı, uçuş/karşılama detayları, WhatsApp çağrısı,
 * kalıcı geçmiş talepler, çoklu dil (TR/EN/AR) ve canlı VIP araç takibini yöneten ViewModel.
 */
class TrackingViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext: Context = application.applicationContext
    private val locationHelper = LocationHelper(appContext)
    private val trackingRepository = HybridVehicleTrackingRepository()
    private val preferences = TransferPreferences(appContext)

    private val _uiState = MutableStateFlow(
        TransferUiState(
            language = AppLanguage.fromCode(preferences.getSavedLanguageCode())
                ?: detectInitialLanguage(),
            guestNameInput = preferences.getLastGuestName(),
            historyItems = preferences.getHistoryItems(),
            dispatchWhatsAppNumber = preferences.getWhatsAppNumber(),
            trackingApiUrl = preferences.getTrackingApiUrl()
        )
    )
    val uiState: StateFlow<TransferUiState> = _uiState.asStateFlow()

    private var trackingJob: Job? = null

    fun getLocalizedContext(baseContext: Context = appContext): Context {
        val locale = _uiState.value.language.locale
        val config = Configuration(baseContext.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        return baseContext.createConfigurationContext(config)
    }

    fun selectLanguage(language: AppLanguage) {
        preferences.saveLanguageCode(language.code)
        _uiState.update { it.copy(language = language, bannerMessageRes = null) }

        val existingLoc = _uiState.value.passengerLocation
        if (existingLoc != null) {
            viewModelScope.launch {
                val localizedAddress = locationHelper.resolveAddress(
                    existingLoc.latitude,
                    existingLoc.longitude,
                    language.locale
                )
                if (!localizedAddress.isNullOrBlank()) {
                    _uiState.update { state ->
                        state.copy(
                            passengerLocation = state.passengerLocation?.copy(
                                readableAddress = localizedAddress
                            )
                        )
                    }
                }
            }
        }
    }

    fun selectTab(tab: ActiveScreenTab) {
        _uiState.update { it.copy(activeTab = tab, bannerMessageRes = null) }
        if (tab == ActiveScreenTab.TRACK_VEHICLE && !_uiState.value.isTrackingActive) {
            startVehicleTracking()
        }
    }

    fun selectVehicleClass(vehicleClass: VipVehicleClass) {
        _uiState.update { current ->
            val adjustedPax = current.passengerCount.coerceAtMost(vehicleClass.defaultMaxPassengers)
            current.copy(
                selectedVehicleClass = vehicleClass,
                passengerCount = adjustedPax
            )
        }
        if (_uiState.value.isTrackingActive) {
            startVehicleTracking()
        }
    }

    fun selectTourismScenario(scenario: TourismScenario) {
        val localizedCtx = getLocalizedContext()
        val presetText = localizedCtx.getString(scenario.presetDestinationRes)
        _uiState.update { current ->
            val isSameSelected = current.selectedScenario == scenario
            if (isSameSelected) {
                current.copy(selectedScenario = null)
            } else {
                val updatedDestination = if (current.destinationInput.isBlank() ||
                    TourismScenario.entries.any {
                        current.destinationInput == localizedCtx.getString(it.presetDestinationRes)
                    }
                ) {
                    presetText
                } else {
                    current.destinationInput
                }
                current.copy(
                    selectedScenario = scenario,
                    destinationInput = updatedDestination
                )
            }
        }
    }

    fun updateGuestNameInput(value: String) {
        _uiState.update { it.copy(guestNameInput = value) }
    }

    fun updateFlightCodeInput(value: String) {
        _uiState.update { it.copy(flightCodeInput = value) }
    }

    fun adjustPassengerCount(delta: Int) {
        _uiState.update { current ->
            val maxPax = current.selectedVehicleClass.defaultMaxPassengers
            val next = (current.passengerCount + delta).coerceIn(1, maxPax)
            current.copy(passengerCount = next)
        }
    }

    fun adjustLuggageCount(delta: Int) {
        _uiState.update { current ->
            val next = (current.luggageCount + delta).coerceIn(0, 20)
            current.copy(luggageCount = next)
        }
    }

    fun updateDestinationInput(value: String) {
        _uiState.update { it.copy(destinationInput = value) }
    }

    fun updatePassengerLuggageInput(value: String) {
        _uiState.update { it.copy(passengerLuggageInput = value) }
    }

    fun openSettingsDialog() {
        _uiState.update { it.copy(isSettingsDialogOpen = true) }
    }

    fun closeSettingsDialog() {
        _uiState.update { it.copy(isSettingsDialogOpen = false) }
    }

    fun saveDispatchSettings(whatsAppNumber: String, apiUrl: String) {
        preferences.saveDispatchSettings(whatsAppNumber, apiUrl)
        _uiState.update {
            it.copy(
                dispatchWhatsAppNumber = preferences.getWhatsAppNumber(),
                trackingApiUrl = preferences.getTrackingApiUrl(),
                isSettingsDialogOpen = false
            )
        }
        if (_uiState.value.isTrackingActive && !_uiState.value.useSimulationMode) {
            startVehicleTracking()
        }
    }

    fun resetDispatchSettings() {
        preferences.resetDispatchSettings()
        _uiState.update {
            it.copy(
                dispatchWhatsAppNumber = preferences.getWhatsAppNumber(),
                trackingApiUrl = preferences.getTrackingApiUrl(),
                isSettingsDialogOpen = false
            )
        }
    }

    fun loadHistoryItemIntoForm(item: TransferHistoryItem) {
        val restoredClass = VipVehicleClass.fromNameOrDefault(item.vehicleClassName)
        val restoredScenario = TourismScenario.entries.firstOrNull { it.name == item.scenarioCode }
        _uiState.update {
            it.copy(
                selectedVehicleClass = restoredClass,
                selectedScenario = restoredScenario,
                guestNameInput = item.guestName,
                flightCodeInput = item.flightCode,
                passengerCount = item.passengerCount,
                luggageCount = item.luggageCount,
                destinationInput = item.destination,
                passengerLuggageInput = item.specialNote,
                activeTab = ActiveScreenTab.CALL_TRANSFER
            )
        }
    }

    fun clearHistory() {
        preferences.clearHistory()
        _uiState.update { it.copy(historyItems = emptyList()) }
    }

    fun notifyCoordinatesCopied() {
        _uiState.update { it.copy(bannerMessageRes = R.string.msg_coords_copied) }
    }

    fun clearBannerMessage() {
        _uiState.update { it.copy(bannerMessageRes = null) }
    }

    fun hasLocationPermission(): Boolean = locationHelper.hasLocationPermission()

    fun onPermissionDenied() {
        _uiState.update {
            it.copy(
                isFetchingLocation = false,
                callStatus = CallStatusStep.IDLE,
                bannerMessageRes = R.string.error_permission_denied
            )
        }
    }

    fun refreshLocationOnly() {
        if (!locationHelper.hasLocationPermission()) {
            onPermissionDenied()
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isFetchingLocation = true,
                    callStatus = CallStatusStep.FETCHING_LOCATION,
                    bannerMessageRes = null
                )
            }

            val result = locationHelper.getCurrentPassengerLocation(_uiState.value.language.locale)
            result.fold(
                onSuccess = { loc ->
                    _uiState.update {
                        it.copy(
                            passengerLocation = loc,
                            isFetchingLocation = false,
                            callStatus = if (it.isTrackingActive) it.callStatus else CallStatusStep.IDLE
                        )
                    }
                },
                onFailure = {
                    _uiState.update {
                        it.copy(
                            isFetchingLocation = false,
                            callStatus = CallStatusStep.IDLE,
                            bannerMessageRes = R.string.error_gps_disabled
                        )
                    }
                }
            )
        }
    }

    /**
     * GPS konumunu alır, misafir/uçuş/araç sınıfı detaylarıyla zengin VIP WhatsApp mesajını gönderir,
     * geçmiş taleplere kaydeder ve canlı araç takibini başlatır.
     */
    fun requestVehicleAndSendWhatsApp(activityContext: Context) {
        if (!locationHelper.hasLocationPermission()) {
            onPermissionDenied()
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isFetchingLocation = true,
                    callStatus = CallStatusStep.FETCHING_LOCATION,
                    bannerMessageRes = null
                )
            }

            val currentLocale = _uiState.value.language.locale
            val locationResult = locationHelper.getCurrentPassengerLocation(currentLocale)

            locationResult.fold(
                onSuccess = { passengerLocation ->
                    val stateSnapshot = _uiState.value
                    val localizedCtx = getLocalizedContext(activityContext)

                    if (stateSnapshot.guestNameInput.isNotBlank()) {
                        preferences.saveLastGuestName(stateSnapshot.guestNameInput)
                    }

                    val vehicleClassLabel = localizedCtx.getString(
                        stateSnapshot.selectedVehicleClass.titleRes
                    )
                    val scenarioLabel = stateSnapshot.selectedScenario?.let {
                        localizedCtx.getString(it.chipLabelRes)
                    }

                    val message = WhatsAppHelper.buildTransferMessage(
                        localizedContext = localizedCtx,
                        location = passengerLocation,
                        vehicleClassLabel = vehicleClassLabel,
                        selectedScenarioTitle = scenarioLabel,
                        guestName = stateSnapshot.guestNameInput,
                        flightCode = stateSnapshot.flightCodeInput,
                        passengerCount = stateSnapshot.passengerCount,
                        luggageCount = stateSnapshot.luggageCount,
                        destinationNote = stateSnapshot.destinationInput,
                        specialNote = stateSnapshot.passengerLuggageInput
                    )

                    val newHistoryList = preferences.addHistoryItem(
                        TransferHistoryItem(
                            id = System.currentTimeMillis(),
                            createdAtFormatted = TrackingMath.currentDateTimeFormatted(),
                            vehicleClassName = stateSnapshot.selectedVehicleClass.name,
                            scenarioCode = stateSnapshot.selectedScenario?.name,
                            guestName = stateSnapshot.guestNameInput.trim(),
                            flightCode = stateSnapshot.flightCodeInput.trim(),
                            destination = stateSnapshot.destinationInput.trim(),
                            passengerCount = stateSnapshot.passengerCount,
                            luggageCount = stateSnapshot.luggageCount,
                            specialNote = stateSnapshot.passengerLuggageInput.trim(),
                            pickupAddress = passengerLocation.readableAddress
                                ?: passengerLocation.formattedCoordinates,
                            latitude = passengerLocation.latitude,
                            longitude = passengerLocation.longitude
                        )
                    )

                    _uiState.update {
                        it.copy(
                            passengerLocation = passengerLocation,
                            historyItems = newHistoryList,
                            isFetchingLocation = false,
                            callStatus = CallStatusStep.WHATSAPP_READY
                        )
                    }

                    val openedDirectly = WhatsAppHelper.openWhatsAppWithMessage(
                        context = activityContext,
                        phoneNumber = stateSnapshot.dispatchWhatsAppNumber,
                        message = message
                    )

                    if (!openedDirectly) {
                        _uiState.update {
                            it.copy(bannerMessageRes = R.string.error_whatsapp_not_found)
                        }
                    }

                    startVehicleTracking()
                },
                onFailure = {
                    _uiState.update {
                        it.copy(
                            isFetchingLocation = false,
                            callStatus = CallStatusStep.IDLE,
                            bannerMessageRes = R.string.error_gps_disabled
                        )
                    }
                }
            )
        }
    }

    fun toggleTrackingSourceMode(useSimulation: Boolean) {
        _uiState.update { it.copy(useSimulationMode = useSimulation, bannerMessageRes = null) }
        if (_uiState.value.isTrackingActive) {
            startVehicleTracking()
        }
    }

    fun startVehicleTracking() {
        trackingJob?.cancel()

        val stateNow = _uiState.value
        val passengerLoc = stateNow.passengerLocation
        val targetLat = passengerLoc?.latitude ?: AppConfig.DEFAULT_FALLBACK_LAT
        val targetLng = passengerLoc?.longitude ?: AppConfig.DEFAULT_FALLBACK_LNG

        _uiState.update {
            it.copy(
                isTrackingActive = true,
                callStatus = CallStatusStep.VEHICLE_EN_ROUTE
            )
        }

        trackingJob = viewModelScope.launch {
            trackingRepository.observeVehicle(
                useSimulation = stateNow.useSimulationMode,
                passengerLat = targetLat,
                passengerLng = targetLng,
                preferredVehicleModel = stateNow.selectedVehicleClass.displayVehicleModel,
                endpointUrl = stateNow.trackingApiUrl
            ).collect { snapshot ->
                val updatedStatus = if (snapshot.distanceMeters <= AppConfig.ARRIVAL_THRESHOLD_METERS) {
                    CallStatusStep.VEHICLE_ARRIVING
                } else {
                    CallStatusStep.VEHICLE_EN_ROUTE
                }

                _uiState.update { current ->
                    current.copy(
                        vehicleSnapshot = snapshot,
                        callStatus = updatedStatus,
                        bannerMessageRes = if (snapshot.usedFallbackFromApi) {
                            R.string.error_api_fallback
                        } else {
                            current.bannerMessageRes
                        }
                    )
                }
            }
        }
    }

    fun stopVehicleTracking() {
        trackingJob?.cancel()
        trackingJob = null
        _uiState.update {
            it.copy(
                isTrackingActive = false,
                callStatus = if (it.passengerLocation != null) {
                    CallStatusStep.WHATSAPP_READY
                } else {
                    CallStatusStep.IDLE
                }
            )
        }
    }

    private fun detectInitialLanguage(): AppLanguage {
        val sysLang = Locale.getDefault().language.lowercase(Locale.ROOT)
        return when {
            sysLang.startsWith("ar") -> AppLanguage.AR
            sysLang.startsWith("en") -> AppLanguage.EN
            else -> AppLanguage.TR
        }
    }

    override fun onCleared() {
        super.onCleared()
        trackingJob?.cancel()
    }
}
