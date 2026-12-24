package com.example.ui.viewmodel

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object EditorialTimeFormatter {

    fun relativeTime(publishedAtMillis: Long): String {
        val diffMs = (System.currentTimeMillis() - publishedAtMillis).coerceAtLeast(0L)
        val minutes = diffMs / 60_000L
        val hours = minutes / 60L
        val days = hours / 24L
        return when {
            minutes < 2 -> "Just now"
            minutes < 60 -> "${minutes}m ago"
            hours < 24 -> "${hours}h ago"
            days == 1L -> "Yesterday"
            days < 7 -> "${days}d ago"
            else -> SimpleDateFormat("MMM d", Locale.US).format(Date(publishedAtMillis))
        }
    }

    fun mastheadDate(timeZoneId: String): String {
        val formatter = SimpleDateFormat("EEEE, MMM d", Locale.US).apply {
            timeZone = TimeZone.getTimeZone(timeZoneId)
        }
        return formatter.format(Date()).uppercase(Locale.US)
    }

    fun fullDateline(publishedAtMillis: Long, timeZoneId: String): String {
        val formatter = SimpleDateFormat("MMM d, yyyy • h:mm a z", Locale.US).apply {
            timeZone = TimeZone.getTimeZone(timeZoneId)
        }
        return formatter.format(Date(publishedAtMillis))
    }
}
