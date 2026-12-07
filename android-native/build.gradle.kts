plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
}

// Prevent Windows OneDrive sync locks on generated KSP / DEX build outputs when checked out inside OneDrive
subprojects {
    if (projectDir.absolutePath.contains("OneDrive", ignoreCase = true)) {
        layout.buildDirectory.set(
            file("${System.getProperty("user.home")}/.ecosnap-native-build/${project.name}")
        )
    }
}
