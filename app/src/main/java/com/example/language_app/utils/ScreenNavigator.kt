package com.example.language_app.utils

import android.app.Activity
import android.content.Intent

/**
 * Central navigation helper matching the Figma prototype flow.
 *
 * [open] keeps the current screen on the back stack (used for detail screens).
 * [switchTab] behaves like the prototype's bottom navigation: it brings the
 * target tab to the front and closes the current screen.
 */
object ScreenNavigator {

    fun open(activity: Activity, target: Class<*>) {
        activity.startActivity(Intent(activity, target))
    }

    fun switchTab(activity: Activity, target: Class<*>) {
        if (activity.javaClass == target) return
        activity.startActivity(
            Intent(activity, target).apply {
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
        )
        activity.finish()
    }
}
