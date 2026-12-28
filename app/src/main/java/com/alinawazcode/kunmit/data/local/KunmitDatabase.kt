package com.alinawazcode.kunmit.data.local

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "blocked_app")
data class BlockedAppEntity(
    @PrimaryKey val packageName: String,
    val label: String,
)

@Entity(tableName = "rewarded_commit")
data class RewardedCommitEntity(
    @PrimaryKey val sha: String,
    val fingerprint: String,
    val repo: String,
    val rewardedAt: Long,
    val day: String,
)

@Entity(tableName = "day_ledger")
data class DayLedgerEntity(
    @PrimaryKey val day: String,
    val earnedSeconds: Int,
    val usedSeconds: Int,
    val emergencyUsed: Boolean,
    val emergencyRemainingSeconds: Int,
    val pendingMillis: Int,
)

@Dao
interface KunmitDao {
    @Query("SELECT * FROM blocked_app ORDER BY label")
    fun observeBlockedApps(): Flow<List<BlockedAppEntity>>

    @Query("SELECT * FROM blocked_app ORDER BY label")
    suspend fun blockedApps(): List<BlockedAppEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveBlockedApp(app: BlockedAppEntity)

    @Query("DELETE FROM blocked_app WHERE packageName = :packageName")
    suspend fun deleteBlockedApp(packageName: String)

    @Query("SELECT * FROM day_ledger WHERE day = :day")
    fun observeDay(day: String): Flow<DayLedgerEntity?>

    @Query("SELECT * FROM day_ledger WHERE day = :day")
    suspend fun day(day: String): DayLedgerEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDay(day: DayLedgerEntity)

    @Update
    suspend fun updateDay(day: DayLedgerEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertReward(commit: RewardedCommitEntity): Long
}

@Database(
    entities = [BlockedAppEntity::class, RewardedCommitEntity::class, DayLedgerEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class KunmitDatabase : RoomDatabase() {
    abstract fun dao(): KunmitDao

    companion object {
        @Volatile private var instance: KunmitDatabase? = null

        fun get(context: Context): KunmitDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                KunmitDatabase::class.java,
                "kunmit.db",
            ).build().also { instance = it }
        }
    }
}
