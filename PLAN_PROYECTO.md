# 🐵 MonoGluco — Plan del Proyecto (Lo que se va a hacer)

> **Propósito:** Crear una aplicación Android personal, simple, cálida y segura para calcular dosis de insulina rápida sin tener que hacer cuentas a mano, combinando la glucemia actual, comidas frecuentes y un avatar animado de un monito que (en la próxima fase) le hablará con tu propia voz pregrabada.

---

## 1. Principios de Diseño y Uso

1. **Cero cuentas a mano:** Ingresar la glucemia, tocar qué va a comer (si corresponde) y ver al instante cuántas unidades ponerse con el desglose transparente.
2. **100% parametrizable desde el primer abrir:** Como el esquema médico suele cambiar con frecuencia, al abrir la app por primera vez pregunta todos los parámetros principales y luego permite actualizarlos en segundos desde **Ajustes**:
   - **Rango de glucosa normal en sangre:** Mínimo y máximo configurables (por defecto `80–150 mg/dL`).
   - **Glucemia objetivo al corregir:** Por defecto `150 mg/dL`.
   - **Factor de sensibilidad a la insulina (ISF):** Cuánto baja 1 unidad de insulina (por defecto `35 mg/dL`).
   - **Ratio de carbohidratos (ICR):** Cuántos gramos de carbohidratos cubre 1 unidad (por defecto `15 g`).
   - **Paso de la lapicera y redondeo:** De a `1 U` o `0.5 U`, redondeo al más cercano o hacia abajo (conservador).
3. **Seguridad primero:**
   - **Alerta de hipoglucemia:** Si la glucemia está por debajo del **mínimo del rango normal**, la dosis sugerida es siempre `0 U` (incluso si seleccionó comidas) y muestra aviso para ingerir carbohidratos rápidos.
   - **Freno anti-error de tipeo:** Bloquea valores irreales (`< 20` o `> 600 mg/dL`).
   - **Insulina activa (IOB):** Calcula automáticamente el remanente estimado de aplicaciones recientes (ventana configurable, default `4 hs`) y lo descuenta para evitar apilamiento de insulina (*insulin stacking*).
   - **Tope máximo por aplicación:** Aviso destacado si una dosis calculada supera el límite seguro configurado.
   - **Candado de edición en Ajustes:** Evita modificar parámetros médicos por un toque accidental.
4. **Offline-first y privada:** Todos los datos, comidas frecuentes e historial se guardan localmente en el dispositivo (`DataStore` + JSON).

---

## 2. Arquitectura Técnica (Android + Kotlin)

Se aplica **Clean Architecture** con separación estricta de responsabilidades:

```text
app/src/main/java/com/monogluco/app/
├── domain/          # Kotlin puro (sin imports de Android)
│   ├── model/       # InsulinParameters, MealPreset, DoseRecord, MonkeyMood, BolusCalculationResult
│   ├── repository/  # Interfaces: SettingsRepository, MealPresetRepository, DoseHistoryRepository, VoiceAnnouncementPlayer
│   └── usecase/     # CalculateBolusUseCase, CalculateActiveInsulinUseCase, UnitsFormatter
├── data/            # Persistencia local e implementaciones
│   ├── local/       # MonoGlucoDataStore (DataStore Preferences + kotlinx.serialization) y DTOs/Mappers
│   └── repository/  # Implementaciones de repositorios + NoOpVoicePlayer (placeholder para Fase 2)
├── presentation/    # Jetpack Compose + Material 3 + ViewModels (StateFlow/SharedFlow)
│   ├── onboarding/  # OnboardingScreen (configuración inicial en el primer abrir)
│   ├── calculator/  # CalculatorScreen + CalculatorViewModel + CalculatorUiState
│   ├── meals/       # MealsScreen + MealsViewModel (catálogo editable de comidas frecuentes)
│   ├── history/     # HistoryScreen + HistoryViewModel (historial y registro basal)
│   ├── settings/    # SettingsScreen + SettingsViewModel
│   ├── components/  # MonkeyAvatarCard (avatar animado en Canvas + globo de diálogo + toggle de voz)
│   ├── navigation/  # MonoGlucoApp (flujo Onboarding -> Navegación principal)
│   └── theme/       # Paleta cálida y tipografía legible en modo claro y oscuro
└── di/              # AppContainer (inyección manual liviana)
```

---

## 3. Fórmulas de Cálculo

1. **Validaciones iniciales:**
   - Si `glucemia < 20` o `glucemia > 600` → `InvalidInput` (bloqueo anti-error de tipeo).
   - Si `glucemia < normalRangeMinMgDl` → `HypoglycemiaAlert` (`0 U`).
2. **Corrección por glucemia:**
   - Si `normalRangeMinMgDl <= glucemia <= normalRangeMaxMgDl` → `corrección = 0 U` (dentro del rango normal).
   - Si `glucemia > normalRangeMaxMgDl` y `glucemia > targetGlucoseMgDl` → `corrección = (glucemia - targetGlucoseMgDl) / sensitivityFactor`.
- **Cálculo de comidas:** Cada comida configurada en gramos calcula `gramos / carbRatioGramsPerUnit` (por lo que al cambiar el ratio en Ajustes, todas las comidas se actualizan solas), multiplicado por el tamaño de porción (`Chica 0.75x`, `Mediana 1.0x`, `Grande 1.35x`) acompañado siempre de un mini-ejemplo cotidiano por plato. Además incluye un selector opcional claro de acompañamientos/postres fuera de la lista (*Poquito*, *Postre o vaso dulce*, *Postre grande*) y ajuste fino opcional.
4. **Ajustes finales:**
   - Se descuenta la **insulina activa (IOB)** de dosis registradas en las últimas `activeInsulinDurationHours` (decaimiento lineal).
   - Si está activo el switch de **actividad física**, se aplica la reducción porcentual configurada (default `-20%`).
   - Se redondea al paso de la lapicera (`1 U` o `0.5 U`) según el modo elegido (`Al más cercano` o `Hacia abajo`).

---

## 4. Hoja de Ruta por Fases (Roadmap)

### Fase 1 — MVP Usable (v0.1.0)
- Configuración inicial en el primer abrir (**Onboarding**).
- Calculadora completa: corrección + comidas frecuentes + porciones + extra manual + ejercicio + insulina activa + alertas de seguridad.
- Check diario de insulina lenta (basal).
- Avatar del monito animado en Compose con estados emocionales y globo de diálogo (sin audio todavía, con botón de silencio listo).
- Gestión de comidas frecuentes (por gramos de carbohidratos o unidades fijas).
- Historial local persistente y pantalla de Ajustes completa.
- Suite de tests unitarios automatizados.

### Fase 2 — Tu Voz Pregrabada y Sincronización del Monito (v0.2.0)
- Definir el guion corto de clips de audio (`.ogg` / `.mp3` en `res/raw/`): números del `0.5` al `15`, frases de introducción, felicitaciones cuando está en rango normal, y alerta cariñosa de hipoglucemia.
- Reemplazar `NoOpVoicePlayer` por `PreRecordedVoicePlayer` (basado en `MediaPlayer` / `SoundPool` encadenando clips sin latencia y 100% offline).
- Sincronizar el movimiento de la boca del monito con la amplitud real del audio mientras habla.
- Botón funcional de silencio/sonido instantáneo para cuando esté en público o en el trabajo.

### Fase 3 — Seguimiento Diario y Reporte Médico (v0.3.0)
- Notificaciones locales recordatorias:
  - Recordatorio suave de insulina lenta (basal) si aún no la marcó hoy.
  - Recordatorio opcional a las 2 horas de una aplicación para control post-comida.
- Exportación del historial en **PDF o CSV** ordenado por fecha/hora/glucemia/comidas para llevar al turno con el diabetólogo.
- Estadísticas simples de tiempo en rango (usando su rango normal configurado).

### Fase 4 — Comidas Fuera de Casa, Perfiles Horarios e Integración Sensor Sibionics (v0.4.0+)
- Perfiles de sensibilidad / ratio por franja horaria (Mañana / Mediodía / Noche) *(ya implementado en v0.2.0)*.
- Buscador offline de comidas fuera de casa *(ya implementado en v0.2.0)* y estimador opcional por foto con IA en la nube.
- **Integración opcional con sensor CGM Sibionics (GS1):**
  - **Opción A (sin cambiar su app oficial):** `NotificationListenerService` en Android leyendo la notificación fija de Sibionics para autocompletar el valor actual y la flecha de tendencia (`↑`, `→`, `↓`) al abrir MonoGluco.
  - **Opción B (ecosistema abierto):** Lectura vía **Android Health Connect** (`BloodGlucoseRecord`) o broadcast local desde **xDrip+ / Juggluco**.
  - **Opción C (nube):** Sincronización vía **Nightscout REST API**.
- Mensajes sorpresa / frases cariñosas aleatorias con tu voz cuando encadena controles en rango.

---

> **Aviso médico:** MonoGluco es una herramienta personal de apoyo para facilitar cálculos cotidianos. No reemplaza la consulta médica ni constituye un dispositivo médico certificado. Todos los parámetros deben configurarse según indicación profesional.
