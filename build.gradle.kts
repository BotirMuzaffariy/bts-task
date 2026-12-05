plugins {
    // this is necessary to avoid the plugins to be loaded multiple times
    // in each subproject's classloader
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidMultiplatformLibrary) apply false
    alias(libs.plugins.androidxRoom) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.kotlinSerialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.ktlint) apply false
}

// Static analysis is applied to every Kotlin module the same way.
subprojects {
    apply(plugin = rootProject.libs.plugins.ktlint.get().pluginId)
    apply(plugin = rootProject.libs.plugins.detekt.get().pluginId)

    extensions.configure<dev.detekt.gradle.extensions.DetektExtension> {
        buildUponDefaultConfig.set(true)
        config.setFrom(rootProject.file("config/detekt/detekt.yml"))
        // KMP source sets live under src/<sourceSet>/kotlin; the default source only covers src/main.
        source.setFrom(fileTree("src") { include("**/kotlin/**/*.kt") })
        parallel.set(true)
    }

    extensions.configure<org.jlleitschuh.gradle.ktlint.KtlintExtension> {
        filter {
            // Generated sources (Room/KSP, Compose resources) are not ours to format.
            exclude { it.file.path.contains("/build/") }
        }
    }
}
