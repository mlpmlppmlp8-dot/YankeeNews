package com.example.data.model

import androidx.compose.runtime.Immutable

@Immutable
enum class NewsCategory(
    val id: String,
    val label: String,
    val shortLabel: String
) {
    ALL("all", "Top Wire", "All"),
    LOCAL("local", "City & Metro", "Local"),
    US_NEWS("us_news", "U.S. News", "U.S."),
    POLITICS("politics", "Politics", "Politics"),
    BUSINESS("business", "Economy & Biz", "Business"),
    TECH("tech", "Tech", "Tech"),
    SPORTS("sports", "Sports", "Sports"),
    HEALTH("health", "Science & Health", "Health");

    companion object {
        fun fromId(id: String): NewsCategory =
            entries.firstOrNull { it.id == id } ?: LOCAL
    }
}
