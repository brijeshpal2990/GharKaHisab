package com.gharkahisab.app.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "services",
    indices = [Index("isArchived"), Index("sortOrder")]
)
data class ServiceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val subtitle: String = "",
    val iconKey: String = "milk",
    val engine: String = "QUANTITY", // QUANTITY | MONTHLY | ON_DEMAND
    val billingCycleType: String = "ON_PAYMENT", // ON_PAYMENT | MONTH_END | CUSTOM_DAY
    val customCycleDay: Int = 1,
    val defaultQty: Double = 1.0,
    val unitLabel: String = "unit",
    val scheduleMask: Int = 127, // bit 0=Mon .. bit 6=Sun
    val alternateDays: Boolean = false,
    val freeLeavesPerMonth: Int = 0,
    val deductionBasis: String = "CALENDAR_DAYS", // CALENDAR_DAYS | FIXED_30
    val weekendRateOverride: Double? = null,
    val vendorName: String = "",
    val vendorPhone: String = "", // Call-only (ACTION_DIAL) — NO SMS / NO UPI ID
    val activeCycleStartDate: String, // ISO YYYY-MM-DD
    val carryForwardAmount: Double = 0.0, // + = due carried over, - = advance credit
    val pinnedToWidget: Boolean = false,
    val isArchived: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "rate_history",
    foreignKeys = [ForeignKey(entity = ServiceEntity::class, parentColumns = ["id"], childColumns = ["serviceId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["serviceId", "effectiveFrom"])]
)
data class RateHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val serviceId: String,
    val effectiveFrom: String, // ISO YYYY-MM-DD
    val rate: Double
)

@Entity(
    tableName = "service_pauses",
    indices = [Index("serviceId")]
)
data class ServicePauseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val serviceId: String, // "__GLOBAL__" for Household Holiday Mode
    val startDate: String,
    val endDate: String,
    val reason: String = ""
)

@Entity(
    tableName = "daily_logs",
    foreignKeys = [ForeignKey(entity = ServiceEntity::class, parentColumns = ["id"], childColumns = ["serviceId"], onDelete = ForeignKey.CASCADE)],
    indices = [
        Index(value = ["serviceId", "logDate"], unique = true),
        Index(value = ["settledCycleId"]),
        Index(value = ["logDate"])
    ]
)
data class DailyLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val serviceId: String,
    val logDate: String, // ISO YYYY-MM-DD
    val status: String, // DELIVERED | MISSED | HOLIDAY | SKIPPED
    val quantity: Double = 1.0,
    val unitRateSnapshot: Double? = null,
    val reasonTag: String = "",
    val note: String = "",
    val proofPhotoPath: String? = null,
    val settledCycleId: String? = null, // non-null = locked read-only inside settled_cycles
    val isAutoLogged: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "settled_cycles",
    foreignKeys = [ForeignKey(entity = ServiceEntity::class, parentColumns = ["id"], childColumns = ["serviceId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("serviceId"), Index("settledAt")]
)
data class SettledCycleEntity(
    @PrimaryKey val id: String,
    val serviceId: String,
    val startDate: String,
    val endDate: String,
    val totalCalculated: Double,
    val carryForwardIn: Double = 0.0,
    val amountPaid: Double,
    val carryForwardOut: Double = 0.0,
    val paymentMode: String, // CASH | UPI | BANK | OTHERS
    val customPaymentMode: String = "",
    val paymentNote: String = "",
    val proofPhotoPath: String? = null,
    val rateSplitSummary: String = "",
    val dayCountDelivered: Int = 0,
    val dayCountMissed: Int = 0,
    val settledAt: Long = System.currentTimeMillis()
)

@Dao
interface GharKaHisabDao {
    // Services — deterministic ORDER BY so LazyColumn never jumps!
    @Query("SELECT * FROM services WHERE isArchived = 0 ORDER BY sortOrder ASC, createdAt ASC, id ASC")
    fun observeActiveServices(): Flow<List<ServiceEntity>>

    @Query("SELECT * FROM services WHERE isArchived = 0 ORDER BY sortOrder ASC, createdAt ASC, id ASC")
    suspend fun getActiveServicesOnce(): List<ServiceEntity>

    @Query("SELECT * FROM services ORDER BY isArchived ASC, sortOrder ASC, id ASC")
    suspend fun getAllServicesOnce(): List<ServiceEntity>

    @Query("SELECT * FROM services WHERE id = :id LIMIT 1")
    suspend fun getServiceById(id: String): ServiceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertService(service: ServiceEntity)

    @Query("UPDATE services SET isArchived = :archived WHERE id = :id")
    suspend fun setArchived(id: String, archived: Boolean)

    @Query("UPDATE services SET activeCycleStartDate = :newStart, carryForwardAmount = :carry WHERE id = :id")
    suspend fun updateCycleAnchor(id: String, newStart: String, carry: Double)

    @Query("UPDATE services SET pinnedToWidget = :pinned WHERE id = :id")
    suspend fun setPinnedToWidget(id: String, pinned: Boolean)

    // Rate history
    @Query("SELECT * FROM rate_history ORDER BY serviceId ASC, effectiveFrom ASC")
    fun observeAllRates(): Flow<List<RateHistoryEntity>>

    @Query("SELECT * FROM rate_history WHERE serviceId = :serviceId ORDER BY effectiveFrom ASC")
    suspend fun getRatesForServiceOnce(serviceId: String): List<RateHistoryEntity>

    @Query("SELECT * FROM rate_history ORDER BY effectiveFrom ASC")
    suspend fun getAllRatesOnce(): List<RateHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRate(rate: RateHistoryEntity)

    @Query("DELETE FROM rate_history WHERE id = :id")
    suspend fun deleteRate(id: Long)

    // Pauses & Holiday mode
    @Query("SELECT * FROM service_pauses ORDER BY startDate DESC")
    fun observePauses(): Flow<List<ServicePauseEntity>>

    @Query("SELECT * FROM service_pauses ORDER BY startDate DESC")
    suspend fun getAllPausesOnce(): List<ServicePauseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPause(pause: ServicePauseEntity)

    @Query("DELETE FROM service_pauses WHERE id = :id")
    suspend fun deletePause(id: Long)

    // Daily logs (unique per serviceId + logDate)
    @Query("SELECT * FROM daily_logs ORDER BY logDate ASC, serviceId ASC")
    fun observeAllLogs(): Flow<List<DailyLogEntity>>

    @Query("SELECT * FROM daily_logs ORDER BY logDate ASC, serviceId ASC")
    suspend fun getAllLogsOnce(): List<DailyLogEntity>

    @Query("SELECT * FROM daily_logs WHERE serviceId = :serviceId AND logDate = :date LIMIT 1")
    suspend fun getLog(serviceId: String, date: String): DailyLogEntity?

    @Query("SELECT * FROM daily_logs WHERE serviceId = :serviceId AND logDate >= :from AND logDate <= :to ORDER BY logDate ASC")
    suspend fun getLogsInRange(serviceId: String, from: String, to: String): List<DailyLogEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLogIgnore(log: DailyLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(log: DailyLogEntity): Long

    @Query("UPDATE daily_logs SET settledCycleId = :cycleId WHERE serviceId = :serviceId AND logDate >= :from AND logDate <= :to AND settledCycleId IS NULL")
    suspend fun lockLogsForCycle(serviceId: String, from: String, to: String, cycleId: String)

    @Query("UPDATE daily_logs SET settledCycleId = NULL WHERE settledCycleId = :cycleId")
    suspend fun unlockLogsForCycle(cycleId: String)

    @Query("DELETE FROM daily_logs WHERE serviceId = :serviceId AND logDate = :date AND settledCycleId IS NULL")
    suspend fun deleteOpenLog(serviceId: String, date: String)

    // Settled cycles (immutable archive)
    @Query("SELECT * FROM settled_cycles ORDER BY settledAt DESC")
    fun observeSettledCycles(): Flow<List<SettledCycleEntity>>

    @Query("SELECT * FROM settled_cycles ORDER BY settledAt DESC")
    suspend fun getAllSettledCyclesOnce(): List<SettledCycleEntity>

    @Query("SELECT * FROM settled_cycles WHERE serviceId = :serviceId ORDER BY settledAt DESC LIMIT 1")
    suspend fun getLatestSettledCycle(serviceId: String): SettledCycleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSettledCycle(cycle: SettledCycleEntity)

    @Query("DELETE FROM settled_cycles WHERE id = :id")
    suspend fun deleteSettledCycle(id: String)

    @Query("DELETE FROM daily_logs")
    suspend fun deleteAllLogs()

    @Query("DELETE FROM settled_cycles")
    suspend fun deleteAllSettledCycles()

    @Query("DELETE FROM service_pauses")
    suspend fun deleteAllPauses()

    @Query("DELETE FROM rate_history")
    suspend fun deleteAllRates()

    @Query("DELETE FROM services")
    suspend fun deleteAllServices()
}

@Database(
    entities = [
        ServiceEntity::class,
        RateHistoryEntity::class,
        ServicePauseEntity::class,
        DailyLogEntity::class,
        SettledCycleEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class GharKaHisabDatabase : RoomDatabase() {
    abstract fun dao(): GharKaHisabDao

    companion object {
        @Volatile
        private var instance: GharKaHisabDatabase? = null

        fun get(context: Context): GharKaHisabDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    GharKaHisabDatabase::class.java,
                    "gharkahisab.db"
                ).build().also { instance = it }
            }
    }
}
