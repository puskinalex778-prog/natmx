package ru.zdorovayaposadka.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "user_settings")
data class UserSettings(@PrimaryKey val id: Int = 1, val userName: String = "", val theme: String = "system", val preferences: String = "")

@Entity(tableName = "exercises")
data class Exercise(
    @PrimaryKey val id: String,
    val title: String,
    val category: String,
    val description: String,
    val imagePath: String,
    val animationPath: String = "",
    val duration: Int,
    val repetitions: String,
    val instructions: String,
    val warnings: String,
    val tags: String
)

@Entity(tableName = "programs")
data class Program(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val imagePath: String,
    val duration: Int,
    val advice: String,
    val warnings: String
)

@Entity(tableName = "program_exercises", primaryKeys = ["programId", "exerciseId"],
    foreignKeys = [ForeignKey(entity = Program::class, parentColumns = ["id"], childColumns = ["programId"], onDelete = ForeignKey.CASCADE), ForeignKey(entity = Exercise::class, parentColumns = ["id"], childColumns = ["exerciseId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("exerciseId")])
data class ProgramExercise(val programId: String, val exerciseId: String, val position: Int)

@Entity(tableName = "daily_goals", indices = [Index(value = ["date", "type"], unique = true)])
data class DailyGoal(@PrimaryKey(autoGenerate = true) val id: Long = 0, val title: String, val type: String, val targetValue: Int, val date: String)

@Entity(tableName = "goal_completions", foreignKeys = [ForeignKey(entity = DailyGoal::class, parentColumns = ["id"], childColumns = ["goalId"], onDelete = ForeignKey.CASCADE)], indices = [Index("goalId")])
data class GoalCompletion(@PrimaryKey(autoGenerate = true) val id: Long = 0, val goalId: Long, val completedValue: Int = 1, val completedAt: Long)

@Entity(tableName = "activity_history", indices = [Index("completedAt")])
data class ActivityHistory(@PrimaryKey(autoGenerate = true) val id: Long = 0, val activityType: String, val activityId: String, val duration: Int, val completedAt: Long)

@Entity(tableName = "reminders")
data class Reminder(@PrimaryKey(autoGenerate = true) val id: Long = 0, val title: String, val type: String, val hour: Int, val minute: Int, val repeatDays: String, val enabled: Boolean)

@Entity(tableName = "favorites", indices = [Index(value = ["itemId", "itemType"], unique = true)])
data class Favorite(@PrimaryKey(autoGenerate = true) val id: Long = 0, val itemId: String, val itemType: String)

@Dao
interface HealthyDao {
    @Query("SELECT * FROM exercises ORDER BY category, title") fun exercises(): Flow<List<Exercise>>
    @Query("SELECT * FROM programs ORDER BY title") fun programs(): Flow<List<Program>>
    @Query("SELECT * FROM program_exercises ORDER BY position") fun programExercises(): Flow<List<ProgramExercise>>
    @Query("SELECT * FROM daily_goals WHERE date = :date ORDER BY id") fun goals(date: String): Flow<List<DailyGoal>>
    @Query("SELECT * FROM goal_completions") fun completions(): Flow<List<GoalCompletion>>
    @Query("SELECT * FROM activity_history ORDER BY completedAt DESC") fun history(): Flow<List<ActivityHistory>>
    @Query("SELECT * FROM reminders ORDER BY hour, minute") fun reminders(): Flow<List<Reminder>>
    @Query("SELECT * FROM favorites") fun favorites(): Flow<List<Favorite>>
    @Query("SELECT COUNT(*) FROM exercises") suspend fun exerciseCount(): Int
    @Query("SELECT COUNT(*) FROM daily_goals WHERE date = :date") suspend fun goalCount(date: String): Int
    @Query("SELECT * FROM daily_goals WHERE date = :date AND type = :type LIMIT 1") suspend fun goal(date: String, type: String): DailyGoal?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertExercises(items: List<Exercise>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertPrograms(items: List<Program>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertProgramExercises(items: List<ProgramExercise>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertGoal(item: DailyGoal): Long
    @Update suspend fun updateGoal(item: DailyGoal)
    @Insert suspend fun insertCompletion(item: GoalCompletion)
    @Query("DELETE FROM goal_completions WHERE goalId = :goalId") suspend fun clearCompletions(goalId: Long)
    @Insert suspend fun insertHistory(item: ActivityHistory)
    @Insert suspend fun insertReminder(item: Reminder): Long
    @Update suspend fun updateReminder(item: Reminder)
    @Delete suspend fun deleteReminder(item: Reminder)
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun addFavorite(item: Favorite)
    @Query("DELETE FROM favorites WHERE itemId = :itemId AND itemType = :type") suspend fun removeFavorite(itemId: String, type: String)
}

@Database(entities = [UserSettings::class, Exercise::class, Program::class, ProgramExercise::class, DailyGoal::class, GoalCompletion::class, ActivityHistory::class, Reminder::class, Favorite::class], version = 1, exportSchema = false)
abstract class HealthyDatabase : RoomDatabase() {
    abstract fun dao(): HealthyDao
    companion object {
        @Volatile private var instance: HealthyDatabase? = null
        fun get(context: Context): HealthyDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, HealthyDatabase::class.java, "healthy-posture.db").build().also { instance = it }
        }
    }
}
