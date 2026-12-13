# harfbuzz-kmp

[![License](https://img.shields.io/github/license/Enaium/harfbuzz-kmp)](LICENSE)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Platforms](https://img.shields.io/badge/platform-JVM%20%7C%20Native%20%7C%20JS%20%7C%20Wasm-6A4C93)]()

Kotlin Multiplatform bindings (Gradle 9.9.4, Kotlin 2.4.21) for [HarfBuzz](https://github.com/harfbuzz/harfbuzz),
the OpenType shaping engine. One common API (`cn.enaium.harfbuzz`) for the JVM,
Kotlin/Native, Kotlin/JS and Kotlin/Wasm, wrapping upstream HarfBuzz 15.2.0
unmodified.

- **Self-contained** — the pinned `harfbuzz` submodule is compiled for every
  native target and for the JVM; consumers need no system HarfBuzz.
- **Native** — the static HarfBuzz archive is embedded in the published klib.
- **JVM** — per-OS/arch `harfbuzz-kmp-jni-jvm-*` artifacts carry
  `libharfbuzz_jni`; `NativeLoader` extracts and loads it automatically.
- **Web** — an Emscripten module plus JS glue is published as
  `@enaium/harfbuzz-kmp`; the same module drives both Kotlin/JS and Kotlin/Wasm.
- **Version scheme** — `<wrapper>-fixed.<HarfBuzz release>`, e.g.
  `1.0.0-fixed.15.2.0`.

## Supported platforms

| Platform | Targets |
|---|---|
| JVM | `jvm` (Linux, macOS, Windows; x86_64 and aarch64 artifacts) |
| macOS | `macosArm64`, `macosX64` |
| Linux | `linuxX64`, `linuxArm64`, `linuxArm32Hfp` |
| Windows | `mingwX64` |
| iOS | `iosArm64`, `iosX64`, `iosSimulatorArm64` |
| tvOS | `tvosArm64`, `tvosX64`, `tvosSimulatorArm64` |
| watchOS | `watchosArm64`, `watchosDeviceArm64`, `watchosX64`, `watchosSimulatorArm64` |
| Android (native) | `androidNativeArm64`, `androidNativeArm32`, `androidNativeX64`, `androidNativeX86` |
| JavaScript | `js` (browser, Node.js) |
| WebAssembly | `wasmJs` (browser, Node.js) |

Kotlin 2.4 does not provide a `wasmWasi` target; WASI is therefore not
published. Android JVM (`android`/AAR) is not published by this wrapper; use
the `androidNative*` targets or the JVM artifact on Android via your own
packaging.

Kotlin/Native `linuxArm32Hfp`, `watchosX64` and `tvosX64` are deprecated
upstream but remain in the build matrix until Kotlin removes them.
`watchosArm32` (armv7k) is not built: Xcode 27 dropped armv7k linking.

## Install

```kotlin
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation("cn.enaium.harfbuzz:harfbuzz-kmp:1.0.0-fixed.15.2.0")
        }
    }
}
```

The JVM variant resolves its `harfbuzz-kmp-jni-jvm-{os}-{arch}` runtime
dependency transitively. Native klibs carry the HarfBuzz static library and
its linker flags, so the final binary needs no extra link options.

For Kotlin/JS and Kotlin/Wasm, also depend on the npm package that ships the
Emscripten module and glue:

```json
{
  "dependencies": {
    "@enaium/harfbuzz-kmp": "1.0.0-fixed.15.2.0"
  }
}
```

Initialize the module once before the Kotlin code runs:

```js
import { initHarfBuzz } from '@enaium/harfbuzz-kmp';
await initHarfBuzz();
```

Keep your Kotlin version in sync with the published klibs (built with Kotlin
2.4.21); a different Kotlin/Native version fails at the first HarfBuzz call
with `IrLinkageError`.

## Quick start

```kotlin
import cn.enaium.harfbuzz.*

val fontBytes: ByteArray = loadYourFont()

HbBlob.fromBytes(fontBytes).use { blob ->
    HbFace.create(blob, index = 0).use { face ->
        HbFont.create(face).use { font ->
            font.setScale(face.upem, face.upem)

            HbBuffer.create().use { buffer ->
                buffer.addText("Hello, 世界!")
                buffer.guessSegmentProperties()
                // buffer.language = "en"
                // buffer.direction = HbDirection.LTR
                // buffer.setScript("Latn")

                HarfBuzz.shape(font, buffer, listOf(HbFeature.of("kern")))

                buffer.glyphInfos().zip(buffer.glyphPositions()).forEach { (glyph, position) ->
                    println(
                        "glyph=${glyph.codepoint} cluster=${glyph.cluster} " +
                            "xAdvance=${position.xAdvance} yAdvance=${position.yAdvance}",
                    )
                }

                println(buffer.serialize(font))
            }
        }
    }
}
```

Every native object implements `AutoCloseable`; `use {}` (or explicit
`close()`) releases it deterministically. There is no finalizer/Cleaner
dependency, double `close()` is a no-op, and using a closed object throws
`IllegalStateException`.

## API surface

- `HarfBuzz` — version, shaper list, `shape`, `shapeFull`, script/language/tag helpers.
- `HbBlob` — bytes/file, sub-blobs, references, bulk read into `ByteArray`.
- `HbFace` — index, upem, glyph count, table tags/bytes, reference blob.
- `HbFont` — scale/ppem, variations, glyph lookup by codepoint or name,
  advances, extents, contour points, synthetic bold/slant, sub-fonts/parents.
- `HbBuffer` — UTF-8/16/32/codepoint/glyph input, direction/script/language,
  cluster level, flags, content type, replacement codepoint, glyph infos and
  positions, text serialization.
- `HbShapePlan` — reusable and cached plans, named shaper selection.
- `HbSet` / `HbMap` — HarfBuzz codepoint sets and maps.
- `HbUnicode` — script, general category, combining class, mirroring,
  compose/decompose using HarfBuzz's built-in Unicode database.
- `HbFeature`, `HbVariation`, `HbGlyphInfo`, `HbGlyphPosition`,
  `HbFontExtents`, `HbGlyphExtents`, `HbDirection`, `HbClusterLevel`.

The C API adapter used by the JVM and web backends is
`harfbuzz-kmp/native/hb_kmp_api.h`; the same handle-based surface is shared by
JNI and Emscripten, so behavior stays aligned.

Not yet bound: HarfBuzz's optional draw/paint callbacks, subsetting,
`hb_ot_layout`/`hb_ot_name`/`hb_ot_metrics`/`hb_ot_color`/`hb_ot_math`
convenience APIs, AAT, and custom `hb_font_funcs_t`/`hb_unicode_funcs_t`
callback tables. The core shaping pipeline (blob, face, font, buffer,
features, variations, shape plans, sets/maps, Unicode) is complete across all
published targets.

## Build from source

```bash
git submodule update --init --recursive
./gradlew :harfbuzz-kmp:jvmTest
./gradlew :harfbuzz-kmp:macosArm64Test
```

Native targets compile HarfBuzz with CMake and embed
`build/native/<target>/libharfbuzz.a` into the klib. A target whose toolchain
is unavailable on the current host still produces bindings-only klibs, but is
published only from a runner that built the archive.

Web:

```bash
# emsdk must be installed; pass -Pwasm.emsdk=/path/to/emsdk if it is not
# ~/emsdk or EMSDK.
./gradlew :harfbuzz-kmp:assembleWasmNpm -Pwasm.emsdk="$HOME/emsdk"
./gradlew :examples:browser:copyWebAssets -Pwasm.emsdk="$HOME/emsdk"
node examples/browser/build/browserApp/browser-node-test.mjs
```

Kotlin/JS uses the same glue:

```bash
./gradlew :harfbuzz-kmp:assembleWasmNpm :examples:shape:compileDevelopmentExecutableKotlinJs
node examples/shape/js-node-check.mjs
```

## Publishing

Maven Central coordinates are `cn.enaium.harfbuzz:harfbuzz-kmp` plus one
`harfbuzz-kmp-jni-jvm-{os}-{arch}` artifact per JVM platform. The npm package
is `@enaium/harfbuzz-kmp`; its version matches the Maven version.

Required repository secrets:

| Secret | Purpose |
|---|---|
| `MAVEN_CENTRAL_USERNAME` / `MAVEN_CENTRAL_PASSWORD` | Sonatype Central Portal token |
| `SIGNING_KEY` | base64-encoded PGP secret key ring |
| `SIGNING_KEY_ID` | 8-hex-digit key id |
| `SIGNING_PASSWORD` | signing key passphrase |

Use **Actions → Publish → Run workflow**. Each Maven Central publication is
produced by the runner that can build it; see
`.github/workflows/publish.yml`.

The npm package is published from a developer machine, not from GitHub
Actions:

```bash
./gradlew :harfbuzz-kmp:assembleWasmNpm -Pwasm.emsdk="$HOME/emsdk"
./gradlew :harfbuzz-kmp:publishWasmNpm -Pwasm.emsdk="$HOME/emsdk"
```

`publishWasmNpm` reads `npm.publish.key` from `~/.gradle/gradle.properties` or
from `-Pnpm.publish.key=<token>`; no npm token is stored in the repository.

## License

The wrapper is MIT-licensed. HarfBuzz is licensed under the MIT license; the
pinned submodule retains its own `COPYING`. Embedded test fonts come from the
HarfBuzz test suite (Roboto: Apache-2.0; AdobeVFPrototype: Adobe test font).
