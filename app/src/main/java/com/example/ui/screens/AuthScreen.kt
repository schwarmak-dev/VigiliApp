package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.media.ImageHelper
import com.example.data.remote.PasswordResetValidator
import com.example.domain.lunar.LunarStatus
import com.example.domain.model.UserRole
import com.example.ui.components.AvatarSelectorSection
import com.example.ui.components.LunarHeaderPill
import com.example.ui.components.UserAvatar
import com.example.ui.components.UserRoleSelector
import com.example.ui.components.rememberMediaPickerController
import com.example.ui.theme.LocalVigiliaPalette
import com.example.ui.theme.vigiliaPressScale
import com.example.ui.viewmodel.PasswordRecoveryStep
import com.example.ui.viewmodel.PasswordRecoveryUiState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private enum class AuthMode(val label: String) {
    LOGIN("Entrar"),
    REGISTER("Crear cuenta"),
    RECOVER("Recuperar")
}

@Composable
fun AuthScreen(
    lunarStatus: LunarStatus,
    isLoading: Boolean,
    errorMessage: String?,
    recoveryState: PasswordRecoveryUiState,
    onOpenLunarSheet: () -> Unit,
    onOpenThemeSheet: () -> Unit,
    onClearError: () -> Unit,
    onLogin: (email: String, password: String) -> Unit,
    onRegister: (email: String, password: String, alias: String, bio: String, practice: String, role: UserRole, avatarUri: String?) -> Unit,
    onRequestRecovery: (email: String) -> Unit,
    onResendRecovery: (email: String) -> Unit,
    onCompleteRecovery: (email: String, code: String, newPassword: String, confirmPassword: String, onSuccess: () -> Unit) -> Unit,
    onResetRecovery: () -> Unit,
    onDemoLogin: () -> Unit,
    onEmitError: (String) -> Unit,
    onGoogleSignIn: () -> Unit = {},
    onOpenPrivacyPolicy: (() -> Unit)? = null,
    onOpenTerms: (() -> Unit)? = null
) {
    val palette = LocalVigiliaPalette.current
    val focusManager = LocalFocusManager.current
    var activeMode by remember { mutableStateOf(AuthMode.LOGIN) }
    var emailSectionExpanded by remember { mutableStateOf(false) }

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    var alias by remember { mutableStateOf("") }
    var practice by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf(UserRole.CLIENT) }
    var avatarUri by remember { mutableStateOf<String?>(ImageHelper.PRESET_AVATAR_GATA_BRUJA) }
    var showOptionalProfile by remember { mutableStateOf(false) }

    var recoveryCode by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmNewPassword by remember { mutableStateOf("") }
    var showRecoveryPassword by remember { mutableStateOf(false) }
    var showConfirmRecoveryPassword by remember { mutableStateOf(false) }

    val mediaPicker = rememberMediaPickerController(
        maxItems = 1,
        onImagesAdded = { uris -> avatarUri = uris.firstOrNull() },
        onError = onEmitError
    )

    val fieldShape = RoundedCornerShape(14.dp)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = palette.accent,
        unfocusedBorderColor = palette.border,
        focusedContainerColor = palette.surfaceElevated.copy(alpha = 0.45f),
        unfocusedContainerColor = palette.surfaceElevated.copy(alpha = 0.25f),
        focusedLeadingIconColor = palette.accent,
        unfocusedLeadingIconColor = palette.textSecondary,
        focusedTrailingIconColor = palette.textPrimary,
        unfocusedTrailingIconColor = palette.textSecondary,
        focusedLabelColor = palette.accent,
        unfocusedLabelColor = palette.textSecondary
    )

    LaunchedEffect(errorMessage, activeMode) {
        if (!errorMessage.isNullOrBlank() || activeMode == AuthMode.RECOVER) {
            emailSectionExpanded = true
        }
    }

    BackHandler(enabled = activeMode == AuthMode.RECOVER || emailSectionExpanded) {
        if (activeMode == AuthMode.RECOVER) {
            activeMode = AuthMode.LOGIN
            recoveryCode = ""
            newPassword = ""
            confirmNewPassword = ""
            onResetRecovery()
        } else {
            emailSectionExpanded = false
        }
    }

    val emailChevronRotation by animateFloatAsState(
        targetValue = if (emailSectionExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "emailChevronRotation"
    )

    Scaffold(
        containerColor = palette.bg
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bg)
                .padding(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LunarHeaderPill(lunarStatus = lunarStatus, onClick = onOpenLunarSheet)
                    IconButton(
                        onClick = onOpenThemeSheet,
                        modifier = Modifier
                            .vigiliaPressScale(0.90f)
                            .testTag("auth_theme_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Palette,
                            contentDescription = "Cambiar tema visual",
                            tint = palette.textSecondary
                        )
                    }
                }

                // Cabecera editorial limpia y sin caja
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp, bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    VigiliaAuthEmblem(
                        accent = palette.accent,
                        gold = palette.accentSecondary
                    )
                    Text(
                        text = "Vigilia",
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Tu comunidad y agenda en un solo lugar.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }

                // Acción principal: Google protagonista directamente sobre el lienzo
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            onGoogleSignIn()
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .vigiliaPressScale(0.97f, enabled = !isLoading, enableHaptic = true)
                            .testTag("google_sign_in_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = palette.onAccent
                            )
                        } else {
                            Text(
                                text = "Continuar con Google",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                    Text(
                        text = "Tu correo es privado; solo tu alias es visible.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }

                // Separador fino + acceso desplegable por correo
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f), color = palette.border, thickness = 0.5.dp)
                    Text(
                        text = "o",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary
                    )
                    HorizontalDivider(modifier = Modifier.weight(1f), color = palette.border, thickness = 0.5.dp)
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .vigiliaPressScale(0.97f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                emailSectionExpanded = !emailSectionExpanded
                                if (!emailSectionExpanded && activeMode == AuthMode.RECOVER) {
                                    activeMode = AuthMode.LOGIN
                                    onResetRecovery()
                                }
                            }
                            .padding(horizontal = 8.dp)
                            .testTag("auth_email_toggle"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Email,
                            contentDescription = null,
                            tint = palette.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Usar correo electrónico",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                            color = palette.textPrimary
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Outlined.ExpandMore,
                            contentDescription = null,
                            tint = palette.textSecondary,
                            modifier = Modifier
                                .size(20.dp)
                                .rotate(emailChevronRotation)
                        )
                    }

                    AnimatedVisibility(
                        visible = emailSectionExpanded,
                        enter = expandVertically(tween(240)) + fadeIn(tween(200)),
                        exit = shrinkVertically(tween(200)) + fadeOut(tween(150))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                        if (activeMode != AuthMode.RECOVER) {
                            AuthSegmentedSelector(
                                selectedMode = activeMode,
                                onSelectMode = { mode ->
                                    if (activeMode != mode) {
                                        activeMode = mode
                                        onClearError()
                                    }
                                }
                            )
                        }

                        val displayedError = if (activeMode == AuthMode.RECOVER) {
                            recoveryState.errorMessage
                        } else {
                            errorMessage
                        }
                        val isInfoNotice = activeMode == AuthMode.RECOVER && recoveryState.isNotConfigured
                        val noticeAccent = if (isInfoNotice) palette.accent else palette.danger

                        AnimatedVisibility(
                            visible = !displayedError.isNullOrBlank(),
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isInfoNotice) palette.accentMuted else palette.danger.copy(alpha = 0.10f),
                                border = BorderStroke(0.75.dp, noticeAccent.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag(if (isInfoNotice) "recover_not_configured_banner" else "auth_error_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isInfoNotice) Icons.Outlined.Schedule else Icons.Outlined.ErrorOutline,
                                        contentDescription = null,
                                        tint = noticeAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = displayedError.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isInfoNotice) palette.textPrimary else palette.danger
                                    )
                                }
                            }
                        }

                        val easing = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }
                        AnimatedContent(
                            targetState = activeMode,
                            transitionSpec = {
                                fadeIn(tween(220, easing = easing)) togetherWith
                                    fadeOut(tween(150, easing = easing))
                            },
                            label = "authModeTransition"
                        ) { mode ->
                            when (mode) {
                                AuthMode.LOGIN -> {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        OutlinedTextField(
                                            value = email,
                                            onValueChange = { email = it },
                                            label = { Text("Correo electrónico") },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Outlined.Email,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            },
                                            singleLine = true,
                                            shape = fieldShape,
                                            colors = fieldColors,
                                            keyboardOptions = KeyboardOptions(
                                                keyboardType = KeyboardType.Email,
                                                imeAction = ImeAction.Next
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("login_email_input")
                                        )

                                        OutlinedTextField(
                                            value = password,
                                            onValueChange = { password = it },
                                            label = { Text("Contraseña") },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Outlined.Lock,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            },
                                            singleLine = true,
                                            shape = fieldShape,
                                            colors = fieldColors,
                                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                            keyboardOptions = KeyboardOptions(
                                                keyboardType = KeyboardType.Password,
                                                imeAction = ImeAction.Done
                                            ),
                                            keyboardActions = KeyboardActions(
                                                onDone = {
                                                    focusManager.clearFocus()
                                                    if (!isLoading && email.isNotBlank() && password.isNotBlank()) {
                                                        onLogin(email, password)
                                                    }
                                                }
                                            ),
                                            trailingIcon = {
                                                IconButton(onClick = { showPassword = !showPassword }) {
                                                    Icon(
                                                        imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                                        contentDescription = "Mostrar u ocultar contraseña"
                                                    )
                                                }
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("login_password_input")
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End
                                        ) {
                                            TextButton(
                                                onClick = {
                                                    activeMode = AuthMode.RECOVER
                                                    onClearError()
                                                },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("forgot_password_button")
                                            ) {
                                                Text(
                                                    text = "¿Olvidaste tu contraseña?",
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        fontWeight = FontWeight.Medium
                                                    ),
                                                    color = palette.accentSecondary
                                                )
                                            }
                                        }

                                        Button(
                                            onClick = {
                                                focusManager.clearFocus()
                                                onLogin(email, password)
                                            },
                                            enabled = !isLoading && email.isNotBlank() && password.isNotBlank(),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(50.dp)
                                                .testTag("login_submit_button"),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = palette.accent,
                                                contentColor = palette.onAccent
                                            )
                                        ) {
                                            if (isLoading) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(18.dp),
                                                    strokeWidth = 2.dp,
                                                    color = palette.onAccent
                                                )
                                            } else {
                                                Text(
                                                    text = "Iniciar sesión",
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }

                                AuthMode.REGISTER -> {
                                    val chevronRotation by animateFloatAsState(
                                        targetValue = if (showOptionalProfile) 180f else 0f,
                                        animationSpec = tween(220),
                                        label = "optionalChevron"
                                    )

                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        UserRoleSelector(
                                            selectedRole = selectedRole,
                                            onSelectRole = { selectedRole = it }
                                        )

                                        OutlinedTextField(
                                            value = alias,
                                            onValueChange = { alias = it },
                                            label = { Text("Alias público") },
                                            placeholder = { Text("Ej. luna_romero") },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Outlined.AlternateEmail,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            },
                                            supportingText = { Text("Tu correo jamás se muestra a otras personas.") },
                                            singleLine = true,
                                            shape = fieldShape,
                                            colors = fieldColors,
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("register_alias_input")
                                        )

                                        OutlinedTextField(
                                            value = email,
                                            onValueChange = { email = it },
                                            label = { Text("Correo electrónico") },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Outlined.Email,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            },
                                            singleLine = true,
                                            shape = fieldShape,
                                            colors = fieldColors,
                                            keyboardOptions = KeyboardOptions(
                                                keyboardType = KeyboardType.Email,
                                                imeAction = ImeAction.Next
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("register_email_input")
                                        )

                                        OutlinedTextField(
                                            value = password,
                                            onValueChange = { password = it },
                                            label = { Text("Contraseña (mín. 6 caracteres)") },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Outlined.Lock,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            },
                                            singleLine = true,
                                            shape = fieldShape,
                                            colors = fieldColors,
                                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                            supportingText = if (password.isNotEmpty() && password.length < 6) {
                                                { Text("Usa al menos 6 caracteres.", color = palette.danger) }
                                            } else null,
                                            keyboardOptions = KeyboardOptions(
                                                keyboardType = KeyboardType.Password,
                                                imeAction = ImeAction.Done
                                            ),
                                            trailingIcon = {
                                                IconButton(onClick = { showPassword = !showPassword }) {
                                                    Icon(
                                                        imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                                        contentDescription = "Mostrar u ocultar contraseña"
                                                    )
                                                }
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("register_password_input")
                                        )

                                        // Sección opcional colapsable
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = palette.surfaceElevated.copy(alpha = 0.5f),
                                            border = BorderStroke(0.75.dp, palette.border),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .minimumInteractiveComponentSize()
                                                        .clickable { showOptionalProfile = !showOptionalProfile }
                                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                                        .testTag("register_optional_toggle"),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    UserAvatar(
                                                        alias = alias.ifBlank { "V" },
                                                        avatarUri = avatarUri,
                                                        size = 34.dp
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = "Personalizar perfil (opcional)",
                                                            style = MaterialTheme.typography.labelLarge,
                                                            color = palette.textPrimary
                                                        )
                                                        Text(
                                                            text = "Avatar, especialidad y bio corta",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = palette.textSecondary
                                                        )
                                                    }
                                                    Icon(
                                                        imageVector = Icons.Outlined.ExpandMore,
                                                        contentDescription = if (showOptionalProfile) "Ocultar opciones" else "Mostrar opciones",
                                                        tint = palette.textSecondary,
                                                        modifier = Modifier
                                                            .size(20.dp)
                                                            .rotate(chevronRotation)
                                                    )
                                                }

                                                AnimatedVisibility(
                                                    visible = showOptionalProfile,
                                                    enter = expandVertically() + fadeIn(),
                                                    exit = shrinkVertically() + fadeOut()
                                                ) {
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                                    ) {
                                                        HorizontalDivider(color = palette.border, thickness = 0.5.dp)

                                                        AvatarSelectorSection(
                                                            alias = alias,
                                                            selectedAvatarUri = avatarUri,
                                                            onSelectAvatar = { avatarUri = it },
                                                            onPickGallery = { mediaPicker.launchGallery() },
                                                            onTakeCamera = { mediaPicker.launchCamera() }
                                                        )

                                                        OutlinedTextField(
                                                            value = practice,
                                                            onValueChange = { practice = it },
                                                            label = { Text("Práctica o especialidad (opcional)") },
                                                            singleLine = true,
                                                            shape = fieldShape,
                                                            colors = fieldColors,
                                                            modifier = Modifier.fillMaxWidth()
                                                        )

                                                        OutlinedTextField(
                                                            value = bio,
                                                            onValueChange = { bio = it },
                                                            label = { Text("Bio corta (opcional)") },
                                                            maxLines = 2,
                                                            shape = fieldShape,
                                                            colors = fieldColors,
                                                            modifier = Modifier.fillMaxWidth()
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Button(
                                            onClick = {
                                                focusManager.clearFocus()
                                                onRegister(email, password, alias, bio, practice, selectedRole, avatarUri)
                                            },
                                            enabled = !isLoading && email.isNotBlank() && password.isNotBlank() && alias.isNotBlank(),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(50.dp)
                                                .testTag("register_submit_button"),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = palette.accent,
                                                contentColor = palette.onAccent
                                            )
                                        ) {
                                            if (isLoading) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(18.dp),
                                                    strokeWidth = 2.dp,
                                                    color = palette.onAccent
                                                )
                                            } else {
                                                Text(
                                                    text = "Crear cuenta",
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }

                                AuthMode.RECOVER -> {
                                    val isCodeStep = recoveryState.step == PasswordRecoveryStep.CODE
                                    val isEmailValid = PasswordResetValidator.isValidEmail(
                                        PasswordResetValidator.normalizeEmail(email)
                                    )
                                    val passwordsMatch = confirmNewPassword.isEmpty() || newPassword == confirmNewPassword
                                    val expiryMinutes = (recoveryState.expiresInSeconds / 60).coerceAtLeast(1)

                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    activeMode = AuthMode.LOGIN
                                                    recoveryCode = ""
                                                    newPassword = ""
                                                    confirmNewPassword = ""
                                                    onResetRecovery()
                                                }
                                                .padding(horizontal = 4.dp, vertical = 6.dp)
                                                .testTag("recover_back_button"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                                contentDescription = "Volver a iniciar sesión",
                                                tint = palette.textPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Volver a iniciar sesión",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = palette.textPrimary
                                            )
                                        }

                                        HorizontalDivider(color = palette.border, thickness = 0.5.dp)

                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = "Restablecer contraseña",
                                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                                color = palette.textPrimary
                                            )
                                            Text(
                                                text = if (!isCodeStep) {
                                                    "Ingresa el correo de tu cuenta. Si existe una cuenta asociada, te enviaremos un código de 6 dígitos válido por $expiryMinutes minutos."
                                                } else {
                                                    "Escribe el código de 6 dígitos que enviamos por correo y define tu nueva contraseña."
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textSecondary
                                            )
                                        }

                                        AnimatedContent(
                                            targetState = isCodeStep,
                                            transitionSpec = {
                                                fadeIn(tween(200, easing = easing)) togetherWith
                                                    fadeOut(tween(140, easing = easing))
                                            },
                                            label = "recoverStepTransition"
                                        ) { showCodeStep ->
                                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                                if (!showCodeStep) {
                                                    OutlinedTextField(
                                                        value = email,
                                                        onValueChange = { email = it },
                                                        label = { Text("Correo de tu cuenta") },
                                                        leadingIcon = {
                                                            Icon(
                                                                imageVector = Icons.Outlined.Email,
                                                                contentDescription = null,
                                                                modifier = Modifier.size(20.dp)
                                                            )
                                                        },
                                                        supportingText = if (email.isNotBlank() && !isEmailValid) {
                                                            { Text("Ingresa un correo con formato válido.", color = palette.danger) }
                                                        } else null,
                                                        isError = email.isNotBlank() && !isEmailValid,
                                                        singleLine = true,
                                                        shape = fieldShape,
                                                        colors = fieldColors,
                                                        keyboardOptions = KeyboardOptions(
                                                            keyboardType = KeyboardType.Email,
                                                            imeAction = ImeAction.Done
                                                        ),
                                                        keyboardActions = KeyboardActions(
                                                            onDone = {
                                                                focusManager.clearFocus()
                                                                if (!recoveryState.isSubmitting && isEmailValid) {
                                                                    onRequestRecovery(email)
                                                                }
                                                            }
                                                        ),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .testTag("recover_email_input")
                                                    )

                                                    Button(
                                                        onClick = {
                                                            focusManager.clearFocus()
                                                            onRequestRecovery(email)
                                                        },
                                                        enabled = !recoveryState.isSubmitting && isEmailValid,
                                                        shape = RoundedCornerShape(14.dp),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(50.dp)
                                                            .testTag("recover_request_button"),
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = palette.accent,
                                                            contentColor = palette.onAccent
                                                        )
                                                    ) {
                                                        if (recoveryState.isSubmitting) {
                                                            CircularProgressIndicator(
                                                                modifier = Modifier.size(18.dp),
                                                                strokeWidth = 2.dp,
                                                                color = palette.onAccent
                                                            )
                                                        } else {
                                                            Text(
                                                                text = "Enviar código",
                                                                style = MaterialTheme.typography.titleSmall.copy(
                                                                    fontWeight = FontWeight.SemiBold
                                                                )
                                                            )
                                                        }
                                                    }
                                                } else {
                                                    Surface(
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = palette.accentMuted,
                                                        border = BorderStroke(0.75.dp, palette.accent.copy(alpha = 0.55f)),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .testTag("recover_neutral_notice_card")
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(12.dp),
                                                            verticalAlignment = Alignment.Top,
                                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Outlined.MarkEmailRead,
                                                                contentDescription = null,
                                                                tint = palette.accent,
                                                                modifier = Modifier
                                                                    .padding(top = 2.dp)
                                                                    .size(20.dp)
                                                            )
                                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                                Text(
                                                                    text = "Revisa tu correo electrónico",
                                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                                    color = palette.textPrimary
                                                                )
                                                                Text(
                                                                    text = recoveryState.neutralNotice
                                                                        ?: "Si hay una cuenta asociada a ${recoveryState.email}, enviamos un código de 6 dígitos. Revisa también tu carpeta de spam.",
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    color = palette.textSecondary
                                                                )
                                                                Row(
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                                ) {
                                                                    Icon(
                                                                        imageVector = Icons.Outlined.Schedule,
                                                                        contentDescription = null,
                                                                        tint = palette.accentSecondary,
                                                                        modifier = Modifier.size(14.dp)
                                                                    )
                                                                    Text(
                                                                        text = "El código vence en $expiryMinutes minutos.",
                                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                                                        color = palette.accentSecondary
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }

                                                    OutlinedTextField(
                                                        value = recoveryCode,
                                                        onValueChange = {
                                                            recoveryCode = it.filter { ch -> ch.isDigit() }.take(6)
                                                        },
                                                        label = { Text("Código de 6 dígitos") },
                                                        leadingIcon = {
                                                            Icon(
                                                                imageVector = Icons.Outlined.Key,
                                                                contentDescription = null,
                                                                modifier = Modifier.size(20.dp)
                                                            )
                                                        },
                                                        singleLine = true,
                                                        shape = fieldShape,
                                                        colors = fieldColors,
                                                        keyboardOptions = KeyboardOptions(
                                                            keyboardType = KeyboardType.Number,
                                                            imeAction = ImeAction.Next
                                                        ),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .testTag("recover_code_input")
                                                    )

                                                    OutlinedTextField(
                                                        value = newPassword,
                                                        onValueChange = { newPassword = it },
                                                        label = { Text("Nueva contraseña (mín. 6 caracteres)") },
                                                        leadingIcon = {
                                                            Icon(
                                                                imageVector = Icons.Outlined.Lock,
                                                                contentDescription = null,
                                                                modifier = Modifier.size(20.dp)
                                                            )
                                                        },
                                                        singleLine = true,
                                                        shape = fieldShape,
                                                        colors = fieldColors,
                                                        visualTransformation = if (showRecoveryPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                                        keyboardOptions = KeyboardOptions(
                                                            keyboardType = KeyboardType.Password,
                                                            imeAction = ImeAction.Next
                                                        ),
                                                        trailingIcon = {
                                                            IconButton(onClick = { showRecoveryPassword = !showRecoveryPassword }) {
                                                                Icon(
                                                                    imageVector = if (showRecoveryPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                                                    contentDescription = "Mostrar u ocultar nueva contraseña"
                                                                )
                                                            }
                                                        },
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .testTag("recover_new_password_input")
                                                    )

                                                    OutlinedTextField(
                                                        value = confirmNewPassword,
                                                        onValueChange = { confirmNewPassword = it },
                                                        label = { Text("Confirmar nueva contraseña") },
                                                        leadingIcon = {
                                                            Icon(
                                                                imageVector = Icons.Outlined.CheckCircleOutline,
                                                                contentDescription = null,
                                                                modifier = Modifier.size(20.dp)
                                                            )
                                                        },
                                                        supportingText = if (!passwordsMatch) {
                                                            { Text("Las contraseñas no coinciden.", color = palette.danger) }
                                                        } else null,
                                                        isError = !passwordsMatch,
                                                        singleLine = true,
                                                        shape = fieldShape,
                                                        colors = fieldColors,
                                                        visualTransformation = if (showConfirmRecoveryPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                                        keyboardOptions = KeyboardOptions(
                                                            keyboardType = KeyboardType.Password,
                                                            imeAction = ImeAction.Done
                                                        ),
                                                        trailingIcon = {
                                                            IconButton(onClick = { showConfirmRecoveryPassword = !showConfirmRecoveryPassword }) {
                                                                Icon(
                                                                    imageVector = if (showConfirmRecoveryPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                                                    contentDescription = "Mostrar u ocultar confirmación de contraseña"
                                                                )
                                                            }
                                                        },
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .testTag("recover_confirm_password_input")
                                                    )

                                                    Button(
                                                        onClick = {
                                                            focusManager.clearFocus()
                                                            onCompleteRecovery(
                                                                recoveryState.email.ifBlank { email },
                                                                recoveryCode,
                                                                newPassword,
                                                                confirmNewPassword
                                                            ) {
                                                                activeMode = AuthMode.LOGIN
                                                                password = ""
                                                                recoveryCode = ""
                                                                newPassword = ""
                                                                confirmNewPassword = ""
                                                            }
                                                        },
                                                        enabled = !recoveryState.isSubmitting &&
                                                            recoveryCode.length == 6 &&
                                                            newPassword.length >= 6 &&
                                                            confirmNewPassword == newPassword,
                                                        shape = RoundedCornerShape(14.dp),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(50.dp)
                                                            .testTag("recover_submit_button"),
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = palette.accent,
                                                            contentColor = palette.onAccent
                                                        )
                                                    ) {
                                                        if (recoveryState.isSubmitting) {
                                                            CircularProgressIndicator(
                                                                modifier = Modifier.size(18.dp),
                                                                strokeWidth = 2.dp,
                                                                color = palette.onAccent
                                                            )
                                                        } else {
                                                            Text(
                                                                text = "Actualizar contraseña",
                                                                style = MaterialTheme.typography.titleSmall.copy(
                                                                    fontWeight = FontWeight.SemiBold
                                                                )
                                                            )
                                                        }
                                                    }

                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        TextButton(
                                                            onClick = {
                                                                recoveryCode = ""
                                                                newPassword = ""
                                                                confirmNewPassword = ""
                                                                onResetRecovery()
                                                            },
                                                            enabled = !recoveryState.isSubmitting,
                                                            modifier = Modifier
                                                                .minimumInteractiveComponentSize()
                                                                .testTag("recover_change_email_button")
                                                        ) {
                                                            Text(
                                                                text = "Cambiar correo",
                                                                style = MaterialTheme.typography.labelLarge,
                                                                color = palette.textSecondary
                                                            )
                                                        }

                                                        TextButton(
                                                            onClick = {
                                                                focusManager.clearFocus()
                                                                onResendRecovery(recoveryState.email.ifBlank { email })
                                                            },
                                                            enabled = !recoveryState.isSubmitting && recoveryState.cooldownSeconds == 0,
                                                            modifier = Modifier
                                                                .minimumInteractiveComponentSize()
                                                                .testTag("recover_resend_button")
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Outlined.Refresh,
                                                                contentDescription = null,
                                                                modifier = Modifier.size(16.dp),
                                                                tint = if (recoveryState.cooldownSeconds == 0) palette.accentSecondary else palette.textSecondary
                                                            )
                                                            Spacer(Modifier.width(4.dp))
                                                            Text(
                                                                text = if (recoveryState.cooldownSeconds > 0) {
                                                                    "Reenviar en ${recoveryState.cooldownSeconds} s"
                                                                } else {
                                                                    "Reenviar código"
                                                                },
                                                                style = MaterialTheme.typography.labelLarge,
                                                                color = if (recoveryState.cooldownSeconds == 0) palette.accentSecondary else palette.textSecondary
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        }
                    }
                }

                // Acceso discreto inferior: cuenta de prueba solo en compilaciones de depuración
                Spacer(Modifier.height(4.dp))
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (BuildConfig.DEBUG) {
                        Surface(
                            onClick = onDemoLogin,
                            enabled = !isLoading,
                            shape = CircleShape,
                            color = palette.surface.copy(alpha = 0.78f),
                            border = BorderStroke(0.85.dp, palette.border),
                            modifier = Modifier
                                .size(52.dp)
                                .testTag("demo_login_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                UserAvatar(
                                    alias = "selene_hierbas",
                                    avatarUri = ImageHelper.PRESET_AVATAR_GATA_BRUJA,
                                    size = 40.dp
                                )
                            }
                        }
                        Text(
                            text = "Cuenta de prueba",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary.copy(alpha = 0.85f)
                        )
                    }
                    if (onOpenPrivacyPolicy != null || onOpenTerms != null) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (onOpenPrivacyPolicy != null) {
                                TextButton(
                                    onClick = onOpenPrivacyPolicy,
                                    modifier = Modifier.testTag("auth_privacy_link")
                                ) {
                                    Text(
                                        text = "Privacidad",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                            if (onOpenPrivacyPolicy != null && onOpenTerms != null) {
                                Text(
                                    text = "·",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary
                                )
                            }
                            if (onOpenTerms != null) {
                                TextButton(
                                    onClick = onOpenTerms,
                                    modifier = Modifier.testTag("auth_terms_link")
                                ) {
                                    Text(
                                        text = "Términos",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthSegmentedSelector(
    selectedMode: AuthMode,
    onSelectMode: (AuthMode) -> Unit
) {
    val palette = LocalVigiliaPalette.current
    val options = remember { listOf(AuthMode.LOGIN, AuthMode.REGISTER) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.surfaceElevated,
        border = BorderStroke(0.5.dp, palette.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEach { mode ->
                val selected = selectedMode == mode
                Surface(
                    onClick = { onSelectMode(mode) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) palette.accent else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("auth_segment_${mode.name.lowercase()}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) palette.onAccent else palette.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VigiliaAuthEmblem(
    accent: Color,
    gold: Color
) {
    Canvas(modifier = Modifier.size(56.dp)) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension * 0.42f
        drawCircle(
            color = gold.copy(alpha = 0.42f),
            radius = r,
            center = c,
            style = Stroke(width = 1.2.dp.toPx())
        )
        for (i in 0 until 8) {
            val angle = i * (PI / 4.0)
            val innerR = r * 0.16f
            val outerR = if (i % 2 == 0) r * 0.78f else r * 0.48f
            drawLine(
                color = if (i % 2 == 0) gold else accent,
                start = Offset(c.x + (innerR * cos(angle)).toFloat(), c.y + (innerR * sin(angle)).toFloat()),
                end = Offset(c.x + (outerR * cos(angle)).toFloat(), c.y + (outerR * sin(angle)).toFloat()),
                strokeWidth = 1.4.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}
