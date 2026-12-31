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
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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

@Entity(tableName = "discovered_commit")
data class DiscoveredCommitEntity(
    @PrimaryKey val sha: String,
    val repository: String,
    val branch: String,
    val message: String,
    val authorLogin: String?,
    val committerTimeMillis: Long?,
    val rewardStatus: String,
    val observedAt: Long,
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

    @Query("SELECT EXISTS(SELECT 1 FROM rewarded_commit WHERE sha = :sha)")
    suspend fun hasRewardSha(sha: String): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM rewarded_commit WHERE day = :day AND fingerprint = :fingerprint)")
    suspend fun hasRewardFingerprint(day: String, fingerprint: String): Boolean

    @Query("SELECT COUNT(*) FROM rewarded_commit WHERE day = :day AND repo != 'debug'")
    fun observeRealRewards(day: String): Flow<Int>

    @Query("SELECT EXISTS(SELECT 1 FROM rewarded_commit WHERE day = :day AND repo != 'debug')")
    suspend fun hasRealRewardToday(day: String): Boolean

    @Query("SELECT DISTINCT day FROM rewarded_commit WHERE repo != 'debug' ORDER BY day DESC")
    fun observeRewardDays(): Flow<List<String>>

    @Query("SELECT repository FROM discovered_commit ORDER BY COALESCE(committerTimeMillis, observedAt) DESC LIMIT 1")
    suspend fun latestRepository(): String?

    @Query("SELECT * FROM discovered_commit ORDER BY observedAt DESC")
    fun observeDiscoveredCommits(): Flow<List<DiscoveredCommitEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveDiscoveredCommit(commit: DiscoveredCommitEntity)

    @Query("DELETE FROM discovered_commit WHERE observedAt < :beforeMillis")
    suspend fun deleteOldDiscoveredCommits(beforeMillis: Long)

    @Query("DELETE FROM discovered_commit")
    suspend fun clearDiscoveredCommits()
}

@Database(
    entities = [BlockedAppEntity::class, RewardedCommitEntity::class, DayLedgerEntity::class, DiscoveredCommitEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class KunmitDatabase : RoomDatabase() {
    abstract fun dao(): KunmitDao

    companion object {
        @Volatile private var instance: KunmitDatabase? = null
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE IF NOT EXISTS `discovered_commit` (
                    `sha` TEXT NOT NULL, `repository` TEXT NOT NULL, `branch` TEXT NOT NULL,
                    `message` TEXT NOT NULL, `authorLogin` TEXT, `committerTimeMillis` INTEGER,
                    `rewardStatus` TEXT NOT NULL, `observedAt` INTEGER NOT NULL,
                    PRIMARY KEY(`sha`))""".trimIndent())
            }
        }

        fun get(context: Context): KunmitDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                KunmitDatabase::class.java,
                "kunmit.db",
            ).addMigrations(MIGRATION_1_2).build().also { instance = it }
        }
    }
}
