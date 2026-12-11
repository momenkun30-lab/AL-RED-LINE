package com.example.data.local

import android.content.Context
import com.example.model.AppLanguage

/**
 * Lightweight device preference store for `alrl.lang` so the chosen language persists
 * synchronously across cold starts, AuthScreen (pre-login / post-logout), and WebViews.
 */
object AlRedLineLanguagePrefs {
    private const val PREFS_NAME = "alrl_prefs"
    private const val KEY_LANG = "alrl.lang"

    fun hasExplicitChoice(context: Context): Boolean = runCatching {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).contains(KEY_LANG)
    }.getOrDefault(false)

    fun getLanguage(context: Context): AppLanguage = runCatching {
        val code = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LANG, null)
        if (code.equals("en", ignoreCase = true)) AppLanguage.EN else AppLanguage.AR
    }.getOrDefault(AppLanguage.AR)

    fun setLanguage(context: Context, language: AppLanguage) {
        runCatching {
            val code = if (language == AppLanguage.EN) "en" else "ar"
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LANG, code)
                .apply()
        }
    }
}
