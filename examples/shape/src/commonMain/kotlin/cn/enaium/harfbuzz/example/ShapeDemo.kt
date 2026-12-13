package cn.enaium.harfbuzz.example

import cn.enaium.harfbuzz.HarfBuzz
import cn.enaium.harfbuzz.HbBlob
import cn.enaium.harfbuzz.HbBuffer
import cn.enaium.harfbuzz.HbFace
import cn.enaium.harfbuzz.HbFeature
import cn.enaium.harfbuzz.HbFont

/**
 * Shapes the embedded test font. Replace [fontBytes] with any OpenType font
 * and the text/features below to try other scripts.
 */
fun runShapeDemo(fontBytes: ByteArray = ExampleFont.robotoFi, text: String = "fi") {
    println("HarfBuzz ${HarfBuzz.versionString}; shapers=${HarfBuzz.shapers}")

    HbBlob.fromBytes(fontBytes).use { blob ->
        HbFace.create(blob).use { face ->
            HbFont.create(face).use { font ->
                font.setScale(face.upem, face.upem)
                HbBuffer.create().use { buffer ->
                    buffer.addText(text)
                    buffer.guessSegmentProperties()
                    HarfBuzz.shape(font, buffer, listOf(HbFeature.of("liga")))

                    val infos = buffer.glyphInfos()
                    val positions = buffer.glyphPositions()
                    infos.zip(positions).forEach { (glyph, position) ->
                        println(
                            "glyph=${glyph.codepoint} cluster=${glyph.cluster} " +
                                "xAdvance=${position.xAdvance} yAdvance=${position.yAdvance}",
                        )
                    }
                    println(buffer.serialize(font, flags = 0))
                }
            }
        }
    }
}
