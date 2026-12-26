package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.example.BuildConfig
import com.example.ui.theme.vigiliaPressScale
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.example.domain.model.BlockedUserItem
import com.example.domain.model.Hemisphere
import com.example.domain.model.NotificationPreferences
import com.example.domain.tarot.DailyCardState
import com.example.notifications.VigiliaNotifier
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LocalVigiliaPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    currentTheme: AppThemeMode,
    currentHemisphere: Hemisphere,
    blockedUsers: List<BlockedUserItem>,
    pendingReportsCount: Int,
    notificationPreferences: NotificationPreferences,
    dailyCardState: DailyCardState,
    onBack: () -> Unit,
    onOpenDailyCard: () -> Unit,
    onOpenThemeSheet: () -> Unit,
    onOpenLunarSheet: () -> Unit,
    onOpenGuidelines: () -> Unit,
    onOpenModeration: () -> Unit,
    onUpdateNotificationPreferences: (dmEnabled: Boolean, groupsEnabled: Boolean, ritualsEnabled: Boolean) -> Unit,
    onSendTestNotification: () -> Unit,
    onUnblockUser: (userId: String, alias: String) -> Unit,
    onLogout: () -> Unit,
    onEmitMessage: (String) -> Unit,
    showModerationRow: Boolean = true,
    onOpenPrivacyPolicy: () -> Unit = {},
    onOpenTerms: () -> Unit = {},
    onOpenOnboarding: (() -> Unit)? = null,
    isGoogleAccount: Boolean = false,
    onDeleteAccountWithPassword: (password: String, onError: (String) -> Unit, onDone: () -> Unit) -> Unit = { _, _, done -> done() },
    onDeleteAccountWithGoogle: (onError: (String) -> Unit, onDone: () -> Unit) -> Unit = { _, done -> done() }
) {
    val palette = LocalVigiliaPalette.current
    val context = LocalContext.current
    var showBlockedDialog by remember { mutableStateOf(false) }
    var showDeleteAccountSheet by remember { mutableStateOf(false) }
    var deletePassword by remember { mutableStateOf("") }
    var showDeletePassword by remember { mutableStateOf(false) }
    var deleteError by remember { mutableStateOf<String?>(null) }
    var isDeletingAccount by remember { mutableStateOf(false) }
    var hasNotificationPermission by remember {
        mutableStateOf(VigiliaNotifier.hasNotificationPermission(context))
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
        onEmitMessage(
            if (granted) "Permiso de notificaciones activado"
            else "Activa el permiso desde ajustes de Android para recibir alertas push."
        )
    }

    BackHandler(onBack = onBack)

    Scaffold(
        containerColor = palette.bg,
        topBar = {
            TopAppBar(
                title = { Text("Configuración", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Volver al perfil"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = palette.bg,
                    titleContentColor = palette.textPrimary,
                    navigationIconContentColor = palette.textPrimary
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 660.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Apariencia y luna",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textSecondary
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surface,
                    border = BorderStroke(0.5.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        SettingsRowItem(
                            icon = Icons.Outlined.Palette,
                            title = "Tema visual",
                            subtitle = currentTheme.displayName,
                            onClick = onOpenThemeSheet,
                            testTag = "settings_theme_row"
                        )
                        HorizontalDivider(color = palette.border, thickness = 0.5.dp)
                        SettingsRowItem(
                            icon = Icons.Outlined.Public,
                            title = "Hemisferio lunar",
                            subtitle = currentHemisphere.label,
                            onClick = onOpenLunarSheet,
                            testTag = "settings_lunar_row"
                        )
                    }
                }

                Text(
                    text = "Lectura diaria",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textSecondary
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surface,
                    border = BorderStroke(0.5.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val revealedCard = dailyCardState.revealedCard
                    SettingsRowItem(
                        icon = Icons.Outlined.Style,
                        title = "Carta del día",
                        subtitle = if (revealedCard != null) {
                            "Hoy: ${revealedCard.numeral} · ${revealedCard.name}"
                        } else {
                            "Toca para sacar tu única carta de hoy"
                        },
                        onClick = onOpenDailyCard,
                        testTag = "settings_daily_card_row"
                    )
                }

                Text(
                    text = "Notificaciones push",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textSecondary
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surface,
                    border = BorderStroke(0.5.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            SettingsRowItem(
                                icon = Icons.Outlined.NotificationsActive,
                                title = "Activar alertas del sistema",
                                subtitle = "Necesario en Android 13 o superior",
                                onClick = {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                },
                                testTag = "settings_notification_permission_row"
                            )
                            HorizontalDivider(color = palette.border, thickness = 0.5.dp)
                        }
                        SettingsSwitchRow(
                            title = "Mensajes privados",
                            subtitle = "Avisos cuando recibes un DM",
                            checked = notificationPreferences.dmEnabled,
                            onCheckedChange = {
                                onUpdateNotificationPreferences(
                                    it,
                                    notificationPreferences.groupsEnabled,
                                    notificationPreferences.ritualsEnabled
                                )
                            },
                            testTag = "settings_notify_dm_switch"
                        )
                        HorizontalDivider(color = palette.border, thickness = 0.5.dp)
                        SettingsSwitchRow(
                            title = "Mensajes de grupos",
                            subtitle = "Actividad nueva en tus grupos",
                            checked = notificationPreferences.groupsEnabled,
                            onCheckedChange = {
                                onUpdateNotificationPreferences(
                                    notificationPreferences.dmEnabled,
                                    it,
                                    notificationPreferences.ritualsEnabled
                                )
                            },
                            testTag = "settings_notify_groups_switch"
                        )
                        HorizontalDivider(color = palette.border, thickness = 0.5.dp)
                        SettingsSwitchRow(
                            title = "Solicitudes de rituales",
                            subtitle = "Nuevas solicitudes y cambios de estado",
                            checked = notificationPreferences.ritualsEnabled,
                            onCheckedChange = {
                                onUpdateNotificationPreferences(
                                    notificationPreferences.dmEnabled,
                                    notificationPreferences.groupsEnabled,
                                    it
                                )
                            },
                            testTag = "settings_notify_rituals_switch"
                        )
                        HorizontalDivider(color = palette.border, thickness = 0.5.dp)
                        SettingsRowItem(
                            icon = Icons.Outlined.NotificationsActive,
                            title = "Enviar notificación de prueba",
                            subtitle = if (hasNotificationPermission) {
                                "Comprueba cómo llegan las alertas en tu dispositivo"
                            } else {
                                "Primero concede el permiso del sistema"
                            },
                            onClick = {
                                if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onSendTestNotification()
                                }
                            },
                            testTag = "settings_test_notification_row"
                        )
                    }
                }

                Text(
                    text = "Comunidad y seguridad",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textSecondary
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surface,
                    border = BorderStroke(0.5.dp, palette.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        if (showModerationRow) {
                            SettingsRowItem(
                                icon = Icons.Outlined.Shield,
                                title = "Moderación y verificación",
                                subtitle = if (pendingReportsCount > 0) {
                                    "$pendingReportsCount pendiente(s) de revisión"
                                } else {
                                    "Panel exclusivo de administración"
                                },
                                onClick = onOpenModeration,
                                testTag = "settings_moderation_row"
                            )
                            HorizontalDivider(color = palette.border, thickness = 0.5.dp)
                        }
                        SettingsRowItem(
                            icon = Icons.Outlined.Gavel,
                            title = "Normas de la comunidad",
                            subtitle = "Cuidado físico, privacidad y convivencia",
                            onClick = onOpenGuidelines,
                            testTag = "settings_guidelines_row"
                        )
                        HorizontalDivider(color = palette.border, thickness = 0.5.dp)
                        SettingsRowItem(
                            icon = Icons.Outlined.Block,
                            title = "Usuarios bloqueados",
                            subtitle = if (blockedUsers.isEmpty()) "Ninguno" else "${blockedUsers.size} bloqueado(s)",
                            onClick = { showBlockedDialog = true },
                            testTag = "settings_blocked_row"
                        )
                        HorizontalDivider(color = palette.border, thickness = 0.5.dp)
                        SettingsRowItem(
                            icon = Icons.Outlined.PrivacyTip,
                            title = "Política de privacidad",
                            subtitle = "Cómo cuidamos tus datos y permisos",
                            onClick = onOpenPrivacyPolicy,
                            testTag = "settings_privacy_row"
                        )
                        HorizontalDivider(color = palette.border, thickness = 0.5.dp)
                        SettingsRowItem(
                            icon = Icons.Outlined.Description,
                            title = "Términos de uso",
                            subtitle = "Reglas de uso y servicios en Vigilia",
                            onClick = onOpenTerms,
                            testTag = "settings_terms_row"
                        )
                        if (onOpenOnboarding != null) {
                            HorizontalDivider(color = palette.border, thickness = 0.5.dp)
                            SettingsRowItem(
                                icon = Icons.Outlined.HelpOutline,
                                title = "Ver guía inicial",
                                subtitle = "Repasa el recorrido rápido de Vigilia",
                                onClick = onOpenOnboarding,
                                testTag = "settings_replay_onboarding_row"
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                OutlinedButton(
                    onClick = onLogout,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .vigiliaPressScale(0.965f)
                        .testTag("logout_button"),
                    border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Logout,
                        contentDescription = null,
                        tint = palette.danger,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Cerrar sesión", color = palette.danger)
                }

                TextButton(
                    onClick = {
                        deletePassword = ""
                        showDeletePassword = false
                        deleteError = null
                        showDeleteAccountSheet = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .vigiliaPressScale(0.965f)
                        .testTag("settings_delete_account_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteForever,
                        contentDescription = null,
                        tint = palette.danger.copy(alpha = 0.9f),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Eliminar cuenta y datos", color = palette.danger.copy(alpha = 0.9f))
                }

                Text(
                    text = "Vigilia v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 12.dp)
                        .testTag("settings_version_label")
                )
            }
        }
    }

    if (showDeleteAccountSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val submitPasswordDelete = {
            if (!isDeletingAccount && deletePassword.isNotBlank()) {
                deleteError = null
                isDeletingAccount = true
                onDeleteAccountWithPassword(
                    deletePassword,
                    { msg ->
                        isDeletingAccount = false
                        deleteError = msg
                    },
                    {
                        isDeletingAccount = false
                        showDeleteAccountSheet = false
                    }
                )
            }
        }

        ModalBottomSheet(
            onDismissRequest = { if (!isDeletingAccount) showDeleteAccountSheet = false },
            sheetState = sheetState,
            containerColor = palette.surface,
            contentColor = palette.textPrimary,
            modifier = Modifier.testTag("delete_account_verification_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.danger.copy(alpha = 0.14f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Shield,
                                contentDescription = null,
                                tint = palette.danger,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Confirmar eliminación",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Verifica tu identidad antes de borrar tu cuenta",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }

                Text(
                    text = "Se eliminarán definitivamente tu perfil, publicaciones, servicios, tokens y bloqueos tanto en este dispositivo como en la nube. Esta acción no se puede deshacer.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )

                if (!isGoogleAccount) {
                    OutlinedTextField(
                        value = deletePassword,
                        onValueChange = {
                            deletePassword = it
                            if (deleteError != null) deleteError = null
                        },
                        label = { Text("Contraseña actual") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = { showDeletePassword = !showDeletePassword },
                                modifier = Modifier.testTag("delete_account_toggle_password")
                            ) {
                                Icon(
                                    imageVector = if (showDeletePassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (showDeletePassword) "Ocultar contraseña" else "Mostrar contraseña"
                                )
                            }
                        },
                        visualTransformation = if (showDeletePassword) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        isError = !deleteError.isNullOrBlank(),
                        enabled = !isDeletingAccount,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.danger,
                            unfocusedBorderColor = palette.border,
                            errorBorderColor = palette.danger,
                            focusedLabelColor = palette.danger,
                            unfocusedLabelColor = palette.textSecondary
                        ),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { submitPasswordDelete() }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_account_password_input")
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(0.75.dp, palette.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Tu cuenta inició sesión con Google y no usa contraseña de Vigilia. Al continuar te pediremos reautenticar tu cuenta de Google para confirmar el borrado.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                if (!deleteError.isNullOrBlank()) {
                    Text(
                        text = deleteError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.danger,
                        modifier = Modifier.testTag("delete_account_error_text")
                    )
                }

                Spacer(Modifier.height(2.dp))

                if (!isGoogleAccount) {
                    Button(
                        onClick = submitPasswordDelete,
                        enabled = deletePassword.isNotBlank() && !isDeletingAccount,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.danger,
                            contentColor = palette.bg
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("delete_account_confirm_button")
                    ) {
                        if (isDeletingAccount) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = palette.bg
                            )
                        } else {
                            Text(
                                text = "Confirmar y eliminar",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                } else {
                    Button(
                        onClick = {
                            if (!isDeletingAccount) {
                                deleteError = null
                                isDeletingAccount = true
                                onDeleteAccountWithGoogle(
                                    { msg ->
                                        isDeletingAccount = false
                                        deleteError = msg
                                    },
                                    {
                                        isDeletingAccount = false
                                        showDeleteAccountSheet = false
                                    }
                                )
                            }
                        },
                        enabled = !isDeletingAccount,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.danger,
                            contentColor = palette.bg
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("delete_account_google_reauth_button")
                    ) {
                        if (isDeletingAccount) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = palette.bg
                            )
                        } else {
                            Text(
                                text = "Reautenticar con Google y eliminar",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                }

                TextButton(
                    onClick = { showDeleteAccountSheet = false },
                    enabled = !isDeletingAccount,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Cancelar", color = palette.textSecondary)
                }
            }
        }
    }

    if (showBlockedDialog) {
        AlertDialog(
            onDismissRequest = { showBlockedDialog = false },
            containerColor = palette.surface,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textPrimary,
            title = { Text("Usuarios bloqueados") },
            text = {
                if (blockedUsers.isEmpty()) {
                    Text(
                        text = "No tienes cuentas bloqueadas.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        blockedUsers.forEach { blocked ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("@${blocked.alias}", style = MaterialTheme.typography.bodyMedium)
                                TextButton(onClick = { onUnblockUser(blocked.userId, blocked.alias) }) {
                                    Text("Desbloquear", color = palette.accent)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBlockedDialog = false }) {
                    Text("Cerrar")
                }
            }
        )
    }
}

@Composable
private fun SettingsRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = LocalVigiliaPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.textPrimary,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = palette.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
        }
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = palette.textSecondary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val palette = LocalVigiliaPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = palette.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
