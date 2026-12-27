package com.catatanfinansial.app

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient

object FinancePrintManager {

    fun printReport(
        context: Context,
        transactions: List<Transaction>
    ) {

        val webView = WebView(context)

        val formatter = java.text.NumberFormat
            .getCurrencyInstance(
                java.util.Locale("id", "ID")
            )

        val rows = transactions.joinToString("") {

            """
            <tr>
                <td>${escapeHtml(it.title)}</td>
                <td>${escapeHtml(it.category)}</td>
                <td>${if (it.income) "Masuk" else "Keluar"}</td>
                <td>${formatter.format(it.amount)}</td>
            </tr>
            """.trimIndent()
        }

        val html = """
            <html>
            <head>
                <meta charset="UTF-8">
                <style>
                    body {
                        font-family: sans-serif;
                        padding: 20px;
                    }

                    h1 {
                        color: #087F5B;
                    }

                    table {
                        width: 100%;
                        border-collapse: collapse;
                    }

                    th, td {
                        border: 1px solid #ddd;
                        padding: 8px;
                        text-align: left;
                    }

                    th {
                        background: #087F5B;
                        color: white;
                    }
                </style>
            </head>

            <body>

                <h1>Catatan Finansial</h1>

                <p>Laporan Transaksi Keuangan</p>

                <table>
                    <tr>
                        <th>Judul</th>
                        <th>Kategori</th>
                        <th>Jenis</th>
                        <th>Jumlah</th>
                    </tr>

                    $rows

                </table>

            </body>
            </html>
        """.trimIndent()

        webView.webViewClient = object : WebViewClient() {

            override fun onPageFinished(
                view: WebView?,
                url: String?
            ) {

                val printManager = context.getSystemService(
                    Context.PRINT_SERVICE
                ) as PrintManager

                val adapter = webView.createPrintDocumentAdapter(
                    "Catatan_Finansial"
                )

                printManager.print(
                    "Laporan Catatan Finansial",
                    adapter,
                    PrintAttributes.Builder().build()
                )
            }
        }

        webView.loadDataWithBaseURL(
            null,
            html,
            "text/HTML",
            "UTF-8",
            null
        )
    }

    private fun escapeHtml(value: String): String {

        return value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
    }
}
