/*
 * Copyright (c) 2026 Enaium
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package cn.enaium.harfbuzz

import java.io.File
import java.security.MessageDigest

/**
 * Resolves and loads the JNI shared library bundled in the matching
 * `harfbuzz-kmp-jni-jvm-{os}-{arch}` artifact.
 *
 * Falls back to `System.loadLibrary("harfbuzz_jni")` if no bundled binary
 * matches the host (e.g. a developer build with `-Djava.library.path`).
 */
internal object NativeLoader {
    private const val LIB_NAME = "harfbuzz_jni"
    private const val RESOURCE_BASE = "/cn/enaium/harfbuzz/native"
    private const val TEMP_PREFIX = "harfbuzz-kmp-"
    private const val TEMP_MAX_AGE_MS = 7L * 24 * 60 * 60 * 1000

    fun load() {
        // Android packages libharfbuzz_jni.so in the AAR's jniLibs, which the
        // platform linker exposes through System.loadLibrary. There is no
        // classpath resource to extract there.
        if (isAndroid()) {
            try {
                System.loadLibrary(LIB_NAME)
                return
            } catch (e: UnsatisfiedLinkError) {
                throw UnsatisfiedLinkError(
                    "Unable to load $LIB_NAME on Android: ${e.message}. " +
                        "Make sure harfbuzz-kmp-android-jvm is on the runtime classpath.",
                )
            }
        }

        val resourceError = try {
            loadFromResources()
            null
        } catch (e: UnsatisfiedLinkError) {
            e
        }
        if (resourceError == null) return

        try {
            System.loadLibrary(LIB_NAME)
        } catch (e: UnsatisfiedLinkError) {
            throw UnsatisfiedLinkError(
                "Unable to load $LIB_NAME: ${resourceError.message} " +
                    "and System.loadLibrary(\"$LIB_NAME\") failed: ${e.message}",
            )
        }
    }

    private fun loadFromResources() {
        val classifier = detectClassifier()
        val prefix = if (classifier.startsWith("windows")) "" else "lib"
        val libFile = "$prefix$LIB_NAME.${libExtension()}"
        val resourcePath = "$RESOURCE_BASE/$classifier/$libFile"
        val stream = NativeLoader::class.java.getResourceAsStream(resourcePath)
            ?: throw UnsatisfiedLinkError(
                "Resource $resourcePath not found. " +
                    "os=${System.getProperty("os.name")}, arch=${System.getProperty("os.arch")}, " +
                    "classifier=$classifier.",
            )
        val bytes = stream.use { it.readBytes() }
        val target = extractToTemp(bytes, libFile)
        try {
            System.load(target.absolutePath)
        } catch (e: UnsatisfiedLinkError) {
            throw UnsatisfiedLinkError(
                "Failed to load $libFile from $resourcePath (os=${System.getProperty("os.name")}, " +
                    "arch=${System.getProperty("os.arch")}): ${e.message}",
            )
        }
    }

    private fun extractToTemp(bytes: ByteArray, libFile: String): File {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        val hex = digest.joinToString("") { "%02x".format(it) }.take(16)
        val tempDir = File(System.getProperty("java.io.tmpdir"), "$TEMP_PREFIX$hex")
        tempDir.mkdirs()
        val target = File(tempDir, libFile)
        if (!target.isFile || target.length().toInt() != bytes.size) {
            val tmp = File.createTempFile(libFile, ".part", tempDir)
            tmp.writeBytes(bytes)
            // Avoid java.nio.file (API 26+) so the Android target still loads
            // on minSdk 24.
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
        }
        cleanupOldTempDirs(tempDir)
        return target
    }

    /** Removes extraction directories from older versions of the binding. */
    private fun cleanupOldTempDirs(keep: File) {
        val root = keep.parentFile ?: return
        val cutoff = System.currentTimeMillis() - TEMP_MAX_AGE_MS
        root.listFiles()?.forEach { candidate ->
            if (candidate != keep &&
                candidate.isDirectory &&
                candidate.name.startsWith(TEMP_PREFIX) &&
                candidate.lastModified() < cutoff
            ) {
                runCatching { candidate.deleteRecursively() }
            }
        }
    }

    private fun isAndroid(): Boolean {
        val vm = System.getProperty("java.vm.name").orEmpty()
        val vendor = System.getProperty("java.vendor").orEmpty()
        return vm.contains("Dalvik", ignoreCase = true) ||
            vm.contains("ART", ignoreCase = true) ||
            vendor.contains("Android", ignoreCase = true)
    }

    private fun detectClassifier(): String {
        val osName = System.getProperty("os.name").orEmpty().lowercase()
        val osArch = System.getProperty("os.arch").orEmpty().lowercase()
        val os = when {
            osName.contains("linux") -> "linux"
            osName.contains("mac") || osName.contains("darwin") || osName.contains("osx") -> "darwin"
            osName.contains("win") -> "windows"
            else -> error("Unsupported OS for harfbuzz-kmp JVM artifact: $osName")
        }
        val arch = when (osArch) {
            "amd64", "x86_64", "x64" -> "x86_64"
            "aarch64", "arm64" -> "aarch64"
            else -> error("Unsupported CPU architecture for harfbuzz-kmp JVM artifact: $osArch")
        }
        return "$os-$arch"
    }

    private fun libExtension(): String {
        val osName = System.getProperty("os.name").orEmpty().lowercase()
        return when {
            osName.contains("win") -> "dll"
            osName.contains("mac") || osName.contains("darwin") || osName.contains("osx") -> "dylib"
            else -> "so"
        }
    }
}
