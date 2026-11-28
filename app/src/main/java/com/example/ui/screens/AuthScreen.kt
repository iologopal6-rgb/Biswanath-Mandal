package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.repository.ArenaConfig
import com.example.ui.components.arenaTextFieldColors
import com.example.ui.state.ForgotPasswordUiState
import com.example.ui.theme.ArenaBorder
import com.example.ui.theme.ArenaCard
import com.example.ui.theme.ArenaEmerald
import com.example.ui.theme.ArenaObsidian
import com.example.ui.theme.ArenaOrange
import com.example.ui.theme.ArenaOrangeDeep
import com.example.ui.theme.ArenaSlate
import com.example.ui.theme.ArenaTextMuted
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
import com.example.ui.theme.ChakraPetchFontFamily

private enum class AuthTab {
    PLAYER_LOGIN,
    SIGN_UP,
    ADMIN_LOGIN
}

@Composable
fun AuthScreen(
    config: ArenaConfig,
    forgotPasswordState: ForgotPasswordUiState,
    onPlayerLogin: (identifier: String, password: String) -> Unit,
    onPlayerSignUp: (name: String, identifier: String, mobileNumber: String, ffUid: String, password: String, referCode: String) -> Unit,
    onOpenForgotPassword: () -> Unit,
    onDismissForgotPassword: () -> Unit,
    onForgotMobileChanged: (String) -> Unit,
    onSendForgotPasswordOtp: () -> Unit,
    onForgotOtpChanged: (String) -> Unit,
    onVerifyForgotPasswordOtp: () -> Unit,
    onChangeForgotMobileStep: () -> Unit,
    onResetPasswordWithOtp: (newPassword: String, confirmPassword: String) -> Unit,
    onAdminLogin: (password: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableStateOf(AuthTab.PLAYER_LOGIN) }
    var showSupportDialog by rememberSaveable { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ArenaObsidian)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Hero Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(18.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_arena_hero),
                    contentDescription = stringResource(R.string.cd_hero_banner),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    ArenaObsidian.copy(alpha = 0.45f),
                                    ArenaObsidian.copy(alpha = 0.92f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalFireDepartment,
                            contentDescription = null,
                            tint = ArenaOrange,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = stringResource(R.string.brand_header),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = ChakraPetchFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = ArenaOrange
                        )
                    }
                    Text(
                        text = stringResource(R.string.auth_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ArenaTextSecondary
                    )
                }
            }

            // Segmented Auth Mode Selector
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val tabs = listOf(
                    AuthTab.PLAYER_LOGIN to R.string.auth_tab_player_login,
                    AuthTab.SIGN_UP to R.string.auth_tab_signup,
                    AuthTab.ADMIN_LOGIN to R.string.auth_tab_admin_login
                )
                tabs.forEachIndexed { index, (tab, labelRes) ->
                    SegmentedButton(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = if (tab == AuthTab.ADMIN_LOGIN) ArenaEmerald else ArenaOrange,
                            activeContentColor = if (tab == AuthTab.ADMIN_LOGIN) ArenaObsidian else Color.White,
                            inactiveContainerColor = ArenaCard,
                            inactiveContentColor = ArenaTextMuted
                        ),
                        modifier = Modifier.testTag("auth_tab_${tab.name.lowercase()}")
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                }
            }

            when (selectedTab) {
                AuthTab.PLAYER_LOGIN -> PlayerLoginCard(
                    onLogin = onPlayerLogin,
                    onForgotPasswordClick = onOpenForgotPassword
                )

                AuthTab.SIGN_UP -> PlayerSignUpCard(
                    onSignUp = onPlayerSignUp
                )

                AuthTab.ADMIN_LOGIN -> AdminLoginCard(
                    onAdminLogin = onAdminLogin
                )
            }

            TextButton(
                onClick = { showSupportDialog = true },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("auth_customer_care_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.SupportAgent,
                    contentDescription = null,
                    tint = ArenaEmerald,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(
                    text = stringResource(R.string.auth_customer_care_button),
                    color = ArenaEmerald
                )
            }
        }
    }

    if (showSupportDialog) {
        AlertDialog(
            onDismissRequest = { showSupportDialog = false },
            containerColor = ArenaCard,
            titleContentColor = ArenaTextPrimary,
            textContentColor = ArenaTextSecondary,
            title = {
                Text(
                    text = stringResource(R.string.support_helpline_title),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${stringResource(R.string.support_helpline_label)}: ${config.supportHelpline}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ArenaEmerald
                    )
                    Text(
                        text = "${stringResource(R.string.support_email_label)}: ${config.supportEmail}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "${stringResource(R.string.support_hours_label)}: ${config.supportHours}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ArenaTextMuted
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showSupportDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = ArenaOrange)
                ) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (forgotPasswordState.isOpen) {
        ForgotPasswordDialog(
            state = forgotPasswordState,
            onDismiss = onDismissForgotPassword,
            onMobileChanged = onForgotMobileChanged,
            onSendOtp = onSendForgotPasswordOtp,
            onOtpChanged = onForgotOtpChanged,
            onVerifyOtp = onVerifyForgotPasswordOtp,
            onChangeMobile = onChangeForgotMobileStep,
            onResetPassword = onResetPasswordWithOtp
        )
    }
}

@Composable
private fun PlayerLoginCard(
    onLogin: (String, String) -> Unit,
    onForgotPasswordClick: () -> Unit
) {
    var identifier by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ArenaCard),
        border = BorderStroke(1.dp, ArenaBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.auth_tab_player_login),
                style = MaterialTheme.typography.titleMedium,
                color = ArenaTextPrimary
            )

            OutlinedTextField(
                value = identifier,
                onValueChange = { identifier = it },
                label = { Text(stringResource(R.string.auth_login_identifier_label)) },
                placeholder = { Text(stringResource(R.string.auth_login_identifier_hint)) },
                singleLine = true,
                colors = arenaTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("player_login_identifier")
            )

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text(stringResource(R.string.auth_password_label)) },
                singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = null,
                            tint = ArenaTextMuted
                        )
                    }
                },
                colors = arenaTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("player_login_password")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onForgotPasswordClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("forgot_password_button")
                ) {
                    Text(
                        text = stringResource(R.string.auth_forgot_password_button),
                        style = MaterialTheme.typography.labelLarge,
                        color = ArenaOrange
                    )
                }
            }

            Button(
                onClick = { onLogin(identifier, password) },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ArenaOrange, contentColor = Color.White),
                contentPadding = PaddingValues(vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("player_login_submit")
            ) {
                Icon(imageVector = Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(6.dp))
                Text(stringResource(R.string.auth_login_button), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun PlayerSignUpCard(
    onSignUp: (String, String, String, String, String, String) -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var identifier by rememberSaveable { mutableStateOf("") }
    var mobileNumber by rememberSaveable { mutableStateOf("") }
    var ffUid by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var referCode by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ArenaCard),
        border = BorderStroke(1.dp, ArenaBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.auth_tab_signup),
                style = MaterialTheme.typography.titleMedium,
                color = ArenaTextPrimary
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.auth_name_label)) },
                placeholder = { Text(stringResource(R.string.auth_name_hint)) },
                singleLine = true,
                colors = arenaTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("signup_name_input")
            )

            OutlinedTextField(
                value = identifier,
                onValueChange = { identifier = it },
                label = { Text(stringResource(R.string.auth_username_label)) },
                placeholder = { Text(stringResource(R.string.auth_username_hint)) },
                singleLine = true,
                colors = arenaTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("signup_identifier_input")
            )

            OutlinedTextField(
                value = mobileNumber,
                onValueChange = { input ->
                    mobileNumber = input.filter { it.isDigit() || it == '+' || it == ' ' || it == '-' }.take(16)
                },
                label = { Text(stringResource(R.string.auth_mobile_label)) },
                placeholder = { Text(stringResource(R.string.auth_mobile_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                colors = arenaTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("signup_mobile_input")
            )

            OutlinedTextField(
                value = ffUid,
                onValueChange = { ffUid = it },
                label = { Text(stringResource(R.string.auth_ff_uid_label)) },
                placeholder = { Text(stringResource(R.string.auth_ff_uid_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                colors = arenaTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("signup_uid_input")
            )

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text(stringResource(R.string.auth_password_label)) },
                singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = null,
                            tint = ArenaTextMuted
                        )
                    }
                },
                colors = arenaTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("signup_password_input")
            )

            OutlinedTextField(
                value = referCode,
                onValueChange = { referCode = it.take(32) },
                label = { Text(stringResource(R.string.auth_refer_code_label)) },
                placeholder = { Text(stringResource(R.string.auth_refer_code_hint)) },
                supportingText = {
                    Text(
                        text = stringResource(R.string.auth_refer_code_helper),
                        color = ArenaEmerald
                    )
                },
                singleLine = true,
                colors = arenaTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("signup_refer_code_input")
            )

            Button(
                onClick = { onSignUp(name, identifier, mobileNumber, ffUid, password, referCode) },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ArenaOrange, contentColor = Color.White),
                contentPadding = PaddingValues(vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("signup_submit_button")
            ) {
                Icon(imageVector = Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(6.dp))
                Text(stringResource(R.string.auth_signup_button), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun AdminLoginCard(
    onAdminLogin: (String) -> Unit
) {
    var adminPassword by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ArenaCard),
        border = BorderStroke(1.dp, ArenaEmerald.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AdminPanelSettings,
                    contentDescription = null,
                    tint = ArenaEmerald
                )
                Text(
                    text = stringResource(R.string.auth_tab_admin_login),
                    style = MaterialTheme.typography.titleMedium,
                    color = ArenaEmerald
                )
            }

            OutlinedTextField(
                value = adminPassword,
                onValueChange = { adminPassword = it },
                label = { Text(stringResource(R.string.auth_admin_password_label)) },
                singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = null,
                            tint = ArenaTextMuted
                        )
                    }
                },
                colors = arenaTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_password_input")
            )

            Button(
                onClick = { onAdminLogin(adminPassword) },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ArenaEmerald,
                    contentColor = ArenaObsidian
                ),
                contentPadding = PaddingValues(vertical = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("admin_login_submit")
            ) {
                Icon(
                    imageVector = Icons.Filled.AdminPanelSettings,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(
                    text = stringResource(R.string.auth_admin_login_button),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
