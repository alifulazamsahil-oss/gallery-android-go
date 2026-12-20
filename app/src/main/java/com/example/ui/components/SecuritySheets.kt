package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.WatercolorTheme
import kotlin.math.roundToInt

/**
 * First-launch / Change PIN bottom sheet with adaptive contrast in Light & Deep Transparency modes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecuritySetupSheet(
    isChangeMode: Boolean,
    errorMessage: String?,
    onSave: (String) -> Unit,
    onSetLater: () -> Unit,
    onClearError: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tokens = WatercolorTheme.tokens
    val fieldBg = if (tokens.isDeepMode) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.78f)
    val fieldBgUnfocused = if (tokens.isDeepMode) Color.White.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.62f)

    var usePasswordMode by remember { mutableStateOf(false) }
    var secret by remember { mutableStateOf("") }
    var confirmSecret by remember { mutableStateOf("") }
    var showSecret by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val activeError = localError ?: errorMessage

    ModalBottomSheet(
        onDismissRequest = onSetLater,
        sheetState = sheetState,
        containerColor = tokens.sheetSurface,
        scrimColor = Color.Black.copy(alpha = if (tokens.isDeepMode) 0.50f else 0.28f),
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        modifier = Modifier.testTag("security_setup_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            WatercolorApertureLogo(
                modifier = Modifier.size(60.dp),
                contentDescriptionText = "Gallery Watercolor Aperture logo"
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (isChangeMode) "Change PIN or Password" else "Secure Locked Folder",
                    style = MaterialTheme.typography.headlineSmall,
                    color = tokens.inkPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (isChangeMode) {
                        "Create a new 4–6 digit PIN or password to update your lock."
                    } else {
                        "Set a 4–6 digit PIN or password now, or choose Set Later anytime in Collections."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary,
                    textAlign = TextAlign.Center
                )
            }

            WatercolorGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ModePill(
                        label = "4–6 Digit PIN",
                        selected = !usePasswordMode,
                        onClick = {
                            usePasswordMode = false
                            secret = ""
                            confirmSecret = ""
                            localError = null
                            onClearError()
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "mode_pin_pill"
                    )
                    ModePill(
                        label = "Password",
                        selected = usePasswordMode,
                        onClick = {
                            usePasswordMode = true
                            secret = ""
                            confirmSecret = ""
                            localError = null
                            onClearError()
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "mode_password_pill"
                    )
                }
            }

            val visualTransform = if (showSecret) VisualTransformation.None else PasswordVisualTransformation()
            val keyboardType = if (usePasswordMode) KeyboardType.Password else KeyboardType.NumberPassword
            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = tokens.inkPrimary,
                unfocusedTextColor = tokens.inkPrimary,
                focusedBorderColor = tokens.primaryColor,
                unfocusedBorderColor = tokens.hairlineStroke,
                focusedLabelColor = tokens.primaryTextColor,
                unfocusedLabelColor = tokens.inkSecondary,
                focusedContainerColor = fieldBg,
                unfocusedContainerColor = fieldBgUnfocused,
                cursorColor = tokens.primaryColor
            )

            OutlinedTextField(
                value = secret,
                onValueChange = { raw ->
                    val filtered = if (usePasswordMode) raw.take(24) else raw.filter { it.isDigit() }.take(6)
                    secret = filtered
                    localError = null
                    onClearError()
                },
                label = { Text(if (usePasswordMode) "New password" else "New 4–6 digit PIN") },
                singleLine = true,
                visualTransformation = visualTransform,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                trailingIcon = {
                    IconButton(onClick = { showSecret = !showSecret }) {
                        Icon(
                            imageVector = if (showSecret) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = if (showSecret) "Hide input" else "Show input",
                            tint = tokens.inkSecondary
                        )
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("security_secret_input")
            )

            OutlinedTextField(
                value = confirmSecret,
                onValueChange = { raw ->
                    val filtered = if (usePasswordMode) raw.take(24) else raw.filter { it.isDigit() }.take(6)
                    confirmSecret = filtered
                    localError = null
                    onClearError()
                },
                label = { Text(if (usePasswordMode) "Confirm password" else "Confirm PIN") },
                singleLine = true,
                visualTransformation = visualTransform,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                isError = activeError != null,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("security_confirm_input")
            )

            if (activeError != null) {
                Text(
                    text = activeError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("security_setup_error")
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(tokens.primaryColor.copy(alpha = if (tokens.isDeepMode) 0.16f else 0.08f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Shield,
                    contentDescription = null,
                    tint = tokens.primaryTextColor,
                    modifier = Modifier.size(16.dp).padding(top = 2.dp)
                )
                Text(
                    text = "Saved as a salted SHA-256 hash — never stored in plaintext. Production Android builds wrap keys in Android Keystore.",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.inkSecondary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onSetLater,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, tokens.hairlineStroke),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("security_set_later_button")
                ) {
                    Text(
                        text = if (isChangeMode) "Cancel" else "Set Later",
                        color = tokens.inkPrimary,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Button(
                    onClick = {
                        when {
                            secret.length < 4 -> {
                                localError = if (usePasswordMode) "Enter at least 4 characters." else "Enter a 4–6 digit PIN."
                            }
                            !usePasswordMode && secret.any { !it.isDigit() } -> {
                                localError = "PIN must contain digits only."
                            }
                            secret != confirmSecret -> {
                                localError = "Entries do not match. Please confirm again."
                            }
                            else -> onSave(secret)
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.primaryColor,
                        contentColor = tokens.onPrimaryColor
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("security_save_button")
                ) {
                    Text(
                        text = if (isChangeMode) "Update" else "Save PIN",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

/**
 * Adaptive-contrast verification bottom sheet for unlocking Locked Folder or confirming PIN changes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecurityVerifySheet(
    title: String,
    subtitle: String,
    confirmLabel: String,
    errorMessage: String?,
    onVerify: (String) -> Unit,
    onDismiss: () -> Unit,
    onClearError: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tokens = WatercolorTheme.tokens
    var input by remember { mutableStateOf("") }
    var showText by remember { mutableStateOf(false) }

    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(errorMessage) {
        if (errorMessage != null) {
            shakeOffset.snapTo(0f)
            listOf(-16f, 16f, -10f, 10f, -4f, 0f).forEach { target ->
                shakeOffset.animateTo(target, animationSpec = tween(durationMillis = 48))
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.sheetSurface,
        scrimColor = Color.Black.copy(alpha = if (tokens.isDeepMode) 0.50f else 0.28f),
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        modifier = Modifier.testTag("security_verify_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                WatercolorApertureLogo(
                    modifier = Modifier.size(60.dp),
                    contentDescriptionText = "Gallery Watercolor Aperture logo"
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(tokens.primaryColor)
                        .border(2.dp, tokens.sheetSurface, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = tokens.onPrimaryColor,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = tokens.inkPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary,
                    textAlign = TextAlign.Center
                )
            }

            OutlinedTextField(
                value = input,
                onValueChange = {
                    input = it.take(24)
                    onClearError()
                },
                label = { Text("Enter PIN or password") },
                singleLine = true,
                isError = errorMessage != null,
                visualTransformation = if (showText) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    IconButton(onClick = { showText = !showText }) {
                        Icon(
                            imageVector = if (showText) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = if (showText) "Hide input" else "Show input",
                            tint = tokens.inkSecondary
                        )
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = tokens.inkPrimary,
                    unfocusedTextColor = tokens.inkPrimary,
                    focusedBorderColor = tokens.primaryColor,
                    unfocusedBorderColor = tokens.hairlineStroke,
                    focusedLabelColor = tokens.primaryTextColor,
                    unfocusedLabelColor = tokens.inkSecondary,
                    focusedContainerColor = if (tokens.isDeepMode) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.78f),
                    unfocusedContainerColor = if (tokens.isDeepMode) Color.White.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.62f),
                    cursorColor = tokens.primaryColor
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                    .testTag("security_verify_input")
            )

            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.testTag("security_verify_error")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, tokens.hairlineStroke),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("security_verify_cancel")
                ) {
                    Text(text = "Cancel", color = tokens.inkPrimary)
                }
                Button(
                    onClick = { onVerify(input) },
                    enabled = input.isNotEmpty(),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.primaryColor,
                        contentColor = tokens.onPrimaryColor
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("security_verify_submit")
                ) {
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(confirmLabel)
                }
            }
        }
    }
}

@Composable
private fun ModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    val tokens = WatercolorTheme.tokens
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(shape)
            .background(if (selected) tokens.primaryColor else Color.Transparent)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) tokens.onPrimaryColor else tokens.inkSecondary,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}
