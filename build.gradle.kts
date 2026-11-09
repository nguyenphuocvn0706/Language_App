// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    // Nạp Kotlin Gradle Plugin để AGP dùng phiên bản Kotlin mới hơn (built-in Kotlin).
    alias(libs.plugins.kotlin.compose) apply false
    id("com.google.gms.google-services") version "4.5.0" apply false
}