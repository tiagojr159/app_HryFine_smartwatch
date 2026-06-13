package com.openwatch.connect.domain.model

enum class SportMode(val label: String) {
    WALKING("Caminhada"),
    RUNNING("Corrida"),
    CYCLING("Bicicleta"),
    FOOTBALL("Futebol"),
    BASKETBALL("Basquete"),
    SWIMMING("Natação"),
    FREE_TRAINING("Treino livre")
}

enum class SocialAppChannel(val label: String, val packageName: String) {
    CALLS("Chamadas", "android.telecom"),
    SMS("SMS", "com.google.android.apps.messaging"),
    WHATSAPP("WhatsApp", "com.whatsapp"),
    TELEGRAM("Telegram", "org.telegram.messenger"),
    FACEBOOK("Facebook", "com.facebook.katana"),
    INSTAGRAM("Instagram", "com.instagram.android"),
    MESSENGER("Messenger", "com.facebook.orca"),
    TWITTER_X("Twitter/X", "com.twitter.android"),
    OTHER("Outros apps", "*")
}

enum class UtilityAction(val label: String) {
    FIND_WATCH("Encontrar relógio"),
    FIND_PHONE("Encontrar celular"),
    ANTI_LOST_ON("Anti-perda ligado"),
    ANTI_LOST_OFF("Anti-perda desligado"),
    ALARM("Despertador"),
    SEDENTARY_REMINDER("Lembrete sedentário"),
    WATER_REMINDER("Lembrete beber água"),
    STOPWATCH("Cronômetro"),
    TIMER("Temporizador"),
    CAMERA_SHUTTER("Controle câmera"),
    MUSIC_PLAY_PAUSE("Controle música"),
    WEATHER("Previsão do tempo"),
    CALENDAR("Calendário"),
    CUSTOM_VIBRATION("Vibração personalizada")
}

enum class DeveloperMode(val label: String) {
    ENABLE_SNIFFER("Sniffer BLE interno"),
    EXPORT_JSON("Exportação JSON"),
    EXPORT_CSV("Exportação CSV"),
    DISCOVER_UUIDS("Descoberta automática de UUIDs"),
    HEX_CONSOLE("Console HEX"),
    CAPTURE_NOTIFICATIONS("Captura de notificações BLE"),
    FULL_RECORDING("Gravação completa relógio-celular")
}

data class HealthSnapshot(
    val heartRate: Int? = null,
    val spo2: Int? = null,
    val bloodPressureSystolic: Int? = null,
    val bloodPressureDiastolic: Int? = null,
    val sleepLightMinutes: Int = 0,
    val sleepDeepMinutes: Int = 0,
    val awakeMinutes: Int = 0,
    val highHeartRateAlert: Int = 120,
    val lowHeartRateAlert: Int = 45
)

data class FitnessSnapshot(
    val steps: Int = 0,
    val distanceMeters: Double = 0.0,
    val calories: Int = 0,
    val dailyStepGoal: Int = 8000,
    val activeSportMode: SportMode? = null,
    val workoutRunning: Boolean = false
)
