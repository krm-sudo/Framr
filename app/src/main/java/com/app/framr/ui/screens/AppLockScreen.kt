package com.app.framr.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.fragment.app.FragmentActivity
import com.app.framr.data.AppLanguage
import com.app.framr.data.AppLockManager
import com.app.framr.data.AppLockType
import com.app.framr.ui.components.LiquidGlassModalOverlay
import com.app.framr.ui.components.bouncyClickable
import com.app.framr.ui.i18n.LocalStrings
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val LockAccentBlue = Color(0xFF0A84FF)

/**
 * Full-screen iOS 26 style App Lock / Vault PIN overlay.
 * - Supports DEVICE_CREDENTIAL (Face ID / Fingerprint + automatic Device PIN/Pattern/Password fallback)
 * - Supports CUSTOM_PIN (4-digit PIN verified via PBKDF2-HMAC-SHA256) + optional quick biometric button.
 */
@Composable
fun AppLockOverlay(
    activity: FragmentActivity,
    lockType: AppLockType,
    pinHash: String,
    allowBiometricWithPin: Boolean,
    title: String,
    subtitle: String,
    allowDismiss: Boolean = false,
    onDismiss: () -> Unit = {},
    onUnlocked: () -> Unit
) {
    val strings = LocalStrings.current
    val isId = strings.language == AppLanguage.INDONESIAN
    val bgColor = MaterialTheme.colorScheme.background
    val isDark = bgColor.luminance() < 0.5f
    val onBg = MaterialTheme.colorScheme.onBackground
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var enteredPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var failedAttempts by remember { mutableIntStateOf(0) }
    var cooldownUntilMs by remember { mutableLongStateOf(0L) }
    var cooldownSecLeft by remember { mutableIntStateOf(0) }
    var verifying by remember { mutableStateOf(false) }

    val shakeX = remember { Animatable(0f) }
    val canBiometricQuick = remember(activity) { AppLockManager.canUseBiometricOnly(activity) }

    LaunchedEffect(cooldownUntilMs) {
        while (cooldownUntilMs > System.currentTimeMillis()) {
            cooldownSecLeft = (((cooldownUntilMs - System.currentTimeMillis()) + 999L) / 1000L).toInt()
            delay(250L)
        }
        cooldownSecLeft = 0
    }

    fun triggerDeviceUnlock() {
        AppLockManager.authenticateWithDeviceLock(
            activity = activity,
            title = title,
            subtitle = subtitle,
            onSuccess = onUnlocked,
            onError = { msg ->
                if (!msg.isNullOrBlank()) {
                    errorMsg = msg
                }
            }
        )
    }

    fun triggerQuickBiometric() {
        AppLockManager.authenticateBiometricQuick(
            activity = activity,
            title = title,
            subtitle = if (isId) "Gunakan Face ID atau sidik jari" else "Use Face ID or fingerprint",
            negativeButtonText = if (isId) "Gunakan PIN" else "Use PIN",
            onSuccess = onUnlocked
        )
    }

    // Auto-prompt once when overlay opens
    LaunchedEffect(lockType) {
        delay(120L)
        if (lockType == AppLockType.DEVICE_CREDENTIAL) {
            triggerDeviceUnlock()
        } else if (lockType == AppLockType.CUSTOM_PIN && allowBiometricWithPin && canBiometricQuick) {
            triggerQuickBiometric()
        }
    }

    BackHandler(enabled = true) {
        if (allowDismiss) {
            onDismiss()
        } else {
            activity.moveTaskToBack(true)
        }
    }

    Box(
        modifier = Modifier
            .zIndex(100f)
            .fillMaxSize()
            .background(bgColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Color.White.copy(alpha = 0.11f) else Color.Black.copy(alpha = 0.06f))
                    .border(
                        width = 0.8.dp,
                        color = if (isDark) Color.White.copy(alpha = 0.24f) else Color.Black.copy(alpha = 0.10f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = LockAccentBlue,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = title,
                color = onBg,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                color = muted,
                fontSize = 13.5.sp,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(26.dp))

            if (lockType == AppLockType.DEVICE_CREDENTIAL) {
                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg ?: "",
                        color = Color(0xFFFF453A),
                        fontSize = 12.5.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(LockAccentBlue)
                        .bouncyClickable { triggerDeviceUnlock() }
                        .padding(horizontal = 28.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (isId) "Buka Kunci" else "Unlock",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (allowDismiss) {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = if (isId) "Batal" else "Cancel",
                        color = muted,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            } else {
                // 4-Digit PIN dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.graphicsLayer { translationX = shakeX.value }
                ) {
                    repeat(4) { idx ->
                        val filled = idx < enteredPin.length
                        Box(
                            modifier = Modifier
                                .size(15.dp)
                                .clip(CircleShape)
                                .background(
                                    if (filled) LockAccentBlue else Color.Transparent
                                )
                                .border(
                                    width = 1.5.dp,
                                    color = if (filled) LockAccentBlue else onBg.copy(alpha = 0.35f),
                                    shape = CircleShape
                                )
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                val statusLine = when {
                    cooldownSecLeft > 0 -> if (isId) "Tunggu ${cooldownSecLeft} dtk sebelum mencoba lagi" else "Wait ${cooldownSecLeft}s before trying again"
                    !errorMsg.isNullOrBlank() -> errorMsg ?: ""
                    else -> " "
                }
                Text(
                    text = statusLine,
                    color = if (cooldownSecLeft > 0 || !errorMsg.isNullOrBlank()) Color(0xFFFF453A) else Color.Transparent,
                    fontSize = 12.5.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(18.dp))

                PinKeypad(
                    isDark = isDark,
                    onBg = onBg,
                    enabled = cooldownSecLeft == 0 && !verifying,
                    showBiometricButton = allowBiometricWithPin && canBiometricQuick,
                    onDigit = { digit ->
                        if (enteredPin.length >= 4 || verifying || cooldownSecLeft > 0) return@PinKeypad
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        errorMsg = null
                        val next = enteredPin + digit
                        enteredPin = next
                        if (next.length == 4) {
                            verifying = true
                            scope.launch {
                                val ok = withContext(Dispatchers.Default) {
                                    AppLockManager.verifyPin(next, pinHash)
                                }
                                verifying = false
                                if (ok) {
                                    failedAttempts = 0
                                    enteredPin = ""
                                    onUnlocked()
                                } else {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    failedAttempts += 1
                                    enteredPin = ""
                                    errorMsg = if (isId) "PIN salah, coba lagi" else "Wrong PIN, try again"
                                    if (failedAttempts >= 5) {
                                        cooldownUntilMs = System.currentTimeMillis() + 15_000L
                                        failedAttempts = 0
                                    }
                                    for (dx in listOf(-14f, 14f, -10f, 10f, -5f, 0f)) {
                                        shakeX.animateTo(dx, tween(38, easing = FastOutSlowInEasing))
                                    }
                                }
                            }
                        }
                    },
                    onBackspace = {
                        if (enteredPin.isNotEmpty()) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            enteredPin = enteredPin.dropLast(1)
                        }
                    },
                    onBiometricClick = { triggerQuickBiometric() }
                )

                if (allowDismiss) {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = if (isId) "Batal" else "Cancel",
                        color = muted,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun PinSetupModalOverlay(
    visible: Boolean,
    hazeState: HazeState,
    liquidGlassEnabled: Boolean,
    reduceDynamicBlur: Boolean,
    onDismiss: () -> Unit,
    onPinConfirmed: (String) -> Unit
) {
    val strings = LocalStrings.current
    val isId = strings.language == AppLanguage.INDONESIAN
    val bgColor = MaterialTheme.colorScheme.background
    val isDark = bgColor.luminance() < 0.5f
    val onBg = MaterialTheme.colorScheme.onBackground
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val haptic = LocalHapticFeedback.current

    var firstPin by remember(visible) { mutableStateOf<String?>(null) }
    var currentPin by remember(visible) { mutableStateOf("") }
    var errorText by remember(visible) { mutableStateOf<String?>(null) }

    LiquidGlassModalOverlay(
        visible = visible,
        hazeState = hazeState,
        liquidGlassEnabled = liquidGlassEnabled,
        reduceDynamicBlur = reduceDynamicBlur,
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (firstPin == null) {
                    if (isId) "Buat PIN 4 Digit" else "Create 4-Digit PIN"
                } else {
                    if (isId) "Konfirmasi PIN 4 Digit" else "Confirm 4-Digit PIN"
                },
                color = onBg,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (firstPin == null) {
                    if (isId) "Masukkan 4 angka untuk mengunci Framr" else "Enter 4 digits to lock Framr"
                } else {
                    if (isId) "Masukkan ulang PIN yang sama" else "Re-enter the same PIN"
                },
                color = muted,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(18.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                repeat(4) { idx ->
                    val filled = idx < currentPin.length
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(if (filled) LockAccentBlue else Color.Transparent)
                            .border(
                                width = 1.5.dp,
                                color = if (filled) LockAccentBlue else onBg.copy(alpha = 0.35f),
                                shape = CircleShape
                            )
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = errorText ?: " ",
                color = if (errorText != null) Color(0xFFFF453A) else Color.Transparent,
                fontSize = 12.sp
            )
            Spacer(Modifier.height(10.dp))

            PinKeypad(
                isDark = isDark,
                onBg = onBg,
                enabled = true,
                showBiometricButton = false,
                compact = true,
                onDigit = { digit ->
                    if (currentPin.length >= 4) return@PinKeypad
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    errorText = null
                    val next = currentPin + digit
                    currentPin = next
                    if (next.length == 4) {
                        val first = firstPin
                        if (first == null) {
                            firstPin = next
                            currentPin = ""
                        } else if (first == next) {
                            onPinConfirmed(next)
                        } else {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            errorText = if (isId) "PIN tidak cocok, ulangi dari awal" else "PINs don't match, try again"
                            firstPin = null
                            currentPin = ""
                        }
                    }
                },
                onBackspace = {
                    if (currentPin.isNotEmpty()) {
                        currentPin = currentPin.dropLast(1)
                    }
                },
                onBiometricClick = {}
            )

            Spacer(Modifier.height(12.dp))
            Text(
                text = if (isId) "Batal" else "Cancel",
                color = muted,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun PinKeypad(
    isDark: Boolean,
    onBg: Color,
    enabled: Boolean,
    showBiometricButton: Boolean,
    compact: Boolean = false,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onBiometricClick: () -> Unit
) {
    val keySize = if (compact) 58.dp else 70.dp
    val rowGap = if (compact) 10.dp else 14.dp
    val colGap = if (compact) 18.dp else 22.dp
    val keyBg = if (isDark) Color.White.copy(alpha = 0.11f) else Color.Black.copy(alpha = 0.06f)
    val keyBorder = if (isDark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.08f)

    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9")
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(rowGap),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(colGap)) {
                row.forEach { digit ->
                    Box(
                        modifier = Modifier
                            .size(keySize)
                            .clip(CircleShape)
                            .background(keyBg)
                            .border(0.8.dp, keyBorder, CircleShape)
                            .bouncyClickable(enabled = enabled) { onDigit(digit) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = digit,
                            color = onBg,
                            fontSize = if (compact) 21.sp else 25.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(colGap)) {
            if (showBiometricButton) {
                Box(
                    modifier = Modifier
                        .size(keySize)
                        .clip(CircleShape)
                        .background(keyBg)
                        .border(0.8.dp, keyBorder, CircleShape)
                        .bouncyClickable(enabled = enabled) { onBiometricClick() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Fingerprint,
                        contentDescription = "Biometric",
                        tint = LockAccentBlue,
                        modifier = Modifier.size(26.dp)
                    )
                }
            } else {
                Spacer(Modifier.size(keySize))
            }

            Box(
                modifier = Modifier
                    .size(keySize)
                    .clip(CircleShape)
                    .background(keyBg)
                    .border(0.8.dp, keyBorder, CircleShape)
                    .bouncyClickable(enabled = enabled) { onDigit("0") },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "0",
                    color = onBg,
                    fontSize = if (compact) 21.sp else 25.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Box(
                modifier = Modifier
                    .size(keySize)
                    .clip(CircleShape)
                    .bouncyClickable(enabled = enabled) { onBackspace() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Backspace,
                    contentDescription = "Backspace",
                    tint = onBg.copy(alpha = 0.8f),
                    modifier = Modifier.size(23.dp)
                )
            }
        }
    }
}
