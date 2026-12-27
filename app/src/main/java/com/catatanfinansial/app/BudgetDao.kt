package com.catatanfinansial.app

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Update
import androidx.room.Delete
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BudgetDao {

@Insert
suspend fun insert(budget: Budget)

@Update
suspend fun update(budget: Budget)

@Delete
suspend fun delete(budget: Budget)

@Query(
    """
    SELECT * FROM budgets
    WHERE month = :month AND year = :year
    ORDER BY category ASC
    """
)
fun getBudgets(
    month: Int,
    year: Int
): Flow<List<Budget>>

@Query(
    """
    SELECT * FROM budgets
    WHERE category = :category
    AND month = :month
    AND year = :year
    LIMIT 1
    """
)
suspend fun getBudget(
    category: String,
    month: Int,
    year: Int
): Budget?

@Query("SELECT * FROM budgets ORDER BY year DESC, month DESC")
fun getAllBudgets(): Flow<List<Budget>>

}
