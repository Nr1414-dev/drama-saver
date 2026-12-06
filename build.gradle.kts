// Top-level build file — Drama Saver MVP
// Plugins are applied in app/build.gradle.kts (version catalog is not used
// in this MVP to keep the build as simple as possible).
// Versi plugin sama seperti Muse Holder MVP yang sudah terbukti
// bisa di-build lewat GitHub Actions (AGP 8.5.2 + Gradle 8.7).
plugins {
    id("com.android.application") version "8.5.2" apply false
    id("org.jetbrains.kotlin.android") version "2.0.20" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.20" apply false
}
