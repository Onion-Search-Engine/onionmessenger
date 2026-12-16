package com.onionmessenger.app

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/**
 * The language chosen inside the app. Android 13 and later store and apply it themselves, also in
 * the system settings; on older versions we keep it and wrap each context.
 *
 * To add a language: add `res/values-xx/strings.xml`, then list it here and in `locales_config.xml`.
 */
object AppLanguage {
    /** Language tags in the order shown to the user. English is the default and the fallback. */
    val SUPPORTED = listOf("en", "de", "fr", "es", "pt", "ru", "zh", "ko", "ja", "ar", "fa")

    /** Each language in its own words, so people can find theirs from any other. */
    fun nameOf(tag: String): String = Locale.forLanguageTag(tag).let { locale ->
        locale.getDisplayLanguage(locale).replaceFirstChar { it.titlecase(locale) }
    }

    /** The chosen tag, or null to follow the system. */
    fun current(context: Context): String? = if (Build.VERSION.SDK_INT >= 33) {
        context.getSystemService(LocaleManager::class.java).applicationLocales.takeIf { !it.isEmpty }?.get(0)?.language
    } else {
        preferences(context).getString(KEY, null)
    }

    fun choose(activity: Activity, tag: String?) {
        if (Build.VERSION.SDK_INT >= 33) {
            activity.getSystemService(LocaleManager::class.java).applicationLocales =
                if (tag == null) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
        } else {
            preferences(activity).edit().putString(KEY, tag).apply()
            activity.recreate()
        }
    }

    fun wrap(base: Context): Context {
        if (Build.VERSION.SDK_INT >= 33) return base
        val tag = current(base) ?: return base
        val configuration = base.resources.configuration.apply { setLocales(LocaleList.forLanguageTags(tag)) }
        return base.createConfigurationContext(configuration)
    }

    private const val KEY = "language"
    private fun preferences(context: Context) = context.getSharedPreferences("language", Context.MODE_PRIVATE)
}
