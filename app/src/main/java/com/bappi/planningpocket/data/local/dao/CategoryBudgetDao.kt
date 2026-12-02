package com.bappi.planningpocket.data.local.dao

import androidx.room.*
import com.bappi.planningpocket.data.local.entity.CategoryBudgetEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryBudgetDao {
    @Query("SELECT * FROM category_budgets ORDER BY categoryId, currencyCode")
    fun observeAll(): Flow<List<CategoryBudgetEntity>>
    @Upsert suspend fun save(budget: CategoryBudgetEntity)
    @Query("DELETE FROM category_budgets WHERE id = :id")
    suspend fun delete(id: String)
}
