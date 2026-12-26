# 05 · Normas Comunitarias, Privacidad y Checklist de Producción

## 1. Normas de la comunidad Vigilia
1. **Cuidado físico y rigor:** Prohibido recomendar la ingestión de hierbas tóxicas, aceites esenciales sin diluir, sustancias peligrosas o sustituir tratamientos médicos profesionales con rituales o conjuros.
2. **Cero estafas ni coerción:** Prohibido cobrar por "limpias urgentes", amenazas de maldición o promesas de resultados médicos/financieros garantizados.
3. **Privacidad y respeto:** Respeta el alias de cada integrante. Queda estrictamente prohibido el *doxxing* (publicar nombres reales, teléfonos, domicilios o fotos sin consentimiento).
4. **Convivencia entre corrientes:** Se permiten todas las tradiciones y prácticas consensuadas bajo trato respetuoso; no se tolera acoso, discurso de odio ni hostigamiento.
5. **Crédito en reposts:** Comparte el trabajo ajeno usando siempre el botón de *Repostear* para mantener visible a la autora o autor original.

---

## 2. Privacidad y arquitectura de alias
- La identidad pública dentro del feed y los grupos es exclusivamente el **`@alias`** elegido por la persona.
- El correo electrónico se utiliza únicamente para autenticación y recuperación de acceso; nunca se renderiza en tarjetas del feed, listados de grupos ni perfiles públicos de terceros.
- Al migrar a Supabase, la tabla `public.profiles` **no incluye columna de correo**, separando PII (`auth.users`) de los datos públicos comunitarios.

---

## 3. Checklist de seguridad para pasar de local a Supabase en producción
- [ ] Configurar `SUPABASE_URL` y `SUPABASE_ANON_KEY` exclusivamente mediante secretos de entorno (`BuildConfig`), **nunca** `service_role` en el cliente Android.
- [ ] Habilitar **Row Level Security (RLS)** en todas las tablas (`profiles`, `posts`, `saved_posts`, `groups`, `group_members`, `group_messages`, `user_blocks`, `reports`).
- [ ] Activar verificación de correo y límite de tasa (*rate limiting*) en Supabase Auth para registro y recuperación de contraseña.
- [ ] Subir imágenes comprimidas a un bucket privado/firmado de Supabase Storage (`media/`) con validación de MIME (`image/jpeg`, `image/webp`) y límite máximo de tamaño (<= 2 MB por foto).
- [ ] Configurar limpieza automática de metadatos EXIF (ubicación GPS, modelo de dispositivo) al comprimir imágenes antes de subirlas (ya implementado en `ImageCompressor.kt`).
- [ ] Revisar reportes almacenados en `public.reports` desde un panel de moderación con rol administrativo separado en backend.
