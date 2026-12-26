# Checklist de Lanzamiento a Producción — Vigilia

## 1. Generar tu keystore de producción (solo una vez, guárdalo en un lugar seguro)
```bash
keytool -genkey -v -keystore my-upload-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
```
> ⚠️ **Nunca subas `my-upload-key.jks` ni sus contraseñas a Git.**

## 2. Obtener SHA-1 y SHA-256 de producción (OBLIGATORIO para Google Sign-In)
```bash
keytool -list -v -keystore my-upload-key.jks -alias upload
```
1. Ve a **Firebase Console → Configuración del proyecto → Tus apps → Android (`com.aistudio.vigilia.mknqvr`)**.
2. Agrega las huellas **SHA-1** y **SHA-256** del keystore de producción.
3. Cuando actives **Play App Signing** en Google Play Console, agrega también el SHA-1/SHA-256 del *certificado de firma de la app* que te entrega Play Console.
4. Descarga el `google-services.json` actualizado si cambió.

## 3. Habilitar Firebase Storage y desplegar reglas + Cloud Functions
1. En **Firebase Console → Storage**, haz clic en *Comenzar* (crea el bucket `gen-lang-client-0120907664.firebasestorage.app`).
2. Para notificaciones push reales en segundo plano (Cloud Functions), activa el **plan Blaze** (tiene cuota gratuita amplia).
3. Despliega reglas y funciones desde la raíz del proyecto:
```bash
firebase deploy --only storage,functions
```
*(Las reglas de Firestore ya están desplegadas en la base `ai-studio-android-vigilia-ce36e0d7-8020-4de5-8821-45dab835ef33`.)*

## 4. Publicar URL pública de Política de Privacidad
- Aloja `docs/legal/privacy-policy.html` en Firebase Hosting, GitHub Pages o tu dominio.
- Copia la URL `https://...` y pégala en **Google Play Console → Contenido de la app → Política de privacidad**.
- También completa la sección **Seguridad de los datos** declarando:
  - Correo electrónico (cuenta privada)
  - Perfil/alias y contenido generado por el usuario
  - Fotos seleccionadas por el usuario (subidas opcionalmente)
  - Eliminación de cuenta disponible dentro de la app (`Configuración → Eliminar cuenta y datos`)

## 5. Generar el bundle `.aab` de release (con R8 activo)
```bash
export KEYSTORE_PATH="$(pwd)/my-upload-key.jks"
export STORE_PASSWORD="tu_store_password"
export KEY_PASSWORD="tu_key_password"
./gradlew :app:bundleRelease
```
El archivo listo para subir a Play Console quedará en:
`app/build/outputs/bundle/release/app-release.aab`

Antes de cada nueva publicación, incrementa `versionCode` y `versionName` en `app/build.gradle.kts`.
