package com.superplanner.app.data

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Remembers whether the user agreed to send the week's activities to the remote AI.
 * Nothing leaves the device for "Organizar a semana" until this returns true.
 */
@Singleton
class AiConsentStore @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs = context.getSharedPreferences("ai_consent", Context.MODE_PRIVATE)

    fun hasOrganizeWeekConsent(): Boolean = prefs.getBoolean(KEY_ORGANIZE_WEEK, false)

    fun grantOrganizeWeekConsent() {
        prefs.edit().putBoolean(KEY_ORGANIZE_WEEK, true).apply()
    }

    private companion object {
        const val KEY_ORGANIZE_WEEK = "organize_week_v1"
    }
}
