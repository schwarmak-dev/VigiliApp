package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalVigiliaPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalScreen(
    initialTab: Int = 0, // 0 = Privacidad, 1 = Términos
    onBack: () -> Unit
) {
    val palette = LocalVigiliaPalette.current
    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 1)) }

    BackHandler(onBack = onBack)

    Scaffold(
        containerColor = palette.bg,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (selectedTab == 0) "Política de privacidad" else "Términos de uso",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("legal_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Volver"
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
            ) {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = palette.bg,
                    contentColor = palette.textPrimary,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = palette.accentSecondary
                        )
                    },
                    divider = { HorizontalDivider(color = palette.border, thickness = 0.5.dp) }
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Privacidad") },
                        modifier = Modifier.testTag("legal_tab_privacy")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Términos") },
                        modifier = Modifier.testTag("legal_tab_terms")
                    )
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text(
                            text = "Última actualización: diciembre 2026",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }

                    if (selectedTab == 0) {
                        item {
                            LegalSectionCard(
                                title = "1. Datos que recopilamos",
                                body = "Cuando inicias sesión con Google o creas un perfil en Vigilia, almacenamos tu alias público, biografía, práctica, rol (Cliente o Brujo/a), fotos que decides subir y contenido que publicas (apuntes, comentarios, mensajes y servicios). Tu correo electrónico se almacena de forma privada y nunca se expone a otros usuarios."
                            )
                        }
                        item {
                            LegalSectionCard(
                                title = "2. Cómo usamos la información",
                                body = "Utilizamos tus datos exclusivamente para operar la comunidad: autenticar tu sesión, sincronizar tus publicaciones, mensajes privados, grupos y solicitudes entre dispositivos, y enviarte notificaciones push mediante Firebase Cloud Messaging si otorgas permiso. No vendemos ni compartimos tus datos con terceros con fines publicitarios."
                            )
                        }
                        item {
                            LegalSectionCard(
                                title = "3. Servicios en la nube",
                                body = "Vigilia utiliza infraestructura de Google Firebase (Authentication, Cloud Firestore, Cloud Storage y Cloud Messaging) con reglas de acceso estrictas. Los mensajes privados solo son accesibles por los dos participantes; los reportes y solicitudes de verificación solo por administradores autorizados."
                            )
                        }
                        item {
                            LegalSectionCard(
                                title = "4. Permisos del dispositivo",
                                body = "Solicitamos acceso a Cámara únicamente cuando decides tomar una foto, y a Micrófono únicamente al grabar una nota de voz en los chats. Para elegir imágenes de la galería usamos el selector seguro de Android sin permisos de almacenamiento amplios. Las notificaciones requieren tu autorización explícita en Android 13+."
                            )
                        }
                        item {
                            LegalSectionCard(
                                title = "5. Eliminación de cuenta y datos",
                                body = "Puedes eliminar tu cuenta y tus datos personales en cualquier momento desde Configuración → Eliminar cuenta y datos. Al confirmar, borramos tu perfil, correo privado, tokens de notificaciones, bloqueos, publicaciones y servicios asociados tanto en tu dispositivo como en la nube. También puedes escribir a schwarmak.dev@gmail.com para asistencia adicional."
                            )
                        }
                    } else {
                        item {
                            LegalSectionCard(
                                title = "1. Uso responsable de la comunidad",
                                body = "Vigilia es un espacio de intercambio cultural, simbólico y espiritual. Está prohibido publicar contenido que promueva daños físicos, ingestión de plantas tóxicas o aceites esenciales, promesas médicas engañosas, acoso, odio, doxxing o spam."
                            )
                        }
                        item {
                            LegalSectionCard(
                                title = "2. Servicios entre usuarios",
                                body = "Los valores en CLP publicados por prestadores (mentorías, lecturas, talleres o rituales) son referenciales y acordados directamente entre cliente y prestador. Vigilia no reemplaza atención médica, psicológica, legal ni financiera profesional."
                            )
                        }
                        item {
                            LegalSectionCard(
                                title = "3. Verificación de prestadores",
                                body = "La insignia de prestador verificado es otorgada únicamente por administradores tras revisar los antecedentes declarados. El mal uso de la plataforma o reportes confirmados pueden derivar en la revocación de la insignia o suspensión de la cuenta."
                            )
                        }
                        item {
                            LegalSectionCard(
                                title = "4. Contenido y moderación",
                                body = "Eres responsable del contenido y las imágenes que compartes. Cualquier persona puede reportar contenido inapropiado y bloquear cuentas. El equipo administrador revisa los reportes y puede retirar publicaciones o restringir el acceso ante infracciones."
                            )
                        }
                        item {
                            LegalSectionCard(
                                title = "5. Contacto y cambios",
                                body = "Podemos actualizar estos términos o la política de privacidad para mejorar la seguridad y cumplir con los requisitos de Google Play. Para dudas, reclamos o solicitudes de datos, contacta a schwarmak.dev@gmail.com."
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegalSectionCard(
    title: String,
    body: String
) {
    val palette = LocalVigiliaPalette.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.surface,
        border = BorderStroke(0.5.dp, palette.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
        }
    }
}
