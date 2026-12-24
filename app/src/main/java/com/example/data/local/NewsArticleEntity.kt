package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.NewsArticle
import com.example.data.model.NewsCategory

@Entity(
    tableName = "news_articles",
    indices = [
        Index(value = ["metroId", "publishedAtMillis"]),
        Index(value = ["category"]),
        Index(value = ["isBookmarked"]),
        Index(value = ["lastReadAtMillis"])
    ]
)
data class NewsArticleEntity(
    @PrimaryKey val id: String,
    val metroId: String,
    val title: String,
    val summary: String,
    val bodyText: String,
    val link: String,
    val imageUrl: String?,
    val sourceName: String,
    val sourceCode: String,
    val author: String?,
    val category: String,
    val isHyperlocal: Boolean,
    val publishedAtMillis: Long,
    val readTimeMinutes: Int,
    val isBookmarked: Boolean = false,
    val lastReadAtMillis: Long = 0L,
    val cachedAtMillis: Long = System.currentTimeMillis()
) {
    fun toDomain(): NewsArticle {
        val paragraphs = bodyText
            .split("\n\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty { listOf(summary) }
        return NewsArticle(
            id = id,
            metroId = metroId,
            title = title,
            summary = summary,
            bodyParagraphs = paragraphs,
            link = link,
            imageUrl = imageUrl,
            sourceName = sourceName,
            sourceCode = sourceCode,
            author = author,
            category = NewsCategory.fromId(category),
            isHyperlocal = isHyperlocal,
            publishedAtMillis = publishedAtMillis,
            readTimeMinutes = readTimeMinutes,
            isBookmarked = isBookmarked,
            lastReadAtMillis = lastReadAtMillis
        )
    }
}
