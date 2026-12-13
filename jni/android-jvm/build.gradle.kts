/*
 * Android library artifact for the JVM-based Android target of :harfbuzz-kmp.
 *
 * Builds libharfbuzz_jni.so for every Android ABI with the NDK from the same
 * jni/ sources used by the desktop JVM artifacts, and packages them as
 * jniLibs. Consumers depend on :harfbuzz-kmp; this AAR arrives transitively and
 * NativeLoader falls back to System.loadLibrary("harfbuzz_jni").
 */
import org.gradle.internal.os.OperatingSystem

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.maven.publish)
}

group = rootProject.group
version = rootProject.version

// ---------------------------------------------------------------------------
// Toolchain discovery
// ---------------------------------------------------------------------------

fun localSdkDir(): String? {
    val f = rootProject.file("local.properties")
    if (!f.isFile) return null
    return f.readLines()
        .firstOrNull { it.trimStart().startsWith("sdk.dir=") }
        ?.substringAfter('=')
        ?.trim()
}

fun androidNdkPath(): String? {
    val home = System.getenv("ANDROID_HOME")
        ?: System.getenv("ANDROID_SDK_ROOT")
        ?: localSdkDir()
        ?: System.getProperty("user.home") + "/Library/Android/sdk"
    val ndkDir = File(home, "ndk")
    if (!ndkDir.isDirectory) return null
    return ndkDir.listFiles()
        ?.filter { it.isDirectory && it.name.matches(Regex("\\d+\\.\\d+\\.\\d+.*")) }
        ?.sortedBy { it.name }
        ?.lastOrNull()
        ?.absolutePath
}

fun resolveCmakeExecutable(): String {
    val exeName = if (OperatingSystem.current().isWindows) "cmake.exe" else "cmake"
    System.getenv("PATH")?.split(File.pathSeparator).orEmpty().forEach { dir ->
        val candidate = File(dir, exeName)
        if (candidate.isFile && candidate.canExecute()) return candidate.absolutePath
    }
    listOf("/opt/homebrew/bin", "/usr/local/bin", "/usr/bin", "/opt/local/bin").forEach { dir ->
        val candidate = File(dir, exeName)
        if (candidate.isFile && candidate.canExecute()) return candidate.absolutePath
    }
    return exeName
}

fun hostPrebuiltDir(ndk: String): String {
    val os = OperatingSystem.current()
    val arch = System.getProperty("os.arch").lowercase()
    val candidates = when {
        os.isMacOsX && arch.contains("aarch64") -> listOf("darwin-arm64", "darwin-x86_64")
        os.isMacOsX -> listOf("darwin-x86_64")
        os.isLinux && arch.contains("aarch64") -> listOf("linux-aarch64", "linux-x86_64")
        os.isLinux -> listOf("linux-x86_64")
        os.isWindows -> listOf("windows-x86_64")
        else -> error("Unsupported host for android-jvm build: $os/$arch")
    }
    // Recent NDKs may ship only the x86_64 prebuilt toolchain on Apple
    // silicon; pick whichever directory actually exists.
    return candidates.firstOrNull {
        File(ndk, "toolchains/llvm/prebuilt/$it").isDirectory
    } ?: error("No LLVM prebuilt toolchain found under $ndk for $os/$arch")
}

fun resolveNinjaExecutable(ndk: String): String {
    val exe = if (OperatingSystem.current().isWindows) ".exe" else ""
    listOf(
        "$ndk/prebuilt/${hostPrebuiltDir(ndk)}/bin/ninja$exe",
        "$ndk/build/tools/ninja$exe",
    ).forEach { candidate ->
        val f = File(candidate)
        if (f.isFile && f.canExecute()) return candidate
    }
    return "ninja"
}

val cmakeExecutable: String by lazy { resolveCmakeExecutable() }
val ndkPath: String? = androidNdkPath()
val ninjaExecutable: String by lazy { ndkPath?.let { resolveNinjaExecutable(it) } ?: "ninja" }

// All four NDK ABIs, aligned with minSdk 24 and the androidNative* targets.
val androidAbis = mapOf(
    "androidNativeArm64" to "arm64-v8a",
    "androidNativeArm32" to "armeabi-v7a",
    "androidNativeX64" to "x86_64",
    "androidNativeX86" to "x86",
)

// ---------------------------------------------------------------------------
// Android library
// ---------------------------------------------------------------------------

android {
    namespace = "cn.enaium.harfbuzz.android"
    compileSdk = 36
    defaultConfig {
        minSdk = 24
        consumerProguardFiles("consumer-rules.pro")
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    lint {
        abortOnError = false
    }
}

// ---------------------------------------------------------------------------
// Native: build libharfbuzz_jni.so for every ABI with the NDK.
// ---------------------------------------------------------------------------

val jniSourceDir = rootProject.file("jni").absolutePath
val generatedJniLibs = layout.buildDirectory.dir("generated/jniLibs")

abstract class PrepareJniLibsTask : DefaultTask() {

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @get:Input
    abstract val abis: MapProperty<String, String>

    @get:Input
    abstract val stripExecutable: Property<String>

    @TaskAction
    fun run() {
        outputDir.get().asFile.deleteRecursively()
        abis.get().forEach { (_, abi) ->
            val src = File(project.layout.buildDirectory.get().asFile, "cmake-jni/$abi/libharfbuzz_jni.so")
            if (!src.isFile) {
                throw GradleException("Missing native library for $abi: $src")
            }
            val dstDir = File(outputDir.get().asFile, abi)
            dstDir.mkdirs()
            val dst = File(dstDir, "libharfbuzz_jni.so")
            src.copyTo(dst, overwrite = true)
            val strip = File(stripExecutable.get())
            if (strip.isFile) {
                val process = ProcessBuilder(strip.absolutePath, "--strip-unneeded", dst.absolutePath)
                    .redirectErrorStream(true)
                    .start()
                val output = process.inputStream.bufferedReader().use { it.readText() }
                if (process.waitFor() != 0) {
                    throw GradleException("Failed to strip $dst: $output")
                }
            }
        }
    }
}

val jniInputs = listOf(
    rootProject.file("jni/CMakeLists.txt"),
    rootProject.file("jni/jni_harfbuzz.cpp"),
    rootProject.file("harfbuzz-kmp/native/hb_kmp_api.h"),
    rootProject.file("harfbuzz-kmp/native/hb_kmp_api.c"),
    rootProject.file("harfbuzz-kmp/native/hb_kmp_api_all.c"),
    rootProject.file("harfbuzz-kmp/native/hb_kmp_extra.c"),
)

ndkPath?.let { ndk ->
    val toolchain = "$ndk/build/cmake/android.toolchain.cmake"

    androidAbis.forEach { (_, abi) ->
        val buildDir = layout.buildDirectory.dir("cmake-jni/$abi")

        val configureTask = tasks.register<Exec>("configureJniLib_$abi") {
            doFirst {
                buildDir.get().asFile.mkdirs()
            }
            workingDir = buildDir.get().asFile
            commandLine(
                cmakeExecutable,
                "-G", "Ninja",
                "-DCMAKE_MAKE_PROGRAM=$ninjaExecutable",
                jniSourceDir,
                "-DCMAKE_BUILD_TYPE=Release",
                "-DCMAKE_TOOLCHAIN_FILE=$toolchain",
                "-DANDROID_ABI=$abi",
                "-DANDROID_PLATFORM=android-24",
                "-DANDROID_STL=c++_static",
                "-DANDROID_JNI=ON",
                // Play Store requires 16 KB page-size support on Android 15+.
                "-DANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON",
                "-DCMAKE_LIBRARY_OUTPUT_DIRECTORY=${buildDir.get().asFile.absolutePath}",
                "-UJNI_INCLUDE_DIR",
                "-UJNI_INCLUDE_DIR_PLATFORM",
            )
        }

        tasks.register<Exec>("buildJniLib_$abi") {
            dependsOn(configureTask)
            workingDir = buildDir.get().asFile
            commandLine(cmakeExecutable, "--build", ".", "--config", "Release")
            inputs.files(jniInputs)
            inputs.dir(rootProject.file("harfbuzz"))
            outputs.file(buildDir.map { it.file("libharfbuzz_jni.so") })
        }
    }
}

val prepareJniLibs = tasks.register<PrepareJniLibsTask>("prepareJniLibs") {
    outputDir.set(generatedJniLibs)
    abis.set(androidAbis)
    val stripExe = if (OperatingSystem.current().isWindows) "llvm-strip.exe" else "llvm-strip"
    stripExecutable.set(
        ndkPath?.let { ndk ->
            "$ndk/toolchains/llvm/prebuilt/${hostPrebuiltDir(ndk)}/bin/$stripExe"
        } ?: stripExe,
    )
}
prepareJniLibs.configure {
    androidAbis.values.forEach { abi ->
        dependsOn("buildJniLib_$abi")
    }
}

androidComponents {
    onVariants { variant ->
        variant.sources.jniLibs?.addGeneratedSourceDirectory(prepareJniLibs) { it.outputDir }
    }
}

// ---------------------------------------------------------------------------
// Publishing
// ---------------------------------------------------------------------------

mavenPublishing {
    publishToMavenCentral(automaticRelease = true)
    signAllPublications()
    coordinates(
        groupId = rootProject.group.toString(),
        artifactId = "harfbuzz-kmp-android-jvm",
        version = rootProject.version.toString(),
    )
    pom {
        name.set("harfbuzz-kmp-android-jvm")
        description.set(
            "Android library packaging the per-ABI libharfbuzz_jni shared library " +
                "for the Android target of harfbuzz-kmp. Not intended to be depended on directly.",
        )
        url.set("https://github.com/Enaium/harfbuzz-kmp")
        inceptionYear.set("2026")
        licenses {
            license {
                name.set("MIT")
                url.set("https://opensource.org/license/mit")
                distribution.set("repo")
            }
        }
        developers {
            developer {
                id.set("Enaium")
            }
        }
        scm {
            url.set("https://github.com/Enaium/harfbuzz-kmp")
            connection.set("scm:git:git@github.com:Enaium/harfbuzz-kmp.git")
            developerConnection.set("scm:git:git@github.com:Enaium/harfbuzz-kmp.git")
        }
        issueManagement {
            system.set("GitHub")
            url.set("https://github.com/Enaium/harfbuzz-kmp/issues")
        }
    }
}
