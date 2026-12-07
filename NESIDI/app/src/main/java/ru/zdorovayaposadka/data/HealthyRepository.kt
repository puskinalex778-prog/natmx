package ru.zdorovayaposadka.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.*
import java.time.LocalDate
import ru.zdorovayaposadka.widget.refreshWidgets

private val Context.userDataStore by preferencesDataStore("preferences")

data class Preferences(val name: String = "", val theme: String = "system", val reduceMotion: Boolean = false, val noticeAccepted: Boolean = false, val quietMode: Boolean = false, val onboardingComplete: Boolean = false, val loaded: Boolean = false)

class HealthyRepository(private val context: Context, val dao: HealthyDao) {
    private val onboardingKey = booleanPreferencesKey("alina_onboarding_v1")
    private val nameKey = stringPreferencesKey("name")
    private val themeKey = stringPreferencesKey("theme")
    private val motionKey = booleanPreferencesKey("reduce_motion")
    private val noticeKey = booleanPreferencesKey("notice_accepted")
    private val quietKey = booleanPreferencesKey("quiet_mode")
    val preferences: Flow<Preferences> = context.userDataStore.data.map { p ->
        Preferences(p[nameKey] ?: "", p[themeKey] ?: "system", p[motionKey] ?: false, p[noticeKey] ?: false, p[quietKey] ?: false, p[onboardingKey] ?: false, true)
    }
    val exercises = dao.exercises()
    val programs = dao.programs()
    val programExercises = dao.programExercises()
    val history = dao.history()
    val completions = dao.completions()
    val reminders = dao.reminders()
    val favorites = dao.favorites()
    val goals = dao.goals(LocalDate.now().toString())

    suspend fun seed() {
        if (dao.exerciseCount() == 0) {
            dao.insertExercises(Catalog.exercises)
            dao.insertPrograms(Catalog.programs)
            dao.insertProgramExercises(Catalog.programExercises)
            dao.insertReminder(Reminder(title = "Пора встать", type = "break", hour = 11, minute = 0, repeatDays = "1,2,3,4,5", enabled = false))
            dao.insertReminder(Reminder(title = "Время разминки", type = "exercise", hour = 15, minute = 0, repeatDays = "1,2,3,4,5", enabled = false))
        }
        ensureGoals()
    }
    suspend fun ensureGoals(date: String = LocalDate.now().toString()) {
        if (dao.goalCount(date) == 0) Catalog.goals.forEach { (type, title, target) -> dao.insertGoal(DailyGoal(title = title, type = type, targetValue = target, date = date)) }
    }
    suspend fun completeOnboarding() = context.userDataStore.edit { it[onboardingKey] = true; it[noticeKey] = true }
    suspend fun setName(value: String) = context.userDataStore.edit { it[nameKey] = value.trim() }
    suspend fun setTheme(value: String) = context.userDataStore.edit { it[themeKey] = value }
    suspend fun setReduceMotion(value: Boolean) = context.userDataStore.edit { it[motionKey] = value }
    suspend fun acceptNotice() = context.userDataStore.edit { it[noticeKey] = true }
    suspend fun setQuietMode(value: Boolean) = context.userDataStore.edit { it[quietKey] = value }
    suspend fun setGoalTarget(goal: DailyGoal, target: Int) = dao.updateGoal(goal.copy(targetValue = target.coerceIn(1, 20)))
    suspend fun completeGoal(goal: DailyGoal, already: Int) {
        if (already < goal.targetValue) {
            dao.insertCompletion(GoalCompletion(goalId = goal.id, completedAt = System.currentTimeMillis()))
            dao.insertHistory(ActivityHistory(activityType = "goal", activityId = goal.type, duration = 0, completedAt = System.currentTimeMillis()))
            refreshWidgets(context)
        }
    }
    suspend fun undoGoal(goal: DailyGoal) { dao.clearCompletions(goal.id); refreshWidgets(context) }
    suspend fun completeExercise(exercise: Exercise) {
        val now = System.currentTimeMillis()
        dao.insertHistory(ActivityHistory(activityType = "exercise", activityId = exercise.id, duration = exercise.duration, completedAt = now))
        val type = when (exercise.id) {
            "walk" -> "walk"
            "neck_turn", "neck_tilt", "shoulder_roll" -> "neck"
            "chest_open", "seated_twist", "back_extend", "pelvis_tilt" -> "back"
            else -> "break"
        }
        dao.goal(LocalDate.now().toString(), type)?.let { goal -> dao.insertCompletion(GoalCompletion(goalId = goal.id, completedAt = now)) }
        refreshWidgets(context)
    }
    suspend fun completeProgram(program: Program, durationSeconds: Int) = dao.insertHistory(ActivityHistory(activityType = "program", activityId = program.id, duration = durationSeconds, completedAt = System.currentTimeMillis()))
    suspend fun toggleFavorite(itemId: String, type: String, isFavorite: Boolean) {
        if (isFavorite) dao.removeFavorite(itemId, type) else dao.addFavorite(Favorite(itemId = itemId, itemType = type))
    }
    suspend fun saveReminder(item: Reminder) { if (item.id == 0L) dao.insertReminder(item) else dao.updateReminder(item) }
    suspend fun deleteReminder(item: Reminder) = dao.deleteReminder(item)
}
