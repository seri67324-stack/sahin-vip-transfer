package com.sahintaksi.app

/**
 * Uygulama genelindeki merkezi ayarlar.
 * Numarayı ve marka adını buradan değiştirmeniz yeterli.
 */
object AppConfig {

    /**
     * "Araç Çağır" ve WhatsApp butonlarının mesaj göndereceği numara.
     * Başında '+' veya '00' olmadan, ülke koduyla yazın (Örn: 905XXXXXXXXX).
     */
    const val DRIVER_WHATSAPP_NUMBER = "905550000000"

    /** "Ara" butonunun arayacağı numara (aynı formatta). */
    const val PHONE_NUMBER = "905550000000"

    /** Marka adı (Türkçe / Arapça başlıkta kullanılır). */
    const val BRAND_TR = "Şahin Taksi"
    const val BRAND_AR = "شاهين تاكسي"

    /** Harita açılışında gösterilen merkez (Gaziantep). */
    const val DEFAULT_LAT = 37.0662
    const val DEFAULT_LNG = 37.3833

    /** Adres aramasında öncelik verilen bölge (Gaziantep çevresi): sol, üst, sağ, alt. */
    const val SEARCH_VIEWBOX = "36.9,37.4,37.9,36.7"
}
