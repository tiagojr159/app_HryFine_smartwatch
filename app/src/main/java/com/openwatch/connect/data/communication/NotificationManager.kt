package com.openwatch.connect.data.communication

import com.openwatch.connect.domain.model.SocialAppChannel

class NotificationManager {
    fun supportedChannels(): List<SocialAppChannel> = SocialAppChannel.entries
}
