package com.bappi.planningpocket.data.local.dao

import androidx.room.*
import com.bappi.planningpocket.data.local.entity.NoteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY updatedAt DESC, id")
    fun observeAll(): Flow<List<NoteEntity>>
    @Insert
    suspend fun insert(note: NoteEntity)
    @Query("UPDATE notes SET title=:title, body=:body, updatedAt=:now WHERE id=:id")
    suspend fun edit(id: String, title: String, body: String, now: Long): Int
    @Query("DELETE FROM notes WHERE id=:id")
    suspend fun delete(id: String)
}
