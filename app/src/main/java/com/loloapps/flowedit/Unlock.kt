package com.loloapps.flowedit

import android.content.Context

/**
 * The one-time unlock. While [LOCKS_ON] is false, nothing is locked (this is the private build).
 * For the Google Play release, [LOCKS_ON] becomes true and the "Unlock" button is connected to Google Play Billing.
 */
object Unlock {
    const val LOCKS_ON = false

    /** The tools that need the unlock in the Play release. */
    enum class Feature(val label: String) { STUDIO("Subtitle studio"), ENLARGER("Picture enlarger") }

    private const val PREFS = "flowedit_prefs"

    fun isUnlocked(ctx: Context): Boolean =
        !LOCKS_ON || ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("unlocked", false)

    /** Called when Google Play confirms the purchase. */
    fun markUnlocked(ctx: Context) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("unlocked", true).apply()
    }
}
