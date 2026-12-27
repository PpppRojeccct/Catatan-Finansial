package com.catatanfinansial.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val Green = Color(0xFF087F5B)
private val Red = Color(0xFFE05252)
private val Background = Color(0xFFF4F8F6)

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            FinanceApp()
        }
    }
}

// =====================================
// APLIKASI UTAMA
// =====================================

@Composable
fun FinanceApp() {

    val context = LocalContext.current

    val database = remember {
        AppDatabase.getInstance(context)
    }

    val dao = remember {
        database.transactionDao()
    }

    val scope = rememberCoroutineScope()

    val transactions by dao.getAll()
        .collectAsState(initial = emptyList())

    var darkMode by remember {
        mutableStateOf(false)
    }

    var selectedTab by remember {
        mutableIntStateOf(0)
    }

    var showDialog by remember {
        mutableStateOf(false)
    }

    var editingTransaction by remember {
        mutableStateOf<Transaction?>(null)
    }

    var deletingTransaction by remember {
        mutableStateOf<Transaction?>(null)
    }

    val income = transactions
        .filter { it.income }
        .sumOf { it.amount }

    val expense = transactions
        .filter { !it.income }
        .sumOf { it.amount }

    val balance = income - expense

    MaterialTheme(
        colorScheme = if (darkMode) {
            darkColorScheme(
                primary = Color(0xFF45D6A0),
                background = Color(0xFF101820),
                surface = Color(0xFF1B2730)
            )
        } else {
            lightColorScheme(
                primary = Green,
                background = Background,
                surface = Color.White
            )
        }
    ) {

        Scaffold(

            containerColor = MaterialTheme.colorScheme.background,

            bottomBar = {

                NavigationBar {

                    val menus = listOf(
                        "Beranda",
                        "Transaksi",
                        "Statistik",
                        "Kalender",
                        "Anggaran",
                        "Lainnya"
                    )

                    val symbols = listOf(
                        "⌂",
                        "▤",
                        "▥",
                        "▦",
                        "Rp",
                        "⋮"
                    )

                    menus.forEachIndexed { index, title ->

                        NavigationBarItem(

                            selected = selectedTab == index,

                            onClick = {
                                selectedTab = index
                            },

                            icon = {
                                Text(
                                    symbols[index],
                                    fontSize = 20.sp
                                )
                            },

                            label = {
                                Text(
                                    title,
                                    fontSize = 10.sp
                                )
                            }
                        )
                    }
                }
            },

            floatingActionButton = {

                if (selectedTab == 0 || selectedTab == 1) {

                    FloatingActionButton(

                        onClick = {
                            editingTransaction = null
                            showDialog = true
                        },

                        containerColor = Green,
                        contentColor = Color.White

                    ) {
                        Text(
                            "+",
                            fontSize = 25.sp
                        )
                    }
                }
            }

        ) { padding ->

            when (selectedTab) {

                // BERANDA
                0 -> Dashboard(
                    balance = balance,
                    income = income,
                    expense = expense,
                    transactions = transactions,
                    modifier = Modifier.padding(padding),
                    onEdit = {
                        editingTransaction = it
                        showDialog = true
                    },
                    onDelete = {
                        deletingTransaction = it
                    }
                )

                // TRANSAKSI
                1 -> TransactionPage(
                    transactions = transactions,
                    modifier = Modifier.padding(padding),
                    onEdit = {
                        editingTransaction = it
                        showDialog = true
                    },
                    onDelete = {
                        deletingTransaction = it
                    }
                )

                // STATISTIK
                2 -> StatisticsPage(
                    income = income,
                    expense = expense,
                    modifier = Modifier.padding(padding)
                )

                // KALENDER
                3 -> CalendarPage(
                    transactions = transactions,
                    modifier = Modifier.padding(padding)
                )

                // ANGGARAN
                4 -> BudgetScreen(
                    database = database,
                    transactions = transactions
                )

                // LAINNYA
                5 -> MorePage(
                    darkMode = darkMode,
                    onDarkModeChange = {
                        darkMode = it
                    },
                    modifier = Modifier.padding(padding)
                )
            }
        }

        // DIALOG TRANSAKSI

        if (showDialog) {

            AddTransactionDialog(

                initialTransaction = editingTransaction,

                onDismiss = {
                    showDialog = false
                    editingTransaction = null
                },

                onSave = { transaction ->

                    scope.launch {

                        if (editingTransaction == null) {
                            dao.insert(transaction)
                        } else {
                            dao.update(transaction)
                        }
                    }

                    showDialog = false
                    editingTransaction = null
                }
            )
        }

        // DIALOG HAPUS

        deletingTransaction?.let { transaction ->

            AlertDialog(

                onDismissRequest = {
                    deletingTransaction = null
                },

                title = {
                    Text("Hapus transaksi?")
                },

                text = {
                    Text(
                        "Transaksi ${transaction.title} akan dihapus permanen."
                    )
                },

                confirmButton = {

                    TextButton(

                        onClick = {

                            scope.launch {
                                dao.delete(transaction)
                            }

                            deletingTransaction = null
                        }

                    ) {
                        Text(
                            "Hapus",
                            color = Red
                        )
                    }
                },

                dismissButton = {

                    TextButton(
                        onClick = {
                            deletingTransaction = null
                        }
                    ) {
                        Text("Batal")
                    }
                }
            )
        }
    }
}

// =====================================
// DASHBOARD
// =====================================

@Composable
fun Dashboard(
    balance: Long,
    income: Long,
    expense: Long,
    transactions: List<Transaction>,
    modifier: Modifier = Modifier,
    onEdit: (Transaction) -> Unit,
    onDelete: (Transaction) -> Unit
) {

    LazyColumn(

        modifier = modifier.fillMaxSize(),

        contentPadding = PaddingValues(20.dp),

        verticalArrangement = Arrangement.spacedBy(16.dp)

    ) {

        item {

            Text(
                "CATATAN FINANSIAL",
                color = Green,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )

            Text(
                "Dashboard",
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                SimpleDateFormat(
                    "EEEE, dd MMMM yyyy",
                    Locale("id", "ID")
                ).format(Date()),

                color = Color.Gray,
                fontSize = 12.sp
            )
        }

        item {

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Green
                )
            ) {

                Column(
                    modifier = Modifier.padding(24.dp)
                ) {

                    Text(
                        "TOTAL SALDO",
                        color = Color.White
                    )

                    Spacer(Modifier.height(12.dp))

                    Text(
                        rupiah(balance),
                        fontSize = 29.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    Spacer(Modifier.height(10.dp))

                    Text(
                        "Keuangan pribadi Anda",
                        color = Color.White
                    )
                }
            }
        }

        item {

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                SummaryCard(
                    title = "Pemasukan",
                    amount = income,
                    color = Green,
                    modifier = Modifier.weight(1f)
                )

                SummaryCard(
                    title = "Pengeluaran",
                    amount = expense,
                    color = Red,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {

            Text(
                "Transaksi Terbaru",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )
        }

        if (transactions.isEmpty()) {

            item {
                Text(
                    "Belum ada transaksi.",
                    color = Color.Gray
                )
            }

        } else {

            items(
                transactions.take(10),
                key = { it.id }
            ) { transaction ->

                TransactionItem(
                    transaction = transaction,
                    onEdit = onEdit,
                    onDelete = onDelete
                )
            }
        }
    }
}

// =====================================
// KARTU RINGKASAN
// =====================================

@Composable
fun SummaryCard(
    title: String,
    amount: Long,
    color: Color,
    modifier: Modifier = Modifier
) {

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp)
    ) {

        Column(
            modifier = Modifier.padding(14.dp)
        ) {

            Text(
                title,
                fontSize = 12.sp,
                color = Color.Gray
            )

            Spacer(Modifier.height(8.dp))

            Text(
                rupiah(amount),
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = color
            )
        }
    }
}

// =====================================
// ITEM TRANSAKSI
// =====================================

@Composable
fun TransactionItem(
    transaction: Transaction,
    onEdit: (Transaction) -> Unit,
    onDelete: (Transaction) -> Unit
) {

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {

        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(
                        if (transaction.income)
                            Color(0xFFE0F5EA)
                        else
                            Color(0xFFFFE7E8),
                        CircleShape
                    ),

                contentAlignment = Alignment.Center
            ) {

                Text(
                    if (transaction.income) "↓" else "↑",
                    color = if (transaction.income) Green else Red,
                    fontSize = 22.sp
                )
            }

            Spacer(Modifier.width(10.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {

                Text(
                    transaction.title,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    transaction.category,
                    fontSize = 12.sp,
                    color = Color.Gray
                )

                Text(
                    rupiah(transaction.amount),
                    color = if (transaction.income) Green else Red,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    SimpleDateFormat(
                        "dd MMM yyyy HH:mm",
                        Locale("id", "ID")
                    ).format(Date(transaction.timestamp)),
                    fontSize = 10.sp,
                    color = Color.Gray
                )
            }

            Column {

                TextButton(
                    onClick = {
                        onEdit(transaction)
                    }
                ) {
                    Text("Edit")
                }

                TextButton(
                    onClick = {
                        onDelete(transaction)
                    }
                ) {
                    Text(
                        "Hapus",
                        color = Red
                    )
                }
            }
        }
    }
}

// =====================================
// HALAMAN TRANSAKSI
// =====================================

@Composable
fun TransactionPage(
    transactions: List<Transaction>,
    modifier: Modifier = Modifier,
    onEdit: (Transaction) -> Unit,
    onDelete: (Transaction) -> Unit
) {

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {

        Text(
            "Riwayat Transaksi",
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(15.dp))

        if (transactions.isEmpty()) {

            Text("Belum ada transaksi.")

        } else {

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                items(
                    transactions,
                    key = { it.id }
                ) { transaction ->

                    TransactionItem(
                        transaction = transaction,
                        onEdit = onEdit,
                        onDelete = onDelete
                    )
                }
            }
        }
    }
}

// =====================================
// TAMBAH DAN EDIT TRANSAKSI
// =====================================

@Composable
fun AddTransactionDialog(
    initialTransaction: Transaction?,
    onDismiss: () -> Unit,
    onSave: (Transaction) -> Unit
) {

    var title by remember(initialTransaction) {
        mutableStateOf(initialTransaction?.title ?: "")
    }

    var category by remember(initialTransaction) {
        mutableStateOf(initialTransaction?.category ?: "")
    }

    var amount by remember(initialTransaction) {
        mutableStateOf(
            initialTransaction?.amount?.toString() ?: ""
        )
    }

    var isIncome by remember(initialTransaction) {
        mutableStateOf(initialTransaction?.income ?: true)
    }

    AlertDialog(

        onDismissRequest = onDismiss,

        title = {
            Text(
                if (initialTransaction == null)
                    "Tambah Transaksi"
                else
                    "Edit Transaksi"
            )
        },

        text = {

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                Row {

                    FilterChip(
                        selected = isIncome,
                        onClick = {
                            isIncome = true
                        },
                        label = {
                            Text("Pemasukan")
                        }
                    )

                    Spacer(Modifier.width(8.dp))

                    FilterChip(
                        selected = !isIncome,
                        onClick = {
                            isIncome = false
                        },
                        label = {
                            Text("Pengeluaran")
                        }
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                    },
                    label = {
                        Text("Nama transaksi")
                    },
                    singleLine = true
                )

                OutlinedTextField(
                    value = category,
                    onValueChange = {
                        category = it
                    },
                    label = {
                        Text("Kategori")
                    },
                    singleLine = true
                )

                OutlinedTextField(
                    value = amount,
                    onValueChange = {
                        amount = it.filter(Char::isDigit)
                    },
                    label = {
                        Text("Nominal Rupiah")
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    ),
                    singleLine = true
                )
            }
        },

        confirmButton = {

            TextButton(

                onClick = {

                    val value = amount.toLongOrNull()

                    if (
                        title.isNotBlank() &&
                        category.isNotBlank() &&
                        value != null &&
                        value > 0
                    ) {

                        val transaction = if (initialTransaction == null) {

                            Transaction(
                                title = title.trim(),
                                category = category.trim(),
                                amount = value,
                                income = isIncome
                            )

                        } else {

                            initialTransaction.copy(
                                title = title.trim(),
                                category = category.trim(),
                                amount = value,
                                income = isIncome
                            )
                        }

                        onSave(transaction)
                    }
                }

            ) {
                Text("Simpan")
            }
        },

        dismissButton = {

            TextButton(
                onClick = onDismiss
            ) {
                Text("Batal")
            }
        }
    )
}

// =====================================
// STATISTIK
// =====================================

@Composable
fun StatisticsPage(
    income: Long,
    expense: Long,
    modifier: Modifier = Modifier
) {

    val total = income + expense

    val incomeProgress = if (total > 0) {
        income.toFloat() / total.toFloat()
    } else {
        0f
    }

    val expenseProgress = if (total > 0) {
        expense.toFloat() / total.toFloat()
    } else {
        0f
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp),

        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {

        item {

            Text(
                "Statistik Keuangan",
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold
            )
        }

        item {

            SummaryCard(
                "Total Pemasukan",
                income,
                Green
            )

            SummaryCard(
                "Total Pengeluaran",
                expense,
                Red
            )

            SummaryCard(
                "Saldo Bersih",
                income - expense,
                Green
            )
        }

        item {

            Text(
                "Grafik Keuangan",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(12.dp))

            Text("Pemasukan")

            LinearProgressIndicator(
                progress = {
                    incomeProgress
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp),
                color = Green
            )

            Spacer(Modifier.height(12.dp))

            Text("Pengeluaran")

            LinearProgressIndicator(
                progress = {
                    expenseProgress
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp),
                color = Red
            )
        }
    }
}

// =====================================
// KALENDER TRANSAKSI
// =====================================

@Composable
fun CalendarPage(
    transactions: List<Transaction>,
    modifier: Modifier = Modifier
) {

    var selectedDate by remember {
        mutableLongStateOf(System.currentTimeMillis())
    }

    val calendar = Calendar.getInstance().apply {
        timeInMillis = selectedDate
    }

    val day = calendar.get(Calendar.DAY_OF_MONTH)
    val month = calendar.get(Calendar.MONTH)
    val year = calendar.get(Calendar.YEAR)

    val filtered = transactions.filter {

        val date = Calendar.getInstance().apply {
            timeInMillis = it.timestamp
        }

        date.get(Calendar.DAY_OF_MONTH) == day &&
        date.get(Calendar.MONTH) == month &&
        date.get(Calendar.YEAR) == year
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {

        Text(
            "Kalender Keuangan",
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(15.dp))

        Text(
            SimpleDateFormat(
                "EEEE, dd MMMM yyyy",
                Locale("id", "ID")
            ).format(Date(selectedDate)),
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(12.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            Button(
                onClick = {

                    val date = Calendar.getInstance().apply {
                        timeInMillis = selectedDate
                        add(Calendar.DAY_OF_MONTH, -1)
                    }

                    selectedDate = date.timeInMillis
                }
            ) {
                Text("‹")
            }

            Button(
                onClick = {

                    val date = Calendar.getInstance().apply {
                        timeInMillis = selectedDate
                        add(Calendar.DAY_OF_MONTH, 1)
                    }

                    selectedDate = date.timeInMillis
                }
            ) {
                Text("›")
            }

            OutlinedButton(
                onClick = {
                    selectedDate = System.currentTimeMillis()
                }
            ) {
                Text("Hari Ini")
            }
        }

        Spacer(Modifier.height(20.dp))

        Text(
            "Transaksi pada tanggal ini",
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(10.dp))

        if (filtered.isEmpty()) {

            Text(
                "Tidak ada transaksi.",
                color = Color.Gray
            )

        } else {

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                items(filtered) {

                    Card(
                        modifier = Modifier.fillMaxWidth()
                    ) {

                        Column(
                            Modifier.padding(15.dp)
                        ) {

                            Text(
                                it.title,
                                fontWeight = FontWeight.Bold
                            )

                            Text(it.category)

                            Text(
                                rupiah(it.amount),
                                color = if (it.income) Green else Red
                            )
                        }
                    }
                }
            }
        }
    }
}

// =====================================
// MENU LAINNYA
// =====================================

@Composable
fun MorePage(
    darkMode: Boolean,
    onDarkModeChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {

        Text(
            "Menu Lainnya",
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(25.dp))

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {

            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {

                Text(
                    "Mode Gelap",
                    modifier = Modifier.weight(1f)
                )

                Switch(
                    checked = darkMode,
                    onCheckedChange = onDarkModeChange
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        Text(
            "CATATAN FINANSIAL",
            fontWeight = FontWeight.Bold,
            color = Green
        )

        Text(
            "Aplikasi pencatatan keuangan pribadi."
        )

        Spacer(Modifier.height(10.dp))

        Text(
            "Versi aplikasi 1.0",
            color = Color.Gray
        )
    }
}

// =====================================
// FORMAT RUPIAH
// =====================================

fun rupiah(amount: Long): String {

    return NumberFormat
        .getCurrencyInstance(Locale("id", "ID"))
        .format(amount)
        .replace(",00", "")
}package com.catatanfinansial.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val Green = Color(0xFF087F5B)
private val Background = Color(0xFFF4F8F6)

class MainActivity : ComponentActivity() {

override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    setContent {
        FinanceApp()
    }
}

}

@Composable
fun FinanceApp() {

val context = LocalContext.current

val database = remember {
    AppDatabase.getInstance(context)
}

val dao = remember {
    database.transactionDao()
}

val scope = rememberCoroutineScope()

val transactions by dao.getAll()
    .collectAsState(initial = emptyList())

var darkMode by remember {
    mutableStateOf(false)
}

var selectedTab by remember {
    mutableIntStateOf(0)
}

var showDialog by remember {
    mutableStateOf(false)
}

var editingTransaction by remember {
    mutableStateOf<Transaction?>(null)
}

var deletingTransaction by remember {
    mutableStateOf<Transaction?>(null)
}

val income = transactions
    .filter { it.income }
    .sumOf { it.amount }

val expense = transactions
    .filter { !it.income }
    .sumOf { it.amount }

val balance = income - expense

MaterialTheme(
    colorScheme = if (darkMode) {
        darkColorScheme(
            primary = Color(0xFF45D6A0),
            background = Color(0xFF101820),
            surface = Color(0xFF1B2730)
        )
    } else {
        lightColorScheme(
            primary = Green,
            background = Background,
            surface = Color.White
        )
    }
) {

    Scaffold(

        containerColor = MaterialTheme.colorScheme.background,

        bottomBar = {

            NavigationBar {

                val menus = listOf(
                    "Beranda",
                    "Transaksi",
                    "Statistik",
                    "Kalender",
                    "Anggaran",
                    "Lainnya"
                )

                val icons = listOf(
                    Icons.Default.Home,
                    Icons.Default.Receipt,
                    Icons.Default.BarChart,
                    Icons.Default.CalendarMonth,
                    Icons.Default.AccountBalanceWallet,
                    Icons.Default.Menu
                )

                menus.forEachIndexed { index, title ->

                    NavigationBarItem(
                        selected = selectedTab == index,

                        onClick = {
                            selectedTab = index
                        },

                        icon = {
                            Icon(
                                icons[index],
                                contentDescription = title
                            )
                        },

                        label = {
                            Text(
                                title,
                                fontSize = 10.sp
                            )
                        }
                    )
                }
            }
        },

        floatingActionButton = {

            if (selectedTab == 0 || selectedTab == 1) {

                FloatingActionButton(
                    onClick = {
                        editingTransaction = null
                        showDialog = true
                    },
                    containerColor = Green,
                    contentColor = Color.White
                ) {

                    Icon(
                        Icons.Default.Add,
                        contentDescription = "Tambah transaksi"
                    )
                }
            }
        }

    ) { padding ->

        when (selectedTab) {

            0 -> Dashboard(
                balance,
                income,
                expense,
                transactions,
                Modifier.padding(padding),
                onEdit = {
                    editingTransaction = it
                    showDialog = true
                },
                onDelete = {
                    deletingTransaction = it
                }
            )

            1 -> TransactionPage(
                transactions,
                Modifier.padding(padding),
                onEdit = {
                    editingTransaction = it
                    showDialog = true
                },
                onDelete = {
                    deletingTransaction = it
                }
            )

            2 -> StatisticsPage(
                income,
                expense,
                Modifier.padding(padding)
            )

            3 -> CalendarPage(
                transactions,
                Modifier.padding(padding)
            )

            4 -> BudgetScreen(
                database = database,
                transactions = transactions
            )

            5 -> MorePage(
                database = database,
                transactions = transactions,
                darkMode = darkMode,
                onDarkModeChange = {
                    darkMode = it
                },
                onPrint = {
                    FinancePrintManager.printReport(
                        context,
                        transactions
                    )
                },
                modifier = Modifier.padding(padding)
            )
        }
    }

    if (showDialog) {

        AddTransactionDialog(
            initialTransaction = editingTransaction,

            onDismiss = {
                showDialog = false
                editingTransaction = null
            },

            onSave = { transaction ->

                scope.launch {

                    if (editingTransaction == null) {
                        dao.insert(transaction)
                    } else {
                        dao.update(transaction)
                    }
                }

                showDialog = false
                editingTransaction = null
            }
        )
    }

    deletingTransaction?.let { transaction ->

        AlertDialog(

            onDismissRequest = {
                deletingTransaction = null
            },

            title = {
                Text("Hapus transaksi?")
            },

            text = {
                Text(
                    "Transaksi ${transaction.title} akan dihapus."
                )
            },

            confirmButton = {

                TextButton(
                    onClick = {

                        scope.launch {
                            dao.delete(transaction)
                        }

                        deletingTransaction = null
                    }
                ) {
                    Text(
                        "Hapus",
                        color = Color.Red
                    )
                }
            },

            dismissButton = {

                TextButton(
                    onClick = {
                        deletingTransaction = null
                    }
                ) {
                    Text("Batal")
                }
            }
        )
    }
}

}

// ==========================================
// DASHBOARD
// ==========================================

@Composable
fun Dashboard(
balance: Long,
income: Long,
expense: Long,
transactions: List<Transaction>,
modifier: Modifier = Modifier,
onEdit: (Transaction) -> Unit,
onDelete: (Transaction) -> Unit
) {

LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(20.dp),
    verticalArrangement = Arrangement.spacedBy(18.dp)
) {

    item {

        Text(
            "CATATAN FINANSIAL",
            fontSize = 13.sp,
            color = Green,
            fontWeight = FontWeight.Bold
        )

        Text(
            "Dashboard",
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            SimpleDateFormat(
                "EEEE, dd MMMM yyyy | HH:mm",
                Locale("id", "ID")
            ).format(Date()),
            color = Color.Gray,
            fontSize = 12.sp
        )
    }

    item {

        Card(
            colors = CardDefaults.cardColors(
                containerColor = Green
            ),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {

            Column(
                modifier = Modifier.padding(24.dp)
            ) {

                Text(
                    "TOTAL SALDO",
                    color = Color.White.copy(alpha = 0.8f)
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    rupiah(balance),
                    color = Color.White,
                    fontSize = 29.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(18.dp))

                Text(
                    "Keuangan pribadi Anda",
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
        }
    }

    item {

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            SummaryCard(
                "Pemasukan",
                income,
                Color(0xFF168B61),
                Modifier.weight(1f)
            )

            SummaryCard(
                "Pengeluaran",
                expense,
                Color(0xFFE45B63),
                Modifier.weight(1f)
            )
        }
    }

    item {

        Text(
            "Transaksi Terbaru",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
    }

    if (transactions.isEmpty()) {

        item {
            Text("Belum ada transaksi.")
        }

    } else {

        items(
            transactions.take(10),
            key = { it.id }
        ) {

            TransactionItem(
                transaction = it,
                onEdit = onEdit,
                onDelete = onDelete
            )
        }
    }
}

}

// ==========================================
// KARTU RINGKASAN
// ==========================================

@Composable
fun SummaryCard(
title: String,
amount: Long,
color: Color,
modifier: Modifier = Modifier
) {

Card(
    modifier = modifier,
    shape = RoundedCornerShape(18.dp)
) {

    Column(
        modifier = Modifier.padding(16.dp)
    ) {

        Text(title, fontSize = 13.sp)

        Spacer(Modifier.height(8.dp))

        Text(
            rupiah(amount),
            fontWeight = FontWeight.Bold,
            color = color,
            fontSize = 17.sp
        )
    }
}

}

// ==========================================
// ITEM TRANSAKSI
// ==========================================

@Composable
fun TransactionItem(
transaction: Transaction,
onEdit: (Transaction) -> Unit,
onDelete: (Transaction) -> Unit
) {

Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp)
) {

    Row(
        modifier = Modifier.padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Box(
            modifier = Modifier
                .size(42.dp)
                .background(
                    if (transaction.income)
                        Color(0xFFE0F5EA)
                    else
                        Color(0xFFFFE7E8),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {

            Icon(
                if (transaction.income)
                    Icons.Default.ArrowDownward
                else
                    Icons.Default.ArrowUpward,
                contentDescription = null,
                tint = if (transaction.income)
                    Green
                else
                    Color.Red
            )
        }

        Spacer(Modifier.width(10.dp))

        Column(
            modifier = Modifier.weight(1f)
        ) {

            Text(
                transaction.title,
                fontWeight = FontWeight.Bold
            )

            Text(
                transaction.category,
                fontSize = 12.sp
            )

            Text(
                rupiah(transaction.amount),
                color = if (transaction.income)
                    Green
                else
                    Color.Red,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )

            Text(
                SimpleDateFormat(
                    "dd MMM yyyy HH:mm",
                    Locale("id", "ID")
                ).format(Date(transaction.timestamp)),
                fontSize = 10.sp,
                color = Color.Gray
            )
        }

        IconButton(
            onClick = {
                onEdit(transaction)
            }
        ) {
            Icon(
                Icons.Default.Edit,
                contentDescription = "Edit transaksi",
                tint = Color(0xFF2476C8)
            )
        }

        IconButton(
            onClick = {
                onDelete(transaction)
            }
        ) {
            Icon(
                Icons.Default.Delete,
                contentDescription = "Hapus transaksi",
                tint = Color.Red
            )
        }
    }
}

}

// ==========================================
// HALAMAN TRANSAKSI
// ==========================================

@Composable
fun TransactionPage(
transactions: List<Transaction>,
modifier: Modifier = Modifier,
onEdit: (Transaction) -> Unit,
onDelete: (Transaction) -> Unit
) {

Column(
    modifier = modifier
        .fillMaxSize()
        .padding(20.dp)
) {

    Text(
        "Riwayat Transaksi",
        fontSize = 25.sp,
        fontWeight = FontWeight.Bold
    )

    Spacer(Modifier.height(18.dp))

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {

        items(
            transactions,
            key = { it.id }
        ) {

            TransactionItem(
                transaction = it,
                onEdit = onEdit,
                onDelete = onDelete
            )
        }
    }
}

}

// ==========================================
// TAMBAH DAN EDIT TRANSAKSI
// ==========================================

@Composable
fun AddTransactionDialog(
initialTransaction: Transaction?,
onDismiss: () -> Unit,
onSave: (Transaction) -> Unit
) {

var title by remember(initialTransaction) {
    mutableStateOf(initialTransaction?.title ?: "")
}

var category by remember(initialTransaction) {
    mutableStateOf(initialTransaction?.category ?: "")
}

var amount by remember(initialTransaction) {
    mutableStateOf(
        initialTransaction?.amount?.toString() ?: ""
    )
}

var isIncome by remember(initialTransaction) {
    mutableStateOf(initialTransaction?.income ?: true)
}

AlertDialog(

    onDismissRequest = onDismiss,

    title = {
        Text(
            if (initialTransaction == null)
                "Tambah Transaksi"
            else
                "Edit Transaksi"
        )
    },

    text = {

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            Row {

                FilterChip(
                    selected = isIncome,
                    onClick = {
                        isIncome = true
                    },
                    label = {
                        Text("Pemasukan")
                    }
                )

                Spacer(Modifier.width(8.dp))

                FilterChip(
                    selected = !isIncome,
                    onClick = {
                        isIncome = false
                    },
                    label = {
                        Text("Pengeluaran")
                    }
                )
            }

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                },
                label = {
                    Text("Nama transaksi")
                },
                singleLine = true
            )

            OutlinedTextField(
                value = category,
                onValueChange = {
                    category = it
                },
                label = {
                    Text("Kategori")
                },
                singleLine = true
            )

            OutlinedTextField(
                value = amount,
                onValueChange = {
                    amount = it.filter(Char::isDigit)
                },
                label = {
                    Text("Nominal Rupiah")
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number
                ),
                singleLine = true
            )
        }
    },

    confirmButton = {

        TextButton(
            onClick = {

                val value = amount.toLongOrNull()

                if (
                    title.isNotBlank() &&
                    category.isNotBlank() &&
                    value != null &&
                    value > 0
                ) {

                    val transaction = if (
                        initialTransaction == null
                    ) {

                        Transaction(
                            title = title.trim(),
                            category = category.trim(),
                            amount = value,
                            income = isIncome
                        )

                    } else {

                        initialTransaction.copy(
                            title = title.trim(),
                            category = category.trim(),
                            amount = value,
                            income = isIncome
                        )
                    }

                    onSave(transaction)
                }
            }
        ) {

            Text(
                if (initialTransaction == null)
                    "Simpan"
                else
                    "Perbarui"
            )
        }
    },

    dismissButton = {

        TextButton(onClick = onDismiss) {
            Text("Batal")
        }
    }
)

}

// ==========================================
// STATISTIK KEUANGAN
// ==========================================

@Composable
fun StatisticsPage(
income: Long,
expense: Long,
modifier: Modifier = Modifier
) {

val total = income + expense

val incomeProgress = if (total > 0) {
    income.toFloat() / total
} else {
    0f
}

val expenseProgress = if (total > 0) {
    expense.toFloat() / total
} else {
    0f
}

LazyColumn(
    modifier = modifier
        .fillMaxSize()
        .padding(20.dp),
    verticalArrangement = Arrangement.spacedBy(18.dp)
) {

    item {

        Text(
            "Statistik Keuangan",
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold
        )
    }

    item {

        SummaryCard(
            "Total Pemasukan",
            income,
            Green
        )

        SummaryCard(
            "Total Pengeluaran",
            expense,
            Color.Red
        )

        SummaryCard(
            "Saldo Bersih",
            income - expense,
            Color(0xFF2476C8)
        )
    }

    item {

        Text(
            "Grafik Pemasukan dan Pengeluaran",
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp
        )

        Spacer(Modifier.height(15.dp))

        Text("Pemasukan")

        LinearProgressIndicator(
            progress = { incomeProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp),
            color = Green
        )

        Spacer(Modifier.height(12.dp))

        Text("Pengeluaran")

        LinearProgressIndicator(
            progress = { expenseProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp),
            color = Color.Red
        )
    }
}

}

// ==========================================
// KALENDER TRANSAKSI
// ==========================================

@Composable
fun CalendarPage(
transactions: List<Transaction>,
modifier: Modifier = Modifier
) {

var selectedDate by remember {
    mutableLongStateOf(System.currentTimeMillis())
}

val selectedCalendar = Calendar.getInstance().apply {
    timeInMillis = selectedDate
}

val selectedDay = selectedCalendar.get(
    Calendar.DAY_OF_MONTH
)

val selectedMonth = selectedCalendar.get(
    Calendar.MONTH
)

val selectedYear = selectedCalendar.get(
    Calendar.YEAR
)

val filtered = transactions.filter {

    val date = Calendar.getInstance().apply {
        timeInMillis = it.timestamp
    }

    date.get(Calendar.DAY_OF_MONTH) == selectedDay &&
    date.get(Calendar.MONTH) == selectedMonth &&
    date.get(Calendar.YEAR) == selectedYear
}

Column(
    modifier = modifier
        .fillMaxSize()
        .padding(20.dp)
) {

    Text(
        "Kalender Keuangan",
        fontSize = 25.sp,
        fontWeight = FontWeight.Bold
    )

    Spacer(Modifier.height(15.dp))

    OutlinedButton(
        onClick = {
            selectedDate = System.currentTimeMillis()
        }
    ) {
        Text("Pilih Hari Ini")
    }

    Text(
        SimpleDateFormat(
            "EEEE, dd MMMM yyyy",
            Locale("id", "ID")
        ).format(Date(selectedDate)),
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp
    )

    Spacer(Modifier.height(12.dp))

    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {

        Button(
            onClick = {
                val calendar = Calendar.getInstance().apply {
                    timeInMillis = selectedDate
                    add(Calendar.DAY_OF_MONTH, -1)
                }

                selectedDate = calendar.timeInMillis
            }
        ) {
            Text("‹")
        }

        Button(
            onClick = {
                val calendar = Calendar.getInstance().apply {
                    timeInMillis = selectedDate
                    add(Calendar.DAY_OF_MONTH, 1)
                }

                selectedDate = calendar.timeInMillis
            }
        ) {
            Text("›")
        }
    }

    Spacer(Modifier.height(18.dp))

    Text(
        "Transaksi pada tanggal ini",
        fontWeight = FontWeight.Bold
    )

    Spacer(Modifier.height(10.dp))

    if (filtered.isEmpty()) {

        Text(
            "Tidak ada transaksi pada tanggal ini.",
            color = Color.Gray
        )

    } else {

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            items(filtered) {

                Card(
                    modifier = Modifier.fillMaxWidth()
                ) {

                    Column(
                        Modifier.padding(15.dp)
                    ) {

                        Text(
                            it.title,
                            fontWeight = FontWeight.Bold
                        )

                        Text(it.category)

                        Text(
                            rupiah(it.amount),
                            color = if (it.income)
                                Green
                            else
                                Color.Red
                        )

                        Text(
                            SimpleDateFormat(
                                "HH:mm:ss",
                                Locale("id", "ID")
                            ).format(Date(it.timestamp)),
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

}

// ==========================================
// MENU LAINNYA
// ==========================================

@Composable
fun MorePage(
database: AppDatabase,
transactions: List<Transaction>,
darkMode: Boolean,
onDarkModeChange: (Boolean) -> Unit,
onPrint: () -> Unit,
modifier: Modifier = Modifier
) {

LazyColumn(
    modifier = modifier
        .fillMaxSize()
        .padding(20.dp),
    verticalArrangement = Arrangement.spacedBy(15.dp)
) {

    item {

        Text(
            "Menu Lainnya",
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold
        )
    }

    item {

        Text(
            "Pengaturan Tampilan",
            fontWeight = FontWeight.Bold
        )

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {

            Text(
                "Mode Gelap",
                modifier = Modifier.weight(1f)
            )

            Switch(
                checked = darkMode,
                onCheckedChange = onDarkModeChange
            )
        }
    }

    item {

        Text(
            "Pengelolaan Data",
            fontWeight = FontWeight.Bold
        )
    }

    item {

        Button(
            onClick = onPrint,
            modifier = Modifier.fillMaxWidth()
        ) {

            Icon(
                Icons.Default.Print,
                contentDescription = null
            )

            Spacer(Modifier.width(8.dp))

            Text("Cetak Laporan")
        }
    }

    item {

        FinanceToolsScreen(
            database = database,
            transactions = transactions
        )
    }

    item {

        Text(
            "Catatan Finansial v1.0",
            color = Color.Gray
        )
    }
}

}

// ==========================================
// FORMAT RUPIAH
// ==========================================

fun rupiah(amount: Long): String {

return NumberFormat
    .getCurrencyInstance(Locale("id", "ID"))
    .format(amount)
    .replace(",00", "")

}uangan",
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(20.dp))

        SummaryCard(
            "Total Pemasukan",
            income,
            Green
        )

        Spacer(Modifier.height(12.dp))

        SummaryCard(
            "Total Pengeluaran",
            expense,
            Color.Red
        )

        Spacer(Modifier.height(20.dp))

        Text(
            "Saldo bersih: ${rupiah(income - expense)}",
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun SimplePage(
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {

        Text(
            title,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(10.dp))

        Text(description)
    }
}

@Composable
fun SettingsPage(
    darkMode: Boolean,
    onDarkModeChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {

        Text(
            "Pengaturan",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(20.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {

            Text(
                "Dark Mode",
                modifier = Modifier.weight(1f)
            )

            Switch(
                checked = darkMode,
                onCheckedChange = onDarkModeChange
            )
        }

        Spacer(Modifier.height(20.dp))

        Text("Catatan Finansial v1.0")
    }
}

fun rupiah(amount: Long): String {

    return NumberFormat
        .getCurrencyInstance(Locale("id", "ID"))
        .format(amount)
        .replace(",00", "")
}            )
        }

        Spacer(Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f)
        ) {

            Text(
                transaction.title,
                fontWeight = FontWeight.Bold
            )

            Text(
                transaction.category,
                fontSize = 12.sp
            )
        }

        Text(
            (if (transaction.income) "+" else "-") +
                rupiah(transaction.amount),
            color = if (transaction.income)
                Green
            else
                Color.Red,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
    }
}

}

@Composable
fun TransactionPage(
transactions: List<Transaction>,
modifier: Modifier = Modifier
) {

Column(
    modifier = modifier
        .fillMaxSize()
        .padding(20.dp)
) {

    Text(
        "Riwayat Transaksi",
        fontSize = 25.sp,
        fontWeight = FontWeight.Bold
    )

    Spacer(Modifier.height(18.dp))

    if (transactions.isEmpty()) {

        Text("Belum ada transaksi.")

    } else {

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            items(transactions) {
                TransactionItem(it)
            }
        }
    }
}

}

@Composable
fun AddTransactionDialog(
onDismiss: () -> Unit,
onSave: (Transaction) -> Unit
) {

var title by remember {
    mutableStateOf("")
}

var category by remember {
    mutableStateOf("")
}

var amount by remember {
    mutableStateOf("")
}

var isIncome by remember {
    mutableStateOf(true)
}

AlertDialog(
    onDismissRequest = onDismiss,

    title = {
        Text("Tambah Transaksi")
    },

    text = {

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            Row {

                FilterChip(
                    selected = isIncome,
                    onClick = {
                        isIncome = true
                    },
                    label = {
                        Text("Pemasukan")
                    }
                )

                Spacer(Modifier.width(8.dp))

                FilterChip(
                    selected = !isIncome,
                    onClick = {
                        isIncome = false
                    },
                    label = {
                        Text("Pengeluaran")
                    }
                )
            }

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                },
                label = {
                    Text("Nama transaksi")
                },
                singleLine = true
            )

            OutlinedTextField(
                value = category,
                onValueChange = {
                    category = it
                },
                label = {
                    Text("Kategori")
                },
                singleLine = true
            )

            OutlinedTextField(
                value = amount,
                onValueChange = {
                    amount = it.filter(Char::isDigit)
                },
                label = {
                    Text("Nominal Rupiah")
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number
                ),
                singleLine = true
            )
        }
    },

    confirmButton = {

        TextButton(
            onClick = {

                val value = amount.toLongOrNull()

                if (
                    title.isNotBlank() &&
                    category.isNotBlank() &&
                    value != null &&
                    value > 0
                ) {

                    onSave(
                        Transaction(
                            title = title,
                            category = category,
                            amount = value,
                            income = isIncome
                        )
                    )
                }
            }
        ) {
            Text("Simpan")
        }
    },

    dismissButton = {

        TextButton(onClick = onDismiss) {
            Text("Batal")
        }
    }
)

}

@Composable
fun StatisticsPage(
income: Long,
expense: Long,
modifier: Modifier = Modifier
) {

Column(
    modifier = modifier
        .fillMaxSize()
        .padding(24.dp)
) {

    Text(
        "Statistik Keuangan",
        fontSize = 25.sp,
        fontWeight = FontWeight.Bold
    )

    Spacer(Modifier.height(25.dp))

    SummaryCard(
        "Total Pemasukan",
        income,
        Green
    )

    Spacer(Modifier.height(12.dp))

    SummaryCard(
        "Total Pengeluaran",
        expense,
        Color.Red
    )

    Spacer(Modifier.height(20.dp))

    Text(
        "Saldo bersih: ${rupiah(income - expense)}",
        fontWeight = FontWeight.Bold
    )
}

}

@Composable
fun SimplePage(
title: String,
description: String,
modifier: Modifier = Modifier
) {

Column(
    modifier = modifier
        .fillMaxSize()
        .padding(24.dp)
) {

    Text(
        title,
        fontSize = 26.sp,
        fontWeight = FontWeight.Bold
    )

    Spacer(Modifier.height(10.dp))

    Text(description)

    Spacer(Modifier.height(15.dp))

    Text(
        "Fitur ini akan dikembangkan pada tahap berikutnya.",
        color = Green
    )
}

}

@Composable
fun SettingsPage(
darkMode: Boolean,
onDarkModeChange: (Boolean) -> Unit,
modifier: Modifier = Modifier
) {

Column(
    modifier = modifier
        .fillMaxSize()
        .padding(24.dp)
) {

    Text(
        "Pengaturan",
        fontSize = 26.sp,
        fontWeight = FontWeight.Bold
    )

    Spacer(Modifier.height(20.dp))

    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {

        Text(
            "Dark Mode",
            modifier = Modifier.weight(1f)
        )

        Switch(
            checked = darkMode,
            onCheckedChange = onDarkModeChange
        )
    }

    Spacer(Modifier.height(20.dp))

    Text("Catatan Finansial v1.0")
}

}

fun rupiah(amount: Long): String {

return NumberFormat
    .getCurrencyInstance(Locale("id", "ID"))
    .format(amount)
    .replace(",00", "")

}
