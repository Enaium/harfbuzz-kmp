import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

kotlin {
    jvm {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_21)
        }
        mainRun {
            mainClass = "cn.enaium.harfbuzz.example.Main_jvmKt"
        }
    }
    macosArm64 { binaries.executable() }
    linuxX64 { binaries.executable() }
    mingwX64 { binaries.executable() }
    androidNativeArm64 { binaries.sharedLib("main") }
    androidNativeArm32 { binaries.sharedLib("main") }
    androidNativeX64 { binaries.sharedLib("main") }
    androidNativeX86 { binaries.sharedLib("main") }
    js(IR) {
        binaries.executable()
        nodejs()
    }
    // Library variant consumed by the wasmJs browser example.
    wasmJs()

    sourceSets {
        val commonMain = getByName("commonMain")
        val nativeMain = create("nativeMain") { dependsOn(commonMain) }
        macosArm64Main { dependsOn(nativeMain) }
        linuxX64Main { dependsOn(nativeMain) }
        mingwX64Main { dependsOn(nativeMain) }

        commonMain {
            dependencies {
                implementation(project(":harfbuzz-kmp"))
            }
        }
    }
}
