package com.christopherlook.opencodemobile.data

import android.content.Context

class Prefs(context: Context) {

    private val sp = context.getSharedPreferences("opencode", Context.MODE_PRIVATE)

    var baseUrl: String
        get() = sp.getString("url", "http://127.0.0.1:4099") ?: "http://127.0.0.1:4099"
        set(value) = sp.edit().putString("url", value).apply()

    var password: String
        get() = sp.getString("password", "") ?: ""
        set(value) = sp.edit().putString("password", value).apply()

    val connected: Boolean get() = password.isNotBlank()
}
