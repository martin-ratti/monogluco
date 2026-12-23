# 📋 MonoGluco — Estado de Avance (Qué se hizo y qué falta)

**Versión actual:** `v1.0.0-rc1` (Auditoría integral, reacciones de preocupación del monito, seguridad clínica reforzada y pulido final sin audios)  
**Última actualización:** 23/12/2026

---

## ✅ Qué ya está hecho (`v0.1.0` → `v1.0.0-rc1`)

### 00. Novedades de la versión `v1.0.0-rc1`
- [x] **Reacciones de preocupación del monito relativas al rango:** Nuevos estados `HIGH_WORRIED` (`>= máximo + 50 mg/dL`) y `VERY_HIGH_WORRIED` (`>= máximo + 120 mg/dL`) con colores/mensajes coherentes en avatar, tarjeta de resultado, barra flotante y píldora de estado; además `HYPO_ALERT` comparte la carita muy preocupada (`monkey_very_worried.png`) para mayor claridad emocional.
- [x] **Saludo personalizado y mejor experiencia de tipeo:** Saludo inicial y felicitaciones con el nombre configurado (`patientName`, opcional también en Onboarding); espera tranquila con 1 solo dígito (`1–9`) sin falsa alerta de error y chip compacto `"✕ Limpiar"` sin saltos de pantalla.
- [x] **Seguridad clínica y resiliencia extra:** Barra flotante lleva al desglose también ante baja inminente; 2.ª mitad de comida grasa permite ajustar unidades con `-/+` y avisa si está cerca del mínimo; desmarcado de basal protegido con botón dedicado y `"Deshacer"`; corrección de `onToggleVoiceMute` con franjas horarias; resync de alarmas pendientes al abrir la app y permiso de notificaciones al registrar con aviso de 2 hs.
- [x] **Pulido visual y 0 warnings:** `"Ver PDF"` unificado en rosa suave, `% en tu rango` coloreado según objetivo clínico (≥ 70% verde, 50–69% ámbar, < 50% rosa), versión visible al pie de Ajustes y eliminación del warning de `Locale` deprecado.

### 0. Novedades de la versión `v0.4.0`
- [x] **Seguridad clínica reforzada:** IOB descuenta únicamente de la corrección (nunca de carbohidratos nuevos), redondeo simétrico `.5` hacia arriba, validación unificada de `objetivo` dentro del rango normal, confirmación de dosis alta también desde el diálogo de ajustes/notas, paso respetado según lapicera (`1 U` / `0.5 U`) y consejo preventivo en rango normal-bajo con comida.
- [x] **Asistente "Regla de los 15 minutos" en Hipoglucemia:** Registro de bajas (`0 U`) en el historial, tarjetas visuales de 15 g de rescate, cuenta regresiva en vivo en pantalla y notificación prioritaria a los 15 minutos.
- [x] **Historial en SQLite + Gráfico y Patrones por Momento del Día:** Migración automática desde DataStore JSON sin tope de 500 registros, gráfico liviano en `Canvas` con banda de rango normal, promedios por Madrugada/Mañana/Tarde/Noche (también en PDF), edición de controles, acción `"Deshacer"` al guardar/borrar y exportación CSV con BOM UTF-8 y protección anti-CSV Injection.
- [x] **Recordatorios resilientes y Mini-Widget de escritorio:** Reprogramación automática tras reinicio/cambio de hora (`BOOT_COMPLETED`), ícono monocromático real para notificaciones y launcher, selector `TimePicker` con hora y minutos, botón rápido **"✓ Ya me la puse"** desde la notificación, banner de permiso denegado, copia de seguridad local `.json` y widget rosa Claro/Oscuro en pantalla de inicio.

### 1. Identidad Visual, Avatar Masculino y UX
- [x] Proyecto Android nativo en **Kotlin 2.2.10 + Jetpack Compose (Material 3) + AGP 9.4.1 + Gradle 9.6.0** con **Clean Architecture** (`domain` Kotlin puro, `data`, `presentation`, `di`).
- [x] **Paleta Rosa (Blossom & Berry Rose)** pensada para ella con **selector manual de Modo Claro / Oscuro / Automático** (botón rápido 🌙/☀️ en la barra superior + tarjeta de Apariencia en Ajustes), pasos numerados (`1`, `2`) y grilla táctil de 2 columnas para comidas frecuentes.
- [x] **Avatar masculino del monito (`MonkeyAvatarCard` e ícono launcher):** Rediseñado como personaje hombre (jopito de pelo arriba, cejas expresivas y cuellito de buzo, sin moño ni rubor femenino), hablando en primera persona cálida y con breve animación de habla al cambiar el mensaje (sin mover la boca infinitamente en silencio).
- [x] **Congruencia 100% entre unidades, caras, colores y diálogos:**
  - Nuevo estado `CALM_SLIGHTLY_HIGH` cuando está apenitas arriba del rango pero redondea a `0 U` (evita festejar "¡En rango!" si está arriba).
  - La insulina activa solo dispara aviso visual si realmente descuenta de una dosis `> 0` (si está en rango y necesita `0 U`, se mantiene verde y feliz).
  - Los diálogos nombran comidas + extras/alimentos buscados, explican el redondeo de lapicera cuando cambia el entero y nunca muestran frases contradictorias como *"serían 0 unidades, pero..."*.
  - Rotación de frases cariñosas y celebración de racha cuando encadena controles dentro de su rango normal.

### 2. Configuración Inicial, Franjas Horarias y Recordatorios
- [x] **Onboarding en el primer abrir (`OnboardingScreen`):** Pregunta rango normal (mín/máx), objetivo (`150 mg/dL`), sensibilidad (`1 U = 35 mg/dL`), ratio de carbohidratos (`1 U = 15 g`) y paso de lapicera.
- [x] **Parámetros opcionales por franja horaria (Mañana / Tarde / Noche):** Activables desde **Ajustes** si el esquema médico varía según la hora del día, con detección automática del horario en la calculadora.
- [x] **Notificaciones locales (`AlarmManager` + `BroadcastReceiver`):**
  - Recordatorio diario configurable de **insulina lenta (basal)** (solo notifica si aún no la marcó ese día).
  - Recordatorio automático a las **2 horas post-aplicación** para volver a medirse.

### 3. Comidas, Porciones y Seguridad
- [x] **Porciones `Chica` / `Mediana` / `Grande` con mini-ejemplos cotidianos** por plato, editables en **Mis comidas**.
- [x] **Extras claros + Buscador offline de alimentos fuera de casa (`CommonFoodsCatalog`):** Opciones rápidas con ejemplos (*Poquito*, *Postre o vaso dulce*, *Postre grande*) + buscador integrado con 24 alimentos cotidianos argentinos (empanadas, arroz, ñoquis, helado, alfajor, etc.) con selector de cantidad.
- [x] **Protecciones de seguridad:** Alerta de hipoglucemia (`0 U`) debajo del mínimo normal, bloqueo anti-error de tipeo (`< 20` o `> 600`), **insulina activa (IOB) opcional y desactivada por defecto** (con switch en Ajustes por si algún día se quiere usar), tope máximo de seguridad, candado en Ajustes y **diálogos de confirmación antes de borrar** comidas o registros.
- [x] **Optimización integral de rendimiento y batería:**
  - `DataStore` con `distinctUntilChanged()` por clave antes de parsear JSON, parseo y ordenamiento en `Dispatchers.Default`, y escrituras atómicas.
  - `MonkeyAvatarCard` optimizado a 0 recomposiciones en fase de composición (dibujo directo en `Canvas` + `Animatable` finito que queda en reposo total cuando no habla).
  - `@Immutable` en los `UiState` y flujo desacoplado de historial en `CalculatorViewModel` para tipeo instantáneo sin re-escanear registros en cada tecla.
  - Generación de PDF y CSV movida a `Dispatchers.IO` sin bloquear la UI.
  - Minificación R8 y `shrinkResources` habilitados en compilación `release`.

### 4. Historial, Estadísticas y Reporte Médico
- [x] **Estadísticas visuales en Historial (`CalculateHistoryStatsUseCase`):** Filtro `7 días / 30 días / Todo`, barra tricolor de `% en rango / baja / alta`, promedio de glucemia en mg/dL y contador de racha actual.
- [x] **Exportación para el diabetólogo (`HistoryReportExporter`):** Generación de **PDF médico** (con encabezado, parámetros, resumen y tabla paginada) y **CSV**, compartibles en 1 toque por WhatsApp o mail.

### 5. Calidad y Pruebas
- [x] **Pulido de producción (`v0.3.0`) y alineación con `.agents/skills`:** sin huecos por doble `WindowInsets`, contraste completo en Modo Oscuro en todas las pantallas y barras de navegación (`MaterialTheme.colorScheme`), teclado numérico con acción "Listo", botón "Limpiar todo", confirmación de dosis alta, registro con unidades ajustadas y nota opcional (visible en historial, PDF y CSV), fechas "Hoy/Ayer", exportación sin dobles toques ni fugas de `PdfDocument` y preservando `CancellationException`, dispatchers inyectados (`AppDispatchers`), colección lifecycle-aware (`repeatOnLifecycle(STARTED)`), `ReminderBroadcastReceiver` desacoplado hacia repositorios de dominio, semántica de accesibilidad en avatar y gráfico de rango, bytecode JVM 17, validación estricta unificada en Ajustes/Onboarding y estado vacío en Comidas y Calculadora con "Restaurar comidas sugeridas". El chip de voz queda oculto hasta la fase de audios.
- [x] Suite de **36 tests unitarios** cubriendo cálculos, congruencia de diálogos/caras, franjas horarias, insulina activa opcional, notas/ajuste manual, catálogo de alimentos, `MealsViewModel`, `HistoryViewModel`, `SettingsViewModel` (onboarding, recordatorios y tema claro/oscuro) y estadísticas.
- [x] Compilación verificada (`testDebugUnitTest`, `assembleDebug` y `assembleRelease` con R8 sin warnings ni errores).

---

## ⏳ Qué falta (Próximas Iteraciones)

### Prioridad Alta (Fase 2 — Tu Voz Real)
- [ ] **Grabar paquete de clips de audio reales** con tu voz (`.ogg` / `.mp3` cortos en `res/raw/`): números (`0.5`, `1`..`15`), frases base (*"Te tenés que poner..."*, *"unidades de insulina"*, *"Estás impecable en tu rango"*, *"¡Ojo, estás baja!"*).
- [ ] **Implementar `PreRecordedVoicePlayer`** (reemplazando `NoOpVoicePlayer`) usando `MediaPlayer` / `SoundPool` para reproducir la secuencia de clips 100% offline.
- [ ] **Lip-sync real con la amplitud del audio** mientras habla el monito + botón de mute funcional.

### Opcionales a Futuro
- [ ] **Integración con sensor CGM Sibionics (GS1):** Autocompletar glucemia y flecha de tendencia leyendo la notificación de la app oficial de Sibionics (`NotificationListenerService`) o vía **Health Connect / xDrip+ / Juggluco**.
- [ ] **Estimador opcional de fotos de platos con IA en la nube** (requiere API key externa de Gemini/OpenAI si más adelante querés sumarlo al buscador offline).
- [ ] **Tests instrumentados de UI (Compose UI Tests)** corriendo en emulador Android.
