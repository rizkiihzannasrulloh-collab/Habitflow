package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.model.*
import com.example.data.repository.AppRepository
import com.example.utils.DateUtils
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

// UI state holding all dynamic calculation outcomes
data class DashboardState(
    val habits: List<HabitWithCompletion> = emptyList(),
    val categories: List<Category> = emptyList(),
    val totalHabitsToday: Int = 0,
    val completedHabitsToday: Int = 0,
    val habitCompletionPercent: Float = 0f,
    val totalTodos: Int = 0,
    val completedTodos: Int = 0,
    val todoCompletionPercent: Float = 0f,
    val activeStreak: Int = 0,
    val bestStreak: Int = 0,
    // Weekly progress points for charting (day name to completion percentage)
    val weeklyChartData: List<ChartPoint> = emptyList(),
    // Monthly trend points
    val monthlyProgressRate: Float = 0f,
    // Heatmap calendar map (YYYY-MM-DD -> ratio of completion: 0.0 to 1.0)
    val heatmapData: Map<String, Float> = emptyMap(),
    val selectedDate: String = DateUtils.getTodayDateString()
)

data class HabitWithCompletion(
    val habit: Habit,
    val isCompleted: Boolean,
    val completionLogsCount: Int
)

data class ChartPoint(
    val label: String,
    val value: Float // 0f to 1f
)

data class StatisticsState(
    val completionRate: Float = 0f,
    val habitsConsistencyRate: Float = 0f,
    val totalCompletions: Int = 0,
    val priorityDistribution: Map<String, Int> = emptyMap(),
    val categoryConsistency: Map<String, Float> = emptyMap(),
    val bestPerformingDay: String = "--",
    val statusSummaryText: String = ""
)

class HabitFlowViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: AppRepository

    init {
        val database = AppDatabase.getInstance(application)
        repository = AppRepository(database.dao())
    }

    // UI Input States
    private val _selectedDate = MutableStateFlow(DateUtils.getTodayDateString())
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    private val _habitCategoryFilter = MutableStateFlow("All")
    val habitCategoryFilter: StateFlow<String> = _habitCategoryFilter.asStateFlow()

    private val _todoSearchQuery = MutableStateFlow("")
    val todoSearchQuery: StateFlow<String> = _todoSearchQuery.asStateFlow()

    private val _todoStatusFilter = MutableStateFlow("All") // All, Active, Completed
    val todoStatusFilter: StateFlow<String> = _todoStatusFilter.asStateFlow()

    private val _todoPriorityFilter = MutableStateFlow("All") // All, HIGH, MEDIUM, LOW
    val todoPriorityFilter: StateFlow<String> = _todoPriorityFilter.asStateFlow()

    private val _todoSortOrder = MutableStateFlow("Creation") // Creation, Priority, DueDate
    val todoSortOrder: StateFlow<String> = _todoSortOrder.asStateFlow()

    // Preferences & Theme states
    private val _isDarkMode = MutableStateFlow(true)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    private val _visualTheme = MutableStateFlow("ONYX") // ONYX, SLATE, LIGHT
    val visualTheme: StateFlow<String> = _visualTheme.asStateFlow()

    // UI Messages/Status
    private val _backupStatusMessage = MutableSharedFlow<String>()
    val backupStatusMessage = _backupStatusMessage.asSharedFlow()

    init {
        // Load initial settings
        viewModelScope.launch {
            val darkVal = repository.getSettingValue("dark_mode", "true")
            _isDarkMode.value = darkVal == "true"
            _visualTheme.value = repository.getSettingValue("visual_theme", "ONYX")
        }
    }

    // Categories Flow
    val categories: StateFlow<List<Category>> = repository.allCategories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // 1. DYNAMIC REACTIVE DASHBOARD STATE
    val dashboardState: StateFlow<DashboardState> = combine(
        repository.allHabits,
        repository.allHabitLogs,
        repository.allTodos,
        _selectedDate,
        _habitCategoryFilter
    ) { habits, logs, todos, selDate, catFilter ->
        
        // Filter habits by category if selected
        val activeHabits = if (catFilter == "All") habits.filter { it.isActive }
                           else habits.filter { it.isActive && it.category.equals(catFilter, ignoreCase = true) }

        // Compile logs for the habits on selectedDate
        val habitsWithCompletion = activeHabits.map { h ->
            val logsForHabit = logs.filter { it.habitId == h.id }
            val completedOnSelected = logsForHabit.any { it.dateString == selDate }
            HabitWithCompletion(
                habit = h,
                isCompleted = completedOnSelected,
                completionLogsCount = logsForHabit.size
            )
        }

        // Streak status calculations
        val overallMaxStreak = habits.maxOfOrNull { it.maxStreak } ?: 0
        val currentMaxStreak = habits.maxOfOrNull { it.streak } ?: 0

        // Habit Today percentage indicators
        val habitsTodayAll = habits.filter { it.isActive }
        val logsToday = logs.filter { it.dateString == selDate }
        val habitsCompletedToday = habitsTodayAll.count { h -> logsToday.any { it.habitId == h.id } }
        val habitPercent = if (habitsTodayAll.isNotEmpty()) {
            habitsCompletedToday.toFloat() / habitsTodayAll.size
        } else 0f

        // Todo progress computations
        val completedCount = todos.count { it.isCompleted }
        val todoPercent = if (todos.isNotEmpty()) {
            completedCount.toFloat() / todos.size
        } else 0f

        // Weekly Line Chart Data Points (Past 7 Days including selected / today)
        val past7Days = DateUtils.getPastDays(7)
        val weeklyPoints = past7Days.map { dayDate ->
            val dailyLogs = logs.filter { it.dateString == dayDate }
            val completedOnDayCount = habitsTodayAll.count { h -> dailyLogs.any { it.habitId == h.id } }
            val rate = if (habitsTodayAll.isNotEmpty()) {
                completedOnDayCount.toFloat() / habitsTodayAll.size
            } else 0f
            ChartPoint(
                label = DateUtils.getDayOfWeekLabel(dayDate),
                value = rate
            )
        }

        // Monthly progress rates (Completed logs ratio past 30 days)
        val past30Days = DateUtils.getPastDays(30)
        val totalMonthlyLogsCount = past30Days.sumOf { dateStr ->
            val dayLogs = logs.filter { it.dateString == dateStr }
            habitsTodayAll.count { h -> dayLogs.any { it.habitId == h.id } }
        }
        val maxPossibleMonthlyLogs = habitsTodayAll.size * 30
        val monthlyRate = if (maxPossibleMonthlyLogs > 0) {
            totalMonthlyLogsCount.toFloat() / maxPossibleMonthlyLogs
        } else 0f

        // 30-Day Heatmap dict (dateString -> completionRate 0.0 to 1.0)
        val heatMapMap = past30Days.associateWith { dateStr ->
            val dayLogs = logs.filter { it.dateString == dateStr }
            val completeTodayCount = habitsTodayAll.count { h -> dayLogs.any { it.habitId == h.id } }
            if (habitsTodayAll.isNotEmpty()) {
                completeTodayCount.toFloat() / habitsTodayAll.size
            } else 0f
        }

        DashboardState(
            habits = habitsWithCompletion,
            categories = emptyList(),
            totalHabitsToday = habitsTodayAll.size,
            completedHabitsToday = habitsCompletedToday,
            habitCompletionPercent = habitPercent,
            totalTodos = todos.size,
            completedTodos = completedCount,
            todoCompletionPercent = todoPercent,
            activeStreak = currentMaxStreak,
            bestStreak = overallMaxStreak,
            weeklyChartData = weeklyPoints,
            monthlyProgressRate = monthlyRate,
            heatmapData = heatMapMap,
            selectedDate = selDate
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardState())

    // 2. DYNAMIC TODOS FLOW (Search, Filter, Sort applied)
    val filteredTodos: StateFlow<List<Todo>> = combine(
        repository.allTodos,
        _todoSearchQuery,
        _todoStatusFilter,
        _todoPriorityFilter,
        _todoSortOrder
    ) { todos, query, status, priority, sort ->
        var list = todos

        // Apply Search
        if (query.isNotBlank()) {
            list = list.filter { it.title.contains(query, ignoreCase = true) || it.description.contains(query, ignoreCase = true) }
        }

        // Apply Status Filter
        list = when (status) {
            "Active" -> list.filter { !it.isCompleted }
            "Completed" -> list.filter { it.isCompleted }
            else -> list
        }

        // Apply Priority Filter
        if (priority != "All") {
            list = list.filter { it.priority.equals(priority, ignoreCase = true) }
        }

        // Apply Sorting
        list = when (sort) {
            "Priority" -> list.sortedWith { t1, t2 ->
                val p1 = getPriorityWeight(t1.priority)
                val p2 = getPriorityWeight(t2.priority)
                p2.compareTo(p1) // Higher weight first
            }
            "DueDate" -> list.sortedWith { t1, t2 ->
                val d1 = t1.dueDate ?: Long.MAX_VALUE
                val d2 = t2.dueDate ?: Long.MAX_VALUE
                d1.compareTo(d2)
            }
            else -> list.sortedByDescending { it.createdAt } // Default Creation
        }

        list
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // 3. STATISTICAL ANALYTICS SUITE FLOW
    val statisticsState: StateFlow<StatisticsState> = combine(
        repository.allHabits,
        repository.allHabitLogs,
        repository.allTodos
    ) { habits, logs, todos ->
        val activeHabits = habits.filter { it.isActive }
        val past14Days = DateUtils.getPastDays(14)
        
        // 1. Overall Completion Rate (Habits logs divided by target possibilities over 14 days)
        val totalLogOpportunities = activeHabits.size * 14
        val actualLogsFor14Days = past14Days.sumOf { dateStr ->
            val dayLogs = logs.filter { it.dateString == dateStr }
            activeHabits.count { h -> dayLogs.any { it.habitId == h.id } }
        }
        val rate = if (totalLogOpportunities > 0) actualLogsFor14Days.toFloat() / totalLogOpportunities else 0f

        // 2. Goal completion trend
        val regularConsistency = if (activeHabits.isNotEmpty()) {
            val averageStreak = activeHabits.map { it.streak }.average().toFloat()
            val consistency = minOf(1f, averageStreak / 10f) // Normalized to 10 days target
            consistency
        } else 0f

        // 3. Todo Priority breakdown distribution
        val priorityMap = todos.groupBy { it.priority }.mapValues { it.value.size }

        // 4. Category Performance rates
        val catGroupPerformance = activeHabits.groupBy { it.category }.mapValues { entry ->
            val catHabits = entry.value
            val possibleComplets = catHabits.size * 14
            val actualComplets = past14Days.sumOf { dateStr ->
                val dayLogs = logs.filter { it.dateString == dateStr }
                catHabits.count { h -> dayLogs.any { it.habitId == h.id } }
            }
            if (possibleComplets > 0) actualComplets.toFloat() / possibleComplets else 0f
        }

        // 5. Best performing day of the week
        val dotwScores = mutableMapOf<String, Int>()
        logs.forEach { log ->
            val dayLabel = DateUtils.getDayOfWeekLabel(log.dateString)
            if (dayLabel.isNotEmpty()) {
                dotwScores[dayLabel] = (dotwScores[dayLabel] ?: 0) + 1
            }
        }
        val bestDay = dotwScores.maxByOrNull { it.value }?.key ?: "Sunday"

        // Descriptive progress feedback summary
        val summary = when {
            rate >= 0.8f -> "Exceptional! Your consistency is pristine. You're flowing perfectly."
            rate >= 0.5f -> "Solid performance. Maintain momentum to cement your habits."
            rate > 0f -> "Starting the momentum. Every small mark builds the streak!"
            else -> "No logs recorded in the past two weeks. Time to start the HabitFlow!"
        }

        StatisticsState(
            completionRate = rate,
            habitsConsistencyRate = regularConsistency,
            totalCompletions = logs.size,
            priorityDistribution = priorityMap,
            categoryConsistency = catGroupPerformance,
            bestPerformingDay = bestDay,
            statusSummaryText = summary
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StatisticsState())


    // UI Trigger actions

    fun setDate(dateString: String) {
        _selectedDate.value = dateString
    }

    fun stepDate(offset: Int) {
        _selectedDate.value = DateUtils.getNextDateString(_selectedDate.value, offset)
    }

    fun setHabitCategoryFilter(category: String) {
        _habitCategoryFilter.value = category
    }

    fun setTodoSearchQuery(query: String) {
        _todoSearchQuery.value = query
    }

    fun setTodoStatusFilter(status: String) {
        _todoStatusFilter.value = status
    }

    fun setTodoPriorityFilter(prio: String) {
        _todoPriorityFilter.value = prio
    }

    fun setTodoSortOrder(sort: String) {
        _todoSortOrder.value = sort
    }

    // Toggle Habits
    fun toggleHabit(habitId: Int) {
        viewModelScope.launch {
            repository.toggleHabitCompletion(habitId, _selectedDate.value)
        }
    }

    fun addHabit(name: String, description: String, category: String, frequency: String) {
        viewModelScope.launch {
            val newHabit = Habit(
                name = name,
                description = description,
                category = category,
                frequency = frequency
            )
            repository.insertHabit(newHabit)
        }
    }

    fun updateHabit(habit: Habit) {
        viewModelScope.launch {
            repository.updateHabit(habit)
        }
    }

    fun deleteHabit(habit: Habit) {
        viewModelScope.launch {
            repository.deleteHabit(habit)
        }
    }

    // Toggle Todos
    fun toggleTodo(todo: Todo) {
        viewModelScope.launch {
            repository.updateTodo(todo.copy(isCompleted = !todo.isCompleted))
        }
    }

    fun addTodo(title: String, description: String, priority: String, dueDate: Long?, categoryName: String?) {
        viewModelScope.launch {
            val todo = Todo(
                title = title,
                description = description,
                priority = priority,
                dueDate = dueDate,
                categoryName = categoryName
            )
            repository.insertTodo(todo)
        }
    }

    fun updateTodo(todo: Todo) {
        viewModelScope.launch {
            repository.updateTodo(todo)
        }
    }

    fun deleteTodo(todo: Todo) {
        viewModelScope.launch {
            repository.deleteTodo(todo)
        }
    }

    // Category additions
    fun addCategory(name: String, colorHex: String, iconName: String) {
        viewModelScope.launch {
            repository.insertCategory(Category(name = name, colorHex = colorHex, iconName = iconName))
        }
    }

    // Settings adjustments
    fun setDarkMode(enabled: Boolean) {
        _isDarkMode.value = enabled
        viewModelScope.launch {
            repository.saveSetting("dark_mode", enabled.toString())
        }
    }

    fun setVisualTheme(theme: String) {
        _visualTheme.value = theme
        viewModelScope.launch {
            repository.saveSetting("visual_theme", theme)
        }
    }

    fun resetData() {
        viewModelScope.launch {
            repository.resetAllData()
            _backupStatusMessage.emit("Database cleared successfully.")
        }
    }

    // Portability Backup Operations
    fun exportData(onCompleted: (String) -> Unit) {
        viewModelScope.launch {
            val rawJson = repository.exportDataJson()
            onCompleted(rawJson)
            _backupStatusMessage.emit("Data exported successfully.")
        }
    }

    fun importData(jsonString: String, onCompleted: (Boolean) -> Unit) {
        viewModelScope.launch {
            val success = repository.importDataJson(jsonString)
            if (success) {
                _backupStatusMessage.emit("Data imported and synced successfully.")
            } else {
                _backupStatusMessage.emit("Import failed. Invalid backups format.")
            }
            onCompleted(success)
        }
    }

    private fun getPriorityWeight(priority: String): Int {
        return when (priority.uppercase()) {
            "HIGH" -> 3
            "MEDIUM" -> 2
            "LOW" -> 1
            else -> 0
        }
    }
}
