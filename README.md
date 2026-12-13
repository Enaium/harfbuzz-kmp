# harfbuzz-kmp

[![License](https://img.shields.io/github/license/Enaium/harfbuzz-kmp)](LICENSE)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Platforms](https://img.shields.io/badge/platform-JVM%20%7C%20Native%20%7C%20JS%20%7C%20Wasm-6A4C93)]()

Kotlin Multiplatform bindings for [HarfBuzz](https://github.com/harfbuzz/harfbuzz),
the OpenType shaping engine. One common API (`cn.enaium.harfbuzz`) for the JVM,
Kotlin/Native, Kotlin/JS and Kotlin/Wasm, wrapping upstream HarfBuzz 15.2.0.

## Supported platforms

| Platform | Targets |
|---|---|
| JVM | Linux, macOS, Windows (x86_64 and aarch64 artifacts) |
| macOS | `macosArm64`, `macosX64` |
| Linux | `linuxX64`, `linuxArm64`, `linuxArm32Hfp` |
| Windows | `mingwX64` |
| iOS | `iosArm64`, `iosX64`, `iosSimulatorArm64` |
| tvOS | `tvosArm64`, `tvosX64`, `tvosSimulatorArm64` |
| watchOS | `watchosArm64`, `watchosDeviceArm64`, `watchosX64`, `watchosSimulatorArm64` |
| Android (native) | `androidNativeArm64`, `androidNativeArm32`, `androidNativeX64`, `androidNativeX86` |
| JavaScript | `js` (browser, Node.js) |
| WebAssembly | `wasmJs` (browser, Node.js) |

Kotlin 2.4 does not provide a `wasmWasi` target. Android JVM (`android`/AAR) is
not published; use the `androidNative*` targets for Android.

## Install

The artifacts are published to Maven Central. Add the repository if your build
does not already declare it:

```kotlin
repositories {
    mavenCentral()
}
```

Then depend on the library from `commonMain`:

```kotlin
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation("cn.enaium.harfbuzz:harfbuzz-kmp:1.0.0-fixed.15.2.0")
        }
    }
}
```

No system HarfBuzz is required: the JVM variant resolves its platform JNI
runtime transitively, and native klibs embed the compiled HarfBuzz library.
Keep your Kotlin version in sync with the published klibs (Kotlin 2.4.21); a
different Kotlin/Native version fails at the first HarfBuzz call with
`IrLinkageError`.

## Web setup

Kotlin/JS and Kotlin/Wasm also need the npm package that ships the Emscripten
module and JS glue:

```bash
npm install @enaium/harfbuzz-kmp@1.0.0-fixed.15.2.0
```

Initialize it once before the Kotlin module starts:

```js
import { initHarfBuzz } from '@enaium/harfbuzz-kmp';

await initHarfBuzz();
```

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
`close()`) releases it deterministically. Double `close()` is a no-op, and
using a closed object throws `IllegalStateException`.

Wrappers are not internally synchronized. Share immutable inputs (font bytes,
face) between threads, but give each shaping thread its own `HbFont` and
`HbBuffer`; concurrent mutation of one HarfBuzz object is unsupported.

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
- `HbSet` / `HbMap` — HarfBuzz codepoint sets and maps, including
  `*Unsigned` accessors for the full `uint32` codepoint/glyph-ID range.
- `HbUnicode` — script, general category, combining class, mirroring,
  compose/decompose using HarfBuzz's built-in Unicode database.
- `HbFeature`, `HbVariation`, `HbGlyphInfo`, `HbGlyphPosition`,
  `HbFontExtents`, `HbGlyphExtents`, `HbDirection`, `HbClusterLevel`.

Not yet bound: HarfBuzz's optional draw/paint callbacks, subsetting,
`hb_ot_layout`/`hb_ot_name`/`hb_ot_metrics`/`hb_ot_color`/`hb_ot_math`
convenience APIs, AAT, and custom `hb_font_funcs_t`/`hb_unicode_funcs_t`
callback tables. The core shaping pipeline is complete across all published
targets.

## License

The wrapper is MIT-licensed. HarfBuzz is licensed under the MIT license.
