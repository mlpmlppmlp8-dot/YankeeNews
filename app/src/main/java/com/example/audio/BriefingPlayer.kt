package com.example.audio

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.Immutable
import com.example.data.model.NewsArticle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale

@Immutable
data class AudioBriefingState(
    val isReady: Boolean = false,
    val isActive: Boolean = false,
    val isPlaying: Boolean = false,
    val queue: List<NewsArticle> = emptyList(),
    val currentIndex: Int = 0,
    val speed: Float = 1.0f,
    val metroLabel: String = ""
) {
    val currentArticle: NewsArticle?
        get() = queue.getOrNull(currentIndex)
}

class BriefingPlayer(context: Context) {

    private val _state = MutableStateFlow(AudioBriefingState())
    val state: StateFlow<AudioBriefingState> = _state.asStateFlow()

    private var tts: TextToSpeech? = null
    private var pendingSpeakAction: (() -> Unit)? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            val initialized = status == TextToSpeech.SUCCESS
            if (initialized) {
                tts?.language = Locale.US
                tts?.setSpeechRate(_state.value.speed)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _state.update { it.copy(isPlaying = true, isActive = true) }
                    }

                    override fun onDone(utteranceId: String?) {
                        advanceAfterUtterance()
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _state.update { it.copy(isPlaying = false) }
                    }
                })
            }
            _state.update { it.copy(isReady = initialized) }
            if (initialized) {
                pendingSpeakAction?.invoke()
                pendingSpeakAction = null
            }
        }
    }

    fun playBriefing(articles: List<NewsArticle>, metroLabel: String, startIndex: Int = 0) {
        if (articles.isEmpty()) return
        val cappedQueue = articles.take(12)
        val safeIndex = startIndex.coerceIn(0, cappedQueue.lastIndex)
        _state.update {
            it.copy(
                isActive = true,
                isPlaying = true,
                queue = cappedQueue,
                currentIndex = safeIndex,
                metroLabel = metroLabel
            )
        }
        speakCurrentItem()
    }

    fun playSingleArticle(article: NewsArticle, metroLabel: String) {
        playBriefing(listOf(article), metroLabel, 0)
    }

    fun togglePlayPause() {
        val current = _state.value
        if (!current.isActive || current.queue.isEmpty()) return
        if (current.isPlaying) {
            tts?.stop()
            _state.update { it.copy(isPlaying = false) }
        } else {
            _state.update { it.copy(isPlaying = true) }
            speakCurrentItem()
        }
    }

    fun next() {
        val current = _state.value
        if (current.queue.isEmpty()) return
        val nextIndex = (current.currentIndex + 1).coerceAtMost(current.queue.lastIndex)
        if (nextIndex != current.currentIndex) {
            _state.update { it.copy(currentIndex = nextIndex, isPlaying = true) }
            speakCurrentItem()
        } else {
            stop()
        }
    }

    fun previous() {
        val current = _state.value
        if (current.queue.isEmpty()) return
        val prevIndex = (current.currentIndex - 1).coerceAtLeast(0)
        _state.update { it.copy(currentIndex = prevIndex, isPlaying = true) }
        speakCurrentItem()
    }

    fun setSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.8f, 1.75f)
        _state.update { it.copy(speed = clamped) }
        tts?.setSpeechRate(clamped)
        if (_state.value.isPlaying) {
            speakCurrentItem()
        }
    }

    fun stop() {
        tts?.stop()
        _state.update {
            it.copy(
                isActive = false,
                isPlaying = false
            )
        }
    }

    fun release() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }

    private fun advanceAfterUtterance() {
        val current = _state.value
        if (!current.isPlaying) return
        val nextIndex = current.currentIndex + 1
        if (nextIndex < current.queue.size) {
            _state.update { it.copy(currentIndex = nextIndex) }
            speakCurrentItem()
        } else {
            _state.update { it.copy(isPlaying = false) }
        }
    }

    private fun speakCurrentItem() {
        val current = _state.value
        val article = current.currentArticle ?: return
        val script = buildString {
            if (current.currentIndex == 0 && current.queue.size > 1 && current.metroLabel.isNotBlank()) {
                append("LocalWire briefing for ${current.metroLabel}. ")
            }
            append("From ${article.sourceName}. ")
            append(article.title)
            append(". ")
            append(article.summary)
        }.take(2400)

        val action = {
            tts?.setSpeechRate(_state.value.speed)
            val params = Bundle()
            tts?.speak(script, TextToSpeech.QUEUE_FLUSH, params, "briefing_${article.id}")
            Unit
        }

        if (_state.value.isReady) {
            action()
        } else {
            pendingSpeakAction = action
        }
    }
}
