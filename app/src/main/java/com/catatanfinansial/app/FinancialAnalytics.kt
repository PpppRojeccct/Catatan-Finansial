package com.catatanfinansial.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

private val AnalyticsGreen = Color(0xFF087F5B)
private val AnalyticsRed = Color(0xFFE05252)

private val categoryColors = listOf(
Color(0xFF087F5B),
Color(0xFF4385E8),
Color(0xFFFFB547),
Color(0xFFE05252),
Color(0xFF9B59B6),
Color(0xFF20B879),
Color(0xFF00A8CC),
Color(0xFF795548)
)

enum class AnalyticsPeriod {
WEEKLY,
MONTHLY,
YEARLY
}

@Composable
fun FinancialAnalytics(
transactions: List<Transaction>
) {

var selectedPeriod by remember {
    mutableStateOf(AnalyticsPeriod.MONTHLY)
}

val calendar = Calendar.getInstance()

val now = System.currentTimeMillis()

val currentYear = calendar.get(Calendar.YEAR)

val filteredTransactions = transactions.filter {

    val date = Calendar.getInstance().apply {
        timeInMillis = it.timestamp
    }

    when (selectedPeriod) {

        AnalyticsPeriod.WEEKLY -> {

            val currentWeek = Calendar.getInstance().apply {
                timeInMillis = now
            }

            date.get(Calendar.YEAR) ==
                currentWeek.get(Calendar.YEAR) &&
            date.get(Calendar.WEEK_OF_YEAR) ==
                currentWeek.get(Calendar.WEEK_OF_YEAR)
        }

        AnalyticsPeriod.MONTHLY -> {

            date.get(Calendar.MONTH) ==
                calendar.get(Calendar.MONTH) &&
            date.get(Calendar.YEAR) == currentYear
        }

        AnalyticsPeriod.YEARLY -> {

            date.get(Calendar.YEAR) == currentYear
        }
    }
}

val income = filteredTransactions
    .filter { it.income }
    .sumOf { it.amount }

val expense = filteredTransactions
    .filter { !it.income }
    .sumOf { it.amount }

val balance = income - expense

val formatter = NumberFormat.getCurrencyInstance(
    Locale("id", "ID")
)

val categories = filteredTransactions
    .filter { !it.income }
    .groupBy { it.category }
    .mapValues { entry ->
        entry.value.sumOf { it.amount }
    }
    .toList()
    .sortedByDescending { it.second }

Column(
    modifier = Modifier
        .fillMaxSize()
        .background(Color(0xFFF4F8F6))
        .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
) {

    Text(
        "Analisis Keuangan",
        fontSize = 23.sp,
        fontWeight = FontWeight.Bold
    )

    Text(
        "Pantau perkembangan kondisi keuanganmu.",
        color = Color.Gray,
        fontSize = 13.sp
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {

        PeriodButton(
            "Mingguan",
            selectedPeriod == AnalyticsPeriod.WEEKLY,
            Modifier.weight(1f)
        ) {
            selectedPeriod = AnalyticsPeriod.WEEKLY
        }

        PeriodButton(
            "Bulanan",
            selectedPeriod == AnalyticsPeriod.MONTHLY,
            Modifier.weight(1f)
        ) {
            selectedPeriod = AnalyticsPeriod.MONTHLY
        }

        PeriodButton(
            "Tahunan",
            selectedPeriod == AnalyticsPeriod.YEARLY,
            Modifier.weight(1f)
        ) {
            selectedPeriod = AnalyticsPeriod.YEARLY
        }
    }

    AnalyticsSummary(
        "Total Pemasukan",
        formatter.format(income),
        AnalyticsGreen
    )

    AnalyticsSummary(
        "Total Pengeluaran",
        formatter.format(expense),
        AnalyticsRed
    )

    AnalyticsSummary(
        "Selisih Keuangan",
        formatter.format(balance),
        if (balance >= 0) AnalyticsGreen else AnalyticsRed
    )

    Card(
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {

        Column(
            Modifier.padding(16.dp)
        ) {

            Text(
                "Perbandingan Keuangan",
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(20.dp))

            ComparisonBar(
                title = "Pemasukan",
                amount = income,
                maximum = maxOf(income, expense, 1L),
                color = AnalyticsGreen
            )

            Spacer(Modifier.height(15.dp))

            ComparisonBar(
                title = "Pengeluaran",
                amount = expense,
                maximum = maxOf(income, expense, 1L),
                color = AnalyticsRed
            )
        }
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
                "Grafik Perkembangan",
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(20.dp))

            val grouped = getChartData(
                filteredTransactions,
                selectedPeriod
            )

            BarChart(
                data = grouped
            )
        }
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
                "Kategori Pengeluaran",
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(15.dp))

            if (categories.isEmpty()) {

                Text(
                    "Belum ada pengeluaran.",
                    color = Color.Gray
                )

            } else {

                val totalCategoryExpense =
                    categories.sumOf { it.second }

                CategoryDonut(
                    values = categories.map { it.second }
                )

                Spacer(Modifier.height(20.dp))

                categories.forEachIndexed { index, category ->

                    val percentage =
                        category.second.toDouble() /
                        totalCategoryExpense.toDouble() * 100

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        Box(
                            Modifier
                                .size(12.dp)
                                .background(
                                    categoryColors[
                                        index % categoryColors.size
                                    ],
                                    RoundedCornerShape(50)
                                )
                        )

                        Spacer(Modifier.width(10.dp))

                        Text(
                            category.first,
                            modifier = Modifier.weight(1f),
                            fontSize = 13.sp
                        )

                        Text(
                            String.format(
                                Locale.getDefault(),
                                "%.1f%%",
                                percentage
                            ),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

}

@Composable
private fun PeriodButton(
title: String,
selected: Boolean,
modifier: Modifier = Modifier,
onClick: () -> Unit
) {

Button(
    onClick = onClick,
    modifier = modifier,
    colors = ButtonDefaults.buttonColors(
        containerColor = if (selected) {
            AnalyticsGreen
        } else {
            Color.White
        },
        contentColor = if (selected) {
            Color.White
        } else {
            Color.DarkGray
        }
    ),
    contentPadding = PaddingValues(4.dp)
) {

    Text(
        title,
        fontSize = 11.sp
    )
}

}

@Composable
private fun AnalyticsSummary(
title: String,
amount: String,
color: Color
) {

Card(
    colors = CardDefaults.cardColors(
        containerColor = Color.White
    )
) {

    Column(
        Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {

        Text(
            title,
            color = Color.Gray,
            fontSize = 13.sp
        )

        Spacer(Modifier.height(7.dp))

        Text(
            amount,
            color = color,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

}

@Composable
private fun ComparisonBar(
title: String,
amount: Long,
maximum: Long,
color: Color
) {

Column {

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {

        Text(title)

        Text(
            NumberFormat.getCurrencyInstance(
                Locale("id", "ID")
            ).format(amount),
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
    }

    Spacer(Modifier.height(7.dp))

    LinearProgressIndicator(
        progress = {
            amount.toFloat() / maximum.toFloat()
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(9.dp),
        color = color,
        trackColor = Color(0xFFEEEEEE)
    )
}

}

private fun getChartData(
transactions: List<Transaction>,
period: AnalyticsPeriod
): List<Pair<Long, Long>> {

val count = when (period) {
    AnalyticsPeriod.WEEKLY -> 7
    AnalyticsPeriod.MONTHLY -> 12
    AnalyticsPeriod.YEARLY -> 12
}

return (0 until count).map { index ->

    val selected = transactions.filter {

        val date = Calendar.getInstance().apply {
            timeInMillis = it.timestamp
        }

        when (period) {

            AnalyticsPeriod.WEEKLY -> {
                date.get(Calendar.DAY_OF_WEEK) ==
                    ((index + 2) % 7 + 1)
            }

            AnalyticsPeriod.MONTHLY -> {
                date.get(Calendar.MONTH) == index
            }

            AnalyticsPeriod.YEARLY -> {
                date.get(Calendar.MONTH) == index
            }
        }
    }

    Pair(
        selected.filter { it.income }.sumOf { it.amount },
        selected.filter { !it.income }.sumOf { it.amount }
    )
}

}

@Composable
private fun BarChart(
data: List<Pair<Long, Long>>
) {

val maximum = maxOf(
    1L,
    data.maxOfOrNull {
        maxOf(it.first, it.second)
    } ?: 1L
)

Canvas(
    modifier = Modifier
        .fillMaxWidth()
        .height(180.dp)
) {

    val groupWidth = size.width / data.size
    val chartHeight = size.height - 10.dp.toPx()
    val barWidth = (groupWidth * 0.25f).coerceAtLeast(2.dp.toPx())

    data.forEachIndexed { index, values ->

        val center = groupWidth * index + groupWidth / 2

        val incomeHeight =
            values.first.toFloat() / maximum * chartHeight

        val expenseHeight =
            values.second.toFloat() / maximum * chartHeight

        drawRect(
            color = AnalyticsGreen,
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
            color = AnalyticsRed,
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
}

}

@Composable
private fun CategoryDonut(
values: List<Long>
) {

val total = values.sum().coerceAtLeast(1L)

Canvas(
    modifier = Modifier
        .fillMaxWidth()
        .height(190.dp)
) {

    var startAngle = -90f

    values.forEachIndexed { index, value ->

        val sweep =
            value.toFloat() / total.toFloat() * 360f

        drawArc(
            color = categoryColors[
                index % categoryColors.size
            ],
            startAngle = startAngle,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = Offset(
                size.width / 2 - 75.dp.toPx(),
                size.height / 2 - 75.dp.toPx()
            ),
            size = androidx.compose.ui.geometry.Size(
                150.dp.toPx(),
                150.dp.toPx()
            ),
            style = Stroke(
                width = 25.dp.toPx()
            )
        )

        startAngle += sweep
    }
}

}
