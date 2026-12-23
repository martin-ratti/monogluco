# 🐵 MonoGluco

Aplicación Android personal en **Kotlin + Jetpack Compose** diseñada para facilitar el cálculo diario de insulina rápida (corrección + comidas) sin hacer cuentas a mano, con estética **rosa** para ella y acompañada por un avatar interactivo de un monito (masculino, listo para sumar tu voz pregrabada).

---

## ✨ Qué incluye esta versión (`v1.0.0-rc1`)

- **Configuración inicial (primer abrir) y Ajustes completos:** Rango de glucosa normal con mínimo y máximo (`80–150 mg/dL`), objetivo validado dentro del rango (`150 mg/dL`), sensibilidad (`1 U = 35 mg/dL`), ratio de carbohidratos (`1 U = 15 g`), paso de lapicera (`1 U` / `0.5 U`), **parámetros por franja horaria (Mañana / Tarde / Noche)** y **copia de seguridad local exportable/importable (.json)**.
- **Calculadora guiada paso a paso:**
  - Grilla visual de comidas frecuentes con porciones **Chica / Mediana / Grande** y **mini-ejemplos cotidianos** por plato.
  - Desplegable claro para sumar acompañamientos/postres + **buscador offline de 24 comidas fuera de casa** (empanadas, arroz, helado, alfajor, sándwich, etc.) con selector de cantidad.
  - Switch de **actividad física**, check diario de **insulina lenta (basal)**, **deshacer en 1 toque** tras registrar, e **insulina activa (IOB)** segura (solo sobre corrección).
- **Protecciones de seguridad y Regla de los 15 minutos:** Alerta de hipoglucemia (`0 U`) con ejemplos visuales de **15 g de rescate**, registro de bajas en el historial y **temporizador + alarma a los 15 minutos** para re-controlarse; freno anti-error de tipeo (`< 20` o `> 600 mg/dL`), confirmación obligatoria de dosis alta, candado en Ajustes y confirmación antes de borrar.
- **Historial en SQLite, gráfico, patrones y reporte médico:** Sin límite de 500 registros, filtros `7 días / 30 días / Todo`, **gráfico liviano de evolución**, **patrones por momento del día (Madrugada / Mañana / Tarde / Noche)**, edición de controles, deshacer borrado y exportación en 1 toque a **PDF médico** y **CSV** compatible con Excel.
- **Recordatorios locales resilientes y Mini-Widget:** Aviso diario configurable con **hora y minutos** para insulina lenta (con botón **"✓ Ya me la puse"** desde la notificación y reprogramación automática tras reiniciar el celular), aviso opcional a las **2 horas post-aplicación**, aviso a los **15 minutos tras hipoglucemia** y **widget rosa en pantalla de inicio** (Claro/Oscuro).
- **Avatar masculino del monito:** 9 estados emocionales congruentes con el cálculo y los mensajes (incluyendo expresiones de preocupación moderada y muy preocupado para glucemia alta o baja), preparado para incorporar audios pregrabados con tu voz real en la próxima iteración.

---

## 📄 Documentación del Proyecto

- [**PLAN_PROYECTO.md**](./PLAN_PROYECTO.md) — Qué se va a hacer: arquitectura, fórmulas, protecciones de seguridad y roadmap.
- [**ESTADO_AVANCE.md**](./ESTADO_AVANCE.md) — Qué ya está hecho (`v0.2.0`) y qué falta (la integración de audios con tu voz).

---

## 🛠️ Requisitos y Cómo Ejecutar

- **Android Studio** (con JDK/JBR incluido)
- **Android SDK 37** (`minSdk 26`)
- **Gradle 9.6.0** (incluido mediante wrapper)

### Compilar y correr tests desde terminal (Windows PowerShell)
```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon
```

El APK de prueba se genera en `app/build/outputs/apk/debug/app-debug.apk`.

---

> **⚠️ Aviso de uso responsable:** MonoGluco es una herramienta personal de apoyo pensada para evitar cálculos manuales cotidianos. No constituye un dispositivo médico certificado ni reemplaza la indicación de un profesional de la salud. Configurá siempre los parámetros según lo indicado por tu diabetólogo.
