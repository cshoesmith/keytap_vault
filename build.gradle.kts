plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
}

// Avoid Windows OneDrive sync file-locking errors on Gradle intermediate build outputs.
if (rootDir.absolutePath.contains("OneDrive", ignoreCase = true)) {
    val externalBuildRoot = file("${System.getProperty("java.io.tmpdir")}/KeyTapVault-build")
    allprojects {
        layout.buildDirectory.set(file("$externalBuildRoot/${project.name}"))
    }
}
