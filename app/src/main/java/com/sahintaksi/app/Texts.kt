package com.sahintaksi.app

import java.util.Locale

enum class Lang(val code: String, val rtl: Boolean) { TR("tr", false), AR("ar", true) }

/** Ekrandaki tüm metinler (Türkçe / Arapça). */
class Txt(
    val chipHours: String,
    val chipCall: String,
    val chipWhatsapp: String,
    val chipOtherLang: String,
    val title: String,
    val subtitle: String,
    val pickupLabel: String,
    val pickupHint: String,
    val autoLocate: String,
    val locating: String,
    val destLabel: String,
    val destHint: String,
    val passengers: String,
    val noteHint: String,
    val etaLabel: String,
    val distLabel: String,
    val kmUnit: String,
    val minFmt: (Int) -> String,
    val accuracyFmt: (Int) -> String,
    val priceInfo: String,
    val callButton: String,
    val errPermission: String,
    val errLocation: String,
    val needPickup: String,
    val waHello: String,
    val waHeader: String,
    val waPickup: String,
    val waCoords: String,
    val waMap: String,
    val waDest: String,
    val waPassengers: String,
    val waTrip: String,
    val waNote: String,
) {
    companion object {
        val TR = Txt(
            chipHours = "7/24",
            chipCall = "Ara",
            chipWhatsapp = "WhatsApp",
            chipOtherLang = "العربية",
            title = "${AppConfig.BRAND_TR} – Yolculuğunuz Bizimle Başlar",
            subtitle = "7 gün 24 saat hızlı, güvenli ve konforlu ulaşım hizmeti.",
            pickupLabel = "Alış noktası:",
            pickupHint = "Konumunuzu bulun veya haritaya dokunun",
            autoLocate = "Konumu otomatik bul",
            locating = "...",
            destLabel = "Varış noktası · isteğe bağlı",
            destHint = "Gideceğiniz adresi yazın",
            passengers = "Yolcu sayısı",
            noteHint = "Sürücüye not (isteğe bağlı)",
            etaLabel = "Tahmini süre",
            distLabel = "Mesafe",
            kmUnit = "km",
            minFmt = { "~$it dk" },
            accuracyFmt = { "Konum doğruluğu ±$it m" },
            priceInfo = "Ücret bilgisi için WhatsApp'tan bize yazın.",
            callButton = "Araç Çağır",
            errPermission = "Konum izni verilmedi. Haritaya dokunarak alış noktasını seçebilirsiniz.",
            errLocation = "Konum alınamadı. GPS'in açık olduğundan emin olun veya haritaya dokunun.",
            needPickup = "Önce alış noktasını belirleyin.",
            waHello = "Merhaba, bilgi almak istiyorum.",
            waHeader = "🚖 *TAKSİ TALEBİ*",
            waPickup = "📍 *Alış:*",
            waCoords = "🧭 *Koordinat:*",
            waMap = "🗺️ *Harita:*",
            waDest = "🏁 *Varış:*",
            waPassengers = "👥 *Yolcu:*",
            waTrip = "📏 *Tahmini:*",
            waNote = "📝 *Not:*",
        )

        val AR = Txt(
            chipHours = "24/7",
            chipCall = "اتصال",
            chipWhatsapp = "واتساب",
            chipOtherLang = "Türkçe",
            title = "${AppConfig.BRAND_AR} - رحلتك تبدأ معنا",
            subtitle = "خدمة توصيل سريعة وآمنة على مدار 24 ساعة",
            pickupLabel = "نقطة الاستلام",
            pickupHint = "حدد موقعك أو المس الخريطة",
            autoLocate = "تحديد تلقائي",
            locating = "...",
            destLabel = "نقطة الوصول - اختياري",
            destHint = "اكتب العنوان الذي تريد الذهاب إليه",
            passengers = "عدد الركاب",
            noteHint = "ملاحظة للسائق (اختياري)",
            etaLabel = "الوقت المتوقع",
            distLabel = "المسافة",
            kmUnit = "كم",
            minFmt = { "~$it دقيقة" },
            accuracyFmt = { "دقة الموقع ±$it م" },
            priceInfo = "للاستفسار عن السعر تواصل معنا عبر واتساب.",
            callButton = "اطلب سيارة",
            errPermission = "لم يتم منح إذن الموقع. يمكنك لمس الخريطة لتحديد نقطة الاستلام.",
            errLocation = "تعذر تحديد الموقع. تأكد من تشغيل GPS أو المس الخريطة.",
            needPickup = "حدد نقطة الاستلام أولاً.",
            waHello = "مرحباً، أود الاستفسار.",
            waHeader = "🚖 *طلب سيارة أجرة*",
            waPickup = "📍 *الاستلام:*",
            waCoords = "🧭 *الإحداثيات:*",
            waMap = "🗺️ *الخريطة:*",
            waDest = "🏁 *الوصول:*",
            waPassengers = "👥 *الركاب:*",
            waTrip = "📏 *التقدير:*",
            waNote = "📝 *ملاحظة:*",
        )
    }

    fun distanceText(meters: Double): String =
        String.format(Locale.US, "%.1f %s", meters / 1000.0, kmUnit)

    fun buildMessage(
        pickup: Place,
        dest: Place?,
        passengers: Int,
        note: String,
        route: RouteResult?,
    ): String = buildString {
        appendLine(waHeader)
        appendLine()
        appendLine("$waPickup ${pickup.label}")
        appendLine("$waCoords ${String.format(Locale.US, "%.6f, %.6f", pickup.lat, pickup.lon)}")
        appendLine("$waMap ${String.format(Locale.US, "https://maps.google.com/?q=%.6f,%.6f", pickup.lat, pickup.lon)}")
        if (dest != null) appendLine("$waDest ${dest.label}")
        appendLine("$waPassengers $passengers")
        if (route != null) {
            val min = Math.ceil(route.durationSeconds / 60.0).toInt().coerceAtLeast(1)
            appendLine("$waTrip ${minFmt(min)} • ${distanceText(route.distanceMeters)}")
        }
        if (note.isNotBlank()) appendLine("$waNote ${note.trim()}")
    }.trimEnd()
}
