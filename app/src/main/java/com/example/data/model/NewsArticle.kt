package com.example.data.model

import androidx.compose.runtime.Immutable

@Immutable
data class NewsArticle(
    val id: String,
    val metroId: String,
    val title: String,
    val summary: String,
    val bodyParagraphs: List<String>,
    val link: String,
    val imageUrl: String?,
    val sourceName: String,
    val sourceCode: String,
    val author: String?,
    val category: NewsCategory,
    val isHyperlocal: Boolean,
    val publishedAtMillis: Long,
    val readTimeMinutes: Int,
    val isBookmarked: Boolean,
    val lastReadAtMillis: Long
)

@Immutable
data class HourlyWeatherSlot(
    val hourLabel: String,
    val tempF: Int,
    val precipChance: Int,
    val weatherCode: Int
)

@Immutable
data class LocalWeather(
    val metroId: String,
    val currentTempF: Int,
    val feelsLikeF: Int,
    val highTempF: Int,
    val lowTempF: Int,
    val windMph: Int,
    val humidityPercent: Int,
    val weatherCode: Int,
    val conditionLabel: String,
    val isDaytime: Boolean,
    val hourly: List<HourlyWeatherSlot>,
    val fetchedAtMillis: Long
)

@Immutable
data class FeedSourceStatus(
    val sourceId: String,
    val sourceName: String,
    val shortCode: String,
    val isHyperlocal: Boolean,
    val articleCount: Int,
    val latencyMs: Long,
    val isOnline: Boolean
)
