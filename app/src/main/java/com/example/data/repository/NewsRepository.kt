package com.example.data.repository

import android.util.Log
import com.example.data.local.NewsDao
import com.example.data.model.FeedSourceStatus
import com.example.data.model.HourlyWeatherSlot
import com.example.data.model.LocalWeather
import com.example.data.model.NewsArticle
import com.example.data.model.NewsFeedSource
import com.example.data.model.UsMetro
import com.example.data.model.UsMetroCatalog
import com.example.data.remote.OpenMeteoApi
import com.example.data.remote.RssFeedParser
import com.example.data.remote.WeatherCodeMapper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

data class RefreshReport(
    val fetchedCount: Int,
    val sourceStatuses: List<FeedSourceStatus>,
    val errorMessage: String? = null
)

class NewsRepository(
    private val newsDao: NewsDao,
    private val okHttpClient: OkHttpClient,
    private val weatherApi: OpenMeteoApi
) {
    fun observeMetroArticles(metroId: String): Flow<List<NewsArticle>> =
        newsDao.observeArticlesForMetro(metroId)
            .map { entities -> entities.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    fun observeBookmarkedArticles(): Flow<List<NewsArticle>> =
        newsDao.observeBookmarkedArticles()
            .map { entities -> entities.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    fun observeRecentlyRead(): Flow<List<NewsArticle>> =
        newsDao.observeRecentlyRead()
            .map { entities -> entities.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    fun observeArticle(articleId: String): Flow<NewsArticle?> =
        newsDao.observeArticleById(articleId)
            .map { it?.toDomain() }
            .flowOn(Dispatchers.Default)

    fun searchCachedArticles(query: String): Flow<List<NewsArticle>> =
        newsDao.searchArticles(query)
            .map { entities -> entities.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    suspend fun toggleBookmark(articleId: String, currentlyBookmarked: Boolean) {
        withContext(Dispatchers.IO) {
            newsDao.setBookmarked(articleId, !currentlyBookmarked)
        }
    }

    suspend fun markArticleRead(articleId: String) {
        withContext(Dispatchers.IO) {
            newsDao.markRead(articleId, System.currentTimeMillis())
        }
    }

    suspend fun refreshWireForMetro(metro: UsMetro): RefreshReport = withContext(Dispatchers.IO) {
        val allSources: List<NewsFeedSource> = metro.localFeeds + UsMetroCatalog.nationalFeeds
        val results = coroutineScope {
            allSources.map { source ->
                async {
                    fetchSingleFeed(metro.id, source)
                }
            }.awaitAll()
        }

        val allEntities = results.flatMap { it.first }
        val statuses = results.map { it.second }

        if (allEntities.isNotEmpty()) {
            newsDao.mergeFreshArticles(allEntities)
        }

        val anyOnline = statuses.any { it.isOnline }
        RefreshReport(
            fetchedCount = allEntities.size,
            sourceStatuses = statuses,
            errorMessage = if (!anyOnline) {
                "Offline mode — showing cached local dispatches."
            } else {
                null
            }
        )
    }

    private fun fetchSingleFeed(
        metroId: String,
        source: NewsFeedSource
    ): Pair<List<com.example.data.local.NewsArticleEntity>, FeedSourceStatus> {
        val start = System.currentTimeMillis()
        return try {
            val request = Request.Builder()
                .url(source.url)
                .header(
                    "User-Agent",
                    "LocalWireNewsReader/1.0 (Android; +https://localwire.app)"
                )
                .header("Accept", "application/rss+xml, application/atom+xml, application/xml, text/xml")
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                val latency = (System.currentTimeMillis() - start).coerceAtLeast(1L)
                if (!response.isSuccessful) {
                    Log.w("NewsRepository", "Feed ${source.id} HTTP ${response.code}")
                    return emptyList<com.example.data.local.NewsArticleEntity>() to FeedSourceStatus(
                        sourceId = source.id,
                        sourceName = source.name,
                        shortCode = source.shortCode,
                        isHyperlocal = source.isHyperlocal,
                        articleCount = 0,
                        latencyMs = latency,
                        isOnline = false
                    )
                }
                val body = response.body?.string().orEmpty()
                val parsed = RssFeedParser.parse(
                    xmlContent = body,
                    metroId = metroId,
                    source = source,
                    maxItems = if (source.isHyperlocal) 24 else 14
                )
                parsed to FeedSourceStatus(
                    sourceId = source.id,
                    sourceName = source.name,
                    shortCode = source.shortCode,
                    isHyperlocal = source.isHyperlocal,
                    articleCount = parsed.size,
                    latencyMs = latency,
                    isOnline = parsed.isNotEmpty()
                )
            }
        } catch (e: Exception) {
            Log.w("NewsRepository", "Feed ${source.id} failed: ${e.message}")
            val latency = (System.currentTimeMillis() - start).coerceAtLeast(1L)
            emptyList<com.example.data.local.NewsArticleEntity>() to FeedSourceStatus(
                sourceId = source.id,
                sourceName = source.name,
                shortCode = source.shortCode,
                isHyperlocal = source.isHyperlocal,
                articleCount = 0,
                latencyMs = latency,
                isOnline = false
            )
        }
    }

    suspend fun fetchLiveWeather(metro: UsMetro): LocalWeather? = withContext(Dispatchers.IO) {
        try {
            val response = weatherApi.getLocalWeather(
                latitude = metro.latitude,
                longitude = metro.longitude,
                timezone = metro.timeZoneId
            )
            val current = response.current ?: return@withContext null
            val currentTemp = current.temperatureF?.roundToInt() ?: return@withContext null
            val feelsLike = current.apparentTempF?.roundToInt() ?: currentTemp
            val windMph = current.windSpeedMph?.roundToInt() ?: 0
            val humidity = current.humidity ?: 50
            val code = current.weatherCode ?: 0
            val isDay = (current.isDay ?: 1) == 1

            val highTemp = response.daily?.maxTempsF?.firstOrNull()?.roundToInt() ?: (currentTemp + 6)
            val lowTemp = response.daily?.minTempsF?.firstOrNull()?.roundToInt() ?: (currentTemp - 8)

            val hourlySlots = buildHourlySlots(response.hourly, metro.timeZoneId)

            LocalWeather(
                metroId = metro.id,
                currentTempF = currentTemp,
                feelsLikeF = feelsLike,
                highTempF = highTemp,
                lowTempF = lowTemp,
                windMph = windMph,
                humidityPercent = humidity,
                weatherCode = code,
                conditionLabel = WeatherCodeMapper.describe(code),
                isDaytime = isDay,
                hourly = hourlySlots,
                fetchedAtMillis = System.currentTimeMillis()
            )
        } catch (e: Exception) {
            Log.w("NewsRepository", "Weather fetch failed for ${metro.id}: ${e.message}")
            null
        }
    }

    private fun buildHourlySlots(
        hourly: com.example.data.remote.HourlyWeatherDto?,
        timeZoneId: String
    ): List<HourlyWeatherSlot> {
        val times = hourly?.times ?: return emptyList()
        val temps = hourly.temperaturesF ?: return emptyList()
        val precips = hourly.precipProbs ?: emptyList()
        val codes = hourly.weatherCodes ?: emptyList()

        val nowCal = Calendar.getInstance(TimeZone.getTimeZone(timeZoneId))
        val isoPrefixFormat = SimpleDateFormat("yyyy-MM-dd'T'HH", Locale.US).apply {
            timeZone = TimeZone.getTimeZone(timeZoneId)
        }
        val currentHourPrefix = isoPrefixFormat.format(nowCal.time)
        val startIndex = times.indexOfFirst { it.startsWith(currentHourPrefix) }.coerceAtLeast(0)

        val slots = mutableListOf<HourlyWeatherSlot>()
        for (i in startIndex until minOf(startIndex + 8, times.size, temps.size)) {
            val rawTime = times[i]
            val hourInt = rawTime.substringAfter('T', "12").take(2).toIntOrNull() ?: 12
            val label = when {
                i == startIndex -> "Now"
                hourInt == 0 -> "12a"
                hourInt < 12 -> "${hourInt}a"
                hourInt == 12 -> "12p"
                else -> "${hourInt - 12}p"
            }
            slots.add(
                HourlyWeatherSlot(
                    hourLabel = label,
                    tempF = temps[i].roundToInt(),
                    precipChance = precips.getOrElse(i) { 0 },
                    weatherCode = codes.getOrElse(i) { 0 }
                )
            )
        }
        return slots
    }
}
