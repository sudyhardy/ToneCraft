package com.example.tonecraft

import android.app.Application
import com.example.tonecraft.util.AppContainer

class ToneCraftApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppContainer.init(this)
    }
}
