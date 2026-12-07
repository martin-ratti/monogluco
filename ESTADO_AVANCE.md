# 📋 MonoGluco — Estado de Avance (Qué se hizo y qué falta)

**Versión actual:** `v0.1.1` (Rediseño UX/UI Rosa + mini-ejemplos de porciones y extras)  
**Última actualización:** 07/12/2026

---

## ✅ Qué ya está hecho (`v0.1.0` → `v0.1.1`)

### 1. Arquitectura y Base del Proyecto
- [x] Proyecto Android nativo en **Kotlin 2.2.10 + Jetpack Compose (Material 3) + AGP 9.4.1 + Gradle 9.6.0**.
- [x] Estructura **Clean Architecture** (`domain` 100% Kotlin puro, `data`, `presentation`, `di`).
- [x] Persistencia local offline con **DataStore Preferences + `kotlinx.serialization`**.
- [x] **Identidad visual Rosa (Blossom & Berry Rose):** Rediseño integral con paleta rosada cálida y moderna (modo claro y oscuro), ícono adaptativo propio del monito en fondo rosa pastel con cachetes rosados y corazón, y tarjetas guiadas por pasos (`1`, `2`).
- [x] **Porciones Chica / Mediana / Grande con mini-ejemplos reales:** Cada comida muestra en 3 tarjetas claras qué significa cada tamaño (ej. en Pizza: *"1 porción y media"*, *"2 porciones normales"*, *"3 porciones"*), también personalizables desde *Mis comidas*.
- [x] **Selector claro de acompañamientos y postres fuera de lista:** Se reemplazó el confuso *"Extra manual"* por un desplegable opcional (*"¿Sumás pan, postre o algo fuera de la lista?"*) con ejemplos cotidianos de 1 toque (*Poquito*, *Postre o vaso dulce*, *Postre grande*) más ajuste fino opcional.

### 2. Configuración Inicial (Primer Abrir) y Ajustes Parametrizables
- [x] **Onboarding en el primer inicio (`OnboardingScreen`):** Pregunta todos los parámetros antes de empezar, pre-cargados con los valores actuales (`Objetivo: 150 mg/dL`, `1 U baja 35 mg/dL`, `1 U cubre 15 g carbos`, `Rango normal: 80–150 mg/dL`, `Paso de lapicera: 1 U / 0.5 U`).
- [x] **Rango de glucosa normal con mínimo y máximo:** Usado en los cálculos, alertas de hipoglucemia, mensajes del monito y badges de color del historial.
- [x] **Pantalla de Ajustes (`SettingsScreen`):** Todo parametrizable (rango normal mín/máx, objetivo, factor de sensibilidad, ratio de carbohidratos, paso de lapicera, modo de redondeo, duración de insulina activa, tope máximo de seguridad y % de descuento por ejercicio) con switch candado para evitar toques accidentales.

### 3. Calculadora de Insulina y Seguridad
- [x] **Cálculo automático completo (`CalculateBolusUseCase`):**
  - Corrección automática solo por encima del máximo del rango normal, apuntando al objetivo configurado.
  - Suma automática de una o varias comidas frecuentes con selector de porción (`Chica 0.75x`, `Normal 1.0x`, `Abundante 1.35x`) + ajuste manual de a `0.5 U`.
  - Recálculo automático de las comidas cargadas en gramos cuando cambia el ratio de carbohidratos en Ajustes.
  - Switch rápido de **actividad física / caminata** con descuento porcentual configurable.
  - **Insulina activa estimada (`CalculateActiveInsulinUseCase`):** Descuenta el remanente de aplicaciones recientes dentro de la ventana configurada (default `4 hs`) para evitar apilamiento de insulina.
  - **Protecciones de seguridad:** Alerta de hipoglucemia (`0 U`) por debajo del mínimo normal, bloqueo anti-error de tipeo (`< 20` o `> 600 mg/dL`), aviso de dosis superior al tope seguro y desglose transparente de cada término.
- [x] **Check diario de insulina lenta (basal):** Permite marcar en 1 toque que ya se aplicó la basal del día (guardando la hora) para evitar la duda diaria.

### 4. Avatar del Monito y Pantallas de Gestión
- [x] **Avatar interactivo `MonkeyAvatarCard`:** Dibujado en Compose `Canvas` con animaciones suaves y 6 expresiones según el estado (`IDLE`, `HAPPY_IN_RANGE`, `SPEAKING_DOSE`, `HYPO_ALERT`, `STACKING_WARNING`, `TYPO_BLOCKED`), globo de diálogo en español rioplatense cálido y botón de silencio preparado para la próxima fase.
- [x] **Gestión de Comidas Frecuentes (`MealsScreen`):** 6 comidas iniciales precargadas en gramos (Pastas, Papas, Pizza, Milanesa con puré, Desayuno/Merienda, Fruta) + alta, edición y borrado en modo *Gramos de carbos* o *Unidades fijas*.
- [x] **Historial automático (`HistoryScreen`):** Guarda cada aplicación con fecha, hora, glucemia (coloreada según su rango normal), comidas y unidades aplicadas, con opción de borrar registros erróneos.

### 5. Calidad y Pruebas
- [x] Suite de tests unitarios para `CalculateBolusUseCase`, `CalculateActiveInsulinUseCase`, `CalculatorViewModel` y `SettingsViewModel`.
- [x] Compilación verificada (`testDebugUnitTest` y `assembleDebug` generando APK funcional).

---

## ⏳ Qué falta (Próximas Iteraciones)

### Prioridad Alta (Fase 2 — Tu Voz Real)
- [ ] **Grabar paquete de clips de audio reales** con tu voz (`.ogg` / `.mp3` cortos): números (`0.5`, `1`..`15`), frases base (*"Te tenés que poner..."*, *"unidades de insulina"*, *"Estás en tu rango normal"*, *"¡Ojo, estás baja!"*).
- [ ] **Implementar `PreRecordedVoicePlayer`** (reemplazando `NoOpVoicePlayer`) usando `MediaPlayer` / `SoundPool` para reproducir la secuencia de clips offline y sin latencia.
- [ ] **Lip-sync real del monito:** Animar la boca del avatar siguiendo la amplitud del audio en tiempo real y activar/desactivar desde el chip de silencio.

### Prioridad Media (Fase 3 — Recordatorios y Diabetólogo)
- [ ] **Notificaciones locales (`WorkManager` / `AlarmManager`):**
  - Recordatorio diario configurable de insulina lenta (basal) si aún no fue marcada.
  - Recordatorio opcional a las 2 horas post-aplicación para control.
- [ ] **Exportar historial a PDF / CSV:** Resumen limpio por rango de fechas para compartir por WhatsApp o llevar al turno médico.
- [ ] **Estadísticas simples en pantalla de Historial:** Porcentaje de controles dentro/debajo/arriba del rango normal y promedio de los últimos 7 y 30 días.
- [ ] **Confirmación antes de borrar** una comida o un registro del historial (diálogo o `Undo` en Snackbar).

### Prioridad Futura (Fase 4 — Extras Inteligentes)
- [ ] **Parámetros por franja horaria** (Mañana / Tarde / Noche) en caso de que el esquema médico diferencie sensibilidad o ratio según la hora.
- [ ] **Estimador opcional de comidas fuera de casa con IA** (texto libre o foto del plato sugiriendo gramos de carbohidratos con confirmación manual).
- [ ] **Mensajes sorpresa / frases cariñosas aleatorias** con tu voz cuando mantiene valores en rango.
- [ ] **Tests instrumentados de UI (Compose UI Tests)** cubriendo flujos completos de Onboarding, Calculadora y Ajustes en emulador.
