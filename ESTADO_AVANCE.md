# 📋 MonoGluco — Estado de Avance (Qué se hizo y qué falta)

**Versión actual:** `v0.2.0` (Avatar masculino, congruencia total, estadísticas, PDF/CSV, recordatorios, franjas horarias y buscador offline)  
**Última actualización:** 07/12/2026

---

## ✅ Qué ya está hecho (`v0.1.0` → `v0.2.0`)

### 1. Identidad Visual, Avatar Masculino y UX
- [x] Proyecto Android nativo en **Kotlin 2.2.10 + Jetpack Compose (Material 3) + AGP 9.4.1 + Gradle 9.6.0** con **Clean Architecture** (`domain` Kotlin puro, `data`, `presentation`, `di`).
- [x] **Paleta Rosa (Blossom & Berry Rose)** pensada para ella (modo claro y oscuro) con pasos numerados (`1`, `2`) y grilla táctil de 2 columnas para comidas frecuentes.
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
- [x] **Protecciones de seguridad:** Alerta de hipoglucemia (`0 U`) debajo del mínimo normal, bloqueo anti-error de tipeo (`< 20` o `> 600`), insulina activa (IOB), tope máximo de seguridad, candado en Ajustes y **diálogos de confirmación antes de borrar** comidas o registros.

### 4. Historial, Estadísticas y Reporte Médico
- [x] **Estadísticas visuales en Historial (`CalculateHistoryStatsUseCase`):** Filtro `7 días / 30 días / Todo`, barra tricolor de `% en rango / baja / alta`, promedio de glucemia en mg/dL y contador de racha actual.
- [x] **Exportación para el diabetólogo (`HistoryReportExporter`):** Generación de **PDF médico** (con encabezado, parámetros, resumen y tabla paginada) y **CSV**, compartibles en 1 toque por WhatsApp o mail.

### 5. Calidad y Pruebas
- [x] Suite de **26 tests unitarios** cubriendo cálculos, congruencia de diálogos/caras, franjas horarias, insulina activa, estadísticas, historial, buscador y onboarding.
- [x] Compilación verificada (`testDebugUnitTest` y `assembleDebug` sin warnings ni errores).

---

## ⏳ Qué falta (Próximas Iteraciones)

### Prioridad Alta (Fase 2 — Tu Voz Real)
- [ ] **Grabar paquete de clips de audio reales** con tu voz (`.ogg` / `.mp3` cortos en `res/raw/`): números (`0.5`, `1`..`15`), frases base (*"Te tenés que poner..."*, *"unidades de insulina"*, *"Estás impecable en tu rango"*, *"¡Ojo, estás baja!"*).
- [ ] **Implementar `PreRecordedVoicePlayer`** (reemplazando `NoOpVoicePlayer`) usando `MediaPlayer` / `SoundPool` para reproducir la secuencia de clips 100% offline.
- [ ] **Lip-sync real con la amplitud del audio** mientras habla el monito + botón de mute funcional.

### Opcionales a Futuro
- [ ] **Estimador opcional de fotos de platos con IA en la nube** (requiere API key externa de Gemini/OpenAI si más adelante querés sumarlo al buscador offline).
- [ ] **Tests instrumentados de UI (Compose UI Tests)** corriendo en emulador Android.
