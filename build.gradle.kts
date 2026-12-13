plugins {
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.maven.publish) apply false
    alias(libs.plugins.android.kmp.library) apply false
    alias(libs.plugins.android.library) apply false
}

// ==================== Project coordinates ====================
allprojects {
    group = "cn.enaium.harfbuzz"
    // <wrapper version>-fixed.<pinned HarfBuzz release>. The whole string is
    // valid semver, so Maven and npm share one version.
    version = "1.0.0-fixed.15.2.0"
}
