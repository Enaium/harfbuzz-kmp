import org.gradle.internal.os.OperatingSystem
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.maven.publish)
}

group = rootProject.group
version = rootProject.version

val harfbuzzDir = rootProject.projectDir.resolve("harfbuzz")
val sharedNativeDir = projectDir.resolve("native")

val hostOs = OperatingSystem.current()
val hostArch = System.getProperty("os.arch").lowercase()

fun hasTool(name: String): Boolean =
    System.getenv("PATH")?.split(File.pathSeparator).orEmpty().any { dir ->
        val file = File(dir, name)
        file.isFile && file.canExecute()
    }

fun androidNdkPath(): String? {
    val home = System.getenv("ANDROID_HOME")
        ?: System.getenv("ANDROID_SDK_ROOT")
        ?: System.getProperty("user.home") + "/Library/Android/sdk"
    val ndkDir = File(home, "ndk")
    if (!ndkDir.isDirectory) return null
    return ndkDir.listFiles()
        ?.filter { it.isDirectory && it.name.matches(Regex("\\d+\\.\\d+\\.\\d+.*")) }
        ?.sortedBy { it.name }
        ?.lastOrNull()
        ?.absolutePath
}

fun canBuildNativeTarget(targetName: String): Boolean = when {
    targetName.startsWith("macos") && hostOs.isMacOsX -> true
    (targetName.startsWith("ios") || targetName.startsWith("tvos") || targetName.startsWith("watchos")) &&
        hostOs.isMacOsX -> true
    targetName == "linuxX64" && hostOs.isLinux -> true
    targetName == "linuxArm64" && hostOs.isLinux &&
        (hostArch == "aarch64" || hostArch == "arm64" || hasTool("aarch64-linux-gnu-gcc")) -> true
    targetName == "mingwX64" && (hostOs.isLinux || hostOs.isMacOsX) && hasTool("x86_64-w64-mingw32-gcc") -> true
    targetName.startsWith("androidNative") && androidNdkPath() != null -> true
    else -> false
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

val cmakeExecutable: String by lazy { resolveCmakeExecutable() }

fun appleDeploymentTarget(targetName: String): String = when {
    targetName.startsWith("macos") -> "12.0"
    targetName.startsWith("ios") || targetName.startsWith("tvos") -> "15.0"
    targetName.startsWith("watchos") -> "9.0"
    else -> "15.0"
}

fun appleSystemName(targetName: String): String = when {
    targetName.startsWith("macos") -> "Darwin"
    targetName.startsWith("ios") -> "iOS"
    targetName.startsWith("tvos") -> "tvOS"
    targetName.startsWith("watchos") -> "watchOS"
    else -> "Darwin"
}

fun appleSysroot(targetName: String): String = when {
    targetName == "iosArm64" -> "iphoneos"
    targetName == "iosX64" || targetName == "iosSimulatorArm64" -> "iphonesimulator"
    targetName == "tvosArm64" -> "appletvos"
    targetName == "tvosX64" || targetName == "tvosSimulatorArm64" -> "appletvsimulator"
    targetName == "watchosArm64" || targetName == "watchosDeviceArm64" -> "watchos"
    targetName == "watchosX64" || targetName == "watchosSimulatorArm64" -> "watchsimulator"
    else -> ""
}

fun appleArch(targetName: String): String = when (targetName) {
    "macosArm64", "iosArm64", "iosSimulatorArm64", "tvosArm64", "tvosSimulatorArm64",
    "watchosArm64", "watchosSimulatorArm64" -> "arm64"
    "watchosDeviceArm64" -> "arm64_32"
    "macosX64", "iosX64", "tvosX64", "watchosX64" -> "x86_64"
    else -> "arm64"
}

kotlin {
    // ==================== JVM ====================
    jvm {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_21)
        }
    }

    // ==================== Android (JVM) ====================
    // Reuses the JVM implementation. The companion :android-jvm AAR packages
    // libharfbuzz_jni.so for every Android ABI; NativeLoader falls back to
    // System.loadLibrary on Android.
    android {
        namespace = "cn.enaium.harfbuzz"
        compileSdk = 36
        minSdk = 24

        compilations.configureEach {
            compileTaskProvider.configure {
                compilerOptions {
                    jvmTarget.set(JvmTarget.JVM_21)
                }
            }
        }
    }

    // ==================== Native ====================
    macosArm64()
    macosX64()
    iosArm64()
    iosX64()
    iosSimulatorArm64()
    tvosArm64()
    tvosX64()
    tvosSimulatorArm64()
    watchosArm64()
    watchosDeviceArm64()
    watchosX64()
    watchosSimulatorArm64()
    linuxX64()
    linuxArm64()
    mingwX64()
    androidNativeArm64()
    androidNativeArm32()
    androidNativeX64()
    androidNativeX86()

    // ==================== Web ====================
    // Library targets only need compilation. Browser/Node runtimes belong to
    // the example modules; declaring them here would add Node/Karma test
    // infrastructure (and a Node download) to every `build`.
    js(IR)
    wasmJs()

    // ==================== cinterop for all native targets ====================
    targets.withType<KotlinNativeTarget>().configureEach {
        val targetName = name
        val canBuild = canBuildNativeTarget(targetName)
        compilations.getByName("main") {
            cinterops {
                create("harfbuzz") {
                    defFile(project.file("src/nativeInterop/cinterop/harfbuzz.def"))
                    includeDirs(
                        rootProject.file("harfbuzz/src"),
                        project.file("native"),
                    )
                    if (canBuild) {
                        val outputDir = layout.buildDirectory.dir("native/$targetName").get().asFile
                        // Static link order matters: the wrapper references
                        // both HarfBuzz archives, and subset references core.
                        extraOpts(
                            "-libraryPath", outputDir.absolutePath,
                            "-staticLibrary", "libharfbuzz-kmp.a",
                            "-staticLibrary", "libharfbuzz-subset.a",
                            "-staticLibrary", "libharfbuzz.a",
                        )
                    }
                }
            }
        }
    }

    // ==================== Source sets ====================
    sourceSets {
        val commonMain = getByName("commonMain")
        val commonTest = getByName("commonTest")

        val nativeMain = create("nativeMain") { dependsOn(commonMain) }
        val nativeTest = create("nativeTest") { dependsOn(commonTest) }
        val appleMain = create("appleMain") { dependsOn(nativeMain) }
        val appleTest = create("appleTest") { dependsOn(nativeTest) }
        val linuxMain = create("linuxMain") { dependsOn(nativeMain) }
        val linuxTest = create("linuxTest") { dependsOn(nativeTest) }
        val mingwMain = create("mingwMain") { dependsOn(nativeMain) }
        val mingwTest = create("mingwTest") { dependsOn(nativeTest) }
        val androidNativeMain = create("androidNativeMain") { dependsOn(nativeMain) }
        val androidNativeTest = create("androidNativeTest") { dependsOn(nativeTest) }

        val nativeMainTargets = listOf(
            "macosArm64", "macosX64",
            "iosArm64", "iosX64", "iosSimulatorArm64",
            "tvosArm64", "tvosX64", "tvosSimulatorArm64",
            "watchosArm64", "watchosDeviceArm64", "watchosX64", "watchosSimulatorArm64",
            "linuxX64", "linuxArm64",
            "mingwX64",
            "androidNativeArm64", "androidNativeArm32", "androidNativeX64", "androidNativeX86",
        )
        nativeMainTargets.forEach { target ->
            getByName("${target}Main").dependsOn(nativeMain)
            getByName("${target}Test").dependsOn(nativeTest)
        }
        listOf(
            "macosArm64", "macosX64",
            "iosArm64", "iosX64", "iosSimulatorArm64",
            "tvosArm64", "tvosX64", "tvosSimulatorArm64",
            "watchosArm64", "watchosDeviceArm64", "watchosX64", "watchosSimulatorArm64",
        ).forEach { target ->
            getByName("${target}Main").dependsOn(appleMain)
            getByName("${target}Test").dependsOn(appleTest)
        }
        listOf("linuxX64", "linuxArm64").forEach { target ->
            getByName("${target}Main").dependsOn(linuxMain)
            getByName("${target}Test").dependsOn(linuxTest)
        }
        getByName("mingwX64Main").dependsOn(mingwMain)
        getByName("mingwX64Test").dependsOn(mingwTest)
        listOf("androidNativeArm64", "androidNativeArm32", "androidNativeX64", "androidNativeX86").forEach { target ->
            getByName("${target}Main").dependsOn(androidNativeMain)
            getByName("${target}Test").dependsOn(androidNativeTest)
        }

        commonMain.dependencies {
            implementation(kotlin("stdlib-common"))
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        jvmMain.dependencies {
            // Brings the right prebuilt JNI shared library for the host at
            // runtime; NativeLoader extracts and System.load()s it.
            runtimeOnly(project(":jni-jvm-linux-x86_64"))
            runtimeOnly(project(":jni-jvm-linux-aarch64"))
            runtimeOnly(project(":jni-jvm-darwin-x86_64"))
            runtimeOnly(project(":jni-jvm-darwin-aarch64"))
            runtimeOnly(project(":jni-jvm-windows-x86_64"))
        }
        jvmTest.dependencies {
            implementation(libs.kotlin.test)
        }
        getByName("androidMain") {
            kotlin.srcDir("src/jvmMain/kotlin")
            dependencies {
                api(project(":android-jvm"))
            }
        }
        jsMain.dependencies {
            implementation(libs.kotlinx.browser)
        }
        wasmJsMain.dependencies {
            implementation(libs.kotlinx.browser)
        }
    }
}

// Native test executables can only be linked for targets whose static
// HarfBuzz archive was built on this host. Bindings-only klibs (e.g. linuxX64
// on macOS) still compile, but their test link would fail with undefined
// HarfBuzz symbols; disable those link tasks so `build` works on every host.
val allNativeTargets = listOf(
    "macosArm64", "macosX64",
    "iosArm64", "iosX64", "iosSimulatorArm64",
    "tvosArm64", "tvosX64", "tvosSimulatorArm64",
    "watchosArm64", "watchosDeviceArm64", "watchosX64", "watchosSimulatorArm64",
    "linuxX64", "linuxArm64",
    "mingwX64",
    "androidNativeArm64", "androidNativeArm32", "androidNativeX64", "androidNativeX86",
)
val nonBuildableNativeSuffixes = allNativeTargets
    .filterNot { canBuildNativeTarget(it) }
    .map { it.replaceFirstChar { c -> c.uppercase() } }

tasks.matching { task ->
    task.name.startsWith("link") &&
        task.name.contains("Test") &&
        nonBuildableNativeSuffixes.any { task.name.endsWith(it) }
}.configureEach {
    enabled = false
}

// Simulator tests can only run when the matching Xcode runtime is installed.
// (GitHub macOS runners often ship only the iOS runtime.)
fun installedSimulatorRuntimes(): String {
    if (!hostOs.isMacOsX) return ""
    return runCatching {
        val process = ProcessBuilder("xcrun", "simctl", "list", "runtimes")
            .redirectErrorStream(true)
            .start()
        process.inputStream.bufferedReader().use { it.readText() }
    }.getOrDefault("")
}

val simulatorRuntimes: String by lazy { installedSimulatorRuntimes() }

tasks.matching { it.name == "tvosSimulatorArm64Test" }.configureEach {
    onlyIf { "tvOS" in simulatorRuntimes }
}
tasks.matching { it.name == "watchosSimulatorArm64Test" }.configureEach {
    onlyIf { "watchOS" in simulatorRuntimes }
}

// ==================== Native: build static HarfBuzz library per target ====================
val nativeCMakeDir = projectDir.resolve("native")

fun registerNativeBuildTasks(targetName: String, cmakeFlags: List<String> = emptyList()) {
    val outputDir = layout.buildDirectory.dir("native/$targetName").get().asFile
    val cmakeBuildDir = layout.buildDirectory.dir("cmake-$targetName").get().asFile

    val configureTask = tasks.register<Exec>("configureNative_$targetName") {
        onlyIf { canBuildNativeTarget(targetName) }
        doFirst {
            cmakeBuildDir.mkdirs()
            outputDir.mkdirs()
        }
        workingDir = cmakeBuildDir
        commandLine(
            listOf(
                cmakeExecutable, nativeCMakeDir.absolutePath,
                "-DCMAKE_BUILD_TYPE=Release",
                "-DHB_SOURCE_DIR=${harfbuzzDir.absolutePath}",
                "-DHB_KMP_OUTPUT_DIR=${outputDir.absolutePath}",
            ) + cmakeFlags,
        )
    }

    val buildTask = tasks.register<Exec>("buildNative_$targetName") {
        onlyIf { canBuildNativeTarget(targetName) }
        dependsOn(configureTask)
        workingDir = cmakeBuildDir
        commandLine(cmakeExecutable, "--build", ".", "--config", "Release")
    }

    if (canBuildNativeTarget(targetName)) {
        tasks.matching {
            it.name.startsWith("cinteropHarfbuzz") && it.name.endsWith(targetName.replaceFirstChar { c -> c.uppercase() })
        }.configureEach {
            dependsOn(buildTask)
            inputs.files(
                outputDir.resolve("libharfbuzz.a"),
                outputDir.resolve("libharfbuzz-subset.a"),
                outputDir.resolve("libharfbuzz-kmp.a"),
            )
        }
        tasks.matching {
            it.name.startsWith("link") && it.name.endsWith(targetName.replaceFirstChar { c -> c.uppercase() })
        }.configureEach {
            dependsOn(buildTask)
        }
    }
}

fun appleFlags(targetName: String): List<String> {
    val sysroot = appleSysroot(targetName)
    return listOf(
        "-DCMAKE_SYSTEM_NAME=${appleSystemName(targetName)}",
        "-DCMAKE_SYSTEM_PROCESSOR=${appleArch(targetName)}",
        "-DCMAKE_OSX_ARCHITECTURES=${appleArch(targetName)}",
        "-DCMAKE_OSX_DEPLOYMENT_TARGET=${appleDeploymentTarget(targetName)}",
    ) + if (sysroot.isEmpty()) emptyList() else listOf("-DCMAKE_OSX_SYSROOT=$sysroot")
}

if (hostOs.isMacOsX) {
    listOf(
        "macosArm64", "macosX64",
        "iosArm64", "iosX64", "iosSimulatorArm64",
        "tvosArm64", "tvosX64", "tvosSimulatorArm64",
        "watchosArm64", "watchosDeviceArm64", "watchosX64", "watchosSimulatorArm64",
    ).forEach { registerNativeBuildTasks(it, appleFlags(it)) }
    if (hasTool("x86_64-w64-mingw32-gcc")) {
        registerNativeBuildTasks(
            "mingwX64",
            listOf(
                "-DCMAKE_SYSTEM_NAME=Windows",
                "-DCMAKE_SYSTEM_PROCESSOR=x86_64",
                "-DCMAKE_C_COMPILER=x86_64-w64-mingw32-gcc",
                "-DCMAKE_CXX_COMPILER=x86_64-w64-mingw32-g++",
            ),
        )
    }
} else if (hostOs.isLinux) {
    registerNativeBuildTasks("linuxX64")
    if (hostArch == "aarch64" || hostArch == "arm64" || hasTool("aarch64-linux-gnu-gcc")) {
        registerNativeBuildTasks(
            "linuxArm64",
            if (hostArch == "aarch64" || hostArch == "arm64") emptyList() else listOf(
                "-DCMAKE_SYSTEM_NAME=Linux",
                "-DCMAKE_SYSTEM_PROCESSOR=aarch64",
                "-DCMAKE_C_COMPILER=aarch64-linux-gnu-gcc",
                "-DCMAKE_CXX_COMPILER=aarch64-linux-gnu-g++",
            ),
        )
    }
    if (hasTool("x86_64-w64-mingw32-gcc")) {
        registerNativeBuildTasks(
            "mingwX64",
            listOf(
                "-DCMAKE_SYSTEM_NAME=Windows",
                "-DCMAKE_SYSTEM_PROCESSOR=x86_64",
                "-DCMAKE_C_COMPILER=x86_64-w64-mingw32-gcc",
                "-DCMAKE_CXX_COMPILER=x86_64-w64-mingw32-g++",
            ),
        )
    }
}

androidNdkPath()?.let { ndk ->
    val toolchain = "$ndk/build/cmake/android.toolchain.cmake"
    fun androidFlags(abi: String, platform: String) = listOf(
        "-DCMAKE_TOOLCHAIN_FILE=$toolchain",
        "-DANDROID_ABI=$abi",
        "-DANDROID_PLATFORM=$platform",
        "-DANDROID_STL=c++_static",
    )
    registerNativeBuildTasks("androidNativeArm64", androidFlags("arm64-v8a", "android-24"))
    registerNativeBuildTasks("androidNativeArm32", androidFlags("armeabi-v7a", "android-24"))
    registerNativeBuildTasks("androidNativeX64", androidFlags("x86_64", "android-24"))
    registerNativeBuildTasks("androidNativeX86", androidFlags("x86", "android-24"))
}

// ==================== Publishing ====================
mavenPublishing {
    publishToMavenCentral(automaticRelease = true)
    signAllPublications()

    coordinates(
        groupId = group.toString(),
        artifactId = "harfbuzz-kmp",
        version = null,
    )

    pom {
        name.set("harfbuzz-kmp")
        description.set(
            "Kotlin Multiplatform bindings for HarfBuzz. " +
                "JVM and Android use a self-contained JNI shared library; native targets embed the " +
                "statically compiled HarfBuzz library into the published klib; wasmJs uses an " +
                "Emscripten module. The Android AAR ships libharfbuzz_jni.so for all four ABIs.",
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

// ==================== wasmJs: Emscripten module ====================
fun emsdkPath(): String {
    System.getenv("EMSDK")?.takeIf { it.isNotBlank() }?.let { return it }
    providers.gradleProperty("wasm.emsdk").orNull?.takeIf { it.isNotBlank() }?.let { return it }
    val home = System.getProperty("user.home")
    listOf(File(home, "emsdk"), File(home, "sdk/emsdk"))
        .forEach { if (it.isDirectory()) return it.absolutePath }
    return ""
}

val wasmEmsdk = emsdkPath()
val wasmEmcc = File(wasmEmsdk, "upstream/emscripten/emcc")
val wasmToolchain = File(wasmEmsdk, "upstream/emscripten/cmake/Modules/Platform/Emscripten.cmake")
val wasmDir = projectDir.resolve("wasm")
val wasmOutput = layout.buildDirectory.dir("wasm").get().asFile

fun wasmEnv(): Map<String, String> {
    val pythonDir = File(wasmEmsdk, "python").listFiles()?.firstOrNull { it.isDirectory }
    return if (pythonDir != null) {
        mapOf("PATH" to "${pythonDir.absolutePath}/bin:${System.getenv("PATH")}")
    } else {
        emptyMap()
    }
}

tasks.register<Exec>("configureWasmHarfBuzz") {
    onlyIf { wasmEmsdk.isNotEmpty() }
    doFirst {
        File(wasmOutput, "cmake").mkdirs()
        wasmOutput.mkdirs()
    }
    workingDir = File(wasmOutput, "cmake")
    environment(wasmEnv())
    val makeProgram = if (hostOs.isWindows) "nmake" else "/usr/bin/make"
    commandLine(
        cmakeExecutable, wasmDir.absolutePath,
        "-DCMAKE_BUILD_TYPE=Release",
        "-DCMAKE_TOOLCHAIN_FILE=${wasmToolchain.absolutePath}",
        "-DCMAKE_MAKE_PROGRAM=$makeProgram",
        "-DHB_SOURCE_DIR=${harfbuzzDir.absolutePath}",
        "-DHB_KMP_OUTPUT_DIR=${wasmOutput.absolutePath}",
    )
}

tasks.register<Exec>("buildWasmHarfBuzz") {
    onlyIf { wasmEmsdk.isNotEmpty() }
    dependsOn("configureWasmHarfBuzz")
    workingDir = File(wasmOutput, "cmake")
    environment(wasmEnv())
    commandLine(cmakeExecutable, "--build", ".", "--config", "Release")
}

val harfbuzzRevision = providers.provider {
    ProcessBuilder("git", "-C", harfbuzzDir.absolutePath, "rev-parse", "HEAD")
        .redirectErrorStream(true)
        .start()
        .inputStream.bufferedReader()
        .use { it.readText().trim() }
}

tasks.register<Exec>("linkWasmHarfBuzz") {
    onlyIf { wasmEmsdk.isNotEmpty() }
    dependsOn("buildWasmHarfBuzz")
    workingDir = wasmDir
    environment(wasmEnv())
    doFirst {
        wasmOutput.mkdirs()
        val exports = Regex("hb_kmp_\\w+(?=\\()")
            .findAll(sharedNativeDir.resolve("hb_kmp_api.h").readText())
            .map { it.value }
            .distinct()
            .joinToString(",") { "_$it" }
        commandLine(
            wasmEmcc.absolutePath,
            sharedNativeDir.resolve("hb_kmp_api.c").absolutePath,
            sharedNativeDir.resolve("hb_kmp_extra.c").absolutePath,
            File(wasmOutput, "libharfbuzz-subset.a").absolutePath,
            File(wasmOutput, "libharfbuzz.a").absolutePath,
            "-I${harfbuzzDir.absolutePath}/src",
            "-I${sharedNativeDir.absolutePath}",
            "-o", File(wasmOutput, "harfbuzz_wasm.js").absolutePath,
            "-O3",
            "-sMODULARIZE=1", "-sEXPORT_NAME=HarfBuzzModule", "-sEXPORT_ES6=1",
            "-sEXPORTED_FUNCTIONS=$exports,_malloc,_free",
            "-sEXPORTED_RUNTIME_METHODS=ccall,cwrap,UTF8ToString,stringToUTF8,lengthBytesUTF8," +
                "HEAPU8,HEAPU16,HEAP32,HEAPU32,HEAPF32,HEAP8",
            "-sALLOW_MEMORY_GROWTH=1", "-sINITIAL_MEMORY=33554432",
            "-sENVIRONMENT=web,worker,node", "-sFILESYSTEM=1", "--no-entry",
        )
    }
    inputs.file(sharedNativeDir.resolve("hb_kmp_api.c"))
    inputs.file(sharedNativeDir.resolve("hb_kmp_extra.c"))
    inputs.file(sharedNativeDir.resolve("hb_kmp_api.h"))
    inputs.file(File(wasmOutput, "libharfbuzz.a"))
    inputs.file(File(wasmOutput, "libharfbuzz-subset.a"))
    inputs.property("harfbuzzRevision", harfbuzzRevision)
    outputs.file(File(wasmOutput, "harfbuzz_wasm.js"))
    outputs.file(File(wasmOutput, "harfbuzz_wasm.wasm"))
}

// ==================== wasmJs: npm package ====================
val npmPackageVersion: String by lazy { rootProject.version.toString() }
val wasmNpmDir = layout.buildDirectory.dir("npm").get().asFile
val wasmGlue = wasmDir.resolve("harfbuzz_glue.js")

tasks.register("assembleWasmNpm") {
    group = "build"
    description = "Stages the @enaium/harfbuzz-kmp npm package in build/npm."
    dependsOn("linkWasmHarfBuzz")
    inputs.file(wasmGlue)
    inputs.property("npmPackageVersion", npmPackageVersion)
    inputs.file(File(wasmOutput, "harfbuzz_wasm.js"))
    inputs.file(File(wasmOutput, "harfbuzz_wasm.wasm"))
    outputs.dir(wasmNpmDir)
    doLast {
        wasmNpmDir.deleteRecursively()
        wasmNpmDir.mkdirs()
        wasmGlue.copyTo(wasmNpmDir.resolve("harfbuzz_glue.js"), overwrite = true)
        File(wasmOutput, "harfbuzz_wasm.js").copyTo(wasmNpmDir.resolve("harfbuzz_wasm.js"), overwrite = true)
        File(wasmOutput, "harfbuzz_wasm.wasm").copyTo(wasmNpmDir.resolve("harfbuzz_wasm.wasm"), overwrite = true)
        wasmNpmDir.resolve("package.json").writeText(
            """
            {
              "name": "@enaium/harfbuzz-kmp",
              "version": "$npmPackageVersion",
              "description": "Emscripten-compiled HarfBuzz module and JS glue for the harfbuzz-kmp wasmJs target",
              "license": "MIT",
              "type": "module",
              "exports": {
                ".": "./harfbuzz_glue.js",
                "./harfbuzz_wasm.js": "./harfbuzz_wasm.js",
                "./package.json": "./package.json"
              },
              "files": ["harfbuzz_glue.js", "harfbuzz_wasm.js", "harfbuzz_wasm.wasm"],
              "homepage": "https://github.com/Enaium/harfbuzz-kmp",
              "repository": {
                "type": "git",
                "url": "git+https://github.com/Enaium/harfbuzz-kmp.git"
              }
            }
            """.trimIndent() + "\n",
        )
    }
}

tasks.register<Exec>("publishWasmNpm") {
    group = "publishing"
    description = "Publishes @enaium/harfbuzz-kmp to npm (token: npm.publish.key)."
    dependsOn("assembleWasmNpm")
    workingDir = wasmNpmDir
    val npmKey = providers.gradleProperty("npm.publish.key")
    doFirst {
        val key = npmKey.orNull?.takeIf { it.isNotBlank() }
            ?: throw GradleException(
                "npm.publish.key is not set: add it to ~/.gradle/gradle.properties " +
                    "or pass -Pnpm.publish.key=<token>",
            )
        environment("NODE_AUTH_TOKEN", key)
        wasmNpmDir.resolve(".npmrc").writeText("//registry.npmjs.org/:_authToken=\${NODE_AUTH_TOKEN}\n")
    }
    commandLine("npm", "publish", "--access", "public", "--tag", "latest")
}
