package com.catatanfinansial.app

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Delete
import androidx.room.Update
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

// Menambahkan transaksi
@Insert
suspend fun insert(transaction: Transaction)

// Memperbarui transaksi
@Update
suspend fun update(transaction: Transaction)

// Menghapus transaksi
@Delete
suspend fun delete(transaction: Transaction)

// Mengambil seluruh transaksi
@Query(
    "SELECT * FROM transactions ORDER BY timestamp DESC"
)
fun getAll(): Flow<List<Transaction>>

// Menghitung total pemasukan
@Query(
    "SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE income = 1"
)
fun getTotalIncome(): Flow<Long?>

// Menghitung total pengeluaran
@Query(
    "SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE income = 0"
)
fun getTotalExpense(): Flow<Long?>

// Mencari transaksi
@Query(
    """
    SELECT * FROM transactions
    WHERE title LIKE '%' || :keyword || '%'
    OR category LIKE '%' || :keyword || '%'
    ORDER BY timestamp DESC
    """
)
fun searchTransactions(
    keyword: String
): Flow<List<Transaction>>

// Mengambil transaksi berdasarkan jenis
@Query(
    """
    SELECT * FROM transactions
    WHERE income = :isIncome
    ORDER BY timestamp DESC
    """
)
fun getByType(
    isIncome: Boolean
): Flow<List<Transaction>>

// Mengambil transaksi berdasarkan kategori
@Query(
    """
    SELECT * FROM transactions
    WHERE category = :category
    ORDER BY timestamp DESC
    """
)
fun getByCategory(
    category: String
): Flow<List<Transaction>>

// Mengambil transaksi berdasarkan tanggal
@Query(
    """
    SELECT * FROM transactions
    WHERE timestamp BETWEEN :startDate AND :endDate
    ORDER BY timestamp DESC
    """
)
fun getByDateRange(
    startDate: Long,
    endDate: Long
): Flow<List<Transaction>>

}
