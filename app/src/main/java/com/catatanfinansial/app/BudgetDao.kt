package com.catatanfinansial.app

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Update
import androidx.room.Delete
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BudgetDao {

// Menambahkan anggaran
@Insert
suspend fun insert(budget: Budget)

// Memperbarui anggaran
@Update
suspend fun update(budget: Budget)

// Menghapus anggaran
@Delete
suspend fun delete(budget: Budget)

// Mengambil anggaran berdasarkan bulan dan tahun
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

// Mengambil anggaran berdasarkan kategori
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

// Mengambil seluruh anggaran
@Query(
    """
    SELECT * FROM budgets
    ORDER BY year DESC, month DESC
    """
)
fun getAllBudgets(): Flow<List<Budget>>

}
