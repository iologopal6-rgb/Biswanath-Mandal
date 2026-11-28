package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.arenaTextFieldColors
import com.example.ui.state.ForgotPasswordStep
import com.example.ui.state.ForgotPasswordUiState
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaCard
import com.example.ui.theme.ArenaDanger
import com.example.ui.theme.ArenaEmerald
import com.example.ui.theme.ArenaEmeraldSurface
import com.example.ui.theme.ArenaObsidian
import com.example.ui.theme.ArenaOrange
import com.example.ui.theme.ArenaSlate
import com.example.ui.theme.ArenaTextMuted
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
import com.example.ui.theme.ChakraPetchFontFamily

@Composable
fun ForgotPasswordDialog(
    state: ForgotPasswordUiState,
    onDismiss: () -> Unit,
    onMobileChanged: (String) -> Unit,
    onSendOtp: () -> Unit,
    onOtpChanged: (String) -> Unit,
    onVerifyOtp: () -> Unit,
    onChangeMobile: () -> Unit,
    onResetPassword: (newPassword: String, confirmPassword: String) -> Unit
) {
    var newPassword by rememberSaveable(state.targetPlayerId, state.step) { mutableStateOf("") }
    var confirmPassword by rememberSaveable(state.targetPlayerId, state.step) { mutableStateOf("") }
    var showNewPassword by rememberSaveable { mutableStateOf(false) }
    var showConfirmPassword by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ArenaCard,
        titleContentColor = ArenaTextPrimary,
        textContentColor = ArenaTextSecondary,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.LockReset,
                    contentDescription = null,
                    tint = ArenaOrange
                )
                Text(
                    text = stringResource(R.string.forgot_password_title),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StepIndicatorRow(currentStep = state.step)

                when (state.step) {
                    ForgotPasswordStep.ENTER_MOBILE -> {
                        Text(
                            text = stringResource(R.string.forgot_mobile_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = ArenaTextSecondary
                        )

                        OutlinedTextField(
                            value = state.mobileInput,
                            onValueChange = onMobileChanged,
                            label = { Text(stringResource(R.string.forgot_mobile_label)) },
                            placeholder = { Text(stringResource(R.string.auth_mobile_hint)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.PhoneAndroid,
                                    contentDescription = null,
                                    tint = ArenaOrange
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            colors = arenaTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("forgot_mobile_input")
                        )
                    }

                    ForgotPasswordStep.VERIFY_OTP -> {
                        Text(
                            text = stringResource(
                                R.string.forgot_otp_sent_to,
                                state.maskedMobile,
                                state.targetPlayerName
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = ArenaTextSecondary
                        )

                        state.generatedOtpPreview?.let { otpCode ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ArenaEmeraldSurface,
                                border = BorderStroke(1.dp, ArenaEmerald.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("forgot_otp_preview_banner")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Sms,
                                        contentDescription = null,
                                        tint = ArenaEmerald,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.forgot_otp_preview_badge, otpCode),
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = ChakraPetchFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = ArenaEmerald
                                        )
                                        Text(
                                            text = stringResource(R.string.forgot_otp_preview_expiry),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ArenaTextSecondary
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = state.otpInput,
                            onValueChange = onOtpChanged,
                            label = { Text(stringResource(R.string.forgot_otp_label)) },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.forgot_otp_hint),
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center
                                )
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                letterSpacing = 10.sp
                            ),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = arenaTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("forgot_otp_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = onChangeMobile,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("forgot_change_mobile_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.forgot_change_mobile_button),
                                    color = ArenaTextMuted
                                )
                            }
                            TextButton(
                                onClick = onSendOtp,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("forgot_resend_otp_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.forgot_resend_otp_button),
                                    color = ArenaOrange
                                )
                            }
                        }
                    }

                    ForgotPasswordStep.RESET_PASSWORD -> {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ArenaEmeraldSurface,
                            border = BorderStroke(1.dp, ArenaEmerald.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VerifiedUser,
                                    contentDescription = null,
                                    tint = ArenaEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.forgot_reset_subtitle, state.targetPlayerName),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ArenaEmerald
                                )
                            }
                        }

                        OutlinedTextField(
                            value = newPassword,
                            onValueChange = { newPassword = it },
                            label = { Text(stringResource(R.string.forgot_new_password_label)) },
                            singleLine = true,
                            visualTransformation = if (showNewPassword) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            trailingIcon = {
                                IconButton(onClick = { showNewPassword = !showNewPassword }) {
                                    Icon(
                                        imageVector = if (showNewPassword) {
                                            Icons.Filled.VisibilityOff
                                        } else {
                                            Icons.Filled.Visibility
                                        },
                                        contentDescription = null,
                                        tint = ArenaTextMuted
                                    )
                                }
                            },
                            colors = arenaTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("forgot_new_password_input")
                        )

                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it },
                            label = { Text(stringResource(R.string.forgot_confirm_password_label)) },
                            singleLine = true,
                            visualTransformation = if (showConfirmPassword) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            trailingIcon = {
                                IconButton(onClick = { showConfirmPassword = !showConfirmPassword }) {
                                    Icon(
                                        imageVector = if (showConfirmPassword) {
                                            Icons.Filled.VisibilityOff
                                        } else {
                                            Icons.Filled.Visibility
                                        },
                                        contentDescription = null,
                                        tint = ArenaTextMuted
                                    )
                                }
                            },
                            colors = arenaTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("forgot_confirm_password_input")
                        )
                    }
                }

                state.errorMessage?.let { errorText ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ArenaDanger.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, ArenaDanger.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("forgot_error_banner")
                    ) {
                        Text(
                            text = errorText,
                            style = MaterialTheme.typography.bodySmall,
                            color = ArenaDanger,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            when (state.step) {
                ForgotPasswordStep.ENTER_MOBILE -> {
                    Button(
                        onClick = onSendOtp,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ArenaOrange,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("forgot_send_otp_button")
                    ) {
                        Text(stringResource(R.string.forgot_send_otp_button))
                    }
                }

                ForgotPasswordStep.VERIFY_OTP -> {
                    Button(
                        onClick = onVerifyOtp,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ArenaEmerald,
                            contentColor = ArenaObsidian
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("forgot_verify_otp_button")
                    ) {
                        Text(stringResource(R.string.forgot_verify_otp_button))
                    }
                }

                ForgotPasswordStep.RESET_PASSWORD -> {
                    Button(
                        onClick = { onResetPassword(newPassword, confirmPassword) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ArenaOrange,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("forgot_reset_password_button")
                    ) {
                        Text(stringResource(R.string.forgot_reset_submit_button))
                    }
                }
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, ArenaBorder),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(stringResource(R.string.cancel), color = ArenaTextSecondary)
            }
        }
    )
}

@Composable
private fun StepIndicatorRow(currentStep: ForgotPasswordStep) {
    val steps = listOf(
        ForgotPasswordStep.ENTER_MOBILE to R.string.forgot_step_mobile,
        ForgotPasswordStep.VERIFY_OTP to R.string.forgot_step_otp,
        ForgotPasswordStep.RESET_PASSWORD to R.string.forgot_step_reset
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        steps.forEach { (step, labelRes) ->
            val isActive = step == currentStep
            val isCompleted = step.ordinal < currentStep.ordinal
            val bgColor = when {
                isActive -> ArenaOrange
                isCompleted -> ArenaEmeraldSurface
                else -> ArenaSlate
            }
            val textColor = when {
                isActive -> Color.White
                isCompleted -> ArenaEmerald
                else -> ArenaTextMuted
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = bgColor,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = stringResource(labelRes),
                    style = MaterialTheme.typography.labelSmall,
                    color = textColor,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp)
                )
            }
        }
    }
}
