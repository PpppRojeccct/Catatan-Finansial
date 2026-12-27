package com.catatanfinansial.app

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.sqlite.db.SupportSQLiteDatabase
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FinanceFileManager {

    private val currencyFormat =
        NumberFormat.getCurrencyInstance(Locale("id", "ID"))

    private fun formatDate(timestamp: Long): String {
        return SimpleDateFormat(
            "dd-MM-yyyy HH:mm:ss",
            Locale("id", "ID")
        ).format(Date(timestamp))
    }

    // =====================================
    // 1. EXPORT CSV
    // =====================================

    fun exportCsv(
        transactions: List<Transaction>,
        output: OutputStream
    ) {

        output.bufferedWriter(Charsets.UTF_8).use { writer ->

            writer.write('\uFEFF'.toString())

            writer.appendLine(
                "ID;Judul;Kategori;Jumlah;Jenis;Tanggal"
            )

            transactions.forEach { transaction ->

                val row = listOf(
                    transaction.id.toString(),
                    transaction.title,
                    transaction.category,
                    transaction.amount.toString(),
                    if (transaction.income) "MASUK" else "KELUAR",
                    formatDate(transaction.timestamp)
                )

                writer.appendLine(
                    row.joinToString(";") {
                        csvEscape(it)
                    }
                )
            }
        }
    }

    private fun csvEscape(value: String): String {
        return "\"" + value.replace("\"", "\"\"") + "\""
    }

    // =====================================
    // 2. IMPORT CSV
    // =====================================

    fun importCsv(
        input: InputStream
    ): List<Transaction> {

        val imported = mutableListOf<Transaction>()

        input.bufferedReader(Charsets.UTF_8).use { reader ->

            val lines = reader.readLines()

            if (lines.isEmpty()) {
                throw IllegalArgumentException("File CSV kosong.")
            }

            lines.drop(1).forEachIndexed { index, line ->

                if (line.isBlank()) return@forEachIndexed

                val columns = parseCsvLine(line)

                if (columns.size < 6) {
                    throw IllegalArgumentException(
                        "Format CSV tidak valid pada baris ${index + 2}."
                    )
                }

                val title = columns[1]
                val category = columns[2]
                val amount = columns[3].toLongOrNull()
                val type = columns[4].uppercase()
                val timestamp = parseTimestamp(columns[5])

                if (
                    title.isBlank() ||
                    category.isBlank() ||
                    amount == null ||
                    amount <= 0 ||
                    type !in listOf("MASUK", "KELUAR") ||
                    timestamp == null
                ) {
                    throw IllegalArgumentException(
                        "Data tidak valid pada baris ${index + 2}."
                    )
                }

                imported.add(
                    Transaction(
                        id = 0,
                        title = title,
                        category = category,
                        amount = amount,
                        income = type == "MASUK",
                        timestamp = timestamp
                    )
                )
            }
        }

        return imported
    }

    private fun parseTimestamp(value: String): Long? {

        return try {

            SimpleDateFormat(
                "dd-MM-yyyy HH:mm:ss",
                Locale("id", "ID")
            ).apply {
                isLenient = false
            }.parse(value)?.time

        } catch (_: Exception) {
            null
        }
    }

    private fun parseCsvLine(line: String): List<String> {

        val result = mutableListOf<String>()
        val current = StringBuilder()

        var insideQuotes = false
        var index = 0

        while (index < line.length) {

            val character = line[index]

            when {

                character == '"' && insideQuotes &&
                    index + 1 < line.length &&
                    line[index + 1] == '"' -> {

                    current.append('"')
                    index++
                }

                character == '"' -> {
                    insideQuotes = !insideQuotes
                }

                character == ';' && !insideQuotes -> {
                    result.add(current.toString())
                    current.clear()
                }

                else -> current.append(character)
            }

            index++
        }

        if (insideQuotes) {
            throw IllegalArgumentException(
                "Format tanda kutip CSV tidak valid."
            )
        }

        result.add(current.toString())

        return result
    }

    // =====================================
    // 3. EXPORT PDF
    // =====================================

    fun exportPdf(
        context: Context,
        transactions: List<Transaction>
    ): File {

        val document = PdfDocument()

        val pageWidth = 595
        val pageHeight = 842

        val titlePaint = Paint().apply {
            color = android.graphics.Color.rgb(8, 127, 91)
            textSize = 22f
            typeface = Typeface.create(
                Typeface.DEFAULT,
                Typeface.BOLD
            )
        }

        val normalPaint = Paint().apply {
            color = android.graphics.Color.BLACK
            textSize = 10f
        }

        val boldPaint = Paint().apply {
            color = android.graphics.Color.BLACK
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
        }

        val income = transactions
            .filter { it.income }
            .sumOf { it.amount }

        val expense = transactions
            .filter { !it.income }
            .sumOf { it.amount }

        val balance = income - expense

        val pageCount = maxOf(
            1,
            (transactions.size + 34) / 35
        )

        for (pageNumber in 0 until pageCount) {

            val pageInfo = PdfDocument.PageInfo.Builder(
                pageWidth,
                pageHeight,
                pageNumber + 1
            ).create()

            val page = document.startPage(pageInfo)

            val canvas = page.canvas

            canvas.drawText(
                "CATATAN FINANSIAL",
                35f,
                45f,
                titlePaint
            )

            canvas.drawText(
                "Laporan Keuangan Pribadi",
                35f,
                65f,
                normalPaint
            )

            canvas.drawText(
                "Dicetak: ${formatDate(System.currentTimeMillis())}",
                35f,
                85f,
                normalPaint
            )

            if (pageNumber == 0) {

                canvas.drawText(
                    "Total pemasukan: ${currencyFormat.format(income)}",
                    35f,
                    120f,
                    boldPaint
                )

                canvas.drawText(
                    "Total pengeluaran: ${currencyFormat.format(expense)}",
                    35f,
                    140f,
                    boldPaint
                )

                canvas.drawText(
                    "Selisih: ${currencyFormat.format(balance)}",
                    35f,
                    160f,
                    boldPaint
                )
            }

            val startIndex = pageNumber * 35
            val endIndex = minOf(
                startIndex + 35,
                transactions.size
            )

            var y = if (pageNumber == 0) 205f else 110f

            canvas.drawText(
                "TRANSAKSI",
                35f,
                y,
                boldPaint
            )

            y += 25f

            for (index in startIndex until endIndex) {

                val transaction = transactions[index]

                val type = if (transaction.income) {
                    "MASUK"
                } else {
                    "KELUAR"
                }

                val row = "${index + 1}. ${transaction.title}"

                canvas.drawText(
                    row.take(55),
                    35f,
                    y,
                    normalPaint
                )

                canvas.drawText(
                    "${transaction.category} | $type",
                    35f,
                    y + 13f,
                    normalPaint
                )

                canvas.drawText(
                    currencyFormat.format(transaction.amount),
                    370f,
                    y + 13f,
                    boldPaint
                )

                canvas.drawText(
                    formatDate(transaction.timestamp),
                    35f,
                    y + 26f,
                    normalPaint
                )

                y += 43f
            }

            canvas.drawText(
                "Halaman ${pageNumber + 1} dari $pageCount",
                450f,
                820f,
                normalPaint
            )

            document.finishPage(page)
        }

        val file = File(
            context.cacheDir,
            "laporan_keuangan.pdf"
        )

        file.outputStream().use {
            document.writeTo(it)
        }

        document.close()

        return file
    }

    // =====================================
    // 4. BACKUP DATABASE
    // =====================================

    fun backupDatabase(
        context: Context,
        database: AppDatabase
    ): File {

        val dbFile = context.getDatabasePath(
            "finance_database"
        )

        if (!dbFile.exists()) {
            throw IllegalStateException(
                "Database belum tersedia."
            )
        }

        database.openHelper.writableDatabase
            .query("PRAGMA wal_checkpoint(FULL)")
            .use { }

        val backupDirectory = File(
            context.getExternalFilesDir(null),
            "FinanceBackup"
        )

        if (!backupDirectory.exists()) {
            backupDirectory.mkdirs()
        }

        val backupFile = File(
            backupDirectory,
            "catatan_finansial_${System.currentTimeMillis()}.db"
        )

        dbFile.inputStream().use { input ->
            backupFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }

        return backupFile
    }

    // =====================================
    // 5. RESTORE DATABASE
    // =====================================

    fun restoreDatabase(
        context: Context,
        input: InputStream
    ) {

        val tempFile = File(
            context.cacheDir,
            "restore_temp.db"
        )

        input.use { source ->
            tempFile.outputStream().use { destination ->
                source.copyTo(destination)
            }
        }

        val checkDb = android.database.sqlite.SQLiteDatabase
            .openDatabase(
                tempFile.absolutePath,
                null,
                android.database.sqlite.SQLiteDatabase.OPEN_READONLY
            )

        try {

            val version = checkDb.version

            if (version != 2) {
                throw IllegalArgumentException(
                    "Versi database backup tidak sesuai."
                )
            }

            val integrity = checkDb.rawQuery(
                "PRAGMA integrity_check",
                null
            ).use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0)
                else "error"
            }

            if (integrity != "ok") {
                throw IllegalArgumentException(
                    "Database backup rusak."
                )
            }

            val tables = mutableSetOf<String>()

            checkDb.rawQuery(
                "SELECT name FROM sqlite_master WHERE type='table'",
                null
            ).use { cursor ->

                while (cursor.moveToNext()) {
                    tables.add(cursor.getString(0))
                }
            }

            if (
                "transactions" !in tables ||
                "budgets" !in tables
            ) {
                throw IllegalArgumentException(
                    "Struktur database tidak sesuai."
                )
            }

        } finally {
            checkDb.close()
        }

        AppDatabase.closeInstance()

        val destination = context.getDatabasePath(
            "finance_database"
        )

        destination.parentFile?.mkdirs()

        File(destination.absolutePath + "-wal").delete()
        File(destination.absolutePath + "-shm").delete()

        tempFile.copyTo(
            destination,
            overwrite = true
        )
    }

}
