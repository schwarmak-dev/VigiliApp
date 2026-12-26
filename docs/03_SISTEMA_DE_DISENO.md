# 03 · Sistema de Diseño Editorial ("Anti-IA")

## 1. Dirección estética
La interfaz adopta la sobriedad de un **cuaderno de campo impreso y zine independiente**:
- Sin negros absolutos (`#000000`), sin blancos clínicos (`#FFFFFF`), sin gradientes neón ni brillos artificiales.
- Superficies diferenciadas por **bordes finos de `1dp`** y variación sutil de tono en lugar de sombras difuminadas pesadas.
- Tipografía dual: **Lora** (serif editorial) para títulos, citas y cuerpo de rituales/apuntes; **Inter** (sans limpia) para navegación, filtros, fechas, chat y metadatos.
- Iconografía lineal sobria (`Icons.Outlined` / `Icons.Filled` consistentes) sin emojis decorativos en botones ni pestañas.

---

## 2. Tokens de color exactos y contraste WCAG AA

### Tema 1 · Oscuro Orgánico *(por defecto)*
Sensación de cuaderno nocturno a luz de vela, carbón cálido, musgo profundo y bronce mate.

| Token semántico | Hex | Uso | Contraste vs `--bg` / `--surface` |
| :--- | :--- | :--- | :--- |
| `--bg` | `#171614` | Fondo principal | Base |
| `--surface` | `#211F1C` | Tarjetas y barras | +1 paso tonal |
| `--surface-elevated` | `#2B2823` | Diálogos, hojas, banners fijados | +2 pasos tonales |
| `--border` | `#3B362F` | Bordes 1dp y divisores | Sutil estructural |
| `--text-primary` | `#ECE6DA` | Tinta hueso/pergamino | **14.3:1** sobre `#171614` / **12.5:1** sobre `#211F1C` (AAA) |
| `--text-secondary` | `#ABA294` | Fechas, alias secundarios, hints | **6.6:1** sobre `#171614` / **5.8:1** sobre `#211F1C` (AA) |
| `--accent` | `#7D9B76` | Musgo apagado (CTA, activo) | **5.5:1** sobre `#171614` (texto `#141913` sobre acento: **6.2:1**) |
| `--accent-secondary` | `#B87A56` | Bronce / terracota mate (etiquetas, avisos) | **4.6:1** sobre `#211F1C` |
| `--accent-muted` | `#2B3529` | Chips activos y píldoras | Superficie sutil |
| `--danger` | `#D17364` | Reportar, bloquear, eliminar | **5.1:1** sobre `#211F1C` |

### Tema 2 · Rosa Viejo / Cuarzo Ahumado
Variante adulta y orgánica en ciruela-carbón cálido con palo de rosa / malva empolvado, sin estridencias ni fucsias saturados.

| Token semántico | Hex | Uso | Contraste vs `--bg` / `--surface` |
| :--- | :--- | :--- | :--- |
| `--bg` | `#1E1719` | Fondo ciruela-carbón cálido | Base |
| `--surface` | `#281F22` | Tarjetas y navegación | +1 paso tonal |
| `--surface-elevated` | `#34292D` | Diálogos y apuntes fijados | +2 pasos tonales |
| `--border` | `#4A393F` | Bordes 1dp | Estructural |
| `--text-primary` | `#F1E6E8` | Tinta rosa pálido/hueso | **13.5:1** sobre `#1E1719` / **11.7:1** sobre `#281F22` (AAA) |
| `--text-secondary` | `#C1ABB0` | Metadatos y secundarios | **7.1:1** sobre `#1E1719` / **6.1:1** sobre `#281F22` (AA) |
| `--accent` | `#C48B96` | Palo de rosa / cuarzo ahumado | **6.0:1** sobre `#1E1719` (texto `#1E1417` sobre acento: **6.3:1**) |
| `--accent-secondary` | `#A97C73` | Arcilla rosada | **4.5:1** sobre `#281F22` |
| `--accent-muted` | `#3E2D32` | Chips y badges activos | Superficie sutil |
| `--danger` | `#DC7B78` | Acciones de moderación | **5.2:1** sobre `#281F22` |

### Tema 3 · Pergamino *(claro editorial)*
Papel crema mate para lectura diurna prolongada de rituales y herbolaria.

| Token semántico | Hex | Uso | Contraste vs `--bg` / `--surface` |
| :--- | :--- | :--- | :--- |
| `--bg` | `#F4EFE6` | Papel crema mate | Base |
| `--surface` | `#ECE4D6` | Tarjetas de apunte | -1 paso tonal |
| `--surface-elevated` | `#E3D9C7` | Hojas y paneles fijados | -2 pasos tonales |
| `--border` | `#CFC3AF` | Bordes 1dp | Estructural |
| `--text-primary` | `#27231E` | Tinta sepia / grafito | **13.7:1** sobre `#F4EFE6` / **12.3:1** sobre `#ECE4D6` (AAA) |
| `--text-secondary` | `#625A4E` | Metadatos y notas | **6.0:1** sobre `#F4EFE6` / **5.4:1** sobre `#ECE4D6` (AA) |
| `--accent` | `#4E6345` | Oliva editorial profundo | **5.7:1** sobre `#F4EFE6` (texto `#F4EFE6` sobre acento: **5.7:1**) |
| `--accent-secondary` | `#94563B` | Arcilla cocida | **4.9:1** sobre `#ECE4D6` |
| `--accent-muted` | `#DCE2D4` | Chips activos | Superficie sutil |
| `--danger` | `#A64136` | Moderación y borrado | **5.3:1** sobre `#ECE4D6` |

---

## 3. Tipografía, radios y espaciado
- **Display / Títulos / Cuerpo de lectura larga:** `Lora` (`titleLarge` 22sp, `titleMedium` 17sp, `bodyLarge` 16sp con interlineado 24sp).
- **UI / Navegación / Chat / Metadatos:** `Inter` (`labelMedium` 12sp, `bodyMedium` 14sp, `labelLarge` 14sp).
- **Radios:** Tarjetas `12dp`, chips y botones `8dp–10dp`, barra inferior limpia sin píldoras infladas.
- **Escala espacial:** Grilla de `8dp` (`8dp`, `12dp`, `16dp`, `24dp`), objetivos táctiles mínimos de `48dp x 48dp` en todo botón, chip e ícono interactivo.

---

## 4. Guía de microcopy

| Contexto | Cómo SÍ suena (cercano y editorial) | Cómo NO debe sonar (cliché IA / corporativo) |
| :--- | :--- | :--- |
| **Guardados vacíos** | *"Todavía no guardaste ningún apunte. Cuando veas un ritual que no quieras perder, tócalo para archivarlo."* | *"¡Tu santuario cósmico está vacío! Desbloquea tu poder interior guardando magia."* |
| **Error de permisos** | *"No pudimos abrir la cámara porque el permiso está desactivado. Puedes elegir tus fotos desde la galería o habilitarlo en Ajustes."* | *"ERROR 403: Acceso denegado al hardware de captura."* |
| **Repost** | *"Reposteado por @mateo_tarot · Original de @selene_hierbas"* | *"Contenido viral compartido en la red."* |
| **Búsqueda sin resultados** | *"No hay apuntes que coincidan con esa búsqueda. Prueba otra palabra o limpia el filtro."* | *"0 items encontrados en la base de datos."* |
