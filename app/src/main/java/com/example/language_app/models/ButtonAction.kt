package com.example.language_app.models

/**
 * Sealed class for type-safe button actions.
 * Allows declarative definition of what each button should do.
 */
sealed class ButtonAction {
    /**
     * Navigate to another activity/screen.
     * @param targetActivityClass The Activity class to navigate to
     * @param extras Optional extras to pass to the target activity
     */
    data class NavigateTo(val targetActivityClass: Class<*>, val extras: Map<String, String> = emptyMap()) : ButtonAction()

    /**
     * Show a toast message to the user.
     * @param message The message to display
     * @param duration Toast.LENGTH_SHORT or Toast.LENGTH_LONG
     */
    data class ShowToast(val message: String, val duration: Int = 0) : ButtonAction()

    /**
     * Execute a custom callback function.
     * @param callback The function to execute
     */
    data class Callback(val callback: () -> Unit) : ButtonAction()

    /**
     * Show a dialog or alert.
     * @param title The dialog title
     * @param message The dialog message
     */
    data class ShowDialog(val title: String, val message: String) : ButtonAction()

    /**
     * Open an external URL or web browser.
     * @param url The URL to open
     */
    data class OpenUrl(val url: String) : ButtonAction()

    /**
     * Save or persist data.
     * @param key The key to save data under
     * @param value The value to save
     */
    data class SaveData(val key: String, val value: String) : ButtonAction()
}