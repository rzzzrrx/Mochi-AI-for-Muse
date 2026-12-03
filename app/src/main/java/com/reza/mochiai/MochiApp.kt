package com.reza.mochiai

import android.app.Application
import com.reza.mochiai.data.api.AgentBackend
import com.reza.mochiai.data.api.MetaModelApiBackend
import com.reza.mochiai.data.db.MochiDatabase
import com.reza.mochiai.data.prefs.SecureStore
import com.reza.mochiai.data.prefs.SettingsStore

class AppContainer(context: android.content.Context) {
    val db: MochiDatabase = MochiDatabase.get(context)
    val settingsStore = SettingsStore(context)
    val secureStore = SecureStore(context)
    val backend: AgentBackend = MetaModelApiBackend { secureStore.getApiKey() }
}

class MochiApp : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
