# Cloud Functions — Recuperación real de contraseña (Vigilia)

Estas funciones (2ª generación) envían un código real de 6 dígitos por correo usando **Resend** o **Brevo**, con:
- Expiración estricta de **10 minutos**.
- Respuesta neutra anti-enumeración y piso mínimo de tiempo de respuesta.
- **60 segundos** de espera entre reenvíos, tope por correo y por IP por hora.
- Máximo **5 intentos fallidos** por código (comparación en tiempo constante sobre hash `scrypt` con sal aleatoria).
- Claves privadas únicamente en **Firebase Secret Manager** (nunca dentro del APK).

## 1. Requisitos previos

1. Proyecto Firebase con plan **Blaze** (requerido para Cloud Functions salientes).
2. Cuenta verificada en **Resend** (recomendado) o **Brevo** con tu dominio remitente verificado (ej. `no-reply@tudominio.com`).
3. CLI de Firebase instalada (`npm install -g firebase-tools`).

## 2. Configurar secretos y parámetros

Desde la carpeta raíz donde inicialices Firebase:

```bash
cd functions
npm install

# Si usas Resend (por defecto):
firebase functions:secrets:set RESEND_API_KEY

# Si prefieres Brevo:
# 1. Configura el secreto:
firebase functions:secrets:set BREVO_API_KEY
# 2. En functions/index.js cambia `secrets: [RESEND_API_KEY]` por `secrets: [BREVO_API_KEY]`
```

Define los parámetros en tu archivo `.env.<tu-project-id>` dentro de `functions/`:

```env
EMAIL_PROVIDER=resend
EMAIL_FROM=Vigilia <no-reply@tudominio.com>
EMAIL_FROM_NAME=Vigilia
```

## 3. Reglas de Firestore

Copia el contenido de `firestore.password_reset.rules` dentro de tu `firestore.rules` para bloquear cualquier lectura o escritura directa desde la app móvil.

## 4. Desplegar

```bash
firebase deploy --only functions
```

Al finalizar, Firebase mostrará la URL base (por ejemplo:
`https://us-central1-tu-proyecto.cloudfunctions.net`).

## 5. Conectar con la app Android

Pasa esa URL pública HTTPS al compilar la app (no es un secreto):

```bash
./gradlew :app:assembleDebug -PPASSWORD_RESET_BASE_URL=https://us-central1-tu-proyecto.cloudfunctions.net
```

O defínela como variable de entorno `PASSWORD_RESET_BASE_URL` en tu entorno de CI/compilación.
