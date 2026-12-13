# harfbuzz-kmp — contributor notes

`README.md` is the user-facing document (Maven/npm imports and API usage).
Build, architecture, test and release details live here.

## Repository layout

| Path | Purpose |
|---|---|
| `harfbuzz/` | Upstream HarfBuzz submodule, pinned to `15.2.0` (`ed51d202cfd0c29372d3ee056eb0dc715688a410`) |
| `harfbuzz-kmp/` | Published KMP library: common API, JVM/Native/JS/Wasm backends, C adapter, Emscripten glue |
| `harfbuzz-kmp/native/` | Shared handle-based C adapter (`hb_kmp_api.c/.h`) used by JNI and Emscripten |
| `jni/` | JNI bridge, CMake build, and per-OS/arch JVM artifact modules |
| `examples/shape/` | JVM, Native and Kotlin/JS example plus the cross-platform self-check |
| `examples/browser/` | wasmJs browser/Node example and wasm heap-growth regression test |
| `.github/workflows/` | Test matrix and Maven Central publication |

Version scheme: `1.0.0-fixed.15.2.0` = wrapper version + pinned HarfBuzz release.
Maven and npm share the same version.

## Architecture

- Common Kotlin API (`cn.enaium.harfbuzz`) owns deterministic handle lifecycle
  (`HbObject` + `AtomicLong`) and marshals public types.
- `HbBackend` is the only runtime-specific layer:
  - JVM: JNI, `NativeLoader` extracts `libharfbuzz_jni` from
    `harfbuzz-kmp-jni-jvm-{os}-{arch}` resources.
  - Kotlin/Native: cinterop over `hb_kmp_api.h`; each target embeds
    `build/native/<target>/libharfbuzz.a` into the published klib.
  - Kotlin/JS and Kotlin/Wasm: Emscripten module exported as
    `harfbuzz_wasm.js` + `harfbuzz_glue.js` (npm package).
- `harfbuzz-kmp/native/hb_kmp_api.h` is the single C surface shared by JNI and
  Emscripten, so those two runtimes stay behaviorally aligned.
- HarfBuzz is built statically with optional integrations disabled
  (subset, raster, vector, GPU, FreeType, Cairo, GLib, ICU, Graphite, and
  platform text shapers: CoreText/Uniscribe/DirectWrite). OpenType shaping is
  always enabled.

## Prerequisites

- JDK 21 for Gradle builds and JVM tests.
- CMake 3.21+.
- Emscripten SDK for the web module (`EMSDK`, `-Pwasm.emsdk=...`, or `~/emsdk`).
- Android NDK 27 for `androidNative*` static libraries.
- Cross toolchains when applicable:
  `aarch64-linux-gnu-*`, `arm-linux-gnueabihf-*`, `x86_64-w64-mingw32-*`.

```bash
git submodule update --init --recursive
```

## Build and test

```bash
./gradlew :harfbuzz-kmp:build
./gradlew :harfbuzz-kmp:jvmTest
./gradlew :harfbuzz-kmp:macosArm64Test
JAVA_TOOL_OPTIONS='-Xcheck:jni' ./gradlew :harfbuzz-kmp:jvmTest
```

- `build` skips tvOS/watchOS simulator tests when the matching Xcode runtime
  is absent.
- Native test link tasks for targets whose toolchain cannot build the static
  archive on the current host are disabled, so bindings-only klibs do not
  break `build`.
- Native targets whose toolchain is unavailable still compile bindings-only
  klibs; publish them only from a runner that built the archive.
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
- Android JVM (`android`/AAR) is not published; only `androidNative*`.
- `linuxArm32Hfp`, `watchosX64`, `tvosX64` are deprecated upstream but remain
  until Kotlin removes them.
- JVM artifacts exist for linux/darwin x86_64+aarch64 and windows x86_64. No
  windows-aarch64 or linux-arm32 JNI artifact.

## Publishing

Maven Central publications are split across runners; do not run
`publishAllPublicationsToMavenCentralRepository` from one job.

| Runner | Publications |
|---|---|
| macOS | metadata, jvm, all Apple klibs, `jni-jvm-darwin-*` |
| Linux | linuxX64/linuxArm64/linuxArm32Hfp/mingwX64 klibs, js klib, `jni-jvm-linux-*` |
| Android | four `androidNative*` klibs |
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
- `.gitmodules` uses the requested SSH URL. Hosted runners have no user SSH
  key, so workflows check out with `submodules: false` and then run:
  `git -c 'url.https://github.com/.insteadOf=git@github.com:' submodule update --init --recursive`.

## Gotchas

- Public interfaces are backed by native handles; use the factory objects
  (`HbBlob.fromBytes`, `HbFace.create`, ...) rather than implementing them.
- `HarfBuzz.shape`/`shapeFull` cast to the internal handle wrapper.
- File-loading failures destroy the created blob/face before throwing.
- Use the `*Unsigned` set/map APIs for values above `Int.MAX_VALUE`.
- Shapes/serialization are bulk-marshaled; avoid per-glyph JNI/JS crossings.
- Test fonts are embedded from the HarfBuzz suite (Roboto: Apache-2.0;
  AdobeVFPrototype: Adobe test font). Keep attribution when changing fixtures.
- The README must stay consumer-only; build/release details belong in this file.
