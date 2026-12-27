package com.catatanfinansial.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val FinanceGreen = Color(0xFF087F5B)
private val IncomeGreen = Color(0xFF20B879)
private val ExpenseRed = Color(0xFFE05252)
private val FinanceBlue = Color(0xFF4385E8)

@Composable
fun DashboardStatsScreen(
transactions: List<Transaction>
) {

val calendar = remember {
    Calendar.getInstance()
}

var selectedMonth by remember {
    mutableIntStateOf(calendar.get(Calendar.MONTH))
}

var selectedYear by remember {
    mutableIntStateOf(calendar.get(Calendar.YEAR))
}

var selectedDate by remember {
    mutableStateOf(
        Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
    )
}

var currentTime by remember {
    mutableLongStateOf(System.currentTimeMillis())
}

LaunchedEffect(Unit) {
    while (true) {
        currentTime = System.currentTimeMillis()
        delay(1000)
    }
}

val monthCalendar = Calendar.getInstance().apply {
    set(Calendar.YEAR, selectedYear)
    set(Calendar.MONTH, selectedMonth)
    set(Calendar.DAY_OF_MONTH, 1)
}

val daysInMonth = monthCalendar.getActualMaximum(
    Calendar.DAY_OF_MONTH
)

val firstDay = (
    monthCalendar.get(Calendar.DAY_OF_WEEK) + 5
) % 7

val monthTransactions = transactions.filter {

    val date = Calendar.getInstance().apply {
        timeInMillis = it.timestamp
    }

    date.get(Calendar.MONTH) == selectedMonth &&
    date.get(Calendar.YEAR) == selectedYear
}

val totalIncome = monthTransactions
    .filter { it.income }
    .sumOf { it.amount }

val totalExpense = monthTransactions
    .filter { !it.income }
    .sumOf { it.amount }

val balance = totalIncome - totalExpense

val selectedTransactions = monthTransactions.filter {

    val date = Calendar.getInstance().apply {
        timeInMillis = it.timestamp
    }

    date.get(Calendar.DAY_OF_MONTH) == selectedDate
}

val formatter = NumberFormat.getCurrencyInstance(
    Locale("id", "ID")
)

fun formatMoney(amount: Long): String {
    return formatter.format(amount)
}

fun changeMonth(amount: Int) {

    val newCalendar = Calendar.getInstance().apply {
        set(Calendar.YEAR, selectedYear)
        set(Calendar.MONTH, selectedMonth + amount)
    }

    selectedMonth = newCalendar.get(Calendar.MONTH)
    selectedYear = newCalendar.get(Calendar.YEAR)
    selectedDate = 1
}

LazyColumn(
    modifier = Modifier
        .fillMaxSize()
        .background(Color(0xFFF4F8F6))
        .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
) {

    item {

        Column {

            Text(
                "CATATAN FINANSIAL",
                color = FinanceGreen,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )

            Spacer(Modifier.height(5.dp))

            Text(
                SimpleDateFormat(
                    "EEEE, dd MMMM yyyy",
                    Locale("id", "ID")
                ).format(Date(currentTime)),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                SimpleDateFormat(
                    "HH:mm:ss",
                    Locale("id", "ID")
                ).format(Date(currentTime)) + " WIB",
                color = Color.Gray,
                fontSize = 13.sp
            )
        }
    }

    item {

        Text(
            "Ringkasan Keuangan",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            SummaryCard(
                title = "Uang Masuk",
                amount = formatMoney(totalIncome),
                color = IncomeGreen,
                modifier = Modifier.weight(1f)
            )

            SummaryCard(
                title = "Uang Keluar",
                amount = formatMoney(totalExpense),
                color = ExpenseRed,
                modifier = Modifier.weight(1f)
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            )
        ) {

            Column(
                Modifier.padding(18.dp)
            ) {

                Text(
                    "Selisih Keuangan Bulan Ini",
                    color = Color.Gray
                )

                Spacer(Modifier.height(8.dp))

                Text(
                    formatMoney(balance),
                    color = if (balance >= 0) {
                        FinanceGreen
                    } else {
                        ExpenseRed
                    },
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    item {

        Card(
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            )
        ) {

            Column(
                Modifier.padding(16.dp)
            ) {

                Text(
                    "Grafik Pemasukan & Pengeluaran",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )

                Spacer(Modifier.height(5.dp))

                Text(
                    "${monthName(selectedMonth)} $selectedYear",
                    color = Color.Gray,
                    fontSize = 13.sp
                )

                Spacer(Modifier.height(20.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {

                    LegendItem("Masuk", IncomeGreen)
                    LegendItem("Keluar", ExpenseRed)
                }

                Spacer(Modifier.height(20.dp))

                MonthlyBarChart(
                    transactions = monthTransactions,
                    daysInMonth = daysInMonth
                )
            }
        }
    }

    item {

        Card(
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            )
        ) {

            Column(
                Modifier.padding(16.dp)
            ) {

                Text(
                    "Kalender Keuangan",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(15.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    IconButton(
                        onClick = { changeMonth(-1) }
                    ) {
                        Icon(
                            Icons.Default.ChevronLeft,
                            contentDescription = "Bulan sebelumnya"
                        )
                    }

                    Text(
                        "${monthName(selectedMonth)} $selectedYear",
                        fontWeight = FontWeight.Bold
                    )

                    IconButton(
                        onClick = { changeMonth(1) }
                    ) {
                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = "Bulan berikutnya"
                        )
                    }
                }

                val weekdays = listOf(
                    "Sen", "Sel", "Rab", "Kam",
                    "Jum", "Sab", "Min"
                )

                Row(
                    modifier = Modifier.fillMaxWidth()
                ) {

                    weekdays.forEach {

                        Text(
                            it,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            fontSize = 11.sp,
                            color = Color.Gray
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                val totalCells = (
                    (firstDay + daysInMonth + 6) / 7
                ) * 7

                for (week in 0 until totalCells / 7) {

                    Row(
                        modifier = Modifier.fillMaxWidth()
                    ) {

                        for (column in 0..6) {

                            val day =
                                week * 7 + column - firstDay + 1

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(55.dp)
                                    .padding(2.dp)
                            ) {

                                if (day in 1..daysInMonth) {

                                    val dayTransactions =
                                        monthTransactions.filter {

                                            val date =
                                                Calendar.getInstance().apply {
                                                    timeInMillis = it.timestamp
                                                }

                                            date.get(
                                                Calendar.DAY_OF_MONTH
                                            ) == day
                                        }

                                    val hasIncome =
                                        dayTransactions.any { it.income }

                                    val hasExpense =
                                        dayTransactions.any { !it.income }

                                    val isSelected =
                                        day == selectedDate

                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                if (isSelected) {
                                                    Color(0xFFD9F2E7)
                                                } else {
                                                    Color.Transparent
                                                },
                                                RoundedCornerShape(9.dp)
                                            )
                                            .clickable {
                                                selectedDate = day
                                            },
                                        horizontalAlignment =
                                            Alignment.CenterHorizontally,
                                        verticalArrangement =
                                            Arrangement.Center
                                    ) {

                                        Text(
                                            "$day",
                                            fontWeight =
                                                if (isSelected) {
                                                    FontWeight.Bold
                                                } else {
                                                    FontWeight.Normal
                                                },
                                            color = Color.DarkGray,
                                            fontSize = 13.sp
                                        )

                                        Row(
                                            horizontalArrangement =
                                                Arrangement.Center
                                        ) {

                                            if (hasIncome) {
                                                Box(
                                                    Modifier
                                                        .padding(1.dp)
                                                        .size(5.dp)
                                                        .background(
                                                            IncomeGreen,
                                                            RoundedCornerShape(50)
                                                        )
                                                )
                                            }

                                            if (hasExpense) {
                                                Box(
                                                    Modifier
                                                        .padding(1.dp)
                                                        .size(5.dp)
                                                        .background(
                                                            ExpenseRed,
                                                            RoundedCornerShape(50)
                                                        )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    item {

        Card(
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            )
        ) {

            Column(
                Modifier.padding(16.dp)
            ) {

                Text(
                    "Transaksi ${selectedDate} ${monthName(selectedMonth)} $selectedYear",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )

                Spacer(Modifier.height(12.dp))

                if (selectedTransactions.isEmpty()) {

                    Text(
                        "Belum ada transaksi pada tanggal ini.",
                        color = Color.Gray,
                        fontSize = 13.sp
                    )

                } else {

                    selectedTransactions.forEach { transaction ->

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 9.dp),
                            horizontalArrangement =
                                Arrangement.SpaceBetween
                        ) {

                            Column(
                                modifier = Modifier.weight(1f)
                            ) {

                                Text(
                                    transaction.title,
                                    fontWeight = FontWeight.Medium
                                )

                                Text(
                                    transaction.category,
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )

                                Text(
                                    SimpleDateFormat(
                                        "HH:mm:ss",
                                        Locale("id", "ID")
                                    ).format(
                                        Date(transaction.timestamp)
                                    ),
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )
                            }

                            Text(
                                (if (transaction.income) "+" else "-") +
                                    formatMoney(transaction.amount),
                                color = if (transaction.income) {
                                    IncomeGreen
                                } else {
                                    ExpenseRed
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }

                        HorizontalDivider(
                            color = Color(0xFFEEEEEE)
                        )
                    }
                }
            }
        }
    }
}

}

@Composable
private fun SummaryCard(
title: String,
amount: String,
color: Color,
modifier: Modifier = Modifier
) {

Card(
    modifier = modifier,
    colors = CardDefaults.cardColors(
        containerColor = Color.White
    )
) {

    Column(
        Modifier.padding(13.dp)
    ) {

        Text(
            title,
            fontSize = 12.sp,
            color = Color.Gray
        )

        Spacer(Modifier.height(8.dp))

        Text(
            amount,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

}

@Composable
private fun LegendItem(
title: String,
color: Color
) {

Row(
    verticalAlignment = Alignment.CenterVertically
) {

    Box(
        Modifier
            .size(10.dp)
            .background(
                color,
                RoundedCornerShape(50)
            )
    )

    Spacer(Modifier.width(5.dp))

    Text(
        title,
        fontSize = 12.sp
    )
}

}

@Composable
private fun MonthlyBarChart(
transactions: List<Transaction>,
daysInMonth: Int
) {

val dailyData = (1..daysInMonth).map { day ->

    val dayTransactions = transactions.filter {

        val date = Calendar.getInstance().apply {
            timeInMillis = it.timestamp
        }

        date.get(Calendar.DAY_OF_MONTH) == day
    }

    val income = dayTransactions
        .filter { it.income }
        .sumOf { it.amount }

    val expense = dayTransactions
        .filter { !it.income }
        .sumOf { it.amount }

    Pair(income, expense)
}

val maximum = maxOf(
    1L,
    dailyData.maxOfOrNull {
        maxOf(it.first, it.second)
    } ?: 1L
)

Canvas(
    modifier = Modifier
        .fillMaxWidth()
        .height(190.dp)
) {

    val chartWidth = size.width
    val chartHeight = size.height - 25.dp.toPx()

    val groupWidth = chartWidth / daysInMonth
    val barWidth = (groupWidth * 0.30f).coerceAtMost(7.dp.toPx())

    for (i in dailyData.indices) {

        val data = dailyData[i]

        val center = groupWidth * i + groupWidth / 2

        val incomeHeight =
            (data.first.toFloat() / maximum.toFloat()) *
                chartHeight * 0.85f

        val expenseHeight =
            (data.second.toFloat() / maximum.toFloat()) *
                chartHeight * 0.85f

        drawLine(
            color = Color(0xFFEEEEEE),
            start = Offset(
                center,
                0f
            ),
            end = Offset(
                center,
                chartHeight
            ),
            strokeWidth = 0.5.dp.toPx()
        )

        drawRect(
            color = IncomeGreen,
            topLeft = Offset(
                center - barWidth - 1.dp.toPx(),
                chartHeight - incomeHeight
            ),
            size = androidx.compose.ui.geometry.Size(
                barWidth,
                incomeHeight
            )
        )

        drawRect(
            color = ExpenseRed,
            topLeft = Offset(
                center + 1.dp.toPx(),
                chartHeight - expenseHeight
            ),
            size = androidx.compose.ui.geometry.Size(
                barWidth,
                expenseHeight
            )
        )
    }

    drawLine(
        color = Color.LightGray,
        start = Offset(0f, chartHeight),
        end = Offset(chartWidth, chartHeight),
        strokeWidth = 1.dp.toPx()
    )
}

Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween
) {

    Text("1", fontSize = 10.sp, color = Color.Gray)

    Text(
        "Tanggal",
        fontSize = 10.sp,
        color = Color.Gray
    )

    Text(
        "$daysInMonth",
        fontSize = 10.sp,
        color = Color.Gray
    )
}

}

private fun monthName(month: Int): String {

val months = listOf(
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
)

return months[month]

}
