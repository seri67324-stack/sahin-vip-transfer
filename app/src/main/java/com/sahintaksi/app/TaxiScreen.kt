package com.sahintaksi.app

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalTaxi
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.util.Locale

private val Gold = Color(0xFFE9B93A)
private val GoldLight = Color(0xFFF2D675)
private val GoldDeep = Color(0xFFC9A227)
private val Bg = Color(0xFF080808)
private val CardBg = Color(0xFF121212)
private val CardAlt = Color(0xFF17140E)
private val Line = Color(0xFF2A2A2A)
private val Muted = Color(0xFF9B9B9B)

@Composable
fun TaxiScreen(vm: TaxiViewModel) {
    val ctx = LocalContext.current
    val t = if (vm.lang == Lang.AR) Txt.AR else Txt.TR
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val snackbar = remember { SnackbarHostState() }
    val locationHelper = remember { LocationHelper(ctx) }
    val mapController = rememberMapController()
    var locating by remember { mutableStateOf(false) }

    fun locate() {
        if (locating) return
        locating = true
        scope.launch {
            locationHelper.getCurrentPassengerLocation(Locale.forLanguageTag(vm.lang.code))
                .onSuccess {
                    vm.setPickup(it.latitude, it.longitude, it.accuracyMeters, it.readableAddress)
                }
                .onFailure { snackbar.showSnackbar(t.errLocation) }
            locating = false
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.any { it }) locate()
        else scope.launch { snackbar.showSnackbar(t.errPermission) }
    }

    fun requestLocate() {
        if (locationHelper.hasLocationPermission()) locate()
        else permissionLauncher.launch(
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        )
    }

    fun callTaxi() {
        val p = vm.pickup
        if (p == null) {
            scope.launch { snackbar.showSnackbar(t.needPickup) }
            requestLocate()
            return
        }
        val msg = t.buildMessage(p, vm.destination, vm.passengers, vm.note, vm.route)
        WhatsAppHelper.openWhatsAppWithMessage(ctx, AppConfig.DRIVER_WHATSAPP_NUMBER, msg)
    }

    // Açılışta konumu otomatik bul
    LaunchedEffect(Unit) { if (vm.pickup == null) requestLocate() }

    CompositionLocalProvider(
        LocalLayoutDirection provides if (vm.lang.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        Box(Modifier.fillMaxSize().background(Bg).imePadding()) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp)
                    .padding(bottom = 100.dp)
            ) {
                // ---- Üst çubuk ----
                Row(
                    Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        Modifier.size(38.dp).clip(CircleShape).background(Color(0xFF1C1708))
                            .border(1.dp, Gold, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.LocalTaxi, null, tint = Gold, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.weight(1f))
                    Pill(t.chipHours, filled = true)
                    Pill(t.chipCall) { WhatsAppHelper.openPhoneDialer(ctx, AppConfig.PHONE_NUMBER) }
                    Pill(t.chipWhatsapp) {
                        WhatsAppHelper.openWhatsAppWithMessage(ctx, AppConfig.DRIVER_WHATSAPP_NUMBER, message = t.waHello)
                    }
                    Pill(t.chipOtherLang) { vm.toggleLanguage() }
                }

                Text(t.title, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(t.subtitle, color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(14.dp))

                // ---- Harita ----
                val mapShape = RoundedCornerShape(18.dp)
                Box(
                    Modifier.fillMaxWidth().height(300.dp).clip(mapShape).border(1.dp, Line, mapShape)
                ) {
                    TaxiMap(
                        controller = mapController,
                        pickup = vm.pickup,
                        destination = vm.destination,
                        route = vm.route,
                        onTap = { lat, lon -> vm.onMapTap(lat, lon) },
                        modifier = Modifier.fillMaxSize()
                    )
                    Column(
                        Modifier.align(Alignment.TopStart).padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        ZoomButton("+") { mapController.zoomIn() }
                        ZoomButton("−") { mapController.zoomOut() }
                    }
                }
                Spacer(Modifier.height(12.dp))

                // ---- Alış / Varış kartı ----
                val cardShape = RoundedCornerShape(16.dp)
                Column(
                    Modifier.fillMaxWidth().clip(cardShape).background(CardBg).border(1.dp, Line, cardShape)
                ) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Filled.LocationOn, null, tint = Gold, modifier = Modifier.padding(top = 12.dp).size(22.dp))
                        Spacer(Modifier.size(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(t.pickupLabel, color = Muted, fontSize = 11.sp)
                            Spacer(Modifier.height(2.dp))
                            Text(vm.pickup?.label ?: t.pickupHint, color = Color.White, fontSize = 14.sp)
                            Spacer(Modifier.height(10.dp))
                            Row(
                                Modifier.clip(RoundedCornerShape(50)).border(1.dp, Gold, RoundedCornerShape(50))
                                    .clickable { requestLocate() }
                                    .padding(horizontal = 14.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.MyLocation, null, tint = Gold, modifier = Modifier.size(16.dp))
                                Text(if (locating) t.locating else t.autoLocate, color = Gold, fontSize = 12.sp)
                            }
                        }
                    }
                    HorizontalDivider(color = Line)

                    var destFocused by remember { mutableStateOf(false) }
                    Column(Modifier.fillMaxWidth().background(CardAlt)) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Filled.Flag, null, tint = Muted, modifier = Modifier.padding(top = 12.dp).size(22.dp))
                            Spacer(Modifier.size(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(t.destLabel, color = Muted, fontSize = 11.sp)
                                Spacer(Modifier.height(6.dp))
                                val fieldShape = RoundedCornerShape(8.dp)
                                Row(
                                    Modifier.fillMaxWidth().clip(fieldShape)
                                        .border(1.dp, if (destFocused) Gold else Line, fieldShape)
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BasicTextField(
                                        value = vm.destQuery,
                                        onValueChange = { vm.onDestQueryChange(it) },
                                        singleLine = true,
                                        textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                                        cursorBrush = SolidColor(Gold),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                                        modifier = Modifier.weight(1f).onFocusChanged { destFocused = it.isFocused },
                                        decorationBox = { inner ->
                                            Box {
                                                if (vm.destQuery.isEmpty()) {
                                                    Text(t.destHint, color = Muted, fontSize = 14.sp)
                                                }
                                                inner()
                                            }
                                        }
                                    )
                                    if (vm.destQuery.isNotEmpty()) {
                                        Icon(
                                            Icons.Filled.Close, null, tint = Muted,
                                            modifier = Modifier.size(18.dp).clickable { vm.clearDestination() }
                                        )
                                    }
                                }
                                vm.suggestions.forEach { s ->
                                    Text(
                                        s.label, color = Color.White, fontSize = 14.sp,
                                        modifier = Modifier.fillMaxWidth()
                                            .clickable { vm.selectSuggestion(s); focus.clearFocus() }
                                            .padding(vertical = 11.dp)
                                    )
                                    HorizontalDivider(color = Line)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))

                // ---- Yolcu sayısı + not ----
                Column(
                    Modifier.fillMaxWidth().clip(cardShape).background(CardBg).border(1.dp, Line, cardShape)
                        .padding(14.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(t.passengers, color = Muted, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        Stepper("−") { vm.changePassengers(-1) }
                        Text(
                            vm.passengers.toString(), color = Color.White, fontSize = 16.sp,
                            fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 14.dp)
                        )
                        Stepper("+") { vm.changePassengers(+1) }
                    }
                    Spacer(Modifier.height(12.dp))
                    var noteFocused by remember { mutableStateOf(false) }
                    val noteShape = RoundedCornerShape(10.dp)
                    Box(
                        Modifier.fillMaxWidth().clip(noteShape)
                            .border(1.dp, if (noteFocused) Gold else Line, noteShape)
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                    ) {
                        BasicTextField(
                            value = vm.note,
                            onValueChange = { vm.note = it },
                            textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                            cursorBrush = SolidColor(Gold),
                            modifier = Modifier.fillMaxWidth().onFocusChanged { noteFocused = it.isFocused },
                            decorationBox = { inner ->
                                Box {
                                    if (vm.note.isEmpty()) Text(t.noteHint, color = Muted, fontSize = 14.sp)
                                    inner()
                                }
                            }
                        )
                    }
                }

                // ---- Süre / mesafe ----
                val r = vm.route
                if (r != null) {
                    Spacer(Modifier.height(12.dp))
                    val minutes = Math.ceil(r.durationSeconds / 60.0).toInt().coerceAtLeast(1)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile(t.minFmt(minutes), t.etaLabel, Modifier.weight(1f))
                        StatTile(t.distanceText(r.distanceMeters), t.distLabel, Modifier.weight(1f))
                    }
                }

                vm.accuracyMeters?.let {
                    Spacer(Modifier.height(14.dp))
                    Text(t.accuracyFmt(it), color = Muted, fontSize = 11.sp)
                }
                Spacer(Modifier.height(14.dp))
                Text(t.priceInfo, color = Muted, fontSize = 12.sp)
            }

            // ---- Sabit "Araç Çağır" butonu ----
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Bg)))
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Box(
                    Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(14.dp))
                        .background(Brush.horizontalGradient(listOf(GoldDeep, GoldLight)))
                        .clickable { callTaxi() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(t.callButton, color = Color(0xFF111111), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }

            SnackbarHost(
                snackbar,
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 80.dp)
            )
        }
    }
}

@Composable
private fun Pill(text: String, filled: Boolean = false, onClick: (() -> Unit)? = null) {
    val shape = RoundedCornerShape(50)
    var m = Modifier.clip(shape)
    m = if (filled) m.background(Gold) else m.background(Color(0xFF111111)).border(BorderStroke(1.dp, Line), shape)
    if (onClick != null) m = m.clickable { onClick() }
    Box(m.padding(horizontal = 10.dp, vertical = 7.dp), contentAlignment = Alignment.Center) {
        Text(
            text,
            color = if (filled) Color(0xFF111111) else Color.White,
            fontSize = 12.sp,
            fontWeight = if (filled) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1
        )
    }
}

@Composable
private fun ZoomButton(label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(30.dp).clip(RoundedCornerShape(4.dp)).background(Color.White)
            .border(1.dp, Color(0xFFBDBDBD), RoundedCornerShape(4.dp)).clickable { onClick() },
        contentAlignment = Alignment.Center
    ) { Text(label, color = Color(0xFF222222), fontSize = 18.sp, fontWeight = FontWeight.Bold) }
}

@Composable
private fun Stepper(label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(34.dp).clip(CircleShape).border(1.dp, Gold, CircleShape).clickable { onClick() },
        contentAlignment = Alignment.Center
    ) { Text(label, color = Gold, fontSize = 18.sp) }
}

@Composable
private fun StatTile(value: String, label: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier.clip(shape).background(CardBg).border(1.dp, Line, shape).padding(14.dp)
    ) {
        Text(value, color = Gold, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(label, color = Muted, fontSize = 11.sp)
    }
}
