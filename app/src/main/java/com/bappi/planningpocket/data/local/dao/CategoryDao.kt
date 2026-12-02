package com.bappi.planningpocket.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.bappi.planningpocket.data.local.entity.CategoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {

    /** IGNORE: re-inserting the default categories on every launch is harmless. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnoringExisting(categories: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(category: CategoryEntity)

    @Update
    suspend fun update(category: CategoryEntity): Int

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteById(id: String): Int

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getById(id: String): CategoryEntity?

    /** [type] is the enum NAME ("INCOME" / "EXPENSE"). */
    @Query("SELECT * FROM categories WHERE type = :type ORDER BY sortOrder ASC, createdAt ASC")
    fun observeByType(type: String): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY type ASC, sortOrder ASC, createdAt ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    /** Case-insensitive duplicate check inside one type. Pass the category's own id as [excludeId] when renaming. */
    @Query(
        """
        SELECT COUNT(*) FROM categories
        WHERE type = :type AND LOWER(name) = LOWER(:name) AND id != :excludeId
        """
    )
    suspend fun countWithName(type: String, name: String, excludeId: String): Int

    @Query("SELECT MAX(sortOrder) FROM categories WHERE type = :type")
    suspend fun maxSortOrder(type: String): Int?

    @Query("SELECT COUNT(*) FROM transactions WHERE categoryId = :categoryId")
    suspend fun countTransactionsUsing(categoryId: String): Int
}
