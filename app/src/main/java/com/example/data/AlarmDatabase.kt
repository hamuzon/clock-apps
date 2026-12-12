package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val hour: Int,
    val minute: Int,
    val label: String = "",
    val enabled: Boolean = true,
    /** Bitmask for days of week: bit 0 = Sunday, ..., bit 6 = Saturday */
    val repeatDaysMask: Int = 0,
    val soundEnabled: Boolean = true,
    val vibrateEnabled: Boolean = true,
) {
    fun isDaySelected(dayIndexZeroSun: Int): Boolean = (repeatDaysMask and (1 shl dayIndexZeroSun)) != 0

    fun withToggledDay(dayIndexZeroSun: Int): AlarmEntity {
        val newMask = repeatDaysMask xor (1 shl dayIndexZeroSun)
        return copy(repeatDaysMask = newMask)
    }
}

@Dao
interface AlarmDao {
    @Query("SELECT * FROM alarms ORDER BY hour ASC, minute ASC")
    fun observeAll(): Flow<List<AlarmEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(alarm: AlarmEntity): Long

    @Delete
    suspend fun delete(alarm: AlarmEntity)
}

@Database(entities = [AlarmEntity::class], version = 1, exportSchema = false)
abstract class ClockDatabase : RoomDatabase() {
    abstract fun alarmDao(): AlarmDao

    companion object {
        @Volatile
        private var INSTANCE: ClockDatabase? = null

        fun getInstance(context: Context): ClockDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ClockDatabase::class.java,
                    "clock_database",
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
