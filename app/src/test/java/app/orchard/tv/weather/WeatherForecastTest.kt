package app.orchard.tv.weather

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherForecastTest {
    @Test
    fun encodeAndDecodeRoundTripPreservesDays() {
        val days = listOf(
            WeatherDay("2026-12-13", WeatherKind.Clear, high = 25, low = 16),
            WeatherDay("2026-12-14", WeatherKind.PartlyCloudy, high = 23, low = 15),
            WeatherDay("2026-12-15", WeatherKind.Rain, high = 19, low = 12),
            WeatherDay("2026-12-16", WeatherKind.Snow, high = 2, low = -4),
        )
        val encoded = Weather.encodeForecast(days)
        assertEquals(days, Weather.decodeForecast(encoded))
    }

    @Test
    fun decodeIgnoresNullEmptyOrMalformedEntries() {
        assertTrue(Weather.decodeForecast(null).isEmpty())
        assertTrue(Weather.decodeForecast("").isEmpty())
        assertEquals(
            listOf(WeatherDay("2026-12-13", WeatherKind.Cloudy, high = 20, low = 11)),
            Weather.decodeForecast("bad;2026-12-13|Unknown|20|11;2026-12-13|Cloudy|20|11"),
        )
    }
}
