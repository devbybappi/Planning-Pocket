package com.bappi.planningpocket.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.bappi.planningpocket.data.local.entity.MonthlyBudgetEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MonthlyBudgetDao {
    @Query("SELECT * FROM monthly_budgets WHERE currencyCode = :currencyCode")
    fun observe(currencyCode: String): Flow<MonthlyBudgetEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(budget: MonthlyBudgetEntity)

    @Query("DELETE FROM monthly_budgets WHERE currencyCode = :currencyCode")
    suspend fun delete(currencyCode: String)
}
