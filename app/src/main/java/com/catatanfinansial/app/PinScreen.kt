package com.catatanfinansial.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val SecurityGreen = Color(0xFF087F5B)

private enum class PinMode {
    REGISTER,
    CONFIRM,
    LOGIN,
    RECOVERY,
    NEW_PIN,
    CONFIRM_NEW_PIN,
    SHOW_RECOVERY
}

@Composable
fun PinScreen(
    onUnlocked: () -> Unit
) {

    var mode by remember {

        mutableStateOf(
            if (AppSecurity.isPinRegistered(
                    androidx.compose.ui.platform.LocalContext.current
                )
            ) PinMode.LOGIN else PinMode.REGISTER
        )
    }

    val context = androidx.compose.ui.platform.LocalContext.current

    var pin by remember { mutableStateOf("") }

    var firstPin by remember { mutableStateOf("") }

    var recoveryCode by remember { mutableStateOf("") }

    var newRecoveryCode by remember { mutableStateOf("") }

    var message by remember { mutableStateOf("") }

    var newPin by remember { mutableStateOf("") }

    var loading by remember { mutableStateOf(false) }

    var showRecoveryCode by remember {
        mutableStateOf(false)
    }

    fun clearInputs() {
        pin = ""
        firstPin = ""
        newPin = ""
        recoveryCode = ""
        message = ""
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFFF4F8F6)
    ) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {

            Box(
                modifier = Modifier
                    .size(85.dp)
                    .background(
                        SecurityGreen,
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {

                Icon(
                    Icons.Default.AccountBalanceWallet,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(45.dp)
                )
            }

            Spacer(Modifier.height(20.dp))

            Text(
                "CATATAN FINANSIAL",
                fontSize = 14.sp,
                color = SecurityGreen,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(8.dp))

            when (mode) {

                PinMode.REGISTER -> {

                    SecurityTitle(
                        "Buat PIN Keamanan",
                        "Buat PIN 6 digit untuk melindungi catatan keuanganmu."
                    )

                    PinInput(
                        pin = pin,
                        onPinChange = {
                            pin = it
                            message = ""
                        }
                    )

                    SecurityButton(
                        text = "Lanjutkan",
                        enabled = pin.length == 6 && !loading
                    ) {

                        firstPin = pin
                        pin = ""
                        message = ""
                        mode = PinMode.CONFIRM
                    }
                }

                PinMode.CONFIRM -> {

                    SecurityTitle(
                        "Konfirmasi PIN",
                        "Masukkan kembali PIN yang sudah kamu buat."
                    )

                    PinInput(
                        pin = pin,
                        onPinChange = {
                            pin = it
                            message = ""
                        }
                    )

                    if (message.isNotEmpty()) {
                        ErrorMessage(message)
                    }

                    SecurityButton(
                        text = "Konfirmasi",
                        enabled = pin.length == 6 && !loading
                    ) {

                        if (pin == firstPin) {

                            loading = true

                            val code = AppSecurity.registerPin(
                                context,
                                pin
                            )

                            loading = false

                            if (code != null) {

                                newRecoveryCode = code
                                pin = ""
                                message = ""
                                mode = PinMode.SHOW_RECOVERY

                            } else {

                                message = "Pendaftaran PIN gagal."
                            }

                        } else {

                            message = "PIN tidak cocok. Silakan ulangi."
                            pin = ""
                        }
                    }
                }

                PinMode.LOGIN -> {

                    SecurityTitle(
                        "Selamat Datang Kembali",
                        "Masukkan PIN untuk membuka Catatan Finansial."
                    )

                    PinInput(
                        pin = pin,
                        onPinChange = {
                            pin = it
                            message = ""
                        }
                    )

                    if (message.isNotEmpty()) {
                        ErrorMessage(message)
                    }

                    SecurityButton(
                        text = "Masuk",
                        enabled = pin.length == 6 && !loading
                    ) {

                        loading = true

                        when (
                            val result = AppSecurity.verifyPin(
                                context,
                                pin
                            )
                        ) {

                            is AppSecurity.VerificationResult.Success -> {

                                onUnlocked()
                            }

                            is AppSecurity.VerificationResult.Invalid -> {

                                message = "PIN salah. Silakan coba kembali."
                                pin = ""
                            }

                            is AppSecurity.VerificationResult.Locked -> {

                                val minutes =
                                    (result.remainingMillis + 59999) / 60000

                                message =
                                    "Terlalu banyak percobaan. Coba lagi dalam $minutes menit."

                                pin = ""
                            }
                        }

                        loading = false
                    }

                    TextButton(
                        onClick = {
                            clearInputs()
                            mode = PinMode.RECOVERY
                        }
                    ) {
                        Text(
                            "Lupa PIN?",
                            color = SecurityGreen
                        )
                    }
                }

                PinMode.RECOVERY -> {

                    SecurityTitle(
                        "Pemulihan PIN",
                        "Masukkan kode pemulihan yang kamu simpan saat pendaftaran."
                    )

                    OutlinedTextField(
                        value = recoveryCode,
                        onValueChange = {
                            recoveryCode = it
                                .filter {
                                    it.isLetterOrDigit() || it == '-'
                                }
                                .uppercase()
                                .take(40)

                            message = ""
                        },
                        label = {
                            Text("Kode pemulihan")
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (message.isNotEmpty()) {
                        ErrorMessage(message)
                    }

                    SecurityButton(
                        text = "Lanjutkan",
                        enabled = recoveryCode.length == 40
                    ) {

                        mode = PinMode.NEW_PIN
                    }

                    TextButton(
                        onClick = {
                            clearInputs()
                            mode = PinMode.LOGIN
                        }
                    ) {
                        Text("Kembali ke Login")
                    }
                }

                PinMode.NEW_PIN -> {

                    SecurityTitle(
                        "Buat PIN Baru",
                        "Masukkan PIN baru sebanyak 6 digit."
                    )

                    PinInput(
                        pin = pin,
                        onPinChange = {
                            pin = it
                        }
                    )

                    SecurityButton(
                        text = "Lanjutkan",
                        enabled = pin.length == 6
                    ) {

                        newPin = pin
                        pin = ""
                        mode = PinMode.CONFIRM_NEW_PIN
                    }
                }

                PinMode.CONFIRM_NEW_PIN -> {

                    SecurityTitle(
                        "Konfirmasi PIN Baru",
                        "Masukkan kembali PIN baru kamu."
                    )

                    PinInput(
                        pin = pin,
                        onPinChange = {
                            pin = it
                            message = ""
                        }
                    )

                    if (message.isNotEmpty()) {
                        ErrorMessage(message)
                    }

                    SecurityButton(
                        text = "Reset PIN",
                        enabled = pin.length == 6 && !loading
                    ) {

                        if (pin != newPin) {

                            message = "PIN baru tidak cocok."
                            pin = ""

                        } else {

                            loading = true

                            val code = AppSecurity.resetPinWithRecovery(
                                context,
                                recoveryCode,
                                pin
                            )

                            loading = false

                            if (code != null) {

                                newRecoveryCode = code
                                pin = ""
                                message = ""
                                mode = PinMode.SHOW_RECOVERY

                            } else {

                                message =
                                    "Kode pemulihan salah atau proses gagal."
                                pin = ""
                            }
                        }
                    }
                }

                PinMode.SHOW_RECOVERY -> {

                    SecurityTitle(
                        "Simpan Kode Pemulihan",
                        "Kode ini digunakan jika kamu lupa PIN. Simpan di tempat aman."
                    )

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFFE0F5EA)
                        )
                    ) {

                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {

                            Icon(
                                Icons.Default.Security,
                                contentDescription = null,
                                tint = SecurityGreen,
                                modifier = Modifier.size(35.dp)
                            )

                            Spacer(Modifier.height(12.dp))

                            Text(
                                newRecoveryCode,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = Color(0xFF075C43),
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Text(
                        "Jangan bagikan kode ini kepada orang lain. " +
                            "Kode lama tidak berlaku setelah pemulihan PIN.",
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        Checkbox(
                            checked = showRecoveryCode,
                            onCheckedChange = {
                                showRecoveryCode = it
                            }
                        )

                        Text(
                            "Saya sudah menyimpan kode pemulihan."
                        )
                    }

                    SecurityButton(
                        text = "Masuk Aplikasi",
                        enabled = showRecoveryCode
                    ) {

                        showRecoveryCode = false
                        clearInputs()
                        onUnlocked()
                    }
                }
            }
        }
    }
}

@Composable
private fun SecurityTitle(
    title: String,
    description: String
) {

    Text(
        title,
        fontSize = 23.sp,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center
    )

    Spacer(Modifier.height(8.dp))

    Text(
        description,
        fontSize = 13.sp,
        color = Color.Gray,
        textAlign = TextAlign.Center
    )

    Spacer(Modifier.height(25.dp))
}

@Composable
private fun PinInput(
    pin: String,
    onPinChange: (String) -> Unit
) {

    OutlinedTextField(
        value = pin,
        onValueChange = {
            onPinChange(
                it.filter(Char::isDigit).take(6)
            )
        },
        modifier = Modifier.fillMaxWidth(),
        label = {
            Text("PIN 6 digit")
        },
        leadingIcon = {
            Icon(
                Icons.Default.Lock,
                contentDescription = null
            )
        },
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.NumberPassword
        ),
        singleLine = true,
        shape = RoundedCornerShape(15.dp)
    )
}

@Composable
private fun SecurityButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit
) {

    Spacer(Modifier.height(18.dp))

    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = SecurityGreen
        ),
        shape = RoundedCornerShape(15.dp)
    ) {

        Text(
            text,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun ErrorMessage(
    message: String
) {

    Spacer(Modifier.height(10.dp))

    Text(
        message,
        color = Color.Red,
        fontSize = 12.sp,
        textAlign = TextAlign.Center
    )
}
