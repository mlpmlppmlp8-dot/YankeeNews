package com.example

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.data.local.LocalWireDatabase
import com.example.data.local.UserPreferencesStore
import com.example.data.remote.OpenMeteoApi
import com.example.data.repository.NewsRepository
import com.squareup.moshi.Moshi
import okhttp3.Cache
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit

class LocalWireApplication : Application(), ImageLoaderFactory {

    lateinit var okHttpClient: OkHttpClient
        private set

    lateinit var database: LocalWireDatabase
        private set

    lateinit var preferencesStore: UserPreferencesStore
        private set

    lateinit var newsRepository: NewsRepository
        private set

    override fun onCreate() {
        super.onCreate()

        val httpCacheDir = File(cacheDir, "localwire_http_cache")
        okHttpClient = OkHttpClient.Builder()
            .cache(Cache(httpCacheDir, 15L * 1024L * 1024L))
            .connectTimeout(7, TimeUnit.SECONDS)
            .readTimeout(9, TimeUnit.SECONDS)
            .writeTimeout(7, TimeUnit.SECONDS)
            .followRedirects(true)
            .retryOnConnectionFailure(true)
            .build()

        val moshi = Moshi.Builder().build()
        val weatherApi = Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenMeteoApi::class.java)

        database = LocalWireDatabase.getInstance(this)
        preferencesStore = UserPreferencesStore(this)
        newsRepository = NewsRepository(
            newsDao = database.newsDao(),
            okHttpClient = okHttpClient,
            weatherApi = weatherApi
        )
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .okHttpClient(okHttpClient)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(cacheDir, "localwire_image_cache"))
                    .maxSizeBytes(50L * 1024L * 1024L)
                    .build()
            }
            .crossfade(true)
            .respectCacheHeaders(false)
            .build()
    }
}
