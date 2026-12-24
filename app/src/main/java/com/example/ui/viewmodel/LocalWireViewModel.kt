package com.example.ui.viewmodel

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioBriefingState
import com.example.audio.BriefingPlayer
import com.example.data.local.UserPreferences
import com.example.data.local.UserPreferencesStore
import com.example.data.model.FeedSourceStatus
import com.example.data.model.LocalWeather
import com.example.data.model.NewsArticle
import com.example.data.model.NewsCategory
import com.example.data.model.UsMetro
import com.example.data.model.UsMetroCatalog
import com.example.data.repository.NewsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class FrontPageUiState(
    val metro: UsMetro = UsMetroCatalog.metros.first(),
    val selectedCategory: NewsCategory = NewsCategory.ALL,
    val selectedSourceFilter: String? = null,
    val articles: List<NewsArticle> = emptyList(),
    val breakingHeadlines: List<NewsArticle> = emptyList(),
    val weather: LocalWeather? = null,
    val isRefreshing: Boolean = false,
    val isInitialLoading: Boolean = true,
    val statusNotice: String? = null,
    val feedStatuses: List<FeedSourceStatus> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class LocalWireViewModel(
    private val repository: NewsRepository,
    private val preferencesStore: UserPreferencesStore,
    private val briefingPlayer: BriefingPlayer
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesStore.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = UserPreferences()
        )

    val audioState: StateFlow<AudioBriefingState> = briefingPlayer.state

    private val selectedCategory = MutableStateFlow(NewsCategory.ALL)
    private val selectedSourceFilter = MutableStateFlow<String?>(null)
    private val isRefreshing = MutableStateFlow(false)
    private val hasCompletedFirstSync = MutableStateFlow(false)
    private val statusNotice = MutableStateFlow<String?>(null)
    private val weatherState = MutableStateFlow<LocalWeather?>(null)
    private val feedStatuses = MutableStateFlow<List<FeedSourceStatus>>(emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val currentMetroFlow: StateFlow<UsMetro> = preferences
        .map { UsMetroCatalog.findById(it.selectedMetroId) }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = UsMetroCatalog.metros.first()
        )

    private val metroArticlesFlow: StateFlow<List<NewsArticle>> = currentMetroFlow
        .flatMapLatest { metro -> repository.observeMetroArticles(metro.id) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val frontPageState: StateFlow<FrontPageUiState> = combine(
        combine(
            currentMetroFlow,
            selectedCategory,
            selectedSourceFilter,
            metroArticlesFlow
        ) { metro, category, sourceFilter, articles ->
            Quad(metro, category, sourceFilter, articles)
        },
        combine(
            weatherState,
            isRefreshing,
            hasCompletedFirstSync,
            statusNotice,
            feedStatuses
        ) { weather, refreshing, synced, notice, statuses ->
            Quint(weather, refreshing, synced, notice, statuses)
        }
    ) { left, right ->
        val (metro, category, sourceFilter, allArticles) = left
        val (weather, refreshing, synced, notice, statuses) = right

        val filtered = allArticles.filter { article ->
            val matchesCategory = when (category) {
                NewsCategory.ALL -> true
                NewsCategory.LOCAL -> article.isHyperlocal
                else -> article.category == category
            }
            val matchesSource = sourceFilter == null || article.sourceName == sourceFilter
            matchesCategory && matchesSource
        }

        val breaking = allArticles
            .sortedByDescending { it.publishedAtMillis }
            .take(5)

        FrontPageUiState(
            metro = metro,
            selectedCategory = category,
            selectedSourceFilter = sourceFilter,
            articles = filtered,
            breakingHeadlines = breaking,
            weather = weather?.takeIf { it.metroId == metro.id },
            isRefreshing = refreshing,
            isInitialLoading = !synced && allArticles.isEmpty(),
            statusNotice = notice,
            feedStatuses = statuses
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FrontPageUiState()
    )

    val bookmarkedArticles: StateFlow<List<NewsArticle>> = repository.observeBookmarkedArticles()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val recentlyReadArticles: StateFlow<List<NewsArticle>> = repository.observeRecentlyRead()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val searchResults: StateFlow<List<NewsArticle>> = _searchQuery
        .debounce(180)
        .map { it.trim() }
        .distinctUntilChanged()
        .flatMapLatest { query ->
            if (query.length < 2) {
                flowOf(emptyList())
            } else {
                repository.searchCachedArticles(query)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        viewModelScope.launch {
            currentMetroFlow.collect { metro ->
                selectedSourceFilter.value = null
                refreshCurrentMetro(metro)
            }
        }
        viewModelScope.launch {
            preferences.map { it.ttsSpeed }.distinctUntilChanged().collect { speed ->
                briefingPlayer.setSpeed(speed)
            }
        }
    }

    fun refreshNow() {
        refreshCurrentMetro(currentMetroFlow.value)
    }

    private fun refreshCurrentMetro(metro: UsMetro) {
        viewModelScope.launch {
            isRefreshing.value = true
            statusNotice.value = null

            val wireJob = async { repository.refreshWireForMetro(metro) }
            val weatherJob = async { repository.fetchLiveWeather(metro) }

            val report = wireJob.await()
            val weather = weatherJob.await()

            if (weather != null) {
                weatherState.value = weather
            }
            feedStatuses.value = report.sourceStatuses
            statusNotice.value = report.errorMessage
            hasCompletedFirstSync.value = true
            isRefreshing.value = false
        }
    }

    fun selectMetro(metroId: String) {
        viewModelScope.launch {
            preferencesStore.setSelectedMetro(metroId)
        }
    }

    fun selectCategory(category: NewsCategory) {
        selectedCategory.value = category
        selectedSourceFilter.value = null
    }

    fun filterBySource(sourceName: String?) {
        selectedSourceFilter.value = sourceName
        if (sourceName != null) {
            selectedCategory.value = NewsCategory.ALL
        }
    }

    fun toggleDarkNewsroom() {
        viewModelScope.launch {
            preferencesStore.setDarkNewsroom(!preferences.value.darkNewsroomEnabled)
        }
    }

    fun cycleReaderFontScale() {
        val next = (preferences.value.readerFontScaleIndex + 1) % 4
        viewModelScope.launch {
            preferencesStore.setReaderFontScale(next)
        }
    }

    fun setReaderFontScale(index: Int) {
        viewModelScope.launch {
            preferencesStore.setReaderFontScale(index)
        }
    }

    fun toggleBookmark(article: NewsArticle) {
        viewModelScope.launch {
            repository.toggleBookmark(article.id, article.isBookmarked)
        }
    }

    fun markArticleOpened(articleId: String) {
        viewModelScope.launch {
            repository.markArticleRead(articleId)
        }
    }

    fun observeArticle(articleId: String): Flow<NewsArticle?> =
        repository.observeArticle(articleId)

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun startLocalAudioBriefing() {
        val currentState = frontPageState.value
        val candidates = currentState.articles.ifEmpty { metroArticlesFlow.value }
        if (candidates.isNotEmpty()) {
            briefingPlayer.playBriefing(
                articles = candidates,
                metroLabel = currentState.metro.displayName
            )
        }
    }

    fun listenToArticle(article: NewsArticle) {
        briefingPlayer.playSingleArticle(article, currentMetroFlow.value.displayName)
    }

    fun toggleAudioPlayPause() = briefingPlayer.togglePlayPause()
    fun nextAudioHeadline() = briefingPlayer.next()
    fun previousAudioHeadline() = briefingPlayer.previous()
    fun stopAudioBriefing() = briefingPlayer.stop()

    fun cycleTtsSpeed() {
        val speeds = listOf(1.0f, 1.25f, 1.5f)
        val current = preferences.value.ttsSpeed
        val next = speeds.firstOrNull { it > current + 0.05f } ?: speeds.first()
        viewModelScope.launch {
            preferencesStore.setTtsSpeed(next)
        }
    }

    override fun onCleared() {
        super.onCleared()
        briefingPlayer.release()
    }

    private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
    private data class Quint<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)

    class Factory(
        private val repository: NewsRepository,
        private val preferencesStore: UserPreferencesStore,
        private val briefingPlayer: BriefingPlayer
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LocalWireViewModel(repository, preferencesStore, briefingPlayer) as T
        }
    }
}
