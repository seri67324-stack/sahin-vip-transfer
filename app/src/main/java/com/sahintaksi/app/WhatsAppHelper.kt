package com.sahintaksi.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import java.util.Locale

/**
 * Turizm / VIP Transfer talebini zenginleştirilmiş WhatsApp mesajına dönüştüren,
 * doğrudan telefon araması (ACTION_DIAL) ve Google Haritalar canlı rota / pin
 * entegrasyonlarını güvenli şekilde yöneten yardımcı sınıf.
 */
object WhatsAppHelper {

    private const val WHATSAPP_PACKAGE = "com.whatsapp"
    private const val WHATSAPP_BUSINESS_PACKAGE = "com.whatsapp.w4b"
    private const val GOOGLE_MAPS_PACKAGE = "com.google.android.apps.maps"

    /**
     * Seçili dildeki kaynak metinlerini kullanarak düzenli VIP Transfer WhatsApp mesajını oluşturur.
     */
    fun buildTransferMessage(
        localizedContext: Context,
        location: PassengerLocation,
        vehicleClassLabel: String,
        selectedScenarioTitle: String?,
        guestName: String,
        flightCode: String,
        passengerCount: Int,
        luggageCount: Int,
        destinationNote: String,
        specialNote: String
    ): String {
        val addressDisplay = location.readableAddress
            ?.takeIf { it.isNotBlank() }
            ?: localizedContext.getString(R.string.address_unavailable)

        return buildString {
            appendLine(localizedContext.getString(R.string.wa_msg_header))
            appendLine()
            appendLine(localizedContext.getString(R.string.wa_msg_vehicle_class, vehicleClassLabel))

            if (!selectedScenarioTitle.isNullOrBlank()) {
                appendLine(localizedContext.getString(R.string.wa_msg_scenario, selectedScenarioTitle))
            }

            if (guestName.isNotBlank()) {
                appendLine(localizedContext.getString(R.string.wa_msg_guest_name, guestName.trim()))
            }

            if (flightCode.isNotBlank()) {
                appendLine(localizedContext.getString(R.string.wa_msg_flight_code, flightCode.trim()))
            }

            appendLine(
                localizedContext.getString(
                    R.string.wa_msg_counts,
                    passengerCount,
                    luggageCount
                )
            )
            appendLine(localizedContext.getString(R.string.wa_msg_address, addressDisplay))
            appendLine(localizedContext.getString(R.string.wa_msg_coords, location.formattedCoordinates))
            appendLine(localizedContext.getString(R.string.wa_msg_maps_link, location.googleMapsUrl))

            if (destinationNote.isNotBlank()) {
                appendLine(localizedContext.getString(R.string.wa_msg_destination, destinationNote.trim()))
            }

            if (specialNote.isNotBlank()) {
                appendLine(localizedContext.getString(R.string.wa_msg_passenger_note, specialNote.trim()))
            }

            appendLine()
            append(localizedContext.getString(R.string.wa_msg_footer))
        }
    }

    /**
     * Hazırlanan mesajı `https://wa.me/<NUMARA>?text=...` formatında Intent.ACTION_VIEW ile açar.
     */
    fun openWhatsAppWithMessage(
        context: Context,
        phoneNumber: String = AppConfig.DRIVER_WHATSAPP_NUMBER,
        message: String
    ): Boolean {
        val cleanPhone = phoneNumber.filter { it.isDigit() }
        val encodedText = Uri.encode(message)
        val waUri = Uri.parse("https://wa.me/$cleanPhone?text=$encodedText")

        val preferredPackage = when {
            isPackageInstalled(context.packageManager, WHATSAPP_PACKAGE) -> WHATSAPP_PACKAGE
            isPackageInstalled(context.packageManager, WHATSAPP_BUSINESS_PACKAGE) -> WHATSAPP_BUSINESS_PACKAGE
            else -> null
        }

        if (preferredPackage != null) {
            val directIntent = Intent(Intent.ACTION_VIEW, waUri).apply {
                setPackage(preferredPackage)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(directIntent)
                return true
            } catch (_: Exception) {
                // Paket bazlı açılış başarısız olursa genel ACTION_VIEW fallback'ine geç
            }
        }

        val browserFallbackIntent = Intent(Intent.ACTION_VIEW, waUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(browserFallbackIntent)
        return false
    }

    /**
     * Ek izin gerektirmeden doğrudan telefon arama ekranını (ACTION_DIAL) operasyon/şoför numarasıyla açar.
     */
    fun openPhoneDialer(context: Context, phoneNumber: String) {
        val cleanPhone = phoneNumber.filter { it.isDigit() }
        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:+$cleanPhone")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(dialIntent)
        } catch (_: Exception) {
        }
    }

    /**
     * Şoförün veya yolcunun anlık koordinatını Google Haritalar üzerinde pinli olarak açar.
     */
    fun openCoordinatesInGoogleMaps(
        context: Context,
        latitude: Double,
        longitude: Double,
        label: String
    ) {
        val encodedLabel = Uri.encode(label)
        val geoUri = Uri.parse(
            String.format(Locale.US, "geo:0,0?q=%.6f,%.6f(%s)", latitude, longitude, encodedLabel)
        )
        val webMapsUri = Uri.parse(
            String.format(Locale.US, "https://maps.google.com/?q=%.6f,%.6f", latitude, longitude)
        )

        if (isPackageInstalled(context.packageManager, GOOGLE_MAPS_PACKAGE)) {
            val mapsIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
                setPackage(GOOGLE_MAPS_PACKAGE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(mapsIntent)
                return
            } catch (_: Exception) {
            }
        }

        val fallbackIntent = Intent(Intent.ACTION_VIEW, webMapsUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(fallbackIntent)
    }

    /**
     * Şoförün anlık koordinatından yolcunun karşılama noktasına olan canlı sürüş rotasını
     * Google Haritalar yol tarifi modunda açar.
     */
    fun openRouteDirectionsInGoogleMaps(
        context: Context,
        originLat: Double,
        originLng: Double,
        destLat: Double,
        destLng: Double
    ) {
        val directionsUri = Uri.parse(
            String.format(
                Locale.US,
                "https://www.google.com/maps/dir/?api=1&origin=%.6f,%.6f&destination=%.6f,%.6f&travelmode=driving",
                originLat,
                originLng,
                destLat,
                destLng
            )
        )

        if (isPackageInstalled(context.packageManager, GOOGLE_MAPS_PACKAGE)) {
            val mapsIntent = Intent(Intent.ACTION_VIEW, directionsUri).apply {
                setPackage(GOOGLE_MAPS_PACKAGE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(mapsIntent)
                return
            } catch (_: Exception) {
            }
        }

        val browserIntent = Intent(Intent.ACTION_VIEW, directionsUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(browserIntent)
    }

    /**
     * Koordinat ve harita linkini panoya kopyalar.
     */
    fun copyLocationToClipboard(context: Context, location: PassengerLocation) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val text = "${location.formattedCoordinates} • ${location.googleMapsUrl}"
        clipboard?.setPrimaryClip(ClipData.newPlainText("VIP Pickup Location", text))
    }

    private fun isPackageInstalled(packageManager: PackageManager, packageName: String): Boolean {
        return try {
            packageManager.getPackageInfo(packageName, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }
}
