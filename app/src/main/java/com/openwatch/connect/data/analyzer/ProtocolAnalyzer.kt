package com.openwatch.connect.data.analyzer

import com.openwatch.connect.domain.model.BleLog

class ProtocolAnalyzer {
    fun summarize(logs: List<BleLog>): String {
        val writes = logs.count { it.type.name == "WRITE" }
        val reads = logs.count { it.type.name == "READ" }
        val notifications = logs.count { it.type.name == "NOTIFICATION" || it.type.name == "INDICATION" }
        return "Writes: $writes | Reads: $reads | Notify/Indicate: $notifications"
    }
}
