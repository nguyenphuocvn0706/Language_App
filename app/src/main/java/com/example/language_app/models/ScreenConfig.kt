package com.example.language_app.models

/**
 * Data class for image loading configuration.
 *
 * @param imageViewId The resource ID of the target ImageView
 * @param imageUrl The URL of the image to load
 * @param fallbackDrawable Optional fallback drawable resource ID
 */
data class ImageConfig(
    val imageViewId: Int,
    val imageUrl: String,
    val fallbackDrawable: Int? = null
)

/**
 * Data class for button click listener configuration.
 *
 * @param buttonId The resource ID of the button
 * @param onClickAction The callback to execute on button click
 */
data class ButtonConfig(
    val buttonId: Int,
    val onClickAction: () -> Unit
)

/**
 * Data class for EditText input configuration.
 *
 * @param editTextId The resource ID of the EditText
 * @param onTextChanged Callback when text changes; receives the new text value
 */
data class InputConfig(
    val editTextId: Int,
    val onTextChanged: (String) -> Unit
)

/**
 * Sealed class representing different screen types.
 * Allows type-safe screen configuration management.
 */
sealed class ScreenType {
    data class VocabularyDetail(val config: VocabularyScreenConfig) : ScreenType()
    data class ImageRecognition(val config: ImageRecognitionScreenConfig) : ScreenType()
    data class SearchHistory(val config: SearchHistoryScreenConfig) : ScreenType()
    object Settings : ScreenType()
}

/**
 * Configuration for vocabulary detail screen.
 *
 * @param images List of image loading configurations
 * @param buttons List of button configurations
 */
data class VocabularyScreenConfig(
    val images: List<ImageConfig>,
    val buttons: List<ButtonConfig>
)

/**
 * Configuration for image recognition screen.
 *
 * @param images List of image loading configurations
 * @param buttons List of button configurations
 * @param inputs List of input field configurations
 */
data class ImageRecognitionScreenConfig(
    val images: List<ImageConfig>,
    val buttons: List<ButtonConfig>,
    val inputs: List<InputConfig> = emptyList()
)

/**
 * Configuration for search history screen.
 *
 * @param images List of image loading configurations
 * @param buttons List of button configurations
 * @param inputs List of input field configurations
 */
data class SearchHistoryScreenConfig(
    val images: List<ImageConfig>,
    val buttons: List<ButtonConfig>,
    val inputs: List<InputConfig> = emptyList()
)