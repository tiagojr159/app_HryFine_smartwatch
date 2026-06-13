package com.openwatch.connect.data.ota

class OtaUpdateManager {
    fun isModelSupported(modelName: String?): Boolean =
        modelName?.contains("S11", ignoreCase = true) == true ||
            modelName?.contains("D20", ignoreCase = true) == true
}
