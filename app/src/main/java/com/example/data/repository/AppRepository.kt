package com.example.data.repository

import com.example.data.dao.AppDao
import com.example.data.model.*
import com.example.utils.DateUtils
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class AppRepository(private val dao: AppDao) {

    // Category
    val allCategories: Flow<List<Category>> = dao.getAllCategories()
    suspend fun insertCategory(category: Category) = dao.insertCategory(category)
    suspend fun deleteCategoryById(id: Int) = dao.deleteCategoryById(id)

    // Habit
    val allHabits: Flow<List<Habit>> = dao.getAllHabits()
    suspend fun insertHabit(habit: Habit) = dao.insertHabit(habit)
    suspend fun updateHabit(habit: Habit) = dao.updateHabit(habit)
    suspend fun deleteHabit(habit: Habit) = dao.deleteHabit(habit)
    suspend fun deleteHabitById(id: Int) = dao.deleteHabitById(id)

    // Habit logs
    val allHabitLogs: Flow<List<HabitLog>> = dao.getAllHabitLogs()
    fun getLogsForDate(date: String): Flow<List<HabitLog>> = dao.getLogsForDate(date)

    // Toggle custom completion for Habit on a target date
    suspend fun toggleHabitCompletion(habitId: Int, dateString: String) {
        val existingLogs = dao.getLogsForHabit(habitId).first()
        val matchLog = existingLogs.find { it.dateString == dateString }
        if (matchLog != null) {
            dao.deleteHabitLogById(matchLog.id)
        } else {
            dao.insertHabitLog(HabitLog(habitId = habitId, dateString = dateString))
        }
        recalculateHabitStreak(habitId)
    }

    // Advanced streak counter algorithm
    suspend fun recalculateHabitStreak(habitId: Int) {
        val habit = dao.getHabitById(habitId) ?: return
        val logs = dao.getLogsForHabit(habitId).first()
        val dateSet = logs.map { it.dateString }.toSet()
        val today = DateUtils.getTodayDateString()
        val yesterday = DateUtils.getDaysAgoDateString(1)

        var checkDate = if (dateSet.contains(today)) today else if (dateSet.contains(yesterday)) yesterday else null
        var currentStreak = 0

        if (checkDate != null) {
            currentStreak = 1
            var traverseDate = DateUtils.getNextDateString(checkDate, -1)
            while (dateSet.contains(traverseDate)) {
                currentStreak++
                traverseDate = DateUtils.getNextDateString(traverseDate, -1)
            }
        }

        val newMaxStreak = maxOf(habit.maxStreak, currentStreak)
        val updatedHabit = habit.copy(streak = currentStreak, maxStreak = newMaxStreak)
        dao.updateHabit(updatedHabit)
    }

    // Recalculate streak for ALL active habits
    suspend fun recalculateAllStreaks() {
        val habits = dao.getAllHabits().first()
        for (h in habits) {
            recalculateHabitStreak(h.id)
        }
    }

    // Todos
    val allTodos: Flow<List<Todo>> = dao.getAllTodos()
    suspend fun insertTodo(todo: Todo) = dao.insertTodo(todo)
    suspend fun updateTodo(todo: Todo) = dao.updateTodo(todo)
    suspend fun deleteTodo(todo: Todo) = dao.deleteTodo(todo)
    suspend fun deleteTodoById(id: Int) = dao.deleteTodoById(id)

    // Settings
    val allSettings: Flow<List<Setting>> = dao.getAllSettings()
    suspend fun saveSetting(key: String, value: String) = dao.insertSetting(Setting(key, value))
    suspend fun getSettingValue(key: String, defaultValue: String): String {
        return dao.getSettingByKey(key)?.value ?: defaultValue
    }

    // Reset Data
    suspend fun resetAllData() {
        dao.clearAllHabits()
        dao.clearAllHabitLogs()
        dao.clearAllTodos()
        dao.clearStatsCache()
    }

    // Import / Export Portability Core Engine (Moshi JSON)
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val backupAdapter = moshi.adapter(HabitFlowBackup::class.java)

    suspend fun exportDataJson(): String {
        val categories = dao.getAllCategories().first()
        val habits = dao.getAllHabits().first()
        val logs = dao.getAllHabitLogs().first()
        val todos = dao.getAllTodos().first()
        val settings = dao.getAllSettings().first()

        val backup = HabitFlowBackup(
            categories = categories,
            habits = habits,
            habitLogs = logs,
            todos = todos,
            settings = settings
        )
        return backupAdapter.toJson(backup)
    }

    suspend fun importDataJson(jsonString: String): Boolean {
        return try {
            val backup = backupAdapter.fromJson(jsonString) ?: return false
            
            // clear tables to reset before import
            dao.clearAllCategories()
            dao.clearAllHabits()
            dao.clearAllHabitLogs()
            dao.clearAllTodos()
            dao.clearAllSettings()

            // insert imported structures
            backup.categories.forEach { dao.insertCategory(it) }
            backup.habits.forEach { dao.insertHabit(it) }
            backup.habitLogs.forEach { dao.insertHabitLog(it) }
            backup.todos.forEach { dao.insertTodo(it) }
            backup.settings.forEach { dao.insertSetting(it) }

            // rebuild all streaks
            recalculateAllStreaks()
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}

// Backup architecture representation
class HabitFlowBackup(
    val categories: List<Category> = emptyList(),
    val habits: List<Habit> = emptyList(),
    val habitLogs: List<HabitLog> = emptyList(),
    val todos: List<Todo> = emptyList(),
    val settings: List<Setting> = emptyList()
)
