pluginManagement {
    repositories {
        google()
        gradlePluginPortal()
        mavenCentral()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)
    repositories {
        google()
        mavenLocal()
        mavenCentral()
    }
}

rootProject.name = "harfbuzz-kmp"

include(":harfbuzz-kmp")
include(":examples:shape")
include(":examples:browser")

// Per-OS/arch JNI artifacts that bundle the prebuilt libharfbuzz_jni shared
// library as a classpath resource. NativeLoader extracts the matching one at
// runtime.
listOf(
    "linux-x86_64",
    "linux-aarch64",
    "darwin-x86_64",
    "darwin-aarch64",
    "windows-x86_64",
).forEach { classifier ->
    val name = ":jni-jvm-$classifier"
    include(name)
    project(name).projectDir = file("jni/jvm/$classifier")
}

// Android library that bundles the per-ABI libharfbuzz_jni.so, so the Android
// target of :harfbuzz-kmp resolves its native library from the AAR.
include(":android-jvm")
project(":android-jvm").projectDir = file("jni/android-jvm")
