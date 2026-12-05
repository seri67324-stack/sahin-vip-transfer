package com.sahintaksi.app

/**
 * Uygulama genelindeki tüm merkezi yapılandırma sabitleri.
 * Turizm / VIP Transfer operasyon hattı numarasını ve canlı araç takip API adresini
 * tek bir noktadan kolayca değiştirebilirsiniz.
 */
object AppConfig {

    /**
     * WhatsApp üzerinden çağrı ve konum mesajının gönderileceği
     * Turizm Acentesi / VIP Transfer Operasyon veya Kaptan Şoför numarası.
     * Başında '+' veya '00' olmadan uluslararası ülke koduyla yazılmalıdır (Örn: 905XXXXXXXXX).
     */
    const val DRIVER_WHATSAPP_NUMBER = "905550000000"

    /**
     * Varsayılan çalışma modu:
     * true  -> Uygulama hemen test edilebilsin diye gerçekçi canlı araç yaklaşım simülasyonu çalışır.
     * false -> Aşağıdaki [VEHICLE_TRACKING_API_URL] adresinden periyodik JSON konum verisi çekilir.
     * (Arayüz üzerinden de tek dokunuşla Simülasyon <-> Canlı API geçişi yapılabilir.)
     */
    const val DEFAULT_USE_SIMULATION = true

    /**
     * Dış kaynaktan (REST API / JSON Endpoint / Firebase Realtime DB REST URL) şoför koordinatı
     * çekmek için kullanılacak adres.
     *
     * Beklenen örnek JSON yanıt formatı:
     * {
     *   "vehicleId": "VIP-34-SHN-01",
     *   "driverName": "Kaptan Ahmet Yılmaz",
     *   "vehicleModel": "Mercedes-Benz Vito VIP",
     *   "plateNumber": "34 SHN 001",
     *   "latitude": 41.0125,
     *   "longitude": 28.9812,
     *   "speedKmh": 42.0,
     *   "updatedAt": "14:35:10"
     * }
     */
    const val VEHICLE_TRACKING_API_URL = "https://api.ornek-turizm-transfer.com/v1/vehicle/live-location"

    /**
     * Canlı araç konum sorgulama (polling) ve simülasyon yenileme aralığı (milisaniye).
     */
    const val TRACKING_POLL_INTERVAL_MS = 2500L

    /**
     * Aracın yolcuya "Yaklaştı / Vardı" kabul edileceği eşik mesafe (metre).
     */
    const val ARRIVAL_THRESHOLD_METERS = 85.0

    /**
     * Şehir içi ortalama VIP transfer hızı varsayımı (ETA - Tahmini varış hesabı için, km/saat).
     */
    const val DEFAULT_AVERAGE_SPEED_KMH = 36.0

    /**
     * Henüz yolcu GPS konumu alınmadan takip ekranı test edilirse kullanılacak
     * varsayılan turizm merkez koordinatı (Örn: Sultanahmet / İstanbul).
     */
    const val DEFAULT_FALLBACK_LAT = 41.0082
    const val DEFAULT_FALLBACK_LNG = 28.9784

    /**
     * Simülasyonda gösterilecek varsayılan VIP araç ve kaptan bilgileri.
     */
    const val DEMO_VEHICLE_ID = "VIP-34-SHN-01"
    const val DEMO_DRIVER_NAME = "Kaptan Mehmet Kaya"
    const val DEMO_VEHICLE_MODEL = "Mercedes-Benz Vito Maybach VIP"
    const val DEMO_VEHICLE_PLATE = "34 SHN 77"
}
