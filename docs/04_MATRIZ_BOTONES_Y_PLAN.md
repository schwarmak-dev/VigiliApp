# 04 · Matriz de Funcionalidad de Controles y Plan de Pruebas

## 1. Matriz de Funcionalidad de Controles (Cero Botones Muertos)

| Pantalla | Control | Acción exacta | Permiso / API nativa | Persistencia | Feedback éxito / error |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Auth** | Entrar / Crear cuenta | Valida formato de correo, alias único y contraseña (>=6); autentica o registra usuario. | Ninguno | Room (`users`) + DataStore (`session_user_id`) | Navega a Inicio / Error inline claro en español |
| **Auth** | Acceso de prueba (`@selene_hierbas`) | Inicia sesión inmediata con cuenta semilla precargada. | Ninguno | DataStore (`session_user_id`) | Navega a Inicio con comunidad poblada |
| **Auth** | Olvidé mi contraseña | Abre flujo de recuperación local: verifica correo, genera código temporal visible y actualiza hash. | Ninguno | Room (`users`) | Snackbar *"Contraseña actualizada"* / Error si no existe |
| **Inicio** | Píldora Lunar GMT | Abre hoja de detalle lunar con fase, % iluminación, edad, días a llena/nueva y selector Norte/Sur. | `java.time.ZonedDateTime` | DataStore (`hemisphere`) | Actualiza ícono SVG lunar al instante |
| **Inicio** | Buscar + Chips categoría | Filtra publicaciones en tiempo real por categoría y texto/alias. | Ninguno | Estado reactivo en ViewModel | Lista filtrada o estado vacío con botón *Limpiar filtros* |
| **Inicio** | Guardar apunte | Alterna guardado privado del post en carpeta `General`. | Ninguno | Room (`saved_posts`) | Ícono relleno + Snackbar *"Apunte guardado"* |
| **Inicio** | Repostear | Abre hoja para elegir destino (Perfil o Grupo unido) y comentario opcional; preserva crédito al autor original. | Ninguno | Room (`posts`) | Publica repost con enlace/crédito al autor original + Snackbar |
| **Inicio** | Compartir texto | Abre Android Sharesheet nativo con texto + crédito (fallback al portapapeles). | `Intent.ACTION_SEND` / `ClipboardManager` | Ninguno | Hoja de compartir del sistema o toast de copiado |
| **Inicio** | Menú (Editar / Eliminar / Reportar / Bloquear) | Editar abre redactor precargado; Eliminar borra tras confirmar; Reportar guarda motivo; Bloquear oculta usuario. | Ninguno | Room (`posts`, `reports`, `blocked_users`) | Confirmación visual inmediata |
| **Visor Foto** | Guardar imagen / Compartir | Guarda copia JPEG en `Pictures/Vigilia` o comparte vía `FileProvider`. | `MediaStore` (sin permisos en Android 10+) / `FileProvider` | Almacenamiento público de imágenes | Snackbar *"Imagen guardada en Pictures/Vigilia"* |
| **Publicar** | Elegir de galería | Abre Android Photo Picker (hasta 4 imágenes) y las comprime en cliente. | `PickMultipleVisualMedia` (cero permisos) | `filesDir/media/` + Room | Miniaturas con botón quitar / Aviso si falla decodificación |
| **Publicar** | Tomar foto | Verifica permiso `CAMERA`; si se otorga abre cámara nativa y comprime; si se niega ofrece fallback a galería. | `Manifest.permission.CAMERA` + `TakePicture` | `filesDir/media/` + Room | Foto adjunta / Diálogo no bloqueante si se deniega |
| **Publicar** | Guardar borrador automático | Persiste texto y categoría en cada cambio para evitar pérdida accidental. | Ninguno | DataStore (`draft_text`, `draft_category`) | Indicador sutil *"Borrador guardado"* |
| **Grupos** | Crear círculo / Unirse / Solicitar | Crea grupo nuevo o une/envía solicitud según política del grupo. | Ninguno | Room (`groups`, `group_members`) | Grupo visible y accesible / Estado *Solicitud pendiente* |
| **Detalle Grupo** | Aprobar / Rechazar solicitud (Admin) | Cambia estado de miembro pendiente a activo o lo retira. | Ninguno | Room (`group_members`) | Lista de miembros actualizada + Snackbar |
| **Detalle Grupo** | Enviar mensaje / foto + Fijar apunte | Envía texto y/o foto comprimida al chat; admin puede fijar/desfijar en la cabecera. | `PickVisualMedia` / `CAMERA` | Room (`group_messages`) | Mensaje visible en tiempo real y en *Apuntes fijados* |
| **Perfil** | Selector de Tema (3) | Cambia entre *Oscuro Orgánico*, *Rosa Viejo* y *Pergamino* al instante. | Ninguno | DataStore (`app_theme`) | Toda la interfaz cambia en vivo y persiste |
| **Perfil** | Editar perfil / Desbloquear / Normas / Cerrar sesión | Actualiza alias, bio, práctica y avatar; desbloquea usuarios; abre normas; limpia sesión. | `PickVisualMedia` / `CAMERA` | Room + DataStore | Cambios guardados al instante |

---

## 2. Checklist de pruebas manuales
1. **Registro y recuperación:** Crear cuenta nueva, cerrar sesión, recuperar contraseña con correo registrado y volver a entrar.
2. **Permisos de cámara denegados:** Negar `CAMERA` al tocar *Tomar foto*; verificar que NO crashea ni bloquea, muestra aviso claro y permite elegir de galería de inmediato.
3. **Subida y compresión:** Adjuntar 2–4 fotos desde galería, publicar, abrir visor y probar *Guardar en dispositivo*.
4. **Borrador persistente:** Escribir texto en *Publicar*, cambiar de pestaña sin publicar, volver y comprobar que el borrador sigue intacto.
5. **Guardar y Repostear:** Guardar un apunte en *Guardados*, repostear otro con cita a un grupo y verificar que conserva `@autor` original visible.
6. **Grupos y Apuntes fijados:** Crear un círculo con aprobación, entrar a uno abierto, enviar mensaje con foto y fijar un mensaje como admin.
7. **Luna GMT + Hemisferio:** Verificar que muestra el offset GMT del dispositivo y que al cambiar Norte ↔ Sur cambia la orientación de la luna iluminada.
8. **Temas y contraste:** Probar los 3 temas (*Oscuro Orgánico*, *Rosa Viejo*, *Pergamino*), reiniciar la app y validar legibilidad y persistencia.
9. **Moderación:** Reportar una publicación, bloquear a un autor (desaparece del feed) y desbloquearlo desde Perfil.
