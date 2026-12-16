package com.cuuu.mutai.storage

import android.content.Context

/** Настройки онлайн-режима чата. */
class Settings(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("mutai_settings", Context.MODE_PRIVATE)

    var endpoint: String
        get() = prefs.getString("endpoint", "https://api.openai.com/v1") ?: ""
        set(value) = prefs.edit().putString("endpoint", value).apply()

    var apiKey: String
        get() = prefs.getString("apiKey", "") ?: ""
        set(value) = prefs.edit().putString("apiKey", value).apply()

    var model: String
        get() = prefs.getString("model", "gpt-4o-mini") ?: ""
        set(value) = prefs.edit().putString("model", value).apply()

    var online: Boolean
        get() = prefs.getBoolean("online", false)
        set(value) = prefs.edit().putBoolean("online", value).apply()
}
