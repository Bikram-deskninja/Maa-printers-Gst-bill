package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface InvoiceDao {
    @Query("SELECT * FROM saved_invoices ORDER BY updatedAt DESC, id DESC")
    fun observeAll(): Flow<List<SavedInvoiceEntity>>

    @Query("SELECT * FROM saved_invoices ORDER BY updatedAt DESC, id DESC")
    suspend fun getAllOnce(): List<SavedInvoiceEntity>

    @Query("SELECT * FROM saved_invoices WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SavedInvoiceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(invoice: SavedInvoiceEntity): Long

    @Query("DELETE FROM saved_invoices WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM saved_invoices")
    suspend fun deleteAll()
}

@Dao
interface CustomerDao {
    @Query("SELECT * FROM saved_customers ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<SavedCustomerEntity>>

    @Query("SELECT * FROM saved_customers ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAllOnce(): List<SavedCustomerEntity>

    @Query("SELECT * FROM saved_customers WHERE LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun findByName(name: String): SavedCustomerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(customer: SavedCustomerEntity): Long

    @Query("DELETE FROM saved_customers WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM saved_customers")
    suspend fun deleteAll()
}

@Dao
interface SettingsDao {
    @Query("SELECT * FROM seller_settings WHERE id = 1 LIMIT 1")
    fun observe(): Flow<SellerSettingsEntity?>

    @Query("SELECT * FROM seller_settings WHERE id = 1 LIMIT 1")
    suspend fun getOnce(): SellerSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: SellerSettingsEntity)
}

@Database(
    entities = [
        SavedInvoiceEntity::class,
        SavedCustomerEntity::class,
        SellerSettingsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun invoiceDao(): InvoiceDao
    abstract fun customerDao(): CustomerDao
    abstract fun settingsDao(): SettingsDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "mpp_gst_billing.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
