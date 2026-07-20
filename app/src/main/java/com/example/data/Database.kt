package com.example.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "local_user")
data class LocalUserProfile(
    @PrimaryKey val id: Int = 1,
    val name: String = "",
    val age: Int = 23,
    val bio: String = "",
    val selfieVerified: Boolean = false,
    val idVerified: Boolean = false,
    val bioVerified: Boolean = false,
    val selfiePoseChecked: String = "",
    val idDocType: String = "",
    val bioTrustRating: Int = 0,
    val selfieUri: String = "",
    val registrationCompleted: Boolean = false,
    val premiumActive: Boolean = false
)

@Entity(tableName = "discovery_profiles")
data class DiscoveryProfile(
    @PrimaryKey val id: String,
    val name: String,
    val age: Int,
    val bio: String,
    val imageResName: String,
    val selfieVerified: Boolean,
    val idVerified: Boolean,
    val bioVerified: Boolean,
    val selfieMatchPct: Double,
    val idMatchPct: Double,
    val bioScanStatus: String,
    val distanceKm: Int,
    val matched: Boolean,
    val swiped: Boolean,
    val liked: Boolean
)

@Entity(tableName = "chat_messages")
data class ChatMessage(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val senderId: String,
    val receiverId: String,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isSystemMessage: Boolean = false,
    val warningLevel: String = "None" // None, Safe, Caution
)

@Dao
interface DatingDao {
    @Query("SELECT * FROM local_user WHERE id = 1 LIMIT 1")
    fun getLocalProfile(): Flow<LocalUserProfile?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLocalProfile(profile: LocalUserProfile)

    @Query("SELECT * FROM discovery_profiles WHERE swiped = 0")
    fun getUnswipedProfiles(): Flow<List<DiscoveryProfile>>

    @Query("SELECT * FROM discovery_profiles WHERE matched = 1")
    fun getMatchedProfiles(): Flow<List<DiscoveryProfile>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDiscoveryProfiles(profiles: List<DiscoveryProfile>)

    @Update
    suspend fun updateDiscoveryProfile(profile: DiscoveryProfile)

    @Query("SELECT COUNT(*) FROM discovery_profiles")
    suspend fun getProfilesCount(): Int

    @Query("SELECT * FROM chat_messages WHERE (senderId = :myId AND receiverId = :partnerId) OR (senderId = :partnerId AND receiverId = :myId) ORDER BY timestamp ASC")
    fun getChatsWithPartner(myId: String = "self", partnerId: String): Flow<List<ChatMessage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessage)
}

@Database(
    entities = [LocalUserProfile::class, DiscoveryProfile::class, ChatMessage::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun datingDao(): DatingDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "veridate_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
