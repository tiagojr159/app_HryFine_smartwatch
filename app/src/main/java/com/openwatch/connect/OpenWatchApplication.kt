package com.openwatch.connect

import android.app.Application
import com.openwatch.connect.data.AppContainer

class OpenWatchApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
