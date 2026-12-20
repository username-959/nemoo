package com.v2ray.ang.ui.main

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class CountryCoordinatesTest {

    @Test
    fun emptyOrBlankRemarksHaveNoCountry() {
        assertNull(CountryCoordinates.fromRemarks(null))
        assertNull(CountryCoordinates.fromRemarks(""))
        assertNull(CountryCoordinates.fromRemarks("   "))
    }

    @Test
    fun flagEmojiIsFound() {
        val point = CountryCoordinates.fromRemarks("\uD83C\uDDF5\uD83C\uDDF1 Warsaw Tunnel #1")
        assertEquals("PL", point?.countryCode)
    }

    @Test
    fun flagWinsOverCountryName() {
        val point = CountryCoordinates.fromRemarks("\uD83C\uDDE9\uD83C\uDDEA Frankfurt via Netherlands")
        assertEquals("DE", point?.countryCode)
    }

    @Test
    fun countryNameIsFoundWithoutFlag() {
        assertEquals("NL", CountryCoordinates.fromRemarks("Netherlands - Amsterdam Cloud")?.countryCode)
        assertEquals("US", CountryCoordinates.fromRemarks("USA streaming")?.countryCode)
    }

    @Test
    fun nameIsFoundInsideLongerRemarks() {
        assertEquals("ID", CountryCoordinates.fromRemarks("Best server in Indonesia (fast)")?.countryCode)
        assertEquals("IN", CountryCoordinates.fromRemarks("India-02")?.countryCode)
    }

    @Test
    fun uppercaseCodeTokenIsFoundLast() {
        assertEquals("JP", CountryCoordinates.fromRemarks("[JP] node 7")?.countryCode)
        assertNull(CountryCoordinates.fromRemarks("node 7 vless"))
    }

    @Test
    fun unknownFlagFallsBackToNothing() {
        assertNull(CountryCoordinates.fromRemarks("\uD83C\uDDFF\uD83C\uDDFF mystery"))
    }

    @Test
    fun coordinatesAreOnTheEarth() {
        val point = CountryCoordinates.fromRemarks("Japan")
        assertNotNull(point)
        assertEquals(true, point!!.lat in -90f..90f && point.lon in -180f..180f)
    }
}
