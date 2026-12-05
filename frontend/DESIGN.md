# Sistema de diseño (Zard UI)

Principio: casi todo es neutro; el color de marca solo guía la acción. Todos los estilos son globales (`src/styles.css`) o viven en un componente compartido.

## Tokens (`src/styles.css`, bloque `zard:theme`)
- Marca (sacada del logo): ciruela `#583848` = `--primary`; coral `#c86858` = `--ring` (foco). En oscuro el primario es coral `#e88878`.
- Neutros cálidos: `--background`, `--card`, `--muted`, `--border`, `--input`. Radio base `0.5rem`. Fuente Inter.
- Semánticos: `--success`, `--warning`, `--info`, `--destructive` (clases `text-success`, `bg-warning/10`…).
- Contenedores tintados (`--error-container`, `--success-container`, `--warning-container`, `--info-container`) derivados de los tokens: siguen claro/oscuro solos.
- No usar colores crudos de Tailwind ni hex en componentes; solo tokens. No quedan tokens `--mat-sys-*` ni Material: no reintroducirlos.

## Patrones (usar siempre estos, no inventar variantes)
| Patrón | Componente | Notas |
|---|---|---|
| Cabecera de página | `app-page-toolbar` | Título + contador + descripción; acción primaria a la derecha; debajo búsqueda, filtro y vista. `[actions]` para botones extra. |
| Lista | `table` + `app-paginator` dentro de `.table-card` (mientras carga: `app-table-skeleton`) | Celda de identidad (avatar + nombre + dato secundario), estado con punto, acciones en menú `⋯`, fila clickeable. |
| Ficha | `app-page-toolbar` + `z-tab-group zVariant="line"` | Cada pestaña son secciones en `z-card`. |
| Sección de tarjeta | `z-card-header` con `app-card-icon-title` + `<div z-card-action>` | Acción a la derecha del título. |
| Formulario | `z-field-group` > `z-field` > `label z-field-label` + control + `z-field-error` | Etiqueta de texto simple (sin íconos ni negrita). Secciones con `h3.form-section-title`; campos en `.form-grid`. Errores se muestran solos. |
| Filtro por estado | `z-tab-group` (pill) con contador `Estado (n)` + "Limpiar filtros" | Ver Gestión de Turnos; el contador refleja búsqueda y profesional. |
| Vacío | `app-empty-state` (`z-empty`) | Mensaje + descripción. |
| Login | Dos columnas: formulario sin tarjeta + panel de marca | Enlace "olvidé" en la fila de la etiqueta. |

## Reglas
- Una acción primaria por pantalla (botón relleno); el resto `outline` o `ghost`.
- Estados: punto de color + texto, no píldoras de colores saturados.
- Tablas: sin tarjeta alrededor; el borde lo pone el contenedor.
- Selects y fechas en español; el valor conserva su tipo (`zCompareWith` para objetos).

## Utilidades globales (`src/styles.css`, `@utility`)
Un solo lugar para los patrones que se repetían; usarlas en vez de repetir las clases de Tailwind.
| Clase | Qué es |
|---|---|
| `dialog-title` / `dialog-body` / `dialog-footer` | Título, cuerpo con scroll y pie (con línea) de un modal abierto con `DialogService`. Comparten el mismo margen lateral. |
| `form-grid` / `form-grid-3` | Grilla responsive de campos (1 → 2 → 4 o 3 columnas). |
| `form-section-title` | Título de sección de un formulario (línea arriba). Dentro de una grilla sumar `col-span-full`; fuera, `mb-3`. |
| `table-card` | Superficie con borde que envuelve una tabla/lista/panel. |
| `segmented-tabs` | `z-tab-group` de solo etiquetas como selector de vista (odontograma, calendario). |
| `tree-children` | Hijos de una fila de árbol (steps de una prestación): sangría con línea guía vertical. |
| `section-label` | Rótulo chico en mayúsculas de un bloque de detalles. |
| `.status-*` + `.status-badge` | Color de estado de un turno (una definición para todos los lugares). |
| `.odontogram-selected` | Pieza o cara elegida en la selección múltiple del odontograma. |

Estados de carga: `app-table-skeleton` (tablas) y `z-skeleton` (resto); no usar `z-spinner` salvo dentro de un botón que guarda.
Avatares: siempre `z-avatar` (con `zFallback` de iniciales).

## Deuda conocida
- `calendar.component.scss` (≈1300 líneas), `create-appointment-dialog.component.scss`, `calendar-dentist-selection.scss` y `gesture-control.component.scss` siguen con SCSS propio (ya sobre tokens, sin `--mat-sys-*`); conviene pasarlos a Tailwind/componentes Zard.
- `app-card-icon-title` mantiene claves de ícono estilo Tabler (`icon-map.ts`) además de nombres Lucide.
- El odontograma sigue usando `i-tabler` (Lucide no tiene ícono de diente); `core/modules/tabler-icons.module.ts` solo lo necesitan esos componentes.
- Los gráficos de Chart.js (finanzas, reportes) usan colores fijos porque el canvas no resuelve `var()`.

## Tema dinámico (colores de marca)
Los colores se cargan al arrancar desde un archivo de tema y se aplican como variables CSS (`ThemeService`, `core/theme/`), sin recompilar.
- `public/theme.json`: tema por defecto de Zard UI (neutro).
- `public/themes/florencia-mazzotta.json`: tema del cliente actual (ciruela + coral).
- `environment.themeUrl` elige cuál se carga (hoy `themes/florencia-mazzotta.json`). Para pasarlo a la API, solo cambia esa URL: el contrato es `ThemeConfig` (`theme.model.ts`).
- Formato: `radius` + `light` y `dark` con tokens (`primary`, `ring`, `muted-foreground`, ...). Mínimo: `primary` y `ring`; `primary-foreground` (según contraste), sidebar y gráficos se derivan. Los colores se validan (hex, rgb, hsl u oklch) y la última copia buena queda en `localStorage` para pintar sin parpadeo.
- Los valores por defecto de `styles.css` siguen siendo el respaldo si el archivo no carga.
