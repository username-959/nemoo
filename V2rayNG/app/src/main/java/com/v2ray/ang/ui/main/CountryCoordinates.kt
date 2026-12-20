package com.v2ray.ang.ui.main

/** Approximate map position of a country; the Home globe turns to it when connected. */
data class GeoPoint(val countryCode: String, val lat: Float, val lon: Float)

/**
 * Offline country lookup for the Home globe. A server's remarks usually carry a flag emoji or the
 * country name, so no network call is needed. Returns null when the country cannot be found.
 */
object CountryCoordinates {
    private class Entry(val code: String, val name: String, val lat: Float, val lon: Float)

    private val entries = listOf(
        Entry("US", "united states", 39f, -98f), Entry("CA", "canada", 56f, -106f),
        Entry("MX", "mexico", 23f, -102f), Entry("BR", "brazil", -14f, -51f),
        Entry("AR", "argentina", -38f, -63f), Entry("CL", "chile", -35f, -71f),
        Entry("CO", "colombia", 4f, -72f), Entry("PE", "peru", -9f, -75f),
        Entry("GB", "united kingdom", 54f, -2f), Entry("IE", "ireland", 53f, -8f),
        Entry("FR", "france", 46f, 2f), Entry("DE", "germany", 51f, 10f),
        Entry("NL", "netherlands", 52f, 5f), Entry("BE", "belgium", 51f, 4f),
        Entry("CH", "switzerland", 47f, 8f), Entry("AT", "austria", 47.5f, 14f),
        Entry("IT", "italy", 42f, 12f), Entry("ES", "spain", 40f, -4f),
        Entry("PT", "portugal", 39.5f, -8f), Entry("SE", "sweden", 62f, 15f),
        Entry("NO", "norway", 61f, 9f), Entry("FI", "finland", 64f, 26f),
        Entry("DK", "denmark", 56f, 10f), Entry("IS", "iceland", 65f, -18f),
        Entry("PL", "poland", 52f, 19f), Entry("CZ", "czechia", 49.8f, 15.5f),
        Entry("SK", "slovakia", 48.7f, 19.5f), Entry("HU", "hungary", 47f, 19f),
        Entry("RO", "romania", 46f, 25f), Entry("BG", "bulgaria", 42.7f, 25.5f),
        Entry("GR", "greece", 39f, 22f), Entry("RS", "serbia", 44f, 21f),
        Entry("UA", "ukraine", 49f, 32f), Entry("MD", "moldova", 47f, 28.5f),
        Entry("LV", "latvia", 57f, 25f), Entry("LT", "lithuania", 55.3f, 23.9f),
        Entry("EE", "estonia", 58.6f, 25f), Entry("RU", "russia", 60f, 90f),
        Entry("TR", "turkey", 39f, 35f), Entry("GE", "georgia", 42f, 43.5f),
        Entry("AM", "armenia", 40f, 45f), Entry("AZ", "azerbaijan", 40.4f, 47.7f),
        Entry("KZ", "kazakhstan", 48f, 68f), Entry("IL", "israel", 31f, 35f),
        Entry("AE", "united arab emirates", 24f, 54f), Entry("SA", "saudi arabia", 24f, 45f),
        Entry("QA", "qatar", 25.3f, 51.2f), Entry("IR", "iran", 32f, 53f),
        Entry("IQ", "iraq", 33f, 44f), Entry("EG", "egypt", 26f, 30f),
        Entry("ZA", "south africa", -29f, 24f), Entry("NG", "nigeria", 9f, 8f),
        Entry("KE", "kenya", 0f, 38f), Entry("IN", "india", 21f, 78f),
        Entry("PK", "pakistan", 30f, 70f), Entry("BD", "bangladesh", 24f, 90f),
        Entry("CN", "china", 35f, 103f), Entry("HK", "hong kong", 22.3f, 114.2f),
        Entry("TW", "taiwan", 23.7f, 121f), Entry("JP", "japan", 36f, 138f),
        Entry("KR", "south korea", 36.5f, 128f), Entry("SG", "singapore", 1.35f, 103.8f),
        Entry("MY", "malaysia", 4f, 102f), Entry("TH", "thailand", 15f, 101f),
        Entry("VN", "vietnam", 16f, 107f), Entry("ID", "indonesia", -2f, 118f),
        Entry("PH", "philippines", 13f, 122f), Entry("AU", "australia", -25f, 134f),
        Entry("NZ", "new zealand", -41f, 174f),
    )

    private val byCode = entries.associateBy { it.code }

    /** Extra spellings that differ from the table name. */
    private val aliases = mapOf(
        "usa" to "US", "uk" to "GB", "england" to "GB", "britain" to "GB", "uae" to "AE",
        "holland" to "NL", "czech" to "CZ", "korea" to "KR", "turkiye" to "TR", "russian" to "RU",
    )

    private val twoLetterToken = Regex("(?<![A-Za-z])([A-Z]{2})(?![A-Za-z])")

    /** Finds the country named in a server's remarks: flag emoji first, then a name, then a code like "PL". */
    fun fromRemarks(remarks: String?): GeoPoint? {
        if (remarks.isNullOrBlank()) return null
        return fromFlag(remarks) ?: fromName(remarks) ?: fromCodeToken(remarks)
    }

    private fun toPoint(entry: Entry?) = entry?.let { GeoPoint(it.code, it.lat, it.lon) }

    private fun fromFlag(text: String): GeoPoint? {
        var i = 0
        while (i < text.length) {
            val first = text.codePointAt(i)
            val width = Character.charCount(first)
            if (first in REGIONAL_START..REGIONAL_END && i + width < text.length) {
                val second = text.codePointAt(i + width)
                if (second in REGIONAL_START..REGIONAL_END) {
                    val code = "${'A' + (first - REGIONAL_START)}${'A' + (second - REGIONAL_START)}"
                    byCode[code]?.let { return toPoint(it) }
                }
            }
            i += width
        }
        return null
    }

    private fun fromName(text: String): GeoPoint? {
        val lower = text.lowercase()
        entries.firstOrNull { containsWord(lower, it.name) }?.let { return toPoint(it) }
        aliases.entries.firstOrNull { containsWord(lower, it.key) }?.let { return toPoint(byCode[it.value]) }
        return null
    }

    private fun fromCodeToken(text: String): GeoPoint? =
        twoLetterToken.findAll(text).mapNotNull { byCode[it.groupValues[1]] }.firstOrNull()?.let(::toPoint)

    /** Whole-word match, so "oman" is not found inside "romania". */
    private fun containsWord(text: String, word: String): Boolean {
        var from = 0
        while (true) {
            val at = text.indexOf(word, from)
            if (at < 0) return false
            val before = text.getOrNull(at - 1)
            val after = text.getOrNull(at + word.length)
            if ((before == null || !before.isLetter()) && (after == null || !after.isLetter())) return true
            from = at + 1
        }
    }

    private const val REGIONAL_START = 0x1F1E6
    private const val REGIONAL_END = 0x1F1FF
}
