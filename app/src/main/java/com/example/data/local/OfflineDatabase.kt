package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.data.model.AppLanguage
import com.example.data.model.TextSizeOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// --- ROOM ENTITIES FOR OFFLINE VERIFIED NGOS, SAVED NGOS & RECEIPTS ---

@Entity(tableName = "saved_ngos_offline")
data class SavedNgoEntity(
    @PrimaryKey val ngoId: String,
    val name: String,
    val city: String,
    val state: String,
    val primaryCause: String,
    val trustScore: Long,
    val verifiedBadge: Boolean,
    val registrationNumber: String,
    val phone: String,
    val savedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "cached_receipts_offline")
data class CachedReceiptEntity(
    @PrimaryKey val receiptNumber: String,
    val donationId: String,
    val ngoName: String,
    val ngoCity: String,
    val donorDisplayName: String,
    val amountInr: Long,
    val currency: String,
    val frequency: String,
    val paymentMethod: String,
    val donationType: String,
    val goodsDetails: String,
    val tax80GEligible: Boolean,
    val status: String,
    val whereMoneyWentSummary: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Dao
interface SavedNgoDao {
    @Query("SELECT * FROM saved_ngos_offline ORDER BY savedAtMillis DESC")
    fun observeAllSavedNgos(): Flow<List<SavedNgoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedNgo(entity: SavedNgoEntity)

    @Query("DELETE FROM saved_ngos_offline WHERE ngoId = :ngoId")
    suspend fun deleteSavedNgo(ngoId: String)

    @Query("DELETE FROM saved_ngos_offline")
    suspend fun clearAll()
}

@Dao
interface CachedReceiptDao {
    @Query("SELECT * FROM cached_receipts_offline ORDER BY createdAtMillis DESC")
    fun observeAllReceipts(): Flow<List<CachedReceiptEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReceipt(entity: CachedReceiptEntity)

    @Query("DELETE FROM cached_receipts_offline")
    suspend fun clearAll()
}

@Database(
    entities = [
        VerifiedNgoEntity::class,
        SavedNgoEntity::class,
        CachedReceiptEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(NgoStringListConverter::class)
abstract class OfflineDatabase : RoomDatabase() {
    abstract fun verifiedNgoDao(): VerifiedNgoDao
    abstract fun savedNgoDao(): SavedNgoDao
    abstract fun cachedReceiptDao(): CachedReceiptDao

    companion object {
        @Volatile
        private var INSTANCE: OfflineDatabase? = null

        fun getInstance(context: Context): OfflineDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    OfflineDatabase::class.java,
                    "ngo_connect_offline.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

// --- DATASTORE PREFERENCES FOR ACCESSIBILITY, LANGUAGE & OFFLINE SETTINGS ---

private val Context.appDataStore by preferencesDataStore(name = "ngo_connect_prefs")

data class LocalAppPreferences(
    val languageCode: String = AppLanguage.ENGLISH.code,
    val languageChosen: Boolean = false,
    val textSizeKey: String = TextSizeOption.NORMAL.key,
    val darkMode: Boolean = false,
    val offlineModeEnabled: Boolean = false,
    val stayLoggedIn: Boolean = true,
    val recentlyViewedNgoIds: List<String> = emptyList()
)

class PreferencesManager(private val context: Context) {

    private object Keys {
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val LANGUAGE_CHOSEN = booleanPreferencesKey("language_chosen")
        val TEXT_SIZE = stringPreferencesKey("text_size")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val OFFLINE_MODE = booleanPreferencesKey("offline_mode")
        val STAY_LOGGED_IN = booleanPreferencesKey("stay_logged_in")
        val RECENTLY_VIEWED = stringPreferencesKey("recently_viewed_ngos")
    }

    val preferencesFlow: Flow<LocalAppPreferences> = context.appDataStore.data.map { prefs ->
        val recentRaw = prefs[Keys.RECENTLY_VIEWED].orEmpty()
        LocalAppPreferences(
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: AppLanguage.ENGLISH.code,
            languageChosen = prefs[Keys.LANGUAGE_CHOSEN] ?: false,
            textSizeKey = prefs[Keys.TEXT_SIZE] ?: TextSizeOption.NORMAL.key,
            darkMode = prefs[Keys.DARK_MODE] ?: false,
            offlineModeEnabled = prefs[Keys.OFFLINE_MODE] ?: false,
            stayLoggedIn = prefs[Keys.STAY_LOGGED_IN] ?: true,
            recentlyViewedNgoIds = recentRaw.split(",").filter { it.isNotBlank() }
        )
    }

    suspend fun setLanguage(code: String) {
        context.appDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE_CODE] = code
            prefs[Keys.LANGUAGE_CHOSEN] = true
        }
    }

    suspend fun setTextSize(key: String) {
        context.appDataStore.edit { prefs ->
            prefs[Keys.TEXT_SIZE] = key
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.appDataStore.edit { prefs ->
            prefs[Keys.DARK_MODE] = enabled
        }
    }

    suspend fun setOfflineMode(enabled: Boolean) {
        context.appDataStore.edit { prefs ->
            prefs[Keys.OFFLINE_MODE] = enabled
        }
    }

    suspend fun setStayLoggedIn(enabled: Boolean) {
        context.appDataStore.edit { prefs ->
            prefs[Keys.STAY_LOGGED_IN] = enabled
        }
    }

    suspend fun recordRecentlyViewed(ngoId: String) {
        context.appDataStore.edit { prefs ->
            val current = prefs[Keys.RECENTLY_VIEWED].orEmpty()
                .split(",")
                .filter { it.isNotBlank() && it != ngoId }
            val updated = (listOf(ngoId) + current).take(6)
            prefs[Keys.RECENTLY_VIEWED] = updated.joinToString(",")
        }
    }

    suspend fun clearAll() {
        context.appDataStore.edit { it.clear() }
    }
}
