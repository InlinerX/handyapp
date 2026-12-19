package de.myhub.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LinkDao {
    @Query("SELECT * FROM links")
    fun observeAll(): Flow<List<LinkEntity>>

    @Query("SELECT * FROM links WHERE url = :url LIMIT 1")
    suspend fun findByUrl(url: String): LinkEntity?

    @Insert
    suspend fun insert(link: LinkEntity): Long

    @Update
    suspend fun update(link: LinkEntity)

    @Delete
    suspend fun delete(link: LinkEntity)
}
