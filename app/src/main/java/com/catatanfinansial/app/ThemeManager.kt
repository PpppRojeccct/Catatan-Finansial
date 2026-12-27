package com.catatanfinansial.app

import android.content.Context
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class FinanceTheme(
val id: String,
val name: String,
val primary: Color,
val background: Color,
val surface: Color,
val text: Color,
val secondary: Color
)

object ThemeManager {

private const val PREF_NAME = "finance_theme"
private const val THEME_KEY = "selected_theme"

val themes = listOf(

    FinanceTheme(
        "emerald",
        "Emerald",
        Color(0xFF087F5B),
        Color(0xFFF4F8F6),
        Color.White,
        Color(0xFF172B24),
        Color(0xFF20B879)
    ),

    FinanceTheme(
        "midnight",
        "Midnight",
        Color(0xFF4385E8),
        Color(0xFF101827),
        Color(0xFF1D2939),
        Color.White,
        Color(0xFF75A7FF)
    ),

    FinanceTheme(
        "ocean",
        "Ocean",
        Color(0xFF087EBD),
        Color(0xFFEFF8FF),
        Color.White,
        Color(0xFF123047),
        Color(0xFF38BDF8)
    ),

    FinanceTheme(
        "lavender",
        "Lavender",
        Color(0xFF815AC0),
        Color(0xFFF6F0FF),
        Color.White,
        Color(0xFF382653),
        Color(0xFFB69AE8)
    ),

    FinanceTheme(
        "sunset",
        "Sunset",
        Color(0xFFE67E22),
        Color(0xFFFFF6ED),
        Color.White,
        Color(0xFF59351D),
        Color(0xFFFFAA55)
    ),

    FinanceTheme(
        "rose",
        "Rose",
        Color(0xFFDB5580),
        Color(0xFFFFF1F5),
        Color.White,
        Color(0xFF542536),
        Color(0xFFFF91B4)
    ),

    FinanceTheme(
        "forest",
        "Forest",
        Color(0xFF356B45),
        Color(0xFFEDF4EC),
        Color.White,
        Color(0xFF183A24),
        Color(0xFF75A879)
    ),

    FinanceTheme(
        "minimalist",
        "Minimalist",
        Color(0xFF444444),
        Color(0xFFF5F5F5),
        Color.White,
        Color(0xFF222222),
        Color(0xFF999999)
    )
)

private val _selectedTheme = MutableStateFlow(themes[0])

val selectedTheme: StateFlow<FinanceTheme> =
    _selectedTheme.asStateFlow()

fun loadTheme(context: Context) {

    val preferences = context.getSharedPreferences(
        PREF_NAME,
        Context.MODE_PRIVATE
    )

    val savedId = preferences.getString(
        THEME_KEY,
        "emerald"
    )

    _selectedTheme.value =
        themes.find { it.id == savedId } ?: themes[0]
}

fun selectTheme(
    context: Context,
    theme: FinanceTheme
) {

    context.getSharedPreferences(
        PREF_NAME,
        Context.MODE_PRIVATE
    )
        .edit()
        .putString(THEME_KEY, theme.id)
        .apply()

    _selectedTheme.value = theme
}

}
