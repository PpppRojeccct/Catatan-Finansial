package com.catatanfinansial.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

private val BudgetGreen = Color(0xFF087F5B)
private val BudgetRed = Color(0xFFE05252)
private val BudgetOrange = Color(0xFFFFA726)

@Composable
fun BudgetScreen(
database: AppDatabase,
transactions: List<Transaction>
) {

val context = LocalContext.current

val calendar = Calendar.getInstance()

var selectedMonth by remember {
    mutableIntStateOf(calendar.get(Calendar.MONTH) + 1)
}

var selectedYear by remember {
    mutableIntStateOf(calendar.get(Calendar.YEAR))
}

val budgets by database.budgetDao()
    .getBudgets(selectedMonth, selectedYear)
    .collectAsState(initial = emptyList())

val scope = rememberCoroutineScope()

var showDialog by remember {
    mutableStateOf(false)
}

var selectedCategory by remember {
    mutableStateOf("Makanan")
}

var amountText by remember {
    mutableStateOf("")
}

var editingBudget by remember {
    mutableStateOf<Budget?>(null)
}

val categories = listOf(
    "Makanan",
    "Transportasi",
    "Belanja",
    "Tagihan",
    "Kesehatan",
    "Hiburan",
    "Pendidikan",
    "Lainnya"
)

val formatter = NumberFormat.getCurrencyInstance(
    Locale("id", "ID")
)

fun expenseForCategory(category: String): Long {

    return transactions
        .filter {
            !it.income &&
            it.category == category
        }
        .filter {

            val date = Calendar.getInstance().apply {
                timeInMillis = it.timestamp
            }

            date.get(Calendar.MONTH) + 1 == selectedMonth &&
            date.get(Calendar.YEAR) == selectedYear
        }
        .sumOf { it.amount }
}

val totalBudget = budgets.sumOf { it.amount }

val totalExpense = budgets.sumOf {
    expenseForCategory(it.category)
}

val remaining = totalBudget - totalExpense

LazyColumn(
    modifier = Modifier
        .fillMaxSize()
        .background(Color(0xFFF4F8F6))
        .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(15.dp)
) {

    item {

        Text(
            "Anggaran Keuangan",
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Atur dan pantau pengeluaran bulananmu.",
            fontSize = 13.sp,
            color = Color.Gray
        )
    }

    item {

        Card(
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            )
        ) {

            Column(
                Modifier.padding(18.dp)
            ) {

                Text(
                    "Periode Anggaran",
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(12.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {

                    Button(
                        onClick = {

                            val date = Calendar.getInstance().apply {
                                set(
                                    selectedYear,
                                    selectedMonth - 2,
                                    1
                                )
                            }

                            selectedMonth =
                                date.get(Calendar.MONTH) + 1

                            selectedYear =
                                date.get(Calendar.YEAR)
                        }
                    ) {
                        Text("‹")
                    }

                    Text(
                        "${monthNameBudget(selectedMonth)} $selectedYear",
                        modifier = Modifier
                            .weight(1f)
                            .padding(top = 13.dp)
                    )

                    Button(
                        onClick = {

                            val date = Calendar.getInstance().apply {
                                set(
                                    selectedYear,
                                    selectedMonth,
                                    1
                                )
                            }

                            selectedMonth =
                                date.get(Calendar.MONTH) + 1

                            selectedYear =
                                date.get(Calendar.YEAR)
                        }
                    ) {
                        Text("›")
                    }
                }
            }
        }
    }

    item {

        BudgetSummary(
            title = "Total Anggaran",
            amount = formatter.format(totalBudget),
            color = BudgetGreen
        )

        BudgetSummary(
            title = "Total Pengeluaran",
            amount = formatter.format(totalExpense),
            color = BudgetRed
        )

        BudgetSummary(
            title = "Sisa Anggaran",
            amount = formatter.format(remaining),
            color = if (remaining >= 0) {
                BudgetGreen
            } else {
                BudgetRed
            }
        )
    }

    item {

        Button(
            onClick = {
                editingBudget = null
                selectedCategory = "Makanan"
                amountText = ""
                showDialog = true
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = BudgetGreen
            )
        ) {
            Text("+ Tambah Anggaran")
        }
    }

    item {

        Text(
            "Anggaran Berdasarkan Kategori",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
    }

    if (budgets.isEmpty()) {

        item {

            Text(
                "Belum ada anggaran. Tambahkan anggaran pertamamu.",
                color = Color.Gray
            )
        }
    }

    items(budgets.size) { index ->

        val budget = budgets[index]

        val spent = expenseForCategory(
            budget.category
        )

        val progress = if (budget.amount > 0) {
            (spent.toFloat() / budget.amount.toFloat())
                .coerceAtLeast(0f)
        } else {
            0f
        }

        val progressColor = when {
            progress >= 1f -> BudgetRed
            progress >= 0.8f -> BudgetOrange
            else -> BudgetGreen
        }

        Card(
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            )
        ) {

            Column(
                Modifier.padding(16.dp)
            ) {

                Text(
                    budget.category,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    "${formatter.format(spent)} / ${formatter.format(budget.amount)}",
                    fontSize = 13.sp
                )

                Spacer(Modifier.height(10.dp))

                LinearProgressIndicator(
                    progress = {
                        progress.coerceIn(0f, 1f)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(9.dp),
                    color = progressColor,
                    trackColor = Color(0xFFEEEEEE)
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    when {
                        progress >= 1f ->
                            "Anggaran telah habis!"

                        progress >= 0.8f ->
                            "Peringatan: Anggaran mencapai 80%."

                        else ->
                            "Sisa: ${formatter.format(budget.amount - spent)}"
                    },
                    color = progressColor,
                    fontSize = 12.sp
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {

                    TextButton(
                        onClick = {

                            editingBudget = budget
                            selectedCategory = budget.category
                            amountText = budget.amount.toString()
                            showDialog = true
                        }
                    ) {
                        Text("Edit")
                    }

                    TextButton(
                        onClick = {
                            scope.launch {
                                database.budgetDao().delete(budget)
                            }
                        }
                    ) {
                        Text(
                            "Hapus",
                            color = BudgetRed
                        )
                    }
                }
            }
        }
    }
}

if (showDialog) {

    AlertDialog(
        onDismissRequest = {
            showDialog = false
        },
        title = {
            Text(
                if (editingBudget == null) {
                    "Tambah Anggaran"
                } else {
                    "Edit Anggaran"
                }
            )
        },
        text = {

            Column {

                Text("Kategori")

                var expanded by remember {
                    mutableStateOf(false)
                }

                Box {

                    OutlinedButton(
                        onClick = {
                            expanded = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(selectedCategory)
                    }

                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = {
                            expanded = false
                        }
                    ) {

                        categories.forEach { category ->

                            DropdownMenuItem(
                                text = {
                                    Text(category)
                                },
                                onClick = {
                                    selectedCategory = category
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it.filter(Char::isDigit)
                    },
                    label = {
                        Text("Jumlah anggaran (Rupiah)")
                    }
                )
            }
        },
        confirmButton = {

            TextButton(
                onClick = {

                    val amount = amountText.toLongOrNull()

                    if (amount != null && amount > 0) {

                        scope.launch {

                            val existing = database.budgetDao()
                                .getBudget(
                                    selectedCategory,
                                    selectedMonth,
                                    selectedYear
                                )

                            if (
                                editingBudget != null &&
                                editingBudget?.category == selectedCategory
                            ) {

                                database.budgetDao().update(
                                    editingBudget!!.copy(
                                        category = selectedCategory,
                                        amount = amount
                                    )
                                )

                            } else if (existing != null) {

                                database.budgetDao().update(
                                    existing.copy(
                                        amount = amount
                                    )
                                )

                            } else {

                                database.budgetDao().insert(
                                    Budget(
                                        category = selectedCategory,
                                        amount = amount,
                                        month = selectedMonth,
                                        year = selectedYear
                                    )
                                )
                            }
                        }

                        showDialog = false
                    }
                }
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {

            TextButton(
                onClick = {
                    showDialog = false
                }
            ) {
                Text("Batal")
            }
        }
    )
}

}

@Composable
private fun BudgetSummary(
title: String,
amount: String,
color: Color
) {

Card(
    modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 5.dp),
    colors = CardDefaults.cardColors(
        containerColor = Color.White
    )
) {

    Column(
        Modifier.padding(16.dp)
    ) {

        Text(
            title,
            color = Color.Gray,
            fontSize = 12.sp
        )

        Spacer(Modifier.height(6.dp))

        Text(
            amount,
            color = color,
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp
        )
    }
}

}

private fun monthNameBudget(month: Int): String {

return listOf(
    "Januari",
    "Februari",
    "Maret",
    "April",
    "Mei",
    "Juni",
    "Juli",
    "Agustus",
    "September",
    "Oktober",
    "November",
    "Desember"
)[month - 1]

}
