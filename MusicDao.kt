package de.myhub.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MusicDao {
    @Query("SELECT * FROM songs")
    fun observeSongs(): Flow<List<SongEntity>>

    @Query("SELECT * FROM playlists ORDER BY createdAt")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlist_songs")
    fun observeRefs(): Flow<List<PlaylistSongEntity>>

    @Query("SELECT * FROM songs WHERE uri = :uri LIMIT 1")
    suspend fun findSongByUri(uri: String): SongEntity?

    @Insert
    suspend fun insertSong(song: SongEntity): Long

    @Query("UPDATE songs SET favorite = :fav WHERE id = :id")
    suspend fun setFavorite(id: Long, fav: Boolean)

    @Query("UPDATE songs SET lastPlayedAt = :time WHERE id = :id")
    suspend fun markPlayed(id: Long, time: Long)

    @Query("DELETE FROM songs WHERE id = :id")
    suspend fun deleteSong(id: Long)

    @Query("DELETE FROM playlist_songs WHERE songId = :songId")
    suspend fun deleteRefsForSong(songId: Long)

    @Insert
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :id")
    suspend fun deleteRefsForPlaylist(id: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertRef(ref: PlaylistSongEntity)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId AND songId = :songId")
    suspend fun deleteRef(playlistId: Long, songId: Long)
}
