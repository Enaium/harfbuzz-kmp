# harfbuzz-kmp — contributor notes

`README.md` is the user-facing document (Maven/npm imports and API usage).
Build, architecture, test and release details live here.

## Repository layout

| Path | Purpose |
|---|---|
| `harfbuzz/` | Upstream HarfBuzz submodule, pinned to `15.2.0` (`ed51d202cfd0c29372d3ee056eb0dc715688a410`) |
| `harfbuzz-kmp/` | Published KMP library: common API, JVM/Native/JS/Wasm backends, C adapter, Emscripten glue |
| `harfbuzz-kmp/native/` | Handle API (`hb_kmp_api.c/.h`), extension dispatcher (`hb_kmp_extra.c`), Kotlin/Native amalgamation |
| `jni/` | JNI bridge, CMake build, per-OS/arch JVM artifact modules, and the Android AAR module |
| `examples/shape/` | JVM, Native and Kotlin/JS example plus the cross-platform self-check |
| `examples/browser/` | wasmJs browser/Node example and wasm heap-growth regression test |
| `jni/android-jvm/` | `harfbuzz-kmp-android-jvm` AAR: builds `libharfbuzz_jni.so` for four Android ABIs |
| `.github/workflows/` | Test matrix and Maven Central publication |

Version scheme: `1.0.0-fixed.15.2.0` = wrapper version + pinned HarfBuzz release.
Maven and npm share the same version.

## Architecture

- Common Kotlin API (`cn.enaium.harfbuzz`) owns deterministic handle lifecycle
  (`HbObject` + `AtomicLong`) and marshals public types.
- `HbBackend` is the only runtime-specific layer:
  - JVM: JNI, `NativeLoader` extracts `libharfbuzz_jni` from
    `harfbuzz-kmp-jni-jvm-{os}-{arch}` resources.
  - Android: reuses `src/jvmMain`; the `harfbuzz-kmp-android-jvm` AAR packages
    per-ABI jniLibs, and `NativeLoader` calls `System.loadLibrary` on ART.
  - Kotlin/Native: cinterop over `hb_kmp_api.h`; each target embeds
    `build/native/<target>/libharfbuzz.a` into the published klib.
  - Kotlin/JS and Kotlin/Wasm: Emscripten module exported as
    `harfbuzz_wasm.js` + `harfbuzz_glue.js` (npm package).
- `harfbuzz-kmp/native/hb_kmp_api.h` is the single C surface shared by JNI and
  Emscripten, so those two runtimes stay behaviorally aligned.
- Kotlin/Native cinterop links archives in dependency order:
  `libharfbuzz-kmp.a`, `libharfbuzz-subset.a`, `libharfbuzz.a`.
- API groups added after the original surface use a generic dispatcher:
  `hb_kmp_call`, `hb_kmp_call_buffer` and `hb_kmp_call_string`. Each runtime
  implements only those three methods; new APIs are C switch cases plus
  Kotlin extensions in `HarfBuzzExtra.kt`. Buffer payloads are little-endian.
- HarfBuzz core and `harfbuzz-subset` are built statically. Image backends
  (raster, vector, GPU), FreeType, Cairo, GLib, ICU, Graphite, and platform
  text shapers (CoreText/Uniscribe/DirectWrite) are disabled.

## Prerequisites

- JDK 21 for Gradle builds and JVM tests.
- CMake 3.21+.
- Emscripten SDK for the web module (`EMSDK`, `-Pwasm.emsdk=...`, or `~/emsdk`).
- Android SDK 36 and NDK 27 for the Android JVM AAR and `androidNative*`
  static libraries. The AAR metadata requires consumers to use compileSdk 36.
- Cross toolchains when applicable:
  `aarch64-linux-gnu-*`, `x86_64-w64-mingw32-*`.

```bash
git submodule update --init --recursive
```

## Build and test

```bash
./gradlew :harfbuzz-kmp:build
./gradlew :harfbuzz-kmp:jvmTest
./gradlew :harfbuzz-kmp:macosArm64Test
JAVA_TOOL_OPTIONS='-Xcheck:jni' ./gradlew :harfbuzz-kmp:jvmTest

./gradlew :harfbuzz-kmp:compileAndroidMain
./gradlew :android-jvm:assembleRelease
./gradlew :harfbuzz-kmp:bundleAndroidMainAar
```

- `build` skips tvOS/watchOS simulator tests when the matching Xcode runtime
  is absent.
- Native test link tasks for targets whose toolchain cannot build the static
  archive on the current host are disabled, so bindings-only klibs do not
  break `build`.
- Native targets whose toolchain is unavailable still compile bindings-only
  klibs; publish them only from a runner that built the archive.
- Kotlin/Native cinterop links three archives from
  `build/native/<target>/`: `libharfbuzz.a`, `libharfbuzz-subset.a`,
  `libharfbuzz-kmp.a`. Keep all three in the cinterop options.
- JNI and wasm link core + subset. Enabling subset adds noticeable C++ compile
  time to clean builds.
- Cross-compiled examples are used as link checks:
  `:examples:shape:linkDebugExecutableMingwX64`,
  `:examples:shape:linkDebugSharedAndroidNativeArm64` (and the other ABIs).

Web and examples:

```bash
./gradlew :harfbuzz-kmp:assembleWasmNpm -Pwasm.emsdk="$HOME/emsdk"
./gradlew :examples:browser:copyWebAssets -Pwasm.emsdk="$HOME/emsdk"
node examples/browser/build/browserApp/browser-node-test.mjs
cp examples/browser/memory-growth-test.mjs examples/browser/build/browserApp/
(cd examples/browser/build/browserApp && node memory-growth-test.mjs)

./gradlew :harfbuzz-kmp:assembleWasmNpm :examples:shape:compileDevelopmentExecutableKotlinJs
node examples/shape/js-node-check.mjs
```

`memory-growth-test.mjs` is a required regression: Emscripten runs with
`ALLOW_MEMORY_GROWTH=1`, so the glue must read `Module.HEAP*` dynamically and
mask pointers with `>>> 0`. Do not cache heap views at module init.

## Platform constraints

- `watchosArm32` (armv7k) is not built: Xcode 27 dropped armv7k linking.
- Kotlin 2.4 has no `wasmWasi` target, so no WASI publication.
- Android JVM (`android`/AAR) and `androidNative*` are both published; the
  former reuses the JVM JNI bridge, the latter embeds static HarfBuzz.
- `watchosX64`, `tvosX64` are deprecated upstream but remain until Kotlin
  removes them.
- JVM artifacts exist for linux/darwin x86_64+aarch64 and windows x86_64. No
  windows-aarch64 JNI artifact.

## Publishing

Maven Central publications are split across runners; do not run
`publishAllPublicationsToMavenCentralRepository` from one job.

| Runner | Publications |
|---|---|
| macOS | metadata, jvm, all Apple klibs, `jni-jvm-darwin-*` |
| Linux | linuxX64/linuxArm64/mingwX64 klibs, js klib, `jni-jvm-linux-*` |
| Android | `android` AAR + `harfbuzz-kmp-android-jvm` AAR + four `androidNative*` klibs |
| Windows | `jni-jvm-windows-x86_64` |
| Web | wasmJs klib |

Required repository secrets:

| Secret | Purpose |
|---|---|
| `MAVEN_CENTRAL_USERNAME` / `MAVEN_CENTRAL_PASSWORD` | Sonatype Central Portal token |
| `SIGNING_KEY` | base64-encoded PGP secret key ring |
| `SIGNING_KEY_ID` | 8-hex-digit key id |
| `SIGNING_PASSWORD` | signing key passphrase |

GitHub Actions publishes only Maven Central. The npm package is published
from a developer machine:

```bash
./gradlew :harfbuzz-kmp:assembleWasmNpm -Pwasm.emsdk="$HOME/emsdk"
./gradlew :harfbuzz-kmp:publishWasmNpm -Pwasm.emsdk="$HOME/emsdk"
```

`publishWasmNpm` reads `npm.publish.key` from `~/.gradle/gradle.properties` or
`-Pnpm.publish.key=<token>`. No npm token is stored in the repository.

## CI

- `.github/workflows/test.yml`: macOS (JVM/macosArm64 tests, darwin JNI,
  examples, Apple cross-compiles), Linux (JVM/linuxX64 tests, linux/mingw
  klibs, JNI, example link checks), Windows (JVM tests, windows JNI), Android
  (androidNative klibs + shared-lib link checks), Web (Emscripten, JS/Wasm
  examples, heap-growth test).
- `.github/workflows/publish.yml`: Maven Central publication matrix above.
  The Android job publishes `harfbuzz-kmp-android-jvm` before
  `harfbuzz-kmp-android` so the POM dependency resolves during validation.
- `.gitmodules` uses the requested SSH URL. Hosted runners have no user SSH
  key, so workflows check out with `submodules: false` and then run:
  `git -c 'url.https://github.com/.insteadOf=git@github.com:' submodule update --init --recursive`.

## Gotchas

- Public interfaces are backed by native handles; use the factory objects
  (`HbBlob.fromBytes`, `HbFace.create`, ...) rather than implementing them.
- `HarfBuzz.shape`/`shapeFull` cast to the internal handle wrapper.
- File-loading failures destroy the created blob/face before throwing.
- Use the `*Unsigned` set/map APIs for values above `Int.MAX_VALUE`.
- `jni/android-jvm/consumer-rules.pro` keeps `cn.enaium.harfbuzz.Jni`; JNI
  symbol lookup breaks if R8 renames it. Do not remove that rule.
- The Android AAR strips `libharfbuzz_jni.so` with the NDK's `llvm-strip`;
  unstripped libraries are ~90 MB per ABI.
- Android JNI is configured with `ANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON`;
  64-bit ABIs must keep 16 KB LOAD alignment for Android 15+ devices.
- Shapes/serialization are bulk-marshaled; avoid per-glyph JNI/JS crossings.
- `HarfBuzzExtra.kt` holds the extended API. Draw and paint use snapshot
  buffers; custom callback registration is intentionally not exposed.
- Test fonts are embedded from the HarfBuzz suite (Roboto: Apache-2.0;
  AdobeVFPrototype: Adobe test font). Keep attribution when changing fixtures.
- `HarfBuzzExtraTest` covers names, variable axes, layout queries, subsetting,
  face builder, collections, outlines and default color/math/AAT paths.
- The README must stay consumer-only; build/release details belong in this file.
