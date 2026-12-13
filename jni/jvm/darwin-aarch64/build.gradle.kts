/*
 * Per-OS/arch JNI artifact: darwin-aarch64.
 * Ships libharfbuzz_jni.dylib as a classpath resource at
 * /cn/enaium/harfbuzz/native/darwin-aarch64/, which NativeLoader
 * (in :harfbuzz-kmp's jvmMain) extracts and System.load()s at runtime.
 */
import org.gradle.internal.os.OperatingSystem

plugins {
    `java-library`
    alias(libs.plugins.maven.publish)
}

group = rootProject.group
version = rootProject.version

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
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

val jniOs = "darwin"
val jniArch = "aarch64"
val classifier = "$jniOs-$jniArch"
val libFile = "libharfbuzz_jni.dylib"
val resourceDir = "cn/enaium/harfbuzz/native/$classifier"

val host = OperatingSystem.current()
val hostArch = System.getProperty("os.arch").lowercase()
val hostIsMac = host.isMacOsX
val hostIsLinux = host.isLinux
val hostIsWindows = host.isWindows
val hostIsX64 = hostArch == "amd64" || hostArch == "x86_64"
val hostIsArm64 = hostArch == "aarch64" || hostArch == "arm64"

fun hasTool(name: String): Boolean =
    System.getenv("PATH")?.split(File.pathSeparator).orEmpty().any { dir ->
        val file = File(dir, name)
        file.isFile && file.canExecute()
    }

val canBuildHere: Boolean = when (classifier) {
    "darwin-x86_64", "darwin-aarch64" -> hostIsMac
    "linux-x86_64" -> hostIsLinux && hostIsX64
    "linux-aarch64" -> hostIsLinux && (hostIsArm64 || (hostIsX64 && hasTool("aarch64-linux-gnu-gcc")))
    "windows-x86_64" -> hostIsWindows && hostIsX64
    else -> false
}

val nativeOutputDir = layout.buildDirectory.dir("jni-native/$classifier")
val cmakeBuildDir = layout.buildDirectory.dir("cmake-jni/$classifier")

val configureJniLibrary by tasks.registering(Exec::class) {
    group = "build"
    description = "cmake-configures libharfbuzz_jni for $classifier."
    onlyIf { canBuildHere }
    val outDir = nativeOutputDir.get().asFile
    val buildDir = cmakeBuildDir.get().asFile
    doFirst {
        outDir.mkdirs()
        buildDir.mkdirs()
    }
    workingDir = buildDir
    val javaHome = System.getProperty("java.home") ?: System.getenv("JAVA_HOME") ?: ""
    val jniInclude = if (javaHome.isNotEmpty()) "$javaHome/include" else ""
    val args = mutableListOf(
        cmakeExecutable,
        rootProject.file("jni").absolutePath,
        "-DCMAKE_BUILD_TYPE=Release",
        "-DJNI_INCLUDE_DIR=$jniInclude",
        "-DJNI_INCLUDE_DIR_PLATFORM=$jniInclude/darwin",
        "-DCMAKE_LIBRARY_OUTPUT_DIRECTORY=${outDir.absolutePath}",
        "-DCMAKE_RUNTIME_OUTPUT_DIRECTORY=${outDir.absolutePath}",
    )
    when (classifier) {
        "darwin-aarch64" -> args += listOf(
            "-DCMAKE_OSX_ARCHITECTURES=arm64",
            "-DCMAKE_SYSTEM_PROCESSOR=arm64",
            "-DCMAKE_OSX_DEPLOYMENT_TARGET=12.0",
        )
        "darwin-x86_64" -> args += listOf(
            "-DCMAKE_OSX_ARCHITECTURES=x86_64",
            "-DCMAKE_SYSTEM_PROCESSOR=x86_64",
            "-DCMAKE_OSX_DEPLOYMENT_TARGET=12.0",
        )
        "linux-aarch64" -> if (!hostIsArm64) args += listOf(
            "-DCMAKE_SYSTEM_NAME=Linux",
            "-DCMAKE_SYSTEM_PROCESSOR=aarch64",
            "-DCMAKE_C_COMPILER=aarch64-linux-gnu-gcc",
            "-DCMAKE_CXX_COMPILER=aarch64-linux-gnu-g++",
        )
        "windows-x86_64" -> {
            val makeGenerator = if (System.getenv("MSYSTEM") != null) "MSYS Makefiles" else "MinGW Makefiles"
            args += listOf(
                "-G", makeGenerator,
                "-DCMAKE_SHARED_LINKER_FLAGS=-static-libgcc -static-libstdc++",
            )
        }
    }
    commandLine(args)
}

val buildJniLibrary by tasks.registering(Exec::class) {
    group = "build"
    description = "Builds $libFile for $classifier."
    onlyIf { canBuildHere }
    dependsOn(configureJniLibrary)
    workingDir = cmakeBuildDir.get().asFile
    commandLine(cmakeExecutable, "--build", ".", "--config", "Release")
    inputs.files(
        rootProject.file("jni/CMakeLists.txt"),
        rootProject.file("jni/jni_harfbuzz.cpp"),
        rootProject.file("harfbuzz-kmp/native/hb_kmp_api.h"),
        rootProject.file("harfbuzz-kmp/native/hb_kmp_api.c"),
        rootProject.file("harfbuzz-kmp/native/hb_kmp_api_all.c"),
        rootProject.file("harfbuzz-kmp/native/hb_kmp_extra.c"),
    )
    inputs.dir(rootProject.file("harfbuzz"))
    outputs.file(nativeOutputDir.map { it.file(libFile) })
}

tasks.named<Copy>("processResources") {
    dependsOn(buildJniLibrary)
    from(buildJniLibrary.map { it.outputs.files }) {
        include(libFile)
        into(resourceDir)
    }
}

mavenPublishing {
    publishToMavenCentral(automaticRelease = true)
    signAllPublications()
    coordinates(
        groupId = rootProject.group.toString(),
        artifactId = "harfbuzz-kmp-jni-jvm-$classifier",
        version = rootProject.version.toString(),
    )
    pom {
        name.set("harfbuzz-kmp-jni-jvm-$classifier")
        description.set(
            "Prebuilt JNI shared library for harfbuzz-kmp on $jniOs/$jniArch. " +
                "Loaded automatically by NativeLoader; not intended to be depended on directly.",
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
