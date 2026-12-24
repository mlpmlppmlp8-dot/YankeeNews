package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface NewsDao {

    @Query(
        """
        SELECT * FROM news_articles
        WHERE metroId = :metroId OR isHyperlocal = 0
        ORDER BY isHyperlocal DESC, publishedAtMillis DESC
        LIMIT 140
        """
    )
    fun observeArticlesForMetro(metroId: String): Flow<List<NewsArticleEntity>>

    @Query(
        """
        SELECT * FROM news_articles
        WHERE isBookmarked = 1
        ORDER BY publishedAtMillis DESC
        """
    )
    fun observeBookmarkedArticles(): Flow<List<NewsArticleEntity>>

    @Query(
        """
        SELECT * FROM news_articles
        WHERE lastReadAtMillis > 0
        ORDER BY lastReadAtMillis DESC
        LIMIT 40
        """
    )
    fun observeRecentlyRead(): Flow<List<NewsArticleEntity>>

    @Query("SELECT * FROM news_articles WHERE id = :articleId LIMIT 1")
    fun observeArticleById(articleId: String): Flow<NewsArticleEntity?>

    @Query(
        """
        SELECT * FROM news_articles
        WHERE title LIKE '%' || :query || '%'
           OR summary LIKE '%' || :query || '%'
           OR sourceName LIKE '%' || :query || '%'
        ORDER BY publishedAtMillis DESC
        LIMIT 60
        """
    )
    fun searchArticles(query: String): Flow<List<NewsArticleEntity>>

    @Query("SELECT id FROM news_articles WHERE isBookmarked = 1")
    suspend fun getBookmarkedIds(): List<String>

    @Query("SELECT id, lastReadAtMillis FROM news_articles WHERE lastReadAtMillis > 0")
    suspend fun getReadTimestamps(): List<ReadTimestampTuple>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(articles: List<NewsArticleEntity>)

    @Query("UPDATE news_articles SET isBookmarked = :bookmarked WHERE id = :articleId")
    suspend fun setBookmarked(articleId: String, bookmarked: Boolean)

    @Query("UPDATE news_articles SET lastReadAtMillis = :timestamp WHERE id = :articleId")
    suspend fun markRead(articleId: String, timestamp: Long)

    @Query(
        """
        DELETE FROM news_articles
        WHERE isBookmarked = 0
          AND lastReadAtMillis = 0
          AND cachedAtMillis < :olderThanMillis
        """
    )
    suspend fun pruneStaleCache(olderThanMillis: Long)

    @Transaction
    suspend fun mergeFreshArticles(fresh: List<NewsArticleEntity>) {
        if (fresh.isEmpty()) return
        val bookmarked = getBookmarkedIds().toHashSet()
        val readMap = getReadTimestamps().associate { it.id to it.lastReadAtMillis }
        val merged = fresh.map { entity ->
            entity.copy(
                isBookmarked = bookmarked.contains(entity.id),
                lastReadAtMillis = readMap[entity.id] ?: 0L
            )
        }
        upsertAll(merged)
        val threeDaysAgo = System.currentTimeMillis() - 72L * 60L * 60L * 1000L
        pruneStaleCache(threeDaysAgo)
    }
}

data class ReadTimestampTuple(
    val id: String,
    val lastReadAtMillis: Long
)
