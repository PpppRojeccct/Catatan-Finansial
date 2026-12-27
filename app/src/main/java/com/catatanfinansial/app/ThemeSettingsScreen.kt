package com.catatanfinansial.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext

@Composable
fun ThemeSettingsScreen() {

val context = LocalContext.current

val selectedTheme by
    ThemeManager.selectedTheme.collectAsState()

Column(
    modifier = Modifier
        .fillMaxSize()
        .background(selectedTheme.background)
        .padding(20.dp)
) {

    Text(
        "Personalisasi Tampilan",
        fontSize = 23.sp,
        fontWeight = FontWeight.Bold,
        color = selectedTheme.text
    )

    Spacer(Modifier.height(8.dp))

    Text(
        "Pilih tema yang paling nyaman untuk digunakan.",
        fontSize = 13.sp,
        color = selectedTheme.text.copy(alpha = 0.65f)
    )

    Spacer(Modifier.height(25.dp))

    selectedTheme.let { theme ->

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = theme.surface
            )
        ) {

            Column(
                Modifier.padding(18.dp)
            ) {

                Text(
                    "Pratinjau Tema",
                    color = theme.text,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(15.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Icon(
                        Icons.Default.Palette,
                        contentDescription = null,
                        tint = theme.primary,
                        modifier = Modifier.size(35.dp)
                    )

                    Spacer(Modifier.width(12.dp))

                    Column {

                        Text(
                            "Catatan Finansial",
                            color = theme.text,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "Tampilan profesional",
                            color = theme.text.copy(alpha = 0.6f),
                            fontSize = 12.sp
                        )
                    }
                }

                Spacer(Modifier.height(15.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .background(
                            theme.primary,
                            RoundedCornerShape(50)
                        )
                )
            }
        }
    }

    Spacer(Modifier.height(25.dp))

    Text(
        "Pilih Tema",
        fontWeight = FontWeight.Bold,
        color = selectedTheme.text,
        fontSize = 17.sp
    )

    Spacer(Modifier.height(15.dp))

    ThemeManager.themes.forEach { theme ->

        val isSelected =
            selectedTheme.id == theme.id

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .clickable {
                    ThemeManager.selectTheme(
                        context,
                        theme
                    )
                },
            colors = CardDefaults.cardColors(
                containerColor = theme.surface
            ),
            shape = RoundedCornerShape(15.dp)
        ) {

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(15.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {

                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(
                            theme.primary,
                            CircleShape
                        )
                )

                Spacer(Modifier.width(15.dp))

                Column(
                    modifier = Modifier.weight(1f)
                ) {

                    Text(
                        theme.name,
                        fontWeight = FontWeight.Bold,
                        color = theme.text
                    )

                    Text(
                        "Tema ${theme.name}",
                        fontSize = 11.sp,
                        color = theme.text.copy(alpha = 0.6f)
                    )
                }

                if (isSelected) {

                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = "Tema aktif",
                        tint = theme.primary
                    )
                }
            }
        }
    }
}

}
