package com.example.utils

import java.text.SimpleDateFormat
import java.util.*

object DateUtils {

    fun getTodayDateString(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return sdf.format(Date())
    }

    fun getDateStringFor(timestamp: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    fun getDaysAgoDateString(daysAgo: Int): String {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, -daysAgo)
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return sdf.format(calendar.time)
    }

    fun getPastDays(days: Int): List<String> {
        val list = mutableListOf<String>()
        for (i in (days - 1) downTo 0) {
            list.add(getDaysAgoDateString(i))
        }
        return list
    }

    fun formatDateLabel(dateString: String): String {
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val formatter = SimpleDateFormat("MMM dd", Locale.getDefault())
            val date = parser.parse(dateString)
            if (date != null) formatter.format(date) else dateString
        } catch (e: Exception) {
            dateString
        }
    }

    fun getDayOfWeekLabel(dateString: String): String {
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val formatter = SimpleDateFormat("E", Locale.getDefault()) // "Mon", "Tue"...
            val date = parser.parse(dateString)
            if (date != null) formatter.format(date) else ""
        } catch (e: Exception) {
            ""
        }
    }

    fun daysBetween(startStr: String, endStr: String): Int {
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val start = parser.parse(startStr) ?: return 0
            val end = parser.parse(endStr) ?: return 0
            val diff = end.time - start.time
            (diff / (24 * 60 * 60 * 1000)).toInt()
        } catch (e: Exception) {
            0
        }
    }

    fun getNextDateString(dateString: String, offset: Int): String {
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val date = parser.parse(dateString) ?: return dateString
            val calendar = Calendar.getInstance()
            calendar.time = date
            calendar.add(Calendar.DAY_OF_YEAR, offset)
            parser.format(calendar.time)
        } catch (e: Exception) {
            dateString
        }
    }
}
