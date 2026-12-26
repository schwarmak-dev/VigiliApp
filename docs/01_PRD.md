# 01 · PRD — Vigilia (Red Social Comunitaria para Practicantes)

> **Opciones de nombre propuestas (provisional en prototipo: `Vigilia`):**
> 1. **Vigilia** *(elegida para el build)* — Sobria, evoca vela, estudio nocturno y atención plena sin clichés.
> 2. **Bitácora** — Directa al concepto de archivo de campo, rituales y apuntes ordenados.
> 3. **Almanaque** — Referencia editorial a ciclos lunares, herbolaria y registro estacional.

---

## 1. Problema y propósito
- **Problema real:** Las comunidades de brujería, magia práctica y esoterismo sufren cierres de cuenta y reducción de alcance en redes masivas (Meta, TikTok) por publicar rituales, herbolaria o conjuros. Al migrar a chats (WhatsApp, Telegram, Discord), el conocimiento valioso se entierra bajo cientos de mensajes diarios.
- **Solución:** Una aplicación comunitaria mobile-first simple, directa y segura donde cada practicante opera bajo un **alias público**, publica apuntes ordenados por categoría y fotos comprimidas, guarda rituales en su archivo privado, repostea con crédito intacto hacia su perfil o hacia grupos, y conversa en Círculos con **apuntes fijados** para preservar lo esencial.

---

## 2. Usuarios tipo
1. **Practicante reservada/o (alias + archivo):** Busca leer, guardar hierbas y rituales sin exponer su nombre real ni datos personales.
2. **Curador/a de conocimiento:** Publica recetas, correspondencias y reflexiones con fotografías propias; valora que al repostear se respete su autoría original.
3. **Administrador/a de Círculo:** Coordina un grupo por corriente o afinidad (abierto o por aprobación) y fija los apuntes fundamentales arriba del chat.

---

## 3. Reglas de negocio y supuestos del MVP
- **Supuesto 1 (Máximo de fotos):** Máximo **4 fotografías** por publicación y **1 fotografía** por mensaje de chat, comprimidas en cliente (máx. 1280 px de lado mayor, JPEG 78%).
- **Supuesto 2 (Permisos de fijado en grupos):** Solo quien **administra el grupo** puede fijar o desfijar mensajes en el panel de *Apuntes fijados* (evita desorden en grupos grandes).
- **Supuesto 3 (Sesión local de prueba inmediata):** El arranque muestra inicio de sesión y registro reales con correo/contraseña en el almacenamiento local, más un acceso rápido de 1 toque a la cuenta semilla (`@selene_hierbas`) para evaluar todo el ecosistema desde el minuto 1.
- **Supuesto 4 (Bloqueo y visibilidad):** Bloquear a un usuario oculta de inmediato sus publicaciones, reposts y mensajes del feed y de los grupos para quien bloquea, con opción de desbloqueo desde Perfil.

---

## 4. Alcance exacto del MVP y criterios de aceptación

| Módulo | Alcance | Criterios de aceptación verificables |
| :--- | :--- | :--- |
| **1. Cuentas y Alias** | Registro/inicio con correo y contraseña, recuperación de acceso local/lista para Auth real, cierre de sesión, perfil con `@alias`, bio, práctica/corriente y avatar (galería o cámara). | 1. El usuario puede crear cuenta nueva con alias único y correo.<br>2. La contraseña se almacena con hash SHA-256 + salt.<br>3. Recuperar acceso permite definir nueva contraseña.<br>4. Editar perfil actualiza alias, bio, práctica y foto de forma persistente. |
| **2. Feed Social** | Publicaciones de texto + hasta 4 fotos comprimidas. Categorías: *Ritual*, *Conjuro*, *Hierbas*, *Tarot*, *Reflexión*, *Pregunta*. Búsqueda de texto y filtro por categoría. | 1. Filtrar por chip de categoría muestra solo coincidencias.<br>2. Buscar filtra por texto, alias o práctica en tiempo real.<br>3. Las imágenes seleccionadas se comprimen en cliente antes de persistir.<br>4. El borrador del redactor sobrevive si se sale de la pantalla. |
| **3. Guardar y Repostear** | Guardar en archivo privado (estructura con carpeta preparada). Repostear a perfil o a un grupo conservando crédito y enlace visible al autor original + comentario propio opcional. | 1. Tocar *Guardar* persiste el apunte en la pestaña *Guardados*.<br>2. Tocar *Repostear* permite elegir destino (Perfil o Grupo unido) y comentario.<br>3. La tarjeta reposteada muestra explícitamente *"Reposteado por @X · Original de @autor"* y permite navegar/filtrar por el autor original. |
| **4. Grupos (Círculos)** | Crear grupos (abiertos o con aprobación), unirse/solicitar ingreso, aprobar/rechazar solicitudes (admin), chat en tiempo real (texto + fotos) y sección superior de *Apuntes fijados*. | 1. Crear grupo lo añade inmediatamente con el creador como admin.<br>2. Grupos con aprobación muestran estado *Pendiente* hasta que el admin aprueba.<br>3. Enviar mensaje/foto actualiza el chat reactivamente.<br>4. Fijar un mensaje lo muestra en la barra superior de *Apuntes fijados*. |
| **5. Indicador Lunar GMT** | Componente discreto siempre visible en cabecera con fase actual calculada según zona horaria/offset GMT del dispositivo, % iluminación, edad lunar, días a próxima luna llena/nueva y selector Hemisferio Sur/Norte. | 1. Muestra fase exacta sin llamadas de red ni API keys.<br>2. Muestra offset GMT local (ej. `GMT-06:00`).<br>3. Cambiar entre Hemisferio Norte y Sur invierte inmediatamente la orientación visual de la fase iluminada y persiste. |
| **6. Selector de Tema** | Cambio instantáneo y persistente entre *Oscuro Orgánico* (defecto), *Rosa Viejo / Cuarzo Ahumado* y *Pergamino*. | 1. Cambiar tema actualiza toda la UI al instante sin reiniciar.<br>2. El tema elegido persiste tras cerrar y reabrir la app. |
| **7. Seguridad y Moderación** | Bloqueo/desbloqueo de usuarios, reporte con motivo y confirmación registrada, edición/borrado de publicaciones propias y vista de normas comunitarias. | 1. Editar o eliminar una publicación propia actualiza el feed.<br>2. Reportar guarda el registro y muestra confirmación real.<br>3. Bloquear oculta al instante todo contenido de ese autor. |

---

## 5. Fuera del MVP (estrictamente excluido)
- Videos largos, Reels o reproducción automática pesada.
- Transmisiones en vivo.
- Tienda, pasarelas de pago o suscripciones.
- Lecturas de tarot con IA, chatbots u horóscopos automáticos.
- Rachas, puntos XP, niveles o medallas gamificadas infantiles.
