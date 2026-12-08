package com.snoozecontrol.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherRepositoryTest {

    @Test
    fun cacheTtl_isOneHour() {
        val expectedOneHourMillis = 60 * 60 * 1000L
        assertEquals(expectedOneHourMillis, WeatherRepository.CACHE_TTL_MILLIS)
    }

    @Test
    fun weatherInfo_defaultIsSuccess_isTrue() {
        val weatherInfo = WeatherInfo(
            temperatureCelsius = 25,
            conditionText = "Sunny",
        )
        assertTrue(weatherInfo.isSuccess)
        assertEquals(25, weatherInfo.temperatureCelsius)
        assertEquals("Sunny", weatherInfo.conditionText)
    }

    @Test
    fun mapWeatherCodeToText_coversAllStandardWmoCodes() {
        assertEquals("Clear Sky", WeatherRepository.mapWeatherCodeToText(0))
        assertEquals("Mainly Clear", WeatherRepository.mapWeatherCodeToText(1))
        assertEquals("Partly Cloudy", WeatherRepository.mapWeatherCodeToText(2))
        assertEquals("Overcast", WeatherRepository.mapWeatherCodeToText(3))
        assertEquals("Foggy", WeatherRepository.mapWeatherCodeToText(45))
        assertEquals("Drizzle", WeatherRepository.mapWeatherCodeToText(53))
        assertEquals("Rainy", WeatherRepository.mapWeatherCodeToText(63))
        assertEquals("Snowy", WeatherRepository.mapWeatherCodeToText(75))
        assertEquals("Showers", WeatherRepository.mapWeatherCodeToText(81))
        assertEquals("Thunderstorm", WeatherRepository.mapWeatherCodeToText(95))
    }
}
