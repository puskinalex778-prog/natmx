package ru.zdorovayaposadka

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.zdorovayaposadka.data.*
import ru.zdorovayaposadka.reminder.ReminderScheduler

class HealthyViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as HealthyApp).repository
    private val scope = viewModelScope
    private fun <T> kotlinx.coroutines.flow.Flow<T>.live(initial: T) = stateIn(scope, SharingStarted.WhileSubscribed(5000), initial)
    val preferences = repo.preferences.live(Preferences())
    val exercises = repo.exercises.live(emptyList())
    val programs = repo.programs.live(emptyList())
    val programExercises = repo.programExercises.live(emptyList())
    val goals = repo.goals.live(emptyList())
    val completions = repo.completions.live(emptyList())
    val history = repo.history.live(emptyList())
    val reminders = repo.reminders.live(emptyList())
    val favorites = repo.favorites.live(emptyList())
    init { scope.launch { repo.seed() } }
    fun setName(value: String) = scope.launch { repo.setName(value) }
    fun setTheme(value: String) = scope.launch { repo.setTheme(value) }
    fun setReduceMotion(value: Boolean) = scope.launch { repo.setReduceMotion(value) }
    fun completeOnboarding() = scope.launch { repo.completeOnboarding() }
    fun acceptNotice() = scope.launch { repo.acceptNotice() }
    fun setQuietMode(value: Boolean) = scope.launch { repo.setQuietMode(value); ru.zdorovayaposadka.session.SessionController.setMuted(getApplication(), value); ReminderScheduler.sync(getApplication(), reminders.value, value) }
    fun setGoalTarget(goal: DailyGoal, target: Int) = scope.launch { repo.setGoalTarget(goal, target) }
    fun completeGoal(goal: DailyGoal, already: Int) = scope.launch { repo.completeGoal(goal, already) }
    fun undoGoal(goal: DailyGoal) = scope.launch { repo.undoGoal(goal) }
    fun completeExercise(exercise: Exercise) = scope.launch { repo.completeExercise(exercise) }
    fun completeProgram(program: Program, durationSeconds: Int) = scope.launch { repo.completeProgram(program, durationSeconds) }
    fun toggleFavorite(itemId: String, type: String, favorite: Boolean) = scope.launch { repo.toggleFavorite(itemId, type, favorite) }
    fun saveReminder(item: Reminder) = scope.launch { repo.saveReminder(item); ReminderScheduler.sync(getApplication(), reminders.value + item, preferences.value.quietMode) }
    fun deleteReminder(item: Reminder) = scope.launch { repo.deleteReminder(item); ReminderScheduler.cancel(getApplication(), item.id) }
    fun syncReminders() {
        ru.zdorovayaposadka.session.SessionController.setMuted(getApplication(), preferences.value.quietMode)
        ReminderScheduler.sync(getApplication(), reminders.value, preferences.value.quietMode)
    }
}
