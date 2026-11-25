package com.chate.thesis

import android.app.Application

class ThesisApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val themePrefs = ThemePreferences(this)
        themePrefs.applyNightMode()
    }
}
