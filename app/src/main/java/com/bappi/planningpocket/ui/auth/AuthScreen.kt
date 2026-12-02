package com.bappi.planningpocket.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.annotation.StringRes
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bappi.planningpocket.R
import com.bappi.planningpocket.domain.auth.PasswordRules
import com.bappi.planningpocket.ui.theme.PlanningPocketTheme

// ---------------------------------------------------------------------------
// One screen that toggles between Log in and Sign up.
// Sign up adds: name, live password checklist, confirm-password with a live
// "matches / doesn't match" indicator.
// Styling follows DESIGN.md (teal primary, 12dp inputs, pill buttons).
// ---------------------------------------------------------------------------

@Composable
fun AuthScreen(
    onAuthenticated: () -> Unit,
    onNeedsEmailVerification: () -> Unit,
    onForgotPassword: () -> Unit,
    viewModel: AuthViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    val isSignup = state.mode == AuthMode.SIGNUP

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                AuthEvent.GoHome -> onAuthenticated()
                AuthEvent.GoVerifyEmail -> onNeedsEmailVerification()
            }
        }
    }

    // Email: disposable domains are flagged immediately; format errors wait for a submit attempt.
    val emailError: Int? = when {
        state.isEmailValid && state.isEmailDisposable -> R.string.auth_error_disposable_email
        state.showErrors && !state.isEmailValid -> R.string.auth_error_invalid_email
        else -> null
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // ---- Header ----
            Surface(
                modifier = Modifier.size(72.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shadowElevation = 2.dp,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_app_logo),
                    contentDescription = null,
                    modifier = Modifier.padding(12.dp),
                )
            }
            Spacer(Modifier.height(20.dp))
            Text(
                text = stringResource(
                    if (isSignup) R.string.auth_create_account else R.string.auth_welcome_back
                ),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(
                    if (isSignup) R.string.auth_signup_subtitle else R.string.auth_login_subtitle
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))

            // ---- Server / general error ----
            state.error?.let { error ->
                ErrorBanner(message = error.messageRes())
                Spacer(Modifier.height(16.dp))
            }

            // ---- Name (sign up only) ----
            AnimatedVisibility(visible = isSignup) {
                Column {
                    AuthTextField(
                        value = state.name,
                        onValueChange = viewModel::onNameChange,
                        label = R.string.auth_name,
                        leadingIcon = Icons.Default.Person,
                        enabled = !state.isLoading,
                        isError = state.showErrors && state.name.isBlank(),
                        errorText = R.string.auth_error_name_required,
                    )
                    Spacer(Modifier.height(16.dp))
                }
            }

            // ---- Email ----
            AuthTextField(
                value = state.email,
                onValueChange = viewModel::onEmailChange,
                label = R.string.auth_email,
                leadingIcon = Icons.Default.Email,
                keyboardType = KeyboardType.Email,
                enabled = !state.isLoading,
                isError = emailError != null,
                errorText = emailError,
            )
            Spacer(Modifier.height(16.dp))

            // ---- Password ----
            AuthTextField(
                value = state.password,
                onValueChange = viewModel::onPasswordChange,
                label = R.string.auth_password,
                leadingIcon = Icons.Default.Lock,
                keyboardType = KeyboardType.Password,
                imeAction = if (isSignup) ImeAction.Next else ImeAction.Done,
                enabled = !state.isLoading,
                isError = !isSignup && state.showErrors && state.password.isEmpty(),
                errorText = R.string.auth_error_password_required,
                isPassword = true,
                isPasswordVisible = state.isPasswordVisible,
                onTogglePasswordVisibility = viewModel::togglePasswordVisibility,
                onImeAction = viewModel::submit,
            )

            // ---- Live requirement checklist + confirm password (sign up only) ----
            AnimatedVisibility(visible = isSignup) {
                Column {
                    Spacer(Modifier.height(12.dp))
                    PasswordRequirements(
                        rules = state.passwordRules,
                        showAsError = state.showErrors,
                    )
                    Spacer(Modifier.height(16.dp))
                    AuthTextField(
                        value = state.confirmPassword,
                        onValueChange = viewModel::onConfirmPasswordChange,
                        label = R.string.auth_confirm_password,
                        leadingIcon = Icons.Default.Lock,
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                        enabled = !state.isLoading,
                        isError = state.confirmPassword.isNotEmpty() && !state.passwordsMatch,
                        isPassword = true,
                        isPasswordVisible = state.isConfirmVisible,
                        onTogglePasswordVisibility = viewModel::toggleConfirmVisibility,
                        onImeAction = viewModel::submit,
                    )
                    if (state.confirmPassword.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        RequirementRow(
                            met = state.passwordsMatch,
                            text = if (state.passwordsMatch) {
                                R.string.auth_passwords_match
                            } else {
                                R.string.auth_passwords_no_match
                            },
                            showAsError = true,
                        )
                    }
                }
            }

            // ---- Forgot password (log in only) ----
            AnimatedVisibility(visible = !isSignup) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    TextButton(onClick = onForgotPassword, enabled = !state.isLoading) {
                        Text(
                            text = stringResource(R.string.auth_forgot_password),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }

            Spacer(Modifier.height(if (isSignup) 24.dp else 8.dp))

            // ---- Primary button ----
            Button(
                onClick = viewModel::submit,
                enabled = !state.isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = PlanningPocketTheme.extendedShapes.pill,
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text(
                        text = stringResource(
                            if (isSignup) R.string.auth_signup else R.string.auth_login
                        ),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }

            // ---- Divider ----
            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f))
                Text(
                    text = stringResource(R.string.auth_or),
                    modifier = Modifier.padding(horizontal = 12.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                HorizontalDivider(modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(20.dp))

            // ---- Google ----
            OutlinedButton(
                onClick = { viewModel.signInWithGoogle(context) },
                enabled = !state.isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = PlanningPocketTheme.extendedShapes.pill,
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "G",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.auth_continue_google),
                    style = MaterialTheme.typography.titleMedium,
                )
            }

            // ---- Switch between log in / sign up ----
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(
                        if (isSignup) R.string.auth_have_account else R.string.auth_no_account
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(
                    onClick = {
                        viewModel.onModeChange(if (isSignup) AuthMode.LOGIN else AuthMode.SIGNUP)
                    },
                    enabled = !state.isLoading,
                ) {
                    Text(
                        text = stringResource(
                            if (isSignup) R.string.auth_login else R.string.auth_signup
                        ),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun PasswordRequirements(
    rules: PasswordRules,
    showAsError: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().padding(start = 4.dp)) {
        RequirementRow(rules.hasMinLength, R.string.auth_rule_length, showAsError)
        RequirementRow(rules.hasUppercase, R.string.auth_rule_upper, showAsError)
        RequirementRow(rules.hasLowercase, R.string.auth_rule_lower, showAsError)
        RequirementRow(rules.hasDigit, R.string.auth_rule_number, showAsError)
        RequirementRow(rules.hasSpecial, R.string.auth_rule_special, showAsError)
    }
}

/** One live line: green check when satisfied, grey cross (red after a submit attempt) when not. */
@Composable
private fun RequirementRow(
    met: Boolean,
    @StringRes text: Int,
    showAsError: Boolean,
    modifier: Modifier = Modifier,
) {
    // colorScheme.secondary is the darker green, so the text stays readable on the light background.
    val tint = when {
        met -> MaterialTheme.colorScheme.secondary
        showAsError -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(
        modifier = modifier.padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (met) Icons.Default.Check else Icons.Default.Close,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(text),
            style = MaterialTheme.typography.bodyMedium,
            color = tint,
        )
    }
}
