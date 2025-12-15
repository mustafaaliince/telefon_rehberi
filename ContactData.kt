package com.example.telefonrehberi

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "contacts")
data class Contact(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String,
    val phoneNumber: String,
    val isFavorite: Boolean = false // YENİ: Favori durumu
)

@Dao
interface ContactDao {
    // İsme göre sıralı getir
    @Query("SELECT * FROM contacts ORDER BY name ASC")
    fun getAllContacts(): Flow<List<Contact>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertContact(contact: Contact)

    @Delete
    suspend fun deleteContact(contact: Contact)

    // YENİ: Kişiyi güncelle (Favori durumu değiştiğinde lazım)
    @Update
    suspend fun updateContact(contact: Contact)
}

// Veritabanı versiyonunu 1'den 2'ye çıkarmadık, uygulamayı silip yükleyeceğin için sorun yok.
@Database(entities = [Contact::class], version = 1, exportSchema = false)
abstract class ContactDatabase : RoomDatabase() {
    abstract fun contactDao(): ContactDao

    companion object {
        @Volatile
        private var Instance: ContactDatabase? = null

        fun getDatabase(context: Context): ContactDatabase {
            return Instance ?: synchronized(this) {
                Room.databaseBuilder(context, ContactDatabase::class.java, "contact_database")
                    .build()
                    .also { Instance = it }
            }
        }
    }
}