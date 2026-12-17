package com.onionmessenger.app

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

/**
 * How the app appears on the home screen and in notifications. Each choice is a launcher entry in the
 * manifest; exactly one is enabled. The app's name in the system settings stays the same.
 */
enum class Disguise(private val alias: String, @StringRes val label: Int, @DrawableRes val notificationIcon: Int) {
    NONE("Launcher", R.string.app_name, R.drawable.ic_notification),
    CALCULATOR("LauncherCalculator", R.string.disguise_calculator, R.drawable.ic_notification_plain),
    NOTES("LauncherNotes", R.string.disguise_notes, R.drawable.ic_notification_plain),
    WEATHER("LauncherWeather", R.string.disguise_weather, R.drawable.ic_notification_plain);

    private fun component(context: Context) = ComponentName(context.packageName, "com.onionmessenger.app.$alias")

    companion object {
        fun current(context: Context): Disguise {
            val packages = context.packageManager
            return entries.firstOrNull { disguise ->
                when (packages.getComponentEnabledSetting(disguise.component(context))) {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
                    PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> disguise == NONE
                    else -> false
                }
            } ?: NONE
        }

        /** The launcher may take a moment to show the change, and may remove shortcuts to the old entry. */
        fun choose(context: Context, chosen: Disguise) {
            val packages = context.packageManager
            // The new entry first, so that there is never none.
            for (disguise in listOf(chosen) + entries.filter { it != chosen }) {
                packages.setComponentEnabledSetting(
                    disguise.component(context),
                    if (disguise == chosen) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }
        }
    }
}
