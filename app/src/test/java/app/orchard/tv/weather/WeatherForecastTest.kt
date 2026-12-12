package app.orchard.tv.weather

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherForecastTest {
    @Test
    fun encodeAndDecodeRoundTripPreservesDaysAndRainChance() {
        val days = listOf(
            WeatherDay("2026-12-12", WeatherKind.Rain, high = 18, low = 8, rainChance = 60),
            WeatherDay("2026-12-13", WeatherKind.Clear, high = 25, low = 16, rainChance = 0),
            WeatherDay("2026-12-14", WeatherKind.PartlyCloudy, high = 23, low = 15, rainChance = null),
            WeatherDay("2026-12-15", WeatherKind.Rain, high = 19, low = 12, rainChance = 80),
            WeatherDay("2026-12-16", WeatherKind.Snow, high = 2, low = -4, rainChance = 40),
        )
        val encoded = Weather.encodeForecast(days)
        assertEquals(days, Weather.decodeForecast(encoded))
    }

    @Test
    fun decodeSupportsLegacyFourFieldEntriesAndIgnoresMalformedEntries() {
        assertTrue(Weather.decodeForecast(null).isEmpty())
        assertTrue(Weather.decodeForecast("").isEmpty())
        assertEquals(
            listOf(
                WeatherDay("2026-12-13", WeatherKind.Cloudy, high = 20, low = 11, rainChance = null),
                WeatherDay("2026-12-14", WeatherKind.Rain, high = 15, low = 7, rainChance = 70),
            ),
            Weather.decodeForecast("bad;2026-12-13|Unknown|20|11;2026-12-13|Cloudy|20|11;2026-12-14|Rain|15|7|70"),
        )
    }
}
