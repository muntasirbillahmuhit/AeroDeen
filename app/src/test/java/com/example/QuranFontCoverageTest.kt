package com.example

import com.google.gson.JsonParser
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

class QuranFontCoverageTest {

    @Test
    fun `amiri font covers every non-whitespace codepoint in quran_full json`() {
        val fontFile = resolveAssetFile("src/main/res/font/amiri.ttf")
        val quranFile = resolveAssetFile("src/main/assets/quran_full.json")
        assertTrue("Missing font file: ${fontFile.absolutePath}", fontFile.exists())
        assertTrue("Missing quran_full.json: ${quranFile.absolutePath}", quranFile.exists())

        val coveredCodePoints = parseTrueTypeCmapCodePoints(fontFile.readBytes())
        assertTrue("Font cmap should contain Arabic glyphs", coveredCodePoints.contains(0x0627))

        val neededCodePoints = LinkedHashSet<Int>()
        val root = quranFile.reader(Charsets.UTF_8).use { JsonParser.parseReader(it).asJsonObject }
        val surahs = root.getAsJsonArray("surahs")
        for (surahElem in surahs) {
            val surah = surahElem.asJsonObject
            surah.get("ar")?.asString?.let { collectCodePoints(it, neededCodePoints) }
            val ayahs = surah.getAsJsonArray("ayahs") ?: continue
            for (ayahElem in ayahs) {
                val ayah = ayahElem.asJsonObject
                ayah.get("a")?.asString?.let { collectCodePoints(it, neededCodePoints) }
            }
        }

        val missing = neededCodePoints.filterNot { it in coveredCodePoints }.sorted()
        assertTrue(
            "amiri.ttf is missing ${missing.size} Quran codepoints: " +
                missing.joinToString(", ") { "U+%04X".format(it) },
            missing.isEmpty()
        )
    }

    private fun resolveAssetFile(relativeFromApp: String): File {
        val direct = File(relativeFromApp)
        if (direct.exists()) return direct
        return File("app/$relativeFromApp")
    }

    private fun collectCodePoints(text: String, out: MutableSet<Int>) {
        var i = 0
        while (i < text.length) {
            val cp = text.codePointAt(i)
            if (!Character.isWhitespace(cp)) {
                out.add(cp)
            }
            i += Character.charCount(cp)
        }
    }

    private fun parseTrueTypeCmapCodePoints(bytes: ByteArray): Set<Int> {
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.BIG_ENDIAN)
        val numTables = buf.getShort(4).toInt() and 0xFFFF
        var cmapOffset = -1
        for (i in 0 until numTables) {
            val entry = 12 + i * 16
            val tag = String(bytes, entry, 4, Charsets.US_ASCII)
            if (tag == "cmap") {
                cmapOffset = buf.getInt(entry + 8)
                break
            }
        }
        require(cmapOffset >= 0) { "No cmap table found in TTF" }

        val numSubtables = buf.getShort(cmapOffset + 2).toInt() and 0xFFFF
        var format12Offset = -1
        var format4Offset = -1
        for (i in 0 until numSubtables) {
            val rec = cmapOffset + 4 + i * 8
            val platformId = buf.getShort(rec).toInt() and 0xFFFF
            val encodingId = buf.getShort(rec + 2).toInt() and 0xFFFF
            val subOffset = cmapOffset + buf.getInt(rec + 4)
            val format = buf.getShort(subOffset).toInt() and 0xFFFF
            if ((platformId == 3 && encodingId == 10) || (platformId == 0 && format == 12)) {
                format12Offset = subOffset
            } else if ((platformId == 3 && encodingId == 1) || (platformId == 0 && format == 4)) {
                if (format4Offset < 0) format4Offset = subOffset
            }
        }

        val covered = HashSet<Int>(2048)
        when {
            format12Offset >= 0 -> {
                val numGroups = buf.getInt(format12Offset + 12)
                for (i in 0 until numGroups) {
                    val g = format12Offset + 16 + i * 12
                    val startChar = buf.getInt(g)
                    val endChar = buf.getInt(g + 4)
                    val startGlyph = buf.getInt(g + 8)
                    if (startGlyph == 0 && startChar == endChar) continue
                    for (cp in startChar..endChar) {
                        if (cp >= 0) covered.add(cp)
                    }
                }
            }
            format4Offset >= 0 -> {
                val segCount = (buf.getShort(format4Offset + 6).toInt() and 0xFFFF) / 2
                val endCountBase = format4Offset + 14
                val startCountBase = endCountBase + segCount * 2 + 2
                for (i in 0 until segCount) {
                    val startChar = buf.getShort(startCountBase + i * 2).toInt() and 0xFFFF
                    val endChar = buf.getShort(endCountBase + i * 2).toInt() and 0xFFFF
                    if (startChar == 0xFFFF && endChar == 0xFFFF) continue
                    for (cp in startChar..endChar) {
                        covered.add(cp)
                    }
                }
            }
            else -> error("No supported Unicode cmap subtable (format 4 or 12) found")
        }
        return covered
    }
}
