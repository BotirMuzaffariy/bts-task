package uz.muzaffariy.btstask.permission

import android.content.Context
import androidx.core.content.edit

private const val PREFERENCES_NAME = "location_permission"
private const val KEY_REQUESTED = "requested"

/**
 * Remembers that the permission dialog was shown. Without an Activity Android cannot tell "never asked"
 * from "denied", so this flag disambiguates the two.
 */
internal class LocationPermissionRequestFlag(
    context: Context,
) {
    private val preferences = context.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    var wasRequested: Boolean
        get() = preferences.getBoolean(KEY_REQUESTED, false)
        set(value) = preferences.edit { putBoolean(KEY_REQUESTED, value) }
}
