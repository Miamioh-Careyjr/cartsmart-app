// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.google.services) apply false
}

tasks.register("assembleDebug") {
    dependsOn(":app:assembleDebug")
}

tasks.register("assembleRelease") {
    dependsOn(":app:assembleRelease")
}

tasks.register("assemble") {
    dependsOn(":app:assemble")
}

tasks.register("build") {
    dependsOn(":app:build")
}
