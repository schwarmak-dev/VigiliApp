# 02 · Arquitectura, Capa de Datos y Especificación Lunar

## 1. Arquitectura de la aplicación (Android Kotlin + Jetpack Compose)
La app sigue **MVVM + Repository Pattern** desacoplado para operar 100% local desde el primer arranque (Room SQLite + Preferences DataStore + almacenamiento interno comprimido) y migrar limpiamente a **Supabase** mediante un `CommunityRepository` intercambiable.

### Mapa de pantallas y navegación
- **Auth (`auth`):** Inicio de sesión, Registro de cuenta (con alias y avatar), Recuperar acceso y acceso rápido de prueba.
- **Inicio / Feed (`feed`):** Cabecera con indicador lunar GMT + acceso a Tema/Normas, barra de búsqueda, chips de categoría y tarjetas de publicaciones/reposts.
- **Publicar (`compose` / `compose/{editPostId}`):** Redactor con borrador persistente, selector de categoría, galería (Photo Picker) y cámara con fallback seguro.
- **Grupos / Círculos (`groups` → `group_detail/{groupId}`):** Lista de círculos propios y descubribles, diálogo de creación, gestión de solicitudes (admin), panel colapsable de *Apuntes fijados* y chat en tiempo real.
- **Guardados (`saved`):** Archivo privado de apuntes guardados con filtro por carpeta (`General`) y categoría.
- **Perfil (`profile`):** Datos del alias actual, edición de perfil, pestañas (*Mis apuntes*, *Reposts*, *Guardados*), selector de los **3 temas**, selector de **Hemisferio lunar**, gestión de **Usuarios bloqueados**, **Normas de comunidad** y **Cerrar sesión**.

### Estructura de carpetas
```text
app/src/main/java/com/example/
├── data/
│   ├── local/          # Room Entities, DAOs, AppDatabase, PreferencesStore, SeedData
│   ├── media/          # ImageCompressor (downscale + JPEG), MediaStorageHelper (MediaStore/Share)
│   └── repository/     # CommunityRepository (abstracción lista para SupabaseAdapter)
├── domain/
│   ├── lunar/          # LunarCalculator (cálculo astronómico UTC -> GMT local + hemisferio)
│   └── model/          # Modelos de dominio, categorías, temas y estado de sesión
├── ui/
│   ├── components/     # MoonIndicator, MoonPhaseCanvas, PostCard, ThemePicker, Report/Repost sheets
│   ├── screens/        # AuthScreen, FeedScreen, ComposeScreen, GroupsScreen, GroupDetailScreen, SavedScreen, ProfileScreen
│   ├── theme/          # Color.kt (3 paletas), Theme.kt (tokens semánticos), Type.kt (Lora + Inter)
│   └── viewmodel/      # VigiliaViewModel + UiState
└── MainActivity.kt     # enableEdgeToEdge, NavHost, SnackbarHost
```

---

## 2. Estrategia de compresión y almacenamiento de fotos
- **Selección desde galería:** `ActivityResultContracts.PickMultipleVisualMedia(4)` (Android Photo Picker nativo, cero permisos de almacenamiento amplios).
- **Captura con cámara:** `ActivityResultContracts.TakePicture` con `FileProvider` y solicitud de `Manifest.permission.CAMERA` únicamente al tocar *Tomar foto*. Si el usuario niega el permiso, se muestra diálogo explicativo con botones **Elegir de galería** y **Reintentar / Ajustes**.
- **Compresión en cliente:** Antes de guardar en `filesDir/media/`, cada imagen se decodifica con `inJustDecodeBounds`, se submuestrea (`inSampleSize`), se rota según EXIF, se escala a un máximo de `1280px` en su lado mayor y se comprime a `JPEG` calidad `78%`.
- **Descarga al dispositivo:** Al abrir una imagen en visor completo, el botón *Guardar en dispositivo* escribe el archivo en `MediaStore.Images.Media` (`Pictures/Vigilia`) sin requerir permisos heredados en Android 10+.

---

## 3. Especificación exacta del Módulo Lunar (100% local, GMT + Hemisferio)
Sin APIs externas ni claves. Se usa la época de Luna Nueva de referencia astronómica de Jean Meeus:
- **Época de referencia UTC:** `2000-01-06T18:14:00Z` (`947182440000L` ms Unix).
- **Ciclo sinódico medio:** `SYNODIC_MONTH_DAYS = 29.53058867`.
- **Cálculo:**
  1. Se toma el instante actual `ZonedDateTime.now(zoneId)` (por defecto la zona horaria del dispositivo, mostrando su offset explícito, ej. `GMT-06:00`).
  2. `elapsedDays = (nowEpochMillis - REFERENCE_NEW_MOON_MS) / 86_400_000.0`.
  3. `lunarAgeDays = ((elapsedDays % SYNODIC_MONTH_DAYS) + SYNODIC_MONTH_DAYS) % SYNODIC_MONTH_DAYS` *(maneja fechas previas o futuras sin negativos)*.
  4. `phaseFraction = lunarAgeDays / SYNODIC_MONTH_DAYS` *(0.0 = nueva, 0.5 = llena)*.
  5. `illuminationPercent = ((1.0 - cos(2 * PI * phaseFraction)) / 2.0 * 100.0).roundToInt()`.
  6. **Días hasta próxima Luna Llena:** si `lunarAgeDays <= 14.765`, `14.765 - lunarAgeDays`; si no, `(29.5306 - lunarAgeDays) + 14.765`.
  7. **Días hasta próxima Luna Nueva:** `29.5306 - lunarAgeDays`.
  8. **Orientación por Hemisferio:** En el **Hemisferio Norte**, la fase creciente ilumina el borde **derecho**; en el **Hemisferio Sur**, el borde **izquierdo** (el componente `MoonPhaseCanvas` invierte horizontalmente el arco iluminado cuando `hemisphere == Hemisphere.SOUTH`).

---

## 4. Esquema PostgreSQL para Supabase + Políticas RLS (Listo para producción)

```sql
-- Extensiones necesarias
create extension if not exists "pgcrypto";

-- 1. Perfiles (ligados a auth.users, nunca exponen correo público)
create table public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  alias text unique not null check (char_length(alias) between 3 and 30),
  bio text not null default '',
  practice text not null default '',
  avatar_url text,
  preferred_theme text not null default 'organic_dark',
  hemisphere text not null default 'north',
  created_at timestamptz not null default now()
);

-- 2. Publicaciones y Reposts
create table public.posts (
  id uuid primary key default gen_random_uuid(),
  author_id uuid not null references public.profiles(id) on delete cascade,
  category text not null check (category in ('Ritual','Conjuro','Hierbas','Tarot','Reflexión','Pregunta')),
  content text not null check (char_length(content) between 1 and 4000),
  image_urls text[] not null default '{}',
  repost_of_post_id uuid references public.posts(id) on delete set null,
  original_author_alias text,
  quote_comment text,
  target_group_id uuid,
  created_at timestamptz not null default now(),
  updated_at timestamptz
);

-- 3. Guardados privados (con carpeta extensible)
create table public.saved_posts (
  user_id uuid not null references public.profiles(id) on delete cascade,
  post_id uuid not null references public.posts(id) on delete cascade,
  folder_name text not null default 'General',
  created_at timestamptz not null default now(),
  primary key (user_id, post_id)
);

-- 4. Grupos / Círculos
create table public.groups (
  id uuid primary key default gen_random_uuid(),
  name text not null check (char_length(name) between 3 and 60),
  description text not null default '',
  focus text not null default '',
  join_policy text not null default 'open' check (join_policy in ('open','approval')),
  admin_id uuid not null references public.profiles(id) on delete cascade,
  created_at timestamptz not null default now()
);

create table public.group_members (
  group_id uuid not null references public.groups(id) on delete cascade,
  user_id uuid not null references public.profiles(id) on delete cascade,
  role text not null default 'member' check (role in ('admin','member')),
  status text not null default 'active' check (status in ('active','pending')),
  joined_at timestamptz not null default now(),
  primary key (group_id, user_id)
);

-- 5. Mensajes de grupo y apuntes fijados
create table public.group_messages (
  id uuid primary key default gen_random_uuid(),
  group_id uuid not null references public.groups(id) on delete cascade,
  sender_id uuid not null references public.profiles(id) on delete cascade,
  content text not null default '',
  image_url text,
  is_pinned boolean not null default false,
  created_at timestamptz not null default now()
);

-- 6. Bloqueos y reportes
create table public.user_blocks (
  blocker_id uuid not null references public.profiles(id) on delete cascade,
  blocked_id uuid not null references public.profiles(id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (blocker_id, blocked_id)
);

create table public.reports (
  id uuid primary key default gen_random_uuid(),
  reporter_id uuid not null references public.profiles(id) on delete cascade,
  target_type text not null check (target_type in ('post','message','user')),
  target_id uuid not null,
  reason text not null,
  details text not null default '',
  created_at timestamptz not null default now()
);

-- ACTIVAR RLS EN TODAS LAS TABLAS
alter table public.profiles enable row level security;
alter table public.posts enable row level security;
alter table public.saved_posts enable row level security;
alter table public.groups enable row level security;
alter table public.group_members enable row level security;
alter table public.group_messages enable row level security;
alter table public.user_blocks enable row level security;
alter table public.reports enable row level security;

-- POLÍTICAS RLS ESENCIALES
create policy "Perfiles visibles a usuarios autenticados"
  on public.profiles for select to authenticated using (true);
create policy "Usuario edita solo su perfil"
  on public.profiles for update to authenticated using (auth.uid() = id);

create policy "Posts visibles excepto bloqueados"
  on public.posts for select to authenticated
  using (
    not exists (
      select 1 from public.user_blocks b
      where b.blocker_id = auth.uid() and b.blocked_id = posts.author_id
    )
  );
create policy "Usuario crea, edita y borra sus propios posts"
  on public.posts for all to authenticated
  using (auth.uid() = author_id) with check (auth.uid() = author_id);

create policy "Guardados estrictamente privados"
  on public.saved_posts for all to authenticated
  using (auth.uid() = user_id) with check (auth.uid() = user_id);

create policy "Mensajes solo visibles a miembros activos"
  on public.group_messages for select to authenticated
  using (
    exists (
      select 1 from public.group_members gm
      where gm.group_id = group_messages.group_id
        and gm.user_id = auth.uid() and gm.status = 'active'
    )
  );
create policy "Miembros activos pueden enviar mensajes"
  on public.group_messages for insert to authenticated
  with check (
    sender_id = auth.uid() and exists (
      select 1 from public.group_members gm
      where gm.group_id = group_messages.group_id
        and gm.user_id = auth.uid() and gm.status = 'active'
    )
  );
create policy "Solo admin del grupo puede fijar mensajes"
  on public.group_messages for update to authenticated
  using (
    exists (
      select 1 from public.groups g
      where g.id = group_messages.group_id and g.admin_id = auth.uid()
    )
  );

create policy "Bloqueos privados"
  on public.user_blocks for all to authenticated
  using (auth.uid() = blocker_id) with check (auth.uid() = blocker_id);

create policy "Reportes solo creables por reporter"
  on public.reports for insert to authenticated
  with check (auth.uid() = reporter_id);
```
